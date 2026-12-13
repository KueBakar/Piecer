package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import com.piecer.app.data.local.entity.WalletType

data class WalletResolution(
    val walletId: Long?,
    val toWalletId: Long?,
    val walletName: String?,
    val toWalletName: String?,
    val remainingText: String,
    val explicitlyMentioned: Boolean,
    val candidates: List<WalletCandidate> = emptyList(),
    val reason: String? = null
)

object WalletResolver {

    const val CONFIDENCE_THRESHOLD = 0.55f

    private val cashAliases = setOf("tunai", "cash", "kontan")
    private val ewalletAliases = setOf("gopay", "ovo", "dana", "shopeepay", "linkaja")
    private val bankAliases = setOf("bca", "bri", "bni", "mandiri", "jago", "seabank", "blu")

    val allKnownAliases: Set<String> = buildSet {
        addAll(cashAliases)
        addAll(ewalletAliases)
        addAll(bankAliases)
    }

    fun resolve(
        normalizedText: String,
        type: TransactionType,
        wallets: List<WalletEntity>,
        lastUsedWalletId: Long? = null,
        walletCorrections: Map<String, String> = emptyMap(),
        historyWalletMap: Map<String, Map<String, Int>> = emptyMap(),
        learningEnabled: Boolean = true
    ): WalletResolution {
        if (wallets.isEmpty() || normalizedText.isBlank()) {
            val fallback = lastUsedWalletId?.let { id -> wallets.firstOrNull { it.id == id } }
            return WalletResolution(
                walletId = fallback?.id,
                toWalletId = null,
                walletName = fallback?.name,
                toWalletName = null,
                remainingText = normalizedText,
                explicitlyMentioned = false
            )
        }

        var working = normalizedText
        val sortedWallets = wallets.sortedByDescending { it.name.length }

        if (type == TransactionType.TRANSFER) {
            var fromWallet: WalletEntity? = null
            var toWallet: WalletEntity? = null

            // 1. Cari "ke <dompet>" dan "dari <dompet>"
            for (wallet in sortedWallets) {
                val patterns = candidatePatternsForWallet(wallet)
                for (pat in patterns) {
                    val toRegex = Regex("""\bke\s+$pat\b""")
                    val fromRegex = Regex("""\bdari\s+$pat\b""")

                    if (toWallet == null) {
                        val m = toRegex.find(working)
                        if (m != null) {
                            toWallet = wallet
                            working = working.removeRange(m.range)
                            continue
                        }
                    }
                    if (fromWallet == null && wallet.id != toWallet?.id) {
                        val m = fromRegex.find(working)
                        if (m != null) {
                            fromWallet = wallet
                            working = working.removeRange(m.range)
                        }
                    }
                }
            }

            // 2. Cari dompet tanpa preposisi "dari"/"ke"
            for (wallet in sortedWallets) {
                if (wallet.id == fromWallet?.id || wallet.id == toWallet?.id) continue
                val match = findWalletInText(working, wallet)
                if (match != null) {
                    if (fromWallet == null && toWallet != null) {
                        fromWallet = wallet
                        working = working.removeRange(match.range)
                    } else if (toWallet == null) {
                        toWallet = wallet
                        working = working.removeRange(match.range)
                    }
                }
            }

            // Jika hanya toWallet yang ketemu dan fromWallet null, coba pakai lastUsedWalletId
            if (fromWallet == null && lastUsedWalletId != null) {
                val candidate = wallets.firstOrNull { it.id == lastUsedWalletId && it.id != toWallet?.id }
                if (candidate != null) fromWallet = candidate
            }

            val cleaned = working.replace(Regex("""\s+"""), " ").trim()
            return WalletResolution(
                walletId = fromWallet?.id,
                toWalletId = toWallet?.id,
                walletName = fromWallet?.name,
                toWalletName = toWallet?.name,
                remainingText = cleaned,
                explicitlyMentioned = fromWallet != null || toWallet != null
            )
        }

        // Non-transfer: kumpulkan semua kandidat dompet + skor (maks 3)
        var explicitMatch: Pair<WalletEntity, String>? = null
        val scoreMap = mutableMapOf<Long, WalletCandidate>()

        fun recordCandidate(wallet: WalletEntity, score: Float, source: WalletMatchSource, reason: String) {
            val prev = scoreMap[wallet.id]
            if (prev == null || score > prev.score) {
                scoreMap[wallet.id] = WalletCandidate(
                    walletId = wallet.id,
                    walletName = wallet.name,
                    score = score,
                    source = source,
                    reason = reason
                )
            }
        }

        // 1. Nama dompet / alias eksplisit
        for (wallet in sortedWallets) {
            val match = findWalletInText(working, wallet)
            if (match != null) {
                val matchedWord = match.value
                val isDirect = matchedWord.equals(wallet.name.trim(), ignoreCase = true)
                val source = if (isDirect) WalletMatchSource.DIRECT_NAME else WalletMatchSource.ALIAS
                val reason = "$matchedWord: dompet ${wallet.name} (nama dompet)"
                recordCandidate(wallet, 0.95f, source, reason)
                if (explicitMatch == null) {
                    explicitMatch = wallet to matchedWord
                    working = working.removeRange(match.range)
                }
            }
        }

        // 2. Koreksi dompet pengguna dari DataStore (bobot 0.88f)
        if (learningEnabled && walletCorrections.isNotEmpty()) {
            val tokens = working.split(Regex("""[\s,;+]+""")).filter { it.isNotEmpty() }
            for (key in walletCorrections.keys.sortedByDescending { it.length }) {
                val k = key.trim().lowercase()
                if (k.isEmpty()) continue
                val matched = if (k.contains(' ')) {
                    Regex("""\b${Regex.escape(k)}\b""").containsMatchIn(working)
                } else {
                    tokens.any { it == k }
                }
                if (matched) {
                    val targetWalletName = walletCorrections[key].orEmpty()
                    val wallet = findWalletByNameOrAlias(targetWalletName, sortedWallets)
                    if (wallet != null) {
                        recordCandidate(
                            wallet,
                            0.88f,
                            WalletMatchSource.LEARNED_PREFERENCE,
                            "terakhir kali kamu pakai ${wallet.name}"
                        )
                    }
                }
            }
        }

        // 3. Pemetaan merek -> dompet (mis. gofood/gojek -> GoPay bila ada)
        val workingTokens = working.split(Regex("""[\s,;+]+""")).filter { it.isNotEmpty() }
        for (token in workingTokens) {
            val brandEntry = BrandDictionary.walletMappedSingleBrands[token] ?: continue
            for (alias in brandEntry.walletAliases) {
                val wallet = findWalletByNameOrAlias(alias, sortedWallets)
                if (wallet != null) {
                    recordCandidate(
                        wallet,
                        0.85f,
                        WalletMatchSource.BRAND_SUGGESTION,
                        "$token: dompet ${wallet.name} (merek)"
                    )
                }
            }
        }
        for ((brandKey, brandRegex, brandEntry) in BrandDictionary.walletMappedMultiBrandPatterns) {
            if (brandRegex.containsMatchIn(normalizedText)) {
                for (alias in brandEntry.walletAliases) {
                    val wallet = findWalletByNameOrAlias(alias, sortedWallets)
                    if (wallet != null) {
                        recordCandidate(
                            wallet,
                            0.85f,
                            WalletMatchSource.BRAND_SUGGESTION,
                            "$brandKey: dompet ${wallet.name} (merek)"
                        )
                    }
                }
            }
        }

        // 4. Riwayat kata kunci -> dompet
        if (learningEnabled && historyWalletMap.isNotEmpty()) {
            val tokens = working.split(Regex("""[\s,;+]+""")).filter { it.length >= 3 }
            for (token in tokens) {
                val walletCounts = historyWalletMap[token] ?: continue
                val total = walletCounts.values.sum()
                if (total <= 0) continue
                for ((wName, count) in walletCounts) {
                    val wallet = findWalletByNameOrAlias(wName, sortedWallets) ?: continue
                    val dominance = count.toFloat() / total.toFloat()
                    val score = (0.72f + 0.12f * dominance).coerceAtMost(0.84f)
                    recordCandidate(
                        wallet,
                        score,
                        WalletMatchSource.HISTORY,
                        "$token: dompet ${wallet.name} (riwayat)"
                    )
                }
            }
        }

        // 5. Fuzzy match terhadap nama dompet (bila belum ada kecocokan eksplisit)
        if (explicitMatch == null) {
            val fuzzyMatch = findFuzzyWalletInText(working, sortedWallets)
            if (fuzzyMatch != null) {
                val (wallet, range, dist, token) = fuzzyMatch
                val score = if (dist == 1) 0.62f else 0.48f
                recordCandidate(
                    wallet,
                    score,
                    WalletMatchSource.FUZZY_NAME,
                    "$token: dompet ${wallet.name} (mirip)"
                )
                if (score >= CONFIDENCE_THRESHOLD) {
                    working = working.removeRange(range)
                }
            }
        }

        val candidates = scoreMap.values
            .sortedByDescending { it.score }
            .take(3)

        val top = candidates.firstOrNull()
        val cleaned = working.replace(Regex("""\s+"""), " ").trim()

        if (top != null && top.score >= CONFIDENCE_THRESHOLD) {
            return WalletResolution(
                walletId = top.walletId,
                toWalletId = null,
                walletName = top.walletName,
                toWalletName = null,
                remainingText = cleaned,
                explicitlyMentioned = explicitMatch != null || top.source == WalletMatchSource.FUZZY_NAME || top.source == WalletMatchSource.BRAND_SUGGESTION,
                candidates = candidates,
                reason = top.reason
            )
        }

        val fallback = lastUsedWalletId?.let { id -> wallets.firstOrNull { it.id == id } }
        val finalCandidates = if (candidates.isEmpty() && fallback != null) {
            listOf(
                WalletCandidate(
                    walletId = fallback.id,
                    walletName = fallback.name,
                    score = 0.55f,
                    source = WalletMatchSource.LAST_USED,
                    reason = "dompet ${fallback.name} (terakhir dipakai)"
                )
            )
        } else {
            candidates
        }

        return WalletResolution(
            walletId = fallback?.id,
            toWalletId = null,
            walletName = fallback?.name,
            toWalletName = null,
            remainingText = cleaned,
            explicitlyMentioned = false,
            candidates = finalCandidates,
            reason = fallback?.let { "dompet ${it.name} (terakhir dipakai)" }
        )
    }

    private fun findWalletByNameOrAlias(target: String, wallets: List<WalletEntity>): WalletEntity? {
        val clean = target.trim().lowercase()
        if (clean.isEmpty()) return null
        wallets.firstOrNull { it.name.trim().equals(clean, ignoreCase = true) }?.let { return it }
        return wallets.firstOrNull {
            val w = it.name.trim().lowercase()
            w.contains(clean) || clean.contains(w)
        }
    }

    fun countDistinctWalletsMentioned(normalizedText: String, wallets: List<WalletEntity>): Int {
        if (wallets.isEmpty() || normalizedText.isBlank()) return 0
        val matchedIds = mutableSetOf<Long>()
        for (wallet in wallets.sortedByDescending { it.name.length }) {
            if (findWalletInText(normalizedText, wallet) != null) {
                matchedIds += wallet.id
            }
        }
        return matchedIds.size
    }

    private fun findWalletInText(text: String, wallet: WalletEntity): MatchResult? {
        for (pat in candidatePatternsForWallet(wallet)) {
            val regex = Regex("""\b$pat\b""")
            val match = regex.find(text)
            if (match != null) return match
        }
        return null
    }

    private fun candidatePatternsForWallet(wallet: WalletEntity): List<String> {
        val nameLower = wallet.name.trim().lowercase()
        if (nameLower.isEmpty()) return emptyList()
        val patterns = mutableListOf(Regex.escape(nameLower))

        if (wallet.type == WalletType.CASH || cashAliases.any { nameLower.contains(it) }) {
            cashAliases.forEach { alias ->
                if (alias != nameLower) patterns += Regex.escape(alias)
            }
        }
        if (wallet.type == WalletType.EWALLET) {
            ewalletAliases.forEach { alias ->
                if (nameLower.contains(alias) || alias.contains(nameLower)) {
                    patterns += Regex.escape(alias)
                }
            }
        }
        if (wallet.type == WalletType.BANK) {
            bankAliases.forEach { alias ->
                if (nameLower.contains(alias) || alias.contains(nameLower)) {
                    patterns += Regex.escape(alias)
                }
            }
        }
        return patterns.distinct()
    }

    private data class FuzzyWalletMatch(
        val wallet: WalletEntity,
        val range: IntRange,
        val dist: Int,
        val token: String
    )

    private fun findFuzzyWalletInText(
        text: String,
        wallets: List<WalletEntity>
    ): FuzzyWalletMatch? {
        val tokenRegex = Regex("""[a-z0-9]+""")
        for (m in tokenRegex.findAll(text)) {
            val token = m.value
            if (token.length < 4 || token.any { it.isDigit() }) continue
            for (wallet in wallets) {
                val wName = wallet.name.trim().lowercase()
                if (wName.length < 4 || wName.contains(' ')) continue
                val maxDist = if (wName.length >= 7) 2 else 1
                val dist = Normalizer.levenshteinDistance(token, wName, maxDist)
                if (dist in 1..maxDist) {
                    return FuzzyWalletMatch(wallet, m.range, dist, token)
                }
            }
        }
        return null
    }
}
