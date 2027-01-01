package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AssistantLanguage
import com.example.core.ConnectionStatus
import com.example.core.SmartDailyBrief
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NoteEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.voice.VoiceGender
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyAiOrb
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.AyBrandLogo
import com.example.ui.components.GalaxyGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.OrbState
import com.example.ui.components.VoiceAssistantControlsPanel
import com.example.ui.components.orbStatusMeta
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyMagenta
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalAccentSecondary
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

data class QuickActionItem(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector
)

private val ALL_QUICK_ACTIONS = listOf(
    QuickActionItem("new_chat", "New Chat", "Ask anything", Icons.Rounded.AutoAwesome),
    QuickActionItem("voice", "Voice Mode", "Talk in EN / HI", Icons.Rounded.Mic),
    QuickActionItem("life", "Life Planner", "Tasks & Study", Icons.Rounded.TaskAlt),
    QuickActionItem("tools", "Smart Tools", "Calc & Convert", Icons.Rounded.Build),
    QuickActionItem("files", "File Assistant", "PDF & Docs", Icons.Rounded.FolderOpen),
    QuickActionItem("focus", "Focus Mode", "Study timer", Icons.Rounded.Timer)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    settings: SettingsSnapshot,
    orbState: OrbState,
    voiceState: VoiceUiState,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    streamingText: String,
    lastUserMessage: MessageEntity?,
    lastAssistantMessage: MessageEntity?,
    connectionStatus: ConnectionStatus,
    conversations: List<ConversationEntity>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    studySessions: List<StudySessionEntity>,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onNewChat: () -> Unit,
    onStartVoiceChat: () -> Unit,
    onStartVoiceAndSend: () -> Boolean,
    onFinishVoiceListening: () -> Unit,
    onExternalSpeechMatches: (List<String>?) -> Unit,
    onStopAllVoice: () -> Unit,
    onToggleSpeakLast: () -> Unit,
    onClearVoiceError: () -> Unit,
    onUpdateLanguage: (AssistantLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceGender: (VoiceGender) -> Unit,
    onUpdateTtsVoice: (String) -> Unit,
    onOpenLifeManager: () -> Unit,
    onOpenToolsCenter: (Int) -> Unit,
    onOpenFiles: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    onToggleTaskComplete: (TaskEntity) -> Unit,
    onOpenApiProviders: () -> Unit,
    onUpdateDashboardPrefs: (Boolean, Boolean, Boolean, Boolean, String) -> Unit,
    onToast: (String) -> Unit
) {
    var showCustomize by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var showVoiceControls by remember { mutableStateOf(true) }

    val brief = remember(settings.userDisplayName, tasks, notes, studySessions) {
        SmartDailyBrief.build(
            userName = settings.userDisplayName,
            tasks = tasks,
            notes = notes,
            studySessions = studySessions
        )
    }

    val enabledActionIds = remember(settings.dashboardQuickActionIds) {
        settings.dashboardQuickActionIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }
    val visibleQuickActions = remember(enabledActionIds) {
        val picked = ALL_QUICK_ACTIONS.filter { it.id in enabledActionIds }
        picked.ifEmpty { ALL_QUICK_ACTIONS.take(4) }
    }

    val q = searchText.trim().lowercase()
    val filteredConvos = remember(conversations, q) {
        if (q.isBlank()) conversations.take(4)
        else conversations.filter { it.title.lowercase().contains(q) }.take(6)
    }
    val filteredTasks = remember(tasks, q) {
        val base = tasks.filter { !it.isCompleted }
        if (q.isBlank()) base.take(4)
        else tasks.filter { it.title.lowercase().contains(q) || it.description.lowercase().contains(q) }.take(5)
    }
    val filteredNotes = remember(notes, q) {
        if (q.isBlank()) notes.take(3)
        else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(5)
    }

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
                                modifier = Modifier.testTag("home_menu_button")
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu")
                            }
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AyBrandLogo(size = 32.dp, cornerRadius = 9.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("AY AI", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Personal Workspace",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        // Small live AY Orb right beside ONLINE — always synced to the central Orb
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onStartVoiceChat() }
                                .padding(4.dp)
                                .semantics { contentDescription = "Open AY Interactive Orb, status ${orbState.name}" }
                                .testTag("home_top_mini_orb")
                        ) {
                            AyAiOrb(
                                size = 28.dp,
                                state = orbState,
                                showMonogram = true
                            )
                        }
                        ConnectionStatusPill(
                            status = connectionStatus,
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .clickable { onOpenApiProviders() }
                        )
                        IconButton(
                            onClick = { showCustomize = true },
                            modifier = Modifier.testTag("customize_dashboard_button")
                        ) {
                            Icon(Icons.Rounded.DashboardCustomize, contentDescription = "Customize dashboard")
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Central Futuristic 3D Animated AY Interactive Orb & Live Voice Panel
                if (q.isBlank()) {
                    item {
                        val (orbStatusLabel, orbStatusHint, orbStatusColor) = orbStatusMeta(
                            orbState = orbState,
                            isSearchingWeb = isSearchingWeb,
                            isFinalizingSpeech = voiceState.isFinalizingSpeech,
                            sttError = voiceState.sttError,
                            lastAssistantIsError = lastAssistantMessage?.isError == true
                        )
                        val isLight = LocalGalaxyTokens.current.isLight
                        val effectiveStatusTint = if (isLight && (orbStatusColor == SkyBlue || orbStatusColor == GalaxyCyan || orbStatusColor == SoftGold)) {
                            ElectricBlue
                        } else orbStatusColor

                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = effectiveStatusTint.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, effectiveStatusTint.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(effectiveStatusTint)
                                    )
                                    Text(
                                        text = orbStatusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = effectiveStatusTint
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(218.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        showVoiceControls = true
                                    }
                                    .semantics { contentDescription = "AY AI Interactive Orb, state $orbStatusLabel. Tap to open voice controls." }
                                    .testTag("home_central_ay_orb")
                            ) {
                                AyAiOrb(
                                    size = 212.dp,
                                    state = orbState,
                                    showMonogram = true
                                )
                            }
                            Text(
                                text = orbStatusHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = { showVoiceControls = !showVoiceControls },
                                modifier = Modifier.testTag("toggle_home_voice_controls")
                            ) {
                                Text(
                                    if (showVoiceControls) "Hide Voice Controls" else "Tap Orb / Open Voice Controls",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            AnimatedVisibility(visible = showVoiceControls) {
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
                                    onStopAll = onStopAllVoice,
                                    onToggleSpeakLast = onToggleSpeakLast,
                                    onClearError = onClearVoiceError,
                                    onUpdateLanguage = onUpdateLanguage,
                                    onToggleAutoSpeak = onToggleAutoSpeak,
                                    onUpdateVoiceGender = onUpdateVoiceGender,
                                    onUpdateTtsVoice = onUpdateTtsVoice,
                                    onOpenChat = onNewChat,
                                    onToast = onToast
                                )
                            }
                        }
                    }
                }

                // Hero Greeting & Smart Daily Brief
                item {
                    Column(modifier = Modifier.widthIn(max = 720.dp)) {
                        Text(
                            text = brief.greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (connectionStatus == ConnectionStatus.OFFLINE) {
                                "Offline tools, notes, tasks & local search are ready right now."
                            } else {
                                "Ready for chat, voice, study, coding & daily planning."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Local Smart Search across Chats, Notes & Tasks
                item {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("Smart search chats, tasks & notes (offline)…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchText.isNotEmpty()) {
                                IconButton(onClick = { searchText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag("home_smart_search")
                    )
                }

                // Smart Daily Brief Card
                if (settings.dashboardShowBrief && q.isBlank()) {
                    item {
                        GlassCard(
                            highlightAccent = true,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AyAiOrb(size = 44.dp, state = orbState, showMonogram = true)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "SMART DAILY BRIEF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        brief.headline,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (brief.highlights.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(brief.highlights) { h ->
                                        val isHigh = h.contains("high priority", ignoreCase = true)
                                        val isStudy = h.contains("study", ignoreCase = true)
                                        val isPinned = h.contains("pinned", ignoreCase = true)
                                        val pillAccent = when {
                                            isHigh -> SoftGold
                                            isStudy -> SkyBlue
                                            isPinned -> GalaxyTeal
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = pillAccent.copy(alpha = if (LocalGalaxyTokens.current.isLight) 0.16f else 0.18f),
                                            border = BorderStroke(0.8.dp, pillAccent.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                h,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (LocalGalaxyTokens.current.isLight) MaterialTheme.colorScheme.onSurface else pillAccent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GalaxyGradientButton(
                                    onClick = onNewChat,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_new_chat_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Chat", style = MaterialTheme.typography.labelLarge)
                                }
                                TextButton(onClick = { onOpenToolsCenter(2) }) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = NeonPink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Focus")
                                }
                            }
                        }
                    }
                }

                // Customizable Quick Actions Grid
                if (q.isBlank()) {
                    item {
                        Column(
                            modifier = Modifier.widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "QUICK ACTIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                            visibleQuickActions.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { item ->
                                        val (catStart, catEnd) = when (item.id) {
                                            "new_chat" -> ElectricBlue to SkyBlue
                                            "voice" -> GalaxyCyan to RoyalPurple
                                            "life" -> GalaxyTeal to GalaxyMint
                                            "tools" -> DeepViolet to GalaxyMagenta
                                            "files" -> SkyBlue to ElectricBlue
                                            "focus" -> RoyalPurple to NeonPink
                                            else -> MaterialTheme.colorScheme.primary to LocalAccentSecondary.current
                                        }
                                        val isLight = LocalGalaxyTokens.current.isLight
                                        val iconTint = if (isLight && (catStart == GalaxyCyan || catStart == SkyBlue)) {
                                            ElectricBlue
                                        } else {
                                            catStart
                                        }
                                        GlassCard(
                                            cornerRadius = 18.dp,
                                            contentPadding = 14.dp,
                                            accentColorOverride = catStart.copy(alpha = 0.72f),
                                            onClick = {
                                                when (item.id) {
                                                    "new_chat" -> onNewChat()
                                                    "voice" -> onStartVoiceChat()
                                                    "life" -> onOpenLifeManager()
                                                    "tools" -> onOpenToolsCenter(0)
                                                    "files" -> onOpenFiles()
                                                    "focus" -> onOpenToolsCenter(2)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("quick_action_${item.id}")
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    catStart.copy(alpha = if (isLight) 0.16f else 0.28f),
                                                                    catEnd.copy(alpha = if (isLight) 0.12f else 0.22f)
                                                                )
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        item.icon,
                                                        contentDescription = null,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column {
                                                    Text(item.label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                                    Text(
                                                        item.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Today's Tasks Section
                if (settings.dashboardShowTasks || q.isNotBlank()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Today's Tasks", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onOpenLifeManager) {
                                    Text("Open Planner")
                                }
                            }
                            if (filteredTasks.isEmpty()) {
                                Text(
                                    if (q.isBlank()) "All caught up! Add a daily or study task anytime offline."
                                    else "No matching tasks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                filteredTasks.forEach { task ->
                                    val prio = TaskPriority.fromRaw(task.priority)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { onToggleTaskComplete(task) }) {
                                            Icon(
                                                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle
                                                else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle task",
                                                tint = if (task.isCompleted) SuccessMint
                                                else if (prio == TaskPriority.HIGH) WarningAmber
                                                else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                task.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough
                                                    else TextDecoration.None
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                prio.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (prio == TaskPriority.HIGH) WarningAmber
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Notes Section
                if (settings.dashboardShowNotes || q.isNotBlank()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Quick Notes", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onOpenLifeManager) {
                                    Text("View All")
                                }
                            }
                            if (filteredNotes.isEmpty()) {
                                Text(
                                    if (q.isBlank()) "Save ideas, study summaries, or AI responses here offline."
                                    else "No matching notes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredNotes.forEach { note ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = onOpenLifeManager)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    if (note.isPinned) Icons.Rounded.PushPin else Icons.Rounded.StickyNote2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        note.title.ifBlank { "Quick Note" },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (note.content.isNotBlank()) {
                                                        Text(
                                                            note.content,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Conversations Section
                if (settings.dashboardShowRecent || q.isNotBlank()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent Conversations", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onNewChat) {
                                    Text("New Chat")
                                }
                            }
                            if (filteredConvos.isEmpty()) {
                                Text(
                                    if (q.isBlank()) "No conversations yet — tap New Chat to begin!"
                                    else "No matching conversations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    filteredConvos.forEach { convo ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenConversation(convo.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                    convo.title,
                                                    style = MaterialTheme.typography.bodyMedium,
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
            }
        }
    }

    if (showCustomize) {
        DashboardCustomizeDialog(
            settings = settings,
            onDismiss = { showCustomize = false },
            onSave = { briefOn, tasksOn, notesOn, recentOn, actionIds ->
                onUpdateDashboardPrefs(briefOn, tasksOn, notesOn, recentOn, actionIds)
                showCustomize = false
            }
        )
    }
}

@Composable
fun ConnectionStatusPill(status: ConnectionStatus, modifier: Modifier = Modifier) {
    val (tint, icon) = when (status) {
        ConnectionStatus.ONLINE -> SuccessMint to Icons.Rounded.Wifi
        ConnectionStatus.OFFLINE -> WarningAmber to Icons.Rounded.WifiOff
        ConnectionStatus.CONNECTING -> MaterialTheme.colorScheme.primary to Icons.Rounded.AutoAwesome
        ConnectionStatus.API_ERROR -> ErrorCoral to Icons.Rounded.WifiOff
    }
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = status.label, tint = tint, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}

@Composable
private fun DashboardCustomizeDialog(
    settings: SettingsSnapshot,
    onDismiss: () -> Unit,
    onSave: (Boolean, Boolean, Boolean, Boolean, String) -> Unit
) {
    var showBrief by remember { mutableStateOf(settings.dashboardShowBrief) }
    var showTasks by remember { mutableStateOf(settings.dashboardShowTasks) }
    var showNotes by remember { mutableStateOf(settings.dashboardShowNotes) }
    var showRecent by remember { mutableStateOf(settings.dashboardShowRecent) }
    var selectedIds by remember {
        mutableStateOf(settings.dashboardQuickActionIds.split(",").filter { it.isNotBlank() }.toSet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Home Dashboard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow("Smart Daily Brief", showBrief) { showBrief = it }
                ToggleRow("Today's Tasks", showTasks) { showTasks = it }
                ToggleRow("Quick Notes", showNotes) { showNotes = it }
                ToggleRow("Recent Conversations", showRecent) { showRecent = it }
                Spacer(Modifier.height(4.dp))
                Text("Quick Actions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ALL_QUICK_ACTIONS) { act ->
                        val active = act.id in selectedIds
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedIds = if (active && selectedIds.size > 2) selectedIds - act.id
                                else selectedIds + act.id
                            },
                            label = { Text(act.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(showBrief, showTasks, showNotes, showRecent, selectedIds.joinToString(","))
            }) {
                Text("Save Layout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AyOnboardingOverlay(
    visible: Boolean,
    initialName: String,
    onComplete: (String) -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF040919),
                            Color(0xFF09142E),
                            Color(0xFF030714)
                        )
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                highlightAccent = true,
                contentPadding = 24.dp,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AyBrandLogo(size = 86.dp, showGlow = true)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Welcome to AY AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Chat in English, Hindi & Hinglish, organize tasks & study sessions offline, convert units, use multilingual voice, and stay in full control of your API keys and privacy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Your name (optional, stored locally)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { onComplete(nameInput.trim()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onboarding_start_button")
                    ) {
                        Text("Enter AY AI Workspace")
                    }
                    TextButton(onClick = { onComplete("") }) {
                        Text("Skip for now")
                    }
                }
            }
        }
    }
}
