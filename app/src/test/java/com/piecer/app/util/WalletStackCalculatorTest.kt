package com.piecer.app.util

import com.piecer.app.data.local.dao.WalletWithBalance
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WalletStackCalculatorTest {

    private val zoneId = ZoneId.of("Asia/Jakarta")
    private val todayMillis = LocalDate.of(2026, 5, 15)
        .atTime(12, 0)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
    private val cycleStart = LocalDate.of(2026, 5, 1)
        .atStartOfDay(zoneId)
        .toInstant()
        .toEpochMilli()
    private val cycleEnd = LocalDate.of(2026, 5, 31)
        .atTime(23, 59, 59)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()

    private fun wallet(
        id: Long,
        name: String,
        balance: Long,
        type: WalletType = WalletType.CASH,
        colorKey: String = "ink"
    ) = WalletWithBalance(
        walletId = id,
        name = name,
        type = type,
        initialBalance = balance,
        iconKey = "wallet",
        colorKey = colorKey,
        createdAt = 1_000L,
        currentBalance = balance
    )

    private fun tx(
        id: Long,
        walletId: Long,
        type: TransactionType,
        amount: Long,
        date: Long,
        toWalletId: Long? = null
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        categoryId = 1L,
        walletId = walletId,
        toWalletId = toWalletId,
        note = "",
        date = date,
        createdAt = date
    )

    @Test
    fun `empty wallets returns single all-wallets card with zero balance`() {
        val cards = WalletStackCalculator.buildWalletCards(
            wallets = emptyList(),
            transactions = emptyList(),
            cycleStartMillis = cycleStart,
            cycleEndMillis = cycleEnd,
            nowMillis = todayMillis,
            zoneId = zoneId
        )

        assertEquals(1, cards.size)
        assertNull(cards[0].walletId)
        assertEquals(0L, cards[0].balance)
        assertEquals(0L, cards[0].cycleIncome)
        assertEquals(0L, cards[0].cycleExpense)
    }

    @Test
    fun `single wallet returns one card without stack`() {
        val w1 = wallet(id = 10L, name = "Tunai", balance = 500_000L)
        val txs = listOf(
            tx(1L, 10L, TransactionType.INCOME, 200_000L, todayMillis),
            tx(2L, 10L, TransactionType.EXPENSE, 50_000L, todayMillis)
        )

        val cards = WalletStackCalculator.buildWalletCards(
            wallets = listOf(w1),
            transactions = txs,
            cycleStartMillis = cycleStart,
            cycleEndMillis = cycleEnd,
            nowMillis = todayMillis,
            zoneId = zoneId
        )

        assertEquals(1, cards.size)
        assertEquals(10L, cards[0].walletId)
        assertEquals("Tunai", cards[0].name)
        assertEquals(500_000L, cards[0].balance)
        assertEquals(200_000L, cards[0].cycleIncome)
        assertEquals(50_000L, cards[0].cycleExpense)
        assertEquals(listOf(0), WalletStackCalculator.visibleStackIndices(0, cards.size))
        assertEquals(0, WalletStackCalculator.nextCardIndex(0, cards.size))
        assertEquals(0, WalletStackCalculator.previousCardIndex(0, cards.size))
    }

    @Test
    fun `multiple wallets build all-wallets first and calculate per-wallet cycle totals excluding scheduled`() {
        val w1 = wallet(id = 1L, name = "Tunai", balance = 300_000L, type = WalletType.CASH, colorKey = "mint")
        val w2 = wallet(id = 2L, name = "BCA", balance = 1_200_000L, type = WalletType.BANK, colorKey = "ink")
        val futureMillis = LocalDate.of(2026, 5, 20)
            .atTime(10, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val prevCycleMillis = LocalDate.of(2026, 4, 25)
            .atTime(10, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        val txs = listOf(
            tx(1L, 1L, TransactionType.INCOME, 400_000L, todayMillis),
            tx(2L, 1L, TransactionType.EXPENSE, 100_000L, todayMillis),
            tx(3L, 2L, TransactionType.INCOME, 2_000_000L, todayMillis),
            tx(4L, 2L, TransactionType.EXPENSE, 500_000L, todayMillis),
            // Transfer tidak dihitung sebagai pemasukan/pengeluaran siklus
            tx(5L, 2L, TransactionType.TRANSFER, 250_000L, todayMillis, toWalletId = 1L),
            // Transaksi terjadwal (masa depan) tidak dihitung
            tx(6L, 2L, TransactionType.EXPENSE, 999_000L, futureMillis),
            // Transaksi siklus sebelumnya tidak dihitung
            tx(7L, 1L, TransactionType.INCOME, 888_000L, prevCycleMillis)
        )

        val cards = WalletStackCalculator.buildWalletCards(
            wallets = listOf(w1, w2),
            transactions = txs,
            cycleStartMillis = cycleStart,
            cycleEndMillis = cycleEnd,
            nowMillis = todayMillis,
            zoneId = zoneId
        )

        assertEquals(3, cards.size)

        // Kartu 0: Semua dompet
        assertNull(cards[0].walletId)
        assertEquals(1_500_000L, cards[0].balance)
        assertEquals(2_400_000L, cards[0].cycleIncome)
        assertEquals(600_000L, cards[0].cycleExpense)

        // Kartu 1: Tunai
        assertEquals(1L, cards[1].walletId)
        assertEquals(300_000L, cards[1].balance)
        assertEquals(400_000L, cards[1].cycleIncome)
        assertEquals(100_000L, cards[1].cycleExpense)

        // Kartu 2: BCA
        assertEquals(2L, cards[2].walletId)
        assertEquals(1_200_000L, cards[2].balance)
        assertEquals(2_000_000L, cards[2].cycleIncome)
        assertEquals(500_000L, cards[2].cycleExpense)
    }

    @Test
    fun `stack rotation indices and visible stack order wrap around cleanly`() {
        assertEquals(1, WalletStackCalculator.nextCardIndex(0, 4))
        assertEquals(0, WalletStackCalculator.nextCardIndex(3, 4))
        assertEquals(3, WalletStackCalculator.previousCardIndex(0, 4))
        assertEquals(1, WalletStackCalculator.previousCardIndex(2, 4))

        assertEquals(listOf(0, 1, 2), WalletStackCalculator.visibleStackIndices(0, 4, maxVisible = 3))
        assertEquals(listOf(2, 3, 0), WalletStackCalculator.visibleStackIndices(2, 4, maxVisible = 3))
        assertEquals(listOf(3, 0, 1), WalletStackCalculator.visibleStackIndices(3, 4, maxVisible = 3))
        assertEquals(listOf(1, 0), WalletStackCalculator.visibleStackIndices(1, 2, maxVisible = 3))
    }

    @Test
    fun `deleted selected wallet falls back to all-wallets index zero`() {
        val w1 = wallet(id = 1L, name = "Tunai", balance = 100_000L)
        val w2 = wallet(id = 2L, name = "Bank", balance = 200_000L)
        val cards = WalletStackCalculator.buildWalletCards(
            wallets = listOf(w1, w2),
            transactions = emptyList(),
            cycleStartMillis = cycleStart,
            cycleEndMillis = cycleEnd,
            nowMillis = todayMillis,
            zoneId = zoneId
        )

        assertEquals(2, WalletStackCalculator.resolveSelectedCardIndex(cards, 2L))
        assertEquals(0, WalletStackCalculator.resolveSelectedCardIndex(cards, 999L))
        assertEquals(0, WalletStackCalculator.resolveSelectedCardIndex(cards, null))
    }
}
