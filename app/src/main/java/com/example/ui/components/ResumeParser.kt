package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExportCustomizationOptions
import com.example.data.model.ParsedResumeData
import com.example.data.model.PdfTemplateStyle
import com.example.data.model.ProjectExperienceItem
import com.example.data.model.SampleResumeData
import com.example.data.model.WorkExperienceItem
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.util.PdfExportHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeParser(
    viewModel: ResumeViewModel,
    modifier: Modifier = Modifier,
    onNavigateToSalaryEstimator: ((role: String, skills: List<String>) -> Unit)? = null,
    onNavigateToInterview: ((role: String, resumeText: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val parsedResume by viewModel.parsedResumeState.collectAsState()
    val isParsing by viewModel.isParsingResume.collectAsState()
    val parseStatus by viewModel.parseStatusMessage.collectAsState()
    val savedParsedResumes by viewModel.savedParsedResumes.collectAsState()
    val currentResumeText by viewModel.resumeInputText.collectAsState()
    val currentTargetRole by viewModel.targetRoleInput.collectAsState()

    var inputText by remember(currentResumeText) { mutableStateOf(currentResumeText) }
    var showSavedHistory by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_parser_component"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AI Resume Parser",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Extract key skills, experience & save to Room DB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (savedParsedResumes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clickable { showSavedHistory = !showSavedHistory }
                            .testTag("parser_history_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${savedParsedResumes.size} in Room",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Text Input Box
            OutlinedTextField(
                value = inputText,
                onValueChange = {
                    inputText = it
                    viewModel.updateResumeText(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resume_parser_input_field"),
                placeholder = {
                    Text(
                        "Paste full resume text or load a sample to extract skills, experience, and contact data into Room DB...",
                        fontSize = 13.sp
                    )
                },
                minLines = 4,
                maxLines = 10,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Real-time Gemini SmartTips while editing
            SmartTips(viewModel = viewModel)

            Spacer(modifier = Modifier.height(10.dp))

            // Action Toolbar (Paste, Load Sample, Clear)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        try {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                            if (!clip.isNullOrBlank()) {
                                inputText = clip
                                viewModel.updateResumeText(clip)
                                Toast.makeText(context, "Pasted resume from clipboard!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            // Ignore
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("parser_paste_button")
                ) {
                    Icon(imageVector = Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paste", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val sample = SampleResumeData.samples.first()
                        inputText = sample.resumeText
                        viewModel.updateResumeText(sample.resumeText)
                        Toast.makeText(context, "Loaded ${sample.title}!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("parser_sample_button")
                ) {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sample", fontSize = 12.sp)
                }

                if (inputText.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            inputText = ""
                            viewModel.updateResumeText("")
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Extract Button
            Button(
                onClick = { viewModel.parseAndSaveResume(inputText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("parse_and_save_button"),
                shape = RoundedCornerShape(12.dp),
                enabled = !isParsing && inputText.trim().length >= 25
            ) {
                if (isParsing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Extracting & Saving to Room...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Extract Skills & Experience (Save to Room)", fontWeight = FontWeight.Bold)
                }
            }

            // Status notice
            parseStatus?.let { status ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (status.contains("Saved", true) || status.contains("Extracted", true))
                        ScoreGreenContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ScoreGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Results Display
            parsedResume?.let { data ->
                Spacer(modifier = Modifier.height(16.dp))
                ParsedResumeResultView(
                    data = data,
                    onEstimateSalary = {
                        onNavigateToSalaryEstimator?.invoke(data.targetRole, data.technicalSkills)
                    },
                    onStartInterview = {
                        onNavigateToInterview?.invoke(data.targetRole, data.rawText)
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
                LinkedInSummaryCard(
                    parsedData = data,
                    onImportLinkedInProfile = { imported ->
                        inputText = imported
                        viewModel.ingestOcrResumeText(imported)
                    }
                )
            }

            if (inputText.isNotBlank() || parsedResume != null) {
                Spacer(modifier = Modifier.height(14.dp))
                MissingKeywordsHighlighter(
                    resumeText = inputText.ifBlank { parsedResume?.rawText.orEmpty() },
                    targetRole = currentTargetRole.ifBlank { parsedResume?.targetRole.orEmpty() },
                    onTargetRoleChange = { viewModel.updateTargetRole(it) },
                    parsedSkills = parsedResume?.technicalSkills.orEmpty(),
                    onAppendKeywordToResume = { keyword ->
                        val updated = if (inputText.isBlank()) {
                            "Skills: $keyword"
                        } else {
                            "$inputText\n• Applied $keyword in production workflows."
                        }
                        inputText = updated
                        viewModel.updateResumeText(updated)
                    }
                )
            }

            // Saved Parsed Resumes Drawer/Section
            AnimatedVisibility(visible = showSavedHistory && savedParsedResumes.isNotEmpty()) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = "Previously Parsed Resumes in Room (${savedParsedResumes.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    savedParsedResumes.forEach { item ->
                        SavedParsedResumeRow(
                            item = item,
                            onSelect = {
                                viewModel.parsedResumeState.value = item
                                inputText = item.rawText
                            },
                            onDelete = { viewModel.deleteParsedResume(item.id) }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParsedResumeResultView(
    data: ParsedResumeData,
    onEstimateSalary: () -> Unit,
    onStartInterview: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("parsed_result_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Room DB Persistence confirmation badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ScoreGreenContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ScoreGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Persisted in Room Database: parsed_resumes",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScoreGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Candidate Summary
            Text(
                text = data.candidateName.ifBlank { "Candidate" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${data.targetRole} • ${data.yearsOfExperience}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (data.email.isNotBlank() || data.phone.isNotBlank()) {
                Text(
                    text = listOf(data.email, data.phone).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (data.summary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = data.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Key Professional Skills
            Text(
                text = "Extracted Key Professional Skills (${data.technicalSkills.size}):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                data.technicalSkills.forEach { skill ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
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

            Spacer(modifier = Modifier.height(14.dp))

            // Extracted Work Experience
            if (data.workExperience.isNotEmpty()) {
                Text(
                    text = "Extracted Work Experience (${data.workExperience.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                data.workExperience.forEach { exp ->
                    WorkExperienceItemCard(item = exp)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Extracted Project Experience
            if (data.projects.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Extracted Project Experience (${data.projects.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("parsed_projects_section")
                )
                Spacer(modifier = Modifier.height(8.dp))
                data.projects.forEach { proj ->
                    ProjectExperienceItemCard(project = proj)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ParsedResumePdfExportCard(parsedResume = data)

            Spacer(modifier = Modifier.height(12.dp))

            // Actions: Connect to Salary Estimator or Interview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEstimateSalary,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("parser_estimate_salary_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SalaryPurple)
                ) {
                    Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Estimate Salary", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onStartInterview,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("parser_interview_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mock Interview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ParsedResumePdfExportCard(
    parsedResume: ParsedResumeData,
    modifier: Modifier = Modifier,
    onExportPdfOverride: ((ExportCustomizationOptions) -> File?)? = null,
    onSharePdfOverride: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedStyle by remember { mutableStateOf(PdfTemplateStyle.MODERN) }
    var lastExportedFile by remember(parsedResume.id) { mutableStateOf<File?>(null) }
    var statusMessage by remember(parsedResume.id) { mutableStateOf<String?>(null) }
    var previewPages by remember(parsedResume.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var showPreview by remember(parsedResume.id) { mutableStateOf(false) }
    var activePageIndex by remember { mutableIntStateOf(0) }

    val exportOptions = remember(selectedStyle) {
        ExportCustomizationOptions(templateStyle = selectedStyle)
    }

    val generatePdfFile: () -> File? = {
        val generated = onExportPdfOverride?.invoke(exportOptions)
            ?: PdfExportHelper.exportOptimizedParsedResumeToPdf(
                context = context,
                parsedResume = parsedResume,
                options = exportOptions
            )
        if (generated != null && generated.exists()) {
            lastExportedFile = generated
        }
        generated
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri ->
        if (destinationUri == null) return@rememberLauncherForActivityResult
        val sourceFile = generatePdfFile()
        if (sourceFile == null) {
            statusMessage = "Unable to build optimized PDF document."
            return@rememberLauncherForActivityResult
        }
        PdfExportHelper.savePdfToUri(context, sourceFile, destinationUri)
            .onSuccess { bytes ->
                val kb = (bytes / 1024L).coerceAtLeast(1L)
                statusMessage = "Downloaded ${selectedStyle.label} PDF (${kb} KB)."
                Toast.makeText(context, "Optimized resume PDF downloaded!", Toast.LENGTH_SHORT).show()
            }
            .onFailure { err ->
                statusMessage = "Download failed: ${err.localizedMessage ?: "try again"}"
                Toast.makeText(context, statusMessage, Toast.LENGTH_SHORT).show()
            }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("parsed_resume_pdf_export_section"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "Export Optimized PDF",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Export Optimized Resume PDF",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Converts parsed contact, skills, upgraded experience bullets & projects into an ATS-clean PDF.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PdfTemplateStyle.entries.forEach { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = {
                            selectedStyle = style
                            showPreview = false
                        },
                        label = { Text(style.label, fontSize = 11.sp) },
                        modifier = Modifier.testTag("parsed_pdf_style_${style.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val file = generatePdfFile()
                        if (file != null) {
                            val kb = (file.length() / 1024L).coerceAtLeast(1L)
                            statusMessage = "Ready: ${file.name} (${kb} KB). Choose destination to save."
                        }
                        val suggestedName = PdfExportHelper.suggestedParsedResumePdfFileName(parsedResume, selectedStyle)
                        createPdfLauncher.launch(suggestedName)
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("parser_download_pdf_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Download Optimized PDF",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val file = generatePdfFile()
                        if (file == null) {
                            statusMessage = "Unable to prepare PDF for sharing."
                            return@OutlinedButton
                        }
                        val kb = (file.length() / 1024L).coerceAtLeast(1L)
                        statusMessage = "Sharing ${file.name} (${kb} KB)…"
                        if (onSharePdfOverride != null) {
                            onSharePdfOverride.invoke(file)
                        } else {
                            PdfExportHelper.sharePdf(
                                context = context,
                                file = file,
                                subject = "${parsedResume.candidateName.ifBlank { "Candidate" }} - Optimized Resume"
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("parser_share_pdf_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Optimized PDF",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    val file = generatePdfFile()
                    if (file != null) {
                        val pages = PdfExportHelper.renderPdfPagesForPreview(file)
                        previewPages = pages
                        activePageIndex = 0
                        showPreview = pages.isNotEmpty()
                        val kb = (file.length() / 1024L).coerceAtLeast(1L)
                        statusMessage = if (pages.isNotEmpty()) {
                            "Generated ${pages.size}-page ${selectedStyle.label} PDF (${kb} KB)."
                        } else {
                            "Generated ${selectedStyle.label} PDF (${kb} KB)."
                        }
                    } else {
                        statusMessage = "Could not render PDF preview."
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("parser_preview_pdf_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Preview Optimized PDF",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showPreview) "Refresh PDF Preview" else "Preview & Open Optimized PDF",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ScoreGreenContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parsed_pdf_status_banner")
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ScoreGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AnimatedVisibility(visible = showPreview && previewPages.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parsed_pdf_preview_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PDF Preview (${previewPages.size} page${if (previewPages.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            previewPages.indices.forEach { idx ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (idx == activePageIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { activePageIndex = idx }
                                ) {
                                    Text(
                                        text = "P${idx + 1}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == activePageIndex) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    val pageBmp = previewPages.getOrNull(activePageIndex)
                    if (pageBmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .background(Color.White)
                        ) {
                            Image(
                                bitmap = pageBmp.asImageBitmap(),
                                contentDescription = "Optimized Resume PDF Page ${activePageIndex + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(pageBmp.width.toFloat() / pageBmp.height.coerceAtLeast(1).toFloat())
                            )
                        }
                    }

                    lastExportedFile?.let { file ->
                        OutlinedButton(
                            onClick = { PdfExportHelper.viewPdf(context, file) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("parser_open_pdf_viewer_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = "Open in PDF Viewer",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open in PDF Viewer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkExperienceItemCard(item: WorkExperienceItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.roleTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = item.period,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "${item.company} • ${item.location}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            if (item.bulletPoints.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                item.bulletPoints.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectExperienceItemCard(project: ProjectExperienceItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = project.projectName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (project.period.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = project.period,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (project.roleOrTechStack.isNotBlank()) {
                Text(
                    text = project.roleOrTechStack,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
            if (project.highlights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                project.highlights.forEach { hl ->
                    Text(
                        text = "▸ $hl",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedParsedResumeRow(
    item: ParsedResumeData,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(item.timestamp))
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.candidateName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${item.targetRole} • $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
