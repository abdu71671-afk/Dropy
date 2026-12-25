package com.droply.app.domain.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.droply.app.R
import com.droply.app.ui.theme.BadgeFacebook
import com.droply.app.ui.theme.BadgeGitHub
import com.droply.app.ui.theme.BadgeInstagram
import com.droply.app.ui.theme.BadgeLinkedIn
import com.droply.app.ui.theme.BadgeLocalDevice
import com.droply.app.ui.theme.BadgeReddit
import com.droply.app.ui.theme.BadgeTelegram
import com.droply.app.ui.theme.BadgeTikTok
import com.droply.app.ui.theme.BadgeWeb
import com.droply.app.ui.theme.BadgeWhatsApp
import com.droply.app.ui.theme.BadgeXTwitter
import com.droply.app.ui.theme.BadgeYouTube

enum class SourcePlatform(
    @StringRes val displayNameRes: Int,
    val brandColor: Color,
    val icon: ImageVector,
    val shortCode: String
) {
    FACEBOOK(
        displayNameRes = R.string.platform_facebook,
        brandColor = BadgeFacebook,
        icon = Icons.Rounded.Public,
        shortCode = "FB"
    ),
    YOUTUBE(
        displayNameRes = R.string.platform_youtube,
        brandColor = BadgeYouTube,
        icon = Icons.Rounded.PlayCircle,
        shortCode = "YT"
    ),
    INSTAGRAM(
        displayNameRes = R.string.platform_instagram,
        brandColor = BadgeInstagram,
        icon = Icons.Rounded.PhotoCamera,
        shortCode = "IG"
    ),
    TIKTOK(
        displayNameRes = R.string.platform_tiktok,
        brandColor = BadgeTikTok,
        icon = Icons.Rounded.MusicNote,
        shortCode = "TT"
    ),
    X_TWITTER(
        displayNameRes = R.string.platform_x_twitter,
        brandColor = BadgeXTwitter,
        icon = Icons.Rounded.Tag,
        shortCode = "X"
    ),
    TELEGRAM(
        displayNameRes = R.string.platform_telegram,
        brandColor = BadgeTelegram,
        icon = Icons.Rounded.Send,
        shortCode = "TG"
    ),
    WHATSAPP(
        displayNameRes = R.string.platform_whatsapp,
        brandColor = BadgeWhatsApp,
        icon = Icons.Rounded.Forum,
        shortCode = "WA"
    ),
    LINKEDIN(
        displayNameRes = R.string.platform_linkedin,
        brandColor = BadgeLinkedIn,
        icon = Icons.Rounded.Work,
        shortCode = "IN"
    ),
    GITHUB(
        displayNameRes = R.string.platform_github,
        brandColor = BadgeGitHub,
        icon = Icons.Rounded.Code,
        shortCode = "GH"
    ),
    REDDIT(
        displayNameRes = R.string.platform_reddit,
        brandColor = BadgeReddit,
        icon = Icons.Rounded.Forum,
        shortCode = "RD"
    ),
    WEB(
        displayNameRes = R.string.platform_web,
        brandColor = BadgeWeb,
        icon = Icons.Rounded.Language,
        shortCode = "WEB"
    ),
    LOCAL_DEVICE(
        displayNameRes = R.string.platform_local,
        brandColor = BadgeLocalDevice,
        icon = Icons.Rounded.PhoneAndroid,
        shortCode = "LOC"
    );

    companion object {
        fun fromName(name: String?): SourcePlatform {
            if (name.isNullOrBlank()) return WEB
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: WEB
        }
    }
}
