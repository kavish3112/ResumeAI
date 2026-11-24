package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.EvaluatedAnswer
import com.example.data.model.InterviewChecklistItem
import com.example.data.model.InterviewEvaluationReport
import com.example.data.model.InterviewFlashcard
import com.example.data.model.InterviewQuestion
import com.example.data.model.InterviewSessionRecord
import com.example.data.model.ScheduledInterview
import com.example.data.model.VoiceNote
import com.example.data.repository.ResumeRepository
import com.example.ui.components.InterviewAnalytics
import com.example.ui.components.InterviewCalendarScheduler
import com.example.ui.components.InterviewFlashcardsCard
import com.example.ui.components.InterviewHistoryProgressChart
import com.example.ui.components.InterviewPrepChecklistCard
import com.example.ui.components.QuickInterviewTips
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VoiceToTextNotes
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import kotlinx.coroutines.launch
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var interviewStep by remember { mutableStateOf(InterviewStep.PREPARATION) }
    var targetRole by remember { mutableStateOf(initialTargetRole.ifBlank { "Senior Software Engineer" }) }

    // Interview Questions & State
    val questions = remember { mutableStateListOf<InterviewQuestion>() }
    var currentQuestionIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isCameraEnabled by remember { mutableStateOf(true) }
    var isMicMuted by remember { mutableStateOf(false) }
    var candidateAnswerText by remember { mutableStateOf("") }
    var evaluationReport by remember { mutableStateOf<InterviewEvaluationReport?>(null) }
    var isTtsSpeaking by remember { mutableStateOf(false) }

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
            interviewStep = InterviewStep.PREPARATION
        } else {
            tts?.stop()
            onBack()
        }
    }

    Scaffold(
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
                .background(MaterialTheme.colorScheme.background)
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
                            isMicMuted = isMicMuted,
                            candidateAnswerText = candidateAnswerText,
                            onAnswerTextChange = { candidateAnswerText = it },
                            onToggleCamera = { isCameraEnabled = !isCameraEnabled },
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

@Composable
private fun InterviewLiveSessionView(
    currentQuestion: InterviewQuestion,
    questionNumber: Int,
    totalQuestions: Int,
    isPaused: Boolean,
    isCameraEnabled: Boolean,
    isMicMuted: Boolean,
    candidateAnswerText: String,
    onAnswerTextChange: (String) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onTogglePause: () -> Unit,
    onReplayQuestion: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onNext: () -> Unit,
    onEndInterview: () -> Unit
) {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onReplayQuestion, modifier = Modifier.size(34.dp)) {
                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Replay question", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause",
                        tint = if (isPaused) ScoreGreen else ScoreAmber
                    )
                }
                IconButton(onClick = onEndInterview, modifier = Modifier.size(34.dp)) {
                    Icon(imageVector = Icons.Default.CallEnd, contentDescription = "End", tint = ScoreRose)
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
                        val cameraContext = LocalContext.current
                        val lifecycleOwner = LocalLifecycleOwner.current
                        val hasCamPermission = remember(cameraContext, isCameraEnabled) {
                            ContextCompat.checkSelfPermission(
                                cameraContext,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                        }
                        var cameraHardwareReady by remember { mutableStateOf(true) }

                        if (hasCamPermission && cameraHardwareReady) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AndroidView(
                                    factory = { ctx ->
                                        val previewView = PreviewView(ctx)
                                        try {
                                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                            cameraProviderFuture.addListener({
                                                try {
                                                    val cameraProvider = cameraProviderFuture.get()
                                                    val preview = Preview.Builder().build().also {
                                                        it.surfaceProvider = previewView.surfaceProvider
                                                    }
                                                    val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                                                        CameraSelector.DEFAULT_FRONT_CAMERA
                                                    } else {
                                                        CameraSelector.DEFAULT_BACK_CAMERA
                                                    }
                                                    cameraProvider.unbindAll()
                                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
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
                                Surface(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "LIVE CAM",
                                        color = ScoreGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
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
                                    text = "You (Camera Active)",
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

                    // Camera & Mic toggles in corner
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onToggleCamera() },
                            color = if (isCameraEnabled) Color.Black.copy(alpha = 0.6f) else ScoreRose
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isCameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onToggleMic() },
                            color = if (!isMicMuted) Color.Black.copy(alpha = 0.6f) else ScoreRose
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (!isMicMuted) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = null,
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

        Spacer(modifier = Modifier.height(12.dp))

        // Candidate Answer Area
        Text(
            text = "Your Answer (Voice or Text):",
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
                .weight(1f)
                .testTag("candidate_answer_input"),
            placeholder = { Text("Speak using microphone or type your response here...") },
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
    targetRole: String,
    onRestart: () -> Unit,
    onFinish: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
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
