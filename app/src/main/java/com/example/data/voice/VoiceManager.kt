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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class SpeechPlaybackStatus {
    IDLE, PLAYING, PAUSED
}

enum class VoiceGender(val id: String, val label: String) {
    FEMALE("female", "Female (Default)"),
    MALE("male", "Male"),
    AUTO("auto", "Device Default");

    companion object {
        fun fromId(id: String?): VoiceGender = entries.firstOrNull { it.id == id } ?: FEMALE
    }
}

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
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
    val preferredGender: VoiceGender = VoiceGender.FEMALE,
    val activeHindiVoiceSummary: String = "Inspecting device voices…",
    val activeEnglishVoiceSummary: String = "Inspecting device voices…",
    val hindiGenderVerification: String = "Checking…",
    val englishGenderVerification: String = "Checking…",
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
    private var resolvedHindiVoice: Voice? = null
    private var resolvedEnglishVoice: Voice? = null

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

                val options = voices
                    .take(40)
                    .map { voice ->
                        val gender = guessVoiceGender(voice)
                        val gLabel = when (gender) {
                            "female" -> "Female (metadata)"
                            "male" -> "Male (metadata)"
                            else -> "Gender not verified"
                        }
                        val netTag = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
                        VoiceOption(
                            name = voice.name,
                            displayLabel = "${voice.locale.displayLanguage} (${voice.locale.country.ifBlank { "Global" }}) • $gLabel • $netTag",
                            localeTag = voice.locale.toLanguageTag(),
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
        volume: Float = _state.value.speechVolume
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
            preferredGender = preferredGender
        )
        if (_state.value.ttsReady) {
            refreshResolvedVoices()
        }
    }

    private fun refreshResolvedVoices() {
        val preferredGender = _state.value.preferredGender
        val customVoice = _state.value.selectedVoiceName.takeIf { it.isNotBlank() }
            ?.let { name -> allDeviceVoices.firstOrNull { it.name == name } }

        val hiPool = allDeviceVoices.filter { it.locale.language.lowercase() == "hi" }
        val enPool = allDeviceVoices.filter { it.locale.language.lowercase() == "en" }

        val (hiVoice, hiFallback) = pickBestVoice(
            pool = hiPool,
            preferredCountry = "IN",
            preferredGender = preferredGender,
            overrideVoice = customVoice?.takeIf { it.locale.language.lowercase() == "hi" }
        )
        val (enVoice, enFallback) = pickBestVoice(
            pool = enPool,
            preferredCountry = "IN",
            preferredGender = preferredGender,
            overrideVoice = customVoice?.takeIf { it.locale.language.lowercase() == "en" }
        )

        resolvedHindiVoice = hiVoice
        resolvedEnglishVoice = enVoice

        val fallbackNotes = mutableListOf<String>()
        if (hiVoice == null) {
            fallbackNotes.add("No Hindi (hi-IN) voice pack installed — install Hindi voice in Device TTS Settings for accurate Hindi/Hinglish.")
        } else if (hiFallback != null) {
            fallbackNotes.add(hiFallback)
        }
        if (enVoice == null) {
            fallbackNotes.add("No English voice pack detected; using system default.")
        } else if (enFallback != null) {
            fallbackNotes.add(enFallback)
        }

        _state.value = _state.value.copy(
            activeHindiVoiceSummary = formatVoiceSummary(hiVoice, "Hindi voice not installed"),
            activeEnglishVoiceSummary = formatVoiceSummary(enVoice, "Using system default English"),
            hindiGenderVerification = verificationLabel(hiVoice, preferredGender),
            englishGenderVerification = verificationLabel(enVoice, preferredGender),
            hindiOfflineAvailable = hiVoice?.let { !it.isNetworkConnectionRequired } ?: false,
            englishOfflineAvailable = enVoice?.let { !it.isNetworkConnectionRequired } ?: false,
            voiceFallbackNotice = fallbackNotes.joinToString(" ")
        )
    }

    private fun verificationLabel(voice: Voice?, preferredGender: VoiceGender): String {
        if (voice == null) return "Not installed"
        val g = guessVoiceGender(voice)
        return when {
            g == "female" && preferredGender == VoiceGender.FEMALE -> "Female (verified via metadata)"
            g == "male" && preferredGender == VoiceGender.MALE -> "Male (verified via metadata)"
            g == "female" -> "Female (metadata)"
            g == "male" -> "Male (metadata)"
            else -> "Gender not verified (best available voice)"
        }
    }

    private fun pickBestVoice(
        pool: List<Voice>,
        preferredCountry: String,
        preferredGender: VoiceGender,
        overrideVoice: Voice?
    ): Pair<Voice?, String?> {
        if (overrideVoice != null) return overrideVoice to null
        if (pool.isEmpty()) return null to null

        val targetGenderKey = when (preferredGender) {
            VoiceGender.FEMALE -> "female"
            VoiceGender.MALE -> "male"
            VoiceGender.AUTO -> null
        }

        val ranked = pool.sortedWith(
            compareByDescending<Voice> { it.quality }
                .thenBy { it.isNetworkConnectionRequired }
                .thenByDescending { it.locale.country.equals(preferredCountry, ignoreCase = true) }
        )

        if (targetGenderKey == null) {
            return ranked.first() to null
        }

        val genderMatch = ranked.firstOrNull { guessVoiceGender(it) == targetGenderKey }
        return if (genderMatch != null) {
            genderMatch to null
        } else {
            val chosen = ranked.first()
            val langLabel = chosen.locale.displayLanguage.ifBlank { chosen.locale.language }
            chosen to "No distinct ${preferredGender.id} $langLabel voice detected; using best available voice (${guessVoiceGender(chosen)})."
        }
    }

    private fun formatVoiceSummary(voice: Voice?, missingLabel: String): String {
        if (voice == null) return missingLabel
        val genderLabel = when (guessVoiceGender(voice)) {
            "female" -> "Female"
            "male" -> "Male"
            else -> "Gender not verified"
        }
        val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
        val country = voice.locale.country.ifBlank { "Global" }
        return "$genderLabel • ${voice.locale.displayLanguage} ($country) • $mode"
    }

    private fun guessVoiceGender(voice: Voice): String {
        val raw = (voice.name + " " + voice.features.orEmpty().joinToString(" ")).lowercase()
        val explicitFemale = listOf(
            "female", "#female", "-f-", "_f_", "hia", "hic", "hie", "hid", "hif",
            "sfg", "iom", "iog", "ena", "ene", "eng", "inf", "tpf", "lpf", "gba", "gbc", "neural2-a", "neural2-c", "wavenet-a", "wavenet-c"
        )
        val explicitMale = listOf(
            "male", "#male", "-m-", "_m_", "hib", "hii", "him", "iod", "iol",
            "enb", "end", "enf", "inm", "tpm", "lpm", "gbb", "gbd", "neural2-b", "neural2-d", "wavenet-b", "wavenet-d"
        )
        return when {
            explicitFemale.any { it in raw } && !raw.contains("#male") && !raw.contains("male_1") -> "female"
            explicitMale.any { it in raw } -> "male"
            else -> "unknown"
        }
    }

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
        _state.value = _state.value.copy(sttError = null)
    }

    fun speakTestSample(preferredLangTag: String) {
        val sample = when {
            preferredLangTag.lowercase().startsWith("hi") ->
                "नमस्ते! मैं आपका AY AI Assistant हूँ। आपका AI Assistant अब Ready है!"
            preferredLangTag.lowercase().startsWith("en-us") ->
                "Hello! I am AY AI Assistant. Everything sounds crisp and ready to help you."
            else ->
                "Hello! मैं आपका AY AI Assistant हूँ। Bhai, your AI Assistant ab Ready hai!"
        }
        speakMessage(messageId = -999L, rawText = sample, preferredLangTag = preferredLangTag)
    }

    fun speakMessage(messageId: Long, rawText: String, preferredLangTag: String): Boolean {
        val tts = textToSpeech
        if (tts == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(sttError = "Text-to-speech engine is not ready on this device.")
            return false
        }

        val segments = VoiceLanguageSegmenter.segment(rawText, preferredLangTag)
        if (segments.isEmpty()) return false

        stopSpeaking()
        requestTtsAudioFocus()
        tts.setSpeechRate(_state.value.speechRate)

        speechSegments = segments
        currentSegmentIndex = 0
        activeMessageId = messageId
        activeSessionId = UUID.randomUUID().toString()
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.PLAYING,
            speakingMessageId = messageId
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

        when (segment.lang) {
            SpeechLang.HINDI -> {
                val hv = resolvedHindiVoice
                if (hv != null) {
                    tts.voice = hv
                } else {
                    tts.language = Locale.forLanguageTag("hi-IN")
                }
            }
            SpeechLang.ENGLISH -> {
                val ev = resolvedEnglishVoice
                if (ev != null) {
                    tts.voice = ev
                } else {
                    tts.language = Locale.forLanguageTag("en-IN")
                }
            }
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
