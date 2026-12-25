package com.droply.app.ui.screens.collections

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.components.DropCard
import com.droply.app.ui.components.MoveToFolderSheet
import com.droply.app.ui.components.ReminderPickerSheet
import com.droply.app.ui.components.RenameDropDialog
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import kotlinx.coroutines.launch

private val warmFolderColors = listOf(
    "#C85A32",
    "#1E5C5E",
    "#D9822B",
    "#B83B32",
    "#2C638B",
    "#247A52",
    "#7A4B8C",
    "#8B6232"
)

private val folderIconOptions = listOf(
    "folder", "videocam", "link", "image", "description", "notes", "star", "bookmark"
)

@Composable
fun CollectionsScreen(
    repository: DropRepository,
    onOpenCollection: (String) -> Unit,
    onOpenVault: () -> Unit = {}
) {
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val countsMap by repository.observeCollectionCounts().collectAsState(initial = emptyMap())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingFolder by remember { mutableStateOf<CollectionFolder?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CollectionFolder?>(null) }
    val vaultLockedMsg = stringResource(R.string.collections_vault_locked_info)

    val regularFolders = collections.filter { !it.isVaultLocked }
    val vaultFolder = collections.firstOrNull { it.isVaultLocked }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(DroplyRadii.Card)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.collections_add))
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = DroplySpacing.Lg,
                end = DroplySpacing.Lg,
                top = DroplySpacing.Md,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm),
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier.padding(bottom = DroplySpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    Text(
                        text = stringResource(R.string.collections_shell_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.collections_shell_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(regularFolders, key = { it.id }) { folder ->
                FolderGridCard(
                    folder = folder,
                    itemCount = countsMap[folder.id] ?: 0,
                    onClick = { onOpenCollection(folder.id) },
                    onEdit = { editingFolder = folder },
                    onTogglePin = { scope.launch { repository.toggleCollectionPinned(folder) } },
                    onDelete = { deleteTarget = folder }
                )
            }

            if (vaultFolder != null) {
                item(span = { GridItemSpan(2) }) {
                    Spacer(modifier = Modifier.height(DroplySpacing.Xs))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DroplyRadii.Card))
                            .clickable { onOpenVault() },
                        shape = RoundedCornerShape(DroplyRadii.Card),
                        color = Color(0xFF1E5C5E)
                    ) {
                        Row(
                            modifier = Modifier.padding(DroplySpacing.Lg),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(DroplyRadii.Sm))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = vaultFolder.name,
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(DroplySpacing.Md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = vaultFolder.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.collections_vault_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(DroplyRadii.Pill),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = stringResource(R.string.collections_vault_badge),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        FolderEditorDialog(
            initialName = "",
            initialIcon = "folder",
            initialColor = warmFolderColors.first(),
            titleRes = R.string.collections_add,
            onDismiss = { showCreateDialog = false },
            onSave = { name, icon, color ->
                scope.launch {
                    repository.createCollection(name = name, iconName = icon, colorHex = color)
                    showCreateDialog = false
                }
            }
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialName = folder.name,
            initialIcon = folder.iconName,
            initialColor = folder.colorHex,
            titleRes = R.string.collections_edit,
            onDismiss = { editingFolder = null },
            onSave = { name, icon, color ->
                scope.launch {
                    repository.updateCollection(folder, name, icon, color)
                    editingFolder = null
                }
            }
        )
    }

    deleteTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(folder.name) },
            text = { Text(stringResource(R.string.collections_delete_confirm)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        scope.launch {
                            repository.deleteCollectionSafely(folder.id)
                            deleteTarget = null
                        }
                    }
                ) {
                    Text(stringResource(R.string.dialog_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun FolderGridCard(
    folder: CollectionFolder,
    itemCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = parseFolderColor(folder.colorHex, MaterialTheme.colorScheme.primary)
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DroplyRadii.Card))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier.padding(DroplySpacing.Md),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(DroplyRadii.Sm))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mapFolderIcon(folder.iconName),
                            contentDescription = folder.name,
                            tint = accent
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (folder.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.card_more_options),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.collections_edit)) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onEdit()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (folder.isPinned) R.string.menu_unpin else R.string.menu_pin
                                            )
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onTogglePin()
                                    }
                                )
                                if (!folder.isSystemDefault) {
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
                                            menuOpen = false
                                            onDelete()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.collections_items_count, itemCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FolderEditorDialog(
    initialName: String,
    initialIcon: String,
    initialColor: String,
    titleRes: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedIcon by remember { mutableStateOf(initialIcon) }
    var selectedColor by remember { mutableStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.new_folder_name_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.collections_icon_label),
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                    rowItems(folderIconOptions) { iconKey ->
                        val active = selectedIcon == iconKey
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(DroplyRadii.Sm))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        DroplyThemeDefaults.colors.surface2
                                    }
                                )
                                .clickable { selectedIcon = iconKey },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = mapFolderIcon(iconKey),
                                contentDescription = iconKey,
                                tint = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.collections_color_label),
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)) {
                    rowItems(warmFolderColors) { hex ->
                        val color = parseFolderColor(hex, MaterialTheme.colorScheme.primary)
                        val active = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (active) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), selectedIcon, selectedColor) },
                enabled = name.isNotBlank()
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
fun CollectionDetailScreen(
    collectionId: String,
    repository: DropRepository,
    directLinkOpen: Boolean,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val items by repository.observeDropsByCollection(collectionId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val folder = collections.firstOrNull { it.id == collectionId }
    var renameTarget by remember { mutableStateOf<DropItem?>(null) }
    var moveTarget by remember { mutableStateOf<DropItem?>(null) }
    var reminderTarget by remember { mutableStateOf<DropItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.detail_back)
                )
            }
            Text(
                text = folder?.name.orEmpty(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.collections_items_count, items.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = DroplySpacing.Md)
            )
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.collections_empty_folder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(DroplySpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm),
                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                items(items, key = { it.id }) { item ->
                    DropCard(
                        item = item,
                        collectionName = folder?.name.orEmpty(),
                        compactList = false,
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = {
                            val isLink = (item.contentType == ContentType.LINK ||
                                item.contentType == ContentType.VIDEO) && !item.url.isNullOrBlank()
                            if (directLinkOpen && isLink) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            } else {
                                onOpenDetail(item.id)
                            }
                        },
                        onLongClick = { onOpenDetail(item.id) },
                        onOpenLink = {
                            item.url?.let { url ->
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        },
                        onOpenDetails = { onOpenDetail(item.id) },
                        onRename = { renameTarget = item },
                        onMoveFolder = { moveTarget = item },
                        onTogglePin = { scope.launch { repository.togglePinned(item) } },
                        onToggleFavorite = { scope.launch { repository.toggleFavorite(item) } },
                        onRemindLater = { reminderTarget = item },
                        onMoveVault = { scope.launch { repository.moveDropToVault(item.id) } },
                        onDelete = { scope.launch { repository.softDeleteDrop(item.id) } }
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameDropDialog(
            currentTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                scope.launch { repository.renameDrop(target.id, newTitle) }
                renameTarget = null
            }
        )
    }
    moveTarget?.let { target ->
        MoveToFolderSheet(
            collections = collections,
            onDismiss = { moveTarget = null },
            onSelectCollection = { colId ->
                scope.launch { repository.moveDropToCollection(target.id, colId) }
                moveTarget = null
            },
            onCreateAndMove = { name ->
                scope.launch {
                    repository.createCollection(name).onSuccess { created ->
                        repository.moveDropToCollection(target.id, created.id)
                    }
                }
                moveTarget = null
            }
        )
    }
    reminderTarget?.let { target ->
        ReminderPickerSheet(
            hasReminder = target.reminderAt != null,
            onDismiss = { reminderTarget = null },
            onSelectReminder = { ts ->
                scope.launch { repository.setReminder(target.id, ts) }
                reminderTarget = null
            }
        )
    }
}

private fun mapFolderIcon(iconName: String): ImageVector = when (iconName.lowercase()) {
    "videocam" -> Icons.Rounded.Videocam
    "link" -> Icons.Rounded.Link
    "image" -> Icons.Rounded.Image
    "description" -> Icons.Rounded.Description
    "notes" -> Icons.Rounded.Notes
    "inbox" -> Icons.Rounded.Inbox
    "lock" -> Icons.Rounded.Lock
    "star" -> Icons.Rounded.Star
    "bookmark" -> Icons.Rounded.Bookmark
    else -> Icons.Rounded.Folder
}

private fun parseFolderColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
