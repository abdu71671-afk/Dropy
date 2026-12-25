package com.droply.app.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.droply.app.data.local.db.DroplyDatabase
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Periodically moves read items older than 30 days to Trash
 * while strictly excluding pinned and favorite items.
 */
class AutoPurgeWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = DroplyDatabase.getInstance(applicationContext)
        val dao = db.dropItemDao()
        val now = System.currentTimeMillis()
        val cutoffMs = now - TimeUnit.DAYS.toMillis(30L)
        dao.softDeleteOldReadItems(cutoffTimestamp = cutoffMs, trashedAt = now)
        Result.success()
    }

    companion object {
        private const val WORK_NAME = "droply_auto_purge_30d"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (enabled) {
                val req = PeriodicWorkRequestBuilder<AutoPurgeWorker>(1, TimeUnit.DAYS).build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
            } else {
                wm.cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
