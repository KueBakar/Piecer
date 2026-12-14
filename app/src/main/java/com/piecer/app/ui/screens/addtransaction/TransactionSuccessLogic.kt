package com.piecer.app.ui.screens.addtransaction

import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.preferences.ConfirmationAutoCloseDuration
import com.piecer.app.data.preferences.ConfirmationScreenMode
import com.piecer.app.ui.navigation.PiecerRoutes
import com.piecer.app.util.formatRupiah

object TransactionSuccessTiming {
    const val ORCHESTRATION_DURATION_MS = 1_600
    const val COUNT_UP_START_MS = 350f
    const val COUNT_UP_DURATION_MS = 700f
    const val HAPTIC_TRIGGER_MS = 550f
    const val AUTO_CLOSE_DURATION_MS = 30_000L
    const val UNDO_DURATION_MS = 8_000L
    const val COMPACT_BAR_DURATION_MS = 1_200L
    const val MAX_BATCH_PREVIEW_ITEMS = 4
}

/**
 * Status murni layar konfirmasi sukses:
 * - Menampilkan (SHOWING): konten tampil, penghitung auto-tutup berjalan.
 * - Dijeda (PAUSED): konten tetap tampil (alpha tidak pernah 0), penghitung auto-tutup dijeda.
 * - Menutup (CLOSING): sedang memicu penutupan (animasi keluar / navigasi balik sekali).
 * - Tertutup (CLOSED): status akhir, semua event lanjutan diabaikan.
 */
enum class TransactionSuccessPhase {
    SHOWING,
    PAUSED,
    CLOSING,
    CLOSED
}

enum class TransactionSuccessEvent {
    PRESS,
    RELEASE,
    TAP,
    TIMEOUT,
    CANCEL,
    DONE,
    CLOSE_COMPLETE
}

data class TransactionSuccessState(
    val phase: TransactionSuccessPhase = TransactionSuccessPhase.SHOWING,
    val entranceStarted: Boolean = false,
    val entranceCompleted: Boolean = false,
    val isPressed: Boolean = false,
    val isBackgrounded: Boolean = false,
    val elapsedAutoCloseMs: Long = 0L
) {
    /** Konten tidak boleh beralpha 0 selama status bukan Menutup/Tertutup. */
    val isContentVisible: Boolean
        get() = phase == TransactionSuccessPhase.SHOWING || phase == TransactionSuccessPhase.PAUSED

    val isTimerRunning: Boolean
        get() = phase == TransactionSuccessPhase.SHOWING
}

fun reduceTransactionSuccessState(
    state: TransactionSuccessState,
    event: TransactionSuccessEvent
): TransactionSuccessState {
    if (state.phase == TransactionSuccessPhase.CLOSED) {
        return state
    }

    return when (state.phase) {
        TransactionSuccessPhase.SHOWING -> when (event) {
            TransactionSuccessEvent.PRESS -> state.copy(
                phase = TransactionSuccessPhase.PAUSED,
                isPressed = true
            )
            TransactionSuccessEvent.RELEASE -> state.copy(isPressed = false)
            TransactionSuccessEvent.TAP -> state // Ketuk di luar tombol TIDAK menutup layar
            TransactionSuccessEvent.TIMEOUT,
            TransactionSuccessEvent.CANCEL,
            TransactionSuccessEvent.DONE -> state.copy(
                phase = TransactionSuccessPhase.CLOSING,
                isPressed = false
            )
            TransactionSuccessEvent.CLOSE_COMPLETE -> state
        }

        TransactionSuccessPhase.PAUSED -> when (event) {
            TransactionSuccessEvent.PRESS -> state.copy(isPressed = true)
            TransactionSuccessEvent.RELEASE -> {
                val nextPhase = if (state.isBackgrounded) {
                    TransactionSuccessPhase.PAUSED
                } else {
                    TransactionSuccessPhase.SHOWING
                }
                state.copy(
                    phase = nextPhase,
                    isPressed = false
                )
            }
            TransactionSuccessEvent.TAP -> state // Tetap dijeda/terbuka
            TransactionSuccessEvent.TIMEOUT -> state // Saat dijeda, waktu habis tidak menutup
            TransactionSuccessEvent.CANCEL,
            TransactionSuccessEvent.DONE -> state.copy(
                phase = TransactionSuccessPhase.CLOSING,
                isPressed = false
            )
            TransactionSuccessEvent.CLOSE_COMPLETE -> state
        }

        TransactionSuccessPhase.CLOSING -> when (event) {
            TransactionSuccessEvent.CLOSE_COMPLETE -> state.copy(
                phase = TransactionSuccessPhase.CLOSED,
                isPressed = false
            )
            // Idempoten: tekan ganda cepat atau event lain saat Menutup diabaikan
            TransactionSuccessEvent.PRESS,
            TransactionSuccessEvent.RELEASE,
            TransactionSuccessEvent.TAP,
            TransactionSuccessEvent.TIMEOUT,
            TransactionSuccessEvent.CANCEL,
            TransactionSuccessEvent.DONE -> state
        }

        TransactionSuccessPhase.CLOSED -> state
    }
}

fun onTransactionSuccessBackground(state: TransactionSuccessState): TransactionSuccessState {
    if (state.phase == TransactionSuccessPhase.CLOSING || state.phase == TransactionSuccessPhase.CLOSED) {
        return state.copy(isBackgrounded = true, isPressed = false)
    }
    return state.copy(
        phase = TransactionSuccessPhase.PAUSED,
        isBackgrounded = true,
        isPressed = false
    )
}

fun onTransactionSuccessForeground(state: TransactionSuccessState): TransactionSuccessState {
    if (state.phase == TransactionSuccessPhase.CLOSING || state.phase == TransactionSuccessPhase.CLOSED) {
        return state.copy(isBackgrounded = false)
    }
    val nextPhase = if (state.isPressed) {
        TransactionSuccessPhase.PAUSED
    } else {
        TransactionSuccessPhase.SHOWING
    }
    return state.copy(
        phase = nextPhase,
        isBackgrounded = false
    )
}

fun advanceAutoCloseTimer(
    state: TransactionSuccessState,
    deltaMs: Long,
    durationMs: Long?
): TransactionSuccessState {
    if (state.phase != TransactionSuccessPhase.SHOWING || deltaMs <= 0L) {
        return state
    }
    val nextElapsed = (state.elapsedAutoCloseMs + deltaMs).coerceAtLeast(0L)
    val updated = state.copy(elapsedAutoCloseMs = nextElapsed)
    return if (durationMs != null && nextElapsed >= durationMs) {
        reduceTransactionSuccessState(updated, TransactionSuccessEvent.TIMEOUT)
    } else {
        updated
    }
}

fun autoCloseRemainingFraction(
    elapsedMs: Long,
    durationMs: Long?
): Float {
    if (durationMs == null || durationMs <= 0L) return 1f
    return (1f - (elapsedMs.toFloat() / durationMs.toFloat())).coerceIn(0f, 1f)
}

fun resolveAutoCloseDurationMs(duration: ConfirmationAutoCloseDuration): Long? = duration.durationMs

sealed interface SuccessCloseNavigation {
    data object PopBack : SuccessCloseNavigation
    data class NavigateHome(val popUpToRoute: String) : SuccessCloseNavigation
}

fun resolveSuccessCloseNavigation(
    previousRoute: String?,
    currentRoute: String? = PiecerRoutes.TRANSACTION_SUCCESS
): SuccessCloseNavigation {
    return if (previousRoute != null && previousRoute != currentRoute) {
        SuccessCloseNavigation.PopBack
    } else {
        SuccessCloseNavigation.NavigateHome(
            popUpToRoute = currentRoute ?: PiecerRoutes.TRANSACTION_SUCCESS
        )
    }
}

enum class ConfirmationBehavior {
    FULL_SCREEN,
    COMPACT_BAR,
    SNACKBAR
}

enum class SuccessAccentKind {
    CORAL,
    MINT,
    SKY
}

enum class SuccessTitleKind {
    EXPENSE,
    INCOME,
    TRANSFER,
    BATCH
}

data class PendingLearningPayload(
    val note: String,
    val chosenCategoryId: Long?,
    val predictedCategoryId: Long?,
    val walletId: Long?,
    val amount: Long? = null
)

data class PendingConfirmationCommit(
    val savedTransactionIds: List<Long>,
    val savedRecurringId: Long?,
    val hasExpense: Boolean,
    val nowMillis: Long,
    val learningPayloads: List<PendingLearningPayload>
)

data class SuccessBatchItem(
    val type: TransactionType,
    val amount: Long,
    val categoryName: String?,
    val walletName: String,
    val toWalletName: String?,
    val note: String
)

data class BatchSummaryData(
    val totalCount: Int,
    val totalIncome: Long,
    val totalExpense: Long,
    val topItems: List<SuccessBatchItem>,
    val remainingCount: Int
)

sealed interface TransactionSuccessPayload {
    val commit: PendingConfirmationCommit
    val primaryType: TransactionType

    data class Single(
        val type: TransactionType,
        val amount: Long,
        val categoryName: String?,
        val walletName: String,
        val toWalletName: String?,
        val walletBalanceAfter: Long,
        val toWalletBalanceAfter: Long?,
        val walletBalanceDelta: Long,
        val dateMillis: Long,
        val note: String,
        val pieceAllocationsCount: Int,
        override val commit: PendingConfirmationCommit
    ) : TransactionSuccessPayload {
        override val primaryType: TransactionType get() = type
    }

    data class Batch(
        val summary: BatchSummaryData,
        override val primaryType: TransactionType,
        override val commit: PendingConfirmationCommit
    ) : TransactionSuccessPayload
}

fun resolveConfirmationBehavior(
    mode: ConfirmationScreenMode,
    isEditing: Boolean
): ConfirmationBehavior {
    if (isEditing) return ConfirmationBehavior.SNACKBAR
    return when (mode) {
        ConfirmationScreenMode.COMPLETE -> ConfirmationBehavior.FULL_SCREEN
        ConfirmationScreenMode.COMPACT -> ConfirmationBehavior.COMPACT_BAR
        ConfirmationScreenMode.OFF -> ConfirmationBehavior.SNACKBAR
    }
}

fun accentKindForType(type: TransactionType): SuccessAccentKind {
    return when (type) {
        TransactionType.EXPENSE -> SuccessAccentKind.CORAL
        TransactionType.INCOME -> SuccessAccentKind.MINT
        TransactionType.TRANSFER -> SuccessAccentKind.SKY
    }
}

fun accentKindForBatch(
    totalIncome: Long,
    totalExpense: Long,
    types: List<TransactionType>
): SuccessAccentKind {
    val distinct = types.distinct()
    if (distinct.size == 1) return accentKindForType(distinct.first())
    return when {
        totalIncome > totalExpense -> SuccessAccentKind.MINT
        totalExpense > 0L -> SuccessAccentKind.CORAL
        else -> SuccessAccentKind.SKY
    }
}

fun titleKindForSingle(type: TransactionType): SuccessTitleKind {
    return when (type) {
        TransactionType.EXPENSE -> SuccessTitleKind.EXPENSE
        TransactionType.INCOME -> SuccessTitleKind.INCOME
        TransactionType.TRANSFER -> SuccessTitleKind.TRANSFER
    }
}

fun formatSignedSuccessAmount(amount: Long, type: TransactionType): String {
    val safeAmount = if (amount < 0L) 0L else amount
    return when (type) {
        TransactionType.EXPENSE -> "-${formatRupiah(safeAmount)}"
        TransactionType.INCOME, TransactionType.TRANSFER -> formatRupiah(safeAmount)
    }
}

fun formatBalanceDelta(delta: Long): String {
    return when {
        delta > 0L -> "+${formatRupiah(delta)}"
        delta < 0L -> formatRupiah(delta)
        else -> formatRupiah(0L)
    }
}

fun shouldAutoClose(
    elapsedMs: Long,
    hasInteracted: Boolean,
    durationMs: Long? = TransactionSuccessTiming.AUTO_CLOSE_DURATION_MS
): Boolean {
    return !hasInteracted && durationMs != null && elapsedMs >= durationMs
}

fun undoRemainingSeconds(
    elapsedMs: Long,
    durationMs: Long = TransactionSuccessTiming.UNDO_DURATION_MS
): Int {
    val remainingMs = (durationMs - elapsedMs).coerceAtLeast(0L)
    if (remainingMs == 0L) return 0
    return ((remainingMs + 999L) / 1_000L).toInt()
}

fun undoRemainingFraction(
    elapsedMs: Long,
    durationMs: Long = TransactionSuccessTiming.UNDO_DURATION_MS
): Float {
    if (durationMs <= 0L) return 0f
    return (1f - (elapsedMs.toFloat() / durationMs.toFloat())).coerceIn(0f, 1f)
}

fun isUndoAvailable(
    elapsedMs: Long,
    isUndoing: Boolean,
    hasUndone: Boolean,
    durationMs: Long = TransactionSuccessTiming.UNDO_DURATION_MS
): Boolean {
    return !isUndoing && !hasUndone && elapsedMs < durationMs
}

fun summarizeBatchItems(items: List<SuccessBatchItem>): BatchSummaryData {
    var totalIncome = 0L
    var totalExpense = 0L
    for (item in items) {
        when (item.type) {
            TransactionType.INCOME -> totalIncome += item.amount
            TransactionType.EXPENSE -> totalExpense += item.amount
            TransactionType.TRANSFER -> Unit
        }
    }
    val topItems = items.take(TransactionSuccessTiming.MAX_BATCH_PREVIEW_ITEMS)
    val remaining = (items.size - topItems.size).coerceAtLeast(0)
    return BatchSummaryData(
        totalCount = items.size,
        totalIncome = totalIncome,
        totalExpense = totalExpense,
        topItems = topItems,
        remainingCount = remaining
    )
}

/**
 * Mengoordinasikan aturan commit vs undo:
 * pembelajaran Ketik cepat dan evaluasi anggaran hanya dijalankan saat commit,
 * dan TIDAK pernah dijalankan bila pengguna membatalkan (undo).
 */
class UndoCommitCoordinator(
    private val commit: PendingConfirmationCommit
) {
    var isUndone: Boolean = false
        private set
    var isCommitted: Boolean = false
        private set

    fun tryUndo(onUndo: (PendingConfirmationCommit) -> Unit): Boolean {
        if (isUndone || isCommitted) return false
        isUndone = true
        onUndo(commit)
        return true
    }

    fun tryCommit(
        onSaveLearning: (List<PendingLearningPayload>) -> Unit,
        onEvaluateBudgets: (hasExpense: Boolean, nowMillis: Long) -> Unit
    ): Boolean {
        if (isUndone || isCommitted) return false
        isCommitted = true
        if (commit.learningPayloads.isNotEmpty()) {
            onSaveLearning(commit.learningPayloads)
        }
        if (commit.hasExpense) {
            onEvaluateBudgets(true, commit.nowMillis)
        }
        return true
    }
}
