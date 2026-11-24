package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AudioEvaluationUiState
import com.example.data.model.AudioInterviewFeedback
import com.example.data.model.InterviewQuestion
import com.example.data.model.RecordedAudioClip
import com.example.ui.ResumeViewModel
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import com.example.util.MicrophoneAudioRecorder
import kotlinx.coroutines.delay
import java.util.Locale

private val DEFAULT_AUDIO_QUESTIONS = listOf(
    InterviewQuestion(
        questionNumber = 1,
        category = "Introduction & Trajectory",
        questionText = "Walk me through your background and the highest-impact technical project you led recently.",
        targetSkillOrTopic = "Structured Storytelling & Ownership"
    ),
    InterviewQuestion(
        questionNumber = 2,
        category = "Technical Deep Dive",
        questionText = "Describe a difficult architectural bottleneck you diagnosed in production and how you resolved it.",
        targetSkillOrTopic = "System Debugging & Performance"
    ),
    InterviewQuestion(
        questionNumber = 3,
        category = "Behavioral & Alignment",
        questionText = "Tell me about a time requirements shifted mid-sprint or stakeholders disagreed on a technical trade-off.",
        targetSkillOrTopic = "Communication & Decision Making"
    )
)

/**
 * Navigation route entry point wired to ResumeViewModel.
 */
@Composable
fun AudioMockInterviewScreen(
    viewModel: ResumeViewModel,
    resumeText: String,
    initialTargetRole: String,
    onBack: () -> Unit
) {
    val questions by viewModel.audioInterviewQuestions.collectAsState()
    val isQuestionsLoading by viewModel.isLoadingAudioQuestions.collectAsState()
    val evalState by viewModel.audioEvaluationState.collectAsState()

    LaunchedEffect(resumeText, initialTargetRole) {
        if (questions.isEmpty()) {
            viewModel.loadAudioInterviewQuestions(resumeText, initialTargetRole)
        }
    }

    AudioMockInterviewScreenContent(
        targetRole = initialTargetRole.ifBlank { "Senior Software Engineer" },
        questions = questions.ifEmpty { DEFAULT_AUDIO_QUESTIONS },
        isQuestionsLoading = isQuestionsLoading,
        evaluationState = evalState,
        onGenerateNewQuestions = { role ->
            viewModel.loadAudioInterviewQuestions(resumeText, role)
        },
        onEvaluateAudio = { clip, question, role ->
            viewModel.evaluateRecordedInterviewAudio(
                audioBytes = clip.bytes,
                mimeType = clip.mimeType,
                question = question,
                targetRole = role,
                resumeContext = resumeText,
                durationSeconds = clip.durationSeconds
            )
        },
        onResetEvaluation = {
            viewModel.resetAudioEvaluationState()
        },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioMockInterviewScreenContent(
    targetRole: String,
    questions: List<InterviewQuestion> = DEFAULT_AUDIO_QUESTIONS,
    isQuestionsLoading: Boolean = false,
    evaluationState: AudioEvaluationUiState = AudioEvaluationUiState.Idle,
    onGenerateNewQuestions: (String) -> Unit = {},
    onEvaluateAudio: (clip: RecordedAudioClip, question: String, role: String) -> Unit,
    onResetEvaluation: () -> Unit = {},
    onBack: () -> Unit,
    initialMicPermissionGrantedForTest: Boolean? = null,
    initialRecordedClipForTest: RecordedAudioClip? = null
) {
    val context = LocalContext.current
    val recorder = remember { MicrophoneAudioRecorder(context) }

    var hasMicPermission by remember {
        mutableStateOf(
            initialMicPermissionGrantedForTest ?: (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            )
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            Toast.makeText(
                context,
                "Microphone permission is required to record interview audio.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    var roleInput by remember(targetRole) { mutableStateOf(targetRole) }
    var questionIndex by remember { mutableIntStateOf(0) }
    val safeIndex = questionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
    val currentQuestion = questions.getOrNull(safeIndex) ?: DEFAULT_AUDIO_QUESTIONS.first()
    var customQuestionText by remember(currentQuestion.questionText) {
        mutableStateOf(currentQuestion.questionText)
    }

    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(initialRecordedClipForTest?.durationSeconds ?: 0) }
    var isPlayingBack by remember { mutableStateOf(false) }
    var recordedClip by remember { mutableStateOf(initialRecordedClipForTest) }

    val waveformSamples = remember {
        mutableStateListOf<Float>().apply {
            repeat(28) { add(0.14f) }
        }
    }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
        tts = engine
        onDispose {
            recorder.release()
            engine.stop()
            engine.shutdown()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            val startMs = System.currentTimeMillis()
            while (isRecording) {
                val amp = recorder.sampleNormalizedAmplitude()
                if (waveformSamples.size >= 28) {
                    waveformSamples.removeAt(0)
                }
                waveformSamples.add(amp)
                elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                delay(85L)
            }
        }
    }

    BackHandler {
        recorder.release()
        tts?.stop()
        onBack()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("audio_mock_interview_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SalaryPurpleContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = SalaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI Audio Interview Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gemini Multimodal Speech Evaluation",
                                style = MaterialTheme.typography.labelSmall,
                                color = SalaryPurple
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            recorder.release()
                            tts?.stop()
                            onBack()
                        },
                        modifier = Modifier.testTag("audio_interview_back_button")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .testTag("audio_interview_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Target Role & Question Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_question_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SalaryPurpleContainer
                                ) {
                                    Text(
                                        text = "Q${safeIndex + 1} of ${questions.size} • ${currentQuestion.category}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SalaryPurple
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            tts?.speak(
                                                customQuestionText,
                                                TextToSpeech.QUEUE_FLUSH,
                                                null,
                                                "audio_q_${safeIndex}"
                                            )
                                        },
                                        modifier = Modifier.testTag("audio_tts_question_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Read question aloud",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onGenerateNewQuestions(roleInput) },
                                        enabled = !isQuestionsLoading,
                                        modifier = Modifier.testTag("audio_refresh_questions_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Refresh interview questions",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = roleInput,
                                onValueChange = { roleInput = it },
                                label = { Text("Target Role") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_role_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = customQuestionText,
                                onValueChange = { customQuestionText = it },
                                label = { Text("Interview Prompt") },
                                shape = RoundedCornerShape(12.dp),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_question_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        questionIndex = if (safeIndex > 0) safeIndex - 1 else questions.lastIndex
                                        onResetEvaluation()
                                    },
                                    enabled = !isRecording && questions.size > 1,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("audio_prev_question_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous question",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Prev")
                                }

                                Text(
                                    text = currentQuestion.targetSkillOrTopic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )

                                OutlinedButton(
                                    onClick = {
                                        questionIndex = (safeIndex + 1) % questions.size
                                        onResetEvaluation()
                                    },
                                    enabled = !isRecording && questions.size > 1,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("audio_next_question_button")
                                ) {
                                    Text("Next")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Next question",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Microphone Recorder Studio Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_recorder_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!hasMicPermission) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SalaryPurpleContainer.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mic_permission_prompt")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = SalaryPurple,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Microphone Access Needed",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Grant microphone access so your spoken answer can be captured and sent to Gemini AI for vocal & technical feedback.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("grant_mic_permission_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = SalaryPurple)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Allow Microphone Access", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                // Live Recording Status Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isRecording -> ScoreRose
                                                        recordedClip != null -> ScoreGreen
                                                        else -> MaterialTheme.colorScheme.outline
                                                    }
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                isRecording -> "RECORDING LIVE"
                                                recordedClip != null -> "AUDIO READY (${(recordedClip!!.bytes.size / 1024).coerceAtLeast(1)} KB)"
                                                else -> "READY TO RECORD"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isRecording -> ScoreRose
                                                recordedClip != null -> ScoreGreen
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }

                                    Text(
                                        text = formatElapsedSeconds(elapsedSec),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isRecording) ScoreRose else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("audio_timer_text")
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Dynamic Waveform Visualizer Canvas
                                AudioWaveformVisualizer(
                                    samples = waveformSamples,
                                    isRecording = isRecording,
                                    hasClip = recordedClip != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(76.dp)
                                        .testTag("audio_waveform_canvas")
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // Central Mic Record / Stop Control
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(if (isRecording) (80 * pulseScale).dp else 80.dp)
                                ) {
                                    if (isRecording) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(ScoreRose.copy(alpha = 0.16f))
                                        )
                                    }
                                    FilledIconButton(
                                        onClick = {
                                            if (isRecording) {
                                                val clip = recorder.stopRecording()
                                                isRecording = false
                                                if (clip != null) {
                                                    recordedClip = clip
                                                    elapsedSec = clip.durationSeconds
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "No audio captured. Hold slightly longer while speaking.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            } else {
                                                onResetEvaluation()
                                                recordedClip = null
                                                elapsedSec = 0
                                                val startRes = recorder.startRecording()
                                                if (startRes.isSuccess) {
                                                    isRecording = true
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Could not initialize microphone: ${startRes.exceptionOrNull()?.localizedMessage ?: "error"}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .size(68.dp)
                                            .testTag("audio_record_toggle_button"),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = if (isRecording) ScoreRose else SalaryPurple,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = if (isRecording) {
                                        "Speak clearly into your microphone. Tap Stop when finished."
                                    } else {
                                        "Tap the microphone to record your spoken answer."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                // Review Playback & Submit to Gemini Controls
                                AnimatedVisibility(visible = !isRecording && recordedClip != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    val clip = recordedClip ?: return@FilledTonalButton
                                                    if (isPlayingBack) {
                                                        recorder.stopPlayback()
                                                        isPlayingBack = false
                                                    } else {
                                                        val playRes = recorder.playClip(clip.filePath) {
                                                            isPlayingBack = false
                                                        }
                                                        if (playRes.isSuccess) {
                                                            isPlayingBack = true
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                "Playback unavailable for this clip.",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("audio_playback_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlayingBack) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = if (isPlayingBack) "Stop playback" else "Play recording",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isPlayingBack) "Stop" else "Listen Back")
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    recorder.stopPlayback()
                                                    isPlayingBack = false
                                                    recordedClip = null
                                                    elapsedSec = 0
                                                    onResetEvaluation()
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("audio_rerecord_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Clear and re-record",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Clear Clip")
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                recorder.stopPlayback()
                                                isPlayingBack = false
                                                recordedClip?.let { clip ->
                                                    onEvaluateAudio(clip, customQuestionText, roleInput)
                                                }
                                            },
                                            enabled = evaluationState !is AudioEvaluationUiState.Evaluating,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("audio_submit_gemini_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SalaryPurple)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Evaluate Audio with Gemini AI",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Gemini Multimodal Audio Evaluation Output States
                when (evaluationState) {
                    is AudioEvaluationUiState.Idle -> Unit

                    is AudioEvaluationUiState.Evaluating -> {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_eval_loading_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = SalaryPurple,
                                        strokeWidth = 3.dp
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Evaluating Audio Response...",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = evaluationState.statusMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is AudioEvaluationUiState.Error -> {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ScoreRose.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .testTag("audio_eval_error_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = ScoreRose.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = ScoreRose
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Audio Evaluation Error",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ScoreRose
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = evaluationState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (recordedClip != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                recordedClip?.let { clip ->
                                                    onEvaluateAudio(clip, customQuestionText, roleInput)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("audio_eval_retry_button")
                                        ) {
                                            Text("Retry Audio Evaluation")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is AudioEvaluationUiState.Success -> {
                        item {
                            AudioFeedbackResultCard(feedback = evaluationState.feedback)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformVisualizer(
    samples: List<Float>,
    isRecording: Boolean,
    hasClip: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        isRecording -> ScoreRose
        hasClip -> SalaryPurple
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val count = samples.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceAtLeast(3.dp.toPx())
            val centerY = size.height / 2f

            samples.forEachIndexed { idx, amp ->
                val normalized = if (isRecording || hasClip) amp.coerceIn(0.1f, 1f) else 0.14f
                val barHeight = (size.height * normalized).coerceAtLeast(6.dp.toPx())
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(activeColor.copy(alpha = 0.65f), activeColor)
                    ),
                    topLeft = Offset(left, centerY - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

@Composable
private fun AudioFeedbackResultCard(feedback: AudioInterviewFeedback) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_eval_result_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GEMINI AUDIO EVALUATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SalaryPurple,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Recorded ${feedback.recordedDurationSec}s Response",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (feedback.overallScore >= 75) ScoreGreenContainer else SalaryPurpleContainer
                ) {
                    Text(
                        text = "${feedback.overallScore}/100",
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("audio_eval_overall_score"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (feedback.overallScore >= 75) ScoreGreen else SalaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            MetricScoreBar(label = "Clarity & Vocal Pacing", score = feedback.clarityAndPacingScore, color = ScoreGreen)
            Spacer(modifier = Modifier.height(8.dp))
            MetricScoreBar(label = "Technical / Domain Depth", score = feedback.technicalDepthScore, color = SalaryPurple)
            Spacer(modifier = Modifier.height(8.dp))
            MetricScoreBar(label = "STAR Storytelling Structure", score = feedback.starStructureScore, color = ScoreAmber)

            if (feedback.transcriptSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "What Gemini Heard (Transcript Summary)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = feedback.transcriptSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (feedback.strengths.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Observed Strengths",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ScoreGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                feedback.strengths.forEach { item ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ScoreGreen,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = item, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (feedback.improvementTips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Coaching Improvements",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SalaryPurple
                )
                Spacer(modifier = Modifier.height(4.dp))
                feedback.improvementTips.forEach { tip ->
                    Text(
                        text = "• $tip",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }

            if (feedback.fillerWordsOrPacingNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Pacing Note: ${feedback.fillerWordsOrPacingNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (feedback.modelSuggestedAnswer.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SalaryPurpleContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Model Reference Response",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SalaryPurple
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = feedback.modelSuggestedAnswer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricScoreBar(label: String, score: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Text(text = "$score%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.16f)
        )
    }
}

private fun formatElapsedSeconds(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
