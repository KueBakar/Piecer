package com.piecer.app.util.quickentry

object ShareTextSanitizer {

    const val MAX_SHARED_TEXT_LENGTH = 2000

    fun sanitize(raw: String?): String? {
        if (raw.isNullOrBlank()) return null

        val normalizedNewlines = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val sb = StringBuilder(normalizedNewlines.length.coerceAtMost(MAX_SHARED_TEXT_LENGTH))
        for (ch in normalizedNewlines) {
            if (sb.length >= MAX_SHARED_TEXT_LENGTH) break
            val isAllowedControl = ch == '\n' || ch == '\t'
            val isControl = ch.code < 0x20 || ch.code == 0x7F || (ch.code in 0x202A..0x202E) || (ch.code in 0x2066..0x2069)
            if (!isControl || isAllowedControl) {
                sb.append(ch)
            }
        }

        val cleaned = sb.toString().trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.length > MAX_SHARED_TEXT_LENGTH) {
            cleaned.substring(0, MAX_SHARED_TEXT_LENGTH)
        } else {
            cleaned
        }
    }
}
