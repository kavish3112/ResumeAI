package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.PdfTemplateStyle
import com.example.data.model.ProjectExperienceItem
import com.example.data.model.ResumeAnalysisResult
import com.example.util.PdfExportHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportCustomizerAndPreviewSheet(
    result: ResumeAnalysisResult,
    projects: List<ProjectExperienceItem>,
    initialOptions: ExportCustomizationOptions,
    onOptionsChanged: (ExportCustomizationOptions) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var options by remember(initialOptions) { mutableStateOf(initialOptions) }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var activePageIndex by remember { mutableIntStateOf(0) }

    val downloadPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri ->
        val file = generatedFile ?: return@rememberLauncherForActivityResult
        if (destinationUri != null) {
            PdfExportHelper.savePdfToUri(context, file, destinationUri)
                .onSuccess { bytes ->
                    val kb = (bytes / 1024L).coerceAtLeast(1L)
                    Toast.makeText(context, "Downloaded PDF (${kb} KB)!", Toast.LENGTH_SHORT).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "Download failed: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    BackHandler { onDismiss() }

    LaunchedEffect(options, result.id) {
        val file = PdfExportHelper.exportOptimizedResumeToPdf(
            context = context,
            candidateName = result.candidateName,
            targetRole = result.targetRole,
            template = result.optimizedTemplate,
            options = options,
            projects = projects
        )
        generatedFile = file
        if (file != null) {
            previewPages = PdfExportHelper.renderPdfPagesForPreview(file)
            activePageIndex = 0
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("export_customizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Export Customizer & PDF Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close Customizer")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "1. Select Resume Template Style",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PdfTemplateStyle.entries.forEach { style ->
                    FilterChip(
                        selected = options.templateStyle == style,
                        onClick = {
                            options = options.copy(templateStyle = style)
                            onOptionsChanged(options)
                        },
                        label = { Text(style.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("template_style_${style.name.lowercase()}")
                    )
                }
            }
            Text(
                text = options.templateStyle.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "2. Toggle Resume Sections",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            SectionToggleRow("Executive Summary", options.includeSummary) {
                options = options.copy(includeSummary = it)
                onOptionsChanged(options)
            }
            SectionToggleRow("Core Competencies", options.includeCompetencies) {
                options = options.copy(includeCompetencies = it)
                onOptionsChanged(options)
            }
            SectionToggleRow("Work Experience", options.includeExperience) {
                options = options.copy(includeExperience = it)
                onOptionsChanged(options)
            }
            SectionToggleRow("Project Experience (${projects.size})", options.includeProjects) {
                options = options.copy(includeProjects = it)
                onOptionsChanged(options)
            }
            SectionToggleRow("Education & Certifications", options.includeEducation) {
                options = options.copy(includeEducation = it)
                onOptionsChanged(options)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // In-App PDFPreviewer (via Android PdfRenderer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Live PDF Preview (${previewPages.size} page${if (previewPages.size == 1) "" else "s"})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (previewPages.size > 1) {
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (previewPages.isNotEmpty() && activePageIndex in previewPages.indices) {
                val bmp = previewPages[activePageIndex]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .testTag("pdf_preview_canvas")
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Rendered PDF Page ${activePageIndex + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        generatedFile?.let { file ->
                            downloadPdfLauncher.launch(file.name)
                        }
                    },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("customizer_download_pdf_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = "Download PDF", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        generatedFile?.let { file ->
                            Toast.makeText(context, "Opening ${options.templateStyle.label} PDF!", Toast.LENGTH_SHORT).show()
                            PdfExportHelper.viewPdf(context, file)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customizer_export_open_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Visibility, contentDescription = "Open PDF", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        generatedFile?.let { file ->
                            PdfExportHelper.sharePdf(
                                context = context,
                                file = file,
                                subject = "${result.candidateName} - ${options.templateStyle.label} Resume"
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customizer_share_pdf_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
}
