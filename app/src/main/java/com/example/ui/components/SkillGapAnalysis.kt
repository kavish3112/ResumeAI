package com.example.ui.components

import android.widget.Toast
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LearningRoadmapStep
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillGapAnalysis(
    viewModel: ResumeViewModel,
    modifier: Modifier = Modifier,
    onOpenBenchmarkScreen: (() -> Unit)? = null,
    onOpenRecommendedSkillsScreen: (() -> Unit)? = null,
    onOpenVisualizationScreen: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val selectedJobTitle by viewModel.selectedGapJobTitle.collectAsState()
    val selectedCompany by viewModel.selectedGapCompanyName.collectAsState()
    val userSkills by viewModel.userSkillSetForGap.collectAsState()
    val requiredSkills by viewModel.targetRequiredSkillsForGap.collectAsState()
    val matchedSkills by viewModel.gapMatchedSkills.collectAsState()
    val missingSkills by viewModel.gapMissingSkills.collectAsState()
    val externalJobs by viewModel.externalJobs.collectAsState()
    val recommendedCourses by viewModel.recommendedCourses.collectAsState()
    val isCoursesLoading by viewModel.isCoursesLoading.collectAsState()
    val courseSource by viewModel.courseRecommendationSource.collectAsState()
    val courseError by viewModel.courseRecommendationError.collectAsState()
    val savedCourseIds by viewModel.savedCourseIds.collectAsState()
    val completedCourseSkills by viewModel.completedCourseSkills.collectAsState()
    val learningRoadmap by viewModel.learningRoadmap.collectAsState()
    val isRoadmapLoading by viewModel.isRoadmapLoading.collectAsState()
    val parsedResume by viewModel.parsedResumeState.collectAsState()
    val resumeText by viewModel.resumeInputText.collectAsState()
    val selectedTargetTitles by viewModel.recommendedTargetJobTitles.collectAsState()
    val availableTargetTitles by viewModel.availableTargetJobTitles.collectAsState()

    var newSkillInput by remember { mutableStateOf("") }

    val effectiveParsedSkills = remember(parsedResume, userSkills) {
        (parsedResume?.technicalSkills.orEmpty() +
            parsedResume?.softSkills.orEmpty() +
            userSkills)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val targetComparison = remember(selectedTargetTitles, effectiveParsedSkills, resumeText) {
        RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = selectedTargetTitles,
            parsedSkills = effectiveParsedSkills,
            resumeText = resumeText
        )
    }

    val coveragePercent = remember(matchedSkills, requiredSkills) {
        if (requiredSkills.isEmpty()) 100
        else ((matchedSkills.size.toFloat() / requiredSkills.size) * 100).toInt().coerceIn(0, 100)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skill_gap_analysis_component"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Overview Comparison Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Skill Gap Analysis",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Skill Gap Analysis",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (selectedCompany.isNotBlank()) {
                                    "Target: $selectedJobTitle at $selectedCompany"
                                } else {
                                    "Target Role: $selectedJobTitle"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (coveragePercent >= 70) ScoreGreenContainer else ScoreAmberContainer
                    ) {
                        Text(
                            text = "$coveragePercent% Ready",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (coveragePercent >= 70) ScoreGreen else ScoreAmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { coveragePercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (coveragePercent >= 70) ScoreGreen else ScoreAmber
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${matchedSkills.size} of ${requiredSkills.size} target role benchmarks matched • ${missingSkills.size} gap(s) identified",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (externalJobs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Switch target role from Job Search results:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        externalJobs.take(5).forEach { job ->
                            FilterChip(
                                selected = selectedJobTitle.equals(job.title, true) && selectedCompany.equals(job.companyName, true),
                                onClick = { viewModel.analyzeSkillGapForJob(job, userSkills) },
                                label = { Text("${job.title.take(22)} (${job.companyName.take(12)})", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                if (onOpenVisualizationScreen != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenVisualizationScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_skill_visualization_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Skill Gap Data Visualizer", fontWeight = FontWeight.Bold)
                    }
                }

                if (onOpenBenchmarkScreen != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenBenchmarkScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_skill_benchmark_screen_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open Full Progress Bar Comparison Screen", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.syncSkillGapsAndCoursesFromResume(
                            resumeText = resumeText,
                            targetRole = selectedJobTitle
                        )
                        Toast.makeText(
                            context,
                            "Scanning resume gaps & matching bridge courses for $selectedJobTitle",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = !isCoursesLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("identify_resume_gaps_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Resume Gaps & Suggest Courses", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 10-Skill Spider / Radar Chart Comparison
        SkillGapRadarChartCard(
            targetRole = selectedJobTitle,
            requiredSkills = requiredSkills,
            matchedSkills = matchedSkills
        )

        // Current Skills vs Missing Skill Gaps Cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = ScoreGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Your Current Verified Skills (${userSkills.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScoreGreen
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    userSkills.forEach { skill ->
                        val isRequired = matchedSkills.any { it.equals(skill, true) }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isRequired) ScoreGreenContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (isRequired) "✓ $skill" else skill,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isRequired) FontWeight.Bold else FontWeight.Normal,
                                color = if (isRequired) ScoreGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Add skill to recalculate readiness immediately
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSkillInput,
                        onValueChange = { newSkillInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("skill_gap_add_skill_input"),
                        label = { Text("Add a skill you know") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = newSkillInput.trim()
                            if (trimmed.isNotBlank()) {
                                val updated = (userSkills + trimmed).distinct()
                                viewModel.analyzeSkillGapForRole(selectedJobTitle, requiredSkills, updated)
                                newSkillInput = ""
                            }
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("skill_gap_add_skill_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Skill", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.ErrorOutline, contentDescription = null, tint = ScoreAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Missing Skills to Bridge for $selectedJobTitle (${missingSkills.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScoreAmber
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (missingSkills.isEmpty()) {
                    Text(
                        text = "Great coverage! You already match every tracked benchmark skill for $selectedJobTitle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ScoreGreen
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        missingSkills.forEach { gap ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ScoreAmberContainer
                            ) {
                                Text(
                                    text = "+ $gap",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // Material 3 List of Recommended Skills to Learn vs Target Job Titles
        RecommendedSkillsToLearnCard(
            comparison = targetComparison,
            availableTargetTitles = availableTargetTitles,
            selectedTargetTitles = selectedTargetTitles,
            onToggleTargetTitle = { viewModel.toggleTargetJobTitleForComparison(it) },
            onAddCustomTargetTitle = { viewModel.addTargetJobTitleForComparison(it) },
            onMarkSkillLearned = { skill -> viewModel.markRecommendedSkillAsLearned(skill) },
            onOpenFullScreen = onOpenRecommendedSkillsScreen
        )

        // Personalized Course & Certification Engine bridging Missing Skills
        CourseRecommendationsSection(
            courses = recommendedCourses,
            targetRole = selectedJobTitle,
            missingSkills = missingSkills,
            isLoading = isCoursesLoading,
            sourceLabel = courseSource,
            errorMessage = courseError,
            savedCourseIds = savedCourseIds,
            completedSkills = completedCourseSkills,
            onRefresh = { viewModel.loadCoursesForGaps(selectedJobTitle, missingSkills) },
            onToggleSave = { course -> viewModel.toggleSaveCourse(course.id) },
            onMarkSkillCovered = { course ->
                viewModel.completeCourseAndApplySkill(course)
                Toast.makeText(context, "Added ${course.skillCovered} to your skill profile!", Toast.LENGTH_SHORT).show()
            }
        )

        // Phased Learning Roadmap Timeline Card
        LearningRoadmapCard(
            targetRole = selectedJobTitle,
            roadmap = learningRoadmap,
            isLoading = isRoadmapLoading,
            onRefresh = { viewModel.refreshLearningRoadmap(selectedJobTitle, missingSkills) }
        )
    }
}

@Composable
private fun SkillGapRadarChartCard(
    targetRole: String,
    requiredSkills: List<String>,
    matchedSkills: List<String>
) {
    val defaultBenchmarks = listOf(
        "Architecture", "Cloud", "Testing", "CI/CD", "APIs",
        "Security", "Observability", "Databases", "Leadership", "System Design"
    )
    val axes = remember(requiredSkills) {
        (requiredSkills + defaultBenchmarks).distinct().take(10)
    }
    val scores = remember(axes, matchedSkills) {
        axes.map { axis ->
            val hit = matchedSkills.any { m ->
                m.equals(axis, true) || m.contains(axis, true) || axis.contains(m, true)
            }
            if (hit) 1.0f else 0.22f
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_gap_radar_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Radar, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Top 10 Skills Radar Comparison",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your resume match vs top 10 benchmarks for $targetRole",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .testTag("skill_gap_radar_canvas")
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = (minOf(size.width, size.height) / 2f) - 42.dp.toPx()
                if (maxR <= 10f) return@Canvas
                val n = axes.size
                val stepAngle = (2.0 * PI / n)

                // Concentric rings
                for (ring in 1..4) {
                    val r = maxR * (ring / 4f)
                    val ringPath = Path()
                    for (i in 0 until n) {
                        val a = -PI / 2.0 + i * stepAngle
                        val px = (cx + r * cos(a)).toFloat()
                        val py = (cy + r * sin(a)).toFloat()
                        if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                    }
                    ringPath.close()
                    drawPath(ringPath, color = outlineColor.copy(alpha = 0.25f), style = Stroke(1.dp.toPx()))
                }

                // Target 100% perimeter
                val targetPath = Path()
                val textPaint = Paint().apply {
                    color = labelColorArgb
                    textSize = 9.5.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                for (i in 0 until n) {
                    val a = -PI / 2.0 + i * stepAngle
                    val ex = (cx + maxR * cos(a)).toFloat()
                    val ey = (cy + maxR * sin(a)).toFloat()
                    if (i == 0) targetPath.moveTo(ex, ey) else targetPath.lineTo(ex, ey)
                    drawLine(outlineColor.copy(alpha = 0.3f), Offset(cx, cy), Offset(ex, ey), strokeWidth = 1.dp.toPx())

                    val lx = (cx + (maxR + 22.dp.toPx()) * cos(a)).toFloat()
                    val ly = (cy + (maxR + 20.dp.toPx()) * sin(a)).toFloat() + 4.dp.toPx()
                    val shortLabel = if (axes[i].length > 11) axes[i].take(10) + "…" else axes[i]
                    drawContext.canvas.nativeCanvas.drawText(shortLabel, lx, ly, textPaint)
                }
                targetPath.close()
                drawPath(targetPath, color = SalaryPurple.copy(alpha = 0.55f), style = Stroke(1.5.dp.toPx()))

                // Candidate match polygon
                val candPath = Path()
                for (i in 0 until n) {
                    val a = -PI / 2.0 + i * stepAngle
                    val r = maxR * scores[i]
                    val px = (cx + r * cos(a)).toFloat()
                    val py = (cy + r * sin(a)).toFloat()
                    if (i == 0) candPath.moveTo(px, py) else candPath.lineTo(px, py)
                }
                candPath.close()
                drawPath(candPath, color = primaryColor.copy(alpha = 0.28f))
                drawPath(candPath, color = primaryColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

                for (i in 0 until n) {
                    val a = -PI / 2.0 + i * stepAngle
                    val r = maxR * scores[i]
                    val px = (cx + r * cos(a)).toFloat()
                    val py = (cy + r * sin(a)).toFloat()
                    drawCircle(
                        color = if (scores[i] >= 0.8f) ScoreGreen else ScoreAmber,
                        radius = 4.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Your Coverage", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(14.dp))
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SalaryPurple))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Target 100%", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearningRoadmapCard(
    targetRole: String,
    roadmap: List<LearningRoadmapStep>,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("learning_roadmap_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(imageVector = Icons.Default.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "AI Learning Roadmap",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phased certification & project plan for $targetRole",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh, enabled = !isLoading, modifier = Modifier.testTag("refresh_roadmap_button")) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh Learning Roadmap")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            roadmap.forEach { step ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = step.phaseTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ScoreGreenContainer
                            ) {
                                Text(
                                    text = step.timeframe,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreGreen
                                )
                            }
                        }
                        if (step.focusSkills.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                step.focusSkills.forEach { sk ->
                                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                                        Text(
                                            text = sk,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = step.milestoneDeliverable,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}
