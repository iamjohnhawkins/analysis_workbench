package workbench

import org.neo4j.driver.AuthTokens
import org.neo4j.driver.Driver
import org.neo4j.driver.GraphDatabase
import org.neo4j.driver.Values
import java.nio.file.Path
import java.security.MessageDigest
import java.time.Instant

class Neo4jRepository(
    uri: String,
    username: String,
    password: String
) : AutoCloseable {

    private val driver: Driver = GraphDatabase.driver(
        uri,
        AuthTokens.basic(username, password)
    )

    init {
        driver.verifyConnectivity()
        createConstraints()
    }

    private fun createConstraints() {
        driver.executableQuery(
            """
            CREATE CONSTRAINT document_id_unique IF NOT EXISTS
            FOR (d:Document)
            REQUIRE d.id IS UNIQUE
            """.trimIndent()
        ).execute()

        driver.executableQuery(
            """
            CREATE CONSTRAINT entity_id_unique IF NOT EXISTS
            FOR (e:Entity)
            REQUIRE e.id IS UNIQUE
            """.trimIndent()
        ).execute()

        driver.executableQuery(
            """
            CREATE CONSTRAINT claim_id_unique IF NOT EXISTS
            FOR (c:Claim)
            REQUIRE c.id IS UNIQUE
            """.trimIndent()
        ).execute()
    }

    fun save(
        documentPath: Path,
        document: ExtractedDocument,
        extraction: ExtractionResult,
        validation: ValidationResult,
        model: String
    ) {
        val documentId = sha256(document.text)

        saveDocument(
            documentId = documentId,
            documentPath = documentPath,
            document = document,
            extraction = extraction
        )

        validation.acceptedEntities.forEach { entity ->
            saveEntity(
                documentId = documentId,
                localEntity = entity
            )
        }

        validation.acceptedClaims.forEach { claim ->
            saveClaim(
                documentId = documentId,
                localClaim = claim,
                model = model
            )
        }
    }

    private fun saveDocument(
        documentId: String,
        documentPath: Path,
        document: ExtractedDocument,
        extraction: ExtractionResult
    ) {
        driver.executableQuery(
            """
            MERGE (d:Document {id: ${'$'}documentId})
            SET d.filename = ${'$'}filename,
                d.absolutePath = ${'$'}absolutePath,
                d.title = ${'$'}title,
                d.documentDate = ${'$'}documentDate,
                d.pageCount = ${'$'}pageCount,
                d.importedAt = ${'$'}importedAt
            """.trimIndent()
        )
            .withParameters(
                mapOf(
                    "documentId" to documentId,
                    "filename" to document.filename,
                    "absolutePath" to documentPath.toAbsolutePath().toString(),
                    "title" to extraction.documentTitle,
                    "documentDate" to parameterValue(extraction.documentDate),
                    "pageCount" to document.pageCount,
                    "importedAt" to Instant.now().toString()
                )
            )
            .execute()
    }

    private fun saveEntity(
        documentId: String,
        localEntity: ExtractedEntity
    ) {
        val globalEntityId = "$documentId:${localEntity.id}"

        driver.executableQuery(
            """
            MATCH (d:Document {id: ${'$'}documentId})
            MERGE (e:Entity {id: ${'$'}entityId})
            SET e.localId = ${'$'}localId,
                e.name = ${'$'}name,
                e.entityType = ${'$'}entityType,
                e.aliases = ${'$'}aliases,
                e.description = ${'$'}description,
                e.humanVerified = false
            MERGE (e)-[:MENTIONED_IN]->(d)
            """.trimIndent()
        )
            .withParameters(
                mapOf(
                    "documentId" to documentId,
                    "entityId" to globalEntityId,
                    "localId" to localEntity.id,
                    "name" to localEntity.name,
                    "entityType" to localEntity.type.name,
                    "aliases" to localEntity.aliases,
                    "description" to parameterValue(localEntity.description)
                )
            )
            .execute()
    }

    private fun saveClaim(
        documentId: String,
        localClaim: ExtractedClaim,
        model: String
    ) {
        val claimId = "$documentId:${localClaim.id}"
        val subjectId = "$documentId:${localClaim.subjectEntityId}"
        val objectId = "$documentId:${localClaim.objectEntityId}"

        driver.executableQuery(
            """
            MATCH (subject:Entity {id: ${'$'}subjectId})
            MATCH (object:Entity {id: ${'$'}objectId})
            MATCH (document:Document {id: ${'$'}documentId})

            MERGE (claim:Claim {id: ${'$'}claimId})
            SET claim.predicate = ${'$'}predicate,
                claim.sourceQuote = ${'$'}sourceQuote,
                claim.pageNumber = ${'$'}pageNumber,
                claim.confidence = ${'$'}confidence,
                claim.notes = ${'$'}notes,
                claim.extractedBy = ${'$'}model,
                claim.humanVerified = false,
                claim.createdAt = ${'$'}createdAt

            MERGE (subject)-[:SUBJECT_OF]->(claim)
            MERGE (claim)-[:OBJECT_OF]->(object)
            MERGE (claim)-[:SUPPORTED_BY]->(document)
            """.trimIndent()
        )
            .withParameters(
                mapOf(
                    "subjectId" to subjectId,
                    "objectId" to objectId,
                    "documentId" to documentId,
                    "claimId" to claimId,
                    "predicate" to localClaim.predicate,
                    "sourceQuote" to localClaim.sourceQuote,
                    "pageNumber" to parameterValue(localClaim.pageNumber),
                    "confidence" to localClaim.confidence,
                    "notes" to parameterValue(localClaim.notes),
                    "model" to model,
                    "createdAt" to Instant.now().toString()
                )
            )
            .execute()
    }

    /**
     * Neo4j query parameter maps cannot contain ordinary Kotlin null values.
     * Values.NULL tells the driver to send a Cypher null instead.
     */
    private fun parameterValue(value: Any?): Any =
        value ?: Values.NULL

    override fun close() {
        driver.close()
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())

        return digest.joinToString("") { byte ->
            "%02x".format(byte)
        }
    }
}