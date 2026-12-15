/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.constants.LiquidGlassApplyNavBarKey
import com.ikyvortex.vortexmusic.constants.LiquidGlassEffectKey
import com.ikyvortex.vortexmusic.ui.screens.Screens
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.theme.isMonochromeSeed
import com.ikyvortex.vortexmusic.ui.utils.crystalLiquidGlassSurface
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.abs

@Stable
private fun isRouteSelected(currentRoute: String?, screenRoute: String, navigationItems: List<Screens>): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == screenRoute) return true
    if (screenRoute == Screens.Search.route &&
        (currentRoute.startsWith("search/") || currentRoute == "search_input")
    ) {
        return true
    }
    if (screenRoute == Screens.StorySchedule.route &&
        currentRoute.startsWith("story_schedule")
    ) {
        return true
    }
    return navigationItems.any { it.route == screenRoute } &&
        currentRoute.startsWith("$screenRoute/")
}

/**
 * Shared state that exposes the real-time finger drag progress inside the 3D Liquid Glass Navbar
 * so the main screen viewport (`NavHost`) can smoothly follow the user's finger as it slides
 * across Beranda (0), Cari (1), and Pustaka (2).
 */
@Stable
class NavDragTransitionState(
    initialSlot: Int = 0
) {
    var isDragging by mutableStateOf(false)
        internal set
    var fractionalIndex by mutableFloatStateOf(initialSlot.toFloat())
        internal set
    var activeSlotIndex by mutableIntStateOf(initialSlot)
        internal set
    var velocityNorm by mutableFloatStateOf(0f)
        internal set
}

@Composable
fun rememberNavDragTransitionState(initialSlot: Int = 0): NavDragTransitionState {
    return remember { NavDragTransitionState(initialSlot) }
}


/**
 * Custom minimalist bookshelf/records icon (`|||\`) matching the Library ("Pustaka") icon in the video.
 */
@Composable
fun LibraryBookshelfIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.105f
        val topY = h * 0.16f
        val bottomY = h * 0.84f

        val x1 = w * 0.18f
        val x2 = w * 0.36f
        val x3 = w * 0.54f
        drawLine(
            color = tint,
            start = Offset(x1, topY),
            end = Offset(x1, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(x2, topY),
            end = Offset(x2, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(x3, topY),
            end = Offset(x3, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.70f, topY + h * 0.03f),
            end = Offset(w * 0.86f, bottomY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AppNavigationRail(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val logoTheme = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current
    val railAccent = if (isDark) logoTheme.primaryColor else androidx.compose.ui.graphics.lerp(logoTheme.primaryColor, Color.Black, 0.25f)

    NavigationRail(
        modifier = modifier
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .crystalLiquidGlassSurface(
                shape = RoundedCornerShape(32.dp),
                isHighlighted = true
            ),
        containerColor = Color.Transparent
    ) {
        navigationItems.forEach { screen ->
            val isSelected = remember(currentRoute, screen.route) {
                isRouteSelected(currentRoute, screen.route, navigationItems)
            }
            val iconRes = remember(isSelected, screen) {
                if (isSelected) screen.iconIdActive else screen.iconIdInactive
            }

            NavigationRailItem(
                selected = isSelected,
                onClick = { onItemClick(screen, currentRoute == screen.route) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = railAccent,
                    selectedTextColor = if (isDark) Color(0xFFF0F9FF) else railAccent,
                    unselectedIconColor = if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF5A5E6B),
                    unselectedTextColor = if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF5A5E6B),
                    indicatorColor = logoTheme.primaryColor.copy(alpha = if (isDark) 0.16f else 0.12f)
                ),
                icon = {
                    if (screen == Screens.Library) {
                        LibraryBookshelfIcon(
                            tint = if (isSelected) {
                                railAccent
                            } else {
                                if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF5A5E6B)
                            }
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = stringResource(screen.titleId)
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(screen.titleId),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

/**
 * 100% Video-Accurate Crystal-Clear ("Bening") 3D Liquid Glass Navigation Bar:
 * - Translucent dark glass capsule bar (`CircleShape`)
 * - Vertical icon + label layout for each tab (Beranda, Cari, Pustaka)
 * - At rest (`exp = 0f`): Sleek dark-glass inner pill with subtle Cyan-left and Orange-right chromatic rim
 * - On touch / press / drag / tab switch (`exp -> 1f`): Swells into a tall, protruding
 *   Crystal-Clear ("Bening") 3D Water-Lens Bubble (`barHeight + 28.dp`) that extends `14.dp` above
 *   and `14.dp` below the navbar capsule, clearing the dark bar fill inside the lens with
 *   `BlendMode.DstOut` so it is truly transparent ("bening"), refracting the navbar's top & bottom
 *   glass edges inside the bubble, and rendering sharp Cyan-left (`#00E5FF`) & Orange-right (`#FF4800`)
 *   chromatic crescents along the curved ends.
 * - All lens animations run in the GPU Draw phase (`drawWithContent` + `graphicsLayer`) for locked 120fps.
 */
@Composable
fun AppNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    dragTransitionState: NavDragTransitionState? = null,
    collapseProgress: Float = 0f,
    onExpandCollapsedNav: () -> Unit = {},
) {
    val liquidGlassEnabled by rememberPreference(LiquidGlassEffectKey, defaultValue = true)
    val liquidGlassApplyNavBar by rememberPreference(LiquidGlassApplyNavBarKey, defaultValue = true)
    val isEditorial = com.ikyvortex.vortexmusic.ui.theme.LocalAppVisualStyle.current == "EDITORIAL"
    val isGlass = !isEditorial && liquidGlassEnabled && liquidGlassApplyNavBar
    val isSoftNav = com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current

    val itemCount = navigationItems.size.coerceAtLeast(1)
    val selectedIndex = remember(currentRoute, navigationItems) {
        navigationItems.indexOfFirst { screen ->
            isRouteSelected(currentRoute, screen.route, navigationItems)
        }.let { if (it == -1) 0 else it }
    }

    // Always keep updated references for pointerInput so clicks NEVER read a stale route or callback
    val currentRouteState by rememberUpdatedState(currentRoute)
    val onItemClickState by rememberUpdatedState(onItemClick)
    val navItemsState by rememberUpdatedState(navigationItems)
    val dragStateUpdated by rememberUpdatedState(dragTransitionState)
    val collapseProgressState by rememberUpdatedState(collapseProgress)
    val onExpandCollapsedNavState by rememberUpdatedState(onExpandCollapsedNav)

    var isInteracting by remember { mutableStateOf(false) }
    var isTapMorphing by remember { mutableStateOf(false) }
    var morphTriggerToken by remember { mutableIntStateOf(0) }
    var dragFractionalIndex by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var rawVelocityNorm by remember { mutableFloatStateOf(0f) }

    // Sync dragFractionalIndex when route changes externally (e.g. system back button)
    LaunchedEffect(selectedIndex) {
        if (!isInteracting) {
            if (abs(dragFractionalIndex - selectedIndex.toFloat()) > 0.02f) {
                dragFractionalIndex = selectedIndex.toFloat()
                morphTriggerToken++
            } else {
                dragFractionalIndex = selectedIndex.toFloat()
            }
            dragStateUpdated?.let { state ->
                state.activeSlotIndex = selectedIndex
                state.fractionalIndex = selectedIndex.toFloat()
            }
        }
    }

    // Keep the 3D water-lens bubble inflated for 380ms on every tap or tab transition
    // so quick taps visibly swell into the full crystal-clear 3D lens just like the video
    LaunchedEffect(morphTriggerToken, isInteracting) {
        if (isInteracting) {
            isTapMorphing = true
        } else if (morphTriggerToken > 0) {
            isTapMorphing = true
            delay(560L)
            isTapMorphing = false
        }
    }

    val targetFractionalIndex = if (isInteracting) {
        dragFractionalIndex.coerceIn(0f, (itemCount - 1).toFloat())
    } else {
        selectedIndex.toFloat()
    }

    val animatedIndex by animateFloatAsState(
        targetValue = targetFractionalIndex,
        animationSpec = if (isInteracting) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh
            )
        } else {
            spring(
                dampingRatio = 0.74f,
                stiffness = 380f
            )
        },
        label = "navLensIndex"
    )

    val animatedVelocityNorm by animateFloatAsState(
        targetValue = if (isInteracting) rawVelocityNorm.coerceIn(-1f, 1f) else (targetFractionalIndex - animatedIndex).coerceIn(-1f, 1f),
        animationSpec = spring(
            dampingRatio = 0.66f,
            stiffness = 320f
        ),
        label = "navLensVelocityStretch"
    )

    val lensExpanded = isInteracting || isTapMorphing
    val lensExpansionProgress by animateFloatAsState(
        targetValue = if (lensExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "lensExpansionProgress"
    )

    val barHeight = if (slimNav) 50.dp else 58.dp
    val logoTheme = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current

    val cyanNeon by animateColorAsState(
        targetValue = logoTheme.primaryColor,
        animationSpec = tween(320),
        label = "navAccentPrimary"
    )
    val cyanBright by animateColorAsState(
        targetValue = logoTheme.secondaryColor,
        animationSpec = tween(320),
        label = "navAccentSecondary"
    )
    val cyanDeep = remember(cyanNeon) {
        lerp(cyanNeon, Color.Black, 0.28f)
    }
    val silverSpecular = VortexObsidianGlass.SilverSpecular

    val lensClipPath = remember { Path() }
    val topChromaPath = remember { Path() }
    val bottomChromaPath = remember { Path() }
    val topRefractPath = remember { Path() }
    val bottomRefractPath = remember { Path() }

    val clampedCollapse = collapseProgress.coerceIn(0f, 1f)
    val fullTabsAlpha = (1f - clampedCollapse * 1.85f).coerceIn(0f, 1f)
    val compactIconAlpha = ((clampedCollapse - 0.32f) / 0.68f).coerceIn(0f, 1f)
    val activeScreen = navigationItems.getOrElse(selectedIndex) { Screens.Home }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
            .graphicsLayer { clip = false }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(barHeight)
                .graphicsLayer { clip = false },
            contentAlignment = Alignment.CenterStart
        ) {
            val fullBarWidth = maxWidth
            val compactCapsuleWidth = barHeight
            val currentDockWidth = lerp(fullBarWidth, compactCapsuleWidth, clampedCollapse)

            Box(
                modifier = Modifier
                    .size(width = currentDockWidth, height = barHeight)
                    .graphicsLayer {
                        compositingStrategy = if (lensExpansionProgress > 0.01f && isGlass && clampedCollapse < 0.25f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        clip = false
                    }
                    .pointerInput(itemCount) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (collapseProgressState > 0.55f) {
                                // Saat sedang menyusut jadi kapsul kiri: ketuk untuk melebar kembali
                                var pointerId = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        break
                                    }
                                    pointerId = change.id
                                    change.consume()
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExpandCollapsedNavState()
                                return@awaitEachGesture
                            }

                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val slotWidthPx = widthPx / itemCount

                            val downX = down.position.x
                            val tappedSlot = (downX / slotWidthPx).toInt().coerceIn(0, itemCount - 1)

                            isInteracting = true
                            morphTriggerToken++
                            rawVelocityNorm = 0f
                            // Snap cleanly to the tapped slot center until horizontal drag exceeds touchSlop
                            dragFractionalIndex = tappedSlot.toFloat()
                        var lastHapticSlot = tappedSlot
                        var lastNavigatedSlot = navItemsState.indexOfFirst { screen ->
                            isRouteSelected(currentRouteState, screen.route, navItemsState)
                        }.let { if (it == -1) tappedSlot else it }

                        dragStateUpdated?.let { state ->
                            state.isDragging = true
                            state.activeSlotIndex = lastNavigatedSlot
                            state.fractionalIndex = tappedSlot.toFloat()
                            state.velocityNorm = 0f
                        }

                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        var hasDragged = false
                        var lastX = downX
                        var prevEventX = downX
                        var pointerId = down.id

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                    ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    break
                                }
                                pointerId = change.id
                                lastX = change.position.x
                                val deltaX = lastX - prevEventX
                                prevEventX = lastX

                                if (!hasDragged && abs(lastX - downX) > touchSlop * 0.55f) {
                                    hasDragged = true
                                    // If user started dragging from a different slot than the currently active tab,
                                    // switch immediately so the screen follows the finger right from the start
                                    if (tappedSlot != lastNavigatedSlot && tappedSlot in navItemsState.indices) {
                                        lastNavigatedSlot = tappedSlot
                                        onItemClickState(navItemsState[tappedSlot], false)
                                    }
                                }

                                if (hasDragged) {
                                    val newFrac = ((lastX - slotWidthPx / 2f) / slotWidthPx)
                                        .coerceIn(0f, (itemCount - 1).toFloat())
                                    dragFractionalIndex = newFrac

                                    // Compute normalized horizontal velocity for elastic water-droplet stretch
                                    val instVel = (deltaX / (slotWidthPx * 0.22f)).coerceIn(-1f, 1f)
                                    rawVelocityNorm = rawVelocityNorm * 0.55f + instVel * 0.45f

                                    val currentSlot = (lastX / slotWidthPx).toInt().coerceIn(0, itemCount - 1)
                                    if (currentSlot != lastHapticSlot) {
                                        lastHapticSlot = currentSlot
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }

                                    // Live mid-drag tab switching: transition screen immediately as finger crosses slots
                                    if (currentSlot != lastNavigatedSlot && currentSlot in navItemsState.indices) {
                                        lastNavigatedSlot = currentSlot
                                        onItemClickState(navItemsState[currentSlot], false)
                                    }

                                    dragStateUpdated?.let { state ->
                                        state.isDragging = true
                                        state.activeSlotIndex = lastNavigatedSlot
                                        state.fractionalIndex = newFrac
                                        state.velocityNorm = rawVelocityNorm
                                    }
                                }
                                change.consume()
                            }
                        } finally {
                            isInteracting = false
                            rawVelocityNorm = 0f
                            dragStateUpdated?.let { state ->
                                state.isDragging = false
                                state.velocityNorm = 0f
                            }
                        }

                        val finalIdx = if (hasDragged) {
                            (lastX / slotWidthPx).toInt().coerceIn(0, itemCount - 1)
                        } else {
                            tappedSlot
                        }
                        dragFractionalIndex = finalIdx.toFloat()

                        dragStateUpdated?.let { state ->
                            state.activeSlotIndex = finalIdx
                            state.fractionalIndex = finalIdx.toFloat()
                        }

                        val items = navItemsState
                        if (finalIdx in items.indices) {
                            val targetScreen = items[finalIdx]
                            if (!hasDragged) {
                                val wasSelected = currentRouteState == targetScreen.route
                                onItemClickState(targetScreen, wasSelected)
                            } else if (finalIdx != lastNavigatedSlot) {
                                onItemClickState(targetScreen, false)
                            }
                        }
                    }
                }
                .drawWithContent {
                    val barW = size.width
                    val barH = size.height
                    val horizontalPadPx = 5.dp.toPx()
                    val usableW = (barW - horizontalPadPx * 2f).coerceAtLeast(1f)
                    val slotW = usableW / itemCount

                    if (isSoftNav) {
                        // =========================================================================
                        // PASTEL NOTEBOOK DOCK: kapsul biru muda, garis navy tebal, bayangan keras
                        // =========================================================================
                        val sInk = com.ikyvortex.vortexmusic.ui.theme.SoftPalette.ink(isDark)
                        val sBar = if (isDark) Color(0xFF1F3A55) else com.ikyvortex.vortexmusic.ui.theme.SoftPalette.SkyBlue
                        val sActive = if (isDark) Color(0xFF4A4220) else com.ikyvortex.vortexmusic.ui.theme.SoftPalette.Yellow
                        val shOff = 4.dp.toPx()
                        val bw = barW - shOff
                        val bh = barH - shOff
                        val barCorner = CornerRadius(bh / 2f, bh / 2f)
                        drawRoundRect(color = sInk, topLeft = Offset(shOff, shOff), size = Size(bw, bh), cornerRadius = barCorner)
                        drawRoundRect(color = sBar, topLeft = Offset.Zero, size = Size(bw, bh), cornerRadius = barCorner)
                        drawRoundRect(
                            color = sInk,
                            topLeft = Offset.Zero,
                            size = Size(bw, bh),
                            cornerRadius = barCorner,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        val pillW = (slotW - 6.dp.toPx()).coerceAtLeast(60.dp.toPx())
                        val pillH = (bh - 12.dp.toPx()).coerceAtLeast(40.dp.toPx())
                        val slotCenterX = horizontalPadPx + slotW * (animatedIndex + 0.5f)
                        val pillLeft = (slotCenterX - pillW / 2f).coerceIn(horizontalPadPx, bw - pillW - horizontalPadPx)
                        val pillTop = (bh - pillH) / 2f
                        val pillCorner = CornerRadius(pillH / 2f, pillH / 2f)
                        drawRoundRect(color = sActive, topLeft = Offset(pillLeft, pillTop), size = Size(pillW, pillH), cornerRadius = pillCorner)
                        drawRoundRect(
                            color = sInk,
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = pillCorner,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawContent()
                    } else if (isEditorial) {
                        // =========================================================================
                        // EDITORIAL ARCHITECTURAL DOCK (Swiss Magazine / Vinyl Print Style)
                        // =========================================================================
                        val editorialCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        val editorialBarBg = if (isDark) Color(0xFF101014) else Color(0xFFF6F3EB)
                        val editorialBorder = if (isDark) Color(0xFFF5F2EB).copy(alpha = 0.28f) else Color(0xFF111111).copy(alpha = 0.24f)

                        drawRoundRect(
                            color = editorialBarBg,
                            topLeft = Offset.Zero,
                            size = Size(barW, barH),
                            cornerRadius = editorialCorner
                        )

                        drawRoundRect(
                            color = editorialBorder,
                            topLeft = Offset.Zero,
                            size = Size(barW, barH),
                            cornerRadius = editorialCorner,
                            style = Stroke(width = 1.2.dp.toPx())
                        )

                        val pillW = (slotW - 6.dp.toPx()).coerceAtLeast(60.dp.toPx())
                        val pillH = (barH - 10.dp.toPx()).coerceAtLeast(42.dp.toPx())
                        val slotCenterX = horizontalPadPx + slotW * (animatedIndex + 0.5f)
                        val pillLeft = (slotCenterX - pillW / 2f).coerceIn(horizontalPadPx, barW - pillW - horizontalPadPx)
                        val pillTop = (barH - pillH) / 2f
                        val pillCr = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                        val activeBlockColor = if (isDark) Color(0xFFF5F2EB) else Color(0xFF111111)
                        drawRoundRect(
                            color = activeBlockColor,
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = pillCr
                        )

                        drawContent()
                    } else {
                        // =========================================================================
                        // BUBBLE GLASS SLIDE V2 (3D WATER-LENS DROPLET + OPTICAL BARREL REFRACTION)
                        // =========================================================================
                        val dockRadius = barH / 2f
                        val barCorner = CornerRadius(dockRadius, dockRadius)
                        val lensVis = (1f - clampedCollapse * 1.65f).coerceIn(0f, 1f)
                        val exp = (lensExpansionProgress * lensVis).coerceIn(0f, 1f)
                        val speedMag = abs(animatedVelocityNorm).coerceIn(0f, 1f)
                        val velSign = when {
                            animatedVelocityNorm > 0.04f -> 1f
                            animatedVelocityNorm < -0.04f -> -1f
                            else -> 0f
                        }

                        val v2BlueAccent = if (cyanNeon.isMonochromeSeed()) Color(0xFF38BDF8) else cyanNeon
                        val v2ElectricBlue = lerp(v2BlueAccent, Color(0xFF0077FF), 0.35f)
                        val v2CyanCaustic = lerp(v2BlueAccent, Color(0xFF00E5FF), 0.45f)
                        val v2VioletFringe = lerp(v2BlueAccent, Color(0xFF7C4DFF), 0.45f)

                        // 1. Floating Glass Dock Shadows & Frosted Obsidian Body
                        drawRoundRect(
                            color = Color.Black.copy(alpha = if (isDark) 0.32f else 0.08f),
                            topLeft = Offset(0f, 3.dp.toPx()),
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.05f),
                            topLeft = Offset(0f, 8.dp.toPx()),
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                        val dockBg = if (isDark) {
                            Color(0xFF0B0C10).copy(alpha = if (isGlass) 0.78f else 0.96f)
                        } else {
                            Color(0xFFF8FAFC).copy(alpha = if (isGlass) 0.82f else 0.95f)
                        }
                        drawRoundRect(
                            color = dockBg,
                            topLeft = Offset.Zero,
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                        // 135° Diagonal Specular Sheen
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
                                    0.42f to Color.Transparent,
                                    0.64f to Color.Transparent,
                                    1.00f to Color.White.copy(alpha = if (isDark) 0.06f else 0.18f)
                                ),
                                start = Offset.Zero,
                                end = Offset(barW, barH)
                            ),
                            topLeft = Offset.Zero,
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                        // Inset Refraction Ring
                        val trackInset = 1.8.dp.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.12f else 0.35f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (isDark) 0.05f else 0.16f)
                                )
                            ),
                            topLeft = Offset(trackInset, trackInset),
                            size = Size((barW - trackInset * 2f).coerceAtLeast(1f), (barH - trackInset * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((dockRadius - trackInset).coerceAtLeast(1f), (dockRadius - trackInset).coerceAtLeast(1f)),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // 150° Beveled Perimeter Light Ring
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to (if (isDark) silverSpecular.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.85f)),
                                    0.35f to cyanNeon.copy(alpha = if (isDark) 0.16f else 0.22f),
                                    0.65f to Color.White.copy(alpha = if (isDark) 0.06f else 0.14f),
                                    1.00f to Color.White.copy(alpha = if (isDark) 0.26f else 0.55f)
                                ),
                                start = Offset.Zero,
                                end = Offset(barW * 0.85f, barH)
                            ),
                            topLeft = Offset.Zero,
                            size = Size(barW, barH),
                            cornerRadius = barCorner,
                            style = Stroke(width = 1.15.dp.toPx())
                        )

                        // 2. 3D Water-Lens Droplet & Optical Barrel Refraction
                        val restW = (slotW - 6.dp.toPx()).coerceAtLeast(56.dp.toPx())
                        val expandedW = (slotW + 24.dp.toPx()).coerceAtMost(usableW * 0.56f)
                        val velocityStretchW = 15.dp.toPx() * speedMag * exp
                        val bubbleW = (restW + (expandedW - restW) * exp + velocityStretchW)
                            .coerceAtMost((barW + 12.dp.toPx() * exp).coerceAtLeast(1f))

                        val restH = (barH - 6.dp.toPx()).coerceAtLeast(38.dp.toPx())
                        val expandedH = barH + 20.dp.toPx()
                        val velocityCompressH = 4.dp.toPx() * speedMag * exp
                        val bubbleH = (restH + (expandedH - restH) * exp - velocityCompressH).coerceAtLeast(restH)

                        val slotCenterX = horizontalPadPx + slotW * (animatedIndex + 0.5f) +
                            (velSign * 3.5.dp.toPx() * speedMag * exp)
                        val bubbleLeft = (slotCenterX - bubbleW / 2f)
                            .coerceIn(-6.dp.toPx() * exp, (barW - bubbleW + 6.dp.toPx() * exp).coerceAtLeast(-6.dp.toPx() * exp))
                        val bubbleRight = bubbleLeft + bubbleW
                        val bubbleCenterX = (bubbleLeft + bubbleRight) * 0.5f
                        val bubbleTop = (barH - bubbleH) / 2f
                        val bubbleBottom = bubbleTop + bubbleH
                        val bubbleRadius = bubbleH / 2f
                        val bubbleCr = CornerRadius(bubbleRadius, bubbleRadius)

                        if (lensVis > 0.01f) {
                            if (exp > 0.01f && isGlass && clampedCollapse < 0.25f) {
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.56f * exp * lensVis),
                                    topLeft = Offset(bubbleLeft, bubbleTop),
                                    size = Size(bubbleW, bubbleH),
                                    cornerRadius = bubbleCr,
                                    blendMode = BlendMode.DstOut
                                )
                            }

                            val restPillAlpha = if (isDark) 0.62f else 0.85f
                            val expandedPillAlpha = if (isDark) 0.18f else 0.32f
                            val currentFillAlpha = (restPillAlpha + (expandedPillAlpha - restPillAlpha) * exp) * lensVis
                            val pillBaseColor = if (isDark) Color(0xFF070A10) else Color.White

                            drawRoundRect(
                                color = pillBaseColor.copy(alpha = currentFillAlpha),
                                topLeft = Offset(bubbleLeft, bubbleTop),
                                size = Size(bubbleW, bubbleH),
                                cornerRadius = bubbleCr
                            )

                            if (exp > 0.03f) {
                                lensClipPath.reset()
                                lensClipPath.addRoundRect(
                                    RoundRect(
                                        left = bubbleLeft,
                                        top = bubbleTop,
                                        right = bubbleRight,
                                        bottom = bubbleBottom,
                                        cornerRadius = bubbleCr
                                    )
                                )
                                clipPath(lensClipPath) {
                                    drawRoundRect(
                                        brush = Brush.radialGradient(
                                            colorStops = arrayOf(
                                                0.00f to Color.Transparent,
                                                0.58f to Color.Transparent,
                                                0.84f to v2ElectricBlue.copy(alpha = (if (isDark) 0.14f else 0.10f) * exp),
                                                1.00f to Color.White.copy(alpha = (if (isDark) 0.24f else 0.35f) * exp)
                                            ),
                                            center = Offset(bubbleCenterX, barH * 0.5f),
                                            radius = (bubbleW * 0.54f).coerceAtLeast(10f)
                                        ),
                                        topLeft = Offset(bubbleLeft, bubbleTop),
                                        size = Size(bubbleW, bubbleH),
                                        cornerRadius = bubbleCr
                                    )

                                    val maxBendPx = 8.dp.toPx() * exp
                                    val edgeStartX = bubbleLeft - 4.dp.toPx()
                                    val edgeEndX = bubbleRight + 4.dp.toPx()

                                    topChromaPath.reset()
                                    topChromaPath.moveTo(edgeStartX, 1.5.dp.toPx())
                                    topChromaPath.quadraticTo(bubbleCenterX, 1.5.dp.toPx() + maxBendPx * 1.28f, edgeEndX, 1.5.dp.toPx())

                                    bottomChromaPath.reset()
                                    bottomChromaPath.moveTo(edgeStartX, barH - 1.5.dp.toPx())
                                    bottomChromaPath.quadraticTo(bubbleCenterX, barH - 1.5.dp.toPx() - maxBendPx * 1.28f, edgeEndX, barH - 1.5.dp.toPx())

                                    val chromaEdgeBrush = Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.00f to v2CyanCaustic.copy(alpha = 0.65f * exp),
                                            0.22f to v2BlueAccent.copy(alpha = 0.55f * exp),
                                            0.50f to v2ElectricBlue.copy(alpha = 0.30f * exp),
                                            0.78f to v2BlueAccent.copy(alpha = 0.55f * exp),
                                            1.00f to v2VioletFringe.copy(alpha = 0.65f * exp)
                                        ),
                                        startX = bubbleLeft,
                                        endX = bubbleRight
                                    )
                                    drawPath(path = topChromaPath, brush = chromaEdgeBrush, style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round))
                                    drawPath(path = bottomChromaPath, brush = chromaEdgeBrush, style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round))

                                    topRefractPath.reset()
                                    topRefractPath.moveTo(edgeStartX, 0.8.dp.toPx())
                                    topRefractPath.quadraticTo(bubbleCenterX, 0.8.dp.toPx() + maxBendPx, edgeEndX, 0.8.dp.toPx())

                                    bottomRefractPath.reset()
                                    bottomRefractPath.moveTo(edgeStartX, barH - 0.8.dp.toPx())
                                    bottomRefractPath.quadraticTo(bubbleCenterX, barH - 0.8.dp.toPx() - maxBendPx, edgeEndX, barH - 0.8.dp.toPx())

                                    val whiteRefractBrush = Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.White.copy(alpha = 0.72f * exp),
                                            0.20f to Color.White.copy(alpha = 0.45f * exp),
                                            0.50f to Color.White.copy(alpha = 0.22f * exp),
                                            0.80f to Color.White.copy(alpha = 0.45f * exp),
                                            1.00f to Color.White.copy(alpha = 0.72f * exp)
                                        ),
                                        startX = bubbleLeft,
                                        endX = bubbleRight
                                    )
                                    drawPath(path = topRefractPath, brush = whiteRefractBrush, style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round))
                                    drawPath(path = bottomRefractPath, brush = whiteRefractBrush, style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }
                        }

                        // 3. Foreground Tab Icons & Labels
                        drawContent()

                        // 4. Front 3D Liquid Lens Meniscus Rim & Specular Catchlights
                        if (lensVis > 0.01f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.White.copy(alpha = (0.16f + 0.18f * exp) * lensVis),
                                        0.20f to Color.White.copy(alpha = (0.03f + 0.04f * exp) * lensVis),
                                        0.50f to Color.Transparent,
                                        0.80f to Color.White.copy(alpha = (0.02f + 0.04f * exp) * lensVis),
                                        1.00f to Color.White.copy(alpha = (0.12f + 0.16f * exp) * lensVis)
                                    ),
                                    startY = bubbleTop,
                                    endY = bubbleBottom
                                ),
                                topLeft = Offset(bubbleLeft, bubbleTop),
                                size = Size(bubbleW, bubbleH),
                                cornerRadius = bubbleCr
                            )

                            val innerRimInset = 2.1.dp.toPx()
                            val innerRimStroke = (1.5f + 1.6f * exp).dp.toPx()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.00f to v2CyanCaustic.copy(alpha = (0.18f + 0.38f * exp) * lensVis),
                                        0.22f to Color.White.copy(alpha = (0.14f + 0.24f * exp) * lensVis),
                                        0.50f to Color.Transparent,
                                        0.78f to Color.White.copy(alpha = (0.14f + 0.24f * exp) * lensVis),
                                        1.00f to v2BlueAccent.copy(alpha = (0.20f + 0.40f * exp) * lensVis)
                                    ),
                                    start = Offset(bubbleLeft, bubbleTop),
                                    end = Offset(bubbleRight, bubbleBottom)
                                ),
                                topLeft = Offset(bubbleLeft + innerRimInset, bubbleTop + innerRimInset),
                                size = Size((bubbleW - innerRimInset * 2f).coerceAtLeast(1f), (bubbleH - innerRimInset * 2f).coerceAtLeast(1f)),
                                cornerRadius = CornerRadius((bubbleRadius - innerRimInset).coerceAtLeast(1f), (bubbleRadius - innerRimInset).coerceAtLeast(1f)),
                                style = Stroke(width = innerRimStroke)
                            )

                            val rimBaseColor = if (isDark) Color.White else Color(0xFF334155)
                            val outerStrokeW = (1.2f + 0.8f * exp).dp.toPx()
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.White.copy(alpha = (0.62f + 0.34f * exp) * lensVis),
                                        0.14f to v2CyanCaustic.copy(alpha = (0.30f + 0.42f * exp) * lensVis),
                                        0.32f to rimBaseColor.copy(alpha = (0.38f + 0.36f * exp) * lensVis),
                                        0.50f to rimBaseColor.copy(alpha = (0.52f + 0.38f * exp) * lensVis),
                                        0.68f to rimBaseColor.copy(alpha = (0.38f + 0.36f * exp) * lensVis),
                                        0.86f to v2BlueAccent.copy(alpha = (0.30f + 0.42f * exp) * lensVis),
                                        1.00f to Color.White.copy(alpha = (0.62f + 0.34f * exp) * lensVis)
                                    ),
                                    startX = bubbleLeft,
                                    endX = bubbleRight
                                ),
                                topLeft = Offset(bubbleLeft, bubbleTop),
                                size = Size(bubbleW, bubbleH),
                                cornerRadius = bubbleCr,
                                style = Stroke(width = outerStrokeW)
                            )

                            val topGlintW = bubbleW * 0.58f
                            val topGlintStartX = bubbleLeft + (bubbleW - topGlintW) / 2f
                            val topGlintY = bubbleTop + 1.6.dp.toPx()
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = (0.58f + 0.36f * exp) * lensVis), Color.Transparent),
                                    startX = topGlintStartX,
                                    endX = topGlintStartX + topGlintW
                                ),
                                start = Offset(topGlintStartX, topGlintY),
                                end = Offset(topGlintStartX + topGlintW, topGlintY),
                                strokeWidth = (1.15f + 0.65f * exp).dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val horizontalInnerPad = 5.dp

            // Foreground Tab Items Row (fades out cleanly as bar collapses into 1 left capsule)
            if (fullTabsAlpha > 0.01f) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = fullTabsAlpha }
                        .padding(horizontal = horizontalInnerPad),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                navigationItems.forEachIndexed { index, screen ->
                    val signedDist = animatedIndex - index.toFloat()
                    val distanceFromBubble = abs(signedDist)
                    val isHoveredOrSelected = distanceFromBubble < 0.5f
                    val iconRes = remember(isHoveredOrSelected, screen) {
                        if (isHoveredOrSelected) screen.iconIdActive else screen.iconIdInactive
                    }

                    val iconTintColor by animateColorAsState(
                        targetValue = if (isSoftNav) {
                            if (isHoveredOrSelected) com.ikyvortex.vortexmusic.ui.theme.SoftPalette.ink(isDark)
                            else com.ikyvortex.vortexmusic.ui.theme.SoftPalette.ink(isDark).copy(alpha = 0.72f)
                        } else if (isEditorial) {
                            if (isHoveredOrSelected) {
                                if (isDark) Color(0xFF0A0A0D) else Color(0xFFFBF9F5)
                            } else {
                                if (isDark) Color(0xFFA8A49E) else Color(0xFF52504A)
                            }
                        } else {
                            if (isHoveredOrSelected) {
                                if (isDark) cyanNeon else cyanDeep
                            } else {
                                if (isDark) VortexObsidianGlass.MutedSlate.copy(alpha = 0.85f) else Color(0xFF334155)
                            }
                        },
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                        label = "navItemIconColor_$index"
                    )

                    val labelColor by animateColorAsState(
                        targetValue = if (isSoftNav || isEditorial) {
                            iconTintColor
                        } else {
                            if (isHoveredOrSelected) {
                                if (isDark) Color(0xFFF0F9FF) else cyanDeep
                            } else {
                                if (isDark) VortexObsidianGlass.MutedSlate.copy(alpha = 0.78f) else Color(0xFF334155)
                            }
                        },
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                        label = "navItemLabelColor_$index"
                    )

                    val edgeRefractionFactor = if (!isSoftNav && !isEditorial && lensExpansionProgress > 0.04f) {
                        val edgeProximity = (1f - abs(distanceFromBubble - 0.46f) / 0.46f).coerceIn(0f, 1f)
                        edgeProximity * lensExpansionProgress
                    } else {
                        0f
                    }

                    val tabWeight by animateFloatAsState(
                        targetValue = if (!isSoftNav && !isEditorial && isHoveredOrSelected) 2.15f else 1f,
                        animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
                        label = "navTabV7Weight_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(tabWeight.coerceAtLeast(0.5f))
                            .fillMaxHeight()
                            .graphicsLayer {
                                val dist = distanceFromBubble.coerceIn(0f, 1f)
                                val proximity = 1f - dist
                                val baseScale = 1f + proximity * (0.04f + 0.09f * lensExpansionProgress)
                                val edgeStretchX = 1f + edgeRefractionFactor * 0.13f
                                val edgeStretchY = 1f + edgeRefractionFactor * 0.05f
                                scaleX = baseScale * edgeStretchX
                                scaleY = baseScale * edgeStretchY
                                translationX = (-signedDist).coerceIn(-1f, 1f) * edgeRefractionFactor * 4.dp.toPx()
                                translationY = -proximity * (1.2f + 0.8f * lensExpansionProgress).dp.toPx()
                            }
                            .testTag("nav_item_${screen.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (edgeRefractionFactor > 0.05f) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(bottom = 2.dp)
                                    .graphicsLayer {
                                        alpha = (edgeRefractionFactor * 0.70f).coerceIn(0f, 0.80f)
                                        val shiftDir = if (signedDist >= 0f) -1f else 1f
                                        translationX = shiftDir * (2.4.dp.toPx() * edgeRefractionFactor)
                                        scaleX = 1.05f
                                        scaleY = 1.03f
                                    }
                            ) {
                                if (screen == Screens.Library) {
                                    LibraryBookshelfIcon(
                                        tint = cyanBright,
                                        modifier = Modifier.size(if (slimNav) 19.dp else 20.dp)
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = null,
                                        tint = cyanBright,
                                        modifier = Modifier.size(if (slimNav) 19.dp else 20.dp)
                                    )
                                }
                                if (!slimNav) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(screen.titleId),
                                        color = cyanBright,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.1).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = if (isHoveredOrSelected) 8.dp else 2.dp)
                        ) {
                            val tabVec = if (isHoveredOrSelected) screen.vectorActive else screen.vectorInactive
                            if (screen == Screens.Library) {
                                LibraryBookshelfIcon(
                                    tint = iconTintColor,
                                    modifier = Modifier.size(if (slimNav) 19.dp else 20.dp)
                                )
                            } else if (tabVec != null) {
                                Icon(
                                    imageVector = tabVec,
                                    contentDescription = stringResource(screen.titleId),
                                    tint = iconTintColor,
                                    modifier = Modifier.size(if (slimNav) 19.dp else 20.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = stringResource(screen.titleId),
                                    tint = iconTintColor,
                                    modifier = Modifier.size(if (slimNav) 19.dp else 20.dp)
                                )
                            }

                            if (!slimNav && isHoveredOrSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(screen.titleId),
                                    color = labelColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.1).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

                        }

            // Compact Left Capsule Icon (muncul halus saat navigasi menyusut ke 1 tombol kiri)
            if (compactIconAlpha > 0.01f) {
                val compactTint = if (isSoftNav) {
                    com.ikyvortex.vortexmusic.ui.theme.SoftPalette.ink(isDark)
                } else if (isEditorial) {
                    if (isDark) Color(0xFFF5F2EB) else Color(0xFF111111)
                } else {
                    if (isDark) cyanNeon else cyanDeep
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = compactIconAlpha
                            val iconScale = 0.72f + 0.28f * compactIconAlpha
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (activeScreen == Screens.Library) {
                        LibraryBookshelfIcon(
                            tint = compactTint,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = activeScreen.iconIdActive),
                            contentDescription = stringResource(activeScreen.titleId),
                            tint = compactTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        }
    }
}