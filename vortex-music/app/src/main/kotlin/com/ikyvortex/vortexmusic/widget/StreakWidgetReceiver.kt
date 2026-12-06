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
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.streak.StreakTier

class StreakWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        StreakManager.ensureInitialized(context)
        MusicJourneyManager.ensureInitialized(context)

        val days = StreakManager.state.value.currentStreak
        val tier = StreakTier.fromStreak(days)
        val daysLabel = runCatching {
            context.getString(R.string.streak_days_count, days)
        }.getOrElse { "$days Hari" }
        val statusText = if (days <= 0) tier.badgeLabel else tier.title

        val journey = MusicJourneyManager.state.value
        val levelSpec = journey.levelSpec
        val levelLabel = "Lv.${levelSpec.level} • ${levelSpec.title}"
        val xpTarget = journey.xpTargetForCurrentBanner
        val xpLabel = "${journey.xp} / $xpTarget XP"
        val xpProgress = (journey.xpProgressFraction * 1000f).toInt().coerceIn(0, 1000)

        val openIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            2026,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val flameBmp = FlameBitmapRenderer.render(days, 256)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            views.setImageViewBitmap(R.id.widget_streak_icon, flameBmp)
            views.setTextViewText(R.id.widget_streak_badge, "Vortex Streak")
            views.setTextViewText(R.id.widget_streak_days, daysLabel)
            views.setTextViewText(R.id.widget_streak_status, statusText)
            views.setTextViewText(R.id.widget_streak_level_label, levelLabel)
            views.setTextViewText(R.id.widget_streak_xp_label, xpLabel)
            views.setProgressBar(R.id.widget_streak_xp_progress, 1000, xpProgress, false)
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
