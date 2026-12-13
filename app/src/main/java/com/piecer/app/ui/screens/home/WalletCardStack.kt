package com.piecer.app.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piecer.app.R
import com.piecer.app.data.local.entity.WalletType
import com.piecer.app.ui.components.AmountText
import com.piecer.app.ui.components.AmountTone
import com.piecer.app.ui.components.SplashSessionConfig
import com.piecer.app.ui.components.formatRupiah
import com.piecer.app.ui.theme.Amber
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Coral
import com.piecer.app.ui.theme.Graphite
import com.piecer.app.ui.theme.Ink
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.Mint
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.ui.theme.Stone
import com.piecer.app.util.WalletCardData
import com.piecer.app.util.WalletStackCalculator
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val STACK_FRAME_SAMPLE_COUNT = 20
private const val STACK_FRAME_BUDGET_MS = 22f
private const val STACK_SHIFT_DP = 10f
private const val STACK_SCALE_STEP = 0.06f
private const val STACK_ALPHA_DEPTH_1 = 0.72f
private const val STACK_ALPHA_DEPTH_2 = 0.45f
private const val STACK_ROTATION_DEG = 4f

@Composable
fun WalletCardStack(
    cards: List<WalletCardData>,
    selectedIndex: Int,
    isBalanceHidden: Boolean,
    onSelectWallet: (Long?) -> Unit,
    onLongPressWallet: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) return

    val spacing = PiecerTheme.spacing
    val colors = PiecerTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var isLightMode by remember { mutableStateOf(SplashSessionConfig.lightMode == true) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            isLightMode = false
            return@LaunchedEffect
        }
        if (SplashSessionConfig.lightMode != null) {
            isLightMode = SplashSessionConfig.lightMode == true
            return@LaunchedEffect
        }
        var prevNanos = 0L
        var totalDeltaNanos = 0L
        for (i in 0..STACK_FRAME_SAMPLE_COUNT) {
            withFrameNanos { frameNanos ->
                if (i > 0) {
                    totalDeltaNanos += (frameNanos - prevNanos)
                }
                prevNanos = frameNanos
            }
        }
        val avgFrameMs = totalDeltaNanos / (STACK_FRAME_SAMPLE_COUNT * 1_000_000f)
        if (avgFrameMs > STACK_FRAME_BUDGET_MS) {
            isLightMode = true
        }
    }

    val safeSelectedIndex = selectedIndex.coerceIn(0, cards.lastIndex)
    var localIndex by remember { mutableIntStateOf(safeSelectedIndex) }
    LaunchedEffect(safeSelectedIndex) {
        localIndex = safeSelectedIndex
    }

    val hasStack = cards.size > 1
    val shiftPx = remember(density) { with(density) { STACK_SHIFT_DP.dp.toPx() } }
    val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var cardWidthPx by remember { mutableFloatStateOf(1f) }
    var cardHeightPx by remember { mutableFloatStateOf(1f) }

    val outProgress = remember { Animatable(0f) }
    val advanceProgress = remember { Animatable(0f) }
    var transitionDirection by remember { mutableIntStateOf(1) }
    var isAnimating by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    fun triggerSwitch(direction: Int) {
        if (!hasStack || isAnimating) return
        val targetIndex = if (direction >= 0) {
            WalletStackCalculator.nextCardIndex(localIndex, cards.size)
        } else {
            WalletStackCalculator.previousCardIndex(localIndex, cards.size)
        }
        if (reduceMotion) {
            localIndex = targetIndex
            onSelectWallet(cards[targetIndex].walletId)
            return
        }
        scope.launch {
            isAnimating = true
            transitionDirection = if (direction >= 0) 1 else -1
            dragX = 0f
            dragY = 0f
            outProgress.snapTo(0f)
            advanceProgress.snapTo(0f)

            coroutineScope {
                launch {
                    outProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (isLightMode) 200 else 450,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                launch {
                    advanceProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = if (isLightMode) {
                            tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        } else {
                            spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        }
                    )
                }
            }

            localIndex = targetIndex
            outProgress.snapTo(0f)
            advanceProgress.snapTo(0f)
            isAnimating = false
            onSelectWallet(cards[targetIndex].walletId)
        }
    }

    val currentCard = cards[localIndex]
    val currentCardName = if (currentCard.walletId == null) {
        stringResource(id = R.string.home_all_wallets)
    } else {
        currentCard.name
    }
    val amountCd = if (isBalanceHidden) {
        stringResource(id = R.string.home_wallet_amount_hidden_cd)
    } else {
        formatRupiah(currentCard.balance)
    }
    val cardContentDescription = if (hasStack) {
        stringResource(
            id = R.string.home_wallet_card_cd,
            currentCardName,
            amountCd,
            localIndex + 1,
            cards.size
        )
    } else {
        stringResource(
            id = R.string.home_wallet_card_single_cd,
            currentCardName,
            amountCd,
            1,
            1
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val topStackPadding = if (hasStack) 20.dp else 0.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topStackPadding)
                .onSizeChanged { size ->
                    if (size.width > 0) cardWidthPx = size.width.toFloat()
                    if (size.height > 0) cardHeightPx = size.height.toFloat()
                }
                .semantics { contentDescription = cardContentDescription }
                .pointerInput(hasStack, localIndex, cards.size) {
                    detectTapGestures(
                        onTap = {
                            if (hasStack) {
                                triggerSwitch(1)
                            }
                        },
                        onLongPress = {
                            onLongPressWallet(cards[localIndex].walletId)
                        }
                    )
                }
                .then(
                    if (hasStack && !reduceMotion) {
                        Modifier.pointerInput(localIndex, cards.size, isLightMode) {
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        dragY < -swipeThresholdPx || dragX < -swipeThresholdPx -> triggerSwitch(1)
                                        dragY > swipeThresholdPx || dragX > swipeThresholdPx -> triggerSwitch(-1)
                                        else -> {
                                            dragX = 0f
                                            dragY = 0f
                                        }
                                    }
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    if (!isAnimating) {
                                        change.consume()
                                        dragX += dragAmount.x
                                        dragY += dragAmount.y
                                    }
                                }
                            )
                        }
                    } else if (hasStack && reduceMotion) {
                        Modifier.pointerInput(localIndex, cards.size) {
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        dragY < -swipeThresholdPx || dragX < -swipeThresholdPx -> triggerSwitch(1)
                                        dragY > swipeThresholdPx || dragX > swipeThresholdPx -> triggerSwitch(-1)
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX += dragAmount.x
                                    dragY += dragAmount.y
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (reduceMotion && hasStack) {
                // Static behind cards (max 2) + 120ms crossfade for front card
                val visibleIndices = WalletStackCalculator.visibleStackIndices(localIndex, cards.size, maxVisible = 3)
                for (depth in visibleIndices.lastIndex downTo 1) {
                    val card = cards[visibleIndices[depth]]
                    val scale = 1f - depth * STACK_SCALE_STEP
                    val offsetY = -depth * shiftPx
                    val alpha = if (depth == 1) STACK_ALPHA_DEPTH_1 else STACK_ALPHA_DEPTH_2
                    WalletStackCardSurface(
                        card = card,
                        isBalanceHidden = isBalanceHidden,
                        isFront = false,
                        amountAnimDurationMs = 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                translationY = offsetY
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            }
                    )
                }
                Crossfade(
                    targetState = localIndex,
                    animationSpec = tween(durationMillis = 120),
                    label = "wallet_card_crossfade"
                ) { idx ->
                    val card = cards[idx.coerceIn(0, cards.lastIndex)]
                    WalletStackCardSurface(
                        card = card,
                        isBalanceHidden = isBalanceHidden,
                        isFront = true,
                        amountAnimDurationMs = 0,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val visibleIndices = WalletStackCalculator.visibleStackIndices(localIndex, cards.size, maxVisible = 3)
                for (depth in visibleIndices.lastIndex downTo 0) {
                    val card = cards[visibleIndices[depth]]
                    val isFront = depth == 0
                    val baseScale = 1f - depth * STACK_SCALE_STEP
                    val baseOffsetY = -depth * shiftPx
                    val baseAlpha = when (depth) {
                        0 -> 1f
                        1 -> STACK_ALPHA_DEPTH_1
                        else -> STACK_ALPHA_DEPTH_2
                    }

                    WalletStackCardSurface(
                        card = card,
                        isBalanceHidden = isBalanceHidden,
                        isFront = isFront,
                        amountAnimDurationMs = if (isLightMode) 200 else 400,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                val outP = outProgress.value
                                val advP = advanceProgress.value
                                if (isFront) {
                                    if (isAnimating) {
                                        val dir = transitionDirection.toFloat()
                                        translationX = -cardWidthPx * 0.32f * outP * dir
                                        translationY = -cardHeightPx * 0.16f * outP
                                        rotationZ = if (isLightMode) 0f else -STACK_ROTATION_DEG * outP * dir
                                        alpha = (1f - outP * 1.1f).coerceIn(0f, 1f)
                                    } else {
                                        translationX = dragX * 0.45f
                                        translationY = dragY * 0.35f
                                        val dragRatio = (dragX / cardWidthPx).coerceIn(-1f, 1f)
                                        rotationZ = if (isLightMode) 0f else dragRatio * STACK_ROTATION_DEG
                                        val dragFade = (abs(dragX) + abs(dragY)) / (cardWidthPx * 1.4f)
                                        alpha = (1f - dragFade * 0.3f).coerceIn(0.65f, 1f)
                                    }
                                } else {
                                    val targetScale = 1f - (depth - 1) * STACK_SCALE_STEP
                                    val targetOffsetY = -(depth - 1) * shiftPx
                                    val targetAlpha = if (depth == 1) 1f else STACK_ALPHA_DEPTH_1
                                    val progress = if (isAnimating && transitionDirection > 0) advP else 0f
                                    scaleX = baseScale + (targetScale - baseScale) * progress
                                    scaleY = baseScale + (targetScale - baseScale) * progress
                                    translationY = baseOffsetY + (targetOffsetY - baseOffsetY) * progress
                                    alpha = baseAlpha + (targetAlpha - baseAlpha) * progress
                                }
                            }
                    )
                }
            }
        }

        if (hasStack) {
            Spacer(modifier = Modifier.height(spacing.sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in cards.indices) {
                    val isSelected = i == localIndex
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (isSelected) 16.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    colorScheme.onBackground
                                } else {
                                    colors.mutedText.copy(alpha = 0.38f)
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletStackCardSurface(
    card: WalletCardData,
    isBalanceHidden: Boolean,
    isFront: Boolean,
    amountAnimDurationMs: Int,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val colors = PiecerTheme.colors

    val gradientBrush = remember(card.colorKey, colors.cardDark) {
        val accentTint = resolveWalletGradientStart(card.colorKey, colors.cardDark)
        Brush.linearGradient(
            colors = listOf(accentTint, Charcoal)
        )
    }

    val walletTitle = if (card.walletId == null) {
        stringResource(id = R.string.home_all_wallets)
    } else {
        card.name
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        contentColor = colors.onCardDark,
        border = BorderStroke(spacing.borderWidth, colors.cardDarkBorder)
    ) {
        Column(
            modifier = Modifier
                .background(gradientBrush)
                .padding(spacing.cardPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.onCardDark.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = resolveWalletTypeIcon(card.type),
                            contentDescription = null,
                            tint = colors.onCardDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = walletTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onCardDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (card.type != null) {
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = stringResource(id = walletTypeLabelRes(card.type)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            AmountText(
                amount = card.balance,
                isHidden = isBalanceHidden,
                style = MaterialTheme.typography.displayLarge,
                animate = isFront,
                animationDurationMillis = amountAnimDurationMs
            )

            Spacer(modifier = Modifier.height(spacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.home_wallet_cycle_income),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    AmountText(
                        amount = card.cycleIncome,
                        isHidden = isBalanceHidden,
                        tone = AmountTone.Income,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.home_wallet_cycle_expense),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    AmountText(
                        amount = card.cycleExpense,
                        isHidden = isBalanceHidden,
                        tone = AmountTone.Expense,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

private fun resolveWalletGradientStart(colorKey: String?, cardDark: Color): Color {
    return when (colorKey) {
        "ink" -> lerp(Charcoal, Ink, 0.45f)
        "graphite" -> lerp(Charcoal, Graphite, 0.70f)
        "stone" -> lerp(Charcoal, Stone, 0.22f)
        "mint" -> lerp(Charcoal, Mint, 0.18f)
        "amber" -> lerp(Charcoal, Amber, 0.18f)
        "coral" -> lerp(Charcoal, Coral, 0.18f)
        null -> cardDark
        else -> cardDark
    }
}

private fun resolveWalletTypeIcon(type: WalletType?): ImageVector = when (type) {
    WalletType.CASH -> Icons.Rounded.Payments
    WalletType.BANK -> Icons.Rounded.AccountBalance
    WalletType.EWALLET -> Icons.Rounded.Smartphone
    WalletType.OTHER, null -> Icons.Rounded.AccountBalanceWallet
}

@StringRes
private fun walletTypeLabelRes(type: WalletType): Int = when (type) {
    WalletType.CASH -> R.string.wallet_type_cash
    WalletType.BANK -> R.string.wallet_type_bank
    WalletType.EWALLET -> R.string.wallet_type_ewallet
    WalletType.OTHER -> R.string.wallet_type_other
}
