package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.CryptoManager
import com.example.data.local.ApiProviderEntity
import com.example.data.local.ProviderType
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiProvidersScreen(
    providers: List<ApiProviderEntity>,
    testingProviderId: Long?,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onActivate: (Long) -> Unit,
    onTest: (ApiProviderEntity) -> Unit,
    onSave: (
        existingId: Long?,
        name: String,
        type: ProviderType,
        baseUrl: String,
        modelId: String,
        imageModelId: String,
        plainApiKey: String?,
        supportsVision: Boolean,
        supportsImageGen: Boolean,
        makeActive: Boolean
    ) -> Unit,
    onDelete: (Long) -> Unit
) {
    BackHandler { onBack() }

    var editingProvider by remember { mutableStateOf<ApiProviderEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val builtInNeedsConfig = remember(providers) {
        providers.firstOrNull { it.isBuiltIn }?.lastTestStatus == "error"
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
                title = { Text("API Management") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProvider = null
                    showEditor = true
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_api_provider_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add API provider")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (builtInNeedsConfig) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Use Your Own Gemini API Key",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "This APK was built without app/google-services.json, so Built-in Gemini (Firebase) is unavailable. Add your own Google Gemini API key below to chat immediately — no Firebase required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    editingProvider = com.example.core.AyIdentityHelper.createByoGeminiTemplate()
                                    showEditor = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Add Google Gemini API Key")
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Bring Your Own API Keys",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Keys are encrypted locally with Android Keystore AES-GCM and are never hardcoded, logged, or placed in URLs. Device-side keys are still accessible to someone with full unlocked device access — for shared/production apps, route requests through your own secure backend proxy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(providers, key = { it.id }) { provider ->
                ProviderCard(
                    provider = provider,
                    isTesting = testingProviderId == provider.id,
                    onActivate = { onActivate(provider.id) },
                    onTest = { onTest(provider) },
                    onEdit = {
                        editingProvider = provider
                        showEditor = true
                    },
                    onDelete = { onDelete(provider.id) }
                )
            }
        }
    }

    if (showEditor) {
        ProviderEditorDialog(
            existing = editingProvider,
            onDismiss = { showEditor = false },
            onSave = { name, type, baseUrl, modelId, imgModelId, key, vision, imgGen, active ->
                onSave(
                    editingProvider?.id?.takeIf { it > 0L },
                    name,
                    type,
                    baseUrl,
                    modelId,
                    imgModelId,
                    key,
                    vision,
                    imgGen,
                    active
                )
                showEditor = false
            }
        )
    }
}

@Composable
private fun ProviderCard(
    provider: ApiProviderEntity,
    isTesting: Boolean,
    onActivate: () -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val type = ProviderType.fromRaw(provider.providerType)
    val hasKey = provider.isBuiltIn || provider.encryptedApiKey.isNotBlank()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (provider.isActive) 1.5.dp else 1.dp,
            color = if (provider.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!provider.isActive) onActivate() }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(provider.name, style = MaterialTheme.typography.titleMedium)
                        if (provider.isActive) {
                            Surface(
                                color = SuccessMint.copy(alpha = 0.2f),
                                shape = CircleShape
                            ) {
                                Text(
                                    "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessMint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "${type.displayName} • ${provider.modelId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!provider.isBuiltIn) {
                Text(
                    text = "Base URL: ${provider.baseUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (hasKey) "API Key: Configured (encrypted locally)" else "API Key: Missing",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasKey) SuccessMint else WarningAmber
                )
            }

            if (provider.lastTestMessage.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (provider.lastTestStatus) {
                            "ok" -> Icons.Rounded.CheckCircle
                            "error" -> Icons.Rounded.ErrorOutline
                            else -> Icons.Rounded.NetworkCheck
                        },
                        contentDescription = null,
                        tint = when (provider.lastTestStatus) {
                            "ok" -> SuccessMint
                            "error" -> ErrorCoral
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = provider.lastTestMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!provider.isActive) {
                    Button(onClick = onActivate, modifier = Modifier.height(40.dp)) {
                        Text("Use", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onTest,
                    enabled = !isTesting,
                    modifier = Modifier.height(40.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Testing…", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Text("Test", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit provider")
                }
                if (!provider.isBuiltIn) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete provider",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderEditorDialog(
    existing: ApiProviderEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        type: ProviderType,
        baseUrl: String,
        modelId: String,
        imageModelId: String,
        plainApiKey: String?,
        supportsVision: Boolean,
        supportsImageGen: Boolean,
        makeActive: Boolean
    ) -> Unit
) {
    val isBuiltIn = existing?.isBuiltIn == true
    var selectedType by remember {
        mutableStateOf(existing?.let { ProviderType.fromRaw(it.providerType) } ?: ProviderType.OPENAI_COMPATIBLE)
    }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: selectedType.defaultBaseUrl) }
    var modelId by remember { mutableStateOf(existing?.modelId ?: selectedType.defaultModel) }
    var imageModelId by remember { mutableStateOf(existing?.imageModelId ?: "") }
    var apiKey by remember {
        mutableStateOf(existing?.encryptedApiKey?.let { if (it.isNotBlank()) CryptoManager.decrypt(it) else "" } ?: "")
    }
    var showKey by remember { mutableStateOf(false) }
    var supportsVision by remember { mutableStateOf(existing?.supportsVision ?: true) }
    var supportsImageGen by remember { mutableStateOf(existing?.supportsImageGen ?: false) }
    var makeActive by remember { mutableStateOf(existing?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add AI Provider" else "Edit ${existing.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isBuiltIn) {
                    Text("Provider Type", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ProviderType.GEMINI_REST, ProviderType.OPENAI_COMPATIBLE, ProviderType.CUSTOM).forEach { pt ->
                            FilterChip(
                                selected = selectedType == pt,
                                onClick = {
                                    selectedType = pt
                                    if (existing == null) {
                                        baseUrl = pt.defaultBaseUrl
                                        modelId = pt.defaultModel
                                    }
                                },
                                label = {
                                    Text(
                                        when (pt) {
                                            ProviderType.GEMINI_REST -> "Gemini"
                                            ProviderType.OPENAI_COMPATIBLE -> "OpenAI"
                                            else -> "Custom"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isBuiltIn) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("API Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID") },
                    supportingText = if (isBuiltIn) {
                        { Text("Supported: gemini-4-hydrogen, gemini-3.5-flash-lite, gemini-3.8-flash") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isBuiltIn && selectedType == ProviderType.GEMINI_REST) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.5-flash-lite").forEach { preset ->
                            FilterChip(
                                selected = modelId == preset,
                                onClick = { modelId = preset },
                                label = {
                                    Text(
                                        preset.removePrefix("gemini-"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = imageModelId,
                    onValueChange = { imageModelId = it },
                    label = { Text("Image Model ID (Optional)") },
                    placeholder = { Text(if (isBuiltIn) "gemini-nano-banana-2.1" else "e.g. gpt-image-1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isBuiltIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Supports Vision (Images)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = supportsVision, onCheckedChange = { supportsVision = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Supports Image Generation", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = supportsImageGen, onCheckedChange = { supportsImageGen = it })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Set as Active Provider", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = makeActive, onCheckedChange = { makeActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        selectedType,
                        baseUrl,
                        modelId,
                        imageModelId,
                        if (isBuiltIn) null else apiKey,
                        if (isBuiltIn) true else supportsVision,
                        if (isBuiltIn) true else supportsImageGen,
                        makeActive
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
