package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.LocalAppStrings
import com.example.core.appStringsFor
import com.example.core.configureAppCheck
import com.example.data.local.MessageRole
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.components.AyBrandLogo
import com.example.ui.screens.ApiProvidersScreen
import com.example.ui.screens.AyOnboardingOverlay
import com.example.ui.screens.AySidebarDrawer
import com.example.ui.screens.AySplashOverlay
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FreeAndRoadmapScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.LifeManagerScreen
import com.example.ui.screens.MemoryVaultScreen
import com.example.ui.screens.PrivacyCenterScreen
import com.example.ui.screens.ProfileHelpAboutScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartHubScreen
import com.example.ui.screens.ToolsCenterScreen
import com.example.ui.screens.VoiceOrbScreen
import com.example.ui.theme.AYAssistantTheme
import kotlinx.coroutines.launch

private data class PrimaryNavItem(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PRIMARY_NAV_ITEMS = listOf(
    PrimaryNavItem(AppDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "bottom_nav_home"),
    PrimaryNavItem(AppDestination.CHAT, "Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "bottom_nav_chat"),
    PrimaryNavItem(AppDestination.VOICE_ORB, "Voice", Icons.Rounded.Mic, Icons.Outlined.Mic, "bottom_nav_voice"),
    PrimaryNavItem(AppDestination.HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History, "bottom_nav_history"),
    PrimaryNavItem(AppDestination.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "bottom_nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge full-bleed display
        enableEdgeToEdge()

        setContent {
            val viewModel: MainViewModel = viewModel()
            if (savedInstanceState != null) {
                viewModel.suppressSplashOnRestore()
            }
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val strings = remember(settings.uiLanguage) { appStringsFor(settings.uiLanguage) }
            CompositionLocalProvider(LocalAppStrings provides strings) {
                AYAssistantTheme(
                    themeMode = settings.themeMode,
                    accentColor = settings.accentColor,
                    fontScale = settings.fontScale,
                    chatBubbleStyle = settings.chatBubbleStyle
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AyAssistantApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun AyAssistantApp(viewModel: MainViewModel) {
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val archivedConversations by viewModel.archivedConversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val isLoadingAttachment by viewModel.isLoadingAttachment.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val isSearchingWeb by viewModel.isSearchingWeb.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val streamingModelName by viewModel.streamingModelName.collectAsStateWithLifecycle()
    val activeWebSources by viewModel.activeWebSources.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val testingProviderId by viewModel.testingProviderId.collectAsStateWithLifecycle()
    val imageStudioState by viewModel.imageStudioState.collectAsStateWithLifecycle()
    val imageStudioTab by viewModel.imageStudioTab.collectAsStateWithLifecycle()
    val imageStudioPrompt by viewModel.imageStudioPrompt.collectAsStateWithLifecycle()
    val generatedImages by viewModel.generatedImages.collectAsStateWithLifecycle()
    val imageEditBitmap by viewModel.imageEditBitmap.collectAsStateWithLifecycle()
    val imageEditLabel by viewModel.imageEditLabel.collectAsStateWithLifecycle()
    val capturedPreviewBitmap by viewModel.capturedPreviewBitmap.collectAsStateWithLifecycle()
    val capturedPreviewPath by viewModel.capturedPreviewPath.collectAsStateWithLifecycle()
    val isDecodingCameraPhoto by viewModel.isDecodingCameraPhoto.collectAsStateWithLifecycle()
    val isCameraLaunchInFlight by viewModel.isCameraLaunchInFlight.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val liveVoicePhase by viewModel.liveVoicePhase.collectAsStateWithLifecycle()
    val liveVoiceSpeakerOn by viewModel.liveVoiceSpeakerOn.collectAsStateWithLifecycle()
    val liveVoiceNotice by viewModel.liveVoiceNotice.collectAsStateWithLifecycle()
    val toolsInitialTab by viewModel.toolsInitialTab.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val studySessions by viewModel.studySessions.collectAsStateWithLifecycle()
    val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val activeProvider = remember(providers) {
        providers.firstOrNull { it.isActive } ?: providers.firstOrNull()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isPrimaryBottomDestination = destination in setOf(
        AppDestination.HOME,
        AppDestination.CHAT,
        AppDestination.HISTORY,
        AppDestination.SETTINGS
    )

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            val drawerContent: @Composable () -> Unit = {
                AySidebarDrawer(
                    conversations = conversations,
                    archivedConversations = archivedConversations,
                    activeConversationId = activeConversationId,
                    currentDestination = destination,
                    searchQuery = searchQuery,
                    activeProviderLabel = activeProvider?.name ?: "Built-in Gemini",
                    isOnline = isOnline,
                    onSearchChange = viewModel::updateSearchQuery,
                    onNewChat = {
                        viewModel.startNewChat()
                        scope.launch { drawerState.close() }
                    },
                    onSelectConversation = { id ->
                        viewModel.openConversation(id)
                        scope.launch { drawerState.close() }
                    },
                    onRenameConversation = viewModel::renameConversation,
                    onTogglePin = viewModel::togglePinConversation,
                    onToggleArchive = viewModel::toggleArchiveConversation,
                    onExportConversation = { id -> viewModel.exportConversation(id, context) },
                    onDeleteConversation = viewModel::deleteConversation,
                    onClearAllHistory = viewModel::clearAllHistory,
                    onNavigate = { dest ->
                        viewModel.navigateTo(dest)
                        scope.launch { drawerState.close() }
                    }
                )
            }

            val openMenu: () -> Unit = {
                scope.launch { drawerState.open() }
            }

            val screenBody: @Composable (Modifier) -> Unit = { bodyModifier ->
                Box(modifier = bodyModifier) {
                    when (destination) {
                        AppDestination.HOME -> HomeDashboardScreen(
                            settings = settings,
                            connectionStatus = connectionStatus,
                            orbState = orbState,
                            conversations = conversations,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onSendMessage = viewModel::sendHomePrompt,
                            onOpenLiveVoice = { viewModel.navigateTo(AppDestination.VOICE_ORB) },
                            onOpenChat = { viewModel.navigateTo(AppDestination.CHAT) },
                            onOpenHistory = { viewModel.navigateTo(AppDestination.HISTORY) },
                            onOpenConversation = viewModel::openConversation,
                            onOpenLifeManager = { viewModel.navigateTo(AppDestination.LIFE_MANAGER) },
                            onOpenToolsCenter = { tab -> viewModel.openToolsCenter(tab) },
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) }
                        )

                        AppDestination.VOICE_ORB -> VoiceOrbScreen(
                            orbState = orbState,
                            liveVoicePhase = liveVoicePhase,
                            liveVoiceSpeakerOn = liveVoiceSpeakerOn,
                            liveVoiceNotice = liveVoiceNotice,
                            settings = settings,
                            voiceState = voiceState,
                            isGenerating = isGenerating,
                            isSearchingWeb = isSearchingWeb,
                            connectionStatus = connectionStatus,
                            streamingText = streamingText,
                            lastUserMessage = messages.lastOrNull { it.role == MessageRole.USER.raw },
                            lastAssistantMessage = messages.lastOrNull { it.role == MessageRole.ASSISTANT.raw },
                            activeProviderLabel = activeProvider?.let { "${it.name} • ${it.modelId}" } ?: "Built-in Gemini",
                            showMenuButton = false,
                            onOpenMenu = openMenu,
                            onEnterLiveVoice = viewModel::enterLiveVoiceMode,
                            onExitLiveVoice = viewModel::exitLiveVoiceMode,
                            onPauseLiveVoiceOnBackground = viewModel::pauseLiveVoiceOnBackground,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onStartVoiceAndSend = { viewModel.startVoiceInputAndSend() },
                            onFinishVoiceListening = viewModel::finishVoiceListening,
                            onExternalSpeechMatches = viewModel::handleExternalSpeechMatches,
                            onStopAll = viewModel::stopAllVoiceAndGeneration,
                            onToggleLiveVoiceSpeaker = viewModel::toggleLiveVoiceSpeaker,
                            onToggleContinuousLiveVoice = viewModel::toggleContinuousLiveVoice,
                            onToggleSpeakLast = viewModel::toggleSpeakLastAssistantMessage,
                            onClearError = viewModel::clearVoiceError,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onToggleVoiceEnabled = viewModel::toggleVoiceEnabled,
                            onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                            onUpdateVoiceGender = viewModel::updateVoiceGender,
                            onUpdateTtsRate = viewModel::updateTtsRate,
                            onTestVoice = viewModel::testVoice,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onUpdateTtsVoice = viewModel::updateTtsVoice,
                            onOpenChat = { viewModel.navigateTo(AppDestination.CHAT) },
                            onToast = viewModel::emitToast
                        )

                        AppDestination.HISTORY -> HistoryScreen(
                            conversations = conversations,
                            archivedConversations = archivedConversations,
                            searchQuery = searchQuery,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onSearchChange = viewModel::updateSearchQuery,
                            onNewChat = viewModel::startNewChat,
                            onOpenConversation = viewModel::openConversation,
                            onRenameConversation = viewModel::renameConversation,
                            onTogglePin = viewModel::togglePinConversation,
                            onToggleArchive = viewModel::toggleArchiveConversation,
                            onExportConversation = { id -> viewModel.exportConversation(id, context) },
                            onDeleteConversation = viewModel::deleteConversation,
                            onClearAllHistory = viewModel::clearAllHistory
                        )

                        AppDestination.SMART_HUB -> SmartHubScreen(
                            settings = settings,
                            connectionStatus = connectionStatus,
                            activeProvider = activeProvider,
                            providersCount = providers.size,
                            voiceState = voiceState,
                            conversationCount = conversations.size,
                            archivedCount = archivedConversations.size,
                            memoryCount = memories.size,
                            taskCount = tasks.size,
                            noteCount = notes.size,
                            studyCount = studySessions.size,
                            imageCount = generatedImages.size,
                            savedFileCount = savedFiles.size,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onLaunchPrompt = viewModel::launchHubPrompt,
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onOpenPrivacyCenter = { viewModel.navigateTo(AppDestination.PRIVACY_CENTER) }
                        )

                        AppDestination.CHAT -> ChatScreen(
                            recentConversations = conversations,
                            messages = messages,
                            composerText = composerText,
                            pendingAttachment = pendingAttachment,
                            isLoadingAttachment = isLoadingAttachment,
                            isGenerating = isGenerating,
                            isSearchingWeb = isSearchingWeb,
                            streamingText = streamingText,
                            streamingModelName = streamingModelName,
                            activeWebSources = activeWebSources,
                            activeProvider = activeProvider,
                            isOnline = isOnline,
                            connectionStatus = connectionStatus,
                            settings = settings,
                            voiceState = voiceState,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onSelectConversation = viewModel::openConversation,
                            onSelectMode = viewModel::updateActiveMode,
                            onComposerChange = viewModel::updateComposerText,
                            onSend = { viewModel.sendPrompt() },
                            onSendQuickPrompt = { viewModel.sendPrompt(it) },
                            onStopGeneration = viewModel::stopGeneration,
                            onRegenerate = viewModel::regenerateLastResponse,
                            onContinue = viewModel::continueLastResponse,
                            onClearChat = viewModel::clearActiveConversation,
                            onAttachImage = viewModel::attachImage,
                            onAttachDocument = viewModel::attachDocument,
                            onClearAttachment = viewModel::clearPendingAttachment,
                            onToggleWebSearch = viewModel::toggleWebSearch,
                            onStartVoice = viewModel::startVoiceInput,
                            onStopVoice = viewModel::finishVoiceListening,
                            onSpeakMessage = viewModel::speakMessage,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onSaveMemory = viewModel::addMemory,
                            onSaveAsNote = viewModel::saveNoteFromAi,
                            onSaveAsTask = viewModel::saveTaskFromAi,
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onOpenImageStudio = { viewModel.navigateTo(AppDestination.IMAGE_STUDIO) },
                            onOpenLifeManager = { viewModel.navigateTo(AppDestination.LIFE_MANAGER) },
                            onOpenVoiceOrb = { viewModel.navigateTo(AppDestination.VOICE_ORB) },
                            onToast = viewModel::emitToast
                        )

                        AppDestination.LIFE_MANAGER -> LifeManagerScreen(
                            tasks = tasks,
                            notes = notes,
                            studySessions = studySessions,
                            savedFiles = savedFiles,
                            isOnline = isOnline,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onSaveTask = viewModel::saveTask,
                            onDeleteTask = viewModel::deleteTask,
                            onSaveNote = viewModel::saveNote,
                            onDeleteNote = viewModel::deleteNote,
                            onSaveStudySession = viewModel::saveStudySession,
                            onDeleteStudySession = viewModel::deleteStudySession,
                            onDeleteFile = viewModel::deleteSavedFile,
                            onRefreshFiles = viewModel::refreshSavedFiles,
                            onToast = viewModel::emitToast
                        )

                        AppDestination.TOOLS_CENTER -> ToolsCenterScreen(
                            initialTab = toolsInitialTab,
                            connectionStatus = connectionStatus,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onOpenLifeManager = { viewModel.navigateTo(AppDestination.LIFE_MANAGER) },
                            onLaunchAiPrompt = { prompt ->
                                viewModel.startNewChat()
                                viewModel.sendPrompt(prompt)
                            },
                            onToast = viewModel::emitToast
                        )

                        AppDestination.IMAGE_STUDIO -> ImageStudioScreen(
                            uiState = imageStudioState,
                            selectedTab = imageStudioTab,
                            prompt = imageStudioPrompt,
                            gallery = generatedImages,
                            activeProvider = activeProvider,
                            editSourceBitmap = imageEditBitmap,
                            editSourceLabel = imageEditLabel,
                            capturedPreviewBitmap = capturedPreviewBitmap,
                            capturedPreviewPath = capturedPreviewPath,
                            isDecodingCameraPhoto = isDecodingCameraPhoto,
                            isCameraLaunchInFlight = isCameraLaunchInFlight,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.CHAT) },
                            onSelectTab = viewModel::setImageStudioTab,
                            onPromptChange = viewModel::updateImageStudioPrompt,
                            onBeginCameraCapture = viewModel::beginCameraCapture,
                            onCameraLaunchFailed = viewModel::onCameraLaunchFailed,
                            onCameraCaptureResult = viewModel::onCameraCaptureResult,
                            onAcceptCapturedPhoto = viewModel::acceptCapturedPhoto,
                            onDiscardCapturedPhoto = viewModel::discardCapturedPhoto,
                            onPickEditImage = viewModel::setImageEditSource,
                            onSetEditImageFromFile = viewModel::setImageEditSourceFromFile,
                            onClearEditImage = viewModel::clearImageEditSource,
                            onGenerate = viewModel::generateImage,
                            onRetry = viewModel::retryLastImageAction,
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onSaveToGallery = viewModel::saveImageToGallery,
                            onShareImage = { img -> viewModel.shareGeneratedImage(img, context) },
                            onDeleteImage = viewModel::deleteGeneratedImage,
                            onToast = viewModel::emitToast
                        )

                        AppDestination.MEMORY -> MemoryVaultScreen(
                            memories = memories,
                            memoryEnabled = settings.memoryEnabled,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.SETTINGS) },
                            onToggleGlobalMemory = viewModel::toggleMemoryEnabled,
                            onAddMemory = viewModel::addMemory,
                            onUpdateMemory = viewModel::updateMemory,
                            onDeleteMemory = viewModel::deleteMemory
                        )

                        AppDestination.API_PROVIDERS -> ApiProvidersScreen(
                            providers = providers,
                            testingProviderId = testingProviderId,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.SETTINGS) },
                            onActivate = viewModel::setActiveProvider,
                            onTest = { viewModel.testProvider(it) },
                            onSave = viewModel::saveProvider,
                            onDelete = viewModel::deleteCustomProvider
                        )

                        AppDestination.PRIVACY_CENTER -> PrivacyCenterScreen(
                            memoryCount = memories.size,
                            memoryEnabled = settings.memoryEnabled,
                            conversationCount = conversations.size,
                            savedKeyCount = providers.count { !it.isBuiltIn && it.encryptedApiKey.isNotBlank() },
                            savedFileCount = savedFiles.size,
                            savedFilesBytes = savedFiles.sumOf { it.sizeBytes },
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.SETTINGS) },
                            onOpenMemoryVault = { viewModel.navigateTo(AppDestination.MEMORY) },
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onOpenFiles = {
                                viewModel.refreshSavedFiles()
                                viewModel.navigateTo(AppDestination.LIFE_MANAGER)
                            },
                            onExportBackup = { uri -> viewModel.exportBackup(uri, context) },
                            onImportBackup = { uri -> viewModel.importBackup(uri, context) },
                            onClearChatHistory = viewModel::clearAllHistory,
                            onClearFileCache = viewModel::clearLocalFileCache,
                            onEraseAllData = viewModel::clearAllLocalData
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            voiceState = voiceState,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.HOME) },
                            onUpdateTheme = viewModel::updateTheme,
                            onUpdateAccentColor = viewModel::updateAccentColor,
                            onUpdateFontScale = viewModel::updateFontScale,
                            onUpdateChatStyle = viewModel::updateChatStyle,
                            onToggleNotifications = viewModel::toggleNotifications,
                            onToggleLowDataMode = viewModel::toggleLowDataMode,
                            onUpdateUiLanguage = viewModel::updateUiLanguage,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onUpdateTone = viewModel::updateTone,
                            onUpdatePersonalityStyle = viewModel::updatePersonalityStyle,
                            onUpdateResponseLength = viewModel::updateResponseLength,
                            onToggleFunnyMode = viewModel::toggleFunnyMode,
                            onToggleEmojiMode = viewModel::toggleEmojiMode,
                            onToggleMemory = viewModel::toggleMemoryEnabled,
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onOpenPrivacyCenter = { viewModel.navigateTo(AppDestination.PRIVACY_CENTER) },
                            onOpenAbout = { viewModel.navigateTo(AppDestination.ABOUT) },
                            onToggleVoiceEnabled = viewModel::toggleVoiceEnabled,
                            onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                            onUpdateVoiceGender = viewModel::updateVoiceGender,
                            onUpdateVoiceSlotMapping = viewModel::updateVoiceSlotMapping,
                            onTestVoice = viewModel::testVoice,
                            onStopSpeaking = viewModel::stopSpeaking,
                            onRefreshVoices = viewModel::refreshVoices,
                            onOpenDeviceTtsSettings = { viewModel.voiceManager.openDeviceTtsSettings(context) },
                            onUpdateTtsRate = viewModel::updateTtsRate,
                            onUpdateTtsPitch = viewModel::updateTtsPitch,
                            onUpdateTtsVolume = viewModel::updateTtsVolume,
                            onUpdateTtsVoice = viewModel::updateTtsVoice,
                            onSaveWebSearch = viewModel::saveWebSearchConfig,
                            onClearAllData = viewModel::clearAllLocalData
                        )

                        AppDestination.ABOUT -> ProfileHelpAboutScreen(
                            userDisplayName = settings.userDisplayName,
                            conversationCount = conversations.size + archivedConversations.size,
                            taskCount = tasks.size,
                            noteCount = notes.size,
                            studyCount = studySessions.size,
                            memoryCount = memories.size,
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.SETTINGS) },
                            onSaveDisplayName = viewModel::updateUserDisplayName,
                            onOpenPrivacyCenter = { viewModel.navigateTo(AppDestination.PRIVACY_CENTER) },
                            onOpenApiProviders = { viewModel.navigateTo(AppDestination.API_PROVIDERS) },
                            onOpenRoadmap = { viewModel.navigateTo(AppDestination.PLANS) }
                        )

                        AppDestination.PLANS -> FreeAndRoadmapScreen(
                            showMenuButton = true,
                            onOpenMenu = openMenu,
                            onBack = { viewModel.navigateTo(AppDestination.ABOUT) }
                        )
                    }
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = drawerContent
            ) {
                if (isExpanded) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(8.dp))
                                    AyBrandLogo(size = 36.dp, cornerRadius = 10.dp)
                                    IconButton(onClick = openMenu) {
                                        Icon(Icons.Rounded.Menu, contentDescription = "More tools")
                                    }
                                }
                            }
                        ) {
                            val navStrings = LocalAppStrings.current
                            PRIMARY_NAV_ITEMS.forEach { item ->
                                val selected = destination == item.destination
                                val navLabel = when (item.destination) {
                                    AppDestination.HOME -> navStrings.navHome
                                    AppDestination.CHAT -> navStrings.navChat
                                    AppDestination.VOICE_ORB -> navStrings.navVoice
                                    AppDestination.HISTORY -> navStrings.navHistory
                                    AppDestination.SETTINGS -> navStrings.navSettings
                                    else -> item.label
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.destination) },
                                    icon = {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = navLabel
                                        )
                                    },
                                    label = { Text(navLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                        screenBody(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (isPrimaryBottomDestination) {
                                val navStrings = LocalAppStrings.current
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = NavigationBarDefaults.windowInsets
                                ) {
                                    PRIMARY_NAV_ITEMS.forEach { item ->
                                        val selected = destination == item.destination
                                        val navLabel = when (item.destination) {
                                            AppDestination.HOME -> navStrings.navHome
                                            AppDestination.CHAT -> navStrings.navChat
                                            AppDestination.VOICE_ORB -> navStrings.navVoice
                                            AppDestination.HISTORY -> navStrings.navHistory
                                            AppDestination.SETTINGS -> navStrings.navSettings
                                            else -> item.label
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.navigateTo(item.destination) },
                                            icon = {
                                                Icon(
                                                    if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = navLabel
                                                )
                                            },
                                            label = {
                                                Text(
                                                    navLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        val modifier = if (isPrimaryBottomDestination) {
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        }
                        screenBody(modifier)
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp, start = 16.dp, end = 16.dp)
        )

        AyOnboardingOverlay(
            visible = !showSplash && !settings.onboardingCompleted,
            initialName = settings.userDisplayName,
            onComplete = viewModel::completeOnboarding
        )

        AySplashOverlay(
            visible = showSplash,
            onDismiss = viewModel::dismissSplash
        )
    }
}
