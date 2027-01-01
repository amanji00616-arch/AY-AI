package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.OfflineCalculator
import com.example.core.ReminderScheduler
import com.example.data.files.FileAttachmentHelper
import com.example.data.local.NoteEntity
import com.example.data.local.StudyKind
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import androidx.compose.ui.graphics.Color
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftGold
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeManagerScreen(
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    studySessions: List<StudySessionEntity>,
    savedFiles: List<FileAttachmentHelper.SavedLocalFile>,
    isOnline: Boolean,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onSaveStudySession: (StudySessionEntity) -> Unit,
    onDeleteStudySession: (StudySessionEntity) -> Unit,
    onDeleteFile: (FileAttachmentHelper.SavedLocalFile) -> Unit,
    onRefreshFiles: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showStudyDialog by remember { mutableStateOf(false) }
    var editingStudy by remember { mutableStateOf<StudySessionEntity?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onToast("Notification permission denied — tasks still save locally without alerts.")
        }
    }

    val tokens = LocalGalaxyTokens.current
    val tabAccent = when (selectedTab) {
        0 -> GalaxyTeal
        1 -> if (tokens.isLight) RoyalPurple else GalaxyLavender
        2 -> if (tokens.isLight) Color(0xFFB37B00) else SoftGold
        3 -> if (tokens.isLight) ElectricBlue else GalaxyCyan
        else -> ElectricBlue
    }
    val fabContentColor = if (selectedTab == 0 || selectedTab == 2 || (selectedTab == 3 && !tokens.isLight)) {
        Color(0xFF080D20)
    } else {
        Color.White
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
                        IconButton(onClick = onOpenMenu) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                        }
                    }
                },
                title = { Text("Life Manager & Offline") },
                actions = {
                    OnlineStatusPill(isOnline = isOnline, modifier = Modifier.padding(end = 12.dp))
                }
            )
        },
        floatingActionButton = {
            if (selectedTab in 0..2) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> { editingTask = null; showTaskDialog = true }
                            1 -> { editingNote = null; showNoteDialog = true }
                            2 -> { editingStudy = null; showStudyDialog = true }
                        }
                    },
                    containerColor = tabAccent,
                    contentColor = fabContentColor,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag(
                            when (selectedTab) {
                                0 -> "add_task_fab"
                                1 -> "add_note_fab"
                                else -> "add_study_fab"
                            }
                        )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add item")
                }
            }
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
                contentColor = tabAccent
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, selectedContentColor = GalaxyTeal, text = { Text("Tasks", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, selectedContentColor = if (tokens.isLight) RoyalPurple else GalaxyLavender, text = { Text("Notes", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, selectedContentColor = if (tokens.isLight) Color(0xFFB37B00) else SoftGold, text = { Text("Study", maxLines = 1) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, selectedContentColor = if (tokens.isLight) ElectricBlue else GalaxyCyan, text = { Text("Calc", maxLines = 1) })
                Tab(
                    selected = selectedTab == 4,
                    onClick = {
                        selectedTab = 4
                        onRefreshFiles()
                    },
                    selectedContentColor = ElectricBlue,
                    text = { Text("Files", maxLines = 1) }
                )
            }

            when (selectedTab) {
                0 -> TasksTabContent(
                    tasks = tasks,
                    onToggleComplete = { task ->
                        onSaveTask(task.copy(isCompleted = !task.isCompleted))
                    },
                    onEdit = {
                        editingTask = it
                        showTaskDialog = true
                    },
                    onDelete = onDeleteTask
                )
                1 -> NotesTabContent(
                    notes = notes,
                    onTogglePin = { note ->
                        onSaveNote(note.copy(isPinned = !note.isPinned))
                    },
                    onEdit = {
                        editingNote = it
                        showNoteDialog = true
                    },
                    onDelete = onDeleteNote
                )
                2 -> StudyTabContent(
                    sessions = studySessions,
                    onToggleComplete = { s -> onSaveStudySession(s.copy(isCompleted = !s.isCompleted)) },
                    onEdit = { editingStudy = it; showStudyDialog = true },
                    onDelete = onDeleteStudySession
                )
                3 -> CalculatorTabContent()
                4 -> SavedFilesTabContent(
                    files = savedFiles,
                    onDelete = onDeleteFile
                )
            }
        }
    }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            existing = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                if (task.reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ReminderScheduler.hasNotificationPermission(context)
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onSaveTask(task)
                showTaskDialog = false
            }
        )
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            existing = editingNote,
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                onSaveNote(note)
                showNoteDialog = false
            }
        )
    }

    if (showStudyDialog) {
        StudyEditorDialog(
            existing = editingStudy,
            onDismiss = { showStudyDialog = false },
            onSave = { session ->
                onSaveStudySession(session)
                showStudyDialog = false
            }
        )
    }
}

@Composable
fun OnlineStatusPill(isOnline: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = if (isOnline) SuccessMint.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, if (isOnline) SuccessMint.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = if (isOnline) "Online" else "Offline",
                tint = if (isOnline) SuccessMint else WarningAmber,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isOnline) "ONLINE" else "OFFLINE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isOnline) SuccessMint else WarningAmber
            )
        }
    }
}

@Composable
private fun TasksTabContent(
    tasks: List<TaskEntity>,
    onToggleComplete: (TaskEntity) -> Unit,
    onEdit: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit
) {
    var filterCat by remember { mutableStateOf<String?>(null) }
    val filtered = remember(tasks, filterCat) {
        if (filterCat == null) tasks else tasks.filter { it.category == filterCat }
    }
    val completedCount = remember(tasks) { tasks.count { it.isCompleted } }
    val progress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daily & Study Progress", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$completedCount / ${tasks.size} done",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Works 100% offline • Stored locally with optional Android notification reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterCat == null,
                        onClick = { filterCat = null },
                        label = { Text("All") }
                    )
                }
                items(TaskCategory.entries) { cat ->
                    FilterChip(
                        selected = filterCat == cat.raw,
                        onClick = { filterCat = cat.raw },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No tasks here yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap + to add a daily goal, study session, or reminder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val cat = TaskCategory.fromRaw(task.category)
                val prio = TaskPriority.fromRaw(task.priority)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (task.isCompleted) MaterialTheme.colorScheme.outlineVariant
                        else if (prio == TaskPriority.HIGH) WarningAmber.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        IconButton(onClick = { onToggleComplete(task) }) {
                            Icon(
                                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (task.isCompleted) "Mark incomplete" else "Mark complete",
                                tint = if (task.isCompleted) SuccessMint else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (task.description.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${cat.label} • ${prio.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (task.dueAtMillis != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (task.reminderEnabled && !task.isCompleted) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = "Reminder set",
                                                tint = WarningAmber,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = dateFormat.format(Date(task.dueAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { onEdit(task) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(task) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete task",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTabContent(
    notes: List<NoteEntity>,
    onTogglePin: (NoteEntity) -> Unit,
    onEdit: (NoteEntity) -> Unit,
    onDelete: (NoteEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember(notes) {
        (listOf("General", "Study", "Work", "Ideas") + notes.map { it.category }).distinct()
    }
    val filtered = remember(notes, query, selectedCategory) {
        notes.filter { note ->
            val matchCat = selectedCategory == null || note.category.equals(selectedCategory, ignoreCase = true)
            val q = query.trim().lowercase()
            val matchQ = q.isBlank() || note.title.lowercase().contains(q) || note.content.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search notes offline…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
                }
                items(categories) { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.StickyNote2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No matching notes", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap + to jot study notes, ideas, or checklists anytime—no internet needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { note ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (note.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEdit(note) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title.ifBlank { "Untitled Note" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = note.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onTogglePin(note) }) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                    tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(note) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyTabContent(
    sessions: List<StudySessionEntity>,
    onToggleComplete: (StudySessionEntity) -> Unit,
    onEdit: (StudySessionEntity) -> Unit,
    onDelete: (StudySessionEntity) -> Unit
) {
    val completedCount = remember(sessions) { sessions.count { it.isCompleted } }
    val totalMins = remember(sessions) { sessions.filter { !it.isCompleted }.sumOf { it.durationMinutes } }
    val progress = if (sessions.isEmpty()) 0f else completedCount.toFloat() / sessions.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Study Planner", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$completedCount/${sessions.size} • $totalMins min left",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Track subjects, homework, revision & test preparation completely offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (sessions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("No study sessions planned", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap + to add homework, revision, or exam prep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(sessions, key = { it.id }) { s ->
                val kind = StudyKind.fromRaw(s.kind)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleComplete(s) }) {
                            Icon(
                                imageVector = if (s.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle session",
                                tint = if (s.isCompleted) SuccessMint else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${s.subject} — ${s.topic}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (s.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${kind.label} • ${s.durationMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onEdit(s) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit session", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(s) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyEditorDialog(
    existing: StudySessionEntity?,
    onDismiss: () -> Unit,
    onSave: (StudySessionEntity) -> Unit
) {
    var subject by remember { mutableStateOf(existing?.subject ?: "") }
    var topic by remember { mutableStateOf(existing?.topic ?: "") }
    var kind by remember { mutableStateOf(existing?.let { StudyKind.fromRaw(it.kind) } ?: StudyKind.STUDY) }
    var duration by remember { mutableStateOf(existing?.durationMinutes ?: 30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Study Session" else "Edit Study Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject (e.g. Math, Physics)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic / Homework") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyKind.entries) { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(15, 30, 45, 60, 90)) { m ->
                        FilterChip(selected = duration == m, onClick = { duration = m }, label = { Text("${m}m", style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = subject.isNotBlank() && topic.isNotBlank(),
                onClick = {
                    onSave(
                        (existing ?: StudySessionEntity(subject = subject.trim(), topic = topic.trim())).copy(
                            subject = subject.trim(),
                            topic = topic.trim(),
                            kind = kind.raw,
                            durationMinutes = duration
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CalculatorTabContent() {
    var expression by remember { mutableStateOf("") }
    var displayResult by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf<Pair<String, String>>() }

    val buttons = remember {
        listOf(
            listOf("C", "(", ")", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "%", "="),
            listOf("√(", "^", "π", "sin(")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = expression.ifBlank { "Type expression" },
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (expression.isNotEmpty()) expression = expression.dropLast(1)
                            errorMsg = null
                        }) {
                            Icon(Icons.Rounded.Backspace, contentDescription = "Backspace")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMsg ?: displayResult,
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        items(buttons) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { label ->
                    val isAccent = label == "="
                    val isClear = label == "C"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isAccent -> MaterialTheme.colorScheme.primary
                            isClear -> MaterialTheme.colorScheme.errorContainer
                            label in listOf("÷", "×", "-", "+") -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable {
                                errorMsg = null
                                when (label) {
                                    "C" -> {
                                        expression = ""
                                        displayResult = "0"
                                    }
                                    "=" -> {
                                        val res = OfflineCalculator.evaluate(expression)
                                        if (res.success) {
                                            history.add(0, expression to res.formatted)
                                            if (history.size > 12) history.removeAt(history.lastIndex)
                                            displayResult = res.formatted
                                        } else {
                                            errorMsg = res.error ?: "Invalid"
                                        }
                                    }
                                    else -> {
                                        expression += label
                                    }
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = when {
                                    isAccent -> MaterialTheme.colorScheme.onPrimary
                                    isClear -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("RECENT CALCULATIONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(history) { (expr, ans) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expression = expr
                            displayResult = ans
                            errorMsg = null
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(expr, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                        Text("= $ans", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedFilesTabContent(
    files: List<FileAttachmentHelper.SavedLocalFile>,
    onDelete: (FileAttachmentHelper.SavedLocalFile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (files.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No saved local files", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Images, PDFs, documents, and generated art attached in chat appear here for offline access and cleanup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(files, key = { it.path }) { f ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (f.isImage) {
                            AsyncImage(
                                model = File(f.path),
                                contentDescription = f.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                f.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${f.folder} • ${formatFileSize(f.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDelete(f) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete file",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    existing: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.let { TaskCategory.fromRaw(it.category) } ?: TaskCategory.DAILY) }
    var priority by remember { mutableStateOf(existing?.let { TaskPriority.fromRaw(it.priority) } ?: TaskPriority.MEDIUM) }
    var dueAtMillis by remember { mutableStateOf(existing?.dueAtMillis) }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Task / Reminder" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Schedule Reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = dueAtMillis == null,
                            onClick = {
                                dueAtMillis = null
                                reminderEnabled = false
                            },
                            label = { Text("None", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                dueAtMillis = System.currentTimeMillis() + 15 * 60_000L
                                reminderEnabled = true
                            },
                            label = { Text("+15m", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                dueAtMillis = System.currentTimeMillis() + 60 * 60_000L
                                reminderEnabled = true
                            },
                            label = { Text("+1h", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                dueAtMillis = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, 1)
                                    set(Calendar.HOUR_OF_DAY, 9)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                }.timeInMillis
                                reminderEnabled = true
                            },
                            label = { Text("Tomorrow 9AM", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (dueAtMillis != null) {
                    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Alert: ${fmt.format(Date(dueAtMillis!!))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val entity = (existing ?: TaskEntity(title = title.trim())).copy(
                        title = title.trim(),
                        description = description.trim(),
                        category = category.raw,
                        priority = priority.raw,
                        dueAtMillis = dueAtMillis,
                        reminderEnabled = reminderEnabled && dueAtMillis != null
                    )
                    onSave(entity)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NoteEditorDialog(
    existing: NoteEntity?,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Offline Note" else "Edit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write note…") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() || content.isNotBlank(),
                onClick = {
                    val entity = (existing ?: NoteEntity(title = title.trim(), content = content.trim())).copy(
                        title = title.trim().ifBlank { "Quick Note" },
                        content = content.trim()
                    )
                    onSave(entity)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
