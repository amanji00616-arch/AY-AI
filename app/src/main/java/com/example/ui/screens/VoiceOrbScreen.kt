package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AssistantLanguage
import com.example.core.ConnectionStatus
import com.example.data.local.MessageEntity
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyAiOrb
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.OrbState
import com.example.ui.components.VoiceAssistantControlsPanel
import com.example.ui.components.orbStatusMeta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceOrbScreen(
    orbState: OrbState,
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    connectionStatus: ConnectionStatus,
    streamingText: String,
    lastUserMessage: MessageEntity?,
    lastAssistantMessage: MessageEntity?,
    activeProviderLabel: String,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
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
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val tokens = LocalGalaxyTokens.current

    val (statusLabel, statusSubtext, rawColor) = orbStatusMeta(
        orbState = orbState,
        isSearchingWeb = isSearchingWeb,
        isFinalizingSpeech = voiceState.isFinalizingSpeech,
        sttError = voiceState.sttError,
        lastAssistantIsError = lastAssistantMessage?.isError == true
    )
    val effectiveStatusTint = if (tokens.isLight && (rawColor == SkyBlue || rawColor == GalaxyCyan || rawColor == SoftGold)) {
        ElectricBlue
    } else rawColor

    AyBrandGradientBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        if (showMenuButton) {
                            IconButton(
                                onClick = onOpenMenu,
                                modifier = Modifier.testTag("orb_menu_button")
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                            }
                        }
                    },
                    title = {
                        Column {
                            Text("AY Interactive Orb", style = MaterialTheme.typography.titleLarge)
                            Text(
                                activeProviderLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        AyAiOrb(
                            size = 28.dp,
                            state = orbState,
                            showMonogram = true,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        ConnectionStatusPill(status = connectionStatus, modifier = Modifier.padding(end = 8.dp))
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Live Orb Status Badge
                    Surface(
                        shape = CircleShape,
                        color = effectiveStatusTint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, effectiveStatusTint.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(effectiveStatusTint)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = effectiveStatusTint
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = statusSubtext,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    // Central 3D Futuristic Animated AY Orb (exact chrome "AY" center)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(236.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (voiceState.isListening) onFinishVoiceListening()
                            }
                            .semantics { contentDescription = "AY AI Interactive Orb, state $statusLabel" }
                            .testTag("interactive_ay_orb")
                    ) {
                        AyAiOrb(
                            size = 224.dp,
                            state = orbState,
                            showMonogram = true
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Shared live Voice Status box + controls + Auto Speak + Language + Voice Selection
                    VoiceAssistantControlsPanel(
                        orbState = orbState,
                        settings = settings,
                        voiceState = voiceState,
                        isGenerating = isGenerating,
                        isSearchingWeb = isSearchingWeb,
                        streamingText = streamingText,
                        lastUserMessage = lastUserMessage,
                        lastAssistantMessage = lastAssistantMessage,
                        showExtendedSettings = true,
                        onStartVoiceAndSend = onStartVoiceAndSend,
                        onFinishVoiceListening = onFinishVoiceListening,
                        onExternalSpeechMatches = onExternalSpeechMatches,
                        onStopAll = onStopAll,
                        onToggleSpeakLast = onToggleSpeakLast,
                        onClearError = onClearError,
                        onUpdateLanguage = onUpdateLanguage,
                        onToggleAutoSpeak = onToggleAutoSpeak,
                        onUpdateVoiceGender = onUpdateVoiceGender,
                        onUpdateTtsVoice = onUpdateTtsVoice,
                        onOpenChat = onOpenChat,
                        onToast = onToast
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        LegendDot("Idle", SkyBlue)
                        LegendDot("Listen", GalaxyMint)
                        LegendDot("Think", RoyalPurple)
                        LegendDot("Speak", GalaxyCyan)
                        LegendDot("Error", ErrorCoral)
                        LegendDot("Offline", SoftGold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
