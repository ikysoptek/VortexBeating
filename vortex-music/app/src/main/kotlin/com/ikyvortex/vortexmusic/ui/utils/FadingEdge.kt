/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.utils

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

fun Modifier.fadingEdge(
    left: Dp? = null,
    top: Dp? = null,
    right: Dp? = null,
    bottom: Dp? = null,
) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (top != null) {
            val topPx = top.toPx().coerceAtLeast(1f)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.28f to Color.Black.copy(alpha = 0.22f),
                    0.60f to Color.Black.copy(alpha = 0.68f),
                    0.85f to Color.Black.copy(alpha = 0.93f),
                    1.0f to Color.Black,
                    startY = 0f,
                    endY = topPx,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        if (bottom != null) {
            val bottomPx = bottom.toPx().coerceAtLeast(1f)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black,
                    0.15f to Color.Black.copy(alpha = 0.93f),
                    0.40f to Color.Black.copy(alpha = 0.68f),
                    0.72f to Color.Black.copy(alpha = 0.22f),
                    1.0f to Color.Transparent,
                    startY = size.height - bottomPx,
                    endY = size.height,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        if (left != null) {
            drawRect(
                brush =
                Brush.horizontalGradient(
                    colors =
                    listOf(
                        Color.Black,
                        Color.Transparent,
                    ),
                    startX = 0f,
                    endX = left.toPx(),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        if (right != null) {
            drawRect(
                brush =
                Brush.horizontalGradient(
                    colors =
                    listOf(
                        Color.Transparent,
                        Color.Black,
                    ),
                    startX = size.width - right.toPx(),
                    endX = size.width,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

fun Modifier.fadingEdge(
    horizontal: Dp? = null,
    vertical: Dp? = null,
) = fadingEdge(
    left = horizontal,
    right = horizontal,
    top = vertical,
    bottom = vertical,
)
