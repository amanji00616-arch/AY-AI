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
    val speechRate: Float = 1.0f
)

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String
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

    // Chunked queue enables real Pause / Resume playback in Android TextToSpeech
    private var ttsChunks: List<String> = emptyList()
    private var currentChunkIndex: Int = 0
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
                    .sortedWith(compareBy({ it.locale.language != "hi" }, { it.locale.displayName }, { it.name }))
                    .take(24)
                    .map { voice ->
                        VoiceOption(
                            name = voice.name,
                            displayLabel = "${voice.locale.displayLanguage} (${voice.locale.country.ifBlank { "Global" }}) • ${voice.name.takeLast(14)}",
                            localeTag = voice.locale.toLanguageTag()
                        )
                    }
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
                        if (_state.value.ttsStatus != SpeechPlaybackStatus.PLAYING) return
                        currentChunkIndex++
                        if (currentChunkIndex < ttsChunks.size) {
                            speakCurrentChunk()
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
                _state.value = _state.value.copy(ttsReady = true, availableVoices = voices)
            } else {
                _state.value = _state.value.copy(ttsReady = false)
            }
        }
    }

    fun applyTtsSettings(rate: Float, voiceName: String) {
        val safeRate = rate.coerceIn(0.6f, 1.8f)
        textToSpeech?.setSpeechRate(safeRate)
        if (voiceName.isNotBlank()) {
            val match: Voice? = textToSpeech?.voices?.firstOrNull { it.name == voiceName }
            if (match != null) {
                textToSpeech?.voice = match
            }
        }
        _state.value = _state.value.copy(speechRate = safeRate, selectedVoiceName = voiceName)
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

    fun speakMessage(messageId: Long, rawText: String, preferredLangTag: String) {
        val tts = textToSpeech
        if (tts == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(sttError = "Text-to-speech engine is not ready on this device.")
            return
        }
        val cleanText = stripMarkdownForSpeech(rawText)
        if (cleanText.isBlank()) return

        stopSpeaking()
        if (_state.value.selectedVoiceName.isBlank()) {
            val locale = Locale.forLanguageTag(preferredLangTag)
            tts.language = locale
        } else {
            val voice = tts.voices?.firstOrNull { it.name == _state.value.selectedVoiceName }
            if (voice != null) tts.voice = voice
        }
        tts.setSpeechRate(_state.value.speechRate)

        ttsChunks = splitIntoSpeechChunks(cleanText)
        currentChunkIndex = 0
        activeMessageId = messageId
        activeSessionId = UUID.randomUUID().toString()
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.PLAYING,
            speakingMessageId = messageId
        )
        speakCurrentChunk()
    }

    fun pauseSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PLAYING) {
            textToSpeech?.stop()
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PAUSED)
        }
    }

    fun resumeSpeaking() {
        if (_state.value.ttsStatus == SpeechPlaybackStatus.PAUSED && currentChunkIndex < ttsChunks.size) {
            _state.value = _state.value.copy(ttsStatus = SpeechPlaybackStatus.PLAYING)
            speakCurrentChunk()
        }
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
        resetTtsPlayback()
    }

    private fun speakCurrentChunk() {
        val chunk = ttsChunks.getOrNull(currentChunkIndex) ?: run {
            resetTtsPlayback()
            return
        }
        textToSpeech?.speak(
            chunk,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "${activeSessionId}_$currentChunkIndex"
        )
    }

    private fun resetTtsPlayback() {
        ttsChunks = emptyList()
        currentChunkIndex = 0
        activeMessageId = null
        activeSessionId = ""
        _state.value = _state.value.copy(
            ttsStatus = SpeechPlaybackStatus.IDLE,
            speakingMessageId = null
        )
    }

    private fun stripMarkdownForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " Code block omitted. ")
            .replace(Regex("[*_#`~>]"), "")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitIntoSpeechChunks(text: String): List<String> {
        val sentences = text.split(Regex("(?<=[.!?।\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (sentences.isEmpty()) return listOf(text.take(350))
        val grouped = mutableListOf<String>()
        val buf = StringBuilder()
        for (s in sentences) {
            if (buf.length + s.length > 260 && buf.isNotEmpty()) {
                grouped.add(buf.toString().trim())
                buf.clear()
            }
            buf.append(s).append(" ")
        }
        if (buf.isNotBlank()) grouped.add(buf.toString().trim())
        return grouped
    }

    fun release() {
        stopListening()
        stopSpeaking()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
