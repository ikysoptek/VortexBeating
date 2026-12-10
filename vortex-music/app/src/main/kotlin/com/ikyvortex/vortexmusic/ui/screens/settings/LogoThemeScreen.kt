package com.ikyvortex.vortexmusic.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.constants.AppLogoThemeKey
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme
import com.ikyvortex.vortexmusic.utils.LauncherIconManager
import com.ikyvortex.vortexmusic.utils.LauncherIconStyle
import com.ikyvortex.vortexmusic.utils.rememberEnumPreference

/** Emblem Vortex baru (tanpa sayap): dua cincin orbit terbuka + cakram inti + satu titik orbit. */
@Composable
private fun LogoEmblemPreview(style: LauncherIconStyle, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.width / 108f
        val c = Offset(54f * u, 54f * u)
        fun pt(r: Float, deg: Float): Offset {
            val a = Math.toRadians(deg.toDouble())
            return Offset(c.x + (r * u * Math.cos(a)).toFloat(), c.y + (r * u * Math.sin(a)).toFloat())
        }
        drawArc(
            color = style.fgPrimary, startAngle = -90f, sweepAngle = 290f, useCenter = false,
            topLeft = Offset(c.x - 26f * u, c.y - 26f * u), size = Size(52f * u, 52f * u),
            style = Stroke(width = 2.6f * u, cap = StrokeCap.Round)
        )
        drawArc(
            color = style.fgSecondary, startAngle = 90f, sweepAngle = 250f, useCenter = false,
            topLeft = Offset(c.x - 17f * u, c.y - 17f * u), size = Size(34f * u, 34f * u),
            style = Stroke(width = 2f * u, cap = StrokeCap.Round)
        )
        if (style.isOutline) {
            drawCircle(style.fgPrimary.copy(alpha = 0.2f), radius = 9f * u, center = c)
            drawCircle(style.fgPrimary, radius = 9f * u, center = c, style = Stroke(width = 2f * u))
        } else {
            drawCircle(style.fgPrimary, radius = 9f * u, center = c)
        }
        drawCircle(style.bgStart, radius = 2.6f * u, center = c)
        drawCircle(style.fgSecondary, radius = 2.4f * u, center = pt(26f, -90f))
    }
}


private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLogoStyleBackground(
    themeName: String,
    primary: Color,
    secondary: Color
) {
    val w = size.width
    val h = size.height
    val name = themeName.lowercase()
    when {
        "cyber" in name || "neon" in name || "aurora" in name -> {
            // Cyberpunk / Neon grid + glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.65f
                )
            )
            val step = w / 6f
            for (i in 1..5) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(step * i, 0f), Offset(step * i, h), 1f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, step * i), Offset(w, step * i), 1f)
            }
        }
        "chrome" in name || "silver" in name || "gold" in name || "brass" in name || "luxury" in name -> {
            // Metallic diagonal sheen
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
        }
        "glass" in name || "frosted" in name || "liquid" in name -> {
            // Glassmorphism diagonal highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.22f),
                    radius = w * 0.55f
                )
            )
        }
        "vintage" in name || "retro" in name || "sepia" in name || "ivory" in name -> {
            // Retro corner vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.72f
                )
            )
        }
        else -> {
            // Subtle editorial top-left sheen
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.8f, h * 0.8f)
                )
            )
        }
    }
}

@Composable
fun LogoThemeScreen(navController: NavController) {
    val context = LocalContext.current
    var activeStyle by remember { mutableStateOf(LauncherIconManager.getCurrentStyle(context)) }
    val (_, setLogoAccent) = rememberEnumPreference(AppLogoThemeKey, AppLogoTheme.MONOCHROME_WHITE)
    val groups = remember { LauncherIconStyle.entries.groupBy { it.group } }
    val accent = Color(0xFFE8EAF0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060608))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                    .clickable { navController.navigateUp() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val p = Path().apply {
                        moveTo(size.width * 0.65f, size.height * 0.20f)
                        lineTo(size.width * 0.30f, size.height * 0.50f)
                        lineTo(size.width * 0.65f, size.height * 0.80f)
                    }
                    drawPath(
                        path = p,
                        color = Color.White,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = "Theme Logo", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${LauncherIconStyle.entries.size} tema \u2022 ikon & warna aksen aplikasi",
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 12.sp
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            groups.forEach { (groupName, styles) ->
                item(key = "hdr_$groupName", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = groupName.uppercase(),
                        color = Color.White.copy(alpha = 0.50f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                    )
                }
                items(styles.size, key = { styles[it].name }) { idx ->
                    val style = styles[idx]
                    val isSelected = style == activeStyle
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(shape)
                            .background(if (isSelected) Color.White.copy(alpha = 0.08f) else Color(0xFF0B0C10))
                            .border(
                                width = if (isSelected) 1.2.dp else 0.7.dp,
                                color = if (isSelected) accent else Color.White.copy(alpha = 0.08f),
                                shape = shape
                            )
                            .clickable {
                                activeStyle = style
                                LauncherIconManager.applyLauncherStyle(context, style)
                                // Accent dipisah: ganti logo tidak mengubah warna tema aplikasi
                                Toast.makeText(context, "Theme Logo: ${style.displayName}", Toast.LENGTH_SHORT).show()
                            }
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.linearGradient(colors = listOf(style.bgStart, style.bgEnd)))
                                .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            LogoEmblemPreview(style, Modifier.fillMaxSize())
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = style.displayName,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
