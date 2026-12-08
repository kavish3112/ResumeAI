package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.EvaluatedAnswer
import com.example.data.model.InterviewChecklistItem
import com.example.data.model.InterviewEvaluationReport
import com.example.data.model.InterviewFlashcard
import com.example.data.model.InterviewQuestion
import com.example.data.model.InterviewSessionRecord
import com.example.data.model.RecordedVideoClip
import com.example.data.model.ScheduledInterview
import com.example.data.model.VideoEvaluationUiState
import com.example.data.model.VideoInterviewFeedback
import com.example.data.model.VoiceNote
import com.example.data.repository.ResumeRepository
import com.example.ui.components.InterviewAnalytics
import com.example.ui.components.InterviewCalendarScheduler
import com.example.ui.components.InterviewFlashcardsCard
import com.example.ui.components.InterviewHistoryProgressChart
import com.example.ui.components.InterviewPrepChecklistCard
import com.example.ui.components.QuickInterviewTips
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VideoInterviewFeedbackSection
import com.example.ui.components.VideoStyleAndClarityResultCard
import com.example.ui.components.VoiceToTextNotes
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class InterviewStep {
    PREPARATION,
    IN_PROGRESS,
    EVALUATING,
    REPORT
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MockInterviewScreen(
    repository: ResumeRepository,
    resumeText: String,
    initialTargetRole: String,
    scheduledInterviews: List<ScheduledInterview> = emptyList(),
    onScheduleInterview: (ScheduledInterview) -> Unit = {},
    onMarkAddedToCalendar: (ScheduledInterview) -> Unit = {},
    onDeleteScheduledInterview: (String) -> Unit = {},
    voiceNotes: List<VoiceNote> = emptyList(),
    onSaveVoiceNote: (title: String, content: String, category: String, durationSeconds: Int) -> Unit = { _, _, _, _ -> },
    onDeleteVoiceNote: (String) -> Unit = {},
    interviewHistory: List<InterviewSessionRecord> = emptyList(),
    onInterviewEvaluated: (targetRole: String, report: InterviewEvaluationReport, questionCount: Int) -> Unit = { _, _, _ -> },
    flashcards: List<InterviewFlashcard> = emptyList(),
    isFlashcardsLoading: Boolean = false,
    onGenerateFlashcards: (targetRole: String) -> Unit = {},
    onToggleFlashcardMastered: (String) -> Unit = {},
    prepChecklist: List<InterviewChecklistItem> = emptyList(),
    isChecklistLoading: Boolean = false,
    onGenerateChecklist: (company: String, role: String) -> Unit = { _, _ -> },
    onToggleChecklistItem: (String) -> Unit = {},
    videoEvaluationState: VideoEvaluationUiState = VideoEvaluationUiState.Idle,
    videoEvaluationHistory: List<VideoInterviewFeedback> = emptyList(),
    onEvaluateVideo: (videoFile: File, question: String, targetRole: String, durationSeconds: Int) -> Unit = { _, _, _, _ -> },
    onResetVideoEvaluation: () -> Unit = {},
    initialStepForTest: InterviewStep = InterviewStep.PREPARATION,
    initialQuestionsForTest: List<InterviewQuestion> = emptyList(),
    initialVideoClipForTest: RecordedVideoClip? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var interviewStep by remember { mutableStateOf(initialStepForTest) }
    var targetRole by remember { mutableStateOf(initialTargetRole.ifBlank { "Senior Software Engineer" }) }

    // Interview Questions & State
    val questions = remember {
        mutableStateListOf<InterviewQuestion>().apply {
            if (initialQuestionsForTest.isNotEmpty()) addAll(initialQuestionsForTest)
        }
    }
    var currentQuestionIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isCameraEnabled by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var isMicMuted by remember { mutableStateOf(false) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    var candidateAnswerText by remember { mutableStateOf("") }
    var evaluationReport by remember { mutableStateOf<InterviewEvaluationReport?>(null) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var recordedVideoClip by remember { mutableStateOf<RecordedVideoClip?>(initialVideoClipForTest) }
    var isRecordingVideo by remember { mutableStateOf(false) }
    val sessionVideoFeedbacks = remember { mutableStateListOf<VideoInterviewFeedback>() }

    // Auto-populate answer transcript & capture session video feedback when Gemini succeeds
    LaunchedEffect(videoEvaluationState) {
        if (videoEvaluationState is VideoEvaluationUiState.Success) {
            val feedback = videoEvaluationState.feedback
            val transcript = feedback.transcriptSummary.trim()
            if (transcript.isNotBlank() && candidateAnswerText.isBlank()) {
                candidateAnswerText = transcript
            }
            val existingIdx = sessionVideoFeedbacks.indexOfFirst {
                it.evaluatedQuestion == feedback.evaluatedQuestion
            }
            if (existingIdx >= 0) {
                sessionVideoFeedbacks[existingIdx] = feedback
            } else {
                sessionVideoFeedbacks.add(feedback)
            }
        }
    }

    // Text To Speech
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
        tts = textToSpeech

        onDispose {
            try {
                textToSpeech.stop()
                textToSpeech.shutdown()
            } catch (e: Exception) {
                // Ignore cleanup errors
            }
        }
    }

    // Speech Recognizer Launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                candidateAnswerText = if (candidateAnswerText.isBlank()) spoken else "$candidateAnswerText $spoken"
            }
        }
    }

    // Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        isCameraEnabled = permissions[Manifest.permission.CAMERA] == true
        isMicMuted = permissions[Manifest.permission.RECORD_AUDIO] != true
        permissionRefreshTick++
    }

    fun speakCurrentQuestion(text: String) {
        tts?.let {
            it.stop()
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "interview_question")
            isTtsSpeaking = true
        }
    }

    fun startInterview() {
        coroutineScope.launch {
            interviewStep = InterviewStep.IN_PROGRESS
            currentQuestionIndex = 0
            candidateAnswerText = ""
            recordedVideoClip = null
            isRecordingVideo = false
            sessionVideoFeedbacks.clear()
            onResetVideoEvaluation()

            // Request Camera and Audio permissions
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )

            // Generate questions with Gemini
            val generated = repository.generateMockInterviewQuestions(resumeText, targetRole)
            questions.clear()
            questions.addAll(generated)

            if (questions.isNotEmpty()) {
                speakCurrentQuestion(questions[0].questionText)
            }
        }
    }

    fun finishInterview() {
        tts?.stop()
        isRecordingVideo = false
        interviewStep = InterviewStep.EVALUATING
        coroutineScope.launch {
            // Save current answer
            if (currentQuestionIndex in questions.indices && candidateAnswerText.isNotBlank()) {
                questions[currentQuestionIndex] = questions[currentQuestionIndex].copy(candidateAnswer = candidateAnswerText)
            }
            val report = repository.evaluateMockInterview(targetRole, questions)
            evaluationReport = report
            onInterviewEvaluated(targetRole, report, questions.size)
            interviewStep = InterviewStep.REPORT
        }
    }

    fun nextQuestion() {
        tts?.stop()
        if (currentQuestionIndex in questions.indices) {
            questions[currentQuestionIndex] = questions[currentQuestionIndex].copy(candidateAnswer = candidateAnswerText)
        }
        recordedVideoClip = null
        isRecordingVideo = false
        onResetVideoEvaluation()
        if (currentQuestionIndex < questions.size - 1) {
            currentQuestionIndex++
            candidateAnswerText = ""
            speakCurrentQuestion(questions[currentQuestionIndex].questionText)
        } else {
            finishInterview()
        }
    }

    BackHandler {
        if (interviewStep == InterviewStep.IN_PROGRESS) {
            tts?.stop()
            isRecordingVideo = false
            interviewStep = InterviewStep.PREPARATION
        } else {
            tts?.stop()
            onBack()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI Video Mock Interview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Target: $targetRole",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        tts?.stop()
                        onBack()
                    }) {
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
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
                when (interviewStep) {
                    InterviewStep.PREPARATION -> {
                        InterviewPreparationView(
                            repository = repository,
                            resumeText = resumeText,
                            targetRole = targetRole,
                            scheduledInterviews = scheduledInterviews,
                            onScheduleInterview = onScheduleInterview,
                            onMarkAddedToCalendar = onMarkAddedToCalendar,
                            onDeleteScheduledInterview = onDeleteScheduledInterview,
                            voiceNotes = voiceNotes,
                            onSaveVoiceNote = onSaveVoiceNote,
                            onDeleteVoiceNote = onDeleteVoiceNote,
                            interviewHistory = interviewHistory,
                            videoEvaluationHistory = videoEvaluationHistory,
                            flashcards = flashcards,
                            isFlashcardsLoading = isFlashcardsLoading,
                            onGenerateFlashcards = onGenerateFlashcards,
                            onToggleFlashcardMastered = onToggleFlashcardMastered,
                            prepChecklist = prepChecklist,
                            isChecklistLoading = isChecklistLoading,
                            onGenerateChecklist = onGenerateChecklist,
                            onToggleChecklistItem = onToggleChecklistItem,
                            onRoleChange = { targetRole = it },
                            onStart = { startInterview() }
                        )
                    }

                    InterviewStep.IN_PROGRESS -> {
                        if (questions.isNotEmpty() && currentQuestionIndex in questions.indices) {
                            val currentQ = questions[currentQuestionIndex]
                            InterviewLiveSessionView(
                                currentQuestion = currentQ,
                                questionNumber = currentQuestionIndex + 1,
                                totalQuestions = questions.size,
                                isPaused = isPaused,
                                isCameraEnabled = isCameraEnabled,
                                useFrontCamera = useFrontCamera,
                                isMicMuted = isMicMuted,
                                permissionRefreshTick = permissionRefreshTick,
                                candidateAnswerText = candidateAnswerText,
                                recordedVideoClip = recordedVideoClip,
                                isRecordingVideo = isRecordingVideo,
                                videoEvaluationState = videoEvaluationState,
                                onRecordingStateChange = { recording -> isRecordingVideo = recording },
                                onVideoClipCaptured = { clip -> recordedVideoClip = clip },
                                onAnalyzeRecordedVideo = { clip ->
                                    onEvaluateVideo(
                                        File(clip.filePath),
                                        currentQ.questionText,
                                        targetRole,
                                        clip.durationSeconds
                                    )
                                },
                                onDiscardVideoClip = {
                                    recordedVideoClip = null
                                    onResetVideoEvaluation()
                                },
                                onRequestCameraAndMicPermissions = {
                                    permissionLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                },
                                onAnswerTextChange = { candidateAnswerText = it },
                                onToggleCamera = { isCameraEnabled = !isCameraEnabled },
                                onSwitchCameraLens = { useFrontCamera = !useFrontCamera },
                                onToggleMic = { isMicMuted = !isMicMuted },
                                onTogglePause = {
                                    isPaused = !isPaused
                                    if (isPaused) tts?.stop() else speakCurrentQuestion(currentQ.questionText)
                                },
                                onReplayQuestion = { speakCurrentQuestion(currentQ.questionText) },
                                onStartVoiceInput = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your answer clearly...")
                                        }
                                        speechLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Voice input unavailable on this device. Please use text box.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onNext = { nextQuestion() },
                                onEndInterview = { finishInterview() }
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    InterviewStep.EVALUATING -> {
                        InterviewEvaluatingView()
                    }

                    InterviewStep.REPORT -> {
                        evaluationReport?.let { report ->
                            InterviewReportView(
                                report = report,
                                questions = questions,
                                interviewHistory = interviewHistory,
                                sessionVideoFeedbacks = sessionVideoFeedbacks,
                                targetRole = targetRole,
                                onRestart = { startInterview() },
                                onFinish = onBack
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterviewPreparationView(
    repository: ResumeRepository,
    resumeText: String,
    targetRole: String,
    scheduledInterviews: List<ScheduledInterview>,
    onScheduleInterview: (ScheduledInterview) -> Unit,
    onMarkAddedToCalendar: (ScheduledInterview) -> Unit,
    onDeleteScheduledInterview: (String) -> Unit,
    voiceNotes: List<VoiceNote>,
    onSaveVoiceNote: (title: String, content: String, category: String, durationSeconds: Int) -> Unit,
    onDeleteVoiceNote: (String) -> Unit,
    interviewHistory: List<InterviewSessionRecord>,
    videoEvaluationHistory: List<VideoInterviewFeedback> = emptyList(),
    flashcards: List<InterviewFlashcard>,
    isFlashcardsLoading: Boolean,
    onGenerateFlashcards: (String) -> Unit,
    onToggleFlashcardMastered: (String) -> Unit,
    prepChecklist: List<InterviewChecklistItem>,
    isChecklistLoading: Boolean,
    onGenerateChecklist: (company: String, role: String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(90.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "AI Video Mock Interview",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Simulates a real-time company interview with an animated AI interviewer, dynamic vocal speech, and comprehensive evaluation.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Role input
        OutlinedTextField(
            value = targetRole,
            onValueChange = onRoleChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("interview_role_input"),
            label = { Text("Target Job Role for Interview") },
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Process guide card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "5-Phase Interview Structure:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                InterviewPhaseItem("1. Introduction", "Career background & motivation")
                InterviewPhaseItem("2. Core Competencies", "Deep dive into your technical stack")
                InterviewPhaseItem("3. Project Experience", "Architecture trade-offs & execution")
                InterviewPhaseItem("4. Problem Solving", "Real-world production triage challenge")
                InterviewPhaseItem("5. Behavioral & HR", "Collaboration, conflict resolution & growth")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Pre-Interview Tips sourced from Gemini API
        QuickInterviewTips(
            repository = repository,
            targetRole = targetRole,
            resumeText = resumeText
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Calendar Integration & Push Notification Reminders
        InterviewCalendarScheduler(
            targetRole = targetRole,
            savedSessions = scheduledInterviews,
            onScheduleSession = onScheduleInterview,
            onMarkAddedToCalendar = onMarkAddedToCalendar,
            onDeleteSession = onDeleteScheduledInterview,
            onStartSessionNow = { selectedRole ->
                onRoleChange(selectedRole)
                onStart()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Voice-to-Text Interview Prep Notes
        VoiceToTextNotes(
            notes = voiceNotes,
            defaultTitleHint = targetRole.takeIf { it.isNotBlank() }?.let { "$it Prep Note" } ?: "",
            onSaveNote = onSaveVoiceNote,
            onDeleteNote = onDeleteVoiceNote
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Interview Flashcards
        InterviewFlashcardsCard(
            flashcards = flashcards,
            isLoading = isFlashcardsLoading,
            onGenerate = { onGenerateFlashcards(targetRole) },
            onToggleMastered = onToggleFlashcardMastered
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Role & Company Interview Prep Checklist
        InterviewPrepChecklistCard(
            items = prepChecklist,
            isLoading = isChecklistLoading,
            defaultRole = targetRole,
            onGenerate = onGenerateChecklist,
            onToggleItem = onToggleChecklistItem
        )

        if (interviewHistory.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            InterviewHistoryProgressChart(sessions = interviewHistory)
        }

        if (videoEvaluationHistory.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            RecentVideoCoachingCard(
                feedback = videoEvaluationHistory.first(),
                totalClipsEvaluated = videoEvaluationHistory.size
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("start_interview_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Mock Interview", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InterviewPhaseItem(title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = ScoreGreen,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        Text(text = " • $desc", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun InterviewLiveSessionView(
    currentQuestion: InterviewQuestion,
    questionNumber: Int,
    totalQuestions: Int,
    isPaused: Boolean,
    isCameraEnabled: Boolean,
    useFrontCamera: Boolean,
    isMicMuted: Boolean,
    permissionRefreshTick: Int,
    candidateAnswerText: String,
    recordedVideoClip: RecordedVideoClip?,
    isRecordingVideo: Boolean,
    videoEvaluationState: VideoEvaluationUiState,
    onRecordingStateChange: (Boolean) -> Unit,
    onVideoClipCaptured: (RecordedVideoClip) -> Unit,
    onAnalyzeRecordedVideo: (RecordedVideoClip) -> Unit,
    onDiscardVideoClip: () -> Unit,
    onRequestCameraAndMicPermissions: () -> Unit,
    onAnswerTextChange: (String) -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCameraLens: () -> Unit,
    onToggleMic: () -> Unit,
    onTogglePause: () -> Unit,
    onReplayQuestion: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onNext: () -> Unit,
    onEndInterview: () -> Unit
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_anim")
    val avatarPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_anim"
    )

    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val hasCamPermission = remember(context, isCameraEnabled, permissionRefreshTick) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(isRecordingVideo) {
        if (isRecordingVideo) {
            elapsedSec = 0
            while (true) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                activeRecording?.stop()
                activeRecording = null
                boundCameraProvider?.unbindAll()
            } catch (_: Throwable) {
                // Ignore stop errors on dispose
            }
        }
    }

    fun toggleVideoRecording() {
        val currentActive = activeRecording
        if (currentActive != null) {
            currentActive.stop()
            activeRecording = null
            onRecordingStateChange(false)
            return
        }

        if (!hasCamPermission) {
            onRequestCameraAndMicPermissions()
            return
        }

        val videoCapture = videoCaptureUseCase
        if (!isCameraEnabled || videoCapture == null) {
            Toast.makeText(
                context,
                "Enable your camera to record a video answer.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val dir = File(context.cacheDir, "interview_videos").apply { mkdirs() }
        val outputFile = File(dir, "interview_q${questionNumber}_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(outputFile).build()
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        var pendingRecording = videoCapture.output.prepareRecording(context, outputOptions)
        if (hasAudioPerm && !isMicMuted) {
            pendingRecording = pendingRecording.withAudioEnabled()
        }

        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    onRecordingStateChange(true)
                }

                is VideoRecordEvent.Finalize -> {
                    onRecordingStateChange(false)
                    activeRecording = null
                    if (event.hasError()) {
                        Toast.makeText(
                            context,
                            "Video recording failed (code ${event.error}).",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (outputFile.exists() && outputFile.length() > 0L) {
                        val recordedSeconds = (event.recordingStats.recordedDurationNanos / 1_000_000_000L)
                            .toInt()
                            .coerceAtLeast(elapsedSec.coerceAtLeast(1))
                        onVideoClipCaptured(
                            RecordedVideoClip(
                                filePath = outputFile.absolutePath,
                                fileSizeBytes = outputFile.length(),
                                mimeType = "video/mp4",
                                durationSeconds = recordedSeconds
                            )
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        // Top status & progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Question $questionNumber of $totalQuestions • ${currentQuestion.category}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onReplayQuestion, modifier = Modifier.size(48.dp)) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Replay question", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (isPaused) "Resume interview" else "Pause interview",
                        tint = if (isPaused) ScoreGreen else ScoreAmber
                    )
                }
                IconButton(onClick = onEndInterview, modifier = Modifier.size(48.dp)) {
                    Icon(imageVector = Icons.Default.CallEnd, contentDescription = "End interview", tint = ScoreRose)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { questionNumber / totalQuestions.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Video Call Split Screen (AI Interviewer & Candidate)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // AI Interviewer Video Box
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Animated AI Avatar
                        Box(
                            modifier = Modifier
                                .size((68 * (if (!isPaused) avatarPulse else 1f)).dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            SalaryPurple
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "AI Interviewer",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "AI Recruiter",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPaused) "Interview Paused" else "Speaking Question...",
                            color = if (isPaused) ScoreAmber else ScoreGreen,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Candidate Video Box
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCameraEnabled) {
                        val lifecycleOwner = LocalLifecycleOwner.current
                        var cameraHardwareReady by remember(useFrontCamera, permissionRefreshTick) { mutableStateOf(true) }

                        if (hasCamPermission && cameraHardwareReady) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                androidx.compose.runtime.key(useFrontCamera) {
                                    AndroidView(
                                        factory = { ctx ->
                                            val previewView = PreviewView(ctx)
                                            try {
                                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                                cameraProviderFuture.addListener({
                                                    try {
                                                        val cameraProvider = cameraProviderFuture.get()
                                                        boundCameraProvider = cameraProvider
                                                        val preview = Preview.Builder().build().also {
                                                            it.surfaceProvider = previewView.surfaceProvider
                                                        }
                                                        val qualitySelector = QualitySelector.from(
                                                            Quality.SD,
                                                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                                                        )
                                                        val recorder = Recorder.Builder()
                                                            .setQualitySelector(qualitySelector)
                                                            .build()
                                                        val videoCapture = VideoCapture.withOutput(recorder)
                                                        videoCaptureUseCase = videoCapture

                                                        val preferred = if (useFrontCamera) {
                                                            CameraSelector.DEFAULT_FRONT_CAMERA
                                                        } else {
                                                            CameraSelector.DEFAULT_BACK_CAMERA
                                                        }
                                                        val selector = if (cameraProvider.hasCamera(preferred)) {
                                                            preferred
                                                        } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                                                            CameraSelector.DEFAULT_FRONT_CAMERA
                                                        } else {
                                                            CameraSelector.DEFAULT_BACK_CAMERA
                                                        }
                                                        cameraProvider.unbindAll()
                                                        cameraProvider.bindToLifecycle(
                                                            lifecycleOwner,
                                                            selector,
                                                            preview,
                                                            videoCapture
                                                        )
                                                    } catch (_: Throwable) {
                                                        cameraHardwareReady = false
                                                    }
                                                }, ContextCompat.getMainExecutor(ctx))
                                            } catch (_: Throwable) {
                                                cameraHardwareReady = false
                                            }
                                            previewView
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("candidate_camerax_preview")
                                    )
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .testTag("video_recording_timer_badge")
                                ) {
                                    val mins = elapsedSec / 60
                                    val secs = elapsedSec % 60
                                    Text(
                                        text = if (isRecordingVideo) {
                                            String.format(Locale.US, "REC %02d:%02d", mins, secs)
                                        } else if (useFrontCamera) {
                                            "FRONT CAM"
                                        } else {
                                            "REAR CAM"
                                        },
                                        color = if (isRecordingVideo) ScoreRose else ScoreGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else if (!hasCamPermission) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Camera permission needed",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Camera Needed",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FilledTonalButton(
                                    onClick = onRequestCameraAndMicPermissions,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("interview_grant_camera_button")
                                ) {
                                    Text("Enable Cam", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    modifier = Modifier.size(64.dp),
                                    shape = CircleShape,
                                    color = Color(0xFF334155)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "You",
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "You (Camera Ready)",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.VideocamOff,
                                contentDescription = "Camera Off",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Camera Disabled", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                        }
                    }

                    // Camera, Flip & Mic toggles in corner (48dp touch targets)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (hasCamPermission && isCameraEnabled && !isRecordingVideo) {
                            IconButton(
                                onClick = onSwitchCameraLens,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("interview_switch_camera_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cameraswitch,
                                        contentDescription = "Switch front or rear camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onToggleCamera,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("interview_toggle_camera_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isCameraEnabled) Color.Black.copy(alpha = 0.6f) else ScoreRose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                    contentDescription = if (isCameraEnabled) "Disable camera" else "Enable camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleMic,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("interview_toggle_mic_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (!isMicMuted) Color.Black.copy(alpha = 0.6f) else ScoreRose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (!isMicMuted) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = if (!isMicMuted) "Mute microphone" else "Unmute microphone",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Subtitles / Question Display Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Spoken Question",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LIVE QUESTION SUBTITLES:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = currentQuestion.questionText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Front-Camera Video Response Recorder Control Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { toggleVideoRecording() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("video_record_toggle_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecordingVideo) ScoreRose else SalaryPurple
                )
            ) {
                Icon(
                    imageVector = if (isRecordingVideo) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                    contentDescription = if (isRecordingVideo) "Stop Video Recording" else "Record Video Answer",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRecordingVideo) {
                        String.format(Locale.US, "Stop Video (%02d:%02d)", elapsedSec / 60, elapsedSec % 60)
                    } else {
                        "Record Front-Cam Video Answer"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Recorded Video Clip & Gemini Style & Clarity Feedback Panel
        VideoInterviewFeedbackSection(
            recordedClip = recordedVideoClip,
            evaluationState = videoEvaluationState,
            isRecording = isRecordingVideo,
            onAnalyzeClip = {
                recordedVideoClip?.let(onAnalyzeRecordedVideo)
            },
            onDiscardOrRerecord = onDiscardVideoClip
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Candidate Answer Area
        Text(
            text = "Your Answer (Video Transcript, Voice, or Text):",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = candidateAnswerText,
            onValueChange = onAnswerTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp, max = 180.dp)
                .testTag("candidate_answer_input"),
            placeholder = { Text("Record a front-camera video response, speak using mic, or type your response...") },
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons Row: Mic Speech + Next Question
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onStartVoiceInput,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("voice_input_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Mic, contentDescription = "Speak", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Speak Answer", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("submit_answer_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (questionNumber == totalQuestions) "Submit & Evaluate" else "Next Question",
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun InterviewEvaluatingView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(56.dp),
                strokeWidth = 4.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Evaluating Your Interview...",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "AI is analyzing technical depth, answer structure, communication clarity, and generating model answers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InterviewReportView(
    report: InterviewEvaluationReport,
    questions: List<InterviewQuestion> = emptyList(),
    interviewHistory: List<InterviewSessionRecord> = emptyList(),
    sessionVideoFeedbacks: List<VideoInterviewFeedback> = emptyList(),
    targetRole: String,
    onRestart: () -> Unit,
    onFinish: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("interview_report_lazy_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall Score Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "OVERALL INTERVIEW PERFORMANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${report.overallScore}/100",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (report.overallScore >= 80) ScoreGreen else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Mock Interview for $targetRole",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3 Dimension Pillars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        ScorePillar("Technical", "${report.technicalKnowledgeScore}%", ScoreGreen)
                        ScorePillar("Clarity", "${report.communicationClarityScore}%", MaterialTheme.colorScheme.primary)
                        ScorePillar("Problem Solving", "${report.problemSolvingScore}%", SalaryPurple)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Delivery Observation
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Communication Indicators: ${report.confidenceIndicators}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Interview Performance Analytics (Response Speed, Keywords, Confidence Timeline & Radar)
        item {
            InterviewAnalytics(
                report = report,
                questions = questions
            )
        }

        if (interviewHistory.isNotEmpty()) {
            item {
                InterviewHistoryProgressChart(sessions = interviewHistory)
            }
        }

        if (sessionVideoFeedbacks.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("interview_report_video_feedback_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Gemini Video Response Coaching (${sessionVideoFeedbacks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    sessionVideoFeedbacks.forEachIndexed { idx, videoFeedback ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_video_feedback_item_$idx"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (videoFeedback.evaluatedQuestion.isNotBlank()) {
                                Text(
                                    text = "Recorded Q: ${videoFeedback.evaluatedQuestion}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            VideoStyleAndClarityResultCard(feedback = videoFeedback)
                        }
                    }
                }
            }
        }

        // Strong vs Improvement Areas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Strong Areas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScoreGreen)
                        Spacer(modifier = Modifier.height(8.dp))
                        report.strongAreas.forEach {
                            Text(text = "• $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Areas to Improve", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ScoreAmber)
                        Spacer(modifier = Modifier.height(8.dp))
                        report.improvementAreas.forEach {
                            Text(text = "• $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        }

        // Recommended Study Topics
        if (report.recommendedTopicsToStudy.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Recommended Topics to Study",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        report.recommendedTopicsToStudy.forEach { topic ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                                Icon(imageVector = Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = topic, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Detailed Question Evaluations with Model Answers
        item {
            Text(
                text = "Question Breakdown & Exemplary Answers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        itemsIndexed(report.evaluatedAnswers) { idx, a ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Q${idx + 1}: ${a.category}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Surface(shape = RoundedCornerShape(6.dp), color = ScoreGreenContainer) {
                            Text(text = "${a.score}%", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ScoreGreen)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = a.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Your Answer:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = a.candidateAnswer.ifBlank { "(No response recorded)" }, style = MaterialTheme.typography.bodySmall)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Feedback:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = a.feedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)

                    if (a.sampleImprovedAnswer.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ScoreGreenContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(text = "Exemplary High-Impact Answer:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ScoreGreen)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = a.sampleImprovedAnswer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retake")
                }

                Button(
                    onClick = onFinish,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun ScorePillar(title: String, score: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = score, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecentVideoCoachingCard(
    feedback: VideoInterviewFeedback,
    totalClipsEvaluated: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prep_recent_video_coaching_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = SalaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Latest Gemini Video Feedback",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SalaryPurpleContainer
                ) {
                    Text(
                        text = "${feedback.overallScore}/100 • $totalClipsEvaluated clip(s)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SalaryPurple,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (feedback.evaluatedQuestion.isNotBlank()) {
                Text(
                    text = feedback.evaluatedQuestion,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ScorePillar("Style", "${feedback.communicationStyleScore}%", SalaryPurple)
                ScorePillar("Clarity", "${feedback.clarityScore}%", ScoreGreen)
                ScorePillar("Pacing", "${feedback.pacingAndStructureScore}%", MaterialTheme.colorScheme.primary)
                ScorePillar("Presence", "${feedback.confidenceAndPresenceScore}%", ScoreAmber)
            }

            feedback.improvementTips.firstOrNull()?.let { topTip ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ScoreAmberContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Next Focus: $topTip",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
