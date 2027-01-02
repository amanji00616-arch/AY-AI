package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AssistantLanguage
import com.example.core.LocalAppStrings
import com.example.data.local.MessageEntity
import com.example.data.voice.SpeechPlaybackStatus
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceUiState
import com.example.data.voice.buildRecognizerIntent
import com.example.ui.SettingsSnapshot
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold

fun orbStatusMeta(
    orbState: OrbState,
    isSearchingWeb: Boolean,
    isFinalizingSpeech: Boolean,
    sttError: String?,
    lastAssistantIsError: Boolean
): Triple<String, String, Color> = when (orbState) {
    OrbState.OFFLINE -> Triple(
        "OFFLINE",
        "Device is offline. Local notes, tasks & offline tools stay ready.",
        SoftGold
    )
    OrbState.LISTENING -> Triple(
        "LISTENING",
        "Listening… Speak clearly in English, Hindi, or Hinglish.",
        GalaxyMint
    )
    OrbState.THINKING, OrbState.GENERATING -> Triple(
        when {
            isFinalizingSpeech -> "PROCESSING VOICE"
            isSearchingWeb -> "SEARCHING WEB"
            else -> "THINKING"
        },
        if (isFinalizingSpeech) "Finalizing what you said…" else "AY AI is thinking…",
        RoyalPurple
    )
    OrbState.SPEAKING -> Triple(
        "SPEAKING",
        "AY AI is speaking aloud via device TTS.",
        GalaxyCyan
    )
    OrbState.ERROR -> Triple(
        "ERROR",
        sttError?.ifBlank { null }
            ?: if (lastAssistantIsError) "Last reply hit an API or connection error." else "Check microphone or API settings and retry.",
        ErrorCoral
    )
    OrbState.IDLE -> Triple(
        "READY",
        "Tap the AY Orb or Microphone to start speaking.",
        SkyBlue
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAssistantControlsPanel(
    orbState: OrbState,
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    streamingText: String,
    lastUserMessage: MessageEntity?,
    lastAssistantMessage: MessageEntity?,
    showExtendedSettings: Boolean,
    onStartVoiceAndSend: () -> Boolean,
    onFinishVoiceListening: () -> Unit,
    onExternalSpeechMatches: (List<String>?) -> Unit,
    onStopAll: () -> Unit,
    onToggleSpeakLast: () -> Unit,
    onClearError: () -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onUpdateTtsVoice: (String) -> Unit,
    onOpenChat: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGalaxyTokens.current
    val strings = LocalAppStrings.current
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    // System RecognizerIntent fallback for Android devices/WebViews without embedded SpeechRecognizer binding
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
                    fallbackSpeechLauncher.launch(buildRecognizerIntent(settings.language.speechTag))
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
        if (granted) {
            launchVoiceNow()
        } else {
            onToast(strings.micPermissionDenied)
        }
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

    val (statusLabel, _, rawStatusColor) = orbStatusMeta(
        orbState = orbState,
        isSearchingWeb = isSearchingWeb,
        isFinalizingSpeech = voiceState.isFinalizingSpeech,
        sttError = voiceState.sttError,
        lastAssistantIsError = lastAssistantMessage?.isError == true
    )
    val accent = if (tokens.isLight && (rawStatusColor == SkyBlue || rawStatusColor == GalaxyCyan || rawStatusColor == SoftGold)) {
        ElectricBlue
    } else rawStatusColor

    // Real conversation text — never fabricated or hardcoded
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

    val scrollState = rememberScrollState()
    LaunchedEffect(liveYouSaid, liveAyReply, voiceState.sttError, voiceState.isListening, isGenerating) {
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dynamic Live Conversation Voice Status Box
        GlassCard(
            cornerRadius = 20.dp,
            contentPadding = 14.dp,
            accentColorOverride = accent.copy(alpha = 0.68f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("voice_status_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = when {
                            voiceState.isListening -> "🎤 Listening..."
                            voiceState.isFinalizingSpeech -> "Processing your voice..."
                            isGenerating -> "🧠 AY AI is thinking..."
                            voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING -> "🔊 AY AI is speaking..."
                            orbState == OrbState.ERROR -> "ERROR — $statusLabel"
                            else -> "VOICE STATUS • $statusLabel"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (voiceState.isListening || isGenerating) {
                    Text(
                        text = if (voiceState.isListening) "Tap Mic to finish" else "Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp, max = 196.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // "You said" block — shows real partial or final transcript
                if (liveYouSaid.isNotBlank() || voiceState.isListening) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "📝 You said:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = liveYouSaid.ifBlank { "Listening… speak naturally in English, Hindi, or Hinglish." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // "AY AI" block — shows real thinking, streaming, or final AI reply
                if (isGenerating || liveAyReply.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoyalPurple.copy(alpha = if (tokens.isLight) 0.08f else 0.18f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "🤖 AY AI:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (tokens.isLight) RoyalPurple else GalaxyCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        if (isGenerating && streamingText.isBlank()) {
                            Text(
                                text = if (isSearchingWeb) "Searching the web for fresh context…" else "Preparing your response…",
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

                // Genuine error block with real Retry action
                if (!voiceState.sttError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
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
                                text = voiceState.sttError,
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

                // Clean idle guidance only when there is genuinely no transcript, reply, or error yet
                if (liveYouSaid.isBlank() && liveAyReply.isBlank() && !voiceState.isListening && !isGenerating && voiceState.sttError.isNullOrBlank()) {
                    Text(
                        text = if (orbState == OrbState.OFFLINE) {
                            "You are offline. Reconnect for AI replies, or open offline Notes, Tasks & Calculator anytime."
                        } else {
                            "Tap the microphone and start speaking."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Language selector chips: Auto, English, Hindi, Hinglish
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

        // Real 4 Primary Controls: Mic, Stop, Speaker, Chat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VoiceRoundButton(
                icon = Icons.Rounded.Mic,
                label = when {
                    voiceState.isListening -> "Done"
                    voiceState.isFinalizingSpeech -> "Wait…"
                    else -> "Mic"
                },
                accent = if (voiceState.isListening) GalaxyMint else ElectricBlue,
                isPrimary = true,
                enabled = !voiceState.isFinalizingSpeech,
                testTag = "orb_mic_button",
                onClick = triggerMic
            )

            VoiceRoundButton(
                icon = Icons.Rounded.Stop,
                label = "Stop",
                accent = NeonPink,
                enabled = voiceState.isListening || voiceState.isFinalizingSpeech || isGenerating || voiceState.ttsStatus != SpeechPlaybackStatus.IDLE,
                testTag = "orb_stop_button",
                onClick = onStopAll
            )

            VoiceRoundButton(
                icon = if (voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING) Icons.Rounded.Pause else Icons.Rounded.VolumeUp,
                label = if (voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING) "Pause" else "Speaker",
                accent = GalaxyTeal,
                enabled = settings.voiceEnabled && lastAssistantMessage != null,
                testTag = "orb_speaker_button",
                onClick = onToggleSpeakLast
            )

            VoiceRoundButton(
                icon = Icons.Rounded.ChatBubbleOutline,
                label = "Chat",
                accent = RoyalPurple,
                testTag = "orb_chat_button",
                onClick = onOpenChat
            )
        }

        // Auto Speak + Voice Gender + Voice Selection controls
        if (showExtendedSettings) {
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
                accentColorOverride = RoyalPurple.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Auto Speak Replies", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically read AY AI answers aloud via TTS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoSpeakEnabled,
                        onCheckedChange = onToggleAutoSpeak,
                        modifier = Modifier.testTag("orb_auto_speak_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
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

                if (voiceState.availableVoices.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    val selectedLabel = voiceState.availableVoices
                        .firstOrNull { it.name == settings.ttsVoiceName }
                        ?.displayLabel ?: "Best matching device voice"
                    ExposedDropdownMenuBox(
                        expanded = voiceMenuExpanded,
                        onExpandedChange = { voiceMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Voice Selection") },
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
                                text = { Text("Best matching device voice") },
                                onClick = {
                                    onUpdateTtsVoice("")
                                    voiceMenuExpanded = false
                                }
                            )
                            voiceState.availableVoices.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        onUpdateTtsVoice(option.name)
                                        voiceMenuExpanded = false
                                    }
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
private fun VoiceRoundButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalGalaxyTokens.current
    val circleSize = if (isPrimary) 64.dp else 52.dp
    val effectiveAccent = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(circleSize)
                .testTag(testTag)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isPrimary && enabled) {
                            Brush.linearGradient(listOf(ElectricBlue, RoyalPurple, NeonPink))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    effectiveAccent.copy(alpha = if (tokens.isLight) 0.14f else 0.24f),
                                    effectiveAccent.copy(alpha = if (tokens.isLight) 0.08f else 0.14f)
                                )
                            )
                        },
                        CircleShape
                    )
                    .border(
                        width = if (isPrimary) 1.5.dp else 1.dp,
                        color = if (isPrimary && enabled) Color.White.copy(alpha = 0.55f) else effectiveAccent.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isPrimary && enabled) Color.White else effectiveAccent,
                    modifier = Modifier.size(if (isPrimary) 28.dp else 23.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}
