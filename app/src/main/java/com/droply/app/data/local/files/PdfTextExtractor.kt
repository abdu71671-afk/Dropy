package com.droply.app.data.local.files

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Lightweight offline PDF text & metadata extractor for local FTS indexing.
 * Falls back cleanly to filename and page-count metadata when PDF streams are compressed/scanned.
 */
object PdfTextExtractor {

    private val parenTextRegex = Regex("\\(([^()\\\\]{3,200})\\)\\s*Tj")

    fun extractSearchableText(filePath: String, displayName: String): String {
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return displayName

        val pageCount = runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)

        val extractedSnippets = runCatching {
            val bytes = file.inputStream().use { stream ->
                val maxRead = 512 * 1024
                val buffer = ByteArray(maxRead)
                val read = stream.read(buffer)
                if (read > 0) buffer.copyOf(read) else ByteArray(0)
            }
            val raw = String(bytes, StandardCharsets.ISO_8859_1)
            parenTextRegex.findAll(raw)
                .map { it.groupValues[1].trim() }
                .filter { snippet -> snippet.any { it.isLetterOrDigit() } }
                .take(120)
                .joinToString(" ")
        }.getOrDefault("")

        return buildString {
            append(displayName.substringBeforeLast("."))
            if (pageCount > 0) {
                append(" PDF ")
                append(pageCount)
                append(" pages")
            }
            if (extractedSnippets.isNotBlank()) {
                append('\n')
                append(extractedSnippets.take(4000))
            }
        }.trim()
    }
}
