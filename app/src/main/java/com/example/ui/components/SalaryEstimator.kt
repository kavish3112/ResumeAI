package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SalaryEstimation
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.ResumeViewModel
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import java.text.NumberFormat
import java.util.Locale

private val EXPERIENCE_LEVEL_OPTIONS = listOf(
    "Entry Level (0-2 Yrs)",
    "Mid Level (3-5 Yrs)",
    "Senior (6-8 Yrs)",
    "Lead / Principal (9+ Yrs)",
    "Executive / Director"
)

private val LOCATION_PRESET_OPTIONS = listOf(
    "United States (Remote)",
    "San Francisco, CA",
    "New York, NY",
    "Seattle, WA",
    "Austin, TX",
    "London, UK"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaryEstimator(
    viewModel: ResumeViewModel,
    modifier: Modifier = Modifier
) {
    val role by viewModel.salaryEstimatorRole.collectAsState()
    val experienceLevel by viewModel.salaryEstimatorExperience.collectAsState()
    val location by viewModel.salaryEstimatorLocation.collectAsState()
    val jobTitles by viewModel.salaryEstimatorJobTitles.collectAsState()
    val skills by viewModel.salaryEstimatorSkills.collectAsState()
    val salaryResult by viewModel.salaryEstimatorResult.collectAsState()
    val sourceBadge by viewModel.salaryEstimatorSourceBadge.collectAsState()
    val isLoading by viewModel.isSalaryEstimatorLoading.collectAsState()

    var roleInput by remember(role) { mutableStateOf(role) }
    var selectedExperience by remember(experienceLevel) { mutableStateOf(experienceLevel) }
    var locationInput by remember(location) { mutableStateOf(location) }
    var newSkillInput by remember { mutableStateOf("") }
    var isAddingSkill by remember { mutableStateOf(false) }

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
                        text = "Analyzes resume job titles, experience level & skills with Gemini AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        viewModel.calculateSalaryEstimateFromExternalApi(
                            parsedExperience = selectedExperience,
                            location = locationInput,
                            role = roleInput,
                            skills = skills,
                            jobTitles = jobTitles
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("refresh_salary_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Recalculate",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sync Job Titles & Experience directly from Resume
            OutlinedButton(
                onClick = { viewModel.syncSalaryEstimatorFromResume() },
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

            // Extracted Resume Job Titles Selector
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
                                viewModel.querySalaryEstimator(
                                    role = detectedTitle,
                                    skills = skills,
                                    experienceLevel = selectedExperience,
                                    jobTitles = jobTitles
                                )
                            },
                            label = { Text(detectedTitle, fontSize = 12.sp) },
                            modifier = Modifier.testTag("salary_role_chip_$idx")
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
                            viewModel.calculateSalaryEstimateFromExternalApi(
                                parsedExperience = option,
                                location = locationInput,
                                role = roleInput,
                                skills = skills,
                                jobTitles = jobTitles
                            )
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
                        modifier = Modifier.testTag("salary_experience_chip_$idx")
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
                            viewModel.calculateSalaryEstimateFromExternalApi(
                                parsedExperience = selectedExperience,
                                location = preset,
                                role = roleInput,
                                skills = skills,
                                jobTitles = jobTitles
                            )
                        },
                        label = { Text(preset, fontSize = 12.sp) },
                        modifier = Modifier.testTag("salary_location_chip_$idx")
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
                    text = "Skills Used for Evaluation (${skills.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isAddingSkill) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clickable { isAddingSkill = true }
                            .testTag("add_skill_trigger")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Add Skill", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                                viewModel.addSalarySkill(newSkillInput)
                                newSkillInput = ""
                                isAddingSkill = false
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add")
                    }
                    IconButton(onClick = { isAddingSkill = false }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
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
                        onClick = { /* Keep active */ },
                        label = { Text(skill, fontSize = 12.sp) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $skill",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { viewModel.removeSalarySkill(skill) }
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = SalaryPurpleContainer.copy(alpha = 0.5f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // External Salary API Calculation Button
            OutlinedButton(
                onClick = {
                    viewModel.calculateSalaryEstimateFromExternalApi(
                        parsedExperience = selectedExperience,
                        location = locationInput,
                        role = roleInput,
                        skills = skills,
                        jobTitles = jobTitles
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
                    contentDescription = "Query external salary API",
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

            // Query Action Button (AI)
            Button(
                onClick = {
                    viewModel.querySalaryEstimator(
                        role = roleInput,
                        skills = skills,
                        experienceLevel = selectedExperience,
                        jobTitles = jobTitles,
                        location = locationInput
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
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Calculating Market Salary...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Query Market Salary with AI", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Salary Results
            salaryResult?.let { result ->
                Spacer(modifier = Modifier.height(16.dp))
                SalaryResultCard(
                    result = result,
                    evaluatedRole = roleInput,
                    evaluatedExperience = selectedExperience,
                    evaluatedLocation = locationInput,
                    sourceBadge = sourceBadge,
                    resumeJobTitles = jobTitles
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalaryResultCard(
    result: SalaryEstimation,
    evaluatedRole: String,
    evaluatedExperience: String,
    evaluatedLocation: String,
    sourceBadge: String?,
    resumeJobTitles: List<String>
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_result_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sourceBadge?.uppercase() ?: "ESTIMATED MARKET RANGE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ScoreGreenContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = ScoreGreen, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = result.demandLevel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ScoreGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Median Salary Callout
            Text(
                text = "${formatter.format(result.medianSalary)} / yr",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SalaryPurple
            )
            Text(
                text = "Role: ${evaluatedRole.ifBlank { "Target Role" }} • $evaluatedExperience • ${evaluatedLocation.ifBlank { "US Remote" }}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (resumeJobTitles.isNotEmpty()) {
                Text(
                    text = "Resume titles factored: ${resumeJobTitles.take(3).joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Range Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min: ${formatter.format(result.minSalary)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Max: ${formatter.format(result.maxSalary)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                SalaryPurple.copy(alpha = 0.4f),
                                SalaryPurple,
                                ScoreGreen
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Top Paying Skills
            if (result.topPayingSkills.isNotEmpty()) {
                Text(
                    text = "Top Paying Skills in this Domain:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    result.topPayingSkills.forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ScoreGreenContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "★ $skill",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ScoreGreen
                            )
                        }
                    }
                }
            }

            if (result.salaryBoostPotential.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SalaryPurpleContainer.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = SalaryPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = result.salaryBoostPotential,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SalaryPurple
                        )
                    }
                }
            }

            if (result.marketInsight.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = result.marketInsight,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            FiveYearSalaryTrendChart(
                baseMedianSalary = result.medianSalary,
                targetRole = evaluatedRole
            )
        }
    }
}

@Composable
private fun FiveYearSalaryTrendChart(
    baseMedianSalary: Int,
    targetRole: String
) {
    val projection = remember(baseMedianSalary) {
        ResumeQualityEngine.buildFiveYearSalaryProjection(baseMedianSalary)
    }
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_trend_chart_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "5-Year Projected Salary Trend",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Projected growth for ${targetRole.ifBlank { "Target Role" }} (Standard vs Upskilled AI/Cloud track)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ScoreGreen))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Upskilled (+9.5%/yr)", style = MaterialTheme.typography.labelSmall, color = ScoreGreen, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SalaryPurple))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Standard (+5%/yr)", style = MaterialTheme.typography.labelSmall, color = SalaryPurple)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .testTag("salary_trend_chart_canvas")
            ) {
                val padTop = 18.dp.toPx()
                val padBottom = 22.dp.toPx()
                val padSide = 20.dp.toPx()
                val chartW = (size.width - padSide * 2f).coerceAtLeast(10f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(10f)

                val minVal = projection.first().second.first.toFloat() * 0.92f
                val maxVal = projection.last().second.second.toFloat() * 1.04f
                val span = (maxVal - minVal).coerceAtLeast(1000f)

                for (i in 0..3) {
                    val y = padTop + chartH * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padSide, y),
                        end = Offset(size.width - padSide, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                val stepX = chartW / (projection.size - 1).coerceAtLeast(1)
                val stdPath = Path()
                val upskillPath = Path()
                val areaPath = Path()

                val labelPaint = Paint().apply {
                    color = labelColorArgb
                    textSize = 9.5.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val valPaint = Paint().apply {
                    color = ScoreGreen.toArgb()
                    textSize = 9.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }

                projection.forEachIndexed { idx, (yearLabel, pair) ->
                    val (stdSal, upSal) = pair
                    val x = padSide + idx * stepX
                    val yStd = padTop + chartH * (1f - ((stdSal - minVal) / span))
                    val yUp = padTop + chartH * (1f - ((upSal - minVal) / span))

                    if (idx == 0) {
                        stdPath.moveTo(x, yStd)
                        upskillPath.moveTo(x, yUp)
                        areaPath.moveTo(x, padTop + chartH)
                        areaPath.lineTo(x, yUp)
                    } else {
                        val prevX = padSide + (idx - 1) * stepX
                        val prevStd = padTop + chartH * (1f - ((projection[idx - 1].second.first - minVal) / span))
                        val prevUp = padTop + chartH * (1f - ((projection[idx - 1].second.second - minVal) / span))
                        val midX = (prevX + x) / 2f
                        stdPath.cubicTo(midX, prevStd, midX, yStd, x, yStd)
                        upskillPath.cubicTo(midX, prevUp, midX, yUp, x, yUp)
                        areaPath.cubicTo(midX, prevUp, midX, yUp, x, yUp)
                    }
                    if (idx == projection.lastIndex) {
                        areaPath.lineTo(x, padTop + chartH)
                        areaPath.close()
                    }
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(ScoreGreen.copy(alpha = 0.22f), ScoreGreen.copy(alpha = 0.01f)),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )
                drawPath(
                    path = stdPath,
                    color = SalaryPurple,
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                )
                drawPath(
                    path = upskillPath,
                    color = ScoreGreen,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )

                projection.forEachIndexed { idx, (yearLabel, pair) ->
                    val (stdSal, upSal) = pair
                    val x = padSide + idx * stepX
                    val yStd = padTop + chartH * (1f - ((stdSal - minVal) / span))
                    val yUp = padTop + chartH * (1f - ((upSal - minVal) / span))
                    drawCircle(color = SalaryPurple, radius = 3.5.dp.toPx(), center = Offset(x, yStd))
                    drawCircle(color = ScoreGreen, radius = 4.5.dp.toPx(), center = Offset(x, yUp))
                    drawContext.canvas.nativeCanvas.drawText(yearLabel, x, size.height - 4.dp.toPx(), labelPaint)
                    drawContext.canvas.nativeCanvas.drawText("$${upSal / 1000}k", x, (yUp - 8.dp.toPx()).coerceAtLeast(10.dp.toPx()), valPaint)
                }
            }
        }
    }
}
