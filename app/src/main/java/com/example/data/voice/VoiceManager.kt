package com.example.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
    val partialTranscript: String = "",
    val lastFinalTranscript: String = "",
    val sttError: String? = null,
    val sttAvailable: Boolean = true,
    val systemRecognizerAvailable: Boolean = true,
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
 * Builds the standard Android RecognizerIntent configured for natural pauses and
 * multilingual Hindi/English/Hinglish recognition where installed.
 */
fun buildRecognizerIntent(languageTag: String): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, "com.example")
        // Give users natural breathing room & thinking pauses before Android ends capture.
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
    }

class VoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        VoiceUiState(
            sttAvailable = isEmbeddedRecognizerAvailable(),
            systemRecognizerAvailable = isSystemRecognizerIntentAvailable()
        )
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var onFinalTranscript: ((String) -> Unit)? = null

    // Session guards to prevent duplicate sessions, premature destroys, and stale callbacks
    private var activeRecognitionSessionId: Long = 0L
    private var latestPartialTranscript: String = ""
    private var resultDeliveredForSession: Boolean = false
    private var sessionCancelledByUser: Boolean = false
    private var finalizeTimeoutRunnable: Runnable? = null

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

    private fun isEmbeddedRecognizerAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(appContext)
    } catch (_: Exception) {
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

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == null || utteranceId != "${activeSessionId}_${currentSegmentIndex}_done") return
                        if (_state.value.ttsStatus != SpeechPlaybackStatus.PLAYING) return
                        currentSegmentIndex++
                        if (currentSegmentIndex < speechSegments.size) {
                            speakCurrentSegment()
                        } else {
                            resetTtsPlayback()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null && utteranceId.startsWith(activeSessionId)) {
                            resetTtsPlayback()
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
     * launch the system RecognizerIntent Activity fallback (e.g. WebView/device lacks service).
     */
    fun startListening(languageTag: String, onResult: (String) -> Unit): Boolean {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                sttError = "Microphone permission is required."
            )
            return true
        }

        val embeddedOk = isEmbeddedRecognizerAvailable()
        val systemOk = isSystemRecognizerIntentAvailable()
        _state.value = _state.value.copy(
            sttAvailable = embeddedOk,
            systemRecognizerAvailable = systemOk
        )
        if (!embeddedOk) {
            if (!systemOk) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = false,
                    sttError = "Speech recognition service is unavailable on this device."
                )
            }
            return false
        }

        onFinalTranscript = onResult

        runOnMain {
            stopSpeaking()
            // Cleanly tear down any previous recognizer before starting a fresh session
            destroyRecognizerInternal(keepFinalTranscript = true)

            val sessionId = ++activeRecognitionSessionId
            latestPartialTranscript = ""
            resultDeliveredForSession = false
            sessionCancelledByUser = false

            val recognizer = try {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = false,
                    sttError = e.localizedMessage ?: "Unable to initialize speech recognizer."
                )
                return@runOnMain
            }
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (sessionId != activeRecognitionSessionId) return
                    _state.value = _state.value.copy(
                        isListening = true,
                        isFinalizingSpeech = false,
                        sttError = null,
                        partialTranscript = ""
                    )
                }

                override fun onBeginningOfSpeech() {
                    if (sessionId != activeRecognitionSessionId) return
                    _state.value = _state.value.copy(
                        isListening = true,
                        sttError = null
                    )
                }

                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (sessionId != activeRecognitionSessionId) return
                    // Do NOT destroy here — wait for onResults / onPartialResults recovery!
                    _state.value = _state.value.copy(
                        isListening = false,
                        isFinalizingSpeech = true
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

                    // CRITICAL FIX: Recover real heard words from partial results before reporting NO_MATCH/TIMEOUT!
                    val recovered = resolveRecognizedTranscript(null, latestPartialTranscript)
                    if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                        recovered.isNotEmpty()
                    ) {
                        deliverTranscript(sessionId, recovered)
                        destroyRecognizerInternal(keepFinalTranscript = true)
                        return
                    }

                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check if another app is using the microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network unavailable for speech recognition."
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try speaking again."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech engine is busy. Please tap Mic to retry."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try speaking again."
                        else -> "Voice input failed ($error). Please retry."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        isFinalizingSpeech = false,
                        sttError = msg,
                        partialTranscript = ""
                    )
                    destroyRecognizerInternal(keepFinalTranscript = true)
                }

                override fun onResults(results: Bundle?) {
                    if (sessionId != activeRecognitionSessionId) return
                    clearFinalizeFallback()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val resolved = resolveRecognizedTranscript(matches, latestPartialTranscript)
                    if (resolved.isNotEmpty()) {
                        deliverTranscript(sessionId, resolved)
                    } else if (!sessionCancelledByUser) {
                        _state.value = _state.value.copy(
                            isListening = false,
                            isFinalizingSpeech = false,
                            partialTranscript = "",
                            sttError = "No speech detected. Try speaking again."
                        )
                    }
                    destroyRecognizerInternal(keepFinalTranscript = true)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (sessionId != activeRecognitionSessionId) return
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (partial.isNotEmpty()) {
                        latestPartialTranscript = partial
                        _state.value = _state.value.copy(
                            partialTranscript = partial,
                            sttError = null
                        )
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = buildRecognizerIntent(languageTag).apply {
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            try {
                recognizer.startListening(intent)
                _state.value = _state.value.copy(
                    isListening = true,
                    isFinalizingSpeech = false,
                    sttError = null,
                    partialTranscript = ""
                )
            } catch (e: Exception) {
                destroyRecognizerInternal(keepFinalTranscript = true)
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = false,
                    sttError = e.localizedMessage ?: "Unable to start microphone."
                )
            }
        }
        return true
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
                isFinalizingSpeech = true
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
            clearFinalizeFallback()
            val pending = resolveRecognizedTranscript(null, latestPartialTranscript)
            destroyRecognizerInternal(keepFinalTranscript = true)
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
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
                partialTranscript = "",
                lastFinalTranscript = resolved,
                sttError = null
            )
            onResult(resolved)
        } else {
            _state.value = _state.value.copy(
                isListening = false,
                isFinalizingSpeech = false,
                sttError = "No speech detected. Try speaking again."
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
                _state.value = _state.value.copy(
                    isListening = false,
                    isFinalizingSpeech = false,
                    partialTranscript = "",
                    sttError = "No speech detected. Try speaking again."
                )
            }
            destroyRecognizerInternal(keepFinalTranscript = true)
        }
        finalizeTimeoutRunnable = runnable
        mainHandler.postDelayed(runnable, 2600L)
    }

    private fun clearFinalizeFallback() {
        finalizeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        finalizeTimeoutRunnable = null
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

    fun speakMessage(messageId: Long, rawText: String, preferredLangTag: String) {
        val tts = textToSpeech
        if (tts == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(sttError = "Text-to-speech engine is not ready on this device.")
            return
        }

        val segments = VoiceLanguageSegmenter.segment(rawText, preferredLangTag)
        if (segments.isEmpty()) return

        stopSpeaking()
        tts.setSpeechRate(_state.value.speechRate)

        speechSegments = segments
        currentSegmentIndex = 0
        activeMessageId = messageId
        activeSessionId = UUID.randomUUID().toString()
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.PLAYING,
            speakingMessageId = messageId
        )
        speakCurrentSegment()
    }

    fun pauseSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PLAYING) {
            textToSpeech?.stop()
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PAUSED)
        }
    }

    fun resumeSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PAUSED && currentSegmentIndex < speechSegments.size) {
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PLAYING)
            speakCurrentSegment()
        }
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
        resetTtsPlayback()
    }

    private fun speakCurrentSegment() {
        val tts = textToSpeech ?: run {
            resetTtsPlayback()
            return
        }
        val segment = speechSegments.getOrNull(currentSegmentIndex) ?: run {
            resetTtsPlayback()
            return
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
        if (segment.pauseAfterMs > 0L) {
            tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, params, "${baseId}_speech")
            tts.playSilentUtterance(segment.pauseAfterMs, TextToSpeech.QUEUE_ADD, "${baseId}_done")
        } else {
            tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, params, "${baseId}_done")
        }
    }

    private fun resetTtsPlayback() {
        speechSegments = emptyList()
        currentSegmentIndex = 0
        activeMessageId = null
        activeSessionId = ""
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.IDLE,
            speakingMessageId = null
        )
    }

    fun release() {
        runOnMain {
            sessionCancelledByUser = true
            destroyRecognizerInternal(keepFinalTranscript = false)
            stopSpeaking()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
    }
}
