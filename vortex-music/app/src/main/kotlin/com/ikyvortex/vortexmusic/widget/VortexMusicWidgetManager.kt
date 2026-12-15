/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.ikyvortex.vortexmusic.MainActivity
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.db.MusicDatabase
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.ui.utils.resolveArtworkUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VortexMusicWidgetManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @Suppress("unused") private val database: MusicDatabase
) {
    private val imageLoader by lazy {
        ImageLoader.Builder(context)
            .crossfade(false)
            .build()
    }

    private var hasInitializedArtCache = false
    private var cachedArtworkUri: String? = null
    private var cachedAlbumArt: Bitmap? = null

    // Liquid Glass cached bitmaps
    private var cachedFramedGlassCover: Bitmap? = null
    private var cachedGlassBackdropFull: Bitmap? = null
    private var cachedGlassBackdropWide: Bitmap? = null
    private var cachedGlassBackdropSquare: Bitmap? = null

    // Auralys Blur + Streak cached bitmaps
    private var cachedAuralysBackdropLandscape: Bitmap? = null
    private var cachedAuralysBackdropSquare: Bitmap? = null
    private var cachedAuralysCover: Bitmap? = null

    private var cachedStreakDays: Int = -1
    private var cachedMiniFlameBitmap: Bitmap? = null

    suspend fun updateWidgets(
        title: String,
        artist: String,
        artworkUri: String?,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long = 0,
        currentPosition: Long = 0
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)

        val liquidGlassIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, LiquidGlassWidgetReceiver::class.java)
        )
        val liquidGlassWideIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, LiquidGlassWideWidgetReceiver::class.java)
        )
        val auralysLandscapeIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, AuralysBlurWidgetReceiver::class.java)
        )
        val auralysSquareIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, AuralysBlurSquareWidgetReceiver::class.java)
        )

        if (liquidGlassIds.isEmpty() &&
            liquidGlassWideIds.isEmpty() &&
            auralysLandscapeIds.isEmpty() &&
            auralysSquareIds.isEmpty()
        ) {
            return
        }

        val normalizedArtworkUri = resolveArtworkUrl(artworkUri)
        if (!hasInitializedArtCache || normalizedArtworkUri != cachedArtworkUri) {
            val loadedArt = normalizedArtworkUri?.let { loadAlbumArt(it, 480) }
            cachedArtworkUri = normalizedArtworkUri
            cachedAlbumArt = loadedArt
            hasInitializedArtCache = true

            // Invalidate derived artwork caches so they lazily rebuild only for active widget types
            cachedFramedGlassCover = null
            cachedGlassBackdropFull = null
            cachedGlassBackdropWide = null
            cachedGlassBackdropSquare = null
            cachedAuralysBackdropLandscape = null
            cachedAuralysBackdropSquare = null
            cachedAuralysCover = null
        }

        val albumArt = cachedAlbumArt

        // 1. Update Liquid Glass Player (4x2 / Resizable)
        if (liquidGlassIds.isNotEmpty()) {
            val backdropFull = cachedGlassBackdropFull
                ?: renderLiquidGlassBackdrop(albumArt, width = 640, height = 310, cornerRadius = 68f).also {
                    cachedGlassBackdropFull = it
                }
            val backdropWide = cachedGlassBackdropWide
                ?: renderLiquidGlassBackdrop(albumArt, width = 680, height = 164, cornerRadius = 82f).also {
                    cachedGlassBackdropWide = it
                }
            val backdropSquare = cachedGlassBackdropSquare
                ?: renderLiquidGlassBackdrop(albumArt, width = 340, height = 340, cornerRadius = 72f).also {
                    cachedGlassBackdropSquare = it
                }
            val framedCover = cachedFramedGlassCover
                ?: WidgetBitmapUtils.renderFramedGlassCover(context, albumArt, 240).also {
                    cachedFramedGlassCover = it
                }

            liquidGlassIds.forEach { widgetId ->
                val options = appWidgetManager.getAppWidgetOptions(widgetId)
                val views = createLiquidGlassRemoteViewsForSize(
                    options = options,
                    title = title,
                    artist = artist,
                    albumArt = albumArt,
                    framedCover = framedCover,
                    backdropFull = backdropFull,
                    backdropWide = backdropWide,
                    backdropSquare = backdropSquare,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        // 2. Update Liquid Glass Pill (4x1 Wide)
        if (liquidGlassWideIds.isNotEmpty()) {
            val backdropWide = cachedGlassBackdropWide
                ?: renderLiquidGlassBackdrop(albumArt, width = 680, height = 164, cornerRadius = 82f).also {
                    cachedGlassBackdropWide = it
                }
            val wideViews = createLiquidGlassWideRemoteViews(
                title = title,
                artist = artist,
                albumArt = albumArt,
                backdropWide = backdropWide,
                isPlaying = isPlaying,
                isLiked = isLiked,
                duration = duration,
                currentPosition = currentPosition,
                forWideReceiver = true
            )
            liquidGlassWideIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, wideViews)
            }
        }

        // 3. Update Auralys Blur + Streak Flame Widgets (4x2 Landscape & 2x2/3x2 Square)
        if (auralysLandscapeIds.isNotEmpty() || auralysSquareIds.isNotEmpty()) {
            val streakDays = StreakManager.getCurrentStreakFast(context)
            val miniFlame = if (streakDays == cachedStreakDays && cachedMiniFlameBitmap != null) {
                cachedMiniFlameBitmap!!
            } else {
                FlameBitmapRenderer.render(streakDays, 64).also {
                    cachedStreakDays = streakDays
                    cachedMiniFlameBitmap = it
                }
            }

            val sharpCover = cachedAuralysCover ?: run {
                val raw = albumArt ?: WidgetBitmapUtils.loadDefaultMusicIconBitmap(context, 200)
                val rounded = WidgetBitmapUtils.clipRoundedRect(raw, 200, 200, 48f)
                if (albumArt == null) raw.recycle()
                cachedAuralysCover = rounded
                rounded
            }

            val cornerPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0f else 64f

            if (auralysLandscapeIds.isNotEmpty()) {
                val blurLandscape = cachedAuralysBackdropLandscape
                    ?: WidgetBitmapUtils.renderBlurredCoverBackdrop(albumArt, 600, 280, cornerPx).also {
                        cachedAuralysBackdropLandscape = it
                    }
                val landscapeViews = createAuralysLandscapeRemoteViews(
                    title = title,
                    artist = artist,
                    coverBitmap = sharpCover,
                    backdropBitmap = blurLandscape,
                    flameBitmap = miniFlame,
                    streakDays = streakDays,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition
                )
                auralysLandscapeIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, landscapeViews)
                }
            }

            if (auralysSquareIds.isNotEmpty()) {
                val blurSquare = cachedAuralysBackdropSquare
                    ?: WidgetBitmapUtils.renderBlurredCoverBackdrop(albumArt, 400, 400, cornerPx).also {
                        cachedAuralysBackdropSquare = it
                    }
                val squareViews = createAuralysSquareRemoteViews(
                    title = title,
                    artist = artist,
                    coverBitmap = sharpCover,
                    backdropBitmap = blurSquare,
                    flameBitmap = miniFlame,
                    streakDays = streakDays,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition
                )
                auralysSquareIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, squareViews)
                }
            }
        }
    }

    private fun createAuralysLandscapeRemoteViews(
        title: String,
        artist: String,
        coverBitmap: Bitmap,
        backdropBitmap: Bitmap,
        flameBitmap: Bitmap,
        streakDays: Int,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_auralys_blur_landscape)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setInt(R.id.widget_auralys_root, "setBackgroundResource", R.drawable.bg_widget_auralys_clip)
            views.setBoolean(R.id.widget_auralys_root, "setClipToOutline", true)
        } else {
            views.setInt(R.id.widget_auralys_root, "setBackgroundResource", android.R.color.transparent)
        }

        views.setImageViewBitmap(R.id.widget_auralys_backdrop, backdropBitmap)
        views.setImageViewBitmap(R.id.widget_auralys_cover, coverBitmap)
        views.setTextViewText(R.id.widget_auralys_title, title)
        views.setTextViewText(R.id.widget_auralys_artist, artist)
        views.setImageViewBitmap(R.id.widget_auralys_streak_icon, flameBitmap)
        views.setTextViewText(R.id.widget_auralys_streak_count, streakDays.toString())

        val likeIcon = if (isLiked) {
            R.drawable.ic_widget_auralys_heart_filled
        } else {
            R.drawable.ic_widget_auralys_heart_outline
        }
        views.setImageViewResource(R.id.widget_auralys_like, likeIcon)

        val playPauseIcon = if (isPlaying) {
            R.drawable.ic_widget_pause_black
        } else {
            R.drawable.ic_widget_play_black
        }
        views.setImageViewResource(R.id.widget_auralys_play_pause, playPauseIcon)

        val safePos = currentPosition.coerceAtLeast(0L)
        val safeDur = duration.coerceAtLeast(0L)
        val progress = if (safeDur > 0L) {
            ((safePos.toDouble() / safeDur.toDouble()) * 10000).toInt().coerceIn(0, 10000)
        } else 0
        views.setProgressBar(R.id.widget_auralys_progress, 10000, progress, false)
        views.setTextViewText(R.id.widget_auralys_pos, WidgetBitmapUtils.formatDurationMs(safePos))
        views.setTextViewText(R.id.widget_auralys_dur, WidgetBitmapUtils.formatDurationMs(safeDur))

        val openAppIntent = getOpenAppIntent()
        views.setOnClickPendingIntent(R.id.widget_auralys_cover, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_auralys_info_container, openAppIntent)
        views.setOnClickPendingIntent(
            R.id.widget_auralys_like,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_LIKE,
                400
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_prev,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_PREVIOUS,
                400
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_play_pause,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_PLAY_PAUSE,
                400
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_next,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_NEXT,
                400
            )
        )

        return views
    }

    private fun createAuralysSquareRemoteViews(
        title: String,
        artist: String,
        coverBitmap: Bitmap,
        backdropBitmap: Bitmap,
        flameBitmap: Bitmap,
        streakDays: Int,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_auralys_blur_square)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setInt(R.id.widget_auralys_sq_root, "setBackgroundResource", R.drawable.bg_widget_auralys_clip)
            views.setBoolean(R.id.widget_auralys_sq_root, "setClipToOutline", true)
        } else {
            views.setInt(R.id.widget_auralys_sq_root, "setBackgroundResource", android.R.color.transparent)
        }

        views.setImageViewBitmap(R.id.widget_auralys_sq_backdrop, backdropBitmap)
        views.setImageViewBitmap(R.id.widget_auralys_sq_cover, coverBitmap)
        views.setTextViewText(R.id.widget_auralys_sq_title, title)
        views.setTextViewText(R.id.widget_auralys_sq_artist, artist)
        views.setImageViewBitmap(R.id.widget_auralys_sq_streak_icon, flameBitmap)
        views.setTextViewText(R.id.widget_auralys_sq_streak_count, streakDays.toString())

        val likeIcon = if (isLiked) {
            R.drawable.ic_widget_auralys_heart_filled
        } else {
            R.drawable.ic_widget_auralys_heart_outline
        }
        views.setImageViewResource(R.id.widget_auralys_sq_like, likeIcon)

        val playPauseIcon = if (isPlaying) {
            R.drawable.ic_widget_pause_black
        } else {
            R.drawable.ic_widget_play_black
        }
        views.setImageViewResource(R.id.widget_auralys_sq_play_pause, playPauseIcon)

        val safePos = currentPosition.coerceAtLeast(0L)
        val safeDur = duration.coerceAtLeast(0L)
        val progress = if (safeDur > 0L) {
            ((safePos.toDouble() / safeDur.toDouble()) * 10000).toInt().coerceIn(0, 10000)
        } else 0
        views.setProgressBar(R.id.widget_auralys_sq_progress, 10000, progress, false)
        views.setTextViewText(R.id.widget_auralys_sq_pos, WidgetBitmapUtils.formatDurationMs(safePos))
        views.setTextViewText(R.id.widget_auralys_sq_dur, WidgetBitmapUtils.formatDurationMs(safeDur))

        val openAppIntent = getOpenAppIntent()
        views.setOnClickPendingIntent(R.id.widget_auralys_sq_header, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_auralys_sq_cover, openAppIntent)
        views.setOnClickPendingIntent(
            R.id.widget_auralys_sq_like,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurSquareWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_LIKE,
                500
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_sq_prev,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurSquareWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_PREVIOUS,
                500
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_sq_play_pause,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurSquareWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_PLAY_PAUSE,
                500
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_auralys_sq_next,
            AuralysBlurWidgetReceiver.getActionIntent(
                context,
                AuralysBlurSquareWidgetReceiver::class.java,
                AuralysBlurWidgetReceiver.ACTION_AURALYS_NEXT,
                500
            )
        )

        return views
    }

    private fun createLiquidGlassRemoteViewsForSize(
        options: Bundle,
        title: String,
        artist: String,
        albumArt: Bitmap?,
        framedCover: Bitmap,
        backdropFull: Bitmap,
        backdropWide: Bitmap,
        backdropSquare: Bitmap,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)

        return when {
            minWidth in 1..179 && minHeight in 1..99 -> {
                createLiquidGlassSquareRemoteViews(title, albumArt, backdropSquare, isPlaying, duration, currentPosition)
            }
            minWidth >= 180 && minHeight in 1..89 -> {
                createLiquidGlassWideRemoteViews(
                    title = title,
                    artist = artist,
                    albumArt = albumArt,
                    backdropWide = backdropWide,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition,
                    forWideReceiver = false
                )
            }
            else -> {
                createLiquidGlassFullRemoteViews(
                    title = title,
                    artist = artist,
                    framedCover = framedCover,
                    backdropFull = backdropFull,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition
                )
            }
        }
    }

    private fun createLiquidGlassFullRemoteViews(
        title: String,
        artist: String,
        framedCover: Bitmap,
        backdropFull: Bitmap,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_liquid_glass)

        views.setImageViewBitmap(R.id.widget_glass_backdrop, backdropFull)
        views.setTextViewText(R.id.widget_glass_song_title, title)
        views.setTextViewText(R.id.widget_glass_artist_name, artist)
        views.setImageViewBitmap(R.id.widget_glass_album_art, framedCover)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_glass_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_glass_like_button, likeIcon)

        val progress = if (duration > 0) {
            ((currentPosition.toDouble() / duration.toDouble()) * 10000).toInt().coerceIn(0, 10000)
        } else 0
        views.setProgressBar(R.id.widget_glass_progress, 10000, progress, false)

        val openAppIntent = getOpenAppIntent()
        views.setOnClickPendingIntent(R.id.widget_glass_album_art, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_glass_open_app, openAppIntent)
        views.setOnClickPendingIntent(
            R.id.widget_glass_play_pause,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PLAY_PAUSE)
        )
        views.setOnClickPendingIntent(
            R.id.widget_glass_previous,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PREVIOUS)
        )
        views.setOnClickPendingIntent(
            R.id.widget_glass_next,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_NEXT)
        )
        views.setOnClickPendingIntent(
            R.id.widget_glass_like_button,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_LIKE)
        )

        return views
    }

    private fun createLiquidGlassWideRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        backdropWide: Bitmap,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long,
        forWideReceiver: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_liquid_glass_wide)

        views.setImageViewBitmap(R.id.widget_glass_wide_backdrop, backdropWide)
        views.setTextViewText(R.id.widget_glass_wide_song_title, title)
        views.setTextViewText(R.id.widget_glass_wide_artist_name, artist)

        val progressFraction = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val discBitmap = WidgetBitmapUtils.renderCircularGlassDisc(
            context = context,
            sourceArt = albumArt,
            progressFraction = progressFraction,
            sizePx = 200
        )
        views.setImageViewBitmap(R.id.widget_glass_wide_album_art, discBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_glass_wide_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_glass_wide_like_button, likeIcon)

        val progress = (progressFraction * 10000).toInt().coerceIn(0, 10000)
        views.setProgressBar(R.id.widget_glass_wide_progress, 10000, progress, false)

        views.setOnClickPendingIntent(R.id.widget_glass_wide_album_art, getOpenAppIntent())
        if (forWideReceiver) {
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_play_pause,
                LiquidGlassWideWidgetReceiver.getActionIntent(context, LiquidGlassWideWidgetReceiver.ACTION_LIQUID_GLASS_WIDE_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_previous,
                LiquidGlassWideWidgetReceiver.getActionIntent(context, LiquidGlassWideWidgetReceiver.ACTION_LIQUID_GLASS_WIDE_PREVIOUS)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_next,
                LiquidGlassWideWidgetReceiver.getActionIntent(context, LiquidGlassWideWidgetReceiver.ACTION_LIQUID_GLASS_WIDE_NEXT)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_like_button,
                LiquidGlassWideWidgetReceiver.getActionIntent(context, LiquidGlassWideWidgetReceiver.ACTION_LIQUID_GLASS_WIDE_LIKE)
            )
        } else {
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_play_pause,
                LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_previous,
                LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PREVIOUS)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_next,
                LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_NEXT)
            )
            views.setOnClickPendingIntent(
                R.id.widget_glass_wide_like_button,
                LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_LIKE)
            )
        }

        return views
    }

    private fun createLiquidGlassSquareRemoteViews(
        title: String,
        albumArt: Bitmap?,
        backdropSquare: Bitmap,
        isPlaying: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_liquid_glass_square)

        views.setImageViewBitmap(R.id.widget_glass_square_backdrop, backdropSquare)
        views.setTextViewText(R.id.widget_glass_square_title, title)

        val progressFraction = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val discBitmap = WidgetBitmapUtils.renderCircularGlassDisc(
            context = context,
            sourceArt = albumArt,
            progressFraction = progressFraction,
            sizePx = 200
        )
        views.setImageViewBitmap(R.id.widget_glass_square_album_art, discBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_glass_square_play_pause, playPauseIcon)

        views.setOnClickPendingIntent(R.id.widget_glass_square_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(
            R.id.widget_glass_square_play_pause,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PLAY_PAUSE)
        )
        views.setOnClickPendingIntent(
            R.id.widget_glass_square_previous,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_PREVIOUS)
        )
        views.setOnClickPendingIntent(
            R.id.widget_glass_square_next,
            LiquidGlassWidgetReceiver.getActionIntent(context, LiquidGlassWidgetReceiver.ACTION_LIQUID_GLASS_NEXT)
        )

        return views
    }

    private fun renderLiquidGlassBackdrop(
        albumArt: Bitmap?,
        width: Int,
        height: Int,
        cornerRadius: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val inset = 3f
        val rect = RectF(inset, inset, width - inset, height - inset)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.argb(24, 255, 255, 255),
                    Color.argb(10, 210, 245, 255),
                    Color.argb(18, 12, 18, 30)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, basePaint)

        if (albumArt != null) {
            try {
                val tiny = WidgetBitmapUtils.centerCropBitmap(albumArt, 24, 16)
                val blurred = Bitmap.createScaledBitmap(tiny, width, height, true)
                val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 26
                }
                canvas.drawBitmap(blurred, 0f, 0f, artPaint)
                if (blurred != tiny) blurred.recycle()
                if (tiny != albumArt) tiny.recycle()
            } catch (_: Exception) {
            }
        }

        val topDomeHeight = height * 0.38f
        val topDomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, inset, 0f, topDomeHeight,
                intArrayOf(
                    Color.argb(78, 255, 255, 255),
                    Color.argb(20, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(inset, inset, width - inset, topDomeHeight, topDomePaint)

        val causticTop = height * 0.68f
        val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, causticTop, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(36, 100, 233, 255),
                    Color.argb(30, 196, 181, 253)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(inset, causticTop, width - inset, height - inset, causticPaint)

        val innerRimRect = RectF(inset + 3.5f, inset + 3.5f, width - inset - 3.5f, height - inset - 3.5f)
        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.argb(52, 255, 255, 255),
                    Color.argb(24, 100, 233, 255),
                    Color.argb(12, 255, 255, 255),
                    Color.argb(38, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            innerRimRect,
            (cornerRadius - 3.5f).coerceAtLeast(8f),
            (cornerRadius - 3.5f).coerceAtLeast(8f),
            innerRimPaint
        )

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.argb(235, 255, 255, 255),
                    Color.argb(190, 100, 233, 252),
                    Color.argb(90, 255, 255, 255),
                    Color.argb(165, 167, 139, 250),
                    Color.argb(215, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.28f, 0.52f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

        val glintWidth = width * 0.72f
        val glintStartX = (width - glintWidth) / 2f
        val topGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                glintStartX, 0f, glintStartX + glintWidth, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(245, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(glintStartX, inset + 1.2f, glintStartX + glintWidth, inset + 1.2f, topGlintPaint)

        val bottomGlintWidth = width * 0.56f
        val bottomStartX = (width - bottomGlintWidth) / 2f
        val bottomGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                bottomStartX, 0f, bottomStartX + bottomGlintWidth, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(165, 100, 233, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(bottomStartX, height - inset - 1.2f, bottomStartX + bottomGlintWidth, height - inset - 1.2f, bottomGlintPaint)

        return output
    }

    private suspend fun loadAlbumArt(artworkUri: String, size: Int = 480): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(size, size)
                    .allowHardware(false)
                    .crossfade(false)
                    .build()
                val result = imageLoader.execute(request)
                result.image?.toBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun getOpenAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
