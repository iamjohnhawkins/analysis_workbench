package workbench

data class ValidationResult(
    val acceptedEntities: List<ExtractedEntity>,
    val acceptedClaims: List<ExtractedClaim>,
    val warnings: List<String>
)

class ExtractionValidator {

    fun validate(
        extraction: ExtractionResult,
        document: ExtractedDocument
    ): ValidationResult {
        val warnings = mutableListOf<String>()

        val entities = extraction.entities
            .filter { entity ->
                if (entity.id.isBlank() || entity.name.isBlank()) {
                    warnings += "Rejected entity with missing id or name: $entity"
                    false
                } else {
                    true
                }
            }
            .distinctBy { it.id }

        val entityIds = entities.map { it.id }.toSet()

        val claims = extraction.claims.filter { claim ->
            when {
                claim.id.isBlank() -> {
                    warnings += "Rejected claim with blank id"
                    false
                }

                claim.subjectEntityId !in entityIds -> {
                    warnings +=
                        "Rejected ${claim.id}: unknown subject ${claim.subjectEntityId}"
                    false
                }

                claim.objectEntityId !in entityIds -> {
                    warnings +=
                        "Rejected ${claim.id}: unknown object ${claim.objectEntityId}"
                    false
                }

                claim.predicate.isBlank() -> {
                    warnings += "Rejected ${claim.id}: blank predicate"
                    false
                }

                claim.confidence !in 0.0..1.0 -> {
                    warnings +=
                        "Rejected ${claim.id}: confidence outside 0–1"
                    false
                }

                claim.sourceQuote.isBlank() -> {
                    warnings +=
                        "Rejected ${claim.id}: missing source quotation"
                    false
                }

                !quoteAppearsInDocument(claim.sourceQuote, document.text) -> {
                    warnings +=
                        "Rejected ${claim.id}: quotation not found in document"
                    false
                }

                else -> true
            }
        }.distinctBy { it.id }

        return ValidationResult(
            acceptedEntities = entities,
            acceptedClaims = claims,
            warnings = warnings
        )
    }

    private fun quoteAppearsInDocument(
        quote: String,
        documentText: String
    ): Boolean {
        val normalisedQuote = normalise(quote)
        val normalisedDocument = normalise(documentText)

        return normalisedQuote.length >= 12 &&
                normalisedDocument.contains(normalisedQuote)
    }

    private fun normalise(value: String): String =
        value
            .lowercase()
            .replace(Regex("""\s+"""), " ")
            .replace('“', '"')
            .replace('”', '"')
            .replace('’', '\'')
            .trim()
}