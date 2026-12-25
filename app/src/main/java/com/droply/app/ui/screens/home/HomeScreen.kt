package com.droply.app.ui.screens.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.domain.model.ViewMode
import com.droply.app.ui.components.AddTagDialog
import com.droply.app.ui.components.DropCard
import com.droply.app.ui.components.ItemPreviewSheet
import com.droply.app.ui.components.MoveToFolderSheet
import com.droply.app.ui.components.QuickAddSheet
import com.droply.app.ui.components.ReminderPickerSheet
import com.droply.app.ui.components.RenameDropDialog
import com.droply.app.ui.components.TimelineScrubber
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    languageCode: String = "ar",
    onOpenDetail: (String) -> Unit = {},
    onOpenDeepSearch: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var columnCount by remember { mutableIntStateOf(2) }
    var accumulatedZoom by remember { mutableFloatStateOf(1f) }
    val staggeredState = rememberLazyStaggeredGridState()
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showQuickAdd by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DropItem?>(null) }
    var moveTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var tagTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var reminderTarget by remember { mutableStateOf<DropItem?>(null) }
    var previewTarget by remember { mutableStateOf<DropItem?>(null) }

    val savedMessage = stringResource(R.string.snackbar_saved)
    val vaultMessage = stringResource(R.string.snackbar_moved_vault)
    val linkErrorMessage = stringResource(R.string.snackbar_link_error)
    val trashedSingleMessage = stringResource(R.string.snackbar_moved_trash)
    val undoLabel = stringResource(R.string.snackbar_undo)

    fun showUndoDeleteSnackbar(deletedIds: List<String>) {
        val message = if (deletedIds.size == 1) {
            trashedSingleMessage
        } else {
            context.getString(R.string.snackbar_moved_trash_plural, deletedIds.size)
        }
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreItems(deletedIds)
            }
        }
    }

    fun openExternalUrl(url: String) {
        val opened = openUrlSafely(context, url)
        if (!opened) {
            scope.launch {
                snackbarHostState.showSnackbar(linkErrorMessage)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (!state.isSelectionMode) {
                FloatingActionButton(
                    onClick = { showQuickAdd = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(DroplyRadii.Card)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.fab_quick_add)
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (state.isSelectionMode) {
                BulkSelectionTopBar(
                    selectedCount = state.selectedIds.size,
                    onClose = { viewModel.clearSelection() },
                    onMove = { moveTargetIds = state.selectedIds.toList() },
                    onTag = { tagTargetIds = state.selectedIds.toList() },
                    onFavorite = { viewModel.favoriteSelected() },
                    onDelete = {
                        viewModel.deleteItems(state.selectedIds.toList()) { deletedIds ->
                            showUndoDeleteSnackbar(deletedIds)
                        }
                    }
                )
            } else {
                HomeTopBar(
                    viewMode = state.viewMode,
                    sortOrder = state.sortOrder,
                    sortMenuExpanded = sortMenuExpanded,
                    onToggleViewMode = { viewModel.cycleViewMode(state.viewMode) },
                    onSortMenuToggle = { sortMenuExpanded = it },
                    onSortSelect = {
                        viewModel.onSortChange(it)
                        sortMenuExpanded = false
                    }
                )

                // Instant Search Bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = {
                        IconButton(onClick = onOpenDeepSearch) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search_deep_title))
                        }
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.search_clear)
                                )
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
                        .fillMaxWidth()
                        .padding(horizontal = DroplySpacing.Lg)
                )

                Spacer(modifier = Modifier.height(DroplySpacing.Sm))

                // Horizontal Filter Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = DroplySpacing.Lg),
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    items(HomeFilterChip.entries) { chip ->
                        FilterChip(
                            selected = state.activeFilter == chip,
                            onClick = { viewModel.onFilterChange(chip) },
                            label = {
                                Text(
                                    text = stringResource(chipLabelRes(chip)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = DroplyThemeDefaults.colors.surface1
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DroplySpacing.Sm))

            // Main content area
            when {
                state.allItemsCount == 0 -> {
                    EmptyHomeState(
                        onAddFirst = { showQuickAdd = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                state.filteredItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(DroplySpacing.Xl),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(DroplySpacing.Sm))
                        Text(
                            text = stringResource(R.string.no_results_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(DroplySpacing.Xs))
                        Text(
                            text = stringResource(R.string.no_results_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    val onCardClick: (DropItem) -> Unit = { item ->
                        if (state.isSelectionMode) {
                            viewModel.toggleSelection(item.id)
                        } else {
                            val isDirectLinkCandidate = (
                                item.contentType == ContentType.LINK ||
                                    item.contentType == ContentType.VIDEO
                                ) && !item.url.isNullOrBlank()
                            if (state.directLinkOpen && isDirectLinkCandidate) {
                                openExternalUrl(item.url.orEmpty())
                            } else {
                                onOpenDetail(item.id)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .animateContentSize(
                                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                            )
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    if (zoom != 1f) {
                                        accumulatedZoom *= zoom
                                        if (accumulatedZoom > 1.25f) {
                                            if (columnCount > 1) {
                                                columnCount -= 1
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            accumulatedZoom = 1f
                                        } else if (accumulatedZoom < 0.78f) {
                                            if (columnCount < 3) {
                                                columnCount += 1
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            accumulatedZoom = 1f
                                        }
                                    }
                                }
                            }
                    ) {
                    when (state.viewMode) {
                        ViewMode.MASONRY -> {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columnCount),
                                state = staggeredState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = DroplySpacing.Lg,
                                    end = DroplySpacing.Lg,
                                    bottom = 96.dp
                                ),
                                verticalItemSpacing = DroplySpacing.Sm,
                                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                            ) {
                                staggeredItems(state.filteredItems, key = { it.id }) { item ->
                                    DropCard(
                                        item = item,
                                        collectionName = state.collectionNameMap[item.collectionId].orEmpty(),
                                        compactList = false,
                                        isSelectionMode = state.isSelectionMode,
                                        isSelected = item.id in state.selectedIds,
                                        onClick = { onCardClick(item) },
                                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.toggleSelection(item.id) },
                                        onOpenLink = { item.url?.let(::openExternalUrl) },
                                        onOpenDetails = { onOpenDetail(item.id) },
                                        onRename = { renameTarget = item },
                                        onMoveFolder = { moveTargetIds = listOf(item.id) },
                                        onTogglePin = { viewModel.togglePinned(item) },
                                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                                        onRemindLater = { reminderTarget = item },
                                        onMoveVault = {
                                            viewModel.moveItemToVault(item.id) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(vaultMessage)
                                                }
                                            }
                                        },
                                        onDelete = {
                                            viewModel.deleteItems(listOf(item.id)) { deleted ->
                                                showUndoDeleteSnackbar(deleted)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        ViewMode.GRID -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columnCount),
                                state = gridState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = DroplySpacing.Lg,
                                    end = DroplySpacing.Lg,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm),
                                horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                            ) {
                                gridItems(state.filteredItems, key = { it.id }) { item ->
                                    DropCard(
                                        item = item,
                                        collectionName = state.collectionNameMap[item.collectionId].orEmpty(),
                                        compactList = false,
                                        isSelectionMode = state.isSelectionMode,
                                        isSelected = item.id in state.selectedIds,
                                        onClick = { onCardClick(item) },
                                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.toggleSelection(item.id) },
                                        onOpenLink = { item.url?.let(::openExternalUrl) },
                                        onOpenDetails = { onOpenDetail(item.id) },
                                        onRename = { renameTarget = item },
                                        onMoveFolder = { moveTargetIds = listOf(item.id) },
                                        onTogglePin = { viewModel.togglePinned(item) },
                                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                                        onRemindLater = { reminderTarget = item },
                                        onMoveVault = {
                                            viewModel.moveItemToVault(item.id) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(vaultMessage)
                                                }
                                            }
                                        },
                                        onDelete = {
                                            viewModel.deleteItems(listOf(item.id)) { deleted ->
                                                showUndoDeleteSnackbar(deleted)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        ViewMode.LIST -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = DroplySpacing.Lg,
                                    end = DroplySpacing.Lg,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                            ) {
                                items(state.filteredItems, key = { it.id }) { item ->
                                    DropCard(
                                        item = item,
                                        collectionName = state.collectionNameMap[item.collectionId].orEmpty(),
                                        compactList = true,
                                        isSelectionMode = state.isSelectionMode,
                                        isSelected = item.id in state.selectedIds,
                                        onClick = { onCardClick(item) },
                                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.toggleSelection(item.id) },
                                        onOpenLink = { item.url?.let(::openExternalUrl) },
                                        onOpenDetails = { onOpenDetail(item.id) },
                                        onRename = { renameTarget = item },
                                        onMoveFolder = { moveTargetIds = listOf(item.id) },
                                        onTogglePin = { viewModel.togglePinned(item) },
                                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                                        onRemindLater = { reminderTarget = item },
                                        onMoveVault = {
                                            viewModel.moveItemToVault(item.id) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(vaultMessage)
                                                }
                                            }
                                        },
                                        onDelete = {
                                            viewModel.deleteItems(listOf(item.id)) { deleted ->
                                                showUndoDeleteSnackbar(deleted)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    TimelineScrubber(
                        items = state.filteredItems,
                        languageCode = languageCode,
                        onJumpToIndex = { targetIdx ->
                            scope.launch {
                                when (state.viewMode) {
                                    ViewMode.MASONRY -> staggeredState.scrollToItem(targetIdx)
                                    ViewMode.GRID -> gridState.scrollToItem(targetIdx)
                                    ViewMode.LIST -> listState.scrollToItem(targetIdx)
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    }
                }
            }
        }
    }

    // Quick Add Sheet
    if (showQuickAdd) {
        QuickAddSheet(
            onDismiss = { showQuickAdd = false },
            onAddLink = { url, title ->
                viewModel.addLink(url, title) {
                    showQuickAdd = false
                    scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                }
            },
            onAddNote = { title, body ->
                viewModel.addNote(title, body) {
                    showQuickAdd = false
                    scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                }
            },
            onPickLocalFile = { uri ->
                viewModel.addLocalFile(uri) {
                    showQuickAdd = false
                    scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                }
            },
            onCreateFolder = { folderName ->
                viewModel.createFolder(folderName) {
                    showQuickAdd = false
                    scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        RenameDropDialog(
            currentTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                viewModel.renameItem(target.id, newTitle)
                renameTarget = null
            }
        )
    }

    // Move to Folder Sheet
    moveTargetIds?.let { ids ->
        MoveToFolderSheet(
            collections = state.collections,
            onDismiss = { moveTargetIds = null },
            onSelectCollection = { colId ->
                viewModel.moveItems(ids, colId)
                moveTargetIds = null
            },
            onCreateAndMove = { folderName ->
                viewModel.createFolderAndMove(ids, folderName)
                moveTargetIds = null
            }
        )
    }

    // Add Tag Dialog
    tagTargetIds?.let { ids ->
        AddTagDialog(
            onDismiss = { tagTargetIds = null },
            onConfirm = { tag ->
                viewModel.addTagToItems(ids, tag)
                tagTargetIds = null
            }
        )
    }

    // Reminder Picker Sheet
    reminderTarget?.let { target ->
        ReminderPickerSheet(
            hasReminder = target.reminderAt != null,
            onDismiss = { reminderTarget = null },
            onSelectReminder = { timestamp ->
                viewModel.setReminder(target.id, timestamp)
                reminderTarget = null
            }
        )
    }

    // Item Preview Sheet
    previewTarget?.let { target ->
        ItemPreviewSheet(
            item = target,
            collectionName = state.collectionNameMap[target.collectionId].orEmpty(),
            onDismiss = { previewTarget = null },
            onOpenLink = { target.url?.let(::openExternalUrl) }
        )
    }
}

@Composable
private fun HomeTopBar(
    viewMode: ViewMode,
    sortOrder: HomeSortOrder,
    sortMenuExpanded: Boolean,
    onToggleViewMode: () -> Unit,
    onSortMenuToggle: (Boolean) -> Unit,
    onSortSelect: (HomeSortOrder) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = DroplySpacing.Lg,
                end = DroplySpacing.Sm,
                top = DroplySpacing.Md,
                bottom = DroplySpacing.Sm
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Image(
                painter = painterResource(R.drawable.droply_brand_logo),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(DroplyRadii.Sm))
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleViewMode) {
                Icon(
                    imageVector = when (viewMode) {
                        ViewMode.MASONRY -> Icons.Rounded.ViewQuilt
                        ViewMode.GRID -> Icons.Rounded.GridView
                        ViewMode.LIST -> Icons.Rounded.ViewAgenda
                    },
                    contentDescription = when (viewMode) {
                        ViewMode.MASONRY -> stringResource(R.string.view_mode_masonry)
                        ViewMode.GRID -> stringResource(R.string.view_mode_grid)
                        ViewMode.LIST -> stringResource(R.string.view_mode_list)
                    },
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Box {
                IconButton(onClick = { onSortMenuToggle(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = stringResource(R.string.sort_label),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { onSortMenuToggle(false) }
                ) {
                    SortMenuItem(
                        label = stringResource(R.string.sort_newest),
                        selected = sortOrder == HomeSortOrder.NEWEST,
                        onClick = { onSortSelect(HomeSortOrder.NEWEST) }
                    )
                    SortMenuItem(
                        label = stringResource(R.string.sort_oldest),
                        selected = sortOrder == HomeSortOrder.OLDEST,
                        onClick = { onSortSelect(HomeSortOrder.OLDEST) }
                    )
                    SortMenuItem(
                        label = stringResource(R.string.sort_largest),
                        selected = sortOrder == HomeSortOrder.LARGEST,
                        onClick = { onSortSelect(HomeSortOrder.LARGEST) }
                    )
                    SortMenuItem(
                        label = stringResource(R.string.sort_favorites),
                        selected = sortOrder == HomeSortOrder.FAVORITES_FIRST,
                        onClick = { onSortSelect(HomeSortOrder.FAVORITES_FIRST) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SortMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        },
        onClick = onClick
    )
}

@Composable
private fun BulkSelectionTopBar(
    selectedCount: Int,
    onClose: () -> Unit,
    onMove: () -> Unit,
    onTag: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.bulk_close),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = stringResource(R.string.bulk_selected_count, selectedCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onMove) {
                Icon(
                    Icons.Rounded.DriveFileMove,
                    contentDescription = stringResource(R.string.bulk_move),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onTag) {
                Icon(
                    Icons.Rounded.Label,
                    contentDescription = stringResource(R.string.bulk_tag),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = stringResource(R.string.bulk_favorite),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.bulk_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun EmptyHomeState(
    onAddFirst: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(DroplySpacing.Xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(DroplySpacing.Lg))
        Text(
            text = stringResource(R.string.home_empty_hint),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DroplySpacing.Lg))
        Button(
            onClick = onAddFirst,
            shape = RoundedCornerShape(DroplyRadii.Pill)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.home_add_first))
        }
    }
}

private fun chipLabelRes(chip: HomeFilterChip): Int = when (chip) {
    HomeFilterChip.ALL -> R.string.filter_all
    HomeFilterChip.LINKS -> R.string.filter_links
    HomeFilterChip.VIDEO -> R.string.filter_video
    HomeFilterChip.PHOTOS -> R.string.filter_photos
    HomeFilterChip.DOCS -> R.string.filter_docs
    HomeFilterChip.TEXTS -> R.string.filter_texts
    HomeFilterChip.FILES -> R.string.filter_files
    HomeFilterChip.UNSORTED -> R.string.filter_unsorted
}

private fun openUrlSafely(context: Context, rawUrl: String): Boolean {
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
