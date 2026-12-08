package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ResumeAnalysisResult
import com.example.ui.ResumeViewModel
import com.example.ui.components.CareerProgressTrackerCard
import com.example.ui.components.InterviewHistoryProgressChart
import com.example.ui.components.ResumeDiffViewerCard
import com.example.ui.components.ResumeHistory
import com.example.ui.components.ResumeVersionHistoryCard
import com.example.ui.components.SkillTrendRadarChartCard
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.ScoreRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumeHistoryScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onSelectAnalysis: (ResumeAnalysisResult) -> Unit
) {
    val savedAnalyses by viewModel.savedAnalyses.collectAsStateWithLifecycle()
    val salaryHistory by viewModel.salaryEstimateHistory.collectAsStateWithLifecycle()
    val savedParsedResumes by viewModel.savedParsedResumes.collectAsStateWithLifecycle()
    val resumeVersions by viewModel.resumeVersions.collectAsStateWithLifecycle()
    val interviewHistory by viewModel.interviewHistory.collectAsStateWithLifecycle()
    val currentResumeDraft by viewModel.resumeInputText.collectAsStateWithLifecycle()
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    BackHandler {
        onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Resume History",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    ThemeToggleButton()
                    if (savedAnalyses.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirmDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear All History",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            ResumeHistory(
                viewModel = viewModel,
                onSelectAnalysis = onSelectAnalysis,
                onSelectParsedResume = { onBack() }
            )
            Spacer(modifier = Modifier.height(16.dp))
            CareerProgressTrackerCard(
                analyses = savedAnalyses,
                salaryHistory = salaryHistory,
                onDeleteSalaryRecord = { id -> viewModel.deleteSalaryEstimateRecord(id) },
                onClearSalaryHistory = { viewModel.clearSalaryEstimateHistory() },
                onSelectAnalysis = onSelectAnalysis,
                onSelectSalaryRecord = { record ->
                    viewModel.applySavedSalaryEstimate(record)
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            SkillTrendRadarChartCard(
                analyses = savedAnalyses,
                parsedResumes = savedParsedResumes
            )
            Spacer(modifier = Modifier.height(16.dp))
            ResumeVersionHistoryCard(
                versions = resumeVersions,
                canSaveCurrent = currentResumeDraft.trim().length >= 25,
                onSaveVersion = { label, notes -> viewModel.saveCurrentAsVersion(label, notes) },
                onRestoreVersion = { version ->
                    viewModel.restoreVersion(version)
                    onBack()
                },
                onDeleteVersion = { id -> viewModel.deleteVersion(id) }
            )
            Spacer(modifier = Modifier.height(16.dp))
            ResumeDiffViewerCard(versions = resumeVersions)
            Spacer(modifier = Modifier.height(16.dp))
            InterviewHistoryProgressChart(sessions = interviewHistory)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear All Resume History?") },
            text = { Text("This will permanently remove all saved resume analyses from the database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        savedAnalyses.forEach { viewModel.deleteSavedAnalysis(it.id) }
                        showClearConfirmDialog = false
                    }
                ) {
                    Text("Delete All", color = ScoreRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
