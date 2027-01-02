package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LocalAppStrings
import com.example.data.local.ConversationEntity
import com.example.ui.AppDestination
import com.example.ui.components.AyBrandLogo
import com.example.ui.components.GalaxyGradientButton
import kotlinx.coroutines.delay

@Composable
fun AySplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(1000)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(320))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AyBrandLogo(
                    size = 112.dp,
                    cornerRadius = 28.dp,
                    showGlow = true
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "AY AI Assistant",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Simple. Smart. Helpful.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB4BDD4)
                )
            }
        }
    }
}

@Composable
fun AySidebarDrawer(
    @Suppress("UNUSED_PARAMETER") conversations: List<ConversationEntity>,
    @Suppress("UNUSED_PARAMETER") archivedConversations: List<ConversationEntity>,
    @Suppress("UNUSED_PARAMETER") activeConversationId: Long?,
    currentDestination: AppDestination,
    @Suppress("UNUSED_PARAMETER") searchQuery: String,
    activeProviderLabel: String,
    isOnline: Boolean,
    @Suppress("UNUSED_PARAMETER") onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSelectConversation: (Long) -> Unit,
    @Suppress("UNUSED_PARAMETER") onRenameConversation: (Long, String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onTogglePin: (ConversationEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleArchive: (ConversationEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onExportConversation: (Long) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDeleteConversation: (Long) -> Unit,
    @Suppress("UNUSED_PARAMETER") onClearAllHistory: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(288.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            // Simple clean brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                AyBrandLogo(size = 38.dp, cornerRadius = 11.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AY AI Assistant",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOnline) activeProviderLabel else "Offline mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            GalaxyGradientButton(
                onClick = onNewChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_chat_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.newChat, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(16.dp))

            DrawerSectionLabel("MAIN")
            DrawerNavItem(Icons.Outlined.Home, strings.navHome, currentDestination == AppDestination.HOME, "nav_home") {
                onNavigate(AppDestination.HOME)
            }
            DrawerNavItem(Icons.Rounded.ChatBubbleOutline, strings.navChat, currentDestination == AppDestination.CHAT, "nav_chat") {
                onNavigate(AppDestination.CHAT)
            }
            DrawerNavItem(Icons.Outlined.Mic, strings.navLiveVoice, currentDestination == AppDestination.VOICE_ORB, "nav_voice_orb") {
                onNavigate(AppDestination.VOICE_ORB)
            }
            DrawerNavItem(Icons.Rounded.History, strings.navHistory, currentDestination == AppDestination.HISTORY, "nav_history") {
                onNavigate(AppDestination.HISTORY)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 10.dp))

            DrawerSectionLabel("TOOLS & STUDY")
            DrawerNavItem(Icons.Outlined.School, strings.navStudyHub, currentDestination == AppDestination.SMART_HUB, "nav_smart_hub") {
                onNavigate(AppDestination.SMART_HUB)
            }
            DrawerNavItem(Icons.Outlined.TaskAlt, strings.navTasksNotes, currentDestination == AppDestination.LIFE_MANAGER, "nav_life_manager") {
                onNavigate(AppDestination.LIFE_MANAGER)
            }
            DrawerNavItem(Icons.Outlined.Build, strings.navSmartTools, currentDestination == AppDestination.TOOLS_CENTER, "nav_tools_center") {
                onNavigate(AppDestination.TOOLS_CENTER)
            }
            DrawerNavItem(Icons.Outlined.AutoAwesome, strings.navImageStudio, currentDestination == AppDestination.IMAGE_STUDIO, "nav_image_studio") {
                onNavigate(AppDestination.IMAGE_STUDIO)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 10.dp))

            DrawerSectionLabel("PREFERENCES")
            DrawerNavItem(Icons.Outlined.Memory, strings.navMemory, currentDestination == AppDestination.MEMORY, "nav_memory") {
                onNavigate(AppDestination.MEMORY)
            }
            DrawerNavItem(Icons.Outlined.Key, strings.navModelsApi, currentDestination == AppDestination.API_PROVIDERS, "nav_api_providers") {
                onNavigate(AppDestination.API_PROVIDERS)
            }
            DrawerNavItem(Icons.Outlined.Security, strings.navPrivacy, currentDestination == AppDestination.PRIVACY_CENTER, "nav_privacy_center") {
                onNavigate(AppDestination.PRIVACY_CENTER)
            }
            DrawerNavItem(Icons.Outlined.Settings, strings.navSettings, currentDestination == AppDestination.SETTINGS, "nav_settings") {
                onNavigate(AppDestination.SETTINGS)
            }
            DrawerNavItem(Icons.Outlined.Info, strings.navAbout, currentDestination == AppDestination.ABOUT, "nav_about") {
                onNavigate(AppDestination.ABOUT)
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
