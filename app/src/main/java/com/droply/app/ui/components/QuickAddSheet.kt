package com.droply.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.domain.classifier.ContentTypeClassifier
import com.droply.app.domain.classifier.SourcePlatformDetector
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults

@Composable
fun QuickAddSheet(
    onDismiss: () -> Unit,
    onAddLink: (url: String, customTitle: String) -> Unit,
    onAddNote: (title: String, body: String) -> Unit,
    onPickLocalFile: (Uri) -> Unit,
    onCreateFolder: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    var urlInput by remember { mutableStateOf("") }
    var linkTitle by remember { mutableStateOf("") }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var folderName by remember { mutableStateOf("") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickLocalFile(uri)
        }
    }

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
            Text(
                text = stringResource(R.string.quick_add_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
            ) {
                QuickAddModeTab(
                    label = stringResource(R.string.quick_add_tab_link),
                    icon = Icons.Rounded.Link,
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                QuickAddModeTab(
                    label = stringResource(R.string.quick_add_tab_note),
                    icon = Icons.Rounded.Notes,
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                QuickAddModeTab(
                    label = stringResource(R.string.quick_add_tab_file),
                    icon = Icons.Rounded.UploadFile,
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
                QuickAddModeTab(
                    label = stringResource(R.string.quick_add_tab_folder),
                    icon = Icons.Rounded.CreateNewFolder,
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.weight(1f)
                )
            }

            when (selectedTab) {
                0 -> {
                    val trimmedUrl = urlInput.trim()
                    val previewUrl = if (trimmedUrl.isNotEmpty() &&
                        !trimmedUrl.startsWith("http://", ignoreCase = true) &&
                        !trimmedUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        "https://$trimmedUrl"
                    } else {
                        trimmedUrl
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.quick_add_url_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkTitle,
                        onValueChange = { linkTitle = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.quick_add_title_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (trimmedUrl.isNotEmpty()) {
                        val detectedPlatform = SourcePlatformDetector.detect(previewUrl)
                        val detectedType = ContentTypeClassifier.classify(
                            url = previewUrl,
                            platform = detectedPlatform
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(DroplyRadii.Md),
                            color = DroplyThemeDefaults.colors.surface2,
                            border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(DroplySpacing.Md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.quick_add_preview_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                DualSourceBadge(
                                    platform = detectedPlatform,
                                    contentType = detectedType,
                                    showLabels = true
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onAddLink(urlInput.trim(), linkTitle.trim()) },
                        enabled = urlInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.quick_add_save_link))
                    }
                }

                1 -> {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.quick_add_note_title_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        minLines = 4,
                        maxLines = 8,
                        label = { Text(stringResource(R.string.quick_add_note_body_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onAddNote(noteTitle.trim(), noteBody.trim()) },
                        enabled = noteBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.quick_add_save_note))
                    }
                }

                2 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DroplyRadii.Card))
                            .background(DroplyThemeDefaults.colors.surface2)
                            .padding(DroplySpacing.Lg),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.quick_add_pick_file_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.quick_add_pick_file_btn))
                    }
                }

                3 -> {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.quick_add_folder_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onCreateFolder(folderName.trim()) },
                        enabled = folderName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.quick_add_create_folder_btn))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(DroplyRadii.Md))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DroplyRadii.Md),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            DroplyThemeDefaults.colors.surface2
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = DroplySpacing.Sm, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}
