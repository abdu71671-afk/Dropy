package com.droply.app.data.local.files

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class CopiedLocalFile(
    val filePath: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val sha256Hex: String
)

/**
 * Copies user-picked or shared content URIs into app-private offline storage (filesDir/drops/)
 * so items remain permanently accessible even if removed from the device gallery or downloads.
 */
class LocalVaultFileManager(private val context: Context) {

    private val dropsDir: File
        get() = File(context.filesDir, "drops").apply {
            if (!exists()) mkdirs()
        }

    fun copyUriToVault(uri: Uri): Result<CopiedLocalFile> = runCatching {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)
        val displayName = queryDisplayName(uri) ?: buildFallbackName(mimeType)
        val extension = extractExtension(displayName, mimeType)
        val safeName = "${UUID.randomUUID()}${if (extension.isNotEmpty()) ".$extension" else ""}"
        val destination = File(dropsDir, safeName)

        val digest = MessageDigest.getInstance("SHA-256")
        var totalBytes = 0L

        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected file")

        input.use { stream ->
            FileOutputStream(destination).use { output ->
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    digest.update(buffer, 0, read)
                    totalBytes += read
                }
                output.flush()
            }
        }

        val hashHex = digest.digest().joinToString("") { byte -> "%02x".format(byte) }

        CopiedLocalFile(
            filePath = destination.absolutePath,
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = totalBytes,
            sha256Hex = hashHex
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun extractExtension(displayName: String, mimeType: String?): String {
        val fromName = displayName.substringAfterLast(".", "").lowercase()
        if (fromName.isNotEmpty() && fromName.length <= 8) return fromName
        if (!mimeType.isNullOrBlank()) {
            return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.lowercase() ?: ""
        }
        return ""
    }

    private fun buildFallbackName(mimeType: String?): String {
        val ext = mimeType?.let {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(it)
        }
        val base = "drop_${System.currentTimeMillis()}"
        return if (!ext.isNullOrBlank()) "$base.$ext" else base
    }
}
