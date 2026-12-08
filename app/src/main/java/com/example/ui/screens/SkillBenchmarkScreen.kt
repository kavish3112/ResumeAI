package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer

enum class SkillBenchmarkFilter(val label: String) {
    ALL("All"),
    MATCHED("Matched"),
    GAPS("Skill Gaps")
}

private val DEFAULT_ROLE_PRESETS = listOf(
    "Senior Android Engineer",
    "AI / ML Engineer",
    "Full Stack Engineer",
    "DevOps / SRE",
    "Data Analyst",
    "Product Manager",
    "UI / UX Designer"
)

@Composable
fun SkillBenchmarkScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit,
    onOpenVisualizationScreen: (() -> Unit)? = null
) {
    val targetRole by viewModel.selectedGapJobTitle.collectAsState()
    val resumeText by viewModel.resumeInputText.collectAsState()
    val userSkills by viewModel.userSkillSetForGap.collectAsState()
    val parsedResume by viewModel.parsedResumeState.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    val effectiveRole = remember(targetRole, parsedResume, userProfile) {
        targetRole.ifBlank {
            parsedResume?.targetRole?.takeIf { it.isNotBlank() }
                ?: userProfile?.targetRole?.takeIf { it.isNotBlank() }
                ?: "Senior Android Engineer"
        }
    }

    val combinedExplicitSkills = remember(userSkills, parsedResume, userProfile) {
        (userSkills +
            parsedResume?.technicalSkills.orEmpty() +
            parsedResume?.softSkills.orEmpty() +
            userProfile?.skills.orEmpty())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val benchmarkProfile = remember(effectiveRole, resumeText, combinedExplicitSkills) {
        RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
            targetRoleHint = effectiveRole,
            resumeText = resumeText,
            explicitUserSkills = combinedExplicitSkills
        )
    }

    SkillBenchmarkScreenContent(
        benchmarkProfile = benchmarkProfile,
        rolePresets = DEFAULT_ROLE_PRESETS,
        onSelectRolePreset = { chosenRole ->
            val targetProfile = RoleResumeAnalyzerEngine.getIndustryBenchmarkProfile(
                targetRoleHint = chosenRole,
                resumeText = resumeText,
                explicitUserSkills = combinedExplicitSkills
            )
            viewModel.analyzeSkillGapForRole(
                roleTitle = chosenRole,
                requiredSkills = targetProfile.industryBenchmarks.map { it.skillName },
                currentSkills = combinedExplicitSkills
            )
        },
        onAddSkill = { newSkill ->
            val trimmed = newSkill.trim()
            if (trimmed.isNotBlank()) {
                val updated = (combinedExplicitSkills + trimmed).distinctBy { it.lowercase() }
                viewModel.analyzeSkillGapForRole(
                    roleTitle = effectiveRole,
                    requiredSkills = benchmarkProfile.industryBenchmarks.map { it.skillName },
                    currentSkills = updated
                )
            }
        },
        onOpenVisualizationScreen = onOpenVisualizationScreen,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkillBenchmarkScreenContent(
    benchmarkProfile: IndustryBenchmarkProfile,
    rolePresets: List<String> = DEFAULT_ROLE_PRESETS,
    onSelectRolePreset: (String) -> Unit = {},
    onAddSkill: (String) -> Unit = {},
    onOpenVisualizationScreen: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(SkillBenchmarkFilter.ALL) }
    var customSkillInput by remember { mutableStateOf("") }

    BackHandler { onBack() }

    val matchedCount = remember(benchmarkProfile) {
        benchmarkProfile.industryBenchmarks.count { it.isMatched }
    }
    val gapCount = remember(benchmarkProfile) {
        benchmarkProfile.industryBenchmarks.count { !it.isMatched }
    }

    val filteredBenchmarks = remember(benchmarkProfile, selectedFilter) {
        when (selectedFilter) {
            SkillBenchmarkFilter.ALL -> benchmarkProfile.industryBenchmarks
            SkillBenchmarkFilter.MATCHED -> benchmarkProfile.industryBenchmarks.filter { it.isMatched }
            SkillBenchmarkFilter.GAPS -> benchmarkProfile.industryBenchmarks.filter { !it.isMatched }
        }
    }

    val categoryProgress = remember(benchmarkProfile) {
        benchmarkProfile.industryBenchmarks
            .groupBy { it.category }
            .map { (category, items) ->
                val targetSum = items.sumOf { it.targetProficiencyPercent }.coerceAtLeast(1)
                val earnedSum = items.sumOf { minOf(it.resumeProficiencyPercent, it.targetProficiencyPercent) }
                val pct = ((earnedSum.toFloat() / targetSum) * 100f).toInt().coerceIn(0, 100)
                Triple(category, pct, "${items.count { it.isMatched }}/${items.size} matched")
            }
    }

    val animatedReadiness by animateFloatAsState(
        targetValue = (benchmarkProfile.overallReadinessPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "overall_readiness_progress"
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("skill_benchmark_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Skills vs. Industry Standard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${benchmarkProfile.targetRole} • ${benchmarkProfile.sector}",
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
                        modifier = Modifier.testTag("skill_benchmark_back_button")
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
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .testTag("skill_benchmark_lazy_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (onOpenVisualizationScreen != null) {
                    item(key = "open_visualizer_cta") {
                        OutlinedButton(
                            onClick = onOpenVisualizationScreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("benchmark_open_visualizer_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Plot Missing Qualifications in Data Visualizer", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 1. Hero Readiness & Progress Summary Card
                item(key = "hero_readiness") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("benchmark_hero_card"),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BarChart,
                                            contentDescription = "Industry Readiness",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Industry Alignment Score",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$matchedCount of ${benchmarkProfile.industryBenchmarks.size} benchmark skills covered",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
                                        text = "${benchmarkProfile.overallReadinessPercent}%",
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("benchmark_overall_percent"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (benchmarkProfile.overallReadinessPercent >= 70) {
                                            ScoreGreen
                                        } else {
                                            ScoreAmber
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            AnimatedSkillProgressTrack(
                                progress = animatedReadiness,
                                fillColor = if (benchmarkProfile.overallReadinessPercent >= 70) ScoreGreen else ScoreAmber,
                                trackHeight = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("benchmark_overall_progress_bar")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Extracted: ${benchmarkProfile.extractedResumeSkills.size} skills",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Remaining gaps: $gapCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (gapCount == 0) ScoreGreen else ScoreAmber
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Role switcher strip
                            Text(
                                text = "Compare against industry role benchmark:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rolePresets.forEach { preset ->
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
                                        modifier = Modifier.testTag(
                                            "role_preset_${preset.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Category Breakdown Progress Bars
                item(key = "category_progress") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_progress_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Domain Coverage Breakdown",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            categoryProgress.forEach { (categoryName, pct, countLabel) ->
                                val animatedCategory by animateFloatAsState(
                                    targetValue = pct / 100f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "cat_$categoryName"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = categoryName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "$pct% ($countLabel)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pct >= 70) ScoreGreen else ScoreAmber
                                        )
                                    }
                                    AnimatedSkillProgressTrack(
                                        progress = animatedCategory,
                                        fillColor = if (pct >= 70) ScoreGreen else MaterialTheme.colorScheme.primary,
                                        trackHeight = 8.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Extracted Resume Skills & Quick Add
                item(key = "extracted_skills_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("extracted_resume_skills_card"),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = ScoreGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Extracted Resume Skills (${benchmarkProfile.extractedResumeSkills.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (benchmarkProfile.bonusSkills.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "+${benchmarkProfile.bonusSkills.size} Bonus",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (benchmarkProfile.extractedResumeSkills.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "No resume skills extracted yet. Paste or scan your resume, or add skills below to compare against industry benchmarks.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    benchmarkProfile.extractedResumeSkills.forEach { skill ->
                                        val aligned = benchmarkProfile.industryBenchmarks.any { req ->
                                            req.isMatched && (
                                                req.skillName.equals(skill, true) ||
                                                    req.skillName.contains(skill, true) ||
                                                    skill.contains(req.skillName, true)
                                                )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (aligned) ScoreGreenContainer else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (aligned) "✓ $skill" else skill,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (aligned) FontWeight.Bold else FontWeight.Medium,
                                                color = if (aligned) ScoreGreen else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customSkillInput,
                                    onValueChange = { customSkillInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("benchmark_add_skill_input"),
                                    label = { Text("Add extracted or verified skill") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val cleaned = customSkillInput.trim()
                                        if (cleaned.isNotBlank()) {
                                            onAddSkill(cleaned)
                                            customSkillInput = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("benchmark_add_skill_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Skill",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }
                    }
                }

                // 4. Filter Header for Benchmark Progress Bars
                item(key = "benchmark_filter_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skill-by-Skill Progress Comparison",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filteredBenchmarks.size} shown",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Legend
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LegendDotLabel(color = ScoreGreen, label = "Your Resume")
                            LegendDotLabel(color = SalaryPurple, label = "Industry Standard")
                            LegendDotLabel(color = ScoreAmber, label = "Partial / Gap")
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkillBenchmarkFilter.entries.forEach { filter ->
                                val count = when (filter) {
                                    SkillBenchmarkFilter.ALL -> benchmarkProfile.industryBenchmarks.size
                                    SkillBenchmarkFilter.MATCHED -> matchedCount
                                    SkillBenchmarkFilter.GAPS -> gapCount
                                }
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text("${filter.label} ($count)") },
                                    modifier = Modifier.testTag("benchmark_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 5. Dual Progress Bar Rows per Industry-Standard Skill
                if (filteredBenchmarks.isEmpty()) {
                    item(key = "empty_filtered") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = "No skills match the selected filter.",
                                modifier = Modifier.padding(18.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredBenchmarks,
                        key = { _, req -> req.skillName }
                    ) { index, requirement ->
                        IndustrySkillProgressBarCard(
                            rank = index + 1,
                            requirement = requirement,
                            onQuickAddSkill = { onAddSkill(requirement.skillName) }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun IndustrySkillProgressBarCard(
    rank: Int,
    requirement: IndustrySkillRequirement,
    onQuickAddSkill: () -> Unit
) {
    val animatedResume by animateFloatAsState(
        targetValue = (requirement.resumeProficiencyPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "resume_${requirement.skillName}"
    )
    val animatedBenchmark by animateFloatAsState(
        targetValue = (requirement.targetProficiencyPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bench_${requirement.skillName}"
    )

    val statusColor = when {
        requirement.isMatched -> ScoreGreen
        requirement.resumeProficiencyPercent > 0 -> ScoreAmber
        else -> ScoreAmber
    }
    val statusContainer = when {
        requirement.isMatched -> ScoreGreenContainer
        else -> ScoreAmberContainer
    }
    val statusText = when {
        requirement.isMatched -> "Matched"
        requirement.resumeProficiencyPercent > 0 -> "Partial"
        else -> "Gap"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_progress_row_${requirement.skillName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$rank",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = requirement.skillName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = requirement.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (requirement.isMatched) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = statusText,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Resume extracted skill bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Resume Coverage",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${requirement.resumeProficiencyPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (requirement.isMatched) ScoreGreen else ScoreAmber
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedSkillProgressTrack(
                progress = animatedResume,
                fillColor = if (requirement.isMatched) ScoreGreen else ScoreAmber,
                trackHeight = 8.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Industry standard target bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Industry Standard Target",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${requirement.targetProficiencyPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SalaryPurple
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedSkillProgressTrack(
                progress = animatedBenchmark,
                fillColor = SalaryPurple,
                trackHeight = 6.dp,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = !requirement.isMatched) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onQuickAddSkill,
                            modifier = Modifier.testTag(
                                "quick_add_skill_${requirement.skillName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark as Verified in Resume", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedSkillProgressTrack(
    progress: Float,
    fillColor: Color,
    trackHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(trackHeight)
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = clamped)
                    .height(trackHeight)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(fillColor)
            )
        }
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
