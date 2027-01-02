package com.example.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.ContextCompat
import com.example.core.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class SpeechPlaybackStatus {
    IDLE, PLAYING, PAUSED
}

enum class VoiceGender(val id: String, val label: String) {
    FEMALE("female", "Female"),
    MALE("male", "Male"),
    AUTO("auto", "Device Default");

    companion object {
        fun fromId(id: String?): VoiceGender = entries.firstOrNull { it.id == id } ?: FEMALE
    }
}

enum class VoiceSlot(
    val key: String,
    val label: String,
    val langKey: String,
    val genderKey: String
) {
    ENGLISH_MALE("en_male", "English Male", "en", "male"),
    ENGLISH_FEMALE("en_female", "English Female", "en", "female"),
    HINDI_MALE("hi_male", "Hindi Male", "hi", "male"),
    HINDI_FEMALE("hi_female", "Hindi Female", "hi", "female"),
    HINGLISH_MALE("hinglish_male", "Hinglish Male", "hinglish", "male"),
    HINGLISH_FEMALE("hinglish_female", "Hinglish Female", "hinglish", "female");

    companion object {
        fun forLanguageAndGender(langKey: String, genderKey: String): VoiceSlot? =
            entries.firstOrNull { it.langKey == langKey && it.genderKey == genderKey }
    }
}

data class VoiceDescriptor(
    val name: String,
    val localeTag: String,
    val language: String,
    val country: String,
    val features: Set<String> = emptySet(),
    val quality: Int = 300,
    val isNetworkRequired: Boolean = false
)

data class ResolvedVoiceSlots(
    val enMale: VoiceDescriptor?,
    val enFemale: VoiceDescriptor?,
    val hiMale: VoiceDescriptor?,
    val hiFemale: VoiceDescriptor?,
    val hinglishMale: VoiceDescriptor?,
    val hinglishFemale: VoiceDescriptor?,
    val activeEnglish: VoiceDescriptor?,
    val activeHindi: VoiceDescriptor?,
    val activeHinglish: VoiceDescriptor?,
    val unavailableNotice: String
) {
    fun descriptorFor(slot: VoiceSlot): VoiceDescriptor? = when (slot) {
        VoiceSlot.ENGLISH_MALE -> enMale
        VoiceSlot.ENGLISH_FEMALE -> enFemale
        VoiceSlot.HINDI_MALE -> hiMale
        VoiceSlot.HINDI_FEMALE -> hiFemale
        VoiceSlot.HINGLISH_MALE -> hinglishMale
        VoiceSlot.HINGLISH_FEMALE -> hinglishFemale
    }
}

/**
 * Strict token-based gender classifier for Android TTS voice metadata.
 * Avoids loose substring matching (e.g. "eng" inside "english" will never match female).
 */
fun classifyVoiceGender(
    name: String,
    localeTag: String = "",
    features: Set<String> = emptySet()
): String {
    val combined = (name + " " + features.joinToString(" ")).lowercase(Locale.ROOT)
    val tokens = combined
        .split(Regex("[-_#.:/\\s]+"))
        .filter { it.isNotBlank() }

    // 1. Explicit word-token checks take highest priority
    val explicitFemaleWords = setOf("female", "woman", "girl")
    val explicitMaleWords = setOf("male", "man", "boy")
    val hasFemaleWord = tokens.any { it in explicitFemaleWords }
    val hasMaleWord = tokens.any { it in explicitMaleWords }
    if (hasFemaleWord && !hasMaleWord) return "female"
    if (hasMaleWord && !hasFemaleWord) return "male"

    // 2. Check gender markers emitted by some engines (e.g., "-f-", "_m_")
    if (tokens.contains("f") && !tokens.contains("m")) return "female"
    if (tokens.contains("m") && !tokens.contains("f")) return "male"

    // 3. Google Cloud / Android TTS Neural2 / Wavenet / Standard suffixes (e.g., neural2-a / wavenet-d)
    for (i in 0 until tokens.size - 1) {
        val t = tokens[i]
        val next = tokens[i + 1]
        if (t == "neural2" || t == "wavenet" || t == "standard") {
            if (next in setOf("a", "c", "e", "f")) return "female"
            if (next in setOf("b", "d")) return "male"
        }
    }

    // 4. Verified Google TTS voice ID tokens (exact token match only — never substring!)
    val femaleTokens = setOf(
        "hia", "hic", "hie", "hif", "cfa",
        "sfg", "iob", "iog", "tpf", "lpf",
        "ena", "enc", "ene", "gba", "gbc", "gbg",
        "aua", "auc", "fis"
    )
    val maleTokens = setOf(
        "hib", "hid", "hii", "him", "cfd",
        "iom", "iol", "iod", "tpd", "tpc", "tpm", "lpm",
        "enb", "end", "enf", "gbb", "gbd",
        "rjs", "aub", "aud"
    )
    val lang = localeTag.lowercase(Locale.ROOT)
    val isFemaleToken = tokens.any { it in femaleTokens }
    val isMaleToken = tokens.any { it in maleTokens }
    return when {
        isFemaleToken && !isMaleToken -> "female"
        isMaleToken && !isFemaleToken -> "male"
        lang.startsWith("hi") && tokens.any { it == "hia" || it == "hic" || it == "hie" } -> "female"
        lang.startsWith("hi") && tokens.any { it == "hib" || it == "hid" || it == "hii" || it == "him" } -> "male"
        else -> "unknown"
    }
}

fun resolveVoiceForSlot(
    pool: List<VoiceDescriptor>,
    slot: VoiceSlot,
    mappedVoiceName: String = ""
): VoiceDescriptor? {
    val langEligible = when (slot.langKey) {
        "hi" -> pool.filter { it.language.lowercase(Locale.ROOT) == "hi" }
        "en" -> pool.filter { it.language.lowercase(Locale.ROOT) == "en" }
        "hinglish" -> pool.filter {
            val l = it.language.lowercase(Locale.ROOT)
            l == "hi" || l == "en"
        }
        else -> emptyList()
    }
    if (langEligible.isEmpty()) return null

    // 1. Honor explicit user mapping unless it strictly conflicts with the slot's gender
    if (mappedVoiceName.isNotBlank()) {
        val mapped = langEligible.firstOrNull { it.name == mappedVoiceName }
        if (mapped != null) {
            val g = classifyVoiceGender(mapped.name, mapped.localeTag, mapped.features)
            if (g == slot.genderKey || g == "unknown") return mapped
        }
    }

    // 2. Strictly filter to matching gender (never silently substitute opposite gender)
    val genderMatches = langEligible.filter {
        classifyVoiceGender(it.name, it.localeTag, it.features) == slot.genderKey
    }
    if (genderMatches.isEmpty()) return null

    return when (slot.langKey) {
        "hi" -> genderMatches.sortedWith(
            compareByDescending<VoiceDescriptor> { it.country.equals("IN", ignoreCase = true) }
                .thenBy { it.isNetworkRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull()
        "hinglish" -> genderMatches.sortedWith(
            compareByDescending<VoiceDescriptor> { it.country.equals("IN", ignoreCase = true) }
                .thenByDescending { it.language.equals("hi", ignoreCase = true) }
                .thenBy { it.isNetworkRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull()
        else -> genderMatches.sortedWith(
            compareByDescending<VoiceDescriptor> { it.country.equals("IN", ignoreCase = true) }
                .thenByDescending { it.country.equals("US", ignoreCase = true) }
                .thenBy { it.isNetworkRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull()
    }
}

fun resolveVoicesByGender(
    pool: List<VoiceDescriptor>,
    preferredGender: VoiceGender,
    slotMappings: Map<String, String> = emptyMap()
): ResolvedVoiceSlots {
    val enMale = resolveVoiceForSlot(pool, VoiceSlot.ENGLISH_MALE, slotMappings[VoiceSlot.ENGLISH_MALE.key].orEmpty())
    val enFemale = resolveVoiceForSlot(pool, VoiceSlot.ENGLISH_FEMALE, slotMappings[VoiceSlot.ENGLISH_FEMALE.key].orEmpty())
    val hiMale = resolveVoiceForSlot(pool, VoiceSlot.HINDI_MALE, slotMappings[VoiceSlot.HINDI_MALE.key].orEmpty())
    val hiFemale = resolveVoiceForSlot(pool, VoiceSlot.HINDI_FEMALE, slotMappings[VoiceSlot.HINDI_FEMALE.key].orEmpty())
    val hinglishMale = resolveVoiceForSlot(pool, VoiceSlot.HINGLISH_MALE, slotMappings[VoiceSlot.HINGLISH_MALE.key].orEmpty())
    val hinglishFemale = resolveVoiceForSlot(pool, VoiceSlot.HINGLISH_FEMALE, slotMappings[VoiceSlot.HINGLISH_FEMALE.key].orEmpty())

    fun bestAuto(lang: String, preferIn: Boolean): VoiceDescriptor? = pool
        .filter { it.language.lowercase(Locale.ROOT) == lang }
        .sortedWith(
            compareByDescending<VoiceDescriptor> { preferIn && it.country.equals("IN", ignoreCase = true) }
                .thenBy { it.isNetworkRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull()

    val activeEn = when (preferredGender) {
        VoiceGender.MALE -> enMale
        VoiceGender.FEMALE -> enFemale
        VoiceGender.AUTO -> bestAuto("en", preferIn = true)
    }
    val activeHi = when (preferredGender) {
        VoiceGender.MALE -> hiMale
        VoiceGender.FEMALE -> hiFemale
        VoiceGender.AUTO -> bestAuto("hi", preferIn = true)
    }
    val activeHinglish = when (preferredGender) {
        VoiceGender.MALE -> hinglishMale
        VoiceGender.FEMALE -> hinglishFemale
        VoiceGender.AUTO -> bestAuto("hi", preferIn = true) ?: bestAuto("en", preferIn = true)
    }

    val notices = mutableListOf<String>()
    if (preferredGender == VoiceGender.AUTO) {
        if (activeHi == null) notices.add("No Hindi voice pack installed.")
        if (activeEn == null) notices.add("No English voice pack detected.")
    } else {
        val gLabel = preferredGender.label
        if (activeEn == null) notices.add("No $gLabel English voice installed on this device.")
        if (activeHi == null) notices.add("No $gLabel Hindi voice installed on this device.")
        if (activeHinglish == null) notices.add("No $gLabel Hinglish voice installed on this device.")
        if (notices.isNotEmpty()) {
            notices.add("Gender lock stays ON — AY AI will not silently switch to another gender.")
        }
    }

    return ResolvedVoiceSlots(
        enMale = enMale,
        enFemale = enFemale,
        hiMale = hiMale,
        hiFemale = hiFemale,
        hinglishMale = hinglishMale,
        hinglishFemale = hinglishFemale,
        activeEnglish = activeEn,
        activeHindi = activeHi,
        activeHinglish = activeHinglish,
        unavailableNotice = notices.joinToString(" ")
    )
}

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val languageKey: String, // "en" or "hi"
    val detectedGender: String, // "female", "male", "unknown"
    val isOfflineAvailable: Boolean = true
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val isFinalizingSpeech: Boolean = false,
    val speechDetected: Boolean = false,
    val micLevel: Float = 0f,
    val partialTranscript: String = "",
    val lastFinalTranscript: String = "",
    val sttError: String? = null,
    val voiceError: String? = null,
    val sttAvailable: Boolean = true,
    val onDeviceSttAvailable: Boolean = false,
    val usingOnDeviceStt: Boolean = false,
    val systemRecognizerAvailable: Boolean = true,
    val activeLanguageTag: String = "en-IN",
    val autoLangDetectRequested: Boolean = false,
    val ttsReady: Boolean = false,
    val ttsInitStatusLabel: String = "Initializing…",
    val ttsStatus: SpeechPlaybackStatus = SpeechPlaybackStatus.IDLE,
    val speakingMessageId: Long? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val selectedVoiceName: String = "",
    val slotMappings: Map<String, String> = emptyMap(),
    val preferredGender: VoiceGender = VoiceGender.FEMALE,
    val activeHindiVoiceSummary: String = "Inspecting device voices…",
    val activeEnglishVoiceSummary: String = "Inspecting device voices…",
    val activeHinglishVoiceSummary: String = "Inspecting device voices…",
    val hindiGenderVerification: String = "Checking…",
    val englishGenderVerification: String = "Checking…",
    val hinglishGenderVerification: String = "Checking…",
    val hindiVoiceAvailable: Boolean = false,
    val englishVoiceAvailable: Boolean = false,
    val hinglishVoiceAvailable: Boolean = false,
    val hindiOfflineAvailable: Boolean = false,
    val englishOfflineAvailable: Boolean = false,
    val hindiInstalledCount: Int = 0,
    val englishInstalledCount: Int = 0,
    val offlineVoiceCount: Int = 0,
    val voiceFallbackNotice: String = "",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val speechVolume: Float = 1.0f,
    val ttsEngineName: String = ""
)

/**
 * Pure RMS dB normalizer mapping Android SpeechRecognizer rmsdB (roughly -2..10 dB) into 0f..1f
 * so the Live Voice orb and meter reflect genuine microphone input energy.
 */
fun normalizeMicRmsDb(rmsdB: Float): Float {
    if (rmsdB.isNaN() || rmsdB.isInfinite()) return 0f
    return ((rmsdB + 2f) / 11f).coerceIn(0f, 1f)
}

/**
 * Pure transcript resolver so both production callbacks and unit tests use identical logic:
 * prefer the first non-blank final recognition hypothesis, and recover the best partial
 * transcript when Android fires an empty final result or NO_MATCH/TIMEOUT after hearing words.
 */
fun resolveRecognizedTranscript(
    finalResults: List<String>?,
    partialFallback: String
): String {
    val bestFinal = finalResults
        ?.asSequence()
        ?.map { it.trim() }
        ?.firstOrNull { it.isNotEmpty() }
    if (!bestFinal.isNullOrEmpty()) return bestFinal
    return partialFallback.trim()
}

/**
 * Extracts best available partial text from Android SpeechRecognizer bundles, checking both
 * RESULTS_RECOGNITION and the extra UNSTABLE_TEXT array emitted by Google Speech Services.
 */
fun extractPartialTranscript(bundle: Bundle?): String {
    if (bundle == null) return ""
    val primary = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        ?.firstOrNull { !it.isNullOrBlank() }
        ?.trim()
        .orEmpty()
    val unstable = bundle.getStringArrayList("android.speech.extra.UNSTABLE_TEXT")
        ?.firstOrNull { !it.isNullOrBlank() }
        ?.trim()
        .orEmpty()
    return when {
        primary.isNotEmpty() && unstable.isNotEmpty() && !primary.endsWith(unstable) && unstable.length > 1 ->
            "$primary $unstable".replace(Regex("\\s+"), " ").trim()
        primary.isNotEmpty() -> primary
        else -> unstable
    }
}

/**
 * Builds the standard Android RecognizerIntent configured for natural pauses and
 * multilingual Hindi/English/Hinglish recognition where installed.
 * On Android 14+ (API 34+), when [enableAutoDetect] is true, requests platform language detection
 * across Hindi (hi-IN), Indian English (en-IN), and US English (en-US); the underlying device
 * speech service determines actual multi-language support.
 */
fun buildRecognizerIntent(
    languageTag: String,
    callingPackage: String = "com.example",
    enableAutoDetect: Boolean = false
): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, callingPackage)
        // Give users natural breathing room & thinking pauses before Android ends capture.
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        if (enableAutoDetect && Build.VERSION.SDK_INT >= 34) {
            putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION", true)
            putStringArrayListExtra(
                "android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",
                arrayListOf("hi-IN", "en-IN", "en-US")
            )
        }
    }

fun isLanguagePackError(errorCode: Int): Boolean =
    errorCode == 12 /* ERROR_LANGUAGE_NOT_SUPPORTED */ ||
        errorCode == 13 /* ERROR_LANGUAGE_UNAVAILABLE */

fun isRetryableNetworkOrServerError(errorCode: Int): Boolean =
    errorCode == SpeechRecognizer.ERROR_NETWORK ||
        errorCode == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
        errorCode == SpeechRecognizer.ERROR_SERVER

class VoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var ttsAudioFocusRequest: AudioFocusRequest? = null

    private val _state = MutableStateFlow(
        VoiceUiState(
            sttAvailable = isEmbeddedRecognizerAvailable(),
            onDeviceSttAvailable = isOnDeviceRecognizerAvailable(),
            systemRecognizerAvailable = isSystemRecognizerIntentAvailable()
        )
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onNoSpeechCallback: ((isQuietTimeout: Boolean, message: String) -> Unit)? = null
    private var onPlaybackFinishedListener: ((messageId: Long?, completedNaturally: Boolean) -> Unit)? = null

    // Session guards to prevent duplicate sessions, premature destroys, and stale callbacks
    private var activeRecognitionSessionId: Long = 0L
    private var latestPartialTranscript: String = ""
    private var resultDeliveredForSession: Boolean = false
    private var sessionCancelledByUser: Boolean = false
    private var finalizeTimeoutRunnable: Runnable? = null
    private var delayedStartRunnable: Runnable? = null
    private var usedFallbackThisTurn: Boolean = false
    private var usedOnDeviceThisTurn: Boolean = false
    private var activeIntentLanguageTag: String = "en-IN"
    private var activeAutoDetectRequested: Boolean = false

    private var allDeviceVoices: List<Voice> = emptyList()
    private var voiceByName: Map<String, Voice> = emptyMap()
    private var resolvedHindiVoice: Voice? = null
    private var resolvedEnglishVoice: Voice? = null
    private var resolvedHinglishVoice: Voice? = null
    private var activeResponseLanguageMode: AssistantLanguage = AssistantLanguage.AUTO

    // Segmented multilingual queue enables accurate per-segment Hindi/English switching & Pause/Resume
    private var speechSegments: List<SpeechSegment> = emptyList()
    private var currentSegmentIndex: Int = 0
    private var activeMessageId: Long? = null
    private var activeSessionId: String = ""

    init {
        initTts()
    }

    fun setOnPlaybackFinishedListener(listener: ((messageId: Long?, completedNaturally: Boolean) -> Unit)?) {
        onPlaybackFinishedListener = listener
    }

    private fun isEmbeddedRecognizerAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(appContext)
    } catch (_: Exception) {
        false
    }

    private fun isOnDeviceRecognizerAvailable(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }

    fun isSystemRecognizerIntentAvailable(): Boolean = try {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.resolveActivity(appContext.packageManager) != null
    } catch (_: Exception) {
        false
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun initTts() {
        textToSpeech = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tts = textToSpeech ?: return@TextToSpeech
                val voices = tts.voices.orEmpty()
                    .filter {
                        val lang = it.locale.language.lowercase()
                        lang == "en" || lang == "hi"
                    }
                    .sortedWith(
                        compareBy(
                            { it.locale.language != "hi" },
                            { it.isNetworkConnectionRequired },
                            { -it.quality },
                            { it.name }
                        )
                    )
                allDeviceVoices = voices
                voiceByName = voices.associateBy { it.name }

                val options = voices
                    .take(120)
                    .map { voice ->
                        val gender = guessVoiceGender(voice)
                        val gLabel = when (gender) {
                            "female" -> "Female"
                            "male" -> "Male"
                            else -> "Unspecified"
                        }
                        val netTag = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
                        val langKey = voice.locale.language.lowercase(Locale.ROOT)
                        VoiceOption(
                            name = voice.name,
                            displayLabel = "${voice.locale.displayLanguage} (${voice.locale.country.ifBlank { "Global" }}) • $gLabel • $netTag • ${voice.name.substringAfterLast('-').take(12)}",
                            localeTag = voice.locale.toLanguageTag(),
                            languageKey = langKey,
                            detectedGender = gender,
                            isOfflineAvailable = !voice.isNetworkConnectionRequired
                        )
                    }

                val speechAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts.setAudioAttributes(speechAttrs)

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        runOnMain {
                            if (utteranceId == null || utteranceId != "${activeSessionId}_${currentSegmentIndex}_done") return@runOnMain
                            if (_state.value.ttsStatus != SpeechPlaybackStatus.PLAYING) return@runOnMain
                            currentSegmentIndex++
                            if (currentSegmentIndex < speechSegments.size) {
                                speakCurrentSegment()
                            } else {
                                resetTtsPlayback(completedNaturally = true)
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        runOnMain {
                            if (utteranceId != null && activeSessionId.isNotEmpty() && utteranceId.startsWith(activeSessionId)) {
                                _state.value = _state.value.copy(
                                    voiceError = "Speech Synthesis Failed (error $errorCode). Please try again."
                                )
                                resetTtsPlayback(completedNaturally = false)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        runOnMain {
                            if (utteranceId != null && activeSessionId.isNotEmpty() && utteranceId.startsWith(activeSessionId)) {
                                resetTtsPlayback(completedNaturally = false)
                            }
                        }
                    }
                })

                val engineLabel = tts.defaultEngine.orEmpty().ifBlank { "Android TTS" }
                _state.value = _state.value.copy(
                    ttsReady = true,
                    ttsInitStatusLabel = "Initialized",
                    availableVoices = options,
                    offlineVoiceCount = voices.count { !it.isNetworkConnectionRequired },
                    hindiInstalledCount = voices.count { it.locale.language.lowercase() == "hi" },
                    englishInstalledCount = voices.count { it.locale.language.lowercase() == "en" },
                    ttsEngineName = engineLabel
                )
                refreshResolvedVoices()
            } else {
                _state.value = _state.value.copy(
                    ttsReady = false,
                    ttsInitStatusLabel = "Failed (code $status)",
                    activeHindiVoiceSummary = "TTS engine unavailable on this device",
                    activeEnglishVoiceSummary = "TTS engine unavailable on this device",
                    hindiGenderVerification = "Unavailable",
                    englishGenderVerification = "Unavailable",
                    voiceFallbackNotice = "Install or enable a Text-to-Speech engine in Android Settings."
                )
            }
        }
    }

    fun refreshVoices() {
        stopSpeaking()
        textToSpeech?.shutdown()
        textToSpeech = null
        _state.value = _state.value.copy(ttsReady = false, ttsInitStatusLabel = "Refreshing…")
        initTts()
    }

    fun applyTtsSettings(
        rate: Float,
        voiceName: String,
        preferredGender: VoiceGender = _state.value.preferredGender,
        pitch: Float = _state.value.speechPitch,
        volume: Float = _state.value.speechVolume,
        slotMappings: Map<String, String> = _state.value.slotMappings
    ) {
        val safeRate = rate.coerceIn(0.6f, 1.8f)
        val safePitch = pitch.coerceIn(0.6f, 1.5f)
        val safeVolume = volume.coerceIn(0.1f, 1.0f)
        textToSpeech?.setSpeechRate(safeRate)
        textToSpeech?.setPitch(safePitch)
        _state.value = _state.value.copy(
            speechRate = safeRate,
            speechPitch = safePitch,
            speechVolume = safeVolume,
            selectedVoiceName = voiceName,
            preferredGender = preferredGender,
            slotMappings = slotMappings
        )
        if (_state.value.ttsReady) {
            refreshResolvedVoices()
        }
    }

    fun updateSlotMappings(slotMappings: Map<String, String>) {
        _state.value = _state.value.copy(slotMappings = slotMappings, voiceError = null)
        if (_state.value.ttsReady) {
            refreshResolvedVoices()
        }
    }

    private fun refreshResolvedVoices() {
        val preferredGender = _state.value.preferredGender
        val descriptors = allDeviceVoices.map { voice ->
            VoiceDescriptor(
                name = voice.name,
                localeTag = voice.locale.toLanguageTag(),
                language = voice.locale.language.lowercase(Locale.ROOT),
                country = voice.locale.country.orEmpty(),
                features = voice.features.orEmpty(),
                quality = voice.quality,
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }
        val resolved = resolveVoicesByGender(
            pool = descriptors,
            preferredGender = preferredGender,
            slotMappings = _state.value.slotMappings
        )

        val hiVoice = resolved.activeHindi?.let { voiceByName[it.name] }
        val enVoice = resolved.activeEnglish?.let { voiceByName[it.name] }
        val hinglishVoice = resolved.activeHinglish?.let { voiceByName[it.name] }

        resolvedHindiVoice = hiVoice
        resolvedEnglishVoice = enVoice
        resolvedHinglishVoice = hinglishVoice

        val missingLabel = if (preferredGender == VoiceGender.AUTO) {
            "Not installed on this device"
        } else {
            "No ${preferredGender.label} voice installed"
        }

        _state.value = _state.value.copy(
            activeHindiVoiceSummary = formatVoiceSummary(hiVoice, missingLabel),
            activeEnglishVoiceSummary = formatVoiceSummary(enVoice, missingLabel),
            activeHinglishVoiceSummary = formatVoiceSummary(hinglishVoice, missingLabel),
            hindiGenderVerification = verificationLabel(hiVoice, preferredGender),
            englishGenderVerification = verificationLabel(enVoice, preferredGender),
            hinglishGenderVerification = verificationLabel(hinglishVoice, preferredGender),
            hindiVoiceAvailable = hiVoice != null,
            englishVoiceAvailable = enVoice != null,
            hinglishVoiceAvailable = hinglishVoice != null,
            hindiOfflineAvailable = hiVoice?.let { !it.isNetworkConnectionRequired } ?: false,
            englishOfflineAvailable = enVoice?.let { !it.isNetworkConnectionRequired } ?: false,
            voiceFallbackNotice = resolved.unavailableNotice
        )
    }

    private fun verificationLabel(voice: Voice?, preferredGender: VoiceGender): String {
        if (voice == null) {
            return if (preferredGender == VoiceGender.AUTO) "Not installed" else "No ${preferredGender.label} voice"
        }
        val g = guessVoiceGender(voice)
        return when {
            g == "female" && preferredGender == VoiceGender.FEMALE -> "Female (locked)"
            g == "male" && preferredGender == VoiceGender.MALE -> "Male (locked)"
            g == "female" -> "Female"
            g == "male" -> "Male"
            else -> "Selected manually (gender unverified)"
        }
    }

    private fun formatVoiceSummary(voice: Voice?, missingLabel: String): String {
        if (voice == null) return missingLabel
        val genderLabel = when (guessVoiceGender(voice)) {
            "female" -> "Female"
            "male" -> "Male"
            else -> "Unspecified"
        }
        val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
        val country = voice.locale.country.ifBlank { "Global" }
        return "$genderLabel • ${voice.locale.displayLanguage} ($country) • $mode"
    }

    private fun guessVoiceGender(voice: Voice): String =
        classifyVoiceGender(
            name = voice.name,
            localeTag = voice.locale.toLanguageTag(),
            features = voice.features.orEmpty()
        )

    fun openDeviceTtsSettings(context: Context) {
        try {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val install = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(install)
            } catch (_: Exception) {
                _state.value = _state.value.copy(sttError = "Unable to open device Text-to-Speech settings.")
            }
        }
    }

    /**
     * Starts embedded SpeechRecognizer on the main thread. Returns false if the caller should
     * launch the system RecognizerIntent Activity fallback (e.g. device lacks RecognitionService).
     *
     * @param enableAutoDetect hints Android 14+ SpeechRecognizer to detect among hi-IN, en-IN, en-US
     * @param startDelayMs optional echo-guard delay (e.g., 450ms after TTS finishes speaking)
     * @param onNoSpeech optional callback distinguishing quiet timeout from fatal errors
     */
    fun startListening(
        languageTag: String,
        enableAutoDetect: Boolean = false,
        startDelayMs: Long = 0L,
        onNoSpeech: ((isQuietTimeout: Boolean, message: String) -> Unit)? = null,
        onResult: (String) -> Unit
    ): Boolean {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                sttError = "Microphone permission is required. Please allow mic access to talk."
            )
            return true
        }

        val embeddedOk = isEmbeddedRecognizerAvailable()
        val onDeviceOk = isOnDeviceRecognizerAvailable()
        val systemOk = isSystemRecognizerIntentAvailable()
        _state.value = _state.value.copy(
            sttAvailable = embeddedOk || onDeviceOk,
            onDeviceSttAvailable = onDeviceOk,
            systemRecognizerAvailable = systemOk,
            activeLanguageTag = languageTag,
            autoLangDetectRequested = enableAutoDetect && Build.VERSION.SDK_INT >= 34
        )
        if (!embeddedOk && !onDeviceOk) {
            if (!systemOk) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = false,
                    speechDetected = false,
                    micLevel = 0f,
                    sttError = "No speech recognition service is installed on this device."
                )
            }
            return false
        }

        onFinalTranscript = onResult
        onNoSpeechCallback = onNoSpeech

        runOnMain {
            clearDelayedStart()
            stopSpeaking()
            sessionCancelledByUser = false
            usedFallbackThisTurn = false
            usedOnDeviceThisTurn = !embeddedOk && onDeviceOk
            activeIntentLanguageTag = languageTag
            activeAutoDetectRequested = enableAutoDetect

            if (startDelayMs > 0L) {
                val scheduledSession = activeRecognitionSessionId + 1
                val runnable = Runnable {
                    if (sessionCancelledByUser || activeRecognitionSessionId + 1 != scheduledSession) return@Runnable
                    beginRecognitionSessionInternal(
                        languageTag = languageTag,
                        enableAutoDetect = enableAutoDetect,
                        useOnDevice = usedOnDeviceThisTurn
                    )
                }
                delayedStartRunnable = runnable
                mainHandler.postDelayed(runnable, startDelayMs)
            } else {
                beginRecognitionSessionInternal(
                    languageTag = languageTag,
                    enableAutoDetect = enableAutoDetect,
                    useOnDevice = usedOnDeviceThisTurn
                )
            }
        }
        return true
    }

    private fun beginRecognitionSessionInternal(
        languageTag: String,
        enableAutoDetect: Boolean,
        useOnDevice: Boolean
    ) {
        // Cleanly tear down any previous recognizer before starting a fresh session
        destroyRecognizerInternal(keepFinalTranscript = true)

        val sessionId = ++activeRecognitionSessionId
        latestPartialTranscript = ""
        resultDeliveredForSession = false
        sessionCancelledByUser = false
        usedOnDeviceThisTurn = useOnDevice

        val recognizer = try {
            if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        } catch (e: Exception) {
            // Fall back from on-device to default recognizer if creation fails
            if (useOnDevice && isEmbeddedRecognizerAvailable()) {
                beginRecognitionSessionInternal(languageTag, enableAutoDetect, useOnDevice = false)
                return
            }
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                usingOnDeviceStt = false,
                sttError = e.localizedMessage ?: "Unable to initialize speech recognizer."
            )
            return
        }
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (sessionId != activeRecognitionSessionId) return
                _state.value = _state.value.copy(
                    isListening = true,
                    isFinalizingSpeech = false,
                    speechDetected = false,
                    micLevel = 0f,
                    usingOnDeviceStt = useOnDevice,
                    activeLanguageTag = languageTag,
                    sttError = null,
                    partialTranscript = ""
                )
            }

            override fun onBeginningOfSpeech() {
                if (sessionId != activeRecognitionSessionId) return
                _state.value = _state.value.copy(
                    isListening = true,
                    speechDetected = true,
                    sttError = null
                )
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (sessionId != activeRecognitionSessionId) return
                if (!_state.value.isListening) return
                val level = normalizeMicRmsDb(rmsdB)
                val heard = _state.value.speechDetected || rmsdB >= 5.0f
                val prev = _state.value.micLevel
                if (kotlin.math.abs(level - prev) >= 0.03f || heard != _state.value.speechDetected) {
                    _state.value = _state.value.copy(
                        micLevel = level,
                        speechDetected = heard
                    )
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (sessionId != activeRecognitionSessionId) return
                // Do NOT destroy here — wait for onResults / late onPartialResults recovery!
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = true,
                    micLevel = 0f
                )
                scheduleFinalizeFallback(sessionId)
            }

            override fun onError(error: Int) {
                if (sessionId != activeRecognitionSessionId) return
                clearFinalizeFallback()

                // If user pressed Stop/Cancel explicitly, stay silent.
                if (sessionCancelledByUser || error == SpeechRecognizer.ERROR_CLIENT) {
                    destroyRecognizerInternal(keepFinalTranscript = true)
                    return
                }

                // 1. Recover any real words already heard before reporting NO_MATCH / TIMEOUT / SERVER!
                val recovered = resolveRecognizedTranscript(null, latestPartialTranscript)
                if ((error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_SERVER ||
                        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) &&
                    recovered.isNotEmpty()
                ) {
                    deliverTranscript(sessionId, recovered)
                    destroyRecognizerInternal(keepFinalTranscript = true)
                    return
                }

                // 2. If cloud STT failed due to network/server, try on-device recognizer ONCE (API 31+)
                if (!useOnDevice && !usedFallbackThisTurn &&
                    isRetryableNetworkOrServerError(error) &&
                    isOnDeviceRecognizerAvailable()
                ) {
                    usedFallbackThisTurn = true
                    destroyRecognizerInternal(keepFinalTranscript = true)
                    scheduleInternalRetry(languageTag, enableAutoDetect, useOnDevice = true)
                    return
                }

                // 3. If a language pack isn't installed/supported (Android 13+), fall back to en-IN ONCE
                if (!usedFallbackThisTurn &&
                    isLanguagePackError(error) &&
                    !languageTag.equals("en-IN", ignoreCase = true)
                ) {
                    usedFallbackThisTurn = true
                    destroyRecognizerInternal(keepFinalTranscript = true)
                    scheduleInternalRetry("en-IN", enableAutoDetect = false, useOnDevice = false)
                    return
                }

                // 4. Retry once after brief release cooldown if recognizer was busy
                if (!usedFallbackThisTurn && error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                    usedFallbackThisTurn = true
                    destroyRecognizerInternal(keepFinalTranscript = true)
                    scheduleInternalRetry(languageTag, enableAutoDetect, useOnDevice = useOnDevice, delayMs = 350L)
                    return
                }

                val isQuietTimeout = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT

                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO ->
                        "Microphone audio error. Close any other app using the mic and retry."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required. Please allow mic access."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Connection error during speech recognition. Check your internet and tap Retry."
                    SpeechRecognizer.ERROR_SERVER ->
                        "Speech service is temporarily unavailable. Please tap Retry."
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "No speech heard. Speak closer to the microphone and try again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                        "Speech engine is busy. Wait a moment and tap Retry."
                    12, 13 ->
                        "Selected language pack isn't installed for speech recognition. Try English or download Hindi in Android Settings."
                    10 ->
                        "Too many speech requests. Pause a moment and tap Retry."
                    else -> "Voice input failed (code $error). Please tap Retry."
                }

                destroyRecognizerInternal(keepFinalTranscript = true)
                if (isQuietTimeout && onNoSpeechCallback != null) {
                    onNoSpeechCallback?.invoke(true, msg)
                } else {
                    _state.value = _state.value.copy(
                        isListening = false,
                        isFinalizingSpeech = false,
                        speechDetected = false,
                        micLevel = 0f,
                        sttError = msg,
                        partialTranscript = ""
                    )
                }
            }

            override fun onResults(results: Bundle?) {
                if (sessionId != activeRecognitionSessionId) return
                clearFinalizeFallback()
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val unstable = results?.getStringArrayList("android.speech.extra.UNSTABLE_TEXT")
                    ?.firstOrNull { !it.isNullOrBlank() }
                    .orEmpty()
                val resolved = resolveRecognizedTranscript(
                    finalResults = matches,
                    partialFallback = latestPartialTranscript.ifBlank { unstable }
                )
                if (resolved.isNotEmpty()) {
                    deliverTranscript(sessionId, resolved)
                } else if (!sessionCancelledByUser) {
                    val cb = onNoSpeechCallback
                    if (cb != null) {
                        cb.invoke(true, "No speech heard. Speak closer to the microphone and try again.")
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            isFinalizingSpeech = false,
                            speechDetected = false,
                            micLevel = 0f,
                            partialTranscript = "",
                            sttError = "No speech heard. Speak closer to the microphone and try again."
                        )
                    }
                }
                destroyRecognizerInternal(keepFinalTranscript = true)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (sessionId != activeRecognitionSessionId) return
                val partial = extractPartialTranscript(partialResults)
                if (partial.isNotEmpty()) {
                    latestPartialTranscript = partial
                    _state.value = _state.value.copy(
                        partialTranscript = partial,
                        speechDetected = true,
                        sttError = null
                    )
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = buildRecognizerIntent(
            languageTag = languageTag,
            callingPackage = appContext.packageName,
            enableAutoDetect = enableAutoDetect
        )
        try {
            recognizer.startListening(intent)
            _state.value = _state.value.copy(
                isListening = true,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                usingOnDeviceStt = useOnDevice,
                activeLanguageTag = languageTag,
                sttError = null,
                partialTranscript = ""
            )
        } catch (e: Exception) {
            destroyRecognizerInternal(keepFinalTranscript = true)
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                sttError = e.localizedMessage ?: "Unable to start microphone."
            )
        }
    }

    private fun scheduleInternalRetry(
        languageTag: String,
        enableAutoDetect: Boolean,
        useOnDevice: Boolean,
        delayMs: Long = 220L
    ) {
        clearDelayedStart()
        val expectedSession = activeRecognitionSessionId
        val runnable = Runnable {
            if (sessionCancelledByUser || activeRecognitionSessionId != expectedSession) return@Runnable
            beginRecognitionSessionInternal(languageTag, enableAutoDetect, useOnDevice)
        }
        delayedStartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    /**
     * Gracefully tells Android SpeechRecognizer the user finished speaking, WITHOUT calling
     * cancel()/destroy(), so onResults() can deliver the final transcript cleanly!
     */
    fun finishListening() {
        runOnMain {
            val recognizer = speechRecognizer ?: return@runOnMain
            if (!_state.value.isListening && !_state.value.isFinalizingSpeech) return@runOnMain
            val sessionId = activeRecognitionSessionId
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = true,
                micLevel = 0f
            )
            try {
                recognizer.stopListening()
            } catch (_: Exception) {
                val fallback = resolveRecognizedTranscript(null, latestPartialTranscript)
                if (fallback.isNotEmpty()) {
                    deliverTranscript(sessionId, fallback)
                }
                destroyRecognizerInternal(keepFinalTranscript = true)
                return@runOnMain
            }
            scheduleFinalizeFallback(sessionId)
        }
    }

    /**
     * Immediately aborts listening/recognition without emitting a false "No speech detected" error.
     */
    fun stopListening() {
        runOnMain {
            sessionCancelledByUser = true
            clearDelayedStart()
            clearFinalizeFallback()
            val pending = resolveRecognizedTranscript(null, latestPartialTranscript)
            destroyRecognizerInternal(keepFinalTranscript = true)
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                partialTranscript = pending.takeIf { it.isNotEmpty() && !resultDeliveredForSession }.orEmpty()
            )
        }
    }

    /**
     * Handles final text coming back from the system RecognizerIntent Activity fallback.
     */
    fun handleExternalRecognitionResult(matches: List<String>?, onResult: (String) -> Unit) {
        val resolved = resolveRecognizedTranscript(matches, "")
        if (resolved.isNotEmpty()) {
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                partialTranscript = "",
                lastFinalTranscript = resolved,
                sttError = null
            )
            onResult(resolved)
        } else {
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                sttError = "No speech heard. Speak closer to the microphone and try again."
            )
        }
    }

    private fun deliverTranscript(sessionId: Long, text: String) {
        if (sessionId != activeRecognitionSessionId || resultDeliveredForSession) return
        val clean = text.trim()
        if (clean.isEmpty()) return
        resultDeliveredForSession = true
        latestPartialTranscript = ""
        _state.value = _state.value.copy(
            isListening = false,
            isFinalizingSpeech = false,
            speechDetected = false,
            micLevel = 0f,
            partialTranscript = "",
            lastFinalTranscript = clean,
            sttError = null
        )
        onFinalTranscript?.invoke(clean)
    }

    private fun scheduleFinalizeFallback(sessionId: Long) {
        clearFinalizeFallback()
        val runnable = Runnable {
            if (sessionId != activeRecognitionSessionId || resultDeliveredForSession) return@Runnable
            val fallback = resolveRecognizedTranscript(null, latestPartialTranscript)
            if (fallback.isNotEmpty()) {
                deliverTranscript(sessionId, fallback)
            } else if (!sessionCancelledByUser) {
                val cb = onNoSpeechCallback
                if (cb != null) {
                    cb.invoke(true, "No speech heard. Speak closer to the microphone and try again.")
                } else {
                    _state.value = _state.value.copy(
                        isListening = false,
                        isFinalizingSpeech = false,
                        speechDetected = false,
                        micLevel = 0f,
                        partialTranscript = "",
                        sttError = "No speech heard. Speak closer to the microphone and try again."
                    )
                }
            }
            destroyRecognizerInternal(keepFinalTranscript = true)
        }
        finalizeTimeoutRunnable = runnable
        // Allow up to 4 seconds for cloud/mobile STT to deliver final hypotheses on longer phrases.
        mainHandler.postDelayed(runnable, 4000L)
    }

    private fun clearFinalizeFallback() {
        finalizeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        finalizeTimeoutRunnable = null
    }

    private fun clearDelayedStart() {
        delayedStartRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedStartRunnable = null
    }

    private fun destroyRecognizerInternal(keepFinalTranscript: Boolean) {
        clearFinalizeFallback()
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                speechDetected = false,
                micLevel = 0f,
                lastFinalTranscript = if (keepFinalTranscript) _state.value.lastFinalTranscript else ""
            )
        }
    }

    fun clearSttError() {
        _state.value = _state.value.copy(sttError = null, voiceError = null)
    }

    fun speakTestSample(
        preferredLangTag: String,
        responseLanguage: AssistantLanguage = AssistantLanguage.AUTO
    ): Boolean {
        val sample = when (responseLanguage) {
            AssistantLanguage.HINDI ->
                "नमस्ते! मैं आपका AY AI Assistant हूँ। आपकी चुनी हुई आवाज़ तैयार है।"
            AssistantLanguage.ENGLISH ->
                "Hello! I am AY AI Assistant. Your selected voice is ready and sounding clear."
            AssistantLanguage.HINGLISH ->
                "Hello! Main aapka AY AI Assistant hoon. Aapki selected voice bilkul ready hai!"
            AssistantLanguage.AUTO -> when {
                preferredLangTag.lowercase().startsWith("hi") ->
                    "नमस्ते! मैं आपका AY AI Assistant हूँ। आपकी चुनी हुई आवाज़ तैयार है।"
                preferredLangTag.lowercase().startsWith("en-us") ->
                    "Hello! I am AY AI Assistant. Your selected voice is ready and sounding clear."
                else ->
                    "Hello! Main aapka AY AI Assistant hoon. Aapki selected voice bilkul ready hai!"
            }
        }
        return speakMessage(
            messageId = -999L,
            rawText = sample,
            preferredLangTag = preferredLangTag,
            responseLanguage = responseLanguage
        )
    }

    fun speakMessage(
        messageId: Long,
        rawText: String,
        preferredLangTag: String,
        responseLanguage: AssistantLanguage = AssistantLanguage.AUTO
    ): Boolean {
        val tts = textToSpeech
        if (tts == null || !_state.value.ttsReady) {
            val msg = "Speech Synthesis Failed: Text-to-speech engine is not ready on this device."
            _state.value = _state.value.copy(sttError = msg, voiceError = msg)
            return false
        }

        val effectiveTag = when (responseLanguage) {
            AssistantLanguage.HINDI -> "hi-IN"
            AssistantLanguage.ENGLISH -> "en-US"
            AssistantLanguage.HINGLISH -> "hi-IN"
            AssistantLanguage.AUTO -> preferredLangTag
        }
        val segments = VoiceLanguageSegmenter.segment(rawText, effectiveTag)
        if (segments.isEmpty()) return false

        // Pre-validate voice availability for locked gender so we NEVER silently play the wrong gender
        val lockedGender = _state.value.preferredGender
        if (lockedGender != VoiceGender.AUTO) {
            val needsHindi = segments.any { it.lang == SpeechLang.HINDI }
            val needsEnglish = segments.any { it.lang == SpeechLang.ENGLISH }
            val hasRequiredVoice = when (responseLanguage) {
                AssistantLanguage.HINGLISH ->
                    resolvedHinglishVoice != null ||
                        (!needsHindi || resolvedHindiVoice != null) && (!needsEnglish || resolvedEnglishVoice != null)
                AssistantLanguage.HINDI ->
                    resolvedHindiVoice != null || resolvedHinglishVoice != null
                AssistantLanguage.ENGLISH ->
                    resolvedEnglishVoice != null
                AssistantLanguage.AUTO ->
                    (if (needsHindi) resolvedHindiVoice != null || resolvedHinglishVoice != null else true) &&
                        (if (needsEnglish) resolvedEnglishVoice != null || resolvedHinglishVoice != null else true)
            }
            if (!hasRequiredVoice) {
                val missingLang = when {
                    responseLanguage == AssistantLanguage.HINGLISH -> "Hinglish"
                    needsHindi && resolvedHindiVoice == null -> "Hindi"
                    needsEnglish && resolvedEnglishVoice == null -> "English"
                    else -> "selected"
                }
                val msg = "Voice Not Available: No ${lockedGender.label} $missingLang voice is installed on this device. Install one in Device TTS Settings or switch Voice Gender to Device Default."
                _state.value = _state.value.copy(sttError = msg, voiceError = msg)
                return false
            }
        }

        stopSpeaking()
        requestTtsAudioFocus()
        activeResponseLanguageMode = responseLanguage
        speechSegments = segments
        currentSegmentIndex = 0
        activeMessageId = messageId
        activeSessionId = UUID.randomUUID().toString()
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.PLAYING,
            speakingMessageId = messageId,
            voiceError = null
        )
        return speakCurrentSegment()
    }

    fun pauseSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PLAYING) {
            textToSpeech?.stop()
            abandonTtsAudioFocus()
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PAUSED)
        }
    }

    fun resumeSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PAUSED && currentSegmentIndex < speechSegments.size) {
            requestTtsAudioFocus()
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PLAYING)
            speakCurrentSegment()
        }
    }

    fun stopSpeaking() {
        val hadActive = _state.value.ttsStatus != SpeechPlaybackStatus.IDLE || activeMessageId != null
        textToSpeech?.stop()
        if (hadActive) {
            resetTtsPlayback(completedNaturally = false)
        } else {
            abandonTtsAudioFocus()
        }
    }

    private fun speakCurrentSegment(): Boolean {
        val tts = textToSpeech ?: run {
            resetTtsPlayback(completedNaturally = false)
            return false
        }
        val segment = speechSegments.getOrNull(currentSegmentIndex) ?: run {
            resetTtsPlayback(completedNaturally = true)
            return false
        }

        val lockedGender = _state.value.preferredGender
        val chosenVoice: Voice? = when (activeResponseLanguageMode) {
            AssistantLanguage.HINGLISH -> resolvedHinglishVoice
                ?: if (segment.lang == SpeechLang.HINDI) resolvedHindiVoice else resolvedEnglishVoice
            AssistantLanguage.HINDI -> resolvedHindiVoice ?: resolvedHinglishVoice
            AssistantLanguage.ENGLISH -> resolvedEnglishVoice
            AssistantLanguage.AUTO -> when (segment.lang) {
                SpeechLang.HINDI -> resolvedHindiVoice ?: resolvedHinglishVoice
                SpeechLang.ENGLISH -> resolvedEnglishVoice ?: resolvedHinglishVoice
            }
        }

        if (chosenVoice != null) {
            val status = try {
                tts.setVoice(chosenVoice)
            } catch (_: Exception) {
                TextToSpeech.ERROR
            }
            if (status != TextToSpeech.SUCCESS) {
                val msg = "Speech Synthesis Failed: Unable to activate the ${lockedGender.label} voice on this device."
                _state.value = _state.value.copy(sttError = msg, voiceError = msg)
                resetTtsPlayback(completedNaturally = false)
                return false
            }
        } else if (lockedGender == VoiceGender.AUTO) {
            tts.language = Locale.forLanguageTag(
                if (segment.lang == SpeechLang.HINDI) "hi-IN" else "en-IN"
            )
        } else {
            val langName = if (segment.lang == SpeechLang.HINDI) "Hindi" else "English"
            val msg = "Voice Not Available: No ${lockedGender.label} $langName voice is installed."
            _state.value = _state.value.copy(sttError = msg, voiceError = msg)
            resetTtsPlayback(completedNaturally = false)
            return false
        }

        tts.setSpeechRate(_state.value.speechRate)
        tts.setPitch(_state.value.speechPitch)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, _state.value.speechVolume.coerceIn(0.1f, 1.0f))
        }

        val baseId = "${activeSessionId}_$currentSegmentIndex"
        val res = if (segment.pauseAfterMs > 0L) {
            val s1 = tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, params, "${baseId}_speech")
            if (s1 == TextToSpeech.SUCCESS) {
                tts.playSilentUtterance(segment.pauseAfterMs, TextToSpeech.QUEUE_ADD, "${baseId}_done")
            } else {
                TextToSpeech.ERROR
            }
        } else {
            tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, params, "${baseId}_done")
        }

        if (res != TextToSpeech.SUCCESS) {
            val msg = "Audio Playback Error: Device TTS failed to speak this message."
            _state.value = _state.value.copy(sttError = msg, voiceError = msg)
            resetTtsPlayback(completedNaturally = false)
            return false
        }
        return true
    }

    private fun requestTtsAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                ttsAudioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonTtsAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ttsAudioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                ttsAudioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }

    private fun resetTtsPlayback(completedNaturally: Boolean = false) {
        val finishedMsgId = activeMessageId
        val shouldNotify = finishedMsgId != null
        speechSegments = emptyList()
        currentSegmentIndex = 0
        activeMessageId = null
        activeSessionId = ""
        abandonTtsAudioFocus()
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.IDLE,
            speakingMessageId = null
        )
        if (shouldNotify) {
            onPlaybackFinishedListener?.invoke(finishedMsgId, completedNaturally)
        }
    }

    fun release() {
        runOnMain {
            sessionCancelledByUser = true
            clearDelayedStart()
            destroyRecognizerInternal(keepFinalTranscript = false)
            onPlaybackFinishedListener = null
            stopSpeaking()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
    }
}
