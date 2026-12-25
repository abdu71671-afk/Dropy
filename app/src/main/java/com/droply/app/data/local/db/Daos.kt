package com.droply.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CollectionCountTuple(
    val collectionId: String,
    val itemCount: Int
)

@Dao
interface DropItemDao {

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE isVaultLocked = 0 AND isTrashed = 0 " +
            "ORDER BY isPinned DESC, createdAt DESC"
    )
    fun observeAllVisible(): Flow<List<DropItemEntity>>

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE isVaultLocked = 1 AND isTrashed = 0 " +
            "ORDER BY isPinned DESC, createdAt DESC"
    )
    fun observeVaultDrops(): Flow<List<DropItemEntity>>

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE isTrashed = 1 " +
            "ORDER BY trashedAt DESC"
    )
    fun observeTrashedDrops(): Flow<List<DropItemEntity>>

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE collectionId = :unsortedId AND isVaultLocked = 0 AND isTrashed = 0 AND isArchived = 0 " +
            "ORDER BY createdAt DESC"
    )
    fun observeUnsortedDrops(unsortedId: String = DefaultCollectionIds.UNSORTED): Flow<List<DropItemEntity>>

    @Query(
        "SELECT COUNT(*) FROM drop_items " +
            "WHERE isVaultLocked = 0 AND isTrashed = 0"
    )
    fun observeVisibleCount(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM drop_items " +
            "WHERE collectionId = :unsortedId AND isVaultLocked = 0 AND isTrashed = 0 AND isArchived = 0"
    )
    fun observeUnsortedCount(unsortedId: String = DefaultCollectionIds.UNSORTED): Flow<Int>

    @Query(
        "SELECT collectionId, COUNT(*) AS itemCount FROM drop_items " +
            "WHERE isTrashed = 0 " +
            "GROUP BY collectionId"
    )
    fun observeCollectionCounts(): Flow<List<CollectionCountTuple>>

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE collectionId = :collectionId AND isTrashed = 0 " +
            "ORDER BY isPinned DESC, createdAt DESC"
    )
    fun observeByCollection(collectionId: String): Flow<List<DropItemEntity>>

    @Query("SELECT * FROM drop_items WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<DropItemEntity?>

    @Query(
        "SELECT d.* FROM drop_items d " +
            "INNER JOIN drop_items_fts fts ON d.rowid = fts.rowid " +
            "WHERE drop_items_fts MATCH :ftsQuery " +
            "AND d.isVaultLocked = 0 AND d.isTrashed = 0 " +
            "ORDER BY d.isPinned DESC, d.createdAt DESC"
    )
    fun searchFullText(ftsQuery: String): Flow<List<DropItemEntity>>

    @Query("SELECT * FROM drop_items")
    suspend fun getAllOnce(): List<DropItemEntity>

    @Query(
        "SELECT * FROM drop_items " +
            "WHERE isVaultLocked = 0 AND isTrashed = 0 " +
            "ORDER BY isPinned DESC, createdAt DESC LIMIT :limit"
    )
    suspend fun getLatestVisibleOnce(limit: Int = 3): List<DropItemEntity>

    @Query("SELECT * FROM drop_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DropItemEntity?

    @Query("SELECT * FROM drop_items WHERE url = :url AND isTrashed = 0 LIMIT 1")
    suspend fun findByUrl(url: String): DropItemEntity?

    @Query("SELECT * FROM drop_items WHERE fileHashSha256 = :sha256 AND isTrashed = 0 LIMIT 1")
    suspend fun findBySha256(sha256: String): DropItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DropItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DropItemEntity>)

    @Update
    suspend fun update(item: DropItemEntity)

    @Query(
        "UPDATE drop_items SET title = :title, archivedReadableText = :readableText, " +
            "thumbnailPath = :thumbnailPath, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateSnapshot(
        id: String,
        title: String,
        readableText: String?,
        thumbnailPath: String?,
        updatedAt: Long
    )

    @Query("UPDATE drop_items SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, updatedAt: Long)

    @Query("UPDATE drop_items SET textContent = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String, updatedAt: Long)

    @Query("UPDATE drop_items SET collectionId = :collectionId, isVaultLocked = :isVaultLocked, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveToCollection(id: String, collectionId: String, isVaultLocked: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET collectionId = :collectionId, isVaultLocked = :isVaultLocked, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun moveToCollectionBatch(ids: List<String>, collectionId: String, isVaultLocked: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET collectionId = :unsortedId, updatedAt = :updatedAt WHERE collectionId = :deletedCollectionId")
    suspend fun moveItemsFromDeletedCollection(
        deletedCollectionId: String,
        unsortedId: String = DefaultCollectionIds.UNSORTED,
        updatedAt: Long
    )

    @Query("UPDATE drop_items SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun setFavoriteBatch(ids: List<String>, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: String, isPinned: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Long)

    @Query("UPDATE drop_items SET tagsCsv = :tagsCsv, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTags(id: String, tagsCsv: String, updatedAt: Long)

    @Query("UPDATE drop_items SET reminderAt = :reminderAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReminder(id: String, reminderAt: Long?, updatedAt: Long)

    @Query("UPDATE drop_items SET isTrashed = 1, trashedAt = :trashedAt, updatedAt = :trashedAt WHERE id = :id")
    suspend fun softDeleteById(id: String, trashedAt: Long)

    @Query("UPDATE drop_items SET isTrashed = 1, trashedAt = :trashedAt, updatedAt = :trashedAt WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<String>, trashedAt: Long)

    @Query(
        "UPDATE drop_items SET isTrashed = 1, trashedAt = :trashedAt, updatedAt = :trashedAt " +
            "WHERE isRead = 1 AND isPinned = 0 AND isFavorite = 0 AND isVaultLocked = 0 " +
            "AND isTrashed = 0 AND updatedAt < :cutoffTimestamp"
    )
    suspend fun softDeleteOldReadItems(cutoffTimestamp: Long, trashedAt: Long)

    @Query("UPDATE drop_items SET isTrashed = 0, trashedAt = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restoreById(id: String, updatedAt: Long)

    @Query("UPDATE drop_items SET isTrashed = 0, trashedAt = NULL, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun restoreByIds(ids: List<String>, updatedAt: Long)

    @Query("DELETE FROM drop_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM drop_items WHERE isTrashed = 1")
    suspend fun emptyTrash()
}

@Dao
interface CollectionDao {

    @Query("SELECT * FROM collections ORDER BY isVaultLocked ASC, isPinned DESC, sortOrder ASC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC")
    suspend fun getAllOnce(): List<CollectionEntity>

    @Query("SELECT COUNT(*) FROM collections")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CollectionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(collections: List<CollectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(collection: CollectionEntity)

    @Update
    suspend fun update(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id AND isSystemDefault = 0")
    suspend fun deleteNonSystemById(id: String)
}

@Dao
interface SmartRuleDao {

    @Query("SELECT * FROM smart_rules ORDER BY priority DESC, createdAt ASC")
    fun observeAll(): Flow<List<SmartRuleEntity>>

    @Query("SELECT * FROM smart_rules ORDER BY priority DESC, createdAt ASC")
    suspend fun getAllOnce(): List<SmartRuleEntity>

    @Query("SELECT * FROM smart_rules WHERE isEnabled = 1 ORDER BY priority DESC, createdAt ASC")
    suspend fun getEnabledOnce(): List<SmartRuleEntity>

    @Query("SELECT COUNT(*) FROM smart_rules WHERE isEnabled = 1")
    fun observeEnabledCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(rules: List<SmartRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: SmartRuleEntity)

    @Update
    suspend fun update(rule: SmartRuleEntity)

    @Query("DELETE FROM smart_rules WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HighlightDao {

    @Query("SELECT * FROM highlights WHERE dropItemId = :dropItemId ORDER BY createdAt DESC")
    fun observeForItem(dropItemId: String): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<HighlightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(highlight: HighlightEntity)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteById(id: String)
}
