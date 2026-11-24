package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult
import com.example.ui.ResumeViewModel
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResumeHistory(
    viewModel: ResumeViewModel,
    onSelectAnalysis: (ResumeAnalysisResult) -> Unit,
    modifier: Modifier = Modifier,
    onSelectParsedResume: ((ParsedResumeData) -> Unit)? = null
) {
    val savedAnalyses by viewModel.savedAnalyses.collectAsState()
    val savedParsedResumes by viewModel.savedParsedResumes.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var activeSegment by remember { mutableIntStateOf(0) } // 0 = Evaluations, 1 = Parsed Resumes

    val filteredAnalyses = remember(savedAnalyses, searchQuery) {
        if (searchQuery.isBlank()) savedAnalyses
        else savedAnalyses.filter {
            it.candidateName.contains(searchQuery, ignoreCase = true) ||
                it.targetRole.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredParsed = remember(savedParsedResumes, searchQuery) {
        if (searchQuery.isBlank()) savedParsedResumes
        else savedParsedResumes.filter {
            it.candidateName.contains(searchQuery, ignoreCase = true) ||
                it.targetRole.contains(searchQuery, ignoreCase = true) ||
                it.technicalSkills.any { s -> s.contains(searchQuery, ignoreCase = true) }
        }
    }

    val avgScore = remember(savedAnalyses) {
        if (savedAnalyses.isEmpty()) 0 else savedAnalyses.map { it.overallScore }.average().toInt()
    }
    val highestScore = remember(savedAnalyses) {
        if (savedAnalyses.isEmpty()) 0 else savedAnalyses.maxOf { it.overallScore }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_history_component"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
            placeholder = { Text("Search Room history by name, role, or skill...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Room DB Source Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeSegment == 0,
                onClick = { activeSegment = 0 },
                label = { Text("Analysis Reports (${savedAnalyses.size})") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
            FilterChip(
                selected = activeSegment == 1,
                onClick = { activeSegment = 1 },
                label = { Text("Parsed Resumes (${savedParsedResumes.size})") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
        }

        if (activeSegment == 0) {
            if (savedAnalyses.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${savedAnalyses.size}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Evaluations", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$avgScore%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (avgScore >= 80) ScoreGreen else MaterialTheme.colorScheme.secondary
                            )
                            Text("Avg Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$highestScore%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ScoreGreen
                            )
                            Text("Best Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (filteredAnalyses.isEmpty()) {
                EmptyHistoryState(
                    title = if (searchQuery.isNotBlank()) "No matching evaluations found" else "No saved resume evaluations yet",
                    subtitle = "Analyze a resume to store it in Room DB and re-view it anytime."
                )
            } else {
                filteredAnalyses.forEach { item ->
                    ResumeHistoryReportCard(
                        item = item,
                        onClick = {
                            viewModel.selectSavedAnalysis(item)
                            onSelectAnalysis(item)
                        },
                        onDelete = { viewModel.deleteSavedAnalysis(item.id) }
                    )
                }
            }
        } else {
            if (filteredParsed.isEmpty()) {
                EmptyHistoryState(
                    title = if (searchQuery.isNotBlank()) "No matching parsed resumes" else "No parsed resumes saved yet",
                    subtitle = "Use the Resume Parser tab to extract structured data into Room DB."
                )
            } else {
                filteredParsed.forEach { parsed ->
                    ParsedHistoryCard(
                        item = parsed,
                        onClick = {
                            viewModel.parsedResumeState.value = parsed
                            viewModel.updateResumeText(parsed.rawText)
                            viewModel.updateTargetRole(parsed.targetRole)
                            onSelectParsedResume?.invoke(parsed)
                        },
                        onDelete = { viewModel.deleteParsedResume(parsed.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResumeHistoryReportCard(
    item: ResumeAnalysisResult,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val scoreColor = when {
        item.overallScore >= 85 -> ScoreGreen
        item.overallScore >= 70 -> MaterialTheme.colorScheme.primary
        item.overallScore >= 55 -> ScoreAmber
        else -> ScoreRose
    }
    val dateFormatted = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(item.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("history_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(scoreColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${item.overallScore}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = scoreColor
                            )
                            Text(text = item.scoreGrade, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = scoreColor)
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = item.candidateName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.targetRole,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Delete analysis", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.scoreExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ScoreGreenContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "Match: ${item.jobOpportunityRate}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScoreGreen
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Re-view Report",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ParsedHistoryCard(
    item: ParsedResumeData,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatted = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(item.timestamp))
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("parsed_history_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.candidateName.ifBlank { "Candidate" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(text = "${item.targetRole} • ${item.technicalSkills.size} skills extracted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(text = dateFormatted, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Delete parsed resume", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
