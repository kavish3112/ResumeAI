package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import com.example.data.repository.RoleResumeAnalyzerEngine.RecommendedSkillToLearn
import com.example.data.repository.RoleResumeAnalyzerEngine.TargetJobRequirementsComparison
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendedSkillsToLearnCard(
    comparison: TargetJobRequirementsComparison,
    availableTargetTitles: List<String>,
    selectedTargetTitles: List<String>,
    onToggleTargetTitle: (String) -> Unit,
    onAddCustomTargetTitle: (String) -> Unit,
    modifier: Modifier = Modifier,
    onMarkSkillLearned: ((String) -> Unit)? = null,
    onOpenFullScreen: (() -> Unit)? = null
) {
    var customTitleInput by remember { mutableStateOf("") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recommended_skills_to_learn_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Recommended Skills to Learn",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Recommended Skills to Learn",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("recommended_skills_to_learn_header")
                        )
                        Text(
                            text = "Matched ${comparison.matchedSkills.size} skills across ${comparison.targetJobTitles.size} target job title(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (comparison.overallCoveragePercent >= 75) ScoreGreenContainer else ScoreAmberContainer
                ) {
                    Text(
                        text = "${comparison.overallCoveragePercent}% Match",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (comparison.overallCoveragePercent >= 75) ScoreGreen else ScoreAmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Target Job Titles to Compare:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableTargetTitles.forEachIndexed { idx, title ->
                    val isSelected = selectedTargetTitles.any { it.equals(title, ignoreCase = true) }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleTargetTitle(title) },
                        label = { Text(title, fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.WorkOutline,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier.testTag("recommended_target_title_chip_$idx")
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
                    value = customTitleInput,
                    onValueChange = { customTitleInput = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recommended_target_title_input"),
                    label = { Text("Add target job title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedButton(
                    onClick = {
                        val clean = customTitleInput.trim()
                        if (clean.isNotBlank()) {
                            onAddCustomTargetTitle(clean)
                            customTitleInput = ""
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("recommended_add_target_title_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Target Title", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compare")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (comparison.recommendedSkillsToLearn.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ScoreGreenContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recommended_skills_empty_state")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ScoreGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Your parsed resume skills cover all common requirements for the selected target job titles!",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ScoreGreen
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recommended_skills_m3_list")
                ) {
                    Column {
                        comparison.recommendedSkillsToLearn.forEachIndexed { index, skill ->
                            RecommendedSkillMaterialListItem(
                                index = index,
                                item = skill,
                                onMarkLearned = onMarkSkillLearned?.let { cb -> { cb(skill.skillName) } }
                            )
                            if (index < comparison.recommendedSkillsToLearn.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }

            if (onOpenFullScreen != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenFullScreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_recommended_skills_screen_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Full Recommended Skills List", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RecommendedSkillMaterialListItem(
    index: Int,
    item: RecommendedSkillToLearn,
    onMarkLearned: (() -> Unit)? = null
) {
    val priorityColor = when (item.priorityLabel) {
        "High Impact" -> ScoreAmber
        "Core Requirement" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    ListItem(
        modifier = Modifier.testTag("recommended_skill_list_item_$index"),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        overlineContent = {
            Text(
                text = "${item.priorityLabel.uppercase()} • ${item.category.uppercase()} • ${item.demandPercent}% DEMAND",
                color = priorityColor,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        },
        headlineContent = {
            Text(
                text = item.skillName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Roles: ${item.targetRolesRequiringIt.joinToString(", ")} • ~${item.estimatedLearningHours}h est.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        leadingContent = {
            Surface(
                shape = CircleShape,
                color = priorityColor.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = priorityColor
                    )
                }
            }
        },
        trailingContent = if (onMarkLearned != null) {
            {
                FilledTonalIconButton(
                    onClick = onMarkLearned,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mark_recommended_skill_learned_$index"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = ScoreGreenContainer,
                        contentColor = ScoreGreen
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add ${item.skillName} to resume skills"
                    )
                }
            }
        } else null
    )
}
