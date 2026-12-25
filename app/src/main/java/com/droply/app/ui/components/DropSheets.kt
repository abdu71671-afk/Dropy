package com.droply.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.droply.app.R
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.io.File
import java.util.Calendar

@Composable
fun RenameDropDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(currentTitle) { mutableStateOf(currentTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.rename_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@Composable
fun AddTagDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var tag by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_tag_title)) },
        text = {
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it },
                singleLine = true,
                label = { Text(stringResource(R.string.add_tag_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tag.trim()) },
                enabled = tag.isNotBlank()
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@Composable
fun MoveToFolderSheet(
    collections: List<CollectionFolder>,
    onDismiss: () -> Unit,
    onSelectCollection: (String) -> Unit,
    onCreateAndMove: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newFolderName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DroplyThemeDefaults.colors.surface1,
        shape = RoundedCornerShape(topStart = DroplyRadii.Sheet, topEnd = DroplyRadii.Sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Lg)
                .padding(bottom = DroplySpacing.Xxl),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Text(
                text = stringResource(R.string.move_folder_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.new_folder_name_hint)) },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = newFolderName.trim()
                        if (trimmed.isNotEmpty()) onCreateAndMove(trimmed)
                    },
                    enabled = newFolderName.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = DroplySpacing.Xs))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
            ) {
                items(collections, key = { it.id }) { folder ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DroplyRadii.Md))
                            .clickable { onSelectCollection(folder.id) },
                        shape = RoundedCornerShape(DroplyRadii.Md),
                        color = if (folder.isVaultLocked) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                        } else {
                            DroplyThemeDefaults.colors.surface2
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(DroplySpacing.Md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (folder.isVaultLocked) {
                                    Icons.Rounded.Lock
                                } else {
                                    Icons.Rounded.Folder
                                },
                                contentDescription = null,
                                tint = if (folder.isVaultLocked) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Spacer(modifier = Modifier.width(DroplySpacing.Md))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderPickerSheet(
    hasReminder: Boolean,
    onDismiss: () -> Unit,
    onSelectReminder: (Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DroplyThemeDefaults.colors.surface1,
        shape = RoundedCornerShape(topStart = DroplyRadii.Sheet, topEnd = DroplyRadii.Sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Lg)
                .padding(bottom = DroplySpacing.Xxl),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Text(
                text = stringResource(R.string.reminder_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            ReminderOptionRow(
                label = stringResource(R.string.reminder_1h),
                onClick = { onSelectReminder(System.currentTimeMillis() + 3_600_000L) }
            )
            ReminderOptionRow(
                label = stringResource(R.string.reminder_3h),
                onClick = { onSelectReminder(System.currentTimeMillis() + 10_800_000L) }
            )
            ReminderOptionRow(
                label = stringResource(R.string.reminder_tomorrow),
                onClick = {
                    val cal = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                    }
                    onSelectReminder(cal.timeInMillis)
                }
            )
            if (hasReminder) {
                OutlinedButton(
                    onClick = { onSelectReminder(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.reminder_clear))
                }
            }
        }
    }
}

@Composable
private fun ReminderOptionRow(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DroplyRadii.Md))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DroplyRadii.Md),
        color = DroplyThemeDefaults.colors.surface2
    ) {
        Row(
            modifier = Modifier.padding(DroplySpacing.Md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(DroplySpacing.Md))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemPreviewSheet(
    item: DropItem,
    collectionName: String,
    onDismiss: () -> Unit,
    onOpenLink: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DroplyThemeDefaults.colors.surface1,
        shape = RoundedCornerShape(topStart = DroplyRadii.Sheet, topEnd = DroplyRadii.Sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Lg)
                .padding(bottom = DroplySpacing.Xxl),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
        ) {
            DualSourceBadge(
                platform = item.sourcePlatform,
                contentType = item.contentType,
                showLabels = true
            )

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    color = DroplyThemeDefaults.colors.surface2
                ) {
                    Text(
                        text = collectionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (item.fileSizeBytes > 0L) {
                    Text(
                        text = "${stringResource(R.string.preview_size_label)}: ${formatFileSize(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val imageModel = item.thumbnailPath ?: item.localFilePath?.takeIf {
                item.contentType == ContentType.PHOTO
            }
            if (!imageModel.isNullOrBlank()) {
                AsyncImage(
                    model = if (imageModel.startsWith("/")) File(imageModel) else imageModel,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(DroplyRadii.Card))
                )
            }

            if (!item.url.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(DroplyRadii.Md),
                    color = DroplyThemeDefaults.colors.surface2,
                    border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(DroplySpacing.Md)
                    )
                }
            }

            if (!item.textContent.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(DroplyRadii.Md),
                    color = DroplyThemeDefaults.colors.surface2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.textContent,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(DroplySpacing.Md)
                    )
                }
            }

            if (!item.localFilePath.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.preview_saved_offline),
                    style = MaterialTheme.typography.bodySmall,
                    color = DroplyThemeDefaults.colors.success,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (item.tags.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.preview_tags_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    item.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                if (!item.url.isNullOrBlank()) {
                    Button(
                        onClick = onOpenLink,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.preview_open_external))
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = if (!item.url.isNullOrBlank()) Modifier else Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.preview_close))
                }
            }
        }
    }
}
