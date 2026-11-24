package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.data.model.ParsedResumeData
import com.example.data.model.ResumeAnalysisResult
import com.example.data.repository.RoleResumeAnalyzerEngine
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class HistoricalScanSnapshot(
    val id: String,
    val label: String,
    val timestamp: Long,
    val targetRole: String,
    val overallScore: Int,
    val axisScores: List<Float>
)

data class SkillAxisTrend(
    val label: String,
    val baselineScore: Int,
    val latestScore: Int
) {
    val delta: Int get() = latestScore - baselineScore
}

data class SkillTrendRadarSummary(
    val axes: List<String>,
    val scans: List<HistoricalScanSnapshot>,
    val baselineScan: HistoricalScanSnapshot?,
    val latestScan: HistoricalScanSnapshot?,
    val axisTrends: List<SkillAxisTrend>,
    val overallDelta: Int
)

private val RADAR_TREND_AXES = listOf(
    "Keywords",
    "Impact",
    "Clarity",
    "Formatting",
    "Tech Depth",
    "ATS Fit"
)

fun buildHistoricalSkillTrendData(
    analyses: List<ResumeAnalysisResult>,
    parsedResumes: List<ParsedResumeData> = emptyList(),
    baselineScanIndex: Int = 0
): SkillTrendRadarSummary {
    val dateFormatter = SimpleDateFormat("MMM dd", Locale.US)

    val sortedAnalyses = analyses.sortedBy { it.timestamp }
    val sortedParsed = parsedResumes.sortedBy { it.timestamp }

    val snapshots: List<HistoricalScanSnapshot> = if (sortedAnalyses.isNotEmpty()) {
        sortedAnalyses.mapIndexed { index, analysis ->
            val extractedCount = RoleResumeAnalyzerEngine.extractGeneralSkills(analysis.rawResumeText).size
            val matchingParsedCount = sortedParsed
                .minByOrNull { kotlin.math.abs(it.timestamp - analysis.timestamp) }
                ?.takeIf { kotlin.math.abs(it.timestamp - analysis.timestamp) < 1000L * 60L * 60L * 24L }
                ?.technicalSkills?.size
                ?: 0
            val skillSignalCount = maxOf(extractedCount, matchingParsedCount)
            val techDepthScore = (32 + skillSignalCount * 7 + analysis.strengths.size * 5)
                .coerceIn(25, 100)

            val keywords = analysis.scoreBreakdown.keywordRelevanceScore.coerceIn(0, 100)
            val impact = analysis.scoreBreakdown.impactMetricsScore.coerceIn(0, 100)
            val clarity = analysis.scoreBreakdown.clarityLengthScore.coerceIn(0, 100)
            val formatting = analysis.scoreBreakdown.formattingStructureScore.coerceIn(0, 100)
            val atsFit = analysis.overallScore.coerceIn(0, 100)

            val formattedDate = dateFormatter.format(Date(analysis.timestamp))
            val label = "Scan ${index + 1} ($formattedDate)"

            HistoricalScanSnapshot(
                id = analysis.id,
                label = label,
                timestamp = analysis.timestamp,
                targetRole = analysis.targetRole,
                overallScore = atsFit,
                axisScores = listOf(
                    keywords / 100f,
                    impact / 100f,
                    clarity / 100f,
                    formatting / 100f,
                    techDepthScore / 100f,
                    atsFit / 100f
                )
            )
        }
    } else {
        sortedParsed.mapIndexed { index, parsed ->
            val techCount = parsed.technicalSkills.size
            val softCount = parsed.softSkills.size
            val expCount = parsed.workExperience.size
            val hasEducation = parsed.education.isNotBlank()

            val techDepth = (30 + techCount * 8).coerceIn(30, 100)
            val impact = (35 + expCount * 14 + parsed.workExperience.sumOf { it.bulletPoints.size } * 4).coerceIn(30, 100)
            val keywords = (32 + (techCount + softCount) * 6).coerceIn(30, 100)
            val clarity = if (parsed.summary.length >= 60) 82 else 58
            val formatting = (45 + (if (hasEducation) 20 else 0) + if (parsed.email.isNotBlank()) 15 else 0).coerceIn(35, 100)
            val overall = ((techDepth + impact + keywords + clarity + formatting) / 5.0).roundToInt()

            val formattedDate = dateFormatter.format(Date(parsed.timestamp))
            HistoricalScanSnapshot(
                id = parsed.id,
                label = "OCR/Parse ${index + 1} ($formattedDate)",
                timestamp = parsed.timestamp,
                targetRole = parsed.targetRole,
                overallScore = overall,
                axisScores = listOf(
                    keywords / 100f,
                    impact / 100f,
                    clarity / 100f,
                    formatting / 100f,
                    techDepth / 100f,
                    overall / 100f
                )
            )
        }
    }

    if (snapshots.isEmpty()) {
        return SkillTrendRadarSummary(
            axes = RADAR_TREND_AXES,
            scans = emptyList(),
            baselineScan = null,
            latestScan = null,
            axisTrends = emptyList(),
            overallDelta = 0
        )
    }

    val latest = snapshots.last()
    val safeBaselineIdx = if (snapshots.size > 1) {
        baselineScanIndex.coerceIn(0, snapshots.lastIndex - 1)
    } else {
        0
    }
    val baseline = snapshots[safeBaselineIdx]

    val axisTrends = RADAR_TREND_AXES.mapIndexed { idx, label ->
        val basePct = (baseline.axisScores.getOrElse(idx) { 0f } * 100f).roundToInt()
        val latestPct = (latest.axisScores.getOrElse(idx) { 0f } * 100f).roundToInt()
        SkillAxisTrend(
            label = label,
            baselineScore = basePct,
            latestScore = latestPct
        )
    }

    val overallDelta = if (snapshots.size > 1) {
        latest.overallScore - baseline.overallScore
    } else {
        0
    }

    return SkillTrendRadarSummary(
        axes = RADAR_TREND_AXES,
        scans = snapshots,
        baselineScan = baseline,
        latestScan = latest,
        axisTrends = axisTrends,
        overallDelta = overallDelta
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillTrendRadarChartCard(
    analyses: List<ResumeAnalysisResult>,
    parsedResumes: List<ParsedResumeData> = emptyList(),
    modifier: Modifier = Modifier
) {
    var selectedBaselineIndex by remember(analyses.size, parsedResumes.size) { mutableIntStateOf(0) }

    val summary = remember(analyses, parsedResumes, selectedBaselineIndex) {
        buildHistoricalSkillTrendData(
            analyses = analyses,
            parsedResumes = parsedResumes,
            baselineScanIndex = selectedBaselineIndex
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skill_trend_radar_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = "Skill Improvement Radar Chart",
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Skill Improvement Trend Radar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (summary.scans.size >= 2) {
                                "Comparing ${summary.scans.size} historical resume scans"
                            } else {
                                "Multi-axis skill progression across resume scans"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (summary.scans.isNotEmpty()) {
                    val isPositive = summary.overallDelta >= 0
                    val deltaText = when {
                        summary.scans.size < 2 -> "${summary.latestScan?.overallScore ?: 0}% Base"
                        summary.overallDelta > 0 -> "+${summary.overallDelta} pts"
                        summary.overallDelta < 0 -> "${summary.overallDelta} pts"
                        else -> "0 pts"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (summary.scans.size < 2) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else if (isPositive) {
                            ScoreGreenContainer
                        } else {
                            ScoreRose.copy(alpha = 0.14f)
                        },
                        modifier = Modifier.testTag("skill_trend_overall_delta_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = if (summary.scans.size < 2) {
                                    MaterialTheme.colorScheme.secondary
                                } else if (isPositive) {
                                    ScoreGreen
                                } else {
                                    ScoreRose
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.scans.size < 2) {
                                    MaterialTheme.colorScheme.secondary
                                } else if (isPositive) {
                                    ScoreGreen
                                } else {
                                    ScoreRose
                                }
                            )
                        }
                    }
                }
            }

            if (summary.scans.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_trend_radar_empty")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Historical Scans Yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Analyze or OCR-scan your resume at least twice to track how your skills improve over time on this radar chart.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Baseline scan selector when there are 2+ historical scans
                if (summary.scans.size >= 2) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Compare against Baseline Scan:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        summary.scans.dropLast(1).forEachIndexed { idx, snapshot ->
                            FilterChip(
                                selected = selectedBaselineIndex == idx,
                                onClick = { selectedBaselineIndex = idx },
                                label = {
                                    Text(
                                        text = "${snapshot.label} (${snapshot.overallScore}%)",
                                        fontSize = 11.sp
                                    )
                                },
                                modifier = Modifier.testTag("radar_compare_chip_$idx")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val baselineScores = summary.baselineScan?.axisScores.orEmpty()
                val latestScores = summary.latestScan?.axisScores.orEmpty()
                val axes = summary.axes
                val showBaselineOverlay = summary.scans.size >= 2

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(256.dp)
                        .testTag("skill_trend_radar_canvas")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = (minOf(size.width, size.height) / 2f) - 42.dp.toPx()
                    if (maxR <= 12f || axes.isEmpty()) return@Canvas

                    val n = axes.size
                    val stepAngle = 2.0 * PI / n

                    // Concentric grid rings (25%, 50%, 75%, 100%)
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
                            color = outlineColor.copy(alpha = if (ring == 4) 0.45f else 0.22f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    val textPaint = Paint().apply {
                        color = labelColorArgb
                        textSize = 10.sp.toPx()
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }

                    // Spokes + Axis Labels
                    for (i in 0 until n) {
                        val angle = -PI / 2.0 + i * stepAngle
                        val ex = (cx + maxR * cos(angle)).toFloat()
                        val ey = (cy + maxR * sin(angle)).toFloat()
                        drawLine(
                            color = outlineColor.copy(alpha = 0.28f),
                            start = Offset(cx, cy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.dp.toPx()
                        )

                        val lx = (cx + (maxR + 22.dp.toPx()) * cos(angle)).toFloat()
                        val ly = (cy + (maxR + 20.dp.toPx()) * sin(angle)).toFloat() + 4.dp.toPx()
                        drawContext.canvas.nativeCanvas.drawText(axes[i], lx, ly, textPaint)
                    }

                    // Baseline Scan Polygon (dashed Amber)
                    if (showBaselineOverlay && baselineScores.size == n) {
                        val basePath = Path()
                        for (i in 0 until n) {
                            val angle = -PI / 2.0 + i * stepAngle
                            val r = maxR * baselineScores[i].coerceIn(0.08f, 1f)
                            val px = (cx + r * cos(angle)).toFloat()
                            val py = (cy + r * sin(angle)).toFloat()
                            if (i == 0) basePath.moveTo(px, py) else basePath.lineTo(px, py)
                        }
                        basePath.close()
                        drawPath(basePath, color = ScoreAmber.copy(alpha = 0.14f))
                        drawPath(
                            path = basePath,
                            color = ScoreAmber,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                    }

                    // Latest Scan Polygon (solid Primary)
                    if (latestScores.size == n) {
                        val latestPath = Path()
                        for (i in 0 until n) {
                            val angle = -PI / 2.0 + i * stepAngle
                            val r = maxR * latestScores[i].coerceIn(0.08f, 1f)
                            val px = (cx + r * cos(angle)).toFloat()
                            val py = (cy + r * sin(angle)).toFloat()
                            if (i == 0) latestPath.moveTo(px, py) else latestPath.lineTo(px, py)
                        }
                        latestPath.close()
                        drawPath(latestPath, color = primaryColor.copy(alpha = 0.26f))
                        drawPath(
                            path = latestPath,
                            color = primaryColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        for (i in 0 until n) {
                            val angle = -PI / 2.0 + i * stepAngle
                            val r = maxR * latestScores[i].coerceIn(0.08f, 1f)
                            val px = (cx + r * cos(angle)).toFloat()
                            val py = (cy + r * sin(angle)).toFloat()
                            val improved = !showBaselineOverlay ||
                                latestScores[i] >= baselineScores.getOrElse(i) { 0f }
                            drawCircle(
                                color = if (improved) ScoreGreen else ScoreRose,
                                radius = 4.2.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Legend Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = summary.latestScan?.label ?: "Latest Scan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (summary.scans.size >= 2) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ScoreAmber)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = summary.baselineScan?.label ?: "Baseline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Per-Axis Numeric Breakdown Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    summary.axisTrends.forEach { trend ->
                        val chipColor = when {
                            summary.scans.size < 2 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            trend.delta > 0 -> ScoreGreenContainer.copy(alpha = 0.7f)
                            trend.delta < 0 -> ScoreRose.copy(alpha = 0.12f)
                            else -> ScoreAmberContainer.copy(alpha = 0.55f)
                        }
                        val deltaLabel = when {
                            summary.scans.size < 2 -> "${trend.latestScore}%"
                            trend.delta > 0 -> "${trend.latestScore}% (+${trend.delta})"
                            trend.delta < 0 -> "${trend.latestScore}% (${trend.delta})"
                            else -> "${trend.latestScore}% (0)"
                        }
                        val deltaColor = when {
                            summary.scans.size < 2 -> MaterialTheme.colorScheme.onSurface
                            trend.delta > 0 -> ScoreGreen
                            trend.delta < 0 -> ScoreRose
                            else -> ScoreAmber
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipColor,
                            modifier = Modifier.testTag("radar_axis_chip_${trend.label}")
                        ) {
                            Text(
                                text = "${trend.label}: $deltaLabel",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = deltaColor
                            )
                        }
                    }
                }
            }
        }
    }
}
