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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.ikyvortex.vortexmusic.utils.LauncherIconManager
import com.ikyvortex.vortexmusic.utils.LauncherIconStyle

@Composable
fun LogoThemeScreen(navController: NavController) {
    val context = LocalContext.current
    var activeStyle by remember { mutableStateOf(LauncherIconManager.getCurrentStyle(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070A))
            .statusBarsPadding()
    ) {
        // Header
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
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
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
                Text(
                    text = "Theme Logo",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ubah gaya ikon aplikasi Vortex Music di beranda HP",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.sp
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(LauncherIconStyle.entries) { style ->
                val isSelected = style == activeStyle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.03f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            activeStyle = style
                            LauncherIconManager.applyLauncherStyle(context, style)
                            Toast.makeText(
                                context,
                                "Ikon beranda diubah ke ${style.displayName}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .padding(10.dp)
                ) {
                    // Preview Ikon Aplikasi
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(style.bgStart, style.bgEnd)
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize(0.72f)) {
                            val sx = size.width / 100f
                            val sy = size.height / 100f
                            val wings = Path().apply {
                                moveTo(50f * sx, 54f * sy)
                                cubicTo(45f * sx, 44f * sy, 31f * sx, 30f * sy, 12f * sx, 16f * sy)
                                lineTo(35f * sx, 37f * sy)
                                lineTo(17f * sx, 30f * sy)
                                lineTo(34f * sx, 43f * sy)
                                lineTo(21f * sx, 41f * sy)
                                lineTo(36f * sx, 49f * sy)
                                lineTo(27f * sx, 51f * sy)
                                lineTo(41f * sx, 56f * sy)
                                cubicTo(44f * sx, 58f * sy, 46f * sx, 61f * sy, 48f * sx, 65f * sy)
                                lineTo(37f * sx, 85f * sy)
                                lineTo(41f * sx, 85f * sy)
                                lineTo(50f * sx, 69f * sy)
                                lineTo(59f * sx, 85f * sy)
                                lineTo(63f * sx, 85f * sy)
                                lineTo(52f * sx, 65f * sy)
                                cubicTo(54f * sx, 61f * sy, 56f * sx, 58f * sy, 59f * sx, 56f * sy)
                                lineTo(73f * sx, 51f * sy)
                                lineTo(64f * sx, 49f * sy)
                                lineTo(79f * sx, 41f * sy)
                                lineTo(66f * sx, 43f * sy)
                                lineTo(83f * sx, 30f * sy)
                                lineTo(65f * sx, 37f * sy)
                                lineTo(88f * sx, 16f * sy)
                                cubicTo(69f * sx, 30f * sy, 55f * sx, 44f * sy, 50f * sx, 54f * sy)
                                close()
                            }
                            val crest = Path().apply {
                                moveTo(42f * sx, 46f * sy)
                                cubicTo(45f * sx, 42f * sy, 48f * sx, 43f * sy, 50f * sx, 47f * sy)
                                cubicTo(52f * sx, 43f * sy, 55f * sx, 42f * sy, 58f * sx, 46f * sy)
                                cubicTo(56f * sx, 51f * sy, 53f * sx, 54f * sy, 50f * sx, 56f * sy)
                                cubicTo(47f * sx, 54f * sy, 44f * sx, 51f * sy, 42f * sx, 46f * sy)
                                close()
                            }
                            val brush = Brush.linearGradient(
                                colors = listOf(style.fgPrimary, style.fgSecondary),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            )
                            if (style.isOutline) {
                                drawPath(path = wings, color = style.fgPrimary.copy(alpha = 0.16f))
                                drawPath(path = wings, brush = brush, style = Stroke(width = 2.dp.toPx()))
                                drawPath(path = crest, color = style.fgSecondary, style = Stroke(width = 1.6.dp.toPx()))
                            } else {
                                drawPath(path = wings, brush = brush)
                                drawPath(path = crest, color = style.fgSecondary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = style.displayName,
                        color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}
