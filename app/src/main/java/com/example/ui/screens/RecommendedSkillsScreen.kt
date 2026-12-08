package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.example.data.model.CourseRecommendation
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.data.repository.RoleResumeAnalyzerEngine.TargetJobRequirementsComparison
import com.example.ui.ResumeViewModel
import com.example.ui.components.CourseRecommendationsSection
import com.example.ui.components.RecommendedSkillMaterialListItem
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer

@Composable
fun RecommendedSkillsScreen(
    viewModel: ResumeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val parsedResume by viewModel.parsedResumeState.collectAsState()
    val resumeText by viewModel.resumeInputText.collectAsState()
    val userSkills by viewModel.userSkillSetForGap.collectAsState()
    val selectedTargetTitles by viewModel.recommendedTargetJobTitles.collectAsState()
    val availableTargetTitles by viewModel.availableTargetJobTitles.collectAsState()
    val recommendedCourses by viewModel.recommendedCourses.collectAsState()
    val isCoursesLoading by viewModel.isCoursesLoading.collectAsState()
    val courseSource by viewModel.courseRecommendationSource.collectAsState()
    val courseError by viewModel.courseRecommendationError.collectAsState()
    val savedCourseIds by viewModel.savedCourseIds.collectAsState()
    val completedCourseSkills by viewModel.completedCourseSkills.collectAsState()

    val effectiveParsedSkills = remember(parsedResume, userSkills) {
        (parsedResume?.technicalSkills.orEmpty() +
            parsedResume?.softSkills.orEmpty() +
            userSkills)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val comparison = remember(selectedTargetTitles, effectiveParsedSkills, resumeText) {
        RoleResumeAnalyzerEngine.compareParsedSkillsAgainstTargetJobTitles(
            targetJobTitles = selectedTargetTitles,
            parsedSkills = effectiveParsedSkills,
            resumeText = resumeText
        )
    }

    val gapMatchedCourses = remember(comparison, recommendedCourses) {
        val gapNames = comparison.recommendedSkillsToLearn.map { it.skillName }
        if (recommendedCourses.isNotEmpty() && gapNames.none { gap ->
                recommendedCourses.none { it.skillCovered.equals(gap, true) }
            }
        ) {
            recommendedCourses
        } else {
            val primaryRole = comparison.targetJobTitles.firstOrNull() ?: "Software Engineer"
            val curated = RoleResumeAnalyzerEngine.getRoleMatchedCourses(
                targetRole = primaryRole,
                skillGaps = gapNames,
                matchedSkills = comparison.matchedSkills
            )
            (curated + recommendedCourses).distinctBy { "${it.courseName.lowercase()}_${it.platform.lowercase()}" }.take(6)
        }
    }

    RecommendedSkillsScreenContent(
        comparison = comparison,
        availableTargetTitles = availableTargetTitles,
        selectedTargetTitles = selectedTargetTitles,
        onToggleTargetTitle = { viewModel.toggleTargetJobTitleForComparison(it) },
        onAddCustomTargetTitle = { viewModel.addTargetJobTitleForComparison(it) },
        onMarkSkillLearned = { viewModel.markRecommendedSkillAsLearned(it) },
        recommendedCourses = gapMatchedCourses,
        isCoursesLoading = isCoursesLoading,
        courseSourceLabel = courseSource,
        courseErrorMessage = courseError,
        savedCourseIds = savedCourseIds,
        completedCourseSkills = completedCourseSkills,
        onRefreshCourses = {
            val primaryRole = comparison.targetJobTitles.firstOrNull() ?: "Software Engineer"
            viewModel.loadCoursesForGaps(
                targetRole = primaryRole,
                skillGaps = comparison.recommendedSkillsToLearn.map { it.skillName }
            )
        },
        onToggleSaveCourse = { course -> viewModel.toggleSaveCourse(course.id) },
        onCompleteCourseSkill = { course ->
            viewModel.completeCourseAndApplySkill(course)
            Toast.makeText(context, "Added ${course.skillCovered} to your skill profile!", Toast.LENGTH_SHORT).show()
        },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecommendedSkillsScreenContent(
    comparison: TargetJobRequirementsComparison,
    availableTargetTitles: List<String>,
    selectedTargetTitles: List<String>,
    onToggleTargetTitle: (String) -> Unit,
    onAddCustomTargetTitle: (String) -> Unit,
    onMarkSkillLearned: (String) -> Unit,
    recommendedCourses: List<CourseRecommendation> = RoleResumeAnalyzerEngine.getRoleMatchedCourses(
        targetRole = comparison.targetJobTitles.firstOrNull() ?: "Software Engineer",
        skillGaps = comparison.recommendedSkillsToLearn.map { it.skillName },
        matchedSkills = comparison.matchedSkills
    ),
    isCoursesLoading: Boolean = false,
    courseSourceLabel: String = "Curated Benchmark Catalog",
    courseErrorMessage: String? = null,
    savedCourseIds: Set<String> = emptySet(),
    completedCourseSkills: Set<String> = emptySet(),
    onRefreshCourses: (() -> Unit)? = null,
    onToggleSaveCourse: ((CourseRecommendation) -> Unit)? = null,
    onCompleteCourseSkill: ((CourseRecommendation) -> Unit)? = null,
    onBack: () -> Unit
) {
    var customRoleInput by remember { mutableStateOf("") }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recommended_skills_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Recommended Skills to Learn",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${comparison.recommendedSkillsToLearn.size} skill gap(s) across ${comparison.targetJobTitles.size} target job title(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("recommended_skills_back_button")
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
                    .testTag("recommended_skills_lazy_column"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "comparison_header") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Target Job Titles Benchmark",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Parsed resume skills: ${comparison.parsedSkills.size} • Matched requirements: ${comparison.matchedSkills.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (comparison.overallCoveragePercent >= 75) ScoreGreenContainer else ScoreAmberContainer
                                ) {
                                    Text(
                                        text = "${comparison.overallCoveragePercent}% Covered",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (comparison.overallCoveragePercent >= 75) ScoreGreen else ScoreAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableTargetTitles.forEachIndexed { idx, title ->
                                    val selected = selectedTargetTitles.any { it.equals(title, ignoreCase = true) }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleTargetTitle(title) },
                                        label = { Text(title, fontSize = 11.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.WorkOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("screen_target_title_chip_$idx")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customRoleInput,
                                    onValueChange = { customRoleInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("screen_target_title_input"),
                                    label = { Text("Add target job title") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val clean = customRoleInput.trim()
                                        if (clean.isNotBlank()) {
                                            onAddCustomTargetTitle(clean)
                                            customRoleInput = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .height(52.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("screen_add_target_title_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Role", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }
                    }
                }

                if (comparison.recommendedSkillsToLearn.isEmpty()) {
                    item(key = "all_covered") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recommended_skills_screen_empty"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ScoreGreenContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ScoreGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Great coverage! Your parsed resume already meets the common requirements for all selected target job titles.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ScoreGreen
                                )
                            }
                        }
                    }
                } else {
                    item(key = "list_title") {
                        Text(
                            text = "Recommended Skills to Learn (${comparison.recommendedSkillsToLearn.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    itemsIndexed(
                        items = comparison.recommendedSkillsToLearn,
                        key = { _, item -> item.skillName }
                    ) { index, skill ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            RecommendedSkillMaterialListItem(
                                index = index,
                                item = skill,
                                onMarkLearned = { onMarkSkillLearned(skill.skillName) }
                            )
                        }
                        if (index < comparison.recommendedSkillsToLearn.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }

                if (recommendedCourses.isNotEmpty() || onRefreshCourses != null) {
                    item(key = "recommended_courses_and_certs") {
                        Spacer(modifier = Modifier.height(6.dp))
                        CourseRecommendationsSection(
                            courses = recommendedCourses,
                            targetRole = comparison.targetJobTitles.firstOrNull() ?: "Target Role",
                            missingSkills = comparison.recommendedSkillsToLearn.map { it.skillName },
                            isLoading = isCoursesLoading,
                            sourceLabel = courseSourceLabel,
                            errorMessage = courseErrorMessage,
                            savedCourseIds = savedCourseIds,
                            completedSkills = completedCourseSkills,
                            onRefresh = onRefreshCourses,
                            onToggleSave = onToggleSaveCourse,
                            onMarkSkillCovered = onCompleteCourseSkill
                        )
                    }
                }
            }
        }
    }
}
