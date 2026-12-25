package com.droply.app.domain.classifier

import com.droply.app.domain.model.SourcePlatform
import java.net.URI

/**
 * Detects the originating platform from a shared URL or local source indicator.
 */
object SourcePlatformDetector {

    fun detect(url: String?, isLocalFile: Boolean = false): SourcePlatform {
        if (url.isNullOrBlank()) {
            return if (isLocalFile) SourcePlatform.LOCAL_DEVICE else SourcePlatform.LOCAL_DEVICE
        }
        val trimmed = url.trim().lowercase()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return if (isLocalFile) SourcePlatform.LOCAL_DEVICE else SourcePlatform.WEB
        }
        val host = extractHost(trimmed)
        if (host.isEmpty()) return SourcePlatform.WEB

        return when {
            host == "facebook.com" || host.endsWith(".facebook.com") ||
                host == "fb.watch" || host.endsWith(".fb.watch") ||
                host == "fb.com" || host.endsWith(".fb.com") -> SourcePlatform.FACEBOOK

            host == "youtube.com" || host.endsWith(".youtube.com") ||
                host == "youtu.be" || host.endsWith(".youtu.be") -> SourcePlatform.YOUTUBE

            host == "instagram.com" || host.endsWith(".instagram.com") ||
                host == "instagr.am" || host.endsWith(".instagr.am") -> SourcePlatform.INSTAGRAM

            host == "tiktok.com" || host.endsWith(".tiktok.com") -> SourcePlatform.TIKTOK

            host == "x.com" || host.endsWith(".x.com") ||
                host == "twitter.com" || host.endsWith(".twitter.com") -> SourcePlatform.X_TWITTER

            host == "t.me" || host.endsWith(".t.me") ||
                host == "telegram.me" || host.endsWith(".telegram.me") -> SourcePlatform.TELEGRAM

            host == "wa.me" || host.endsWith(".wa.me") ||
                host == "whatsapp.com" || host.endsWith(".whatsapp.com") -> SourcePlatform.WHATSAPP

            host == "linkedin.com" || host.endsWith(".linkedin.com") -> SourcePlatform.LINKEDIN

            host == "github.com" || host.endsWith(".github.com") -> SourcePlatform.GITHUB

            host == "reddit.com" || host.endsWith(".reddit.com") ||
                host == "redd.it" || host.endsWith(".redd.it") -> SourcePlatform.REDDIT

            else -> SourcePlatform.WEB
        }
    }

    fun extractHost(url: String): String {
        val candidate = if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            "https://$url"
        }
        return runCatching {
            val uri = URI(candidate)
            uri.host?.lowercase()?.removePrefix("www.") ?: ""
        }.getOrDefault("")
    }
}
