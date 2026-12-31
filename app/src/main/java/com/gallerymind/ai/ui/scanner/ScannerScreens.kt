package com.gallerymind.ai.ui.scanner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.gallerymind.ai.core.permissions.PermissionHelper
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.ui.ScanUiState
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.ButtonVisualState
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.ErrorState
import com.gallerymind.ai.ui.components.GalleryMindSearchBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientAIButton
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.CyanAccent
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import java.io.File

/**
 * SCREEN 12 — AI SCAN
 */
@Composable
fun AiScanScreen(
    allMedia: List<MediaItemEntity>,
    screenshots: List<MediaItemEntity>,
    selectedMediaId: Long?,
    onBack: () -> Unit,
    onSelectMedia: (Long) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onPickImage: (Uri) -> Unit,
    onCreateCaptureOutput: () -> Pair<File, Uri>,
    onRegisterCapture: (Uri, (Long) -> Unit) -> Unit,
    onStartScan: (Long) -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors
    var inputSource by remember { mutableStateOf("Screenshot") }
    var showCameraDialog by remember { mutableStateOf(false) }

    val selected = remember(allMedia, screenshots, selectedMediaId) {
        allMedia.firstOrNull { it.id == selectedMediaId }
            ?: screenshots.firstOrNull()
            ?: allMedia.firstOrNull()
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickImage(uri) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCameraDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "AI Scan", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 10.dp)
        ) {
            Text("What would you like\nto analyse?", style = GmType.LargeHeading, color = colors.ink)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = "Gallery",
                    selected = inputSource == "Gallery",
                    onClick = {
                        inputSource = "Gallery"
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Screenshot",
                    selected = inputSource == "Screenshot",
                    onClick = {
                        inputSource = "Screenshot"
                        onOpenScreenshots()
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Capture",
                    selected = inputSource == "Capture",
                    onClick = {
                        inputSource = "Capture"
                        if (PermissionHelper.hasCameraPermission(context)) {
                            showCameraDialog = true
                        } else {
                            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(18.dp))
            SectionHeader(title = if (selected?.isScreenshot == true) "Selected screenshot" else "Selected image")
            Spacer(Modifier.height(8.dp))

            if (selected != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.docBlueBg)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = Uri.parse(selected.contentUri),
                        contentDescription = selected.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                }
            } else {
                EmptyState(
                    title = "No image selected",
                    subtitle = "Choose a screenshot using Gallery Picker or capture a notice with the camera.",
                    icon = GmIcons.Camera,
                    actionText = "Pick Image",
                    onAction = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader(title = "Recent images", actionLabel = "See all", onAction = onOpenGallery)
            Spacer(Modifier.height(8.dp))
            val recent = (screenshots + allMedia).distinctBy { it.id }.take(3)
            if (recent.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                    recent.forEach { item ->
                        PhotoThumbnail(
                            uri = item.contentUri,
                            contentDescription = item.displayName,
                            isSelected = item.id == selected?.id,
                            selectionMode = item.id == selected?.id,
                            onClick = { onSelectMedia(item.id) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                        )
                    }
                    repeat((3 - recent.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(22.dp))
            GradientAIButton(
                text = "Analyse image",
                state = if (selected != null) ButtonVisualState.DEFAULT else ButtonVisualState.DISABLED,
                leadingIcon = GmIcons.Scan,
                onClick = { selected?.let { onStartScan(it.id) } }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCameraDialog) {
        CameraCaptureDialog(
            onCreateOutput = onCreateCaptureOutput,
            onCaptured = { uri ->
                showCameraDialog = false
                onRegisterCapture(uri) { newId -> onStartScan(newId) }
            },
            onDismiss = { showCameraDialog = false }
        )
    }
}

/**
 * Real CameraX Preview & Capture Dialog
 */
@Composable
fun CameraCaptureDialog(
    onCreateOutput: () -> Pair<File, Uri>,
    onCaptured: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = GalleryMindTokens.colors
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            }.onFailure {
                cameraError = "Camera unavailable on this device. Please choose an image from Gallery."
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { future.get().unbindAll() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Camera preview", style = GmType.AppBarTitle, color = colors.ink)
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (cameraError != null) {
                        Text(
                            cameraError!!,
                            style = GmType.Body,
                            color = Color.White,
                            modifier = Modifier.padding(20.dp)
                        )
                    } else {
                        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = if (isCapturing) "Capturing..." else "Scan",
                    state = when {
                        cameraError != null -> ButtonVisualState.DISABLED
                        isCapturing -> ButtonVisualState.LOADING
                        else -> ButtonVisualState.DEFAULT
                    },
                    onClick = {
                        isCapturing = true
                        val (file, uri) = onCreateOutput()
                        val options = ImageCapture.OutputFileOptions.Builder(file).build()
                        imageCapture.takePicture(
                            options,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    isCapturing = false
                                    onCaptured(uri)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    isCapturing = false
                                    cameraError = "Capture failed: ${exception.message ?: "unknown error"}"
                                }
                            }
                        )
                    }
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton(text = "Cancel", onClick = onDismiss)
            }
        }
    }
}

/**
 * SCREEN 13 — AI SCANNING
 */
@Composable
fun AiScanningScreen(
    media: MediaItemEntity?,
    scanState: ScanUiState,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val scanY by rememberInfiniteTransition(label = "scanningAnim").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "lineY"
    )
    val stages = listOf(
        "Reading image",
        "Recognising text",
        "Identifying important information",
        "Detecting dates and tasks",
        "Preparing suggestions"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        CustomTopAppBar(title = "Scanning", onBack = onCancel)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp)
        ) {
            Text("Reading your image", style = GmType.LargeHeading, color = colors.ink)
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.docBlueBg)
            ) {
                if (media != null) {
                    AsyncImage(
                        model = Uri.parse(media.contentUri),
                        contentDescription = media.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                }
                if (scanState.isScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .offset { IntOffset(0, (16.dp + (176.dp * scanY)).roundToPx()) }
                            .clip(RoundedCornerShape(2.dp))
                            .background(CyanAccent)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Gradient progress bar matching Figma `Progress` component
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.track)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scanState.progress.fraction.coerceIn(0.05f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BrandGradientBrush)
                )
            }

            Spacer(Modifier.height(24.dp))

            if (scanState.error != null) {
                ErrorState(message = scanState.error, onRetry = onRetry)
                Spacer(Modifier.height(18.dp))
            } else {
                stages.forEachIndexed { idx, label ->
                    val completed = idx < scanState.progress.stageIndex || scanState.progress.fraction >= 1f
                    val active = idx == scanState.progress.stageIndex && scanState.isScanning
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                completed -> GmIcons.Check
                                active -> GmIcons.Scan
                                else -> GmIcons.Time
                            },
                            contentDescription = null,
                            tint = when {
                                completed -> colors.positive
                                active -> colors.aiPurple
                                else -> colors.caption
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = label,
                            style = GmType.BodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) colors.aiPurple else colors.ink
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            SecondaryButton(text = "Cancel", onClick = onCancel)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * SCREEN 14 — SNAPACTION AI RESULTS
 */
@Composable
fun SnapActionResultScreen(
    media: MediaItemEntity?,
    analysis: ScreenshotAnalysisEntity?,
    hideSensitivePreviews: Boolean,
    backendEnhanceAvailable: Boolean = false,
    isEnhancingBackend: Boolean = false,
    onBack: () -> Unit,
    onCreateTask: (Long) -> Unit,
    onSetReminder: (Long) -> Unit,
    onViewExtractedText: (Long) -> Unit,
    onDismissSuggestion: (Long) -> Unit,
    onRescan: (Long) -> Unit,
    onEnhanceWithBackend: (Long) -> Unit = {},
) {
    val colors = GalleryMindTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "SnapAction AI", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp)
        ) {
            Text("Here's What I Found", style = GmType.LargeHeading, color = colors.ink)
            Spacer(Modifier.height(14.dp))

            if (media != null) {
                PhotoThumbnail(
                    uri = media.contentUri,
                    contentDescription = media.displayName,
                    blurSensitive = hideSensitivePreviews && analysis?.hasSensitiveInfo == true,
                    modifier = Modifier.fillMaxWidth().height(194.dp)
                )
                Spacer(Modifier.height(14.dp))
            }

            if (analysis == null) {
                EmptyState(
                    title = "No analysis available yet",
                    subtitle = "Tap below to run on-device ML Kit OCR on this image.",
                    actionText = "Analyse Now",
                    onAction = { media?.let { onRescan(it.id) } }
                )
                return@Column
            }

            if (analysis.hasSensitiveInfo) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.alertRedBg,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "ContextGuard AI detected sensitive info (${analysis.sensitiveTypes}). Protected from notifications.",
                        style = GmType.Caption,
                        color = colors.danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (analysis.extractedText.isBlank()) {
                EmptyState(
                    title = "No text detected in this image",
                    subtitle = if (analysis.imageLabels.isNotBlank()) "Detected visual labels: ${analysis.imageLabels}"
                    else "Try scanning a clearer screenshot or document photo.",
                    icon = GmIcons.Text,
                    actionText = "Retry Scan",
                    onAction = { media?.let { onRescan(it.id) } }
                )
                return@Column
            }

            Text(
                text = "Review these details before creating your task.",
                style = GmType.Body.copy(fontWeight = FontWeight.Medium),
                color = colors.aiPurple
            )
            if (analysis.hasAmbiguousDate && analysis.ambiguousDateNote != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "⚠ ${analysis.ambiguousDateNote}",
                    style = GmType.Caption,
                    color = colors.warning
                )
            }

            Spacer(Modifier.height(14.dp))
            ActionRow(
                title = analysis.suggestedTitle.ifBlank { "Untitled task" },
                subtitle = "${analysis.detectedCategory}   •   ${analysis.suggestedPriority} priority",
                icon = GmIcons.Tasks,
                onClick = { onCreateTask(analysis.mediaId) }
            )
            Spacer(Modifier.height(12.dp))
            val dueText = analysis.detectedDeadlineMillis?.let { DateTimeUtils.formatFullDate(it) } ?: "No deadline detected"
            val timeText = when {
                analysis.detectedDeadlineMillis == null -> "Tap to choose date & time"
                analysis.hasExplicitTime -> "${DateTimeUtils.formatTime(analysis.detectedDeadlineMillis)}   •   Edit information"
                else -> "No explicit time found   •   Tap to set"
            }
            ActionRow(
                title = dueText,
                subtitle = timeText,
                icon = GmIcons.Date,
                onClick = { onCreateTask(analysis.mediaId) }
            )
            Spacer(Modifier.height(18.dp))
            GradientAIButton(
                text = "Create task",
                onClick = { onCreateTask(analysis.mediaId) }
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "Set reminder",
                onClick = { onSetReminder(analysis.mediaId) }
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "View extracted text",
                onClick = { onViewExtractedText(analysis.mediaId) }
            )
            if (backendEnhanceAvailable) {
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = if (isEnhancingBackend) "Enhancing via backend..." else "Enhance with Backend AI",
                    state = if (isEnhancingBackend) ButtonVisualState.LOADING else ButtonVisualState.DEFAULT,
                    onClick = { onEnhanceWithBackend(analysis.mediaId) }
                )
            }
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = "Dismiss suggestion",
                onClick = { onDismissSuggestion(analysis.mediaId) }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * SCREEN 15 — EXTRACTED TEXT (OCR viewer with highlights, search, edit, copy, share, save)
 */
@Composable
fun ExtractedTextScreen(
    media: MediaItemEntity?,
    analysis: ScreenshotAnalysisEntity?,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onSaveEditedText: (Long, String) -> Unit,
    onSaveToFavourites: (Long?, String?, String, String, Boolean) -> Unit,
    onCreateTask: (Long) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors
    var searchInText by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var revealSensitive by remember { mutableStateOf(false) }
    var editableText by remember(analysis?.extractedText) { mutableStateOf(analysis?.extractedText.orEmpty()) }
    var showCopiedDialog by remember { mutableStateOf(false) }

    val rawText = analysis?.extractedText.orEmpty()
    val masked = analysis?.hasSensitiveInfo == true && hideSensitivePreviews && !revealSensitive

    val highlighted = remember(rawText, searchInText, analysis, colors) {
        buildAnnotatedString {
            append(rawText)
            val dateTokens = analysis?.highlightedDates?.split("|")?.filter { it.isNotBlank() }.orEmpty()
            val kwTokens = analysis?.highlightedKeywords?.split("|")?.filter { it.isNotBlank() }.orEmpty()
            dateTokens.forEach { token ->
                val regex = Regex(Regex.escape(token), RegexOption.IGNORE_CASE)
                regex.findAll(rawText).forEach { m ->
                    addStyle(SpanStyle(background = colors.highlightAmber, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                }
            }
            kwTokens.forEach { token ->
                val regex = Regex("\\b${Regex.escape(token)}\\b", RegexOption.IGNORE_CASE)
                regex.findAll(rawText).forEach { m ->
                    addStyle(SpanStyle(background = colors.highlightBlue), m.range.first, m.range.last + 1)
                }
            }
            if (searchInText.isNotBlank()) {
                Regex(Regex.escape(searchInText), RegexOption.IGNORE_CASE).findAll(rawText).forEach { m ->
                    addStyle(SpanStyle(background = Color(0xFF93C5FD), color = Color(0xFF0F172A)), m.range.first, m.range.last + 1)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Extracted text",
            onBack = onBack,
            trailingIcon = GmIcons.Search,
            onTrailingClick = { showSearch = !showSearch }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 10.dp)
        ) {
            if (media != null) {
                PhotoThumbnail(
                    uri = media.contentUri,
                    contentDescription = media.displayName,
                    blurSensitive = masked,
                    modifier = Modifier.fillMaxWidth().height(194.dp)
                )
                Spacer(Modifier.height(14.dp))
            }

            if (showSearch) {
                GalleryMindSearchBar(
                    query = searchInText,
                    onQueryChange = { searchInText = it },
                    placeholder = "Find in extracted text"
                )
                Spacer(Modifier.height(12.dp))
            }

            SectionHeader(
                title = "Recognised text",
                actionLabel = if (isEditing) "Save" else "Edit",
                onAction = {
                    if (isEditing && analysis != null) {
                        onSaveEditedText(analysis.mediaId, editableText)
                    }
                    isEditing = !isEditing
                }
            )
            Spacer(Modifier.height(8.dp))

            if (masked) {
                EmptyState(
                    title = "Sensitive text hidden",
                    subtitle = "ContextGuard AI detected ${analysis?.sensitiveTypes}. Tap below to reveal temporarily.",
                    icon = GmIcons.Shield,
                    actionText = "Reveal text",
                    onAction = { revealSensitive = true }
                )
            } else if (isEditing) {
                CustomTextField(
                    label = "OCR text",
                    value = editableText,
                    onValueChange = { editableText = it },
                    singleLine = false,
                    minLines = 6
                )
            } else if (rawText.isBlank()) {
                EmptyState(
                    title = "No text recognised",
                    subtitle = "This image did not contain readable text.",
                    icon = GmIcons.Text
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            text = highlighted,
                            style = GmType.BodyLarge.copy(lineHeight = 26.sp),
                            color = colors.ink,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = "Copy",
                    selected = false,
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Extracted text", editableText))
                        showCopiedDialog = true
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Share",
                    selected = false,
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, editableText)
                        }
                        context.startActivity(Intent.createChooser(send, "Share extracted text"))
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = "Save text",
                    selected = false,
                    onClick = {
                        onSaveToFavourites(
                            media?.id,
                            media?.contentUri,
                            analysis?.suggestedTitle ?: media?.displayName ?: "Saved note",
                            editableText,
                            analysis?.hasSensitiveInfo == true
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            GradientAIButton(
                text = "Create task",
                onClick = {
                    val mid = media?.id ?: -1L
                    onCreateTask(mid)
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCopiedDialog) {
        InfoOverlayDialog(
            title = "Text copied",
            message = "Ready to paste into your notes.",
            primaryText = "Continue",
            secondaryText = null,
            onPrimary = { showCopiedDialog = false },
            onDismiss = { showCopiedDialog = false }
        )
    }
}
