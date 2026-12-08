package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ApplicationStatus
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.ResumeViewModel
import com.example.ui.components.AbSplitTestPanel
import com.example.ui.components.AiCareerCoachChat
import com.example.ui.components.CareerAdviceSection
import com.example.ui.components.CareerMilestonesCard
import com.example.ui.components.CareerPath
import com.example.ui.components.CompanyRecommendationsSection
import com.example.ui.components.CoverLetterGeneratorCard
import com.example.ui.components.ExportCustomizerAndPreviewSheet
import com.example.ui.components.ImprovementsSection
import com.example.ui.components.IndustryTagsSection
import com.example.ui.components.JobApplicationTrackerDashboard
import com.example.ui.components.JobDiscoverySection
import com.example.ui.components.JobSearch
import com.example.ui.components.LinkedInSummaryCardFromAnalysis
import com.example.ui.components.MissingKeywordsHighlighter
import com.example.ui.components.OptimizedTemplateMockup
import com.example.ui.components.ResumeAuthenticityCard
import com.example.ui.components.ResumeDiffViewerCard
import com.example.ui.components.ResumeHealthDashboard
import com.example.ui.components.ResumeQualityAuditorsSection
import com.example.ui.components.ResumeScoreCard
import com.example.ui.components.ResumeStrengthHeatmap
import com.example.ui.components.ResumeVersionHistoryCard
import com.example.ui.components.SalaryCard
import com.example.ui.components.SalaryEstimator
import com.example.ui.components.SalaryNegotiationCoachCard
import com.example.ui.components.SkillGapAnalysis
import com.example.ui.components.StrengthsWeaknessesSection
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisResultScreen(
    result: ResumeAnalysisResult,
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onStartMockInterview: (resumeText: String, targetRole: String) -> Unit = { _, _ -> },
    onStartAudioInterview: (resumeText: String, targetRole: String) -> Unit = { _, _ -> },
    onViewHistory: () -> Unit = {},
    onOpenLinkedInSync: () -> Unit = {},
    onOpenSkillBenchmark: () -> Unit = {},
    onOpenRecommendedSkills: () -> Unit = {},
    onOpenSkillVisualization: () -> Unit = {},
    onOpenMatchedJobs: () -> Unit = {},
    onOpenScoreDashboard: () -> Unit = {},
    onOpenSalaryDashboard: () -> Unit = {}
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeDetailTab.collectAsState()
    val dynamicSalary by viewModel.dynamicSalaryState.collectAsState()
    val isSalaryLoading by viewModel.isSalaryLoading.collectAsState()
    val careerAdviceTips by viewModel.careerAdviceTips.collectAsState()
    val isCareerAdviceLoading by viewModel.isCareerAdviceLoading.collectAsState()
    val selectedAdviceIndustry by viewModel.selectedAdviceIndustry.collectAsState()

    val recommendedCourses by viewModel.recommendedCourses.collectAsState()
    val isCoursesLoading by viewModel.isCoursesLoading.collectAsState()
    val discoveredJobs by viewModel.discoveredJobs.collectAsStateWithLifecycle()
    val isJobsLoading by viewModel.isJobsLoading.collectAsStateWithLifecycle()
    val jobDiscoveryError by viewModel.jobDiscoveryError.collectAsStateWithLifecycle()
    val jobDiscoverySourceBadge by viewModel.jobDiscoverySourceBadge.collectAsStateWithLifecycle()
    val jobDiscoveryFilterState by viewModel.jobDiscoveryFilterState.collectAsStateWithLifecycle()
    val userSkillSetForGap by viewModel.userSkillSetForGap.collectAsStateWithLifecycle()
    val experienceLevelInput by viewModel.experienceLevelInput.collectAsStateWithLifecycle()
    val parsedResume by viewModel.parsedResumeState.collectAsStateWithLifecycle()
    val externalJobs by viewModel.externalJobs.collectAsState()
    val exportOptions by viewModel.exportOptions.collectAsState()
    val resumeVersions by viewModel.resumeVersions.collectAsState()
    val careerMilestones by viewModel.careerMilestones.collectAsState()
    val gapMissingSkills by viewModel.gapMissingSkills.collectAsState()

    var showExportSheet by remember { mutableStateOf(false) }
    val extractedProjects = remember(result.rawResumeText, parsedResume) {
        parsedResume?.projects?.takeIf { it.isNotEmpty() }
            ?: ResumeQualityEngine.extractProjectExperiences(result.rawResumeText)
    }

    BackHandler {
        onBack()
    }

    val tabTitles = listOf(
        "Overview & Score",
        "Strengths & Gaps",
        "Improvements (3-5)",
        "Companies (5)",
        "Salary & Market",
        "Skill Gaps & Courses",
        "Job Search",
        "Optimized & LinkedIn",
        "Career Advice",
        "Career Path",
        "AI Coach",
        "Versions & Diff",
        "Tracker & A/B"
    )

    val tabIcons = listOf(
        Icons.Default.Speed,
        Icons.Default.CompareArrows,
        Icons.Default.Tune,
        Icons.Default.Business,
        Icons.Default.MonetizationOn,
        Icons.Default.School,
        Icons.Default.BusinessCenter,
        Icons.Default.Description,
        Icons.Default.Lightbulb,
        Icons.Default.AccountTree,
        Icons.Default.SmartToy,
        Icons.Default.Compare,
        Icons.Default.TrackChanges
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Bar
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = result.candidateName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.targetRole,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Input"
                    )
                }
            },
            actions = {
                ThemeToggleButton()
                IconButton(
                    onClick = onOpenScoreDashboard,
                    modifier = Modifier.testTag("top_bar_score_dashboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Open Score & Skills Visual Dashboard",
                        tint = ScoreGreen
                    )
                }
                IconButton(
                    onClick = { onStartMockInterview(result.rawResumeText, result.targetRole) },
                    modifier = Modifier.testTag("top_bar_mock_interview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "AI Video Mock Interview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { onStartAudioInterview(result.rawResumeText, result.targetRole) },
                    modifier = Modifier.testTag("top_bar_audio_interview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "AI Audio Interview Studio",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onViewHistory,
                    modifier = Modifier.testTag("top_bar_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Resume History"
                    )
                }
                IconButton(
                    onClick = {
                        val pdfFile = com.example.util.PdfExportHelper.exportAnalysisReportToPdf(
                            context = context,
                            result = result
                        )
                        if (pdfFile != null) {
                            com.example.util.PdfExportHelper.sharePdf(
                                context = context,
                                file = pdfFile,
                                subject = "Resume Analysis Report - ${result.candidateName} (${result.overallScore}/100)"
                            )
                        } else {
                            android.widget.Toast.makeText(
                                context,
                                "Unable to generate analysis PDF report.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.testTag("top_bar_share_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Analysis Report as PDF"
                    )
                }

                IconButton(
                    onClick = {
                        val pdfFile = com.example.util.PdfExportHelper.exportOptimizedResumeToPdf(
                            context = context,
                            candidateName = result.candidateName,
                            targetRole = result.targetRole,
                            template = result.optimizedTemplate
                        )
                        if (pdfFile != null) {
                            android.widget.Toast.makeText(context, "Exported Formatted PDF!", android.widget.Toast.LENGTH_SHORT).show()
                            com.example.util.PdfExportHelper.viewPdf(context, pdfFile)
                        } else {
                            android.widget.Toast.makeText(context, "Failed to generate PDF.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("appbar_export_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Export Formatted PDF",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        // Scrollable Tabs
        ScrollableTabRow(
            selectedTabIndex = activeTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = activeTab == index,
                    onClick = { viewModel.setDetailTab(index) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = tabIcons[index],
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = title, fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                )
            }
        }

        // Active Content Body
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // Overview & Score Tab
                    item {
                        ResumeHealthDashboard(
                            result = result,
                            missingSkillsCount = gapMissingSkills.size,
                            onQuickExportPdf = {
                                val file = com.example.util.PdfExportHelper.exportOptimizedResumeToPdf(
                                    context = context,
                                    candidateName = result.candidateName,
                                    targetRole = result.targetRole,
                                    template = result.optimizedTemplate,
                                    options = exportOptions,
                                    projects = extractedProjects
                                )
                                if (file != null) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Exported Formatted PDF!",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                    com.example.util.PdfExportHelper.viewPdf(context, file)
                                    true
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Failed to generate PDF.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                    false
                                }
                            },
                            onOpenExportCustomizer = { showExportSheet = true }
                        )
                    }

                    item {
                        ResumeScoreCard(
                            score = result.overallScore,
                            grade = result.scoreGrade,
                            scoreExplanation = result.scoreExplanation,
                            breakdown = result.scoreBreakdown
                        )
                    }

                    item {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onOpenScoreDashboard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_score_dashboard_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Interactive Score & Strengths/Weaknesses Dashboard",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    item {
                        ResumeStrengthHeatmap(
                            analysis = result,
                            resumeText = result.rawResumeText,
                            parsedResume = parsedResume
                        )
                    }

                    // Fake vs. Real Resume Authenticity Verdict Card
                    item {
                        ResumeAuthenticityCard(result = result.authenticityResult)
                    }

                    item {
                        CareerMilestonesCard(
                            milestones = careerMilestones,
                            resumeScore = result.overallScore,
                            targetRole = result.targetRole
                        )
                    }

                    // Job Opportunity Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("job_opportunity_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(ScoreGreenContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TrendingUp,
                                                contentDescription = null,
                                                tint = ScoreGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Job Opportunity & Match",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Hiring market probability",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ScoreGreenContainer
                                    ) {
                                        Text(
                                            text = result.jobOpportunityRate,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ScoreGreen
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = result.jobOpportunitySummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    // AI Mock Interview CTA Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cta_mock_interview_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Videocam,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Video Mock Interview",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Simulate a live interview for ${result.targetRole} with AI speech, camera/mic, and comprehensive scoring.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { onStartMockInterview(result.rawResumeText, result.targetRole) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("start_mock_interview_cta_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start Mock Interview", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Quick Teasers to other sections
                    item {
                        SalaryCard(
                            salary = dynamicSalary ?: result.salaryEstimation,
                            isLoading = isSalaryLoading,
                            onRecalculate = {
                                viewModel.estimateSalaryRange(
                                    skills = result.strengths.map { it.area } + result.salaryEstimation.topPayingSkills,
                                    role = result.targetRole
                                )
                            }
                        )
                    }
                }

                1 -> {
                    // Strengths & Gaps Comparison Tab
                    item {
                        StrengthsWeaknessesSection(
                            strengths = result.strengths,
                            weaknesses = result.weaknesses
                        )
                    }
                    item {
                        MissingKeywordsHighlighter(
                            resumeText = result.rawResumeText,
                            targetRole = result.targetRole,
                            onTargetRoleChange = { viewModel.updateTargetRole(it) },
                            parsedSkills = parsedResume?.technicalSkills.orEmpty()
                        )
                    }
                    item {
                        ResumeQualityAuditorsSection(resumeText = result.rawResumeText)
                    }
                }

                2 -> {
                    // Key Improvements Tab (3-5 areas with Current vs Ideal comparison)
                    item {
                        ImprovementsSection(
                            improvements = result.keyImprovements
                        )
                    }
                }

                3 -> {
                    // Target Companies Tab (5 companies)
                    item {
                        CompanyRecommendationsSection(
                            companies = result.recommendedCompanies
                        )
                    }
                }

                4 -> {
                    // Salary & Market Tab featuring SalaryEstimator + Negotiation Coach
                    item {
                        SalaryEstimator(
                            viewModel = viewModel,
                            onOpenFullDashboard = onOpenSalaryDashboard
                        )
                    }
                    item {
                        SalaryNegotiationCoachCard(
                            viewModel = viewModel,
                            targetRole = result.targetRole,
                            salaryEstimation = dynamicSalary ?: result.salaryEstimation
                        )
                    }
                }

                5 -> {
                    // Skill Gap Analysis & Bridge Online Courses + Certifications
                    item {
                        SkillGapAnalysis(
                            viewModel = viewModel,
                            onOpenBenchmarkScreen = onOpenSkillBenchmark,
                            onOpenRecommendedSkillsScreen = onOpenRecommendedSkills,
                            onOpenVisualizationScreen = onOpenSkillVisualization
                        )
                    }
                }

                6 -> {
                    // Live External Job Search + AI Job Opportunities
                    item {
                        JobSearch(
                            viewModel = viewModel,
                            onCompareSkillGap = { viewModel.setDetailTab(5) },
                            onOpenLazyJobsScreen = onOpenMatchedJobs
                        )
                    }
                    item {
                        val activeResumeText = result.rawResumeText
                        val activeSkills = remember(userSkillSetForGap, parsedResume, activeResumeText) {
                            (parsedResume?.technicalSkills.orEmpty() + userSkillSetForGap + result.optimizedTemplate.coreCompetencies)
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase() }
                        }
                        val activeExperienceLevel = remember(experienceLevelInput, parsedResume) {
                            parsedResume?.yearsOfExperience?.takeIf {
                                it.isNotBlank() && experienceLevelInput == "Mid-Senior Level"
                            } ?: experienceLevelInput.ifBlank { "Mid-Senior Level" }
                        }
                        JobDiscoverySection(
                            jobs = discoveredJobs,
                            onTrackJob = { job ->
                                viewModel.trackJobPosting(
                                    jobTitle = job.jobTitle,
                                    companyName = job.companyName,
                                    location = job.location,
                                    salaryRange = job.salaryEstimate,
                                    status = ApplicationStatus.APPLIED
                                )
                            },
                            experienceLevel = activeExperienceLevel,
                            candidateSkills = activeSkills,
                            sourceBadge = jobDiscoverySourceBadge,
                            isLoading = isJobsLoading,
                            errorMessage = jobDiscoveryError,
                            filterState = jobDiscoveryFilterState,
                            onFilterChange = { viewModel.updateJobDiscoveryFilter(it) },
                            onResetFilters = { viewModel.resetJobDiscoveryFilters() },
                            showFilterBar = false,
                            onRefreshWithGemini = {
                                viewModel.loadJobOpportunities(
                                    resumeText = activeResumeText,
                                    targetRole = result.targetRole,
                                    resumeSkills = activeSkills,
                                    experienceLevel = activeExperienceLevel
                                )
                            },
                            onLoadOfflineFallback = {
                                viewModel.loadOfflineJobOpportunitiesFallback(
                                    resumeText = activeResumeText,
                                    targetRole = result.targetRole,
                                    resumeSkills = activeSkills,
                                    experienceLevel = activeExperienceLevel
                                )
                            }
                        )
                    }
                }

                7 -> {
                    // Optimized Layout Mock-up + Industry Tags + LinkedIn Profile + Cover Letter
                    item {
                        OptimizedTemplateMockup(
                            candidateName = result.candidateName,
                            template = result.optimizedTemplate
                        )
                    }
                    item {
                        IndustryTagsSection(
                            viewModel = viewModel,
                            resumeText = result.rawResumeText,
                            targetRole = result.targetRole,
                            onTagClicked = { tag ->
                                viewModel.searchExternalJobs(tag)
                                viewModel.setDetailTab(6)
                            }
                        )
                    }
                    item {
                        LinkedInSummaryCardFromAnalysis(
                            analysis = result,
                            onImportLinkedInProfile = { imported ->
                                viewModel.ingestOcrResumeText(imported)
                                viewModel.resetToInput()
                            },
                            onOpenLinkedInSyncSummary = onOpenLinkedInSync
                        )
                    }
                    item {
                        CoverLetterGeneratorCard(
                            viewModel = viewModel,
                            candidateName = result.candidateName,
                            defaultRole = result.targetRole
                        )
                    }
                }

                8 -> {
                    // Career Advice Tab
                    item {
                        CareerAdviceSection(
                            tips = careerAdviceTips,
                            isLoading = isCareerAdviceLoading,
                            selectedIndustry = selectedAdviceIndustry,
                            onSelectIndustry = { viewModel.refreshCareerAdvice(it) },
                            onRefresh = { viewModel.refreshCareerAdvice() }
                        )
                    }
                }

                9 -> {
                    // Career Path Progression Visualizer Tab
                    item {
                        CareerPath(
                            analysis = result,
                            parsedResume = parsedResume,
                            externalJobs = externalJobs,
                            discoveredJobs = discoveredJobs,
                            onExploreSkillGaps = { viewModel.setDetailTab(5) }
                        )
                    }
                }

                10 -> {
                    // 24/7 AI Career Coach Tab
                    item {
                        AiCareerCoachChat(viewModel = viewModel)
                    }
                }

                11 -> {
                    // Resume Versioning & Side-by-Side Diff Tab
                    item {
                        ResumeVersionHistoryCard(
                            versions = resumeVersions,
                            canSaveCurrent = result.rawResumeText.trim().length >= 25,
                            onSaveVersion = { label, notes -> viewModel.saveCurrentAsVersion(label, notes) },
                            onRestoreVersion = { version ->
                                viewModel.restoreVersion(version)
                                viewModel.resetToInput()
                            },
                            onDeleteVersion = { id -> viewModel.deleteVersion(id) }
                        )
                    }
                    item {
                        ResumeDiffViewerCard(versions = resumeVersions)
                    }
                }

                12 -> {
                    // Job Application Tracker & A/B Split Test Tab
                    item {
                        JobApplicationTrackerDashboard(viewModel = viewModel)
                    }
                    item {
                        AbSplitTestPanel(viewModel = viewModel)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showExportSheet) {
        ExportCustomizerAndPreviewSheet(
            result = result,
            projects = extractedProjects,
            initialOptions = exportOptions,
            onOptionsChanged = { updated -> viewModel.updateExportOptions(updated) },
            onDismiss = { showExportSheet = false }
        )
    }
}
