package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity

enum class QuickEntryTokenKind {
    AMOUNT_INCOME,
    AMOUNT_EXPENSE,
    AMOUNT_NEUTRAL,
    CATEGORY,
    WALLET,
    DATE,
    NOTE
}

data class QuickEntryTokenSpan(
    val range: IntRange,
    val kind: QuickEntryTokenKind
)

data class QuickEntryHighlightResult(
    val sourceText: String,
    val spans: List<QuickEntryTokenSpan>
)

object QuickEntryTokenHighlighter {

    const val DEFAULT_DEBOUNCE_MS = 80L

    private val rpPrefixRegex = Regex("""(?i)\b(?:rp|idr)\.?\s*$""")

    private val datePatterns: List<Regex> = listOf(
        Regex("""(?i)\btanggal\s+\d{1,2}(?:\s+kemarin)?\b"""),
        Regex("""(?i)\bkemarin\s+lusa\b"""),
        Regex("""(?i)\b(?:\d+|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebulan|seminggu)\s+(?:hari|minggu|bulan)\s+(?:yang\s+)?lalu\b"""),
        Regex("""(?i)\b(?:seminggu|sebulan)\s+(?:yang\s+)?lalu\b"""),
        Regex("""(?i)\bawal\s+bulan(?:\s+(?:lalu|kemarin))?\b"""),
        Regex("""(?i)\b(?:akhir\s+pekan|weekend)(?:\s+(?:kemarin|lalu))?\b"""),
        Regex("""(?i)\b(?:minggu|bulan)\s+lalu\b"""),
        Regex("""(?i)\b(?:tadi\s+(?:pagi|siang|sore|malam)|(?:pagi|siang|sore|malam)\s+ini|hari\s+ini)\b"""),
        Regex("""(?i)\bkemarin(?:\s+(?:pagi|siang|sore|malam))?\b"""),
        Regex("""(?i)\b(?:lusa|besok)\b"""),
        Regex("""(?i)\b(?:hari\s+)?(?:senin|selasa|rabu|kamis|jumat|sabtu|minggu)(?:\s+(?:kemarin|lalu))?\b""")
    )

    private val wordRegex = Regex("""[^\s,;+]+""")

    private val connectorWords = setOf(
        "di", "ke", "dari", "pakai", "pake", "via", "untuk", "buat",
        "sama", "dengan", "yang", "dan", "atau", "terus", "lalu", "total", "semua", "jadi"
    )

    fun highlight(
        rawInput: String,
        type: TransactionType,
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>
    ): QuickEntryHighlightResult {
        if (rawInput.isEmpty()) {
            return QuickEntryHighlightResult(sourceText = rawInput, spans = emptyList())
        }

        val spans = mutableListOf<QuickEntryTokenSpan>()
        val occupied = mutableListOf<IntRange>()

        fun overlapsOccupied(range: IntRange): Boolean {
            return occupied.any { it.first <= range.last && range.first <= it.last }
        }

        fun claim(range: IntRange, kind: QuickEntryTokenKind) {
            if (range.first < 0 || range.last >= rawInput.length || range.first > range.last) return
            if (overlapsOccupied(range)) return
            occupied += range
            spans += QuickEntryTokenSpan(range = range, kind = kind)
        }

        // 1. Nominal (termasuk awalan Rp/IDR bila ada)
        val amountKind = when (type) {
            TransactionType.INCOME -> QuickEntryTokenKind.AMOUNT_INCOME
            TransactionType.EXPENSE -> QuickEntryTokenKind.AMOUNT_EXPENSE
            TransactionType.TRANSFER -> QuickEntryTokenKind.AMOUNT_NEUTRAL
        }
        val lowered = rawInput.lowercase()
        val numberMatches = if (lowered.length == rawInput.length) {
            NumberParser.findAllNumbers(lowered)
        } else {
            emptyList()
        }
        for (match in numberMatches) {
            if (!match.hasMoneyUnit && match.value < 100L) continue
            var start = match.range.first
            if (start > 0) {
                val prefix = rawInput.substring(0, start)
                val rpMatch = rpPrefixRegex.find(prefix)
                if (rpMatch != null) {
                    start = rpMatch.range.first
                }
            }
            claim(start..match.range.last, amountKind)
        }

        // 2. Tanggal
        for (pattern in datePatterns) {
            for (match in pattern.findAll(rawInput)) {
                claim(match.range, QuickEntryTokenKind.DATE)
            }
        }

        // 3. Dompet (nama dompet pengguna + alias dikenal)
        val walletTokens = buildSet {
            wallets.forEach { w ->
                val name = w.name.trim()
                if (name.isNotEmpty()) add(name)
            }
            addAll(WalletResolver.allKnownAliases)
        }.sortedByDescending { it.length }

        for (token in walletTokens) {
            val regex = Regex("""(?i)\b${Regex.escape(token)}\b""")
            for (match in regex.findAll(rawInput)) {
                claim(match.range, QuickEntryTokenKind.WALLET)
            }
        }

        // 4. Kategori (nama kategori aktif)
        if (type != TransactionType.TRANSFER) {
            val categoryNames = categories
                .filter { !it.isArchived }
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
                .sortedByDescending { it.length }
            for (catName in categoryNames) {
                val regex = Regex("""(?i)\b${Regex.escape(catName)}\b""")
                for (match in regex.findAll(rawInput)) {
                    claim(match.range, QuickEntryTokenKind.CATEGORY)
                }
            }
        }

        // 5. Catatan (kata-kata tersisa non-konektor)
        for (match in wordRegex.findAll(rawInput)) {
            val word = match.value.trim(',', '.', '-', ';', '+', ':', '(', ')')
            if (word.isEmpty()) continue
            if (word.lowercase() in connectorWords) continue
            if (!overlapsOccupied(match.range)) {
                claim(match.range, QuickEntryTokenKind.NOTE)
            }
        }

        return QuickEntryHighlightResult(
            sourceText = rawInput,
            spans = spans.sortedBy { it.range.first }
        )
    }
}
