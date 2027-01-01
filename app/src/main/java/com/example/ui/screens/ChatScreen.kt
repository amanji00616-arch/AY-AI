package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.AiPersonalityEngine
import com.example.core.AssistantMode
import com.example.core.ChatBubbleStyle
import com.example.core.ConnectionStatus
import com.example.core.MathFormatter
import com.example.data.files.PreparedAttachment
import com.example.data.local.ApiProviderEntity
import com.example.data.local.AttachmentType
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryCategory
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.WebSource
import com.example.data.voice.SpeechPlaybackStatus
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyAiOrb
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.AyBrandLogo
import com.example.ui.components.GalaxyLoadingBar
import com.example.ui.components.OrbState
import com.example.ui.components.RichMessageBody
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalChatBubbleStyle
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    recentConversations: List<ConversationEntity>,
    messages: List<MessageEntity>,
    composerText: String,
    pendingAttachment: PreparedAttachment?,
    isLoadingAttachment: Boolean,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    streamingText: String,
    streamingModelName: String,
    activeWebSources: List<WebSource>,
    activeProvider: ApiProviderEntity?,
    isOnline: Boolean,
    connectionStatus: ConnectionStatus,
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onSelectMode: (AssistantMode) -> Unit,
    onComposerChange: (String) -> Unit,
    onSend: () -> Unit,
    onSendQuickPrompt: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onClearChat: () -> Unit,
    onAttachImage: (android.net.Uri) -> Unit,
    onAttachDocument: (android.net.Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onToggleWebSearch: (Boolean) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSpeakMessage: (MessageEntity) -> Unit,
    onStopSpeaking: () -> Unit,
    onSaveMemory: (String, MemoryCategory) -> Unit,
    onSaveAsNote: (String, String) -> Unit,
    onSaveAsTask: (String, String) -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenLifeManager: () -> Unit,
    onOpenVoiceOrb: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showAttachSheet by remember { mutableStateOf(false) }
    var pendingNoteFromAi by remember { mutableStateOf<String?>(null) }
    var pendingTaskFromAi by remember { mutableStateOf<String?>(null) }

    // Zero-permission Photo Picker (Play Policy compliant)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachImage(uri)
    }

    // Zero-permission SAF Document Picker
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachDocument(uri)
    }

    // Runtime Microphone Permission
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice() else onToast("Microphone permission is needed for voice input.")
    }

    LaunchedEffect(messages.size, streamingText.length) {
        val target = messages.size + if (isGenerating) 1 else 0
        if (target > 0) {
            listState.animateScrollToItem(target - 1)
        }
    }

    LaunchedEffect(voiceState.sttError) {
        val err = voiceState.sttError
        if (!err.isNullOrBlank()) {
            onToast(err)
        }
    }

    val currentOrbState = when {
        !isOnline -> OrbState.OFFLINE
        voiceState.isListening -> OrbState.LISTENING
        isGenerating || isSearchingWeb -> OrbState.THINKING
        voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING -> OrbState.SPEAKING
        !voiceState.sttError.isNullOrBlank() || connectionStatus == ConnectionStatus.API_ERROR -> OrbState.ERROR
        else -> OrbState.IDLE
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("open_sidebar_button")
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu")
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenApiProviders)
                    ) {
                        AyBrandLogo(size = 28.dp, cornerRadius = 8.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AY AI Assistant",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeProvider?.let {
                                    val modeTag = if (settings.activeMode != AssistantMode.GENERAL) {
                                        "${settings.activeMode.badgeEmoji} ${settings.activeMode.shortLabel} • "
                                    } else ""
                                    "$modeTag${it.name} • ${it.modelId}"
                                } ?: "Loading engine…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    ConnectionStatusPill(status = connectionStatus, modifier = Modifier.padding(end = 2.dp))
                    IconButton(
                        onClick = onOpenVoiceOrb,
                        modifier = Modifier.testTag("chat_open_orb_button")
                    ) {
                        AyAiOrb(
                            size = 26.dp,
                            state = currentOrbState,
                            showMonogram = false
                        )
                    }
                    if (voiceState.ttsStatus != SpeechPlaybackStatus.IDLE) {
                        IconButton(onClick = onStopSpeaking) {
                            Icon(
                                Icons.Rounded.Stop,
                                contentDescription = "Stop speaking",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("clear_chat_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AyBrandGradientBackground(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = !isOnline) {
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clickable(onClick = onOpenLifeManager)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Offline Basic Mode — cloud AI needs internet. Tap for Tasks, Notes, Calc & Files.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WarningAmber,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            // Main Message List or Hero Welcome
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty() && !isGenerating) {
                    WelcomeHeroView(
                        orbState = currentOrbState,
                        activeProvider = activeProvider,
                        settings = settings,
                        recentConversations = recentConversations.take(3),
                        onSelectConversation = onSelectConversation,
                        onQuickPrompt = onSendQuickPrompt,
                        onOpenApiSettings = onOpenApiProviders,
                        onOpenImageStudio = onOpenImageStudio
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isLastAssistant = msg.id == messages.lastOrNull()?.id &&
                                msg.role == MessageRole.ASSISTANT.raw
                            ChatMessageBubble(
                                message = msg,
                                voiceState = voiceState,
                                showRegenerateContinue = isLastAssistant && !isGenerating,
                                showResponseActions = !isGenerating && msg.role == MessageRole.ASSISTANT.raw && !msg.isError,
                                onCopy = {
                                    copyToClipboard(context, MathFormatter.cleanLatexToReadable(msg.text))
                                    onToast("Message copied ✅")
                                },
                                onShare = {
                                    shareMessageText(context, MathFormatter.cleanLatexToReadable(msg.text), onToast)
                                },
                                onSpeakToggle = { onSpeakMessage(msg) },
                                onStopSpeaking = onStopSpeaking,
                                onRegenerate = onRegenerate,
                                onContinue = onContinue,
                                onSaveMemory = {
                                    onSaveMemory(msg.text.take(220), MemoryCategory.PREFERENCE)
                                },
                                onSendActionPrompt = onSendQuickPrompt,
                                onRequestSaveAsNote = {
                                    pendingNoteFromAi = MathFormatter.cleanLatexToReadable(msg.text)
                                },
                                onRequestSaveAsTask = {
                                    pendingTaskFromAi = MathFormatter.cleanLatexToReadable(msg.text)
                                },
                                onToast = onToast
                            )
                        }

                        if (isGenerating) {
                            item(key = "streaming_assistant") {
                                StreamingAssistantBubble(
                                    streamingText = streamingText,
                                    isSearchingWeb = isSearchingWeb,
                                    modelName = streamingModelName,
                                    webSources = activeWebSources,
                                    onToast = onToast
                                )
                            }
                        }
                    }
                }
            }

            // Live voice input status pill
            AnimatedVisibility(visible = voiceState.isListening) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AyAiOrb(size = 28.dp, state = OrbState.LISTENING, showMonogram = false)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Listening (${settings.language.label})…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (voiceState.partialTranscript.isNotBlank()) {
                                Text(
                                    text = voiceState.partialTranscript,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(onClick = onStopVoice) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop listening")
                        }
                    }
                }
            }

            // Composer Bar
            }
            }
            ChatComposerBar(
                text = composerText,
                activeMode = settings.activeMode,
                pendingAttachment = pendingAttachment,
                isLoadingAttachment = isLoadingAttachment,
                isGenerating = isGenerating,
                isListening = voiceState.isListening,
                webSearchEnabled = settings.webSearchEnabled,
                webSearchReady = settings.webSearchReady,
                onSelectMode = onSelectMode,
                onTextChange = onComposerChange,
                onAttachClick = { showAttachSheet = true },
                onClearAttachment = onClearAttachment,
                onToggleWebSearch = { onToggleWebSearch(!settings.webSearchEnabled) },
                onVoiceClick = {
                    if (voiceState.isListening) {
                        onStopVoice()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) onStartVoice() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onSend = onSend,
                onStop = onStopGeneration
            )
        }
    }

    if (showAttachSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Attach to Chat",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                AttachOptionRow(
                    icon = Icons.Rounded.Image,
                    title = "Upload Image",
                    subtitle = "Describe photos, read text, analyze diagrams & screenshots",
                    onClick = {
                        showAttachSheet = false
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                AttachOptionRow(
                    icon = Icons.Rounded.PictureAsPdf,
                    title = "Upload PDF or Document",
                    subtitle = "PDF, TXT, Markdown, CSV, JSON, XML, or source code files",
                    onClick = {
                        showAttachSheet = false
                        docPicker.launch(arrayOf("*/*"))
                    }
                )
                AttachOptionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Open Image Studio",
                    subtitle = "Generate or edit images using a compatible image model",
                    onClick = {
                        showAttachSheet = false
                        onOpenImageStudio()
                    }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    pendingNoteFromAi?.let { content ->
        val defaultTitle = remember(content) { deriveQuickTitle(content, "AI Note") }
        var noteTitle by remember(content) { mutableStateOf(defaultTitle) }
        AlertDialog(
            onDismissRequest = { pendingNoteFromAi = null },
            title = { Text("Save Reply as Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Save this AI response directly into your offline Smart Notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Note title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsNote(noteTitle.trim().ifBlank { defaultTitle }, content)
                        pendingNoteFromAi = null
                    },
                    modifier = Modifier.testTag("confirm_save_ai_note")
                ) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingNoteFromAi = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingTaskFromAi?.let { content ->
        val defaultTitle = remember(content) { deriveQuickTitle(content, "AI Task") }
        var taskTitle by remember(content) { mutableStateOf(defaultTitle) }
        AlertDialog(
            onDismissRequest = { pendingTaskFromAi = null },
            title = { Text("Create Task from Reply") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add this AI response as a new task in your Life Manager.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("Task title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsTask(taskTitle.trim().ifBlank { defaultTitle }, content)
                        pendingTaskFromAi = null
                    },
                    modifier = Modifier.testTag("confirm_save_ai_task")
                ) {
                    Text("Create Task")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTaskFromAi = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WelcomeHeroView(
    orbState: OrbState,
    activeProvider: ApiProviderEntity?,
    settings: SettingsSnapshot,
    recentConversations: List<ConversationEntity>,
    onSelectConversation: (Long) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onOpenApiSettings: () -> Unit,
    onOpenImageStudio: () -> Unit
) {
    val prompts = remember(settings.activeMode) {
        AiPersonalityEngine.quickPromptsForMode(settings.activeMode).map { (iconKey, title, prompt) ->
            val icon = when (iconKey) {
                "code" -> Icons.Rounded.Code
                "math" -> Icons.Rounded.Calculate
                "hindi" -> Icons.Rounded.Translate
                "compare" -> Icons.Rounded.CompareArrows
                "study" -> Icons.Rounded.School
                "quiz" -> Icons.Rounded.Quiz
                "creative" -> Icons.Rounded.Brush
                "pro" -> Icons.Rounded.WorkOutline
                else -> Icons.Rounded.Description
            }
            Triple(icon, title, prompt)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        item {
            Box(contentAlignment = Alignment.Center) {
                if (orbState != OrbState.IDLE) {
                    AyAiOrb(size = 136.dp, state = orbState, showMonogram = false)
                }
                AyBrandLogo(
                    size = 104.dp,
                    cornerRadius = 26.dp,
                    showNeonBorder = true,
                    showGlow = true
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = when (settings.activeMode) {
                    AssistantMode.GENERAL -> "Hey there! How can I help?"
                    AssistantMode.FUNNY -> "Ready for some laughs & genius help! 😂"
                    AssistantMode.STUDY -> "Ready to crush Teacher Mode!"
                    AssistantMode.CODING -> "Let's build & debug smart!"
                    AssistantMode.CREATIVE -> "Let's spark something creative!"
                    AssistantMode.PROFESSIONAL -> "Polished writing, ready fast."
                    AssistantMode.SIMPLE -> "Simple, clear answers. No jargon!"
                    AssistantMode.AGENT -> "Let's turn your goal into steps!"
                    AssistantMode.RESEARCH -> "Deep, structured briefs ready."
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = settings.activeMode.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp)
            )
            Spacer(Modifier.height(12.dp))

            // Active Provider + Personality Vibe status pill
            val needsSetup = activeProvider?.lastTestStatus == "error"
            val vibeSummary = buildString {
                if (settings.funnyModeEnabled) append("Funny ")
                if (settings.emojiModeEnabled) append("😎 ")
                append("• ${settings.language.label.substringBefore(" (")}")
            }
            Surface(
                shape = CircleShape,
                color = if (needsSetup) WarningAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (needsSetup) WarningAmber else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.clickable(onClick = onOpenApiSettings)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (needsSetup) WarningAmber else SuccessMint)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (needsSetup) {
                            "${activeProvider?.name ?: "Built-in Gemini"} needs setup • Tap to add API key"
                        } else {
                            "${activeProvider?.name ?: "Built-in Gemini"} • $vibeSummary"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Quick Prompt Cards Grid
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                prompts.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (icon, title, prompt) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 90.dp)
                                    .clickable { onQuickPrompt(prompt) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenImageStudio)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Try Image Studio — Generate or edit AI images",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (recentConversations.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "RECENT CHATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                    )
                    recentConversations.forEach { convo ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectConversation(convo.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = convo.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: MessageEntity,
    voiceState: VoiceUiState,
    showRegenerateContinue: Boolean,
    showResponseActions: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSpeakToggle: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onSaveMemory: () -> Unit,
    onSendActionPrompt: (String) -> Unit,
    onRequestSaveAsNote: () -> Unit,
    onRequestSaveAsTask: () -> Unit,
    onToast: (String) -> Unit
) {
    val isUser = message.role == MessageRole.USER.raw
    val webSources = remember(message.webSourcesJson) { WebSource.listFromJson(message.webSourcesJson) }
    val uriHandler = LocalUriHandler.current
    val bubbleStyle = LocalChatBubbleStyle.current
    val tokens = LocalGalaxyTokens.current

    val userShape = when (bubbleStyle) {
        ChatBubbleStyle.GLASS -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
        ChatBubbleStyle.ELEVATED -> RoundedCornerShape(16.dp)
        ChatBubbleStyle.COMPACT -> RoundedCornerShape(12.dp)
    }
    val assistantShape = when (bubbleStyle) {
        ChatBubbleStyle.GLASS -> RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        ChatBubbleStyle.ELEVATED -> RoundedCornerShape(16.dp)
        ChatBubbleStyle.COMPACT -> RoundedCornerShape(12.dp)
    }
    val bubblePadding = if (bubbleStyle == ChatBubbleStyle.COMPACT) 10.dp else 14.dp
    val userElevation = if (bubbleStyle == ChatBubbleStyle.ELEVATED) 4.dp else 0.dp
    val assistantElevation = if (bubbleStyle == ChatBubbleStyle.ELEVATED) 3.dp else 0.dp

    if (isUser) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                color = when (bubbleStyle) {
                    ChatBubbleStyle.GLASS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (tokens.isLight) 0.9f else 0.78f)
                    ChatBubbleStyle.ELEVATED -> MaterialTheme.colorScheme.primaryContainer
                    ChatBubbleStyle.COMPACT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                },
                shape = userShape,
                tonalElevation = userElevation,
                shadowElevation = userElevation,
                border = if (bubbleStyle == ChatBubbleStyle.COMPACT) null else androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            tokens.primary.copy(alpha = if (bubbleStyle == ChatBubbleStyle.GLASS) 0.65f else 0.35f),
                            tokens.secondary.copy(alpha = if (bubbleStyle == ChatBubbleStyle.GLASS) 0.45f else 0.25f)
                        )
                    )
                ),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(modifier = Modifier.padding(bubblePadding)) {
                    if (message.attachmentType == AttachmentType.IMAGE.raw && message.attachmentLocalPath.isNotBlank()) {
                        AsyncImage(
                            model = File(message.attachmentLocalPath),
                            contentDescription = message.attachmentName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                    } else if (message.attachmentName.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (message.attachmentType == AttachmentType.PDF.raw)
                                        Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = message.attachmentName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onCopy) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy prompt",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onSaveMemory) {
                    Icon(
                        Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save to Memory Vault",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    } else {
        val isSpeakingThis = voiceState.speakingMessageId == message.id &&
            voiceState.ttsStatus != SpeechPlaybackStatus.IDLE
        val isPlayingThis = voiceState.speakingMessageId == message.id &&
            voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            AyAiOrb(
                size = 30.dp,
                state = when {
                    message.isError -> OrbState.ERROR
                    isPlayingThis -> OrbState.SPEAKING
                    else -> OrbState.IDLE
                },
                showMonogram = false,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = when {
                        message.isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        bubbleStyle == ChatBubbleStyle.GLASS -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                        bubbleStyle == ChatBubbleStyle.ELEVATED -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = assistantShape,
                    tonalElevation = assistantElevation,
                    shadowElevation = assistantElevation,
                    border = if (bubbleStyle == ChatBubbleStyle.COMPACT && !message.isError) null else androidx.compose.foundation.BorderStroke(
                        1.dp,
                        when {
                            message.isError -> Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                )
                            )
                            bubbleStyle == ChatBubbleStyle.GLASS -> tokens.borderBrush()
                            else -> Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.outlineVariant,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            )
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(bubblePadding)) {
                        if (message.usedWebSearch && webSources.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = CircleShape,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Web Grounded • ${webSources.size} sources",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        RichMessageBody(
                            text = message.text,
                            textColor = if (message.isError) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSurface,
                            onCopyToast = onToast
                        )

                        if (webSources.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(webSources) { src ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .widthIn(max = 220.dp)
                                            .clickable {
                                                try {
                                                    uriHandler.openUri(src.url)
                                                } catch (_: Exception) {
                                                    onToast("Unable to open source link")
                                                }
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = src.domain,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = "Open source link",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = src.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (message.isError && showRegenerateContinue) {
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = onRegenerate,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("retry_error_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Retry request",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (message.modelUsed.isNotBlank() && !message.isError) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = message.modelUsed,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // Assistant Action Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy response",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!message.isError) {
                        IconButton(onClick = onShare) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = "Share response",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onSpeakToggle) {
                            Icon(
                                imageVector = when {
                                    isPlayingThis -> Icons.Rounded.Pause
                                    isSpeakingThis -> Icons.Rounded.PlayArrow
                                    else -> Icons.Rounded.VolumeUp
                                },
                                contentDescription = if (isPlayingThis) "Pause speech" else "Read aloud",
                                tint = if (isSpeakingThis) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (isSpeakingThis) {
                            IconButton(onClick = onStopSpeaking) {
                                Icon(
                                    Icons.Rounded.Stop,
                                    contentDescription = "Stop speech",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (showRegenerateContinue) {
                        IconButton(onClick = onRegenerate) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Regenerate response",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!message.isError) {
                            IconButton(onClick = onContinue) {
                                Icon(
                                    Icons.Rounded.FastForward,
                                    contentDescription = "Continue response",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Smart Response Actions
                if (showResponseActions) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.UnfoldMore,
                                label = "Explain More",
                                tintColor = ElectricBlue,
                                onClick = {
                                    onSendActionPrompt("Explain your previous answer in more detail with clear examples.")
                                }
                            )
                        }
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.ShortText,
                                label = "Make Shorter",
                                tintColor = SkyBlue,
                                onClick = {
                                    onSendActionPrompt("Summarize your previous answer concisely in a few bullet points.")
                                }
                            )
                        }
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.AutoFixHigh,
                                label = "Simplify",
                                tintColor = GalaxyTeal,
                                onClick = {
                                    onSendActionPrompt("Explain your previous answer in very simple, beginner-friendly language.")
                                }
                            )
                        }
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.Translate,
                                label = "Translate",
                                tintColor = RoyalPurple,
                                onClick = {
                                    onSendActionPrompt("Translate your previous answer into Hindi (Devanagari) and simple English.")
                                }
                            )
                        }
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.NoteAdd,
                                label = "Save Note",
                                tintColor = GalaxyLavender,
                                onClick = onRequestSaveAsNote
                            )
                        }
                        item {
                            ResponseActionChip(
                                icon = Icons.Rounded.AddTask,
                                label = "Save Task",
                                tintColor = GalaxyMint,
                                onClick = onRequestSaveAsTask
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponseActionChip(
    icon: ImageVector,
    label: String,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val isLight = LocalGalaxyTokens.current.isLight
    val effectiveTint = if (isLight && tintColor == GalaxyLavender) RoyalPurple else tintColor
    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = effectiveTint
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = effectiveTint.copy(alpha = if (isLight) 0.10f else 0.12f),
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            effectiveTint.copy(alpha = 0.35f)
        )
    )
}

private fun deriveQuickTitle(text: String, fallback: String): String {
    val firstLine = text.lineSequence()
        .map { it.replace(Regex("[#*_>`]"), "").trim() }
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
    return when {
        firstLine.length > 48 -> firstLine.take(48).trimEnd() + "…"
        firstLine.isNotBlank() -> firstLine
        else -> fallback
    }
}

@Composable
private fun StreamingAssistantBubble(
    streamingText: String,
    isSearchingWeb: Boolean,
    modelName: String,
    webSources: List<WebSource>,
    onToast: (String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AyAiOrb(size = 30.dp, state = OrbState.THINKING, showMonogram = false, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.width(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (isSearchingWeb) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Searching the web…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (streamingText.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Thinking with ${modelName.ifBlank { "AY AI" }}…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    if (webSources.isNotEmpty()) {
                        Text(
                            text = "Using ${webSources.size} live web sources",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    RichMessageBody(text = streamingText, onCopyToast = onToast)
                    Spacer(Modifier.height(8.dp))
                    GalaxyLoadingBar(height = 3.dp)
                }
            }
        }
    }
}

@Composable
private fun ChatComposerBar(
    text: String,
    activeMode: AssistantMode,
    pendingAttachment: PreparedAttachment?,
    isLoadingAttachment: Boolean,
    isGenerating: Boolean,
    isListening: Boolean,
    webSearchEnabled: Boolean,
    webSearchReady: Boolean,
    onSelectMode: (AssistantMode) -> Unit,
    onTextChange: (String) -> Unit,
    onAttachClick: () -> Unit,
    onClearAttachment: () -> Unit,
    onToggleWebSearch: () -> Unit,
    onVoiceClick: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (isLoadingAttachment) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Loading attachment…", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (pendingAttachment != null) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pendingAttachment.type == AttachmentType.IMAGE) {
                        AsyncImage(
                            model = File(pendingAttachment.localPath),
                            contentDescription = "Attached image preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = if (pendingAttachment.type == AttachmentType.PDF)
                                Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = pendingAttachment.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearAttachment) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // AI Mode + Web search quick pills
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AssistantMode.entries, key = { it.id }) { mode ->
                    FilterChip(
                        selected = activeMode == mode,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = "${mode.badgeEmoji} ${mode.shortLabel}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("mode_chip_${mode.id}")
                    )
                }
                item(key = "web_search_chip") {
                    FilterChip(
                        selected = webSearchEnabled,
                        onClick = onToggleWebSearch,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = null,
                                tint = when {
                                    webSearchEnabled && webSearchReady -> MaterialTheme.colorScheme.primary
                                    webSearchEnabled -> WarningAmber
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = when {
                                    webSearchEnabled && webSearchReady -> "Web ON"
                                    webSearchEnabled -> "Web (Key)"
                                    else -> "Web"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("web_search_toggle")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onAttachClick,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("attach_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Attach image or document")
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            AiPersonalityEngine.buildDefaultGreetingPromptHint(activeMode),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input")
                )

                IconButton(
                    onClick = onVoiceClick,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isListening) SuccessMint.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isListening) SuccessMint else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("voice_input_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Stop voice input" else "Voice input"
                    )
                }

                val canSend = text.isNotBlank() || pendingAttachment != null
                val tokens = LocalGalaxyTokens.current
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isGenerating -> Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error)
                                )
                                canSend -> Brush.linearGradient(tokens.heroGradient)
                                else -> Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            }
                        )
                        .clickable(enabled = isGenerating || canSend) {
                            if (isGenerating) onStop() else onSend()
                        }
                        .testTag(if (isGenerating) "stop_button" else "send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGenerating) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (isGenerating) "Stop generating" else "Send message",
                        tint = when {
                            isGenerating -> MaterialTheme.colorScheme.onError
                            canSend -> Color.White
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText("AY AI Assistant", text))
}

private fun shareMessageText(context: Context, text: String, onToast: (String) -> Unit) {
    try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share AY AI response")
        context.startActivity(chooser)
    } catch (_: Exception) {
        onToast("Unable to open share sheet.")
    }
}
