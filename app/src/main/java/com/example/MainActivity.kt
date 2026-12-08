package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.AppThemeMode
import com.example.data.local.ThemePreferences
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.ResumeRepository
import com.example.ui.ResumeUiState
import com.example.ui.ResumeViewModel
import com.example.ui.components.InterviewPermissionDialog
import com.example.ui.components.areInterviewPermissionsGranted
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.AudioMockInterviewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LinkedInSyncSummaryScreen
import com.example.ui.screens.MockInterviewScreen
import com.example.ui.screens.RecommendedSkillsScreen
import com.example.ui.screens.ResumeCameraPreviewScreen
import com.example.ui.screens.ResumeHistoryScreen
import com.example.ui.screens.SalaryDashboardScreen
import com.example.ui.screens.ScoreDashboardScreen
import com.example.ui.screens.SkillBenchmarkScreen
import com.example.ui.screens.SkillGapVisualizationScreen
import com.example.ui.screens.SkillMatchedJobsScreen
import com.example.ui.theme.ResumeAiTheme
import com.example.util.configureAppCheck
import kotlinx.coroutines.launch
import java.io.File

sealed interface AppScreen {
    data object Home : AppScreen
    data class AnalysisResult(val result: ResumeAnalysisResult) : AppScreen
    data class MockInterview(val resumeText: String, val targetRole: String) : AppScreen
    data class AudioMockInterview(val resumeText: String, val targetRole: String) : AppScreen
    data object History : AppScreen
    data object LinkedInSyncSummary : AppScreen
    data object SkillBenchmark : AppScreen
    data object SkillGapVisualization : AppScreen
    data object CameraScanner : AppScreen
    data object SkillMatchedJobs : AppScreen
    data object RecommendedSkills : AppScreen
    data object ScoreDashboard : AppScreen
    data object SalaryDashboard : AppScreen
}

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        ResumeRepository(applicationContext)
    }

    private val viewModel: ResumeViewModel by viewModels {
        ResumeViewModel.Factory(repository)
    }

    private val themePreferences by lazy {
        ThemePreferences(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check initialization with launch intent for Firebase AI Logic
        configureAppCheck(this, intent)

        // Handle LinkedIn OAuth 2.0 callback URI if launched via cold deep-link
        viewModel.handleLinkedInOAuthCallback(this, intent?.data)

        enableEdgeToEdge()

        setContent {
            val themeMode by themePreferences.themeModeFlow.collectAsState(initial = AppThemeMode.SYSTEM)
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            val coroutineScope = rememberCoroutineScope()

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            ResumeAiTheme(
                darkTheme = isDarkTheme,
                onToggleTheme = {
                    coroutineScope.launch {
                        themePreferences.toggleDarkMode(isDarkTheme)
                    }
                }
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ResumeAppNavigation(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleLinkedInOAuthCallback(this, intent.data)
    }
}

@Composable
fun ResumeAppNavigation(viewModel: ResumeViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val scheduledInterviews by viewModel.scheduledInterviews.collectAsState()
    val voiceNotes by viewModel.voiceNotes.collectAsState()
    val interviewHistory by viewModel.interviewHistory.collectAsState()
    val interviewFlashcards by viewModel.interviewFlashcards.collectAsState()
    val isFlashcardsLoading by viewModel.isFlashcardsLoading.collectAsState()
    val prepChecklist by viewModel.prepChecklist.collectAsState()
    val isChecklistLoading by viewModel.isChecklistLoading.collectAsState()
    val linkedInAuthState by viewModel.linkedInAuthState.collectAsState()
    val linkedInSyncedProfile by viewModel.linkedInSyncedProfile.collectAsState()
    val linkedInSelection by viewModel.linkedInImportSelection.collectAsState()
    val isLinkedInSyncing by viewModel.isLinkedInSyncing.collectAsState()
    val shouldOpenLinkedInSync by viewModel.shouldOpenLinkedInSyncSummary.collectAsState()
    val videoEvaluationState by viewModel.videoEvaluationState.collectAsState()
    val videoEvaluationHistory by viewModel.videoEvaluationHistory.collectAsState()
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }

    // Runtime Permission Handler State before initiating MockInterviewScreen
    var showPermissionDialog by remember { mutableStateOf(false) }
    var pendingInterviewCandidateText by remember { mutableStateOf("") }
    var pendingInterviewRole by remember { mutableStateOf("") }

    val launchInterviewWithPermissions: (String, String) -> Unit = { text, role ->
        pendingInterviewCandidateText = text
        pendingInterviewRole = role
        if (areInterviewPermissionsGranted(context)) {
            currentScreen = AppScreen.MockInterview(text, role)
        } else {
            showPermissionDialog = true
        }
    }

    // Permission Dialog before initiating Mock Interview Screen
    if (showPermissionDialog) {
        InterviewPermissionDialog(
            onPermissionsResult = { cameraGranted, audioGranted ->
                showPermissionDialog = false
                val resumeText = pendingInterviewCandidateText.ifBlank {
                    viewModel.resumeInputText.value.ifBlank {
                        "Experienced Senior Software Engineer with expertise in Kotlin, Java, Distributed Systems, Microservices, and Cloud Architecture."
                    }
                }
                val role = pendingInterviewRole.ifBlank {
                    viewModel.targetRoleInput.value.ifBlank { "Senior Software Engineer" }
                }
                currentScreen = AppScreen.MockInterview(
                    resumeText = resumeText,
                    targetRole = role
                )
            },
            onDismiss = {
                showPermissionDialog = false
            }
        )
    }

    // When OAuth callback resumes the activity, navigate directly to Sync Summary
    LaunchedEffect(shouldOpenLinkedInSync) {
        if (shouldOpenLinkedInSync) {
            currentScreen = AppScreen.LinkedInSyncSummary
            viewModel.consumeLinkedInSyncNavigation()
        }
    }

    // When viewModel.uiState transitions to Success, automatically navigate to AnalysisResult
    LaunchedEffect(uiState) {
        val state = uiState
        if (state is ResumeUiState.Success) {
            currentScreen = AppScreen.AnalysisResult(state.result)
        }
    }

    when (val screen = currentScreen) {
        is AppScreen.Home -> {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToResult = { res ->
                    currentScreen = AppScreen.AnalysisResult(res)
                },
                onNavigateToHistory = {
                    currentScreen = AppScreen.History
                },
                onNavigateToInterview = {
                    val candidateText = viewModel.resumeInputText.value.trim().ifBlank {
                        "Experienced Senior Software Engineer with expertise in Kotlin, Java, Distributed Systems, Microservices, and Cloud Architecture."
                    }
                    val role = viewModel.targetRoleInput.value.trim().ifBlank { "Senior Software Engineer" }
                    launchInterviewWithPermissions(candidateText, role)
                },
                onNavigateToLinkedInSync = {
                    currentScreen = AppScreen.LinkedInSyncSummary
                },
                onNavigateToSkillBenchmark = {
                    currentScreen = AppScreen.SkillBenchmark
                },
                onNavigateToCameraScanner = {
                    currentScreen = AppScreen.CameraScanner
                },
                onNavigateToAudioInterview = {
                    val candidateText = viewModel.resumeInputText.value.trim().ifBlank {
                        "Experienced Senior Software Engineer with expertise in Kotlin, Distributed Systems, and Cloud Architecture."
                    }
                    val role = viewModel.targetRoleInput.value.trim().ifBlank { "Senior Software Engineer" }
                    currentScreen = AppScreen.AudioMockInterview(candidateText, role)
                },
                onNavigateToMatchedJobs = {
                    currentScreen = AppScreen.SkillMatchedJobs
                },
                onNavigateToRecommendedSkills = {
                    currentScreen = AppScreen.RecommendedSkills
                },
                onNavigateToSkillVisualization = {
                    currentScreen = AppScreen.SkillGapVisualization
                },
                onNavigateToScoreDashboard = {
                    currentScreen = AppScreen.ScoreDashboard
                },
                onNavigateToSalaryDashboard = {
                    currentScreen = AppScreen.SalaryDashboard
                }
            )
        }

        is AppScreen.AnalysisResult -> {
            AnalysisResultScreen(
                result = screen.result,
                viewModel = viewModel,
                onBack = {
                    viewModel.resetToInput()
                    currentScreen = AppScreen.Home
                },
                onStartMockInterview = { text, role ->
                    launchInterviewWithPermissions(
                        text.ifBlank { screen.result.rawResumeText },
                        role.ifBlank { screen.result.targetRole }
                    )
                },
                onStartAudioInterview = { text, role ->
                    currentScreen = AppScreen.AudioMockInterview(
                        resumeText = text.ifBlank { screen.result.rawResumeText },
                        targetRole = role.ifBlank { screen.result.targetRole }
                    )
                },
                onViewHistory = {
                    currentScreen = AppScreen.History
                },
                onOpenLinkedInSync = {
                    currentScreen = AppScreen.LinkedInSyncSummary
                },
                onOpenSkillBenchmark = {
                    currentScreen = AppScreen.SkillBenchmark
                },
                onOpenRecommendedSkills = {
                    currentScreen = AppScreen.RecommendedSkills
                },
                onOpenSkillVisualization = {
                    currentScreen = AppScreen.SkillGapVisualization
                },
                onOpenMatchedJobs = {
                    currentScreen = AppScreen.SkillMatchedJobs
                },
                onOpenScoreDashboard = {
                    currentScreen = AppScreen.ScoreDashboard
                },
                onOpenSalaryDashboard = {
                    currentScreen = AppScreen.SalaryDashboard
                }
            )
        }

        is AppScreen.MockInterview -> {
            MockInterviewScreen(
                repository = viewModel.repository,
                resumeText = screen.resumeText,
                initialTargetRole = screen.targetRole,
                scheduledInterviews = scheduledInterviews,
                onScheduleInterview = { session ->
                    viewModel.scheduleMockInterview(context, session)
                },
                onMarkAddedToCalendar = { session ->
                    viewModel.markInterviewAddedToCalendar(session)
                },
                onDeleteScheduledInterview = { id ->
                    viewModel.deleteScheduledInterview(context, id)
                },
                voiceNotes = voiceNotes,
                onSaveVoiceNote = { title, content, category, duration ->
                    viewModel.saveVoiceNote(title, content, category, duration)
                },
                onDeleteVoiceNote = { id ->
                    viewModel.deleteVoiceNote(id)
                },
                interviewHistory = interviewHistory,
                onInterviewEvaluated = { role, report, count ->
                    viewModel.recordCompletedMockInterview(role, report, count)
                },
                flashcards = interviewFlashcards,
                isFlashcardsLoading = isFlashcardsLoading,
                onGenerateFlashcards = { role ->
                    viewModel.refreshFlashcards(screen.resumeText, role)
                },
                onToggleFlashcardMastered = { id ->
                    viewModel.toggleFlashcardMastered(id)
                },
                prepChecklist = prepChecklist,
                isChecklistLoading = isChecklistLoading,
                onGenerateChecklist = { company, role ->
                    viewModel.refreshPrepChecklist(company, role)
                },
                onToggleChecklistItem = { id ->
                    viewModel.toggleChecklistItem(id)
                },
                videoEvaluationState = videoEvaluationState,
                videoEvaluationHistory = videoEvaluationHistory,
                onEvaluateVideo = { videoFile: File, question: String, role: String, durationSeconds: Int ->
                    viewModel.evaluateRecordedInterviewVideo(
                        videoFile = videoFile,
                        question = question,
                        targetRole = role,
                        resumeContext = screen.resumeText,
                        durationSeconds = durationSeconds
                    )
                },
                onResetVideoEvaluation = {
                    viewModel.resetVideoEvaluationState()
                },
                onBack = {
                    viewModel.resetVideoEvaluationState()
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                }
            )
        }

        is AppScreen.AudioMockInterview -> {
            AudioMockInterviewScreen(
                viewModel = viewModel,
                resumeText = screen.resumeText,
                initialTargetRole = screen.targetRole,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                }
            )
        }

        is AppScreen.History -> {
            ResumeHistoryScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                },
                onSelectAnalysis = { selectedResult ->
                    currentScreen = AppScreen.AnalysisResult(selectedResult)
                }
            )
        }

        is AppScreen.LinkedInSyncSummary -> {
            LinkedInSyncSummaryScreen(
                authState = linkedInAuthState,
                syncedProfile = linkedInSyncedProfile,
                selection = linkedInSelection,
                isSyncing = isLinkedInSyncing,
                onConnectOAuth = {
                    viewModel.beginLinkedInOAuth(context)
                },
                onDisconnectOAuth = {
                    viewModel.disconnectLinkedIn(context)
                },
                onParseProfileInput = { rawText ->
                    viewModel.parseLinkedInProfileExport(rawText)
                },
                onSelectExportUri = { uri ->
                    viewModel.readLinkedInExportUri(context, uri)
                },
                onSelectionChange = { updated ->
                    viewModel.updateLinkedInSelection(updated)
                },
                onImportSelected = { runAnalysisImmediately ->
                    val imported = viewModel.importLinkedInSummaryIntoResume(runAnalysisImmediately)
                    if (imported && !runAnalysisImmediately) {
                        viewModel.resetToInput()
                        currentScreen = AppScreen.Home
                    }
                },
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                }
            )
        }

        is AppScreen.SkillBenchmark -> {
            SkillBenchmarkScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                },
                onOpenVisualizationScreen = {
                    currentScreen = AppScreen.SkillGapVisualization
                }
            )
        }

        is AppScreen.SkillGapVisualization -> {
            SkillGapVisualizationScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                },
                onOpenRecommendedSkills = {
                    currentScreen = AppScreen.RecommendedSkills
                },
                onOpenBenchmarkScreen = {
                    currentScreen = AppScreen.SkillBenchmark
                }
            )
        }

        is AppScreen.CameraScanner -> {
            ResumeCameraPreviewScreen(
                onTextExtractedConfirmed = { extractedText ->
                    viewModel.ingestOcrResumeText(extractedText)
                    viewModel.resetToInput()
                    currentScreen = AppScreen.Home
                },
                onStructuredResumeConfirmed = { structuredParsed ->
                    viewModel.saveStructuredScanResult(structuredParsed)
                    viewModel.resetToInput()
                    currentScreen = AppScreen.Home
                },
                onBack = {
                    currentScreen = AppScreen.Home
                }
            )
        }

        is AppScreen.SkillMatchedJobs -> {
            SkillMatchedJobsScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                },
                onCompareSkillGap = {
                    currentScreen = AppScreen.SkillBenchmark
                }
            )
        }

        is AppScreen.RecommendedSkills -> {
            RecommendedSkillsScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                }
            )
        }

        is AppScreen.ScoreDashboard -> {
            ScoreDashboardScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                },
                onOpenImprovements = { result ->
                    viewModel.selectSavedAnalysis(result)
                    viewModel.setDetailTab(2)
                    currentScreen = AppScreen.AnalysisResult(result)
                },
                onOpenSkillGaps = {
                    currentScreen = AppScreen.SkillGapVisualization
                },
                onOpenFullAnalysis = { result ->
                    viewModel.selectSavedAnalysis(result)
                    viewModel.setDetailTab(0)
                    currentScreen = AppScreen.AnalysisResult(result)
                }
            )
        }

        is AppScreen.SalaryDashboard -> {
            SalaryDashboardScreen(
                viewModel = viewModel,
                onBack = {
                    val state = uiState
                    if (state is ResumeUiState.Success) {
                        currentScreen = AppScreen.AnalysisResult(state.result)
                    } else {
                        currentScreen = AppScreen.Home
                    }
                }
            )
        }
    }
}
