package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.RoleSalaryComparisonItem
import com.example.data.model.SalaryEstimateRecord
import com.example.data.model.SalaryEstimation
import com.example.data.model.SalaryEstimatorUiState
import com.example.data.model.SampleResumeData
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.ResumeUiState
import com.example.ui.ResumeViewModel
import com.example.ui.components.CareerProgressTrackerCard
import com.example.ui.components.SalaryMarketDashboardCard
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreRose

@Composable
fun SalaryDashboardScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val salaryUiState by viewModel.salaryEstimatorUiState.collectAsStateWithLifecycle()
    val salaryResult by viewModel.salaryEstimatorResult.collectAsStateWithLifecycle()
    val sourceBadge by viewModel.salaryEstimatorSourceBadge.collectAsStateWithLifecycle()
    val isLoading by viewModel.isSalaryEstimatorLoading.collectAsStateWithLifecycle()
    val role by viewModel.salaryEstimatorRole.collectAsStateWithLifecycle()
    val targetRoleInput by viewModel.targetRoleInput.collectAsStateWithLifecycle()
    val experienceLevel by viewModel.salaryEstimatorExperience.collectAsStateWithLifecycle()
    val location by viewModel.salaryEstimatorLocation.collectAsStateWithLifecycle()
    val jobTitles by viewModel.salaryEstimatorJobTitles.collectAsStateWithLifecycle()
    val recommendedRoles by viewModel.recommendedTargetJobTitles.collectAsStateWithLifecycle()
    val resumeText by viewModel.resumeInputText.collectAsStateWithLifecycle()
    val savedAnalyses by viewModel.savedAnalyses.collectAsStateWithLifecycle()
    val salaryHistory by viewModel.salaryEstimateHistory.collectAsStateWithLifecycle()
    val parsedResume by viewModel.parsedResumeState.collectAsStateWithLifecycle()

    val activeAnalysis = (uiState as? ResumeUiState.Success)?.result
    val resolvedText = when {
        resumeText.trim().length >= 30 -> resumeText
        activeAnalysis?.rawResumeText?.isNotBlank() == true -> activeAnalysis.rawResumeText
        savedAnalyses.isNotEmpty() -> savedAnalyses.first().rawResumeText
        else -> SampleResumeData.samples.first().resumeText
    }
    val resolvedRole = role.ifBlank { targetRoleInput }
        .ifBlank { activeAnalysis?.targetRole.orEmpty() }
        .ifBlank { SampleResumeData.samples.first().targetRole }

    val resolvedSkills = remember(resolvedText, parsedResume, activeAnalysis) {
        val candidate = viewModel.resolvedCandidateSkills(resolvedText)
        if (candidate.isNotEmpty()) candidate else RoleResumeAnalyzerEngine.extractGeneralSkills(resolvedText)
    }

    val resolvedRecommended = remember(resolvedRole, recommendedRoles, jobTitles, resolvedSkills, resolvedText) {
        (listOf(resolvedRole) + recommendedRoles +
            RoleResumeAnalyzerEngine.recommendAdjacentRolesForResume(
                resumeText = resolvedText,
                targetRole = resolvedRole,
                resumeJobTitles = jobTitles,
                explicitSkills = resolvedSkills
            ))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(4)
    }

    val previewEstimate = remember(resolvedRole, experienceLevel, resolvedSkills, jobTitles, location, resolvedRecommended) {
        RoleResumeAnalyzerEngine.estimateSalaryOffline(
            role = resolvedRole,
            experienceLevel = experienceLevel,
            skills = resolvedSkills,
            resumeJobTitles = jobTitles,
            location = location
        ).copy(
            recommendedRolesAnalyzed = resolvedRecommended
        )
    }

    val displayedEstimate = when (val state = salaryUiState) {
        is SalaryEstimatorUiState.Success -> state.estimate
        else -> salaryResult ?: activeAnalysis?.salaryEstimation?.let { base ->
            if (base.roleBenchmarks.isNotEmpty()) base else previewEstimate.copy(
                minSalary = base.minSalary.takeIf { it > 0 } ?: previewEstimate.minSalary,
                medianSalary = base.medianSalary.takeIf { it > 0 } ?: previewEstimate.medianSalary,
                maxSalary = base.maxSalary.takeIf { it > 0 } ?: previewEstimate.maxSalary,
                topPayingSkills = base.topPayingSkills.ifEmpty { previewEstimate.topPayingSkills },
                marketInsight = base.marketInsight.ifBlank { previewEstimate.marketInsight }
            )
        } ?: previewEstimate
    }

    val displayedBadge = when (val state = salaryUiState) {
        is SalaryEstimatorUiState.Success -> state.sourceBadge
        else -> sourceBadge ?: "Resume & Recommended Roles Benchmark Preview"
    }

    SalaryDashboardScreenContent(
        estimate = displayedEstimate,
        sourceBadge = displayedBadge,
        evaluatedRole = resolvedRole,
        evaluatedExperience = experienceLevel,
        evaluatedLocation = location,
        resumeJobTitles = jobTitles,
        recommendedRoles = resolvedRecommended,
        skills = resolvedSkills,
        isLoading = isLoading || salaryUiState is SalaryEstimatorUiState.Loading,
        errorMessage = (salaryUiState as? SalaryEstimatorUiState.Error)?.message,
        historicalAnalyses = savedAnalyses,
        salaryHistory = salaryHistory,
        onRunGroundedAnalysis = { target ->
            viewModel.analyzeResumeSalaryDashboard(
                role = target,
                experienceLevel = experienceLevel,
                location = location,
                recommendedRoles = resolvedRecommended
            )
        },
        onRunExternalApiAnalysis = {
            viewModel.calculateSalaryEstimateFromExternalApi(
                parsedExperience = experienceLevel,
                location = location,
                role = resolvedRole,
                skills = resolvedSkills,
                jobTitles = jobTitles
            )
        },
        onSelectHistoryRecord = { record -> viewModel.applySavedSalaryEstimate(record) },
        onDeleteSalaryRecord = { id -> viewModel.deleteSalaryEstimateRecord(id) },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SalaryDashboardScreenContent(
    estimate: SalaryEstimation,
    sourceBadge: String,
    evaluatedRole: String,
    evaluatedExperience: String,
    evaluatedLocation: String,
    resumeJobTitles: List<String> = emptyList(),
    recommendedRoles: List<String> = emptyList(),
    skills: List<String> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    historicalAnalyses: List<ResumeAnalysisResult> = emptyList(),
    salaryHistory: List<SalaryEstimateRecord> = emptyList(),
    onRunGroundedAnalysis: (String) -> Unit = {},
    onRunExternalApiAnalysis: () -> Unit = {},
    onSelectHistoryRecord: (SalaryEstimateRecord) -> Unit = {},
    onDeleteSalaryRecord: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("salary_dashboard_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Market Salary Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$evaluatedRole • $evaluatedLocation",
                            style = MaterialTheme.typography.labelSmall,
                            color = SalaryPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("salary_dashboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    ThemeToggleButton()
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
                    .testTag("salary_dashboard_lazy_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Controls & Resume Context Banner
                item(key = "salary_dashboard_context_banner") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SalaryPurpleContainer.copy(alpha = 0.30f)
                        ),
                        border = BorderStroke(1.dp, SalaryPurple.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Insights,
                                    contentDescription = null,
                                    tint = SalaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Resume vs Recommended Roles Salary Analysis",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${skills.size} resume skills • $evaluatedExperience • Powered by Gemini 4 Hydrogen Search Grounding",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (recommendedRoles.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    recommendedRoles.forEachIndexed { idx, recRole ->
                                        FilterChip(
                                            selected = evaluatedRole.equals(recRole, ignoreCase = true),
                                            onClick = { onRunGroundedAnalysis(recRole) },
                                            label = { Text(recRole) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("salary_dashboard_role_chip_$idx")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onRunGroundedAnalysis(evaluatedRole) },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SalaryPurple),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("salary_dashboard_analyze_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Searching Live Market...", color = Color.White, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Live Market Estimate", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onRunExternalApiAnalysis,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("salary_dashboard_external_api_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = "Calculate via External Salary API",
                                        tint = SalaryPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("API Sync", color = SalaryPurple, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    item(key = "salary_dashboard_error_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ScoreRose.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_dashboard_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Market query error",
                                        tint = ScoreRose,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ScoreRose,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRunGroundedAnalysis(evaluatedRole) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Search Grounding", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 2. Main Salary Market Dashboard Card (KPIs + Role Comparison + Chart + Grounding Citations)
                item(key = "salary_dashboard_main_card") {
                    SalaryMarketDashboardCard(
                        result = estimate,
                        evaluatedRole = evaluatedRole,
                        evaluatedExperience = evaluatedExperience,
                        evaluatedLocation = evaluatedLocation,
                        sourceBadge = sourceBadge,
                        resumeJobTitles = resumeJobTitles,
                        onSelectRecommendedRole = { benchmark: RoleSalaryComparisonItem ->
                            onRunGroundedAnalysis(benchmark.roleTitle)
                        }
                    )
                }

                // 3. Historical Progress Tracker
                if (salaryHistory.isNotEmpty() || historicalAnalyses.isNotEmpty()) {
                    item(key = "salary_dashboard_history") {
                        CareerProgressTrackerCard(
                            analyses = historicalAnalyses,
                            salaryHistory = salaryHistory,
                            onDeleteSalaryRecord = onDeleteSalaryRecord,
                            onSelectSalaryRecord = onSelectHistoryRecord
                        )
                    }
                }

                item(key = "salary_dashboard_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
