package com.example.ui.screens

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.data.repository.RoleResumeAnalyzerEngine.IndustryBenchmarkProfile
import com.example.data.repository.RoleResumeAnalyzerEngine.IndustrySkillRequirement
import com.example.ui.ResumeViewModel
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SkillVisualizationFilter(val label: String) {
    ALL("All Qualifications"),
    MISSING("Missing Qualifications"),
    MATCHED("Qualified")
}

private val VIZ_ROLE_PRESETS = listOf(
    "Senior Android Engineer",
    "AI / ML Engineer",
    "Full Stack Engineer",
    "DevOps / SRE",
    "Data Analyst",
    "Product Manager",
    "UI / UX Designer"
)

@Composable
fun SkillGapVisualizationScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onOpenRecommendedSkills: () -> Unit = {},
    onOpenBenchmarkScreen: () -> Unit = {}
) {
    val targetRole by viewModel.selectedGapJobTitle.collectAsState()
    val resumeText by viewModel.resumeInputText.collectAsState()
    val userSkills by viewModel.userSkillSetForGap.collectAsState()
    val parsedResume by viewModel.parsedResumeState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val recommendedTitles by viewModel.recommendedTargetJobTitles.collectAsState()

    val effectiveRole = remember(targetRole, parsedResume, userProfile) {
        targetRole.ifBlank {
            parsedResume?.targetRole?.takeIf { it.isNotBlank() }
                ?: userProfile?.targetRole?.takeIf { it.isNotBlank() }
                ?: "Senior Android Engineer"
        }
    }

    val combinedSkills = remember(userSkills, parsedResume, userProfile) {
        (userSkills +
            parsedResume?.technicalSkills.orEmpty() +
            parsedResume?.softSkills.orEmpty() +
            userProfile?.skills.orEmpty())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val roleChoices = remember(recommendedTitles, effectiveRole) {
        (listOf(effectiveRole) + recommendedTitles + VIZ_ROLE_PRESETS)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val benchmarkProfile = remember(effectiveRole, resumeText, combinedSkills) {
        RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = effectiveRole,
            resumeText = resumeText,
            explicitUserSkills = combinedSkills
        )
    }

    SkillGapVisualizationScreenContent(
        benchmarkProfile = benchmarkProfile,
        rolePresets = roleChoices,
        onSelectRolePreset = { chosenRole ->
            val nextProfile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                targetRoleHint = chosenRole,
                resumeText = resumeText,
                explicitUserSkills = combinedSkills
            )
            viewModel.analyzeSkillGapForRole(
                roleTitle = chosenRole,
                requiredSkills = nextProfile.industryBenchmarks.map { it.skillName },
                currentSkills = combinedSkills
            )
        },
        onAcquireSkill = { skill ->
            viewModel.markRecommendedSkillAsLearned(skill)
        },
        onOpenRecommendedSkills = onOpenRecommendedSkills,
        onOpenBenchmarkScreen = onOpenBenchmarkScreen,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkillGapVisualizationScreenContent(
    benchmarkProfile: IndustryBenchmarkProfile,
    rolePresets: List<String> = VIZ_ROLE_PRESETS,
    onSelectRolePreset: (String) -> Unit = {},
    onAcquireSkill: (String) -> Unit = {},
    onOpenRecommendedSkills: (() -> Unit)? = null,
    onOpenBenchmarkScreen: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(SkillVisualizationFilter.ALL) }
    var selectedAxisIndex by remember(benchmarkProfile.targetRole) { mutableIntStateOf(0) }
    var customRoleInput by remember { mutableStateOf("") }

    BackHandler { onBack() }

    val matchedCount = remember(benchmarkProfile) {
        benchmarkProfile.industryBenchmarks.count { it.isMatched }
    }
    val missingQualifications = remember(benchmarkProfile) {
        benchmarkProfile.industryBenchmarks.filter { !it.isMatched }
    }
    val filteredRequirements = remember(benchmarkProfile, selectedFilter) {
        when (selectedFilter) {
            SkillVisualizationFilter.ALL -> benchmarkProfile.industryBenchmarks
            SkillVisualizationFilter.MISSING -> benchmarkProfile.industryBenchmarks.filter { !it.isMatched }
            SkillVisualizationFilter.MATCHED -> benchmarkProfile.industryBenchmarks.filter { it.isMatched }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("skill_gap_visualization_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Skill Gap Visualizer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Your Skills vs. ${benchmarkProfile.targetRole}",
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
                        modifier = Modifier.testTag("skill_viz_back_button")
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
                    .testTag("skill_viz_lazy_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Summary & Target Role Selector Card
                item(key = "viz_summary_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("viz_summary_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = benchmarkProfile.targetRole,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${benchmarkProfile.sector} • ${matchedCount} Qualified • ${missingQualifications.size} Missing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (benchmarkProfile.overallReadinessPercent >= 70) {
                                        ScoreGreenContainer
                                    } else {
                                        ScoreAmberContainer
                                    }
                                ) {
                                    Text(
                                        text = "${benchmarkProfile.overallReadinessPercent}% Match",
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("viz_readiness_percent"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (benchmarkProfile.overallReadinessPercent >= 70) {
                                            ScoreGreen
                                        } else {
                                            ScoreAmber
                                        }
                                    )
                                }
                            }

                            // KPI Chips Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VizMetricPill(
                                    label = "Qualified",
                                    value = "$matchedCount",
                                    bgColor = ScoreGreenContainer,
                                    fgColor = ScoreGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                VizMetricPill(
                                    label = "Missing Quals",
                                    value = "${missingQualifications.size}",
                                    bgColor = ScoreRose.copy(alpha = 0.14f),
                                    fgColor = ScoreRose,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("viz_missing_count_badge")
                                )
                                VizMetricPill(
                                    label = "Bonus Skills",
                                    value = "${benchmarkProfile.bonusSkills.size}",
                                    bgColor = SalaryPurpleContainer,
                                    fgColor = SalaryPurple,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "Select Target Job Role to Plot:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rolePresets.forEach { preset ->
                                    val slug = preset.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                    FilterChip(
                                        selected = benchmarkProfile.targetRole.equals(preset, ignoreCase = true),
                                        onClick = { onSelectRolePreset(preset) },
                                        label = { Text(preset, fontSize = 12.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.WorkOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("viz_role_chip_$slug")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customRoleInput,
                                    onValueChange = { customRoleInput = it },
                                    label = { Text("Compare another target job role") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("viz_custom_role_input")
                                )
                                OutlinedButton(
                                    onClick = {
                                        val clean = customRoleInput.trim()
                                        if (clean.isNotBlank()) {
                                            onSelectRolePreset(clean)
                                            customRoleInput = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("viz_apply_role_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Plot Role", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // 2. Interactive Multi-Axis Radar / Spider Chart Plotting User Skills vs Role Requirements
                item(key = "viz_radar_chart_card") {
                    SkillVsTargetRadarCard(
                        targetRole = benchmarkProfile.targetRole,
                        requirements = benchmarkProfile.industryBenchmarks,
                        selectedAxisIndex = selectedAxisIndex,
                        onSelectAxis = { selectedAxisIndex = it }
                    )
                }

                // 3. Canvas Proficiency vs Role Benchmark Grouped Bar Chart
                item(key = "viz_bar_chart_card") {
                    SkillGapBarComparisonChartCard(
                        targetRole = benchmarkProfile.targetRole,
                        requirements = benchmarkProfile.industryBenchmarks
                    )
                }

                // 4. Filter Header for Missing Qualifications Spotlight List
                item(key = "viz_filter_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Qualification Gap Breakdown (${filteredRequirements.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkillVisualizationFilter.entries.forEach { filter ->
                                val count = when (filter) {
                                    SkillVisualizationFilter.ALL -> benchmarkProfile.industryBenchmarks.size
                                    SkillVisualizationFilter.MISSING -> missingQualifications.size
                                    SkillVisualizationFilter.MATCHED -> matchedCount
                                }
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text("${filter.label} ($count)") },
                                    modifier = Modifier.testTag("viz_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (filteredRequirements.isEmpty()) {
                    item(key = "viz_empty_filter") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = "All target role qualifications are matched! Select another role above to inspect further.",
                                modifier = Modifier.padding(18.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ScoreGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredRequirements,
                        key = { it.skillName }
                    ) { req ->
                        QualificationGapRowCard(
                            requirement = req,
                            onAcquireSkill = { onAcquireSkill(req.skillName) }
                        )
                    }
                }

                // 5. Action Buttons to Recommended Skills / Progress Bar Benchmark Screen
                if (onOpenRecommendedSkills != null || onOpenBenchmarkScreen != null) {
                    item(key = "viz_action_links") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (onOpenRecommendedSkills != null) {
                                Button(
                                    onClick = onOpenRecommendedSkills,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("viz_open_recommended_skills_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Learning Plan", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (onOpenBenchmarkScreen != null) {
                                OutlinedButton(
                                    onClick = onOpenBenchmarkScreen,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("viz_open_benchmark_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Benchmarks", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillVsTargetRadarCard(
    targetRole: String,
    requirements: List<IndustrySkillRequirement>,
    selectedAxisIndex: Int,
    onSelectAxis: (Int) -> Unit
) {
    val axes = remember(requirements) { requirements.take(10) }
    val safeSelected = selectedAxisIndex.coerceIn(0, (axes.size - 1).coerceAtLeast(0))
    val activeReq = axes.getOrNull(safeSelected)

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viz_radar_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Radar,
                    contentDescription = "Skill Gap Radar Plot",
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Skill Set vs. Role Requirement Radar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Spotting qualification gaps across $targetRole requirements",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (axes.size >= 3) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(275.dp)
                        .testTag("viz_radar_canvas")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = (minOf(size.width, size.height) / 2f) - 44.dp.toPx()
                    if (maxR <= 12f) return@Canvas

                    val n = axes.size
                    val stepAngle = (2.0 * PI / n)

                    // Concentric background grid
                    for (ring in 1..4) {
                        val r = maxR * (ring / 4f)
                        val ringPath = Path()
                        for (i in 0 until n) {
                            val angle = -PI / 2.0 + i * stepAngle
                            val px = (cx + r * cos(angle)).toFloat()
                            val py = (cy + r * sin(angle)).toFloat()
                            if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                        }
                        ringPath.close()
                        drawPath(
                            path = ringPath,
                            color = outlineColor.copy(alpha = 0.25f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    val textPaint = Paint().apply {
                        color = labelColorArgb
                        textSize = 9.5.sp.toPx()
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }

                    // Axes + Target Requirement Polygon
                    val targetPath = Path()
                    val userPath = Path()

                    for (i in 0 until n) {
                        val angle = -PI / 2.0 + i * stepAngle
                        val axisEndX = (cx + maxR * cos(angle)).toFloat()
                        val axisEndY = (cy + maxR * sin(angle)).toFloat()

                        drawLine(
                            color = if (i == safeSelected) primaryColor.copy(alpha = 0.65f) else outlineColor.copy(alpha = 0.28f),
                            start = Offset(cx, cy),
                            end = Offset(axisEndX, axisEndY),
                            strokeWidth = if (i == safeSelected) 2.dp.toPx() else 1.dp.toPx()
                        )

                        val targetFraction = (axes[i].targetProficiencyPercent / 100f).coerceIn(0.1f, 1f)
                        val tx = (cx + maxR * targetFraction * cos(angle)).toFloat()
                        val ty = (cy + maxR * targetFraction * sin(angle)).toFloat()
                        if (i == 0) targetPath.moveTo(tx, ty) else targetPath.lineTo(tx, ty)

                        val userFraction = (axes[i].resumeProficiencyPercent / 100f).coerceIn(0.08f, 1f)
                        val ux = (cx + maxR * userFraction * cos(angle)).toFloat()
                        val uy = (cy + maxR * userFraction * sin(angle)).toFloat()
                        if (i == 0) userPath.moveTo(ux, uy) else userPath.lineTo(ux, uy)

                        val lx = (cx + (maxR + 24.dp.toPx()) * cos(angle)).toFloat()
                        val ly = (cy + (maxR + 22.dp.toPx()) * sin(angle)).toFloat() + 4.dp.toPx()
                        val label = if (axes[i].skillName.length > 11) axes[i].skillName.take(10) + "…" else axes[i].skillName
                        drawContext.canvas.nativeCanvas.drawText(label, lx, ly, textPaint)
                    }
                    targetPath.close()
                    userPath.close()

                    // Target Role Polygon
                    drawPath(
                        path = targetPath,
                        color = SalaryPurple.copy(alpha = 0.12f)
                    )
                    drawPath(
                        path = targetPath,
                        color = SalaryPurple,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )

                    // Candidate Current Skills Polygon
                    drawPath(
                        path = userPath,
                        color = ScoreGreen.copy(alpha = 0.24f)
                    )
                    drawPath(
                        path = userPath,
                        color = ScoreGreen,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Vertex markers highlighting Missing vs Qualified
                    for (i in 0 until n) {
                        val angle = -PI / 2.0 + i * stepAngle
                        val userFraction = (axes[i].resumeProficiencyPercent / 100f).coerceIn(0.08f, 1f)
                        val ux = (cx + maxR * userFraction * cos(angle)).toFloat()
                        val uy = (cy + maxR * userFraction * sin(angle)).toFloat()
                        val isMissing = !axes[i].isMatched
                        drawCircle(
                            color = if (isMissing) ScoreRose else ScoreGreen,
                            radius = if (i == safeSelected) 6.dp.toPx() else 4.dp.toPx(),
                            center = Offset(ux, uy)
                        )
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ScoreGreen))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Your Current Skills", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(SalaryPurple))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Role Requirement", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ScoreRose))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Missing", style = MaterialTheme.typography.labelSmall)
            }

            // Interactive Axis Selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                axes.forEachIndexed { idx, req ->
                    FilterChip(
                        selected = idx == safeSelected,
                        onClick = { onSelectAxis(idx) },
                        label = {
                            Text(
                                text = if (req.isMatched) "✓ ${req.skillName}" else "! ${req.skillName}",
                                fontSize = 11.sp
                            )
                        },
                        modifier = Modifier.testTag("viz_radar_axis_$idx")
                    )
                }
            }

            if (activeReq != null) {
                val gapPoints = (activeReq.targetProficiencyPercent - activeReq.resumeProficiencyPercent).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (activeReq.isMatched) ScoreGreenContainer else ScoreRose.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viz_selected_axis_callout")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeReq.skillName} (${activeReq.category})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Your Skill: ${activeReq.resumeProficiencyPercent}% • Role Requirement: ${activeReq.targetProficiencyPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (activeReq.isMatched) "Qualified" else "-${gapPoints}% Gap",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (activeReq.isMatched) ScoreGreen else ScoreRose
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillGapBarComparisonChartCard(
    targetRole: String,
    requirements: List<IndustrySkillRequirement>
) {
    val rows = remember(requirements) { requirements.take(10) }
    val labelColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val subLabelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viz_bar_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = "Grouped Skill Gap Bar Chart",
                    tint = SalaryPurple,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Proficiency vs. Target Requirement Chart",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Side-by-side qualification deficit view for $targetRole",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val chartHeight = (rows.size * 42 + 12).coerceAtLeast(160).dp
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
                    .testTag("viz_bar_canvas")
            ) {
                val leftColWidth = 104.dp.toPx()
                val rightLabelWidth = 52.dp.toPx()
                val barAreaWidth = (size.width - leftColWidth - rightLabelWidth).coerceAtLeast(40f)
                val rowHeight = 42.dp.toPx()

                val namePaint = Paint().apply {
                    color = labelColorArgb
                    textSize = 11.sp.toPx()
                    isAntiAlias = true
                }
                val deltaPaint = Paint().apply {
                    color = subLabelColorArgb
                    textSize = 10.sp.toPx()
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                }

                rows.forEachIndexed { idx, req ->
                    val yTop = idx * rowHeight + 8.dp.toPx()
                    val label = if (req.skillName.length > 14) req.skillName.take(13) + "…" else req.skillName
                    drawContext.canvas.nativeCanvas.drawText(label, 0f, yTop + 14.dp.toPx(), namePaint)

                    // Background track
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.65f),
                        topLeft = Offset(leftColWidth, yTop),
                        size = Size(barAreaWidth, 10.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // User current proficiency bar
                    val userWidth = barAreaWidth * (req.resumeProficiencyPercent / 100f).coerceIn(0f, 1f)
                    if (userWidth > 0f) {
                        drawRoundRect(
                            color = if (req.isMatched) ScoreGreen else ScoreRose,
                            topLeft = Offset(leftColWidth, yTop),
                            size = Size(userWidth, 10.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }

                    // Target benchmark bar underneath
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.4f),
                        topLeft = Offset(leftColWidth, yTop + 13.dp.toPx()),
                        size = Size(barAreaWidth, 7.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    val targetWidth = barAreaWidth * (req.targetProficiencyPercent / 100f).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = SalaryPurple,
                        topLeft = Offset(leftColWidth, yTop + 13.dp.toPx()),
                        size = Size(targetWidth, 7.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )

                    val gap = (req.targetProficiencyPercent - req.resumeProficiencyPercent).coerceAtLeast(0)
                    val deltaText = if (req.isMatched) "✓ Fit" else "-$gap%"
                    drawContext.canvas.nativeCanvas.drawText(
                        deltaText,
                        size.width,
                        yTop + 14.dp.toPx(),
                        deltaPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun QualificationGapRowCard(
    requirement: IndustrySkillRequirement,
    onAcquireSkill: () -> Unit
) {
    val gap = (requirement.targetProficiencyPercent - requirement.resumeProficiencyPercent).coerceAtLeast(0)
    val isMatched = requirement.isMatched

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viz_qualification_row_${requirement.skillName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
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
                Icon(
                    imageVector = if (isMatched) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = if (isMatched) "Qualified" else "Missing Qualification",
                    tint = if (isMatched) ScoreGreen else ScoreRose,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = requirement.skillName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${requirement.category} • Current ${requirement.resumeProficiencyPercent}% vs Target ${requirement.targetProficiencyPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isMatched) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ScoreGreenContainer
                ) {
                    Text(
                        text = "Qualified",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ScoreGreen
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onAcquireSkill,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("viz_acquire_skill_${requirement.skillName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add (-$gap%)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VizMetricPill(
    label: String,
    value: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fgColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
