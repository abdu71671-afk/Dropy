package com.droply.app.domain.usecase

import android.content.Context
import android.net.Uri
import com.droply.app.data.local.db.CollectionEntity
import com.droply.app.data.local.db.DropItemEntity
import com.droply.app.data.local.db.DroplyDatabase
import com.droply.app.data.local.db.HighlightEntity
import com.droply.app.data.local.db.SmartRuleEntity
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val itemsCount: Int,
    val collectionsCount: Int,
    val rulesCount: Int,
    val highlightsCount: Int
)

/**
 * Exports all Droply records + local media files & thumbnails into a zero-lock-in ZIP + manifest.json.
 */
class BackupExportUseCase(
    private val context: Context,
    private val database: DroplyDatabase
) {
    suspend fun exportToUri(targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val collections = database.collectionDao().getAllOnce()
            val items = database.dropItemDao().getAllOnce()
            val rules = database.smartRuleDao().getAllOnce()
            val highlights = database.highlightDao().getAllOnce()

            val manifest = JSONObject().apply {
                put("schemaVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                put("collections", JSONArray().apply {
                    collections.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("iconName", c.iconName)
                            put("colorHex", c.colorHex)
                            put("isSystemDefault", c.isSystemDefault)
                            put("isVaultLocked", c.isVaultLocked)
                            put("isPinned", c.isPinned)
                            put("sortOrder", c.sortOrder)
                            put("createdAt", c.createdAt)
                        })
                    }
                })
                put("items", JSONArray().apply {
                    items.forEach { i ->
                        put(JSONObject().apply {
                            put("id", i.id)
                            put("title", i.title)
                            put("originalTitle", i.originalTitle)
                            put("url", i.url ?: JSONObject.NULL)
                            put("textContent", i.textContent ?: JSONObject.NULL)
                            put("archivedReadableText", i.archivedReadableText ?: JSONObject.NULL)
                            put("localFileName", i.localFilePath?.let { File(it).name } ?: JSONObject.NULL)
                            put("thumbFileName", i.thumbnailPath?.let { File(it).name } ?: JSONObject.NULL)
                            put("mimeType", i.mimeType ?: JSONObject.NULL)
                            put("fileSizeBytes", i.fileSizeBytes)
                            put("fileHashSha256", i.fileHashSha256 ?: JSONObject.NULL)
                            put("sourcePlatform", i.sourcePlatform)
                            put("contentType", i.contentType)
                            put("collectionId", i.collectionId)
                            put("tagsCsv", i.tagsCsv)
                            put("isFavorite", i.isFavorite)
                            put("isPinned", i.isPinned)
                            put("isRead", i.isRead)
                            put("isArchived", i.isArchived)
                            put("isVaultLocked", i.isVaultLocked)
                            put("isTrashed", i.isTrashed)
                            put("trashedAt", i.trashedAt ?: JSONObject.NULL)
                            put("reminderAt", i.reminderAt ?: JSONObject.NULL)
                            put("createdAt", i.createdAt)
                            put("updatedAt", i.updatedAt)
                        })
                    }
                })
                put("rules", JSONArray().apply {
                    rules.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("name", r.name)
                            put("conditionType", r.conditionType)
                            put("conditionValue", r.conditionValue)
                            put("targetCollectionId", r.targetCollectionId)
                            put("autoTag", r.autoTag ?: JSONObject.NULL)
                            put("isEnabled", r.isEnabled)
                            put("priority", r.priority)
                            put("createdAt", r.createdAt)
                        })
                    }
                })
                put("highlights", JSONArray().apply {
                    highlights.forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id)
                            put("dropItemId", h.dropItemId)
                            put("quoteText", h.quoteText)
                            put("noteText", h.noteText ?: JSONObject.NULL)
                            put("colorHex", h.colorHex)
                            put("createdAt", h.createdAt)
                        })
                    }
                })
            }

            val outputStream = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Cannot open backup destination")

            outputStream.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    zos.putNextEntry(ZipEntry("manifest.json"))
                    zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    addDirectoryFilesToZip(zos, File(context.filesDir, "drops"), "files/")
                    addDirectoryFilesToZip(zos, File(context.filesDir, "thumbs"), "thumbs/")
                }
            }

            BackupSummary(
                itemsCount = items.size,
                collectionsCount = collections.size,
                rulesCount = rules.size,
                highlightsCount = highlights.size
            )
        }
    }

    private fun addDirectoryFilesToZip(zos: ZipOutputStream, dir: File, prefix: String) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile) {
                zos.putNextEntry(ZipEntry("$prefix${file.name}"))
                FileInputStream(file).use { input -> input.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }
}

/**
 * Restores a Droply ZIP + manifest.json backup created by BackupExportUseCase.
 */
class BackupImportUseCase(
    private val context: Context,
    private val database: DroplyDatabase
) {
    suspend fun importFromUri(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val dropsDir = File(context.filesDir, "drops").apply { if (!exists()) mkdirs() }
            val thumbsDir = File(context.filesDir, "thumbs").apply { if (!exists()) mkdirs() }
            var manifestJson: String? = null

            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Cannot open backup file")

            inputStream.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        when {
                            name == "manifest.json" -> {
                                manifestJson = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name.startsWith("files/") && !entry.isDirectory -> {
                                val fileName = File(name).name
                                FileOutputStream(File(dropsDir, fileName)).use { out ->
                                    zis.copyTo(out)
                                }
                            }
                            name.startsWith("thumbs/") && !entry.isDirectory -> {
                                val fileName = File(name).name
                                FileOutputStream(File(thumbsDir, fileName)).use { out ->
                                    zis.copyTo(out)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            val root = JSONObject(manifestJson ?: throw IllegalStateException("Missing manifest.json"))
            val collectionsArr = root.optJSONArray("collections") ?: JSONArray()
            val itemsArr = root.optJSONArray("items") ?: JSONArray()
            val rulesArr = root.optJSONArray("rules") ?: JSONArray()
            val highlightsArr = root.optJSONArray("highlights") ?: JSONArray()

            for (idx in 0 until collectionsArr.length()) {
                val obj = collectionsArr.getJSONObject(idx)
                database.collectionDao().upsert(
                    CollectionEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        iconName = obj.optString("iconName", "folder"),
                        colorHex = obj.optString("colorHex", "#C85A32"),
                        isSystemDefault = obj.optBoolean("isSystemDefault", false),
                        isVaultLocked = obj.optBoolean("isVaultLocked", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        sortOrder = obj.optInt("sortOrder", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (idx in 0 until itemsArr.length()) {
                val obj = itemsArr.getJSONObject(idx)
                val localName = obj.optString("localFileName").takeIf { it.isNotBlank() && it != "null" }
                val thumbName = obj.optString("thumbFileName").takeIf { it.isNotBlank() && it != "null" }
                database.dropItemDao().upsert(
                    DropItemEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        originalTitle = obj.optString("originalTitle", obj.getString("title")),
                        url = obj.optString("url").takeIf { it.isNotBlank() && it != "null" },
                        textContent = obj.optString("textContent").takeIf { it.isNotBlank() && it != "null" },
                        archivedReadableText = obj.optString("archivedReadableText").takeIf { it.isNotBlank() && it != "null" },
                        localFilePath = localName?.let { File(dropsDir, it).absolutePath },
                        thumbnailPath = thumbName?.let { File(thumbsDir, it).absolutePath },
                        mimeType = obj.optString("mimeType").takeIf { it.isNotBlank() && it != "null" },
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        fileHashSha256 = obj.optString("fileHashSha256").takeIf { it.isNotBlank() && it != "null" },
                        sourcePlatform = obj.optString("sourcePlatform", "WEB"),
                        contentType = obj.optString("contentType", "LINK"),
                        collectionId = obj.getString("collectionId"),
                        tagsCsv = obj.optString("tagsCsv", ""),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        isRead = obj.optBoolean("isRead", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        isVaultLocked = obj.optBoolean("isVaultLocked", false),
                        isTrashed = obj.optBoolean("isTrashed", false),
                        trashedAt = if (obj.isNull("trashedAt")) null else obj.optLong("trashedAt"),
                        reminderAt = if (obj.isNull("reminderAt")) null else obj.optLong("reminderAt"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            for (idx in 0 until rulesArr.length()) {
                val obj = rulesArr.getJSONObject(idx)
                database.smartRuleDao().upsert(
                    SmartRuleEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        conditionType = obj.getString("conditionType"),
                        conditionValue = obj.getString("conditionValue"),
                        targetCollectionId = obj.getString("targetCollectionId"),
                        autoTag = obj.optString("autoTag").takeIf { it.isNotBlank() && it != "null" },
                        isEnabled = obj.optBoolean("isEnabled", true),
                        priority = obj.optInt("priority", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (idx in 0 until highlightsArr.length()) {
                val obj = highlightsArr.getJSONObject(idx)
                database.highlightDao().upsert(
                    HighlightEntity(
                        id = obj.getString("id"),
                        dropItemId = obj.getString("dropItemId"),
                        quoteText = obj.getString("quoteText"),
                        noteText = obj.optString("noteText").takeIf { it.isNotBlank() && it != "null" },
                        colorHex = obj.optString("colorHex", "#F9E2D8"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            BackupSummary(
                itemsCount = itemsArr.length(),
                collectionsCount = collectionsArr.length(),
                rulesCount = rulesArr.length(),
                highlightsCount = highlightsArr.length()
            )
        }
    }
}
