package com.piecer.app.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.piecer.app.R
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.LocalDarkTheme
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.Mist
import com.piecer.app.ui.theme.PiecerTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor

/** Padding bawah yang wajib ditambahkan layar bergulir agar konten tidak tertutup pil. */
val LocalBottomNavContentPadding = staticCompositionLocalOf { 0.dp }

private const val FRAME_BUDGET_THRESHOLD_MS = 22f
private const val FRAME_SAMPLE_WINDOW_NANOS = 400_000_000L
private const val RUBBER_BAND_RESISTANCE = 0.35f
private const val LIQUID_MAX_STRETCH = 0.12f

private class NavDragState {
    var active by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var centerX by mutableFloatStateOf(0f)
    var motionPx by mutableFloatStateOf(0f)

    fun resetMotion() {
        motionPx = 0f
    }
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
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val isDarkTheme = LocalDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var isLightMode by remember { mutableStateOf(false) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            isLightMode = false
            return@LaunchedEffect
        }
        var firstFrameNanos = 0L
        var lastFrameNanos = 0L
        var frameCount = 0
        while (lastFrameNanos - firstFrameNanos < FRAME_SAMPLE_WINDOW_NANOS) {
            withFrameNanos { frameNanos ->
                if (firstFrameNanos == 0L) firstFrameNanos = frameNanos
                lastFrameNanos = frameNanos
                frameCount++
            }
        }
        if (frameCount > 1) {
            val averageFrameMs =
                (lastFrameNanos - firstFrameNanos) / (frameCount - 1) / 1_000_000f
            if (averageFrameMs > FRAME_BUDGET_THRESHOLD_MS) {
                isLightMode = true
            }
        }
    }

    val tabs = PiecerTab.entries
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.let { if (it >= 0) it else 0 }
    val position = remember { Animatable(selectedIndex.toFloat()) }
    val dragState = remember { NavDragState() }
    val tabWeights = remember { DEFAULT_NAV_TAB_WEIGHTS.copyOf() }

    LaunchedEffect(dragState.active) {
        if (!dragState.active) return@LaunchedEffect
        while (dragState.active) {
            withFrameNanos { }
            dragState.motionPx *= 0.82f
        }
    }

    LaunchedEffect(selectedIndex, reduceMotion, isLightMode) {
        val target = selectedIndex.toFloat()
        when {
            reduceMotion -> position.snapTo(target)
            isLightMode -> position.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
            else -> position.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    var hasAppeared by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        hasAppeared = true
    }

    val imeVisible = WindowInsets.isImeVisible
    val hiddenOffsetPx = with(density) {
        (spacing.navPillHeight + spacing.navPillFloatMargin).toPx()
    }
    val appearOffset by animateFloatAsState(
        targetValue = if (hasAppeared && !imeVisible) 0f else hiddenOffsetPx,
        animationSpec = when {
            reduceMotion -> snap()
            isLightMode -> tween(durationMillis = 180, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "navPillAppear"
    )

    var pillWidthPx by remember { mutableFloatStateOf(0f) }
    val tabWidths = remember(pillWidthPx, tabWeights) {
        navTabWidths(pillWidthPx, tabWeights)
    }
    val tabCenters = remember(tabWidths) { navTabCenters(tabWidths) }
    val indicatorInsetPx = with(density) { spacing.navIndicatorInset.toPx() }
    val indicatorMinWidthPx = with(density) { 36.dp.toPx() }
    val indicatorWidths = remember(tabWidths, indicatorInsetPx, indicatorMinWidthPx) {
        navTabIndicatorWidths(tabWidths, indicatorInsetPx, indicatorMinWidthPx)
    }
    val indicatorVerticalInsetPx = with(density) { spacing.navIndicatorInset.toPx() }
    val indicatorColor = if (isDarkTheme) Charcoal else Mist

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.navPillHorizontalMargin)
            .navigationBarsPadding()
            .padding(bottom = spacing.navPillFloatMargin)
            .graphicsLayer { translationY = appearOffset }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(spacing.navPillHeight)
                    .onSizeChanged { pillWidthPx = it.width.toFloat() }
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    color = colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(spacing.borderWidth, colorScheme.outlineVariant),
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (pillWidthPx <= 0f || indicatorWidths.isEmpty()) {
                                    return@drawBehind
                                }
                                val visualProgress = if (dragState.active) {
                                    dragState.progress
                                } else {
                                    position.value
                                }
                                val clamped = visualProgress.coerceIn(
                                    0f,
                                    (indicatorWidths.size - 1).toFloat()
                                )
                                val lower = floor(clamped).toInt()
                                    .coerceIn(0, (indicatorWidths.size - 2).coerceAtLeast(0))
                                val upper = (lower + 1).coerceAtMost(indicatorWidths.size - 1)
                                val fraction = clamped - lower
                                val baseWidth = indicatorWidths[lower] +
                                    (indicatorWidths[upper] - indicatorWidths[lower]) * fraction
                                val stretch = if (
                                    dragState.active && !isLightMode && !reduceMotion
                                ) {
                                    navMotionStretch(dragState.motionPx, LIQUID_MAX_STRETCH)
                                } else {
                                    1f
                                }
                                val capsuleWidth = baseWidth * stretch
                                val capsuleHeight =
                                    (size.height - indicatorVerticalInsetPx * 2f)
                                        .coerceAtLeast(1f)
                                val centerX = if (dragState.active) {
                                    dragState.centerX
                                } else {
                                    navTabCenterAt(tabCenters, visualProgress)
                                }
                                val radius = capsuleHeight / 2f
                                drawRoundRect(
                                    color = indicatorColor,
                                    topLeft = Offset(
                                        x = centerX - capsuleWidth / 2f,
                                        y = (size.height - capsuleHeight) / 2f
                                    ),
                                    size = Size(capsuleWidth, capsuleHeight),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                            }
                            .pointerInput(
                                tabCenters,
                                tabWidths,
                                selectedIndex,
                                reduceMotion,
                                isLightMode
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
                                        dragState.resetMotion()
                                        if (navigate && nearestIndex != selectedIndex) {
                                            onTabSelected(tabs[nearestIndex])
                                        }
                                        when {
                                            reduceMotion -> position.snapTo(target)
                                            isLightMode -> position.animateTo(
                                                targetValue = target,
                                                animationSpec = tween(
                                                    durationMillis = 180,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                            else -> position.animateTo(
                                                targetValue = target,
                                                animationSpec = spring(
                                                    dampingRatio = 0.72f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                }

                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        if (tabCenters.isNotEmpty() && pillWidthPx > 0f) {
                                            dragTotalPx = 0f
                                            lastHapticIndex = selectedIndex
                                            dragState.active = true
                                            dragState.progress = selectedIndex.toFloat()
                                            dragState.centerX =
                                                tabCenters[selectedIndex.coerceIn(
                                                    0,
                                                    tabCenters.lastIndex
                                                )]
                                            dragState.resetMotion()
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
                                        dragState.motionPx =
                                            dragState.motionPx * 0.6f + dragAmount * 0.4f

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
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                NavTabItem(
                                    tab = tab,
                                    index = index,
                                    selected = index == selectedIndex,
                                    reduceMotion = reduceMotion,
                                    isLightMode = isLightMode,
                                    dragState = dragState,
                                    tabCount = tabs.size,
                                    onClick = {
                                        if (index != selectedIndex) {
                                            haptic.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove
                                            )
                                        }
                                        onTabSelected(tab)
                                    },
                                    modifier = Modifier
                                        .weight(tabWeights[index])
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(spacing.navFabGap))

            NavAddButton(
                reduceMotion = reduceMotion,
                isLightMode = isLightMode,
                onClick = onAddClick
            )
        }
    }
}

@Composable
private fun NavTabItem(
    tab: PiecerTab,
    index: Int,
    selected: Boolean,
    reduceMotion: Boolean,
    isLightMode: Boolean,
    dragState: NavDragState,
    tabCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val label = stringResource(id = tab.labelRes)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = when {
            reduceMotion -> snap()
            isLightMode -> tween(durationMillis = 180, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
        },
        label = "navTabPress"
    )

    val selection = remember { Animatable(if (selected) 1f else 0f) }
    val pop = remember { Animatable(if (selected) 1f else 0.9f) }

    LaunchedEffect(selected, reduceMotion, isLightMode) {
        val selectionTarget = if (selected) 1f else 0f
        when {
            reduceMotion -> selection.snapTo(selectionTarget)
            isLightMode -> selection.animateTo(
                selectionTarget,
                tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
            else -> selection.animateTo(
                selectionTarget,
                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        if (selected) {
            when {
                reduceMotion -> pop.snapTo(1f)
                isLightMode -> pop.animateTo(
                    1f,
                    tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
                else -> {
                    pop.snapTo(0.85f)
                    pop.animateTo(
                        targetValue = 1f,
                        animationSpec = keyframes {
                            durationMillis = 320
                            0.85f at 0
                            1.12f at 100
                            1f at 320
                        }
                    )
                }
            }
        } else {
            when {
                reduceMotion -> pop.snapTo(0.9f)
                isLightMode -> pop.animateTo(
                    0.9f,
                    tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
                else -> pop.animateTo(
                    0.9f,
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }

    val iconContentColor = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant
    val labelShiftPx = with(LocalDensity.current) { spacing.xs.toPx() }
    val inactiveAlpha = 0.55f

    Column(
        modifier = modifier
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { contentDescription = label }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(vertical = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = null,
            tint = iconContentColor,
            modifier = Modifier
                .size(spacing.iconLg)
                .graphicsLayer {
                    val proximity = if (dragState.active && tabCount > 1) {
                        (1f - abs(dragState.progress - index)).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val dragBoost = 1f + 0.05f * proximity
                    val scale = pop.value * dragBoost
                    scaleX = scale
                    scaleY = scale
                    alpha = (inactiveAlpha +
                        (1f - inactiveAlpha) * selection.value.coerceIn(0f, 1f))
                        .coerceIn(0f, 1f)
                }
        )
        Spacer(modifier = Modifier.height(spacing.xxs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = iconContentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clearAndSetSemantics { }
                .graphicsLayer {
                    val visible = selection.value.coerceIn(0f, 1f)
                    alpha = visible
                    translationY = (1f - visible) * labelShiftPx
                }
        )
    }
}

@Composable
private fun NavAddButton(
    reduceMotion: Boolean,
    isLightMode: Boolean,
    onClick: () -> Unit
) {
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = when {
            reduceMotion -> snap()
            isLightMode -> tween(durationMillis = 180, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
        },
        label = "navAddPress"
    )

    val density = LocalDensity.current
    val iconRotation = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(1f) }
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 1.5.dp.toPx() })
    }
    val ringColor = colorScheme.primary
    var pressStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            pressStarted = true
            if (!reduceMotion) {
                iconRotation.animateTo(
                    targetValue = iconRotation.value + 90f,
                    animationSpec = if (isLightMode) {
                        tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    } else {
                        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                    }
                )
            }
        } else if (pressStarted) {
            pressStarted = false
            if (!reduceMotion && !isLightMode) {
                ringProgress.snapTo(0f)
                ringProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .size(spacing.navFabSize)
            .drawBehind {
                val progress = ringProgress.value
                if (progress in 0.001f..0.999f) {
                    drawCircle(
                        color = ringColor,
                        radius = (size.minDimension / 2f) * (1f + 0.55f * progress),
                        alpha = (1f - progress) * 0.45f,
                        style = ringStroke
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            modifier = Modifier
                .size(spacing.navFabSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            shape = CircleShape,
            color = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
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
}
