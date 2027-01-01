package com.example.core

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode(val id: String, val label: String) {
    DEEP_NAVY("deep_navy", "Deep Navy"),
    OLED_BLACK("oled_black", "OLED Midnight"),
    LIGHT_ICE("light_ice", "Clean Light");

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.firstOrNull { it.id == id } ?: DEEP_NAVY
    }
}

enum class AssistantLanguage(val id: String, val label: String, val speechTag: String) {
    AUTO("auto", "Auto (EN / HI / Hinglish)", "en-IN"),
    ENGLISH("en", "English", "en-US"),
    HINDI("hi", "हिन्दी (Hindi)", "hi-IN"),
    HINGLISH("hinglish", "Hinglish", "en-IN");

    companion object {
        fun fromId(id: String?): AssistantLanguage = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class WebSearchProvider(val id: String, val label: String, val requiresCx: Boolean = false) {
    NONE("none", "Disabled (Configure key)"),
    TAVILY("tavily", "Tavily Search API"),
    BRAVE("brave", "Brave Search API"),
    GOOGLE_CSE("google_cse", "Google Programmable Search", requiresCx = true);

    companion object {
        fun fromId(id: String?): WebSearchProvider = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class AssistantTone(val id: String, val label: String) {
    BALANCED("balanced", "Balanced"),
    CONCISE("concise", "Concise"),
    BEGINNER("beginner", "Beginner Friendly"),
    DETAILED("detailed", "Step-by-Step Deep Dive");

    companion object {
        fun fromId(id: String?): AssistantTone = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

class AppPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("ay_ai_prefs", Context.MODE_PRIVATE)

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromId(prefs.getString(KEY_THEME, AppThemeMode.DEEP_NAVY.id))
        set(value) = prefs.edit().putString(KEY_THEME, value.id).apply()

    var language: AssistantLanguage
        get() = AssistantLanguage.fromId(prefs.getString(KEY_LANG, AssistantLanguage.AUTO.id))
        set(value) = prefs.edit().putString(KEY_LANG, value.id).apply()

    var tone: AssistantTone
        get() = AssistantTone.fromId(prefs.getString(KEY_TONE, AssistantTone.BALANCED.id))
        set(value) = prefs.edit().putString(KEY_TONE, value.id).apply()

    var memoryEnabled: Boolean
        get() = prefs.getBoolean(KEY_MEMORY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_MEMORY_ENABLED, value).apply()

    var funnyModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_FUNNY_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_FUNNY_MODE, value).apply()

    var emojiModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_EMOJI_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_EMOJI_MODE, value).apply()

    var personalityStyle: PersonalityStyle
        get() = PersonalityStyle.fromId(prefs.getString(KEY_PERSONALITY_STYLE, PersonalityStyle.FRIENDLY_WITTY.id))
        set(value) = prefs.edit().putString(KEY_PERSONALITY_STYLE, value.id).apply()

    var responseLength: ResponseLength
        get() = ResponseLength.fromId(prefs.getString(KEY_RESPONSE_LENGTH, ResponseLength.BALANCED.id))
        set(value) = prefs.edit().putString(KEY_RESPONSE_LENGTH, value.id).apply()

    var activeMode: AssistantMode
        get() = AssistantMode.fromId(prefs.getString(KEY_ACTIVE_MODE, AssistantMode.GENERAL.id))
        set(value) = prefs.edit().putString(KEY_ACTIVE_MODE, value.id).apply()

    var webSearchEnabled: Boolean
        get() = prefs.getBoolean(KEY_WEB_SEARCH_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WEB_SEARCH_ENABLED, value).apply()

    var webSearchProvider: WebSearchProvider
        get() = WebSearchProvider.fromId(prefs.getString(KEY_SEARCH_PROVIDER, WebSearchProvider.NONE.id))
        set(value) = prefs.edit().putString(KEY_SEARCH_PROVIDER, value.id).apply()

    var webSearchApiKey: String
        get() = CryptoManager.decrypt(prefs.getString(KEY_SEARCH_API_KEY, "").orEmpty())
        set(value) {
            val encrypted = if (value.isBlank()) "" else CryptoManager.encrypt(value.trim())
            prefs.edit().putString(KEY_SEARCH_API_KEY, encrypted).apply()
        }

    var webSearchCx: String
        get() = prefs.getString(KEY_SEARCH_CX, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_SEARCH_CX, value.trim()).apply()

    var ttsSpeechRate: Float
        get() = prefs.getFloat(KEY_TTS_RATE, 1.0f).coerceIn(0.6f, 1.8f)
        set(value) = prefs.edit().putFloat(KEY_TTS_RATE, value.coerceIn(0.6f, 1.8f)).apply()

    var ttsVoiceName: String
        get() = prefs.getString(KEY_TTS_VOICE, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_TTS_VOICE, value).apply()

    var voiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE_ENABLED, value).apply()

    var autoSpeakEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SPEAK, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SPEAK, value).apply()

    var voiceGenderId: String
        get() = prefs.getString(KEY_VOICE_GENDER, "female").orEmpty().ifBlank { "female" }
        set(value) = prefs.edit().putString(KEY_VOICE_GENDER, value).apply()

    fun isWebSearchReady(): Boolean {
        val provider = webSearchProvider
        if (provider == WebSearchProvider.NONE) return false
        if (webSearchApiKey.isBlank()) return false
        if (provider.requiresCx && webSearchCx.isBlank()) return false
        return true
    }

    fun clearAllSecretsAndSettings() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANG = "assistant_language"
        private const val KEY_TONE = "assistant_tone"
        private const val KEY_MEMORY_ENABLED = "memory_enabled"
        private const val KEY_FUNNY_MODE = "funny_mode_enabled"
        private const val KEY_EMOJI_MODE = "emoji_mode_enabled"
        private const val KEY_PERSONALITY_STYLE = "personality_style"
        private const val KEY_RESPONSE_LENGTH = "response_length"
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_WEB_SEARCH_ENABLED = "web_search_enabled"
        private const val KEY_SEARCH_PROVIDER = "search_provider"
        private const val KEY_SEARCH_API_KEY = "search_api_key_enc"
        private const val KEY_SEARCH_CX = "search_cx"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_TTS_VOICE = "tts_voice"
        private const val KEY_VOICE_ENABLED = "voice_enabled"
        private const val KEY_AUTO_SPEAK = "auto_speak_enabled"
        private const val KEY_VOICE_GENDER = "voice_gender"
    }
}
