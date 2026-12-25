package com.droply.app.ui.screens.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.droply.app.data.local.db.DefaultCollectionIds
import com.droply.app.data.local.prefs.UserPreferencesRepository
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.DropItem
import com.droply.app.domain.model.ViewMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFilterChip {
    ALL,
    LINKS,
    VIDEO,
    PHOTOS,
    DOCS,
    TEXTS,
    FILES,
    UNSORTED
}

enum class HomeSortOrder {
    NEWEST,
    OLDEST,
    LARGEST,
    FAVORITES_FIRST
}

data class HomeUiState(
    val allItemsCount: Int = 0,
    val filteredItems: List<DropItem> = emptyList(),
    val collections: List<CollectionFolder> = emptyList(),
    val collectionNameMap: Map<String, String> = emptyMap(),
    val searchQuery: String = "",
    val activeFilter: HomeFilterChip = HomeFilterChip.ALL,
    val sortOrder: HomeSortOrder = HomeSortOrder.NEWEST,
    val viewMode: ViewMode = ViewMode.MASONRY,
    val directLinkOpen: Boolean = true,
    val selectedIds: Set<String> = emptySet()
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
}

private data class HomeControlState(
    val query: String = "",
    val filter: HomeFilterChip = HomeFilterChip.ALL,
    val sort: HomeSortOrder = HomeSortOrder.NEWEST,
    val selectedIds: Set<String> = emptySet()
)

class HomeViewModel(
    private val repository: DropRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(HomeFilterChip.ALL)
    private val sortFlow = MutableStateFlow(HomeSortOrder.NEWEST)
    private val selectedIdsFlow = MutableStateFlow<Set<String>>(emptySet())

    private val controlsFlow = combine(
        queryFlow,
        filterFlow,
        sortFlow,
        selectedIdsFlow
    ) { q, f, s, sel ->
        HomeControlState(query = q, filter = f, sort = s, selectedIds = sel)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeVisibleDrops(),
        repository.observeCollections(),
        preferencesRepository.preferences,
        controlsFlow
    ) { items, collections, prefs, controls ->
        val nameMap = collections.associate { it.id to it.name }
        val filtered = applyFilterAndSort(
            items = items,
            query = controls.query,
            filter = controls.filter,
            sort = controls.sort
        )
        HomeUiState(
            allItemsCount = items.size,
            filteredItems = filtered,
            collections = collections,
            collectionNameMap = nameMap,
            searchQuery = controls.query,
            activeFilter = controls.filter,
            sortOrder = controls.sort,
            viewMode = prefs.viewMode,
            directLinkOpen = prefs.directLinkOpen,
            selectedIds = controls.selectedIds.intersect(items.map { it.id }.toSet())
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChange(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun onFilterChange(chip: HomeFilterChip) {
        filterFlow.value = chip
    }

    fun onSortChange(order: HomeSortOrder) {
        sortFlow.value = order
    }

    fun cycleViewMode(current: ViewMode) {
        val next = when (current) {
            ViewMode.MASONRY -> ViewMode.GRID
            ViewMode.GRID -> ViewMode.LIST
            ViewMode.LIST -> ViewMode.MASONRY
        }
        viewModelScope.launch {
            preferencesRepository.setViewMode(next)
        }
    }

    fun toggleSelection(id: String) {
        val updated = selectedIdsFlow.value.toMutableSet()
        if (!updated.add(id)) updated.remove(id)
        selectedIdsFlow.value = updated
    }

    fun clearSelection() {
        selectedIdsFlow.value = emptySet()
    }

    fun addLink(url: String, customTitle: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.addLinkDrop(rawUrl = url, customTitle = customTitle.ifBlank { null })
                .onSuccess { onSaved() }
        }
    }

    fun addNote(title: String, body: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.addTextNoteDrop(title = title, body = body)
                .onSuccess { onSaved() }
        }
    }

    fun addLocalFile(uri: Uri, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.addLocalFileDrop(uri = uri)
                .onSuccess { onSaved() }
        }
    }

    fun createFolder(name: String, onCreated: (CollectionFolder) -> Unit) {
        viewModelScope.launch {
            repository.createCollection(name = name)
                .onSuccess { onCreated(it) }
        }
    }

    fun renameItem(id: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameDrop(id = id, newTitle = newTitle)
        }
    }

    fun moveItems(ids: List<String>, collectionId: String) {
        viewModelScope.launch {
            repository.moveDropsToCollection(ids = ids, collectionId = collectionId)
            clearSelection()
        }
    }

    fun createFolderAndMove(ids: List<String>, folderName: String) {
        viewModelScope.launch {
            repository.createCollection(name = folderName).onSuccess { folder ->
                repository.moveDropsToCollection(ids = ids, collectionId = folder.id)
                clearSelection()
            }
        }
    }

    fun moveItemToVault(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.moveDropToVault(id = id).onSuccess { onDone() }
        }
    }

    fun toggleFavorite(item: DropItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun favoriteSelected() {
        val ids = selectedIdsFlow.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setFavoriteBatch(ids = ids, favorite = true)
            clearSelection()
        }
    }

    fun togglePinned(item: DropItem) {
        viewModelScope.launch {
            repository.togglePinned(item)
        }
    }

    fun addTagToItems(ids: List<String>, tag: String) {
        viewModelScope.launch {
            repository.addTagToDrops(ids = ids, rawTag = tag)
            clearSelection()
        }
    }

    fun setReminder(id: String, reminderAt: Long?) {
        viewModelScope.launch {
            repository.setReminder(id = id, reminderAt = reminderAt)
        }
    }

    fun deleteItems(ids: List<String>, onDeleted: (List<String>) -> Unit) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.softDeleteDrops(ids = ids).onSuccess {
                clearSelection()
                onDeleted(ids)
            }
        }
    }

    fun restoreItems(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.restoreDrops(ids = ids)
        }
    }

    private fun applyFilterAndSort(
        items: List<DropItem>,
        query: String,
        filter: HomeFilterChip,
        sort: HomeSortOrder
    ): List<DropItem> {
        val q = query.trim().lowercase()
        val afterFilter = items.filter { item ->
            when (filter) {
                HomeFilterChip.ALL -> true
                HomeFilterChip.LINKS -> item.contentType == ContentType.LINK
                HomeFilterChip.VIDEO -> item.contentType == ContentType.VIDEO
                HomeFilterChip.PHOTOS -> item.contentType == ContentType.PHOTO
                HomeFilterChip.DOCS -> item.contentType == ContentType.PDF || item.contentType == ContentType.DOCUMENT
                HomeFilterChip.TEXTS -> item.contentType == ContentType.TEXT
                HomeFilterChip.FILES -> item.contentType == ContentType.FILE || item.contentType == ContentType.AUDIO
                HomeFilterChip.UNSORTED -> item.collectionId == DefaultCollectionIds.UNSORTED
            }
        }
        val afterSearch = if (q.isEmpty()) {
            afterFilter
        } else {
            afterFilter.filter { item ->
                item.title.lowercase().contains(q) ||
                    (item.url?.lowercase()?.contains(q) == true) ||
                    (item.textContent?.lowercase()?.contains(q) == true) ||
                    item.tags.any { it.lowercase().contains(q) } ||
                    item.sourcePlatform.name.lowercase().contains(q)
            }
        }
        return when (sort) {
            HomeSortOrder.NEWEST -> afterSearch.sortedWith(
                compareByDescending<DropItem> { it.isPinned }.thenByDescending { it.createdAt }
            )
            HomeSortOrder.OLDEST -> afterSearch.sortedWith(
                compareByDescending<DropItem> { it.isPinned }.thenBy { it.createdAt }
            )
            HomeSortOrder.LARGEST -> afterSearch.sortedWith(
                compareByDescending<DropItem> { it.isPinned }.thenByDescending { it.fileSizeBytes }
            )
            HomeSortOrder.FAVORITES_FIRST -> afterSearch.sortedWith(
                compareByDescending<DropItem> { it.isPinned }
                    .thenByDescending { it.isFavorite }
                    .thenByDescending { it.createdAt }
            )
        }
    }

    class Factory(
        private val repository: DropRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, preferencesRepository) as T
        }
    }
}
