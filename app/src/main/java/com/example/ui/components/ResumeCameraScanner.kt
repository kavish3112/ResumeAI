package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ParsedResumeData
import com.example.data.service.ResumeOcrExtractionResult
import com.example.data.service.ResumeTextRecognitionService
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeCameraScannerCard(
    onOcrTextExtracted: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenFullCameraScreen: (() -> Unit)? = null,
    parsedResume: ParsedResumeData? = null,
    isParsingToDb: Boolean = false,
    parseStatusMessage: String? = null,
    savedParsedCount: Int = 0,
    onOpenMatchedJobs: (() -> Unit)? = null,
    initialOcrResultForTest: ResumeOcrExtractionResult? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val textRecognitionService = remember { ResumeTextRecognitionService() }
    DisposableEffect(textRecognitionService) {
        onDispose { textRecognitionService.close() }
    }

    var showLiveCamera by remember { mutableStateOf(false) }
    var isProcessingOcr by remember { mutableStateOf(false) }
    var ocrResult by remember(initialOcrResultForTest) { mutableStateOf(initialOcrResultForTest) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    // Zero-permission Android Photo Picker for resume photos / screenshots
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingOcr = true
            cameraError = null
            scope.launch {
                textRecognitionService.extractTextFromUri(context, uri)
                    .onSuccess { result ->
                        ocrResult = result
                        if (!result.hasReadableText) {
                            cameraError = "No readable text found in selected image. Try a sharper resume photo."
                        }
                    }
                    .onFailure { exc ->
                        cameraError = "OCR error: ${exc.localizedMessage}"
                    }
                isProcessingOcr = false
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showLiveCamera = true
            cameraError = null
        } else {
            cameraError = "Camera permission denied. You can still pick a resume photo using Photo Picker."
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_camera_scanner_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DocumentScanner,
                            contentDescription = "Resume OCR Camera Scanner",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Camera & Photo OCR Resume Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Scan physical or digital resumes via ML Kit Text Recognition",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingOcr,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ocr_photo_picker_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Image", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (showLiveCamera) {
                            showLiveCamera = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                showLiveCamera = true
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    },
                    enabled = !isProcessingOcr,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ocr_open_camera_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showLiveCamera) "Close Cam" else "Live Scan", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (onOpenFullCameraScreen != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenFullCameraScreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_full_camera_scanner_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Full-Screen CameraX Scanner", fontWeight = FontWeight.Bold)
                }
            }

            if (showLiveCamera) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    val previewView = remember { PreviewView(context) }

                    DisposableEffect(lifecycleOwner) {
                        var cameraProvider: ProcessCameraProvider? = null
                        try {
                            val providerFuture = ProcessCameraProvider.getInstance(context)
                            providerFuture.addListener({
                                try {
                                    val provider = providerFuture.get()
                                    cameraProvider = provider
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder().build()
                                    imageCapture = capture
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        capture
                                    )
                                } catch (e: Throwable) {
                                    cameraError = "Camera preview unavailable: ${e.localizedMessage ?: "use Photo Picker"}"
                                }
                            }, ContextCompat.getMainExecutor(context))
                        } catch (e: Throwable) {
                            cameraError = "Camera hardware unavailable; use Pick Image instead."
                        }
                        onDispose {
                            try {
                                cameraProvider?.unbindAll()
                            } catch (_: Throwable) {
                            }
                        }
                    }

                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )

                    Button(
                        onClick = {
                            val capture = imageCapture
                            if (capture == null) {
                                Toast.makeText(context, "Camera warming up...", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isProcessingOcr = true
                            capture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        scope.launch {
                                            textRecognitionService.extractTextFromCameraImage(image)
                                                .onSuccess { result ->
                                                    ocrResult = result
                                                    if (!result.hasReadableText) {
                                                        cameraError = "No readable text detected in captured frame. Hold steady and try again."
                                                    } else {
                                                        showLiveCamera = false
                                                    }
                                                }
                                                .onFailure { exc ->
                                                    cameraError = "OCR capture failed: ${exc.localizedMessage}"
                                                }
                                            isProcessingOcr = false
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isProcessingOcr = false
                                        cameraError = "Capture failed: ${exception.localizedMessage}"
                                    }
                                }
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .height(48.dp)
                            .testTag("ocr_capture_snap_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Capture & Run OCR", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isProcessingOcr) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Running ML Kit text recognition...", style = MaterialTheme.typography.bodySmall)
                }
            }

            cameraError?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            val latestResult = ocrResult
            if (latestResult != null && latestResult.hasReadableText) {
                val extractedText = latestResult.extractedText
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Recognized Resume Text (${extractedText.length} chars · ${latestResult.lineCount} lines · ${latestResult.processingTimeMs}ms)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (latestResult.detectedSections.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Detected Sections: ${latestResult.detectedSections.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = extractedText.take(400) + if (extractedText.length > 400) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 17.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onOcrTextExtracted(extractedText)
                        Toast.makeText(context, "Extracting skills & experience to Room DB...", Toast.LENGTH_SHORT).show()
                    },
                    enabled = !isParsingToDb,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ocr_import_text_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isParsingToDb) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving to Room Database...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Extract Skills & Save to Local DB", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isParsingToDb || parsedResume != null || !parseStatusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ocr_room_db_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = "Local Room Database",
                                    tint = ScoreGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Local Room Database Extract",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (savedParsedCount > 0 || parsedResume != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ScoreGreenContainer,
                                    modifier = Modifier.testTag("ocr_room_saved_badge")
                                ) {
                                    Text(
                                        text = if (savedParsedCount > 0) "Saved ($savedParsedCount)" else "Saved",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreGreen
                                    )
                                }
                            }
                        }

                        if (!parseStatusMessage.isNullOrBlank()) {
                            Text(
                                text = parseStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (parsedResume != null) {
                            Text(
                                text = "${parsedResume.candidateName.ifBlank { "Candidate" }} • ${parsedResume.targetRole} (${parsedResume.yearsOfExperience})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (parsedResume.technicalSkills.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Extracted Skills (${parsedResume.technicalSkills.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    FlowRow(
                                        modifier = Modifier.testTag("ocr_extracted_skills_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        parsedResume.technicalSkills.take(12).forEach { skill ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = skill,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (parsedResume.workExperience.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.testTag("ocr_extracted_experience_list"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.WorkOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Extracted Work Experience (${parsedResume.workExperience.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    parsedResume.workExperience.take(3).forEach { exp ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = exp.roleTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${exp.company} • ${exp.period}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (onOpenMatchedJobs != null && parsedResume.technicalSkills.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onOpenMatchedJobs,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("ocr_find_matching_jobs_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TravelExplore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("View Jobs Matched to Parsed Skills", fontWeight = FontWeight.Bold)
                                }
                            }

                            ParsedResumePdfExportCard(parsedResume = parsedResume)
                        }
                    }
                }
            }
        }
    }
}
