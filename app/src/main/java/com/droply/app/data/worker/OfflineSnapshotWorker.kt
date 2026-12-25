package com.droply.app.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.droply.app.data.local.db.DroplyDatabase
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

/**
 * Fetches OpenGraph title, cover image (saved locally in filesDir/thumbs/),
 * and clean readable article text via Jsoup so saved links remain readable
 * and searchable 100% offline forever.
 */
class OfflineSnapshotWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val dropId = inputData.getString(KEY_DROP_ID) ?: return@withContext Result.failure()
        val rawUrl = inputData.getString(KEY_URL) ?: return@withContext Result.failure()

        val db = DroplyDatabase.getInstance(applicationContext)
        val dao = db.dropItemDao()
        val existing = dao.getById(dropId) ?: return@withContext Result.success()

        val outcome = runCatching {
            val doc = Jsoup.connect(rawUrl)
                .userAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
                .timeout(12_000)
                .followRedirects(true)
                .get()

            val ogTitle = doc.select("meta[property=og:title]").attr("content").trim()
                .ifEmpty { doc.title().trim() }
            val ogImage = doc.select("meta[property=og:image]").attr("content").trim()
            val description = doc.select("meta[property=og:description]").attr("content").trim()
                .ifEmpty { doc.select("meta[name=description]").attr("content").trim() }

            // Extract clean readable body text
            doc.select("script, style, nav, footer, header, aside, noscript").remove()
            val bodyParagraphs = doc.select("article p, main p, p")
                .map { it.text().trim() }
                .filter { it.length >= 25 }
                .take(40)
                .joinToString("\n\n")

            val readableText = buildString {
                if (description.isNotBlank()) {
                    append(description)
                    if (bodyParagraphs.isNotBlank()) append("\n\n")
                }
                append(bodyParagraphs)
            }.ifBlank { doc.body()?.text()?.take(4000).orEmpty() }.take(12_000)

            val savedThumbPath = if (ogImage.startsWith("http://") || ogImage.startsWith("https://")) {
                downloadThumbnail(dropId, ogImage)
            } else {
                existing.thumbnailPath
            }

            val updatedTitle = if (
                existing.title == existing.originalTitle && ogTitle.isNotBlank()
            ) {
                ogTitle.take(120)
            } else {
                existing.title
            }

            dao.updateSnapshot(
                id = dropId,
                title = updatedTitle,
                readableText = readableText.ifBlank { null },
                thumbnailPath = savedThumbPath,
                updatedAt = System.currentTimeMillis()
            )
        }

        if (outcome.isSuccess) {
            Result.success()
        } else if (runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.failure()
        }
    }

    private fun downloadThumbnail(dropId: String, imageUrl: String): String? {
        return runCatching {
            val thumbsDir = File(applicationContext.filesDir, "thumbs").apply {
                if (!exists()) mkdirs()
            }
            val dest = File(thumbsDir, "thumb_$dropId.jpg")
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; DroplyBot/1.0)")
            }
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            conn.disconnect()
            if (dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }

    companion object {
        const val KEY_DROP_ID = "drop_id"
        const val KEY_URL = "url"

        fun enqueue(
            context: Context,
            dropId: String,
            url: String,
            wifiOnly: Boolean
        ) {
            val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(networkType)
                .build()
            val input = Data.Builder()
                .putString(KEY_DROP_ID, dropId)
                .putString(KEY_URL, url)
                .build()
            val request = OneTimeWorkRequestBuilder<OfflineSnapshotWorker>()
                .setConstraints(constraints)
                .setInputData(input)
                .addTag("snapshot_$dropId")
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "snapshot_$dropId",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
