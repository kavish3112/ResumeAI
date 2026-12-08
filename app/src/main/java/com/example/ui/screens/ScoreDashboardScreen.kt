package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.SalaryEstimateRecord
import com.example.data.model.SampleResume
import com.example.data.model.SampleResumeData
import com.example.data.model.SkillStrength
import com.example.data.model.SkillWeakness
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.ResumeUiState
import com.example.ui.ResumeViewModel
import com.example.ui.components.CareerProgressTrackerCard
import com.example.ui.components.CompetencyBalanceDonutCard
import com.example.ui.components.DashboardSkillFilter
import com.example.ui.components.ResumeScoreCard
import com.example.ui.components.SkillStrengthsWeaknessesChartCard
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.buildCompetencyChartPoints
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

@Composable
fun ScoreDashboardScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onOpenImprovements: (ResumeAnalysisResult) -> Unit = {},
    onOpenSkillGaps: () -> Unit = {},
    onOpenFullAnalysis: (ResumeAnalysisResult) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedAnalyses by viewModel.savedAnalyses.collectAsStateWithLifecycle()
    val salaryHistory by viewModel.salaryEstimateHistory.collectAsStateWithLifecycle()
    val resumeInputText by viewModel.resumeInputText.collectAsStateWithLifecycle()
    val targetRoleInput by viewModel.targetRoleInput.collectAsStateWithLifecycle()
    val experienceLevelInput by viewModel.experienceLevelInput.collectAsStateWithLifecycle()

    var selectedSampleIndex by remember { mutableIntStateOf(0) }
    val samples = SampleResumeData.samples

    val activeSuccessResult = (uiState as? ResumeUiState.Success)?.result
    val hasDraftResume = resumeInputText.trim().length >= 30

    val resolvedResult: ResumeAnalysisResult
    val sourceLabel: String
    val isPreviewMode: Boolean

    when {
        activeSuccessResult != null -> {
            resolvedResult = activeSuccessResult
            sourceLabel = "Active AI Resume Evaluation"
            isPreviewMode = false
        }
        hasDraftResume -> {
            val roleHint = targetRoleInput.ifBlank { "Senior Software Engineer" }
            resolvedResult = remember(resumeInputText, roleHint, experienceLevelInput) {
                RoleResumeAnalyzerEngine.analyzeResumeLocally(
                    resumeText = resumeInputText,
                    targetRoleHint = roleHint,
                    experienceLevelHint = experienceLevelInput
                )
            }
            sourceLabel = "Live Draft Score Preview"
            isPreviewMode = true
        }
        savedAnalyses.isNotEmpty() -> {
            resolvedResult = savedAnalyses.first()
            sourceLabel = "Latest Saved Evaluation"
            isPreviewMode = false
        }
        else -> {
            val sample = samples[selectedSampleIndex.coerceIn(0, samples.lastIndex)]
            resolvedResult = remember(sample.id) {
                RoleResumeAnalyzerEngine.analyzeResumeLocally(
                    resumeText = sample.resumeText,
                    targetRoleHint = sample.targetRole,
                    experienceLevelHint = sample.experienceLevel
                )
            }
            sourceLabel = "Interactive Sample Preview (${sample.title})"
            isPreviewMode = true
        }
    }

    ScoreDashboardScreenContent(
        result = resolvedResult,
        sourceLabel = sourceLabel,
        isPreviewMode = isPreviewMode,
        sampleOptions = if (activeSuccessResult == null && !hasDraftResume && savedAnalyses.isEmpty()) samples else emptyList(),
        selectedSampleIndex = selectedSampleIndex,
        onSelectSample = { index -> selectedSampleIndex = index },
        onRunFullAiAnalysis = {
            if (!hasDraftResume && activeSuccessResult == null) {
                val sample = samples[selectedSampleIndex.coerceIn(0, samples.lastIndex)]
                viewModel.loadSample(sample)
            }
            viewModel.analyzeResume()
        },
        onOpenFullAnalysis = { onOpenFullAnalysis(resolvedResult) },
        onOpenImprovements = { onOpenImprovements(resolvedResult) },
        onOpenSkillGaps = onOpenSkillGaps,
        historicalAnalyses = savedAnalyses,
        salaryHistory = salaryHistory,
        onDeleteSalaryRecord = { id -> viewModel.deleteSalaryEstimateRecord(id) },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreDashboardScreenContent(
    result: ResumeAnalysisResult,
    sourceLabel: String = "Resume Evaluation",
    isPreviewMode: Boolean = false,
    sampleOptions: List<SampleResume> = emptyList(),
    selectedSampleIndex: Int = 0,
    onSelectSample: (Int) -> Unit = {},
    onRunFullAiAnalysis: () -> Unit = {},
    onOpenFullAnalysis: () -> Unit = {},
    onOpenImprovements: () -> Unit = {},
    onOpenSkillGaps: () -> Unit = {},
    onBack: () -> Unit,
    historicalAnalyses: List<ResumeAnalysisResult> = emptyList(),
    salaryHistory: List<SalaryEstimateRecord> = emptyList(),
    onDeleteSalaryRecord: ((String) -> Unit)? = null
) {
    var selectedFilter by remember { mutableStateOf(DashboardSkillFilter.ALL) }

    BackHandler { onBack() }

    val chartPoints = remember(result.id, result.strengths, result.weaknesses, result.scoreBreakdown) {
        buildCompetencyChartPoints(
            strengths = result.strengths,
            weaknesses = result.weaknesses,
            breakdown = result.scoreBreakdown
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("score_dashboard_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Score & Skills Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${result.candidateName} • ${result.targetRole}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("score_dashboard_back_button")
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
                    .testTag("score_dashboard_lazy_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Telemetry Source & Sample / AI Action Strip
                item(key = "dashboard_source_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPreviewMode) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            ScoreGreenContainer.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isPreviewMode) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            } else {
                                ScoreGreen.copy(alpha = 0.28f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_source_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Insights,
                                        contentDescription = null,
                                        tint = if (isPreviewMode) MaterialTheme.colorScheme.primary else ScoreGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = sourceLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${result.strengths.size} strengths • ${result.weaknesses.size} skill gaps detected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isPreviewMode) {
                                    Button(
                                        onClick = onRunFullAiAnalysis,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("dashboard_run_ai_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Run AI Scan", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onOpenFullAnalysis,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("dashboard_open_full_analysis_button")
                                    ) {
                                        Text("Full Report", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            if (sampleOptions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sampleOptions.forEachIndexed { idx, sample ->
                                        FilterChip(
                                            selected = idx == selectedSampleIndex,
                                            onClick = { onSelectSample(idx) },
                                            label = { Text(sample.title) },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("dashboard_sample_chip_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Hero Resume Score Gauge + Recharts-style 4-Dimension Score Breakdown
                item(key = "dashboard_score_card") {
                    ResumeScoreCard(
                        score = result.overallScore,
                        grade = result.scoreGrade,
                        scoreExplanation = result.scoreExplanation,
                        breakdown = result.scoreBreakdown
                    )
                }

                // 3. Quick Metric Summary Row
                item(key = "dashboard_kpi_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardKpiPill(
                            label = "Keywords",
                            value = "${result.scoreBreakdown.keywordRelevanceScore}%",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardKpiPill(
                            label = "Impact",
                            value = "${result.scoreBreakdown.impactMetricsScore}%",
                            accent = ScoreGreen,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardKpiPill(
                            label = "Job Match",
                            value = result.jobOpportunityRate.substringBefore(" "),
                            accent = ScoreAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4. Competency Balance Donut Chart
                item(key = "dashboard_balance_donut") {
                    CompetencyBalanceDonutCard(
                        strengthsCount = result.strengths.size,
                        weaknessesCount = result.weaknesses.size,
                        overallScore = result.overallScore
                    )
                }

                // 5. Recharts-Style Strengths vs Weaknesses BarChart & Interactive Tooltip
                item(key = "dashboard_strengths_weaknesses_chart") {
                    SkillStrengthsWeaknessesChartCard(
                        allPoints = chartPoints,
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it }
                    )
                }

                // 5b. Historical Career Progress Tracker (Room Scores + Salary Estimates)
                if (historicalAnalyses.isNotEmpty() || salaryHistory.isNotEmpty()) {
                    item(key = "dashboard_career_progress") {
                        CareerProgressTrackerCard(
                            analyses = historicalAnalyses,
                            salaryHistory = salaryHistory,
                            onDeleteSalaryRecord = onDeleteSalaryRecord
                        )
                    }
                }

                // 6. Detailed Breakdown Header
                item(key = "dashboard_breakdown_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (selectedFilter) {
                                    DashboardSkillFilter.ALL -> "Strengths & Weaknesses Details"
                                    DashboardSkillFilter.STRENGTHS -> "Strength Areas (${result.strengths.size})"
                                    DashboardSkillFilter.WEAKNESSES -> "Weakness Areas (${result.weaknesses.size})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // 7. Detailed Strength Cards
                if (selectedFilter == DashboardSkillFilter.ALL || selectedFilter == DashboardSkillFilter.STRENGTHS) {
                    itemsIndexed(
                        items = result.strengths,
                        key = { index, item -> "strength_${index}_${item.area}" }
                    ) { index, strength ->
                        DashboardStrengthCard(
                            strength = strength,
                            modifier = Modifier.testTag("dashboard_strength_card_$index")
                        )
                    }
                }

                // 8. Detailed Weakness Cards
                if (selectedFilter == DashboardSkillFilter.ALL || selectedFilter == DashboardSkillFilter.WEAKNESSES) {
                    itemsIndexed(
                        items = result.weaknesses,
                        key = { index, item -> "weakness_${index}_${item.area}" }
                    ) { index, weakness ->
                        DashboardWeaknessCard(
                            weakness = weakness,
                            modifier = Modifier.testTag("dashboard_weakness_card_$index")
                        )
                    }
                }

                // 9. Actionable Next Steps
                item(key = "dashboard_action_ctas") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenImprovements,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dashboard_cta_improvements")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fix Weaknesses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onOpenSkillGaps,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dashboard_cta_skill_gaps")
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skill Gaps & Courses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardStrengthCard(
    strength: SkillStrength,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(ScoreGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Strength",
                        tint = ScoreGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = strength.area,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (strength.details.isNotBlank()) {
                Text(
                    text = strength.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            if (strength.marketAdvantage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ScoreGreenContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = ScoreGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Market Edge: ${strength.marketAdvantage}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ScoreGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardWeaknessCard(
    weakness: SkillWeakness,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(ScoreAmberContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Weakness",
                        tint = ScoreAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = weakness.area,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (weakness.impactOnHiring.isNotBlank()) {
                Text(
                    text = "Hiring Impact: ${weakness.impactOnHiring}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ScoreRose,
                    lineHeight = 18.sp
                )
            }

            if (weakness.recommendedFix.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Recommended Fix: ${weakness.recommendedFix}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
