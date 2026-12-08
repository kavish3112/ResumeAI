package com.example

import android.content.Context
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ExternalJobPosting
import com.example.data.model.SampleResumeData
import com.example.data.model.ScheduledInterview
import com.example.data.model.ScoreBreakdown
import com.example.data.model.VoiceNote
import com.example.data.repository.ResumeAuthenticityDetector
import com.example.data.repository.ResumeRepository
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.ResumeViewModel
import com.example.ui.components.CareerPath
import com.example.ui.components.InterviewCalendarScheduler
import com.example.ui.components.MissingKeywordsHighlighter
import com.example.ui.components.ResumeAuthenticityCard
import com.example.ui.components.ResumeKeywordHighlighterEngine
import com.example.ui.components.ResumeScoreCard
import com.example.ui.components.SalaryEstimator
import com.example.ui.components.SkillStrengthsWeaknessesChartCard
import com.example.ui.components.VoiceToTextNotes
import com.example.ui.components.buildCompetencyChartPoints
import com.example.ui.screens.ScoreDashboardScreenContent
import com.example.util.InterviewReminderScheduler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithContentDescription
import com.example.data.local.AppThemeMode
import com.example.data.local.ThemePreferences
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ResumeAiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import android.content.Intent
import android.provider.CalendarContract
import androidx.room.Room
import com.example.data.local.CareerMilestoneEntity
import com.example.data.local.InterviewSessionEntity
import com.example.data.local.JobApplicationEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.ResumeDatabase
import com.example.data.local.ResumeEntity
import com.example.data.local.ResumeTypeConverters
import com.example.data.local.ResumeVersionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.ApplicationStatus
import com.example.data.model.CareerMilestoneItem
import com.example.data.model.ExportCustomizationOptions
import com.example.data.model.InterviewChecklistItem
import com.example.data.model.InterviewFlashcard
import com.example.data.model.InterviewSessionRecord
import com.example.data.model.PdfTemplateStyle
import com.example.data.model.ProjectExperienceItem
import com.example.data.repository.DiffLineKind
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.components.ParsedResumePdfExportCard
import com.example.util.PdfExportHelper
import java.io.File
import com.example.ui.components.CareerMilestonesCard
import com.example.ui.components.DailyTipSettingsCard
import com.example.ui.components.InterviewFlashcardsCard
import com.example.ui.components.InterviewHistoryProgressChart
import com.example.ui.components.InterviewPrepChecklistCard
import android.net.Uri
import com.example.data.model.LinkedInAuthState
import com.example.data.model.LinkedInImportSelection
import com.example.data.remote.LinkedInAuthService
import com.example.data.remote.LinkedInCallbackResult
import com.example.ui.screens.LinkedInSyncSummaryScreen
import com.example.ui.components.JobApplicationTrackerDashboard
import com.example.ui.components.ResumeHealthDashboard
import com.example.ui.components.ResumeQualityAuditorsSection
import com.example.ui.components.ResumeStrengthHeatmap
import android.graphics.Bitmap
import com.example.data.service.RecognizedTextLine
import com.example.data.service.ResumeOcrExtractionResult
import com.example.data.service.ResumeTextRecognitionService
import com.example.ui.components.SkillGapAnalysis
import com.example.ui.screens.ResumeCameraPreviewScreen
import com.example.ui.screens.SkillBenchmarkScreenContent
import com.example.data.model.ParsedResumeData
import com.example.data.model.WorkExperienceItem
import com.example.data.model.AudioEvaluationUiState
import com.example.data.model.AudioInterviewFeedback
import com.example.data.model.RecordedAudioClip
import com.example.data.remote.ExternalSalaryApi
import com.example.data.remote.SalaryEstimationApiClient
import com.example.ui.components.RecommendedSkillsToLearnCard
import com.example.ui.components.ResumeCameraScannerCard
import com.example.ui.components.SkillTrendRadarChartCard
import com.example.ui.components.buildHistoricalSkillTrendData
import com.example.ui.components.VideoInterviewFeedbackSection
import com.example.ui.screens.AudioMockInterviewScreenContent
import com.example.ui.screens.InterviewStep
import com.example.ui.screens.MockInterviewScreen
import com.example.ui.screens.RecommendedSkillsScreenContent
import com.example.ui.screens.SkillGapVisualizationScreenContent
import com.example.ui.screens.SkillMatchedJobsContent
import com.example.data.model.InterviewQuestion
import com.example.data.model.RecordedVideoClip
import com.example.data.model.VideoEvaluationUiState
import com.example.data.model.VideoInterviewFeedback
import com.example.data.model.CourseRecommendation
import com.example.data.local.SalaryEstimateEntity
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.SalaryEstimateRecord
import com.example.data.model.SalaryEstimation
import com.example.data.model.SalaryEstimatorUiState
import com.example.data.model.SkillWeakness
import com.example.data.model.JobOpportunity
import com.example.data.model.JobDiscoveryFilterState
import com.example.data.model.JobTypeFilter
import com.example.data.model.SalaryRangeFilter
import com.example.data.model.WorkplaceFilter
import com.example.data.remote.JobSearchApiService
import com.example.data.repository.JobFilterMatcher
import com.example.ui.components.CareerProgressTrackerCard
import com.example.ui.components.CourseRecommendationsSection
import com.example.ui.components.JobDiscoveryFilterBar
import com.example.ui.components.JobDiscoverySection
import com.example.data.model.GroundingSource
import com.example.data.model.RoleSalaryComparisonItem
import com.example.ui.components.SalaryEstimatorContent
import com.example.ui.components.SalaryMarketDashboardCard
import com.example.ui.screens.SalaryDashboardScreenContent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ResumeAI", appName)
    }

    @Test
    fun `sample resumes available and structured`() {
        val samples = SampleResumeData.samples
        assertTrue("Should have sample resumes available", samples.isNotEmpty())
        assertEquals(4, samples.size)

        val fullStack = samples.first()
        assertEquals("Alex Morgan", fullStack.candidateName)
        assertTrue(fullStack.resumeText.contains("PROFESSIONAL SUMMARY"))
    }

    @Test
    fun `role analyzer and linkedIn data work on android context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sample = SampleResumeData.samples[2] // AI / ML Data Scientist
        val analysis = com.example.data.repository.RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = sample.resumeText,
            targetRoleHint = sample.targetRole,
            experienceLevelHint = sample.experienceLevel
        )

        assertEquals("Dr. Priya Sharma", analysis.candidateName)
        assertTrue(analysis.recommendedCompanies.size == 5)
        assertTrue(analysis.recommendedCompanies.any { it.companyName in listOf("NVIDIA", "Databricks", "Anthropic", "Scale AI", "Hugging Face") })
        assertTrue(context.cacheDir != null)
    }

    @Test
    fun `resumeScoreCard renders gauge chart bar chart and switches category tooltips`() {
        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    ResumeScoreCard(
                        score = 86,
                        grade = "A",
                        scoreExplanation = "Strong impact metrics and ATS keyword density.",
                        breakdown = ScoreBreakdown(
                            keywordRelevanceScore = 88,
                            impactMetricsScore = 91,
                            clarityLengthScore = 80,
                            formattingStructureScore = 85
                        )
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("resume_score_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_score_gauge_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Grade A").assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_score_bar_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("score_category_tooltip").performScrollTo()
        composeTestRule.onNodeWithText("Quantified Impact & Metrics").assertIsDisplayed()

        // Tap Keywords category chip (index 2) and confirm tooltip switches
        composeTestRule.onNodeWithTag("score_category_bar_2").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("score_category_tooltip").performScrollTo()
        composeTestRule.onNodeWithText("Keyword & Role Optimization").assertIsDisplayed()
        composeTestRule.onNodeWithText("88/100").assertIsDisplayed()
    }

    @Test
    fun `careerPath visualizer renders progression graph and switches nodes and target roles`() {
        val sample = SampleResumeData.samples[0] // Full Stack Cloud Engineer
        val analysis = com.example.data.repository.RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = sample.resumeText,
            targetRoleHint = sample.targetRole,
            experienceLevelHint = sample.experienceLevel
        )
        val externalJobs = listOf(
            ExternalJobPosting(
                title = "Staff Platform Architect",
                companyName = "Datadog",
                salary = "$190k - $240k",
                matchedSkills = listOf("Kubernetes", "Docker"),
                missingSkills = listOf("Terraform", "Kafka"),
                matchPercent = 78
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    CareerPath(
                        analysis = analysis,
                        externalJobs = externalJobs
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("career_path_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("career_path_canvas").performScrollTo().assertIsDisplayed()

        // Scroll vertically to bring the step pills & inspector into the Robolectric viewport first
        composeTestRule.onNodeWithTag("career_node_inspector").performScrollTo()
        composeTestRule.onNodeWithTag("career_node_pill_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("career_node_inspector").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Staff Product Architect").performScrollTo().assertIsDisplayed()

        // Scroll back up so target role chips are inside the vertical viewport before horizontal scroll + click
        composeTestRule.onNodeWithTag("career_path_canvas").performScrollTo()
        composeTestRule.onNodeWithTag("career_target_role_chip_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("career_node_inspector").performScrollTo()
        composeTestRule.onNodeWithTag("career_node_pill_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Staff Platform Architect")[0].assertExists()
    }

    @Test
    fun `missingKeywordsHighlighter detects matched and missing industry keywords for target role`() {
        val sampleResume = "Alex Morgan\nSenior Mobile Developer with Kotlin, Jetpack Compose, and MVVM experience."
        val audit = ResumeKeywordHighlighterEngine.analyzeKeywords(
            resumeText = sampleResume,
            targetRole = "Senior Android Engineer"
        )

        assertTrue(audit.detectedKeywords.any { it.equals("Kotlin", ignoreCase = true) })
        assertTrue(audit.detectedKeywords.any { it.contains("Jetpack Compose", ignoreCase = true) })
        assertTrue(audit.missingKeywords.isNotEmpty())
        assertTrue(audit.missingKeywords.any { it.equals("Coroutines", ignoreCase = true) || it.equals("Hilt", ignoreCase = true) })

        var currentRole = "Senior Android Engineer"
        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    MissingKeywordsHighlighter(
                        resumeText = sampleResume,
                        targetRole = currentRole,
                        onTargetRoleChange = { currentRole = it }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("missing_keywords_highlighter_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("missing_keywords_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("matched_keywords_section").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `interviewCalendarScheduler renders controls, builds calendar intent, and schedules reminder`() {
        val scheduledList = androidx.compose.runtime.mutableStateListOf<ScheduledInterview>()
        val existingSession = ScheduledInterview(
            id = "sess_1",
            targetRole = "Senior Android Engineer",
            scheduledTimeMillis = System.currentTimeMillis() + 86_400_000L,
            reminderMinutesBefore = 30,
            notes = "Compose + Coroutines deep dive"
        )
        scheduledList.add(existingSession)

        val calIntent = InterviewReminderScheduler.buildCalendarInsertIntent(existingSession)
        assertEquals(Intent.ACTION_INSERT, calIntent.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, calIntent.data)
        assertEquals(
            "Mock Interview: Senior Android Engineer",
            calIntent.getStringExtra(CalendarContract.Events.TITLE)
        )

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    InterviewCalendarScheduler(
                        targetRole = "Senior Android Engineer",
                        savedSessions = scheduledList,
                        onScheduleSession = { scheduledList.add(it) },
                        onMarkAddedToCalendar = {},
                        onDeleteSession = { id -> scheduledList.removeAll { it.id == id } },
                        onStartSessionNow = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("interview_calendar_scheduler").assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_interview_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_reminder_notification_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("scheduled_interviews_list").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("scheduled_interview_item_sess_1").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("schedule_interview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, scheduledList.size)
    }

    @Test
    fun `authenticityDetector distinguishes fake resume from real resume and renders verdict card`() {
        val realSample = SampleResumeData.samples.first()
        val realResult = ResumeAuthenticityDetector.evaluateForensically(realSample.resumeText)
        assertEquals(false, realResult.isLikelyFake)
        assertTrue(realResult.trustScore >= 72)

        val fakeResult = ResumeAuthenticityDetector.evaluateForensically(ResumeAuthenticityDetector.SAMPLE_FAKE_RESUME)
        assertTrue("Fake resume must be flagged", fakeResult.isLikelyFake)
        assertTrue("Fake resume should have lower trust score", fakeResult.trustScore < 55)
        assertTrue("Fake resume should detect multiple red flags", fakeResult.redFlags.size >= 3)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    ResumeAuthenticityCard(result = fakeResult)
                }
            }
        }

        composeTestRule.onNodeWithTag("resume_authenticity_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("authenticity_verdict_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("authenticity_trust_score").assertIsDisplayed()
        composeTestRule.onNodeWithTag("authenticity_red_flags_section").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `salaryEstimator extracts resume job titles adjusts for experience level and renders controls`() {
        val sample = SampleResumeData.samples[0]
        val extractedTitles = RoleResumeAnalyzerEngine.extractResumeJobTitles(sample.resumeText)
        assertTrue("Should extract job titles from sample resume", extractedTitles.isNotEmpty())

        val entryEstimate = RoleResumeAnalyzerEngine.estimateSalaryOffline(
            role = "Android Engineer",
            experienceLevel = "Entry Level (0-2 Yrs)",
            skills = listOf("Kotlin", "Jetpack Compose"),
            resumeJobTitles = extractedTitles
        )
        val leadEstimate = RoleResumeAnalyzerEngine.estimateSalaryOffline(
            role = "Android Engineer",
            experienceLevel = "Lead / Principal (9+ Yrs)",
            skills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "Hilt"),
            resumeJobTitles = extractedTitles
        )
        assertTrue(leadEstimate.medianSalary > entryEstimate.medianSalary)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ResumeViewModel(ResumeRepository(context))
        vm.loadSample(sample)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    SalaryEstimator(viewModel = vm)
                }
            }
        }

        composeTestRule.onNodeWithTag("salary_estimator_component").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sync_salary_from_resume_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_experience_chip_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("query_salary_ai_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `voiceToTextNotes records saves and deletes transcribed career notes`() {
        val notes = androidx.compose.runtime.mutableStateListOf<VoiceNote>()

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    VoiceToTextNotes(
                        notes = notes,
                        defaultTitleHint = "Android Prep",
                        onSaveNote = { title, content, category, duration ->
                            notes.add(
                                VoiceNote(
                                    id = "note_${notes.size + 1}",
                                    title = title,
                                    content = content,
                                    category = category,
                                    durationSeconds = duration
                                )
                            )
                        },
                        onDeleteNote = { id -> notes.removeAll { it.id == id } }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("voice_to_text_notes_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_record_toggle_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_notes_empty_state").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("voice_note_content_input")
            .performScrollTo()
            .performTextInput("Reduced cold start latency by 38 percent across 2M daily users")

        composeTestRule.onNodeWithTag("save_voice_note_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, notes.size)
        composeTestRule.onNodeWithTag("voice_notes_list").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_note_item_note_1").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("delete_voice_note_note_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, notes.size)
    }

    @Test
    fun `globalThemeToggle switches between light and dark palettes and persists in DataStore`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)
        runBlocking {
            prefs.setThemeMode(AppThemeMode.LIGHT)
            assertEquals(AppThemeMode.LIGHT, prefs.themeModeFlow.first())
            prefs.toggleDarkMode(currentlyDark = false)
            assertEquals(AppThemeMode.DARK, prefs.themeModeFlow.first())
        }

        var isDark by mutableStateOf(false)
        var observedBgColor = BackgroundLight

        composeTestRule.setContent {
            ResumeAiTheme(
                darkTheme = isDark,
                onToggleTheme = { isDark = !isDark }
            ) {
                observedBgColor = MaterialTheme.colorScheme.background
                ThemeToggleButton()
            }
        }

        assertEquals(BackgroundLight, observedBgColor)
        composeTestRule.onNodeWithTag("global_theme_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Switch to Dark Mode").assertIsDisplayed()

        composeTestRule.onNodeWithTag("global_theme_toggle_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(isDark)
        assertEquals(BackgroundDark, observedBgColor)
        composeTestRule.onNodeWithContentDescription("Switch to Light Mode").assertIsDisplayed()
    }

    @Test
    fun `resumeQualityEngine audits accessibility layout extracts projects computes diff ab split and 5yr salary`() {
        val messyResume = """
            Alex Morgan
            ★ Senior Kotlin Engineer ★
            https://example.com/very/long/tracking/url/that/keeps/going/for/screen/readers/test123
            - Built Android UI
            * Maintained backend APIs
            WORK EXPERIENCE
            Lead Engineer | Acme | 2022 - Present
            - Reduced latency by 35% and scaled to 200k users
            PROJECT EXPERIENCE
            ResumeAI Platform | Kotlin, Jetpack Compose, Gemini | 2024
            - Engineered offline Room cache and ML Kit OCR scanner
        """.trimIndent()

        val a11yIssues = ResumeQualityEngine.auditAccessibility(messyResume)
        assertTrue(a11yIssues.any { it.title.contains("Decorative Glyphs") })
        assertTrue(a11yIssues.any { it.title.contains("Raw URLs") })

        val layoutIssues = ResumeQualityEngine.auditLayout(messyResume)
        assertTrue(layoutIssues.any { it.title.contains("Inconsistent Bullet") })

        val projects = ResumeQualityEngine.extractProjectExperiences(messyResume)
        assertTrue(projects.isNotEmpty())
        assertEquals("ResumeAI Platform", projects.first().projectName)
        assertTrue(projects.first().roleOrTechStack.contains("Kotlin"))

        val sample = SampleResumeData.samples.first()
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(sample.resumeText, sample.targetRole, sample.experienceLevel)
        val heatmap = ResumeQualityEngine.computeHeatmap(analysis, sample.resumeText, null)
        assertEquals(8, heatmap.size)

        val diff = ResumeQualityEngine.computeDiff("Kotlin\nJava", "Kotlin\nJetpack Compose")
        assertTrue(diff.any { it.kind == DiffLineKind.REMOVED && it.text == "Java" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.text == "Jetpack Compose" })

        val varA = ResumeQualityEngine.evaluateAbVariationLocally(
            "Variation A",
            "Built Kotlin Jetpack Compose Android microservices with 40% latency reduction and Kubernetes",
            "Seeking Kotlin Jetpack Compose Kubernetes microservices engineer"
        )
        val varB = ResumeQualityEngine.evaluateAbVariationLocally(
            "Variation B",
            "General office tasks and spreadsheets",
            "Seeking Kotlin Jetpack Compose Kubernetes microservices engineer"
        )
        assertTrue(varA.score > varB.score)

        val salaryTrend = ResumeQualityEngine.buildFiveYearSalaryProjection(140_000)
        assertEquals(5, salaryTrend.size)
        assertTrue(salaryTrend.last().second.second > salaryTrend.first().second.first)
    }

    @Test
    fun `room v5 database stores and retrieves versions applications interviews milestones and sync queue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ResumeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.resumeDao()
        try {
            runBlocking {
                dao.insertResumeVersion(
                    ResumeVersionEntity(
                        id = "v1",
                        versionNumber = 1,
                        label = "v1 Baseline",
                        targetRole = "Android Engineer",
                        resumeText = "Kotlin Jetpack Compose",
                        overallScore = 78,
                        notes = "Initial draft",
                        createdAt = 1000L
                    )
                )
                assertEquals(1, dao.getAllResumeVersions().first().size)

                dao.insertJobApplication(
                    JobApplicationEntity(
                        id = "app1",
                        jobTitle = "Staff Android Engineer",
                        companyName = "Linear",
                        location = "Remote",
                        salaryRange = "$190k - $230k",
                        status = ApplicationStatus.INTERVIEWING.name,
                        notes = "System design round next week",
                        jobUrl = "https://linear.app/careers",
                        updatedAt = 2000L
                    )
                )
                assertEquals("INTERVIEWING", dao.getAllJobApplications().first().first().status)

                dao.insertInterviewSession(
                    InterviewSessionEntity(
                        id = "int1",
                        targetRole = "Android Engineer",
                        overallScore = 88,
                        technicalScore = 90,
                        clarityScore = 85,
                        problemSolvingScore = 89,
                        questionCount = 5,
                        timestamp = 3000L
                    )
                )
                assertEquals(88, dao.getAllInterviewSessions().first().first().overallScore)

                dao.insertCareerMilestone(
                    CareerMilestoneEntity(
                        id = "first_optimization",
                        title = "First Optimization",
                        description = "Run first check",
                        badgeCategory = "Resume",
                        isUnlocked = true,
                        unlockedAt = 4000L
                    )
                )
                assertTrue(dao.getAllCareerMilestones().first().first().isUnlocked)

                dao.insertPendingSyncItem(
                    PendingSyncEntity(
                        id = "sync1",
                        operationType = "ANALYZE_RESUME",
                        payloadText = "Offline draft resume content with Kotlin and Compose",
                        targetRole = "Android Engineer",
                        createdAt = 5000L,
                        status = "PENDING"
                    )
                )
                assertEquals(1, dao.getPendingSyncItemsOnce().size)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `healthDashboard heatmap and auditors render and trigger animated export`() {
        val sample = SampleResumeData.samples.first()
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(sample.resumeText, sample.targetRole, sample.experienceLevel)
        var exportInvoked = false

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    ResumeHealthDashboard(
                        result = analysis,
                        missingSkillsCount = 2,
                        onQuickExportPdf = {
                            exportInvoked = true
                            true
                        },
                        onOpenExportCustomizer = {}
                    )
                    ResumeStrengthHeatmap(
                        analysis = analysis,
                        resumeText = sample.resumeText
                    )
                    ResumeQualityAuditorsSection(
                        resumeText = sample.resumeText
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("resume_health_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("health_dashboard_export_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(exportInvoked)
        composeTestRule.onNodeWithText("PDF Saved!").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_strength_heatmap").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("accessibility_auditor_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("layout_checker_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `skillGapRadar learningRoadmap and careerPath dual compare toggle render cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sample = SampleResumeData.samples.first()
        val vm = ResumeViewModel(ResumeRepository(context))
        vm.loadSample(sample)
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(sample.resumeText, sample.targetRole, sample.experienceLevel)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    SkillGapAnalysis(viewModel = vm)
                    CareerPath(analysis = analysis)
                }
            }
        }

        composeTestRule.onNodeWithTag("skill_gap_radar_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("learning_roadmap_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("career_dual_compare_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("career_path_canvas").performScrollTo()
        composeTestRule.onNodeWithTag("career_secondary_role_chip_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `milestones dailyTips flashcards checklist progressChart and jobTracker function interactively`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = ResumeViewModel(ResumeRepository(context))
        var flashcards by mutableStateOf(
            listOf(
                InterviewFlashcard(
                    id = "fc1",
                    frontPrompt = "Tell me about your Kubernetes migration.",
                    backTalkingPoint = "Migrated 18 services with zero downtime and 32% lower infra spend.",
                    category = "Technical",
                    isMastered = false
                )
            )
        )
        var checklist by mutableStateOf(
            listOf(
                InterviewChecklistItem(
                    id = "chk1",
                    category = "Documentation",
                    title = "Bring Architecture One-Pager",
                    detail = "Review key tradeoffs before session.",
                    isChecked = false
                )
            )
        )
        var tipsEnabled by mutableStateOf(false)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    CareerMilestonesCard(
                        milestones = listOf(
                            CareerMilestoneItem(
                                id = "first_optimization",
                                title = "First Optimization",
                                description = "Completed first AI analysis",
                                badgeCategory = "Resume",
                                isUnlocked = true
                            )
                        ),
                        resumeScore = 88,
                        targetRole = "Senior Android Engineer"
                    )
                    DailyTipSettingsCard(
                        enabled = tipsEnabled,
                        onToggle = { tipsEnabled = it },
                        onSendTestTip = {}
                    )
                    InterviewFlashcardsCard(
                        flashcards = flashcards,
                        isLoading = false,
                        onGenerate = {},
                        onToggleMastered = { id ->
                            flashcards = flashcards.map { if (it.id == id) it.copy(isMastered = !it.isMastered) else it }
                        }
                    )
                    InterviewPrepChecklistCard(
                        items = checklist,
                        isLoading = false,
                        defaultRole = "Android Engineer",
                        onGenerate = { _, _ -> },
                        onToggleItem = { id ->
                            checklist = checklist.map { if (it.id == id) it.copy(isChecked = !it.isChecked) else it }
                        }
                    )
                    InterviewHistoryProgressChart(
                        sessions = listOf(
                            InterviewSessionRecord(
                                targetRole = "Android Engineer",
                                overallScore = 76,
                                technicalScore = 78,
                                clarityScore = 74,
                                problemSolvingScore = 75
                            ),
                            InterviewSessionRecord(
                                targetRole = "Android Engineer",
                                overallScore = 89,
                                technicalScore = 91,
                                clarityScore = 86,
                                problemSolvingScore = 90
                            )
                        )
                    )
                    JobApplicationTrackerDashboard(viewModel = vm)
                }
            }
        }

        composeTestRule.onNodeWithTag("career_milestones_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_milestone_linkedin_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("daily_tip_settings_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("flashcard_flip_surface").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("flashcard_master_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(flashcards.first().isMastered)

        composeTestRule.onNodeWithTag("checklist_item_chk1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(checklist.first().isChecked)

        composeTestRule.onNodeWithTag("interview_history_progress_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("job_application_tracker_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `linkedinOAuth service builds PKCE auth url, validates CSRF state, parses JSON and text profiles cleanly`() {
        val state = LinkedInAuthService.generateCsrfState()
        val verifier = LinkedInAuthService.generateCodeVerifier()
        val challenge = LinkedInAuthService.generateCodeChallenge(verifier)

        val authUrl = LinkedInAuthService.buildAuthorizationUrl(
            clientId = "test_client_123",
            redirectUri = LinkedInAuthService.REDIRECT_URI,
            state = state,
            codeChallenge = challenge
        )
        assertTrue(authUrl.contains("response_type=code"))
        assertTrue(authUrl.contains("client_id=test_client_123"))
        assertTrue(authUrl.contains("state="))
        assertTrue(authUrl.contains("code_challenge_method=S256"))
        assertTrue(authUrl.contains("openid"))

        val validCallback = Uri.parse("${LinkedInAuthService.REDIRECT_URI}?code=auth_code_xyz&state=$state")
        val validResult = LinkedInAuthService.parseOAuthCallbackUri(validCallback, expectedState = state)
        assertTrue(validResult is LinkedInCallbackResult.Success)
        assertEquals("auth_code_xyz", (validResult as LinkedInCallbackResult.Success).code)

        val mismatchCallback = Uri.parse("${LinkedInAuthService.REDIRECT_URI}?code=auth_code_xyz&state=wrong_state")
        val mismatchResult = LinkedInAuthService.parseOAuthCallbackUri(mismatchCallback, expectedState = state)
        assertTrue(mismatchResult is LinkedInCallbackResult.Error)
        assertEquals("state_mismatch", (mismatchResult as LinkedInCallbackResult.Error).errorCode)

        val authSession = LinkedInAuthState(
            isConnected = true,
            fullName = "Taylor Chen",
            email = "taylor.chen@example.com",
            locale = "San Francisco, CA"
        )
        val jsonProfile = """
            {
              "headline": "Staff Android Engineer | Kotlin & Jetpack Compose",
              "summary": "Architecting offline-first mobile apps and AI workflows for 8 years.",
              "skills": ["Kotlin", "Jetpack Compose", "Coroutines", "Firebase"],
              "workExperience": [
                {
                  "company": "Streamline Mobile",
                  "roleTitle": "Staff Android Engineer",
                  "period": "2022 - Present",
                  "bulletPoints": ["Reduced cold start latency by 38% across 4M MAU."]
                }
              ],
              "education": "B.S. Computer Science, UC Berkeley"
            }
        """.trimIndent()
        val parsedJson = LinkedInAuthService.parseLinkedInProfileInput(jsonProfile, authSession)
        assertEquals("Taylor Chen", parsedJson.fullName)
        assertEquals("taylor.chen@example.com", parsedJson.email)
        assertTrue(parsedJson.fetchedViaOAuthApi)
        assertTrue(parsedJson.skills.contains("Kotlin"))
        assertEquals(1, parsedJson.workExperience.size)

        val onlyExpText = LinkedInAuthService.buildResumeTextFromSelection(
            parsedJson,
            LinkedInImportSelection(
                includeSummary = false,
                includeSkills = false,
                includeExperience = true,
                includeEducation = false
            )
        )
        assertTrue(onlyExpText.contains("WORK EXPERIENCE"))
        assertTrue(onlyExpText.contains("Streamline Mobile"))
        assertFalse(onlyExpText.contains("PROFESSIONAL SUMMARY"))
        assertFalse(onlyExpText.contains("EDUCATION"))
    }

    @Test
    fun `linkedinSyncSummaryScreen displays synced sections, toggles selection, and imports cleanly`() {
        val rawTextProfile = """
            Jordan Rivera
            Senior Platform Engineer | Kubernetes & Go
            jordan@platform.dev

            ABOUT
            Platform architect scaling multi-region microservices.

            SKILLS
            Kotlin, Go, Kubernetes, Terraform, AWS

            WORK EXPERIENCE
            Senior Platform Engineer | CloudGrid (2021 - Present)
            - Scaled cluster throughput by 4x with zero-downtime blue/green deploys.

            EDUCATION
            M.S. Software Engineering | Georgia Tech
        """.trimIndent()
        val authSession = LinkedInAuthState(
            isConnected = true,
            fullName = "Jordan Rivera",
            email = "jordan@platform.dev",
            statusMessage = "Authenticated via LinkedIn OAuth 2.0 (Jordan Rivera)"
        )
        val synced = LinkedInAuthService.parseLinkedInProfileInput(rawTextProfile, authSession)
        var selection by mutableStateOf(LinkedInImportSelection())
        var importedWithAnalyze: Boolean? = null

        composeTestRule.setContent {
            MaterialTheme {
                LinkedInSyncSummaryScreen(
                    authState = authSession,
                    syncedProfile = synced,
                    selection = selection,
                    isSyncing = false,
                    isOAuthConfigured = true,
                    onConnectOAuth = {},
                    onDisconnectOAuth = {},
                    onParseProfileInput = {},
                    onSelectExportUri = {},
                    onSelectionChange = { selection = it },
                    onImportSelected = { analyze -> importedWithAnalyze = analyze },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("linkedin_oauth_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("linkedin_oauth_disconnect_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("linkedin_sync_lazy_list")
            .performScrollToNode(hasTestTag("linkedin_synced_identity_card"))
        composeTestRule.onNodeWithTag("linkedin_synced_identity_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("linkedin_sync_lazy_list")
            .performScrollToNode(hasTestTag("sync_toggle_skills"))
        composeTestRule.onNodeWithTag("sync_toggle_skills").performClick()
        composeTestRule.waitForIdle()
        assertFalse(selection.includeSkills)

        composeTestRule.onNodeWithTag("linkedin_sync_lazy_list")
            .performScrollToNode(hasTestTag("linkedin_import_and_analyze_button"))
        composeTestRule.onNodeWithTag("linkedin_import_and_analyze_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, importedWithAnalyze)
    }

    @Test
    fun `userProfileDao and room v6 schema persist profiles, type converters, analyses, and relational queries`() {
        val converters = ResumeTypeConverters()
        val encoded = converters.fromStringList(listOf("Kotlin", "Jetpack Compose", "Room"))
        assertEquals(listOf("Kotlin", "Jetpack Compose", "Room"), converters.toStringList(encoded))
        assertEquals(emptyList<String>(), converters.toStringList("not-valid-json"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ResumeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val profileDao = db.userProfileDao()

        try {
            runBlocking {
                val profile = UserProfileEntity(
                    id = "profile_alex",
                    fullName = "Alex Mercer",
                    email = "alex.mercer@example.com",
                    phone = "+1-555-0192",
                    location = "Seattle, WA",
                    headline = "Staff Android Architect",
                    targetRole = "Staff Android Engineer",
                    experienceLevel = "8+ Years",
                    summary = "Mobile platform engineer specializing in Compose and offline-first Room architectures.",
                    linkedinUrl = "https://linkedin.com/in/alexmercer",
                    skills = listOf("Kotlin", "Jetpack Compose", "Room", "Coroutines"),
                    certifications = listOf("Google Associate Android Developer"),
                    educationSummary = "B.S. Computer Science",
                    linkedInOAuthConnected = true,
                    updatedAt = 10_000L
                )

                val analysis1 = ResumeEntity(
                    id = "analysis_1",
                    userProfileId = profile.id,
                    candidateName = "Alex Mercer",
                    targetRole = "Staff Android Engineer",
                    overallScore = 91,
                    scoreGrade = "A",
                    scoreExplanation = "Strong Compose impact metrics and architecture keywords.",
                    keywordRelevanceScore = 93,
                    impactMetricsScore = 89,
                    clarityLengthScore = 90,
                    formattingStructureScore = 92,
                    medianSalaryEstimate = 215_000,
                    authenticityVerdict = "Authentic Resume",
                    jobOpportunityRate = "High (91%)",
                    jobOpportunitySummary = "Excellent fit for senior mobile platform roles.",
                    fullResultJson = "{}",
                    timestamp = 11_000L
                )

                val analysis2 = ResumeEntity(
                    id = "analysis_2",
                    userProfileId = profile.id,
                    candidateName = "Alex Mercer",
                    targetRole = "Principal Mobile Architect",
                    overallScore = 84,
                    scoreGrade = "B+",
                    scoreExplanation = "Good technical depth; add multi-org governance examples.",
                    keywordRelevanceScore = 82,
                    impactMetricsScore = 86,
                    clarityLengthScore = 84,
                    formattingStructureScore = 85,
                    medianSalaryEstimate = 240_000,
                    authenticityVerdict = "Authentic Resume",
                    jobOpportunityRate = "High (84%)",
                    jobOpportunitySummary = "Competitive for Principal tracks.",
                    fullResultJson = "{}",
                    timestamp = 12_000L
                )

                profileDao.saveProfileAndAnalysis(profile, analysis1)
                profileDao.insertAnalysis(analysis2)

                val loadedProfile = profileDao.getProfileById("profile_alex")
                assertEquals("Alex Mercer", loadedProfile?.fullName)
                assertEquals(listOf("Kotlin", "Jetpack Compose", "Room", "Coroutines"), loadedProfile?.skills)
                assertEquals(listOf("Google Associate Android Developer"), loadedProfile?.certifications)
                assertTrue(loadedProfile?.linkedInOAuthConnected == true)

                val withAnalyses = profileDao.getProfileWithAnalyses("profile_alex")
                assertEquals("Alex Mercer", withAnalyses?.profile?.fullName)
                assertEquals(2, withAnalyses?.analyses?.size)

                val roleMatches = profileDao.getAnalysesByTargetRole("Android").first()
                assertEquals(1, roleMatches.size)
                assertEquals(91, roleMatches.first().overallScore)
                assertEquals(215_000, roleMatches.first().medianSalaryEstimate)

                profileDao.deleteAnalysisById("analysis_2")
                assertEquals(1, profileDao.getAnalysesForProfile("profile_alex").first().size)

                profileDao.deleteProfileById("profile_alex")
                assertEquals(null, profileDao.getProfileById("profile_alex"))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `resumeRepository saveAnalysis persists both ResumeEntity metrics and primary UserProfileEntity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)
        val sample = SampleResumeData.samples.first()
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            sample.resumeText,
            sample.targetRole,
            sample.experienceLevel
        )

        runBlocking {
            repo.saveAnalysis(analysis)
            val savedProfileWithAnalyses = ResumeDatabase.getDatabase(context)
                .userProfileDao()
                .getProfileWithAnalyses(UserProfileEntity.PRIMARY_USER_ID)
            assertTrue(savedProfileWithAnalyses != null)
            assertTrue(savedProfileWithAnalyses!!.analyses.any { it.id == analysis.id })
            assertEquals(analysis.scoreBreakdown.keywordRelevanceScore, savedProfileWithAnalyses.analyses.first { it.id == analysis.id }.keywordRelevanceScore)
            assertEquals(analysis.candidateName, savedProfileWithAnalyses.profile.fullName)

            repo.deleteAnalysis(analysis.id)
        }
    }

    @Test
    fun `resumeTextRecognitionService reconstructs reading order, normalizes rotation, detects sections, and guards lifecycle`() {
        assertEquals(0, ResumeTextRecognitionService.normalizeRotationDegrees(12))
        assertEquals(90, ResumeTextRecognitionService.normalizeRotationDegrees(88))
        assertEquals(180, ResumeTextRecognitionService.normalizeRotationDegrees(190))
        assertEquals(270, ResumeTextRecognitionService.normalizeRotationDegrees(-90))

        val service = ResumeTextRecognitionService()
        val lines = listOf(
            RecognizedTextLine("EXPERIENCE", top = 120, left = 40, bottom = 148, right = 200),
            RecognizedTextLine("alex@mobile.dev", top = 42, left = 360, bottom = 64, right = 540),
            RecognizedTextLine("Alex Morgan", top = 40, left = 40, bottom = 68, right = 220),
            RecognizedTextLine("• Built Compose OCR pipeline (+41% speed)", top = 160, left = 40, bottom = 186, right = 480),
            RecognizedTextLine("SKILLS", top = 210, left = 40, bottom = 236, right = 150),
            RecognizedTextLine("Kotlin, Jetpack Compose, ML Kit, CameraX", top = 246, left = 40, bottom = 270, right = 460),
            RecognizedTextLine("EDUCATION", top = 290, left = 40, bottom = 316, right = 190),
            RecognizedTextLine("B.S. Computer Science, Stanford (415) 555-0148", top = 326, left = 40, bottom = 352, right = 490)
        )

        val result = service.buildExtractionResultFromLines(
            recognizedLines = lines,
            blockCount = 4,
            processingTimeMs = 42L
        )
        assertTrue(result.hasReadableText)
        assertTrue(result.isResumeLikely)
        assertEquals(4, result.blockCount)
        assertEquals(8, result.lineCount)
        assertEquals(42L, result.processingTimeMs)
        assertEquals("alex@mobile.dev", result.detectedEmail)
        assertEquals("(415) 555-0148", result.detectedPhone)
        assertTrue(result.detectedSections.containsAll(listOf("Experience", "Skills", "Education")))

        val firstLine = result.extractedText.lines().first()
        assertTrue(firstLine.startsWith("Alex Morgan"))
        assertTrue(firstLine.contains("alex@mobile.dev"))
        assertTrue(result.extractedText.contains("- Built Compose OCR pipeline (+41% speed)"))

        runBlocking {
            val invalidBytesResult = service.extractTextFromEncodedBytes(byteArrayOf(1, 2, 3))
            assertTrue(invalidBytesResult.isFailure)

            service.close()
            val sampleBitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            val closedResult = service.extractTextFromBitmap(sampleBitmap, 90)
            assertTrue(closedResult.isFailure)
            assertTrue(closedResult.exceptionOrNull() is IllegalStateException)
        }
    }

    @Test
    fun `skillBenchmarkScreen displays extracted skills alongside industry standards with interactive progress bars`() {
        val sampleResume = """
            Jordan Lee
            Senior Android Engineer
            SKILLS: Kotlin, Jetpack Compose, Coroutines, Room, GraphQL
        """.trimIndent()
        var currentRole by mutableStateOf("Senior Android Engineer")
        var currentSkills by mutableStateOf(listOf("Kotlin", "Jetpack Compose", "Coroutines", "Room", "GraphQL"))

        composeTestRule.setContent {
            val profile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                targetRoleHint = currentRole,
                resumeText = sampleResume,
                explicitUserSkills = currentSkills
            )
            MaterialTheme {
                SkillBenchmarkScreenContent(
                    benchmarkProfile = profile,
                    onSelectRolePreset = { currentRole = it },
                    onAddSkill = { newSkill ->
                        currentSkills = (currentSkills + newSkill).distinct()
                    },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("skill_benchmark_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("benchmark_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("benchmark_overall_progress_bar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_benchmark_lazy_list")
            .performScrollToNode(hasTestTag("category_progress_card"))
        composeTestRule.onNodeWithTag("category_progress_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_benchmark_lazy_list")
            .performScrollToNode(hasTestTag("extracted_resume_skills_card"))
        composeTestRule.onNodeWithTag("extracted_resume_skills_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("benchmark_add_skill_input").performTextInput("Hilt")
        composeTestRule.onNodeWithTag("benchmark_add_skill_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(currentSkills.contains("Hilt"))

        composeTestRule.onNodeWithTag("skill_benchmark_lazy_list")
            .performScrollToNode(hasTestTag("benchmark_filter_gaps"))
        composeTestRule.onNodeWithTag("benchmark_filter_gaps").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("skill_benchmark_lazy_list")
            .performScrollToNode(hasTestTag("skill_progress_row_firebase"))
        composeTestRule.onNodeWithTag("skill_progress_row_firebase").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_benchmark_lazy_list")
            .performScrollToNode(hasTestTag("benchmark_hero_card"))
        composeTestRule.onNodeWithTag("role_preset_ai_ml_engineer").performClick()
        composeTestRule.waitForIdle()
        assertEquals("AI / ML Engineer", currentRole)
    }

    @Test
    fun `resumeCameraPreviewScreen renders permission prompt, live preview controls, and confirms extracted OCR text`() {
        var permissionGranted by mutableStateOf(false)
        var confirmedText by mutableStateOf("")

        composeTestRule.setContent {
            MaterialTheme {
                ResumeCameraPreviewScreen(
                    onTextExtractedConfirmed = { confirmedText = it },
                    onBack = {},
                    initialPermissionGrantedForTest = permissionGranted
                )
            }
        }

        composeTestRule.onNodeWithTag("camera_preview_ocr_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("camera_permission_prompt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grant_camera_permission_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("camera_screen_pick_photo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("camera_preview_capture_button").assertIsDisplayed()
    }

    @Test
    fun `resumeCameraPreviewScreen displays extracted OCR review card and imports text on confirm`() {
        var confirmedText by mutableStateOf("")
        val mockOcrResult = ResumeOcrExtractionResult(
            extractedText = "Taylor Brooks\nEXPERIENCE\nSenior Android Engineer at CloudApp\nSKILLS: Kotlin, Jetpack Compose, CameraX, ML Kit",
            rawText = "Taylor Brooks\nEXPERIENCE\nSenior Android Engineer at CloudApp\nSKILLS: Kotlin, Jetpack Compose, CameraX, ML Kit",
            blockCount = 3,
            lineCount = 4,
            detectedSections = listOf("Experience", "Skills"),
            processingTimeMs = 28L
        )

        composeTestRule.setContent {
            MaterialTheme {
                ResumeCameraPreviewScreen(
                    onTextExtractedConfirmed = { confirmedText = it },
                    onBack = {},
                    initialPermissionGrantedForTest = true,
                    initialExtractionResultForTest = mockOcrResult
                )
            }
        }

        composeTestRule.onNodeWithTag("ocr_review_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_review_result_card")
            .performScrollToNode(hasTestTag("camera_ocr_extracted_text_field"))
        composeTestRule.onNodeWithTag("camera_ocr_extracted_text_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("camera_confirm_ocr_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(confirmedText.contains("Taylor Brooks"))
        assertTrue(confirmedText.contains("CameraX"))
    }

    @Test
    fun `salaryEstimationApiClient passes parsed experience and location to external API and parses response`() = runBlocking {
        var capturedMuseLevel: String? = null
        var capturedMuseLocation: String? = null
        var capturedEndpointExp: String? = null
        var capturedEndpointYears: Int? = null
        var capturedEndpointLocation: String? = null
        var capturedEndpointRole: String? = null

        val fakeApi = object : ExternalSalaryApi {
            override suspend fun fetchPublicMarketJobsByExperienceAndLocation(
                experienceLevel: String,
                location: String,
                category: String?,
                page: Int
            ): ResponseBody {
                capturedMuseLevel = experienceLevel
                capturedMuseLocation = location
                return """{"total": 142, "results": [{"name": "Senior Android Engineer"}]}"""
                    .toResponseBody("application/json".toMediaType())
            }

            override suspend fun fetchRemoteJobsWithSalary(
                endpointUrl: String,
                search: String,
                limit: Int
            ): ResponseBody {
                return """{"jobs": []}""".toResponseBody("application/json".toMediaType())
            }

            override suspend fun fetchExternalSalaryEstimate(
                endpointUrl: String,
                role: String,
                parsedExperience: String,
                experienceYears: Int,
                location: String,
                skillsCsv: String
            ): ResponseBody {
                capturedEndpointRole = role
                capturedEndpointExp = parsedExperience
                capturedEndpointYears = experienceYears
                capturedEndpointLocation = location
                return """
                    {
                      "currency": "USD",
                      "minSalary": 168000,
                      "medianSalary": 195000,
                      "maxSalary": 232000,
                      "demandLevel": "Very High Demand",
                      "topPayingSkills": ["Kotlin", "Jetpack Compose", "System Design"],
                      "salaryBoostPotential": "+${'$'}22k-${'$'}35k with Distributed Architecture",
                      "marketInsight": "Verified via external compensation benchmark for San Francisco, CA."
                    }
                """.trimIndent().toResponseBody("application/json".toMediaType())
            }
        }

        val parsedResume = ParsedResumeData(
            candidateName = "Alex Morgan",
            targetRole = "Senior Android Engineer",
            yearsOfExperience = "7 Years",
            technicalSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
            workExperience = listOf(
                WorkExperienceItem(
                    roleTitle = "Senior Android Engineer",
                    company = "FinTech Labs",
                    period = "2021 - Present",
                    location = "San Francisco, CA"
                )
            )
        )

        val directClient = SalaryEstimationApiClient(
            api = fakeApi,
            externalSalaryEndpointUrl = "https://api.example.com/v1/salary/estimate"
        )
        val directResult = directClient.calculateSalaryEstimate(
            parsedExperience = parsedResume.yearsOfExperience,
            location = "San Francisco, CA",
            role = parsedResume.targetRole,
            skills = parsedResume.technicalSkills,
            parsedResume = parsedResume
        )

        assertEquals("Senior Android Engineer", capturedEndpointRole)
        assertEquals("7 Years", capturedEndpointExp)
        assertEquals(7, capturedEndpointYears)
        assertEquals("San Francisco, CA", capturedEndpointLocation)
        assertEquals(168000, directResult.minSalary)
        assertEquals(195000, directResult.medianSalary)
        assertEquals(232000, directResult.maxSalary)
        assertTrue(directResult.topPayingSkills.contains("Kotlin"))

        // Also test public market blending path (The Muse + Remotive salary disclosures)
        val publicApiClient = SalaryEstimationApiClient(
            api = object : ExternalSalaryApi by fakeApi {
                override suspend fun fetchRemoteJobsWithSalary(
                    endpointUrl: String,
                    search: String,
                    limit: Int
                ): ResponseBody {
                    return """
                        {
                          "jobs": [
                            {"title": "Senior Android Engineer", "salary": "${'$'}160,000 - ${'$'}210,000"},
                            {"title": "Staff Mobile Developer", "salary": "${'$'}175,000 - ${'$'}220,000"}
                          ]
                        }
                    """.trimIndent().toResponseBody("application/json".toMediaType())
                }
            }
        )
        val blendedResult = publicApiClient.calculateSalaryEstimate(
            parsedExperience = "7 Years",
            location = "San Francisco, CA",
            role = "Senior Android Engineer",
            skills = listOf("Kotlin", "Jetpack Compose")
        )
        assertEquals("Senior Level", capturedMuseLevel)
        assertEquals("San Francisco, CA", capturedMuseLocation)
        assertTrue(blendedResult.medianSalary > 140000)
        assertTrue(blendedResult.demandLevel.contains("142"))
        assertTrue(blendedResult.marketInsight.contains("San Francisco, CA"))
    }

    @Test
    fun `salaryEstimationApiClient calibrates location and falls back safely when network fails`() = runBlocking {
        val failingApi = object : ExternalSalaryApi {
            override suspend fun fetchPublicMarketJobsByExperienceAndLocation(
                experienceLevel: String,
                location: String,
                category: String?,
                page: Int
            ): ResponseBody = throw IOException("Offline test environment")

            override suspend fun fetchRemoteJobsWithSalary(
                endpointUrl: String,
                search: String,
                limit: Int
            ): ResponseBody = throw IOException("Offline test environment")

            override suspend fun fetchExternalSalaryEstimate(
                endpointUrl: String,
                role: String,
                parsedExperience: String,
                experienceYears: Int,
                location: String,
                skillsCsv: String
            ): ResponseBody = throw IOException("Offline test environment")
        }

        val client = SalaryEstimationApiClient(api = failingApi)
        val sfEstimate = client.calculateSalaryEstimate(
            parsedExperience = "Senior (6-8 Yrs)",
            location = "San Francisco, CA",
            role = "Backend Engineer",
            skills = listOf("Kotlin", "Kubernetes", "PostgreSQL")
        )
        val remoteEstimate = client.calculateSalaryEstimate(
            parsedExperience = "Senior (6-8 Yrs)",
            location = "United States (Remote)",
            role = "Backend Engineer",
            skills = listOf("Kotlin", "Kubernetes", "PostgreSQL")
        )
        val indiaEstimate = client.calculateSalaryEstimate(
            parsedExperience = "Senior (6-8 Yrs)",
            location = "Bengaluru, India",
            role = "Backend Engineer",
            skills = listOf("Kotlin", "Kubernetes", "PostgreSQL")
        )

        assertTrue(sfEstimate.medianSalary > remoteEstimate.medianSalary)
        assertTrue(remoteEstimate.medianSalary > indiaEstimate.medianSalary)
        assertTrue(sfEstimate.marketInsight.contains("San Francisco, CA"))
    }

    @Test
    fun `roleResumeAnalyzerEngine extracts location from resume text and work history`() {
        val sampleText = """
            Jordan Lee
            Seattle, WA | jordan.lee@email.com
            EXPERIENCE
            Senior Backend Engineer, CloudScale
        """.trimIndent()
        val extracted = RoleResumeAnalyzerEngine.extractLocationFromResume(sampleText)
        assertEquals("Seattle, WA", extracted)
    }

    @Test
    fun `salaryEstimator composable displays location input, presets, and triggers external salary API`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)
        val viewModel = ResumeViewModel(repo)

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    SalaryEstimator(viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithTag("salary_location_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_location_presets_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_location_chip_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals("San Francisco, CA", viewModel.salaryEstimatorLocation.value)

        composeTestRule.onNodeWithTag("query_external_salary_api_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("San Francisco, CA", viewModel.salaryEstimatorLocation.value)
    }

    @Test
    fun `audioMockInterviewScreen renders microphone permission prompt when denied`() {
        composeTestRule.setContent {
            MaterialTheme {
                AudioMockInterviewScreenContent(
                    targetRole = "Senior Android Engineer",
                    onEvaluateAudio = { _, _, _ -> },
                    onBack = {},
                    initialMicPermissionGrantedForTest = false
                )
            }
        }

        composeTestRule.onNodeWithTag("audio_mock_interview_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_question_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_interview_list")
            .performScrollToNode(hasTestTag("mic_permission_prompt"))
        composeTestRule.onNodeWithTag("mic_permission_prompt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grant_mic_permission_button").assertIsDisplayed()
    }

    @Test
    fun `audioMockInterviewScreen submits recorded audio to Gemini and renders evaluation and error states`() {
        val sampleClip = RecordedAudioClip(
            filePath = "/tmp/test_audio.m4a",
            bytes = ByteArray(2048) { (it % 127).toByte() },
            mimeType = "audio/mp4",
            durationSeconds = 24
        )
        var submittedClipBytesCount = 0
        var submittedRole = ""
        var evalState by mutableStateOf<AudioEvaluationUiState>(AudioEvaluationUiState.Idle)

        composeTestRule.setContent {
            MaterialTheme {
                AudioMockInterviewScreenContent(
                    targetRole = "Staff Kotlin Engineer",
                    evaluationState = evalState,
                    onEvaluateAudio = { clip, _, role ->
                        submittedClipBytesCount = clip.bytes.size
                        submittedRole = role
                        evalState = AudioEvaluationUiState.Success(
                            AudioInterviewFeedback(
                                evaluatedQuestion = "Walk me through your background.",
                                transcriptSummary = "Discussed migrating legacy monoliths to clean Coroutines & Compose architecture.",
                                overallScore = 88,
                                clarityAndPacingScore = 90,
                                technicalDepthScore = 87,
                                starStructureScore = 86,
                                strengths = listOf("Strong architectural framing", "Clear metric citations"),
                                improvementTips = listOf("Quantify p95 latency reduction"),
                                fillerWordsOrPacingNote = "Steady 135 WPM delivery with minimal filler words.",
                                modelSuggestedAnswer = "I led the modularization of our Android client...",
                                recordedDurationSec = 24
                            )
                        )
                    },
                    onBack = {},
                    initialMicPermissionGrantedForTest = true,
                    initialRecordedClipForTest = sampleClip
                )
            }
        }

        composeTestRule.onNodeWithTag("audio_interview_list")
            .performScrollToNode(hasTestTag("audio_submit_gemini_button"))
        composeTestRule.onNodeWithTag("audio_waveform_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_playback_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_submit_gemini_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2048, submittedClipBytesCount)
        assertEquals("Staff Kotlin Engineer", submittedRole)

        composeTestRule.onNodeWithTag("audio_interview_list")
            .performScrollToNode(hasTestTag("audio_eval_result_card"))
        composeTestRule.onNodeWithTag("audio_eval_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_eval_overall_score").assertIsDisplayed()

        // Also verify transparent Error UI propagation
        evalState = AudioEvaluationUiState.Error("App Check attestation unavailable offline.")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("audio_interview_list")
            .performScrollToNode(hasTestTag("audio_eval_error_card"))
        composeTestRule.onNodeWithTag("audio_eval_error_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("audio_eval_retry_button").assertIsDisplayed()
    }

    @Test
    fun `evaluateAudioInterviewResponse rejects empty audio bytes transparently`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)
        val result = repo.evaluateAudioInterviewResponse(
            audioBytes = ByteArray(0),
            mimeType = "audio/mp4",
            question = "Tell me about yourself",
            targetRole = "Android Engineer",
            resumeContext = "Kotlin & Compose engineer",
            durationSeconds = 0
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("empty", ignoreCase = true) == true)
    }

    @Test
    fun `resumeCameraScannerCard extracts ML Kit OCR text into Room DB skills and work experience UI`() {
        val ocrText = """
                Elena Vance
                Senior Android Engineer
                Skills: Kotlin, Jetpack Compose, Coroutines, Room, ML Kit
                Experience:
                Staff Mobile Engineer | OrbitPay | 2022 - Present
                - Built offline-first banking modules with Jetpack Compose and Room.
            """.trimIndent()
        val sampleOcr = ResumeOcrExtractionResult(
            extractedText = ocrText,
            rawText = ocrText,
            blockCount = 3,
            lineCount = 6,
            detectedSections = listOf("Skills", "Experience"),
            processingTimeMs = 142L
        )
        var parsedResult by mutableStateOf<ParsedResumeData?>(null)
        var statusMsg by mutableStateOf<String?>(null)
        var capturedExtractedText = ""

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    ResumeCameraScannerCard(
                        onOcrTextExtracted = { extracted ->
                            capturedExtractedText = extracted
                            parsedResult = ParsedResumeData(
                                candidateName = "Elena Vance",
                                targetRole = "Senior Android Engineer",
                                yearsOfExperience = "7 Years",
                                technicalSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "Room", "ML Kit"),
                                workExperience = listOf(
                                    WorkExperienceItem(
                                        roleTitle = "Staff Mobile Engineer",
                                        company = "OrbitPay",
                                        period = "2022 - Present",
                                        bulletPoints = listOf("Built offline-first banking modules with Jetpack Compose and Room.")
                                    )
                                ),
                                rawText = extracted
                            )
                            statusMsg = "Extracted and saved to Room database!"
                        },
                        parsedResume = parsedResult,
                        parseStatusMessage = statusMsg,
                        savedParsedCount = if (parsedResult != null) 1 else 0,
                        initialOcrResultForTest = sampleOcr
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("resume_camera_scanner_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_import_text_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(capturedExtractedText.contains("Elena Vance"))
        composeTestRule.onNodeWithTag("ocr_room_db_summary_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_room_saved_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_extracted_skills_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Jetpack Compose").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_extracted_experience_list").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Staff Mobile Engineer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `skillMatchedJobsContent renders LazyColumn of jobs matched to parsed skills and filters on chip click`() {
        val sampleJobs = listOf(
            ExternalJobPosting(
                id = "job-1",
                title = "Senior Android Compose Engineer",
                companyName = "Linear",
                location = "Remote (US)",
                jobType = "Full-time",
                salary = "$175k - $210k",
                requiredSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
                matchedSkills = listOf("Kotlin", "Jetpack Compose"),
                missingSkills = listOf("Coroutines"),
                matchPercent = 85,
                source = "Remotive"
            ),
            ExternalJobPosting(
                id = "job-2",
                title = "Staff Backend Kotlin Developer",
                companyName = "Stripe",
                location = "San Francisco, CA",
                jobType = "Full-time",
                salary = "$195k - $240k",
                requiredSkills = listOf("Kotlin", "Kubernetes", "gRPC"),
                matchedSkills = listOf("Kotlin"),
                missingSkills = listOf("Kubernetes", "gRPC"),
                matchPercent = 65,
                source = "Arbeitnow"
            )
        )
        var lastQuery = ""
        var trackedJobTitle = ""

        composeTestRule.setContent {
            MaterialTheme {
                SkillMatchedJobsContent(
                    parsedSkills = listOf("Kotlin", "Jetpack Compose", "Room"),
                    initialQuery = "Android Engineer",
                    jobs = sampleJobs,
                    isLoading = false,
                    errorMessage = null,
                    onSearchBySkills = { q, _ -> lastQuery = q },
                    onApplyJob = {},
                    onCompareGap = {},
                    onTrackJob = { trackedJobTitle = it.title },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasTestTag("external_job_card_1"))
        composeTestRule.onNodeWithText("Senior Android Compose Engineer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasTestTag("external_job_card_2"))
        composeTestRule.onNodeWithText("Staff Backend Kotlin Developer").assertIsDisplayed()

        // Tap Track on second job card
        composeTestRule.onNodeWithTag("track_external_job_btn_2").performClick()
        assertEquals("Staff Backend Kotlin Developer", trackedJobTitle)

        // Tap parsed skill chip "Jetpack Compose" (index 1)
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasTestTag("parsed_skill_filter_chip_1"))
        composeTestRule.onNodeWithTag("parsed_skill_filter_chip_1").performClick()
        assertEquals("Jetpack Compose", lastQuery)
    }

    @Test
    fun `skillTrendRadarChart computes historical deltas and renders radar chart and empty state`() {
        val sample1 = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = SampleResumeData.samples[0].resumeText,
            targetRoleHint = "Full Stack Engineer",
            experienceLevelHint = "Mid Level"
        ).copy(
            id = "scan-old",
            timestamp = 1_700_000_000_000L,
            overallScore = 66,
            scoreBreakdown = ScoreBreakdown(
                keywordRelevanceScore = 62,
                impactMetricsScore = 58,
                clarityLengthScore = 70,
                formattingStructureScore = 68
            )
        )
        val sample2 = sample1.copy(
            id = "scan-new",
            timestamp = 1_701_000_000_000L,
            overallScore = 89,
            scoreBreakdown = ScoreBreakdown(
                keywordRelevanceScore = 90,
                impactMetricsScore = 88,
                clarityLengthScore = 86,
                formattingStructureScore = 92
            )
        )

        val summary = buildHistoricalSkillTrendData(listOf(sample2, sample1))
        assertEquals(2, summary.scans.size)
        assertEquals(23, summary.overallDelta)
        assertEquals(6, summary.axisTrends.size)
        assertTrue(summary.axisTrends.first { it.label == "Keywords" }.delta == 28)

        var showEmpty by mutableStateOf(false)
        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    SkillTrendRadarChartCard(
                        analyses = if (showEmpty) emptyList() else listOf(sample1, sample2)
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("skill_trend_radar_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("skill_trend_radar_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("skill_trend_overall_delta_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("+23 pts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("radar_axis_chip_Keywords").performScrollTo().assertIsDisplayed()

        showEmpty = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("skill_trend_radar_empty").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `compareParsedSkillsAgainstTargetJobTitles ranks recommended skills across multiple titles`() {
        val baseComparison = RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = listOf("Senior Android Engineer", "Full Stack Engineer"),
            parsedSkills = listOf("Kotlin", "Git")
        )

        assertEquals(2, baseComparison.targetJobTitles.size)
        assertTrue(baseComparison.recommendedSkillsToLearn.isNotEmpty())
        assertTrue(baseComparison.recommendedSkillsToLearn.none { it.skillName.equals("Kotlin", ignoreCase = true) })
        assertTrue(baseComparison.recommendedSkillsToLearn.first().priorityLabel == "High Impact")

        val expandedComparison = RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = listOf("Senior Android Engineer", "Full Stack Engineer"),
            parsedSkills = baseComparison.parsedSkills + baseComparison.recommendedSkillsToLearn.take(3).map { it.skillName }
        )

        assertTrue(expandedComparison.overallCoveragePercent > baseComparison.overallCoveragePercent)
        assertTrue(expandedComparison.recommendedSkillsToLearn.size < baseComparison.recommendedSkillsToLearn.size)
    }

    @Test
    fun `recommendedSkillsScreenContent renders M3 ListItems and updates when marking learned or adding target role`() {
        var selectedTitles by mutableStateOf(listOf("Senior Android Engineer"))
        var availableTitles by mutableStateOf(listOf("Senior Android Engineer", "Full Stack Engineer", "AI / ML Engineer"))
        var userSkills by mutableStateOf(listOf("Kotlin", "Jetpack Compose"))

        composeTestRule.setContent {
            MaterialTheme {
                val comparison = RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
                    targetJobTitles = selectedTitles,
                    parsedSkills = userSkills
                )
                RecommendedSkillsScreenContent(
                    comparison = comparison,
                    availableTargetTitles = availableTitles,
                    selectedTargetTitles = selectedTitles,
                    onToggleTargetTitle = { title ->
                        selectedTitles = if (selectedTitles.contains(title) && selectedTitles.size > 1) {
                            selectedTitles - title
                        } else if (!selectedTitles.contains(title)) {
                            selectedTitles + title
                        } else selectedTitles
                    },
                    onAddCustomTargetTitle = { custom ->
                        if (!availableTitles.contains(custom)) availableTitles = listOf(custom) + availableTitles
                        if (!selectedTitles.contains(custom)) selectedTitles = selectedTitles + custom
                    },
                    onMarkSkillLearned = { skill ->
                        userSkills = (userSkills + skill).distinct()
                    },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("recommended_skills_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recommended Skills to Learn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recommended_skills_lazy_column")
            .performScrollToNode(hasTestTag("recommended_skill_list_item_0"))
        composeTestRule.onNodeWithTag("recommended_skill_list_item_0").assertIsDisplayed()

        val initialCount = RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = selectedTitles,
            parsedSkills = userSkills
        ).recommendedSkillsToLearn.size

        // Mark top recommended skill as learned
        composeTestRule.onNodeWithTag("mark_recommended_skill_learned_0").performClick()
        composeTestRule.waitForIdle()

        val afterMarkCount = RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = selectedTitles,
            parsedSkills = userSkills
        ).recommendedSkillsToLearn.size
        assertEquals(initialCount - 1, afterMarkCount)

        // Add another target job title via input & verify comparison updates
        composeTestRule.onNodeWithTag("recommended_skills_lazy_column")
            .performScrollToNode(hasTestTag("screen_target_title_input"))
        composeTestRule.onNodeWithTag("screen_target_title_input").performTextInput("DevOps / SRE")
        composeTestRule.onNodeWithTag("screen_add_target_title_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(selectedTitles.contains("DevOps / SRE"))
    }

    @Test
    fun `pdfExportHelper optimizes parsedResumeData writes valid PDF file and copies via savePdfToUri`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parsed = ParsedResumeData(
            candidateName = "Elena Vance",
            email = "elena.vance@example.com",
            phone = "+1-415-555-0192",
            linkedinOrGithub = "github.com/elenavance",
            targetRole = "Senior Android Engineer",
            summary = "",
            technicalSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "Room"),
            softSkills = listOf("Technical Leadership", "Mentoring"),
            workExperience = listOf(
                WorkExperienceItem(
                    roleTitle = "Mobile Engineer",
                    company = "OrbitPay",
                    period = "2022 - Present",
                    location = "San Francisco, CA",
                    bulletPoints = listOf(
                        "worked on offline-first checkout modules in Compose",
                        "fixed critical database migration latency bugs"
                    )
                )
            ),
            projects = listOf(
                ProjectExperienceItem(
                    projectName = "ResumeAI Scanner",
                    roleOrTechStack = "Kotlin • ML Kit • Room",
                    period = "2024",
                    highlights = listOf("Built OCR-to-Room pipeline processing scans in under 300ms.")
                )
            ),
            education = "B.S. Computer Science, Stanford University",
            certifications = listOf("Google Associate Android Developer"),
            yearsOfExperience = "6 Years"
        )

        val template = PdfExportHelper.buildOptimizedTemplateFromParsedResume(
            parsedResume = parsed,
            style = PdfTemplateStyle.PROFESSIONAL
        )
        assertTrue(template.optimizedHeadline.contains("Senior Android Engineer"))
        assertTrue(template.summaryStatement.contains("6 Years"))
        assertTrue(template.coreCompetencies.containsAll(listOf("Kotlin", "Technical Leadership")))
        val firstExpBullets = template.experienceHistory.first().optimizedBullets
        assertTrue(firstExpBullets[0].startsWith("Collaborated to deliver"))
        assertTrue(firstExpBullets[1].startsWith("Diagnosed and resolved"))
        assertTrue(template.educationAndCerts.any { it.contains("Stanford University") })
        assertTrue(template.educationAndCerts.any { it.contains("Certification: Google Associate Android Developer") })

        val pdfFile = PdfExportHelper.exportOptimizedParsedResumeToPdf(
            context = context,
            parsedResume = parsed,
            options = ExportCustomizationOptions(templateStyle = PdfTemplateStyle.MODERN)
        )
        assertNotNull(pdfFile)
        assertTrue(pdfFile!!.exists())
        assertTrue(pdfFile.length() > 500L)

        val headerBytes = pdfFile.inputStream().use { input ->
            ByteArray(5).also { buf -> input.read(buf) }
        }
        assertEquals("%PDF-", String(headerBytes, Charsets.US_ASCII))

        val copiedOutFile = File(context.cacheDir, "downloaded_copy_test.pdf")
        copiedOutFile.delete()
        val copyResult = PdfExportHelper.savePdfToUri(
            context = context,
            sourcePdfFile = pdfFile,
            destinationUri = Uri.fromFile(copiedOutFile)
        )
        assertTrue(copyResult.isSuccess)
        assertTrue(copiedOutFile.exists())
        assertEquals(pdfFile.length(), copiedOutFile.length())
    }

    @Test
    fun `parsedResumePdfExportCard renders style chips download share and preview controls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parsed = ParsedResumeData(
            candidateName = "Alex Morgan",
            email = "alex@morgan.dev",
            targetRole = "Full Stack Engineer",
            technicalSkills = listOf("Kotlin", "TypeScript", "Docker"),
            workExperience = listOf(
                WorkExperienceItem(
                    roleTitle = "Software Engineer",
                    company = "CloudScale",
                    period = "2022 - Present",
                    bulletPoints = listOf("Architected microservice gateway handling 12k RPS.")
                )
            ),
            education = "B.S. Computer Science"
        )

        var lastExportedStyle: PdfTemplateStyle? = null
        var sharedFile: File? = null

        composeTestRule.setContent {
            MaterialTheme {
                ParsedResumePdfExportCard(
                    parsedResume = parsed,
                    onExportPdfOverride = { opts ->
                        lastExportedStyle = opts.templateStyle
                        PdfExportHelper.exportOptimizedParsedResumeToPdf(context, parsed, opts)
                    },
                    onSharePdfOverride = { file ->
                        sharedFile = file
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("parsed_resume_pdf_export_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parser_download_pdf_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parser_share_pdf_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("parser_preview_pdf_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("parsed_pdf_style_creative").performClick()
        composeTestRule.onNodeWithTag("parser_share_pdf_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(PdfTemplateStyle.CREATIVE, lastExportedStyle)
        assertNotNull(sharedFile)
        assertTrue(sharedFile!!.exists())
        composeTestRule.onNodeWithTag("parsed_pdf_status_banner").assertIsDisplayed()
    }

    @Test
    fun `resumeTextRecognitionService parses OCR text into structured resume fields and camera screen edits them`() {
        val sampleOcr = """
            Jordan Alvarez
            Senior Android Engineer
            jordan.alvarez@devmail.com | (415) 555-0199 | github.com/jordanalvarez
            6+ years building offline-first Kotlin and Jetpack Compose mobile apps.

            TECHNICAL SKILLS
            Kotlin, Jetpack Compose, Coroutines, CameraX, ML Kit, Room

            WORK EXPERIENCE
            Staff Android Engineer | Nimbus Mobile (2022 - Present)
            - Reduced cold start latency by 42% using Baseline Profiles.

            EDUCATION
            B.S. Computer Science, UC San Diego

            CERTIFICATIONS
            Google Associate Android Developer
        """.trimIndent()

        val parsed = ResumeTextRecognitionService.parseTextToStructuredResume(
            extractedText = sampleOcr,
            detectedEmail = "jordan.alvarez@devmail.com",
            detectedPhone = "(415) 555-0199"
        )
        assertEquals("Jordan Alvarez", parsed.candidateName)
        assertEquals("jordan.alvarez@devmail.com", parsed.email)
        assertEquals("(415) 555-0199", parsed.phone)
        assertTrue(parsed.linkedinOrGithub.contains("github.com/jordanalvarez"))
        assertTrue(parsed.technicalSkills.containsAll(listOf("Kotlin", "Jetpack Compose", "CameraX")))
        assertTrue(parsed.workExperience.isNotEmpty())
        assertTrue(parsed.education.contains("UC San Diego"))
        assertTrue(parsed.certifications.any { it.contains("Google Associate Android Developer") })

        val ocrExtraction = ResumeOcrExtractionResult(
            extractedText = sampleOcr,
            rawText = sampleOcr,
            blockCount = 5,
            lineCount = 12,
            detectedSections = listOf("Skills", "Experience", "Education", "Certifications"),
            detectedEmail = "jordan.alvarez@devmail.com",
            detectedPhone = "(415) 555-0199",
            processingTimeMs = 31L
        )
        var confirmedStructured: ParsedResumeData? = null

        composeTestRule.setContent {
            MaterialTheme {
                ResumeCameraPreviewScreen(
                    onTextExtractedConfirmed = {},
                    onStructuredResumeConfirmed = { confirmedStructured = it },
                    onBack = {},
                    initialPermissionGrantedForTest = true,
                    initialExtractionResultForTest = ocrExtraction
                )
            }
        }

        composeTestRule.onNodeWithTag("ocr_field_candidate_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ocr_review_result_card")
            .performScrollToNode(hasTestTag("ocr_add_skill_input"))
        composeTestRule.onNodeWithTag("ocr_add_skill_input").performTextInput("Firebase")
        composeTestRule.onNodeWithTag("ocr_add_skill_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("camera_confirm_ocr_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(confirmedStructured)
        assertEquals("Jordan Alvarez", confirmedStructured!!.candidateName)
        assertTrue(confirmedStructured!!.technicalSkills.contains("Firebase"))
        assertEquals("jordan.alvarez@devmail.com", confirmedStructured!!.email)
    }

    @Test
    fun `skillGapVisualizationScreenContent renders radar bar charts role switch missing filter and adds skill`() {
        var currentRole by mutableStateOf("Senior Android Engineer")
        var currentSkills by mutableStateOf(listOf("Kotlin", "Jetpack Compose"))
        val sampleText = "Senior Android Engineer skilled in Kotlin and Jetpack Compose."

        composeTestRule.setContent {
            val profile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                targetRoleHint = currentRole,
                resumeText = sampleText,
                explicitUserSkills = currentSkills
            )
            MaterialTheme {
                SkillGapVisualizationScreenContent(
                    benchmarkProfile = profile,
                    onSelectRolePreset = { currentRole = it },
                    onAcquireSkill = { skill ->
                        currentSkills = (currentSkills + skill).distinct()
                    },
                    onOpenRecommendedSkills = {},
                    onOpenBenchmarkScreen = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("skill_gap_visualization_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("viz_summary_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_viz_lazy_list")
            .performScrollToNode(hasTestTag("viz_radar_canvas"))
        composeTestRule.onNodeWithTag("viz_radar_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_viz_lazy_list")
            .performScrollToNode(hasTestTag("viz_bar_canvas"))
        composeTestRule.onNodeWithTag("viz_bar_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_viz_lazy_list")
            .performScrollToNode(hasTestTag("viz_filter_missing"))
        composeTestRule.onNodeWithTag("viz_filter_missing").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("skill_viz_lazy_list")
            .performScrollToNode(hasTestTag("viz_acquire_skill_coroutines"))
        composeTestRule.onNodeWithTag("viz_acquire_skill_coroutines").performClick()
        composeTestRule.waitForIdle()
        assertTrue(currentSkills.contains("Coroutines"))

        composeTestRule.onNodeWithTag("skill_viz_lazy_list")
            .performScrollToNode(hasTestTag("viz_role_chip_full_stack_engineer"))
        composeTestRule.onNodeWithTag("viz_role_chip_full_stack_engineer").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Full Stack Engineer", currentRole)
    }

    @Test
    fun `videoInterviewFeedbackSection and repository handle video validation style feedback and errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)

        runBlocking {
            val emptyRes = repo.evaluateVideoInterviewResponse(
                videoBytes = ByteArray(0),
                question = "Tell me about a system outage you resolved.",
                targetRole = "Senior Android Engineer",
                resumeContext = "Kotlin, Compose, Coroutines",
                durationSeconds = 0
            )
            assertTrue(emptyRes.isFailure)

            val hugeBytes = ByteArray(19 * 1024 * 1024)
            val hugeRes = repo.evaluateVideoInterviewResponse(
                videoBytes = hugeBytes,
                question = "Tell me about a system outage you resolved.",
                targetRole = "Senior Android Engineer",
                resumeContext = "Kotlin, Compose, Coroutines",
                durationSeconds = 95
            )
            assertTrue(hugeRes.isFailure)
        }

        val dummyFile = File(context.cacheDir, "sample_mock_video.mp4").apply {
            writeBytes(ByteArray(2048) { 1 })
        }
        val clip = RecordedVideoClip(
            filePath = dummyFile.absolutePath,
            fileSizeBytes = dummyFile.length(),
            durationSeconds = 38
        )

        var evalState by mutableStateOf<VideoEvaluationUiState>(VideoEvaluationUiState.Idle)
        var evaluatedCalled = false

        composeTestRule.setContent {
            MaterialTheme {
                MockInterviewScreen(
                    repository = repo,
                    resumeText = "Senior Android Engineer with Kotlin and Compose.",
                    initialTargetRole = "Senior Android Engineer",
                    videoEvaluationState = evalState,
                    onEvaluateVideo = { _, _, _, _ ->
                        evaluatedCalled = true
                        evalState = VideoEvaluationUiState.Success(
                            VideoInterviewFeedback(
                                evaluatedQuestion = "Tell me about leading a tough migration.",
                                overallScore = 88,
                                communicationStyleScore = 90,
                                clarityScore = 86,
                                pacingAndStructureScore = 87,
                                confidenceAndPresenceScore = 89,
                                transcriptSummary = "Led a modular Compose migration reducing build times by 30%.",
                                communicationStyleFeedback = "Confident, structured, executive-ready delivery.",
                                clarityFeedback = "Clear enunciation with steady pacing and zero filler words.",
                                strengths = listOf("Strong STAR framing", "Direct eye contact"),
                                improvementTips = listOf("Pause briefly before citing metrics."),
                                modelSuggestedAnswer = "At OrbitPay, I led...",
                                recordedDurationSec = 38
                            )
                        )
                    },
                    initialStepForTest = InterviewStep.IN_PROGRESS,
                    initialQuestionsForTest = listOf(
                        InterviewQuestion(
                            questionNumber = 1,
                            category = "Behavioral",
                            questionText = "Tell me about leading a tough migration."
                        )
                    ),
                    initialVideoClipForTest = clip,
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("interview_toggle_camera_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("interview_toggle_mic_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_record_toggle_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("recorded_video_clip_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("analyze_video_interview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(evaluatedCalled)
        composeTestRule.onNodeWithTag("video_eval_result_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_eval_transcript_summary").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("88/100").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Confident, structured, executive-ready delivery.").performScrollTo().assertIsDisplayed()

        evalState = VideoEvaluationUiState.Error("App Check verification failed.")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_eval_error_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_eval_retry_button").performScrollTo().assertIsDisplayed()
        dummyFile.delete()
    }

    @Test
    fun `mockInterviewScreen displays prep recent video coaching card and carries video feedback into report`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)
        val sampleFeedback = VideoInterviewFeedback(
            evaluatedQuestion = "Describe how you improved mobile reliability.",
            overallScore = 91,
            communicationStyleScore = 92,
            clarityScore = 90,
            pacingAndStructureScore = 89,
            confidenceAndPresenceScore = 93,
            transcriptSummary = "Introduced automated crash-free gating and reduced ANRs by 42%.",
            communicationStyleFeedback = "Crisp executive framing with clear metric ownership.",
            clarityFeedback = "Well-paced vocal delivery with distinct transitions.",
            strengths = listOf("Clear STAR metrics", "Calm camera presence"),
            improvementTips = listOf("Highlight cross-team rollout cadence earlier."),
            modelSuggestedAnswer = "I led reliability engineering...",
            recordedDurationSec = 44
        )

        var step by mutableStateOf(InterviewStep.PREPARATION)
        var evalState by mutableStateOf<VideoEvaluationUiState>(VideoEvaluationUiState.Idle)
        val dummyFile = File(context.cacheDir, "report_flow_video.mp4").apply {
            writeBytes(ByteArray(2048) { 2 })
        }
        val clip = RecordedVideoClip(
            filePath = dummyFile.absolutePath,
            fileSizeBytes = dummyFile.length(),
            durationSeconds = 44
        )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.runtime.key(step) {
                    MockInterviewScreen(
                        repository = repo,
                        resumeText = "Staff Android Engineer with CameraX and Compose experience.",
                        initialTargetRole = "Staff Android Engineer",
                        videoEvaluationState = evalState,
                        videoEvaluationHistory = listOf(sampleFeedback),
                        onEvaluateVideo = { _, _, _, _ ->
                            evalState = VideoEvaluationUiState.Success(sampleFeedback)
                        },
                        initialStepForTest = step,
                        initialQuestionsForTest = listOf(
                            InterviewQuestion(
                                questionNumber = 1,
                                category = "Reliability",
                                questionText = "Describe how you improved mobile reliability."
                            )
                        ),
                        initialVideoClipForTest = clip,
                        onBack = {}
                    )
                }
            }
        }

        // 1. Preparation screen surfaces recent Gemini video coaching history
        composeTestRule.onNodeWithTag("prep_recent_video_coaching_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Latest Gemini Video Feedback").assertIsDisplayed()
        composeTestRule.onNodeWithText("91/100 • 1 clip(s)").assertIsDisplayed()

        // 2. Switch to live session, evaluate recorded video, verify transcript sync & final report
        step = InterviewStep.IN_PROGRESS
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("analyze_video_interview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_eval_result_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("submit_answer_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("interview_report_lazy_list")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("interview_report_lazy_list")
            .performScrollToNode(hasTestTag("interview_report_video_feedback_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("interview_report_video_feedback_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_video_feedback_item_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gemini Video Response Coaching (1)").assertIsDisplayed()

        dummyFile.delete()
    }

    @Test
    fun `personalized course and certification engine extracts clean skill gaps without prose weaknesses`() {
        val proseWeaknesses = listOf(
            SkillWeakness(
                area = "Missing Key Senior Android Engineer Skills: Coroutines, Room, Hilt",
                impactOnHiring = "Lowers ATS ranking",
                recommendedFix = "Add Coroutines, Room, Hilt"
            ),
            SkillWeakness(
                area = "Absence of Quantified Results & Metrics",
                impactOnHiring = "No percentages",
                recommendedFix = "Quantify metrics"
            ),
            SkillWeakness(
                area = "Passive Responsibility Phrasing",
                impactOnHiring = "Dilutes ownership",
                recommendedFix = "Use action verbs"
            )
        )

        val cleanGaps = RoleResumeAnalyzerEngine.extractCleanSkillGaps(
            targetRole = "Senior Android Engineer",
            resumeText = "Kotlin, Jetpack Compose",
            explicitUserSkills = listOf("Kotlin", "Jetpack Compose"),
            weaknesses = proseWeaknesses
        )

        assertTrue(cleanGaps.any { it.equals("Coroutines", ignoreCase = true) })
        assertTrue(cleanGaps.any { it.equals("Room", ignoreCase = true) })
        assertFalse(cleanGaps.any { it.contains("Absence of Quantified", ignoreCase = true) })
        assertFalse(cleanGaps.any { it.contains("Passive Responsibility", ignoreCase = true) })

        val courses = RoleResumeAnalyzerEngine.getRoleMatchedCourses(
            targetRole = "DevOps / SRE",
            skillGaps = listOf("Kubernetes", "AWS", "Terraform"),
            matchedSkills = listOf("Docker", "Linux"),
            experienceLevel = "Senior (6-8 Yrs)"
        )

        assertTrue(courses.isNotEmpty())
        assertTrue(courses.any { it.platform.contains("CNCF", true) || it.platform.contains("AWS", true) })
        assertTrue(courses.any { it.certificationName.contains("CKA", true) || it.certificationName.contains("AWS Certified", true) })
        assertTrue(courses.all { it.courseUrl.startsWith("https://") })
        assertTrue(courses.all { it.certificationUrl.startsWith("https://") })
        assertTrue(courses.all { it.whyRecommended.contains("DevOps / SRE", ignoreCase = true) })
    }

    @Test
    fun `courseRecommendationsSection filters by platform certification saved and fires callbacks`() {
        val courses = listOf(
            CourseRecommendation(
                id = "c1",
                courseName = "AWS Cloud Architecting Path",
                platform = "AWS Skill Builder",
                skillCovered = "AWS",
                level = "Intermediate",
                isFree = true,
                priceBadge = "Free Tier",
                description = "Design resilient multi-region AWS architectures.",
                courseUrl = "https://explore.skillbuilder.aws/learn",
                recommendationType = "Certification",
                certificationName = "AWS Certified Solutions Architect – Associate",
                certificationUrl = "https://aws.amazon.com/certification/",
                estimatedDuration = "6 weeks",
                gapPriority = "Critical Gap",
                whyRecommended = "Bridges your missing AWS skill for Senior Cloud Engineer."
            ),
            CourseRecommendation(
                id = "c2",
                courseName = "Deep Learning & RAG Specialization",
                platform = "DeepLearning.AI",
                skillCovered = "RAG",
                level = "Advanced",
                isFree = false,
                priceBadge = "Paid",
                description = "Hands-on production RAG and LLM pipelines.",
                courseUrl = "https://www.deeplearning.ai/courses/",
                recommendationType = "Hands-On Course",
                certificationName = "",
                certificationUrl = "",
                estimatedDuration = "4 weeks",
                gapPriority = "High Impact",
                whyRecommended = "Strengthens applied generative AI experience."
            )
        )

        var savedIds by mutableStateOf(setOf<String>())
        var completedSkills by mutableStateOf(setOf<String>())
        var refreshCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    CourseRecommendationsSection(
                        courses = courses,
                        targetRole = "AI Cloud Architect",
                        missingSkills = listOf("AWS", "RAG"),
                        sourceLabel = "Gemini AI Curriculum",
                        savedCourseIds = savedIds,
                        completedSkills = completedSkills,
                        onRefresh = { refreshCount++ },
                        onToggleSave = { c ->
                            savedIds = if (savedIds.contains(c.id)) savedIds - c.id else savedIds + c.id
                        },
                        onMarkSkillCovered = { c ->
                            completedSkills = completedSkills + c.skillCovered
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("course_recommendations_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("course_source_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("course_card_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("course_card_2").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("certification_spotlight_1").performScrollTo().assertIsDisplayed()

        // Filter to Certifications only -> c1 remains, c2 disappears
        composeTestRule.onNodeWithTag("course_mode_chip_certifications").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("course_card_1").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Deep Learning & RAG Specialization").fetchSemanticsNodes().size)

        // Reset to All and filter by DeepLearning.AI platform
        composeTestRule.onNodeWithTag("course_mode_chip_all").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("platform_filter_chip_deeplearning_ai").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Deep Learning & RAG Specialization").assertIsDisplayed()

        // Reset to All, test bookmark + mark skill covered + refresh
        composeTestRule.onNodeWithTag("platform_filter_chip_all").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("save_course_button_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("apply_course_skill_button_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("refresh_courses_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(savedIds.contains("c1"))
        assertTrue(completedSkills.contains("AWS"))
        assertEquals(1, refreshCount)
    }

    @Test
    fun `resumeViewModel seeds gap courses and updates missing skills when course skill is completed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)
        val viewModel = ResumeViewModel(repo)

        val courses = viewModel.recommendedCourses.value
        assertTrue("ViewModel should seed role-matched courses immediately", courses.isNotEmpty())
        assertTrue(courses.any { it.certificationName.isNotBlank() })

        val sample = SampleResumeData.samples.first()
        val sampleAnalysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = sample.resumeText,
            targetRoleHint = "DevOps / SRE",
            experienceLevelHint = "Senior (6-8 Yrs)"
        )
        viewModel.selectSavedAnalysis(sampleAnalysis)

        val missingBefore = viewModel.gapMissingSkills.value
        assertTrue(missingBefore.isNotEmpty())
        assertFalse(missingBefore.any { it.contains("Absence of", ignoreCase = true) })

        val targetCourse = viewModel.recommendedCourses.value.firstOrNull {
            missingBefore.any { m -> m.equals(it.skillCovered, ignoreCase = true) }
        } ?: viewModel.recommendedCourses.value.first()

        viewModel.toggleSaveCourse(targetCourse.id)
        assertTrue(viewModel.savedCourseIds.value.contains(targetCourse.id))

        viewModel.completeCourseAndApplySkill(targetCourse)
        assertTrue(viewModel.completedCourseSkills.value.contains(targetCourse.skillCovered))
        assertTrue(viewModel.userSkillSetForGap.value.any { it.equals(targetCourse.skillCovered, ignoreCase = true) })
    }

    @Test
    fun `buildCompetencyChartPoints maps strengths high and weaknesses below benchmark deterministically`() {
        val sample = SampleResumeData.samples.first()
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = sample.resumeText,
            targetRoleHint = sample.targetRole,
            experienceLevelHint = sample.experienceLevel
        )

        val points = buildCompetencyChartPoints(
            strengths = analysis.strengths,
            weaknesses = analysis.weaknesses,
            breakdown = analysis.scoreBreakdown
        )

        assertEquals(analysis.strengths.size + analysis.weaknesses.size, points.size)
        assertTrue(points.filter { it.isStrength }.all { it.score >= 70 })
        assertTrue(points.filter { !it.isStrength }.all { it.score < 65 })
    }

    @Test
    fun `scoreDashboardScreen renders score gauge donut chart strengths weaknesses bars and interactive filters`() {
        val sample = SampleResumeData.samples.first()
        val analysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = sample.resumeText,
            targetRoleHint = sample.targetRole,
            experienceLevelHint = sample.experienceLevel
        )

        var backPressed = false
        var improvementsOpened = false
        var skillGapsOpened = false

        composeTestRule.setContent {
            MaterialTheme {
                ScoreDashboardScreenContent(
                    result = analysis,
                    sourceLabel = "Active AI Resume Evaluation",
                    isPreviewMode = false,
                    onOpenImprovements = { improvementsOpened = true },
                    onOpenSkillGaps = { skillGapsOpened = true },
                    onBack = { backPressed = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("score_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_source_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_score_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_score_gauge_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_score_bar_canvas").performScrollTo().assertIsDisplayed()

        // Scroll to Balance Donut Chart & verify
        composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
            .performScrollToNode(hasTestTag("competency_balance_donut_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("competency_balance_donut_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("competency_donut_canvas").performScrollTo().assertIsDisplayed()

        // Scroll to Strengths vs. Weaknesses Cartesian Chart & inspect bar chips + filters
        composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
            .performScrollToNode(hasTestTag("strengths_weaknesses_chart_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("strengths_weaknesses_bar_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("strength_weakness_chart_tooltip").performScrollTo().assertIsDisplayed()

        // Filter to Weaknesses -> tooltip & list adapt cleanly
        composeTestRule.onNodeWithTag("dashboard_filter_weaknesses").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        if (analysis.weaknesses.isNotEmpty()) {
            composeTestRule.onNodeWithTag("strength_weakness_chart_tooltip").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
                .performScrollToNode(hasTestTag("dashboard_weakness_card_0"))
            composeTestRule.onNodeWithTag("dashboard_weakness_card_0").assertIsDisplayed()
        }

        // Switch back to Strengths filter
        composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
            .performScrollToNode(hasTestTag("strengths_weaknesses_chart_card"))
        composeTestRule.onNodeWithTag("dashboard_filter_strengths").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        if (analysis.strengths.isNotEmpty()) {
            composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
                .performScrollToNode(hasTestTag("dashboard_strength_card_0"))
            composeTestRule.onNodeWithTag("dashboard_strength_card_0").assertIsDisplayed()
        }

        // Scroll to bottom action buttons & verify callbacks
        composeTestRule.onNodeWithTag("score_dashboard_lazy_list")
            .performScrollToNode(hasTestTag("dashboard_cta_improvements"))
        composeTestRule.onNodeWithTag("dashboard_cta_improvements").performClick()
        composeTestRule.onNodeWithTag("dashboard_cta_skill_gaps").performClick()
        composeTestRule.onNodeWithTag("score_dashboard_back_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(improvementsOpened)
        assertTrue(skillGapsOpened)
        assertTrue(backPressed)
    }

    @Test
    fun `scoreDashboardScreen preview mode switches samples and triggers AI scan`() {
        val samples = SampleResumeData.samples
        var selectedIdx by mutableStateOf(0)
        var runAiCount = 0

        composeTestRule.setContent {
            val activeSample = samples[selectedIdx]
            val previewResult = RoleResumeAnalyzerEngine.analyzeResumeLocally(
                resumeText = activeSample.resumeText,
                targetRoleHint = activeSample.targetRole,
                experienceLevelHint = activeSample.experienceLevel
            )
            MaterialTheme {
                ScoreDashboardScreenContent(
                    result = previewResult,
                    sourceLabel = "Interactive Sample Preview",
                    isPreviewMode = true,
                    sampleOptions = samples,
                    selectedSampleIndex = selectedIdx,
                    onSelectSample = { selectedIdx = it },
                    onRunFullAiAnalysis = { runAiCount++ },
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_run_ai_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_sample_chip_1").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, selectedIdx)
        composeTestRule.onNodeWithText("${samples[1].candidateName} • ${samples[1].targetRole}").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dashboard_run_ai_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, runAiCount)
    }

    @Test
    fun `estimateRealtimeMarketSalaryWithGemini validates blank role and propagates errors without mock fallback`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ResumeRepository(context)

        val blankRoleResult = repo.estimateRealtimeMarketSalaryWithGemini(
            role = "   ",
            experienceLevel = "Senior (6-8 Yrs)"
        )
        assertTrue(blankRoleResult.isFailure)
        assertTrue(
            blankRoleResult.exceptionOrNull()?.message.orEmpty()
                .contains("target job role", ignoreCase = true)
        )

        val uninitializedResult = repo.estimateRealtimeMarketSalaryWithGemini(
            role = "Staff Android Engineer",
            experienceLevel = "Lead / Principal (9+ Yrs)",
            skills = listOf("Kotlin", "Jetpack Compose")
        )
        assertTrue(
            "Should transparently propagate Firebase/network failure instead of silent mock fallback",
            uninitializedResult.isFailure
        )
    }

    @Test
    fun `salaryEstimatorContent captures role and experience level renders Gemini market trends and handles error retry`() {
        var uiState by mutableStateOf<SalaryEstimatorUiState>(SalaryEstimatorUiState.Idle)
        var capturedRole = ""
        var capturedExperience = ""
        var queryCount = 0

        val geminiEstimate = SalaryEstimation(
            currency = "USD",
            minSalary = 152000,
            percentile25Salary = 168000,
            medianSalary = 186000,
            percentile75Salary = 208000,
            maxSalary = 234000,
            demandLevel = "Very High Demand",
            yoyTrendPercent = "+7.2% YoY",
            topPayingSkills = listOf("Kotlin Multiplatform", "On-Device AI", "Jetpack Compose"),
            salaryBoostPotential = "+$22k-$34k with Gemini / ML integration experience",
            marketInsight = "Senior mobile roles with generative AI integration continue to command top-quartile compensation across 2026 remote bands.",
            marketTrendDrivers = listOf(
                "2026 Enterprise AI-enabled mobile product adoption (+18% postings)",
                "Shift toward consolidated full-lifecycle Kotlin engineers"
            ),
            dataTimestampLabel = "2026 Live Gemini Market Estimate"
        )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    SalaryEstimatorContent(
                        role = "Software Engineer",
                        experienceLevel = "Mid Level (3-5 Yrs)",
                        location = "United States (Remote)",
                        jobTitles = emptyList(),
                        skills = listOf("Kotlin", "Jetpack Compose"),
                        salaryResult = null,
                        sourceBadge = null,
                        isLoading = uiState is SalaryEstimatorUiState.Loading,
                        uiState = uiState,
                        onSyncFromResume = {},
                        onAddSkill = {},
                        onRemoveSkill = {},
                        onQueryGeminiSalary = { role, exp, _, _, _ ->
                            capturedRole = role
                            capturedExperience = exp
                            queryCount++
                        },
                        onQueryExternalSalaryApi = { _, _, _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("salary_estimator_idle_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("salary_role_input").performScrollTo().performTextReplacement("Staff Android Engineer")
        composeTestRule.onNodeWithTag("salary_experience_chip_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Staff Android Engineer", capturedRole)
        assertEquals("Senior (6-8 Yrs)", capturedExperience)

        composeTestRule.onNodeWithTag("query_salary_ai_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, queryCount)

        // Loading state
        uiState = SalaryEstimatorUiState.Loading
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_estimator_loading_card").performScrollTo().assertIsDisplayed()

        // Success state with real-time market trends & percentiles
        uiState = SalaryEstimatorUiState.Success(
            estimate = geminiEstimate,
            sourceBadge = "Gemini AI 2026 Market • United States (Remote)"
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_result_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_yoy_trend_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("+7.2% YoY").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_percentiles_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_market_trend_drivers").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_trend_chart_card").performScrollTo().assertIsDisplayed()

        // Error state + retry trigger
        uiState = SalaryEstimatorUiState.Error("App Check verification failed.")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_estimator_error_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_estimator_retry_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, queryCount)
    }

    @Test
    fun `room database persists historical resume scores and salary estimates over time`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ResumeDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = db.resumeDao()
            val oldAnalysis = RoleResumeAnalyzerEngine.analyzeResumeLocally(
                resumeText = SampleResumeData.samples[0].resumeText,
                targetRoleHint = "Android Engineer",
                experienceLevelHint = "Mid Level (3-5 Yrs)"
            ).copy(id = "score-1", overallScore = 71, timestamp = 1_700_000_000_000L)
            val newAnalysis = oldAnalysis.copy(
                id = "score-2",
                overallScore = 88,
                timestamp = 1_710_000_000_000L
            )

            dao.insertAnalysis(
                ResumeEntity(
                    id = oldAnalysis.id,
                    candidateName = oldAnalysis.candidateName,
                    targetRole = oldAnalysis.targetRole,
                    overallScore = oldAnalysis.overallScore,
                    scoreGrade = oldAnalysis.scoreGrade,
                    scoreExplanation = oldAnalysis.scoreExplanation,
                    keywordRelevanceScore = oldAnalysis.scoreBreakdown.keywordRelevanceScore,
                    impactMetricsScore = oldAnalysis.scoreBreakdown.impactMetricsScore,
                    clarityLengthScore = oldAnalysis.scoreBreakdown.clarityLengthScore,
                    formattingStructureScore = oldAnalysis.scoreBreakdown.formattingStructureScore,
                    medianSalaryEstimate = 150000,
                    jobOpportunityRate = oldAnalysis.jobOpportunityRate,
                    jobOpportunitySummary = oldAnalysis.jobOpportunitySummary,
                    fullResultJson = "{}",
                    timestamp = oldAnalysis.timestamp
                )
            )
            dao.insertAnalysis(
                ResumeEntity(
                    id = newAnalysis.id,
                    candidateName = newAnalysis.candidateName,
                    targetRole = newAnalysis.targetRole,
                    overallScore = newAnalysis.overallScore,
                    scoreGrade = newAnalysis.scoreGrade,
                    scoreExplanation = newAnalysis.scoreExplanation,
                    keywordRelevanceScore = newAnalysis.scoreBreakdown.keywordRelevanceScore,
                    impactMetricsScore = newAnalysis.scoreBreakdown.impactMetricsScore,
                    clarityLengthScore = newAnalysis.scoreBreakdown.clarityLengthScore,
                    formattingStructureScore = newAnalysis.scoreBreakdown.formattingStructureScore,
                    medianSalaryEstimate = 192000,
                    jobOpportunityRate = newAnalysis.jobOpportunityRate,
                    jobOpportunitySummary = newAnalysis.jobOpportunitySummary,
                    fullResultJson = "{}",
                    timestamp = newAnalysis.timestamp
                )
            )

            dao.insertSalaryEstimate(
                SalaryEstimateEntity(
                    id = "sal-1",
                    targetRole = "Android Engineer",
                    experienceLevel = "Mid Level (3-5 Yrs)",
                    location = "United States (Remote)",
                    minSalary = 125000,
                    percentile25Salary = 136000,
                    medianSalary = 150000,
                    percentile75Salary = 165000,
                    maxSalary = 180000,
                    demandLevel = "High Demand",
                    yoyTrendPercent = "+5.4% YoY",
                    sourceBadge = "External Salary API",
                    timestamp = 1_700_000_000_000L
                )
            )
            dao.insertSalaryEstimate(
                SalaryEstimateEntity(
                    id = "sal-2",
                    targetRole = "Senior Android Engineer",
                    experienceLevel = "Senior (6-8 Yrs)",
                    location = "San Francisco, CA",
                    minSalary = 158000,
                    percentile25Salary = 172000,
                    medianSalary = 192000,
                    percentile75Salary = 212000,
                    maxSalary = 238000,
                    demandLevel = "Very High Demand",
                    yoyTrendPercent = "+7.8% YoY",
                    sourceBadge = "Gemini AI 2026 Market",
                    timestamp = 1_710_000_000_000L
                )
            )

            val savedScores = dao.getAllAnalyses().first()
            val savedSalaries = dao.getAllSalaryEstimates().first()
            assertEquals(2, savedScores.size)
            assertEquals("score-2", savedScores.first().id)
            assertEquals(2, savedSalaries.size)
            assertEquals("sal-2", savedSalaries.first().id)
            assertEquals(192000, savedSalaries.first().medianSalary)

            dao.deleteSalaryEstimate("sal-1")
            assertEquals(1, dao.getAllSalaryEstimates().first().size)

            dao.clearSalaryEstimates()
            assertTrue(dao.getAllSalaryEstimates().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `careerProgressTrackerCard renders historical score and salary deltas and handles actions`() {
        val sampleAnalysisOld = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = SampleResumeData.samples[0].resumeText,
            targetRoleHint = "Android Engineer",
            experienceLevelHint = "Mid Level (3-5 Yrs)"
        ).copy(id = "a1", overallScore = 72, timestamp = 1_700_000_000_000L)
        val sampleAnalysisNew = sampleAnalysisOld.copy(
            id = "a2",
            overallScore = 88,
            timestamp = 1_710_000_000_000L
        )

        val salaryOld = SalaryEstimateRecord(
            id = "s1",
            targetRole = "Android Engineer",
            experienceLevel = "Mid Level (3-5 Yrs)",
            location = "United States (Remote)",
            minSalary = 120000,
            medianSalary = 150000,
            maxSalary = 175000,
            timestamp = 1_700_000_000_000L
        )
        val salaryNew = SalaryEstimateRecord(
            id = "s2",
            targetRole = "Senior Android Engineer",
            experienceLevel = "Senior (6-8 Yrs)",
            location = "San Francisco, CA",
            minSalary = 160000,
            medianSalary = 192000,
            maxSalary = 230000,
            timestamp = 1_710_000_000_000L
        )

        var deletedId = ""
        var selectedRole = ""
        var cleared = false

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    CareerProgressTrackerCard(
                        analyses = listOf(sampleAnalysisNew, sampleAnalysisOld),
                        salaryHistory = listOf(salaryNew, salaryOld),
                        onDeleteSalaryRecord = { deletedId = it },
                        onClearSalaryHistory = { cleared = true },
                        onSelectSalaryRecord = { selectedRole = it.targetRole }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("career_progress_tracker_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("progress_score_kpi").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("88%").assertIsDisplayed()
        composeTestRule.onNodeWithText("+16 pts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("progress_salary_kpi").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("$192k").assertIsDisplayed()
        composeTestRule.onNodeWithText("+$42k").assertIsDisplayed()
        composeTestRule.onNodeWithTag("career_score_history_canvas").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("career_salary_history_canvas").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("salary_history_row_0").performScrollTo().performClick()
        assertEquals("Senior Android Engineer", selectedRole)

        composeTestRule.onNodeWithTag("delete_salary_record_1").performScrollTo().performClick()
        assertEquals("s1", deletedId)

        composeTestRule.onNodeWithTag("clear_salary_history_button").performScrollTo().performClick()
        assertTrue(cleared)
    }

    @Test
    fun `jobSearchApiService strictly filters postings by chosen role without leaking unrelated roles`() {
        val mixedArbeitnowJson = """
            {
              "data": [
                {
                  "slug": "job-1",
                  "title": "Executive Pastry Chef",
                  "company_name": "Bakery Co",
                  "location": "Berlin",
                  "remote": false,
                  "url": "https://example.com/chef",
                  "tags": ["Culinary"],
                  "description": "Manage pastry kitchen and daily bread menu."
                },
                {
                  "slug": "job-2",
                  "title": "Senior Android Engineer (Kotlin)",
                  "company_name": "MobileLabs",
                  "location": "Remote",
                  "remote": true,
                  "url": "https://example.com/android",
                  "tags": ["Kotlin", "Android", "Jetpack Compose"],
                  "description": "Build offline-first Android apps with Kotlin, Room, and Jetpack Compose."
                },
                {
                  "slug": "job-3",
                  "title": "Growth Marketing Manager",
                  "company_name": "SaaSBoost",
                  "location": "New York",
                  "remote": true,
                  "url": "https://example.com/marketing",
                  "tags": ["Marketing", "SEO", "CRM"],
                  "description": "Drive lifecycle growth marketing, paid acquisition, and SEO experiments."
                },
                {
                  "slug": "job-4",
                  "title": "Principal Product Manager",
                  "company_name": "CloudCore",
                  "location": "Remote",
                  "remote": true,
                  "url": "https://example.com/pm",
                  "tags": ["Product Management", "Roadmap"],
                  "description": "Own B2B SaaS product strategy and roadmap."
                }
              ]
            }
        """.trimIndent()

        val androidJobs = JobSearchApiService.parseArbeitnowJson(
            rawJson = mixedArbeitnowJson,
            candidateSkills = listOf("Kotlin", "Jetpack Compose"),
            searchTerm = "Senior Android Engineer"
        )
        assertEquals(1, androidJobs.size)
        assertEquals("Senior Android Engineer (Kotlin)", androidJobs.first().title)

        val marketingJobs = JobSearchApiService.parseArbeitnowJson(
            rawJson = mixedArbeitnowJson,
            candidateSkills = listOf("SEO", "CRM"),
            searchTerm = "Growth Marketing Manager"
        )
        assertEquals(1, marketingJobs.size)
        assertEquals("Growth Marketing Manager", marketingJobs.first().title)

        val pmJobs = JobSearchApiService.parseArbeitnowJson(
            rawJson = mixedArbeitnowJson,
            candidateSkills = listOf("Roadmap", "SQL"),
            searchTerm = "Product Manager"
        )
        assertEquals(1, pmJobs.size)
        assertEquals("Principal Product Manager", pmJobs.first().title)

        val simplified = JobSearchApiService.buildSimplifiedRoleQuery("Senior Android Engineer")
        assertEquals("android engineer", simplified)
    }

    @Test
    fun `skillMatchedJobsContent updates selected target job role when role chip tapped`() {
        var selectedRole = ""
        var searchedQuery = ""
        composeTestRule.setContent {
            MaterialTheme {
                SkillMatchedJobsContent(
                    parsedSkills = listOf("Kotlin", "SQL"),
                    initialQuery = "Android Engineer",
                    jobs = emptyList(),
                    isLoading = false,
                    errorMessage = null,
                    roleOptions = listOf("Android Engineer", "Product Manager", "Growth Marketing"),
                    onSelectRole = {
                        selectedRole = it
                        searchedQuery = it
                    },
                    onSearchBySkills = { q, _ -> searchedQuery = q },
                    onApplyJob = {},
                    onCompareGap = {},
                    onTrackJob = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("skill_jobs_role_chip_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Product Manager", selectedRole)
        assertEquals("Product Manager", searchedQuery)
    }

    @Test
    fun `personalizedJobDiscovery builds skill and experience prompt parses schema json and calibrates seniority`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = ResumeRepository(context)

        val juniorPrompt = repository.buildPersonalizedJobDiscoveryPrompt(
            resumeText = "Built small REST services in Python and SQL during internship.",
            targetRole = "Backend Engineer",
            resumeSkills = listOf("Python", "SQL", "FastAPI"),
            experienceLevel = "Entry Level (0-2 Yrs)"
        )
        val leadPrompt = repository.buildPersonalizedJobDiscoveryPrompt(
            resumeText = "Architected high-throughput Kubernetes and Go microservices for 10M users.",
            targetRole = "Backend Engineer",
            resumeSkills = listOf("Go", "Kubernetes", "Terraform", "gRPC"),
            experienceLevel = "Staff / Lead (9+ Yrs)"
        )

        assertTrue(juniorPrompt.contains("Entry Level (0-2 Yrs)"))
        assertTrue(juniorPrompt.contains("Python, SQL, FastAPI"))
        assertTrue(leadPrompt.contains("Staff / Lead (9+ Yrs)"))
        assertTrue(leadPrompt.contains("Go, Kubernetes, Terraform, gRPC"))
        assertFalse(juniorPrompt == leadPrompt)

        val schemaJson = """
            {
              "jobs": [
                {
                  "jobTitle": "Staff Android Platform Engineer",
                  "companyName": "Stripe",
                  "location": "Remote (US)",
                  "salaryEstimate": "${'$'}215k - ${'$'}265k",
                  "matchRate": 94,
                  "experienceLevelFit": "Staff / Lead (9+ Yrs)",
                  "matchReason": "Strong overlap with your Kotlin, Jetpack Compose, and multi-module architecture background.",
                  "keySkills": ["Kotlin", "Jetpack Compose", "Coroutines"],
                  "missingSkillsToBridge": ["Bazel", "GraphQL Federation"],
                  "applySearchQuery": "Stripe careers Staff Android Platform Engineer"
                }
              ]
            }
        """.trimIndent()
        val parsedJobs = repository.parseJobDiscoveryJson(
            rawJson = schemaJson,
            targetRole = "Android Engineer",
            experienceLevel = "Staff / Lead (9+ Yrs)",
            userSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines")
        )
        assertEquals(1, parsedJobs.size)
        val parsed = parsedJobs.first()
        assertEquals("Staff Android Platform Engineer", parsed.jobTitle)
        assertEquals("Stripe", parsed.companyName)
        assertEquals("Staff / Lead (9+ Yrs)", parsed.experienceLevelFit)
        assertEquals(listOf("Kotlin", "Jetpack Compose", "Coroutines"), parsed.keySkills)
        assertEquals(listOf("Bazel", "GraphQL Federation"), parsed.missingSkillsToBridge)

        val emptyValidation = runBlocking {
            repository.discoverPersonalizedJobsWithGemini(
                resumeText = "",
                targetRole = "",
                resumeSkills = emptyList(),
                experienceLevel = ""
            )
        }
        assertTrue("Blank inputs should fail cleanly without fake fallback", emptyValidation.isFailure)

        val entryJobs = RoleResumeAnalyzerEngine.getRoleMatchedJobOpportunities(
            resumeText = "Android Kotlin developer",
            targetRole = "Android Engineer",
            resumeSkills = listOf("Kotlin", "Jetpack Compose"),
            experienceLevel = "Entry Level (0-2 Yrs)"
        )
        val staffJobs = RoleResumeAnalyzerEngine.getRoleMatchedJobOpportunities(
            resumeText = "Android Kotlin developer",
            targetRole = "Android Engineer",
            resumeSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "Hilt"),
            experienceLevel = "Staff / Lead (9+ Yrs)"
        )
        assertTrue(entryJobs.isNotEmpty() && staffJobs.isNotEmpty())
        assertTrue(entryJobs.first().jobTitle.contains("Associate", ignoreCase = true) || entryJobs.first().experienceLevelFit.contains("Entry"))
        assertTrue(staffJobs.first().jobTitle.contains("Staff", ignoreCase = true) || staffJobs.first().jobTitle.contains("Lead", ignoreCase = true))
        assertTrue(entryJobs.first().salaryEstimate != staffJobs.first().salaryEstimate)
    }

    @Test
    fun `jobDiscoverySection displays experience fit skills bridge chips error retry and refreshes`() {
        var refreshClicks = 0
        var fallbackClicks = 0
        val sampleJobs = listOf(
            JobOpportunity(
                jobTitle = "Senior Android Engineer",
                companyName = "Block",
                location = "Remote (US)",
                salaryEstimate = "${'$'}180k - ${'$'}225k",
                matchRate = 91,
                matchReason = "Matched your Kotlin & Compose skills for a Senior (6-8 Yrs) scope.",
                keySkills = listOf("Kotlin", "Jetpack Compose"),
                applySearchQuery = "Block careers Senior Android Engineer",
                experienceLevelFit = "Senior (6-8 Yrs)",
                missingSkillsToBridge = listOf("Bazel")
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.foundation.rememberScrollState().let {
                        androidx.compose.ui.Modifier.verticalScroll(it)
                    }
                ) {
                    JobDiscoverySection(
                        jobs = sampleJobs,
                        onTrackJob = {},
                        experienceLevel = "Senior (6-8 Yrs)",
                        candidateSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
                        sourceBadge = "Gemini AI • Senior (6-8 Yrs)",
                        isLoading = false,
                        errorMessage = "Transient network notice",
                        onRefreshWithGemini = { refreshClicks++ },
                        onLoadOfflineFallback = { fallbackClicks++ }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("job_discovery_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("job_discovery_profile_context").assertIsDisplayed()
        composeTestRule.onNodeWithText("Level: Senior (6-8 Yrs)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("job_discovery_error").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_job_discovery_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("offline_fallback_job_discovery_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("refresh_job_discovery_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, refreshClicks)
        assertEquals(1, fallbackClicks)

        composeTestRule.onNodeWithTag("job_card_1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("job_experience_fit_1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Stretch: Bazel").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `jobFilterMatcher accurately filters workplace salary band and job type for internal and external jobs`() {
        val aiJobs = listOf(
            JobOpportunity(
                jobTitle = "Senior Android Engineer",
                companyName = "Stripe",
                location = "Remote (US)",
                salaryEstimate = "${'$'}165k - ${'$'}205k",
                matchRate = 92,
                matchReason = "Strong Kotlin match",
                keySkills = listOf("Kotlin", "Compose"),
                applySearchQuery = "Stripe Android",
                jobType = "Full-time",
                workplaceMode = "Remote"
            ),
            JobOpportunity(
                jobTitle = "Android Platform Consultant (Contract)",
                companyName = "Brex",
                location = "New York, NY (Hybrid)",
                salaryEstimate = "${'$'}140k - ${'$'}170k",
                matchRate = 86,
                matchReason = "Hybrid fintech mobile role",
                keySkills = listOf("Kotlin", "Gradle"),
                applySearchQuery = "Brex Android contract",
                jobType = "Contract",
                workplaceMode = "Hybrid"
            ),
            JobOpportunity(
                jobTitle = "Mobile Engineering Intern",
                companyName = "Adobe",
                location = "San Jose, CA",
                salaryEstimate = "${'$'}70k - ${'$'}90k",
                matchRate = 79,
                matchReason = "Campus internship",
                keySkills = listOf("Kotlin"),
                applySearchQuery = "Adobe Mobile Intern",
                jobType = "Internship",
                workplaceMode = "On-site"
            )
        )

        val remoteOnly = JobFilterMatcher.filterJobOpportunities(
            aiJobs,
            JobDiscoveryFilterState(workplace = WorkplaceFilter.REMOTE)
        )
        assertEquals(1, remoteOnly.size)
        assertEquals("Stripe", remoteOnly.first().companyName)

        val hybridContract = JobFilterMatcher.filterJobOpportunities(
            aiJobs,
            JobDiscoveryFilterState(
                workplace = WorkplaceFilter.HYBRID,
                jobType = JobTypeFilter.CONTRACT
            )
        )
        assertEquals(1, hybridContract.size)
        assertEquals("Brex", hybridContract.first().companyName)

        val onsiteUnder100k = JobFilterMatcher.filterJobOpportunities(
            aiJobs,
            JobDiscoveryFilterState(
                workplace = WorkplaceFilter.ONSITE,
                salaryRange = SalaryRangeFilter.UP_TO_100K,
                jobType = JobTypeFilter.INTERNSHIP
            )
        )
        assertEquals(1, onsiteUnder100k.size)
        assertEquals("Adobe", onsiteUnder100k.first().companyName)

        val externalJobs = listOf(
            ExternalJobPosting(
                id = "ext-1",
                title = "Staff ML Engineer",
                companyName = "Anthropic",
                location = "San Francisco, CA (On-site)",
                salary = "${'$'}220k - ${'$'}280k",
                url = "https://example.com/1",
                jobType = "Full-time",
                matchPercent = 90
            ),
            ExternalJobPosting(
                id = "ext-2",
                title = "Part-time Data Tutor",
                companyName = "Coursera",
                location = "Remote (Anywhere)",
                salary = "${'$'}65k - ${'$'}85k",
                url = "https://example.com/2",
                jobType = "Part-time",
                matchPercent = 74
            )
        )
        val above200Onsite = JobFilterMatcher.filterExternalJobs(
            externalJobs,
            JobDiscoveryFilterState(
                workplace = WorkplaceFilter.ONSITE,
                salaryRange = SalaryRangeFilter.ABOVE_200K,
                jobType = JobTypeFilter.FULL_TIME
            )
        )
        assertEquals(1, above200Onsite.size)
        assertEquals("Anthropic", above200Onsite.first().companyName)
    }

    @Test
    fun `jobDiscoveryGeminiPrompt includes active filter preferences and parses workplaceMode and jobType`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = ResumeRepository(context)

        val filters = JobDiscoveryFilterState(
            workplace = WorkplaceFilter.REMOTE,
            salaryRange = SalaryRangeFilter.RANGE_150K_200K,
            jobType = JobTypeFilter.CONTRACT
        )
        val prompt = repository.buildPersonalizedJobDiscoveryPrompt(
            resumeText = "Senior Kotlin & Jetpack Compose engineer with 7 years building Android apps.",
            targetRole = "Senior Android Engineer",
            resumeSkills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
            experienceLevel = "Senior (6-8 Yrs)",
            filterPreferences = filters
        )

        assertTrue(prompt.contains("Remote"))
        assertTrue(prompt.contains("${'$'}150k - ${'$'}200k"))
        assertTrue(prompt.contains("Contract"))

        val json = """
            {
              "jobs": [
                {
                  "jobTitle": "Senior Android Engineer (Contract)",
                  "companyName": "Coinbase",
                  "location": "Remote (US)",
                  "workplaceMode": "Remote",
                  "jobType": "Contract",
                  "salaryEstimate": "${'$'}165k - ${'$'}190k",
                  "matchRate": 92,
                  "experienceLevelFit": "Senior (6-8 Yrs)",
                  "matchReason": "Matches Kotlin and Compose background cleanly.",
                  "keySkills": ["Kotlin", "Jetpack Compose"],
                  "missingSkillsToBridge": ["GraphQL"],
                  "applySearchQuery": "Coinbase Senior Android Contract"
                }
              ]
            }
        """.trimIndent()
        val parsed = repository.parseJobDiscoveryJson(
            rawJson = json,
            targetRole = "Android Engineer",
            experienceLevel = "Senior (6-8 Yrs)",
            userSkills = listOf("Kotlin", "Jetpack Compose")
        )
        assertEquals(1, parsed.size)
        assertEquals("Remote", parsed.first().workplaceMode)
        assertEquals("Contract", parsed.first().jobType)
    }

    @Test
    fun `skillMatchedJobsContent filters live by remote salary range and job type and resets cleanly`() {
        val sampleExternalJobs = listOf(
            ExternalJobPosting(
                id = "job-remote-contract",
                title = "Kotlin Android Contractor",
                companyName = "Block",
                location = "Remote (US)",
                salary = "${'$'}160k - ${'$'}190k",
                url = "https://example.com/block",
                jobType = "Contract",
                matchPercent = 91
            ),
            ExternalJobPosting(
                id = "job-onsite-fulltime",
                title = "Staff Android Engineer",
                companyName = "Google",
                location = "Mountain View, CA",
                salary = "${'$'}225k - ${'$'}275k",
                url = "https://example.com/google",
                jobType = "Full-time",
                matchPercent = 88
            )
        )

        composeTestRule.setContent {
            MaterialTheme {
                SkillMatchedJobsContent(
                    parsedSkills = listOf("Kotlin", "Jetpack Compose"),
                    initialQuery = "Android Engineer",
                    jobs = sampleExternalJobs,
                    isLoading = false,
                    errorMessage = null,
                    onSearchBySkills = { _, _ -> },
                    onApplyJob = {},
                    onCompareGap = {},
                    onTrackJob = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("job_discovery_filter_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("job_filter_results_count").assertIsDisplayed()
        assertEquals(1, composeTestRule.onAllNodesWithText("2 / 2").fetchSemanticsNodes().size)

        // Filter to Remote -> shows only Block
        composeTestRule.onNodeWithTag("filter_workplace_remote").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, composeTestRule.onAllNodesWithText("1 / 2").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasText("Kotlin Android Contractor"))
        assertEquals(1, composeTestRule.onAllNodesWithText("Kotlin Android Contractor").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Staff Android Engineer").fetchSemanticsNodes().size)

        // Narrow further with Contract & $150k - $200k -> still matches Block
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasTestTag("job_discovery_filter_bar"))
        composeTestRule.onNodeWithTag("filter_salary_range_150k_200k").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("filter_jobtype_contract").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, composeTestRule.onAllNodesWithText("1 / 2").fetchSemanticsNodes().size)

        // Narrow to Internship -> shows filtered empty state & Reset Filters button
        composeTestRule.onNodeWithTag("filter_jobtype_internship").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasTestTag("skill_jobs_filtered_empty"))
        composeTestRule.onNodeWithTag("skill_jobs_filtered_empty").assertIsDisplayed()

        // Reset restores all jobs
        composeTestRule.onNodeWithTag("skill_jobs_reset_filters_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, composeTestRule.onAllNodesWithText("2 / 2").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("parsed_skill_jobs_lazy_column")
            .performScrollToNode(hasText("Staff Android Engineer"))
        assertEquals(1, composeTestRule.onAllNodesWithText("Staff Android Engineer").fetchSemanticsNodes().size)
    }

    @Test
    fun `resumeSkillGapSync identifies missing resume skills and recommends targeted bridge courses`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = ResumeRepository(context)
        val viewModel = ResumeViewModel(repository)

        val sampleResume = """
            Jordan Lee - Software Engineer
            Summary: Built data ingestion scripts using Python and SQL for internal analytics dashboards.
            Skills: Python, SQL, Git
        """.trimIndent()

        // Test ViewModel syncSkillGapsAndCoursesFromResume derives missing skills & course list
        viewModel.updateResumeText(sampleResume)
        viewModel.syncSkillGapsAndCoursesFromResume(
            resumeText = sampleResume,
            targetRole = "AI / ML Engineer"
        )
        val detectedGaps = viewModel.gapMissingSkills.value
        val suggestedCourses = viewModel.recommendedCourses.value

        assertTrue("Expected missing AI/ML skills to be detected from resume", detectedGaps.isNotEmpty())
        assertTrue(
            "Expected PyTorch, Transformers, or LLM gap for Python/SQL-only resume targeting AI/ML",
            detectedGaps.any {
                it.contains("PyTorch", true) || it.contains("LLM", true) || it.contains("RAG", true)
            }
        )
        assertTrue("Expected bridge courses to be populated", suggestedCourses.isNotEmpty())

        // Test repository course fetcher infers gaps from resumeText even when caller passes empty skillGaps
        val batch = runBlocking {
            repository.fetchCourseRecommendationsDetailed(
                targetRole = "Android Engineer",
                skillGaps = emptyList(),
                matchedSkills = listOf("Git"),
                experienceLevel = "Mid Level",
                resumeText = "Java developer building backend tools with SQL and Git."
            )
        }
        assertTrue(batch.courses.isNotEmpty())
    }

    @Test
    fun `groundedSalaryDashboardPromptAndParser include resume context recommended roles and grounding attribution`() {
        val prompt = ResumeRepository.buildGroundedSalaryDashboardPrompt(
            role = "Senior Android Engineer",
            experienceLevel = "Senior (6-8 yrs)",
            skills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "GraphQL"),
            recommendedRoles = listOf("Staff Android Engineer", "Mobile Architect"),
            resumeJobTitles = listOf("Android Lead", "Mobile Software Engineer"),
            resumeTextSnippet = "Led Jetpack Compose migration and offline-first Room architecture across 2M+ DAU.",
            location = "San Francisco, CA"
        )

        assertTrue(prompt.contains("Senior Android Engineer"))
        assertTrue(prompt.contains("Staff Android Engineer"))
        assertTrue(prompt.contains("Mobile Architect"))
        assertTrue(prompt.contains("Kotlin"))
        assertTrue(prompt.contains("San Francisco, CA"))
        assertTrue(prompt.contains("Google Search"))

        val wrappedGeminiOutput = """
            Here is the live grounded analysis:
            ```json
            {
              "currency": "USD",
              "minSalary": 162000,
              "percentile25Salary": 180000,
              "medianSalary": 205000,
              "percentile75Salary": 232000,
              "maxSalary": 258000,
              "demandLevel": "Very High Demand",
              "yoyTrendPercent": "+6.4% YoY",
              "resumeSkillFitScore": 91,
              "topPayingSkills": ["Jetpack Compose", "Kotlin Multiplatform", "Modularization"],
              "salaryBoostPotential": "+$24k by adding Kotlin Multiplatform & CI/CD benchmarks",
              "marketInsight": "San Francisco senior Android pay remains resilient driven by Compose & AI integrations.",
              "marketTrendDrivers": [
                "Live market demand for Jetpack Compose & on-device AI SDKs",
                "Bay Area senior mobile bands expanded +6.4% YoY"
              ],
              "roleBenchmarks": [
                {
                  "roleTitle": "Senior Android Engineer",
                  "matchScore": 91,
                  "minSalary": 162000,
                  "medianSalary": 205000,
                  "maxSalary": 258000,
                  "yoyTrendPercent": "+6.4% YoY",
                  "demandLevel": "Very High Demand",
                  "matchedSkills": ["Kotlin", "Jetpack Compose"],
                  "premiumSkillsToAdd": ["KMP"],
                  "compensationSummary": "Strong alignment with core Android UI & architecture stack."
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = ResumeRepository.parseGroundedSalaryDashboardResponse(
            rawText = wrappedGeminiOutput,
            role = "Senior Android Engineer",
            experienceLevel = "Senior (6-8 yrs)",
            skills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "GraphQL"),
            recommendedRoles = listOf("Staff Android Engineer", "Mobile Architect"),
            resumeTextSnippet = "Led Jetpack Compose migration",
            resumeJobTitles = listOf("Android Lead"),
            location = "San Francisco, CA",
            webSearchQueries = listOf("Senior Android Engineer salary San Francisco 2026"),
            groundingSources = listOf(
                GroundingSource(
                    title = "Levels.fyi Android Compensation",
                    uri = "https://www.levels.fyi/t/software-engineer/focus/mobile",
                    domain = "levels.fyi"
                )
            ),
            searchEntryPointHtml = ""
        )

        assertEquals("gemini-4-hydrogen", parsed.modelUsed)
        assertTrue(parsed.minSalary <= parsed.percentile25Salary)
        assertTrue(parsed.percentile25Salary <= parsed.medianSalary)
        assertTrue(parsed.medianSalary <= parsed.percentile75Salary)
        assertTrue(parsed.percentile75Salary <= parsed.maxSalary)
        assertEquals(91, parsed.resumeSkillFitScore)
        assertTrue(parsed.roleBenchmarks.any { it.roleTitle == "Senior Android Engineer" })
        assertTrue(parsed.roleBenchmarks.any { it.roleTitle == "Staff Android Engineer" })
        assertEquals(listOf("Senior Android Engineer salary San Francisco 2026"), parsed.webSearchQueries)
        assertEquals(1, parsed.groundingSources.size)
        assertEquals("levels.fyi", parsed.groundingSources.first().domain)
    }

    @Test
    fun `roleResumeAnalyzerEngine recommends adjacent roles and computes per role salary benchmarks`() {
        val resume = """
            Alex Rivera - Senior Backend Engineer
            Skills: Go, Kubernetes, Terraform, PostgreSQL, gRPC, AWS
        """.trimIndent()
        val adjacentRoles = RoleResumeAnalyzerEngine.recommendAdjacentRolesForResume(
            resumeText = resume,
            targetRole = "Senior Backend Engineer",
            resumeJobTitles = listOf("Platform Infrastructure Engineer"),
            explicitSkills = listOf("Go", "Kubernetes", "Terraform", "AWS")
        )

        assertTrue(adjacentRoles.isNotEmpty())
        assertTrue(adjacentRoles.first().equals("Senior Backend Engineer", ignoreCase = true))
        assertTrue(adjacentRoles.any { it.contains("Platform", ignoreCase = true) })

        val comparisons = RoleResumeAnalyzerEngine.buildRoleSalaryComparisons(
            role = "Senior Backend Engineer",
            experienceLevel = "Senior (6-8 yrs)",
            skills = listOf("Go", "Kubernetes", "Terraform", "AWS"),
            recommendedRoles = adjacentRoles,
            resumeText = resume,
            resumeJobTitles = listOf("Platform Infrastructure Engineer"),
            location = "Seattle, WA"
        )

        assertTrue(comparisons.size >= 2)
        comparisons.forEach { item ->
            assertTrue(item.minSalary in 30_000..item.medianSalary)
            assertTrue(item.medianSalary <= item.maxSalary)
            assertTrue(item.matchScore in 40..99)
            assertTrue(item.matchedSkills.isNotEmpty())
        }
    }

    @Test
    fun `salaryDashboardScreenContent renders role comparisons chart grounding sources and handles role selection`() {
        val sampleEstimate = SalaryEstimation(
            currency = "USD",
            minSalary = 152000,
            percentile25Salary = 170000,
            medianSalary = 194000,
            percentile75Salary = 218000,
            maxSalary = 245000,
            demandLevel = "Very High Demand",
            yoyTrendPercent = "+7.2% YoY",
            topPayingSkills = listOf("Kotlin", "Jetpack Compose", "AI SDKs"),
            salaryBoostPotential = "+$22k by adding Kotlin Multiplatform",
            marketInsight = "Strong compensation growth across senior mobile product teams.",
            marketTrendDrivers = listOf(
                "Compose adoption raised senior mobile medians by 7.2%",
                "On-device Gemini integration adds 12% offer premium"
            ),
            dataTimestampLabel = "2026 Search-Grounded Market Estimate",
            roleBenchmarks = listOf(
                RoleSalaryComparisonItem(
                    roleTitle = "Senior Android Engineer",
                    matchScore = 90,
                    minSalary = 152000,
                    medianSalary = 194000,
                    maxSalary = 245000,
                    yoyTrendPercent = "+7.2% YoY",
                    demandLevel = "Very High Demand",
                    matchedSkills = listOf("Kotlin", "Jetpack Compose"),
                    premiumSkillsToAdd = listOf("Kotlin Multiplatform"),
                    compensationSummary = "Strong resume alignment."
                ),
                RoleSalaryComparisonItem(
                    roleTitle = "Staff Mobile Architect",
                    matchScore = 78,
                    minSalary = 185000,
                    medianSalary = 228000,
                    maxSalary = 280000,
                    yoyTrendPercent = "+8.1% YoY",
                    demandLevel = "High Demand",
                    matchedSkills = listOf("Kotlin"),
                    premiumSkillsToAdd = listOf("Cross-Platform Architecture"),
                    compensationSummary = "High upside with architecture scope."
                )
            ),
            resumeSkillFitScore = 90,
            recommendedRolesAnalyzed = listOf("Senior Android Engineer", "Staff Mobile Architect"),
            webSearchQueries = listOf("Senior Android Engineer salary trends 2026"),
            groundingSources = listOf(
                GroundingSource(
                    title = "Bureau of Labor & Tech Salary Index",
                    uri = "https://example.org/salary-index",
                    domain = "example.org"
                )
            ),
            searchEntryPointHtml = "",
            modelUsed = "gemini-4-hydrogen"
        )

        var selectedRole by mutableStateOf("Senior Android Engineer")
        var clickedAnalyzeCount = 0

        composeTestRule.setContent {
            MaterialTheme {
                SalaryDashboardScreenContent(
                    estimate = sampleEstimate,
                    sourceBadge = "Gemini 4 Hydrogen • Search Grounded • Seattle, WA",
                    evaluatedRole = selectedRole,
                    evaluatedExperience = "Senior (6-8 yrs)",
                    evaluatedLocation = "Seattle, WA",
                    resumeJobTitles = listOf("Lead Android Developer"),
                    recommendedRoles = listOf("Senior Android Engineer", "Staff Mobile Architect"),
                    skills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
                    onRunGroundedAnalysis = { nextRole ->
                        selectedRole = nextRole
                        clickedAnalyzeCount++
                    },
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("salary_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_dashboard_role_chip_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Staff Mobile Architect", selectedRole)
        assertEquals(1, clickedAnalyzeCount)

        composeTestRule.onNodeWithTag("salary_result_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_resume_fit_badge").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("salary_role_comparison_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_role_comparison_chart").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_role_comparison_item_0").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("salary_trend_chart_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("salary_grounding_sources_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_grounding_query_chip_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_grounding_source_chip_0").performScrollTo().assertIsDisplayed()
    }
}




