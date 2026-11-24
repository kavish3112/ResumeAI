package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult

private enum class LinkedInTone(val label: String) {
    EXECUTIVE("Executive"),
    BUILDER("Technical Builder"),
    CONVERSATIONAL("Storytelling")
}

@Composable
fun LinkedInSummaryCard(
    parsedData: ParsedResumeData,
    modifier: Modifier = Modifier,
    onImportLinkedInProfile: ((String) -> Unit)? = null,
    onOpenLinkedInSyncSummary: (() -> Unit)? = null
) {
    LinkedInSummaryCardContent(
        candidateName = parsedData.candidateName,
        targetRole = parsedData.targetRole,
        yearsExp = parsedData.yearsOfExperience,
        summary = parsedData.summary,
        skills = (parsedData.technicalSkills + parsedData.softSkills).distinct(),
        experienceHighlights = parsedData.workExperience.map { exp ->
            Triple(exp.roleTitle, "${exp.company} (${exp.period})", exp.bulletPoints)
        },
        educationText = listOfNotNull(
            parsedData.education.takeIf { it.isNotBlank() },
            parsedData.certifications.takeIf { it.isNotEmpty() }?.joinToString(", ")
        ).joinToString(" • "),
        resumeScore = null,
        onImportLinkedInProfile = onImportLinkedInProfile,
        onOpenLinkedInSyncSummary = onOpenLinkedInSyncSummary,
        modifier = modifier
    )
}

@Composable
fun LinkedInSummaryCardFromAnalysis(
    analysis: ResumeAnalysisResult,
    modifier: Modifier = Modifier,
    onImportLinkedInProfile: ((String) -> Unit)? = null,
    onOpenLinkedInSyncSummary: (() -> Unit)? = null
) {
    val template = analysis.optimizedTemplate
    LinkedInSummaryCardContent(
        candidateName = analysis.candidateName,
        targetRole = analysis.targetRole,
        yearsExp = "",
        summary = template.summaryStatement,
        skills = template.coreCompetencies,
        experienceHighlights = template.experienceHistory.map { exp ->
            Triple(exp.roleTitle, "${exp.companyOrProject} (${exp.period})", exp.optimizedBullets)
        },
        educationText = template.educationAndCerts.joinToString(" • "),
        resumeScore = analysis.overallScore,
        onImportLinkedInProfile = onImportLinkedInProfile,
        onOpenLinkedInSyncSummary = onOpenLinkedInSyncSummary,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkedInSummaryCardContent(
    candidateName: String,
    targetRole: String,
    yearsExp: String,
    summary: String,
    skills: List<String>,
    experienceHighlights: List<Triple<String, String, List<String>>>,
    educationText: String,
    resumeScore: Int? = null,
    onImportLinkedInProfile: ((String) -> Unit)? = null,
    onOpenLinkedInSyncSummary: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTone by remember { mutableStateOf(LinkedInTone.EXECUTIVE) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pastedProfileText by remember { mutableStateOf("") }

    val cleanRole = targetRole.ifBlank { "Senior Specialist" }
    val topThreeSkills = skills.take(3).ifEmpty { listOf("Strategy", "Architecture", "Delivery") }

    val headline = remember(cleanRole, topThreeSkills, selectedTone) {
        val raw = when (selectedTone) {
            LinkedInTone.EXECUTIVE ->
                "$cleanRole | Driving Scale & Operational Excellence | ${topThreeSkills.joinToString(" • ")}"
            LinkedInTone.BUILDER ->
                "$cleanRole | Building High-Reliability Systems with ${topThreeSkills.joinToString(", ")}"
            LinkedInTone.CONVERSATIONAL ->
                "$cleanRole passionate about turning ${topThreeSkills.first()} & customer insight into measurable growth"
        }
        raw.take(220)
    }

    val aboutSection = remember(candidateName, cleanRole, yearsExp, summary, skills, experienceHighlights, selectedTone) {
        val leadSentence = when (selectedTone) {
            LinkedInTone.EXECUTIVE ->
                "As a results-focused $cleanRole${if (yearsExp.isNotBlank()) " ($yearsExp)" else ""}, I partner with cross-functional teams to turn ambiguous problems into high-impact business outcomes."
            LinkedInTone.BUILDER ->
                "I'm a hands-on $cleanRole${if (yearsExp.isNotBlank()) " with $yearsExp of experience" else ""} architecting resilient systems and shipping fast with ${topThreeSkills.joinToString(", ")}."
            LinkedInTone.CONVERSATIONAL ->
                "Hi, I'm ${candidateName.ifBlank { "a dedicated builder" }} — a $cleanRole who loves bridging technical execution and user value."
        }
        val firstWin = experienceHighlights.firstOrNull()?.third?.firstOrNull()
        buildString {
            appendLine(leadSentence)
            if (summary.isNotBlank()) {
                appendLine()
                appendLine(summary.trim())
            }
            if (!firstWin.isNullOrBlank()) {
                appendLine()
                appendLine("Selected Highlight:")
                appendLine("▸ $firstWin")
            }
            if (skills.isNotEmpty()) {
                appendLine()
                appendLine("Core Specialties: ${skills.take(10).joinToString(" | ")}")
            }
            appendLine()
            append("Open to discussing $cleanRole opportunities and strategic collaborations.")
        }
    }

    val experienceBlock = remember(experienceHighlights) {
        buildString {
            experienceHighlights.forEachIndexed { idx, (role, meta, bullets) ->
                if (idx > 0) appendLine()
                appendLine("$role — $meta")
                bullets.take(3).forEach { b ->
                    appendLine("▸ $b")
                }
            }
        }.trim()
    }

    val fullLinkedInText = remember(headline, aboutSection, experienceBlock, skills, educationText) {
        buildString {
            appendLine("HEADLINE:")
            appendLine(headline)
            appendLine()
            appendLine("ABOUT:")
            appendLine(aboutSection)
            if (experienceBlock.isNotBlank()) {
                appendLine()
                appendLine("EXPERIENCE HIGHLIGHTS:")
                appendLine(experienceBlock)
            }
            if (skills.isNotEmpty()) {
                appendLine()
                appendLine("TOP SKILLS (ADD TO LINKEDIN SKILLS SECTION):")
                appendLine(skills.take(12).joinToString(", "))
            }
            if (educationText.isNotBlank()) {
                appendLine()
                appendLine("EDUCATION & CREDENTIALS:")
                appendLine(educationText)
            }
        }.trim()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("linkedin_summary_card"),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = "LinkedIn Summary Generator",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "LinkedIn Profile Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Structured Headline, About & Experience ready to paste",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tone Switcher Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinkedInTone.entries.forEach { tone ->
                    FilterChip(
                        selected = selectedTone == tone,
                        onClick = { selectedTone = tone },
                        label = { Text(tone.label, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Headline Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HEADLINE (${headline.length}/220 CHARS)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                copyTextToClipboard(context, "LinkedIn Headline", headline)
                            }
                        ) {
                            Text("Copy Headline", fontSize = 11.sp)
                        }
                    }
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // About Section Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ABOUT SECTION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                copyTextToClipboard(context, "LinkedIn About", aboutSection)
                            }
                        ) {
                            Text("Copy About", fontSize = 11.sp)
                        }
                    }
                    Text(
                        text = aboutSection,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            }

            if (experienceBlock.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "EXPERIENCE HIGHLIGHTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = experienceBlock,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        copyTextToClipboard(context, "LinkedIn Profile Summary", fullLinkedInText)
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("copy_linkedin_summary_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Full Summary", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "LinkedIn Profile Summary - $candidateName")
                            putExtra(Intent.EXTRA_TEXT, fullLinkedInText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share LinkedIn Summary"))
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("share_linkedin_summary_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Share Summary", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Share Score/Profile Directly on LinkedIn Feed + OAuth Profile Connect
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val scoreText = resumeScore?.let {
                            "Just achieved a $it/100 ATS & Impact Resume Score for $cleanRole!"
                        } ?: "Updated my $cleanRole profile & portfolio highlights!"
                        val postText = "$scoreText Key focus areas: ${topThreeSkills.joinToString(", ")}. #CareerGrowth #OpenToWork"
                        shareAchievementToLinkedIn(context, postText)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_on_linkedin_feed_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post to LinkedIn", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        if (onOpenLinkedInSyncSummary != null) {
                            onOpenLinkedInSyncSummary()
                        } else if (com.example.data.remote.LinkedInAuthService.isClientIdConfigured()) {
                            val state = com.example.data.remote.LinkedInAuthService.generateCsrfState()
                            val oauthUrl = com.example.data.remote.LinkedInAuthService.buildAuthorizationUrl(state = state)
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(oauthUrl)))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Unable to launch LinkedIn OAuth: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            showImportDialog = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("linkedin_connect_import_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("LinkedIn Sync", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showImportDialog) {
        val hasLiveClient = BuildConfig.LINKEDIN_CLIENT_ID.let { it.isNotBlank() && !it.startsWith("YOUR_") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("LinkedIn OAuth & Profile Import") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (!hasLiveClient) {
                            "To launch live LinkedIn OAuth, add LINKEDIN_CLIENT_ID in AI Studio Secrets. You can also paste your LinkedIn About/Experience export below to import immediately into ResumeAI:"
                        } else {
                            "Paste LinkedIn profile text to import directly into ResumeAI:"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pastedProfileText,
                        onValueChange = { pastedProfileText = it },
                        label = { Text("Paste LinkedIn Profile Export") },
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("linkedin_profile_paste_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pastedProfileText.trim().length >= 25) {
                            onImportLinkedInProfile?.invoke(pastedProfileText.trim())
                            Toast.makeText(context, "Imported LinkedIn profile text!", Toast.LENGTH_SHORT).show()
                            showImportDialog = false
                        } else {
                            Toast.makeText(context, "Paste at least 25 characters from your LinkedIn profile.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Import & Analyze")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied to clipboard!", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to copy text: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
