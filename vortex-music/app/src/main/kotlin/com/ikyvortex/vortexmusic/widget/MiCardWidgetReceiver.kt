/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.ikyvortex.vortexmusic.MainActivity
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.playback.MusicService

class MiCardWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (MusicService.isRunning) {
            val intent = Intent(context, MusicService::class.java).apply {
                action = ACTION_MI_CARD_UPDATE
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        } else {
            appWidgetIds.forEach { widgetId ->
                val views = buildDefaultRemoteViews(context)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        if (MusicService.isRunning) {
            val intent = Intent(context, MusicService::class.java).apply {
                action = ACTION_MI_CARD_UPDATE
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_MI_CARD_PLAY_PAUSE,
            ACTION_MI_CARD_LIKE,
            ACTION_MI_CARD_NEXT,
            ACTION_MI_CARD_PREVIOUS -> {
                val mappedAction = when (intent.action) {
                    ACTION_MI_CARD_PLAY_PAUSE -> MusicWidgetReceiver.ACTION_PLAY_PAUSE
                    ACTION_MI_CARD_LIKE -> MusicWidgetReceiver.ACTION_LIKE
                    ACTION_MI_CARD_NEXT -> MusicWidgetReceiver.ACTION_NEXT
                    ACTION_MI_CARD_PREVIOUS -> MusicWidgetReceiver.ACTION_PREVIOUS
                    else -> return
                }
                val serviceIntent = Intent(context, MusicService::class.java).apply {
                    action = mappedAction
                    putExtras(intent)
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } catch (_: Exception) {
                }
            }

            ACTION_MI_CARD_PLAY_SONG -> {
                val songId = intent.getStringExtra(EXTRA_SONG_ID)
                if (!songId.isNullOrBlank()) {
                    val serviceIntent = Intent(context, MusicService::class.java).apply {
                        action = ACTION_MI_CARD_PLAY_SONG
                        putExtra(EXTRA_SONG_ID, songId)
                    }
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_MI_CARD_PLAY_PAUSE = "com.ikyvortex.vortexmusic.widget.MI_CARD_PLAY_PAUSE"
        const val ACTION_MI_CARD_LIKE = "com.ikyvortex.vortexmusic.widget.MI_CARD_LIKE"
        const val ACTION_MI_CARD_NEXT = "com.ikyvortex.vortexmusic.widget.MI_CARD_NEXT"
        const val ACTION_MI_CARD_PREVIOUS = "com.ikyvortex.vortexmusic.widget.MI_CARD_PREVIOUS"
        const val ACTION_MI_CARD_UPDATE = "com.ikyvortex.vortexmusic.widget.MI_CARD_UPDATE"
        const val ACTION_MI_CARD_PLAY_SONG = "com.ikyvortex.vortexmusic.widget.MI_CARD_PLAY_SONG"
        const val EXTRA_SONG_ID = "extra_mi_card_song_id"

        fun buildDefaultRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_mi_music_card)
            views.setTextViewText(R.id.widget_mi_song_title, context.getString(R.string.no_song_playing))
            views.setTextViewText(R.id.widget_mi_artist_name, context.getString(R.string.tap_to_open))
            views.setImageViewResource(R.id.widget_mi_play_pause, R.drawable.ic_widget_play_black)
            views.setImageViewResource(R.id.widget_mi_like_button, R.drawable.ic_widget_heart_outline_nav)
            views.setProgressBar(R.id.widget_mi_progress, 10000, 0, false)
            views.setViewVisibility(R.id.widget_mi_recent_row, View.GONE)
            views.setViewVisibility(R.id.widget_mi_search_bar, View.VISIBLE)

            val openIntent = PendingIntent.getActivity(
                context,
                300,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_mi_album_art, openIntent)
            views.setOnClickPendingIntent(R.id.widget_mi_search_bar, openIntent)
            views.setOnClickPendingIntent(R.id.widget_mi_play_pause, getActionIntent(context, ACTION_MI_CARD_PLAY_PAUSE))
            views.setOnClickPendingIntent(R.id.widget_mi_previous, getActionIntent(context, ACTION_MI_CARD_PREVIOUS))
            views.setOnClickPendingIntent(R.id.widget_mi_next, getActionIntent(context, ACTION_MI_CARD_NEXT))
            views.setOnClickPendingIntent(R.id.widget_mi_like_button, getActionIntent(context, ACTION_MI_CARD_LIKE))
            return views
        }

        private fun getActionIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, MiCardWidgetReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                action.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
