package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.DebtDirection
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import java.time.ZoneId

object DebtIntentParser {

    private val nonPersonWords: Set<String> = setOf(
        "aku", "saya", "kami", "kita", "dia", "mereka", "kamu", "anda",
        "ke", "dari", "di", "untuk", "buat", "sama", "dengan", "yang", "dan",
        "pakai", "via", "sudah", "belum", "mau", "akan", "lagi", "tadi", "kemarin",
        "hari", "ini", "besok", "lusa", "total", "semua", "jadi", "beli", "bayar",
        "cicil", "lunasi", "utang", "piutang", "pinjam", "pinjamin", "kasih", "terima",
        "uang", "duit", "dana", "saldo", "tunai", "cash", "transfer", "nominal"
    )

    // 3. Bayar utang ke/ke seseorang: "bayar utang ke ani 50rb", "cicil utang ani 50rb", "lunasi utang ke ani 50rb"
    private val payMyDebtRegex = Regex(
        """\b(?:bayar|cicil|lunasi)\s+utang(?:\s+(?:ke|sama|pada|untuk))?\s+([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)"""
    )

    // 4a. Terima pembayaran piutang: "terima bayar utang dari budi 20rb", "budi bayar utang 20rb"
    private val receiveDebtPaymentRegex = Regex(
        """\bterima\s+(?:bayar\s+utang|pembayaran|cicilan)(?:\s+dari)?\s+([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)"""
    )

    // 1. Piutang (meminjami orang lain): "pinjemin/pinjamin budi 50rb", "kasih pinjam budi 50rb", "piutang budi 50rb"
    private val lendToPersonRegex = Regex(
        """\b(?:pinjamin|kasih\s+pinjam|piutang)(?:\s+(?:ke|sama|untuk|buat))?\s+([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)"""
    )
    private val personBorrowedRegex = Regex(
        """^([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)\s+(?:pinjam|utang)\b"""
    )

    // 2. Utang (meminjam dari orang lain): "utang ke ani 100rb", "pinjam ke ani 100rb", "pinjam dari ani 100rb"
    private val borrowFromPersonRegex = Regex(
        """\b(?:utang|pinjam)(?:\s+(?:ke|dari|sama|pada))?\s+([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)"""
    )

    // 4b. "<Nama> bayar [utang] 20rb" / "<Nama> cicil [utang] 20rb"
    private val personPaidRegex = Regex(
        """^([a-z][a-z0-9]*(?:\s+[a-z][a-z0-9]*)?)\s+(?:bayar|cicil|lunasi)(?:\s+(?:utang|piutang))?\b"""
    )

    fun parse(
        normalizedText: String,
        wallets: List<WalletEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DebtIntent? {
        if (normalizedText.isBlank()) return null

        val dateRes = DateResolver.resolve(normalizedText, nowMillis, zoneId)
        val amountRes = AmountExtractor.extract(dateRes.remainingText)
        val walletRes = WalletResolver.resolve(
            normalizedText = amountRes.remainingText,
            type = TransactionType.EXPENSE,
            wallets = wallets,
            lastUsedWalletId = null
        )

        val working = walletRes.remainingText.trim()
        if (working.isEmpty()) return null

        val walletId = if (walletRes.explicitlyMentioned) walletRes.walletId else null
        val walletName = if (walletRes.explicitlyMentioned) walletRes.walletName else null

        fun buildIntent(
            action: DebtIntentAction,
            direction: DebtDirection,
            rawPerson: String,
            reasonTag: String
        ): DebtIntent? {
            val person = cleanPersonName(rawPerson) ?: return null
            val reasons = buildList {
                add(reasonTag)
                if (walletName != null) {
                    add("${walletName.lowercase()}: dompet $walletName (nama dompet)")
                }
            }
            return DebtIntent(
                action = action,
                direction = direction,
                personName = person,
                amount = amountRes.amount,
                walletId = walletId,
                walletName = walletName,
                dateMillis = dateRes.dateMillis,
                note = normalizedText.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                reasons = reasons
            )
        }

        // Urutan prioritas:
        // 1. Bayar utang ke Ani
        payMyDebtRegex.find(working)?.let { m ->
            return buildIntent(
                action = DebtIntentAction.PAYMENT,
                direction = DebtDirection.I_OWE,
                rawPerson = m.groupValues[1],
                reasonTag = "bayar utang: catat pembayaran hutang"
            )
        }

        // 2. Terima bayar utang dari Budi
        receiveDebtPaymentRegex.find(working)?.let { m ->
            return buildIntent(
                action = DebtIntentAction.PAYMENT,
                direction = DebtDirection.OWE_ME,
                rawPerson = m.groupValues[1],
                reasonTag = "pembayaran piutang"
            )
        }

        // 3. Pinjemin Budi / kasih pinjam Budi / piutang Budi
        lendToPersonRegex.find(working)?.let { m ->
            return buildIntent(
                action = DebtIntentAction.CREATE,
                direction = DebtDirection.OWE_ME,
                rawPerson = m.groupValues[1],
                reasonTag = "pinjamin: catat sebagai piutang"
            )
        }

        // 4. Budi pinjam / Budi utang
        personBorrowedRegex.find(working)?.let { m ->
            return buildIntent(
                action = DebtIntentAction.CREATE,
                direction = DebtDirection.OWE_ME,
                rawPerson = m.groupValues[1],
                reasonTag = "piutang: orang lain meminjam"
            )
        }

        // 5. Utang ke Ani / pinjam dari Ani
        borrowFromPersonRegex.find(working)?.let { m ->
            return buildIntent(
                action = DebtIntentAction.CREATE,
                direction = DebtDirection.I_OWE,
                rawPerson = m.groupValues[1],
                reasonTag = "utang: catat sebagai hutang"
            )
        }

        // 6. Budi bayar 20rb / Budi cicil 20rb (harus ada nominal agar tidak bentrok dengan kalimat biasa)
        if (amountRes.amount != null) {
            personPaidRegex.find(working)?.let { m ->
                val rawPerson = m.groupValues[1]
                val personTokens = rawPerson.split(Regex("""\s+"""))
                // Pastikan bukan kata kerja/benda umum atau kategori
                if (personTokens.none {
                        it in nonPersonWords ||
                            it in CategoryResolver.allDictionarySingleWords ||
                            it in BrandDictionary.allBrandSingleWords
                    }
                ) {
                    return buildIntent(
                        action = DebtIntentAction.PAYMENT,
                        direction = DebtDirection.OWE_ME,
                        rawPerson = rawPerson,
                        reasonTag = "pembayaran piutang dari ${rawPerson.trim()}"
                    )
                }
            }
        }

        return null
    }

    private fun cleanPersonName(raw: String): String? {
        val tokens = raw.trim()
            .split(Regex("""\s+"""))
            .filter { it.isNotEmpty() && it !in nonPersonWords && !it.all { ch -> ch.isDigit() } }
            .take(2)
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { part ->
            part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
        }
    }
}
