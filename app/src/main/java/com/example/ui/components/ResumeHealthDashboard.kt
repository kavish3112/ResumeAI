package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import kotlinx.coroutines.delay

@Composable
fun ResumeHealthDashboard(
    result: ResumeAnalysisResult,
    missingSkillsCount: Int,
    onQuickExportPdf: () -> Boolean,
    onOpenExportCustomizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var exportSuccess by remember { mutableStateOf(false) }
    var bounceTrigger by remember { mutableStateOf(false) }

    val buttonScale by animateFloatAsState(
        targetValue = if (bounceTrigger) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "export_bounce"
    )

    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger) {
            delay(220L)
            bounceTrigger = false
        }
    }

    LaunchedEffect(exportSuccess) {
        if (exportSuccess) {
            delay(2600L)
            exportSuccess = false
        }
    }

    val auditAlerts = remember(result.rawResumeText) {
        (ResumeQualityEngine.auditAccessibility(result.rawResumeText) +
            ResumeQualityEngine.auditLayout(result.rawResumeText))
            .count { it.severity != "Pass" }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_health_dashboard"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Resume Health Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Real-time ATS readiness & quality pulse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 Concise Health Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HealthMetricTile(
                    label = "Optimization",
                    value = "${result.overallScore}%",
                    subtitle = "Grade ${result.scoreGrade}",
                    icon = Icons.Default.CheckCircle,
                    accent = if (result.overallScore >= 80) ScoreGreen else ScoreAmber,
                    bgColor = if (result.overallScore >= 80) ScoreGreenContainer.copy(alpha = 0.4f) else ScoreAmberContainer.copy(alpha = 0.4f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_tile_optimization")
                )
                HealthMetricTile(
                    label = "Keyword Score",
                    value = "${result.scoreBreakdown.keywordRelevanceScore}%",
                    subtitle = "ATS alignment",
                    icon = Icons.Default.Key,
                    accent = MaterialTheme.colorScheme.primary,
                    bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_tile_keywords")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HealthMetricTile(
                    label = "Missing Skills",
                    value = "$missingSkillsCount gaps",
                    subtitle = "Target role benchmarks",
                    icon = Icons.Default.ErrorOutline,
                    accent = if (missingSkillsCount <= 2) ScoreGreen else ScoreAmber,
                    bgColor = if (missingSkillsCount <= 2) ScoreGreenContainer.copy(alpha = 0.35f) else ScoreAmberContainer.copy(alpha = 0.35f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_tile_missing_skills")
                )
                HealthMetricTile(
                    label = "A11y & Layout",
                    value = if (auditAlerts == 0) "Clean" else "$auditAlerts alerts",
                    subtitle = "Contrast & hierarchy",
                    icon = Icons.Default.Description,
                    accent = if (auditAlerts == 0) ScoreGreen else ScoreRose,
                    bgColor = if (auditAlerts == 0) ScoreGreenContainer.copy(alpha = 0.35f) else ScoreRose.copy(alpha = 0.1f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_tile_audit")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Export Actions Row with Bounce & Success Animation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        bounceTrigger = true
                        val ok = onQuickExportPdf()
                        if (ok) exportSuccess = true
                    },
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .scale(buttonScale)
                        .testTag("health_dashboard_export_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (exportSuccess) ScoreGreen else MaterialTheme.colorScheme.primary
                    )
                ) {
                    AnimatedContent(targetState = exportSuccess, label = "export_success_state") { isDone ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.FileDownload,
                                contentDescription = if (isDone) "PDF Exported" else "Export Optimized PDF",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDone) "PDF Saved!" else "Export PDF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenExportCustomizer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_export_customizer_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Customize PDF Template",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Customize", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun HealthMetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
    }
}
