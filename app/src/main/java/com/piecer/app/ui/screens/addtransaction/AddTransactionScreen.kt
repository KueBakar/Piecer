package com.piecer.app.ui.screens.addtransaction

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.piecer.app.R
import com.piecer.app.data.local.entity.DebtDirection
import com.piecer.app.data.local.entity.RecurringInterval
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.util.quickentry.DebtIntent
import com.piecer.app.util.quickentry.DebtIntentAction
import com.piecer.app.util.quickentry.QuickEntryHighlightResult
import com.piecer.app.util.quickentry.QuickEntryTokenHighlighter
import com.piecer.app.util.quickentry.QuickEntryTokenKind
import com.piecer.app.ui.components.AmountText
import com.piecer.app.ui.components.AmountTone
import com.piecer.app.ui.components.PiecerButton
import com.piecer.app.ui.components.PiecerChip
import com.piecer.app.ui.components.formatRupiah
import com.piecer.app.ui.theme.LocalReduceMotion
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.util.DateUtils
import com.piecer.app.util.TransactionValidationError
import com.piecer.app.util.VoiceRecognitionHelper
import com.piecer.app.util.quickentry.VoiceAvailabilityHandler
import com.piecer.app.util.quickentry.VoiceAvailabilityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: AddTransactionViewModel,
    onClose: () -> Unit,
    onSaved: (TransactionSuccessPayload?) -> Unit,
    modifier: Modifier = Modifier,
    focusQuickEntry: Boolean = false,
    onQuickEntryFocusHandled: () -> Unit = {},
    launchVoiceEntry: Boolean = false,
    onVoiceEntryHandled: () -> Unit = {},
    onOpenDebtIntent: (DebtIntent) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by remember { mutableStateOf(false) }
    var showVoiceInfoDialog by remember { mutableStateOf(false) }
    var showQuickEntryWhyDialog by remember { mutableStateOf(false) }
    var showQuickEntryAmountDialog by remember { mutableStateOf(false) }
    var showQuickEntryCategoryDialog by remember { mutableStateOf(false) }
    var showQuickEntryWalletDialog by remember { mutableStateOf(false) }
    var voiceAvailability by remember { mutableStateOf(VoiceAvailabilityState()) }
    var isContentReady by remember { mutableStateOf(false) }
    var highlightResult by remember {
        mutableStateOf(QuickEntryHighlightResult(sourceText = "", spans = emptyList()))
    }
    val piecerColors = PiecerTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val closeIconRotation = remember { Animatable(if (reduceMotion) 0f else -45f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            closeIconRotation.snapTo(0f)
        } else {
            closeIconRotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(Unit) {
        delay(150L)
        isContentReady = true
    }

    LaunchedEffect(
        isContentReady,
        uiState.quickEntryText,
        uiState.type,
        uiState.wallets,
        uiState.expenseCategories,
        uiState.incomeCategories
    ) {
        if (!isContentReady) return@LaunchedEffect
        val currentText = uiState.quickEntryText
        if (currentText.isEmpty()) {
            highlightResult = QuickEntryHighlightResult(sourceText = "", spans = emptyList())
            return@LaunchedEffect
        }
        delay(QuickEntryTokenHighlighter.DEFAULT_DEBOUNCE_MS)
        val allCategories = uiState.expenseCategories + uiState.incomeCategories
        val computed = withContext(Dispatchers.Default) {
            QuickEntryTokenHighlighter.highlight(
                rawInput = currentText,
                type = uiState.type,
                wallets = uiState.wallets,
                categories = allCategories
            )
        }
        highlightResult = computed
    }

    val tokenVisualTransformation = remember(
        highlightResult,
        piecerColors,
        colorScheme.onSurface
    ) {
        QuickEntryTokenVisualTransformation(
            highlightResult = highlightResult,
            mintColor = piecerColors.mint,
            coralColor = piecerColors.coral,
            neutralAmountColor = colorScheme.onSurface,
            categoryColor = colorScheme.onSurface,
            walletColor = piecerColors.sky,
            dateColor = piecerColors.amber,
            noteColor = piecerColors.mutedText
        )
    }
    val quickEntryFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val voicePrompt = stringResource(id = R.string.voice_prompt)
    val voiceUnavailableMessage = stringResource(id = R.string.voice_unavailable_message)
    val voiceNoResultMessage = stringResource(id = R.string.voice_no_result_message)
    val voicePermissionRationale = stringResource(id = R.string.voice_permission_rationale)
    val voiceNetworkErrorMessage = stringResource(id = R.string.voice_network_error)

    var isListeningVoice by remember { mutableStateOf(false) }
    var voicePartialText by remember { mutableStateOf("") }
    var activeSpeechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeSpeechRecognizer?.destroy()
            activeSpeechRecognizer = null
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val candidates = VoiceRecognitionHelper.extractCandidates(result.data)
            viewModel.onVoiceCandidates(
                candidates = candidates,
                onNoResult = {
                    scope.launch { snackbarHostState.showSnackbar(voiceNoResultMessage) }
                }
            )
        }
    }

    val launchActivitySpeechRecognizer: () -> Unit = {
        val intent = VoiceRecognitionHelper.createRecognizerIntent(voicePrompt)
        if (intent.resolveActivity(context.packageManager) == null) {
            val resolution = VoiceAvailabilityHandler.onLaunchFailure(voiceAvailability)
            voiceAvailability = resolution.state
            if (resolution.showUnavailableMessageNow) {
                scope.launch { snackbarHostState.showSnackbar(voiceUnavailableMessage) }
            }
        } else {
            try {
                speechLauncher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                val resolution = VoiceAvailabilityHandler.onLaunchFailure(voiceAvailability)
                voiceAvailability = resolution.state
                if (resolution.showUnavailableMessageNow) {
                    scope.launch { snackbarHostState.showSnackbar(voiceUnavailableMessage) }
                }
            }
        }
    }

    val startDirectSpeechRecognition: () -> Unit = {
        activeSpeechRecognizer?.destroy()
        activeSpeechRecognizer = null
        voicePartialText = ""

        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (recognizer == null) {
            launchActivitySpeechRecognizer()
        } else {
            activeSpeechRecognizer = recognizer
            isListeningVoice = true
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        voicePartialText = partial
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningVoice = false
                    activeSpeechRecognizer?.destroy()
                    activeSpeechRecognizer = null
                    val candidates = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.take(VoiceRecognitionHelper.MAX_RESULTS)
                        .orEmpty()
                    viewModel.onVoiceCandidates(
                        candidates = candidates,
                        onNoResult = {
                            scope.launch { snackbarHostState.showSnackbar(voiceNoResultMessage) }
                        }
                    )
                }

                override fun onError(error: Int) {
                    isListeningVoice = false
                    activeSpeechRecognizer?.destroy()
                    activeSpeechRecognizer = null
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            scope.launch { snackbarHostState.showSnackbar(voiceNoResultMessage) }
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            scope.launch { snackbarHostState.showSnackbar(voiceNetworkErrorMessage) }
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            if (VoiceRecognitionHelper.isActivityRecognizerAvailable(context, voicePrompt)) {
                                launchActivitySpeechRecognizer()
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(voicePermissionRationale) }
                            }
                        }
                        else -> {
                            if (VoiceRecognitionHelper.isActivityRecognizerAvailable(context, voicePrompt)) {
                                launchActivitySpeechRecognizer()
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(voiceNoResultMessage) }
                            }
                        }
                    }
                }
            })
            val intent = VoiceRecognitionHelper.createSpeechRecognizerIntent(context.packageName)
            runCatching { recognizer.startListening(intent) }.onFailure {
                isListeningVoice = false
                recognizer.destroy()
                activeSpeechRecognizer = null
                launchActivitySpeechRecognizer()
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startDirectSpeechRecognition()
        } else if (VoiceRecognitionHelper.isActivityRecognizerAvailable(context, voicePrompt)) {
            launchActivitySpeechRecognizer()
        } else {
            scope.launch { snackbarHostState.showSnackbar(voicePermissionRationale) }
        }
    }

    val launchSpeechRecognizer: () -> Unit = {
        if (VoiceRecognitionHelper.isDirectSpeechRecognizerAvailable(context)) {
            val hasRecordPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasRecordPermission) {
                startDirectSpeechRecognition()
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            launchActivitySpeechRecognizer()
        }
    }

    val requestVoiceInput: () -> Unit = {
        if (!uiState.voiceInfoShown) {
            showVoiceInfoDialog = true
        } else {
            launchSpeechRecognizer()
        }
    }

    LaunchedEffect(isContentReady, uiState.editingId, uiState.voiceEntryEnabled) {
        if (isContentReady && uiState.editingId == null && uiState.voiceEntryEnabled) {
            val available = withContext(Dispatchers.IO) {
                VoiceRecognitionHelper.isSpeechRecognitionAvailable(context, voicePrompt)
            }
            val resolution = VoiceAvailabilityHandler.evaluateAvailability(voiceAvailability, available)
            voiceAvailability = resolution.state
            if (resolution.showUnavailableMessageNow) {
                snackbarHostState.showSnackbar(voiceUnavailableMessage)
            }
        }
    }

    LaunchedEffect(focusQuickEntry, isContentReady) {
        if (focusQuickEntry && isContentReady && uiState.editingId == null) {
            quickEntryFocusRequester.requestFocus()
            onQuickEntryFocusHandled()
        }
    }

    LaunchedEffect(launchVoiceEntry, isContentReady, uiState.editingId, uiState.voiceEntryEnabled) {
        if (launchVoiceEntry && isContentReady && uiState.editingId == null) {
            onVoiceEntryHandled()
            if (uiState.voiceEntryEnabled) {
                val available = withContext(Dispatchers.IO) {
                    VoiceRecognitionHelper.isSpeechRecognitionAvailable(context, voicePrompt)
                }
                val resolution = VoiceAvailabilityHandler.evaluateAvailability(voiceAvailability, available)
                voiceAvailability = resolution.state
                if (resolution.state.shouldShowMicButton) {
                    requestVoiceInput()
                } else if (resolution.showUnavailableMessageNow) {
                    snackbarHostState.showSnackbar(voiceUnavailableMessage)
                }
            }
        }
    }

    val amountTone = when (uiState.type) {
        TransactionType.EXPENSE -> AmountTone.Expense
        TransactionType.INCOME -> AmountTone.Income
        TransactionType.TRANSFER -> AmountTone.Neutral
    }

    val formScrollState = rememberScrollState()
    val fadeThresholdPx = com.piecer.app.ui.components.rememberFadeThresholdPx()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(
                                id = if (uiState.editingId != null) {
                                    R.string.tx_edit_title
                                } else {
                                    R.string.tx_add_title
                                }
                            ),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (!reduceMotion) {
                                scope.launch {
                                    closeIconRotation.animateTo(
                                        targetValue = -45f,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                            onClose()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.tx_close),
                                modifier = Modifier.graphicsLayer { rotationZ = closeIconRotation.value }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.background,
                        scrolledContainerColor = colorScheme.background,
                        titleContentColor = colorScheme.onBackground,
                        navigationIconContentColor = colorScheme.onBackground
                    )
                )
                com.piecer.app.ui.components.ScrollHeaderDivider(
                    progressProvider = { com.piecer.app.ui.components.scrollStateTopProgress(formScrollState, fadeThresholdPx) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            com.piecer.app.ui.components.ScrollEdgeFade(
                scrollState = formScrollState,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(formScrollState)
                        .padding(horizontal = spacing.screenPadding)
                ) {
                if (isContentReady && uiState.editingId == null) {
                    OutlinedTextField(
                        value = uiState.quickEntryText,
                        onValueChange = viewModel::onQuickEntryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(quickEntryFocusRequester),
                        label = { Text(text = stringResource(id = R.string.tx_quick_entry_label)) },
                        placeholder = { Text(text = stringResource(id = R.string.tx_quick_entry_placeholder)) },
                        singleLine = false,
                        maxLines = 4,
                        visualTransformation = tokenVisualTransformation,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.openQuickEntryPreviewIfNeeded() }
                        ),
                        trailingIcon = if (uiState.voiceEntryEnabled && voiceAvailability.shouldShowMicButton) {
                            {
                                IconButton(onClick = requestVoiceInput) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = stringResource(id = R.string.voice_mic_desc),
                                        tint = colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colorScheme.primary,
                            unfocusedBorderColor = colorScheme.outline,
                            focusedContainerColor = colorScheme.surface,
                            unfocusedContainerColor = colorScheme.surface
                        )
                    )
                    if (uiState.quickEntrySuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Text(
                            text = stringResource(id = R.string.quick_entry_suggestions_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = piecerColors.mutedText
                        )
                        Spacer(modifier = Modifier.height(spacing.xxs))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            contentPadding = PaddingValues(vertical = spacing.xxs)
                        ) {
                            items(uiState.quickEntrySuggestions, key = { it.displayLabel }) { suggestion ->
                                PiecerChip(
                                    label = suggestion.displayLabel,
                                    selected = false,
                                    onClick = { viewModel.applyQuickEntrySuggestion(suggestion) }
                                )
                            }
                        }
                    }
                    if (uiState.quickEntryText.isNotBlank() && uiState.quickEntryDebtIntent == null) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(id = R.string.quick_entry_read_as_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = piecerColors.mutedText
                            )
                            IconButton(
                                onClick = { showQuickEntryWhyDialog = true },
                                modifier = Modifier.size(spacing.iconLg)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(id = R.string.quick_entry_why_title),
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(spacing.iconMd)
                                )
                            }
                        }
                        val selectedCatName = uiState.activeCategories
                            .firstOrNull { it.id == uiState.selectedCategoryId }?.name
                        val selectedWalletName = uiState.wallets
                            .firstOrNull { it.id == uiState.selectedWalletId }?.name
                        val amountChipLabel = if (uiState.amount > 0L) {
                            formatRupiah(uiState.amount)
                        } else {
                            stringResource(id = R.string.quick_entry_chip_amount_empty)
                        }
                        val amountChipColor = when {
                            uiState.amount <= 0L -> colorScheme.onSurfaceVariant
                            uiState.type == TransactionType.INCOME -> piecerColors.mint
                            uiState.type == TransactionType.EXPENSE -> piecerColors.coral
                            else -> colorScheme.onSurface
                        }
                        val categoryChipLabel = selectedCatName
                            ?: stringResource(id = R.string.quick_entry_chip_category_empty)
                        val walletChipLabel = selectedWalletName
                            ?: stringResource(id = R.string.quick_entry_chip_wallet_empty)
                        val dateChipLabel = DateUtils.formatDate(uiState.dateMillis)

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            contentPadding = PaddingValues(vertical = spacing.xxs)
                        ) {
                            item(key = "read_as_amount") {
                                QuickEntryReadAsChip(
                                    label = amountChipLabel,
                                    accentColor = amountChipColor,
                                    onClick = { showQuickEntryAmountDialog = true }
                                )
                            }
                            if (uiState.type != TransactionType.TRANSFER) {
                                item(key = "read_as_category") {
                                    QuickEntryReadAsChip(
                                        label = categoryChipLabel,
                                        accentColor = colorScheme.onSurface,
                                        onClick = { showQuickEntryCategoryDialog = true }
                                    )
                                }
                            }
                            item(key = "read_as_wallet") {
                                QuickEntryReadAsChip(
                                    label = walletChipLabel,
                                    accentColor = piecerColors.sky,
                                    onClick = { showQuickEntryWalletDialog = true }
                                )
                            }
                            item(key = "read_as_date") {
                                QuickEntryReadAsChip(
                                    label = dateChipLabel,
                                    accentColor = piecerColors.amber,
                                    onClick = { showDatePicker = true }
                                )
                            }
                        }
                    }
                    if (uiState.quickEntryDebtIntent != null) {
                        val intent = uiState.quickEntryDebtIntent!!
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDebtIntent(intent) },
                            shape = MaterialTheme.shapes.medium,
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = androidx.compose.ui.unit.Dp.Hairline,
                                color = colorScheme.primary
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.quick_entry_debt_intent_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.primary
                                )
                                val summaryText = when {
                                    intent.action == DebtIntentAction.PAYMENT ->
                                        stringResource(id = R.string.quick_entry_debt_intent_payment, intent.personName)
                                    intent.direction == DebtDirection.OWE_ME ->
                                        stringResource(id = R.string.quick_entry_debt_intent_owe_me, intent.personName)
                                    else ->
                                        stringResource(id = R.string.quick_entry_debt_intent_i_owe, intent.personName)
                                }
                                val amountSuffix = intent.amount?.let { " • ${formatRupiah(it)}" }.orEmpty()
                                Text(
                                    text = summaryText + amountSuffix,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(id = R.string.quick_entry_debt_intent_action),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary
                                )
                            }
                        }
                    }
                    if (uiState.quickEntrySuggestedAmountReason != null && uiState.amount == 0L) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.applyQuickEntrySuggestedAmount() },
                            shape = MaterialTheme.shapes.medium,
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = androidx.compose.ui.unit.Dp.Hairline,
                                color = colorScheme.outline
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.quick_entry_suggested_amount,
                                    uiState.quickEntrySuggestedAmountReason.orEmpty()
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm)
                            )
                        }
                    }
                    if (uiState.canOpenQuickEntryPreview) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openQuickEntryPreviewIfNeeded() },
                            shape = MaterialTheme.shapes.medium,
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = androidx.compose.ui.unit.Dp.Hairline,
                                color = colorScheme.outline
                            )
                        ) {
                            Text(
                                text = if (uiState.quickEntryParsedCount > 1) {
                                    stringResource(
                                        id = R.string.quick_entry_preview_banner_multi,
                                        uiState.quickEntryParsedCount
                                    )
                                } else {
                                    stringResource(id = R.string.quick_entry_preview_banner_check)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.md))
                }

                TransactionTypeSelector(
                    selectedType = uiState.type,
                    onTypeSelected = viewModel::onTypeChange
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    AmountText(
                        amount = uiState.amount,
                        tone = amountTone,
                        style = MaterialTheme.typography.displayLarge
                    )
                }

                uiState.error?.let { error ->
                    Text(
                        text = errorMessageFor(error),
                        color = colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = spacing.sm)
                    )
                }

                Spacer(modifier = Modifier.height(spacing.sm))

                if (isContentReady) {
                if (uiState.type != TransactionType.TRANSFER) {
                    SectionLabel(text = stringResource(id = R.string.tx_label_category))
                    Spacer(modifier = Modifier.height(spacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        contentPadding = PaddingValues(vertical = spacing.xs)
                    ) {
                        items(uiState.activeCategories, key = { it.id }) { category ->
                            PiecerChip(
                                label = category.name,
                                selected = category.id == uiState.selectedCategoryId,
                                onClick = { viewModel.onCategorySelect(category.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.md))
                }

                if (uiState.type == TransactionType.TRANSFER) {
                    SectionLabel(text = stringResource(id = R.string.tx_label_wallet_from))
                    Spacer(modifier = Modifier.height(spacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        contentPadding = PaddingValues(vertical = spacing.xs)
                    ) {
                        items(uiState.wallets, key = { it.id }) { wallet ->
                            PiecerChip(
                                label = wallet.name,
                                selected = wallet.id == uiState.selectedWalletId,
                                onClick = { viewModel.onWalletSelect(wallet.id) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.md))

                    SectionLabel(text = stringResource(id = R.string.tx_label_wallet_to))
                    Spacer(modifier = Modifier.height(spacing.xs))
                    if (uiState.wallets.size < 2) {
                        Text(
                            text = stringResource(id = R.string.tx_no_other_wallet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            contentPadding = PaddingValues(vertical = spacing.xs)
                        ) {
                            items(uiState.wallets, key = { it.id }) { wallet ->
                                PiecerChip(
                                    label = wallet.name,
                                    selected = wallet.id == uiState.selectedToWalletId,
                                    onClick = { viewModel.onToWalletSelect(wallet.id) }
                                )
                            }
                        }
                    }
                } else {
                    SectionLabel(text = stringResource(id = R.string.tx_label_wallet))
                    Spacer(modifier = Modifier.height(spacing.xs))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        contentPadding = PaddingValues(vertical = spacing.xs)
                    ) {
                        items(uiState.wallets, key = { it.id }) { wallet ->
                            PiecerChip(
                                label = wallet.name,
                                selected = wallet.id == uiState.selectedWalletId,
                                onClick = { viewModel.onWalletSelect(wallet.id) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))

                SectionLabel(text = stringResource(id = R.string.tx_label_date))
                Spacer(modifier = Modifier.height(spacing.xs))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    color = colorScheme.surface,
                    border = BorderStroke(spacing.borderWidth, colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = spacing.lg,
                            vertical = spacing.md
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(spacing.iconMd)
                        )
                        Spacer(modifier = Modifier.width(spacing.sm))
                        Text(
                            text = DateUtils.formatDate(uiState.dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))

                OutlinedTextField(
                    value = uiState.note,
                    onValueChange = viewModel::onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.tx_label_note)) },
                    placeholder = { Text(text = stringResource(id = R.string.tx_note_placeholder)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colorScheme.primary,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )

                if (uiState.type == TransactionType.INCOME && uiState.pieces.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(quickEntryFocusRequester),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.tx_split_to_pieces),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                        Switch(
                            checked = uiState.splitToPieces,
                            onCheckedChange = viewModel::onSplitToPiecesChange
                        )
                    }
                    if (uiState.splitToPieces && uiState.pieceSplitPreview.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = spacing.xs),
                            shape = MaterialTheme.shapes.medium,
                            color = colorScheme.surface,
                            border = BorderStroke(spacing.borderWidth, colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(spacing.md),
                                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.tx_split_preview_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PiecerTheme.colors.mutedText
                                )
                                uiState.pieceSplitPreview.forEach { item ->
                                    key(item.pieceId) {
                                        Row(
                                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(quickEntryFocusRequester),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${item.pieceName} (${item.percent}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = formatRupiah(item.amount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PiecerTheme.colors.mint
                                        )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.editingId == null) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(quickEntryFocusRequester),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.tx_make_recurring),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                        Switch(
                            checked = uiState.makeRecurring,
                            onCheckedChange = viewModel::onMakeRecurringChange
                        )
                    }
                    if (uiState.makeRecurring) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier.padding(top = spacing.xs)
                        ) {
                            PiecerChip(
                                label = stringResource(id = R.string.recurring_interval_monthly),
                                selected = uiState.recurringInterval == RecurringInterval.MONTHLY,
                                onClick = { viewModel.onRecurringIntervalSelect(RecurringInterval.MONTHLY) }
                            )
                            PiecerChip(
                                label = stringResource(id = R.string.recurring_interval_weekly),
                                selected = uiState.recurringInterval == RecurringInterval.WEEKLY,
                                onClick = { viewModel.onRecurringIntervalSelect(RecurringInterval.WEEKLY) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))
                }
                }
            }

            CustomAmountKeypad(
                onDigitClick = viewModel::onDigitClick,
                onTripleZeroClick = viewModel::onTripleZeroClick,
                onBackspaceClick = viewModel::onBackspaceClick,
                modifier = Modifier.padding(horizontal = spacing.screenPadding)
            )

            Spacer(modifier = Modifier.height(spacing.sm))

            PiecerButton(
                text = stringResource(id = R.string.tx_save),
                onClick = { viewModel.save(onSaved = onSaved) },
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding)
                    .padding(bottom = spacing.md)
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.dateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selected ->
                            viewModel.onDateSelect(selected)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.tx_date_picker_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(id = R.string.tx_date_picker_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (isListeningVoice) {
        val pulseTransition = rememberInfiniteTransition(label = "voiceMicPulse")
        val pulseScale by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "micPulseScale"
        )
        AlertDialog(
            onDismissRequest = {
                isListeningVoice = false
                activeSpeechRecognizer?.cancel()
                activeSpeechRecognizer?.destroy()
                activeSpeechRecognizer = null
            },
            title = { Text(text = stringResource(id = R.string.voice_listening_title)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                if (!reduceMotion) {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                            }
                            .background(
                                color = piecerColors.mint.copy(alpha = 0.16f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = piecerColors.mint,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = if (voicePartialText.isNotBlank()) {
                            voicePartialText
                        } else {
                            stringResource(id = R.string.voice_listening_hint)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (voicePartialText.isNotBlank()) {
                            colorScheme.onSurface
                        } else {
                            piecerColors.mutedText
                        },
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeSpeechRecognizer?.stopListening()
                    }
                ) {
                    Text(text = stringResource(id = R.string.voice_listening_stop))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        isListeningVoice = false
                        activeSpeechRecognizer?.cancel()
                        activeSpeechRecognizer?.destroy()
                        activeSpeechRecognizer = null
                    }
                ) {
                    Text(text = stringResource(id = R.string.voice_listening_cancel))
                }
            }
        )
    }

    if (showVoiceInfoDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceInfoDialog = false },
            title = { Text(text = stringResource(id = R.string.voice_info_title)) },
            text = { Text(text = stringResource(id = R.string.voice_info_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showVoiceInfoDialog = false
                        viewModel.markVoiceInfoShown()
                        launchSpeechRecognizer()
                    }
                ) {
                    Text(text = stringResource(id = R.string.voice_info_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceInfoDialog = false }) {
                    Text(text = stringResource(id = R.string.voice_info_cancel))
                }
            }
        )
    }

    if (uiState.showQuickEntryPreview && uiState.previewEntries.isNotEmpty()) {
        QuickEntryPreviewBottomSheet(
            entries = uiState.previewEntries,
            expenseCategories = uiState.expenseCategories,
            incomeCategories = uiState.incomeCategories,
            wallets = uiState.wallets,
            isSaving = uiState.isSaving,
            showValidationError = uiState.previewValidationError,
            truncatedCount = uiState.quickEntryBatchTruncatedCount,
            onDismiss = viewModel::dismissQuickEntryPreview,
            onAmountChange = viewModel::updatePreviewAmount,
            onConvertAmbiguousMToBillion = viewModel::convertPreviewAmbiguousMToBillion,
            onTypeChange = viewModel::updatePreviewType,
            onCategorySelect = viewModel::updatePreviewCategory,
            onWalletSelect = viewModel::updatePreviewWallet,
            onToWalletSelect = viewModel::updatePreviewToWallet,
            onDateSelect = viewModel::updatePreviewDate,
            onNoteChange = viewModel::updatePreviewNote,
            onRawLineChange = viewModel::updatePreviewRawLine,
            onRemoveEntry = viewModel::removePreviewEntry,
            onSaveAll = { viewModel.saveAllPreviewEntries(onSaved) }
        )
    }

    if (showQuickEntryWhyDialog) {
        AlertDialog(
            onDismissRequest = { showQuickEntryWhyDialog = false },
            title = { Text(text = stringResource(id = R.string.quick_entry_why_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    if (uiState.quickEntryReasons.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.quick_entry_why_empty),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        uiState.quickEntryReasons.forEach { reason ->
                            Text(
                                text = "• $reason",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickEntryWhyDialog = false }) {
                    Text(text = stringResource(id = R.string.quick_entry_why_close))
                }
            }
        )
    }

    if (showQuickEntryAmountDialog) {
        var amountInput by remember(uiState.amount) {
            mutableStateOf(if (uiState.amount > 0L) uiState.amount.toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showQuickEntryAmountDialog = false },
            title = { Text(text = stringResource(id = R.string.quick_entry_edit_amount_title)) },
            text = {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(15) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.quick_entry_preview_amount_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.medium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onAmountChange(amountInput.toLongOrNull() ?: 0L)
                        showQuickEntryAmountDialog = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.quick_entry_edit_amount_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickEntryAmountDialog = false }) {
                    Text(text = stringResource(id = R.string.tx_date_picker_cancel))
                }
            }
        )
    }

    if (showQuickEntryCategoryDialog) {
        val topCandidates = uiState.quickEntryCandidates
            .take(3)
            .mapNotNull { cand -> uiState.activeCategories.firstOrNull { it.id == cand.categoryId } }
            .distinctBy { it.id }
        var showAllCats by remember { mutableStateOf(topCandidates.isEmpty()) }
        val displayedCats = if (showAllCats || topCandidates.isEmpty()) uiState.activeCategories else topCandidates
        AlertDialog(
            onDismissRequest = { showQuickEntryCategoryDialog = false },
            title = { Text(text = stringResource(id = R.string.quick_entry_pick_category_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    if (topCandidates.isNotEmpty() && !showAllCats) {
                        Text(
                            text = stringResource(id = R.string.quick_entry_pick_category_candidates),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    displayedCats.forEach { category ->
                        PiecerChip(
                            label = category.name,
                            selected = category.id == uiState.selectedCategoryId,
                            onClick = {
                                viewModel.onCategorySelect(category.id)
                                showQuickEntryCategoryDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (topCandidates.isNotEmpty() && !showAllCats && uiState.activeCategories.size > topCandidates.size) {
                        TextButton(onClick = { showAllCats = true }) {
                            Text(text = stringResource(id = R.string.quick_entry_pick_category_all))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickEntryCategoryDialog = false }) {
                    Text(text = stringResource(id = R.string.tx_date_picker_cancel))
                }
            }
        )
    }

    if (showQuickEntryWalletDialog) {
        AlertDialog(
            onDismissRequest = { showQuickEntryWalletDialog = false },
            title = { Text(text = stringResource(id = R.string.quick_entry_pick_wallet_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    uiState.wallets.forEach { wallet ->
                        PiecerChip(
                            label = wallet.name,
                            selected = wallet.id == uiState.selectedWalletId,
                            onClick = {
                                viewModel.onWalletSelect(wallet.id)
                                showQuickEntryWalletDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickEntryWalletDialog = false }) {
                    Text(text = stringResource(id = R.string.tx_date_picker_cancel))
                }
            }
        )
    }
}

@Composable
private fun TransactionTypeSelector(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit
) {
    val spacing = PiecerTheme.spacing
    val options = listOf(
        TransactionType.EXPENSE to R.string.tx_type_expense,
        TransactionType.INCOME to R.string.tx_type_income,
        TransactionType.TRANSFER to R.string.tx_type_transfer
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        options.forEach { (type, labelRes) ->
            val selected = type == selectedType
            Surface(
                onClick = { onTypeSelected(type) },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                border = if (selected) null else BorderStroke(spacing.borderWidth, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = stringResource(id = labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CustomAmountKeypad(
    onDigitClick: (Int) -> Unit,
    onTripleZeroClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        label = digit,
                        onClick = { onDigitClick(digit.toInt()) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            KeypadButton(
                label = stringResource(id = R.string.tx_triple_zero),
                onClick = onTripleZeroClick,
                modifier = Modifier.weight(1f)
            )
            KeypadButton(
                label = "0",
                onClick = { onDigitClick(0) },
                modifier = Modifier.weight(1f)
            )
            KeypadIconButton(
                onClick = onBackspaceClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.height(spacing.buttonHeight),
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        border = BorderStroke(spacing.borderWidth, colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.height(spacing.buttonHeight),
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surfaceVariant,
        contentColor = colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(id = R.string.tx_backspace),
                modifier = Modifier.size(spacing.iconMd)
            )
        }
    }
}

@Composable
private fun QuickEntryReadAsChip(
    label: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val spacing = PiecerTheme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = colorScheme.surfaceVariant,
        border = BorderStroke(spacing.borderWidth, accentColor.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor,
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs)
        )
    }
}

private class QuickEntryTokenVisualTransformation(
    private val highlightResult: QuickEntryHighlightResult,
    private val mintColor: androidx.compose.ui.graphics.Color,
    private val coralColor: androidx.compose.ui.graphics.Color,
    private val neutralAmountColor: androidx.compose.ui.graphics.Color,
    private val categoryColor: androidx.compose.ui.graphics.Color,
    private val walletColor: androidx.compose.ui.graphics.Color,
    private val dateColor: androidx.compose.ui.graphics.Color,
    private val noteColor: androidx.compose.ui.graphics.Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty() || highlightResult.sourceText != raw || highlightResult.spans.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val builder = AnnotatedString.Builder(raw)
        for (span in highlightResult.spans) {
            val start = span.range.first
            val endExclusive = span.range.last + 1
            if (start < 0 || endExclusive > raw.length || start >= endExclusive) continue
            val style = when (span.kind) {
                QuickEntryTokenKind.AMOUNT_INCOME -> SpanStyle(color = mintColor, fontWeight = FontWeight.SemiBold)
                QuickEntryTokenKind.AMOUNT_EXPENSE -> SpanStyle(color = coralColor, fontWeight = FontWeight.SemiBold)
                QuickEntryTokenKind.AMOUNT_NEUTRAL -> SpanStyle(color = neutralAmountColor, fontWeight = FontWeight.SemiBold)
                QuickEntryTokenKind.CATEGORY -> SpanStyle(color = categoryColor, fontWeight = FontWeight.Bold)
                QuickEntryTokenKind.WALLET -> SpanStyle(color = walletColor, fontWeight = FontWeight.Medium)
                QuickEntryTokenKind.DATE -> SpanStyle(color = dateColor, fontWeight = FontWeight.Medium)
                QuickEntryTokenKind.NOTE -> SpanStyle(color = noteColor)
            }
            builder.addStyle(style, start, endExclusive)
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

@Composable
private fun errorMessageFor(error: TransactionValidationError): String {
    return when (error) {
        TransactionValidationError.AMOUNT_REQUIRED -> stringResource(id = R.string.tx_error_amount)
        TransactionValidationError.CATEGORY_REQUIRED -> stringResource(id = R.string.tx_error_category)
        TransactionValidationError.WALLET_REQUIRED -> stringResource(id = R.string.tx_error_wallet)
        TransactionValidationError.TRANSFER_DEST_REQUIRED -> stringResource(id = R.string.tx_error_transfer_dest)
        TransactionValidationError.TRANSFER_SAME_WALLET -> stringResource(id = R.string.tx_error_transfer_same)
    }
}
