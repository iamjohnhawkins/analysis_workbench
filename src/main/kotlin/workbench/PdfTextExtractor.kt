package workbench

import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.nio.file.Files
import java.nio.file.Path

data class ExtractedDocument(
    val filename: String,
    val text: String,
    val pageCount: Int
)

class PdfTextExtractor {

    fun extract(path: Path): ExtractedDocument {
        require(Files.exists(path)) {
            "PDF does not exist: ${path.toAbsolutePath()}"
        }

        require(Files.isRegularFile(path)) {
            "Path is not a file: ${path.toAbsolutePath()}"
        }

        require(path.fileName.toString().lowercase().endsWith(".pdf")) {
            "Expected a .pdf file: ${path.fileName}"
        }

        Loader.loadPDF(path.toFile()).use { document ->
            require(!document.isEncrypted) {
                "Encrypted PDFs are not supported in version 0.1"
            }

            val combined = buildString {
                for (page in 1..document.numberOfPages) {
                    val stripper = PDFTextStripper().apply {
                        sortByPosition = true
                        startPage = page
                        endPage = page
                    }

                    val pageText = stripper.getText(document)
                        .replace("\u0000", "")
                        .trim()

                    appendLine()
                    appendLine("===== PAGE $page =====")
                    appendLine(pageText)
                }
            }.trim()

            require(combined.isNotBlank()) {
                """
                No text could be extracted.
                The PDF may contain scanned page images rather than embedded text.
                OCR is deliberately outside version 0.1.
                """.trimIndent()
            }

            return ExtractedDocument(
                filename = path.fileName.toString(),
                text = combined,
                pageCount = document.numberOfPages
            )
        }
    }
}