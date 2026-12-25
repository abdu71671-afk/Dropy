package com.droply.app.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.droply.app.MainActivity
import com.droply.app.R
import java.util.concurrent.TimeUnit

/**
 * Local Review Reminder worker wired to "Remind Later" («فكّرني بعدين»).
 */
class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: applicationContext.getString(R.string.app_name)
        val dropId = inputData.getString(KEY_DROP_ID) ?: return Result.success()

        ensureChannel(applicationContext)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(KEY_DROP_ID, dropId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            dropId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.droply_brand_logo)
            .setContentTitle(applicationContext.getString(R.string.reminder_notif_title))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(dropId.hashCode(), notification)
        return Result.success()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "droply_reminders"
        const val KEY_DROP_ID = "drop_id"
        const val KEY_TITLE = "drop_title"

        fun schedule(context: Context, dropId: String, title: String, triggerAtMillis: Long?) {
            val wm = WorkManager.getInstance(context)
            val uniqueName = "reminder_$dropId"
            if (triggerAtMillis == null) {
                wm.cancelUniqueWork(uniqueName)
                return
            }
            val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            val input = Data.Builder()
                .putString(KEY_DROP_ID, dropId)
                .putString(KEY_TITLE, title)
                .build()
            val req = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build()
            wm.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
