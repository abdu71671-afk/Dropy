package com.droply.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.droply.app.R
import com.droply.app.domain.classifier.SourcePlatformDetector
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.io.File
import java.util.Locale

@Composable
fun DropCard(
    item: DropItem,
    collectionName: String,
    compactList: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenLink: () -> Unit,
    onOpenDetails: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemindLater: () -> Unit,
    onMoveVault: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    }

    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        DroplyThemeDefaults.colors.surface1
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DroplyRadii.Card))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = containerColor,
        border = borderStroke
    ) {
        if (compactList) {
            CompactDropRow(
                item = item,
                collectionName = collectionName,
                isSelectionMode = isSelectionMode,
                isSelected = isSelected,
                menuExpanded = menuExpanded,
                onMenuToggle = { menuExpanded = it },
                onOpenLink = onOpenLink,
                onOpenDetails = onOpenDetails,
                onRename = onRename,
                onMoveFolder = onMoveFolder,
                onTogglePin = onTogglePin,
                onToggleFavorite = onToggleFavorite,
                onRemindLater = onRemindLater,
                onMoveVault = onMoveVault,
                onDelete = onDelete
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    CardVisualHeader(item = item)

                    DualSourceBadge(
                        platform = item.sourcePlatform,
                        contentType = item.contentType,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(DroplySpacing.Sm)
                    )

                    if (isSelectionMode) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(DroplySpacing.Sm)
                                .size(24.dp)
                                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                        )
                    } else if (item.isFavorite || item.isPinned) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(DroplySpacing.Sm),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (item.isPinned) {
                                StatusMiniIcon(
                                    icon = Icons.Rounded.PushPin,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (item.isFavorite) {
                                StatusMiniIcon(
                                    icon = Icons.Rounded.Favorite,
                                    tint = Color(0xFFD64545)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = DroplySpacing.Md,
                            end = DroplySpacing.Xs,
                            top = DroplySpacing.Sm,
                            bottom = DroplySpacing.Sm
                        ),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 4.dp)
                        )

                        if (!isSelectionMode) {
                            DropOverflowMenuButton(
                                item = item,
                                expanded = menuExpanded,
                                onToggle = { menuExpanded = it },
                                onOpenLink = onOpenLink,
                                onOpenDetails = onOpenDetails,
                                onRename = onRename,
                                onMoveFolder = onMoveFolder,
                                onTogglePin = onTogglePin,
                                onToggleFavorite = onToggleFavorite,
                                onRemindLater = onRemindLater,
                                onMoveVault = onMoveVault,
                                onDelete = onDelete
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = DroplySpacing.Sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = DroplyThemeDefaults.colors.surface2
                        ) {
                            Text(
                                text = collectionName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        OfflineStatusPill(item = item)

                        if (item.reminderAt != null) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = stringResource(R.string.status_reminder_set),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDropRow(
    item: DropItem,
    collectionName: String,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    menuExpanded: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onOpenLink: () -> Unit,
    onOpenDetails: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemindLater: () -> Unit,
    onMoveVault: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DroplySpacing.Sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(DroplyRadii.Sm))
                .background(item.contentType.badgeColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            val imageModel = item.thumbnailPath ?: item.localFilePath?.takeIf {
                item.contentType == ContentType.PHOTO
            }
            if (!imageModel.isNullOrBlank()) {
                AsyncImage(
                    model = if (imageModel.startsWith("/")) File(imageModel) else imageModel,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = item.contentType.icon,
                    contentDescription = null,
                    tint = item.contentType.badgeColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(DroplySpacing.Md))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DualSourceBadge(platform = item.sourcePlatform, contentType = item.contentType)
                Text(
                    text = collectionName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfflineStatusPill(item = item)
                if (item.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFD64545),
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (item.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        if (isSelectionMode) {
            Icon(
                imageVector = if (isSelected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .padding(end = DroplySpacing.Sm)
                    .size(24.dp)
            )
        } else {
            DropOverflowMenuButton(
                item = item,
                expanded = menuExpanded,
                onToggle = onMenuToggle,
                onOpenLink = onOpenLink,
                onOpenDetails = onOpenDetails,
                onRename = onRename,
                onMoveFolder = onMoveFolder,
                onTogglePin = onTogglePin,
                onToggleFavorite = onToggleFavorite,
                onRemindLater = onRemindLater,
                onMoveVault = onMoveVault,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun CardVisualHeader(item: DropItem) {
    val imageModel = item.thumbnailPath ?: item.localFilePath?.takeIf {
        item.contentType == ContentType.PHOTO
    }

    when (item.contentType) {
        ContentType.PHOTO, ContentType.VIDEO -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (item.contentType == ContentType.VIDEO) 16f / 10f else 4f / 3f)
                    .background(item.sourcePlatform.brandColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (!imageModel.isNullOrBlank()) {
                    AsyncImage(
                        model = if (imageModel.startsWith("/")) File(imageModel) else imageModel,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = item.contentType.icon,
                        contentDescription = null,
                        tint = item.contentType.badgeColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(40.dp)
                    )
                }
                if (item.contentType == ContentType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        ContentType.PDF, ContentType.DOCUMENT, ContentType.FILE, ContentType.AUDIO -> {
            val extLabel = item.originalTitle.substringAfterLast(".", "").uppercase(Locale.US)
                .takeIf { it.isNotEmpty() && it != item.originalTitle.uppercase(Locale.US) }
                ?: item.contentType.name
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(item.contentType.badgeColor.copy(alpha = 0.10f))
                    .padding(top = 46.dp, bottom = DroplySpacing.Md, start = DroplySpacing.Md, end = DroplySpacing.Md),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                ) {
                    Icon(
                        imageVector = if (item.contentType == ContentType.PDF) {
                            Icons.Rounded.Description
                        } else {
                            item.contentType.icon
                        },
                        contentDescription = null,
                        tint = item.contentType.badgeColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = extLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = item.contentType.badgeColor
                        )
                        if (item.fileSizeBytes > 0L) {
                            Text(
                                text = formatFileSize(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        ContentType.LINK -> {
            val host = item.url?.let { SourcePlatformDetector.extractHost(it) } ?: ""
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DroplyThemeDefaults.colors.surface2)
                    .padding(top = 46.dp, bottom = DroplySpacing.Md, start = DroplySpacing.Md, end = DroplySpacing.Md),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = host.ifEmpty { item.url.orEmpty() },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ContentType.TEXT -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f))
                    .padding(top = 46.dp, bottom = DroplySpacing.Md, start = DroplySpacing.Md, end = DroplySpacing.Md)
            ) {
                Text(
                    text = item.textContent.orEmpty().ifBlank { item.title },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OfflineStatusPill(item: DropItem) {
    val isOfflineReady = !item.localFilePath.isNullOrBlank() ||
        !item.archivedReadableText.isNullOrBlank() ||
        item.contentType == ContentType.TEXT

    val pillColor = if (isOfflineReady) {
        DroplyThemeDefaults.colors.success.copy(alpha = 0.14f)
    } else {
        DroplyThemeDefaults.colors.warning.copy(alpha = 0.14f)
    }
    val textColor = if (isOfflineReady) {
        DroplyThemeDefaults.colors.success
    } else {
        DroplyThemeDefaults.colors.warning
    }

    Surface(
        shape = RoundedCornerShape(DroplyRadii.Pill),
        color = pillColor
    ) {
        Text(
            text = stringResource(
                if (isOfflineReady) R.string.status_offline_ready else R.string.status_pending_archive
            ),
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun StatusMiniIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(DroplyThemeDefaults.colors.surface1.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun DropOverflowMenuButton(
    item: DropItem,
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenLink: () -> Unit,
    onOpenDetails: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemindLater: () -> Unit,
    onMoveVault: () -> Unit,
    onDelete: () -> Unit
) {
    Box {
        IconButton(
            onClick = { onToggle(true) },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.card_more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onToggle(false) }
        ) {
            if (!item.url.isNullOrBlank()) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_open_link)) },
                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                    onClick = {
                        onToggle(false)
                        onOpenLink()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_details_reader)) },
                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onOpenDetails()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_rename)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onRename()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_move_folder)) },
                leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onMoveFolder()
                }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (item.isPinned) R.string.menu_unpin else R.string.menu_pin
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (item.isFavorite) R.string.menu_unfavorite else R.string.menu_favorite
                        )
                    )
                },
                leadingIcon = {
                    Icon(
                        if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null
                    )
                },
                onClick = {
                    onToggle(false)
                    onToggleFavorite()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_remind_later)) },
                leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onRemindLater()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_move_vault)) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                onClick = {
                    onToggle(false)
                    onMoveVault()
                }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.menu_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    onToggle(false)
                    onDelete()
                }
            )
        }
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
