package com.piecer.app.ui.screens.wrapped

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.piecer.app.R
import com.piecer.app.ui.components.EmptyState
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Ink
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.ui.theme.PlusJakartaSans
import com.piecer.app.ui.theme.Stone
import com.piecer.app.ui.theme.White
import com.piecer.app.util.DateUtils
import com.piecer.app.util.StoryPlaybackState
import com.piecer.app.util.StoryTimeline
import com.piecer.app.util.WrappedCardKind
import com.piecer.app.util.WrappedCardShareContent
import com.piecer.app.util.WrappedPeriodMode
import com.piecer.app.util.WrappedShareHelper
import com.piecer.app.util.WrappedSummary
import com.piecer.app.util.formatRupiah

private const val ADAPTIVE_SAMPLE_WINDOW_NS = 400_000_000L
private const val LIGHT_MODE_FRAME_THRESHOLD_NS = 22_000_000L

@Composable
fun WrappedScreen(
    viewModel: WrappedViewModel,
    onBack: () -> Unit,
    onStoryModeChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = uiState.summary
    var isStoryMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isSamplePreview) {
        if (uiState.isSamplePreview) {
            isStoryMode = true
        }
    }

    DisposableEffect(isStoryMode) {
        onStoryModeChanged(isStoryMode)
        onDispose { onStoryModeChanged(false) }
    }

    val closeStory: () -> Unit = {
        if (uiState.isSamplePreview) {
            isStoryMode = false
            viewModel.exitSamplePreview()
            onBack()
        } else {
            isStoryMode = false
        }
    }

    BackHandler(enabled = isStoryMode || uiState.isSamplePreview) {
        closeStory()
    }

    if (isStoryMode && summary != null && summary.hasData) {
        WrappedStoryPlayer(
            summary = summary,
            hideAmounts = uiState.hideAmounts,
            reduceMotion = uiState.reduceMotion,
            onToggleHideAmounts = viewModel::toggleHideAmounts,
            onClose = closeStory,
            modifier = modifier
        )
    } else {
        WrappedPrePlayScreen(
            uiState = uiState,
            onBack = {
                viewModel.exitSamplePreview()
                onBack()
            },
            onSelectMode = viewModel::setMode,
            onPreviousPeriod = viewModel::previousPeriod,
            onNextPeriod = viewModel::nextPeriod,
            onToggleHideAmounts = viewModel::toggleHideAmounts,
            onStartStory = { isStoryMode = true },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WrappedPrePlayScreen(
    uiState: WrappedUiState,
    onBack: () -> Unit,
    onSelectMode: (WrappedPeriodMode) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleHideAmounts: () -> Unit,
    onStartStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val colors = PiecerTheme.colors
    val spacing = PiecerTheme.spacing
    val summary = uiState.summary

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.wrapped_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = spacing.screenPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.mode == WrappedPeriodMode.MONTH,
                    onClick = { onSelectMode(WrappedPeriodMode.MONTH) },
                    label = { Text(text = stringResource(id = R.string.wrapped_mode_month)) }
                )
                FilterChip(
                    selected = uiState.mode == WrappedPeriodMode.YEAR,
                    onClick = { onSelectMode(WrappedPeriodMode.YEAR) },
                    label = { Text(text = stringResource(id = R.string.wrapped_mode_year)) }
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onPreviousPeriod) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(id = R.string.wrapped_prev_period)
                    )
                }
                Text(
                    text = summary?.periodLabel ?: "",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onNextPeriod) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(id = R.string.wrapped_next_period)
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.lg))

            if (summary == null || !summary.hasData) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(id = R.string.wrapped_empty_title),
                        description = stringResource(id = R.string.wrapped_empty_desc)
                    )
                }
            } else {
                // Kartu pratinjau gelap
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = Ink
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        StoryBackground(
                            accentColor = colors.mint,
                            reduceMotion = true,
                            lightMode = true
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(id = R.string.wrapped_intro_eyebrow),
                                    style = TextStyle(
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        letterSpacing = 2.sp
                                    ),
                                    color = colors.mint
                                )
                                Canvas(modifier = Modifier.size(32.dp)) {
                                    val r = size.minDimension / 2.2f
                                    drawArc(
                                        color = White,
                                        startAngle = 0f,
                                        sweepAngle = 270f,
                                        useCenter = true
                                    )
                                    drawArc(
                                        color = colors.mint,
                                        startAngle = -90f,
                                        sweepAngle = 90f,
                                        useCenter = true,
                                        topLeft = androidx.compose.ui.geometry.Offset(r * 0.25f, -r * 0.1f)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = summary.periodLabel,
                                    style = TextStyle(
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 34.sp,
                                        lineHeight = 40.sp
                                    ),
                                    color = White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(id = R.string.wrapped_preview_subtitle),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Stone
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Charcoal.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = stringResource(
                                        id = R.string.wrapped_preview_tx_count,
                                        summary.transactionCount
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.mint,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.wrapped_hide_amounts_share),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = uiState.hideAmounts,
                        onCheckedChange = { onToggleHideAmounts() }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onStartStory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(bottom = 0.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.wrapped_start_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }
    }
}

@Composable
private fun WrappedStoryPlayer(
    summary: WrappedSummary,
    hideAmounts: Boolean,
    reduceMotion: Boolean,
    onToggleHideAmounts: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var playbackState by remember(summary) {
        mutableStateOf(StoryTimeline.initialState(summary))
    }
    var isAppResumed by remember { mutableStateOf(true) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var isHoldPaused by remember { mutableStateOf(false) }
    var hintDismissed by rememberSaveable { mutableStateOf(false) }
    var lightMode by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val shareChooserTitle = stringResource(id = R.string.wrapped_share_chooser)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppResumed = event == Lifecycle.Event.ON_RESUME ||
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Deteksi frame interval 400 ms pertama untuk mode ringan otomatis (> 22 ms -> mode ringan)
    LaunchedEffect(Unit) {
        var prevNanos = withFrameNanos { it }
        var elapsedNs = 0L
        var count = 0
        while (elapsedNs < ADAPTIVE_SAMPLE_WINDOW_NS) {
            val nowNanos = withFrameNanos { it }
            val delta = nowNanos - prevNanos
            prevNanos = nowNanos
            if (delta > 0L) {
                elapsedNs += delta
                count++
            }
        }
        if (count > 0 && (elapsedNs / count) > LIGHT_MODE_FRAME_THRESHOLD_NS) {
            lightMode = true
        }
    }

    val effectivePaused = isHoldPaused || isMenuOpen || !isAppResumed

    LaunchedEffect(playbackState.cards, effectivePaused, reduceMotion) {
        var prevNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val deltaMs = ((nowNanos - prevNanos) / 1_000_000L).coerceIn(0L, 100L)
            prevNanos = nowNanos
            if (!effectivePaused && !reduceMotion && !playbackState.isCompleted) {
                val prevIdx = playbackState.currentIndex
                val nextState = StoryTimeline.advanceFrame(
                    state = playbackState,
                    deltaMs = deltaMs,
                    reduceMotion = false
                )
                if (nextState.currentIndex != prevIdx) {
                    hintDismissed = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                playbackState = nextState
            }
        }
    }

    val cards = playbackState.cards
    if (cards.isEmpty()) {
        onClose()
        return
    }
    val currentCard = cards[playbackState.currentIndex.coerceIn(0, cards.lastIndex)]
    val accentColor = storyAccentFor(currentCard.kind)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ink)
            .graphicsLayer {
                translationY = dragOffsetY.coerceAtLeast(0f)
            }
            .pointerInput(cards.size) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY > 140f) {
                            onClose()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                    }
                )
            }
            .pointerInput(cards.size) {
                detectTapGestures(
                    onPress = {
                        isHoldPaused = true
                        tryAwaitRelease()
                        isHoldPaused = false
                    },
                    onTap = { offset ->
                        hintDismissed = true
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val prevIdx = playbackState.currentIndex
                        playbackState = if (offset.x < width * 0.35f) {
                            StoryTimeline.previous(playbackState)
                        } else {
                            if (playbackState.currentIndex == cards.lastIndex) {
                                onClose()
                                playbackState
                            } else {
                                StoryTimeline.next(playbackState)
                            }
                        }
                        if (playbackState.currentIndex != prevIdx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        StoryBackground(
            accentColor = accentColor,
            reduceMotion = reduceMotion,
            lightMode = lightMode
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // UI sekunder (bar progres, tombol tutup, label periode) disembunyikan saat tahan untuk jeda
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = if (isHoldPaused) 0f else 1f
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    cards.indices.forEach { index ->
                        val segProgress = StoryTimeline.segmentProgress(playbackState, index)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(segProgress)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = summary.periodLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = White.copy(alpha = 0.85f)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            IconButton(onClick = { isMenuOpen = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(id = R.string.wrapped_menu_options),
                                    tint = White
                                )
                            }
                            DropdownMenu(
                                expanded = isMenuOpen,
                                onDismissRequest = { isMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(text = stringResource(id = R.string.wrapped_hide_amounts_share))
                                            Switch(
                                                checked = hideAmounts,
                                                onCheckedChange = null
                                            )
                                        }
                                    },
                                    onClick = {
                                        onToggleHideAmounts()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(id = R.string.wrapped_share_button)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        val shareCard = buildShareContentForCard(
                                            kind = currentCard.kind,
                                            summary = summary,
                                            hideAmounts = hideAmounts
                                        )
                                        WrappedShareHelper.shareCard(
                                            context = context,
                                            card = shareCard,
                                            periodLabel = summary.periodLabel,
                                            shareChooserTitle = shareChooserTitle
                                        )
                                    }
                                )
                            }
                        }

                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.wrapped_close),
                                tint = White
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                StoryCardContent(
                    kind = currentCard.kind,
                    summary = summary,
                    accentColor = accentColor,
                    hideAmounts = hideAmounts,
                    reduceMotion = reduceMotion,
                    lightMode = lightMode
                )
            }

            // Petunjuk "Ketuk untuk lanjut" sekali saja di kartu pertama
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer {
                        alpha = if (!isHoldPaused && playbackState.currentIndex == 0 && !hintDismissed) 1f else 0f
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_tap_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = White.copy(alpha = 0.65f)
                )
            }
        }
    }
}

private fun buildShareContentForCard(
    kind: WrappedCardKind,
    summary: WrappedSummary,
    hideAmounts: Boolean
): WrappedCardShareContent {
    val masked = "Rp••••"
    return when (kind) {
        WrappedCardKind.INTRO -> WrappedCardShareContent(
            eyebrow = "REKAP PIECER",
            title = "Rekap ${summary.periodLabel} kamu",
            bigValue = "${summary.transactionCount} transaksi",
            subtitle = "Catatan keuangan periode ${summary.periodLabel}",
            isClosingCard = true
        )
        WrappedCardKind.TOTAL_EXPENSE -> WrappedCardShareContent(
            eyebrow = "TOTAL PENGELUARAN",
            title = "Kamu mengeluarkan",
            bigValue = if (hideAmounts) masked else formatRupiah(summary.totalExpense),
            subtitle = if (hideAmounts) "${summary.periodDays} hari periode ini" else "Rata-rata ${formatRupiah(summary.averageDailyExpense)} per hari"
        )
        WrappedCardKind.TOP_CATEGORIES -> WrappedCardShareContent(
            eyebrow = "KATEGORI TERATAS",
            title = "Paling sering di",
            bigValue = summary.topCategoryName ?: "-",
            subtitle = "${summary.topCategoryPercent}% dari total pengeluaran"
        )
        WrappedCardKind.MONEY_DONUT -> WrappedCardShareContent(
            eyebrow = "POTONGAN UANGMU",
            title = "Komposisi pengeluaran",
            bigValue = if (hideAmounts) "${summary.topCategoryPercent}%" else formatRupiah(summary.donutData.totalExpense),
            subtitle = summary.topCategoryName ?: ""
        )
        WrappedCardKind.PEAK_DAY_OF_WEEK -> {
            val peak = summary.dayOfWeekAverages.firstOrNull { it.isPeak }
            WrappedCardShareContent(
                eyebrow = "HARI PALING BOROS",
                title = peak?.fullName ?: "-",
                bigValue = if (hideAmounts || peak == null) masked else formatRupiah(peak.averageExpense),
                subtitle = "Rata-rata pengeluaran harian tertinggi"
            )
        }
        WrappedCardKind.LARGEST_EXPENSE -> {
            val largest = summary.largestExpense
            WrappedCardShareContent(
                eyebrow = "PENGELUARAN TERBESAR",
                title = largest?.categoryName ?: "-",
                bigValue = if (hideAmounts || largest == null) masked else formatRupiah(largest.amount),
                subtitle = largest?.let { DateUtils.formatDate(it.dateMillis) } ?: ""
            )
        }
        WrappedCardKind.INCOME_SAVINGS -> WrappedCardShareContent(
            eyebrow = "PEMASUKAN & TABUNGAN",
            title = "Rasio tabungan",
            bigValue = "${summary.savingsRatioPercent}%",
            subtitle = "Persentase pemasukan yang disisihkan"
        )
        WrappedCardKind.RECORDING_HABITS -> WrappedCardShareContent(
            eyebrow = "KEBIASAAN MENCATAT",
            title = "Streak terpanjang",
            bigValue = "${summary.recordingStreakDays} hari",
            subtitle = "${summary.recordingDaysCount} hari aktif mencatat"
        )
    }
}
