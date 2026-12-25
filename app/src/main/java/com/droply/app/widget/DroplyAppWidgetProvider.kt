package com.droply.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.droply.app.MainActivity
import com.droply.app.R
import com.droply.app.data.local.db.DroplyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Warm Tactile Vault Home Screen App Widget showing a Quick Add button and the latest
 * 3 non-vault, non-trashed drops. Tapping a link drop opens its URL directly.
 */
class DroplyAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = DroplyDatabase.getInstance(context)
                val latest = db.dropItemDao().getLatestVisibleOnce(limit = 3)

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_droply)

                    // Quick Add button launches MainActivity
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val addPending = PendingIntent.getActivity(
                        context,
                        widgetId * 10,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_add_btn, addPending)
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
                    views.setTextViewText(R.id.widget_add_btn, context.getString(R.string.widget_quick_add))

                    val rowIds = listOf(R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3)
                    if (latest.isEmpty()) {
                        views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                        views.setTextViewText(R.id.widget_empty, context.getString(R.string.widget_empty))
                        rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                    } else {
                        views.setViewVisibility(R.id.widget_empty, View.GONE)
                        rowIds.forEachIndexed { index, rowId ->
                            val item = latest.getOrNull(index)
                            if (item == null) {
                                views.setViewVisibility(rowId, View.GONE)
                            } else {
                                views.setViewVisibility(rowId, View.VISIBLE)
                                views.setTextViewText(rowId, item.title)

                                val targetIntent = if (!item.url.isNullOrBlank()) {
                                    Intent(Intent.ACTION_VIEW, Uri.parse(item.url)).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                } else {
                                    Intent(context, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                }
                                val itemPending = PendingIntent.getActivity(
                                    context,
                                    widgetId * 10 + index + 1,
                                    targetIntent,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                                views.setOnClickPendingIntent(rowId, itemPending)
                            }
                        }
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
