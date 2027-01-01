package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.ConnectionStatus
import com.example.core.TextFormatter
import com.example.core.UnitCategory
import com.example.core.UnitConverter
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.GlassCard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyMagenta
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsCenterScreen(
    initialTab: Int = 0,
    connectionStatus: ConnectionStatus,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onOpenLifeManager: () -> Unit,
    onLaunchAiPrompt: (String) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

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
                    title = { Text("Smart Tools Center") },
                    actions = {
                        ConnectionStatusPill(status = connectionStatus, modifier = Modifier.padding(end = 12.dp))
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
                val tokens = LocalGalaxyTokens.current
                val tabColor = when (selectedTab) {
                    0 -> if (tokens.isLight) ElectricBlue else SkyBlue
                    1 -> GalaxyTeal
                    2 -> NeonPink
                    else -> RoyalPurple
                }
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = tabColor
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, selectedContentColor = if (tokens.isLight) ElectricBlue else SkyBlue, text = { Text("Units", maxLines = 1) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, selectedContentColor = GalaxyTeal, text = { Text("Text", maxLines = 1) })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, selectedContentColor = NeonPink, text = { Text("Focus", maxLines = 1) })
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, selectedContentColor = RoyalPurple, text = { Text("AI Tools", maxLines = 1) })
                }

                when (selectedTab) {
                    0 -> UnitConverterTab(onToast = onToast)
                    1 -> TextFormatterTab(onToast = onToast)
                    2 -> FocusTimerTab(onToast = onToast)
                    3 -> AiToolsTab(
                        isOnline = connectionStatus != ConnectionStatus.OFFLINE,
                        onOpenLifeManager = onOpenLifeManager,
                        onLaunchAiPrompt = onLaunchAiPrompt
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitConverterTab(onToast: (String) -> Unit) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    var fromUnit by remember(category) { mutableStateOf(category.units.first()) }
    var toUnit by remember(category) { mutableStateOf(category.units.getOrElse(1) { category.units.first() }) }
    var inputText by remember { mutableStateOf("1") }

    val parsed = inputText.toDoubleOrNull()
    val converted = remember(category, parsed, fromUnit, toUnit) {
        if (parsed == null) null else UnitConverter.convert(category, parsed, fromUnit.code, toUnit.code)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UnitCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }
        item {
            GlassCard(highlightAccent = true) {
                Text("Offline Unit Converter", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Value (${fromUnit.label})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unit_converter_input")
                )
                Spacer(Modifier.height(10.dp))
                Text("From", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(category.units) { u ->
                        FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u.code) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val tmp = fromUnit
                        fromUnit = toUnit
                        toUnit = tmp
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Swap")
                }
                Spacer(Modifier.height(6.dp))
                Text("To", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(category.units) { u ->
                        FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u.code) })
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Result", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = converted?.let { "${UnitConverter.format(it)} ${toUnit.code}" } ?: "Enter a valid number",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (converted != null) {
                            IconButton(onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("AY Unit Result", UnitConverter.format(converted)))
                                onToast("Converted value copied")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextFormatterTab(onToast: (String) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val stats = remember(text) { TextFormatter.analyze(text) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                Text("Offline Text Formatter & Counter", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Paste or type text…") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_formatter_input")
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Words: ${stats.words} • Chars: ${stats.characters} • Lines: ${stats.lines} • ~${stats.readingMinutes} min read",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.toUpper(text) }, label = { Text("UPPER") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.toLower(text) }, label = { Text("lower") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.toTitleCase(text) }, label = { Text("Title Case") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.toSentenceCase(text) }, label = { Text("Sentence") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.cleanWhitespace(text) }, label = { Text("Trim Spaces") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.toBulletList(text) }, label = { Text("Bullets") })
                    }
                    item {
                        FilterChip(selected = false, onClick = { text = TextFormatter.removeDuplicates(text) }, label = { Text("Unique Lines") })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = text.isNotBlank(),
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Formatted Text", text))
                            onToast("Formatted text copied")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(onClick = { text = "" }) {
                        Text("Clear")
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTimerTab(onToast: (String) -> Unit) {
    var totalSeconds by remember { mutableIntStateOf(25 * 60) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                running = false
                onToast("Focus session complete! Great work.")
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val progress = if (totalSeconds == 0) 0f else (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(highlightAccent = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("FOCUS MODE TIMER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        String.format("%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (remainingSeconds == 0) SuccessMint else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15 to "15m", 25 to "25m", 45 to "45m", 5 to "5m Break").forEach { (m, label) ->
                            FilterChip(
                                selected = totalSeconds == m * 60,
                                onClick = {
                                    running = false
                                    totalSeconds = m * 60
                                    remainingSeconds = m * 60
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (remainingSeconds == 0) remainingSeconds = totalSeconds
                                running = !running
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("focus_timer_toggle")
                        ) {
                            Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (running) "Pause" else "Start Focus")
                        }
                        OutlinedButton(onClick = {
                            running = false
                            remainingSeconds = totalSeconds
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Works 100% offline. Keep AY AI open during your study or work sprint.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class AiToolSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val hint: String,
    val promptPrefix: String
)

@Composable
private fun AiToolsTab(
    isOnline: Boolean,
    onOpenLifeManager: () -> Unit,
    onLaunchAiPrompt: (String) -> Unit
) {
    val tools = remember {
        listOf(
            AiToolSpec(
                "Text Summarizer",
                "Turn long notes or articles into crisp bullets",
                Icons.Rounded.Summarize,
                "Paste text to summarize…",
                "Summarize the following text into clear key points and a 2-line takeaway:\n\n"
            ),
            AiToolSpec(
                "Grammar Helper",
                "Fix spelling, tone, and clarity cleanly",
                Icons.Rounded.Spellcheck,
                "Paste sentence or paragraph…",
                "Correct grammar, spelling, and clarity while keeping my meaning natural. Briefly list key fixes:\n\n"
            ),
            AiToolSpec(
                "Translator (EN/HI/Hinglish)",
                "Translate naturally across English, Hindi & Hinglish",
                Icons.Rounded.Translate,
                "Text to translate (e.g. 'Hello' to Hindi)…",
                "Translate the following naturally (detect language; if English translate to Hindi & Hinglish, if Hindi/Hinglish translate to English):\n\n"
            ),
            AiToolSpec(
                "Writing Assistant",
                "Emails, essays, captions, scripts & applications",
                Icons.Rounded.EditNote,
                "What should we write?",
                "Act as an expert writer and draft a polished, ready-to-copy piece for the following request:\n\n"
            ),
            AiToolSpec(
                "Code Helper",
                "Generate, explain, debug or optimize code",
                Icons.Rounded.Code,
                "Describe the code or paste a bug…",
                "Act as a senior software engineer. Help with the following coding request with clean code and explanation:\n\n"
            )
        )
    }

    var activeTool by remember { mutableStateOf<AiToolSpec?>(null) }
    var toolInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isOnline) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "You're offline. Cloud AI tools need internet — use Units, Text, Focus, Calculator, Notes & Tasks offline anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        items(tools) { tool ->
            val accent = when (tool.title) {
                "Text Summarizer" -> SkyBlue
                "Grammar Helper" -> GalaxyTeal
                "Translator (EN/HI/Hinglish)" -> RoyalPurple
                "Writing Assistant" -> NeonPink
                else -> ElectricBlue
            }
            val isLight = LocalGalaxyTokens.current.isLight
            val effectiveAccent = if (isLight && accent == SkyBlue) ElectricBlue else accent
            GlassCard(
                accentColorOverride = effectiveAccent.copy(alpha = 0.7f),
                onClick = {
                    toolInput = ""
                    activeTool = tool
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(effectiveAccent.copy(alpha = if (isLight) 0.14f else 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tool.icon, contentDescription = null, tint = effectiveAccent, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tool.title, style = MaterialTheme.typography.titleMedium)
                        Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = effectiveAccent.copy(alpha = 0.75f))
                }
            }
        }
        item {
            OutlinedButton(onClick = onOpenLifeManager, modifier = Modifier.fillMaxWidth()) {
                Text("Open Offline Calculator, Tasks, Notes & Study Planner")
            }
        }
    }

    activeTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { activeTool = null },
            title = { Text(tool.title) },
            text = {
                OutlinedTextField(
                    value = toolInput,
                    onValueChange = { toolInput = it },
                    label = { Text(tool.hint) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = toolInput.isNotBlank(),
                    onClick = {
                        val prompt = tool.promptPrefix + toolInput.trim()
                        activeTool = null
                        onLaunchAiPrompt(prompt)
                    }
                ) {
                    Text("Run in Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTool = null }) { Text("Cancel") }
            }
        )
    }
}
