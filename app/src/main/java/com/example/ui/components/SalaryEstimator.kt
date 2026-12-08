package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.RoleSalaryComparisonItem
import com.example.data.model.SalaryEstimation
import com.example.data.model.SalaryEstimatorUiState
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreRose

private val EXPERIENCE_LEVEL_OPTIONS = listOf(
    "Entry Level (0-2 Yrs)",
    "Mid Level (3-5 Yrs)",
    "Senior (6-8 Yrs)",
    "Lead / Principal (9+ Yrs)",
    "Executive / Director"
)

private val QUICK_ROLE_SUGGESTIONS = listOf(
    "Senior Software Engineer",
    "Senior Android Engineer",
    "Full Stack Engineer",
    "AI / ML Engineer",
    "DevOps / SRE",
    "Product Manager"
)

private val LOCATION_PRESET_OPTIONS = listOf(
    "United States (Remote)",
    "San Francisco, CA",
    "New York, NY",
    "Seattle, WA",
    "Austin, TX",
    "London, UK"
)

@Composable
fun SalaryEstimator(
    viewModel: ResumeViewModel,
    onOpenFullDashboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val role by viewModel.salaryEstimatorRole.collectAsStateWithLifecycle()
    val experienceLevel by viewModel.salaryEstimatorExperience.collectAsStateWithLifecycle()
    val location by viewModel.salaryEstimatorLocation.collectAsStateWithLifecycle()
    val jobTitles by viewModel.salaryEstimatorJobTitles.collectAsStateWithLifecycle()
    val skills by viewModel.salaryEstimatorSkills.collectAsStateWithLifecycle()
    val recommendedRoles by viewModel.recommendedTargetJobTitles.collectAsStateWithLifecycle()
    val salaryResult by viewModel.salaryEstimatorResult.collectAsStateWithLifecycle()
    val sourceBadge by viewModel.salaryEstimatorSourceBadge.collectAsStateWithLifecycle()
    val isLoading by viewModel.isSalaryEstimatorLoading.collectAsStateWithLifecycle()
    val uiState by viewModel.salaryEstimatorUiState.collectAsStateWithLifecycle()
    val savedAnalyses by viewModel.savedAnalyses.collectAsStateWithLifecycle()
    val salaryHistory by viewModel.salaryEstimateHistory.collectAsStateWithLifecycle()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SalaryEstimatorContent(
            role = role,
            experienceLevel = experienceLevel,
            location = location,
            jobTitles = jobTitles,
            skills = skills,
            salaryResult = salaryResult,
            sourceBadge = sourceBadge,
            isLoading = isLoading,
            uiState = uiState,
            recommendedRoles = recommendedRoles,
            onOpenFullDashboard = onOpenFullDashboard,
            onSyncFromResume = { viewModel.syncSalaryEstimatorFromResume() },
            onAddSkill = { viewModel.addSalarySkill(it) },
            onRemoveSkill = { viewModel.removeSalarySkill(it) },
            onQueryGeminiSalary = { selectedRole, selectedExp, selectedLoc, selectedSkills, titles ->
                viewModel.querySalaryEstimator(
                    role = selectedRole,
                    skills = selectedSkills,
                    experienceLevel = selectedExp,
                    jobTitles = titles,
                    location = selectedLoc,
                    recommendedRoles = viewModel.resolvedRecommendedRolesForSalary(selectedRole, selectedSkills)
                )
            },
            onQueryExternalSalaryApi = { selectedRole, selectedExp, selectedLoc, selectedSkills, titles ->
                viewModel.calculateSalaryEstimateFromExternalApi(
                    parsedExperience = selectedExp,
                    location = selectedLoc,
                    role = selectedRole,
                    skills = selectedSkills,
                    jobTitles = titles
                )
            }
        )

        if (salaryHistory.isNotEmpty() || savedAnalyses.isNotEmpty()) {
            CareerProgressTrackerCard(
                analyses = savedAnalyses,
                salaryHistory = salaryHistory,
                onDeleteSalaryRecord = { id -> viewModel.deleteSalaryEstimateRecord(id) },
                onClearSalaryHistory = { viewModel.clearSalaryEstimateHistory() },
                onSelectSalaryRecord = { record -> viewModel.applySavedSalaryEstimate(record) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaryEstimatorContent(
    role: String,
    experienceLevel: String,
    location: String,
    jobTitles: List<String>,
    skills: List<String>,
    salaryResult: SalaryEstimation?,
    sourceBadge: String?,
    isLoading: Boolean,
    uiState: SalaryEstimatorUiState,
    onSyncFromResume: () -> Unit,
    onAddSkill: (String) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onQueryGeminiSalary: (
        role: String,
        experienceLevel: String,
        location: String,
        skills: List<String>,
        jobTitles: List<String>
    ) -> Unit,
    onQueryExternalSalaryApi: (
        role: String,
        experienceLevel: String,
        location: String,
        skills: List<String>,
        jobTitles: List<String>
    ) -> Unit,
    recommendedRoles: List<String> = emptyList(),
    onOpenFullDashboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var roleInput by remember(role) { mutableStateOf(role) }
    var selectedExperience by remember(experienceLevel) { mutableStateOf(experienceLevel) }
    var locationInput by remember(location) { mutableStateOf(location) }
    var newSkillInput by remember { mutableStateOf("") }
    var isAddingSkill by remember { mutableStateOf(false) }

    val effectiveResult = when (uiState) {
        is SalaryEstimatorUiState.Success -> uiState.estimate
        else -> salaryResult
    }
    val effectiveSourceBadge = when (uiState) {
        is SalaryEstimatorUiState.Success -> uiState.sourceBadge
        else -> sourceBadge
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_estimator_component"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SalaryPurpleContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = SalaryPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Market Salary Estimator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Real-time Gemini market trends for your role & experience level",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        onQueryGeminiSalary(
                            roleInput,
                            selectedExperience,
                            locationInput,
                            skills,
                            jobTitles
                        )
                    },
                    enabled = !isLoading && roleInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_salary_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Gemini salary estimate",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (onOpenFullDashboard != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenFullDashboard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_salary_dashboard_cta")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = SalaryPurple
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Full Salary & Market Dashboard",
                        fontWeight = FontWeight.Bold,
                        color = SalaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sync Job Titles & Experience directly from Resume
            OutlinedButton(
                onClick = onSyncFromResume,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_salary_from_resume_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = "Extract job titles and experience from resume",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Auto-Extract Titles & Experience from Resume",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Job Title Input
            OutlinedTextField(
                value = roleInput,
                onValueChange = { roleInput = it },
                label = { Text("Target Job Role / Title") },
                placeholder = { Text("e.g. Senior Android Engineer") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.WorkOutline,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_role_input"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            // Extracted Resume Job Titles OR Quick Role Selector
            if (jobTitles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Job Titles Found in Resume:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    jobTitles.forEachIndexed { idx, detectedTitle ->
                        FilterChip(
                            selected = roleInput.equals(detectedTitle, ignoreCase = true),
                            onClick = {
                                roleInput = detectedTitle
                                onQueryGeminiSalary(
                                    detectedTitle,
                                    selectedExperience,
                                    locationInput,
                                    skills,
                                    jobTitles
                                )
                            },
                            label = { Text(detectedTitle, fontSize = 12.sp) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("salary_role_chip_$idx")
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Popular Role Benchmarks:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_ROLE_SUGGESTIONS.forEachIndexed { idx, suggestion ->
                        FilterChip(
                            selected = roleInput.equals(suggestion, ignoreCase = true),
                            onClick = {
                                roleInput = suggestion
                                onQueryGeminiSalary(
                                    suggestion,
                                    selectedExperience,
                                    locationInput,
                                    skills,
                                    jobTitles
                                )
                            },
                            label = { Text(suggestion, fontSize = 12.sp) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("salary_quick_role_chip_$idx")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Experience Level Selector
            Text(
                text = "Experience Level:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EXPERIENCE_LEVEL_OPTIONS.forEachIndexed { idx, option ->
                    val isSelected = selectedExperience.equals(option, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedExperience = option
                            if (roleInput.isNotBlank()) {
                                onQueryGeminiSalary(
                                    roleInput,
                                    option,
                                    locationInput,
                                    skills,
                                    jobTitles
                                )
                            }
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(option, fontSize = 12.sp) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("salary_experience_chip_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Location Input + Regional Market Presets
            OutlinedTextField(
                value = locationInput,
                onValueChange = { locationInput = it },
                label = { Text("Geographic Market / Location") },
                placeholder = { Text("e.g. San Francisco, CA or Remote") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_location_input"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("salary_location_presets_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LOCATION_PRESET_OPTIONS.forEachIndexed { idx, preset ->
                    val isSelected = locationInput.equals(preset, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            locationInput = preset
                            onQueryExternalSalaryApi(
                                roleInput,
                                selectedExperience,
                                preset,
                                skills,
                                jobTitles
                            )
                        },
                        label = { Text(preset, fontSize = 12.sp) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("salary_location_chip_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Skills Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skills Factored In (${skills.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isAddingSkill) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { isAddingSkill = true }
                            .testTag("add_skill_trigger")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add Skill",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (isAddingSkill) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSkillInput,
                        onValueChange = { newSkillInput = it },
                        placeholder = { Text("e.g. AWS, GraphQL, Docker") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_skill_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (newSkillInput.isNotBlank()) {
                                onAddSkill(newSkillInput)
                                newSkillInput = ""
                                isAddingSkill = false
                            }
                        },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add")
                    }
                    IconButton(
                        onClick = { isAddingSkill = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel add skill")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Skill Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                skills.forEach { skill ->
                    InputChip(
                        selected = true,
                        onClick = { onRemoveSkill(skill) },
                        label = { Text(skill, fontSize = 12.sp) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $skill",
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = SalaryPurpleContainer.copy(alpha = 0.5f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // External Salary API Calculation Button
            OutlinedButton(
                onClick = {
                    onQueryExternalSalaryApi(
                        roleInput,
                        selectedExperience,
                        locationInput,
                        skills,
                        jobTitles
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("query_external_salary_api_button"),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading && roleInput.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = SalaryPurple
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calculate via External Salary API",
                    fontWeight = FontWeight.Bold,
                    color = SalaryPurple
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Primary Action Button (Gemini Real-Time Market Trends)
            Button(
                onClick = {
                    onQueryGeminiSalary(
                        roleInput,
                        selectedExperience,
                        locationInput,
                        skills,
                        jobTitles
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("query_salary_ai_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalaryPurple),
                enabled = !isLoading && roleInput.isNotBlank()
            ) {
                if (isLoading || uiState is SalaryEstimatorUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyzing Live Market Trends...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Estimate Market Salary with Gemini", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            when (uiState) {
                is SalaryEstimatorUiState.Loading -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SalaryPurpleContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_estimator_loading_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = SalaryPurple
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Querying Gemini Live Compensation Trends",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Calibrating $roleInput ($selectedExperience) in ${locationInput.ifBlank { "US Remote" }}...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is SalaryEstimatorUiState.Error -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_estimator_error_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ScoreRose.copy(alpha = 0.10f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Salary estimation error",
                                    tint = ScoreRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Gemini Salary Estimate Failed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreRose
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    onQueryGeminiSalary(
                                        roleInput,
                                        selectedExperience,
                                        locationInput,
                                        skills,
                                        jobTitles
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("salary_estimator_retry_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Gemini Estimate", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is SalaryEstimatorUiState.Idle -> {
                    if (effectiveResult == null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_estimator_idle_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Insights,
                                    contentDescription = null,
                                    tint = SalaryPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Confirm your target role and experience level above, then tap Estimate Market Salary with Gemini for real-time 2026 compensation percentiles and market drivers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is SalaryEstimatorUiState.Success -> Unit
            }

            if (recommendedRoles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Recommended Job Roles Compared Against Resume:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recommendedRoles.take(4).forEachIndexed { idx, recRole ->
                        FilterChip(
                            selected = roleInput.equals(recRole, ignoreCase = true),
                            onClick = {
                                roleInput = recRole
                                onQueryGeminiSalary(
                                    recRole,
                                    selectedExperience,
                                    locationInput,
                                    skills,
                                    jobTitles
                                )
                            },
                            label = { Text(recRole, fontSize = 12.sp) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("salary_recommended_role_chip_$idx")
                        )
                    }
                }
            }

            // Salary Dashboard Results (shown on Success or synced External API estimate when not in Error)
            if (uiState !is SalaryEstimatorUiState.Error && effectiveResult != null) {
                Spacer(modifier = Modifier.height(16.dp))
                SalaryMarketDashboardCard(
                    result = effectiveResult,
                    evaluatedRole = roleInput,
                    evaluatedExperience = selectedExperience,
                    evaluatedLocation = locationInput,
                    sourceBadge = effectiveSourceBadge,
                    resumeJobTitles = jobTitles,
                    onSelectRecommendedRole = { benchmark: RoleSalaryComparisonItem ->
                        roleInput = benchmark.roleTitle
                        onQueryGeminiSalary(
                            benchmark.roleTitle,
                            selectedExperience,
                            locationInput,
                            skills,
                            jobTitles
                        )
                    }
                )
            }
        }
    }
}
