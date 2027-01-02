package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.LocalAppStrings
import com.example.data.ai.ImageStudioErrorType
import com.example.data.files.FileAttachmentHelper
import com.example.data.local.ApiProviderEntity
import com.example.data.local.GeneratedImageEntity
import com.example.ui.ImageStudioUiState
import com.example.ui.components.AyAiOrb
import com.example.ui.components.OrbState
import java.io.File

private val QUICK_EDIT_PROMPTS = listOf(
    "Make it anime style",
    "Change the background",
    "Improve lighting",
    "Make it cinematic",
    "Convert to cartoon",
    "Improve image quality"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageStudioScreen(
    uiState: ImageStudioUiState,
    selectedTab: Int,
    prompt: String,
    gallery: List<GeneratedImageEntity>,
    activeProvider: ApiProviderEntity?,
    editSourceBitmap: Bitmap?,
    editSourceLabel: String,
    capturedPreviewBitmap: Bitmap?,
    capturedPreviewPath: String?,
    isDecodingCameraPhoto: Boolean,
    isCameraLaunchInFlight: Boolean,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onPromptChange: (String) -> Unit,
    onBeginCameraCapture: (String) -> Unit,
    onCameraLaunchFailed: () -> Unit,
    onCameraCaptureResult: (Boolean) -> Unit,
    onAcceptCapturedPhoto: () -> Unit,
    onDiscardCapturedPhoto: (forRetake: Boolean) -> Unit,
    onPickEditImage: (Uri) -> Unit,
    onSetEditImageFromFile: (String, String) -> Unit,
    onClearEditImage: () -> Unit,
    onGenerate: (prompt: String, isEditMode: Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenApiProviders: () -> Unit,
    onSaveToGallery: (GeneratedImageEntity) -> Unit,
    onShareImage: (GeneratedImageEntity) -> Unit,
    onDeleteImage: (GeneratedImageEntity) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var cameraPermissionDenied by remember { mutableStateOf(false) }
    var previewModalItem by remember { mutableStateOf<GeneratedImageEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSelectTab(1)
            cameraPermissionDenied = false
            onPickEditImage(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraPermissionDenied = false
        }
        onCameraCaptureResult(success)
    }

    val launchCameraCapture: () -> Unit = {
        if (!isCameraLaunchInFlight && !isDecodingCameraPhoto) {
            try {
                val file = FileAttachmentHelper.createCameraCaptureFile(context)
                onBeginCameraCapture(file.absolutePath)
                val uri = FileAttachmentHelper.createCameraCaptureUri(context, file)
                takePictureLauncher.launch(uri)
            } catch (_: Exception) {
                onCameraLaunchFailed()
                onToast(strings.cameraUnavailableToast)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            launchCameraCapture()
        } else {
            cameraPermissionDenied = true
        }
    }

    val onTakePhotoClick: () -> Unit = {
        if (!isCameraLaunchInFlight && !isDecodingCameraPhoto) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                cameraPermissionDenied = false
                launchCameraCapture()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    val isEditTab = selectedTab == 1
    val canSubmit = uiState !is ImageStudioUiState.Loading &&
        prompt.isNotBlank() &&
        (!isEditTab || editSourceBitmap != null)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (showMenuButton) {
                        IconButton(onClick = onOpenMenu) {
                            Icon(Icons.Rounded.Menu, contentDescription = strings.openMenu)
                        }
                    }
                },
                title = { Text(strings.imageStudioTitle, fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Simple Generate / Edit selector + Prompt card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AyAiOrb(
                                size = 34.dp,
                                state = if (uiState is ImageStudioUiState.Loading) OrbState.GENERATING else OrbState.IDLE,
                                showMonogram = false
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEditTab) strings.editImageTab else strings.generateImageTab,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${strings.modelLabel}: ${activeProvider?.imageModelId?.ifBlank { strings.notConfigured } ?: strings.notConfigured}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Segmented mode toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudioModeButton(
                                label = strings.generateImageTab,
                                selected = !isEditTab,
                                testTag = "tab_generate_image",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectTab(0) }
                            )
                            StudioModeButton(
                                label = strings.editImageTab,
                                selected = isEditTab,
                                testTag = "tab_edit_image",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectTab(1) }
                            )
                        }

                        if (isEditTab) {
                            // Direct Camera + Gallery actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onTakePhotoClick,
                                    enabled = !isCameraLaunchInFlight && !isDecodingCameraPhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("take_photo_button")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.takePhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("choose_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.chooseFromGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            if (cameraPermissionDenied) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = strings.cameraPermissionDeniedTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = strings.cameraPermissionDeniedBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            if (editSourceBitmap != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        bitmap = editSourceBitmap.asImageBitmap(),
                                        contentDescription = strings.editingSource,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.editingSource, style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            editSourceLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = onClearEditImage) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.removeImage)
                                    }
                                }
                            } else {
                                Text(
                                    text = strings.noSourcePhotoHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QUICK_EDIT_PROMPTS) { suggestion ->
                                    FilterChip(
                                        selected = prompt.equals(suggestion, ignoreCase = true),
                                        onClick = { onPromptChange(suggestion) },
                                        label = { Text(suggestion, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = prompt,
                            onValueChange = onPromptChange,
                            label = { Text(strings.enterYourPrompt) },
                            placeholder = {
                                if (isEditTab) Text(strings.editPromptHint)
                            },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("image_prompt_input")
                        )

                        Button(
                            onClick = {
                                when {
                                    prompt.isBlank() -> onToast(strings.enterPromptToast)
                                    isEditTab && editSourceBitmap == null -> onToast(strings.selectPhotoFirstToast)
                                    else -> onGenerate(prompt, isEditTab)
                                }
                            },
                            enabled = uiState !is ImageStudioUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("generate_image_button")
                        ) {
                            Icon(
                                if (isEditTab) Icons.Rounded.Edit else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEditTab) strings.applyEditButton else strings.generateButton,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Status / Result area
            item {
                when (uiState) {
                    is ImageStudioUiState.Loading -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AyAiOrb(size = 92.dp, state = OrbState.GENERATING)
                                Spacer(Modifier.height(16.dp))
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (isEditTab) strings.editingStatus else strings.generatingStatus,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.generatingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is ImageStudioUiState.Error -> {
                        val errorHeading = when (uiState.errorType) {
                            ImageStudioErrorType.INVALID_API_KEY -> strings.errorInvalidApiKey
                            ImageStudioErrorType.UNSUPPORTED_MODEL -> strings.errorUnsupportedModel
                            ImageStudioErrorType.INSUFFICIENT_QUOTA -> strings.errorInsufficientQuota
                            ImageStudioErrorType.NETWORK_ERROR -> strings.errorNetwork
                            ImageStudioErrorType.EDIT_FAILED -> strings.errorEditingFailed
                            ImageStudioErrorType.CAMERA_PERMISSION_DENIED -> strings.cameraPermissionDeniedTitle
                            ImageStudioErrorType.GENERATION_FAILED -> if (uiState.isEdit) strings.errorEditingFailed else strings.errorGenerationFailed
                        }
                        val showApiSettingsButton = uiState.errorType in setOf(
                            ImageStudioErrorType.INVALID_API_KEY,
                            ImageStudioErrorType.UNSUPPORTED_MODEL,
                            ImageStudioErrorType.INSUFFICIENT_QUOTA
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.58f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .testTag("image_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = errorHeading,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "${strings.modelLabel}: ${activeProvider?.imageModelId?.ifBlank { strings.notConfigured } ?: strings.notConfigured}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = uiState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (uiState.isZeroQuota || !uiState.isRetryable) {
                                        if (showApiSettingsButton) {
                                            Button(
                                                onClick = onOpenApiProviders,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("open_api_settings_button")
                                            ) {
                                                Text(strings.manageProvidersButton)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                if (prompt.isNotBlank()) onGenerate(prompt, isEditTab) else onRetry()
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("image_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.tryAgain)
                                        }
                                        if (showApiSettingsButton) {
                                            OutlinedButton(
                                                onClick = onOpenApiProviders,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("open_api_settings_button")
                                            ) {
                                                Text(strings.manageProvidersButton)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is ImageStudioUiState.Success -> {
                        GeneratedImageCard(
                            item = uiState.image,
                            isFeatured = true,
                            onPreview = { previewModalItem = uiState.image },
                            onEditAgain = {
                                onSelectTab(1)
                                onSetEditImageFromFile(uiState.image.localPath, "Generated image")
                            },
                            onSave = { onSaveToGallery(uiState.image) },
                            onShare = { onShareImage(uiState.image) },
                            onDelete = { onDeleteImage(uiState.image) },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    is ImageStudioUiState.Idle -> {
                        if (canSubmit.not()) {
                            Box(
                                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.imageIdleHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (gallery.isNotEmpty()) {
                item {
                    Text(
                        text = strings.savedCreations,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
                items(gallery, key = { it.id }) { img ->
                    GeneratedImageCard(
                        item = img,
                        isFeatured = false,
                        onPreview = { previewModalItem = img },
                        onEditAgain = {
                            onSelectTab(1)
                            onSetEditImageFromFile(img.localPath, img.prompt.take(28).ifBlank { "Saved image" })
                        },
                        onSave = { onSaveToGallery(img) },
                        onShare = { onShareImage(img) },
                        onDelete = { onDeleteImage(img) },
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }
        }
    }

    // Off-main-thread decoding / persistence indicator for captured camera photos
    if (isDecodingCameraPhoto && capturedPreviewBitmap == null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(strings.capturedPhotoPreview) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = "Processing photo safely…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Captured Photo Preview Dialog with Retake / Use Photo
    val previewBmp = capturedPreviewBitmap
    val previewPath = capturedPreviewPath
    if (previewBmp != null && !previewPath.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = {
                if (!isDecodingCameraPhoto) {
                    onDiscardCapturedPhoto(false)
                }
            },
            title = { Text(strings.capturedPhotoPreview) },
            text = {
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = strings.capturedPhotoPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                )
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onDiscardCapturedPhoto(true)
                        onTakePhotoClick()
                    },
                    enabled = !isDecodingCameraPhoto,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("retake_photo_button")
                ) {
                    Text(strings.retakePhoto)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAcceptCapturedPhoto() },
                    enabled = !isDecodingCameraPhoto,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("use_photo_button")
                ) {
                    Text(if (isDecodingCameraPhoto) "Saving…" else strings.usePhoto)
                }
            }
        )
    }

    // Full-screen Image Preview Modal
    previewModalItem?.let { item ->
        Dialog(
            onDismissRequest = { previewModalItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
            ) {
                AsyncImage(
                    model = File(item.localPath),
                    contentDescription = item.prompt,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 72.dp)
                )
                IconButton(
                    onClick = { previewModalItem = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel, tint = Color.White)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSelectTab(1)
                            onSetEditImageFromFile(item.localPath, item.prompt.take(28).ifBlank { "Saved image" })
                            previewModalItem = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.editAgain, color = Color.White)
                    }
                    Button(
                        onClick = { onSaveToGallery(item) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.saveImage)
                    }
                    IconButton(onClick = { onShareImage(item) }) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.shareImage, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioModeButton(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GeneratedImageCard(
    item: GeneratedImageEntity,
    isFeatured: Boolean,
    onPreview: () -> Unit,
    onEditAgain: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (isFeatured) 1.5.dp else 1.dp,
            if (isFeatured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            AsyncImage(
                model = File(item.localPath),
                contentDescription = item.prompt,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .clickable(onClick = onPreview)
            )
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.modelUsed}${if (item.isEdit) " • ${strings.editTag}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.previewLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onEditAgain,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.editAgain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = onSave,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.shareImage)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteLabel,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
