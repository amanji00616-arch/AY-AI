package com.example.data.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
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
    val detectedGender: String // "female", "male", "unknown"
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val sttError: String? = null,
    val sttAvailable: Boolean = true,
    val ttsReady: Boolean = false,
    val ttsStatus: SpeechPlaybackStatus = SpeechPlaybackStatus.IDLE,
    val speakingMessageId: Long? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val selectedVoiceName: String = "",
    val preferredGender: VoiceGender = VoiceGender.FEMALE,
    val activeHindiVoiceSummary: String = "Inspecting device voices…",
    val activeEnglishVoiceSummary: String = "Inspecting device voices…",
    val voiceFallbackNotice: String = "",
    val speechRate: Float = 1.0f,
    val ttsEngineName: String = ""
)

class VoiceManager(context: Context) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(
        VoiceUiState(sttAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var onFinalTranscript: ((String) -> Unit)? = null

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
                    .take(36)
                    .map { voice ->
                        val gender = guessVoiceGender(voice)
                        val gLabel = when (gender) {
                            "female" -> "Female"
                            "male" -> "Male"
                            else -> "Voice"
                        }
                        val netTag = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
                        VoiceOption(
                            name = voice.name,
                            displayLabel = "${voice.locale.displayLanguage} (${voice.locale.country.ifBlank { "Global" }}) • $gLabel • $netTag",
                            localeTag = voice.locale.toLanguageTag(),
                            detectedGender = gender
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
                    availableVoices = options,
                    ttsEngineName = engineLabel
                )
                refreshResolvedVoices()
            } else {
                _state.value = _state.value.copy(
                    ttsReady = false,
                    activeHindiVoiceSummary = "TTS engine unavailable on this device",
                    activeEnglishVoiceSummary = "TTS engine unavailable on this device",
                    voiceFallbackNotice = "Install or enable a Text-to-Speech engine in Android Settings."
                )
            }
        }
    }

    fun applyTtsSettings(
        rate: Float,
        voiceName: String,
        preferredGender: VoiceGender = _state.value.preferredGender
    ) {
        val safeRate = rate.coerceIn(0.6f, 1.8f)
        textToSpeech?.setSpeechRate(safeRate)
        _state.value = _state.value.copy(
            speechRate = safeRate,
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
            fallbackNotes.add("No Hindi (hi-IN) voice pack installed — install Hindi voice in Device Voice Settings for crisp Hindi/Hinglish.")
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
            voiceFallbackNotice = fallbackNotes.joinToString(" ")
        )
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
                .thenBy { it.isNetworkConnectionRequired } // Prefer offline-capable reliable local voices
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
            else -> "Standard"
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

    fun startListening(languageTag: String, onResult: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                sttAvailable = false,
                sttError = "Speech recognition service is unavailable on this device."
            )
            return
        }
        stopSpeaking()
        stopListening()

        onFinalTranscript = onResult
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, sttError = null, partialTranscript = "")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network unavailable for speech recognition."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try speaking again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech engine is busy. Please retry."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input heard."
                    else -> "Voice input failed ($error)."
                }
                _state.value = _state.value.copy(isListening = false, sttError = msg, partialTranscript = "")
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val finalText = matches?.firstOrNull().orEmpty().trim()
                _state.value = _state.value.copy(isListening = false, partialTranscript = "", sttError = null)
                if (finalText.isNotEmpty()) {
                    onFinalTranscript?.invoke(finalText)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                _state.value = _state.value.copy(partialTranscript = partial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer.startListening(intent)
            _state.value = _state.value.copy(isListening = true, sttError = null, partialTranscript = "")
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isListening = false,
                sttError = e.localizedMessage ?: "Unable to start microphone."
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _state.value = _state.value.copy(isListening = false)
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

        // Apply best language-matched voice (Female default, Male optional) before speaking segment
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

        val baseId = "${activeSessionId}_$currentSegmentIndex"
        if (segment.pauseAfterMs > 0L) {
            tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, null, "${baseId}_speech")
            tts.playSilentUtterance(segment.pauseAfterMs, TextToSpeech.QUEUE_ADD, "${baseId}_done")
        } else {
            tts.speak(segment.text, TextToSpeech.QUEUE_FLUSH, null, "${baseId}_done")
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
        stopListening()
        stopSpeaking()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
