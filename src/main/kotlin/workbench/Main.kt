package workbench

import java.nio.file.Path
import kotlin.io.path.Path

fun main(args: Array<String>) {
    try {
        run(args)
    } catch (exception: Exception) {
        System.err.println()
        System.err.println("FAILED")
        System.err.println(exception.message)

        if (System.getenv("DEBUG") == "true") {
            exception.printStackTrace()
        }

        kotlin.system.exitProcess(1)
    }
}

private fun run(args: Array<String>) {
    require(args.size == 1) {
        """
        Usage:
          ./gradlew run --args="documents/judgment.pdf"
        """.trimIndent()
    }

    val pdfPath: Path = Path(args[0])

    val openAiApiKey = requiredEnvironmentVariable("OPENAI_API_KEY")
    val openAiModel = System.getenv("OPENAI_MODEL") ?: "gpt-5-mini"

    val neo4jUri = System.getenv("NEO4J_URI") ?: "bolt://localhost:7687"
    val neo4jUsername = System.getenv("NEO4J_USERNAME") ?: "neo4j"
    val neo4jPassword = requiredEnvironmentVariable("NEO4J_PASSWORD")

    println("1. Reading ${pdfPath.fileName}")

    val document = PdfTextExtractor().extract(pdfPath)

    println(
        "2. Extracted ${document.text.length} characters " +
                "from ${document.pageCount} pages"
    )

    require(document.text.length <= 250_000) {
        """
        This document is too large for the deliberately simple version 0.1 pipeline.

        Extract a shorter judgment or manually create a smaller PDF.
        Document chunking belongs in version 0.2.
        """.trimIndent()
    }

    println("3. Asking $openAiModel to identify entities and claims")

    val extraction = OpenAiExtractionClient(
        apiKey = openAiApiKey,
        model = openAiModel
    ).extract(document)

    println(
        "4. Model returned ${extraction.entities.size} entities " +
                "and ${extraction.claims.size} claims"
    )

    println("5. Validating supporting quotations")

    val validation = ExtractionValidator().validate(
        extraction = extraction,
        document = document
    )

    println(
        "   Accepted ${validation.acceptedEntities.size} entities " +
                "and ${validation.acceptedClaims.size} claims"
    )

    if (validation.warnings.isNotEmpty()) {
        println("   ${validation.warnings.size} validation warnings:")

        validation.warnings.forEach {
            println("   - $it")
        }
    }

    val outputPath = JsonOutputWriter().write(
        sourceFilename = document.filename,
        extraction = extraction,
        validation = validation,
        outputDirectory = Path("output")
    )

    println("6. Saved extraction to ${outputPath.toAbsolutePath()}")

    println("7. Writing validated graph to Neo4j")

    Neo4jRepository(
        uri = neo4jUri,
        username = neo4jUsername,
        password = neo4jPassword
    ).use { repository ->
        repository.save(
            documentPath = pdfPath,
            document = document,
            extraction = extraction,
            validation = validation,
            model = openAiModel
        )
    }

    println()
    println("COMPLETE")
    println()
    println("Open: http://localhost:7474")
    println()
    println("Run this Cypher query:")
    println(
        """
        MATCH p =
          (:Entity)-[:SUBJECT_OF]->
          (:Claim)-[:OBJECT_OF]->
          (:Entity)
        RETURN p
        LIMIT 100
        """.trimIndent()
    )
}

private fun requiredEnvironmentVariable(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: error("Required environment variable $name is not set")