package com.piecer.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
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
    var motionPx by mutableFloatStateOf(0f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PiecerBottomBar(
    currentRoute: String?,
    onTabSelected: (PiecerTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAddButtonCenterChanged: ((Offset) -> Unit)? = null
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
    val dragLift = remember { Animatable(0f) }
    val dragState = remember { NavDragState() }

    LaunchedEffect(selectedIndex, reduceMotion) {
        val target = selectedIndex.toFloat()
        if (reduceMotion) {
            position.snapTo(target)
        } else {
            position.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.70f,
                    stiffness = 420f
                )
            )
        }
    }

    LaunchedEffect(dragState.active, reduceMotion) {
        val target = if (dragState.active) 1f else 0f
        if (reduceMotion) {
            dragLift.snapTo(target)
        } else {
            dragLift.animateTo(
                targetValue = target,
                animationSpec = if (dragState.active) {
                    spring(dampingRatio = 0.62f, stiffness = 500f)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 420f)
                }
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
                    .graphicsLayer {
                        if (!reduceMotion) {
                            val lift = dragLift.value
                            val s = 1f + 0.03f * lift
                            scaleX = s
                            scaleY = s
                            translationY = -4f * density.density * lift
                        }
                    }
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
                                val lift = dragLift.value
                                val centerX = if (dragState.active) {
                                    dragState.centerX
                                } else {
                                    navTabCenterAt(tabCenters, position.value)
                                }
                                val motionPx = if (dragState.active) {
                                    dragState.motionPx
                                } else {
                                    position.velocity * 3.2f
                                }
                                val stretch = if (reduceMotion) {
                                    1f
                                } else {
                                    navMotionStretch(motionPx, maxStretch = 0.26f)
                                }
                                val activeIndicatorSize = indicatorSizePx * (1f + 0.12f * lift)
                                val bounds = navIndicatorBounds(
                                    centerX = centerX,
                                    pillHeightPx = size.height,
                                    indicatorSizePx = activeIndicatorSize,
                                    stretch = stretch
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
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                                    dragState.motionPx = 0f
                                    dragState.active = false
                                    if (navigate && nearestIndex != selectedIndex) {
                                        onTabSelected(tabs[nearestIndex])
                                    }
                                    if (reduceMotion) {
                                        position.snapTo(target)
                                    } else {
                                        position.animateTo(
                                            targetValue = target,
                                            animationSpec = spring(
                                                dampingRatio = 0.68f,
                                                stiffness = 400f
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
                                        dragState.motionPx = 0f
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
                                    dragState.motionPx = dragState.motionPx * 0.55f + dragAmount * 0.45f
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
                                    index = index,
                                    selected = isSelected,
                                    isDarkTheme = isDarkTheme,
                                    reduceMotion = reduceMotion,
                                    dragProgressProvider = { dragState.progress },
                                    dragLiftProvider = { dragLift.value },
                                    onClick = onTabClick,
                                    modifier = Modifier
                                        .width(slotWidthDp)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = spacing.navPillHorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            key("label_${tab.route}") {
                                NavDragLabel(
                                    label = stringResource(id = tab.labelRes),
                                    index = index,
                                    isDarkTheme = isDarkTheme,
                                    reduceMotion = reduceMotion,
                                    dragProgressProvider = { dragState.progress },
                                    dragLiftProvider = { dragLift.value },
                                    modifier = Modifier.width(slotWidthDp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(spacing.navFabGap))

            NavAddButton(
                isDarkTheme = isDarkTheme,
                reduceMotion = reduceMotion,
                onClick = onAddClick,
                onCenterChanged = onAddButtonCenterChanged
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavTabItem(
    tab: PiecerTab,
    index: Int,
    selected: Boolean,
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    dragProgressProvider: () -> Float,
    dragLiftProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val densityPx = LocalDensity.current.density
    val label = stringResource(id = tab.labelRes)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.86f else 1f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.65f, stiffness = 520f)
        },
        label = "navTabPress"
    )

    val selectPop = remember { Animatable(1f) }
    val selectHop = remember { Animatable(0f) }
    val selectTilt = remember { Animatable(0f) }
    var wasSelected by remember { mutableStateOf(selected) }

    LaunchedEffect(selected, reduceMotion) {
        if (selected && !wasSelected && !reduceMotion) {
            launch {
                selectPop.snapTo(0.76f)
                selectPop.animateTo(
                    targetValue = 1.24f,
                    animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing)
                )
                selectPop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = 420f
                    )
                )
            }
            launch {
                selectHop.animateTo(
                    targetValue = -7f * densityPx,
                    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
                )
                selectHop.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.50f,
                        stiffness = 400f
                    )
                )
            }
            launch {
                val tiltDeg = if (index % 2 == 0) -10f else 10f
                selectTilt.animateTo(
                    targetValue = tiltDeg,
                    animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
                )
                selectTilt.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.45f,
                        stiffness = 420f
                    )
                )
            }
        } else if (!selected || reduceMotion) {
            selectPop.snapTo(1f)
            selectHop.snapTo(0f)
            selectTilt.snapTo(0f)
        }
        wasSelected = selected
    }

    val activeIconColor = if (isDarkTheme) White else Ink
    val inactiveIconColor = if (isDarkTheme) DarkInactiveIcon else LightInactiveIcon
    val iconTint by animateColorAsState(
        targetValue = if (selected) activeIconColor else inactiveIconColor,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navIconTint"
    )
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
                    if (reduceMotion) {
                        scaleX = 1f
                        scaleY = 1f
                        translationY = 0f
                        rotationZ = 0f
                    } else {
                        val lift = dragLiftProvider()
                        val prog = dragProgressProvider()
                        val proximity = (1f - abs(prog - index)).coerceIn(0f, 1f)
                        val dragScale = 1f + 0.26f * proximity * lift
                        val dragLiftY = -10f * densityPx * proximity * lift
                        val totalScale = pressScaleState.value * selectPop.value * dragScale
                        scaleX = totalScale
                        scaleY = totalScale
                        translationY = selectHop.value + dragLiftY
                        rotationZ = selectTilt.value
                    }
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
private fun NavDragLabel(
    label: String,
    index: Int,
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    dragProgressProvider: () -> Float,
    dragLiftProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val densityPx = LocalDensity.current.density
    val containerColor = if (isDarkTheme) White else Ink
    val contentColor = if (isDarkTheme) Ink else White
    val borderColor = if (isDarkTheme) DarkPillBorder else Mist

    Box(
        modifier = modifier
            .wrapContentWidth(unbounded = true)
            .graphicsLayer {
                val lift = dragLiftProvider()
                if (lift <= 0.005f || reduceMotion) {
                    alpha = 0f
                    scaleX = 0.5f
                    scaleY = 0.5f
                    translationY = 0f
                } else {
                    val prog = dragProgressProvider()
                    val proximity = (1f - abs(prog - index) * 1.45f).coerceIn(0f, 1f)
                    val visibility = proximity * lift
                    alpha = visibility
                    val s = 0.55f + 0.45f * visibility
                    scaleX = s
                    scaleY = s
                    translationY = -36f * densityPx * lift + (1f - proximity) * 10f * densityPx
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.dp
        ) {
            Text(
                text = label,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun NavAddButton(
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    onCenterChanged: ((Offset) -> Unit)? = null
) {
    val spacing = PiecerTheme.spacing
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconRotation = remember { Animatable(0f) }
    val fabScaleState = animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.88f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 520f),
        label = "navFabPress"
    )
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
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f)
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
        modifier = Modifier
            .size(spacing.navFabSize)
            .onGloballyPositioned { coords ->
                if (onCenterChanged != null && coords.size.width > 0 && coords.size.height > 0) {
                    val pos = coords.positionInRoot()
                    onCenterChanged(
                        Offset(
                            pos.x + coords.size.width / 2f,
                            pos.y + coords.size.height / 2f
                        )
                    )
                }
            }
            .graphicsLayer {
                val s = fabScaleState.value
                scaleX = s
                scaleY = s
            },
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
