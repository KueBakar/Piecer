package com.piecer.app.util

import kotlin.random.Random

data class SelectedReminderMessage(
    val index: Int,
    val text: String
)

object ReminderMessagePicker {

    fun pickMessage(
        messages: List<String>,
        lastIndex: Int,
        streakDays: Int = 0,
        streakPrefixTemplate: String? = null,
        randomIndex: (Int) -> Int = { bound -> Random.nextInt(bound) }
    ): SelectedReminderMessage {
        if (messages.isEmpty()) {
            val fallback = if (streakDays >= 2 && !streakPrefixTemplate.isNullOrBlank()) {
                String.format(streakPrefixTemplate, streakDays)
            } else {
                ""
            }
            return SelectedReminderMessage(index = -1, text = fallback)
        }

        val chosenIndex = if (messages.size == 1) {
            0
        } else {
            val candidateCount = messages.size - 1
            val raw = randomIndex(candidateCount).coerceIn(0, candidateCount - 1)
            if (lastIndex in messages.indices && raw >= lastIndex) {
                raw + 1
            } else {
                raw
            }
        }

        val baseText = messages[chosenIndex]
        val finalText = if (streakDays >= 2 && !streakPrefixTemplate.isNullOrBlank()) {
            val streakPrefix = String.format(streakPrefixTemplate, streakDays)
            "$streakPrefix $baseText"
        } else {
            baseText
        }

        return SelectedReminderMessage(index = chosenIndex, text = finalText)
    }
}
