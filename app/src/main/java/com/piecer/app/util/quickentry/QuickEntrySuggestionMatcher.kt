package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity

data class QuickEntryHistorySuggestion(
    val keyword: String,
    val note: String,
    val amount: Long,
    val type: TransactionType,
    val categoryId: Long?,
    val categoryName: String?,
    val walletId: Long?,
    val walletName: String?,
    val displayLabel: String,
    val quickText: String
)

object QuickEntrySuggestionMatcher {

    fun buildFromTransactions(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        walletsById: Map<Long, WalletEntity>,
        maxItems: Int = 100
    ): List<QuickEntryHistorySuggestion> {
        if (transactions.isEmpty()) return emptyList()

        val sorted = transactions.sortedByDescending { it.date }
        val seenKeys = HashSet<String>()
        val result = ArrayList<QuickEntryHistorySuggestion>()

        for (tx in sorted) {
            if (result.size >= maxItems) break
            if (tx.type == TransactionType.TRANSFER || tx.amount <= 0L) continue
            val noteTrimmed = tx.note.trim()
            if (noteTrimmed.length < 2) continue

            val keyword = CategoryResolver.extractPrimaryNoteKeyword(noteTrimmed)
                .ifBlank { noteTrimmed.lowercase() }
            val dedupKey = "${noteTrimmed.lowercase()}|${tx.amount}|${tx.categoryId}|${tx.walletId}"
            if (!seenKeys.add(dedupKey)) continue

            val catName = tx.categoryId?.let { categoriesById[it]?.name }
            val walletName = walletsById[tx.walletId]?.name
            val compactAmount = formatCompactAmount(tx.amount)

            val notePart = noteTrimmed.lowercase()
            val head = "$notePart $compactAmount"
            val parts = buildList {
                add(head)
                if (!catName.isNullOrBlank()) add(catName)
                if (!walletName.isNullOrBlank()) add(walletName)
            }
            val quickText = buildString {
                append(notePart)
                append(' ')
                append(compactAmount)
                if (!walletName.isNullOrBlank()) {
                    append(' ')
                    append(walletName)
                }
            }

            result += QuickEntryHistorySuggestion(
                keyword = keyword,
                note = noteTrimmed,
                amount = tx.amount,
                type = tx.type,
                categoryId = tx.categoryId,
                categoryName = catName,
                walletId = tx.walletId,
                walletName = walletName,
                displayLabel = parts.joinToString(", "),
                quickText = quickText
            )
        }
        return result
    }

    fun match(
        query: String,
        suggestions: List<QuickEntryHistorySuggestion>,
        limit: Int = 3
    ): List<QuickEntryHistorySuggestion> {
        if (query.isBlank() || query.contains('\n')) return emptyList()
        val trimmed = query.trim().lowercase()
        if (trimmed.length < 2) return emptyList()

        val tokens = trimmed.split(Regex("""\s+""")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()

        return suggestions
            .asSequence()
            .filter { item ->
                val noteLower = item.note.lowercase()
                val kwLower = item.keyword.lowercase()
                val alreadyExact = trimmed == item.quickText.lowercase()
                !alreadyExact && (
                    noteLower.startsWith(trimmed) ||
                        kwLower.startsWith(trimmed) ||
                        tokens.any { t ->
                            !t.all { it.isDigit() } &&
                                (noteLower.startsWith(t) || kwLower.startsWith(t) || noteLower.contains(t))
                        }
                    )
            }
            .distinctBy { it.displayLabel }
            .take(limit)
            .toList()
    }

    fun formatCompactAmount(amount: Long): String {
        if (amount >= 1_000_000L && amount % 1_000_000L == 0L) {
            return "${amount / 1_000_000L}jt"
        }
        if (amount >= 1_000_000L && amount % 100_000L == 0L) {
            val whole = amount / 1_000_000L
            val tenth = (amount % 1_000_000L) / 100_000L
            return "$whole,${tenth}jt"
        }
        if (amount >= 1_000L && amount % 1_000L == 0L) {
            return "${amount / 1_000L}k"
        }
        val digits = amount.toString()
        val sb = StringBuilder("Rp")
        val len = digits.length
        for (i in 0 until len) {
            sb.append(digits[i])
            val rem = len - 1 - i
            if (rem > 0 && rem % 3 == 0) sb.append('.')
        }
        return sb.toString()
    }
}
