package com.ikyvortex.vortexmusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.widget.RemoteViews
import com.ikyvortex.vortexmusic.MainActivity
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.streak.StreakManager

class StreakWidgetReceiver : AppWidgetProvider() {

    private fun renderFlameBitmap(days: Int): Bitmap {
        val size = 180
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.56f

        val (outer, mid, core, glow) = when {
            days <= 0 -> listOf(Color.parseColor("#525866"), Color.parseColor("#7B8394"), Color.parseColor("#CBD5E1"), Color.parseColor("#64748B"))
            days <= 10 -> listOf(Color.parseColor("#FFB300"), Color.parseColor("#FFD54F"), Color.parseColor("#FFF9C4"), Color.parseColor("#FFC107"))
            days <= 30 -> listOf(Color.parseColor("#FF6D00"), Color.parseColor("#FF9E22"), Color.parseColor("#FFECB3"), Color.parseColor("#FF7A00"))
            days <= 70 -> listOf(Color.parseColor("#D83300"), Color.parseColor("#FF5722"), Color.parseColor("#FFCC80"), Color.parseColor("#E64A19"))
            days <= 100 -> listOf(Color.parseColor("#6D28D9"), Color.parseColor("#A855F7"), Color.parseColor("#F3E8FF"), Color.parseColor("#9333EA"))
            days <= 200 -> listOf(Color.parseColor("#0284C7"), Color.parseColor("#38BDF8"), Color.parseColor("#E0F2FE"), Color.parseColor("#38BDF8"))
            else -> listOf(Color.parseColor("#DB2777"), Color.parseColor("#8B5CF6"), Color.parseColor("#FEF08A"), Color.parseColor("#F43F5E"))
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy, size * 0.46f, Color.argb(120, Color.red(glow), Color.green(glow), Color.blue(glow)), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, size * 0.46f, p)

        val outerPath = Path().apply {
            moveTo(cx, size * 0.12f)
            cubicTo(size * 0.78f, size * 0.32f, size * 0.85f, size * 0.64f, cx, size * 0.88f)
            cubicTo(size * 0.15f, size * 0.64f, size * 0.22f, size * 0.30f, cx, size * 0.12f)
            close()
        }
        p.shader = LinearGradient(0f, size * 0.12f, 0f, size * 0.88f, intArrayOf(core, mid, outer), null, Shader.TileMode.CLAMP)
        c.drawPath(outerPath, p)

        val innerPath = Path().apply {
            moveTo(cx, size * 0.38f)
            cubicTo(size * 0.66f, size * 0.52f, size * 0.68f, size * 0.74f, cx, size * 0.85f)
            cubicTo(size * 0.32f, size * 0.74f, size * 0.34f, size * 0.52f, cx, size * 0.38f)
            close()
        }
        p.shader = RadialGradient(cx, size * 0.68f, size * 0.26f, intArrayOf(Color.WHITE, core, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawPath(innerPath, p)
        return bmp
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        StreakManager.ensureInitialized(context)
        val days = StreakManager.state.value.currentStreak
        val statusText = when {
            days <= 0 -> "Putar musik hari ini"
            days <= 10 -> "Percikan • Jaga ritme!"
            days <= 30 -> "Membara • Makin solid!"
            days <= 70 -> "Berkobar • Tanpa henti!"
            days <= 100 -> "Api Ungu • Legenda!"
            days <= 200 -> "Plasma Biru • On Fire!"
            else -> "Kosmik • Abadi Menyala"
        }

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
