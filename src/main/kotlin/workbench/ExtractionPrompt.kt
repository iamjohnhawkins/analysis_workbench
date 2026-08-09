package workbench

object ExtractionPrompt {

    fun systemInstructions(): String =
        """
        You are assisting a human intelligence analyst.

        Your task is information extraction, not criminal judgement.

        Important rules:

        1. Extract only information explicitly stated in the supplied document.
        2. Do not infer guilt, criminality, intent, identity or relationships.
        3. A court allegation is an allegation unless the document clearly records
           a finding or conviction.
        4. Every claim must include a short verbatim supporting quotation.
        5. Use page markers in the document to identify pageNumber.
        6. If a relationship is uncertain, reduce confidence or omit it.
        7. Do not merge people merely because their names are similar.
        8. Do not invent missing first names, dates, companies or addresses.
        9. Predicate values should be short uppercase phrases such as:
           DIRECTOR_OF, PAID, RECEIVED_PAYMENT_FROM, LOCATED_AT,
           ALLEGED_TO_CONTROL, CONVICTED_OF, EMPLOYED_BY or ASSOCIATED_WITH.
        10. Confidence represents confidence that the document supports the claim,
            not confidence that the claim is objectively true.
        11. Return only the requested structured result.
        """.trimIndent()

    fun userInput(document: ExtractedDocument): String =
        """
        Extract entities and explicitly supported claims from this document.

        Filename: ${document.filename}
        Number of pages: ${document.pageCount}

        DOCUMENT START

        ${document.text}

        DOCUMENT END
        """.trimIndent()
}