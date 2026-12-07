/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.ikyvortex.vortexmusic.constants.ReduceMotionKey
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animasi masuk berurutan (staggered slide-up + fade-in dengan spring halus)
 * untuk kartu Bento-Grid dan item menu Pengaturan.
 * Menghormati preferensi "Kurangi gerakan" (ReduceMotionKey).
 */
@Composable
fun StaggeredSlideFade(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion by rememberPreference(ReduceMotionKey, defaultValue = false)

    if (reduceMotion) {
        Box(modifier = modifier) { content() }
        return
    }

    val alphaAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(28f) }

    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 12) * 45L))
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        launch {
            offsetYAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 380f
                )
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
        }
    ) {
        content()
    }
}
