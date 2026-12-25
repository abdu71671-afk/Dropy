package com.droply.app.domain.usecase

import android.content.Intent
import android.net.Uri
import android.os.Build
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.DropItem

data class ShareIngestionResult(
    val savedItems: List<DropItem>,
    val duplicateFound: Boolean = false,
    val duplicateItem: DropItem? = null
)

/**
 * Ingests incoming ACTION_SEND and ACTION_SEND_MULTIPLE intents immediately
 * into local offline storage with dual platform/content-type classification and duplicate check.
 */
class IngestShareUseCase(
    private val repository: DropRepository
) {
    private val urlRegex = Regex("(https?://[^\\s<>\"']+)", RegexOption.IGNORE_CASE)

    suspend fun ingest(intent: Intent, allowDuplicate: Boolean = false): Result<ShareIngestionResult> = runCatching {
        val action = intent.action ?: ""
        val saved = mutableListOf<DropItem>()
        var duplicateFound = false
        var duplicateItem: DropItem? = null

        when (action) {
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractStreamList(intent)
                for (uri in uris) {
                    val result = repository.addLocalFileDrop(uri)
                    result.getOrNull()?.let { saved.add(it) }
                }
            }

            Intent.ACTION_SEND -> {
                val streamUri = extractSingleStream(intent)
                if (streamUri != null) {
                    val customSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()
                        ?.takeIf { it.isNotEmpty() }
                    val item = repository.addLocalFileDrop(
                        uri = streamUri,
                        customTitle = customSubject
                    ).getOrThrow()
                    saved.add(item)
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
                    val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
                    val extractedUrl = urlRegex.find(sharedText)?.value

                    if (!extractedUrl.isNullOrBlank()) {
                        val existing = repository.findDuplicateByUrl(extractedUrl)
                        if (existing != null && !allowDuplicate) {
                            duplicateFound = true
                            duplicateItem = existing
                        } else {
                            val titleCandidate = sharedSubject.ifEmpty {
                                sharedText.replace(extractedUrl, "").trim().take(72)
                            }.takeIf { it.isNotBlank() }
                            val item = repository.addLinkDrop(
                                rawUrl = extractedUrl,
                                customTitle = titleCandidate
                            ).getOrThrow()
                            saved.add(item)
                        }
                    } else if (sharedText.isNotEmpty()) {
                        val item = repository.addTextNoteDrop(
                            title = sharedSubject,
                            body = sharedText
                        ).getOrThrow()
                        saved.add(item)
                    }
                }
            }
        }

        ShareIngestionResult(
            savedItems = saved,
            duplicateFound = duplicateFound,
            duplicateItem = duplicateItem
        )
    }

    @Suppress("DEPRECATION")
    private fun extractSingleStream(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamList(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}
