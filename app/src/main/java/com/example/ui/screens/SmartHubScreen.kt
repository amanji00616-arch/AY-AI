package com.example.ui.screens

import android.os.Build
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AssistantMode
import com.example.core.ConnectionStatus
import com.example.core.ensureFirebaseInitialized
import com.example.data.local.ApiProviderEntity
import com.example.data.voice.VoiceUiState
import com.example.ui.SettingsSnapshot
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.GalaxyGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

private data class CuratedPrompt(
    val category: String,
    val title: String,
    val subtitle: String,
    val prompt: String,
    val mode: AssistantMode,
    val accent: Color
)

private val PROMPT_LIBRARY = listOf(
    CuratedPrompt(
        category = "Study",
        title = "Class 10 Chapter Summary",
        subtitle = "Short revision notes + formulas",
        prompt = "Make crisp Class 10 revision notes for Electricity (Ohm's law, resistance, power) with key formulas and 3 exam tips.",
        mode = AssistantMode.STUDY,
        accent = SkyBlue
    ),
    CuratedPrompt(
        category = "Maths",
        title = "Step-by-Step Numerical",
        subtitle = "Clean Unicode math, no LaTeX",
        prompt = "Solve x² - 5x + 6 = 0 using factorization and quadratic formula, showing every step cleanly.",
        mode = AssistantMode.STUDY,
        accent = ElectricBlue
    ),
    CuratedPrompt(
        category = "Coding",
        title = "Kotlin Compose Card",
        subtitle = "Clean M3 composable example",
        prompt = "Write a clean Jetpack Compose Material 3 profile card composable with an avatar, name, role, and follow button.",
        mode = AssistantMode.CODING,
        accent = RoyalPurple
    ),
    CuratedPrompt(
        category = "Coding",
        title = "Debug Checklist",
        subtitle = "Spot null & crash bugs fast",
        prompt = "List the top 7 debugging steps for diagnosing crashes and ANRs in an Android Kotlin app.",
        mode = AssistantMode.CODING,
        accent = GalaxyLavender
    ),
    CuratedPrompt(
        category = "Writing",
        title = "Formal Leave Email",
        subtitle = "Copyable clean email card",
        prompt = "Write a polite, concise email asking my teacher/manager for 2 days of leave due to a family event.",
        mode = AssistantMode.PROFESSIONAL,
        accent = GalaxyTeal
    ),
    CuratedPrompt(
        category = "Translate",
        title = "EN ↔ HI ↔ Hinglish",
        subtitle = "Natural tone translation",
        prompt = "Translate 'Consistency beats intensity when learning any new skill' into natural Hindi and friendly Hinglish, with a quick example.",
        mode = AssistantMode.GENERAL,
        accent = GalaxyCyan
    ),
    CuratedPrompt(
        category = "Creative",
        title = "YouTube Short Script",
        subtitle = "Hook + pacing + CTA",
        prompt = "Write a snappy 45-second YouTube Short script about 3 useful Android productivity tricks.",
        mode = AssistantMode.CREATIVE,
        accent = NeonPink
    ),
    CuratedPrompt(
        category = "Agent",
        title = "7-Day Goal Roadmap",
        subtitle = "Action checklist & milestones",
        prompt = "Act as my AI planner: build a 7-day daily action checklist to finish revising 3 chapters with daily time blocks and buffer days.",
        mode = AssistantMode.AGENT,
        accent = SoftGold
    ),
    CuratedPrompt(
        category = "Research",
        title = "Structured Topic Brief",
        subtitle = "Pros, cons & comparison table",
        prompt = "Create a structured research brief comparing SSD vs HDD storage for students, including a comparison table and recommendation.",
        mode = AssistantMode.RESEARCH,
        accent = GalaxyMint
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHubScreen(
    settings: SettingsSnapshot,
    connectionStatus: ConnectionStatus,
    activeProvider: ApiProviderEntity?,
    providersCount: Int,
    voiceState: VoiceUiState,
    conversationCount: Int,
    archivedCount: Int,
    memoryCount: Int,
    taskCount: Int,
    noteCount: Int,
    studyCount: Int,
    imageCount: Int,
    savedFileCount: Int,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onLaunchPrompt: (String, AssistantMode) -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenPrivacyCenter: () -> Unit
) {
    BackHandler { onBack() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Prompts", "Class 6–12", "Dev Hub")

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
                                Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                            }
                        }
                    },
                    title = {
                        Column {
                            Text("AY Smart Hub", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Prompts • Class 6–12 Study • Diagnostics",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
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
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("smart_hub_tab_$idx")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> PromptLibraryTab(onLaunchPrompt = onLaunchPrompt)
                    1 -> ClassStudyModeTab(onLaunchPrompt = onLaunchPrompt)
                    else -> DeveloperDashboardTab(
                        settings = settings,
                        connectionStatus = connectionStatus,
                        activeProvider = activeProvider,
                        providersCount = providersCount,
                        voiceState = voiceState,
                        conversationCount = conversationCount,
                        archivedCount = archivedCount,
                        memoryCount = memoryCount,
                        taskCount = taskCount,
                        noteCount = noteCount,
                        studyCount = studyCount,
                        imageCount = imageCount,
                        savedFileCount = savedFileCount,
                        onOpenApiProviders = onOpenApiProviders,
                        onOpenPrivacyCenter = onOpenPrivacyCenter
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptLibraryTab(
    onLaunchPrompt: (String, AssistantMode) -> Unit
) {
    val categories = remember { listOf("All") + PROMPT_LIBRARY.map { it.category }.distinct() }
    var activeCategory by remember { mutableStateOf("All") }
    val filtered = remember(activeCategory) {
        if (activeCategory == "All") PROMPT_LIBRARY
        else PROMPT_LIBRARY.filter { it.category == activeCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            LazyRow(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filtered, key = { it.title }) { item ->
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
                accentColorOverride = item.accent.copy(alpha = 0.6f),
                onClick = { onLaunchPrompt(item.prompt, item.mode) },
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = item.accent.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, item.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${item.mode.badgeEmoji} ${item.category}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (LocalGalaxyTokens.current.isLight) MaterialTheme.colorScheme.onSurface else item.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = "Launch prompt",
                        tint = item.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ClassStudyModeTab(
    onLaunchPrompt: (String, AssistantMode) -> Unit
) {
    val classes = remember { (6..12).toList() }
    val subjects = remember {
        listOf("Maths", "Science", "Physics", "Chemistry", "Biology", "English", "Hindi", "Social Science", "Computer Science")
    }
    var selectedClass by remember { mutableIntStateOf(10) }
    var selectedSubject by remember { mutableStateOf("Maths") }
    var topicInput by remember { mutableStateOf("") }

    val safeTopic = topicInput.trim().ifBlank { "a key chapter from the syllabus" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
                accentColorOverride = SkyBlue.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Class 6–12 Study Mode", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pick your class, subject, and chapter topic to launch tailored Teacher Mode lessons in Chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text("Select Class", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classes) { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text("Class $cls") }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Select Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Chapter or Topic (e.g. Quadratic Equations)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_topic_input")
                )
                Spacer(Modifier.height(12.dp))
                GalaxyGradientButton(
                    onClick = {
                        onLaunchPrompt(
                            "Create clear Class $selectedClass $selectedSubject notes on '$safeTopic' with simple explanation, important formulas/definitions, and 3 exam tips.",
                            AssistantMode.STUDY
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Chapter Notes")
                }
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyActionRow(
                    title = "Step-by-Step Numericals / Examples",
                    subtitle = "Solve 3 graded questions (Easy → Board level)",
                    accent = ElectricBlue,
                    onClick = {
                        onLaunchPrompt(
                            "Give me 3 solved step-by-step practice questions for Class $selectedClass $selectedSubject on '$safeTopic' (Easy, Medium, Hard) using clean normal math symbols.",
                            AssistantMode.STUDY
                        )
                    }
                )
                StudyActionRow(
                    title = "5-Question Practice Quiz",
                    subtitle = "MCQs with answers hidden at the bottom",
                    accent = NeonPink,
                    onClick = {
                        onLaunchPrompt(
                            "Create a 5-question multiple choice quiz for Class $selectedClass $selectedSubject on '$safeTopic'. Put the answer key and brief explanations at the very bottom.",
                            AssistantMode.STUDY
                        )
                    }
                )
                StudyActionRow(
                    title = "Quick Revision Sheet",
                    subtitle = "Fast pre-test bullet summary",
                    accent = GalaxyTeal,
                    onClick = {
                        onLaunchPrompt(
                            "Make a 2-minute last-moment revision cheat sheet for Class $selectedClass $selectedSubject on '$safeTopic' with bullet points and common mistakes to avoid.",
                            AssistantMode.STUDY
                        )
                    }
                )
                StudyActionRow(
                    title = "Explain in Simple Hinglish",
                    subtitle = "Easy everyday analogies for tough concepts",
                    accent = SoftGold,
                    onClick = {
                        onLaunchPrompt(
                            "Explain '$safeTopic' from Class $selectedClass $selectedSubject in very simple, friendly Hinglish with a real-life example.",
                            AssistantMode.STUDY
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun StudyActionRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 16.dp,
        contentPadding = 14.dp,
        accentColorOverride = accent.copy(alpha = 0.55f),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DeveloperDashboardTab(
    settings: SettingsSnapshot,
    connectionStatus: ConnectionStatus,
    activeProvider: ApiProviderEntity?,
    providersCount: Int,
    voiceState: VoiceUiState,
    conversationCount: Int,
    archivedCount: Int,
    memoryCount: Int,
    taskCount: Int,
    noteCount: Int,
    studyCount: Int,
    imageCount: Int,
    savedFileCount: Int,
    onOpenApiProviders: () -> Unit,
    onOpenPrivacyCenter: () -> Unit
) {
    val context = LocalContext.current
    val firebaseReady = remember(context) { ensureFirebaseInitialized(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
                accentColorOverride = RoyalPurple.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeveloperMode, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Live Engine Diagnostics", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                DiagRow("Active Provider", activeProvider?.name ?: "None")
                DiagRow("Model ID", activeProvider?.modelId ?: "—")
                DiagRow("Configured Providers", "$providersCount")
                DiagRow(
                    "Last Provider Test",
                    activeProvider?.lastTestStatus?.uppercase() ?: "UNKNOWN",
                    if (activeProvider?.lastTestStatus == "ok") SuccessMint else WarningAmber
                )
                DiagRow(
                    "Firebase App",
                    if (firebaseReady) "INITIALIZED" else "NOT INITIALIZED",
                    if (firebaseReady) SuccessMint else WarningAmber
                )
                DiagRow("Connection", connectionStatus.label)
                DiagRow("Low-Data Mode", if (settings.lowDataMode) "ON (6 msg context)" else "OFF")
                DiagRow("Web Search", if (settings.webSearchEnabled && settings.webSearchReady) "READY" else "OFF / NO KEY")
                Spacer(Modifier.height(10.dp))
                Button(onClick = onOpenApiProviders, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open API Management")
                }
            }
        }

        item {
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
                accentColorOverride = GalaxyTeal.copy(alpha = 0.6f),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Text("Local Room Database Counts", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                DiagRow("Active Conversations", "$conversationCount")
                DiagRow("Archived Conversations", "$archivedCount")
                DiagRow("Saved Memories", "$memoryCount")
                DiagRow("Tasks & Reminders", "$taskCount")
                DiagRow("Offline Notes", "$noteCount")
                DiagRow("Study Sessions", "$studyCount")
                DiagRow("Generated Images", "$imageCount")
                DiagRow("Local Cached Files", "$savedFileCount")
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenPrivacyCenter, modifier = Modifier.fillMaxWidth()) {
                    Text("Backup, Restore & Privacy Center")
                }
            }
        }

        item {
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
                accentColorOverride = SkyBlue.copy(alpha = 0.55f),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Text("Voice & Device Runtime", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                DiagRow("TTS Engine Ready", if (voiceState.ttsReady) "YES" else "NO")
                DiagRow("Available Voices", "${voiceState.availableVoices.size}")
                DiagRow("Selected Language", settings.language.label)
                DiagRow("Theme Preset", settings.themeMode.label)
                DiagRow("Android SDK", "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                Text(
                    "No API keys, tokens, or secrets are ever displayed or exported here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
