package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppAccentColor
import com.example.core.AppFontScale
import com.example.core.AppThemeMode
import com.example.core.AppUiLanguage
import com.example.core.AssistantLanguage
import com.example.core.AssistantTone
import com.example.core.ChatBubbleStyle
import com.example.core.LocalAppStrings
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.WebSearchProvider
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceSlot
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.AyBrandLogo
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.accentSwatchColor
import com.example.ui.theme.galaxyTokensFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onUpdateTheme: (AppThemeMode) -> Unit,
    onUpdateAccentColor: (AppAccentColor) -> Unit,
    onUpdateFontScale: (AppFontScale) -> Unit,
    onUpdateChatStyle: (ChatBubbleStyle) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleLowDataMode: (Boolean) -> Unit,
    onUpdateUiLanguage: (AppUiLanguage) -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onUpdateTone: (AssistantTone) -> Unit,
    onUpdatePersonalityStyle: (PersonalityStyle) -> Unit,
    onUpdateResponseLength: (ResponseLength) -> Unit,
    onToggleFunnyMode: (Boolean) -> Unit,
    onToggleEmojiMode: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleVoiceEnabled: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onUpdateVoiceSlotMapping: (VoiceSlot, String) -> Unit,
    onTestVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRefreshVoices: () -> Unit,
    onOpenDeviceTtsSettings: () -> Unit,
    onUpdateTtsRate: (Float) -> Unit,
    onUpdateTtsPitch: (Float) -> Unit,
    onUpdateTtsVolume: (Float) -> Unit,
    @Suppress("UNUSED_PARAMETER") onUpdateTtsVoice: (String) -> Unit,
    onSaveWebSearch: (WebSearchProvider, String?, String) -> Unit,
    onClearAllData: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    var searchProvider by remember(settings.webSearchProvider) { mutableStateOf(settings.webSearchProvider) }
    var searchApiKey by remember { mutableStateOf("") }
    var searchCx by remember(settings.webSearchCx) { mutableStateOf(settings.webSearchCx) }
    var showSearchKey by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }

    var showAdvancedAppearance by remember { mutableStateOf(false) }
    var showAdvancedVoice by remember { mutableStateOf(false) }
    var showAdvancedAi by remember { mutableStateOf(false) }

    AyBrandGradientBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        if (showMenuButton) {
                            IconButton(onClick = onOpenMenu) {
                                Icon(Icons.Rounded.Menu, contentDescription = strings.openMenu)
                            }
                        }
                    },
                    title = { Text(strings.settingsTitle, fontWeight = FontWeight.SemiBold) }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 0. APP LANGUAGE (interface localization — separate from AI response language)
                item {
                    SettingsCard(
                        title = strings.appLanguageTitle,
                        subtitle = strings.appLanguageSubtitle,
                        accentColor = SkyBlue,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppUiLanguage.entries, key = { it.id }) { lang ->
                                FilterChip(
                                    selected = settings.uiLanguage == lang,
                                    onClick = { onUpdateUiLanguage(lang) },
                                    label = { Text(lang.nativeLabel) },
                                    modifier = Modifier.testTag("app_language_chip_${lang.id}")
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.appLanguageNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. APPEARANCE
                item {
                    SettingsCard(
                        title = strings.appearanceTitle,
                        subtitle = strings.appearanceSubtitle,
                        accentColor = ElectricBlue,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        Text("Theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AppThemeMode.entries, key = { it.id }) { mode ->
                                ThemePresetPreviewCard(
                                    mode = mode,
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateTheme(mode) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        SimpleSwitchRow(
                            title = "Reminder notifications",
                            description = "Get notified about saved tasks and study reminders.",
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifications
                        )
                        ExpandToggleRow(
                            label = if (showAdvancedAppearance) "Hide more look options" else "More look options",
                            expanded = showAdvancedAppearance,
                            onClick = { showAdvancedAppearance = !showAdvancedAppearance }
                        )
                        AnimatedVisibility(visible = showAdvancedAppearance) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Accent color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AppAccentColor.entries, key = { it.id }) { accent ->
                                        val dotColor = accentSwatchColor(accent)
                                        FilterChip(
                                            selected = settings.accentColor == accent,
                                            onClick = { onUpdateAccentColor(accent) },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            },
                                            label = { Text(accent.label) }
                                        )
                                    }
                                }
                                Text("Text size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AppFontScale.entries) { scale ->
                                        FilterChip(
                                            selected = settings.fontScale == scale,
                                            onClick = { onUpdateFontScale(scale) },
                                            label = { Text(scale.label) }
                                        )
                                    }
                                }
                                Text("Chat bubble style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ChatBubbleStyle.entries) { style ->
                                        FilterChip(
                                            selected = settings.chatBubbleStyle == style,
                                            onClick = { onUpdateChatStyle(style) },
                                            label = { Text(style.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. VOICE
                item {
                    SettingsCard(
                        title = strings.voiceSectionTitle,
                        subtitle = strings.voiceSectionSubtitle,
                        accentColor = GalaxyCyan,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        SimpleSwitchRow(
                            title = strings.voiceRepliesOnOff,
                            description = strings.voiceRepliesDesc,
                            checked = settings.voiceEnabled,
                            testTag = "voice_enabled_switch",
                            onCheckedChange = onToggleVoiceEnabled
                        )
                        Spacer(Modifier.height(8.dp))
                        SimpleSwitchRow(
                            title = strings.autoSpeakReplies,
                            description = strings.autoSpeakDesc,
                            checked = settings.autoSpeakEnabled,
                            enabled = settings.voiceEnabled,
                            testTag = "auto_speak_switch",
                            onCheckedChange = onToggleAutoSpeak
                        )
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
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("voice_gender_chip_${g.id}")
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.voiceGenderNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            strings.responseLanguageTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AssistantLanguage.entries, key = { it.id }) { lang ->
                                val label = when (lang) {
                                    AssistantLanguage.AUTO -> strings.respLangAuto
                                    AssistantLanguage.ENGLISH -> strings.respLangEnglish
                                    AssistantLanguage.HINDI -> strings.respLangHindi
                                    AssistantLanguage.HINGLISH -> strings.respLangHinglish
                                }
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onUpdateLanguage(lang) },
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
                                modifier = Modifier.weight(1f).testTag("voice_preview_button")
                            ) { Text(strings.voicePreview, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            OutlinedButton(
                                onClick = onStopSpeaking,
                                modifier = Modifier.weight(0.85f).testTag("stop_speaking_button")
                            ) { Text(strings.stopSpeaking, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }

                        if (!voiceState.voiceError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = voiceState.voiceError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (voiceState.voiceFallbackNotice.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = voiceState.voiceFallbackNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                        }

                        ExpandToggleRow(
                            label = if (showAdvancedVoice) strings.hideAdvancedVoiceSettings else strings.advancedVoiceSettings,
                            expanded = showAdvancedVoice,
                            onClick = { showAdvancedVoice = !showAdvancedVoice }
                        )
                        AnimatedVisibility(visible = showAdvancedVoice) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Current locked-gender status across all three response languages
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "Active Voices (${settings.voiceGender.label})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text("English: ${voiceState.activeEnglishVoiceSummary}", style = MaterialTheme.typography.bodySmall)
                                        Text("Hindi: ${voiceState.activeHindiVoiceSummary}", style = MaterialTheme.typography.bodySmall)
                                        Text("Hinglish: ${voiceState.activeHinglishVoiceSummary}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Voice pitch", style = MaterialTheme.typography.bodyMedium)
                                    Text(String.format("%.2fx", settings.ttsPitch), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = settings.ttsPitch, onValueChange = onUpdateTtsPitch, valueRange = 0.6f..1.5f)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Voice volume", style = MaterialTheme.typography.bodyMedium)
                                    Text("${(settings.ttsVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = settings.ttsVolume, onValueChange = onUpdateTtsVolume, valueRange = 0.1f..1.0f)

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    strings.voiceMappingTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    strings.voiceMappingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                VoiceSlot.entries.forEach { slot ->
                                    val eligibleVoices = remember(voiceState.availableVoices, slot) {
                                        voiceState.availableVoices.filter { v ->
                                            val langOk = when (slot.langKey) {
                                                "hi" -> v.languageKey == "hi"
                                                "en" -> v.languageKey == "en"
                                                else -> v.languageKey == "hi" || v.languageKey == "en"
                                            }
                                            val genderOk = v.detectedGender == slot.genderKey || v.detectedGender == "unknown"
                                            langOk && genderOk
                                        }
                                    }
                                    var expanded by remember(slot.key) { mutableStateOf(false) }
                                    val savedName = settings.voiceSlotMappings[slot.key].orEmpty()
                                    val currentLabel = eligibleVoices
                                        .firstOrNull { it.name == savedName }
                                        ?.displayLabel ?: "Auto (matching ${slot.genderKey} voice)"

                                    ExposedDropdownMenuBox(
                                        expanded = expanded,
                                        onExpandedChange = { expanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = currentLabel,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(slot.label) },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Auto (matching ${slot.genderKey} voice)") },
                                                onClick = {
                                                    onUpdateVoiceSlotMapping(slot, "")
                                                    expanded = false
                                                }
                                            )
                                            if (eligibleVoices.isEmpty()) {
                                                DropdownMenuItem(
                                                    text = { Text("No ${slot.genderKey} voice installed") },
                                                    onClick = { expanded = false },
                                                    enabled = false
                                                )
                                            }
                                            eligibleVoices.forEach { v ->
                                                DropdownMenuItem(
                                                    text = { Text(v.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                    onClick = {
                                                        onUpdateVoiceSlotMapping(slot, v.name)
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onRefreshVoices, modifier = Modifier.weight(1f)) {
                                        Text(strings.refreshVoices, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(onClick = onOpenDeviceTtsSettings, modifier = Modifier.weight(1f)) {
                                        Text(strings.installVoices, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. AI MODELS AND API
                item {
                    SettingsCard(
                        title = strings.aiModelsSectionTitle,
                        subtitle = strings.aiModelsSectionSubtitle,
                        accentColor = RoyalPurple,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        SettingsLinkRow(
                            title = "Manage AI Models & API Keys",
                            description = "Switch between built-in Gemini or your own API key.",
                            onClick = onOpenApiProviders
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                        Text(strings.responseLanguageTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AssistantLanguage.entries) { lang ->
                                val label = when (lang) {
                                    AssistantLanguage.AUTO -> strings.respLangAuto
                                    AssistantLanguage.ENGLISH -> strings.respLangEnglish
                                    AssistantLanguage.HINDI -> strings.respLangHindi
                                    AssistantLanguage.HINGLISH -> strings.respLangHinglish
                                }
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onUpdateLanguage(lang) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Reply length", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ResponseLength.entries) { len ->
                                FilterChip(
                                    selected = settings.responseLength == len,
                                    onClick = { onUpdateResponseLength(len) },
                                    label = { Text(len.label) }
                                )
                            }
                        }
                        ExpandToggleRow(
                            label = if (showAdvancedAi) "Hide personality & web search" else "Personality & web search",
                            expanded = showAdvancedAi,
                            onClick = { showAdvancedAi = !showAdvancedAi }
                        )
                        AnimatedVisibility(visible = showAdvancedAi) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SimpleSwitchRow(
                                    title = "Friendly humor",
                                    description = "Add light wit during casual chats (pauses for serious topics).",
                                    checked = settings.funnyModeEnabled,
                                    testTag = "funny_mode_switch",
                                    onCheckedChange = onToggleFunnyMode
                                )
                                SimpleSwitchRow(
                                    title = "Emojis in replies",
                                    description = "Include natural emojis where helpful.",
                                    checked = settings.emojiModeEnabled,
                                    testTag = "emoji_mode_switch",
                                    onCheckedChange = onToggleEmojiMode
                                )
                                Text("Personality style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PersonalityStyle.entries) { style ->
                                        FilterChip(
                                            selected = settings.personalityStyle == style,
                                            onClick = { onUpdatePersonalityStyle(style) },
                                            label = { Text(style.label) }
                                        )
                                    }
                                }
                                Text("Explanation style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AssistantTone.entries) { tone ->
                                        FilterChip(
                                            selected = settings.tone == tone,
                                            onClick = { onUpdateTone(tone) },
                                            label = { Text(tone.label) }
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text("Optional Web Search API", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(WebSearchProvider.entries) { sp ->
                                        FilterChip(
                                            selected = searchProvider == sp,
                                            onClick = { searchProvider = sp },
                                            label = { Text(sp.label.substringBefore(" (")) }
                                        )
                                    }
                                }
                                if (searchProvider != WebSearchProvider.NONE) {
                                    OutlinedTextField(
                                        value = searchApiKey,
                                        onValueChange = { searchApiKey = it },
                                        label = { Text(if (settings.webSearchHasKey) "API Key (Saved)" else "Search API Key") },
                                        singleLine = true,
                                        visualTransformation = if (showSearchKey) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showSearchKey = !showSearchKey }) {
                                                Icon(
                                                    if (showSearchKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Toggle key visibility"
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (searchProvider.requiresCx) {
                                        OutlinedTextField(
                                            value = searchCx,
                                            onValueChange = { searchCx = it },
                                            label = { Text("Search Engine ID (CX)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        onSaveWebSearch(searchProvider, searchApiKey.takeIf { it.isNotBlank() }, searchCx)
                                        searchApiKey = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Web Search Settings") }
                            }
                        }
                    }
                }

                // 4. MEMORY
                item {
                    SettingsCard(
                        title = strings.memorySectionTitle,
                        subtitle = "Help the assistant remember helpful preferences.",
                        accentColor = SkyBlue,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        SimpleSwitchRow(
                            title = "Use saved memories",
                            description = "Reference your Memory notes for better replies.",
                            checked = settings.memoryEnabled,
                            testTag = "settings_memory_switch",
                            onCheckedChange = onToggleMemory
                        )
                    }
                }

                // 5. PRIVACY
                item {
                    SettingsCard(
                        title = strings.privacySectionTitle,
                        subtitle = "Your chats, notes, and API keys stay on this device.",
                        accentColor = GalaxyTeal,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        SimpleSwitchRow(
                            title = "Low-data mode",
                            description = "Send shorter context and pause live web search to save mobile data.",
                            checked = settings.lowDataMode,
                            testTag = "low_data_mode_switch",
                            onCheckedChange = onToggleLowDataMode
                        )
                        Spacer(Modifier.height(10.dp))
                        SettingsLinkRow(
                            title = "Privacy & Backup Center",
                            description = "View permissions, export backup, or manage stored files.",
                            onClick = onOpenPrivacyCenter
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { confirmWipe = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Erase All Local Data")
                        }
                    }
                }

                // 6. ABOUT
                item {
                    SettingsCard(
                        title = strings.aboutSectionTitle,
                        subtitle = "App information and help.",
                        accentColor = ElectricBlue,
                        modifier = Modifier.widthIn(max = 600.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAbout)
                                .padding(vertical = 4.dp)
                        ) {
                            AyBrandLogo(size = 42.dp, cornerRadius = 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AY AI Assistant", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Profile, Help & About",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open About",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Erase All Data?") },
            text = {
                Text("This permanently deletes all local chats, memories, saved files, custom API keys, and settings from this device.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmWipe = false
                        onClearAllData()
                    }
                ) { Text("Erase All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SimpleSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExpandToggleRow(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeAndRoadmapScreen(
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val activeNow = remember {
        listOf(
            "6 Personality Modes: Funny, Professional, Teacher, Coding, Creative & Simple (plus Smart Chat)",
            "Mood Detection & Emoji Intelligence (EN / HI / Hinglish)",
            "Multilingual Female (default) & Male Voice Engine with Hinglish language segment switching",
            "Offline Basic Mode & Life Manager: Tasks with Reminders, Notes, Scientific Calculator & Local Files",
            "Privacy Center with live Android permission status, data counters & one-tap deletion",
            "Clean Unicode math formatting (auto-cleans raw LaTeX)",
            "Smart comparison tables & dedicated copyable cards (emails, prompts, scripts)",
            "Built-in Gemini AI (via Firebase App Check) + BYO API providers",
            "Encrypted local API key storage (Android Keystore AES-GCM)",
            "Image understanding (Photo Picker), PDF & code document reading",
            "Syntax-highlighted code blocks with one-tap copy & share",
            "Local conversation history, search, pin, rename, clear history & cross-chat context",
            "Opt-in Memory Vault with automatic relevant retrieval & edit/delete control",
            "Optional Web Search integration (Tavily, Brave, Google CSE)",
            "Image Studio (requires compatible image model & plan)"
        )
    }

    val futureRoadmap = remember {
        listOf(
            "Optional user accounts & encrypted multi-device cloud sync",
            "On-device offline small language model execution",
            "Additional AI provider templates & voice packs",
            "Expanded office document parsers (.docx / .xlsx)",
            "Optional Pro subscription tier — never activated automatically"
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (showMenuButton) {
                        IconButton(onClick = onOpenMenu) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                        }
                    }
                },
                title = { Text("Free & Future Roadmap") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsCard(title = "Free & Active Today") {
                    activeNow.forEach { line ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SuccessMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                SettingsCard(title = "Planned Future Capabilities") {
                    Surface(
                        color = WarningAmber.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            "NOT YET IMPLEMENTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    futureRoadmap.forEach { line ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePresetPreviewCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val preview = galaxyTokensFor(mode)
    val shape = RoundedCornerShape(16.dp)
    val titleColor = if (preview.isLight) Color(0xFF0E1430) else Color(0xFFF4F7FF)
    val subColor = if (preview.isLight) Color(0xFF4A567E) else Color(0xFFA9B8DD)

    Box(
        modifier = Modifier
            .width(156.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = preview.glowPrimary.copy(alpha = 0.5f),
                        spotColor = preview.glowSecondary.copy(alpha = 0.5f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(preview.canvasTop, preview.canvasMid, preview.canvasBottom)
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                brush = if (selected) {
                    Brush.linearGradient(preview.heroGradient)
                } else {
                    Brush.linearGradient(listOf(preview.outline.copy(alpha = 0.6f), preview.outlineSoft.copy(alpha = 0.4f)))
                },
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("theme_preset_${mode.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            // Mini UI preview bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(preview.heroGradient))
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected theme",
                        tint = preview.primary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(preview.secondary.copy(alpha = 0.7f))
                    )
                }
            }
            // Mini chat bubble preview
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(preview.surfaceHigh)
                    .border(0.6.dp, preview.outline.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .fillMaxWidth(0.56f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.linearGradient(preview.heroGradient.take(2)))
            )
            // Swatch strip
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                preview.previewSwatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(0.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String? = null,
    accentColor: Color = LocalGalaxyTokens.current.primary,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    GlassCard(
        cornerRadius = 18.dp,
        accentColorOverride = accentColor.copy(alpha = 0.55f),
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(if (subtitle != null) 30.dp else 18.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(accentColor, LocalGalaxyTokens.current.secondary)
                        )
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}
