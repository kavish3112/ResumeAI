package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HeatmapSectionScore
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

@Composable
fun ResumeStrengthHeatmap(
    analysis: ResumeAnalysisResult?,
    resumeText: String,
    parsedResume: ParsedResumeData? = null,
    modifier: Modifier = Modifier
) {
    val cells = remember(analysis, resumeText, parsedResume) {
        ResumeQualityEngine.computeHeatmap(analysis, resumeText, parsedResume)
    }
    var selectedSection by remember(cells) { mutableStateOf(cells.minByOrNull { it.scorePercent }) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_strength_heatmap"),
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
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Resume Strength Heatmap",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Resume Strength Heatmap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any section cell to inspect strength vs improvement action",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2-column heatmap matrix
            cells.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { cell ->
                        HeatmapGridCell(
                            cell = cell,
                            isSelected = selectedSection?.sectionName == cell.sectionName,
                            onClick = { selectedSection = cell },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            selectedSection?.let { focus ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${focus.sectionName} (${focus.scorePercent}% • ${focus.statusLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = focus.recommendation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapGridCell(
    cell: HeatmapSectionScore,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = when {
        cell.scorePercent >= 82 -> ScoreGreen
        cell.scorePercent >= 68 -> MaterialTheme.colorScheme.primary
        cell.scorePercent >= 52 -> ScoreAmber
        else -> ScoreRose
    }
    val container = when {
        cell.scorePercent >= 82 -> ScoreGreenContainer.copy(alpha = 0.48f)
        cell.scorePercent >= 68 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        cell.scorePercent >= 52 -> ScoreAmberContainer.copy(alpha = 0.5f)
        else -> ScoreRose.copy(alpha = 0.14f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = if (isSelected) BorderStroke(1.5.dp, tint) else null,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("heatmap_cell_${cell.sectionName.lowercase().replace(" ", "_")}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = cell.statusLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Text(
                    text = "${cell.scorePercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = tint
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = cell.sectionName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (cell.scorePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = tint,
                trackColor = tint.copy(alpha = 0.2f)
            )
        }
    }
}
