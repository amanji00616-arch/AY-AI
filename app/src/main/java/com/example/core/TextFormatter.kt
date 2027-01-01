package com.example.core

/**
 * Pure offline text formatting & analytics utilities for the Smart Tools Center.
 */
object TextFormatter {
    data class TextStats(
        val words: Int,
        val characters: Int,
        val charactersNoSpaces: Int,
        val lines: Int,
        val readingMinutes: Int
    )

    fun analyze(text: String): TextStats {
        if (text.isBlank()) return TextStats(0, text.length, text.replace(Regex("\\s"), "").length, 0, 0)
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val lines = text.lines().size
        val mins = ((words + 199) / 200).coerceAtLeast(1)
        return TextStats(
            words = words,
            characters = text.length,
            charactersNoSpaces = text.replace(Regex("\\s"), "").length,
            lines = lines,
            readingMinutes = mins
        )
    }

    fun toUpper(text: String): String = text.uppercase()
    fun toLower(text: String): String = text.lowercase()

    fun toTitleCase(text: String): String =
        text.lowercase().split(Regex("(\\s+)")).joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }.replace(Regex("\\s+"), " ").trim()

    fun toSentenceCase(text: String): String {
        val sb = StringBuilder()
        var capitalizeNext = true
        for (ch in text.lowercase()) {
            if (capitalizeNext && ch.isLetter()) {
                sb.append(ch.uppercaseChar())
                capitalizeNext = false
            } else {
                sb.append(ch)
            }
            if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') {
                capitalizeNext = true
            }
        }
        return sb.toString()
    }

    fun cleanWhitespace(text: String): String =
        text.lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    fun toBulletList(text: String): String =
        text.lines()
            .map { it.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n") { "• $it" }

    fun removeDuplicates(text: String): String =
        text.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
}
