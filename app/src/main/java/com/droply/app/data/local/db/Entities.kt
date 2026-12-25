package com.droply.app.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "drop_items",
    indices = [
        Index(value = ["collectionId"]),
        Index(value = ["sourcePlatform"]),
        Index(value = ["contentType"]),
        Index(value = ["createdAt"]),
        Index(value = ["isVaultLocked", "isTrashed"])
    ]
)
data class DropItemEntity(
    @PrimaryKey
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
    val sourcePlatform: String = "WEB",
    val contentType: String = "LINK",
    val collectionId: String,
    val tagsCsv: String = "",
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

@Fts4(contentEntity = DropItemEntity::class)
@Entity(tableName = "drop_items_fts")
data class DropItemFtsEntity(
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "url")
    val url: String?,
    @ColumnInfo(name = "textContent")
    val textContent: String?,
    @ColumnInfo(name = "archivedReadableText")
    val archivedReadableText: String?,
    @ColumnInfo(name = "tagsCsv")
    val tagsCsv: String
)

@Entity(
    tableName = "collections",
    indices = [
        Index(value = ["sortOrder"])
    ]
)
data class CollectionEntity(
    @PrimaryKey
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

@Entity(
    tableName = "smart_rules",
    indices = [
        Index(value = ["targetCollectionId"]),
        Index(value = ["priority"])
    ]
)
data class SmartRuleEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val conditionType: String,
    val conditionValue: String,
    val targetCollectionId: String,
    val autoTag: String? = null,
    val isEnabled: Boolean = true,
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "highlights",
    indices = [
        Index(value = ["dropItemId"])
    ]
)
data class HighlightEntity(
    @PrimaryKey
    val id: String,
    val dropItemId: String,
    val quoteText: String,
    val noteText: String? = null,
    val colorHex: String = "#F9E2D8",
    val createdAt: Long = System.currentTimeMillis()
)
