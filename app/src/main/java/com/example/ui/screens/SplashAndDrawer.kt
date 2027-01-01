package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ConversationEntity
import com.example.ui.AppDestination
import com.example.ui.components.AyBrandLogo
import com.example.ui.components.GalaxyGradientButton
import com.example.ui.theme.DarkPurpleBg
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.LocalGalaxyTokens
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold
import kotlinx.coroutines.delay

@Composable
fun AySplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(1300)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            DarkPurpleBg,
                            DeepSpace,
                            MidnightNavy
                        )
                    )
                )
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AyBrandLogo(
                    size = 148.dp,
                    cornerRadius = 34.dp,
                    showNeonBorder = true,
                    showGlow = true
                )
                Spacer(Modifier.height(26.dp))
                Text(
                    text = "AY AI",
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = 2.sp
                    ),
                    color = Color(0xFFF5F7FF)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Personal Intelligence • Offline Tools • Voice • Code",
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyBlue
                )
            }
        }
    }
}

@Composable
fun AySidebarDrawer(
    conversations: List<ConversationEntity>,
    archivedConversations: List<ConversationEntity>,
    activeConversationId: Long?,
    currentDestination: AppDestination,
    searchQuery: String,
    activeProviderLabel: String,
    isOnline: Boolean,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onRenameConversation: (Long, String) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onToggleArchive: (ConversationEntity) -> Unit,
    onExportConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    var renamingTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }

    val visibleList = if (showArchived) archivedConversations else conversations

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(304.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                AyBrandLogo(size = 40.dp, cornerRadius = 11.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AY AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeProviderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                OnlineStatusPill(isOnline = isOnline)
            }

            Spacer(Modifier.height(12.dp))

            // Primary New Chat button with Galaxy Gradient
            GalaxyGradientButton(
                onClick = onNewChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_chat_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Chat", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(12.dp))

            // Search box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search chats…", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Search conversations",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_conversations_input")
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showArchived) "ARCHIVED (${archivedConversations.size})" else "CONVERSATIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    if (archivedConversations.isNotEmpty() || showArchived) {
                        TextButton(onClick = { showArchived = !showArchived }) {
                            Text(
                                text = if (showArchived) "Active" else "Archived",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (!showArchived && conversations.isNotEmpty()) {
                        TextButton(
                            onClick = { confirmClearHistory = true },
                            modifier = Modifier.testTag("clear_all_history_button")
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (visibleList.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    showArchived -> "No archived conversations."
                                    searchQuery.isBlank() -> "No conversations yet.\nStart a chat with AY!"
                                    else -> "No matching chats."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(visibleList, key = { it.id }) { convo ->
                        ConversationRowItem(
                            conversation = convo,
                            isSelected = currentDestination == AppDestination.CHAT && convo.id == activeConversationId,
                            onSelect = { onSelectConversation(convo.id) },
                            onRename = {
                                renameInput = convo.title
                                renamingTarget = convo
                            },
                            onTogglePin = { onTogglePin(convo) },
                            onToggleArchive = { onToggleArchive(convo) },
                            onExport = { onExportConversation(convo.id) },
                            onDelete = { onDeleteConversation(convo.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))

            // Module Navigation with category-coded Galaxy accents
            DrawerNavItem(
                icon = Icons.Outlined.Home,
                label = "Home Dashboard",
                selected = currentDestination == AppDestination.HOME,
                accentColor = ElectricBlue,
                testTag = "nav_home",
                onClick = { onNavigate(AppDestination.HOME) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Mic,
                label = "AY Voice Orb",
                selected = currentDestination == AppDestination.VOICE_ORB,
                accentColor = NeonPink,
                testTag = "nav_voice_orb",
                onClick = { onNavigate(AppDestination.VOICE_ORB) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.School,
                label = "Smart Hub & Study",
                selected = currentDestination == AppDestination.SMART_HUB,
                accentColor = SoftGold,
                testTag = "nav_smart_hub",
                onClick = { onNavigate(AppDestination.SMART_HUB) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.TaskAlt,
                label = "Life & Study Planner",
                selected = currentDestination == AppDestination.LIFE_MANAGER,
                accentColor = GalaxyTeal,
                testTag = "nav_life_manager",
                onClick = { onNavigate(AppDestination.LIFE_MANAGER) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Build,
                label = "Smart Tools & Focus",
                selected = currentDestination == AppDestination.TOOLS_CENTER,
                accentColor = RoyalPurple,
                testTag = "nav_tools_center",
                onClick = { onNavigate(AppDestination.TOOLS_CENTER) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.AutoAwesome,
                label = "Image Studio",
                selected = currentDestination == AppDestination.IMAGE_STUDIO,
                accentColor = NeonPink,
                testTag = "nav_image_studio",
                onClick = { onNavigate(AppDestination.IMAGE_STUDIO) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Memory,
                label = "Memory Vault",
                selected = currentDestination == AppDestination.MEMORY,
                accentColor = GalaxyLavender,
                testTag = "nav_memory",
                onClick = { onNavigate(AppDestination.MEMORY) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Key,
                label = "API Management",
                selected = currentDestination == AppDestination.API_PROVIDERS,
                accentColor = SkyBlue,
                testTag = "nav_api_providers",
                onClick = { onNavigate(AppDestination.API_PROVIDERS) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Security,
                label = "Privacy Center",
                selected = currentDestination == AppDestination.PRIVACY_CENTER,
                accentColor = GalaxyMint,
                testTag = "nav_privacy_center",
                onClick = { onNavigate(AppDestination.PRIVACY_CENTER) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Settings,
                label = "Settings & Themes",
                selected = currentDestination == AppDestination.SETTINGS,
                accentColor = GalaxyCyan,
                testTag = "nav_settings",
                onClick = { onNavigate(AppDestination.SETTINGS) }
            )
            DrawerNavItem(
                icon = Icons.Outlined.Info,
                label = "Profile, Help & About",
                selected = currentDestination == AppDestination.ABOUT,
                accentColor = SoftGold,
                testTag = "nav_about",
                onClick = { onNavigate(AppDestination.ABOUT) }
            )
        }
    }

    if (renamingTarget != null) {
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = renamingTarget
                    if (target != null) onRenameConversation(target.id, renameInput)
                    renamingTarget = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("Clear Chat History?") },
            text = {
                Text("This removes all saved conversations from this device. Your saved API keys and memories will stay untouched.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmClearHistory = false
                        onClearAllHistory()
                    }
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConversationRowItem(
    conversation: ConversationEntity,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent
    val border = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (conversation.isPinned) Icons.Rounded.PushPin else Icons.Rounded.ChatBubbleOutline,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = conversation.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Conversation options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (conversation.isPinned) "Unpin" else "Pin to top") },
                    leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onTogglePin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (conversation.isArchived) "Unarchive" else "Archive") },
                    leadingIcon = {
                        Icon(
                            if (conversation.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleArchive()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Export / Share") },
                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onExport()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color = LocalGalaxyTokens.current.primary,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalGalaxyTokens.current
    val shape = RoundedCornerShape(12.dp)
    val effectiveAccent = if (tokens.isLight && accentColor == SoftGold) Color(0xFFB37B00) else accentColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(
                            effectiveAccent.copy(alpha = if (tokens.isLight) 0.16f else 0.24f),
                            tokens.secondary.copy(alpha = if (tokens.isLight) 0.08f else 0.14f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) {
                    Modifier.border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                effectiveAccent.copy(alpha = 0.65f),
                                tokens.secondary.copy(alpha = 0.35f)
                            )
                        ),
                        shape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) effectiveAccent else effectiveAccent.copy(alpha = if (tokens.isLight) 0.78f else 0.72f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        )
    }
}
