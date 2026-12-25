package com.droply.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object DefaultCollectionIds {
    const val VIDEOS = "sys_videos"
    const val QUICK_LINKS = "sys_quick_links"
    const val PHOTOS = "sys_photos"
    const val DOCUMENTS = "sys_documents"
    const val NOTES = "sys_notes"
    const val UNSORTED = "sys_unsorted"
    const val PRIVATE_VAULT = "sys_private_vault"
}

@Database(
    entities = [
        DropItemEntity::class,
        DropItemFtsEntity::class,
        CollectionEntity::class,
        SmartRuleEntity::class,
        HighlightEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DroplyDatabase : RoomDatabase() {

    abstract fun dropItemDao(): DropItemDao
    abstract fun collectionDao(): CollectionDao
    abstract fun smartRuleDao(): SmartRuleDao
    abstract fun highlightDao(): HighlightDao

    companion object {
        private const val DATABASE_NAME = "droply_vault.db"

        @Volatile
        private var INSTANCE: DroplyDatabase? = null

        fun getInstance(context: Context): DroplyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): DroplyDatabase {
            lateinit var db: DroplyDatabase
            val callback = object : Callback() {
                override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                    super.onCreate(sqliteDb)
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        seedDefaults(db)
                    }
                }
            }
            db = Room.databaseBuilder(appContext, DroplyDatabase::class.java, DATABASE_NAME)
                .addCallback(callback)
                .fallbackToDestructiveMigration()
                .build()
            return db
        }

        suspend fun seedDefaults(db: DroplyDatabase) {
            val now = System.currentTimeMillis()
            val defaultCollections = listOf(
                CollectionEntity(
                    id = DefaultCollectionIds.VIDEOS,
                    name = "فيديوهات",
                    iconName = "videocam",
                    colorHex = "#1E5C5E",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 0,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.QUICK_LINKS,
                    name = "روابط سريعة",
                    iconName = "link",
                    colorHex = "#2C638B",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 1,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.PHOTOS,
                    name = "صور",
                    iconName = "image",
                    colorHex = "#C85A32",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 2,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.DOCUMENTS,
                    name = "مستندات وملفات",
                    iconName = "description",
                    colorHex = "#B83B32",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 3,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.NOTES,
                    name = "نصوص وملاحظات",
                    iconName = "notes",
                    colorHex = "#8B6232",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 4,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.UNSORTED,
                    name = "لسه متصنفش",
                    iconName = "inbox",
                    colorHex = "#D9822B",
                    isSystemDefault = true,
                    isVaultLocked = false,
                    isPinned = false,
                    sortOrder = 5,
                    createdAt = now
                ),
                CollectionEntity(
                    id = DefaultCollectionIds.PRIVATE_VAULT,
                    name = "الخزنة الخاصة",
                    iconName = "lock",
                    colorHex = "#1E5C5E",
                    isSystemDefault = true,
                    isVaultLocked = true,
                    isPinned = false,
                    sortOrder = 99,
                    createdAt = now
                )
            )
            db.collectionDao().insertAllIgnore(defaultCollections)

            val defaultRules = listOf(
                SmartRuleEntity(
                    id = "rule_videos",
                    name = "Videos → فيديوهات",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "VIDEO",
                    targetCollectionId = DefaultCollectionIds.VIDEOS,
                    priority = 100,
                    createdAt = now
                ),
                SmartRuleEntity(
                    id = "rule_photos",
                    name = "Photos → صور",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "PHOTO",
                    targetCollectionId = DefaultCollectionIds.PHOTOS,
                    priority = 90,
                    createdAt = now
                ),
                SmartRuleEntity(
                    id = "rule_pdfs",
                    name = "PDFs → مستندات وملفات",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "PDF",
                    targetCollectionId = DefaultCollectionIds.DOCUMENTS,
                    priority = 85,
                    createdAt = now
                ),
                SmartRuleEntity(
                    id = "rule_docs",
                    name = "Documents → مستندات وملفات",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "DOCUMENT",
                    targetCollectionId = DefaultCollectionIds.DOCUMENTS,
                    priority = 80,
                    createdAt = now
                ),
                SmartRuleEntity(
                    id = "rule_notes",
                    name = "Notes → نصوص وملاحظات",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "TEXT",
                    targetCollectionId = DefaultCollectionIds.NOTES,
                    priority = 70,
                    createdAt = now
                ),
                SmartRuleEntity(
                    id = "rule_links",
                    name = "Links → روابط سريعة",
                    conditionType = "CONTENT_TYPE_EQUALS",
                    conditionValue = "LINK",
                    targetCollectionId = DefaultCollectionIds.QUICK_LINKS,
                    priority = 60,
                    createdAt = now
                )
            )
            db.smartRuleDao().insertAllIgnore(defaultRules)
        }
    }
}
