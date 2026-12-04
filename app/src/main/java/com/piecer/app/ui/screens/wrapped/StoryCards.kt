package com.piecer.app.ui.screens.wrapped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piecer.app.R
import com.piecer.app.ui.screens.categories.resolveCategoryIcon
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Graphite
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.ui.theme.PlusJakartaSans
import com.piecer.app.ui.theme.Stone
import com.piecer.app.ui.theme.White
import com.piecer.app.util.CountUp
import com.piecer.app.util.DateUtils
import com.piecer.app.util.WrappedCardKind
import com.piecer.app.util.WrappedSummary
import com.piecer.app.util.formatRupiah
import kotlin.math.abs

@Composable
fun storyAccentFor(kind: WrappedCardKind): Color {
    val colors = PiecerTheme.colors
    return when (kind) {
        WrappedCardKind.INTRO -> colors.mint
        WrappedCardKind.TOTAL_EXPENSE -> colors.coral
        WrappedCardKind.TOP_CATEGORIES -> colors.amber
        WrappedCardKind.MONEY_DONUT -> colors.sky
        WrappedCardKind.PEAK_DAY_OF_WEEK -> colors.lilac
        WrappedCardKind.LARGEST_EXPENSE -> colors.amber
        WrappedCardKind.INCOME_SAVINGS -> colors.mint
        WrappedCardKind.RECORDING_HABITS -> colors.sky
    }
}

@Composable
fun StoryCardContent(
    kind: WrappedCardKind,
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    reduceMotion: Boolean,
    lightMode: Boolean,
    modifier: Modifier = Modifier
) {
    val cardProgress = remember(kind) { Animatable(if (reduceMotion) 1f else 0f) }
    val countUpProgress = remember(kind) { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(kind, reduceMotion) {
        if (reduceMotion) {
            cardProgress.snapTo(1f)
            countUpProgress.snapTo(1f)
        } else {
            cardProgress.snapTo(0f)
            countUpProgress.snapTo(0f)
            cardProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(kind, reduceMotion) {
        if (!reduceMotion) {
            countUpProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CountUp.DEFAULT_DURATION_MS, easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            WrappedCardKind.INTRO -> IntroCard(
                summary = summary,
                accentColor = accentColor,
                progress = { cardProgress.value },
                reduceMotion = reduceMotion,
                lightMode = lightMode
            )
            WrappedCardKind.TOTAL_EXPENSE -> TotalExpenseCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                countUpFraction = { countUpProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.TOP_CATEGORIES -> TopCategoriesCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.MONEY_DONUT -> MoneyDonutCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.PEAK_DAY_OF_WEEK -> PeakDayOfWeekCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.LARGEST_EXPENSE -> LargestExpenseCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                countUpFraction = { countUpProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.INCOME_SAVINGS -> IncomeSavingsCard(
                summary = summary,
                accentColor = accentColor,
                hideAmounts = hideAmounts,
                progress = { cardProgress.value },
                lightMode = lightMode
            )
            WrappedCardKind.RECORDING_HABITS -> RecordingHabitsCard(
                summary = summary,
                accentColor = accentColor,
                progress = { cardProgress.value },
                lightMode = lightMode
            )
        }
    }
}

@Composable
private fun StoryEyebrow(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 2.4.sp
        ),
        color = accentColor,
        modifier = modifier
    )
}

@Composable
private fun Modifier.staggeredEntrance(
    stepIndex: Int,
    progress: () -> Float,
    lightMode: Boolean
): Modifier {
    val risePx = with(LocalDensity.current) { 12.dp.toPx() }
    return this.graphicsLayer {
        val p = progress()
        if (lightMode) {
            alpha = p.coerceIn(0f, 1f)
            translationY = 0f
        } else {
            val delayFraction = (stepIndex * 0.14f).coerceAtMost(0.56f)
            val local = ((p - delayFraction) / (1f - delayFraction)).coerceIn(0f, 1f)
            alpha = local
            translationY = (1f - local) * risePx
        }
    }
}

@Composable
private fun IntroCard(
    summary: WrappedSummary,
    accentColor: Color,
    progress: () -> Float,
    reduceMotion: Boolean,
    lightMode: Boolean
) {
    val assembleProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            assembleProgress.snapTo(0f)
            assembleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .drawWithCache {
                    val r = size.minDimension / 2.2f
                    val mainCenter = Offset(size.width / 2f - 0.07f * r, size.height / 2f + 0.07f * r)
                    val sliceR = 0.94f * r
                    val sliceCenterFinal = Offset(mainCenter.x + 0.20f * r, mainCenter.y - 0.20f * r)
                    val sliceFinalTopLeft = Offset(sliceCenterFinal.x - sliceR, sliceCenterFinal.y - sliceR)
                    val sliceSize = Size(2f * sliceR, 2f * sliceR)
                    val startOffset = Offset(0.95f * r, -0.95f * r)

                    onDrawBehind {
                        val t = assembleProgress.value
                        val bodyFrac = (t / 0.65f).coerceIn(0f, 1f)
                        val sliceFrac = ((t - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        val sweep = 270f * bodyFrac
                        if (sweep > 0.5f) {
                            drawArc(
                                color = White,
                                startAngle = 0f,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(mainCenter.x - r, mainCenter.y - r),
                                size = Size(2f * r, 2f * r)
                            )
                        }
                        if (sliceFrac > 0.01f) {
                            val inv = 1f - sliceFrac
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = Offset(
                                    x = sliceFinalTopLeft.x + startOffset.x * inv,
                                    y = sliceFinalTopLeft.y + startOffset.y * inv
                                ),
                                size = sliceSize,
                                alpha = sliceFrac
                            )
                        }
                    }
                }
        )

        Spacer(modifier = Modifier.height(32.dp))

        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_intro_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(id = R.string.wrapped_intro_title, summary.periodLabel),
            style = TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                lineHeight = 42.sp
            ),
            color = White,
            textAlign = TextAlign.Center,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(id = R.string.wrapped_intro_sub),
            style = MaterialTheme.typography.bodyLarge,
            color = Stone,
            textAlign = TextAlign.Center,
            modifier = Modifier.staggeredEntrance(2, progress, lightMode)
        )
    }
}

@Composable
private fun TotalExpenseCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    countUpFraction: () -> Float,
    lightMode: Boolean
) {
    val colors = PiecerTheme.colors
    val masked = stringResource(id = R.string.wrapped_masked_amount)
    val displayNumber = if (hideAmounts) {
        masked
    } else {
        CountUp.formatAnimatedRupiah(
            target = summary.totalExpense,
            fraction = countUpFraction(),
            hideAmounts = false,
            maskedText = masked
        )
    }

    val numberFontSize = when {
        displayNumber.length >= 14 -> 42.sp
        displayNumber.length >= 11 -> 52.sp
        else -> 60.sp
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_expense_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(id = R.string.wrapped_card_expense_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = White,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = displayNumber,
            style = TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = numberFontSize,
                lineHeight = numberFontSize * 1.1f,
                letterSpacing = (-1.2).sp
            ),
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.staggeredEntrance(2, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(14.dp))

        val avgText = if (hideAmounts) {
            stringResource(id = R.string.wrapped_card_expense_avg_hidden, summary.periodDays)
        } else {
            stringResource(id = R.string.wrapped_card_expense_avg_daily, formatRupiah(summary.averageDailyExpense))
        }
        Text(
            text = avgText,
            style = MaterialTheme.typography.bodyLarge,
            color = Stone,
            modifier = Modifier.staggeredEntrance(3, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(20.dp))

        val delta = summary.expenseChangePercent
        val (chipColor, chipText, isDown) = when {
            delta == null -> Triple(Graphite, stringResource(id = R.string.wrapped_delta_none), null)
            delta < 0 -> Triple(colors.mint, stringResource(id = R.string.wrapped_delta_down, abs(delta)), true)
            delta > 0 -> Triple(colors.coral, stringResource(id = R.string.wrapped_delta_up, delta), false)
            else -> Triple(Graphite, stringResource(id = R.string.wrapped_delta_same), null)
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = chipColor.copy(alpha = if (isDown == null) 0.9f else 0.18f),
            modifier = Modifier.staggeredEntrance(4, progress, lightMode)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isDown != null) {
                    Icon(
                        imageVector = if (isDown) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = chipColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = chipText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDown == null) White else chipColor
                )
            }
        }
    }
}

@Composable
private fun TopCategoriesCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    lightMode: Boolean
) {
    val colors = PiecerTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_top_cat_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Text(
            text = stringResource(id = R.string.wrapped_card_top_cat_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold
            ),
            color = White,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(4.dp))

        summary.topCategories.forEachIndexed { idx, item ->
            val catColor = when (item.colorKey) {
                "mint" -> colors.mint
                "coral" -> colors.coral
                "amber" -> colors.amber
                "sky" -> colors.sky
                "lilac" -> colors.lilac
                else -> accentColor
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(idx + 2, progress, lightMode),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = item.rank.toString(),
                    style = TextStyle(
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    ),
                    color = if (idx == 0) accentColor else Stone,
                    modifier = Modifier.width(24.dp)
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveCategoryIcon(item.iconKey),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.titleSmall,
                            color = White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hideAmounts) "${item.percent}%" else "${formatRupiah(item.amount)} (${item.percent}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = White
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(White.copy(alpha = 0.12f))
                            .drawWithCache {
                                onDrawBehind {
                                    val barW = size.width * item.ratio * progress().coerceIn(0f, 1f)
                                    drawRoundRect(
                                        color = catColor,
                                        size = Size(barW, size.height),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                    )
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoneyDonutCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    lightMode: Boolean
) {
    val colors = PiecerTheme.colors
    val palette = listOf(colors.sky, colors.mint, colors.amber, colors.coral, colors.lilac, Stone)
    val slices = summary.donutData.slices
    val masked = stringResource(id = R.string.wrapped_masked_amount)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_donut_eyebrow),
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(id = R.string.wrapped_card_donut_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold
            ),
            color = White,
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .size(200.dp)
                .staggeredEntrance(2, progress, lightMode),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 28.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val p = progress().coerceIn(0f, 1f)
                slices.forEachIndexed { index, slice ->
                    drawArc(
                        color = palette[index % palette.size],
                        startAngle = slice.startAngle,
                        sweepAngle = slice.sweepAngle * p,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(id = R.string.wrapped_card_donut_total_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Stone
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (hideAmounts) masked else formatRupiah(summary.donutData.totalExpense),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = White
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(3, progress, lightMode),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            slices.take(3).forEachIndexed { idx, slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(palette[idx % palette.size])
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = slice.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${slice.percentageInt}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette[idx % palette.size]
                    )
                }
            }
        }
    }
}

@Composable
private fun PeakDayOfWeekCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    lightMode: Boolean
) {
    val days = summary.dayOfWeekAverages
    val peak = days.firstOrNull { it.isPeak }
    val maxAvg = days.maxOfOrNull { it.averageExpense }?.coerceAtLeast(1L) ?: 1L
    val totalAvg = days.sumOf { it.averageExpense }.coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxWidth()) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_peak_day_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(12.dp))

        val headline = if (peak != null) {
            if (hideAmounts) {
                val pct = ((peak.averageExpense * 100L) / totalAvg).toInt()
                stringResource(id = R.string.wrapped_card_peak_day_headline_hidden, peak.fullName, pct)
            } else {
                stringResource(id = R.string.wrapped_card_peak_day_headline, peak.fullName, formatRupiah(peak.averageExpense))
            }
        } else {
            stringResource(id = R.string.wrapped_card_peak_day_sub)
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold
            ),
            color = White,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(36.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .staggeredEntrance(2, progress, lightMode),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val ratio = (day.averageExpense.toFloat() / maxAvg.toFloat()).coerceIn(0.06f, 1f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .fillMaxHeight(ratio * progress().coerceIn(0.15f, 1f))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (day.isPeak) accentColor else White.copy(alpha = 0.22f))
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = day.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (day.isPeak) FontWeight.Bold else FontWeight.Medium,
                        color = if (day.isPeak) accentColor else Stone
                    )
                }
            }
        }
    }
}

@Composable
private fun LargestExpenseCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    countUpFraction: () -> Float,
    lightMode: Boolean
) {
    val largest = summary.largestExpense ?: return
    val masked = stringResource(id = R.string.wrapped_masked_amount)
    val displayAmount = if (hideAmounts) {
        masked
    } else {
        CountUp.formatAnimatedRupiah(
            target = largest.amount,
            fraction = countUpFraction(),
            hideAmounts = false,
            maskedText = masked
        )
    }
    val fontSize = if (displayAmount.length >= 12) 44.sp else 56.sp

    Column(modifier = Modifier.fillMaxWidth()) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_largest_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(id = R.string.wrapped_card_largest_headline),
            style = MaterialTheme.typography.headlineSmall,
            color = White,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = displayAmount,
            style = TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                letterSpacing = (-1.0).sp
            ),
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.staggeredEntrance(2, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Charcoal.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(3, progress, lightMode)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveCategoryIcon(largest.iconKey),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = largest.categoryName,
                        style = MaterialTheme.typography.titleMedium,
                        color = White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = largest.note.ifBlank { stringResource(id = R.string.wrapped_card_largest_no_note) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Stone,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DateUtils.formatDate(largest.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeSavingsCard(
    summary: WrappedSummary,
    accentColor: Color,
    hideAmounts: Boolean,
    progress: () -> Float,
    lightMode: Boolean
) {
    val colors = PiecerTheme.colors
    val masked = stringResource(id = R.string.wrapped_masked_amount)
    val ratioClamped = summary.savingsRatioPercent.coerceIn(0, 100)
    val maxFlow = maxOf(summary.totalIncome, summary.totalExpense, 1L)
    val incomeFrac = (summary.totalIncome.toFloat() / maxFlow.toFloat()).coerceIn(0.05f, 1f)
    val expenseFrac = (summary.totalExpense.toFloat() / maxFlow.toFloat()).coerceIn(0.05f, 1f)

    val headline = when {
        summary.savingsRatioPercent > 0 -> stringResource(
            id = R.string.wrapped_card_savings_headline_positive,
            summary.savingsRatioPercent
        )
        summary.savingsRatioPercent == 0 -> stringResource(id = R.string.wrapped_card_savings_headline_zero)
        else -> stringResource(id = R.string.wrapped_card_savings_headline_negative)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_savings_eyebrow),
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = headline,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold
            ),
            color = White,
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Cincin rasio menabung
        Box(
            modifier = Modifier
                .size(168.dp)
                .staggeredEntrance(2, progress, lightMode),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 18.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = White.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
                val sweep = (ratioClamped / 100f) * 360f * progress().coerceIn(0f, 1f)
                if (sweep > 0f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = "${summary.savingsRatioPercent}%",
                style = TextStyle(
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp
                ),
                color = accentColor
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Perbandingan Masuk vs Keluar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(3, progress, lightMode),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowComparisonRow(
                label = stringResource(id = R.string.wrapped_label_income),
                amountText = if (hideAmounts) masked else formatRupiah(summary.totalIncome),
                fraction = incomeFrac * progress().coerceIn(0f, 1f),
                barColor = colors.mint
            )
            FlowComparisonRow(
                label = stringResource(id = R.string.wrapped_label_expense),
                amountText = if (hideAmounts) masked else formatRupiah(summary.totalExpense),
                fraction = expenseFrac * progress().coerceIn(0f, 1f),
                barColor = colors.coral
            )
        }
    }
}

@Composable
private fun FlowComparisonRow(
    label: String,
    amountText: String,
    fraction: Float,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Stone)
            Text(text = amountText, style = MaterialTheme.typography.titleSmall, color = White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(White.copy(alpha = 0.12f))
                .drawWithCache {
                    onDrawBehind {
                        drawRoundRect(
                            color = barColor,
                            size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
        )
    }
}

@Composable
private fun RecordingHabitsCard(
    summary: WrappedSummary,
    accentColor: Color,
    progress: () -> Float,
    lightMode: Boolean
) {
    val heatmap = summary.heatmapDays
    Column(modifier = Modifier.fillMaxWidth()) {
        StoryEyebrow(
            text = stringResource(id = R.string.wrapped_card_habit_eyebrow),
            accentColor = accentColor,
            modifier = Modifier.staggeredEntrance(0, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(id = R.string.wrapped_card_habit_headline),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold
            ),
            color = White,
            modifier = Modifier.staggeredEntrance(1, progress, lightMode)
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(2, progress, lightMode),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HabitStatTile(
                value = stringResource(id = R.string.wrapped_habit_days_value, summary.recordingDaysCount),
                label = stringResource(id = R.string.wrapped_habit_days_label),
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
            HabitStatTile(
                value = stringResource(id = R.string.wrapped_streak_days, summary.recordingStreakDays),
                label = stringResource(id = R.string.wrapped_habit_streak_label),
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
            HabitStatTile(
                value = summary.transactionCount.toString(),
                label = stringResource(id = R.string.wrapped_habit_tx_label),
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
        }

        if (heatmap.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(id = R.string.wrapped_habit_heatmap_title),
                style = MaterialTheme.typography.labelMedium,
                color = Stone,
                modifier = Modifier.staggeredEntrance(3, progress, lightMode)
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Peta panas kalender kecil: satu titik per hari, intensitas = jumlah transaksi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .staggeredEntrance(4, progress, lightMode)
                    .drawWithCache {
                        val cols = if (heatmap.size > 60) 26 else 11
                        val rows = ((heatmap.size + cols - 1) / cols).coerceAtLeast(1)
                        val cellW = size.width / cols
                        val cellH = size.height / rows
                        val dotRadius = (minOf(cellW, cellH) * 0.34f).coerceIn(2.dp.toPx(), 7.dp.toPx())

                        onDrawBehind {
                            val p = progress().coerceIn(0f, 1f)
                            heatmap.forEachIndexed { index, day ->
                                val col = index % cols
                                val row = index / cols
                                val cx = col * cellW + cellW / 2f
                                val cy = row * cellH + cellH / 2f
                                val color = if (day.txCount > 0) {
                                    accentColor.copy(alpha = (0.28f + 0.72f * day.intensity) * p)
                                } else {
                                    White.copy(alpha = 0.10f * p)
                                }
                                drawCircle(
                                    color = color,
                                    radius = dotRadius,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun HabitStatTile(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Charcoal.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                ),
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Stone,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
