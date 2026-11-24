package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.service.ResumeOcrExtractionResult
import com.example.data.service.ResumeTextRecognitionService
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResumeCameraPreviewScreen(
    onTextExtractedConfirmed: (String) -> Unit,
    onBack: () -> Unit,
    initialPermissionGrantedForTest: Boolean? = null,
    initialExtractionResultForTest: ResumeOcrExtractionResult? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val recognitionService = remember { ResumeTextRecognitionService() }
    DisposableEffect(recognitionService) {
        onDispose { recognitionService.close() }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            initialPermissionGrantedForTest ?: (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                )
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var isProcessingOcr by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var extractionResult by remember { mutableStateOf(initialExtractionResultForTest) }
    var editableExtractedText by remember {
        mutableStateOf(initialExtractionResultForTest?.extractedText.orEmpty())
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(extractionResult) {
        extractionResult?.let { editableExtractedText = it.extractedText }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            errorMessage = "Camera permission is required for live scanning. You can still pick a resume photo."
        } else {
            errorMessage = null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingOcr = true
            errorMessage = null
            statusMessage = "Running ML Kit Text Recognition on selected image..."
            scope.launch {
                recognitionService.extractTextFromUri(context, uri)
                    .onSuccess { result ->
                        extractionResult = result
                        statusMessage = if (result.hasReadableText) {
                            "Extracted ${result.lineCount} lines in ${result.processingTimeMs}ms"
                        } else {
                            null
                        }
                        if (!result.hasReadableText) {
                            errorMessage = "No readable text detected in the selected photo."
                        }
                    }
                    .onFailure { exc ->
                        errorMessage = "ML Kit OCR failed: ${exc.localizedMessage ?: "Unknown error"}"
                    }
                isProcessingOcr = false
                statusMessage = null
            }
        }
    }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("camera_preview_ocr_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Resume Camera Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "CameraX Live Viewfinder • ML Kit OCR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("camera_preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (hasCameraPermission && extractionResult == null) {
                        IconButton(
                            onClick = {
                                val nextTorch = !isTorchEnabled
                                isTorchEnabled = nextTorch
                                boundCamera?.cameraControl?.enableTorch(nextTorch)
                            },
                            modifier = Modifier.testTag("camera_torch_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = if (isTorchEnabled) "Turn off flash" else "Turn on flash"
                            )
                        }
                        IconButton(
                            onClick = {
                                useFrontCamera = !useFrontCamera
                                isTorchEnabled = false
                            },
                            modifier = Modifier.testTag("camera_switch_lens_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "Switch camera lens"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeResult = extractionResult
                if (activeResult != null && activeResult.hasReadableText) {
                    // Extracted Resume Review State
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("ocr_review_result_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = ScoreGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Extracted Resume Text",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${activeResult.lineCount} lines • ${activeResult.blockCount} blocks • ${activeResult.processingTimeMs}ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (activeResult.isResumeLikely) ScoreGreenContainer else ScoreAmberContainer
                                ) {
                                    Text(
                                        text = if (activeResult.isResumeLikely) "Resume Ready" else "OCR Text",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreGreen
                                    )
                                }
                            }

                            if (activeResult.detectedSections.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeResult.detectedSections.forEach { section ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = section,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = editableExtractedText,
                                onValueChange = { editableExtractedText = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = true)
                                    .testTag("camera_ocr_extracted_text_field"),
                                label = { Text("Review or refine captured resume text") },
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                extractionResult = null
                                errorMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("camera_retake_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retake", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val finalText = editableExtractedText.trim()
                                if (finalText.isNotBlank()) {
                                    onTextExtractedConfirmed(finalText)
                                }
                            },
                            enabled = editableExtractedText.isNotBlank(),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("camera_confirm_ocr_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use Resume Text", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // Live CameraX Preview Surface or Permission Prompt
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF0B1220))
                            .testTag("camerax_preview_container"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasCameraPermission) {
                            val previewView = remember {
                                PreviewView(context).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                            }

                            DisposableEffect(lifecycleOwner, useFrontCamera) {
                                var provider: ProcessCameraProvider? = null
                                val cameraSelector = if (useFrontCamera) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                try {
                                    val providerFuture = ProcessCameraProvider.getInstance(context)
                                    providerFuture.addListener({
                                        try {
                                            val cameraProvider = providerFuture.get()
                                            provider = cameraProvider
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val capture = ImageCapture.Builder()
                                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                                .build()
                                            imageCapture = capture
                                            val selectedLens = when {
                                                cameraProvider.hasCamera(cameraSelector) -> cameraSelector
                                                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                                else -> cameraSelector
                                            }
                                            cameraProvider.unbindAll()
                                            boundCamera = cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                selectedLens,
                                                preview,
                                                capture
                                            )
                                        } catch (t: Throwable) {
                                            errorMessage = "Camera preview unavailable: ${t.localizedMessage ?: "Use Photo Picker below"}"
                                        }
                                    }, ContextCompat.getMainExecutor(context))
                                } catch (t: Throwable) {
                                    errorMessage = "Camera hardware unavailable in this environment; use Pick Photo below."
                                }

                                onDispose {
                                    isTorchEnabled = false
                                    boundCamera = null
                                    runCatching { provider?.unbindAll() }
                                }
                            }

                            AndroidView(
                                factory = { previewView },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("camerax_preview_view")
                            )

                            // Document alignment reticle overlay
                            DocumentScanGuideOverlay(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.58f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 14.dp)
                            ) {
                                Text(
                                    text = "Align resume page inside corners & tap Capture",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            // Permission request card when CAMERA permission not yet granted
                            Column(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .testTag("camera_permission_prompt"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.DocumentScanner,
                                            contentDescription = "Camera Permission",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Camera Access Needed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Allow camera access to scan a printed or digital resume with CameraX and ML Kit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("grant_camera_permission_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Enable Camera", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isProcessingOcr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                        Text(
                                            text = statusMessage ?: "Extracting resume text with ML Kit...",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("camera_ocr_error_banner")
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Bottom Capture & Photo Picker Control Bar
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessingOcr,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("camera_screen_pick_photo_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = "Pick Photo",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }

                            // Primary Shutter Capture Button triggering ML Kit ResumeTextRecognitionService
                            Button(
                                onClick = {
                                    val capture = imageCapture
                                    if (!hasCameraPermission) {
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                        return@Button
                                    }
                                    if (capture == null) {
                                        Toast.makeText(
                                            context,
                                            "Camera preview is initializing...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@Button
                                    }
                                    isProcessingOcr = true
                                    errorMessage = null
                                    statusMessage = "Capturing & extracting resume text via ML Kit..."
                                    capture.takePicture(
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                scope.launch {
                                                    recognitionService.extractTextFromCameraImage(image)
                                                        .onSuccess { result ->
                                                            extractionResult = result
                                                            if (!result.hasReadableText) {
                                                                errorMessage = "No readable text found in captured frame. Hold steady in good lighting."
                                                            }
                                                        }
                                                        .onFailure { exc ->
                                                            errorMessage = "ML Kit OCR failed: ${exc.localizedMessage ?: "Capture error"}"
                                                        }
                                                    isProcessingOcr = false
                                                    statusMessage = null
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isProcessingOcr = false
                                                statusMessage = null
                                                errorMessage = "Image capture failed: ${exception.localizedMessage}"
                                            }
                                        }
                                    )
                                },
                                enabled = !isProcessingOcr,
                                modifier = Modifier
                                    .height(54.dp)
                                    .border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(27.dp)
                                    )
                                    .testTag("camera_preview_capture_button"),
                                shape = RoundedCornerShape(27.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Capture Resume Image",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Capture & Extract", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentScanGuideOverlay(modifier: Modifier = Modifier) {
    val guideColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val cornerLen = 28.dp.toPx()
        val strokeW = 3.5.dp.toPx()

        // Top-Left
        drawLine(guideColor, Offset(0f, 0f), Offset(cornerLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(0f, 0f), Offset(0f, cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Top-Right
        drawLine(guideColor, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(size.width, 0f), Offset(size.width, cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Bottom-Left
        drawLine(guideColor, Offset(0f, size.height), Offset(cornerLen, size.height), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(0f, size.height), Offset(0f, size.height - cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Bottom-Right
        drawLine(guideColor, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)
    }
}
