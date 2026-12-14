package com.piecer.app.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.piecer.app.ui.theme.PiecerTheme

/**
 * State adapter agar satu implementasi [ScrollEdgeFadeImpl] dapat melayani
 * [ScrollState], [LazyListState], dan [LazyGridState] tanpa alokasi per frame.
 */
@Stable
internal interface ScrollEdgeState {
    fun topProgress(fadeThresholdPx: Float): Float
    fun bottomProgress(fadeThresholdPx: Float): Float
}

internal const val BOTTOM_FADE_MAX_ALPHA = 0.96f

internal fun computeBottomFadeZoneHeightPx(
    bottomInsetPx: Float,
    fadeExtraPx: Float
): Float {
    return bottomInsetPx.coerceAtLeast(0f) + fadeExtraPx.coerceAtLeast(0f)
}

internal fun bottomFadeAlphas(): FloatArray = floatArrayOf(0f, 0.24f, 0.70f, BOTTOM_FADE_MAX_ALPHA)

internal fun computeScrollTopProgress(scrollOffsetPx: Int, fadeThresholdPx: Float): Float {
    if (fadeThresholdPx <= 0f) return if (scrollOffsetPx > 0) 1f else 0f
    return (scrollOffsetPx / fadeThresholdPx).coerceIn(0f, 1f)
}

internal fun computeScrollBottomProgress(
    scrollOffsetPx: Int,
    maxScrollPx: Int,
    fadeThresholdPx: Float
): Float {
    if (maxScrollPx <= 0 || maxScrollPx == Int.MAX_VALUE) return 0f
    val remaining = (maxScrollPx - scrollOffsetPx).coerceAtLeast(0)
    if (remaining == 0) return 0f
    if (fadeThresholdPx <= 0f) return 1f
    return (remaining / fadeThresholdPx).coerceIn(0f, 1f)
}

internal fun computeLazyTopProgress(
    canScrollBackward: Boolean,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    fadeThresholdPx: Float
): Float {
    if (!canScrollBackward) return 0f
    if (firstVisibleItemIndex > 0) return 1f
    return computeScrollTopProgress(firstVisibleItemScrollOffset, fadeThresholdPx)
}

internal fun computeLazyBottomProgress(
    canScrollForward: Boolean,
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    lastVisibleItemEndPx: Int,
    viewportContentEndPx: Int,
    fadeThresholdPx: Float
): Float {
    if (!canScrollForward || totalItemsCount <= 0) return 0f
    if (lastVisibleItemIndex < totalItemsCount - 1) return 1f
    val remaining = (lastVisibleItemEndPx - viewportContentEndPx).coerceAtLeast(0)
    if (remaining == 0) return 0f
    if (fadeThresholdPx <= 0f) return 1f
    return (remaining / fadeThresholdPx).coerceIn(0f, 1f)
}

@Composable
fun rememberFadeThresholdPx(fadeThreshold: Dp = 48.dp): Float {
    val density = LocalDensity.current
    return remember(density, fadeThreshold) { with(density) { fadeThreshold.toPx() } }
}

fun scrollStateTopProgress(state: ScrollState, fadeThresholdPx: Float): Float {
    return computeScrollTopProgress(state.value, fadeThresholdPx)
}

fun lazyListTopProgress(state: LazyListState, fadeThresholdPx: Float): Float {
    return computeLazyTopProgress(
        canScrollBackward = state.canScrollBackward,
        firstVisibleItemIndex = state.firstVisibleItemIndex,
        firstVisibleItemScrollOffset = state.firstVisibleItemScrollOffset,
        fadeThresholdPx = fadeThresholdPx
    )
}

fun lazyGridTopProgress(state: LazyGridState, fadeThresholdPx: Float): Float {
    return computeLazyTopProgress(
        canScrollBackward = state.canScrollBackward,
        firstVisibleItemIndex = state.firstVisibleItemIndex,
        firstVisibleItemScrollOffset = state.firstVisibleItemScrollOffset,
        fadeThresholdPx = fadeThresholdPx
    )
}

private class ScrollStateEdgeAdapter(
    private val state: ScrollState
) : ScrollEdgeState {
    override fun topProgress(fadeThresholdPx: Float): Float {
        return computeScrollTopProgress(state.value, fadeThresholdPx)
    }

    override fun bottomProgress(fadeThresholdPx: Float): Float {
        return computeScrollBottomProgress(state.value, state.maxValue, fadeThresholdPx)
    }
}

private class LazyListEdgeAdapter(
    private val state: LazyListState
) : ScrollEdgeState {
    override fun topProgress(fadeThresholdPx: Float): Float {
        return lazyListTopProgress(state, fadeThresholdPx)
    }

    override fun bottomProgress(fadeThresholdPx: Float): Float {
        if (!state.canScrollForward) return 0f
        val layoutInfo = state.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return 0f
        val lastItem = visibleItems[visibleItems.lastIndex]
        return computeLazyBottomProgress(
            canScrollForward = true,
            lastVisibleItemIndex = lastItem.index,
            totalItemsCount = layoutInfo.totalItemsCount,
            lastVisibleItemEndPx = lastItem.offset + lastItem.size,
            viewportContentEndPx = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding,
            fadeThresholdPx = fadeThresholdPx
        )
    }
}

private class LazyGridEdgeAdapter(
    private val state: LazyGridState
) : ScrollEdgeState {
    override fun topProgress(fadeThresholdPx: Float): Float {
        return lazyGridTopProgress(state, fadeThresholdPx)
    }

    override fun bottomProgress(fadeThresholdPx: Float): Float {
        if (!state.canScrollForward) return 0f
        val layoutInfo = state.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return 0f
        val lastItem = visibleItems[visibleItems.lastIndex]
        return computeLazyBottomProgress(
            canScrollForward = true,
            lastVisibleItemIndex = lastItem.index,
            totalItemsCount = layoutInfo.totalItemsCount,
            lastVisibleItemEndPx = lastItem.offset.y + lastItem.size.height,
            viewportContentEndPx = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding,
            fadeThresholdPx = fadeThresholdPx
        )
    }
}

/**
 * Membungkus area konten yang bergulir ([ScrollState]) dan menggambar gradien fade
 * di tepi atas (28dp) dan zona bawah (`bottomInset + 32dp`) setelah konten lewat [drawWithContent].
 */
@Composable
fun ScrollEdgeFade(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    edgeColor: Color = MaterialTheme.colorScheme.background,
    topFadeHeight: Dp = 28.dp,
    bottomFadeHeight: Dp = 32.dp,
    bottomInset: Dp = 0.dp,
    fadeThreshold: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val adapter = remember(scrollState) { ScrollStateEdgeAdapter(scrollState) }
    ScrollEdgeFadeImpl(
        edgeState = adapter,
        modifier = modifier,
        edgeColor = edgeColor,
        topFadeHeight = topFadeHeight,
        bottomFadeHeight = bottomFadeHeight,
        bottomInset = bottomInset,
        fadeThreshold = fadeThreshold,
        content = content
    )
}

/**
 * Membungkus area konten yang bergulir ([LazyListState]) dan menggambar gradien fade
 * di tepi atas (28dp) dan zona bawah (`bottomInset + 32dp`) setelah konten lewat [drawWithContent].
 */
@Composable
fun ScrollEdgeFade(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    edgeColor: Color = MaterialTheme.colorScheme.background,
    topFadeHeight: Dp = 28.dp,
    bottomFadeHeight: Dp = 32.dp,
    bottomInset: Dp = 0.dp,
    fadeThreshold: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val adapter = remember(listState) { LazyListEdgeAdapter(listState) }
    ScrollEdgeFadeImpl(
        edgeState = adapter,
        modifier = modifier,
        edgeColor = edgeColor,
        topFadeHeight = topFadeHeight,
        bottomFadeHeight = bottomFadeHeight,
        bottomInset = bottomInset,
        fadeThreshold = fadeThreshold,
        content = content
    )
}

/**
 * Membungkus area konten yang bergulir ([LazyGridState]) dan menggambar gradien fade
 * di tepi atas (28dp) dan zona bawah (`bottomInset + 32dp`) setelah konten lewat [drawWithContent].
 */
@Composable
fun ScrollEdgeFade(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    edgeColor: Color = MaterialTheme.colorScheme.background,
    topFadeHeight: Dp = 28.dp,
    bottomFadeHeight: Dp = 32.dp,
    bottomInset: Dp = 0.dp,
    fadeThreshold: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val adapter = remember(gridState) { LazyGridEdgeAdapter(gridState) }
    ScrollEdgeFadeImpl(
        edgeState = adapter,
        modifier = modifier,
        edgeColor = edgeColor,
        topFadeHeight = topFadeHeight,
        bottomFadeHeight = bottomFadeHeight,
        bottomInset = bottomInset,
        fadeThreshold = fadeThreshold,
        content = content
    )
}

@Composable
private fun ScrollEdgeFadeImpl(
    edgeState: ScrollEdgeState,
    modifier: Modifier = Modifier,
    edgeColor: Color = MaterialTheme.colorScheme.background,
    topFadeHeight: Dp = 28.dp,
    bottomFadeHeight: Dp = 32.dp,
    bottomInset: Dp = 0.dp,
    fadeThreshold: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val topFadePx = with(density) { topFadeHeight.toPx() }
    val bottomFadeExtraPx = with(density) { bottomFadeHeight.toPx() }
    val bottomInsetPx = with(density) { bottomInset.toPx() }
    val bottomZonePx = computeBottomFadeZoneHeightPx(bottomInsetPx, bottomFadeExtraPx)
    val fadeThresholdPx = with(density) { fadeThreshold.toPx() }

    val topBrush = remember(edgeColor, topFadePx) {
        if (topFadePx > 0f) {
            Brush.verticalGradient(
                colors = listOf(edgeColor, edgeColor.copy(alpha = 0f)),
                startY = 0f,
                endY = topFadePx
            )
        } else {
            null
        }
    }

    val bottomBrush = remember(edgeColor, bottomZonePx) {
        if (bottomZonePx > 0f) {
            val alphas = bottomFadeAlphas()
            Brush.verticalGradient(
                0f to edgeColor.copy(alpha = alphas[0]),
                0.35f to edgeColor.copy(alpha = alphas[1]),
                0.70f to edgeColor.copy(alpha = alphas[2]),
                1f to edgeColor.copy(alpha = alphas[3]),
                startY = 0f,
                endY = bottomZonePx
            )
        } else {
            null
        }
    }

    Box(
        modifier = modifier.drawWithContent {
            drawContent()
            if (topBrush != null) {
                val topAlpha = edgeState.topProgress(fadeThresholdPx)
                if (topAlpha > 0.001f) {
                    drawRect(
                        brush = topBrush,
                        topLeft = Offset.Zero,
                        size = Size(size.width, topFadePx.coerceAtMost(size.height)),
                        alpha = topAlpha
                    )
                }
            }
            if (bottomBrush != null) {
                val bottomAlpha = edgeState.bottomProgress(fadeThresholdPx)
                if (bottomAlpha > 0.001f) {
                    val fadeH = bottomZonePx.coerceAtMost(size.height)
                    val fadeTop = (size.height - fadeH).coerceAtLeast(0f)
                    translate(left = 0f, top = fadeTop) {
                        drawRect(
                            brush = bottomBrush,
                            topLeft = Offset.Zero,
                            size = Size(size.width, fadeH),
                            alpha = bottomAlpha
                        )
                    }
                }
            }
        },
        content = content
    )
}

/**
 * Garis pemisah tipis di bawah header atas yang alpha-nya mengikuti posisi gulir (0..1)
 * tanpa rekomposisi maupun alokasi per frame.
 */
@Composable
fun ScrollHeaderDivider(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val thickness = PiecerTheme.spacing.borderWidth
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .drawBehind {
                val alpha = progressProvider().coerceIn(0f, 1f)
                if (alpha > 0.001f) {
                    drawRect(color = color, alpha = alpha)
                }
            }
    )
}
