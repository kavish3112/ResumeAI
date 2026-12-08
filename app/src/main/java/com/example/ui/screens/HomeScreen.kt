package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.repository.ResumeAuthenticityDetector
import com.example.ui.components.AbSplitTestPanel
import com.example.ui.components.AiCareerCoachChat
import com.example.ui.components.CareerMilestonesCard
import com.example.ui.components.DailyTipSettingsCard
import com.example.ui.components.InterviewCalendarScheduler
import com.example.ui.components.JobApplicationTrackerDashboard
import com.example.ui.components.JobSearch
import com.example.ui.components.ResumeAuthenticityCheckerPanel
import com.example.ui.components.ResumeCameraScannerCard
import com.example.ui.components.ResumeParser
import com.example.ui.components.SalaryEstimator
import com.example.ui.components.SkillGapAnalysis
import com.example.ui.components.SmartTips
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VoiceToTextNotes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.SampleResumeData
import com.example.ui.ResumeUiState
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: ResumeViewModel,
    onNavigateToResult: (ResumeAnalysisResult) -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToInterview: () -> Unit = {},
    onNavigateToLinkedInSync: () -> Unit = {},
    onNavigateToSkillBenchmark: () -> Unit = {},
    onNavigateToCameraScanner: () -> Unit = {},
    onNavigateToAudioInterview: () -> Unit = {},
    onNavigateToMatchedJobs: () -> Unit = {},
    onNavigateToRecommendedSkills: () -> Unit = {},
    onNavigateToSkillVisualization: () -> Unit = {},
    onNavigateToScoreDashboard: () -> Unit = {},
    onNavigateToSalaryDashboard: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val resumeText by viewModel.resumeInputText.collectAsState()
    val targetRole by viewModel.targetRoleInput.collectAsState()
    val experienceLevel by viewModel.experienceLevelInput.collectAsState()
    val savedAnalyses by viewModel.savedAnalyses.collectAsState()
    val parsedResumeState by viewModel.parsedResumeState.collectAsState()
    val isParsingResume by viewModel.isParsingResume.collectAsState()
    val parseStatusMessage by viewModel.parseStatusMessage.collectAsState()
    val savedParsedResumes by viewModel.savedParsedResumes.collectAsState()

    val selectedFileName by viewModel.selectedFileName.collectAsState()
    val careerAdviceTips by viewModel.careerAdviceTips.collectAsState()
    val isCareerAdviceLoading by viewModel.isCareerAdviceLoading.collectAsState()
    val selectedAdviceIndustry by viewModel.selectedAdviceIndustry.collectAsState()
    val scheduledInterviews by viewModel.scheduledInterviews.collectAsState()
    val voiceNotes by viewModel.voiceNotes.collectAsState()
    val authenticityCheckResult by viewModel.authenticityCheckResult.collectAsState()
    val isCheckingAuthenticity by viewModel.isCheckingAuthenticity.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val pendingSyncItems by viewModel.pendingSyncItems.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncStatusMessage by viewModel.syncStatusMessage.collectAsState()
    val careerMilestones by viewModel.careerMilestones.collectAsState()
    val dailyTipsEnabled by viewModel.dailyTipsEnabled.collectAsState()
    val linkedInAuthState by viewModel.linkedInAuthState.collectAsState()

    // ActivityResultLauncher using ActivityResultContracts.GetContent for selecting PDF or DOCX files
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.readDocumentUri(context, it)
            Toast.makeText(context, "Loaded resume file!", Toast.LENGTH_SHORT).show()
        }
    }

    val experienceOptions = listOf(
        "Entry Level (0-2 Yrs)",
        "Mid Level (3-5 Yrs)",
        "Senior (6-8 Yrs)",
        "Lead / Principal (9+ Yrs)",
        "Executive / Director"
    )
    var expExpanded by remember { mutableStateOf(false) }

    var activeToolTab by remember { mutableIntStateOf(0) }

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
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ResumeAI",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "AI Career & ATS Analyzer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    ThemeToggleButton()
                    IconButton(
                        onClick = onNavigateToInterview,
                        modifier = Modifier.testTag("home_mock_interview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "AI Video Mock Interview",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.testTag("home_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Resume History"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_resume_hero),
                            contentDescription = "Resume AI Career Scanner",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.75f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Unlock Your Dream Job",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Score, strengthen gaps, discover hiring companies & get salary insights",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Offline / Online Sync Status Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isOnline) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    } else {
                        ScoreAmber.copy(alpha = 0.14f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_sync_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = if (isOnline) "Online sync ready" else "Offline cache active",
                                tint = if (isOnline) ScoreGreen else ScoreAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isOnline) {
                                        "Cloud Sync Active • ${pendingSyncItems.size} queued"
                                    } else {
                                        "Offline Mode (Room Cached) • ${pendingSyncItems.size} queued"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!syncStatusMessage.isNullOrBlank()) {
                                    Text(
                                        text = syncStatusMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (resumeText.trim().length >= 25) {
                                TextButton(
                                    onClick = { viewModel.queueOfflineEditOrCheck() },
                                    modifier = Modifier.testTag("queue_offline_draft_button")
                                ) {
                                    Text("Cache Draft", fontSize = 11.sp)
                                }
                            }
                            TextButton(
                                onClick = { viewModel.triggerManualSync() },
                                enabled = !isSyncing,
                                modifier = Modifier.testTag("manual_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sync now",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isSyncing) "Syncing..." else "Sync", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Quick Feature Access Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToInterview() }
                            .testTag("quick_feature_mock_interview"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Mock Interview",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Front-Cam Video & Clarity AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToHistory() }
                            .testTag("quick_feature_history"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Resume History",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${savedAnalyses.size} saved tests",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // LinkedIn OAuth 2.0 Data Sync & Sync Summary Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToLinkedInSync() }
                        .testTag("quick_feature_linkedin_sync"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (linkedInAuthState.isConnected) {
                            ScoreGreen.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (linkedInAuthState.isConnected) ScoreGreen else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = "LinkedIn Data Sync",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "LinkedIn Data Sync & Sync Summary",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (linkedInAuthState.isConnected) {
                                        "OAuth 2.0 Connected (${linkedInAuthState.fullName})"
                                    } else {
                                        "Connect via OAuth 2.0 or import career history selectively"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open LinkedIn Sync Summary",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // AI Audio Interview Studio Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAudioInterview() }
                        .testTag("quick_feature_audio_interview"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SalaryPurpleContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SalaryPurple,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "AI Audio Interview Studio",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "AI Audio Interview Studio",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Record spoken interview answers & evaluate directly with Gemini",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open AI Audio Interview Studio",
                            tint = SalaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Skill-Matched Job Postings Feed (LazyColumn) Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToMatchedJobs() }
                        .testTag("quick_feature_skill_jobs"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Work,
                                        contentDescription = "Skill-Matched Job Postings",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Skill-Matched Job Postings Feed",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Browse jobs fetched from your parsed resume skills",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Skill-Matched Job Postings",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Recommended Skills to Learn (M3 List) Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToRecommendedSkills() }
                        .testTag("quick_feature_recommended_skills"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = "Recommended Skills to Learn",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Recommended Skills to Learn",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Compare parsed resume skills against target job title requirements",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Recommended Skills to Learn",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Interactive Skill Gap Data Visualization Screen Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSkillVisualization() }
                        .testTag("quick_feature_skill_visualizer"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Radar,
                                        contentDescription = "Skill Gap Data Visualizer",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Skill Gap Data Visualizer",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Plot current skills vs target roles to spotlight missing qualifications",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Skill Gap Data Visualizer",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Resume Score & Skill Strengths/Weaknesses Visual Dashboard Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToScoreDashboard() }
                        .testTag("quick_feature_score_dashboard"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ScoreGreen.copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ScoreGreen,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.BarChart,
                                        contentDescription = "Score & Skills Visual Dashboard",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Score & Strengths Visual Dashboard",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Interactive resume score gauge, balance donut & strengths vs weaknesses chart",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Score & Strengths Visual Dashboard",
                            tint = ScoreGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live Market Salary & Recommended Roles Dashboard Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSalaryDashboard() }
                        .testTag("quick_feature_salary_dashboard"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SalaryPurpleContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SalaryPurple,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MonetizationOn,
                                        contentDescription = "Market Salary & Role Dashboard",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Market Salary & Role Dashboard",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Compare resume pay bands across recommended roles with live Search Grounding",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Market Salary & Role Dashboard",
                            tint = SalaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Career Suite Navigation Tabs: ATS Analyzer, Resume Parser, Job Search, Skill Gaps, Salary Estimator
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScrollableTabRow(
                        selectedTabIndex = activeToolTab,
                        containerColor = Color.Transparent,
                        edgePadding = 8.dp,
                        divider = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        Tab(
                            selected = activeToolTab == 0,
                            onClick = { activeToolTab = 0 },
                            text = { Text("ATS Analyzer", fontWeight = if (activeToolTab == 0) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_ats")
                        )
                        Tab(
                            selected = activeToolTab == 1,
                            onClick = { activeToolTab = 1 },
                            text = { Text("Resume Parser", fontWeight = if (activeToolTab == 1) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_parser")
                        )
                        Tab(
                            selected = activeToolTab == 2,
                            onClick = { activeToolTab = 2 },
                            text = { Text("Job Search", fontWeight = if (activeToolTab == 2) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.TravelExplore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_jobs")
                        )
                        Tab(
                            selected = activeToolTab == 3,
                            onClick = { activeToolTab = 3 },
                            text = { Text("Skill Gaps", fontWeight = if (activeToolTab == 3) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_skill_gaps")
                        )
                        Tab(
                            selected = activeToolTab == 4,
                            onClick = { activeToolTab = 4 },
                            text = { Text("Salary Estimator", fontWeight = if (activeToolTab == 4) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_salary")
                        )
                        Tab(
                            selected = activeToolTab == 5,
                            onClick = { activeToolTab = 5 },
                            text = { Text("Schedule", fontWeight = if (activeToolTab == 5) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_schedule")
                        )
                        Tab(
                            selected = activeToolTab == 6,
                            onClick = { activeToolTab = 6 },
                            text = { Text("Voice Notes", fontWeight = if (activeToolTab == 6) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_voice_notes")
                        )
                        Tab(
                            selected = activeToolTab == 7,
                            onClick = { activeToolTab = 7 },
                            text = { Text("Fake Check", fontWeight = if (activeToolTab == 7) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_authenticity")
                        )
                        Tab(
                            selected = activeToolTab == 8,
                            onClick = { activeToolTab = 8 },
                            text = { Text("OCR Scan", fontWeight = if (activeToolTab == 8) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.DocumentScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_ocr")
                        )
                        Tab(
                            selected = activeToolTab == 9,
                            onClick = { activeToolTab = 9 },
                            text = { Text("Job Tracker", fontWeight = if (activeToolTab == 9) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.TrackChanges,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_tracker")
                        )
                        Tab(
                            selected = activeToolTab == 10,
                            onClick = { activeToolTab = 10 },
                            text = { Text("A/B Test", fontWeight = if (activeToolTab == 10) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_ab_test")
                        )
                        Tab(
                            selected = activeToolTab == 11,
                            onClick = { activeToolTab = 11 },
                            text = { Text("AI Coach", fontWeight = if (activeToolTab == 11) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_coach")
                        )
                        Tab(
                            selected = activeToolTab == 12,
                            onClick = { activeToolTab = 12 },
                            text = { Text("Badges & Tips", fontWeight = if (activeToolTab == 12) FontWeight.Bold else FontWeight.Normal) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_tool_milestones")
                        )
                    }
                }
            }

            if (activeToolTab == 0) {
                // Quick Samples Picker
                item {
                    Column {
                        Text(
                            text = "Quick Test with Sample Resumes:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SampleResumeData.samples.forEach { sample ->
                                FilterChip(
                                    selected = targetRole == sample.targetRole,
                                    onClick = {
                                        viewModel.loadSample(sample)
                                        Toast.makeText(context, "Loaded ${sample.title}!", Toast.LENGTH_SHORT).show()
                                    },
                                    label = { Text(sample.title) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Input Form Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Resume Input & Target Role",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Target Role
                            OutlinedTextField(
                                value = targetRole,
                                onValueChange = { viewModel.updateTargetRole(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("target_role_input"),
                                label = { Text("Target Job Role (e.g. Senior Software Engineer)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Work,
                                        contentDescription = null
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Experience Level Dropdown
                            ExposedDropdownMenuBox(
                                expanded = expExpanded,
                                onExpandedChange = { expExpanded = !expExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = experienceLevel,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Experience Level") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = expExpanded,
                                    onDismissRequest = { expExpanded = false }
                                ) {
                                    experienceOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                viewModel.updateExperienceLevel(option)
                                                expExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Attached Document indicator if selected
                            if (!selectedFileName.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Attached: $selectedFileName",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            // File Upload / Paste Helper Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        // Use GetContent to select PDF, DOCX, or document files from device
                                        documentPickerLauncher.launch("*/*")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("upload_file_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.UploadFile,
                                        contentDescription = "Select PDF or DOCX file",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Select PDF / DOCX")
                                }

                                Row {
                                    OutlinedButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = clipboard.primaryClip
                                            if (clip != null && clip.itemCount > 0) {
                                                val text = clip.getItemAt(0).text?.toString() ?: ""
                                                if (text.isNotBlank()) {
                                                    viewModel.updateResumeText(text)
                                                    Toast.makeText(context, "Pasted from clipboard!", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Paste")
                                    }

                                    if (resumeText.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(onClick = { viewModel.clearInput() }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear text",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Resume Text Area
                            OutlinedTextField(
                                value = resumeText,
                                onValueChange = { viewModel.updateResumeText(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .testTag("resume_text_input"),
                                placeholder = {
                                    Text("Paste your resume text here (Summary, Technical Skills, Work Experience, Education, Certifications)...")
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "${resumeText.length} characters",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Real-time SmartTips powered by Gemini as user types
                            SmartTips(viewModel = viewModel)

                            Spacer(modifier = Modifier.height(14.dp))

                            // Analyze Action Button
                            val isAnalyzing = uiState is ResumeUiState.Analyzing
                            Button(
                                onClick = { viewModel.analyzeResume() },
                                enabled = !isAnalyzing && resumeText.trim().length >= 40,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("analyze_resume_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = (uiState as ResumeUiState.Analyzing).statusMessage,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Analyze Resume with AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Error Banner if any
                            if (uiState is ResumeUiState.Error) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ScoreRose.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = (uiState as ResumeUiState.Error).message,
                                        color = ScoreRose,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (activeToolTab == 1) {
                // Resume Parser (Room DB Persistent Storage + LinkedIn Summary)
                item {
                    ResumeParser(
                        viewModel = viewModel,
                        onNavigateToSalaryEstimator = { role, skills ->
                            viewModel.querySalaryEstimator(role, skills)
                            activeToolTab = 4
                        },
                        onNavigateToInterview = { _, _ ->
                            onNavigateToInterview()
                        }
                    )
                }
            } else if (activeToolTab == 2) {
                // Live External Job Search
                item {
                    JobSearch(
                        viewModel = viewModel,
                        onCompareSkillGap = { activeToolTab = 3 },
                        onOpenLazyJobsScreen = onNavigateToMatchedJobs
                    )
                }
            } else if (activeToolTab == 3) {
                // Skill Gap Analysis & Bridge Courses
                item {
                    SkillGapAnalysis(
                        viewModel = viewModel,
                        onOpenBenchmarkScreen = onNavigateToSkillBenchmark,
                        onOpenRecommendedSkillsScreen = onNavigateToRecommendedSkills,
                        onOpenVisualizationScreen = onNavigateToSkillVisualization
                    )
                }
            } else if (activeToolTab == 4) {
                // Salary Estimator (AI Query for Market Ranges)
                item {
                    SalaryEstimator(
                        viewModel = viewModel,
                        onOpenFullDashboard = onNavigateToSalaryDashboard
                    )
                }
            } else if (activeToolTab == 5) {
                // Calendar Integration & Push Notification Reminders
                item {
                    InterviewCalendarScheduler(
                        targetRole = targetRole,
                        savedSessions = scheduledInterviews,
                        onScheduleSession = { viewModel.scheduleMockInterview(context, it) },
                        onMarkAddedToCalendar = { viewModel.markInterviewAddedToCalendar(it) },
                        onDeleteSession = { viewModel.deleteScheduledInterview(context, it) },
                        onStartSessionNow = { role ->
                            viewModel.updateTargetRole(role)
                            onNavigateToInterview()
                        }
                    )
                }
            } else if (activeToolTab == 6) {
                // Live Voice-to-Text Career & Interview Notes
                item {
                    VoiceToTextNotes(
                        notes = voiceNotes,
                        defaultTitleHint = targetRole.takeIf { it.isNotBlank() }?.let { "$it Prep" } ?: "",
                        onSaveNote = { title, content, category, durationSeconds ->
                            viewModel.saveVoiceNote(title, content, category, durationSeconds)
                        },
                        onDeleteNote = { viewModel.deleteVoiceNote(it) },
                        onAppendToResume = { viewModel.appendNoteToResume(it) }
                    )
                }
            } else if (activeToolTab == 7) {
                // Fake vs. Real Resume Authenticity Detector
                item {
                    ResumeAuthenticityCheckerPanel(
                        hasDraftText = resumeText.trim().length >= 40,
                        result = authenticityCheckResult,
                        isLoading = isCheckingAuthenticity,
                        onRunCheck = { viewModel.runStandaloneAuthenticityCheck() },
                        onLoadSampleFake = {
                            viewModel.updateResumeText(ResumeAuthenticityDetector.SAMPLE_FAKE_RESUME.trim())
                            viewModel.runStandaloneAuthenticityCheck(ResumeAuthenticityDetector.SAMPLE_FAKE_RESUME.trim())
                        },
                        onLoadSampleReal = {
                            val sample = SampleResumeData.samples.first()
                            viewModel.loadSample(sample)
                            viewModel.runStandaloneAuthenticityCheck(sample.resumeText)
                        }
                    )
                }
            } else if (activeToolTab == 8) {
                // ML Kit Camera / Photo Resume OCR Scanner
                item {
                    ResumeCameraScannerCard(
                        onOcrTextExtracted = { extracted ->
                            viewModel.ingestOcrResumeText(extracted)
                        },
                        onOpenFullCameraScreen = onNavigateToCameraScanner,
                        parsedResume = parsedResumeState,
                        isParsingToDb = isParsingResume,
                        parseStatusMessage = parseStatusMessage,
                        savedParsedCount = savedParsedResumes.size,
                        onOpenMatchedJobs = onNavigateToMatchedJobs
                    )
                }
            } else if (activeToolTab == 9) {
                // Job Application Tracker Dashboard
                item {
                    JobApplicationTrackerDashboard(viewModel = viewModel)
                }
            } else if (activeToolTab == 10) {
                // A/B Resume Split Test
                item {
                    AbSplitTestPanel(viewModel = viewModel)
                }
            } else if (activeToolTab == 11) {
                // 24/7 AI Career Coach Chat
                item {
                    AiCareerCoachChat(viewModel = viewModel)
                }
            } else if (activeToolTab == 12) {
                // Career Milestones & Daily Resume Tip WorkManager Settings
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CareerMilestonesCard(
                            milestones = careerMilestones,
                            targetRole = targetRole
                        )
                        DailyTipSettingsCard(
                            enabled = dailyTipsEnabled,
                            onToggle = { enabled -> viewModel.toggleDailyTips(context, enabled) },
                            onSendTestTip = { viewModel.sendTestDailyTip(context) }
                        )
                    }
                }
            }

            // Daily Career Advice Section based on Gemini & Industry Trends
            item {
                com.example.ui.components.CareerAdviceSection(
                    tips = careerAdviceTips,
                    isLoading = isCareerAdviceLoading,
                    selectedIndustry = selectedAdviceIndustry,
                    onSelectIndustry = { viewModel.refreshCareerAdvice(it) },
                    onRefresh = { viewModel.refreshCareerAdvice() }
                )
            }

            // Saved Analyses History Section
            if (savedAnalyses.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Previous Resume Evaluations (${savedAnalyses.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        TextButton(onClick = onNavigateToHistory) {
                            Text("View All", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(savedAnalyses) { item ->
                    SavedAnalysisRow(
                        analysis = item,
                        onClick = {
                            viewModel.selectSavedAnalysis(item)
                            onNavigateToResult(item)
                        },
                        onDelete = { viewModel.deleteSavedAnalysis(item.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SavedAnalysisRow(
    analysis: ResumeAnalysisResult,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val scoreColor = when {
        analysis.overallScore >= 85 -> ScoreGreen
        analysis.overallScore >= 70 -> MaterialTheme.colorScheme.primary
        analysis.overallScore >= 55 -> ScoreAmber
        else -> ScoreRose
    }

    val dateFormatted = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        .format(Date(analysis.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("saved_analysis_item_${analysis.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Score Circle Badge
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(scoreColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${analysis.overallScore}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = analysis.candidateName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = analysis.targetRole,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "View",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
