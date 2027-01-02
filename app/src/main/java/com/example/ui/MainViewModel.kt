package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.core.AppAccentColor
import com.example.core.AppFontScale
import com.example.core.AppPrefs
import com.example.core.AppThemeMode
import com.example.core.AppUiLanguage
import com.example.core.AssistantLanguage
import com.example.core.AssistantMode
import com.example.core.AssistantTone
import com.example.core.ChatBubbleStyle
import com.example.core.ConnectionStatus
import com.example.core.NetworkMonitor
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.WebSearchProvider
import com.example.data.ai.AiStreamEvent
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.ImageStudioErrorType
import com.example.data.ai.ImageStudioException
import com.example.data.ai.classifyImageError
import com.example.data.files.FileAttachmentHelper
import com.example.data.files.PreparedAttachment
import com.example.data.local.ApiProviderEntity
import com.example.data.local.AyDatabase
import com.example.data.local.ConversationEntity
import com.example.data.local.GeneratedImageEntity
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.NoteEntity
import com.example.data.local.ProviderType
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.WebSource
import com.example.data.repository.AyRepository
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceManager
import com.example.data.voice.VoiceSlot
import com.example.data.voice.VoiceUiState
import com.example.ui.components.OrbState
import com.example.ui.components.resolveOrbState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LiveVoicePhase(val label: String) {
    READY_NEXT("Ready for next message"),
    LISTENING("Listening"),
    PROCESSING("Processing"),
    AI_SPEAKING("AI Speaking"),
    ERROR("Connection error"),
    OFFLINE("Offline")
}

enum class AppDestination(val title: String) {
    HOME("Home"),
    CHAT("Chat"),
    VOICE_ORB("Live Voice"),
    HISTORY("History"),
    SMART_HUB("Study Hub"),
    LIFE_MANAGER("Tasks & Notes"),
    TOOLS_CENTER("Smart Tools"),
    IMAGE_STUDIO("Image Studio"),
    MEMORY("Memory Vault"),
    API_PROVIDERS("API Management"),
    PRIVACY_CENTER("Privacy Center"),
    SETTINGS("Settings & Privacy"),
    ABOUT("Profile, Help & About"),
    PLANS("Free & Roadmap")
}

sealed interface ImageStudioUiState {
    data object Idle : ImageStudioUiState
    data object Loading : ImageStudioUiState
    data class Success(val image: GeneratedImageEntity) : ImageStudioUiState
    data class Error(
        val errorType: ImageStudioErrorType = ImageStudioErrorType.GENERATION_FAILED,
        val message: String,
        val isEdit: Boolean = false,
        val isZeroQuota: Boolean = false,
        val isRetryable: Boolean = !isZeroQuota &&
            errorType != ImageStudioErrorType.INVALID_API_KEY &&
            errorType != ImageStudioErrorType.UNSUPPORTED_MODEL &&
            errorType != ImageStudioErrorType.CAMERA_PERMISSION_DENIED
    ) : ImageStudioUiState
}

data class SettingsSnapshot(
    val uiLanguage: AppUiLanguage = AppUiLanguage.ENGLISH,
    val themeMode: AppThemeMode = AppThemeMode.GALAXY_FUSION,
    val accentColor: AppAccentColor = AppAccentColor.ELECTRIC_BLUE,
    val fontScale: AppFontScale = AppFontScale.NORMAL,
    val chatBubbleStyle: ChatBubbleStyle = ChatBubbleStyle.GLASS,
    val userDisplayName: String = "",
    val onboardingCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val lowDataMode: Boolean = false,
    val dashboardShowBrief: Boolean = true,
    val dashboardShowTasks: Boolean = true,
    val dashboardShowNotes: Boolean = true,
    val dashboardShowRecent: Boolean = true,
    val dashboardQuickActionIds: String = AppPrefs.DEFAULT_QUICK_ACTIONS,
    val language: AssistantLanguage = AssistantLanguage.AUTO,
    val tone: AssistantTone = AssistantTone.BALANCED,
    val personalityStyle: PersonalityStyle = PersonalityStyle.FRIENDLY_WITTY,
    val responseLength: ResponseLength = ResponseLength.BALANCED,
    val activeMode: AssistantMode = AssistantMode.GENERAL,
    val funnyModeEnabled: Boolean = true,
    val emojiModeEnabled: Boolean = true,
    val memoryEnabled: Boolean = true,
    val webSearchEnabled: Boolean = false,
    val webSearchProvider: WebSearchProvider = WebSearchProvider.NONE,
    val webSearchHasKey: Boolean = false,
    val webSearchCx: String = "",
    val webSearchReady: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsVolume: Float = 1.0f,
    val ttsVoiceName: String = "",
    val voiceEnabled: Boolean = true,
    val autoSpeakEnabled: Boolean = false,
    val continuousLiveVoiceEnabled: Boolean = true,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val voiceSlotMappings: Map<String, String> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    companion object {
        private const val TAG = "MainViewModel"
        private const val KEY_DEST = "nav_destination"
        private const val KEY_SPLASH_SHOWN = "splash_shown"
        private const val KEY_IMG_TAB = "img_studio_tab"
        private const val KEY_IMG_PROMPT = "img_studio_prompt"
        private const val KEY_PENDING_CAM_PATH = "img_pending_cam_path"
        private const val KEY_PENDING_CAM_ACTIVE = "img_pending_cam_active"
        private const val KEY_CAPTURED_PREVIEW_PATH = "img_captured_preview_path"
        private const val KEY_EDIT_SOURCE_PATH = "img_edit_source_path"
        private const val KEY_EDIT_SOURCE_LABEL = "img_edit_source_label"
    }

    private val prefs = AppPrefs(application)
    private val dao = AyDatabase.getInstance(application).ayDao()
    private val repository = AyRepository(application, dao, prefs)
    val voiceManager = VoiceManager(application)
    private val networkMonitor = NetworkMonitor(application)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val restoredPreviewPath: String =
        (savedStateHandle.get<String>(KEY_CAPTURED_PREVIEW_PATH).orEmpty())
            .ifBlank { prefs.capturedPreviewPath }
    private val restoredPendingCamPath: String =
        (savedStateHandle.get<String>(KEY_PENDING_CAM_PATH).orEmpty())
            .ifBlank { prefs.pendingCameraPath }
    private val restoredPendingCamActive: Boolean =
        savedStateHandle.get<Boolean>(KEY_PENDING_CAM_ACTIVE) == true || prefs.pendingCameraActive
    private val hasRecoverableCameraSession: Boolean =
        restoredPendingCamActive || FileAttachmentHelper.isValidNonEmptyImageFile(restoredPreviewPath)

    private val _showSplash = MutableStateFlow(
        !(savedStateHandle.get<Boolean>(KEY_SPLASH_SHOWN) == true || hasRecoverableCameraSession)
    )
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _destination = MutableStateFlow(
        when {
            hasRecoverableCameraSession -> AppDestination.IMAGE_STUDIO
            else -> savedStateHandle.get<String>(KEY_DEST)
                ?.let { name -> AppDestination.entries.firstOrNull { it.name == name } }
                ?: AppDestination.HOME
        }
    )
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _toolsInitialTab = MutableStateFlow(0)
    val toolsInitialTab: StateFlow<Int> = _toolsInitialTab.asStateFlow()

    private val _lastRequestHadApiError = MutableStateFlow(false)

    // Dedicated continuous Live Voice conversation state
    private val _liveVoiceActive = MutableStateFlow(false)
    val liveVoiceActive: StateFlow<Boolean> = _liveVoiceActive.asStateFlow()

    private val _liveVoiceSpeakerOn = MutableStateFlow(true)
    val liveVoiceSpeakerOn: StateFlow<Boolean> = _liveVoiceSpeakerOn.asStateFlow()

    private val _liveVoiceNotice = MutableStateFlow("")
    val liveVoiceNotice: StateFlow<String> = _liveVoiceNotice.asStateFlow()

    private val _liveVoicePausedByUser = MutableStateFlow(false)
    private var relistenJob: Job? = null
    private var consecutiveSilentTimeouts: Int = 0
    private var lastTurnWasLiveVoice: Boolean = false
    private var lastSpokenLiveVoiceMsgId: Long? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PreparedAttachment?>(null)
    val pendingAttachment: StateFlow<PreparedAttachment?> = _pendingAttachment.asStateFlow()

    private val _isLoadingAttachment = MutableStateFlow(false)
    val isLoadingAttachment: StateFlow<Boolean> = _isLoadingAttachment.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isSearchingWeb = MutableStateFlow(false)
    val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _streamingModelName = MutableStateFlow("")
    val streamingModelName: StateFlow<String> = _streamingModelName.asStateFlow()

    private val _activeWebSources = MutableStateFlow<List<WebSource>>(emptyList())
    val activeWebSources: StateFlow<List<WebSource>> = _activeWebSources.asStateFlow()

    private val _settings = MutableStateFlow(readSettingsSnapshot())
    val settings: StateFlow<SettingsSnapshot> = _settings.asStateFlow()

    private val _testingProviderId = MutableStateFlow<Long?>(null)
    val testingProviderId: StateFlow<Long?> = _testingProviderId.asStateFlow()

    private val _imageStudioState = MutableStateFlow<ImageStudioUiState>(ImageStudioUiState.Idle)
    val imageStudioState: StateFlow<ImageStudioUiState> = _imageStudioState.asStateFlow()

    private val _imageStudioTab = MutableStateFlow(
        when {
            hasRecoverableCameraSession -> 1
            else -> (savedStateHandle.get<Int>(KEY_IMG_TAB) ?: prefs.imageStudioTab).coerceIn(0, 1)
        }
    )
    val imageStudioTab: StateFlow<Int> = _imageStudioTab.asStateFlow()

    private val _imageStudioPrompt = MutableStateFlow(
        (savedStateHandle.get<String>(KEY_IMG_PROMPT).orEmpty()).ifBlank { prefs.imageStudioPrompt }
    )
    val imageStudioPrompt: StateFlow<String> = _imageStudioPrompt.asStateFlow()

    private val _imageEditBitmap = MutableStateFlow<Bitmap?>(null)
    val imageEditBitmap: StateFlow<Bitmap?> = _imageEditBitmap.asStateFlow()

    private val _imageEditLabel = MutableStateFlow(
        (savedStateHandle.get<String>(KEY_EDIT_SOURCE_LABEL).orEmpty()).ifBlank { prefs.imageEditSourceLabel }
    )
    val imageEditLabel: StateFlow<String> = _imageEditLabel.asStateFlow()

    private val _capturedPreviewPath = MutableStateFlow(restoredPreviewPath.ifBlank { null })
    val capturedPreviewPath: StateFlow<String?> = _capturedPreviewPath.asStateFlow()

    private val _capturedPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedPreviewBitmap: StateFlow<Bitmap?> = _capturedPreviewBitmap.asStateFlow()

    private val _isDecodingCameraPhoto = MutableStateFlow(false)
    val isDecodingCameraPhoto: StateFlow<Boolean> = _isDecodingCameraPhoto.asStateFlow()

    private val _isCameraLaunchInFlight = MutableStateFlow(false)
    val isCameraLaunchInFlight: StateFlow<Boolean> = _isCameraLaunchInFlight.asStateFlow()

    private var lastImagePrompt: String = ""
    private var lastImageWasEdit: Boolean = false

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val voiceState: StateFlow<VoiceUiState> = voiceManager.state

    val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { q -> repository.observeConversations(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedConversations: StateFlow<List<ConversationEntity>> = repository.observeArchivedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providers: StateFlow<List<ApiProviderEntity>> = repository.observeProviders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val generatedImages: StateFlow<List<GeneratedImageEntity>> = repository.observeGeneratedImages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studySessions: StateFlow<List<StudySessionEntity>> = repository.observeStudySessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectionStatus: StateFlow<ConnectionStatus> = combine(
        isOnline,
        _isGenerating,
        _lastRequestHadApiError
    ) { online, generating, hadError ->
        when {
            !online -> ConnectionStatus.OFFLINE
            generating -> ConnectionStatus.CONNECTING
            hadError -> ConnectionStatus.API_ERROR
            else -> ConnectionStatus.ONLINE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConnectionStatus.ONLINE)

    val orbState: StateFlow<OrbState> = combine(
        combine(isOnline, voiceState, _isGenerating) { online, voice, generating ->
            Triple(online, voice, generating)
        },
        combine(_isSearchingWeb, connectionStatus, activeMessages) { searching, status, msgs ->
            Triple(searching, status, msgs.lastOrNull { it.role == MessageRole.ASSISTANT.raw }?.isError == true)
        }
    ) { (online, voice, generating), (searching, status, lastIsError) ->
        resolveOrbState(
            isOnline = online,
            voiceState = voice,
            isGenerating = generating,
            isSearchingWeb = searching,
            connectionStatus = status,
            lastAssistantIsError = lastIsError
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OrbState.IDLE)

    val liveVoicePhase: StateFlow<LiveVoicePhase> = combine(
        isOnline,
        voiceState,
        _isGenerating,
        _isSearchingWeb,
        _lastRequestHadApiError
    ) { online, voice, generating, searching, hadApiError ->
        when {
            !online -> LiveVoicePhase.OFFLINE
            voice.isListening -> LiveVoicePhase.LISTENING
            voice.isFinalizingSpeech || generating || searching -> LiveVoicePhase.PROCESSING
            voice.ttsStatus == com.example.data.voice.SpeechPlaybackStatus.PLAYING -> LiveVoicePhase.AI_SPEAKING
            !voice.sttError.isNullOrBlank() || hadApiError -> LiveVoicePhase.ERROR
            else -> LiveVoicePhase.READY_NEXT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiveVoicePhase.READY_NEXT)

    private val _savedFiles = MutableStateFlow<List<FileAttachmentHelper.SavedLocalFile>>(emptyList())
    val savedFiles: StateFlow<List<FileAttachmentHelper.SavedLocalFile>> = _savedFiles.asStateFlow()

    private var generationJob: Job? = null

    init {
        voiceManager.setOnPlaybackFinishedListener { messageId, completedNaturally ->
            handleTtsPlaybackFinished(messageId, completedNaturally)
        }
        viewModelScope.launch {
            repository.ensureDefaultProviderSeeded()
            voiceManager.applyTtsSettings(
                rate = prefs.ttsSpeechRate,
                voiceName = prefs.ttsVoiceName,
                preferredGender = VoiceGender.fromId(prefs.voiceGenderId),
                pitch = prefs.ttsPitch,
                volume = prefs.ttsVolume,
                slotMappings = prefs.getAllVoiceSlotMappings()
            )
            refreshSavedFiles()
            recoverImageStudioMediaAsync()
        }
    }

    fun suppressSplashOnRestore() {
        _showSplash.value = false
        savedStateHandle[KEY_SPLASH_SHOWN] = true
    }

    fun dismissSplash() {
        _showSplash.value = false
        savedStateHandle[KEY_SPLASH_SHOWN] = true
    }

    fun navigateTo(dest: AppDestination) {
        if (_destination.value == AppDestination.VOICE_ORB && dest != AppDestination.VOICE_ORB) {
            exitLiveVoiceMode()
        }
        _destination.value = dest
        savedStateHandle[KEY_DEST] = dest.name
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun startNewChat() {
        stopGeneration()
        voiceManager.stopSpeaking()
        _activeConversationId.value = null
        _composerText.value = ""
        _pendingAttachment.value = null
        _destination.value = AppDestination.CHAT
    }

    fun sendHomePrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        stopGeneration()
        voiceManager.stopSpeaking()
        _activeConversationId.value = null
        _composerText.value = ""
        _pendingAttachment.value = null
        _destination.value = AppDestination.CHAT
        sendPrompt(clean)
    }

    fun openConversation(id: Long) {
        stopGeneration()
        voiceManager.stopSpeaking()
        _activeConversationId.value = id
        _destination.value = AppDestination.CHAT
    }

    fun renameConversation(id: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameConversation(id, newTitle)
            emitToast("Conversation renamed")
        }
    }

    fun openToolsCenter(tab: Int = 0) {
        _toolsInitialTab.value = tab.coerceIn(0, 3)
        _destination.value = AppDestination.TOOLS_CENTER
    }

    fun togglePinConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.togglePinConversation(conversation)
        }
    }

    fun toggleArchiveConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.toggleArchiveConversation(conversation)
            emitToast(if (conversation.isArchived) "Conversation unarchived" else "Conversation archived")
        }
    }

    fun exportConversation(conversationId: Long, context: Context) {
        viewModelScope.launch {
            val exported = repository.exportConversationAsText(conversationId)
            if (exported.isBlank()) {
                emitToast("No messages to export yet.")
                return@launch
            }
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "AY AI Assistant Chat Export")
                    putExtra(Intent.EXTRA_TEXT, exported)
                }
                val chooser = Intent.createChooser(shareIntent, "Export conversation")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (_: Exception) {
                emitToast("Unable to open share sheet.")
            }
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            if (_activeConversationId.value == id) {
                stopGeneration()
                _activeConversationId.value = null
            }
            repository.deleteConversation(id)
            emitToast("Conversation deleted")
        }
    }

    fun clearActiveConversation() {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            stopGeneration()
            voiceManager.stopSpeaking()
            repository.clearConversationMessages(convId)
            emitToast("Conversation cleared")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            stopGeneration()
            voiceManager.stopSpeaking()
            repository.clearAllConversations()
            _activeConversationId.value = null
            emitToast("Chat history cleared")
        }
    }

    // Attachments
    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            _isLoadingAttachment.value = true
            FileAttachmentHelper.loadImageFromUri(getApplication(), uri)
                .onSuccess {
                    _pendingAttachment.value = it
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Failed to load image.")
                }
            _isLoadingAttachment.value = false
        }
    }

    fun attachDocument(uri: Uri) {
        viewModelScope.launch {
            _isLoadingAttachment.value = true
            FileAttachmentHelper.loadDocumentFromUri(getApplication(), uri)
                .onSuccess {
                    _pendingAttachment.value = it
                    emitToast("Attached ${it.name}")
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Cannot process selected file.")
                }
            _isLoadingAttachment.value = false
        }
    }

    fun clearPendingAttachment() {
        _pendingAttachment.value = null
    }

    // Send & Stream AI
    fun sendPrompt(overridePrompt: String? = null, fromLiveVoice: Boolean = false) {
        val rawPrompt = (overridePrompt ?: _composerText.value).trim()
        val attachment = if (overridePrompt == null) _pendingAttachment.value else null
        if (rawPrompt.isBlank() && attachment == null) return
        if (_isGenerating.value) return

        val effectivePrompt = rawPrompt.ifBlank {
            when {
                attachment?.payload?.isImage == true -> "Describe and analyze this image in detail."
                attachment?.payload?.isPdf == true -> "Summarize this PDF document and highlight key points."
                else -> "Explain and analyze the attached file."
            }
        }

        if (overridePrompt == null) {
            _composerText.value = ""
            _pendingAttachment.value = null
        }

        generationJob = viewModelScope.launch {
            val convId = _activeConversationId.value ?: run {
                val title = buildConversationTitle(effectivePrompt, attachment?.name)
                val newId = repository.createConversation(title)
                _activeConversationId.value = newId
                newId
            }

            val historyBeforeSend = repository.getMessagesList(convId)

            val userMsgId = repository.insertMessage(
                MessageEntity(
                    conversationId = convId,
                    role = MessageRole.USER.raw,
                    text = effectivePrompt,
                    attachmentType = attachment?.type?.raw ?: "none",
                    attachmentName = attachment?.name.orEmpty(),
                    attachmentLocalPath = attachment?.localPath.orEmpty(),
                    attachmentMime = attachment?.mimeType.orEmpty()
                )
            )

            runAssistantGeneration(
                convId = convId,
                history = historyBeforeSend,
                userPrompt = effectivePrompt,
                attachment = attachment,
                retryUserMsgId = userMsgId,
                fromLiveVoice = fromLiveVoice
            )
        }
    }

    fun regenerateLastResponse() {
        if (_isGenerating.value) return
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            val all = repository.getMessagesList(convId)
            if (all.isEmpty()) return@launch
            val lastUserIdx = all.indexOfLast { it.role == MessageRole.USER.raw }
            if (lastUserIdx == -1) return@launch
            val lastUserMsg = all[lastUserIdx]
            // Remove trailing assistant response(s) after last user prompt
            all.drop(lastUserIdx + 1).forEach { repository.deleteMessageById(it.id) }
            val historyBefore = all.take(lastUserIdx)

            generationJob = launch {
                runAssistantGeneration(
                    convId = convId,
                    history = historyBefore,
                    userPrompt = lastUserMsg.text,
                    attachment = null,
                    retryUserMsgId = lastUserMsg.id
                )
            }
        }
    }

    fun continueLastResponse() {
        if (_isGenerating.value) return
        sendPrompt("Please continue from where you left off without repeating previous points.")
    }

    fun stopGeneration() {
        val wasGenerating = _isGenerating.value
        val partial = _streamingText.value
        val convId = _activeConversationId.value
        val usedModel = _streamingModelName.value
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
        _isSearchingWeb.value = false
        if (wasGenerating && partial.isNotBlank() && convId != null) {
            val sourcesJson = WebSource.listToJson(_activeWebSources.value)
            val usedSearch = _activeWebSources.value.isNotEmpty()
            viewModelScope.launch {
                repository.insertMessage(
                    MessageEntity(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.raw,
                        text = "$partial\n\n*(Stopped)*",
                        modelUsed = usedModel,
                        webSourcesJson = sourcesJson,
                        usedWebSearch = usedSearch
                    )
                )
            }
        }
        _streamingText.value = ""
        _streamingModelName.value = ""
        _activeWebSources.value = emptyList()
    }

    private suspend fun runAssistantGeneration(
        convId: Long,
        history: List<MessageEntity>,
        userPrompt: String,
        attachment: PreparedAttachment?,
        @Suppress("UNUSED_PARAMETER") retryUserMsgId: Long,
        fromLiveVoice: Boolean = false
    ) {
        lastTurnWasLiveVoice = fromLiveVoice
        _isGenerating.value = true
        _lastRequestHadApiError.value = false
        _streamingText.value = ""
        _streamingModelName.value = ""
        _activeWebSources.value = emptyList()

        var webSources: List<WebSource> = emptyList()
        var webContextBlock = ""

        try {
            val onlineNow = networkMonitor.checkCurrentlyOnline()
            val directIdentity = if (attachment == null) {
                com.example.core.AyIdentityHelper.matchDirectIdentityReply(userPrompt, prefs.language)
            } else null

            if (!onlineNow && directIdentity == null) {
                repository.insertMessage(
                    MessageEntity(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.raw,
                        text = "You're currently **Offline** 📡. Cloud AI models need an internet connection—I won't generate fake answers. You can still browse saved chats, manage **Tasks & Reminders**, write **Notes**, use the **Calculator**, view **Saved Files**, or play local device speech in **Life Manager & Offline**!",
                        isError = true
                    )
                )
                return
            }

            val provider = repository.getActiveProvider()
            _streamingModelName.value = provider.modelId

            if (onlineNow && prefs.webSearchEnabled && !prefs.lowDataMode) {
                if (!prefs.isWebSearchReady()) {
                    emitToast("Web search is ON but no search API key is set. Answering with general knowledge.")
                } else {
                    _isSearchingWeb.value = true
                    webSources = try {
                        repository.performWebSearch(userPrompt)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Web search failed; continuing with general AI knowledge", e)
                        emitToast("Web search unavailable: ${e.message}")
                        emptyList()
                    } finally {
                        _isSearchingWeb.value = false
                    }
                    _activeWebSources.value = webSources
                    webContextBlock = repository.buildWebContextBlock(webSources)
                }
            }

            var finalText = ""
            var finalModel = provider.modelId

            repository.streamAssistantReply(
                provider = provider,
                history = history,
                userPrompt = userPrompt,
                attachment = attachment?.payload,
                webContextBlock = webContextBlock,
                conversationId = convId,
                mode = prefs.activeMode
            ).collect { event ->
                when (event) {
                    is AiStreamEvent.Delta -> {
                        _streamingText.value = event.accumulatedText
                        _streamingModelName.value = event.modelUsed
                        finalText = event.accumulatedText
                        finalModel = event.modelUsed
                    }
                    is AiStreamEvent.Completed -> {
                        finalText = event.fullText
                        finalModel = event.modelUsed
                    }
                }
            }

            if (finalText.isNotBlank()) {
                val savedMsgId = repository.insertMessage(
                    MessageEntity(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.raw,
                        text = finalText,
                        modelUsed = finalModel,
                        webSourcesJson = WebSource.listToJson(webSources),
                        usedWebSearch = webSources.isNotEmpty()
                    )
                )
                if (finalModel == "Error") {
                    _lastRequestHadApiError.value = true
                    if (fromLiveVoice) {
                        _liveVoiceNotice.value = "Connection error — tap Retry to continue."
                    }
                } else {
                    val shouldSpeakInLiveVoice = fromLiveVoice &&
                        _liveVoiceActive.value &&
                        _liveVoiceSpeakerOn.value &&
                        prefs.voiceEnabled
                    val shouldAutoSpeakChat = prefs.voiceEnabled && prefs.autoSpeakEnabled
                    var startedTts = false
                    if (shouldSpeakInLiveVoice || shouldAutoSpeakChat) {
                        if (fromLiveVoice) {
                            lastSpokenLiveVoiceMsgId = savedMsgId
                        }
                        startedTts = voiceManager.speakMessage(
                            messageId = savedMsgId,
                            rawText = finalText,
                            preferredLangTag = prefs.language.speechTag,
                            responseLanguage = prefs.language
                        )
                    }
                    // If in continuous Live Voice and speaker is muted or TTS unavailable,
                    // briefly pause so the user can read the reply, then listen again automatically.
                    if (fromLiveVoice && !startedTts && _liveVoiceActive.value &&
                        prefs.continuousLiveVoiceEnabled && !_liveVoicePausedByUser.value
                    ) {
                        _liveVoiceNotice.value = "Ready for next message"
                        scheduleAutoRelisten(delayMs = 1400L)
                    }
                }
            } else {
                _lastRequestHadApiError.value = true
                repository.insertMessage(
                    MessageEntity(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT.raw,
                        text = "The model returned an empty response. Please try again.",
                        modelUsed = finalModel,
                        isError = true
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out", e)
            _lastRequestHadApiError.value = true
            repository.insertMessage(
                MessageEntity(
                    conversationId = convId,
                    role = MessageRole.ASSISTANT.raw,
                    text = "Request timed out. Please check your internet connection or try a faster model in API Management.",
                    isError = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            _lastRequestHadApiError.value = true
            repository.insertMessage(
                MessageEntity(
                    conversationId = convId,
                    role = MessageRole.ASSISTANT.raw,
                    text = e.localizedMessage ?: "An error occurred while contacting the AI provider.",
                    isError = true
                )
            )
        } finally {
            _isGenerating.value = false
            _isSearchingWeb.value = false
            _streamingText.value = ""
            _streamingModelName.value = ""
            _activeWebSources.value = emptyList()
        }
    }

    // Voice Controls
    fun enterLiveVoiceMode() {
        _liveVoiceActive.value = true
        _liveVoicePausedByUser.value = false
        _liveVoiceNotice.value = ""
        consecutiveSilentTimeouts = 0
        voiceManager.clearSttError()
    }

    fun exitLiveVoiceMode() {
        _liveVoiceActive.value = false
        _liveVoicePausedByUser.value = true
        _liveVoiceNotice.value = ""
        lastSpokenLiveVoiceMsgId = null
        consecutiveSilentTimeouts = 0
        cancelScheduledRelisten()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
    }

    fun pauseLiveVoiceOnBackground() {
        cancelScheduledRelisten()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        if (_liveVoiceActive.value) {
            _liveVoicePausedByUser.value = true
            _liveVoiceNotice.value = "Paused while app is in background. Tap Mic to resume."
        }
    }

    fun startVoiceInput() {
        cancelScheduledRelisten()
        val lang = prefs.language
        voiceManager.startListening(
            languageTag = lang.speechTag,
            enableAutoDetect = lang == AssistantLanguage.AUTO
        ) { transcript ->
            val current = _composerText.value
            _composerText.value = if (current.isBlank()) transcript else "$current $transcript"
        }
    }

    fun stopVoiceInput() {
        cancelScheduledRelisten()
        voiceManager.stopListening()
    }

    fun finishVoiceListening() {
        voiceManager.finishListening()
    }

    fun clearVoiceError() {
        _lastRequestHadApiError.value = false
        _liveVoiceNotice.value = ""
        voiceManager.clearSttError()
    }

    /**
     * Starts or interrupts into a genuine real-time voice turn. If the AI is currently speaking
     * or thinking, this performs a clean barge-in interruption and waits briefly for audio
     * hardware release before reopening the microphone.
     */
    fun startVoiceInputAndSend(startDelayMs: Long = 0L): Boolean {
        cancelScheduledRelisten()
        _liveVoiceActive.value = true
        _liveVoicePausedByUser.value = false
        _liveVoiceNotice.value = ""
        _lastRequestHadApiError.value = false
        voiceManager.clearSttError()

        val wasSpeaking = voiceManager.state.value.ttsStatus != com.example.data.voice.SpeechPlaybackStatus.IDLE
        if (wasSpeaking) {
            lastSpokenLiveVoiceMsgId = null
            voiceManager.stopSpeaking()
        }
        if (_isGenerating.value) {
            stopGeneration()
        }

        val effectiveDelay = if (wasSpeaking && startDelayMs < 220L) 220L else startDelayMs
        val lang = prefs.language
        return voiceManager.startListening(
            languageTag = lang.speechTag,
            enableAutoDetect = lang == AssistantLanguage.AUTO,
            startDelayMs = effectiveDelay,
            onNoSpeech = { _, msg -> handleLiveVoiceNoSpeech(msg) }
        ) { transcript ->
            val clean = transcript.trim()
            if (clean.isNotBlank()) {
                consecutiveSilentTimeouts = 0
                _liveVoiceNotice.value = ""
                sendPrompt(clean, fromLiveVoice = true)
            }
        }
    }

    private fun handleLiveVoiceNoSpeech(message: String) {
        if (!_liveVoiceActive.value || _liveVoicePausedByUser.value) {
            _liveVoiceNotice.value = "Ready for next message"
            return
        }
        if (prefs.continuousLiveVoiceEnabled && consecutiveSilentTimeouts < 1 && isOnline.value) {
            consecutiveSilentTimeouts++
            _liveVoiceNotice.value = "No speech yet — listening again…"
            scheduleAutoRelisten(delayMs = 550L)
        } else {
            consecutiveSilentTimeouts = 0
            _liveVoicePausedByUser.value = true
            _liveVoiceNotice.value = message
        }
    }

    private fun handleTtsPlaybackFinished(messageId: Long?, completedNaturally: Boolean) {
        val wasLiveVoiceReply = messageId != null && messageId == lastSpokenLiveVoiceMsgId
        if (wasLiveVoiceReply) {
            lastSpokenLiveVoiceMsgId = null
        }
        if (completedNaturally &&
            wasLiveVoiceReply &&
            _liveVoiceActive.value &&
            prefs.continuousLiveVoiceEnabled &&
            !_liveVoicePausedByUser.value &&
            !_isGenerating.value &&
            isOnline.value &&
            voiceManager.state.value.sttError.isNullOrBlank()
        ) {
            _liveVoiceNotice.value = "Ready for next message…"
            // Echo-guard cooldown prevents capturing trailing speaker output as user input.
            scheduleAutoRelisten(delayMs = 450L)
        }
    }

    private fun scheduleAutoRelisten(delayMs: Long) {
        cancelScheduledRelisten()
        relistenJob = viewModelScope.launch {
            delay(delayMs)
            if (_liveVoiceActive.value &&
                !_liveVoicePausedByUser.value &&
                !_isGenerating.value &&
                !voiceManager.state.value.isListening &&
                !voiceManager.state.value.isFinalizingSpeech &&
                voiceManager.state.value.ttsStatus == com.example.data.voice.SpeechPlaybackStatus.IDLE &&
                isOnline.value &&
                _destination.value == AppDestination.VOICE_ORB
            ) {
                startVoiceInputAndSend()
            }
        }
    }

    private fun cancelScheduledRelisten() {
        relistenJob?.cancel()
        relistenJob = null
    }

    fun toggleLiveVoiceSpeaker() {
        val next = !_liveVoiceSpeakerOn.value
        _liveVoiceSpeakerOn.value = next
        if (!next) {
            lastSpokenLiveVoiceMsgId = null
            voiceManager.stopSpeaking()
        }
        emitToast(if (next) "Voice replies ON" else "Voice replies muted")
    }

    fun toggleContinuousLiveVoice(enabled: Boolean) {
        prefs.continuousLiveVoiceEnabled = enabled
        if (!enabled) {
            cancelScheduledRelisten()
        }
        refreshSettings()
    }

    fun handleExternalSpeechMatches(matches: List<String>?) {
        voiceManager.handleExternalRecognitionResult(matches) { transcript ->
            val clean = transcript.trim()
            if (clean.isNotBlank()) {
                consecutiveSilentTimeouts = 0
                sendPrompt(clean, fromLiveVoice = _liveVoiceActive.value)
            }
        }
    }

    fun stopAllVoiceAndGeneration() {
        cancelScheduledRelisten()
        _liveVoicePausedByUser.value = true
        lastSpokenLiveVoiceMsgId = null
        consecutiveSilentTimeouts = 0
        _liveVoiceNotice.value = "Paused — tap Talk to continue."
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        stopGeneration()
    }

    fun toggleSpeakLastAssistantMessage() {
        val lastMsg = activeMessages.value.lastOrNull { it.role == MessageRole.ASSISTANT.raw }
        if (lastMsg == null) {
            emitToast("No AY reply to read aloud yet.")
            return
        }
        speakMessage(lastMsg)
    }

    fun launchHubPrompt(prompt: String, mode: AssistantMode) {
        prefs.activeMode = mode
        refreshSettings()
        startNewChat()
        sendPrompt(prompt)
    }

    fun speakMessage(message: MessageEntity) {
        if (!prefs.voiceEnabled) {
            emitToast("Voice output is turned OFF in Settings.")
            return
        }
        val currentState = voiceManager.state.value
        if (currentState.speakingMessageId == message.id) {
            when (currentState.ttsStatus) {
                com.example.data.voice.SpeechPlaybackStatus.PLAYING -> voiceManager.pauseSpeaking()
                com.example.data.voice.SpeechPlaybackStatus.PAUSED -> voiceManager.resumeSpeaking()
                com.example.data.voice.SpeechPlaybackStatus.IDLE ->
                    voiceManager.speakMessage(message.id, message.text, prefs.language.speechTag, prefs.language)
            }
        } else {
            voiceManager.speakMessage(message.id, message.text, prefs.language.speechTag, prefs.language)
        }
    }

    fun testVoice() {
        if (!prefs.voiceEnabled) {
            emitToast("Turn Voice Replies ON first to preview.")
            return
        }
        val started = voiceManager.speakTestSample(prefs.language.speechTag, prefs.language)
        if (!started) {
            voiceManager.state.value.voiceError?.let { emitToast(it) }
        }
    }

    fun stopSpeaking() = voiceManager.stopSpeaking()

    fun updateTtsRate(rate: Float) {
        prefs.ttsSpeechRate = rate
        voiceManager.applyTtsSettings(
            rate = rate,
            voiceName = prefs.ttsVoiceName,
            preferredGender = VoiceGender.fromId(prefs.voiceGenderId),
            pitch = prefs.ttsPitch,
            volume = prefs.ttsVolume,
            slotMappings = prefs.getAllVoiceSlotMappings()
        )
        refreshSettings()
    }

    fun updateTtsPitch(pitch: Float) {
        prefs.ttsPitch = pitch
        voiceManager.applyTtsSettings(
            rate = prefs.ttsSpeechRate,
            voiceName = prefs.ttsVoiceName,
            preferredGender = VoiceGender.fromId(prefs.voiceGenderId),
            pitch = pitch,
            volume = prefs.ttsVolume,
            slotMappings = prefs.getAllVoiceSlotMappings()
        )
        refreshSettings()
    }

    fun updateTtsVolume(volume: Float) {
        prefs.ttsVolume = volume
        voiceManager.applyTtsSettings(
            rate = prefs.ttsSpeechRate,
            voiceName = prefs.ttsVoiceName,
            preferredGender = VoiceGender.fromId(prefs.voiceGenderId),
            pitch = prefs.ttsPitch,
            volume = volume,
            slotMappings = prefs.getAllVoiceSlotMappings()
        )
        refreshSettings()
    }

    fun refreshVoices() {
        voiceManager.refreshVoices()
        emitToast("Refreshing available device voices…")
    }

    fun updateTtsVoice(voiceName: String) {
        prefs.ttsVoiceName = voiceName
        voiceManager.applyTtsSettings(
            rate = prefs.ttsSpeechRate,
            voiceName = voiceName,
            preferredGender = VoiceGender.fromId(prefs.voiceGenderId),
            pitch = prefs.ttsPitch,
            volume = prefs.ttsVolume,
            slotMappings = prefs.getAllVoiceSlotMappings()
        )
        refreshSettings()
    }

    fun updateVoiceSlotMapping(slot: VoiceSlot, voiceName: String) {
        prefs.setVoiceForSlot(slot.key, voiceName)
        voiceManager.updateSlotMappings(prefs.getAllVoiceSlotMappings())
        refreshSettings()
    }

    fun updateVoiceGender(gender: VoiceGender) {
        prefs.voiceGenderId = gender.id
        prefs.ttsVoiceName = ""
        voiceManager.applyTtsSettings(
            rate = prefs.ttsSpeechRate,
            voiceName = "",
            preferredGender = gender,
            pitch = prefs.ttsPitch,
            volume = prefs.ttsVolume,
            slotMappings = prefs.getAllVoiceSlotMappings()
        )
        refreshSettings()
    }

    fun toggleVoiceEnabled(enabled: Boolean) {
        prefs.voiceEnabled = enabled
        if (!enabled) voiceManager.stopSpeaking()
        refreshSettings()
    }

    fun toggleAutoSpeak(enabled: Boolean) {
        prefs.autoSpeakEnabled = enabled
        refreshSettings()
    }

    // Tasks & Reminders
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            val effectiveTask = if (prefs.notificationsEnabled) task else task.copy(reminderEnabled = false)
            repository.saveTask(effectiveTask)
            val msg = when {
                effectiveTask.reminderEnabled && !effectiveTask.isCompleted -> "Task & reminder saved"
                task.reminderEnabled && !prefs.notificationsEnabled -> "Task saved (notifications are turned OFF in Settings)"
                else -> "Task saved"
            }
            emitToast(msg)
        }
    }

    fun saveTaskFromAi(title: String, description: String) {
        saveTask(
            TaskEntity(
                title = title,
                description = description.take(500),
                category = TaskCategory.PERSONAL.raw,
                priority = TaskPriority.MEDIUM.raw,
                dueAtMillis = null,
                reminderEnabled = false
            )
        )
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            emitToast("Task deleted")
        }
    }

    // Offline Notes
    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note)
            emitToast("Note saved offline")
        }
    }

    fun saveNoteFromAi(title: String, content: String) {
        saveNote(
            NoteEntity(
                title = title,
                content = content,
                category = "AI Notes",
                isPinned = false
            )
        )
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
            emitToast("Note deleted")
        }
    }

    // Study Planner
    fun saveStudySession(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.saveStudySession(session)
            emitToast("Study item saved")
        }
    }

    fun deleteStudySession(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.deleteStudySession(session)
            emitToast("Study item deleted")
        }
    }

    // Local Files
    fun refreshSavedFiles() {
        _savedFiles.value = FileAttachmentHelper.listSavedFiles(getApplication())
    }

    fun deleteSavedFile(file: FileAttachmentHelper.SavedLocalFile) {
        val ok = FileAttachmentHelper.deleteSavedFile(file.path)
        refreshSavedFiles()
        emitToast(if (ok) "File deleted" else "File not found")
    }

    fun clearLocalFileCache() {
        FileAttachmentHelper.clearLocalMediaCache(getApplication())
        refreshSavedFiles()
        emitToast("Local attachment & image cache cleared")
    }

    // Memory CRUD
    fun addMemory(content: String, category: MemoryCategory) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(content, category)
            emitToast("Memory saved locally")
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.updateMemory(memory)
            emitToast("Memory updated")
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.deleteMemory(memory)
            emitToast("Memory deleted")
        }
    }

    fun toggleMemoryEnabled(enabled: Boolean) {
        prefs.memoryEnabled = enabled
        refreshSettings()
    }

    // API Providers
    fun setActiveProvider(id: Long) {
        viewModelScope.launch {
            repository.setActiveProvider(id)
            emitToast("Active AI provider switched")
        }
    }

    fun saveProvider(
        existingId: Long?,
        name: String,
        type: ProviderType,
        baseUrl: String,
        modelId: String,
        imageModelId: String,
        plainApiKey: String?,
        supportsVision: Boolean,
        supportsImageGen: Boolean,
        makeActive: Boolean
    ) {
        viewModelScope.launch {
            repository.saveProvider(
                existingId = existingId,
                name = name,
                type = type,
                baseUrl = baseUrl,
                modelId = modelId,
                imageModelId = imageModelId,
                plainApiKey = plainApiKey,
                supportsVision = supportsVision,
                supportsImageGen = supportsImageGen,
                makeActive = makeActive
            )
            emitToast("API configuration saved securely")
        }
    }

    fun deleteCustomProvider(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomProvider(id)
            emitToast("Provider configuration deleted")
        }
    }

    fun testProvider(provider: ApiProviderEntity, onResult: ((ConnectionTestResult) -> Unit)? = null) {
        viewModelScope.launch {
            _testingProviderId.value = provider.id
            val result = repository.testProviderConnection(provider)
            _testingProviderId.value = null
            emitToast(result.message)
            onResult?.invoke(result)
        }
    }

    // Settings
    fun updateTheme(mode: AppThemeMode) {
        prefs.themeMode = mode
        refreshSettings()
    }

    fun updateAccentColor(accent: AppAccentColor) {
        prefs.accentColor = accent
        refreshSettings()
    }

    fun updateFontScale(scale: AppFontScale) {
        prefs.fontScale = scale
        refreshSettings()
    }

    fun updateChatStyle(style: ChatBubbleStyle) {
        prefs.chatBubbleStyle = style
        refreshSettings()
    }

    fun toggleNotifications(enabled: Boolean) {
        prefs.notificationsEnabled = enabled
        refreshSettings()
    }

    fun toggleLowDataMode(enabled: Boolean) {
        prefs.lowDataMode = enabled
        refreshSettings()
        emitToast(if (enabled) "Low-Data Mode ON (shorter context, web search paused)" else "Low-Data Mode OFF")
    }

    fun exportBackup(uri: Uri, context: Context) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file.")
            }.onSuccess {
                emitToast("Backup exported (API keys excluded for safety)")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Failed to export backup.")
            }
        }
    }

    fun importBackup(uri: Uri, context: Context) {
        viewModelScope.launch {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: error("Unable to read selected backup file.")
            }.getOrElse {
                emitToast(it.localizedMessage ?: "Failed to read backup file.")
                return@launch
            }
            repository.importBackupJson(raw)
                .onSuccess { res ->
                    emitToast("Restored ${res.totalItems} items (${res.conversations} chats, ${res.notes} notes, ${res.tasks} tasks)")
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Invalid backup JSON file.")
                }
        }
    }

    fun updateUserDisplayName(name: String) {
        prefs.userDisplayName = name
        refreshSettings()
        emitToast("Profile name updated")
    }

    fun completeOnboarding(name: String) {
        if (name.isNotBlank()) prefs.userDisplayName = name
        prefs.onboardingCompleted = true
        refreshSettings()
    }

    fun updateDashboardPrefs(
        showBrief: Boolean,
        showTasks: Boolean,
        showNotes: Boolean,
        showRecent: Boolean,
        quickActionIds: String
    ) {
        prefs.dashboardShowBrief = showBrief
        prefs.dashboardShowTasks = showTasks
        prefs.dashboardShowNotes = showNotes
        prefs.dashboardShowRecent = showRecent
        prefs.dashboardQuickActionIds = quickActionIds
        refreshSettings()
    }

    fun updateUiLanguage(lang: AppUiLanguage) {
        prefs.uiLanguage = lang
        refreshSettings()
    }

    fun updateLanguage(lang: AssistantLanguage) {
        // Keep voice gender & 6-slot mappings strictly unchanged when response language changes
        prefs.language = lang
        refreshSettings()
        if (_liveVoiceActive.value && voiceManager.state.value.isListening) {
            voiceManager.stopListening()
            startVoiceInputAndSend(startDelayMs = 200L)
        }
    }

    fun updateTone(tone: AssistantTone) {
        prefs.tone = tone
        refreshSettings()
    }

    fun updatePersonalityStyle(style: PersonalityStyle) {
        prefs.personalityStyle = style
        refreshSettings()
    }

    fun updateResponseLength(length: ResponseLength) {
        prefs.responseLength = length
        refreshSettings()
    }

    fun updateActiveMode(mode: AssistantMode) {
        prefs.activeMode = mode
        refreshSettings()
    }

    fun toggleFunnyMode(enabled: Boolean) {
        prefs.funnyModeEnabled = enabled
        refreshSettings()
    }

    fun toggleEmojiMode(enabled: Boolean) {
        prefs.emojiModeEnabled = enabled
        refreshSettings()
    }

    fun toggleWebSearch(enabled: Boolean) {
        if (enabled && !prefs.isWebSearchReady()) {
            emitToast("Configure a Web Search API key in Settings to enable live search.")
        }
        prefs.webSearchEnabled = enabled
        refreshSettings()
    }

    fun saveWebSearchConfig(provider: WebSearchProvider, apiKey: String?, cx: String) {
        prefs.webSearchProvider = provider
        if (apiKey != null) {
            prefs.webSearchApiKey = apiKey
        }
        prefs.webSearchCx = cx
        if (provider == WebSearchProvider.NONE) {
            prefs.webSearchEnabled = false
        }
        refreshSettings()
        emitToast("Web search settings updated")
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            stopGeneration()
            voiceManager.stopSpeaking()
            repository.eraseAllLocalData()
            _activeConversationId.value = null
            _pendingAttachment.value = null
            _imageStudioState.value = ImageStudioUiState.Idle
            clearImageEditSource()
            discardCapturedPhoto(forRetake = false)
            prefs.clearImageStudioSession()
            refreshSettings()
            emitToast("All local chats, memories, and saved keys erased")
        }
    }

    // Image Studio
    fun setImageStudioTab(tab: Int) {
        val safe = tab.coerceIn(0, 1)
        _imageStudioTab.value = safe
        savedStateHandle[KEY_IMG_TAB] = safe
        prefs.imageStudioTab = safe
    }

    fun updateImageStudioPrompt(prompt: String) {
        _imageStudioPrompt.value = prompt
        savedStateHandle[KEY_IMG_PROMPT] = prompt
        prefs.imageStudioPrompt = prompt
    }

    fun beginCameraCapture(filePath: String) {
        if (filePath.isBlank()) return
        suppressSplashOnRestore()
        _isCameraLaunchInFlight.value = true
        _destination.value = AppDestination.IMAGE_STUDIO
        savedStateHandle[KEY_DEST] = AppDestination.IMAGE_STUDIO.name
        savedStateHandle[KEY_PENDING_CAM_PATH] = filePath
        savedStateHandle[KEY_PENDING_CAM_ACTIVE] = true
        prefs.pendingCameraPath = filePath
        prefs.pendingCameraActive = true
    }

    fun onCameraLaunchFailed() {
        val path = savedStateHandle.get<String>(KEY_PENDING_CAM_PATH).orEmpty().ifBlank { prefs.pendingCameraPath }
        _isCameraLaunchInFlight.value = false
        clearPendingCameraState()
        FileAttachmentHelper.safeDeleteTempFile(getApplication(), path)
    }

    fun onCameraCaptureResult(success: Boolean) {
        suppressSplashOnRestore()
        _isCameraLaunchInFlight.value = false
        val path = savedStateHandle.get<String>(KEY_PENDING_CAM_PATH).orEmpty()
            .ifBlank { prefs.pendingCameraPath }
            .ifBlank { restoredPendingCamPath }

        if (!success) {
            clearPendingCameraState()
            // Avoid deleting a file if recovery already promoted it to preview
            if (_capturedPreviewPath.value != path) {
                FileAttachmentHelper.safeDeleteTempFile(getApplication(), path)
            }
            return
        }

        if (!FileAttachmentHelper.isValidNonEmptyImageFile(path)) {
            clearPendingCameraState()
            emitToast("Could not load captured photo. Please try again.")
            return
        }

        loadCapturedPreviewAsync(path, clearPending = true)
    }

    fun acceptCapturedPhoto() {
        val tempPath = _capturedPreviewPath.value
            ?: savedStateHandle.get<String>(KEY_CAPTURED_PREVIEW_PATH)
            ?: prefs.capturedPreviewPath
        if (tempPath.isBlank()) return

        viewModelScope.launch {
            _isDecodingCameraPhoto.value = true
            try {
                val persisted = FileAttachmentHelper.persistCameraPhotoForEditing(getApplication(), tempPath)
                persisted.onSuccess { permanentFile ->
                    val bmp = FileAttachmentHelper.loadBitmapFromPathAsync(permanentFile.absolutePath)
                    if (bmp != null) {
                        _imageEditBitmap.value = bmp
                        _imageEditLabel.value = "Camera photo"
                        savedStateHandle[KEY_EDIT_SOURCE_PATH] = permanentFile.absolutePath
                        savedStateHandle[KEY_EDIT_SOURCE_LABEL] = "Camera photo"
                        prefs.imageEditSourcePath = permanentFile.absolutePath
                        prefs.imageEditSourceLabel = "Camera photo"
                        setImageStudioTab(1)
                        clearCapturedPreviewState()
                        // Remove temp cache file only AFTER permanent copy succeeded
                        if (tempPath != permanentFile.absolutePath) {
                            FileAttachmentHelper.safeDeleteTempFile(getApplication(), tempPath)
                        }
                    } else {
                        emitToast("Could not load saved photo for editing.")
                    }
                }.onFailure { err ->
                    emitToast(err.localizedMessage ?: "Could not save captured photo.")
                }
            } finally {
                _isDecodingCameraPhoto.value = false
            }
        }
    }

    fun discardCapturedPhoto(forRetake: Boolean = false) {
        val tempPath = _capturedPreviewPath.value
        clearCapturedPreviewState()
        if (!tempPath.isNullOrBlank()) {
            FileAttachmentHelper.safeDeleteTempFile(getApplication(), tempPath)
        }
        if (forRetake) {
            setImageStudioTab(1)
        }
    }

    private fun clearPendingCameraState() {
        savedStateHandle[KEY_PENDING_CAM_PATH] = ""
        savedStateHandle[KEY_PENDING_CAM_ACTIVE] = false
        prefs.clearPendingCameraSession()
    }

    private fun clearCapturedPreviewState() {
        _capturedPreviewBitmap.value = null
        _capturedPreviewPath.value = null
        savedStateHandle[KEY_CAPTURED_PREVIEW_PATH] = ""
        prefs.capturedPreviewPath = ""
    }

    private fun loadCapturedPreviewAsync(path: String, clearPending: Boolean) {
        viewModelScope.launch {
            _isDecodingCameraPhoto.value = true
            try {
                val bmp = FileAttachmentHelper.loadBitmapFromPathAsync(path)
                if (clearPending) clearPendingCameraState()
                if (bmp != null) {
                    _capturedPreviewPath.value = path
                    _capturedPreviewBitmap.value = bmp
                    savedStateHandle[KEY_CAPTURED_PREVIEW_PATH] = path
                    prefs.capturedPreviewPath = path
                    setImageStudioTab(1)
                    _destination.value = AppDestination.IMAGE_STUDIO
                    savedStateHandle[KEY_DEST] = AppDestination.IMAGE_STUDIO.name
                } else {
                    FileAttachmentHelper.safeDeleteTempFile(getApplication(), path)
                    emitToast("Could not decode the captured photo. Please try again.")
                }
            } finally {
                _isDecodingCameraPhoto.value = false
            }
        }
    }

    private fun recoverImageStudioMediaAsync() {
        // Recover active edit source photo across rotation/process death
        val savedEditPath = savedStateHandle.get<String>(KEY_EDIT_SOURCE_PATH).orEmpty()
            .ifBlank { prefs.imageEditSourcePath }
        val savedEditLabel = savedStateHandle.get<String>(KEY_EDIT_SOURCE_LABEL).orEmpty()
            .ifBlank { prefs.imageEditSourceLabel }
            .ifBlank { "Photo" }
        if (_imageEditBitmap.value == null && FileAttachmentHelper.isValidNonEmptyImageFile(savedEditPath)) {
            viewModelScope.launch {
                val bmp = FileAttachmentHelper.loadBitmapFromPathAsync(savedEditPath)
                if (bmp != null) {
                    _imageEditBitmap.value = bmp
                    _imageEditLabel.value = savedEditLabel
                }
            }
        }

        // Recover unaccepted captured preview photo across rotation/process death
        val previewPath = _capturedPreviewPath.value
        if (_capturedPreviewBitmap.value == null && FileAttachmentHelper.isValidNonEmptyImageFile(previewPath)) {
            loadCapturedPreviewAsync(previewPath!!, clearPending = false)
            return
        }

        // If process was killed while Camera app was open and callback didn't fire yet, check valid file
        if (restoredPendingCamActive && FileAttachmentHelper.isValidNonEmptyImageFile(restoredPendingCamPath)) {
            loadCapturedPreviewAsync(restoredPendingCamPath, clearPending = true)
        } else if (restoredPendingCamActive && restoredPendingCamPath.isNotBlank() && !FileAttachmentHelper.isValidNonEmptyImageFile(restoredPendingCamPath)) {
            clearPendingCameraState()
        }
    }

    fun setImageEditSource(uri: Uri) {
        viewModelScope.launch {
            FileAttachmentHelper.loadImageFromUri(getApplication(), uri)
                .onSuccess {
                    _imageEditBitmap.value = it.payload.bitmap
                    _imageEditLabel.value = it.name
                    savedStateHandle[KEY_EDIT_SOURCE_PATH] = it.localPath
                    savedStateHandle[KEY_EDIT_SOURCE_LABEL] = it.name
                    prefs.imageEditSourcePath = it.localPath
                    prefs.imageEditSourceLabel = it.name
                    setImageStudioTab(1)
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Failed to load reference image")
                }
        }
    }

    fun setImageEditSourceFromFile(path: String, label: String = "Photo") {
        viewModelScope.launch {
            val bmp = FileAttachmentHelper.loadBitmapFromPathAsync(path)
            if (bmp != null) {
                _imageEditBitmap.value = bmp
                _imageEditLabel.value = label
                savedStateHandle[KEY_EDIT_SOURCE_PATH] = path
                savedStateHandle[KEY_EDIT_SOURCE_LABEL] = label
                prefs.imageEditSourcePath = path
                prefs.imageEditSourceLabel = label
                setImageStudioTab(1)
            } else {
                emitToast("Unable to load selected photo.")
            }
        }
    }

    fun clearImageEditSource() {
        _imageEditBitmap.value = null
        _imageEditLabel.value = ""
        savedStateHandle[KEY_EDIT_SOURCE_PATH] = ""
        savedStateHandle[KEY_EDIT_SOURCE_LABEL] = ""
        prefs.imageEditSourcePath = ""
        prefs.imageEditSourceLabel = ""
    }

    fun retryLastImageAction() {
        val currentErr = _imageStudioState.value as? ImageStudioUiState.Error
        if (currentErr != null && (currentErr.isZeroQuota || !currentErr.isRetryable)) {
            emitToast("Quota or configuration issue — open API Settings instead of retrying.")
            return
        }
        if (lastImagePrompt.isNotBlank()) {
            generateImage(lastImagePrompt, isEditMode = lastImageWasEdit)
        }
    }

    fun generateImage(prompt: String, isEditMode: Boolean = _imageEditBitmap.value != null) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            emitToast("Please enter your prompt first.")
            return
        }
        val sourceBitmap = if (isEditMode) _imageEditBitmap.value else null
        if (isEditMode && sourceBitmap == null) {
            emitToast("Please take or choose a photo first.")
            return
        }
        lastImagePrompt = clean
        lastImageWasEdit = isEditMode

        viewModelScope.launch {
            _imageStudioState.value = ImageStudioUiState.Loading
            try {
                val created = repository.generateOrEditImage(
                    prompt = clean,
                    inputBitmap = sourceBitmap
                )
                _imageStudioState.value = ImageStudioUiState.Success(created)
                emitToast("Image ready")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageStudioState.value = ImageStudioUiState.Error(
                    errorType = ImageStudioErrorType.NETWORK_ERROR,
                    message = "The request timed out after 60 seconds. Check your connection and try again.",
                    isEdit = isEditMode,
                    isZeroQuota = false,
                    isRetryable = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImageStudioException) {
                Log.e(TAG, "Image Studio error [${e.errorType}, zeroQuota=${e.isZeroQuota}]", e)
                _imageStudioState.value = ImageStudioUiState.Error(
                    errorType = e.errorType,
                    message = e.message,
                    isEdit = isEditMode,
                    isZeroQuota = e.isZeroQuota,
                    isRetryable = e.isRetryable
                )
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                val errorType = classifyImageError(e.localizedMessage, isEdit = isEditMode)
                val zeroQuota = errorType == ImageStudioErrorType.INSUFFICIENT_QUOTA &&
                    com.example.data.ai.isZeroQuotaError(e.localizedMessage)
                _imageStudioState.value = ImageStudioUiState.Error(
                    errorType = errorType,
                    message = e.localizedMessage?.ifBlank { null }
                        ?: if (isEditMode) "Image editing failed. Please try again." else "Image generation failed. Please try again.",
                    isEdit = isEditMode,
                    isZeroQuota = zeroQuota,
                    isRetryable = errorType != ImageStudioErrorType.INSUFFICIENT_QUOTA &&
                        errorType != ImageStudioErrorType.INVALID_API_KEY &&
                        errorType != ImageStudioErrorType.UNSUPPORTED_MODEL &&
                        !zeroQuota
                )
            }
        }
    }

    fun saveImageToGallery(item: GeneratedImageEntity) {
        viewModelScope.launch {
            val bitmap = FileAttachmentHelper.loadBitmapFromPath(item.localPath)
            if (bitmap == null) {
                emitToast("Image file is missing.")
                return@launch
            }
            FileAttachmentHelper.exportBitmapToGallery(getApplication(), bitmap, item.prompt)
                .onSuccess { emitToast("Image saved to Gallery") }
                .onFailure { emitToast(it.localizedMessage ?: "Save failed") }
        }
    }

    fun shareGeneratedImage(item: GeneratedImageEntity, context: Context) {
        val uri = FileAttachmentHelper.getShareableImageUri(context, item.localPath)
        if (uri == null) {
            emitToast("Unable to share this image right now.")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, item.prompt.take(180))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Image").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            emitToast("Unable to share this image right now.")
        }
    }

    fun deleteGeneratedImage(item: GeneratedImageEntity) {
        viewModelScope.launch {
            repository.deleteGeneratedImage(item)
            if ((_imageStudioState.value as? ImageStudioUiState.Success)?.image?.id == item.id) {
                _imageStudioState.value = ImageStudioUiState.Idle
            }
            emitToast("Image deleted")
        }
    }

    fun emitToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun refreshSettings() {
        _settings.value = readSettingsSnapshot()
    }

    private fun readSettingsSnapshot() = SettingsSnapshot(
        uiLanguage = prefs.uiLanguage,
        themeMode = prefs.themeMode,
        accentColor = prefs.accentColor,
        fontScale = prefs.fontScale,
        chatBubbleStyle = prefs.chatBubbleStyle,
        userDisplayName = prefs.userDisplayName,
        onboardingCompleted = prefs.onboardingCompleted,
        notificationsEnabled = prefs.notificationsEnabled,
        lowDataMode = prefs.lowDataMode,
        dashboardShowBrief = prefs.dashboardShowBrief,
        dashboardShowTasks = prefs.dashboardShowTasks,
        dashboardShowNotes = prefs.dashboardShowNotes,
        dashboardShowRecent = prefs.dashboardShowRecent,
        dashboardQuickActionIds = prefs.dashboardQuickActionIds,
        language = prefs.language,
        tone = prefs.tone,
        personalityStyle = prefs.personalityStyle,
        responseLength = prefs.responseLength,
        activeMode = prefs.activeMode,
        funnyModeEnabled = prefs.funnyModeEnabled,
        emojiModeEnabled = prefs.emojiModeEnabled,
        memoryEnabled = prefs.memoryEnabled,
        webSearchEnabled = prefs.webSearchEnabled,
        webSearchProvider = prefs.webSearchProvider,
        webSearchHasKey = prefs.webSearchApiKey.isNotBlank(),
        webSearchCx = prefs.webSearchCx,
        webSearchReady = prefs.isWebSearchReady(),
        ttsSpeechRate = prefs.ttsSpeechRate,
        ttsPitch = prefs.ttsPitch,
        ttsVolume = prefs.ttsVolume,
        ttsVoiceName = prefs.ttsVoiceName,
        voiceEnabled = prefs.voiceEnabled,
        autoSpeakEnabled = prefs.autoSpeakEnabled,
        continuousLiveVoiceEnabled = prefs.continuousLiveVoiceEnabled,
        voiceGender = VoiceGender.fromId(prefs.voiceGenderId),
        voiceSlotMappings = prefs.getAllVoiceSlotMappings()
    )

    private fun buildConversationTitle(prompt: String, attachmentName: String?): String {
        val base = prompt.replace(Regex("\\s+"), " ").trim()
        return when {
            base.length > 42 -> base.take(42).trimEnd() + "…"
            base.isNotBlank() -> base
            !attachmentName.isNullOrBlank() -> "File: $attachmentName"
            else -> "New Chat"
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelScheduledRelisten()
        networkMonitor.release()
        voiceManager.release()
    }
}
