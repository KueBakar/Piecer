package com.piecer.app.ui.screens.statistics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.piecer.app.R
import com.piecer.app.ui.components.AmountText
import com.piecer.app.ui.components.AmountTone
import com.piecer.app.ui.components.EmptyState
import com.piecer.app.ui.components.PiecerCard
import com.piecer.app.ui.components.PiecerCardVariant
import com.piecer.app.ui.components.PiecerChip
import com.piecer.app.ui.components.formatRupiah
import com.piecer.app.ui.navigation.LocalBottomNavContentPadding
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.util.DateBuckets
import com.piecer.app.util.DonutChartData
import com.piecer.app.util.DonutSlice
import com.piecer.app.util.ExpenseBucket
import com.piecer.app.util.StatsPeriodType
import com.piecer.app.util.TrendPoint
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onCategoryClick: (categoryId: Long, categoryName: String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = PiecerTheme.spacing
    val colors = PiecerTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val bottomNavPadding = LocalBottomNavContentPadding.current

    val palette = listOf(
        colors.coral,
        colors.amber,
        colors.mint,
        colors.onCardLight,
        colors.mutedText,
        colors.mutedText.copy(alpha = 0.45f)
    )

    com.piecer.app.ui.components.ScrollEdgeFade(
        listState = listState,
        modifier = modifier.fillMaxSize(),
        bottomInset = bottomNavPadding
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = spacing.md,
                bottom = spacing.xxl + bottomNavPadding
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
        item {
            Text(
                text = stringResource(id = R.string.nav_statistics),
                style = MaterialTheme.typography.headlineMedium,
                color = colorScheme.onBackground
            )
        }

        item {
            val periodOptions = listOf(
                StatsPeriodType.WEEK to R.string.stats_period_week,
                StatsPeriodType.MONTH to R.string.stats_period_month,
                StatsPeriodType.YEAR to R.string.stats_period_year
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                items(periodOptions, key = { it.first.name }) { (type, labelRes) ->
                    PiecerChip(
                        label = stringResource(id = labelRes),
                        selected = uiState.periodType == type,
                        onClick = { viewModel.onPeriodTypeSelect(type) }
                    )
                }
            }
        }

        item {
            PiecerCard(
                modifier = Modifier.fillMaxWidth(),
                variant = PiecerCardVariant.Light
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = viewModel::onPreviousPeriod) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(id = R.string.stats_prev_period)
                        )
                    }
                    Text(
                        text = uiState.periodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onCardLight
                    )
                    IconButton(
                        onClick = viewModel::onNextPeriod,
                        enabled = uiState.canGoNext
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.stats_next_period),
                            tint = if (uiState.canGoNext) {
                                colors.onCardLight
                            } else {
                                colors.mutedText.copy(alpha = 0.4f)
                            }
                        )
                    }
                }
            }
        }

        if (!uiState.hasData) {
            item {
                PiecerCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = PiecerCardVariant.Light
                ) {
                    EmptyState(
                        icon = Icons.Rounded.BarChart,
                        title = stringResource(id = R.string.stats_empty_title),
                        description = stringResource(id = R.string.stats_empty_desc)
                    )
                }
            }
        } else {
            item {
                PiecerCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = PiecerCardVariant.Dark
                ) {
                    Text(
                        text = stringResource(id = R.string.stats_net_balance),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    AmountText(
                        amount = uiState.summary.netBalance,
                        tone = when {
                            uiState.summary.netBalance > 0L -> AmountTone.Income
                            uiState.summary.netBalance < 0L -> AmountTone.Expense
                            else -> AmountTone.Neutral
                        },
                        style = MaterialTheme.typography.displayLarge
                    )
                    Spacer(modifier = Modifier.height(spacing.lg))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.tx_type_income),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.mutedText
                            )
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            AmountText(
                                amount = uiState.summary.totalIncome,
                                tone = AmountTone.Income,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.tx_type_expense),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.mutedText
                            )
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            AmountText(
                                amount = uiState.summary.totalExpense,
                                tone = AmountTone.Expense,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.md))
                    val changePercent = uiState.summary.expenseChangePercent
                    val comparisonText = when {
                        changePercent == null -> stringResource(id = R.string.stats_compare_none)
                        changePercent > 0 -> stringResource(id = R.string.stats_compare_up, changePercent)
                        changePercent < 0 -> stringResource(id = R.string.stats_compare_down, abs(changePercent))
                        else -> stringResource(id = R.string.stats_compare_same)
                    }
                    val comparisonColor = when {
                        changePercent == null || changePercent == 0 -> colors.mutedText
                        changePercent > 0 -> colors.coral
                        else -> colors.mint
                    }
                    Text(
                        text = comparisonText,
                        style = MaterialTheme.typography.labelMedium,
                        color = comparisonColor
                    )
                }
            }

            item {
                var selectedSliceIndex by remember(uiState.donutData.slices) {
                    mutableStateOf<Int?>(null)
                }
                PiecerCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = PiecerCardVariant.Light
                ) {
                    Text(
                        text = stringResource(id = R.string.stats_donut_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onCardLight
                    )
                    Spacer(modifier = Modifier.height(spacing.lg))
                    val slices = uiState.donutData.slices
                    if (slices.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            PiecesDonutChart(
                                donutData = uiState.donutData,
                                palette = palette,
                                emptyRingColor = colorScheme.surfaceVariant,
                                selectedIndex = null,
                                onSliceClick = {},
                                modifier = Modifier.size(164.dp)
                            )
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val donutSize = (maxWidth * 0.44f).coerceIn(128.dp, 168.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                PiecesDonutChart(
                                    donutData = uiState.donutData,
                                    palette = palette,
                                    emptyRingColor = colorScheme.surfaceVariant,
                                    selectedIndex = selectedSliceIndex,
                                    onSliceClick = { clicked ->
                                        selectedSliceIndex = if (selectedSliceIndex == clicked) null else clicked
                                    },
                                    modifier = Modifier.size(donutSize)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                ) {
                                    slices.forEachIndexed { index, slice ->
                                        val dotColor = palette[index % palette.size]
                                        val isSelected = selectedSliceIndex == index
                                        val pctText = if (slice.isLessThanOnePercent) {
                                            stringResource(id = R.string.stats_percent_less_than_one)
                                        } else {
                                            stringResource(id = R.string.budgets_percent_label, slice.percentageInt)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(MaterialTheme.shapes.small)
                                                .background(
                                                    if (isSelected) colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    selectedSliceIndex = if (isSelected) null else index
                                                }
                                                .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(spacing.sm)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Spacer(modifier = Modifier.width(spacing.sm))
                                            Text(
                                                text = slice.categoryName,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = colors.onCardLight,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(spacing.xs))
                                            Text(
                                                text = formatRupiah(slice.totalAmount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onCardLight,
                                                textAlign = TextAlign.End,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(spacing.xs))
                                            Text(
                                                text = pctText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.mutedText,
                                                textAlign = TextAlign.End,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.trendPoints.any { it.totalExpense > 0L }) {
                item {
                    PiecerCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = PiecerCardVariant.Light
                    ) {
                        Text(
                            text = stringResource(id = R.string.stats_trend_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onCardLight
                        )
                        Spacer(modifier = Modifier.height(spacing.lg))
                        TrendBarChart(
                            points = uiState.trendPoints,
                            periodType = uiState.periodType,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (uiState.topCategories.isNotEmpty()) {
                item {
                    PiecerCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = PiecerCardVariant.Light
                    ) {
                        Text(
                            text = stringResource(id = R.string.stats_top_categories_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onCardLight
                        )
                        Spacer(modifier = Modifier.height(spacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                            uiState.topCategories.forEachIndexed { index, slice ->
                                val dotColor = palette[index % palette.size]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable(enabled = slice.categoryId > 0L) {
                                            onCategoryClick(slice.categoryId, slice.categoryName)
                                        }
                                        .padding(vertical = spacing.xs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(spacing.md)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(spacing.md))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = slice.categoryName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onCardLight
                                        )
                                        Text(
                                            text = stringResource(
                                                id = R.string.budgets_percent_label,
                                                slice.percentageInt
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.mutedText
                                        )
                                    }
                                    Text(
                                        text = formatRupiah(slice.totalAmount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onCardLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PiecesDonutChart(
    donutData: DonutChartData,
    palette: List<Color>,
    emptyRingColor: Color,
    selectedIndex: Int?,
    onSliceClick: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PiecerTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val slices = donutData.slices

    val sweepProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(slices, reduceMotion) {
        if (reduceMotion || slices.isEmpty()) {
            sweepProgress.snapTo(1f)
        } else {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier.pointerInput(slices) {
            detectTapGestures { offset ->
                if (slices.isEmpty()) return@detectTapGestures
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val minDim = minOf(size.width, size.height).toFloat()
                val strokeWidth = minDim * 0.18f
                val outerRadius = minDim / 2f
                val innerRadius = outerRadius - strokeWidth
                val dist = hypot(dx, dy)

                if (dist < innerRadius * 0.8f || dist > outerRadius * 1.15f) {
                    onSliceClick(null)
                    return@detectTapGestures
                }

                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                if (angle < -90f) angle += 360f
                val hitIndex = slices.indexOfFirst { slice ->
                    angle >= slice.startAngle && angle <= slice.startAngle + slice.sweepAngle
                }
                onSliceClick(if (hitIndex >= 0) hitIndex else null)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.18f
            val selectedStrokeWidth = strokeWidth * 1.14f
            val diameter = size.minDimension - selectedStrokeWidth
            val topLeft = Offset(selectedStrokeWidth / 2f, selectedStrokeWidth / 2f)
            val arcSize = Size(diameter, diameter)

            if (slices.isEmpty()) {
                drawArc(
                    color = emptyRingColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
            } else {
                val progress = sweepProgress.value
                val normalStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                val activeStroke = Stroke(width = selectedStrokeWidth, cap = StrokeCap.Butt)

                slices.forEachIndexed { index, slice ->
                    val isSelected = selectedIndex == index
                    val baseColor = palette[index % palette.size]
                    val sliceColor = if (selectedIndex != null && !isSelected) {
                        baseColor.copy(alpha = 0.35f)
                    } else {
                        baseColor
                    }
                    drawArc(
                        color = sliceColor,
                        startAngle = slice.startAngle,
                        sweepAngle = slice.sweepAngle * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = if (isSelected) activeStroke else normalStroke
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (slices.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.stats_donut_empty),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            } else {
                val selected = selectedIndex?.let { slices.getOrNull(it) }
                if (selected != null) {
                    val pctText = if (selected.isLessThanOnePercent) {
                        stringResource(id = R.string.stats_percent_less_than_one)
                    } else {
                        stringResource(id = R.string.budgets_percent_label, selected.percentageInt)
                    }
                    Text(
                        text = selected.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = formatRupiah(selected.totalAmount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onCardLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.stats_donut_total_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1
                    )
                    Text(
                        text = formatRupiah(donutData.totalExpense),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onCardLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendBarChart(
    points: List<TrendPoint>,
    periodType: StatsPeriodType,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val colors = PiecerTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val maxExpense = points.maxOfOrNull { it.totalExpense }?.coerceAtLeast(1L) ?: 1L
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier) {
        val selectedPoint = selectedIndex?.let { points.getOrNull(it) }
        if (selectedPoint != null) {
            Text(
                text = stringResource(
                    id = R.string.stats_bar_selected_format,
                    selectedPoint.tooltipLabel,
                    formatRupiah(selectedPoint.totalExpense)
                ),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onCardLight,
                modifier = Modifier.padding(bottom = spacing.sm)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val slotWidth = size.width.toFloat() / points.size
                        val idx = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                        if (!points[idx].isFuture) {
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                }
        ) {
            val count = points.size.coerceAtLeast(1)
            val labelAreaHeight = 22.dp.toPx()
            val chartHeight = (size.height - labelAreaHeight).coerceAtLeast(1f)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceIn(4.dp.toPx(), 24.dp.toPx())
            val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            val minBarHeight = 4.dp.toPx()

            points.forEachIndexed { index, point ->
                if (!point.isFuture) {
                    val x = index * slotWidth + (slotWidth - barWidth) / 2f
                    val ratio = point.totalExpense.toFloat() / maxExpense.toFloat()
                    val barHeight = if (point.totalExpense == 0L) {
                        minBarHeight
                    } else {
                        (chartHeight * ratio).coerceAtLeast(minBarHeight)
                    }
                    val y = chartHeight - barHeight
                    val isSelected = selectedIndex == index
                    val barColor = when {
                        point.totalExpense == 0L -> colorScheme.surfaceVariant
                        isSelected || point.isToday -> colors.coral
                        else -> colors.coral.copy(alpha = 0.72f)
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )
                }
            }

            val visibleLabelIndices = when (periodType) {
                StatsPeriodType.MONTH -> {
                    val buckets = points.map {
                        ExpenseBucket(
                            startMillis = 0L,
                            axisLabel = it.label,
                            tooltipLabel = it.tooltipLabel,
                            totalExpense = it.totalExpense,
                            isToday = it.isToday,
                            isFuture = it.isFuture,
                            dayOfMonth = it.dayOfMonth
                        )
                    }
                    DateBuckets.selectMonthAxisLabelIndices(
                        buckets = buckets,
                        slotWidthPx = slotWidth,
                        minSpacingPx = 32.dp.toPx()
                    )
                }
                StatsPeriodType.WEEK -> {
                    DateBuckets.selectAxisLabelIndices(
                        totalCount = count,
                        candidateIndices = points.indices.toList(),
                        slotWidthPx = slotWidth,
                        minSpacingPx = 32.dp.toPx()
                    )
                }
                StatsPeriodType.YEAR -> {
                    DateBuckets.selectAxisLabelIndices(
                        totalCount = count,
                        candidateIndices = points.indices.toList(),
                        slotWidthPx = slotWidth,
                        minSpacingPx = 24.dp.toPx()
                    )
                }
            }

            val labelTopY = chartHeight + 6.dp.toPx()
            visibleLabelIndices.forEach { index ->
                val point = points[index]
                val isHighlighted = point.isToday || selectedIndex == index
                val measured = textMeasurer.measure(
                    text = point.label,
                    style = labelStyle.copy(
                        color = if (isHighlighted) colors.onCardLight else colors.mutedText,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                    ),
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    maxLines = 1
                )
                val centerX = index * slotWidth + slotWidth / 2f
                val textX = (centerX - measured.size.width / 2f)
                    .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(textX, labelTopY)
                )
            }
        }
    }
}
