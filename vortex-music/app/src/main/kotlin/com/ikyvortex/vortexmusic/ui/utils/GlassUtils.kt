/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ikyvortex.vortexmusic.constants.LiquidGlassBlurRadiusKey
import com.ikyvortex.vortexmusic.constants.LiquidGlassCornerRadiusKey
import com.ikyvortex.vortexmusic.constants.LiquidGlassEffectKey
import com.ikyvortex.vortexmusic.constants.LiquidGlassOpacityKey
import com.ikyvortex.vortexmusic.ui.theme.LocalAppVisualStyle
import com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme
import com.ikyvortex.vortexmusic.ui.theme.SoftNotebookBackground
import com.ikyvortex.vortexmusic.ui.theme.SoftPalette
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.theme.softNeo
import com.ikyvortex.vortexmusic.utils.rememberPreference

/**
 * Vortex Obsidian Glass v2 Backdrop (#050507 obsidian black with subtle cyan zenith glow)
 * that also preserves Editorial (#08080A / #FBF9F5) and Soft Notebook styles.
 */
@Composable
fun GlassmorphicAmbientBackdrop(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    if (LocalSoftTheme.current) {
        SoftNotebookBackground(isDark = isDark, modifier = modifier)
        return
    }
    val bgColor = when {
        isEditorial && isDark -> Color(0xFF08080A)
        isEditorial && !isDark -> Color(0xFFFBF9F5)
        isDark -> VortexObsidianGlass.ObsidianBg
        else -> Color(0xFFF8FAFC)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                if (!isEditorial && isDark) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                VortexObsidianGlass.CyanNeon.copy(alpha = 0.065f),
                                Color(0xFF0D1117).copy(alpha = 0.25f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, -size.height * 0.06f),
                            radius = (size.width * 0.95f).coerceAtLeast(1f)
                        )
                    )
                }
            }
    )
}

/**
 * Reusable Vortex Obsidian Glass v2 surface modifier:
 * - Translucent dark obsidian glass fill (#0D1117 at 0.72 alpha)
 * - Subtle top-down glass reflection
 * - Crisp 0.8dp silver-cyan specular gradient border accented along the top rim
 */
@Composable
fun Modifier.obsidianGlassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    isHighlighted: Boolean = false,
    baseTint: Color? = null,
    accentCyan: Boolean = false,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    if (LocalSoftTheme.current || isEditorial) {
        return this.frostedGlassSurface(shape = shape, isHighlighted = isHighlighted, baseTint = baseTint)
    }

    val fill = baseTint ?: if (isDark) {
        VortexObsidianGlass.ObsidianSurface.copy(
            alpha = if (isHighlighted) 0.82f else VortexObsidianGlass.ObsidianSurfaceAlpha
        )
    } else {
        Color.White.copy(alpha = if (isHighlighted) 0.88f else 0.78f)
    }

    val topSheen = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to if (accentCyan) VortexObsidianGlass.CyanNeon.copy(alpha = 0.12f) else VortexObsidianGlass.SilverSpecular.copy(alpha = 0.07f),
                0.30f to Color.White.copy(alpha = 0.02f),
                1.00f to Color.Transparent
            )
        } else {
            arrayOf(
                0.00f to Color.White.copy(alpha = 0.65f),
                0.45f to Color.White.copy(alpha = 0.18f),
                1.00f to Color.Transparent
            )
        }
    )

    val specularBorderBrush = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to if (accentCyan || isHighlighted) {
                    VortexObsidianGlass.CyanNeon.copy(alpha = 0.56f)
                } else {
                    VortexObsidianGlass.SilverSpecular.copy(alpha = 0.34f)
                },
                0.24f to VortexObsidianGlass.CyanNeon.copy(alpha = if (accentCyan || isHighlighted) 0.34f else 0.22f),
                0.62f to Color.White.copy(alpha = 0.07f),
                1.00f to Color.White.copy(alpha = 0.04f)
            )
        } else {
            arrayOf(
                0.00f to if (accentCyan || isHighlighted) {
                    VortexObsidianGlass.CyanNeonDeep.copy(alpha = 0.42f)
                } else {
                    Color.Black.copy(alpha = 0.14f)
                },
                0.35f to VortexObsidianGlass.CyanNeon.copy(alpha = 0.18f),
                1.00f to Color.Black.copy(alpha = 0.06f)
            )
        }
    )

    return this
        .clip(shape)
        .background(fill, shape)
        .background(topSheen, shape)
        .drawWithContent {
            drawContent()
            if (isDark && size.width > 24.dp.toPx()) {
                val inset = (size.width * 0.12f).coerceAtMost(24.dp.toPx())
                drawLine(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.25f to VortexObsidianGlass.SilverSpecular.copy(alpha = if (isHighlighted) 0.44f else 0.28f),
                            0.55f to VortexObsidianGlass.CyanNeon.copy(alpha = if (accentCyan || isHighlighted) 0.52f else 0.34f),
                            0.82f to VortexObsidianGlass.SilverSpecular.copy(alpha = 0.24f),
                            1.00f to Color.Transparent
                        ),
                        startX = inset,
                        endX = size.width - inset
                    ),
                    start = Offset(inset, 0.6.dp.toPx()),
                    end = Offset(size.width - inset, 0.6.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        .border(width = 0.8.dp, brush = specularBorderBrush, shape = shape)
}

/**
 * Crystal-Clear ("Bening") 3D Liquid Glass Surface Modifier (or crisp Editorial frame in EDITORIAL mode).
 */
@Composable
fun Modifier.crystalLiquidGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    baseTint: Color? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"

    if (LocalSoftTheme.current) {
        // Pastel Notebook: kartu pastel bergilir + garis navy tebal + bayangan keras + selotip washi
        val ink = SoftPalette.ink(isDark)
        val idx = SoftPalette.rememberPastelIndex()
        val pastel = if (isDark) SoftPalette.PastelsDark[idx] else SoftPalette.Pastels[idx]
        val softBg = baseTint ?: if (isHighlighted) (if (isDark) Color(0xFF313C6C) else Color.White) else pastel
        return this.softNeo(
            fill = softBg,
            ink = ink,
            corner = 22.dp,
            border = 3.dp,
            shadow = 5.dp,
            tape = idx % 2 == 0,
            tapeColor = if (idx % 4 == 0) SoftPalette.Tape else SoftPalette.TapeYellow,
            tapeAngle = if (idx % 3 == 0) -4f else 3f,
        )
    }

    if (isEditorial) {
        val editorialShape = RoundedCornerShape(10.dp)
        val editorialBg = baseTint ?: if (isDark) {
            if (isHighlighted) Color(0xFF1A1A20) else Color(0xFF111115)
        } else {
            if (isHighlighted) Color(0xFFEDE8DF) else Color(0xFFF5F1E9)
        }
        val editorialBorder = if (isDark) {
            Color(0xFFF5F2EB).copy(alpha = if (isHighlighted) 0.45f else 0.18f)
        } else {
            Color(0xFF111111).copy(alpha = if (isHighlighted) 0.45f else 0.18f)
        }
        return this
            .clip(editorialShape)
            .background(editorialBg, editorialShape)
            .border(
                width = if (isHighlighted) 1.4.dp else 1.dp,
                color = editorialBorder,
                shape = editorialShape
            )
    }

    // Vortex Obsidian Glass v2 translucent dark glass base (#0D1117 alpha 0.72) + 0.8dp silver-cyan top specular rim
    val resolvedBaseTint = baseTint ?: if (isDark) {
        VortexObsidianGlass.ObsidianSurface.copy(
            alpha = if (isHighlighted) 0.80f else VortexObsidianGlass.ObsidianSurfaceAlpha
        )
    } else {
        Color.White.copy(alpha = if (isHighlighted) 0.82f else 0.72f)
    }

    val clearSheenGradient = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                VortexObsidianGlass.SilverSpecular.copy(alpha = if (isHighlighted) 0.11f else 0.07f),
                VortexObsidianGlass.CyanNeon.copy(alpha = if (isHighlighted) 0.06f else 0.03f),
                Color.Transparent,
                Color.White.copy(alpha = 0.02f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.50f)
            )
        }
    )

    val specularBorder = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to VortexObsidianGlass.SilverSpecular.copy(alpha = if (isHighlighted) 0.48f else 0.34f),
                0.28f to VortexObsidianGlass.CyanNeon.copy(alpha = if (isHighlighted) 0.42f else 0.26f),
                0.68f to Color.White.copy(alpha = 0.08f),
                1.00f to Color.White.copy(alpha = 0.04f)
            )
        } else {
            arrayOf(
                0.00f to Color.Black.copy(alpha = if (isHighlighted) 0.16f else 0.10f),
                0.35f to VortexObsidianGlass.CyanNeonDeep.copy(alpha = 0.16f),
                1.00f to Color.Black.copy(alpha = 0.06f)
            )
        }
    )

    return this
        .clip(shape)
        .background(resolvedBaseTint, shape)
        .background(clearSheenGradient, shape)
        .drawWithContent {
            drawContent()

            // Crisp 0.8dp silver-cyan top specular catchlight
            val glintWidth = size.width * 0.74f
            val startX = (size.width - glintWidth) / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.28f to VortexObsidianGlass.SilverSpecular.copy(alpha = if (isDark) 0.38f else 0.85f),
                        0.55f to VortexObsidianGlass.CyanNeon.copy(alpha = if (isDark) 0.46f else 0.35f),
                        0.80f to VortexObsidianGlass.SilverSpecular.copy(alpha = if (isDark) 0.30f else 0.75f),
                        1.00f to Color.Transparent
                    ),
                    startX = startX,
                    endX = startX + glintWidth
                ),
                start = Offset(startX, 0.7.dp.toPx()),
                end = Offset(startX + glintWidth, 0.7.dp.toPx()),
                strokeWidth = 0.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        .border(
            width = 0.8.dp,
            brush = specularBorder,
            shape = shape
        )
}

/**
 * Crystal-Clear ("Bening") Liquid Glass Pill Modifier (or Editorial badge in EDITORIAL mode).
 */
@Composable
fun Modifier.crystalLiquidGlassPill(
    isSelected: Boolean = false,
    shape: Shape = CircleShape,
    accentColor: Color? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"

    if (LocalSoftTheme.current) {
        val ink = SoftPalette.ink(isDark)
        val pastel = SoftPalette.rememberPastel(isDark)
        val softBg = if (isSelected) (if (isDark) Color(0xFF313C6C) else Color.White) else pastel
        return this.softNeo(fill = softBg, ink = ink, corner = 16.dp, border = 2.5.dp, shadow = 3.5.dp)
    }

    if (isEditorial) {
        val editorialShape = RoundedCornerShape(8.dp)
        val bg = when {
            isSelected && isDark -> Color(0xFFF5F2EB)
            isSelected && !isDark -> Color(0xFF111111)
            isDark -> Color(0xFF16161B)
            else -> Color(0xFFEDE9E0)
        }
        val border = when {
            isSelected && isDark -> Color(0xFFF5F2EB)
            isSelected && !isDark -> Color(0xFF111111)
            isDark -> Color(0xFFF5F2EB).copy(alpha = 0.22f)
            else -> Color(0xFF111111).copy(alpha = 0.20f)
        }
        return this
            .clip(editorialShape)
            .background(bg, editorialShape)
            .border(width = 1.dp, color = border, shape = editorialShape)
    }

    val accent = accentColor ?: if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep

    val baseColor = when {
        isSelected && isDark -> accent.copy(alpha = 0.18f)
        isSelected && !isDark -> accent.copy(alpha = 0.14f)
        isDark -> VortexObsidianGlass.ObsidianSurface.copy(alpha = VortexObsidianGlass.ObsidianSurfaceAlpha)
        else -> Color.White.copy(alpha = 0.72f)
    }

    val rimBrush = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to if (isSelected) accent.copy(alpha = 0.68f) else VortexObsidianGlass.SilverSpecular.copy(alpha = 0.34f),
                0.35f to accent.copy(alpha = if (isSelected) 0.42f else 0.22f),
                1.00f to Color.White.copy(alpha = 0.06f)
            )
        } else {
            arrayOf(
                0.00f to if (isSelected) accent.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.12f),
                0.45f to accent.copy(alpha = 0.14f),
                1.00f to Color.Black.copy(alpha = 0.05f)
            )
        }
    )

    return this
        .clip(shape)
        .background(baseColor, shape)
        .border(width = 0.8.dp, brush = rimBrush, shape = shape)
}

/**
 * Card Surface for general app UI (Settings, Menus, Dialogs, Cards).
 * Adapts to Liquid Glass (rounded 22dp soft cards) vs Editorial (sharp 10dp architectural frames).
 */
@Composable
fun Modifier.frostedGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    isHighlighted: Boolean = false,
    baseTint: Color? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    if (LocalSoftTheme.current) {
        val ink = SoftPalette.ink(isDark)
        val idx = SoftPalette.rememberPastelIndex()
        val pastel = if (isDark) SoftPalette.PastelsDark[idx] else SoftPalette.Pastels[idx]
        val softBg = baseTint ?: if (isHighlighted) (if (isDark) Color(0xFF313C6C) else Color.White) else pastel
        return this.softNeo(
            fill = softBg,
            ink = ink,
            corner = 22.dp,
            border = 3.dp,
            shadow = 5.dp,
            tape = idx % 2 == 1,
            tapeColor = if (idx % 3 == 1) SoftPalette.TapeYellow else SoftPalette.Tape,
            tapeAngle = if (idx % 2 == 0) -3f else 4f,
        )
    }
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    val effectiveShape = if (isEditorial) RoundedCornerShape(10.dp) else shape

    val bg = baseTint ?: if (isEditorial) {
        if (isDark) {
            if (isHighlighted) Color(0xFF1D1D22) else Color(0xFF121216)
        } else {
            if (isHighlighted) Color(0xFFEAE5DC) else Color(0xFFF3EFE7)
        }
    } else {
        if (isDark) {
            VortexObsidianGlass.ObsidianSurface.copy(
                alpha = if (isHighlighted) 0.84f else VortexObsidianGlass.ObsidianSurfaceAlpha
            )
        } else {
            if (isHighlighted) Color(0xFFE8EEF5) else Color.White.copy(alpha = 0.78f)
        }
    }

    if (isEditorial) {
        val borderColor = if (isDark) {
            Color(0xFFF5F2EB).copy(alpha = if (isHighlighted) 0.35f else 0.16f)
        } else {
            Color(0xFF111111).copy(alpha = if (isHighlighted) 0.35f else 0.16f)
        }
        return this
            .clip(effectiveShape)
            .background(bg, effectiveShape)
            .border(width = 1.dp, color = borderColor, shape = effectiveShape)
    }

    val obsidianBorderBrush = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to VortexObsidianGlass.SilverSpecular.copy(alpha = if (isHighlighted) 0.42f else 0.28f),
                0.28f to VortexObsidianGlass.CyanNeon.copy(alpha = if (isHighlighted) 0.38f else 0.22f),
                0.70f to Color.White.copy(alpha = 0.06f),
                1.00f to Color.White.copy(alpha = 0.03f)
            )
        } else {
            arrayOf(
                0.00f to Color.Black.copy(alpha = if (isHighlighted) 0.16f else 0.10f),
                0.35f to VortexObsidianGlass.CyanNeonDeep.copy(alpha = 0.14f),
                1.00f to Color.Black.copy(alpha = 0.05f)
            )
        }
    )

    return this
        .clip(effectiveShape)
        .background(bg, effectiveShape)
        .border(width = 0.8.dp, brush = obsidianBorderBrush, shape = effectiveShape)
}

/**
 * Pill Modifier for general chips/buttons outside the 4 glass zones.
 */
@Composable
fun Modifier.liquidGlassPill(
    isSelected: Boolean = false,
    shape: Shape = CircleShape,
    accentColor: Color? = null,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    if (LocalSoftTheme.current) {
        val ink = SoftPalette.ink(isDark)
        val pastel = SoftPalette.rememberPastel(isDark)
        val softBg = if (isSelected) (if (isDark) Color(0xFF313C6C) else Color.White) else pastel
        return this.softNeo(fill = softBg, ink = ink, corner = 16.dp, border = 2.5.dp, shadow = 3.5.dp)
    }
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    val effectiveShape = if (isEditorial) RoundedCornerShape(8.dp) else shape

    val accent = accentColor ?: if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep

    val bg = when {
        isEditorial -> when {
            isSelected && isDark -> Color(0xFFF5F2EB)
            isSelected && !isDark -> Color(0xFF111111)
            isDark -> Color(0xFF141418)
            else -> Color(0xFFEDE9E0)
        }
        isSelected -> accent.copy(alpha = if (isDark) 0.18f else 0.14f)
        isDark -> VortexObsidianGlass.ObsidianSurface.copy(alpha = VortexObsidianGlass.ObsidianSurfaceAlpha)
        else -> Color.White.copy(alpha = 0.72f)
    }

    if (isEditorial) {
        val border = when {
            isSelected -> Color.Transparent
            isDark -> Color(0xFFF5F2EB).copy(alpha = 0.20f)
            else -> Color(0xFF111111).copy(alpha = 0.18f)
        }
        return this
            .clip(effectiveShape)
            .background(bg, effectiveShape)
            .border(width = 1.dp, color = border, shape = effectiveShape)
    }

    val pillBorderBrush = Brush.verticalGradient(
        colorStops = if (isDark) {
            arrayOf(
                0.00f to if (isSelected) accent.copy(alpha = 0.68f) else VortexObsidianGlass.SilverSpecular.copy(alpha = 0.32f),
                0.35f to accent.copy(alpha = if (isSelected) 0.38f else 0.20f),
                1.00f to Color.White.copy(alpha = 0.05f)
            )
        } else {
            arrayOf(
                0.00f to if (isSelected) accent.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.12f),
                1.00f to Color.Black.copy(alpha = 0.05f)
            )
        }
    )
    return this
        .clip(effectiveShape)
        .background(bg, effectiveShape)
        .border(width = 0.8.dp, brush = pillBorderBrush, shape = effectiveShape)
}

/**
 * Clean list item surface (no heavy glass border on every song row).
 */
@Composable
fun ModifierFrostedGlassBridge(
    shape: Shape = RoundedCornerShape(16.dp),
    isHighlighted: Boolean = false,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    val effectiveShape = if (isEditorial) RoundedCornerShape(8.dp) else shape
    if (LocalSoftTheme.current && isHighlighted) {
        return Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF313C6C) else SoftPalette.Yellow, RoundedCornerShape(16.dp))
            .border(2.dp, SoftPalette.ink(isDark), RoundedCornerShape(16.dp))
    }
    return if (isHighlighted) {
        thisOrModifier(
            shape = effectiveShape,
            bg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        )
    } else {
        Modifier
    }
}

private fun thisOrModifier(shape: Shape, bg: Color): Modifier =
    Modifier
        .clip(shape)
        .background(bg, shape)

@Composable
fun ModifierLiquidGlassPillBridge(
    isSelected: Boolean = false,
    shape: Shape = CircleShape,
): Modifier = Modifier.liquidGlassPill(isSelected = isSelected, shape = shape)

@Composable
fun Modifier.liquidGlass(
    enabled: Boolean,
    cornerRadius: Dp = 20.dp,
    alpha: Float = 0.85f,
    blurRadius: Dp = 35.dp
): Modifier {
    return this.then(
        if (enabled) {
            Modifier.frostedGlassSurface(shape = RoundedCornerShape(cornerRadius))
        } else {
            Modifier
        }
    )
}

@Composable
fun LiquidGlassContainer(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    blurRadius: Dp = 35.dp,
    content: @Composable BoxScope.() -> Unit
) {
    if (enabled) {
        val shape = RoundedCornerShape(cornerRadius)
        Box(
            modifier = modifier
                .frostedGlassSurface(shape = shape, isHighlighted = false)
        ) {
            content()
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun FrostedGlassCard(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassContainer(
        enabled = enabled,
        modifier = modifier,
        cornerRadius = cornerRadius,
        blurRadius = 35.dp,
        content = content
    )
}

@Composable
fun Modifier.liquidGlassFromPrefs(): Modifier {
    val enabled by rememberPreference(LiquidGlassEffectKey, defaultValue = true)
    val blurRadius by rememberPreference(LiquidGlassBlurRadiusKey, defaultValue = 35f)
    val cornerRadius by rememberPreference(LiquidGlassCornerRadiusKey, defaultValue = 20f)
    val opacity by rememberPreference(LiquidGlassOpacityKey, defaultValue = 0.20f)
    return this.liquidGlass(
        enabled = enabled,
        cornerRadius = cornerRadius.dp,
        alpha = opacity,
        blurRadius = blurRadius.dp
    )
}

@Composable
fun LiquidGlassContainerFromPrefs(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val enabled by rememberPreference(LiquidGlassEffectKey, defaultValue = true)
    val blurRadius by rememberPreference(LiquidGlassBlurRadiusKey, defaultValue = 35f)
    LiquidGlassContainer(
        enabled = enabled,
        modifier = modifier,
        cornerRadius = cornerRadius,
        blurRadius = blurRadius.dp,
        content = content
    )
}

/**
 * Returns the appropriate high-contrast foreground (icon/text) color for elements placed
 * inside [crystalLiquidGlassPill] or [liquidGlassPill].
 *
 * In EDITORIAL mode, selected pills use a solid inverted fill (`#F5F2EB` in dark mode,
 * `#111111` in light mode), so the content inside must also invert (`#08080A` in dark mode,
 * `#FBF9F5` in light mode) to remain clearly visible.
 */
@Composable
fun editorialPillContentColor(
    isSelected: Boolean,
    defaultColor: Color,
    isDark: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
): Color {
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"
    if (!isEditorial) return defaultColor
    if (LocalSoftTheme.current) {
        return MaterialTheme.colorScheme.onSurface
    }
    return if (isSelected) {
        if (isDark) Color(0xFF08080A) else Color(0xFFFBF9F5)
    } else {
        if (isDark) Color(0xFFF5F2EB) else Color(0xFF111111)
    }
}

@Composable
fun Modifier.reactBitsGlassSurface(
    cornerRadiusDp: Dp = 26.dp,
    borderWidth: Dp = 1.1.dp,
    backgroundOpacity: Float = 0f,
    isHighlighted: Boolean = false,
    baseTint: Color? = null,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL"

    if (isEditorial) {
        val editorialShape = RoundedCornerShape(cornerRadiusDp)
        val editorialBg = baseTint ?: if (isHighlighted) scheme.surfaceContainerHigh else scheme.surfaceContainer
        val editorialBorder = if (isHighlighted) {
            scheme.primary.copy(alpha = 0.55f)
        } else {
            scheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.40f)
        }
        return this
            .clip(editorialShape)
            .background(editorialBg, editorialShape)
            .border(width = if (isHighlighted) 1.2.dp else borderWidth, color = editorialBorder, shape = editorialShape)
    }

    val shape = RoundedCornerShape(cornerRadiusDp)
    val frostColor = baseTint ?: when {
        isDark -> Color(0xFF0B0C10).copy(alpha = (0.72f + backgroundOpacity * 0.22f).coerceIn(0f, 0.96f))
        else -> Color(0xFFF8FAFC).copy(alpha = (0.82f + backgroundOpacity * 0.14f).coerceIn(0f, 0.96f))
    }

    return this
        .drawBehind {
            val w = size.width
            val h = size.height
            val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())

            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.32f else 0.08f),
                topLeft = Offset(0f, 3.dp.toPx()),
                size = Size(w, h),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.05f),
                topLeft = Offset(0f, 8.dp.toPx()),
                size = Size(w, h),
                cornerRadius = cr
            )
            drawRoundRect(
                color = frostColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = cr
            )
            val sheenBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = if (isDark) 0.15f else 0.42f),
                    0.42f to Color.Transparent,
                    0.64f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = if (isDark) 0.06f else 0.18f)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            drawRoundRect(
                brush = sheenBrush,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = cr
            )
            val innerGlowInset = 1.8.dp.toPx()
            val innerGlowBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.12f else 0.35f),
                    Color.Transparent,
                    Color.White.copy(alpha = if (isDark) 0.05f else 0.15f)
                )
            )
            drawRoundRect(
                brush = innerGlowBrush,
                topLeft = Offset(innerGlowInset, innerGlowInset),
                size = Size((w - innerGlowInset * 2f).coerceAtLeast(1f), (h - innerGlowInset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(
                    (cornerRadiusDp.toPx() - innerGlowInset).coerceAtLeast(1f),
                    (cornerRadiusDp.toPx() - innerGlowInset).coerceAtLeast(1f)
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )
            val rimBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to (if (isDark) Color.White.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.85f)),
                    0.45f to (if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.20f)),
                    0.60f to (if (isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.14f)),
                    1.00f to (if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.55f))
                ),
                start = Offset.Zero,
                end = Offset(w * 0.85f, h)
            )
            drawRoundRect(
                brush = rimBrush,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = cr,
                style = Stroke(width = borderWidth.toPx())
            )
        }
        .clip(shape)
}

@Composable
fun ReactBitsGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    borderWidth: Dp = 1.1.dp,
    backgroundOpacity: Float = 0f,
    isHighlighted: Boolean = false,
    baseTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.reactBitsGlassSurface(
            cornerRadiusDp = cornerRadius,
            borderWidth = borderWidth,
            backgroundOpacity = backgroundOpacity,
            isHighlighted = isHighlighted,
            baseTint = baseTint
        )
    ) {
        content()
    }
}
