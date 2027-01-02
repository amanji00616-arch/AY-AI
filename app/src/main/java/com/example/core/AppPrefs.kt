package com.example.core

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode(val id: String, val label: String, val subtitle: String, val isLight: Boolean = false) {
    GALAXY_FUSION("galaxy_fusion", "Pure Black", "Black • Electric Blue • Purple"),
    OCEAN_NEON("ocean_neon", "Deep Blue", "Black • Sky Blue • Teal"),
    PURPLE_DREAM("purple_dream", "Royal Purple", "Black • Violet • Blue"),
    CYBER_NIGHT("cyber_night", "Carbon Dark", "Black • Blue • Soft Magenta"),
    AURORA("aurora", "Mint Dark", "Black • Teal • Blue"),
    ROYAL_COSMIC("royal_cosmic", "Indigo Night", "Dark Indigo • Blue • Gold"),
    CLEAN_LIGHT("clean_light", "Clean Light", "White • Blue • Subtle Purple", isLight = true);

    companion object {
        fun fromId(id: String?): AppThemeMode = when (id) {
            "deep_navy" -> GALAXY_FUSION
            "oled_black" -> CYBER_NIGHT
            "light_ice" -> CLEAN_LIGHT
            else -> entries.firstOrNull { it.id == id } ?: GALAXY_FUSION
        }
    }
}

enum class AppAccentColor(val id: String, val label: String) {
    ELECTRIC_BLUE("electric_blue", "Electric Blue"),
    CYBER_PURPLE("cyber_purple", "Royal Purple"),
    QUANTUM_CYAN("quantum_cyan", "Galaxy Cyan"),
    NEON_PINK("neon_pink", "Neon Pink"),
    EMERALD_PULSE("emerald_pulse", "Teal Mint"),
    SOFT_GOLD("soft_gold", "Soft Gold");

    companion object {
        fun fromId(id: String?): AppAccentColor = entries.firstOrNull { it.id == id } ?: ELECTRIC_BLUE
    }
}

enum class AppFontScale(val id: String, val label: String, val multiplier: Float) {
    SMALL("small", "Compact", 0.92f),
    NORMAL("normal", "Standard", 1.0f),
    LARGE("large", "Large", 1.12f);

    companion object {
        fun fromId(id: String?): AppFontScale = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class ChatBubbleStyle(val id: String, val label: String) {
    GLASS("glass", "Glass 3D"),
    ELEVATED("elevated", "Solid Card"),
    COMPACT("compact", "Clean Minimal");

    companion object {
        fun fromId(id: String?): ChatBubbleStyle = entries.firstOrNull { it.id == id } ?: GLASS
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
        get() = AppThemeMode.fromId(prefs.getString(KEY_THEME, AppThemeMode.GALAXY_FUSION.id))
        set(value) = prefs.edit().putString(KEY_THEME, value.id).apply()

    var accentColor: AppAccentColor
        get() = AppAccentColor.fromId(prefs.getString(KEY_ACCENT, AppAccentColor.ELECTRIC_BLUE.id))
        set(value) = prefs.edit().putString(KEY_ACCENT, value.id).apply()

    var fontScale: AppFontScale
        get() = AppFontScale.fromId(prefs.getString(KEY_FONT_SCALE, AppFontScale.NORMAL.id))
        set(value) = prefs.edit().putString(KEY_FONT_SCALE, value.id).apply()

    var chatBubbleStyle: ChatBubbleStyle
        get() = ChatBubbleStyle.fromId(prefs.getString(KEY_CHAT_STYLE, ChatBubbleStyle.GLASS.id))
        set(value) = prefs.edit().putString(KEY_CHAT_STYLE, value.id).apply()

    var userDisplayName: String
        get() = prefs.getString(KEY_USER_NAME, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_USER_NAME, value.trim()).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var lowDataMode: Boolean
        get() = prefs.getBoolean(KEY_LOW_DATA_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_LOW_DATA_MODE, value).apply()

    // Dashboard Customization
    var dashboardShowBrief: Boolean
        get() = prefs.getBoolean(KEY_DASH_BRIEF, true)
        set(value) = prefs.edit().putBoolean(KEY_DASH_BRIEF, value).apply()

    var dashboardShowTasks: Boolean
        get() = prefs.getBoolean(KEY_DASH_TASKS, true)
        set(value) = prefs.edit().putBoolean(KEY_DASH_TASKS, value).apply()

    var dashboardShowNotes: Boolean
        get() = prefs.getBoolean(KEY_DASH_NOTES, true)
        set(value) = prefs.edit().putBoolean(KEY_DASH_NOTES, value).apply()

    var dashboardShowRecent: Boolean
        get() = prefs.getBoolean(KEY_DASH_RECENT, true)
        set(value) = prefs.edit().putBoolean(KEY_DASH_RECENT, value).apply()

    var dashboardQuickActionIds: String
        get() = prefs.getString(KEY_DASH_QUICK_ACTIONS, DEFAULT_QUICK_ACTIONS).orEmpty()
            .ifBlank { DEFAULT_QUICK_ACTIONS }
        set(value) = prefs.edit().putString(KEY_DASH_QUICK_ACTIONS, value).apply()

    var uiLanguage: AppUiLanguage
        get() = AppUiLanguage.fromId(prefs.getString(KEY_UI_LANG, AppUiLanguage.ENGLISH.id))
        set(value) { prefs.edit().putString(KEY_UI_LANG, value.id).commit() }

    var language: AssistantLanguage
        get() = AssistantLanguage.fromId(prefs.getString(KEY_LANG, AssistantLanguage.AUTO.id))
        set(value) { prefs.edit().putString(KEY_LANG, value.id).commit() }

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

    var ttsPitch: Float
        get() = prefs.getFloat(KEY_TTS_PITCH, 1.0f).coerceIn(0.6f, 1.5f)
        set(value) = prefs.edit().putFloat(KEY_TTS_PITCH, value.coerceIn(0.6f, 1.5f)).apply()

    var ttsVolume: Float
        get() = prefs.getFloat(KEY_TTS_VOLUME, 1.0f).coerceIn(0.1f, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_TTS_VOLUME, value.coerceIn(0.1f, 1.0f)).apply()

    var ttsVoiceName: String
        get() = prefs.getString(KEY_TTS_VOICE, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_TTS_VOICE, value).apply()

    var voiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE_ENABLED, value).apply()

    var autoSpeakEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SPEAK, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SPEAK, value).apply()

    var continuousLiveVoiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_CONTINUOUS_LIVE_VOICE, true)
        set(value) = prefs.edit().putBoolean(KEY_CONTINUOUS_LIVE_VOICE, value).apply()

    var voiceGenderId: String
        get() = prefs.getString(KEY_VOICE_GENDER, "female").orEmpty().ifBlank { "female" }
        set(value) { prefs.edit().putString(KEY_VOICE_GENDER, value).commit() }

    fun getVoiceForSlot(slotKey: String): String =
        prefs.getString("tts_slot_$slotKey", "").orEmpty()

    fun setVoiceForSlot(slotKey: String, voiceName: String) {
        prefs.edit().putString("tts_slot_$slotKey", voiceName.trim()).commit()
    }

    fun getAllVoiceSlotMappings(): Map<String, String> = mapOf(
        "en_male" to getVoiceForSlot("en_male"),
        "en_female" to getVoiceForSlot("en_female"),
        "hi_male" to getVoiceForSlot("hi_male"),
        "hi_female" to getVoiceForSlot("hi_female"),
        "hinglish_male" to getVoiceForSlot("hinglish_male"),
        "hinglish_female" to getVoiceForSlot("hinglish_female")
    )

    fun isWebSearchReady(): Boolean {
        val provider = webSearchProvider
        if (provider == WebSearchProvider.NONE) return false
        if (webSearchApiKey.isBlank()) return false
        if (provider.requiresCx && webSearchCx.isBlank()) return false
        return true
    }

    // Image Studio camera/edit session recovery (written synchronously before leaving app for camera)
    var pendingCameraPath: String
        get() = prefs.getString(KEY_PENDING_CAMERA_PATH, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_PENDING_CAMERA_PATH, value).commit() }

    var pendingCameraActive: Boolean
        get() = prefs.getBoolean(KEY_PENDING_CAMERA_ACTIVE, false)
        set(value) { prefs.edit().putBoolean(KEY_PENDING_CAMERA_ACTIVE, value).commit() }

    var capturedPreviewPath: String
        get() = prefs.getString(KEY_CAPTURED_PREVIEW_PATH, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_CAPTURED_PREVIEW_PATH, value).commit() }

    var imageEditSourcePath: String
        get() = prefs.getString(KEY_IMAGE_EDIT_SOURCE_PATH, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_IMAGE_EDIT_SOURCE_PATH, value).commit() }

    var imageEditSourceLabel: String
        get() = prefs.getString(KEY_IMAGE_EDIT_SOURCE_LABEL, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_IMAGE_EDIT_SOURCE_LABEL, value).commit() }

    var imageStudioTab: Int
        get() = prefs.getInt(KEY_IMAGE_STUDIO_TAB, 0).coerceIn(0, 1)
        set(value) { prefs.edit().putInt(KEY_IMAGE_STUDIO_TAB, value.coerceIn(0, 1)).commit() }

    var imageStudioPrompt: String
        get() = prefs.getString(KEY_IMAGE_STUDIO_PROMPT, "").orEmpty()
        set(value) { prefs.edit().putString(KEY_IMAGE_STUDIO_PROMPT, value).apply() }

    fun clearPendingCameraSession() {
        prefs.edit()
            .remove(KEY_PENDING_CAMERA_PATH)
            .putBoolean(KEY_PENDING_CAMERA_ACTIVE, false)
            .commit()
    }

    fun clearImageStudioSession() {
        prefs.edit()
            .remove(KEY_PENDING_CAMERA_PATH)
            .putBoolean(KEY_PENDING_CAMERA_ACTIVE, false)
            .remove(KEY_CAPTURED_PREVIEW_PATH)
            .remove(KEY_IMAGE_EDIT_SOURCE_PATH)
            .remove(KEY_IMAGE_EDIT_SOURCE_LABEL)
            .remove(KEY_IMAGE_STUDIO_TAB)
            .remove(KEY_IMAGE_STUDIO_PROMPT)
            .commit()
    }

    fun clearAllSecretsAndSettings() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val DEFAULT_QUICK_ACTIONS = "new_chat,voice,life,tools,files,focus"

        private const val KEY_THEME = "theme_mode"
        private const val KEY_ACCENT = "accent_color"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_CHAT_STYLE = "chat_bubble_style"
        private const val KEY_USER_NAME = "user_display_name"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_LOW_DATA_MODE = "low_data_mode"
        private const val KEY_DASH_BRIEF = "dash_show_brief"
        private const val KEY_DASH_TASKS = "dash_show_tasks"
        private const val KEY_DASH_NOTES = "dash_show_notes"
        private const val KEY_DASH_RECENT = "dash_show_recent"
        private const val KEY_DASH_QUICK_ACTIONS = "dash_quick_actions"
        private const val KEY_UI_LANG = "app_ui_language"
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
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_TTS_VOLUME = "tts_volume"
        private const val KEY_TTS_VOICE = "tts_voice"
        private const val KEY_VOICE_ENABLED = "voice_enabled"
        private const val KEY_AUTO_SPEAK = "auto_speak_enabled"
        private const val KEY_CONTINUOUS_LIVE_VOICE = "continuous_live_voice_enabled"
        private const val KEY_VOICE_GENDER = "voice_gender"
        private const val KEY_PENDING_CAMERA_PATH = "img_pending_camera_path"
        private const val KEY_PENDING_CAMERA_ACTIVE = "img_pending_camera_active"
        private const val KEY_CAPTURED_PREVIEW_PATH = "img_captured_preview_path"
        private const val KEY_IMAGE_EDIT_SOURCE_PATH = "img_edit_source_path"
        private const val KEY_IMAGE_EDIT_SOURCE_LABEL = "img_edit_source_label"
        private const val KEY_IMAGE_STUDIO_TAB = "img_studio_tab"
        private const val KEY_IMAGE_STUDIO_PROMPT = "img_studio_prompt"
    }
}
