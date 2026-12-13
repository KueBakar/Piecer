package com.piecer.app.util

import com.piecer.app.data.local.dao.WalletWithBalance
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletType
import java.time.ZoneId

data class WalletCardData(
    val walletId: Long?,
    val name: String,
    val type: WalletType?,
    val iconKey: String?,
    val colorKey: String?,
    val balance: Long,
    val cycleIncome: Long,
    val cycleExpense: Long
)

object WalletStackCalculator {

    fun buildWalletCards(
        wallets: List<WalletWithBalance>,
        transactions: List<TransactionEntity>,
        cycleStartMillis: Long,
        cycleEndMillis: Long,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WalletCardData> {
        val todayEnd = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val effectiveEnd = minOf(cycleEndMillis, todayEnd)

        val incomeByWallet = HashMap<Long, Long>()
        val expenseByWallet = HashMap<Long, Long>()
        var totalCycleIncome = 0L
        var totalCycleExpense = 0L

        for (tx in transactions) {
            if (tx.date > todayEnd) continue
            if (tx.date < cycleStartMillis || tx.date > effectiveEnd) continue
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalCycleIncome += tx.amount
                    incomeByWallet[tx.walletId] = (incomeByWallet[tx.walletId] ?: 0L) + tx.amount
                }
                TransactionType.EXPENSE -> {
                    totalCycleExpense += tx.amount
                    expenseByWallet[tx.walletId] = (expenseByWallet[tx.walletId] ?: 0L) + tx.amount
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        if (wallets.isEmpty()) {
            return listOf(
                WalletCardData(
                    walletId = null,
                    name = "",
                    type = null,
                    iconKey = null,
                    colorKey = null,
                    balance = 0L,
                    cycleIncome = totalCycleIncome,
                    cycleExpense = totalCycleExpense
                )
            )
        }

        if (wallets.size == 1) {
            val single = wallets.first()
            return listOf(
                WalletCardData(
                    walletId = single.walletId,
                    name = single.name,
                    type = single.type,
                    iconKey = single.iconKey,
                    colorKey = single.colorKey,
                    balance = single.currentBalance,
                    cycleIncome = incomeByWallet[single.walletId] ?: 0L,
                    cycleExpense = expenseByWallet[single.walletId] ?: 0L
                )
            )
        }

        val allWalletsCard = WalletCardData(
            walletId = null,
            name = "",
            type = null,
            iconKey = null,
            colorKey = null,
            balance = wallets.sumOf { it.currentBalance },
            cycleIncome = totalCycleIncome,
            cycleExpense = totalCycleExpense
        )

        val perWalletCards = wallets.map { wallet ->
            WalletCardData(
                walletId = wallet.walletId,
                name = wallet.name,
                type = wallet.type,
                iconKey = wallet.iconKey,
                colorKey = wallet.colorKey,
                balance = wallet.currentBalance,
                cycleIncome = incomeByWallet[wallet.walletId] ?: 0L,
                cycleExpense = expenseByWallet[wallet.walletId] ?: 0L
            )
        }

        return listOf(allWalletsCard) + perWalletCards
    }

    fun resolveSelectedCardIndex(cards: List<WalletCardData>, selectedWalletId: Long?): Int {
        if (cards.isEmpty() || selectedWalletId == null) return 0
        val index = cards.indexOfFirst { it.walletId == selectedWalletId }
        return if (index >= 0) index else 0
    }

    fun nextCardIndex(currentIndex: Int, totalCards: Int): Int {
        if (totalCards <= 1) return 0
        val safeCurrent = currentIndex.coerceIn(0, totalCards - 1)
        return (safeCurrent + 1) % totalCards
    }

    fun previousCardIndex(currentIndex: Int, totalCards: Int): Int {
        if (totalCards <= 1) return 0
        val safeCurrent = currentIndex.coerceIn(0, totalCards - 1)
        return (safeCurrent - 1 + totalCards) % totalCards
    }

    fun visibleStackIndices(
        currentIndex: Int,
        totalCards: Int,
        maxVisible: Int = 3
    ): List<Int> {
        if (totalCards <= 0 || maxVisible <= 0) return emptyList()
        val safeCurrent = currentIndex.coerceIn(0, totalCards - 1)
        val count = minOf(maxVisible, totalCards)
        return List(count) { offset -> (safeCurrent + offset) % totalCards }
    }
}
