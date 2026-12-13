package com.piecer.app.ui.screens.addtransaction

import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.preferences.ConfirmationScreenMode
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
    fun `auto close triggers at 2400ms only when untouched`() {
        assertFalse(shouldAutoClose(elapsedMs = 2_399L, hasInteracted = false))
        assertTrue(shouldAutoClose(elapsedMs = 2_400L, hasInteracted = false))
        assertFalse(shouldAutoClose(elapsedMs = 5_000L, hasInteracted = true))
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
