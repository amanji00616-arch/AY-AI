package com.example.data.voice

import com.example.core.MathFormatter

enum class SpeechLang {
    HINDI,
    ENGLISH
}

data class SpeechSegment(
    val text: String,
    val lang: SpeechLang,
    val pauseAfterMs: Long = 80L
)

/**
 * Splits mixed-language Hindi, English, and Hinglish responses into ordered speech segments
 * so each segment is spoken by the best matching TTS voice (Hindi voice for Devanagari and
 * Romanized Hindi phrases; English voice for English words/phrases) without translating.
 */
object VoiceLanguageSegmenter {

    private val COMMON_HINGLISH_WORDS = setOf(
        "hai", "hain", "hoon", "hu", "ho", "tha", "thi", "the", "hoga", "hogi", "honge",
        "nahi", "nahin", "nhi", "mat", "bhi", "aur", "ya", "lekin", "par", "kyunki", "toh",
        "kya", "kyun", "kyu", "kaise", "kaisa", "kaisi", "kab", "kahan", "kaha", "kaun", "kon",
        "mera", "meri", "mere", "tera", "teri", "tere", "tumhara", "tumhari", "tumhare",
        "aapka", "aapki", "aapke", "hamara", "hamari", "hamare", "apna", "apni", "apne",
        "mujhe", "tujhe", "tumhe", "aapko", "hume", "hum", "main", "mein", "mai", "tu", "tum", "aap",
        "bhai", "yaar", "dost", "bro", "arrey", "arre", "ohooo", "accha", "acha", "theek", "thik",
        "chalo", "sun", "suno", "dekho", "dekh", "batao", "bata", "karna", "karo", "kar", "kiya",
        "karta", "karti", "karte", "raha", "rahi", "rahe", "hua", "hui", "hue", "gaya", "gayi", "gaye",
        "baat", "kaam", "samajh", "seekhte", "banaya", "banti", "mil", "milega", "bahut", "bohot",
        "thoda", "zyada", "jyada", "bilkul", "ekdum", "zaroor", "shukriya", "dhanyawad", "namaste",
        "koi", "sab", "kuch", "yeh", "ye", "woh", "wo", "iska", "uska", "isliye", "agar", "jab",
        "tab", "ab", "abhi", "aaj", "kal", "phir", "fir", "wala", "wali", "wale", "ke", "ka", "ki",
        "ko", "se", "ne", "pe", "tak", "sath", "saath", "galti", "maza", "mazak", "sahi", "galat"
    )

    fun cleanTextForSpeech(raw: String): String {
        val noCode = raw.replace(Regex("```[\\s\\S]*?```"), " Code block available on screen. ")
        val mathClean = MathFormatter.cleanLatexToReadable(noCode)
            .replace("×", " times ")
            .replace("÷", " divided by ")
            .replace("√", " square root ")
            .replace("²", " squared")
            .replace("³", " cubed")
            .replace("≠", " not equal to ")
            .replace("≤", " less than or equal to ")
            .replace("≥", " greater than or equal to ")

        return mathClean
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("[*_#`~>|]+"), " ")
            // Remove standalone pictographic emojis so TTS doesn't say "face with tears of joy"
            .replace(Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Segments text into ordered Hindi/English speech chunks while preserving natural pauses.
     */
    fun segment(rawText: String, preferredLanguageTag: String = "en-IN"): List<SpeechSegment> {
        val cleaned = cleanTextForSpeech(rawText)
        if (cleaned.isEmpty()) return emptyList()

        val defaultLang = if (preferredLanguageTag.lowercase().startsWith("hi")) {
            SpeechLang.HINDI
        } else {
            SpeechLang.ENGLISH
        }

        // First split into sentences keeping sentence-ending punctuation for natural pauses
        val sentences = cleaned
            .split(Regex("(?<=[.!?।\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val segments = mutableListOf<SpeechSegment>()
        for (sentence in sentences) {
            val hasDevanagari = sentence.any { it.isDevanagariChar() }
            val hasLatinLetter = sentence.any { it in 'a'..'z' || it in 'A'..'Z' }

            when {
                // Pure Hindi sentence
                hasDevanagari && !hasLatinLetter -> {
                    segments.addAll(chunkLongSegment(sentence, SpeechLang.HINDI, 240L))
                }
                // Mixed Devanagari + English sentence (e.g. "भाई, आपका AI Assistant अब Ready है!")
                hasDevanagari && hasLatinLetter -> {
                    segments.addAll(splitMixedScriptSentence(sentence))
                }
                // Pure Latin sentence: check whether it is Romanized Hinglish or English
                else -> {
                    val detected = classifyLatinSentence(sentence, defaultLang)
                    segments.addAll(chunkLongSegment(sentence, detected, 240L))
                }
            }
        }
        return segments
    }

    private fun splitMixedScriptSentence(sentence: String): List<SpeechSegment> {
        val tokens = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }
        val result = mutableListOf<SpeechSegment>()
        var currentLang: SpeechLang? = null
        val buffer = StringBuilder()

        fun flush(pauseMs: Long) {
            val text = buffer.toString().trim()
            if (text.isNotEmpty() && currentLang != null) {
                result.add(SpeechSegment(text = text, lang = currentLang!!, pauseAfterMs = pauseMs))
            }
            buffer.clear()
        }

        for (token in tokens) {
            val tokenHasDevanagari = token.any { it.isDevanagariChar() }
            val tokenHasLatin = token.any { it in 'a'..'z' || it in 'A'..'Z' }
            val tokenLang = when {
                tokenHasDevanagari -> SpeechLang.HINDI
                tokenHasLatin -> SpeechLang.ENGLISH
                else -> currentLang ?: SpeechLang.HINDI // Keep numbers/punctuation attached cleanly
            }

            if (currentLang != null && tokenLang != currentLang) {
                flush(pauseMs = 55L)
            }
            currentLang = tokenLang
            if (buffer.isNotEmpty()) buffer.append(' ')
            buffer.append(token)
        }
        flush(pauseMs = 240L)
        return result
    }

    private fun classifyLatinSentence(sentence: String, defaultLang: SpeechLang): SpeechLang {
        val words = sentence.lowercase()
            .replace(Regex("[^a-z\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (words.isEmpty()) return defaultLang
        val hinglishCount = words.count { it in COMMON_HINGLISH_WORDS }
        val ratio = hinglishCount.toFloat() / words.size.toFloat()
        // Treat sentence as Hindi/Hinglish if it has clear Hindi vocabulary density
        return if (hinglishCount >= 2 && ratio >= 0.28f) {
            SpeechLang.HINDI
        } else if (hinglishCount == 1 && words.size <= 3) {
            SpeechLang.HINDI
        } else {
            SpeechLang.ENGLISH
        }
    }

    private fun chunkLongSegment(text: String, lang: SpeechLang, finalPauseMs: Long): List<SpeechSegment> {
        if (text.length <= 260) {
            return listOf(SpeechSegment(text = text, lang = lang, pauseAfterMs = finalPauseMs))
        }
        val words = text.split(" ")
        val chunks = mutableListOf<SpeechSegment>()
        val buf = StringBuilder()
        for (w in words) {
            if (buf.length + w.length > 240 && buf.isNotEmpty()) {
                chunks.add(SpeechSegment(text = buf.toString().trim(), lang = lang, pauseAfterMs = 110L))
                buf.clear()
            }
            if (buf.isNotEmpty()) buf.append(' ')
            buf.append(w)
        }
        if (buf.isNotBlank()) {
            chunks.add(SpeechSegment(text = buf.toString().trim(), lang = lang, pauseAfterMs = finalPauseMs))
        }
        return chunks
    }

    private fun Char.isDevanagariChar(): Boolean = this in '\u0900'..'\u097F'
}
