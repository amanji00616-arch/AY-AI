package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.ReminderScheduler
import com.example.ui.components.AyBrandGradientBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyCenterScreen(
    memoryCount: Int,
    memoryEnabled: Boolean,
    conversationCount: Int,
    savedKeyCount: Int,
    savedFileCount: Int,
    savedFilesBytes: Long,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onOpenMemoryVault: () -> Unit,
    onOpenApiProviders: () -> Unit,
    onOpenFiles: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onClearChatHistory: () -> Unit,
    onClearFileCache: () -> Unit,
    onEraseAllData: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val micGranted = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val notifGranted = remember {
        ReminderScheduler.hasNotificationPermission(context)
    }

    // Zero-permission SAF Backup Export / Import launchers
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    var confirmDialog by remember { mutableStateOf<String?>(null) }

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
                    title = { Text("Privacy & Backup") }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(
                        cornerRadius = 18.dp,
                        contentPadding = 16.dp,
                        accentColorOverride = GalaxyMint.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = GalaxyMint, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Your Data Stays On Your Device", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Chats, memories, tasks, notes, and saved files are stored locally in this app. API keys are encrypted using Android Keystore AES-GCM and are never hardcoded, logged, exported in backups, or placed in chat history.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Backup & Restore (JSON, Zero-Permission SAF, No Secrets)
                item {
                    PrivacySectionCard(
                        title = "Local Backup & Restore",
                        subtitle = "Export or import chats, memories, tasks, notes & study plans (JSON). API keys are NEVER exported.",
                        icon = Icons.Rounded.Backup,
                        accentColor = GalaxyCyan
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { exportBackupLauncher.launch("ay-ai-backup.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export")
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }
                    }
                }

                item {
                    PrivacySectionCard(
                        title = "Memory & Chat History",
                        subtitle = "$memoryCount saved memories (${if (memoryEnabled) "ON" else "OFF"}) • $conversationCount conversations",
                        icon = Icons.Rounded.Psychology,
                        accentColor = GalaxyLavender
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenMemoryVault, modifier = Modifier.weight(1f)) {
                                Text("Manage Memory")
                            }
                            OutlinedButton(
                                onClick = { confirmDialog = "chats" },
                                enabled = conversationCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear Chats")
                            }
                        }
                    }
                }

                item {
                    PrivacySectionCard(
                        title = "API Key Storage",
                        subtitle = "$savedKeyCount custom API key(s) saved securely via Android Keystore AES-GCM",
                        icon = Icons.Rounded.Key,
                        accentColor = SkyBlue
                    ) {
                        OutlinedButton(onClick = onOpenApiProviders, modifier = Modifier.fillMaxWidth()) {
                            Text("Manage API Keys & Endpoints")
                        }
                    }
                }

                item {
                    PrivacySectionCard(
                        title = "Local Files & Cache",
                        subtitle = "$savedFileCount file(s) • ${formatFileSize(savedFilesBytes)} on device",
                        icon = Icons.Rounded.FolderOpen,
                        accentColor = GalaxyTeal
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenFiles, modifier = Modifier.weight(1f)) {
                                Text("View Files")
                            }
                            OutlinedButton(
                                onClick = { confirmDialog = "files" },
                                enabled = savedFileCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear Files")
                            }
                        }
                    }
                }

                item {
                    GlassCard(
                        cornerRadius = 18.dp,
                        contentPadding = 16.dp,
                        accentColorOverride = RoyalPurple.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("App Permissions", style = MaterialTheme.typography.titleMedium)
                            PermissionStatusRow(
                                icon = Icons.Rounded.Mic,
                                label = "Microphone (Voice Input)",
                                granted = micGranted
                            )
                            PermissionStatusRow(
                                icon = Icons.Rounded.Notifications,
                                label = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    "Notifications (Task Reminders)"
                                } else {
                                    "Notifications (Enabled by OS)"
                                },
                                granted = notifGranted
                            )
                            Text(
                                "Photos, documents & backups use Android's zero-permission Photo Picker and SAF file picker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Android App Permissions")
                            }
                        }
                    }
                }

                item {
                    GlassCard(
                        cornerRadius = 18.dp,
                        contentPadding = 16.dp,
                        accentColorOverride = NeonPink.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Delete All Personal Data", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Permanently deletes all chats, memories, tasks, notes, saved files, custom API keys, and app preferences from this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { confirmDialog = "all" },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Erase Everything")
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDialog != null) {
        val mode = confirmDialog
        AlertDialog(
            onDismissRequest = { confirmDialog = null },
            title = {
                Text(
                    when (mode) {
                        "chats" -> "Clear All Chat History?"
                        "files" -> "Delete Saved Local Files?"
                        else -> "Erase All Personal Data?"
                    }
                )
            },
            text = {
                Text(
                    when (mode) {
                        "chats" -> "All saved conversations will be permanently removed. API keys, tasks, notes, and memories remain."
                        "files" -> "All locally cached attachments and generated images inside this app will be deleted."
                        else -> "This permanently removes everything stored locally by AY AI Assistant, including keys, memories, chats, tasks, notes, and files."
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmDialog = null
                        when (mode) {
                            "chats" -> onClearChatHistory()
                            "files" -> onClearFileCache()
                            else -> onEraseAllData()
                        }
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialog = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PrivacySectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color = ElectricBlue,
    content: @Composable () -> Unit
) {
    GlassCard(
        cornerRadius = 18.dp,
        contentPadding = 16.dp,
        accentColorOverride = accentColor.copy(alpha = 0.52f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    granted: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Surface(
            color = if (granted) SuccessMint.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.18f),
            shape = CircleShape,
            border = BorderStroke(0.6.dp, if (granted) SuccessMint.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f))
        ) {
            Text(
                text = if (granted) "GRANTED" else "NOT SET",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (granted) SuccessMint else WarningAmber,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
