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
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.ikyvortex.vortexmusic.MainActivity
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.db.MusicDatabase
import com.ikyvortex.vortexmusic.ui.utils.resolveArtworkUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VortexMusicWidgetManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase
) {
    private data class RecentWidgetSong(
        val songId: String,
        val bitmap: Bitmap
    )

    private val imageLoader by lazy {
        ImageLoader.Builder(context)
            .crossfade(false)
            .build()
    }

    private var cachedArtworkUri: String? = null
    private var cachedAlbumArt: Bitmap? = null
    private var cachedGlassBackdropFull: Bitmap? = null
    private var cachedGlassBackdropWide: Bitmap? = null
    private var cachedGlassBackdropSquare: Bitmap? = null
    private var cachedMiCardBackdrop: Bitmap? = null
    private var cachedRecentSongs: List<RecentWidgetSong> = emptyList()
    private var lastRecentSongsFetchMs: Long = 0L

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
        val normalizedArtworkUri = resolveArtworkUrl(artworkUri)

        val albumArt: Bitmap?

        val artworkChanged = normalizedArtworkUri != cachedArtworkUri || cachedAlbumArt == null
        if (!artworkChanged && normalizedArtworkUri != null) {
            albumArt = cachedAlbumArt
        } else {
            albumArt = normalizedArtworkUri?.let { loadAlbumArt(it, 360) }
            cachedArtworkUri = normalizedArtworkUri
            cachedAlbumArt = albumArt
            cachedGlassBackdropFull = renderLiquidGlassBackdrop(albumArt, width = 640, height = 310, cornerRadius = 68f)
            cachedGlassBackdropWide = renderLiquidGlassBackdrop(albumArt, width = 680, height = 164, cornerRadius = 82f)
            cachedGlassBackdropSquare = renderLiquidGlassBackdrop(albumArt, width = 340, height = 340, cornerRadius = 72f)
            cachedMiCardBackdrop = renderMiCardBackdrop(albumArt, width = 640, height = 320, cornerRadius = 56f)
        }

        val glassBackdropFull = cachedGlassBackdropFull
            ?: renderLiquidGlassBackdrop(albumArt, width = 640, height = 310, cornerRadius = 68f).also {
                cachedGlassBackdropFull = it
            }
        val glassBackdropWide = cachedGlassBackdropWide
            ?: renderLiquidGlassBackdrop(albumArt, width = 680, height = 164, cornerRadius = 82f).also {
                cachedGlassBackdropWide = it
            }
        val glassBackdropSquare = cachedGlassBackdropSquare
            ?: renderLiquidGlassBackdrop(albumArt, width = 340, height = 340, cornerRadius = 72f).also {
                cachedGlassBackdropSquare = it
            }
        val miCardBackdrop = cachedMiCardBackdrop
            ?: renderMiCardBackdrop(albumArt, width = 640, height = 320, cornerRadius = 56f).also {
                cachedMiCardBackdrop = it
            }

        // 1. Update main music player widgets (restored Liquid Glass Capsule)
        val componentName = ComponentName(context, MusicWidgetReceiver::class.java)
        val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (widgetIds.isNotEmpty()) {
            widgetIds.forEach { widgetId ->
                val options = appWidgetManager.getAppWidgetOptions(widgetId)
                val views = createRemoteViewsForSize(
                    options,
                    title,
                    artist,
                    albumArt,
                    glassBackdropWide,
                    isPlaying,
                    isLiked,
                    duration,
                    currentPosition
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        // 2. Update compact square widgets
        val compactSquareComponentName = ComponentName(context, CompactSquareWidgetReceiver::class.java)
        val compactSquareWidgetIds = appWidgetManager.getAppWidgetIds(compactSquareComponentName)
        if (compactSquareWidgetIds.isNotEmpty()) {
            val compactSquareViews = createCompactSquareRemoteViews(albumArt, isPlaying)
            compactSquareWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, compactSquareViews)
            }
        }

        // 3. Update compact wide widgets
        val compactWideComponentName = ComponentName(context, CompactWideWidgetReceiver::class.java)
        val compactWideWidgetIds = appWidgetManager.getAppWidgetIds(compactWideComponentName)
        if (compactWideWidgetIds.isNotEmpty()) {
            val compactWideViews = createCompactWideRemoteViews(title, artist, albumArt, isPlaying, isLiked)
            compactWideWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, compactWideViews)
            }
        }

        // 4. Update Liquid Glass Player (4x2 / Resizable) widgets
        val liquidGlassComponentName = ComponentName(context, LiquidGlassWidgetReceiver::class.java)
        val liquidGlassWidgetIds = appWidgetManager.getAppWidgetIds(liquidGlassComponentName)
        if (liquidGlassWidgetIds.isNotEmpty()) {
            liquidGlassWidgetIds.forEach { widgetId ->
                val options = appWidgetManager.getAppWidgetOptions(widgetId)
                val views = createLiquidGlassRemoteViewsForSize(
                    options = options,
                    title = title,
                    artist = artist,
                    albumArt = albumArt,
                    backdropFull = glassBackdropFull,
                    backdropWide = glassBackdropWide,
                    backdropSquare = glassBackdropSquare,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = duration,
                    currentPosition = currentPosition
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        // 5. Update Liquid Glass Pill (4x1 Wide) widgets
        val liquidGlassWideComponentName = ComponentName(context, LiquidGlassWideWidgetReceiver::class.java)
        val liquidGlassWideWidgetIds = appWidgetManager.getAppWidgetIds(liquidGlassWideComponentName)
        if (liquidGlassWideWidgetIds.isNotEmpty()) {
            val wideViews = createLiquidGlassWideRemoteViews(
                title = title,
                artist = artist,
                albumArt = albumArt,
                backdropWide = glassBackdropWide,
                isPlaying = isPlaying,
                isLiked = isLiked,
                duration = duration,
                currentPosition = currentPosition
            )
            liquidGlassWideWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, wideViews)
            }
        }

        // 6. Update Mi Music Modern Card (4x2) widgets
        val miCardComponentName = ComponentName(context, MiCardWidgetReceiver::class.java)
        val miCardWidgetIds = appWidgetManager.getAppWidgetIds(miCardComponentName)
        if (miCardWidgetIds.isNotEmpty()) {
            val now = System.currentTimeMillis()
            if (artworkChanged || cachedRecentSongs.isEmpty() || now - lastRecentSongsFetchMs > 15_000L) {
                cachedRecentSongs = loadRecentSongsForMiCard()
                lastRecentSongsFetchMs = now
            }
            val miCardViews = createMiCardRemoteViews(
                title = title,
                artist = artist,
                albumArt = albumArt,
                backdrop = miCardBackdrop,
                recentSongs = cachedRecentSongs,
                isPlaying = isPlaying,
                isLiked = isLiked,
                duration = duration,
                currentPosition = currentPosition
            )
            miCardWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, miCardViews)
            }
        }
    }

    private fun createLiquidGlassRemoteViewsForSize(
        options: Bundle,
        title: String,
        artist: String,
        albumArt: Bitmap?,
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
                createLiquidGlassWideRemoteViews(title, artist, albumArt, backdropWide, isPlaying, isLiked, duration, currentPosition)
            }
            else -> {
                createLiquidGlassFullRemoteViews(title, artist, albumArt, backdropFull, isPlaying, isLiked, duration, currentPosition)
            }
        }
    }

    private fun createLiquidGlassFullRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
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

        val artBitmap = if (albumArt != null) {
            getRoundedCornerBitmap(albumArt, 48f)
        } else {
            getRoundedDefaultIcon(48f)
        }
        views.setImageViewBitmap(R.id.widget_glass_album_art, artBitmap)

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
        views.setOnClickPendingIntent(R.id.widget_glass_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_previous, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_next, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_like_button, getLikeIntent())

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
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_liquid_glass_wide)

        views.setImageViewBitmap(R.id.widget_glass_wide_backdrop, backdropWide)
        views.setTextViewText(R.id.widget_glass_wide_song_title, title)
        views.setTextViewText(R.id.widget_glass_wide_artist_name, artist)

        val progressFraction = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val discBitmap = renderCircularGlassDisc(
            sourceArt = albumArt ?: getRoundedDefaultIcon(0f),
            progressFraction = progressFraction
        )
        views.setImageViewBitmap(R.id.widget_glass_wide_album_art, discBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_glass_wide_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_glass_wide_like_button, likeIcon)

        val progress = (progressFraction * 10000).toInt().coerceIn(0, 10000)
        views.setProgressBar(R.id.widget_glass_wide_progress, 10000, progress, false)

        views.setOnClickPendingIntent(R.id.widget_glass_wide_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_wide_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_wide_previous, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_wide_next, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_wide_like_button, getLikeIntent())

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
        val discBitmap = renderCircularGlassDisc(
            sourceArt = albumArt ?: getRoundedDefaultIcon(0f),
            progressFraction = progressFraction
        )
        views.setImageViewBitmap(R.id.widget_glass_square_album_art, discBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_glass_square_play_pause, playPauseIcon)

        views.setOnClickPendingIntent(R.id.widget_glass_square_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_square_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_square_previous, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_square_next, getNextIntent())

        return views
    }

    /**
     * Ultra-clear crystal 3D Liquid Glass backdrop:
     * ~92% transparent water-lens body with delicate album tint, specular highlights,
     * and gleaming prismatic crystal border so the Home Screen wallpaper shines cleanly through.
     */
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

        // 1. Ultra-clear crystal water glass base (~92% transparent)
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

        // 2. Subtle airy refractive album art tint (~10% alpha so it stays crystal-clear without pixelation)
        if (albumArt != null) {
            try {
                val tiny = Bitmap.createScaledBitmap(albumArt, 24, 16, true)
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

        // 3. Top curved lens specular reflection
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

        // 4. Bottom cyan/crystal water caustic shimmer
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

        // 5. Inner 3D bent-glass thickness ring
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

        // 6. Gleaming Prismatic 3D Crystal Rim Border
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

        // 7. Top & bottom razor-sharp specular glint lines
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

    private fun renderCircularGlassDisc(
        sourceArt: Bitmap,
        progressFraction: Float
    ): Bitmap {
        val size = 180
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val center = size / 2f

        val artInset = 14f
        val artDiameter = (size - artInset * 2).toInt()
        val squareArt = getRoundedCornerBitmap(sourceArt, artDiameter / 2f)
        val scaledArt = Bitmap.createScaledBitmap(squareArt, artDiameter, artDiameter, true)
        val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(scaledArt, artInset, artInset, artPaint)
        if (scaledArt != squareArt) scaledArt.recycle()
        if (squareArt != sourceArt) squareArt.recycle()

        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = Color.argb(150, 255, 255, 255)
        }
        canvas.drawCircle(center, center, artDiameter / 2f, innerRimPaint)

        val strokeW = 8f
        val arcInset = strokeW / 2f + 2f
        val arcRect = RectF(arcInset, arcInset, size - arcInset, size - arcInset)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            color = Color.argb(75, 255, 255, 255)
        }
        canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

        if (progressFraction > 0.005f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    intArrayOf(
                        Color.WHITE,
                        Color.rgb(125, 240, 255),
                        Color.WHITE
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawArc(
                arcRect,
                -90f,
                (progressFraction * 360f).coerceIn(6f, 360f),
                false,
                progressPaint
            )
        }

        return output
    }

    private fun createRemoteViewsForSize(
        options: Bundle,
        title: String,
        artist: String,
        albumArt: Bitmap?,
        backdropWide: Bitmap,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)

        return when {
            minWidth in 1..159 && minHeight in 1..99 -> {
                createCompactSquareRemoteViews(albumArt, isPlaying)
            }
            else -> {
                createRemoteViews(title, artist, albumArt, backdropWide, isPlaying, isLiked, duration, currentPosition)
            }
        }
    }

    private fun createRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        backdropWide: Bitmap,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long = 0,
        currentPosition: Long = 0
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_music_player)

        views.setImageViewBitmap(R.id.widget_backdrop, backdropWide)
        views.setTextViewText(R.id.widget_song_title, title)
        views.setTextViewText(R.id.widget_artist_name, artist)

        val progressFraction = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val discBitmap = renderCircularGlassDisc(
            sourceArt = albumArt ?: getRoundedDefaultIcon(0f),
            progressFraction = progressFraction
        )
        views.setImageViewBitmap(R.id.widget_album_art, discBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_like_button, likeIcon)

        val progress = (progressFraction * 10000).toInt().coerceIn(0, 10000)
        views.setProgressBar(R.id.widget_progress, 10000, progress, false)

        views.setOnClickPendingIntent(R.id.widget_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_previous, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_next, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_like_button, getLikeIntent())

        return views
    }

    private suspend fun loadRecentSongsForMiCard(): List<RecentWidgetSong> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val recentEvents = database.events().first()
                val uniqueSongs = recentEvents
                    .map { it.song }
                    .distinctBy { it.song.id }
                    .take(4)

                uniqueSongs.map { song ->
                    val artUrl = resolveArtworkUrl(song.song.thumbnailUrl)
                    val bmp = artUrl?.let { loadAlbumArt(it, 160) }
                    val rounded = if (bmp != null) {
                        getRoundedCornerBitmap(bmp, 28f)
                    } else {
                        getRoundedDefaultIcon(28f)
                    }
                    RecentWidgetSong(songId = song.song.id, bitmap = rounded)
                }
            }.getOrElse { emptyList() }
        }
    }

    private fun renderMiCardBackdrop(
        albumArt: Bitmap?,
        width: Int,
        height: Int,
        cornerRadius: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val inset = 2f
        val rect = RectF(inset, inset, width - inset, height - inset)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        // Rich Mi Music modern dark card base
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.argb(242, 26, 32, 48),
                    Color.argb(245, 17, 22, 34),
                    Color.argb(248, 11, 15, 25)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, basePaint)

        // Ambient blurred album color wash
        if (albumArt != null) {
            try {
                val tiny = Bitmap.createScaledBitmap(albumArt, 20, 14, true)
                val blurred = Bitmap.createScaledBitmap(tiny, width, height, true)
                val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 68
                }
                canvas.drawBitmap(blurred, 0f, 0f, artPaint)
                if (blurred != tiny) blurred.recycle()
                if (tiny != albumArt) tiny.recycle()
            } catch (_: Exception) {
            }
        }

        // Top soft sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height * 0.45f,
                intArrayOf(
                    Color.argb(34, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheenPaint)
        canvas.restore()

        // Crisp subtle card border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.argb(120, 255, 255, 255),
                    Color.argb(60, 148, 163, 184),
                    Color.argb(95, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

        return output
    }

    private fun createMiCardRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        backdrop: Bitmap,
        recentSongs: List<RecentWidgetSong>,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_mi_music_card)

        views.setImageViewBitmap(R.id.widget_mi_card_backdrop, backdrop)
        views.setTextViewText(R.id.widget_mi_song_title, title)
        views.setTextViewText(R.id.widget_mi_artist_name, artist)

        val artBitmap = if (albumArt != null) {
            getRoundedCornerBitmap(albumArt, 44f)
        } else {
            getRoundedDefaultIcon(44f)
        }
        views.setImageViewBitmap(R.id.widget_mi_album_art, artBitmap)

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_black else R.drawable.ic_widget_play_black
        views.setImageViewResource(R.id.widget_mi_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_mi_like_button, likeIcon)

        val progress = if (duration > 0) {
            ((currentPosition.toDouble() / duration.toDouble()) * 10000).toInt().coerceIn(0, 10000)
        } else 0
        views.setProgressBar(R.id.widget_mi_progress, 10000, progress, false)

        val openAppIntent = getOpenAppIntent()
        views.setOnClickPendingIntent(R.id.widget_mi_album_art, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_mi_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_mi_previous, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_mi_next, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_mi_like_button, getLikeIntent())
        views.setOnClickPendingIntent(R.id.widget_mi_search_bar, openAppIntent)

        val slotIds = intArrayOf(
            R.id.widget_mi_recent_1,
            R.id.widget_mi_recent_2,
            R.id.widget_mi_recent_3,
            R.id.widget_mi_recent_4
        )
        if (recentSongs.isNotEmpty()) {
            views.setViewVisibility(R.id.widget_mi_recent_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_mi_search_bar, View.GONE)
            slotIds.forEachIndexed { index, viewId ->
                val item = recentSongs.getOrNull(index)
                if (item != null) {
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setImageViewBitmap(viewId, item.bitmap)
                    views.setOnClickPendingIntent(viewId, getMiCardPlaySongIntent(item.songId, index))
                } else {
                    views.setViewVisibility(viewId, View.INVISIBLE)
                    views.setOnClickPendingIntent(viewId, openAppIntent)
                }
            }
        } else {
            views.setViewVisibility(R.id.widget_mi_recent_row, View.GONE)
            views.setViewVisibility(R.id.widget_mi_search_bar, View.VISIBLE)
        }

        return views
    }

    private fun getMiCardPlaySongIntent(songId: String, slotIndex: Int): PendingIntent {
        val intent = Intent(context, MiCardWidgetReceiver::class.java).apply {
            action = MiCardWidgetReceiver.ACTION_MI_CARD_PLAY_SONG
            putExtra(MiCardWidgetReceiver.EXTRA_SONG_ID, songId)
        }
        return PendingIntent.getBroadcast(
            context,
            310 + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun loadAlbumArt(artworkUri: String, size: Int = 360): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(size, size)
                    .allowHardware(false)
                    .crossfade(300)
                    .build()
                val result = imageLoader.execute(request)
                result.image?.toBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadius: Float): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val xOffset = (bitmap.width - size) / 2
        val yOffset = (bitmap.height - size) / 2
        val squareBitmap = Bitmap.createBitmap(bitmap, xOffset, yOffset, size, size)

        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            shader = BitmapShader(squareBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)

        if (squareBitmap != bitmap) {
            squareBitmap.recycle()
        }

        return output
    }

    private fun createCompactSquareRemoteViews(
        albumArt: Bitmap?,
        isPlaying: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_square)

        if (albumArt != null) {
            val roundedAlbumArt = getRoundedCornerBitmap(albumArt, 0f)
            views.setImageViewBitmap(R.id.widget_compact_album_art, roundedAlbumArt)
        } else {
            views.setImageViewBitmap(R.id.widget_compact_album_art, getRoundedDefaultIcon(0f))
        }

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_low else R.drawable.ic_widget_play_low
        views.setImageViewResource(R.id.widget_compact_play_pause, playPauseIcon)

        views.setOnClickPendingIntent(R.id.widget_compact_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_compact_play_container, getCompactSquarePlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_compact_previous, getCompactSquarePreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_compact_next, getCompactSquareNextIntent())

        return views
    }

    private fun createCompactWideRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_wide)

        views.setTextViewText(R.id.widget_wide_song_title, title)
        views.setTextViewText(R.id.widget_wide_artist_name, artist)

        if (albumArt != null) {
            val roundedAlbumArt = getRoundedCornerBitmap(albumArt, 48f)
            views.setImageViewBitmap(R.id.widget_wide_album_art, roundedAlbumArt)
        } else {
            views.setImageViewBitmap(R.id.widget_wide_album_art, getRoundedDefaultIcon(48f))
        }

        val playPauseIcon = if (isPlaying) R.drawable.ic_widget_pause_low else R.drawable.ic_widget_play_low
        views.setImageViewResource(R.id.widget_wide_play_pause, playPauseIcon)

        val likeIcon = if (isLiked) R.drawable.ic_widget_heart_nav else R.drawable.ic_widget_heart_outline_nav
        views.setImageViewResource(R.id.widget_wide_like_button, likeIcon)

        views.setOnClickPendingIntent(R.id.widget_wide_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_wide_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_wide_like_button, getLikeIntent())

        return views
    }

    private fun getRoundedDefaultIcon(cornerRadius: Float): Bitmap {
        val drawable = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_widget_music_logo)
            ?: context.packageManager.getApplicationIcon(context.packageName)
        val size = 300
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return getRoundedCornerBitmap(bitmap, cornerRadius)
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

    private fun getPlayPauseIntent(): PendingIntent {
        val intent = Intent(context, MusicWidgetReceiver::class.java).apply {
            action = MusicWidgetReceiver.ACTION_PLAY_PAUSE
        }
        return PendingIntent.getBroadcast(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getLikeIntent(): PendingIntent {
        val intent = Intent(context, MusicWidgetReceiver::class.java).apply {
            action = MusicWidgetReceiver.ACTION_LIKE
        }
        return PendingIntent.getBroadcast(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getPreviousIntent(): PendingIntent {
        val intent = Intent(context, MusicWidgetReceiver::class.java).apply {
            action = MusicWidgetReceiver.ACTION_PREVIOUS
        }
        return PendingIntent.getBroadcast(
            context,
            9,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getNextIntent(): PendingIntent {
        val intent = Intent(context, MusicWidgetReceiver::class.java).apply {
            action = MusicWidgetReceiver.ACTION_NEXT
        }
        return PendingIntent.getBroadcast(
            context,
            10,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getCompactSquarePlayPauseIntent(): PendingIntent {
        val intent = Intent(context, CompactSquareWidgetReceiver::class.java).apply {
            action = CompactSquareWidgetReceiver.ACTION_COMPACT_SQUARE_PLAY_PAUSE
        }
        return PendingIntent.getBroadcast(
            context,
            6,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getCompactWidePlayPauseIntent(): PendingIntent {
        val intent = Intent(context, CompactWideWidgetReceiver::class.java).apply {
            action = CompactWideWidgetReceiver.ACTION_COMPACT_WIDE_PLAY_PAUSE
        }
        return PendingIntent.getBroadcast(
            context,
            7,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getCompactWideLikeIntent(): PendingIntent {
        val intent = Intent(context, CompactWideWidgetReceiver::class.java).apply {
            action = CompactWideWidgetReceiver.ACTION_COMPACT_WIDE_LIKE
        }
        return PendingIntent.getBroadcast(
            context,
            8,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getCompactSquarePreviousIntent(): PendingIntent {
        val intent = Intent(context, CompactSquareWidgetReceiver::class.java).apply {
            action = CompactSquareWidgetReceiver.ACTION_COMPACT_SQUARE_PREVIOUS
        }
        return PendingIntent.getBroadcast(
            context,
            12,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getCompactSquareNextIntent(): PendingIntent {
        val intent = Intent(context, CompactSquareWidgetReceiver::class.java).apply {
            action = CompactSquareWidgetReceiver.ACTION_COMPACT_SQUARE_NEXT
        }
        return PendingIntent.getBroadcast(
            context,
            13,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
