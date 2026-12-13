package com.piecer.app.util.quickentry

data class QuickEntryBatchLine(
    val lineIndex: Int,
    val rawLine: String,
    val parsedEntry: ParsedEntry?,
    val isUnreadable: Boolean
)

data class QuickEntryBatchResult(
    val items: List<QuickEntryBatchLine>,
    val isMultiLine: Boolean,
    val truncatedCount: Int
)

object QuickEntryBatchSplitter {

    const val MAX_BATCH_ENTRIES = 50
    private val lineSplitRegex = Regex("""\r?\n""")
    private val bulletPrefixRegex = Regex("""^\s*(?:[-*•]+|\d+[.)])\s*""")

    fun shouldTreatAsBatch(input: String): Boolean {
        if (input.isBlank()) return false
        val lines = extractCandidateLines(input)
        return lines.size > 1
    }

    fun extractCandidateLines(input: String): List<String> {
        if (input.isBlank()) return emptyList()
        return input
            .split(lineSplitRegex)
            .map { line -> bulletPrefixRegex.replace(line, "").trim() }
            .filter { it.isNotEmpty() }
    }

    fun parseBatch(
        input: String,
        context: QuickEntryContext = QuickEntryContext(),
        maxEntries: Int = MAX_BATCH_ENTRIES
    ): QuickEntryBatchResult {
        val allLines = extractCandidateLines(input)
        if (allLines.isEmpty()) {
            return QuickEntryBatchResult(
                items = emptyList(),
                isMultiLine = false,
                truncatedCount = 0
            )
        }

        val cappedLimit = maxEntries.coerceAtLeast(1)
        val items = mutableListOf<QuickEntryBatchLine>()
        var processedLineCount = 0

        for ((idx, line) in allLines.withIndex()) {
            if (items.size >= cappedLimit) break
            processedLineCount = idx + 1

            val result = QuickEntryPipeline.parse(line, context)
            val validEntries = result.entries.filter { entry ->
                entry.amount != null && entry.amount > 0L
            }

            if (validEntries.isEmpty()) {
                items += QuickEntryBatchLine(
                    lineIndex = idx,
                    rawLine = line,
                    parsedEntry = result.entries.firstOrNull(),
                    isUnreadable = true
                )
            } else {
                for (entry in validEntries) {
                    if (items.size >= cappedLimit) break
                    items += QuickEntryBatchLine(
                        lineIndex = idx,
                        rawLine = line,
                        parsedEntry = entry,
                        isUnreadable = false
                    )
                }
            }
        }

        val truncated = (allLines.size - processedLineCount).coerceAtLeast(0)
        return QuickEntryBatchResult(
            items = items,
            isMultiLine = allLines.size > 1,
            truncatedCount = truncated
        )
    }
}
