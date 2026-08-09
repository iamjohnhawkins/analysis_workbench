package workbench

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class OpenAiExtractionClient(
    private val apiKey: String,
    private val model: String,
    private val mapper: ObjectMapper = jacksonObjectMapper()
) {
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(30))
        .build()

    fun extract(document: ExtractedDocument): ExtractionResult {
        val body = createRequestBody(document)

        val request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.openai.com/v1/responses"))
            .timeout(Duration.ofMinutes(5))
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
            .build()

        val response = httpClient.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        )

        if (response.statusCode() !in 200..299) {
            throw IllegalStateException(
                """
                OpenAI request failed.
                HTTP status: ${response.statusCode()}
                Response:
                ${response.body()}
                """.trimIndent()
            )
        }

        val responseJson = mapper.readTree(response.body())
        val structuredText = findOutputText(responseJson)

        require(!structuredText.isNullOrBlank()) {
            "The API response did not contain structured output text."
        }

        return mapper.readValue(structuredText)
    }

    private fun createRequestBody(document: ExtractedDocument): JsonNode {
        val root = mapper.createObjectNode()

        root.put("model", model)

        val input = root.putArray("input")

        input.addObject().apply {
            put("role", "developer")
            putArray("content").addObject().apply {
                put("type", "input_text")
                put("text", ExtractionPrompt.systemInstructions())
            }
        }

        input.addObject().apply {
            put("role", "user")
            putArray("content").addObject().apply {
                put("type", "input_text")
                put("text", ExtractionPrompt.userInput(document))
            }
        }

        root.putObject("text")
            .putObject("format")
            .apply {
                put("type", "json_schema")
                put("name", "intelligence_extraction")
                put("strict", true)
                set<JsonNode>("schema", ExtractionSchema.jsonSchema())
            }

        return root
    }

    private fun findOutputText(responseJson: JsonNode): String? {
        val output = responseJson.path("output")

        if (!output.isArray) {
            return null
        }

        for (item in output) {
            val content = item.path("content")

            if (!content.isArray) {
                continue
            }

            for (part in content) {
                if (
                    part.path("type").asText() == "output_text" &&
                    part.hasNonNull("text")
                ) {
                    return part.path("text").asText()
                }
            }
        }

        return null
    }
}