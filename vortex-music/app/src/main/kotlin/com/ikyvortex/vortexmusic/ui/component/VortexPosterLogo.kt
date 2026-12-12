package com.ikyvortex.vortexmusic.ui.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.ui.theme.LocalExtendedThemeColors

@Composable
fun VortexPosterLogo(
    modifier: Modifier = Modifier,
    tint: Color = LocalExtendedThemeColors.current.logoColor,
    backgroundForContrast: Color? = null,
    customIconUri: String = LocalExtendedThemeColors.current.customIconUri,
    iconStyleDrawableRes: Int? = LocalExtendedThemeColors.current.iconStyleDrawableRes,
    followThemeTint: Boolean = true,
    shape: Shape = CircleShape,
    contentDescription: String? = "Vortex Music Logo",
) {
    val resId = iconStyleDrawableRes ?: R.drawable.small_icon
    Box(
        modifier = modifier.clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = if (followThemeTint) ColorFilter.tint(tint) else null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

fun loadTintedVortexLogoBitmap(
    context: Context,
    sizePx: Int = 128,
    backgroundForContrast: Color = Color(0xFF0A1622),
    explicitTint: Color? = null,
    followThemeTint: Boolean = true,
): Bitmap? = runCatching {
    val drawable = ContextCompat.getDrawable(context, R.drawable.small_icon)?.mutate() ?: return@runCatching null
    if (followThemeTint && explicitTint != null) {
        drawable.colorFilter = PorterDuffColorFilter(explicitTint.toArgb(), PorterDuff.Mode.SRC_IN)
    }
    val size = sizePx.coerceAtLeast(16)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    bmp
}.getOrNull()
