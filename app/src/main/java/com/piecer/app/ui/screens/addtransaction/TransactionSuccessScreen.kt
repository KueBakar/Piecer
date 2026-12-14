package com.piecer.app.ui.screens.addtransaction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.piecer.app.R
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Graphite
import com.piecer.app.ui.theme.Ink
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.ui.theme.Snow
import com.piecer.app.ui.theme.Stone
import com.piecer.app.ui.theme.White
import com.piecer.app.util.CountUp
import com.piecer.app.util.DateUtils
import com.piecer.app.util.formatRupiah
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TransactionSuccessScreen(
    payload: TransactionSuccessPayload,
    onDone: () -> Unit,
    onRecordAgain: (TransactionType) -> Unit,
    onUndo: () -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
    autoCloseDurationMs: Long? = TransactionSuccessTiming.AUTO_CLOSE_DURATION_MS
) {
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestOnDone by rememberUpdatedState(onDone)
    val latestOnCommit by rememberUpdatedState(onCommit)

    val accentKind = remember(payload) {
        when (payload) {
            is TransactionSuccessPayload.Single -> accentKindForType(payload.type)
            is TransactionSuccessPayload.Batch -> accentKindForBatch(
                totalIncome = payload.summary.totalIncome,
                totalExpense = payload.summary.totalExpense,
                types = payload.summary.topItems.map { it.type }
            )
        }
    }
    val accentColor = when (accentKind) {
        SuccessAccentKind.CORAL -> colors.coral
        SuccessAccentKind.MINT -> colors.mint
        SuccessAccentKind.SKY -> colors.sky
    }

    var entranceCompleted by rememberSaveable { mutableStateOf(false) }
    var hapticFired by rememberSaveable { mutableStateOf(false) }
    var isUndoing by remember { mutableStateOf(false) }
    var hasUndone by rememberSaveable { mutableStateOf(false) }
    var elapsedAutoCloseMs by rememberSaveable { mutableLongStateOf(0L) }
    var elapsedUndoMs by rememberSaveable { mutableLongStateOf(0L) }
    var phase by rememberSaveable { mutableStateOf(TransactionSuccessPhase.SHOWING) }
    var isPressed by remember { mutableStateOf(false) }
    var isBackgrounded by remember { mutableStateOf(false) }
    var closeDispatched by remember { mutableStateOf(false) }

    fun currentMachineState(): TransactionSuccessState = TransactionSuccessState(
        phase = phase,
        entranceStarted = true,
        entranceCompleted = entranceCompleted,
        isPressed = isPressed,
        isBackgrounded = isBackgrounded,
        elapsedAutoCloseMs = elapsedAutoCloseMs
    )

    fun applyMachineState(next: TransactionSuccessState) {
        phase = next.phase
        isPressed = next.isPressed
        isBackgrounded = next.isBackgrounded
        elapsedAutoCloseMs = next.elapsedAutoCloseMs
    }

    fun dispatchEvent(event: TransactionSuccessEvent) {
        applyMachineState(reduceTransactionSuccessState(currentMachineState(), event))
    }

    val timelineMs = remember(reduceMotion) {
        Animatable(
            if (reduceMotion || entranceCompleted) {
                TransactionSuccessTiming.ORCHESTRATION_DURATION_MS.toFloat()
            } else {
                0f
            }
        )
    }
    val reduceMotionAlpha = remember(reduceMotion) {
        Animatable(if (!reduceMotion || entranceCompleted) 1f else 0f)
    }

    BackHandler(enabled = !isUndoing) {
        dispatchEvent(TransactionSuccessEvent.DONE)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    applyMachineState(onTransactionSuccessBackground(currentMachineState()))
                }
                Lifecycle.Event.ON_RESUME -> {
                    applyMachineState(onTransactionSuccessForeground(currentMachineState()))
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Orkestrasi animasi masuk berjalan SEKALI; jeda/lanjut tidak pernah mereset animasi atau alpha
    LaunchedEffect(reduceMotion) {
        if (!entranceCompleted) {
            if (reduceMotion) {
                if (!hapticFired) {
                    hapticFired = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                reduceMotionAlpha.animateTo(1f, animationSpec = tween(220, easing = LinearEasing))
                entranceCompleted = true
            } else {
                timelineMs.animateTo(
                    targetValue = TransactionSuccessTiming.ORCHESTRATION_DURATION_MS.toFloat(),
                    animationSpec = tween(
                        durationMillis = TransactionSuccessTiming.ORCHESTRATION_DURATION_MS,
                        easing = LinearEasing
                    )
                )
                entranceCompleted = true
            }
        }
    }

    // Haptic sukses sekali saat centang muncul (~550ms)
    LaunchedEffect(timelineMs.value, reduceMotion) {
        if (!reduceMotion && !hapticFired && timelineMs.value >= TransactionSuccessTiming.HAPTIC_TRIGGER_MS) {
            hapticFired = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Penghitung terpadu: auto-tutup (berjalan hanya saat SHOWING) & hitung mundur undo 8 detik
    LaunchedEffect(autoCloseDurationMs) {
        var lastNanos = withFrameNanos { it }
        var committedOnExpire = false
        while (true) {
            delay(50L)
            val nowNanos = withFrameNanos { it }
            val deltaMs = ((nowNanos - lastNanos) / 1_000_000L).coerceAtLeast(0L)
            lastNanos = nowNanos

            elapsedUndoMs = (elapsedUndoMs + deltaMs).coerceAtLeast(0L)
            if (elapsedUndoMs >= TransactionSuccessTiming.UNDO_DURATION_MS && !committedOnExpire) {
                committedOnExpire = true
                latestOnCommit()
            }

            val next = advanceAutoCloseTimer(
                state = currentMachineState(),
                deltaMs = deltaMs,
                durationMs = autoCloseDurationMs
            )
            applyMachineState(next)
            if (next.phase == TransactionSuccessPhase.CLOSING || next.phase == TransactionSuccessPhase.CLOSED) {
                break
            }
        }
    }

    // Navigasi tutup dipicu SEKALI saat memasuki status Menutup (CLOSING)
    LaunchedEffect(phase) {
        if (phase == TransactionSuccessPhase.CLOSING && !closeDispatched && !isUndoing) {
            closeDispatched = true
            latestOnCommit()
            latestOnDone()
            dispatchEvent(TransactionSuccessEvent.CLOSE_COMPLETE)
        }
    }

    val slideDistancePx = remember(density) { with(density) { 18.dp.toPx() } }
    val swipeCloseThresholdPx = remember(density) { with(density) { 96.dp.toPx() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink)
            .graphicsLayer {
                alpha = if (reduceMotion) reduceMotionAlpha.value else 1f
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val nowPressed = event.changes.any { it.pressed }
                        if (nowPressed && !wasPressed) {
                            wasPressed = true
                            dispatchEvent(TransactionSuccessEvent.PRESS)
                        } else if (!nowPressed && wasPressed) {
                            wasPressed = false
                            dispatchEvent(TransactionSuccessEvent.RELEASE)
                        }
                    }
                }
            }
            .pointerInput(swipeCloseThresholdPx) {
                var totalDownDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDownDrag = 0f },
                    onDragEnd = { totalDownDrag = 0f },
                    onDragCancel = { totalDownDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            totalDownDrag += dragAmount
                            if (totalDownDrag >= swipeCloseThresholdPx && !isUndoing) {
                                dispatchEvent(TransactionSuccessEvent.DONE)
                            }
                        } else {
                            totalDownDrag = (totalDownDrag + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
    ) {
        // Cahaya radial lembut berwarna aksen (tanpa blur / RenderEffect)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val glowCenter = Offset(size.width * 0.5f, size.height * 0.28f)
                    val glowRadius = size.minDimension * 0.72f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.24f),
                            accentColor.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    )
                    onDrawBehind {
                        val t = timelineMs.value
                        val glowAlpha = ((t / 550f).coerceIn(0f, 1f)) * 0.95f
                        if (glowAlpha > 0f) {
                            drawCircle(
                                brush = glowBrush,
                                radius = glowRadius,
                                center = glowCenter,
                                alpha = glowAlpha
                            )
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenPadding, vertical = spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (autoCloseDurationMs != null && autoCloseDurationMs > 0L) {
                val countdownFraction = autoCloseRemainingFraction(
                    elapsedMs = elapsedAutoCloseMs,
                    durationMs = autoCloseDurationMs
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Snow.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownFraction)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            // Logo pie merakit -> morph/crossfade ke tanda centang + percikan lembut
            PieToCheckmarkBadge(
                accentColor = accentColor,
                timelineMsProvider = { timelineMs.value },
                modifier = Modifier.size(116.dp)
            )

            Spacer(modifier = Modifier.height(spacing.lg))

            // Judul per jenis
            val titleText = when (payload) {
                is TransactionSuccessPayload.Single -> when (titleKindForSingle(payload.type)) {
                    SuccessTitleKind.EXPENSE -> stringResource(R.string.tx_success_title_expense)
                    SuccessTitleKind.INCOME -> stringResource(R.string.tx_success_title_income)
                    SuccessTitleKind.TRANSFER -> stringResource(R.string.tx_success_title_transfer)
                    SuccessTitleKind.BATCH -> stringResource(R.string.tx_success_title_expense)
                }
                is TransactionSuccessPayload.Batch -> stringResource(
                    R.string.tx_success_title_batch,
                    payload.summary.totalCount
                )
            }

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                color = Snow.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val p = stageProgress(timelineMs.value, 250f, 320f)
                    alpha = p
                    translationY = (1f - p) * slideDistancePx
                }
            )

            Spacer(modifier = Modifier.height(spacing.xs))

            // Nominal count-up 700ms (atau total ringkas untuk batch)
            when (payload) {
                is TransactionSuccessPayload.Single -> {
                    AnimatedSuccessAmountText(
                        targetAmount = payload.amount,
                        type = payload.type,
                        accentColor = accentColor,
                        timelineMsProvider = { timelineMs.value },
                        modifier = Modifier.graphicsLayer {
                            val p = stageProgress(timelineMs.value, 320f, 300f)
                            alpha = p
                            translationY = (1f - p) * slideDistancePx
                        }
                    )
                }
                is TransactionSuccessPayload.Batch -> {
                    BatchTotalHeader(
                        summary = payload.summary,
                        modifier = Modifier.graphicsLayer {
                            val p = stageProgress(timelineMs.value, 320f, 350f)
                            alpha = p
                            translationY = (1f - p) * slideDistancePx
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.lg))

            // Kartu rincian bertahap (non-clickable agar ketuk di luar tombol tetap menutup)
            when (payload) {
                is TransactionSuccessPayload.Single -> {
                    if (payload.type == TransactionType.TRANSFER && payload.toWalletName != null) {
                        TransferWalletCapsulesCard(
                            fromWallet = payload.walletName,
                            toWallet = payload.toWalletName,
                            accentColor = accentColor,
                            timelineMsProvider = { timelineMs.value },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val p = stageProgress(timelineMs.value, 650f, 350f)
                                    alpha = p
                                    translationY = (1f - p) * slideDistancePx
                                }
                        )
                        Spacer(modifier = Modifier.height(spacing.sm))
                    }

                    SingleDetailCard(
                        payload = payload,
                        timelineMsProvider = { timelineMs.value },
                        slideDistancePx = slideDistancePx
                    )
                }
                is TransactionSuccessPayload.Batch -> {
                    BatchItemsCard(
                        summary = payload.summary,
                        timelineMsProvider = { timelineMs.value },
                        slideDistancePx = slideDistancePx
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))

            // Baris saldo dompet terbaru + perubahan kecil berwarna
            if (payload is TransactionSuccessPayload.Single) {
                WalletBalanceAfterPill(
                    payload = payload,
                    accentColor = accentColor,
                    modifier = Modifier.graphicsLayer {
                        val p = stageProgress(timelineMs.value, 1100f, 400f)
                        alpha = p
                        translationY = (1f - p) * (slideDistancePx * 0.7f)
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Tombol aksi: Selesai (utama), Catat lagi, Batalkan (undo 8 detik)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = stageProgress(timelineMs.value, 950f, 400f)
                        alpha = p
                    },
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Button(
                    onClick = {
                        if (!isUndoing) {
                            dispatchEvent(TransactionSuccessEvent.DONE)
                        }
                    },
                    enabled = !isUndoing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = White,
                        contentColor = Ink
                    )
                ) {
                    Text(
                        text = stringResource(R.string.tx_success_action_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!isUndoing && !closeDispatched) {
                                closeDispatched = true
                                dispatchEvent(TransactionSuccessEvent.DONE)
                                latestOnCommit()
                                onRecordAgain(payload.primaryType)
                            }
                        },
                        enabled = !isUndoing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Graphite),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Charcoal,
                            contentColor = Snow
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.tx_success_action_record_again),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val undoAvailable = isUndoAvailable(
                        elapsedMs = elapsedUndoMs,
                        isUndoing = isUndoing,
                        hasUndone = hasUndone
                    )
                    val remainingSec = undoRemainingSeconds(elapsedUndoMs)
                    val remainingFrac = undoRemainingFraction(elapsedUndoMs)

                    OutlinedButton(
                        onClick = {
                            if (undoAvailable && !closeDispatched) {
                                isUndoing = true
                                hasUndone = true
                                closeDispatched = true
                                dispatchEvent(TransactionSuccessEvent.CANCEL)
                                onUndo()
                            }
                        },
                        enabled = undoAvailable,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (undoAvailable) accentColor.copy(alpha = 0.55f) else Graphite.copy(alpha = 0.5f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Charcoal,
                            contentColor = if (undoAvailable) Snow else Stone,
                            disabledContentColor = Stone.copy(alpha = 0.55f)
                        ),
                        contentPadding = PaddingValues(horizontal = spacing.sm)
                    ) {
                        UndoCircularCountdown(
                            fraction = remainingFrac,
                            secondsRemaining = remainingSec,
                            accentColor = if (undoAvailable) accentColor else Stone,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (undoAvailable) {
                                stringResource(R.string.tx_success_action_undo_countdown, remainingSec)
                            } else {
                                stringResource(R.string.tx_success_action_undo)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PieToCheckmarkBadge(
    accentColor: Color,
    timelineMsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val t = timelineMsProvider()
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val baseRadius = size.minDimension * 0.34f

        // Cincin denyut lembut saat centang terkunci (550ms..1100ms)
        val pulseP = stageProgress(t, 550f, 550f)
        if (pulseP > 0f && pulseP < 1f) {
            val ringRadius = baseRadius * (1f + 0.55f * easeOutCubic(pulseP))
            drawCircle(
                color = accentColor,
                radius = ringRadius,
                center = center,
                alpha = (1f - pulseP) * 0.45f,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Percikan mikro melingkar (550ms..1150ms), nol alokasi
        val sparkP = stageProgress(t, 550f, 600f)
        if (sparkP > 0f && sparkP < 1f) {
            val easedSpark = easeOutCubic(sparkP)
            val sparkAlpha = (1f - sparkP) * 0.85f
            val sparkRadius = 2.5.dp.toPx() * (1f - sparkP * 0.4f)
            val orbit = baseRadius * (1.05f + 0.65f * easedSpark)
            for (i in 0 until 6) {
                val angle = (i * (PI / 3.0)) - (PI / 6.0)
                val sx = center.x + (cos(angle) * orbit).toFloat()
                val sy = center.y + (sin(angle) * orbit).toFloat()
                drawCircle(
                    color = accentColor,
                    radius = sparkRadius,
                    center = Offset(sx, sy),
                    alpha = sparkAlpha
                )
            }
        }

        // Fase 1: 4 potongan pie merakit (0ms..550ms), lalu memudar saat centang muncul (550ms..820ms)
        val assembleP = easeOutCubic(stageProgress(t, 0f, 550f))
        val morphOutP = stageProgress(t, 550f, 270f)
        val pieAlpha = (1f - morphOutP).coerceIn(0f, 1f)

        if (pieAlpha > 0.01f) {
            val scatterDist = baseRadius * 0.9f * (1f - assembleP)
            val rotOffset = -75f * (1f - assembleP)
            val sliceScale = 0.55f + 0.45f * assembleP - 0.15f * morphOutP
            val arcRadius = baseRadius * sliceScale
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            for (i in 0 until 4) {
                val startAngle = -90f + i * 90f + rotOffset
                val midAngleRad = ((startAngle + 42f) * PI / 180.0)
                val offsetX = (cos(midAngleRad) * scatterDist).toFloat()
                val offsetY = (sin(midAngleRad) * scatterDist).toFloat()
                val topLeft = Offset(
                    x = center.x - arcRadius + offsetX,
                    y = center.y - arcRadius + offsetY
                )
                val sliceColor = if (i == 0) accentColor else Snow.copy(alpha = 0.88f)
                drawArc(
                    color = sliceColor,
                    startAngle = startAngle,
                    sweepAngle = 82f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = pieAlpha * assembleP
                )
            }
        }

        // Fase 2: Lingkaran aksen + tanda centang (550ms..950ms)
        val checkEnterP = easeOutCubic(stageProgress(t, 540f, 360f))
        if (checkEnterP > 0f) {
            val circleRadius = baseRadius * (0.86f + 0.14f * checkEnterP)
            drawCircle(
                color = accentColor.copy(alpha = 0.18f),
                radius = circleRadius,
                center = center,
                alpha = checkEnterP
            )
            drawCircle(
                color = accentColor,
                radius = circleRadius,
                center = center,
                alpha = checkEnterP,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Garis centang 2 segmen (nol alokasi Path)
            val p1 = Offset(center.x - circleRadius * 0.36f, center.y + circleRadius * 0.03f)
            val p2 = Offset(center.x - circleRadius * 0.08f, center.y + circleRadius * 0.31f)
            val p3 = Offset(center.x + circleRadius * 0.40f, center.y - circleRadius * 0.25f)

            val strokeWidth = 3.6.dp.toPx()
            val seg1P = (checkEnterP / 0.42f).coerceIn(0f, 1f)
            if (seg1P > 0f) {
                val end1 = Offset(
                    x = p1.x + (p2.x - p1.x) * seg1P,
                    y = p1.y + (p2.y - p1.y) * seg1P
                )
                drawLine(
                    color = accentColor,
                    start = p1,
                    end = end1,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
            val seg2P = ((checkEnterP - 0.38f) / 0.62f).coerceIn(0f, 1f)
            if (seg2P > 0f) {
                val end2 = Offset(
                    x = p2.x + (p3.x - p2.x) * seg2P,
                    y = p2.y + (p3.y - p2.y) * seg2P
                )
                drawLine(
                    color = accentColor,
                    start = p2,
                    end = end2,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun AnimatedSuccessAmountText(
    targetAmount: Long,
    type: TransactionType,
    accentColor: Color,
    timelineMsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val displayedAmount by remember(targetAmount) {
        derivedStateOf {
            val fraction = stageProgress(
                timelineMsProvider(),
                TransactionSuccessTiming.COUNT_UP_START_MS,
                TransactionSuccessTiming.COUNT_UP_DURATION_MS
            )
            CountUp.interpolateAmount(target = targetAmount, fraction = fraction, applyEasing = true)
        }
    }
    Text(
        text = formatSignedSuccessAmount(displayedAmount, type),
        style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        ),
        color = accentColor,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun BatchTotalHeader(
    summary: BatchSummaryData,
    modifier: Modifier = Modifier
) {
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (summary.totalIncome > 0L) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.mint.copy(alpha = 0.14f)
            ) {
                Text(
                    text = stringResource(R.string.tx_success_batch_in, formatRupiah(summary.totalIncome)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.mint,
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = 6.dp)
                )
            }
        }
        if (summary.totalExpense > 0L) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.coral.copy(alpha = 0.14f)
            ) {
                Text(
                    text = stringResource(R.string.tx_success_batch_out, formatRupiah(summary.totalExpense)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.coral,
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun TransferWalletCapsulesCard(
    fromWallet: String,
    toWallet: String,
    accentColor: Color,
    timelineMsProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Charcoal,
        border = BorderStroke(1.dp, Graphite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = Graphite
            ) {
                Text(
                    text = fromWallet,
                    style = MaterialTheme.typography.labelLarge,
                    color = Snow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm)
                )
            }

            // Satu potongan pie kecil meluncur dari dompet asal ke dompet tujuan
            Canvas(
                modifier = Modifier
                    .width(64.dp)
                    .height(28.dp)
            ) {
                val trackY = size.height * 0.5f
                val startX = 6.dp.toPx()
                val endX = size.width - 6.dp.toPx()
                drawLine(
                    color = Graphite,
                    start = Offset(startX, trackY),
                    end = Offset(endX, trackY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val glideP = easeOutCubic(stageProgress(timelineMsProvider(), 650f, 600f))
                val sliceX = startX + (endX - startX) * glideP
                val sliceRadius = 9.dp.toPx()
                drawArc(
                    color = accentColor,
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = true,
                    topLeft = Offset(sliceX - sliceRadius, trackY - sliceRadius),
                    size = Size(sliceRadius * 2f, sliceRadius * 2f)
                )
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = toWallet,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm)
                )
            }
        }
    }
}

@Composable
private fun SingleDetailCard(
    payload: TransactionSuccessPayload.Single,
    timelineMsProvider: () -> Float,
    slideDistancePx: Float
) {
    val spacing = PiecerTheme.spacing
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Charcoal,
        border = BorderStroke(1.dp, Graphite)
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            if (!payload.categoryName.isNullOrBlank()) {
                SuccessDetailRow(
                    label = stringResource(R.string.tx_label_category),
                    value = payload.categoryName,
                    modifier = Modifier.graphicsLayer {
                        val p = stageProgress(timelineMsProvider(), 750f, 280f)
                        alpha = p
                        translationY = (1f - p) * (slideDistancePx * 0.5f)
                    }
                )
            }
            SuccessDetailRow(
                label = stringResource(R.string.tx_label_wallet),
                value = if (payload.toWalletName != null) {
                    "${payload.walletName} → ${payload.toWalletName}"
                } else {
                    payload.walletName
                },
                modifier = Modifier.graphicsLayer {
                    val p = stageProgress(timelineMsProvider(), 850f, 280f)
                    alpha = p
                    translationY = (1f - p) * (slideDistancePx * 0.5f)
                }
            )
            SuccessDetailRow(
                label = stringResource(R.string.tx_label_date),
                value = DateUtils.formatDate(payload.dateMillis),
                modifier = Modifier.graphicsLayer {
                    val p = stageProgress(timelineMsProvider(), 950f, 280f)
                    alpha = p
                    translationY = (1f - p) * (slideDistancePx * 0.5f)
                }
            )
            if (payload.note.isNotBlank()) {
                SuccessDetailRow(
                    label = stringResource(R.string.tx_success_label_note),
                    value = payload.note,
                    modifier = Modifier.graphicsLayer {
                        val p = stageProgress(timelineMsProvider(), 1050f, 280f)
                        alpha = p
                        translationY = (1f - p) * (slideDistancePx * 0.5f)
                    }
                )
            }
            if (payload.pieceAllocationsCount > 0) {
                SuccessDetailRow(
                    label = stringResource(R.string.tx_success_label_pieces),
                    value = stringResource(R.string.tx_success_pieces_allocated, payload.pieceAllocationsCount),
                    modifier = Modifier.graphicsLayer {
                        val p = stageProgress(timelineMsProvider(), 1100f, 280f)
                        alpha = p
                        translationY = (1f - p) * (slideDistancePx * 0.5f)
                    }
                )
            }
        }
    }
}

@Composable
private fun SuccessDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Stone
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Snow,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BatchItemsCard(
    summary: BatchSummaryData,
    timelineMsProvider: () -> Float,
    slideDistancePx: Float
) {
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Charcoal,
        border = BorderStroke(1.dp, Graphite)
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            summary.topItems.forEachIndexed { index, item ->
                val itemStartMs = 750f + index * 100f
                val itemColor = when (item.type) {
                    TransactionType.EXPENSE -> colors.coral
                    TransactionType.INCOME -> colors.mint
                    TransactionType.TRANSFER -> colors.sky
                }
                val itemTitle = item.note.ifBlank {
                    item.categoryName ?: item.walletName
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = stageProgress(timelineMsProvider(), itemStartMs, 260f)
                            alpha = p
                            translationY = (1f - p) * (slideDistancePx * 0.45f)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = itemTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Snow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (item.toWalletName != null) {
                                "${item.walletName} → ${item.toWalletName}"
                            } else {
                                item.walletName
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Stone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = formatSignedSuccessAmount(item.amount, item.type),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = itemColor
                    )
                }
            }

            if (summary.remainingCount > 0) {
                Text(
                    text = stringResource(R.string.tx_success_batch_more, summary.remainingCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = Stone,
                    modifier = Modifier.graphicsLayer {
                        alpha = stageProgress(timelineMsProvider(), 1150f, 250f)
                    }
                )
            }
        }
    }
}

@Composable
private fun WalletBalanceAfterPill(
    payload: TransactionSuccessPayload.Single,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    val targetWalletName = if (payload.type == TransactionType.TRANSFER && payload.toWalletName != null) {
        payload.toWalletName
    } else {
        payload.walletName
    }
    val targetBalance = if (payload.type == TransactionType.TRANSFER && payload.toWalletBalanceAfter != null) {
        payload.toWalletBalanceAfter
    } else {
        payload.walletBalanceAfter
    }
    val deltaColor = when (payload.type) {
        TransactionType.EXPENSE -> colors.coral
        TransactionType.INCOME -> colors.mint
        TransactionType.TRANSFER -> colors.sky
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Charcoal,
        border = BorderStroke(1.dp, Graphite)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = stringResource(
                    R.string.tx_success_wallet_balance,
                    targetWalletName,
                    formatRupiah(targetBalance)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Snow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = deltaColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = formatBalanceDelta(payload.walletBalanceDelta),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun UndoCircularCountdown(
    fraction: Float,
    secondsRemaining: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        val inset = strokeWidth * 0.5f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        drawArc(
            color = Stone.copy(alpha = 0.25f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )
        if (secondsRemaining > 0 && fraction > 0f) {
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Bilah kecil mode Ringkas (1,2 detik) dengan tombol Batalkan.
 */
@Composable
fun CompactConfirmationBar(
    payload: TransactionSuccessPayload?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnCommit by rememberUpdatedState(onCommit)

    LaunchedEffect(payload) {
        if (payload != null) {
            delay(TransactionSuccessTiming.COMPACT_BAR_DURATION_MS)
            latestOnCommit()
            latestOnDismiss()
        }
    }

    AnimatedVisibility(
        visible = payload != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        if (payload != null) {
            val accentColor = when (payload) {
                is TransactionSuccessPayload.Single -> when (accentKindForType(payload.type)) {
                    SuccessAccentKind.CORAL -> colors.coral
                    SuccessAccentKind.MINT -> colors.mint
                    SuccessAccentKind.SKY -> colors.sky
                }
                is TransactionSuccessPayload.Batch -> when (
                    accentKindForBatch(
                        payload.summary.totalIncome,
                        payload.summary.totalExpense,
                        payload.summary.topItems.map { it.type }
                    )
                ) {
                    SuccessAccentKind.CORAL -> colors.coral
                    SuccessAccentKind.MINT -> colors.mint
                    SuccessAccentKind.SKY -> colors.sky
                }
            }
            val label = when (payload) {
                is TransactionSuccessPayload.Single -> when (titleKindForSingle(payload.type)) {
                    SuccessTitleKind.EXPENSE -> stringResource(R.string.tx_success_title_expense)
                    SuccessTitleKind.INCOME -> stringResource(R.string.tx_success_title_income)
                    SuccessTitleKind.TRANSFER -> stringResource(R.string.tx_success_title_transfer)
                    SuccessTitleKind.BATCH -> stringResource(R.string.tx_success_title_expense)
                }
                is TransactionSuccessPayload.Batch -> stringResource(
                    R.string.tx_success_title_batch,
                    payload.summary.totalCount
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Ink,
                border = BorderStroke(1.dp, Graphite),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(accentColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Snow,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = onUndo) {
                        Text(
                            text = stringResource(R.string.tx_success_action_undo),
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun stageProgress(timelineMs: Float, startMs: Float, durationMs: Float): Float {
    if (durationMs <= 0f) return 1f
    return ((timelineMs - startMs) / durationMs).coerceIn(0f, 1f)
}

private fun easeOutCubic(fraction: Float): Float {
    val f = fraction.coerceIn(0f, 1f)
    val inv = 1f - f
    return 1f - inv * inv * inv
}
