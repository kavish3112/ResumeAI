package com.example

import android.content.Context
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
import com.example.ui.components.VoiceToTextNotes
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
import com.example.ui.screens.AudioMockInterviewScreenContent
import com.example.ui.screens.RecommendedSkillsScreenContent
import com.example.ui.screens.SkillMatchedJobsContent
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
@Config(sdk = [34])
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
}

