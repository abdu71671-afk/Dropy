package com.droply.app.domain.classifier

import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.SourcePlatform

/**
 * Detects the media/content type from URL path, MIME type, file name extension, and plain text.
 */
object ContentTypeClassifier {

    private val photoExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
    private val videoExtensions = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v")
    private val documentExtensions = setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "csv")
    private val audioExtensions = setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "opus")

    fun classify(
        url: String? = null,
        mimeType: String? = null,
        fileName: String? = null,
        textContent: String? = null,
        platform: SourcePlatform? = null
    ): ContentType {
        val normalizedMime = mimeType?.trim()?.lowercase() ?: ""
        val ext = extractExtension(fileName ?: url)
        val normalizedUrl = url?.trim()?.lowercase() ?: ""
        val resolvedPlatform = platform ?: if (normalizedUrl.isNotEmpty()) {
            SourcePlatformDetector.detect(normalizedUrl)
        } else {
            SourcePlatform.LOCAL_DEVICE
        }

        // 1. Explicit video platforms / video paths
        if (normalizedUrl.isNotEmpty()) {
            val isVideoUrl = when (resolvedPlatform) {
                SourcePlatform.YOUTUBE, SourcePlatform.TIKTOK -> true
                SourcePlatform.FACEBOOK -> {
                    normalizedUrl.contains("/reel/") ||
                        normalizedUrl.contains("/reels/") ||
                        normalizedUrl.contains("/watch") ||
                        normalizedUrl.contains("/videos/") ||
                        normalizedUrl.contains("fb.watch")
                }
                SourcePlatform.INSTAGRAM -> {
                    normalizedUrl.contains("/reel/") ||
                        normalizedUrl.contains("/reels/") ||
                        normalizedUrl.contains("/tv/")
                }
                else -> false
            }
            if (isVideoUrl) return ContentType.VIDEO
        }

        // 2. MIME type rules
        if (normalizedMime.isNotEmpty()) {
            when {
                normalizedMime.startsWith("video/") -> return ContentType.VIDEO
                normalizedMime.startsWith("image/") -> return ContentType.PHOTO
                normalizedMime == "application/pdf" -> return ContentType.PDF
                normalizedMime.startsWith("audio/") -> return ContentType.AUDIO
                normalizedMime.startsWith("application/vnd.") ||
                    normalizedMime == "application/msword" ||
                    normalizedMime == "text/csv" ||
                    normalizedMime == "text/markdown" -> return ContentType.DOCUMENT
            }
        }

        // 3. Extension rules
        if (ext.isNotEmpty()) {
            when {
                ext == "pdf" -> return ContentType.PDF
                ext in videoExtensions -> return ContentType.VIDEO
                ext in photoExtensions -> return ContentType.PHOTO
                ext in documentExtensions -> return ContentType.DOCUMENT
                ext in audioExtensions -> return ContentType.AUDIO
                ext == "zip" || ext == "rar" || ext == "7z" || ext == "apk" -> return ContentType.FILE
            }
        }

        // 4. Fallback: link vs plain text vs generic file
        if (normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
            return ContentType.LINK
        }
        if (!textContent.isNullOrBlank()) {
            return ContentType.TEXT
        }
        return ContentType.FILE
    }

    fun extractExtension(pathOrUrl: String?): String {
        if (pathOrUrl.isNullOrBlank()) return ""
        val withoutQuery = pathOrUrl.substringBefore("?").substringBefore("#")
        val lastSegment = withoutQuery.substringAfterLast("/")
        return if (lastSegment.contains(".")) {
            lastSegment.substringAfterLast(".").trim().lowercase()
        } else {
            ""
        }
    }
}
