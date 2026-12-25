package com.droply.app.data.repository

import android.net.Uri
import com.droply.app.data.local.db.CollectionEntity
import com.droply.app.data.local.db.DefaultCollectionIds
import com.droply.app.data.local.db.DropItemEntity
import com.droply.app.data.local.db.DroplyDatabase
import com.droply.app.data.local.db.SmartRuleEntity
import com.droply.app.data.local.files.LocalVaultFileManager
import com.droply.app.data.local.files.PdfTextExtractor
import com.droply.app.domain.classifier.ContentTypeClassifier
import com.droply.app.domain.classifier.SmartRuleEngine
import com.droply.app.domain.classifier.SmartRuleInput
import com.droply.app.domain.classifier.SourcePlatformDetector
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.ContentType
import com.droply.app.data.local.db.HighlightEntity
import com.droply.app.data.worker.OfflineSnapshotWorker
import com.droply.app.data.worker.ReminderWorker
import com.droply.app.domain.model.DropItem
import com.droply.app.domain.model.HighlightNote
import com.droply.app.domain.model.RuleConditionType
import com.droply.app.domain.model.SmartRule
import com.droply.app.domain.model.SourcePlatform
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DropRepository(
    private val database: DroplyDatabase,
    private val fileManager: LocalVaultFileManager,
    private val appContext: android.content.Context? = null,
    private val autoArchiveProvider: () -> Boolean = { true },
    private val wifiOnlyProvider: () -> Boolean = { false }
) {
    private val dropDao = database.dropItemDao()
    private val collectionDao = database.collectionDao()
    private val ruleDao = database.smartRuleDao()
    private val highlightDao = database.highlightDao()

    fun observeVisibleDrops(): Flow<List<DropItem>> =
        dropDao.observeAllVisible().map { list -> list.map { it.toDomain() } }

    fun observeUnsortedDrops(): Flow<List<DropItem>> =
        dropDao.observeUnsortedDrops().map { list -> list.map { it.toDomain() } }

    fun observeDropsByCollection(collectionId: String): Flow<List<DropItem>> =
        dropDao.observeByCollection(collectionId).map { list -> list.map { it.toDomain() } }

    fun observeDropById(id: String): Flow<DropItem?> =
        dropDao.observeById(id).map { it?.toDomain() }

    fun observeVisibleCount(): Flow<Int> = dropDao.observeVisibleCount()

    fun observeUnsortedCount(): Flow<Int> = dropDao.observeUnsortedCount()

    fun observeCollectionCounts(): Flow<Map<String, Int>> =
        dropDao.observeCollectionCounts().map { rows ->
            rows.associate { it.collectionId to it.itemCount }
        }

    fun observeCollections(): Flow<List<CollectionFolder>> =
        collectionDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeEnabledRulesCount(): Flow<Int> = ruleDao.observeEnabledCount()

    fun searchFullText(rawQuery: String): Flow<List<DropItem>> {
        val sanitized = rawQuery
            .replace("\"", " ")
            .replace("*", " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { token -> "$token*" }
        return if (sanitized.isBlank()) {
            observeVisibleDrops()
        } else {
            dropDao.searchFullText(sanitized).map { list -> list.map { it.toDomain() } }
        }
    }

    suspend fun findDuplicateByUrl(rawUrl: String): DropItem? = withContext(Dispatchers.IO) {
        dropDao.findByUrl(normalizeUrl(rawUrl))?.toDomain()
    }

    suspend fun findDuplicateBySha256(sha256: String): DropItem? = withContext(Dispatchers.IO) {
        dropDao.findBySha256(sha256)?.toDomain()
    }

    suspend fun addLinkDrop(
        rawUrl: String,
        customTitle: String? = null,
        collectionIdOverride: String? = null
    ): Result<DropItem> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeUrl(rawUrl)
            val platform = SourcePlatformDetector.detect(normalizedUrl)
            val contentType = ContentTypeClassifier.classify(
                url = normalizedUrl,
                platform = platform
            )
            val host = SourcePlatformDetector.extractHost(normalizedUrl).ifEmpty { normalizedUrl }
            val finalTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: host
            val targetCollectionId = collectionIdOverride
                ?: resolveCollectionId(
                    url = normalizedUrl,
                    title = finalTitle,
                    platform = platform,
                    contentType = contentType
                )
            val now = System.currentTimeMillis()
            val entity = DropItemEntity(
                id = UUID.randomUUID().toString(),
                title = finalTitle,
                originalTitle = host,
                url = normalizedUrl,
                sourcePlatform = platform.name,
                contentType = contentType.name,
                collectionId = targetCollectionId,
                isVaultLocked = targetCollectionId == DefaultCollectionIds.PRIVATE_VAULT,
                createdAt = now,
                updatedAt = now
            )
            dropDao.upsert(entity)
            val ctx = appContext
            if (ctx != null && autoArchiveProvider()) {
                OfflineSnapshotWorker.enqueue(
                    context = ctx,
                    dropId = entity.id,
                    url = normalizedUrl,
                    wifiOnly = wifiOnlyProvider()
                )
            }
            entity.toDomain()
        }
    }

    suspend fun addTextNoteDrop(
        title: String,
        body: String,
        collectionIdOverride: String? = null
    ): Result<DropItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBody = body.trim()
            val cleanTitle = title.trim().ifEmpty {
                cleanBody.lineSequence().firstOrNull()?.take(48)?.trim().orEmpty()
                    .ifEmpty { "Note" }
            }
            val targetCollectionId = collectionIdOverride
                ?: resolveCollectionId(
                    title = cleanTitle,
                    textContent = cleanBody,
                    platform = SourcePlatform.LOCAL_DEVICE,
                    contentType = ContentType.TEXT
                )
            val now = System.currentTimeMillis()
            val entity = DropItemEntity(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                originalTitle = cleanTitle,
                textContent = cleanBody,
                archivedReadableText = cleanBody,
                sourcePlatform = SourcePlatform.LOCAL_DEVICE.name,
                contentType = ContentType.TEXT.name,
                collectionId = targetCollectionId,
                isVaultLocked = targetCollectionId == DefaultCollectionIds.PRIVATE_VAULT,
                createdAt = now,
                updatedAt = now
            )
            dropDao.upsert(entity)
            entity.toDomain()
        }
    }

    suspend fun addLocalFileDrop(
        uri: Uri,
        customTitle: String? = null,
        collectionIdOverride: String? = null
    ): Result<DropItem> = withContext(Dispatchers.IO) {
        runCatching {
            val copied = fileManager.copyUriToVault(uri).getOrThrow()
            val contentType = ContentTypeClassifier.classify(
                mimeType = copied.mimeType,
                fileName = copied.displayName,
                platform = SourcePlatform.LOCAL_DEVICE
            )
            val extractedPdfText = if (contentType == ContentType.PDF) {
                PdfTextExtractor.extractSearchableText(copied.filePath, copied.displayName)
            } else {
                null
            }
            val finalTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() } ?: copied.displayName
            val targetCollectionId = collectionIdOverride
                ?: resolveCollectionId(
                    title = finalTitle,
                    fileName = copied.displayName,
                    platform = SourcePlatform.LOCAL_DEVICE,
                    contentType = contentType
                )
            val now = System.currentTimeMillis()
            val entity = DropItemEntity(
                id = UUID.randomUUID().toString(),
                title = finalTitle,
                originalTitle = copied.displayName,
                archivedReadableText = extractedPdfText,
                localFilePath = copied.filePath,
                thumbnailPath = if (contentType == ContentType.PHOTO) copied.filePath else null,
                mimeType = copied.mimeType,
                fileSizeBytes = copied.sizeBytes,
                fileHashSha256 = copied.sha256Hex,
                sourcePlatform = SourcePlatform.LOCAL_DEVICE.name,
                contentType = contentType.name,
                collectionId = targetCollectionId,
                isVaultLocked = targetCollectionId == DefaultCollectionIds.PRIVATE_VAULT,
                createdAt = now,
                updatedAt = now
            )
            dropDao.upsert(entity)
            entity.toDomain()
        }
    }

    suspend fun createCollection(
        name: String,
        iconName: String = "folder",
        colorHex: String = "#C85A32"
    ): Result<CollectionFolder> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.trim()
            require(cleanName.isNotEmpty()) { "Folder name cannot be empty" }
            val entity = CollectionEntity(
                id = "col_${UUID.randomUUID()}",
                name = cleanName,
                iconName = iconName,
                colorHex = colorHex,
                isSystemDefault = false,
                isVaultLocked = false,
                isPinned = false,
                sortOrder = 50,
                createdAt = System.currentTimeMillis()
            )
            collectionDao.upsert(entity)
            entity.toDomain()
        }
    }

    suspend fun updateCollection(
        collection: CollectionFolder,
        newName: String,
        newIconName: String,
        newColorHex: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = newName.trim().ifEmpty { collection.name }
            collectionDao.update(
                CollectionEntity(
                    id = collection.id,
                    name = clean,
                    iconName = newIconName,
                    colorHex = newColorHex,
                    isSystemDefault = collection.isSystemDefault,
                    isVaultLocked = collection.isVaultLocked,
                    isPinned = collection.isPinned,
                    sortOrder = collection.sortOrder,
                    createdAt = collection.createdAt
                )
            )
        }.map { Unit }
    }

    suspend fun toggleCollectionPinned(collection: CollectionFolder): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                collectionDao.update(
                    CollectionEntity(
                        id = collection.id,
                        name = collection.name,
                        iconName = collection.iconName,
                        colorHex = collection.colorHex,
                        isSystemDefault = collection.isSystemDefault,
                        isVaultLocked = collection.isVaultLocked,
                        isPinned = !collection.isPinned,
                        sortOrder = collection.sortOrder,
                        createdAt = collection.createdAt
                    )
                )
            }.map { Unit }
        }

    suspend fun deleteCollectionSafely(collectionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                dropDao.moveItemsFromDeletedCollection(
                    deletedCollectionId = collectionId,
                    updatedAt = System.currentTimeMillis()
                )
                collectionDao.deleteNonSystemById(collectionId)
            }.map { Unit }
        }

    suspend fun renameDrop(id: String, newTitle: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = newTitle.trim()
            if (clean.isNotEmpty()) {
                dropDao.updateTitle(id = id, title = clean, updatedAt = System.currentTimeMillis())
            }
        }.map { Unit }
    }

    suspend fun updateNotes(id: String, notes: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dropDao.updateNotes(id = id, notes = notes, updatedAt = System.currentTimeMillis())
        }.map { Unit }
    }

    suspend fun updateTagsForItem(id: String, tags: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val csv = tags.map { it.trim().removePrefix("#").trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString(",")
                dropDao.updateTags(id = id, tagsCsv = csv, updatedAt = System.currentTimeMillis())
            }.map { Unit }
        }

    suspend fun moveDropToCollection(id: String, collectionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val isVault = collectionId == DefaultCollectionIds.PRIVATE_VAULT
                dropDao.moveToCollection(
                    id = id,
                    collectionId = collectionId,
                    isVaultLocked = isVault,
                    updatedAt = System.currentTimeMillis()
                )
            }.map { Unit }
        }

    suspend fun moveDropsToCollection(ids: List<String>, collectionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (ids.isEmpty()) return@runCatching
                val isVault = collectionId == DefaultCollectionIds.PRIVATE_VAULT
                dropDao.moveToCollectionBatch(
                    ids = ids,
                    collectionId = collectionId,
                    isVaultLocked = isVault,
                    updatedAt = System.currentTimeMillis()
                )
            }.map { Unit }
        }

    suspend fun moveDropToVault(id: String): Result<Unit> =
        moveDropToCollection(id, DefaultCollectionIds.PRIVATE_VAULT)

    suspend fun archiveDrop(id: String, archived: Boolean = true): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                dropDao.setArchived(
                    id = id,
                    isArchived = archived,
                    updatedAt = System.currentTimeMillis()
                )
            }.map { Unit }
        }

    suspend fun toggleFavorite(item: DropItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dropDao.setFavorite(
                id = item.id,
                isFavorite = !item.isFavorite,
                updatedAt = System.currentTimeMillis()
            )
        }.map { Unit }
    }

    suspend fun setFavorite(id: String, favorite: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                dropDao.setFavorite(
                    id = id,
                    isFavorite = favorite,
                    updatedAt = System.currentTimeMillis()
                )
            }.map { Unit }
        }

    suspend fun setFavoriteBatch(ids: List<String>, favorite: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (ids.isEmpty()) return@runCatching
                dropDao.setFavoriteBatch(
                    ids = ids,
                    isFavorite = favorite,
                    updatedAt = System.currentTimeMillis()
                )
            }.map { Unit }
        }

    suspend fun togglePinned(item: DropItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dropDao.setPinned(
                id = item.id,
                isPinned = !item.isPinned,
                updatedAt = System.currentTimeMillis()
            )
        }.map { Unit }
    }

    suspend fun addTagToDrops(ids: List<String>, rawTag: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanTag = rawTag.trim().removePrefix("#").trim()
                if (cleanTag.isEmpty() || ids.isEmpty()) return@runCatching
                val now = System.currentTimeMillis()
                ids.forEach { id ->
                    val existing = dropDao.getById(id) ?: return@forEach
                    val currentTags = existing.tagsCsv
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toMutableSet()
                    currentTags.add(cleanTag)
                    dropDao.updateTags(
                        id = id,
                        tagsCsv = currentTags.joinToString(","),
                        updatedAt = now
                    )
                }
            }.map { Unit }
        }

    suspend fun setReminder(id: String, reminderAt: Long?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val itemTitle = dropDao.getById(id)?.title.orEmpty()
                dropDao.setReminder(
                    id = id,
                    reminderAt = reminderAt,
                    updatedAt = System.currentTimeMillis()
                )
                appContext?.let { ctx ->
                    ReminderWorker.schedule(ctx, id, itemTitle, reminderAt)
                }
            }.map { Unit }
        }

    suspend fun softDeleteDrop(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dropDao.softDeleteById(id = id, trashedAt = System.currentTimeMillis())
        }.map { Unit }
    }

    suspend fun softDeleteDrops(ids: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (ids.isEmpty()) return@runCatching
            dropDao.softDeleteByIds(ids = ids, trashedAt = System.currentTimeMillis())
        }.map { Unit }
    }

    suspend fun restoreDrop(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dropDao.restoreById(id = id, updatedAt = System.currentTimeMillis())
        }.map { Unit }
    }

    suspend fun restoreDrops(ids: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (ids.isEmpty()) return@runCatching
            dropDao.restoreByIds(ids = ids, updatedAt = System.currentTimeMillis())
        }.map { Unit }
    }

    private suspend fun resolveCollectionId(
        url: String? = null,
        title: String? = null,
        textContent: String? = null,
        fileName: String? = null,
        platform: SourcePlatform,
        contentType: ContentType
    ): String {
        val enabledRules = ruleDao.getEnabledOnce().map { it.toDomain() }
        val match = SmartRuleEngine.evaluate(
            input = SmartRuleInput(
                url = url,
                title = title,
                textContent = textContent,
                fileName = fileName,
                sourcePlatform = platform,
                contentType = contentType
            ),
            rules = enabledRules,
            fallbackCollectionId = DefaultCollectionIds.UNSORTED
        )
        return match.collectionId
    }


    fun observeVaultDrops(): Flow<List<DropItem>> =
        dropDao.observeVaultDrops().map { list -> list.map { it.toDomain() } }

    fun observeTrashedDrops(): Flow<List<DropItem>> =
        dropDao.observeTrashedDrops().map { list -> list.map { it.toDomain() } }

    suspend fun deletePermanently(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dropDao.deleteById(id) }.map { Unit }
    }

    suspend fun emptyTrash(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { dropDao.emptyTrash() }.map { Unit }
    }

    fun observeHighlights(dropItemId: String): Flow<List<HighlightNote>> =
        highlightDao.observeForItem(dropItemId).map { list -> list.map { it.toDomain() } }

    suspend fun addHighlight(
        dropItemId: String,
        quoteText: String,
        noteText: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = quoteText.trim()
            if (clean.isEmpty()) return@runCatching
            highlightDao.upsert(
                HighlightEntity(
                    id = UUID.randomUUID().toString(),
                    dropItemId = dropItemId,
                    quoteText = clean,
                    noteText = noteText?.trim()?.takeIf { it.isNotEmpty() },
                    colorHex = "#F9E2D8",
                    createdAt = System.currentTimeMillis()
                )
            )
        }.map { Unit }
    }

    suspend fun deleteHighlight(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { highlightDao.deleteById(id) }.map { Unit }
    }

    fun observeSmartRules(): Flow<List<SmartRule>> =
        ruleDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun upsertSmartRule(rule: SmartRule): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            ruleDao.upsert(
                SmartRuleEntity(
                    id = rule.id,
                    name = rule.name,
                    conditionType = rule.conditionType.name,
                    conditionValue = rule.conditionValue,
                    targetCollectionId = rule.targetCollectionId,
                    autoTag = rule.autoTag,
                    isEnabled = rule.isEnabled,
                    priority = rule.priority,
                    createdAt = rule.createdAt
                )
            )
        }.map { Unit }
    }

    suspend fun deleteSmartRule(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { ruleDao.deleteById(id) }.map { Unit }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}

private fun DropItemEntity.toDomain(): DropItem = DropItem(
    id = id,
    title = title,
    originalTitle = originalTitle,
    url = url,
    textContent = textContent,
    archivedReadableText = archivedReadableText,
    localFilePath = localFilePath,
    thumbnailPath = thumbnailPath,
    mimeType = mimeType,
    fileSizeBytes = fileSizeBytes,
    fileHashSha256 = fileHashSha256,
    sourcePlatform = SourcePlatform.fromName(sourcePlatform),
    contentType = ContentType.fromName(contentType),
    collectionId = collectionId,
    tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    isFavorite = isFavorite,
    isPinned = isPinned,
    isRead = isRead,
    isArchived = isArchived,
    isVaultLocked = isVaultLocked,
    isTrashed = isTrashed,
    trashedAt = trashedAt,
    reminderAt = reminderAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun CollectionEntity.toDomain(): CollectionFolder = CollectionFolder(
    id = id,
    name = name,
    iconName = iconName,
    colorHex = colorHex,
    isSystemDefault = isSystemDefault,
    isVaultLocked = isVaultLocked,
    isPinned = isPinned,
    sortOrder = sortOrder,
    createdAt = createdAt
)

private fun SmartRuleEntity.toDomain(): SmartRule = SmartRule(
    id = id,
    name = name,
    conditionType = RuleConditionType.fromName(conditionType),
    conditionValue = conditionValue,
    targetCollectionId = targetCollectionId,
    autoTag = autoTag,
    isEnabled = isEnabled,
    priority = priority,
    createdAt = createdAt
)

private fun HighlightEntity.toDomain(): HighlightNote = HighlightNote(
    id = id,
    dropItemId = dropItemId,
    quoteText = quoteText,
    noteText = noteText,
    colorHex = colorHex,
    createdAt = createdAt
)
