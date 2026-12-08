package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CourseRecommendation
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose

enum class CourseFilterMode(val label: String) {
    ALL("All"),
    CERTIFICATIONS("Certifications"),
    FREE_AUDIT("Free / Audit"),
    SAVED("Saved")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseRecommendationsSection(
    courses: List<CourseRecommendation>,
    modifier: Modifier = Modifier,
    targetRole: String = "",
    missingSkills: List<String> = emptyList(),
    isLoading: Boolean = false,
    sourceLabel: String = "",
    errorMessage: String? = null,
    savedCourseIds: Set<String> = emptySet(),
    completedSkills: Set<String> = emptySet(),
    onRefresh: (() -> Unit)? = null,
    onToggleSave: ((CourseRecommendation) -> Unit)? = null,
    onMarkSkillCovered: ((CourseRecommendation) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedPlatformFilter by remember { mutableStateOf("All") }
    var selectedMode by remember { mutableStateOf(CourseFilterMode.ALL) }
    var selectedSkillFilter by remember { mutableStateOf("All") }

    val platforms = remember(courses) {
        listOf("All") + courses.map { it.platform.trim() }.filter { it.isNotBlank() }.distinct()
    }

    val skillChoices = remember(courses, missingSkills) {
        val fromCourses = courses.map { it.skillCovered.trim() }.filter { it.isNotBlank() }
        val all = (missingSkills + fromCourses).distinctBy { it.lowercase() }
        if (all.size > 1) listOf("All") + all.take(8) else emptyList()
    }

    val certificationCount = remember(courses) {
        courses.count {
            it.certificationName.isNotBlank() || it.recommendationType.contains("Cert", ignoreCase = true)
        }
    }

    val filteredCourses = remember(
        courses,
        selectedPlatformFilter,
        selectedMode,
        selectedSkillFilter,
        savedCourseIds
    ) {
        courses.filter { course ->
            val platformOk = selectedPlatformFilter == "All" ||
                course.platform.equals(selectedPlatformFilter, ignoreCase = true)
            val modeOk = when (selectedMode) {
                CourseFilterMode.ALL -> true
                CourseFilterMode.CERTIFICATIONS ->
                    course.certificationName.isNotBlank() || course.recommendationType.contains("Cert", ignoreCase = true)
                CourseFilterMode.FREE_AUDIT -> course.isFree
                CourseFilterMode.SAVED -> savedCourseIds.contains(course.id)
            }
            val skillOk = selectedSkillFilter == "All" ||
                course.skillCovered.equals(selectedSkillFilter, ignoreCase = true) ||
                course.courseName.contains(selectedSkillFilter, ignoreCase = true)
            platformOk && modeOk && skillOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("course_recommendations_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = "Personalized Courses and Certifications",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Personalized Courses & Certifications",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = buildString {
                            if (targetRole.isNotBlank()) {
                                append("Tailored for $targetRole • ")
                            }
                            append("${courses.size} courses • $certificationCount certifications")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (onRefresh != null) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("refresh_courses_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh course recommendations",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLoading) "Updating" else "Refresh",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Engine Source & Gap Summary Pill Bar
        if (sourceLabel.isNotBlank() || missingSkills.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (missingSkills.isNotEmpty()) {
                                "Targeting ${missingSkills.take(3).joinToString(", ")}"
                            } else {
                                "Aligned to your target role benchmarks"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sourceLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sourceLabel.contains("Gemini", true)) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                ScoreGreenContainer
                            }
                        ) {
                            Text(
                                text = sourceLabel,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("course_source_badge"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sourceLabel.contains("Gemini", true)) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    ScoreGreen
                                }
                            )
                        }
                    }
                }
            }
        }

        // Non-blocking fallback or error notice with Retry
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ScoreAmberContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("course_recommendation_notice")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ScoreAmber,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRefresh != null) {
                        TextButton(onClick = onRefresh) {
                            Text("Retry AI", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Platform Filter Chips
        if (platforms.size > 2) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Learning Platforms:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    platforms.forEach { platform ->
                        val slug = platform.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        FilterChip(
                            selected = selectedPlatformFilter == platform,
                            onClick = { selectedPlatformFilter = platform },
                            label = { Text(platform, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("platform_filter_chip_$slug")
                        )
                    }
                }
            }
        }

        // Format & Cost Filter Row (All / Certifications / Free / Saved)
        if (courses.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CourseFilterMode.entries.forEach { mode ->
                    val label = when (mode) {
                        CourseFilterMode.CERTIFICATIONS -> "${mode.label} ($certificationCount)"
                        CourseFilterMode.SAVED -> "${mode.label} (${savedCourseIds.size})"
                        else -> mode.label
                    }
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("course_mode_chip_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Skill Gap Focus Filter Row
        if (skillChoices.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                skillChoices.forEach { skill ->
                    val slug = skill.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                    FilterChip(
                        selected = selectedSkillFilter.equals(skill, ignoreCase = true),
                        onClick = { selectedSkillFilter = skill },
                        label = {
                            Text(
                                text = if (skill == "All") "All Skill Gaps" else skill,
                                fontSize = 11.sp
                            )
                        },
                        modifier = Modifier.testTag("gap_filter_chip_$slug")
                    )
                }
            }
        }

        if (courses.isEmpty() && !isLoading) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Generate tailored courses and industry certifications for your detected skill gaps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onRefresh != null) {
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("load_gap_courses_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Personalized Courses & Certifications", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (filteredCourses.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("course_filter_empty_state"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "No courses match the active filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            selectedPlatformFilter = "All"
                            selectedMode = CourseFilterMode.ALL
                            selectedSkillFilter = "All"
                        },
                        modifier = Modifier.testTag("reset_course_filters_button")
                    ) {
                        Text("Reset Filters", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Course Cards
            filteredCourses.forEachIndexed { index, course ->
                val isSaved = savedCourseIds.contains(course.id)
                val isCovered = completedSkills.any { it.equals(course.skillCovered, ignoreCase = true) }
                CourseCard(
                    index = index + 1,
                    course = course,
                    isSaved = isSaved,
                    isSkillCovered = isCovered,
                    onOpen = {
                        openExternalLearningUrl(context, course.courseUrl, course.courseName)
                    },
                    onOpenCertification = if (course.certificationName.isNotBlank()) {
                        {
                            val certLink = course.certificationUrl.ifBlank { course.courseUrl }
                            openExternalLearningUrl(context, certLink, course.certificationName)
                        }
                    } else null,
                    onToggleSave = onToggleSave?.let { cb -> { cb(course) } },
                    onMarkSkillCovered = onMarkSkillCovered?.let { cb -> { cb(course) } }
                )
            }
        }
    }
}

private fun openExternalLearningUrl(context: android.content.Context, rawUrl: String, label: String) {
    try {
        val safeUrl = rawUrl.ifBlank {
            "https://www.coursera.org/search?query=${Uri.encode(label)}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Opening $label...", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseCard(
    index: Int,
    course: CourseRecommendation,
    isSaved: Boolean = false,
    isSkillCovered: Boolean = false,
    onOpen: () -> Unit,
    onOpenCertification: (() -> Unit)? = null,
    onToggleSave: (() -> Unit)? = null,
    onMarkSkillCovered: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_card_$index"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Badges row: Platform, Type, Level, Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            course.platform.contains("Google", true) -> MaterialTheme.colorScheme.primaryContainer
                            course.platform.contains("Coursera", true) -> Color(0xFFE0F2FE)
                            course.platform.contains("freeCodeCamp", true) -> Color(0xFFFEF3C7)
                            course.platform.contains("AWS", true) -> Color(0xFFFFEDD5)
                            course.platform.contains("DeepLearning", true) -> SalaryPurpleContainer
                            course.platform.contains("Microsoft", true) -> Color(0xFFDCFCE7)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = course.platform,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                course.platform.contains("Google", true) -> MaterialTheme.colorScheme.primary
                                course.platform.contains("Coursera", true) -> Color(0xFF0284C7)
                                course.platform.contains("freeCodeCamp", true) -> Color(0xFFD97706)
                                course.platform.contains("AWS", true) -> Color(0xFFEA580C)
                                course.platform.contains("DeepLearning", true) -> SalaryPurple
                                course.platform.contains("Microsoft", true) -> ScoreGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    if (course.recommendationType.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SalaryPurpleContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = course.recommendationType,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SalaryPurple
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = course.level,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (course.isFree) ScoreGreenContainer else SalaryPurpleContainer
                ) {
                    Text(
                        text = course.priceBadge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (course.isFree) ScoreGreen else SalaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Course Name
            Text(
                text = course.courseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Skill Gap + Priority + Duration Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Closes Gap: ${course.skillCovered}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (course.gapPriority.isNotBlank()) {
                    val isCritical = course.gapPriority.contains("Critical", true)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCritical) ScoreRose.copy(alpha = 0.12f) else ScoreAmberContainer
                    ) {
                        Text(
                            text = course.gapPriority,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCritical) ScoreRose else ScoreAmber
                        )
                    }
                }

                if (course.estimatedDuration.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = course.estimatedDuration,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = course.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            // Personalized Rationale Callout
            if (course.whyRecommended.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Why for you: ${course.whyRecommended}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 16.sp
                    )
                }
            }

            // Specific Certification Spotlight Box
            if (course.certificationName.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ScoreGreenContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("certification_spotlight_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = "Recommended Certification",
                                tint = ScoreGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "RECOMMENDED CERTIFICATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ScoreGreen
                                )
                                Text(
                                    text = course.certificationName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (onOpenCertification != null) {
                            TextButton(
                                onClick = onOpenCertification,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_cert_button_$index")
                            ) {
                                Text("Cert Info", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open ${course.certificationName}",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Row: Open Course + Bookmark + Mark Skill Covered
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_course_button_$index"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "View on ${course.platform}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onToggleSave != null) {
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_course_button_$index")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove saved course" else "Save course",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (onMarkSkillCovered != null) {
                    OutlinedButton(
                        onClick = onMarkSkillCovered,
                        enabled = !isSkillCovered,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("apply_course_skill_button_$index"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isSkillCovered) Icons.Default.CheckCircle else Icons.Default.Verified,
                            contentDescription = if (isSkillCovered) "Skill added" else "Mark ${course.skillCovered} learned",
                            tint = if (isSkillCovered) ScoreGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSkillCovered) "Covered" else "Add Skill",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
