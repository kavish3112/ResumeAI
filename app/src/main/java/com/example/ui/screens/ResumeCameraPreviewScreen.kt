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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.model.ParsedResumeData
import com.example.data.model.WorkExperienceItem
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
    onStructuredResumeConfirmed: (ParsedResumeData) -> Unit = {},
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

    // Structured fields parsed from ML Kit OCR output
    var parsedCandidateName by remember { mutableStateOf("") }
    var parsedTargetRole by remember { mutableStateOf("") }
    var parsedEmail by remember { mutableStateOf("") }
    var parsedPhone by remember { mutableStateOf("") }
    var parsedProfileLink by remember { mutableStateOf("") }
    var parsedYearsExp by remember { mutableStateOf("") }
    var parsedSummary by remember { mutableStateOf("") }
    var parsedEducation by remember { mutableStateOf("") }
    var parsedCertsText by remember { mutableStateOf("") }
    val parsedSkills = remember { mutableStateListOf<String>() }
    val parsedExperiences = remember { mutableStateListOf<WorkExperienceItem>() }
    var baseParsedMetadata by remember { mutableStateOf<ParsedResumeData?>(null) }
    var newSkillDraft by remember { mutableStateOf("") }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    fun applyStructuredParse(rawText: String, detectedEmail: String = "", detectedPhone: String = "") {
        val structured = ResumeTextRecognitionService.parseTextToStructuredResume(
            extractedText = rawText,
            detectedEmail = detectedEmail,
            detectedPhone = detectedPhone
        )
        baseParsedMetadata = structured
        parsedCandidateName = structured.candidateName
        parsedTargetRole = structured.targetRole
        parsedEmail = structured.email
        parsedPhone = structured.phone
        parsedProfileLink = structured.linkedinOrGithub
        parsedYearsExp = structured.yearsOfExperience
        parsedSummary = structured.summary
        parsedEducation = structured.education
        parsedCertsText = structured.certifications.joinToString(", ")
        parsedSkills.clear()
        parsedSkills.addAll(structured.technicalSkills)
        parsedExperiences.clear()
        parsedExperiences.addAll(structured.workExperience)
    }

    LaunchedEffect(extractionResult) {
        extractionResult?.let { res ->
            editableExtractedText = res.extractedText
            applyStructuredParse(
                rawText = res.extractedText,
                detectedEmail = res.detectedEmail,
                detectedPhone = res.detectedPhone
            )
        }
    }

    fun buildEditedStructuredResume(): ParsedResumeData {
        val base = baseParsedMetadata ?: ParsedResumeData()
        val certs = parsedCertsText
            .split(",", "•", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return base.copy(
            candidateName = parsedCandidateName.trim().ifBlank { "Candidate" },
            email = parsedEmail.trim(),
            phone = parsedPhone.trim(),
            linkedinOrGithub = parsedProfileLink.trim(),
            targetRole = parsedTargetRole.trim().ifBlank { "Professional" },
            summary = parsedSummary.trim(),
            technicalSkills = parsedSkills.toList(),
            workExperience = parsedExperiences.filter {
                it.roleTitle.isNotBlank() || it.company.isNotBlank() || it.bulletPoints.isNotEmpty()
            },
            education = parsedEducation.trim(),
            certifications = certs,
            yearsOfExperience = parsedYearsExp.trim(),
            rawText = editableExtractedText.trim(),
            timestamp = System.currentTimeMillis()
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        errorMessage = if (!granted) {
            "Camera permission is required for live scanning. You can still pick a resume photo."
        } else {
            null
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
                            text = "ML Kit OCR -> Structured Fields",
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
                    .widthIn(max = 780.dp)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeResult = extractionResult
                if (activeResult != null && activeResult.hasReadableText) {
                    // Structured Fields + Raw ML Kit OCR Review State
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("ocr_review_result_card"),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Summary Card
                        item(key = "ocr_header_summary") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = ScoreGreen,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Parsed Structured Resume Fields",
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
                                                text = if (activeResult.isResumeLikely) "Structured" else "OCR Ready",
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
                                }
                            }
                        }

                        // Structured Contact & Profile Fields
                        item(key = "ocr_identity_fields") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_structured_identity_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Candidate Identity & Contact",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OutlinedTextField(
                                        value = parsedCandidateName,
                                        onValueChange = { parsedCandidateName = it },
                                        label = { Text("Full Name") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ocr_field_candidate_name")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = parsedTargetRole,
                                            onValueChange = { parsedTargetRole = it },
                                            label = { Text("Target Role") },
                                            leadingIcon = { Icon(Icons.Default.Work, contentDescription = null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .testTag("ocr_field_target_role")
                                        )
                                        OutlinedTextField(
                                            value = parsedYearsExp,
                                            onValueChange = { parsedYearsExp = it },
                                            label = { Text("Years Exp") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ocr_field_years_exp")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = parsedEmail,
                                            onValueChange = { parsedEmail = it },
                                            label = { Text("Email") },
                                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ocr_field_email")
                                        )
                                        OutlinedTextField(
                                            value = parsedPhone,
                                            onValueChange = { parsedPhone = it },
                                            label = { Text("Phone") },
                                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ocr_field_phone")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = parsedProfileLink,
                                        onValueChange = { parsedProfileLink = it },
                                        label = { Text("LinkedIn / GitHub URL") },
                                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ocr_field_profile_link")
                                    )
                                    OutlinedTextField(
                                        value = parsedSummary,
                                        onValueChange = { parsedSummary = it },
                                        label = { Text("Executive Summary") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ocr_field_summary")
                                    )
                                }
                            }
                        }

                        // Structured Skills Chips Card
                        item(key = "ocr_skills_fields") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_structured_skills_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Extracted Skills (${parsedSkills.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        parsedSkills.forEachIndexed { idx, skill ->
                                            InputChip(
                                                selected = true,
                                                onClick = { parsedSkills.removeAt(idx) },
                                                label = { Text(skill, fontSize = 12.sp) },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove $skill",
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = newSkillDraft,
                                            onValueChange = { newSkillDraft = it },
                                            label = { Text("Add skill") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ocr_add_skill_input")
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val clean = newSkillDraft.trim()
                                                if (clean.isNotBlank() && parsedSkills.none { it.equals(clean, true) }) {
                                                    parsedSkills.add(clean)
                                                    newSkillDraft = ""
                                                }
                                            },
                                            modifier = Modifier
                                                .height(52.dp)
                                                .testTag("ocr_add_skill_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add Skill", modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add")
                                        }
                                    }
                                }
                            }
                        }

                        // Structured Work Experience Card
                        item(key = "ocr_experience_fields") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_structured_experience_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Work Experience (${parsedExperiences.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        TextButton(
                                            onClick = {
                                                parsedExperiences.add(
                                                    WorkExperienceItem(
                                                        roleTitle = parsedTargetRole.ifBlank { "Role Title" },
                                                        company = "",
                                                        period = "",
                                                        bulletPoints = emptyList()
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("ocr_add_experience_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Role")
                                        }
                                    }

                                    if (parsedExperiences.isEmpty()) {
                                        Text(
                                            text = "No work roles parsed automatically. Tap 'Add Role' or refine OCR text below.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        parsedExperiences.forEachIndexed { idx, exp ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "Position #${idx + 1}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        IconButton(
                                                            onClick = { parsedExperiences.removeAt(idx) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Remove experience",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = exp.roleTitle,
                                                        onValueChange = { parsedExperiences[idx] = exp.copy(roleTitle = it) },
                                                        label = { Text("Job Title") },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedTextField(
                                                            value = exp.company,
                                                            onValueChange = { parsedExperiences[idx] = exp.copy(company = it) },
                                                            label = { Text("Company") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.weight(1.2f)
                                                        )
                                                        OutlinedTextField(
                                                            value = exp.period,
                                                            onValueChange = { parsedExperiences[idx] = exp.copy(period = it) },
                                                            label = { Text("Dates") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    OutlinedTextField(
                                                        value = exp.bulletPoints.joinToString("\n"),
                                                        onValueChange = { bulletsRaw ->
                                                            val list = bulletsRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
                                                            parsedExperiences[idx] = exp.copy(bulletPoints = list)
                                                        },
                                                        label = { Text("Highlights (one per line)") },
                                                        minLines = 2,
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Structured Education & Certifications Card
                        item(key = "ocr_education_fields") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ocr_structured_education_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Education & Certifications",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OutlinedTextField(
                                        value = parsedEducation,
                                        onValueChange = { parsedEducation = it },
                                        label = { Text("Education / Degree") },
                                        leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ocr_field_education")
                                    )
                                    OutlinedTextField(
                                        value = parsedCertsText,
                                        onValueChange = { parsedCertsText = it },
                                        label = { Text("Certifications (comma-separated)") },
                                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ocr_field_certifications")
                                    )
                                }
                            }
                        }

                        // Raw OCR Text Review & Re-Parse Card
                        item(key = "ocr_raw_text_card") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Raw ML Kit OCR Text",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = { applyStructuredParse(editableExtractedText) },
                                            modifier = Modifier.testTag("ocr_reparse_button")
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Re-parse Fields")
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    OutlinedTextField(
                                        value = editableExtractedText,
                                        onValueChange = { editableExtractedText = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .testTag("camera_ocr_extracted_text_field"),
                                        label = { Text("Review or refine captured resume text") },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }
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
                                val structured = buildEditedStructuredResume()
                                if (finalText.isNotBlank() || structured.candidateName.isNotBlank()) {
                                    onStructuredResumeConfirmed(structured)
                                    onTextExtractedConfirmed(finalText.ifBlank { structured.rawText })
                                }
                            },
                            enabled = editableExtractedText.isNotBlank() || parsedCandidateName.isNotBlank(),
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
                            Text("Save Structured Fields", fontWeight = FontWeight.Bold)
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
                                    text = "Allow camera access to scan a printed resume with CameraX and ML Kit into structured fields.",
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
                                    statusMessage = "Capturing & extracting structured fields via ML Kit..."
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
                                Text("Capture & Parse", fontWeight = FontWeight.Bold)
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

        drawLine(guideColor, Offset(0f, 0f), Offset(cornerLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(0f, 0f), Offset(0f, cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        drawLine(guideColor, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(size.width, 0f), Offset(size.width, cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        drawLine(guideColor, Offset(0f, size.height), Offset(cornerLen, size.height), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(0f, size.height), Offset(0f, size.height - cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)

        drawLine(guideColor, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), strokeWidth = strokeW, cap = StrokeCap.Round)
    }
}
