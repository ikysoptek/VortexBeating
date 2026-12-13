package com.antidop.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.antidop.music.MainActivity
import com.antidop.music.R
import com.antidop.music.streak.StreakManager
import com.antidop.music.streak.StreakTier

class StreakWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildStreakRemoteViews(context)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidgetReceiver::class.java))
        if (ids.isNotEmpty()) {
            onUpdate(context, manager, ids)
        }
    }

    companion object {
        fun buildStreakRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            val streakDays = try {
                StreakManager.ensureInitialized(context)
                StreakManager.state.value.currentStreak
            } catch (_: Throwable) {
                0
            }
            val tier = StreakTier.fromStreak(streakDays)
            val displayStreak = if (streakDays >= 999) "999+" else streakDays.toString()

            views.setTextViewText(R.id.tv_streak_count, "$displayStreak Hari")
            views.setTextViewText(R.id.tv_streak_tier, tier.titleId)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                402,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_streak_root, pendingIntent)
            return views
        }
    }
}
