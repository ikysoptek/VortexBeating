/**
 * Vortex Music Project (C) 2026
 */

package com.antidop.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.antidop.music.MainActivity
import com.antidop.music.R
import com.antidop.music.streak.StreakManager

class StreakWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildStreakRemoteViews(context)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        appWidgetManager.updateAppWidget(appWidgetId, buildStreakRemoteViews(context))
    }

private fun getCurrentStreakFast(context: android.content.Context): Int {
    return try {
        com.antidop.music.streak.StreakManager.ensureInitialized(context)
        com.antidop.music.streak.StreakManager.state.value.currentStreak
    } catch (_: Throwable) {
        0
    }
}
