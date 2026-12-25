package com.droply.app.ui.screens.storage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.components.DualSourceBadge
import com.droply.app.ui.components.formatFileSize
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun StorageAndDuplicatesScreen(
    repository: DropRepository,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val allItems by repository.observeVisibleDrops().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    val totalBytes = remember(allItems) { allItems.sumOf { it.fileSizeBytes } }
    val largestFiles = remember(allItems) {
        allItems.filter { it.fileSizeBytes > 0L }
            .sortedByDescending { it.fileSizeBytes }
            .take(10)
    }
    val duplicateGroups = remember(allItems) {
        val byHash = allItems
            .filter { !it.fileHashSha256.isNullOrBlank() }
            .groupBy { it.fileHashSha256.orEmpty() }
            .filterValues { it.size > 1 }
        val byUrl = allItems
            .filter { !it.url.isNullOrBlank() }
            .groupBy { repository.normalizeUrl(it.url.orEmpty()) }
            .filterValues { it.size > 1 }
        (byHash.values + byUrl.values)
            .distinctBy { group -> group.map { it.id }.sorted().joinToString(",") }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    text = stringResource(R.string.storage_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(DroplySpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(DroplyRadii.Card),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(DroplySpacing.Lg),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(DroplySpacing.Md))
                            Column {
                                Text(
                                    text = stringResource(R.string.storage_total_used),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatFileSize(totalBytes),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.storage_duplicates),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (duplicateGroups.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(DroplyRadii.Card),
                            color = DroplyThemeDefaults.colors.surface1,
                            border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
                        ) {
                            Text(
                                text = stringResource(R.string.storage_no_duplicates),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(DroplySpacing.Lg)
                            )
                        }
                    }
                } else {
                    items(duplicateGroups) { group ->
                        DuplicateGroupCard(
                            group = group,
                            onKeepNewest = {
                                val ordered = group.sortedByDescending { it.createdAt }
                                val toRemove = ordered.drop(1).map { it.id }
                                scope.launch { repository.softDeleteDrops(toRemove) }
                            },
                            onOpenItem = onOpenDetail
                        )
                    }
                }

                if (largestFiles.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.storage_largest_files),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(largestFiles, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(DroplyRadii.Card),
                            color = DroplyThemeDefaults.colors.surface1,
                            border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border),
                            onClick = { onOpenDetail(item.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(DroplySpacing.Md),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatFileSize(item.fileSizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { scope.launch { repository.softDeleteDrop(item.id) } }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.menu_delete),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: List<DropItem>,
    onKeepNewest: () -> Unit,
    onOpenItem: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(DroplySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            val first = group.first()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DualSourceBadge(platform = first.sourcePlatform, contentType = first.contentType)
                TextButton(onClick = onKeepNewest) {
                    Icon(
                        Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.storage_clean_dup))
                }
            }
            group.forEach { item ->
                TextButton(onClick = { onOpenItem(item.id) }) {
                    Text(
                        text = "${item.title} (${formatFileSize(item.fileSizeBytes)})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
