package workbench

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper

object ExtractionSchema {

    private val mapper = jacksonObjectMapper()

    fun jsonSchema(): JsonNode =
        mapper.readTree(
            """
            {
              "type": "object",
              "additionalProperties": false,
              "properties": {
                "documentTitle": {
                  "type": "string"
                },
                "documentDate": {
                  "type": ["string", "null"]
                },
                "entities": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "additionalProperties": false,
                    "properties": {
                      "id": {
                        "type": "string"
                      },
                      "name": {
                        "type": "string"
                      },
                      "type": {
                        "type": "string",
                        "enum": [
                          "PERSON",
                          "ORGANISATION",
                          "COMPANY",
                          "LOCATION",
                          "ADDRESS",
                          "BANK_ACCOUNT",
                          "PHONE",
                          "EMAIL",
                          "VEHICLE",
                          "CRYPTO_WALLET",
                          "EVENT",
                          "OTHER"
                        ]
                      },
                      "aliases": {
                        "type": "array",
                        "items": {
                          "type": "string"
                        }
                      },
                      "description": {
                        "type": ["string", "null"]
                      }
                    },
                    "required": [
                      "id",
                      "name",
                      "type",
                      "aliases",
                      "description"
                    ]
                  }
                },
                "claims": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "additionalProperties": false,
                    "properties": {
                      "id": {
                        "type": "string"
                      },
                      "subjectEntityId": {
                        "type": "string"
                      },
                      "predicate": {
                        "type": "string"
                      },
                      "objectEntityId": {
                        "type": "string"
                      },
                      "sourceQuote": {
                        "type": "string"
                      },
                      "pageNumber": {
                        "type": ["integer", "null"]
                      },
                      "confidence": {
                        "type": "number",
                        "minimum": 0,
                        "maximum": 1
                      },
                      "notes": {
                        "type": ["string", "null"]
                      }
                    },
                    "required": [
                      "id",
                      "subjectEntityId",
                      "predicate",
                      "objectEntityId",
                      "sourceQuote",
                      "pageNumber",
                      "confidence",
                      "notes"
                    ]
                  }
                }
              },
              "required": [
                "documentTitle",
                "documentDate",
                "entities",
                "claims"
              ]
            }
            """.trimIndent()
        )
}