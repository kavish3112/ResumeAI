package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CareerMilestoneItem
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerMilestonesCard(
    milestones: List<CareerMilestoneItem>,
    resumeScore: Int? = null,
    targetRole: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val unlockedCount = milestones.count { it.isUnlocked }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("career_milestones_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ScoreGreenContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Career Milestone Badges",
                                tint = ScoreGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Career Milestones ($unlockedCount/${milestones.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Earn badges for resume optimizations, mock interviews & applications",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                milestones.forEach { badge ->
                    val unlocked = badge.isUnlocked
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (unlocked) {
                            ScoreGreenContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (unlocked) ScoreGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("milestone_badge_${badge.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                    contentDescription = if (unlocked) "Unlocked ${badge.title}" else "Locked ${badge.title}",
                                    tint = if (unlocked) ScoreAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = badge.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = badge.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (unlocked) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ScoreGreenContainer
                                ) {
                                    Text(
                                        text = "Earned",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (unlockedCount > 0 || resumeScore != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val scoreSnippet = resumeScore?.let { "Achieved an ATS & Impact Resume Score of $it/100" }
                            ?: "Unlocked $unlockedCount/${milestones.size} Career Milestones"
                        val roleSnippet = if (targetRole.isNotBlank()) " for $targetRole" else ""
                        val earnedTitles = milestones.filter { it.isUnlocked }.joinToString(", ") { it.title }
                        val shareBody = buildString {
                            append("$scoreSnippet$roleSnippet!")
                            if (earnedTitles.isNotBlank()) {
                                append(" Badges earned: $earnedTitles.")
                            }
                            append(" #CareerGrowth #ResumeOptimization #OpenToWork")
                        }
                        shareAchievementToLinkedIn(context, shareBody)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_milestone_linkedin_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Achievement on LinkedIn", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun shareAchievementToLinkedIn(context: Context, shareText: String) {
    val encoded = Uri.encode(shareText)
    val linkedInFeedUri = Uri.parse("https://www.linkedin.com/feed/?shareActive=true&text=$encoded")
    try {
        val intent = Intent(Intent.ACTION_VIEW, linkedInFeedUri)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Career Milestone Achievement")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(fallback, "Share on LinkedIn"))
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open share dialog: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
