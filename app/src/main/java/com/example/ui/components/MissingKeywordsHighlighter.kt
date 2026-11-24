package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import com.example.ui.theme.ScoreRoseContainer

data class KeywordAuditResult(
    val effectiveRole: String,
    val domainSector: String,
    val benchmarkKeywords: List<String>,
    val detectedKeywords: List<String>,
    val missingKeywords: List<String>,
    val coveragePercent: Int
)

object ResumeKeywordHighlighterEngine {

    val rolePresets = listOf(
        "Senior Android Engineer",
        "AI / ML Engineer",
        "Full Stack Engineer",
        "Data Analyst",
        "Product Manager",
        "DevOps / SRE Engineer",
        "Cybersecurity Engineer",
        "UI / UX Designer"
    )

    fun analyzeKeywords(
        resumeText: String,
        targetRole: String,
        parsedSkills: List<String> = emptyList()
    ): KeywordAuditResult {
        val combinedText = buildString {
            append(resumeText)
            if (parsedSkills.isNotEmpty()) {
                append("\n")
                append(parsedSkills.joinToString(", "))
            }
        }
        val signals = RoleResumeAnalyzerEngine.extractPromptSignals(combinedText, targetRole)
        val benchmarks = signals.benchmarkSkills

        val detected = benchmarks.filter { bench ->
            signals.matchedResumeSkills.any {
                it.equals(bench, ignoreCase = true) ||
                    it.contains(bench, ignoreCase = true) ||
                    bench.contains(it, ignoreCase = true)
            } || combinedTextContainsKeyword(combinedText, bench)
        }

        val missing = benchmarks.filter { bench ->
            detected.none { it.equals(bench, ignoreCase = true) }
        }

        val coverage = if (benchmarks.isNotEmpty()) {
            ((detected.size.toFloat() / benchmarks.size) * 100f).toInt().coerceIn(0, 100)
        } else 0

        return KeywordAuditResult(
            effectiveRole = signals.effectiveRole,
            domainSector = signals.domainSector,
            benchmarkKeywords = benchmarks,
            detectedKeywords = detected,
            missingKeywords = missing,
            coveragePercent = coverage
        )
    }

    fun buildHighlightedResumeText(
        resumeText: String,
        detectedKeywords: List<String>,
        highlightBackground: Color,
        highlightText: Color
    ): AnnotatedString {
        if (resumeText.isBlank() || detectedKeywords.isEmpty()) {
            return AnnotatedString(resumeText)
        }
        val snippet = if (resumeText.length > 900) resumeText.take(900) + "..." else resumeText
        return buildAnnotatedString {
            append(snippet)
            detectedKeywords.forEach { kw ->
                val token = kw.substringBefore("(").substringBefore("/").trim()
                if (token.length >= 2) {
                    val regex = if (token.length <= 3) {
                        Regex("\\b${Regex.escape(token)}\\b", RegexOption.IGNORE_CASE)
                    } else {
                        Regex(Regex.escape(token), RegexOption.IGNORE_CASE)
                    }
                    regex.findAll(snippet).forEach { match ->
                        addStyle(
                            style = SpanStyle(
                                background = highlightBackground,
                                color = highlightText,
                                fontWeight = FontWeight.Bold
                            ),
                            start = match.range.first,
                            end = match.range.last + 1
                        )
                    }
                }
            }
        }
    }

    private fun combinedTextContainsKeyword(text: String, keyword: String): Boolean {
        val base = keyword.substringBefore("(").trim()
        val parts = base.split("/").map { it.trim() }.filter { it.isNotBlank() }
        return parts.any { part ->
            if (part.length <= 3) {
                Regex("\\b${Regex.escape(part)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)
            } else {
                text.contains(part, ignoreCase = true)
            }
        }
    }
}

/**
 * MissingKeywordsHighlighter Component
 *
 * Parses the user's resume text & extracted skills against industry-standard benchmark
 * keywords for the selected target job role, highlighting missing keywords prominently
 * alongside inline-highlighted matched terms in the resume preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissingKeywordsHighlighter(
    resumeText: String,
    targetRole: String,
    onTargetRoleChange: (String) -> Unit,
    parsedSkills: List<String> = emptyList(),
    onAppendKeywordToResume: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showResumePreview by remember { mutableStateOf(false) }

    val audit = remember(resumeText, targetRole, parsedSkills) {
        ResumeKeywordHighlighterEngine.analyzeKeywords(
            resumeText = resumeText,
            targetRole = targetRole,
            parsedSkills = parsedSkills
        )
    }

    val animatedCoverage by animateFloatAsState(
        targetValue = audit.coveragePercent / 100f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "keyword_coverage_anim"
    )

    val coverageColor = when {
        audit.coveragePercent >= 75 -> ScoreGreen
        audit.coveragePercent >= 45 -> ScoreAmber
        else -> ScoreRose
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("missing_keywords_highlighter_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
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
                        shape = RoundedCornerShape(12.dp),
                        color = ScoreRoseContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Industry Keyword Gap Scanner",
                                tint = ScoreRose,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Industry Keyword Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${audit.domainSector} benchmarks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = coverageColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${audit.detectedKeywords.size}/${audit.benchmarkKeywords.size} Found",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = coverageColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Target Role Input & Preset Chips
            OutlinedTextField(
                value = targetRole,
                onValueChange = onTargetRoleChange,
                label = { Text("Target Job Role for Keyword Audit") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("keyword_audit_role_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResumeKeywordHighlighterEngine.rolePresets.forEachIndexed { idx, preset ->
                    val selected = targetRole.equals(preset, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onTargetRoleChange(preset) }
                            .testTag("keyword_role_preset_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Coverage Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ATS Industry Keyword Coverage (${audit.effectiveRole})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${audit.coveragePercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = coverageColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animatedCoverage },
                color = coverageColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Missing Industry-Standard Keywords Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("missing_keywords_section")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Missing keywords",
                            tint = ScoreRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Missing Industry-Standard Keywords (${audit.missingKeywords.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ScoreRose
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (audit.missingKeywords.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ScoreGreenContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ScoreGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "All core industry-standard keywords for ${audit.effectiveRole} are present in your resume!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (onAppendKeywordToResume != null) {
                            "Tap any missing keyword to add it into your resume draft or copy it:"
                        } else {
                            "Tap any missing keyword to copy it for quick insertion into your resume:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        audit.missingKeywords.forEachIndexed { idx, keyword ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ScoreRoseContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, ScoreRose.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (onAppendKeywordToResume != null) {
                                            onAppendKeywordToResume(keyword)
                                            Toast.makeText(
                                                context,
                                                "Added '$keyword' to resume draft",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            copyKeywordToClipboard(context, keyword)
                                            Toast.makeText(
                                                context,
                                                "Copied '$keyword'",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    .testTag("missing_keyword_chip_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (onAppendKeywordToResume != null) Icons.Default.Add else Icons.Default.ContentCopy,
                                        contentDescription = "Add or copy $keyword",
                                        tint = ScoreRose,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = keyword,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ScoreRose
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            copyKeywordToClipboard(context, audit.missingKeywords.joinToString(", "))
                            Toast.makeText(
                                context,
                                "Copied ${audit.missingKeywords.size} missing keywords!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("copy_all_missing_keywords_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy All Missing Keywords",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Detected Keywords Section
            if (audit.detectedKeywords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("matched_keywords_section")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Detected keywords",
                            tint = ScoreGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Present in Resume (${audit.detectedKeywords.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ScoreGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        audit.detectedKeywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ScoreGreenContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, ScoreGreen.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = kw,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ScoreGreen
                                )
                            }
                        }
                    }
                }
            }

            // Inline Highlighted Resume Scan Toggle
            if (resumeText.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showResumePreview = !showResumePreview }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("toggle_highlighted_resume_preview"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showResumePreview) "Hide Highlighted Resume Scan" else "Show Highlighted Resume Scan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showResumePreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle highlighted resume scan preview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                AnimatedVisibility(visible = showResumePreview) {
                    val annotatedPreview = remember(resumeText, audit.detectedKeywords) {
                        ResumeKeywordHighlighterEngine.buildHighlightedResumeText(
                            resumeText = resumeText,
                            detectedKeywords = audit.detectedKeywords,
                            highlightBackground = ScoreGreenContainer,
                            highlightText = ScoreGreen
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("highlighted_resume_preview_box")
                    ) {
                        Text(
                            text = annotatedPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun copyKeywordToClipboard(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Industry Keywords", text))
    } catch (_: Exception) {
        // Ignore clipboard errors in headless/test contexts
    }
}
