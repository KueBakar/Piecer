package com.piecer.app.ui.screens.addtransaction

import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.preferences.AppSettings
import com.piecer.app.data.preferences.ConfirmationAutoCloseDuration
import com.piecer.app.data.preferences.ConfirmationScreenMode
import com.piecer.app.ui.navigation.PiecerRoutes
import com.piecer.app.ui.navigation.PiecerTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionSuccessLogicTest {

    @Test
    fun `title and accent kind map correctly per transaction type`() {
        assertEquals(SuccessTitleKind.EXPENSE, titleKindForSingle(TransactionType.EXPENSE))
        assertEquals(SuccessTitleKind.INCOME, titleKindForSingle(TransactionType.INCOME))
        assertEquals(SuccessTitleKind.TRANSFER, titleKindForSingle(TransactionType.TRANSFER))

        assertEquals(SuccessAccentKind.CORAL, accentKindForType(TransactionType.EXPENSE))
        assertEquals(SuccessAccentKind.MINT, accentKindForType(TransactionType.INCOME))
        assertEquals(SuccessAccentKind.SKY, accentKindForType(TransactionType.TRANSFER))
    }

    @Test
    fun `signed amount formats minus for expense and positive rupiah for income and transfer`() {
        assertEquals("-Rp50.000", formatSignedSuccessAmount(50_000L, TransactionType.EXPENSE))
        assertEquals("Rp1.250.000", formatSignedSuccessAmount(1_250_000L, TransactionType.INCOME))
        assertEquals("Rp200.000", formatSignedSuccessAmount(200_000L, TransactionType.TRANSFER))

        assertEquals("-Rp50.000", formatBalanceDelta(-50_000L))
        assertEquals("+Rp150.000", formatBalanceDelta(150_000L))
        assertEquals("Rp0", formatBalanceDelta(0L))
    }

    @Test
    fun `auto close defaults to 30000ms and compact bar stays 1200ms`() {
        assertEquals(30_000L, TransactionSuccessTiming.AUTO_CLOSE_DURATION_MS)
        assertEquals(1_200L, TransactionSuccessTiming.COMPACT_BAR_DURATION_MS)
        assertEquals(ConfirmationAutoCloseDuration.SECONDS_30, AppSettings().confirmationAutoCloseDuration)

        assertFalse(shouldAutoClose(elapsedMs = 29_999L, hasInteracted = false))
        assertTrue(shouldAutoClose(elapsedMs = 30_000L, hasInteracted = false))
        assertFalse(shouldAutoClose(elapsedMs = 45_000L, hasInteracted = true))
    }

    @Test
    fun `duration options map to expected millis and never disables auto close`() {
        assertEquals(10_000L, resolveAutoCloseDurationMs(ConfirmationAutoCloseDuration.SECONDS_10))
        assertEquals(30_000L, resolveAutoCloseDurationMs(ConfirmationAutoCloseDuration.SECONDS_30))
        assertEquals(60_000L, resolveAutoCloseDurationMs(ConfirmationAutoCloseDuration.SECONDS_60))
        assertEquals(null, resolveAutoCloseDurationMs(ConfirmationAutoCloseDuration.NEVER))

        assertEquals(1f, autoCloseRemainingFraction(0L, 30_000L), 0.001f)
        assertEquals(0.5f, autoCloseRemainingFraction(15_000L, 30_000L), 0.001f)
        assertEquals(0f, autoCloseRemainingFraction(30_000L, 30_000L), 0.001f)
        assertEquals(1f, autoCloseRemainingFraction(90_000L, null), 0.001f)

        val neverState = advanceAutoCloseTimer(
            state = TransactionSuccessState(phase = TransactionSuccessPhase.SHOWING),
            deltaMs = 120_000L,
            durationMs = null
        )
        assertEquals(TransactionSuccessPhase.SHOWING, neverState.phase)
        assertTrue(neverState.isContentVisible)
    }

    @Test
    fun `hold 3 seconds then release pauses timer without hiding content and resumes`() {
        var state = TransactionSuccessState(
            phase = TransactionSuccessPhase.SHOWING,
            entranceStarted = true,
            entranceCompleted = true
        )
        state = advanceAutoCloseTimer(state, deltaMs = 5_000L, durationMs = 30_000L)
        assertEquals(5_000L, state.elapsedAutoCloseMs)

        // Tahan jari 3 detik (3000ms)
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.PRESS)
        assertEquals(TransactionSuccessPhase.PAUSED, state.phase)
        assertTrue(state.isContentVisible)
        assertTrue(state.entranceCompleted)

        state = advanceAutoCloseTimer(state, deltaMs = 3_000L, durationMs = 30_000L)
        assertEquals(5_000L, state.elapsedAutoCloseMs) // Timer dijeda
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.TIMEOUT)
        assertEquals(TransactionSuccessPhase.PAUSED, state.phase) // Timeout diabaikan saat dijeda

        // Lepas jari -> kembali Menampilkan, konten tetap terlihat, timer lanjut
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.RELEASE)
        assertEquals(TransactionSuccessPhase.SHOWING, state.phase)
        assertTrue(state.isContentVisible)
        assertTrue(state.entranceCompleted)

        state = advanceAutoCloseTimer(state, deltaMs = 25_000L, durationMs = 30_000L)
        assertEquals(TransactionSuccessPhase.CLOSING, state.phase)
    }

    @Test
    fun `hold then drag out of area and tap outside buttons do not close or blank screen`() {
        var state = TransactionSuccessState(phase = TransactionSuccessPhase.SHOWING, entranceCompleted = true)

        // Ketuk di luar tombol tidak menutup
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.TAP)
        assertEquals(TransactionSuccessPhase.SHOWING, state.phase)
        assertTrue(state.isContentVisible)

        // Tahan lalu geser keluar area (berakhir dengan RELEASE / cancel pointer)
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.PRESS)
        assertEquals(TransactionSuccessPhase.PAUSED, state.phase)
        assertTrue(state.isContentVisible)

        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.RELEASE)
        assertEquals(TransactionSuccessPhase.SHOWING, state.phase)
        assertTrue(state.isContentVisible)
    }

    @Test
    fun `rapid double tap done is idempotent and transitions closing to closed`() {
        var state = TransactionSuccessState(phase = TransactionSuccessPhase.SHOWING)

        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.DONE)
        assertEquals(TransactionSuccessPhase.CLOSING, state.phase)
        assertFalse(state.isContentVisible)

        // Tekan ganda cepat saat Menutup tetap Menutup (tidak memicu ulang)
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.DONE)
        assertEquals(TransactionSuccessPhase.CLOSING, state.phase)

        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.CLOSE_COMPLETE)
        assertEquals(TransactionSuccessPhase.CLOSED, state.phase)

        // Event lanjutan setelah Tertutup diabaikan
        state = reduceTransactionSuccessState(state, TransactionSuccessEvent.PRESS)
        assertEquals(TransactionSuccessPhase.CLOSED, state.phase)
    }

    @Test
    fun `screen rotation preserves entrance completion and elapsed countdown`() {
        val beforeRotation = TransactionSuccessState(
            phase = TransactionSuccessPhase.SHOWING,
            entranceStarted = true,
            entranceCompleted = true,
            elapsedAutoCloseMs = 12_000L
        )
        // Simulasi state yang dipulihkan pasca putar layar
        val afterRotation = beforeRotation.copy(isPressed = false)
        assertTrue(afterRotation.entranceCompleted)
        assertTrue(afterRotation.isContentVisible)
        assertEquals(12_000L, afterRotation.elapsedAutoCloseMs)

        val next = advanceAutoCloseTimer(afterRotation, deltaMs = 18_000L, durationMs = 30_000L)
        assertEquals(TransactionSuccessPhase.CLOSING, next.phase)
    }

    @Test
    fun `app background pauses countdown and foreground resumes without resetting`() {
        var state = TransactionSuccessState(
            phase = TransactionSuccessPhase.SHOWING,
            entranceStarted = true,
            entranceCompleted = true,
            isPressed = true
        )
        state = advanceAutoCloseTimer(state, deltaMs = 4_000L, durationMs = 30_000L)

        state = onTransactionSuccessBackground(state)
        assertEquals(TransactionSuccessPhase.PAUSED, state.phase)
        assertTrue(state.isBackgrounded)
        assertFalse(state.isPressed)
        assertTrue(state.isContentVisible)

        // Waktu di latar tidak memajukan penghitung
        state = advanceAutoCloseTimer(state, deltaMs = 20_000L, durationMs = 30_000L)
        assertEquals(4_000L, state.elapsedAutoCloseMs)

        state = onTransactionSuccessForeground(state)
        assertEquals(TransactionSuccessPhase.SHOWING, state.phase)
        assertFalse(state.isBackgrounded)
        assertTrue(state.isContentVisible)
        assertEquals(4_000L, state.elapsedAutoCloseMs)
    }

    @Test
    fun `cancel event transitions showing or paused to closing`() {
        val paused = TransactionSuccessState(phase = TransactionSuccessPhase.PAUSED)
        val closing = reduceTransactionSuccessState(paused, TransactionSuccessEvent.CANCEL)
        assertEquals(TransactionSuccessPhase.CLOSING, closing.phase)
    }

    @Test
    fun `return navigation pops directly to origin route or home when none`() {
        assertEquals(
            SuccessCloseNavigation.PopBack,
            resolveSuccessCloseNavigation(previousRoute = PiecerTab.More.route)
        )
        assertEquals(
            SuccessCloseNavigation.PopBack,
            resolveSuccessCloseNavigation(previousRoute = PiecerTab.Home.route)
        )
        assertEquals(
            SuccessCloseNavigation.PopBack,
            resolveSuccessCloseNavigation(previousRoute = PiecerRoutes.WALLETS)
        )
        assertEquals(
            SuccessCloseNavigation.NavigateHome(PiecerRoutes.TRANSACTION_SUCCESS),
            resolveSuccessCloseNavigation(previousRoute = null)
        )
        assertEquals(
            SuccessCloseNavigation.NavigateHome(PiecerRoutes.TRANSACTION_SUCCESS),
            resolveSuccessCloseNavigation(previousRoute = PiecerRoutes.TRANSACTION_SUCCESS)
        )
    }

    @Test
    fun `undo countdown tracks 8 seconds and availability`() {
        assertEquals(8, undoRemainingSeconds(0L))
        assertEquals(8, undoRemainingSeconds(1L))
        assertEquals(5, undoRemainingSeconds(3_500L))
        assertEquals(1, undoRemainingSeconds(7_500L))
        assertEquals(0, undoRemainingSeconds(8_000L))

        assertEquals(1f, undoRemainingFraction(0L), 0.001f)
        assertEquals(0.5f, undoRemainingFraction(4_000L), 0.001f)
        assertEquals(0f, undoRemainingFraction(8_000L), 0.001f)

        assertTrue(isUndoAvailable(elapsedMs = 7_999L, isUndoing = false, hasUndone = false))
        assertFalse(isUndoAvailable(elapsedMs = 8_000L, isUndoing = false, hasUndone = false))
        assertFalse(isUndoAvailable(elapsedMs = 1_000L, isUndoing = true, hasUndone = false))
        assertFalse(isUndoAvailable(elapsedMs = 1_000L, isUndoing = false, hasUndone = true))
    }

    @Test
    fun `undo prevents quick entry learning and budget evaluation from being saved`() {
        val commitData = PendingConfirmationCommit(
            savedTransactionIds = listOf(10L),
            savedRecurringId = 5L,
            hasExpense = true,
            nowMillis = 1_700_000_000_000L,
            learningPayloads = listOf(
                PendingLearningPayload(
                    note = "kopi kenangan",
                    chosenCategoryId = 2L,
                    predictedCategoryId = 1L,
                    walletId = 1L
                )
            )
        )
        val coordinator = UndoCommitCoordinator(commitData)
        var undoCalled = false
        var learningSaved = false
        var budgetsEvaluated = false

        assertTrue(coordinator.tryUndo { undoCalled = true })
        assertTrue(undoCalled)
        assertTrue(coordinator.isUndone)

        // Commit setelah undo tidak boleh menyimpan pembelajaran atau evaluasi anggaran
        assertFalse(
            coordinator.tryCommit(
                onSaveLearning = { learningSaved = true },
                onEvaluateBudgets = { _, _ -> budgetsEvaluated = true }
            )
        )
        assertFalse(learningSaved)
        assertFalse(budgetsEvaluated)
    }

    @Test
    fun `commit runs learning and budget evaluation once when not undone`() {
        val commitData = PendingConfirmationCommit(
            savedTransactionIds = listOf(10L),
            savedRecurringId = null,
            hasExpense = true,
            nowMillis = 1_700_000_000_000L,
            learningPayloads = listOf(
                PendingLearningPayload("makan", 3L, 1L, 1L)
            )
        )
        val coordinator = UndoCommitCoordinator(commitData)
        var learningCount = 0
        var budgetCount = 0

        assertTrue(
            coordinator.tryCommit(
                onSaveLearning = { learningCount += it.size },
                onEvaluateBudgets = { _, _ -> budgetCount++ }
            )
        )
        assertEquals(1, learningCount)
        assertEquals(1, budgetCount)

        // Idempotent
        assertFalse(
            coordinator.tryCommit(
                onSaveLearning = { learningCount += it.size },
                onEvaluateBudgets = { _, _ -> budgetCount++ }
            )
        )
        assertFalse(coordinator.tryUndo { })
        assertEquals(1, learningCount)
        assertEquals(1, budgetCount)
    }

    @Test
    fun `confirmation mode selection respects setting and disables screen on edit`() {
        assertEquals(
            ConfirmationBehavior.FULL_SCREEN,
            resolveConfirmationBehavior(ConfirmationScreenMode.COMPLETE, isEditing = false)
        )
        assertEquals(
            ConfirmationBehavior.COMPACT_BAR,
            resolveConfirmationBehavior(ConfirmationScreenMode.COMPACT, isEditing = false)
        )
        assertEquals(
            ConfirmationBehavior.SNACKBAR,
            resolveConfirmationBehavior(ConfirmationScreenMode.OFF, isEditing = false)
        )
        assertEquals(
            ConfirmationBehavior.SNACKBAR,
            resolveConfirmationBehavior(ConfirmationScreenMode.COMPLETE, isEditing = true)
        )
    }

    @Test
    fun `batch summary caps preview list at 4 items and sums income and expense`() {
        val items = (1..6).map { idx ->
            SuccessBatchItem(
                type = if (idx % 2 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                amount = idx * 10_000L,
                categoryName = "Kat $idx",
                walletName = "Dompet",
                toWalletName = null,
                note = "Catatan $idx"
            )
        }
        val summary = summarizeBatchItems(items)
        assertEquals(6, summary.totalCount)
        assertEquals(4, summary.topItems.size)
        assertEquals(2, summary.remainingCount)
        assertEquals(120_000L, summary.totalIncome)
        assertEquals(90_000L, summary.totalExpense)
    }
}
