package workbench

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class ExtractionResult(
    val documentTitle: String = "",
    val documentDate: String? = null,
    val entities: List<ExtractedEntity> = emptyList(),
    val claims: List<ExtractedClaim> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ExtractedEntity(
    val id: String = "",
    val name: String = "",
    val type: EntityType = EntityType.OTHER,
    val aliases: List<String> = emptyList(),
    val description: String? = null
)

enum class EntityType {
    PERSON,
    ORGANISATION,
    COMPANY,
    LOCATION,
    ADDRESS,
    BANK_ACCOUNT,
    PHONE,
    EMAIL,
    VEHICLE,
    CRYPTO_WALLET,
    EVENT,
    OTHER
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class ExtractedClaim(
    val id: String = "",
    val subjectEntityId: String = "",
    val predicate: String = "",
    val objectEntityId: String = "",
    val sourceQuote: String = "",
    val pageNumber: Int? = null,
    val confidence: Double = 0.0,
    val notes: String? = null
)