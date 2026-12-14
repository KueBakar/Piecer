package com.piecer.app.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.piecer.app.R
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Ink
import com.piecer.app.ui.theme.LocalDarkTheme
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.Mist
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.ui.theme.White
import kotlinx.coroutines.launch

/** Padding bawah yang wajib ditambahkan layar bergulir agar konten tidak tertutup pil. */
val LocalBottomNavContentPadding = staticCompositionLocalOf { 0.dp }

private const val RUBBER_BAND_RESISTANCE = 0.35f
private const val NAV_TRANSITION_MS = 120
private const val FAB_ROTATION_DEG = 45f

private val DarkPillBorder = Color(0xFF3A3A3C)
private val DarkIndicatorFill = Color(0xFF3A3A3C)
private val DarkIndicatorBorder = Color(0xFF52525B)
private val DarkInactiveIcon = Color(0xFFB4B4BB)
private val LightInactiveIcon = Color(0xFF52525B)

@Stable
private class NavDragState {
    var active by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var centerX by mutableFloatStateOf(0f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PiecerBottomBar(
    currentRoute: String?,
    onTabSelected: (PiecerTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val reduceMotion = LocalReduceMotion.current
    val isDarkTheme = LocalDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val tabs = PiecerTab.entries
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.let { if (it >= 0) it else 0 }
    val position = remember { Animatable(selectedIndex.toFloat()) }
    val dragState = remember { NavDragState() }

    LaunchedEffect(selectedIndex, reduceMotion) {
        val target = selectedIndex.toFloat()
        if (reduceMotion) {
            position.snapTo(target)
        } else {
            position.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            )
        }
    }

    var hasAppeared by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        hasAppeared = true
    }

    val imeVisible = WindowInsets.isImeVisible
    val appearAlphaState = animateFloatAsState(
        targetValue = if (hasAppeared && !imeVisible) 1f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            tween(durationMillis = NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
        },
        label = "navPillAlpha"
    )

    val horizontalInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val leftInsetPx = horizontalInsets.getLeft(density, layoutDirection).toFloat()
    val rightInsetPx = horizontalInsets.getRight(density, layoutDirection).toFloat()

    val pillBackgroundColor = if (isDarkTheme) Charcoal else White
    val pillBorderColor = if (isDarkTheme) DarkPillBorder else Mist
    val indicatorColor = if (isDarkTheme) DarkIndicatorFill else Mist
    val indicatorBorderColor = if (isDarkTheme) DarkIndicatorBorder else Color.Transparent
    val indicatorBorderPx = with(density) { 1.dp.toPx() }
    val indicatorSizePx = with(density) { spacing.navIndicatorSize.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = spacing.navPillFloatMargin)
            .graphicsLayer { alpha = appearAlphaState.value },
        contentAlignment = Alignment.Center
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val preferredSlotWidthPx = with(density) { spacing.navPillSlotWidth.toPx() }
        val pillHorizontalPaddingPx = with(density) { spacing.navPillHorizontalPadding.toPx() }
        val gapPx = with(density) { spacing.navFabGap.toPx() }
        val fabSizePx = with(density) { spacing.navFabSize.toPx() }
        val minOuterMarginPx = with(density) { spacing.xs.toPx() }

        val groupLayout = remember(
            containerWidthPx,
            leftInsetPx,
            rightInsetPx,
            tabs.size,
            preferredSlotWidthPx,
            pillHorizontalPaddingPx,
            gapPx,
            fabSizePx,
            minOuterMarginPx
        ) {
            computeNavGroupLayout(
                containerWidthPx = containerWidthPx,
                leftInsetPx = leftInsetPx,
                rightInsetPx = rightInsetPx,
                slotCount = tabs.size,
                preferredSlotWidthPx = preferredSlotWidthPx,
                pillHorizontalPaddingPx = pillHorizontalPaddingPx,
                gapPx = gapPx,
                fabSizePx = fabSizePx,
                minOuterMarginPx = minOuterMarginPx
            )
        }

        val tabWidths = remember(tabs.size, groupLayout.slotWidthPx) {
            navEqualSlotWidths(tabs.size, groupLayout.slotWidthPx)
        }
        val tabCenters = remember(tabWidths, pillHorizontalPaddingPx) {
            navTabCenters(tabWidths, originX = pillHorizontalPaddingPx)
        }

        val pillWidthDp = with(density) { groupLayout.pillWidthPx.toDp() }
        val slotWidthDp = with(density) { groupLayout.slotWidthPx.toDp() }
        val leftMarginDp = with(density) { groupLayout.leftMarginPx.toDp() }
        val rightMarginDp = with(density) { groupLayout.rightMarginPx.toDp() }

        Row(
            modifier = Modifier.padding(start = leftMarginDp, end = rightMarginDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(pillWidthDp)
                    .height(spacing.navPillHeight)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    color = pillBackgroundColor,
                    border = BorderStroke(1.dp, pillBorderColor),
                    shadowElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (tabCenters.isEmpty()) return@drawBehind
                                val centerX = if (dragState.active) {
                                    dragState.centerX
                                } else {
                                    navTabCenterAt(tabCenters, position.value)
                                }
                                val bounds = navIndicatorBounds(
                                    centerX = centerX,
                                    pillHeightPx = size.height,
                                    indicatorSizePx = indicatorSizePx,
                                    stretch = 1f
                                )
                                drawRoundRect(
                                    color = indicatorColor,
                                    topLeft = Offset(bounds.leftPx, bounds.topPx),
                                    size = Size(bounds.widthPx, bounds.heightPx),
                                    cornerRadius = CornerRadius(
                                        bounds.cornerRadiusPx,
                                        bounds.cornerRadiusPx
                                    )
                                )
                                if (isDarkTheme) {
                                    drawRoundRect(
                                        color = indicatorBorderColor,
                                        topLeft = Offset(bounds.leftPx, bounds.topPx),
                                        size = Size(bounds.widthPx, bounds.heightPx),
                                        cornerRadius = CornerRadius(
                                            bounds.cornerRadiusPx,
                                            bounds.cornerRadiusPx
                                        ),
                                        style = Stroke(width = indicatorBorderPx)
                                    )
                                }
                            }
                            .pointerInput(
                                tabCenters,
                                selectedIndex,
                                reduceMotion
                            ) {
                                var dragTotalPx = 0f
                                var lastHapticIndex = selectedIndex

                                fun settle(nearestIndex: Int, navigate: Boolean) {
                                    val visualProgress = dragState.progress.coerceIn(
                                        0f,
                                        (tabs.size - 1).toFloat()
                                    )
                                    val target = nearestIndex.toFloat()
                                    scope.launch {
                                        position.snapTo(visualProgress)
                                        dragState.active = false
                                        if (navigate && nearestIndex != selectedIndex) {
                                            onTabSelected(tabs[nearestIndex])
                                        }
                                        if (reduceMotion) {
                                            position.snapTo(target)
                                        } else {
                                            position.animateTo(
                                                targetValue = target,
                                                animationSpec = tween(
                                                    durationMillis = NAV_TRANSITION_MS,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                        }
                                    }
                                }

                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        if (tabCenters.isNotEmpty()) {
                                            dragTotalPx = 0f
                                            lastHapticIndex = selectedIndex
                                            dragState.active = true
                                            dragState.progress = selectedIndex.toFloat()
                                            dragState.centerX =
                                                tabCenters[selectedIndex.coerceIn(
                                                    0,
                                                    tabCenters.lastIndex
                                                )]
                                        }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        if (!dragState.active || tabCenters.isEmpty()) {
                                            return@detectHorizontalDragGestures
                                        }
                                        dragTotalPx += dragAmount
                                        val startCenter =
                                            tabCenters[selectedIndex.coerceIn(
                                                0,
                                                tabCenters.lastIndex
                                            )]
                                        val visualCenter = rubberBandOffset(
                                            value = startCenter + dragTotalPx,
                                            minValue = tabCenters.first(),
                                            maxValue = tabCenters.last(),
                                            resistance = RUBBER_BAND_RESISTANCE
                                        )
                                        val progress = navProgressFromCenterX(
                                            visualCenter,
                                            tabCenters
                                        )
                                        dragState.centerX = visualCenter
                                        dragState.progress = progress

                                        val hoveredIndex = nearestNavTab(progress, tabs.size)
                                        if (shouldTriggerNavHaptic(
                                                lastHapticIndex,
                                                hoveredIndex
                                            )
                                        ) {
                                            lastHapticIndex = hoveredIndex
                                            haptic.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove
                                            )
                                        }
                                    },
                                    onDragEnd = {
                                        if (dragState.active) {
                                            settle(
                                                nearestIndex = nearestNavTab(
                                                    dragState.progress,
                                                    tabs.size
                                                ),
                                                navigate = true
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        if (dragState.active) {
                                            settle(selectedIndex, navigate = false)
                                        }
                                    }
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = spacing.navPillHorizontalPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                key(tab.route) {
                                    val isSelected = index == selectedIndex
                                    val onTabClick = remember(index, isSelected, onTabSelected, haptic) {
                                        {
                                            if (!isSelected) {
                                                haptic.performHapticFeedback(
                                                    HapticFeedbackType.TextHandleMove
                                                )
                                            }
                                            onTabSelected(tab)
                                        }
                                    }
                                    NavTabItem(
                                        tab = tab,
                                        selected = isSelected,
                                        isDarkTheme = isDarkTheme,
                                        reduceMotion = reduceMotion,
                                        onClick = onTabClick,
                                        modifier = Modifier
                                            .width(slotWidthDp)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(spacing.navFabGap))

            NavAddButton(
                isDarkTheme = isDarkTheme,
                reduceMotion = reduceMotion,
                onClick = onAddClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavTabItem(
    tab: PiecerTab,
    selected: Boolean,
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val label = stringResource(id = tab.labelRes)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            tween(durationMillis = NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
        },
        label = "navTabPress"
    )

    val activeIconColor = if (isDarkTheme) White else Ink
    val inactiveIconColor = if (isDarkTheme) DarkInactiveIcon else LightInactiveIcon
    val iconTint = if (selected) activeIconColor else inactiveIconColor
    val tooltipState = rememberTooltipState()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Text(text = label)
            }
        },
        state = tooltipState,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick
                )
                .semantics { contentDescription = label }
                .graphicsLayer {
                    val s = pressScaleState.value
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(spacing.iconLg)
            )
        }
    }
}

@Composable
private fun NavAddButton(
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val spacing = PiecerTheme.spacing
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconRotation = remember { Animatable(0f) }
    val containerColor = if (isDarkTheme) White else Ink
    val contentColor = if (isDarkTheme) Ink else White
    val borderColor = if (isDarkTheme) DarkPillBorder else Mist

    LaunchedEffect(isPressed, reduceMotion) {
        val target = if (isPressed) FAB_ROTATION_DEG else 0f
        if (reduceMotion) {
            iconRotation.snapTo(target)
        } else {
            iconRotation.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            )
        }
    }

    val handleClick = remember(onClick, reduceMotion, haptic, scope, iconRotation) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (!reduceMotion) {
                scope.launch {
                    iconRotation.animateTo(
                        targetValue = FAB_ROTATION_DEG,
                        animationSpec = tween(durationMillis = NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
                    )
                }
            }
            onClick()
        }
    }

    Surface(
        onClick = handleClick,
        modifier = Modifier.size(spacing.navFabSize),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(id = R.string.nav_add),
                modifier = Modifier
                    .size(spacing.iconLg)
                    .graphicsLayer { rotationZ = iconRotation.value }
            )
        }
    }
}
