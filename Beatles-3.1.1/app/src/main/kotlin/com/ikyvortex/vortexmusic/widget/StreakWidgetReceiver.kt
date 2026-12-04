package com.ikyvortex.vortexmusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ikyvortex.vortexmusic.MainActivity
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.streak.StreakManager

class StreakWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        StreakManager.ensureInitialized(context)
        val days = StreakManager.state.value.currentStreak
        val statusText = when {
            days <= 0 -> "Mulai dengar!"
            days < 11 -> "Api Percikan"
            days < 31 -> "Api Membara"
            days < 71 -> "Api Berkobar"
            days < 101 -> "Api Ungu"
            days < 201 -> "Api Biru Plasma"
            else -> "Api Kosmik Abadi"
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            2026,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            views.setTextViewText(R.id.widget_streak_flame, if (days >= 201) "☄️" else "🔥")
            views.setTextViewText(R.id.widget_streak_days, "$days Hari")
            views.setTextViewText(R.id.widget_streak_status, statusText)
            views.setOnClickPendingIntent(R.id.widget_streak_root, pendingIntent)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, StreakWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, StreakWidgetReceiver::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
