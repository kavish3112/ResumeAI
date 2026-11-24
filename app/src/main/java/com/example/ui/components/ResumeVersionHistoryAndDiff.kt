package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeVersionItem
import com.example.data.repository.DiffLineKind
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResumeVersionHistoryCard(
    versions: List<ResumeVersionItem>,
    canSaveCurrent: Boolean,
    onSaveVersion: (label: String, notes: String) -> Unit,
    onRestoreVersion: (ResumeVersionItem) -> Unit,
    onDeleteVersion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var versionLabel by remember { mutableStateOf("") }
    var versionNotes by remember { mutableStateOf("") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("version_history_card"),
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
                            imageVector = Icons.Default.History,
                            contentDescription = "Resume Version History",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Resume Versioning & Score Growth (${versions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save iterations to Room DB & track ATS score gains",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Save current resume as a version
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = versionLabel,
                    onValueChange = { versionLabel = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("version_label_input"),
                    label = { Text("Version Label (e.g. Tailored Google)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        onSaveVersion(versionLabel, versionNotes)
                        versionLabel = ""
                        versionNotes = ""
                    },
                    enabled = canSaveCurrent,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("save_version_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Snapshot", fontWeight = FontWeight.Bold)
                }
            }

            if (versions.size >= 2) {
                Spacer(modifier = Modifier.height(12.dp))
                val ordered = versions.sortedBy { it.versionNumber }
                val lineColor = MaterialTheme.colorScheme.primary
                Text(
                    text = "Score Trajectory (${ordered.first().overallScore} -> ${ordered.last().overallScore})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ScoreGreen
                )
                Spacer(modifier = Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val stepX = w / (ordered.size - 1).coerceAtLeast(1)
                    val path = Path()
                    ordered.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val norm = (v.overallScore.coerceIn(30, 100) - 30) / 70f
                        val y = h - 10f - (norm * (h - 20f))
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
                    }
                    drawPath(path = path, color = lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (versions.isEmpty()) {
                Text(
                    text = "No resume snapshots saved yet. Click 'Snapshot' above to bookmark your current draft & score.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                versions.forEach { v ->
                    val dateStr = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(v.createdAt))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("version_item_${v.versionNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "v${v.versionNumber} — ${v.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${v.targetRole} • Score ${v.overallScore}/100 • $dateStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onRestoreVersion(v) },
                                    modifier = Modifier.testTag("restore_version_${v.versionNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "Restore version ${v.label}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteVersion(v.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete version",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResumeDiffViewerCard(
    versions: List<ResumeVersionItem>,
    modifier: Modifier = Modifier
) {
    if (versions.size < 2) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .testTag("resume_diff_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Resume Diff Viewer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Save at least 2 resume snapshots above to compare content edits and ATS score deltas side-by-side.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val sorted = remember(versions) { versions.sortedBy { it.versionNumber } }
    var leftIndex by remember(sorted) { mutableIntStateOf(0) }
    var rightIndex by remember(sorted) { mutableIntStateOf(sorted.lastIndex) }

    val oldVer = sorted.getOrElse(leftIndex) { sorted.first() }
    val newVer = sorted.getOrElse(rightIndex) { sorted.last() }
    val scoreDelta = newVer.overallScore - oldVer.overallScore
    val diffLines = remember(oldVer.id, newVer.id) {
        ResumeQualityEngine.computeDiff(oldVer.resumeText, newVer.resumeText)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_diff_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Side-by-Side Resume Diff",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (scoreDelta >= 0) ScoreGreenContainer else ScoreRose.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (scoreDelta >= 0) "+$scoreDelta pts" else "$scoreDelta pts",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (scoreDelta >= 0) ScoreGreen else ScoreRose
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Base Version:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sorted.forEachIndexed { idx, ver ->
                    FilterChip(
                        selected = idx == leftIndex,
                        onClick = { leftIndex = idx },
                        label = { Text("v${ver.versionNumber} (${ver.overallScore})", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Compare Against:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sorted.forEachIndexed { idx, ver ->
                    FilterChip(
                        selected = idx == rightIndex,
                        onClick = { rightIndex = idx },
                        label = { Text("v${ver.versionNumber} (${ver.overallScore})", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val changedOnly = diffLines.filter { it.kind != DiffLineKind.UNCHANGED || it.text.isNotBlank() }.take(35)
                changedOnly.forEach { line ->
                    val prefix = when (line.kind) {
                        DiffLineKind.ADDED -> "+"
                        DiffLineKind.REMOVED -> "-"
                        DiffLineKind.UNCHANGED -> " "
                    }
                    val bgColor = when (line.kind) {
                        DiffLineKind.ADDED -> ScoreGreenContainer.copy(alpha = 0.55f)
                        DiffLineKind.REMOVED -> ScoreRose.copy(alpha = 0.14f)
                        DiffLineKind.UNCHANGED -> MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    }
                    val txtColor = when (line.kind) {
                        DiffLineKind.ADDED -> ScoreGreen
                        DiffLineKind.REMOVED -> ScoreRose
                        DiffLineKind.UNCHANGED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$prefix ${line.text}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = txtColor
                        )
                    }
                }
            }
        }
    }
}
