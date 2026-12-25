package com.droply.app.ui.screens.search

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.domain.model.SourcePlatform
import com.droply.app.ui.components.DropCard
import com.droply.app.ui.components.MoveToFolderSheet
import com.droply.app.ui.components.ReminderPickerSheet
import com.droply.app.ui.components.RenameDropDialog
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    repository: DropRepository,
    directLinkOpen: Boolean,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf<SourcePlatform?>(null) }
    var selectedType by remember { mutableStateOf<ContentType?>(null) }
    var selectedCollectionId by remember { mutableStateOf<String?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val ftsResults by remember(query) { repository.searchFullText(query) }
        .collectAsState(initial = emptyList())
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val allVisible by repository.observeVisibleDrops().collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val collectionNameMap = remember(collections) { collections.associate { it.id to it.name } }
    val allTags = remember(allVisible) {
        allVisible.flatMap { it.tags }.distinct().sorted()
    }

    val filtered = remember(ftsResults, selectedPlatform, selectedType, selectedCollectionId, selectedTag) {
        ftsResults.filter { item ->
            (selectedPlatform == null || item.sourcePlatform == selectedPlatform) &&
                (selectedType == null || item.contentType == selectedType) &&
                (selectedCollectionId == null || item.collectionId == selectedCollectionId) &&
                (selectedTag == null || selectedTag in item.tags)
        }
    }

    var renameTarget by remember { mutableStateOf<DropItem?>(null) }
    var moveTarget by remember { mutableStateOf<DropItem?>(null) }
    var reminderTarget by remember { mutableStateOf<DropItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Search Bar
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(DroplyRadii.Pill),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DroplyThemeDefaults.colors.surface1,
                    unfocusedContainerColor = DroplyThemeDefaults.colors.surface1,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = DroplyThemeDefaults.colors.border
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = DroplySpacing.Sm)
            )
        }

        // Platform chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = DroplySpacing.Lg),
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            items(SourcePlatform.entries) { platform ->
                val selected = selectedPlatform == platform
                FilterChip(
                    selected = selected,
                    onClick = { selectedPlatform = if (selected) null else platform },
                    label = { Text(stringResource(platform.displayNameRes)) },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = platform.brandColor,
                        selectedLabelColor = androidx.compose.ui.graphics.Color.White
                    )
                )
            }
        }

        // Content Type chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = DroplySpacing.Lg),
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            items(ContentType.entries) { type ->
                val selected = selectedType == type
                FilterChip(
                    selected = selected,
                    onClick = { selectedType = if (selected) null else type },
                    label = { Text(stringResource(type.displayNameRes)) },
                    shape = RoundedCornerShape(DroplyRadii.Pill),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = type.badgeColor,
                        selectedLabelColor = androidx.compose.ui.graphics.Color.White
                    )
                )
            }
        }

        // Collection chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = DroplySpacing.Lg),
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            items(collections.filter { !it.isVaultLocked }, key = { it.id }) { folder ->
                val selected = selectedCollectionId == folder.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedCollectionId = if (selected) null else folder.id },
                    label = { Text(folder.name) },
                    shape = RoundedCornerShape(DroplyRadii.Pill)
                )
            }
            if (allTags.isNotEmpty()) {
                items(allTags) { tag ->
                    val selected = selectedTag == tag
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTag = if (selected) null else tag },
                        label = { Text("#$tag") },
                        shape = RoundedCornerShape(DroplyRadii.Pill)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DroplySpacing.Xs))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(DroplySpacing.Xl),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isBlank() && selectedPlatform == null && selectedType == null) {
                        stringResource(R.string.search_prompt_start)
                    } else {
                        stringResource(R.string.no_results_title)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(DroplySpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                items(filtered, key = { it.id }) { item ->
                    DropCard(
                        item = item,
                        collectionName = collectionNameMap[item.collectionId].orEmpty(),
                        compactList = true,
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
