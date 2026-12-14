package com.piecer.app.ui.screens.addtransaction

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.PieceAllocationEntity
import com.piecer.app.data.local.entity.PieceEntity
import com.piecer.app.data.local.entity.RecurringEntity
import com.piecer.app.data.local.entity.RecurringInterval
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import com.piecer.app.data.preferences.AppSettings
import com.piecer.app.data.preferences.SettingsRepository
import com.piecer.app.data.repository.CategoryRepository
import com.piecer.app.data.repository.PieceRepository
import com.piecer.app.data.repository.RecurringRepository
import com.piecer.app.data.repository.TransactionRepository
import com.piecer.app.data.repository.WalletRepository
import com.piecer.app.util.BudgetNotificationHelper
import com.piecer.app.util.KeypadUtils
import com.piecer.app.util.PieceAllocationResult
import com.piecer.app.util.PieceCalculator
import com.piecer.app.util.RecurringCalculator
import com.piecer.app.util.TransactionValidationError
import com.piecer.app.util.quickentry.BrandDictionary
import com.piecer.app.util.quickentry.CategoryCandidate
import com.piecer.app.util.quickentry.DebtIntent
import com.piecer.app.util.quickentry.ParsedEntry
import com.piecer.app.util.quickentry.QuickEntryBatchLine
import com.piecer.app.util.quickentry.QuickEntryBatchSplitter
import com.piecer.app.util.quickentry.QuickEntryContext
import com.piecer.app.util.quickentry.QuickEntryFlag
import com.piecer.app.util.quickentry.QuickEntryHistorySuggestion
import com.piecer.app.util.quickentry.QuickEntryLearningManager
import com.piecer.app.util.quickentry.QuickEntryParseResult
import com.piecer.app.util.quickentry.QuickEntryPipeline
import com.piecer.app.util.quickentry.QuickEntryPreviewPolicy
import com.piecer.app.util.quickentry.QuickEntrySuggestionMatcher
import com.piecer.app.util.quickentry.VoiceTranscriptSelector
import com.piecer.app.util.quickentry.WalletCandidate
import com.piecer.app.util.validateTransactionInput
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@Immutable
data class QuickEntryPreviewItem(
    val id: Long,
    val amount: Long,
    val type: TransactionType,
    val categoryId: Long?,
    val predictedCategoryId: Long?,
    val categoryCandidates: List<CategoryCandidate>,
    val walletId: Long?,
    val toWalletId: Long?,
    val dateMillis: Long,
    val note: String,
    val flags: Set<QuickEntryFlag>,
    val isUnreadable: Boolean = false,
    val rawLine: String = ""
)

@Immutable
data class AddTransactionUiState(
    val editingId: Long? = null,
    val editingCreatedAt: Long? = null,
    val quickEntryText: String = "",
    val quickEntryCandidates: List<CategoryCandidate> = emptyList(),
    val quickEntryWalletCandidates: List<WalletCandidate> = emptyList(),
    val quickEntryReasons: List<String> = emptyList(),
    val quickEntrySuggestedAmount: Long? = null,
    val quickEntrySuggestedAmountReason: String? = null,
    val quickEntryDebtIntent: DebtIntent? = null,
    val quickEntryFlags: Set<QuickEntryFlag> = emptySet(),
    val quickEntryExtraEntries: List<ParsedEntry> = emptyList(),
    val quickEntrySuggestions: List<QuickEntryHistorySuggestion> = emptyList(),
    val quickEntryBatchTruncatedCount: Int = 0,
    val quickEntryParsedCount: Int = 0,
    val canOpenQuickEntryPreview: Boolean = false,
    val showQuickEntryPreview: Boolean = false,
    val previewEntries: List<QuickEntryPreviewItem> = emptyList(),
    val previewValidationError: Boolean = false,
    val voiceEntryEnabled: Boolean = true,
    val voiceInfoShown: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: Long = 0L,
    val selectedCategoryId: Long? = null,
    val selectedWalletId: Long? = null,
    val selectedToWalletId: Long? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val error: TransactionValidationError? = null,
    val isSaving: Boolean = false,
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val wallets: List<WalletEntity> = emptyList(),
    val pieces: List<PieceEntity> = emptyList(),
    val splitToPieces: Boolean = false,
    val pieceSplitPreview: List<PieceAllocationResult> = emptyList(),
    val makeRecurring: Boolean = false,
    val recurringInterval: RecurringInterval = RecurringInterval.MONTHLY
) {
    val activeCategories: List<CategoryEntity>
        get() = when (type) {
            TransactionType.EXPENSE -> expenseCategories
            TransactionType.INCOME -> incomeCategories
            TransactionType.TRANSFER -> emptyList()
        }
}

private data class FormDraft(
    val editingId: Long? = null,
    val editingCreatedAt: Long? = null,
    val quickEntryText: String = "",
    val quickEntryActive: Boolean = false,
    val predictedCategoryId: Long? = null,
    val quickEntryCandidates: List<CategoryCandidate> = emptyList(),
    val quickEntryWalletCandidates: List<WalletCandidate> = emptyList(),
    val quickEntryReasons: List<String> = emptyList(),
    val quickEntrySuggestedAmount: Long? = null,
    val quickEntrySuggestedAmountReason: String? = null,
    val quickEntryDebtIntent: DebtIntent? = null,
    val quickEntryFlags: Set<QuickEntryFlag> = emptySet(),
    val quickEntryExtraEntries: List<ParsedEntry> = emptyList(),
    val quickEntrySuggestions: List<QuickEntryHistorySuggestion> = emptyList(),
    val quickEntryBatchTruncatedCount: Int = 0,
    val lastParseResult: QuickEntryParseResult? = null,
    val showQuickEntryPreview: Boolean = false,
    val previewEntries: List<QuickEntryPreviewItem> = emptyList(),
    val previewValidationError: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: Long = 0L,
    val selectedCategoryId: Long? = null,
    val selectedWalletId: Long? = null,
    val selectedToWalletId: Long? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val error: TransactionValidationError? = null,
    val isSaving: Boolean = false,
    val splitToPiecesOverride: Boolean? = null,
    val makeRecurring: Boolean = false,
    val recurringInterval: RecurringInterval = RecurringInterval.MONTHLY
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
    private val pieceRepository: PieceRepository,
    private val recurringRepository: RecurringRepository,
    private val settingsRepository: SettingsRepository,
    private val budgetNotificationHelper: BudgetNotificationHelper,
    private val quickEntryLearningManager: QuickEntryLearningManager
) : ViewModel() {

    private val draft = MutableStateFlow(FormDraft())

    @Volatile
    private var latestSettings: AppSettings = AppSettings()

    private val _pendingSuccessPayload = MutableStateFlow<TransactionSuccessPayload?>(null)
    val pendingSuccessPayload: StateFlow<TransactionSuccessPayload?> = _pendingSuccessPayload.asStateFlow()
    private var activeCoordinator: UndoCommitCoordinator? = null
    private var quickEntryParseJob: Job? = null
    @Volatile
    private var warmedUp = false

    fun commitPendingConfirmation() {
        val coordinator = activeCoordinator ?: return
        val state = uiState.value
        val allCategories = state.expenseCategories + state.incomeCategories
        coordinator.tryCommit(
            onSaveLearning = { payloads ->
                viewModelScope.launch {
                    withContext(NonCancellable) {
                        for (p in payloads) {
                            quickEntryLearningManager.learnFromSave(
                                note = p.note,
                                chosenCategoryId = p.chosenCategoryId,
                                predictedCategoryId = p.predictedCategoryId,
                                categories = allCategories,
                                walletId = p.walletId,
                                wallets = state.wallets,
                                amount = p.amount
                            )
                        }
                    }
                }
            },
            onEvaluateBudgets = { hasExpense, nowMillis ->
                if (hasExpense) {
                    viewModelScope.launch {
                        withContext(NonCancellable) {
                            budgetNotificationHelper.evaluateCurrentMonthBudgets(nowMillis)
                        }
                    }
                }
            }
        )
    }

    fun undoPendingConfirmation(onUndone: () -> Unit) {
        val coordinator = activeCoordinator ?: return
        val handled = coordinator.tryUndo { commit ->
            viewModelScope.launch {
                withContext(NonCancellable) {
                    transactionRepository.undoSavedTransactions(
                        transactionIds = commit.savedTransactionIds,
                        recurringId = commit.savedRecurringId
                    )
                }
                _pendingSuccessPayload.value = null
                activeCoordinator = null
                onUndone()
            }
        }
        if (!handled) {
            _pendingSuccessPayload.value = null
            activeCoordinator = null
        }
    }

    fun clearPendingSuccessPayload() {
        _pendingSuccessPayload.value = null
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.settingsFlow.collect { latestSettings = it }
        }
    }

    /**
     * Menyiapkan kamus Ketik cepat dan indeks pembelajaran lebih awal saat app idle setelah splash.
     */
    fun warmUp() {
        if (warmedUp) return
        warmedUp = true
        viewModelScope.launch(Dispatchers.Default) {
            BrandDictionary.warmUp()
        }
        viewModelScope.launch(Dispatchers.IO) {
            quickEntryLearningManager.ensureInitialized()
        }
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        draft,
        categoryRepository.observeAll(),
        walletRepository.observeAll(),
        pieceRepository.observeAllPieces(),
        settingsRepository.settingsFlow
    ) { currentDraft, categories, wallets, pieces, settings ->
        val expenseCategories = categories.filter {
            it.type == CategoryType.EXPENSE && (!it.isArchived || it.id == currentDraft.selectedCategoryId)
        }
        val incomeCategories = categories.filter {
            it.type == CategoryType.INCOME && (!it.isArchived || it.id == currentDraft.selectedCategoryId)
        }

        val resolvedCategoryId = when (currentDraft.type) {
            TransactionType.EXPENSE -> currentDraft.selectedCategoryId
                ?.takeIf { id -> expenseCategories.any { it.id == id } }
                ?: if (currentDraft.quickEntryActive) null else expenseCategories.firstOrNull()?.id
            TransactionType.INCOME -> currentDraft.selectedCategoryId
                ?.takeIf { id -> incomeCategories.any { it.id == id } }
                ?: if (currentDraft.quickEntryActive) null else incomeCategories.firstOrNull()?.id
            TransactionType.TRANSFER -> null
        }

        val resolvedWalletId = currentDraft.selectedWalletId
            ?.takeIf { id -> wallets.any { it.id == id } }
            ?: if (currentDraft.quickEntryActive) null else wallets.firstOrNull()?.id

        val resolvedToWalletId = if (currentDraft.type == TransactionType.TRANSFER) {
            currentDraft.selectedToWalletId
                ?.takeIf { id -> wallets.any { it.id == id } }
                ?: if (currentDraft.quickEntryActive) null else wallets.firstOrNull { it.id != resolvedWalletId }?.id
        } else {
            null
        }

        val splitToPieces = currentDraft.splitToPiecesOverride ?: settings.piecesEnabled
        val splitPreview = if (currentDraft.type == TransactionType.INCOME && splitToPieces && pieces.isNotEmpty() && currentDraft.amount > 0L) {
            PieceCalculator.allocateIncomeToPieces(currentDraft.amount, pieces)
        } else {
            emptyList()
        }

        val lastResult = currentDraft.lastParseResult
        val canPreview = lastResult != null && QuickEntryPreviewPolicy.shouldShowPreview(lastResult)

        AddTransactionUiState(
            editingId = currentDraft.editingId,
            editingCreatedAt = currentDraft.editingCreatedAt,
            quickEntryText = currentDraft.quickEntryText,
            quickEntryCandidates = currentDraft.quickEntryCandidates,
            quickEntryWalletCandidates = currentDraft.quickEntryWalletCandidates,
            quickEntryReasons = currentDraft.quickEntryReasons,
            quickEntrySuggestedAmount = currentDraft.quickEntrySuggestedAmount,
            quickEntrySuggestedAmountReason = currentDraft.quickEntrySuggestedAmountReason,
            quickEntryDebtIntent = currentDraft.quickEntryDebtIntent,
            quickEntryFlags = currentDraft.quickEntryFlags,
            quickEntryExtraEntries = currentDraft.quickEntryExtraEntries,
            quickEntrySuggestions = currentDraft.quickEntrySuggestions,
            quickEntryBatchTruncatedCount = currentDraft.quickEntryBatchTruncatedCount,
            quickEntryParsedCount = lastResult?.entries?.size ?: 0,
            canOpenQuickEntryPreview = canPreview,
            showQuickEntryPreview = currentDraft.showQuickEntryPreview,
            previewEntries = currentDraft.previewEntries,
            previewValidationError = currentDraft.previewValidationError,
            voiceEntryEnabled = settings.voiceEntryEnabled,
            voiceInfoShown = settings.voiceInfoShown,
            type = currentDraft.type,
            amount = currentDraft.amount,
            selectedCategoryId = resolvedCategoryId,
            selectedWalletId = resolvedWalletId,
            selectedToWalletId = resolvedToWalletId,
            dateMillis = currentDraft.dateMillis,
            note = currentDraft.note,
            error = currentDraft.error,
            isSaving = currentDraft.isSaving,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            wallets = wallets,
            pieces = pieces,
            splitToPieces = splitToPieces,
            pieceSplitPreview = splitPreview,
            makeRecurring = currentDraft.makeRecurring,
            recurringInterval = currentDraft.recurringInterval
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AddTransactionUiState()
        )

    fun startNew(initialType: TransactionType = TransactionType.EXPENSE) {
        draft.value = FormDraft(
            type = initialType,
            dateMillis = System.currentTimeMillis()
        )
    }

    fun startEdit(transactionId: Long) {
        viewModelScope.launch {
            val tx = transactionRepository.observeById(transactionId).firstOrNull() ?: return@launch
            val hasAllocations = pieceRepository.observeAllAllocations().first()
                .any { it.transactionId == tx.id }
            draft.value = FormDraft(
                editingId = tx.id,
                editingCreatedAt = tx.createdAt,
                type = tx.type,
                amount = tx.amount,
                selectedCategoryId = tx.categoryId,
                selectedWalletId = tx.walletId,
                selectedToWalletId = tx.toWalletId,
                dateMillis = tx.date,
                note = tx.note,
                error = null,
                isSaving = false,
                splitToPiecesOverride = if (tx.type == TransactionType.INCOME) hasAllocations else null
            )
        }
    }

    fun onQuickEntryChange(text: String) {
        quickEntryParseJob?.cancel()
        if (text.isBlank()) {
            draft.update {
                it.copy(
                    quickEntryText = text,
                    quickEntryActive = false,
                    predictedCategoryId = null,
                    quickEntryCandidates = emptyList(),
                    quickEntryWalletCandidates = emptyList(),
                    quickEntryReasons = emptyList(),
                    quickEntrySuggestedAmount = null,
                    quickEntrySuggestedAmountReason = null,
                    quickEntryDebtIntent = null,
                    quickEntryFlags = emptySet(),
                    quickEntryExtraEntries = emptyList(),
                    quickEntrySuggestions = emptyList(),
                    quickEntryBatchTruncatedCount = 0,
                    lastParseResult = null,
                    showQuickEntryPreview = false,
                    previewEntries = emptyList(),
                    previewValidationError = false
                )
            }
            return
        }
        draft.update { it.copy(quickEntryText = text) }
        val state = uiState.value
        val context = buildQuickEntryContext(state)
        val fallbackWalletId = state.wallets.firstOrNull()?.id
        quickEntryParseJob = viewModelScope.launch {
            if (QuickEntryBatchSplitter.shouldTreatAsBatch(text)) {
                val (batch, previewItems) = withContext(Dispatchers.Default) {
                    val parsedBatch = QuickEntryBatchSplitter.parseBatch(
                        text,
                        context,
                        QuickEntryBatchSplitter.MAX_BATCH_ENTRIES
                    )
                    parsedBatch to buildBatchPreviewItems(parsedBatch.items, fallbackWalletId)
                }
                draft.update {
                    it.copy(
                        quickEntryText = text,
                        quickEntryActive = true,
                        quickEntrySuggestions = emptyList(),
                        quickEntryBatchTruncatedCount = batch.truncatedCount,
                        quickEntryDebtIntent = null,
                        showQuickEntryPreview = previewItems.isNotEmpty(),
                        previewEntries = previewItems,
                        previewValidationError = false
                    )
                }
                return@launch
            }
            val parseResult = withContext(Dispatchers.Default) {
                BrandDictionary.warmUp()
                QuickEntryPipeline.parse(input = text, context = context)
            }
            applyQuickEntryParseResult(text, parseResult, openPreviewIfNeeded = false)
        }
    }

    fun onVoiceCandidates(candidates: List<String>, onNoResult: () -> Unit) {
        val state = uiState.value
        val selection = VoiceTranscriptSelector.selectBest(
            candidates = candidates,
            context = buildQuickEntryContext(state)
        )
        if (selection == null) {
            onNoResult()
            return
        }
        applyQuickEntryParseResult(
            text = selection.transcript,
            parseResult = selection.parseResult,
            openPreviewIfNeeded = true
        )
    }

    fun markVoiceInfoShown() {
        viewModelScope.launch {
            settingsRepository.setVoiceInfoShown(true)
        }
    }

    fun openQuickEntryPreviewIfNeeded() {
        val result = draft.value.lastParseResult ?: return
        if (!QuickEntryPreviewPolicy.shouldShowPreview(result)) return
        val state = uiState.value
        val items = buildPreviewItems(result.entries, state.wallets.firstOrNull()?.id)
        if (items.isEmpty()) return
        draft.update {
            it.copy(
                showQuickEntryPreview = true,
                previewEntries = items,
                previewValidationError = false
            )
        }
    }

    fun dismissQuickEntryPreview() {
        draft.update {
            it.copy(
                showQuickEntryPreview = false,
                previewValidationError = false
            )
        }
    }

    fun updatePreviewAmount(itemId: Long, amount: Long) {
        updatePreviewItem(itemId) { item ->
            val updatedFlags = item.flags.toMutableSet()
            if (amount > 0L) updatedFlags.remove(QuickEntryFlag.NO_AMOUNT)
            if (item.type == TransactionType.EXPENSE && amount > 1_000_000_000L) {
                updatedFlags.add(QuickEntryFlag.LARGE_AMOUNT)
            } else {
                updatedFlags.remove(QuickEntryFlag.LARGE_AMOUNT)
            }
            item.copy(amount = amount.coerceAtLeast(0L), flags = updatedFlags)
        }
    }

    fun convertPreviewAmbiguousMToBillion(itemId: Long) {
        updatePreviewItem(itemId) { item ->
            val multiplied = if (item.amount > 0L && item.amount <= Long.MAX_VALUE / 1_000L) {
                item.amount * 1_000L
            } else {
                item.amount
            }
            val updatedFlags = item.flags.toMutableSet().apply {
                remove(QuickEntryFlag.AMBIGUOUS_M)
                if (item.type == TransactionType.EXPENSE && multiplied > 1_000_000_000L) {
                    add(QuickEntryFlag.LARGE_AMOUNT)
                }
            }
            item.copy(amount = multiplied, flags = updatedFlags)
        }
    }

    fun updatePreviewType(itemId: Long, type: TransactionType) {
        val state = uiState.value
        val categoriesForType = when (type) {
            TransactionType.EXPENSE -> state.expenseCategories
            TransactionType.INCOME -> state.incomeCategories
            TransactionType.TRANSFER -> emptyList()
        }
        updatePreviewItem(itemId) { item ->
            val nextCategoryId = if (type == TransactionType.TRANSFER) {
                null
            } else {
                item.categoryId?.takeIf { id -> categoriesForType.any { it.id == id } }
            }
            val nextToWalletId = if (type == TransactionType.TRANSFER) {
                item.toWalletId ?: state.wallets.firstOrNull { it.id != item.walletId }?.id
            } else {
                null
            }
            val updatedFlags = item.flags.toMutableSet().apply {
                if (type == TransactionType.TRANSFER || nextCategoryId != null) {
                    remove(QuickEntryFlag.NO_CATEGORY)
                } else {
                    add(QuickEntryFlag.NO_CATEGORY)
                }
                if (type == TransactionType.EXPENSE && item.amount > 1_000_000_000L) {
                    add(QuickEntryFlag.LARGE_AMOUNT)
                } else {
                    remove(QuickEntryFlag.LARGE_AMOUNT)
                }
            }
            item.copy(
                type = type,
                categoryId = nextCategoryId,
                toWalletId = nextToWalletId,
                flags = updatedFlags
            )
        }
    }

    fun updatePreviewCategory(itemId: Long, categoryId: Long) {
        updatePreviewItem(itemId) { item ->
            item.copy(
                categoryId = categoryId,
                flags = item.flags - QuickEntryFlag.NO_CATEGORY
            )
        }
    }

    fun updatePreviewWallet(itemId: Long, walletId: Long) {
        updatePreviewItem(itemId) { item ->
            item.copy(walletId = walletId)
        }
    }

    fun updatePreviewToWallet(itemId: Long, toWalletId: Long) {
        updatePreviewItem(itemId) { item ->
            item.copy(toWalletId = toWalletId)
        }
    }

    fun updatePreviewDate(itemId: Long, dateMillis: Long) {
        updatePreviewItem(itemId) { item ->
            item.copy(dateMillis = dateMillis)
        }
    }

    fun updatePreviewNote(itemId: Long, note: String) {
        updatePreviewItem(itemId) { item ->
            item.copy(note = note)
        }
    }

    fun updatePreviewRawLine(itemId: Long, rawLine: String) {
        val state = uiState.value
        val context = buildQuickEntryContext(state)
        val parsed = QuickEntryPipeline.parse(rawLine, context).entries.firstOrNull()
        val now = System.currentTimeMillis()
        val fallbackWalletId = state.wallets.firstOrNull()?.id
        updatePreviewItem(itemId) { item ->
            val validAmount = parsed?.amount?.takeIf { it > 0L }
            if (parsed != null && validAmount != null) {
                item.copy(
                    amount = validAmount,
                    type = parsed.type,
                    categoryId = parsed.categoryId,
                    predictedCategoryId = parsed.categoryId,
                    categoryCandidates = parsed.categoryCandidates.take(3),
                    walletId = parsed.walletId ?: item.walletId ?: fallbackWalletId,
                    toWalletId = parsed.toWalletId,
                    dateMillis = parsed.dateMillis ?: item.dateMillis.takeIf { it > 0L } ?: now,
                    note = parsed.note,
                    flags = parsed.flags,
                    isUnreadable = false,
                    rawLine = rawLine
                )
            } else {
                item.copy(
                    rawLine = rawLine,
                    isUnreadable = true
                )
            }
        }
    }

    fun removePreviewEntry(itemId: Long) {
        draft.update { current ->
            val remaining = current.previewEntries.filterNot { it.id == itemId }
            current.copy(
                previewEntries = remaining,
                showQuickEntryPreview = remaining.isNotEmpty() && current.showQuickEntryPreview,
                previewValidationError = false
            )
        }
    }

    fun saveAllPreviewEntries(onSaved: (TransactionSuccessPayload?) -> Unit) {
        val state = uiState.value
        if (state.isSaving) return
        val items = state.previewEntries
        if (items.isEmpty()) {
            dismissQuickEntryPreview()
            return
        }

        val hasInvalid = items.any { item ->
            item.isUnreadable ||
                validateTransactionInput(
                    type = item.type,
                    amount = item.amount,
                    categoryId = item.categoryId,
                    walletId = item.walletId,
                    toWalletId = item.toWalletId
                ) != null
        }
        if (hasInvalid) {
            draft.update { it.copy(previewValidationError = true) }
            return
        }

        draft.update { it.copy(isSaving = true, previewValidationError = false) }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val allCategories = state.expenseCategories + state.incomeCategories
            val catsById = allCategories.associateBy { it.id }
            val walletsById = state.wallets.associateBy { it.id }
            var hasExpense = false
            val savedIds = ArrayList<Long>(items.size)
            val learningPayloads = ArrayList<PendingLearningPayload>(items.size)
            val batchItems = ArrayList<SuccessBatchItem>(items.size)

            for (item in items) {
                val walletId = item.walletId ?: continue
                if (item.type == TransactionType.EXPENSE) hasExpense = true
                val insertedId = transactionRepository.insert(
                    TransactionEntity(
                        id = 0L,
                        amount = item.amount,
                        type = item.type,
                        categoryId = if (item.type == TransactionType.TRANSFER) null else item.categoryId,
                        walletId = walletId,
                        toWalletId = if (item.type == TransactionType.TRANSFER) item.toWalletId else null,
                        date = item.dateMillis,
                        note = item.note.trim(),
                        createdAt = now
                    )
                )
                savedIds.add(insertedId)
                val catId = if (item.type == TransactionType.TRANSFER) null else item.categoryId
                learningPayloads.add(
                        PendingLearningPayload(
                            note = item.note,
                            chosenCategoryId = catId,
                            predictedCategoryId = item.predictedCategoryId,
                            walletId = walletId,
                            amount = item.amount
                        )
                )
                batchItems.add(
                    SuccessBatchItem(
                        type = item.type,
                        amount = item.amount,
                        categoryName = catId?.let { catsById[it]?.name },
                        walletName = walletsById[walletId]?.name.orEmpty(),
                        toWalletName = item.toWalletId?.let { walletsById[it]?.name },
                        note = item.note.trim()
                    )
                )
            }

            val behavior = resolveConfirmationBehavior(
                mode = latestSettings.confirmationScreenMode,
                isEditing = false
            )
            val commitData = PendingConfirmationCommit(
                savedTransactionIds = savedIds,
                savedRecurringId = null,
                hasExpense = hasExpense,
                nowMillis = now,
                learningPayloads = learningPayloads
            )

            val payload: TransactionSuccessPayload? = if (behavior == ConfirmationBehavior.SNACKBAR) {
                for (p in learningPayloads) {
                    quickEntryLearningManager.learnFromSave(
                        note = p.note,
                        chosenCategoryId = p.chosenCategoryId,
                        predictedCategoryId = p.predictedCategoryId,
                        categories = allCategories,
                        walletId = p.walletId,
                        wallets = state.wallets,
                        amount = p.amount
                    )
                }
                if (hasExpense) {
                    budgetNotificationHelper.evaluateCurrentMonthBudgets(now)
                }
                null
            } else if (items.size == 1) {
                val single = items.first()
                val wId = single.walletId ?: 0L
                val balanceAfter = walletRepository.observeWalletWithBalance(wId).first()?.currentBalance ?: 0L
                val toBalanceAfter = single.toWalletId?.let { toId ->
                    walletRepository.observeWalletWithBalance(toId).first()?.currentBalance
                }
                val delta = when (single.type) {
                    TransactionType.EXPENSE -> -single.amount
                    TransactionType.INCOME -> single.amount
                    TransactionType.TRANSFER -> single.amount
                }
                TransactionSuccessPayload.Single(
                    type = single.type,
                    amount = single.amount,
                    categoryName = if (single.type == TransactionType.TRANSFER) null else single.categoryId?.let { catsById[it]?.name },
                    walletName = walletsById[wId]?.name.orEmpty(),
                    toWalletName = single.toWalletId?.let { walletsById[it]?.name },
                    walletBalanceAfter = balanceAfter,
                    toWalletBalanceAfter = toBalanceAfter,
                    walletBalanceDelta = delta,
                    dateMillis = single.dateMillis,
                    note = single.note.trim(),
                    pieceAllocationsCount = 0,
                    commit = commitData
                )
            } else {
                TransactionSuccessPayload.Batch(
                    summary = summarizeBatchItems(batchItems),
                    primaryType = items.first().type,
                    commit = commitData
                )
            }

            if (payload != null) {
                activeCoordinator = UndoCommitCoordinator(payload.commit)
                _pendingSuccessPayload.value = payload
            }

            draft.update {
                it.copy(
                    isSaving = false,
                    showQuickEntryPreview = false,
                    previewEntries = emptyList(),
                    previewValidationError = false
                )
            }
            onSaved(payload)
        }
    }

    private fun updatePreviewItem(
        itemId: Long,
        transform: (QuickEntryPreviewItem) -> QuickEntryPreviewItem
    ) {
        draft.update { current ->
            current.copy(
                previewEntries = current.previewEntries.map { item ->
                    if (item.id == itemId) transform(item) else item
                },
                previewValidationError = false
            )
        }
    }

    private fun buildQuickEntryContext(state: AddTransactionUiState): QuickEntryContext {
        val allCategories = state.expenseCategories + state.incomeCategories
        val settings = latestSettings
        return QuickEntryContext(
            categories = allCategories,
            wallets = state.wallets,
            lastUsedWalletId = settings.lastUsedWalletId,
            userCorrections = settings.quickEntryCorrections,
            historyKeywordMap = quickEntryLearningManager.historyKeywordMap,
            walletCorrections = settings.quickEntryWalletPrefs,
            historyWalletMap = quickEntryLearningManager.historyWalletMap,
            learnedAmountMap = settings.quickEntryAmountPrefs,
            historyAmountMap = quickEntryLearningManager.historyAmountMap,
            learningEnabled = settings.quickEntryLearningEnabled
        )
    }

    private fun parseQuickEntry(text: String, state: AddTransactionUiState): QuickEntryParseResult {
        return QuickEntryPipeline.parse(
            input = text,
            context = buildQuickEntryContext(state)
        )
    }

    fun applyQuickEntrySuggestion(suggestion: QuickEntryHistorySuggestion) {
        val state = uiState.value
        val parseResult = parseQuickEntry(suggestion.quickText, state)
        val parsed = parseResult.entries.firstOrNull()
        draft.update {
            it.copy(
                quickEntryText = suggestion.quickText,
                quickEntryActive = true,
                predictedCategoryId = suggestion.categoryId ?: parsed?.categoryId,
                quickEntryCandidates = parsed?.categoryCandidates ?: emptyList(),
                quickEntryWalletCandidates = parsed?.walletCandidates ?: emptyList(),
                quickEntryReasons = parsed?.reasons ?: emptyList(),
                quickEntrySuggestedAmount = null,
                quickEntrySuggestedAmountReason = null,
                quickEntryDebtIntent = null,
                quickEntryFlags = emptySet(),
                quickEntryExtraEntries = emptyList(),
                quickEntrySuggestions = emptyList(),
                quickEntryBatchTruncatedCount = 0,
                lastParseResult = parseResult,
                showQuickEntryPreview = false,
                previewEntries = emptyList(),
                previewValidationError = false,
                type = suggestion.type,
                amount = suggestion.amount,
                selectedCategoryId = suggestion.categoryId ?: parsed?.categoryId,
                selectedWalletId = suggestion.walletId ?: parsed?.walletId ?: it.selectedWalletId,
                selectedToWalletId = null,
                note = suggestion.note,
                error = null
            )
        }
    }

    fun applyQuickEntrySuggestedAmount() {
        val suggested = draft.value.quickEntrySuggestedAmount ?: return
        draft.update {
            it.copy(
                amount = suggested,
                quickEntryFlags = it.quickEntryFlags - QuickEntryFlag.NO_AMOUNT,
                error = null
            )
        }
    }

    fun onAmountChange(amount: Long) {
        val sanitized = amount.coerceAtLeast(0L)
        draft.update {
            it.copy(
                amount = sanitized,
                quickEntryFlags = if (sanitized > 0L) it.quickEntryFlags - QuickEntryFlag.NO_AMOUNT else it.quickEntryFlags,
                error = null
            )
        }
    }

    private fun applyQuickEntryParseResult(
        text: String,
        parseResult: QuickEntryParseResult,
        openPreviewIfNeeded: Boolean
    ) {
        val debtIntent = parseResult.debtIntent
        if (debtIntent != null) {
            draft.update {
                it.copy(
                    quickEntryText = text,
                    quickEntryActive = false,
                    predictedCategoryId = null,
                    quickEntryCandidates = emptyList(),
                    quickEntryWalletCandidates = emptyList(),
                    quickEntryReasons = debtIntent.reasons,
                    quickEntrySuggestedAmount = null,
                    quickEntrySuggestedAmountReason = null,
                    quickEntryDebtIntent = debtIntent,
                    quickEntryFlags = emptySet(),
                    quickEntryExtraEntries = emptyList(),
                    lastParseResult = parseResult,
                    showQuickEntryPreview = false,
                    previewEntries = emptyList()
                )
            }
            return
        }
        val parsed = parseResult.entries.firstOrNull()
        if (parsed == null) {
            draft.update {
                it.copy(
                    quickEntryText = text,
                    quickEntryReasons = emptyList(),
                    quickEntrySuggestedAmount = null,
                    quickEntrySuggestedAmountReason = null,
                    quickEntryDebtIntent = null,
                    quickEntryWalletCandidates = emptyList(),
                    lastParseResult = parseResult,
                    showQuickEntryPreview = false,
                    previewEntries = emptyList()
                )
            }
            return
        }
        val state = uiState.value
        val extraEntries = if (parseResult.entries.size > 1) parseResult.entries.drop(1) else emptyList()
        val shouldPreview = openPreviewIfNeeded && QuickEntryPreviewPolicy.shouldShowPreview(parseResult)
        val previewItems = if (shouldPreview) {
            buildPreviewItems(parseResult.entries, state.wallets.firstOrNull()?.id)
        } else {
            emptyList()
        }
        val suggestions = if (latestSettings.quickEntryLearningEnabled) {
            QuickEntrySuggestionMatcher.match(
                query = text,
                suggestions = quickEntryLearningManager.historySuggestions
            )
        } else {
            emptyList()
        }
        draft.update {
            it.copy(
                quickEntryText = text,
                quickEntryActive = true,
                predictedCategoryId = parsed.categoryId,
                quickEntryCandidates = parsed.categoryCandidates,
                quickEntryWalletCandidates = parsed.walletCandidates,
                quickEntryReasons = parsed.reasons,
                quickEntrySuggestedAmount = parsed.suggestedAmount,
                quickEntrySuggestedAmountReason = parsed.suggestedAmountReason,
                quickEntryDebtIntent = null,
                quickEntryFlags = parsed.flags,
                quickEntryExtraEntries = extraEntries,
                quickEntrySuggestions = suggestions,
                quickEntryBatchTruncatedCount = 0,
                lastParseResult = parseResult,
                showQuickEntryPreview = shouldPreview,
                previewEntries = previewItems,
                previewValidationError = false,
                type = parsed.type,
                amount = parsed.amount ?: 0L,
                selectedCategoryId = parsed.categoryId,
                selectedWalletId = parsed.walletId,
                selectedToWalletId = parsed.toWalletId,
                dateMillis = parsed.dateMillis ?: it.dateMillis,
                note = parsed.note,
                error = null
            )
        }
    }

    private fun buildBatchPreviewItems(
        batchLines: List<QuickEntryBatchLine>,
        fallbackWalletId: Long?
    ): List<QuickEntryPreviewItem> {
        val now = System.currentTimeMillis()
        return batchLines.mapIndexed { index, line ->
            val entry = line.parsedEntry
            if (line.isUnreadable || entry == null) {
                QuickEntryPreviewItem(
                    id = index.toLong() + 1L,
                    amount = 0L,
                    type = TransactionType.EXPENSE,
                    categoryId = null,
                    predictedCategoryId = null,
                    categoryCandidates = emptyList(),
                    walletId = fallbackWalletId,
                    toWalletId = null,
                    dateMillis = now,
                    note = "",
                    flags = setOf(QuickEntryFlag.NO_AMOUNT),
                    isUnreadable = true,
                    rawLine = line.rawLine
                )
            } else {
                QuickEntryPreviewItem(
                    id = index.toLong() + 1L,
                    amount = entry.amount ?: 0L,
                    type = entry.type,
                    categoryId = entry.categoryId,
                    predictedCategoryId = entry.categoryId,
                    categoryCandidates = entry.categoryCandidates.take(3),
                    walletId = entry.walletId ?: fallbackWalletId,
                    toWalletId = entry.toWalletId,
                    dateMillis = entry.dateMillis ?: now,
                    note = entry.note,
                    flags = entry.flags,
                    isUnreadable = false,
                    rawLine = line.rawLine
                )
            }
        }
    }

    private fun buildPreviewItems(
        entries: List<ParsedEntry>,
        fallbackWalletId: Long?
    ): List<QuickEntryPreviewItem> {
        val now = System.currentTimeMillis()
        return entries.mapIndexed { index, entry ->
            QuickEntryPreviewItem(
                id = index.toLong() + 1L,
                amount = entry.amount ?: 0L,
                type = entry.type,
                categoryId = entry.categoryId,
                predictedCategoryId = entry.categoryId,
                categoryCandidates = entry.categoryCandidates.take(3),
                walletId = entry.walletId ?: fallbackWalletId,
                toWalletId = entry.toWalletId,
                dateMillis = entry.dateMillis ?: now,
                note = entry.note,
                flags = entry.flags
            )
        }
    }

    fun onSplitToPiecesChange(enabled: Boolean) {
        draft.update { it.copy(splitToPiecesOverride = enabled) }
    }

    fun onMakeRecurringChange(enabled: Boolean) {
        draft.update { it.copy(makeRecurring = enabled) }
    }

    fun onRecurringIntervalSelect(interval: RecurringInterval) {
        draft.update { it.copy(recurringInterval = interval) }
    }

    fun onTypeChange(type: TransactionType) {
        draft.update {
            it.copy(
                type = type,
                selectedCategoryId = null,
                error = null
            )
        }
    }

    fun onDigitClick(digit: Int) {
        draft.update {
            it.copy(
                amount = KeypadUtils.appendDigit(it.amount, digit),
                error = null
            )
        }
    }

    fun onTripleZeroClick() {
        draft.update {
            it.copy(
                amount = KeypadUtils.appendTripleZero(it.amount),
                error = null
            )
        }
    }

    fun onBackspaceClick() {
        draft.update {
            it.copy(
                amount = KeypadUtils.backspace(it.amount),
                error = null
            )
        }
    }

    fun onCategorySelect(categoryId: Long) {
        draft.update { it.copy(selectedCategoryId = categoryId, error = null) }
    }

    fun onWalletSelect(walletId: Long) {
        draft.update { it.copy(selectedWalletId = walletId, error = null) }
    }

    fun onToWalletSelect(walletId: Long) {
        draft.update { it.copy(selectedToWalletId = walletId, error = null) }
    }

    fun onDateSelect(dateMillis: Long) {
        draft.update { it.copy(dateMillis = dateMillis, error = null) }
    }

    fun onNoteChange(note: String) {
        draft.update { it.copy(note = note) }
    }

    fun save(onSaved: (TransactionSuccessPayload?) -> Unit) {
        val state = uiState.value
        if (state.isSaving) return

        val validationError = validateTransactionInput(
            type = state.type,
            amount = state.amount,
            categoryId = state.selectedCategoryId,
            walletId = state.selectedWalletId,
            toWalletId = state.selectedToWalletId
        )
        if (validationError != null) {
            draft.update { it.copy(error = validationError) }
            return
        }

        val walletId = state.selectedWalletId ?: return
        val isEditing = state.editingId != null
        draft.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val allCategories = state.expenseCategories + state.incomeCategories
            val catsById = allCategories.associateBy { it.id }
            val walletsById = state.wallets.associateBy { it.id }

            val entity = TransactionEntity(
                id = state.editingId ?: 0L,
                amount = state.amount,
                type = state.type,
                categoryId = if (state.type == TransactionType.TRANSFER) null else state.selectedCategoryId,
                walletId = walletId,
                toWalletId = if (state.type == TransactionType.TRANSFER) state.selectedToWalletId else null,
                date = state.dateMillis,
                note = state.note.trim(),
                createdAt = state.editingCreatedAt ?: now
            )
            val savedId = if (isEditing) {
                transactionRepository.update(entity)
                state.editingId!!
            } else {
                transactionRepository.insert(entity)
            }

            var pieceAllocationsCount = 0
            if (entity.type == TransactionType.INCOME && state.splitToPieces && state.pieces.isNotEmpty()) {
                val allocations = PieceCalculator.allocateIncomeToPieces(entity.amount, state.pieces)
                    .map { alloc ->
                        PieceAllocationEntity(
                            pieceId = alloc.pieceId,
                            transactionId = savedId,
                            amount = alloc.amount,
                            createdAt = now
                        )
                    }
                pieceAllocationsCount = allocations.size
                pieceRepository.saveAllocationsForTransaction(savedId, allocations)
            } else if (isEditing) {
                pieceRepository.deleteAllocationsForTransaction(savedId)
            }

            var savedRecurringId: Long? = null
            if (!isEditing && state.makeRecurring) {
                val zone = ZoneId.systemDefault()
                val txDate = Instant.ofEpochMilli(entity.date).atZone(zone).toLocalDate()
                val nextDue = RecurringCalculator.calculateNextDueDate(
                    currentDueMillis = entity.date,
                    interval = state.recurringInterval,
                    dayOfMonth = if (state.recurringInterval == RecurringInterval.MONTHLY) txDate.dayOfMonth else null,
                    dayOfWeek = if (state.recurringInterval == RecurringInterval.WEEKLY) txDate.dayOfWeek.value else null,
                    zoneId = zone
                )
                savedRecurringId = recurringRepository.insert(
                    RecurringEntity(
                        type = entity.type,
                        amount = entity.amount,
                        categoryId = entity.categoryId,
                        walletId = entity.walletId,
                        toWalletId = entity.toWalletId,
                        note = entity.note,
                        interval = state.recurringInterval,
                        dayOfMonth = if (state.recurringInterval == RecurringInterval.MONTHLY) txDate.dayOfMonth else null,
                        dayOfWeek = if (state.recurringInterval == RecurringInterval.WEEKLY) txDate.dayOfWeek.value else null,
                        nextDueDate = nextDue,
                        isActive = true,
                        remindDaysBefore = 1,
                        createdAt = now
                    )
                )
            }

            val savedIds = mutableListOf(savedId)
            val batchItems = mutableListOf(
                SuccessBatchItem(
                    type = entity.type,
                    amount = entity.amount,
                    categoryName = entity.categoryId?.let { catsById[it]?.name },
                    walletName = walletsById[entity.walletId]?.name.orEmpty(),
                    toWalletName = entity.toWalletId?.let { walletsById[it]?.name },
                    note = entity.note
                )
            )
            var hasExpense = entity.type == TransactionType.EXPENSE

            // Simpan entri tambahan jika Ketik cepat mendeteksi lebih dari satu transaksi
            if (!isEditing && state.quickEntryExtraEntries.isNotEmpty()) {
                for (extra in state.quickEntryExtraEntries) {
                    val extraAmount = extra.amount ?: continue
                    val extraWalletId = extra.walletId ?: walletId
                    if (extraAmount <= 0L) continue
                    if (extra.type == TransactionType.EXPENSE) hasExpense = true
                    val extraCatId = if (extra.type == TransactionType.TRANSFER) null else extra.categoryId
                    val extraNote = extra.note.trim()
                    val extraId = transactionRepository.insert(
                        TransactionEntity(
                            id = 0L,
                            amount = extraAmount,
                            type = extra.type,
                            categoryId = extraCatId,
                            walletId = extraWalletId,
                            toWalletId = if (extra.type == TransactionType.TRANSFER) extra.toWalletId else null,
                            date = extra.dateMillis ?: entity.date,
                            note = extraNote,
                            createdAt = now
                        )
                    )
                    savedIds.add(extraId)
                    batchItems.add(
                        SuccessBatchItem(
                            type = extra.type,
                            amount = extraAmount,
                            categoryName = extraCatId?.let { catsById[it]?.name },
                            walletName = walletsById[extraWalletId]?.name.orEmpty(),
                            toWalletName = extra.toWalletId?.let { walletsById[it]?.name },
                            note = extraNote
                        )
                    )
                }
            }

            val learningPayload = PendingLearningPayload(
                note = entity.note,
                chosenCategoryId = entity.categoryId,
                predictedCategoryId = draft.value.predictedCategoryId,
                walletId = entity.walletId,
                amount = entity.amount
            )

            val behavior = resolveConfirmationBehavior(
                mode = latestSettings.confirmationScreenMode,
                isEditing = isEditing
            )

            val payload: TransactionSuccessPayload? = if (behavior == ConfirmationBehavior.SNACKBAR) {
                if (hasExpense) {
                    budgetNotificationHelper.evaluateCurrentMonthBudgets(now)
                }
                quickEntryLearningManager.learnFromSave(
                    note = learningPayload.note,
                    chosenCategoryId = learningPayload.chosenCategoryId,
                    predictedCategoryId = learningPayload.predictedCategoryId,
                    categories = allCategories,
                    walletId = learningPayload.walletId,
                    wallets = state.wallets,
                    amount = learningPayload.amount
                )
                null
            } else {
                val commitData = PendingConfirmationCommit(
                    savedTransactionIds = savedIds,
                    savedRecurringId = savedRecurringId,
                    hasExpense = hasExpense,
                    nowMillis = now,
                    learningPayloads = listOf(learningPayload)
                )
                if (batchItems.size > 1) {
                    TransactionSuccessPayload.Batch(
                        summary = summarizeBatchItems(batchItems),
                        primaryType = entity.type,
                        commit = commitData
                    )
                } else {
                    val balanceAfter = walletRepository.observeWalletWithBalance(entity.walletId).first()?.currentBalance ?: 0L
                    val toBalanceAfter = entity.toWalletId?.let { toId ->
                        walletRepository.observeWalletWithBalance(toId).first()?.currentBalance
                    }
                    val delta = when (entity.type) {
                        TransactionType.EXPENSE -> -entity.amount
                        TransactionType.INCOME -> entity.amount
                        TransactionType.TRANSFER -> entity.amount
                    }
                    TransactionSuccessPayload.Single(
                        type = entity.type,
                        amount = entity.amount,
                        categoryName = entity.categoryId?.let { catsById[it]?.name },
                        walletName = walletsById[entity.walletId]?.name.orEmpty(),
                        toWalletName = entity.toWalletId?.let { walletsById[it]?.name },
                        walletBalanceAfter = balanceAfter,
                        toWalletBalanceAfter = toBalanceAfter,
                        walletBalanceDelta = delta,
                        dateMillis = entity.date,
                        note = entity.note,
                        pieceAllocationsCount = pieceAllocationsCount,
                        commit = commitData
                    )
                }
            }

            if (payload != null) {
                activeCoordinator = UndoCommitCoordinator(payload.commit)
                _pendingSuccessPayload.value = payload
            }

            draft.update { it.copy(isSaving = false) }
            onSaved(payload)
        }
    }
}
