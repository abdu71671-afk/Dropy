package com.droply.app.ui.share
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.droply.app.DroplyApplication
import com.droply.app.R
import com.droply.app.data.local.prefs.UserPreferences
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.DropItem
import com.droply.app.domain.model.ThemeMode
import com.droply.app.ui.components.DualSourceBadge
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyTheme
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DroplyApplication

        setContent {
            val userPrefs by app.preferencesRepository.preferences.collectAsState(
                initial = UserPreferences()
            )
            val collections by app.dropRepository.observeCollections().collectAsState(
                initial = emptyList()
            )
            val useDarkTheme = when (userPrefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val layoutDirection = if (userPrefs.languageCode.startsWith("en", ignoreCase = true)) {
                LayoutDirection.Ltr
            } else {
                LayoutDirection.Rtl
            }

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                DroplyTheme(darkTheme = useDarkTheme) {
                    SharePillContent(
                        app = app,
                        collections = collections,
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    @Composable
    private fun SharePillContent(
        app: DroplyApplication,
        collections: List<CollectionFolder>,
        onDismiss: () -> Unit
    ) {
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current
        var savedItems by remember { mutableStateOf<List<DropItem>>(emptyList()) }
        var duplicateItem by remember { mutableStateOf<DropItem?>(null) }
        var showRename by remember { mutableStateOf(false) }
        var showFolders by remember { mutableStateOf(false) }
        var userInteracted by remember { mutableStateOf(false) }
        var renameText by remember { mutableStateOf("") }
        var newFolderText by remember { mutableStateOf("") }
        var showNewFolderInput by remember { mutableStateOf(false) }
        var activeFolderName by remember { mutableStateOf("") }

        LaunchedEffect(Unit) {
            app.ingestShareUseCase.ingest(intent).onSuccess { result ->
                if (result.duplicateFound && result.duplicateItem != null) {
                    duplicateItem = result.duplicateItem
                } else {
                    savedItems = result.savedItems
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    renameText = result.savedItems.firstOrNull()?.title.orEmpty()
                }
            }
        }

        val currentPrimary = savedItems.firstOrNull() ?: duplicateItem
        LaunchedEffect(currentPrimary, collections) {
            val colId = currentPrimary?.collectionId
            activeFolderName = collections.firstOrNull { it.id == colId }?.name.orEmpty()
        }

        // Auto-dismiss after 4s ONLY if the user has NOT interacted with the pill
        LaunchedEffect(savedItems.isNotEmpty(), userInteracted) {
            if (savedItems.isNotEmpty() && !userInteracted) {
                delay(4_000L)
                if (!userInteracted) onDismiss()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(DroplySpacing.Md)
                    .clickable { userInteracted = true },
                shape = RoundedCornerShape(DroplyRadii.Sheet),
                color = DroplyThemeDefaults.colors.surface1,
                border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(DroplySpacing.Lg),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.droply_brand_logo),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(DroplyRadii.Xs))
                            )
                            Icon(
                                imageVector = if (duplicateItem != null) {
                                    Icons.Rounded.Warning
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (duplicateItem != null) {
                                    DroplyThemeDefaults.colors.warning
                                } else {
                                    DroplyThemeDefaults.colors.success
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    duplicateItem != null -> stringResource(R.string.share_pill_duplicate)
                                    savedItems.size > 1 -> stringResource(R.string.share_pill_saved_multiple, savedItems.size)
                                    else -> stringResource(R.string.share_pill_saved)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.preview_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Preview row
                    currentPrimary?.let { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                                ) {
                                    DualSourceBadge(
                                        platform = item.sourcePlatform,
                                        contentType = item.contentType
                                    )
                                    if (activeFolderName.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(DroplyRadii.Pill),
                                            color = DroplyThemeDefaults.colors.surface2
                                        ) {
                                            Text(
                                                text = stringResource(R.string.share_pill_folder_prefix, activeFolderName),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val thumb = item.thumbnailPath ?: item.localFilePath
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(DroplyRadii.Sm))
                                    .background(item.contentType.badgeColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!thumb.isNullOrBlank() && item.contentType.name == "PHOTO") {
                                    AsyncImage(
                                        model = File(thumb),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = item.contentType.icon,
                                        contentDescription = null,
                                        tint = item.contentType.badgeColor
                                    )
                                }
                            }
                        }
                    }

                    // Duplicate save-copy button
                    if (duplicateItem != null) {
                        Button(
                            onClick = {
                                userInteracted = true
                                scope.launch {
                                    app.ingestShareUseCase.ingest(intent, allowDuplicate = true)
                                        .onSuccess { res ->
                                            duplicateItem = null
                                            savedItems = res.savedItems
                                            renameText = res.savedItems.firstOrNull()?.title.orEmpty()
                                        }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.share_pill_save_copy))
                        }
                    }

                    // Inline Rename field
                    AnimatedVisibility(visible = showRename && currentPrimary != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                        ) {
                            OutlinedTextField(
                                value = renameText,
                                onValueChange = {
                                    userInteracted = true
                                    renameText = it
                                },
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.rename_hint)) },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val targetId = savedItems.firstOrNull()?.id ?: duplicateItem?.id
                                    if (targetId != null && renameText.isNotBlank()) {
                                        scope.launch {
                                            app.dropRepository.renameDrop(targetId, renameText.trim())
                                            savedItems = savedItems.mapIndexed { idx, item ->
                                                if (idx == 0) item.copy(title = renameText.trim()) else item
                                            }
                                            showRename = false
                                        }
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.dialog_save))
                            }
                        }
                    }

                    // Inline Folder Picker
                    AnimatedVisibility(visible = showFolders && currentPrimary != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(collections.filter { !it.isVaultLocked }, key = { it.id }) { folder ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(DroplyRadii.Pill))
                                            .clickable {
                                                userInteracted = true
                                                val ids = savedItems.map { it.id }.ifEmpty {
                                                    listOfNotNull(duplicateItem?.id)
                                                }
                                                scope.launch {
                                                    app.dropRepository.moveDropsToCollection(ids, folder.id)
                                                    activeFolderName = folder.name
                                                    showFolders = false
                                                }
                                            },
                                        shape = RoundedCornerShape(DroplyRadii.Pill),
                                        color = DroplyThemeDefaults.colors.surface2
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(DroplyRadii.Pill))
                                            .clickable {
                                                userInteracted = true
                                                showNewFolderInput = true
                                            },
                                        shape = RoundedCornerShape(DroplyRadii.Pill),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.share_pill_new_folder),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            if (showNewFolderInput) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                                ) {
                                    OutlinedTextField(
                                        value = newFolderText,
                                        onValueChange = { newFolderText = it },
                                        singleLine = true,
                                        placeholder = { Text(stringResource(R.string.new_folder_name_hint)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val name = newFolderText.trim()
                                            if (name.isNotEmpty()) {
                                                val ids = savedItems.map { it.id }.ifEmpty {
                                                    listOfNotNull(duplicateItem?.id)
                                                }
                                                scope.launch {
                                                    app.dropRepository.createCollection(name).onSuccess { folder ->
                                                        app.dropRepository.moveDropsToCollection(ids, folder.id)
                                                        activeFolderName = folder.name
                                                        newFolderText = ""
                                                        showNewFolderInput = false
                                                        showFolders = false
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Text(stringResource(R.string.dialog_save))
                                    }
                                }
                            }
                        }
                    }

                    // 3 Interactive Action Buttons
                    if (savedItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    userInteracted = true
                                    showRename = !showRename
                                    showFolders = false
                                },
                                shape = RoundedCornerShape(DroplyRadii.Pill),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.share_pill_rename),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    userInteracted = true
                                    showFolders = !showFolders
                                    showRename = false
                                },
                                shape = RoundedCornerShape(DroplyRadii.Pill),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1.1f)
                            ) {
                                Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.share_pill_move),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    userInteracted = true
                                    val ids = savedItems.map { it.id }
                                    scope.launch {
                                        ids.forEach { id -> app.dropRepository.moveDropToVault(id) }
                                        onDismiss()
                                    }
                                },
                                shape = RoundedCornerShape(DroplyRadii.Pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.share_pill_vault),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
