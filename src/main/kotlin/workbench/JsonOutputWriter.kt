package workbench

import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

class JsonOutputWriter {

    private val mapper = jacksonObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT)

    fun write(
        sourceFilename: String,
        extraction: ExtractionResult,
        validation: ValidationResult,
        outputDirectory: Path
    ): Path {
        Files.createDirectories(outputDirectory)

        val safeBaseName = sourceFilename
            .substringBeforeLast(".")
            .replace(Regex("""[^A-Za-z0-9_-]"""), "_")

        val outputPath = outputDirectory.resolve("$safeBaseName-extraction.json")

        val payload = mapOf(
            "generatedAt" to Instant.now().toString(),
            "sourceFilename" to sourceFilename,
            "rawExtraction" to extraction,
            "acceptedEntities" to validation.acceptedEntities,
            "acceptedClaims" to validation.acceptedClaims,
            "warnings" to validation.warnings
        )

        mapper.writeValue(outputPath.toFile(), payload)

        return outputPath
    }
}