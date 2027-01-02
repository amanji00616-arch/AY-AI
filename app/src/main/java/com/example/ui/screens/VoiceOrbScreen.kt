package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.AssistantLanguage
import com.example.core.ConnectionStatus
import com.example.core.LocalAppStrings
import com.example.data.local.MessageEntity
import com.example.data.voice.SpeechPlaybackStatus
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceUiState
import com.example.data.voice.buildRecognizerIntent
import com.example.ui.LiveVoicePhase
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyAiOrb
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.OrbState
import com.example.ui.components.RichMessageBody
import com.example.ui.components.orbStatusMeta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold

/**
 * Dedicated, distraction-free Live Voice conversation screen, cleanly separated from text chat.
 * Displays one minimal animated AI visual, live transcript & AI reply, language picker,
 * Microphone / Stop / Speaker On-Off controls, and Exit-to-Chat action.
 * Advanced voice settings remain hidden until the user taps "Voice options".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceOrbScreen(
    orbState: OrbState,
    liveVoicePhase: LiveVoicePhase,
    liveVoiceSpeakerOn: Boolean,
    liveVoiceNotice: String,
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    connectionStatus: ConnectionStatus,
    streamingText: String,
    lastUserMessage: MessageEntity?,
    lastAssistantMessage: MessageEntity?,
    @Suppress("UNUSED_PARAMETER") activeProviderLabel: String,
    @Suppress("UNUSED_PARAMETER") showMenuButton: Boolean,
    @Suppress("UNUSED_PARAMETER") onOpenMenu: () -> Unit,
    onEnterLiveVoice: () -> Unit,
    onExitLiveVoice: () -> Unit,
    onPauseLiveVoiceOnBackground: () -> Unit,
    onBack: () -> Unit,
    onStartVoiceAndSend: () -> Boolean,
    onFinishVoiceListening: () -> Unit,
    onExternalSpeechMatches: (List<String>?) -> Unit,
    onStopAll: () -> Unit,
    onToggleLiveVoiceSpeaker: () -> Unit,
    onToggleContinuousLiveVoice: (Boolean) -> Unit,
    onToggleSpeakLast: () -> Unit,
    onClearError: () -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onToggleVoiceEnabled: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onUpdateTtsRate: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onUpdateTtsVoice: (String) -> Unit,
    onOpenChat: () -> Unit,
    onToast: (String) -> Unit
) {
    val handleExit: () -> Unit = {
        onExitLiveVoice()
        onBack()
    }
    val handleExitToChat: () -> Unit = {
        onExitLiveVoice()
        onOpenChat()
    }
    BackHandler { handleExit() }

    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current

    // Keep screen awake during hands-free voice chat and clean up mic/TTS on exit or backgrounding.
    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }
    DisposableEffect(lifecycleOwner) {
        onEnterLiveVoice()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onPauseLiveVoiceOnBackground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onExitLiveVoice()
        }
    }

    var showAdvancedVoice by remember { mutableStateOf(false) }
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    // System RecognizerIntent fallback when embedded SpeechRecognizer is unavailable
    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            onExternalSpeechMatches(matches)
        }
    }

    val launchVoiceNow = {
        val startedEmbedded = onStartVoiceAndSend()
        if (!startedEmbedded) {
            if (voiceState.systemRecognizerAvailable) {
                try {
                    fallbackSpeechLauncher.launch(
                        buildRecognizerIntent(
                            languageTag = settings.language.speechTag,
                            callingPackage = context.packageName,
                            enableAutoDetect = settings.language == AssistantLanguage.AUTO
                        )
                    )
                } catch (_: Exception) {
                    onToast(strings.speechRecognitionUnavailable)
                }
            } else {
                onToast(strings.speechRecognitionUnavailable)
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoiceNow()
        else onToast(strings.micPermissionDenied)
    }

    val triggerMic = {
        when {
            voiceState.isListening -> onFinishVoiceListening()
            else -> {
                onClearError()
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) launchVoiceNow()
                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val (statusLabel, _, rawColor) = orbStatusMeta(
        orbState = orbState,
        isSearchingWeb = isSearchingWeb,
        isFinalizingSpeech = voiceState.isFinalizingSpeech,
        sttError = voiceState.sttError,
        lastAssistantIsError = lastAssistantMessage?.isError == true
    )

    val statusColor = when (liveVoicePhase) {
        LiveVoicePhase.LISTENING -> GalaxyMint
        LiveVoicePhase.AI_SPEAKING -> GalaxyCyan
        LiveVoicePhase.PROCESSING -> RoyalPurple
        LiveVoicePhase.ERROR -> ErrorCoral
        LiveVoicePhase.OFFLINE -> SoftGold
        LiveVoicePhase.READY_NEXT -> SkyBlue
    }.let { if (orbState == OrbState.IDLE && liveVoicePhase == LiveVoicePhase.READY_NEXT) rawColor else it }

    val speakerOn = settings.voiceEnabled && (liveVoiceSpeakerOn || voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING)

    // Real conversation transcript & AI response — never simulated
    val liveYouSaid = when {
        voiceState.isListening && voiceState.partialTranscript.isNotBlank() -> voiceState.partialTranscript
        voiceState.isFinalizingSpeech && voiceState.partialTranscript.isNotBlank() -> voiceState.partialTranscript
        voiceState.lastFinalTranscript.isNotBlank() -> voiceState.lastFinalTranscript
        lastUserMessage != null && lastUserMessage.text.isNotBlank() -> lastUserMessage.text
        else -> ""
    }

    val liveAyReply = when {
        isGenerating && streamingText.isNotBlank() -> streamingText
        lastAssistantMessage != null && lastAssistantMessage.text.isNotBlank() -> lastAssistantMessage.text
        else -> ""
    }

    val transcriptScroll = rememberScrollState()
    LaunchedEffect(liveYouSaid, liveAyReply, voiceState.sttError, voiceState.isListening, isGenerating) {
        if (transcriptScroll.maxValue > 0) {
            transcriptScroll.animateScrollTo(transcriptScroll.maxValue)
        }
    }

    AyBrandGradientBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(
                            onClick = handleExitToChat,
                            modifier = Modifier.testTag("live_voice_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Exit Live Voice and return to chat"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = strings.liveVoiceTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    },
                    actions = {
                        ConnectionStatusPill(
                            status = connectionStatus,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(8.dp))

                    // Minimal animated central AI visual (no text/letters)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(196.dp)
                            .clip(CircleShape)
                            .clickable(onClick = triggerMic)
                            .semantics {
                                contentDescription = if (voiceState.isListening) {
                                    "Listening. Tap to finish speaking."
                                } else {
                                    "Tap to talk to AY AI. Status: $statusLabel."
                                }
                            }
                            .testTag("interactive_ay_orb")
                    ) {
                        AyAiOrb(
                            size = 188.dp,
                            state = orbState,
                            showMonogram = true,
                            micLevel = voiceState.micLevel
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Real Live Voice phase label
                    Text(
                        text = when (liveVoicePhase) {
                            LiveVoicePhase.LISTENING -> "Listening"
                            LiveVoicePhase.PROCESSING -> if (isSearchingWeb) "Searching…" else "Processing"
                            LiveVoicePhase.AI_SPEAKING -> "AI Speaking"
                            LiveVoicePhase.OFFLINE -> "Offline"
                            LiveVoicePhase.ERROR -> "Connection error"
                            LiveVoicePhase.READY_NEXT -> "Ready for next message"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor.takeIf { liveVoicePhase != LiveVoicePhase.READY_NEXT } ?: MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (liveVoicePhase) {
                            LiveVoicePhase.LISTENING -> when {
                                voiceState.speechDetected -> "Speech detected — keep speaking naturally"
                                else -> "Microphone active — start speaking"
                            }
                            LiveVoicePhase.PROCESSING -> if (voiceState.isFinalizingSpeech) {
                                "Finalizing what you said…"
                            } else {
                                "Understanding and preparing your reply…"
                            }
                            LiveVoicePhase.AI_SPEAKING -> "Tap the orb or Stop to interrupt"
                            LiveVoicePhase.OFFLINE -> "Internet needed for cloud AI replies"
                            LiveVoicePhase.ERROR -> voiceState.sttError ?: liveVoiceNotice.ifBlank { "Tap Retry to reconnect" }
                            LiveVoicePhase.READY_NEXT -> liveVoiceNotice.ifBlank {
                                if (settings.continuousLiveVoiceEnabled) "Tap Talk to start a hands-free conversation"
                                else "Tap Talk when you're ready to speak"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Subtle real microphone input energy bar (only visible while actively listening)
                    if (voiceState.isListening) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .width(124.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            val activeFraction = voiceState.micLevel.coerceIn(0.06f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(activeFraction)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(listOf(ElectricBlue, GalaxyMint))
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Actual live conversation transcript & AI response card
                    GlassCard(
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                        accentColorOverride = if (orbState == OrbState.ERROR) ErrorCoral else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_status_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp, max = 280.dp)
                                .verticalScroll(transcriptScroll),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when (liveVoicePhase) {
                                    LiveVoicePhase.LISTENING -> "🎤 Listening..."
                                    LiveVoicePhase.PROCESSING -> if (voiceState.isFinalizingSpeech) "Processing your voice..." else "🧠 Processing..."
                                    LiveVoicePhase.AI_SPEAKING -> "🔊 AI Speaking..."
                                    LiveVoicePhase.ERROR -> "Connection error"
                                    LiveVoicePhase.OFFLINE -> "Offline"
                                    LiveVoicePhase.READY_NEXT -> "Ready for next message"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = when (liveVoicePhase) {
                                    LiveVoicePhase.ERROR -> ErrorCoral
                                    LiveVoicePhase.OFFLINE -> SoftGold
                                    LiveVoicePhase.LISTENING -> GalaxyMint
                                    LiveVoicePhase.AI_SPEAKING -> GalaxyCyan
                                    LiveVoicePhase.PROCESSING -> RoyalPurple
                                    LiveVoicePhase.READY_NEXT -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            if (liveYouSaid.isNotBlank() || voiceState.isListening) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "📝 You said:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = liveYouSaid.ifBlank { "Go ahead, I’m listening…" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (isGenerating || liveAyReply.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "🤖 AY AI:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = RoyalPurple
                                    )
                                    if (isGenerating && streamingText.isBlank()) {
                                        Text(
                                            text = "Preparing your reply…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        RichMessageBody(
                                            text = liveAyReply,
                                            textColor = MaterialTheme.colorScheme.onSurface,
                                            compact = true,
                                            onCopyToast = onToast
                                        )
                                    }
                                }
                            }

                            if (!voiceState.sttError.isNullOrBlank() || liveVoicePhase == LiveVoicePhase.ERROR) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ErrorCoral.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = "Voice error",
                                            tint = ErrorCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = voiceState.sttError ?: liveVoiceNotice.ifBlank { "Connection error while reaching AI." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = triggerMic,
                                            modifier = Modifier.testTag("voice_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Retry")
                                        }
                                    }
                                }
                            }

                            if (liveYouSaid.isBlank() && liveAyReply.isBlank() && !voiceState.isListening && !isGenerating && voiceState.sttError.isNullOrBlank()) {
                                Text(
                                    text = "Tap Talk and start speaking naturally.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Language picker: Auto, English, Hindi, Hinglish + honest service capability note
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(AssistantLanguage.entries, key = { it.id }) { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onUpdateLanguage(lang) },
                                label = {
                                    Text(
                                        when (lang) {
                                            AssistantLanguage.AUTO -> "Auto"
                                            AssistantLanguage.ENGLISH -> "English"
                                            AssistantLanguage.HINDI -> "हिंदी"
                                            AssistantLanguage.HINGLISH -> "Hinglish"
                                        }
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (settings.language) {
                            AssistantLanguage.AUTO -> if (voiceState.autoLangDetectRequested) {
                                "Uses en-IN with multi-language hint (depends on device speech service)."
                            } else {
                                "Uses en-IN recognition; pick हिंदी for pure Hindi speech."
                            }
                            AssistantLanguage.HINDI -> "Uses Hindi (hi-IN) recognition."
                            AssistantLanguage.ENGLISH -> "Uses English (en-US) recognition."
                            AssistantLanguage.HINGLISH -> "Uses en-IN (best-effort for mixed Hindi & English)."
                        } + if (voiceState.usingOnDeviceStt) " • On-device" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))

                    // Primary clean controls: Speaker On/Off, Microphone, Stop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveVoiceControlButton(
                            icon = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            label = if (speakerOn) "Speaker On" else "Speaker Off",
                            accent = if (speakerOn) GalaxyCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            isActive = speakerOn,
                            testTag = "orb_speaker_button",
                            onClick = {
                                if (!settings.voiceEnabled) {
                                    onToast("Voice output is turned OFF in Settings.")
                                } else {
                                    onToggleLiveVoiceSpeaker()
                                }
                            }
                        )

                        // Main Tap-to-Talk / Done / Interrupt Mic Button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = triggerMic,
                                enabled = !voiceState.isFinalizingSpeech,
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("orb_mic_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            brush = if (voiceState.isListening) {
                                                Brush.linearGradient(listOf(GalaxyMint, ElectricBlue))
                                            } else {
                                                Brush.linearGradient(listOf(ElectricBlue, RoyalPurple))
                                            },
                                            shape = CircleShape
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = when {
                                            voiceState.isListening -> "Finish speaking"
                                            voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING -> "Interrupt and speak"
                                            else -> "Tap to talk"
                                        },
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    voiceState.isListening -> "Done"
                                    voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING -> "Interrupt"
                                    else -> "Talk"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        val canStop = voiceState.isListening || voiceState.isFinalizingSpeech || isGenerating || voiceState.ttsStatus != SpeechPlaybackStatus.IDLE
                        LiveVoiceControlButton(
                            icon = Icons.Rounded.Stop,
                            label = "Stop",
                            accent = if (canStop) ErrorCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            isActive = canStop,
                            enabled = canStop,
                            testTag = "orb_stop_button",
                            onClick = onStopAll
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Clear button to exit Live Voice and return to normal text chat
                    Surface(
                        onClick = handleExitToChat,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("orb_chat_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(strings.backToChat, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Advanced voice options tucked away cleanly until requested
                    TextButton(
                        onClick = { showAdvancedVoice = !showAdvancedVoice },
                        modifier = Modifier.testTag("live_voice_options_toggle")
                    ) {
                        Text(
                            text = if (showAdvancedVoice) strings.hideVoiceOptions else strings.voiceOptions,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showAdvancedVoice) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedVoice) {
                        GlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Continuous conversation", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Automatically listen for your next turn after AI finishes speaking",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.continuousLiveVoiceEnabled,
                                    onCheckedChange = onToggleContinuousLiveVoice
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Auto-speak in text chat", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Also read replies aloud outside Live Voice mode",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.autoSpeakEnabled,
                                    onCheckedChange = onToggleAutoSpeak
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(strings.voiceRepliesOnOff, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        strings.voiceRepliesDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.voiceEnabled,
                                    onCheckedChange = onToggleVoiceEnabled
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(
                                strings.voiceGenderTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VoiceGender.entries, key = { it.id }) { g ->
                                    val label = when (g) {
                                        VoiceGender.MALE -> strings.genderMale
                                        VoiceGender.FEMALE -> strings.genderFemale
                                        VoiceGender.AUTO -> strings.genderDeviceDefault
                                    }
                                    FilterChip(
                                        selected = settings.voiceGender == g,
                                        onClick = { onUpdateVoiceGender(g) },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.speechSpeed, style = MaterialTheme.typography.bodyMedium)
                                Text(String.format("%.1fx", settings.ttsSpeechRate), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(value = settings.ttsSpeechRate, onValueChange = onUpdateTtsRate, valueRange = 0.6f..1.8f)

                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onTestVoice,
                                    enabled = settings.voiceEnabled && voiceState.ttsReady,
                                    modifier = Modifier.weight(1f)
                                ) { Text(strings.voicePreview, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                OutlinedButton(
                                    onClick = onStopSpeaking,
                                    modifier = Modifier.weight(0.85f)
                                ) { Text(strings.stopSpeaking, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }

                            if (!voiceState.voiceError.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = voiceState.voiceError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorCoral
                                )
                            } else if (voiceState.voiceFallbackNotice.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = voiceState.voiceFallbackNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftGold
                                )
                            }

                            if (voiceState.availableVoices.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                val selectedLabel = voiceState.availableVoices
                                    .firstOrNull { it.name == settings.ttsVoiceName }
                                    ?.displayLabel ?: "Best matching voice"
                                ExposedDropdownMenuBox(
                                    expanded = voiceMenuExpanded,
                                    onExpandedChange = { voiceMenuExpanded = it }
                                ) {
                                    OutlinedTextField(
                                        value = selectedLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Device voice") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceMenuExpanded)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = voiceMenuExpanded,
                                        onDismissRequest = { voiceMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Best matching voice") },
                                            onClick = {
                                                onUpdateTtsVoice("")
                                                voiceMenuExpanded = false
                                            }
                                        )
                                        voiceState.availableVoices.forEach { opt ->
                                            DropdownMenuItem(
                                                text = { Text(opt.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                onClick = {
                                                    onUpdateTtsVoice(opt.name)
                                                    voiceMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceControlButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    isActive: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = if (isActive && enabled) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .size(56.dp)
                .border(
                    width = 1.dp,
                    color = if (isActive && enabled) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape
                )
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}
