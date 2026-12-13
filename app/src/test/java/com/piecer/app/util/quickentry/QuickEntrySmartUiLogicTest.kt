package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import com.piecer.app.data.local.entity.WalletType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuickEntrySmartUiLogicTest {

    private val wallets = listOf(
        WalletEntity(id = 1L, name = "Tunai", type = WalletType.CASH, initialBalance = 0L, iconKey = "cash", colorKey = "stone", createdAt = 0L),
        WalletEntity(id = 2L, name = "GoPay", type = WalletType.EWALLET, initialBalance = 0L, iconKey = "wallet", colorKey = "sky", createdAt = 0L)
    )

    private val categories = listOf(
        CategoryEntity(id = 1L, name = "Makan", type = CategoryType.EXPENSE, iconKey = "food", colorKey = "coral", isDefault = true),
        CategoryEntity(id = 2L, name = "Gaji", type = CategoryType.INCOME, iconKey = "salary", colorKey = "mint", isDefault = true)
    )

    @Test
    fun `token highlighter maps expense amount, category, wallet, date, and note ranges`() {
        val text = "Makan bakso 20k Tunai kemarin"
        val result = QuickEntryTokenHighlighter.highlight(
            rawInput = text,
            type = TransactionType.EXPENSE,
            wallets = wallets,
            categories = categories
        )

        val spanByText = result.spans.associate { span ->
            text.substring(span.range) to span.kind
        }

        assertEquals(QuickEntryTokenKind.CATEGORY, spanByText["Makan"])
        assertEquals(QuickEntryTokenKind.NOTE, spanByText["bakso"])
        assertEquals(QuickEntryTokenKind.AMOUNT_EXPENSE, spanByText["20k"])
        assertEquals(QuickEntryTokenKind.WALLET, spanByText["Tunai"])
        assertEquals(QuickEntryTokenKind.DATE, spanByText["kemarin"])
    }

    @Test
    fun `token highlighter maps income amount to AMOUNT_INCOME`() {
        val text = "Gaji 5jt GoPay hari ini"
        val result = QuickEntryTokenHighlighter.highlight(
            rawInput = text,
            type = TransactionType.INCOME,
            wallets = wallets,
            categories = categories
        )

        val spanByText = result.spans.associate { span ->
            text.substring(span.range) to span.kind
        }

        assertEquals(QuickEntryTokenKind.CATEGORY, spanByText["Gaji"])
        assertEquals(QuickEntryTokenKind.AMOUNT_INCOME, spanByText["5jt"])
        assertEquals(QuickEntryTokenKind.WALLET, spanByText["GoPay"])
        assertEquals(QuickEntryTokenKind.DATE, spanByText["hari ini"])
    }

    @Test
    fun `debouncer waits 80ms and cancels superseded emissions`() = runTest {
        val debouncer = QuickEntryDebouncer(scope = this, delayMs = 80L)
        val emitted = mutableListOf<String>()

        debouncer.submit { emitted += "b" }
        advanceTimeBy(40L)
        runCurrent()
        assertTrue(emitted.isEmpty())

        debouncer.submit { emitted += "bakso" }
        advanceTimeBy(79L)
        runCurrent()
        assertTrue(emitted.isEmpty())

        advanceTimeBy(1L)
        runCurrent()
        assertEquals(listOf("bakso"), emitted)
    }

    @Test
    fun `history suggestion matcher builds and matches prior entries`() {
        val txs = listOf(
            TransactionEntity(
                id = 10L,
                amount = 20_000L,
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                walletId = 1L,
                toWalletId = null,
                date = 1_700_000_000_000L,
                note = "Bakso",
                createdAt = 1_700_000_000_000L
            )
        )
        val suggestions = QuickEntrySuggestionMatcher.buildFromTransactions(
            transactions = txs,
            categoriesById = categories.associateBy { it.id },
            walletsById = wallets.associateBy { it.id }
        )

        assertEquals(1, suggestions.size)
        assertEquals("bakso 20k, Makan, Tunai", suggestions.first().displayLabel)

        val matched = QuickEntrySuggestionMatcher.match("bak", suggestions)
        assertEquals(1, matched.size)
        assertEquals(20_000L, matched.first().amount)
        assertEquals(1L, matched.first().categoryId)
        assertEquals(1L, matched.first().walletId)
    }

    @Test
    fun `batch splitter parses multi-line text, marks unreadable lines, and caps at 50`() {
        val context = QuickEntryContext(categories = categories, wallets = wallets)
        val input = """
            - bakso 20k Tunai
            ini baris tidak ada nominal
            es teh 5k GoPay
        """.trimIndent()

        val batch = QuickEntryBatchSplitter.parseBatch(input, context)
        assertTrue(batch.isMultiLine)
        assertEquals(3, batch.items.size)
        assertFalse(batch.items[0].isUnreadable)
        assertEquals(20_000L, batch.items[0].parsedEntry?.amount)
        assertTrue(batch.items[1].isUnreadable)
        assertEquals("ini baris tidak ada nominal", batch.items[1].rawLine)
        assertFalse(batch.items[2].isUnreadable)
        assertEquals(5_000L, batch.items[2].parsedEntry?.amount)

        val sixtyLines = (1..60).joinToString("\n") { "item$it 10k" }
        val capped = QuickEntryBatchSplitter.parseBatch(sixtyLines, context)
        assertEquals(50, capped.items.size)
        assertEquals(10, capped.truncatedCount)
    }

    @Test
    fun `share text sanitizer strips control chars and truncates at 2000 chars`() {
        assertNull(ShareTextSanitizer.sanitize(null))
        assertNull(ShareTextSanitizer.sanitize("   \u0000\u0007  "))

        val dirty = "  bakso 20k\r\n\u0000es teh 5k\u202E  "
        assertEquals("bakso 20k\nes teh 5k", ShareTextSanitizer.sanitize(dirty))

        val longText = "a".repeat(2500)
        val sanitizedLong = ShareTextSanitizer.sanitize(longText)
        assertEquals(2000, sanitizedLong?.length)
    }
}
