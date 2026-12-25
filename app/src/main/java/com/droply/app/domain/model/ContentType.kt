package com.droply.app.domain.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.droply.app.R
import com.droply.app.ui.theme.MediaAudio
import com.droply.app.ui.theme.MediaDocument
import com.droply.app.ui.theme.MediaFile
import com.droply.app.ui.theme.MediaLink
import com.droply.app.ui.theme.MediaPdf
import com.droply.app.ui.theme.MediaPhoto
import com.droply.app.ui.theme.MediaText
import com.droply.app.ui.theme.MediaVideo

enum class ContentType(
    @StringRes val displayNameRes: Int,
    val badgeColor: Color,
    val icon: ImageVector
) {
    VIDEO(
        displayNameRes = R.string.content_video,
        badgeColor = MediaVideo,
        icon = Icons.Rounded.Videocam
    ),
    PHOTO(
        displayNameRes = R.string.content_photo,
        badgeColor = MediaPhoto,
        icon = Icons.Rounded.Image
    ),
    PDF(
        displayNameRes = R.string.content_pdf,
        badgeColor = MediaPdf,
        icon = Icons.Rounded.PictureAsPdf
    ),
    DOCUMENT(
        displayNameRes = R.string.content_document,
        badgeColor = MediaDocument,
        icon = Icons.Rounded.Description
    ),
    LINK(
        displayNameRes = R.string.content_link,
        badgeColor = MediaLink,
        icon = Icons.Rounded.Link
    ),
    TEXT(
        displayNameRes = R.string.content_text,
        badgeColor = MediaText,
        icon = Icons.Rounded.Notes
    ),
    AUDIO(
        displayNameRes = R.string.content_audio,
        badgeColor = MediaAudio,
        icon = Icons.Rounded.Audiotrack
    ),
    FILE(
        displayNameRes = R.string.content_file,
        badgeColor = MediaFile,
        icon = Icons.Rounded.InsertDriveFile
    );

    companion object {
        fun fromName(name: String?): ContentType {
            if (name.isNullOrBlank()) return LINK
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LINK
        }
    }
}
