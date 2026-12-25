package com.droply.app.domain.model

data class DropItem(
    val id: String,
    val title: String,
    val originalTitle: String,
    val url: String? = null,
    val textContent: String? = null,
    val archivedReadableText: String? = null,
    val localFilePath: String? = null,
    val thumbnailPath: String? = null,
    val mimeType: String? = null,
    val fileSizeBytes: Long = 0L,
    val fileHashSha256: String? = null,
    val sourcePlatform: SourcePlatform = SourcePlatform.WEB,
    val contentType: ContentType = ContentType.LINK,
    val collectionId: String,
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isRead: Boolean = false,
    val isArchived: Boolean = false,
    val isVaultLocked: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CollectionFolder(
    val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val isSystemDefault: Boolean = false,
    val isVaultLocked: Boolean = false,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class SmartRule(
    val id: String,
    val name: String,
    val conditionType: RuleConditionType,
    val conditionValue: String,
    val targetCollectionId: String,
    val autoTag: String? = null,
    val isEnabled: Boolean = true,
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class HighlightNote(
    val id: String,
    val dropItemId: String,
    val quoteText: String,
    val noteText: String? = null,
    val colorHex: String = "#F9E2D8",
    val createdAt: Long = System.currentTimeMillis()
)
