package com.piecer.app.util.quickentry

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class DateResolution(
    val dateMillis: Long?,
    val remainingText: String,
    val matchedSpan: IntRange? = null,
    val matchedText: String? = null
)

object DateResolver {

    val dateKeywordsSet: Set<String> = setOf(
        "hari", "ini", "tadi", "pagi", "siang", "sore", "malam",
        "kemarin", "lusa", "besok", "tanggal", "minggu", "bulan", "lalu",
        "awal", "akhir", "pekan", "weekend",
        "senin", "selasa", "rabu", "kamis", "jumat", "sabtu"
    )

    private val dayOfWeekMap: Map<String, DayOfWeek> = mapOf(
        "senin" to DayOfWeek.MONDAY,
        "selasa" to DayOfWeek.TUESDAY,
        "rabu" to DayOfWeek.WEDNESDAY,
        "kamis" to DayOfWeek.THURSDAY,
        "jumat" to DayOfWeek.FRIDAY,
        "sabtu" to DayOfWeek.SATURDAY,
        "minggu" to DayOfWeek.SUNDAY
    )

    private val todayPhraseRegex = Regex(
        """\b(?:tadi\s+(?:pagi|siang|sore|malam)|(?:pagi|siang|sore|malam)\s+ini|hari\s+ini)\b"""
    )
    private val yesterdayBeforeRegex = Regex("""\bkemarin\s+lusa\b""")
    private val yesterdayPhraseRegex = Regex("""\bkemarin(?:\s+(?:pagi|siang|sore|malam))?\b""")
    private val dayAfterTomorrowRegex = Regex("""\blusa\b""")
    private val tomorrowRegex = Regex("""\bbesok\b""")
    private val relativeAgoRegex = Regex(
        """\b(\d+|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebulan|seminggu)\s+(hari|minggu|bulan)\s+(?:yang\s+)?lalu\b"""
    )
    private val singleUnitAgoRegex = Regex("""\b(seminggu|sebulan)\s+(?:yang\s+)?lalu\b""")
    private val startOfMonthRegex = Regex("""\bawal\s+bulan(?:\s+(lalu|kemarin))?\b""")
    private val weekendRegex = Regex("""\b(?:akhir\s+pekan|weekend)(?:\s+(kemarin|lalu))?\b""")
    private val lastWeekRegex = Regex("""\bminggu\s+lalu\b""")
    private val lastMonthRegex = Regex("""\bbulan\s+lalu\b""")
    private val dateDayRegex = Regex("""\btanggal\s+(\d{1,2})(?:\s+kemarin)?\b""")
    private val dayNameRegex = Regex(
        """\b(?:hari\s+)?(senin|selasa|rabu|kamis|jumat|sabtu|minggu)(?:\s+(?:kemarin|lalu))?\b"""
    )

    private val smallWordNumbers: Map<String, Long> = mapOf(
        "satu" to 1L, "dua" to 2L, "tiga" to 3L, "empat" to 4L, "lima" to 5L,
        "enam" to 6L, "tujuh" to 7L, "delapan" to 8L, "sembilan" to 9L, "sepuluh" to 10L
    )

    /**
     * Mengekstrak tanggal dari teks yang sudah dinormalisasi.
     *
     * Aturan "tanggal X":
     * - Menggunakan bulan berjalan dengan tanggal X (di-clamp ke jumlah hari di bulan tersebut).
     * - Bila X lebih besar dari tanggal hari ini (`day > today.dayOfMonth`), diasumsikan
     *   merujuk ke bulan lalu (di-clamp ke jumlah hari di bulan lalu).
     *
     * Tanggal masa depan (misal "lusa", "besok") menghasilkan `dateMillis` di masa depan
     * sehingga otomatis diperlakukan sebagai transaksi terjadwal oleh Piecer.
     */
    fun resolve(
        normalizedText: String,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DateResolution {
        if (normalizedText.isBlank()) {
            return DateResolution(dateMillis = null, remainingText = normalizedText)
        }

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        var working = normalizedText
        var resolvedDate: LocalDate? = null
        var matchedRange: IntRange? = null
        var matchedText: String? = null

        // 1. "tanggal X" / "tanggal X kemarin"
        val dateDayMatch = dateDayRegex.find(working)
        if (dateDayMatch != null) {
            val day = dateDayMatch.groupValues[1].toIntOrNull()
            if (day != null && day in 1..31) {
                resolvedDate = if (day > today.dayOfMonth) {
                    val lastMonth = today.minusMonths(1)
                    lastMonth.withDayOfMonth(day.coerceAtMost(lastMonth.lengthOfMonth()))
                } else {
                    today.withDayOfMonth(day.coerceAtMost(today.lengthOfMonth()))
                }
                matchedRange = dateDayMatch.range
                matchedText = dateDayMatch.value
                working = working.removeRange(dateDayMatch.range)
            }
        }

        // 2. "kemarin lusa" (harus sebelum "kemarin" dan "lusa")
        if (resolvedDate == null) {
            val m = yesterdayBeforeRegex.find(working)
            if (m != null) {
                resolvedDate = today.minusDays(2)
                matchedRange = m.range
                matchedText = m.value
                working = working.removeRange(m.range)
            }
        }

        // 3. Relatif angka: "3 hari lalu", "2 minggu lalu", "1 bulan lalu", "seminggu lalu"
        if (resolvedDate == null) {
            val mRel = relativeAgoRegex.find(working)
            if (mRel != null) {
                val countStr = mRel.groupValues[1]
                val unit = mRel.groupValues[2]
                val count = countStr.toLongOrNull() ?: smallWordNumbers[countStr]
                if (count != null && count > 0L) {
                    resolvedDate = when (unit) {
                        "hari" -> today.minusDays(count)
                        "minggu" -> today.minusWeeks(count)
                        "bulan" -> today.minusMonths(count)
                        else -> null
                    }
                    if (resolvedDate != null) {
                        matchedRange = mRel.range
                        matchedText = mRel.value
                        working = working.removeRange(mRel.range)
                    }
                }
            }
        }
        if (resolvedDate == null) {
            val mSingle = singleUnitAgoRegex.find(working)
            if (mSingle != null) {
                resolvedDate = when (mSingle.groupValues[1]) {
                    "seminggu" -> today.minusWeeks(1)
                    "sebulan" -> today.minusMonths(1)
                    else -> null
                }
                if (resolvedDate != null) {
                    matchedRange = mSingle.range
                    matchedText = mSingle.value
                    working = working.removeRange(mSingle.range)
                }
            }
        }

        // 4. "awal bulan" / "awal bulan lalu" & "akhir pekan" / "weekend"
        if (resolvedDate == null) {
            val mStart = startOfMonthRegex.find(working)
            if (mStart != null) {
                val isLast = mStart.groupValues[1].isNotEmpty()
                val baseMonth = if (isLast) today.minusMonths(1) else today
                resolvedDate = baseMonth.withDayOfMonth(1)
                matchedRange = mStart.range
                matchedText = mStart.value
                working = working.removeRange(mStart.range)
            }
        }
        if (resolvedDate == null) {
            val mWeekend = weekendRegex.find(working)
            if (mWeekend != null) {
                val isPast = mWeekend.groupValues[1].isNotEmpty()
                resolvedDate = if (!isPast && (today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY)) {
                    today
                } else {
                    today.with(TemporalAdjusters.previous(DayOfWeek.SATURDAY))
                }
                matchedRange = mWeekend.range
                matchedText = mWeekend.value
                working = working.removeRange(mWeekend.range)
            }
        }

        // 5. "minggu lalu" & "bulan lalu" (harus sebelum nama hari "minggu")
        if (resolvedDate == null) {
            val mWeek = lastWeekRegex.find(working)
            if (mWeek != null) {
                resolvedDate = today.minusWeeks(1)
                matchedRange = mWeek.range
                matchedText = mWeek.value
                working = working.removeRange(mWeek.range)
            } else {
                val mMonth = lastMonthRegex.find(working)
                if (mMonth != null) {
                    resolvedDate = today.minusMonths(1)
                    matchedRange = mMonth.range
                    matchedText = mMonth.value
                    working = working.removeRange(mMonth.range)
                }
            }
        }

        // 6. Nama hari ("senin kemarin", "hari rabu", "jumat kemarin") sebelum "kemarin" berdiri sendiri
        if (resolvedDate == null) {
            for (m in dayNameRegex.findAll(working)) {
                val dayWord = m.groupValues[1]
                // Hindari salah tafsir "2 minggu" sebagai hari Minggu
                if (dayWord == "minggu") {
                    val before = working.substring(0, m.range.first).trimEnd()
                    val lastWord = before.substringAfterLast(' ', before)
                    val isQuantityBefore = lastWord.all { it.isDigit() } && lastWord.isNotEmpty() ||
                        lastWord in NumberParser.numberWordsSet
                    if (isQuantityBefore && !m.value.contains("hari") && !m.value.contains("kemarin") && !m.value.contains("lalu")) {
                        continue
                    }
                }
                val dow = dayOfWeekMap[dayWord] ?: continue
                resolvedDate = today.with(TemporalAdjusters.previous(dow))
                matchedRange = m.range
                matchedText = m.value
                working = working.removeRange(m.range)
                break
            }
        }

        // 7. "kemarin [pagi/siang/sore/malam]", "lusa", "besok", "hari ini", "tadi pagi/siang/sore/malam"
        if (resolvedDate == null) {
            val mYesterday = yesterdayPhraseRegex.find(working)
            val mLusa = dayAfterTomorrowRegex.find(working)
            val mTomorrow = tomorrowRegex.find(working)
            val mToday = todayPhraseRegex.find(working)

            when {
                mYesterday != null -> {
                    resolvedDate = today.minusDays(1)
                    matchedRange = mYesterday.range
                    matchedText = mYesterday.value
                    working = working.removeRange(mYesterday.range)
                }
                mLusa != null -> {
                    resolvedDate = today.plusDays(2)
                    matchedRange = mLusa.range
                    matchedText = mLusa.value
                    working = working.removeRange(mLusa.range)
                }
                mTomorrow != null -> {
                    resolvedDate = today.plusDays(1)
                    matchedRange = mTomorrow.range
                    matchedText = mTomorrow.value
                    working = working.removeRange(mTomorrow.range)
                }
                mToday != null -> {
                    resolvedDate = today
                    matchedRange = mToday.range
                    matchedText = mToday.value
                    working = working.removeRange(mToday.range)
                }
            }
        }

        val dateMillis = resolvedDate?.atStartOfDay(zoneId)?.toInstant()?.toEpochMilli()
        val cleaned = working.replace(Regex("""\s+"""), " ").trim()
        return DateResolution(
            dateMillis = dateMillis,
            remainingText = cleaned,
            matchedSpan = matchedRange,
            matchedText = matchedText
        )
    }
}
