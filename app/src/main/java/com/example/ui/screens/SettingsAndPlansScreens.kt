package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AppThemeMode
import com.example.core.AssistantLanguage
import com.example.core.AssistantTone
import com.example.core.PersonalityStyle
import com.example.core.ResponseLength
import com.example.core.WebSearchProvider
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsSnapshot,
    voiceState: VoiceUiState,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onUpdateTheme: (AppThemeMode) -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onUpdateTone: (AssistantTone) -> Unit,
    onUpdatePersonalityStyle: (PersonalityStyle) -> Unit,
    onUpdateResponseLength: (ResponseLength) -> Unit,
    onToggleFunnyMode: (Boolean) -> Unit,
    onToggleEmojiMode: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onToggleVoiceEnabled: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onTestVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenDeviceTtsSettings: () -> Unit,
    onUpdateTtsRate: (Float) -> Unit,
    onUpdateTtsVoice: (String) -> Unit,
    onSaveWebSearch: (WebSearchProvider, String?, String) -> Unit,
    onClearAllData: () -> Unit
) {
    BackHandler { onBack() }

    var searchProvider by remember(settings.webSearchProvider) { mutableStateOf(settings.webSearchProvider) }
    var searchApiKey by remember { mutableStateOf("") }
    var searchCx by remember(settings.webSearchCx) { mutableStateOf(settings.webSearchCx) }
    var showSearchKey by remember { mutableStateOf(false) }
    var voiceDropdownExpanded by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }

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
                title = { Text("Settings & Privacy") }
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
            // Theme Selector
            item {
                SettingsCard(title = "Appearance Theme") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppThemeMode.entries) { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            // AI Personality & Expressiveness
            item {
                SettingsCard(title = "AI Personality & Expressiveness") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Funny Mode 😂", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Natural jokes, witty reactions & playful energy (pauses automatically for serious topics)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.funnyModeEnabled,
                            onCheckedChange = onToggleFunnyMode,
                            modifier = Modifier.testTag("funny_mode_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Emoji Mode 🔥", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Context-aware emojis for expressive, human-like replies",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.emojiModeEnabled,
                            onCheckedChange = onToggleEmojiMode,
                            modifier = Modifier.testTag("emoji_mode_switch")
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Personality Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PersonalityStyle.entries) { style ->
                            FilterChip(
                                selected = settings.personalityStyle == style,
                                onClick = { onUpdatePersonalityStyle(style) },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Response Length", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                }
            }

            // Language & Tone
            item {
                SettingsCard(title = "Language & Response Style") {
                    Text("Assistant Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AssistantLanguage.entries) { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onUpdateLanguage(lang) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Explanation Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AssistantTone.entries) { tone ->
                            FilterChip(
                                selected = settings.tone == tone,
                                onClick = { onUpdateTone(tone) },
                                label = { Text(tone.label) }
                            )
                        }
                    }
                }
            }

            // Memory & API Quick Controls
            item {
                SettingsCard(title = "Memory & API Settings") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Persistent Memory & Context", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Use saved Memory Vault notes and recent chat topics for smarter continuity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.memoryEnabled,
                            onCheckedChange = onToggleMemory,
                            modifier = Modifier.testTag("settings_memory_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenApiProviders, modifier = Modifier.weight(1f)) {
                            Text("API Settings")
                        }
                        OutlinedButton(onClick = onOpenPrivacyCenter, modifier = Modifier.weight(1f)) {
                            Text("Privacy Center")
                        }
                    }
                }
            }

            // Multilingual Female / Male Voice Output Settings
            item {
                SettingsCard(title = "Multilingual Voice System (Hindi • English • Hinglish)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Voice Output (Text-to-Speech)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Default female voice with smart Hindi/English segment switching for Hinglish",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.voiceEnabled,
                            onCheckedChange = onToggleVoiceEnabled,
                            modifier = Modifier.testTag("voice_enabled_switch")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Auto-Speak AI Responses", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Automatically read replies aloud when generation finishes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSpeakEnabled,
                            onCheckedChange = onToggleAutoSpeak,
                            enabled = settings.voiceEnabled,
                            modifier = Modifier.testTag("auto_speak_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Preferred Voice Gender", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceGender.entries) { g ->
                            FilterChip(
                                selected = settings.voiceGender == g,
                                onClick = { onUpdateVoiceGender(g) },
                                label = { Text(g.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Hindi Voice: ${voiceState.activeHindiVoiceSummary}", style = MaterialTheme.typography.labelSmall)
                            Text("English Voice: ${voiceState.activeEnglishVoiceSummary}", style = MaterialTheme.typography.labelSmall)
                            if (voiceState.voiceFallbackNotice.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    voiceState.voiceFallbackNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarningAmber
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTestVoice,
                            enabled = settings.voiceEnabled && voiceState.ttsReady,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Voice")
                        }
                        OutlinedButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.weight(0.6f)
                        ) {
                            Text("Stop")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenDeviceTtsSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Download / Manage Device TTS Voices")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Speech Rate", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format("%.1fx", settings.ttsSpeechRate),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.ttsSpeechRate,
                        onValueChange = onUpdateTtsRate,
                        valueRange = 0.6f..1.8f
                    )
                    if (voiceState.availableVoices.isNotEmpty()) {
                        val selectedLabel = voiceState.availableVoices
                            .firstOrNull { it.name == settings.ttsVoiceName }
                            ?.displayLabel ?: "System Default Voice"
                        ExposedDropdownMenuBox(
                            expanded = voiceDropdownExpanded,
                            onExpandedChange = { voiceDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Voice Selection") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = voiceDropdownExpanded,
                                onDismissRequest = { voiceDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("System Default Voice") },
                                    onClick = {
                                        onUpdateTtsVoice("")
                                        voiceDropdownExpanded = false
                                    }
                                )
                                voiceState.availableVoices.forEach { v ->
                                    DropdownMenuItem(
                                        text = { Text(v.displayLabel) },
                                        onClick = {
                                            onUpdateTtsVoice(v.name)
                                            voiceDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (voiceState.ttsReady) "Using default device voice." else "Text-to-speech engine unavailable on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Web Search API Settings
            item {
                SettingsCard(title = "Web Search API") {
                    Text(
                        "Connect your own search API key so AY can fetch live web results with clickable sources. Never pretends to search when disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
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
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = searchApiKey,
                            onValueChange = { searchApiKey = it },
                            label = {
                                Text(
                                    if (settings.webSearchHasKey) "API Key (Saved — leave blank to keep)"
                                    else "Search API Key"
                                )
                            },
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
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = searchCx,
                                onValueChange = { searchCx = it },
                                label = { Text("Search Engine ID (CX)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveWebSearch(
                                searchProvider,
                                searchApiKey.takeIf { it.isNotBlank() },
                                searchCx
                            )
                            searchApiKey = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Web Search Settings")
                    }
                }
            }

            // Privacy & Data Wipe
            item {
                SettingsCard(title = "Privacy & Local Data") {
                    Text(
                        "All conversation history, memories, attachments, and encrypted API keys are stored strictly on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { confirmWipe = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Erase All Local Data & Saved Keys")
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Erase Everything?") },
            text = {
                Text("This permanently deletes all local chats, memories, generated images, custom API keys, and settings from this device.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmWipe = false
                        onClearAllData()
                    }
                ) {
                    Text("Erase All")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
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
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
