package com.example.ui.components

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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeAuditIssue
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

@Composable
fun ResumeQualityAuditorsSection(
    resumeText: String,
    modifier: Modifier = Modifier
) {
    val accessibilityIssues = remember(resumeText) {
        ResumeQualityEngine.auditAccessibility(resumeText)
    }
    val layoutIssues = remember(resumeText) {
        ResumeQualityEngine.auditLayout(resumeText)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_quality_auditors"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AuditorCard(
            title = "Accessibility Auditor (WCAG & Screen Readers)",
            subtitle = "Scans heading structure, decorative glyphs, contrast & alt labeling",
            icon = Icons.Default.AccessibilityNew,
            issues = accessibilityIssues,
            cardTag = "accessibility_auditor_card"
        )

        AuditorCard(
            title = "Resume Layout & Typography Checker",
            subtitle = "Checks bullet consistency, indentation, hierarchy & page margins",
            icon = Icons.Default.FormatAlignLeft,
            issues = layoutIssues,
            cardTag = "layout_checker_card"
        )
    }
}

@Composable
private fun AuditorCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    issues: List<ResumeAuditIssue>,
    cardTag: String
) {
    val alertCount = issues.count { it.severity != "Pass" }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTag),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (alertCount == 0) ScoreGreenContainer else ScoreAmberContainer
                ) {
                    Text(
                        text = if (alertCount == 0) "All Pass" else "$alertCount Fixes",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (alertCount == 0) ScoreGreen else ScoreAmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            issues.forEach { issue ->
                AuditIssueRow(issue = issue)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuditIssueRow(issue: ResumeAuditIssue) {
    val tint = when (issue.severity) {
        "High" -> ScoreRose
        "Medium" -> ScoreAmber
        else -> ScoreGreen
    }
    val bg = when (issue.severity) {
        "High" -> ScoreRose.copy(alpha = 0.1f)
        "Medium" -> ScoreAmberContainer.copy(alpha = 0.45f)
        else -> ScoreGreenContainer.copy(alpha = 0.35f)
    }
    val badgeIcon = when (issue.severity) {
        "High" -> Icons.Default.ErrorOutline
        "Medium" -> Icons.Default.WarningAmber
        else -> Icons.Default.CheckCircle
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "[${issue.severity}] ${issue.title}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = issue.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Fix: ${issue.actionableFix}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
    }
}
