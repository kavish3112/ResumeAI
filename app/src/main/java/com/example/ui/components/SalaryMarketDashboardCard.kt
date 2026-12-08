package com.example.ui.components

import android.content.Intent
import android.graphics.Paint
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.RoleSalaryComparisonItem
import com.example.data.model.SalaryEstimation
import com.example.data.repository.ResumeQualityEngine
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Clean Material 3 Dashboard displaying:
 * - Executive Compensation Summary & Percentile Distribution (Min / P25 / Median / P75 / Max)
 * - Recommended Job Roles Compensation Comparison vs Resume Skill Fit
 * - Current Market Trend Drivers & Top-Paying Skills
 * - 5-Year Projected Compensation Trajectory
 * - Google Search Grounding Sources & Search Suggestions (when grounded with Gemini 4 Hydrogen)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaryMarketDashboardCard(
    result: SalaryEstimation,
    evaluatedRole: String,
    evaluatedExperience: String,
    evaluatedLocation: String,
    sourceBadge: String?,
    resumeJobTitles: List<String> = emptyList(),
    onSelectRecommendedRole: ((RoleSalaryComparisonItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val formatter = remember(result.currency) {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
            runCatching {
                if (result.currency.length == 3) {
                    currency = Currency.getInstance(result.currency.uppercase(Locale.US))
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_market_dashboard_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Primary Executive Compensation Summary Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("salary_result_card"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sourceBadge?.uppercase()
                            ?: result.dataTimestampLabel.ifBlank { "ESTIMATED MARKET RANGE" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ScoreGreenContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = "Market demand level",
                                tint = ScoreGreen,
                                modifier = Modifier.size(13.dp)
                            )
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

                Spacer(modifier = Modifier.height(10.dp))

                // Median Salary Hero + YoY Trend + Resume Skill Fit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${formatter.format(result.medianSalary)} / yr",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SalaryPurple
                        )
                        Text(
                            text = "Median Market Compensation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (result.yoyTrendPercent.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SalaryPurpleContainer,
                                modifier = Modifier.testTag("salary_yoy_trend_badge")
                            ) {
                                Text(
                                    text = result.yoyTrendPercent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SalaryPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (result.resumeSkillFitScore > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.testTag("salary_resume_fit_badge")
                            ) {
                                Text(
                                    text = "${result.resumeSkillFitScore}% Resume Fit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Role: ${evaluatedRole.ifBlank { "Target Role" }} • $evaluatedExperience • ${evaluatedLocation.ifBlank { "United States (Remote)" }}",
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

                if (result.percentile25Salary > 0 && result.percentile75Salary > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_percentiles_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DashboardPercentileChip(
                            label = "25th Pct",
                            value = formatter.format(result.percentile25Salary),
                            modifier = Modifier.weight(1f)
                        )
                        DashboardPercentileChip(
                            label = "Median (50th)",
                            value = formatter.format(result.medianSalary),
                            modifier = Modifier.weight(1f),
                            highlight = true
                        )
                        DashboardPercentileChip(
                            label = "75th Pct",
                            value = formatter.format(result.percentile75Salary),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Min - Max Gradient Range Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "10th Pct: ${formatter.format(result.minSalary)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "90th Pct: ${formatter.format(result.maxSalary)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                SalaryPercentileRangeCanvas(
                    minSalary = result.minSalary,
                    p25Salary = result.percentile25Salary,
                    medianSalary = result.medianSalary,
                    p75Salary = result.percentile75Salary,
                    maxSalary = result.maxSalary
                )

                if (result.marketTrendDrivers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_market_trend_drivers"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Current Market Trend Drivers:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.marketTrendDrivers.forEach { driver ->
                            Text(
                                text = "• $driver",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (result.topPayingSkills.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "High-Premium Skills in Your Resume & Market:",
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
                                color = ScoreGreenContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "★ $skill",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ScoreGreen
                                )
                            }
                        }
                    }
                }

                if (result.salaryBoostPotential.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SalaryPurpleContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = SalaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = result.marketInsight,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // 2. Recommended Job Roles Compensation Comparison Dashboard
        if (result.roleBenchmarks.isNotEmpty()) {
            RecommendedRolesSalaryComparisonCard(
                benchmarks = result.roleBenchmarks,
                activeRole = evaluatedRole,
                formatter = formatter,
                onSelectRole = onSelectRecommendedRole
            )
        }

        // 3. 5-Year Projected Salary Growth Chart
        DashboardFiveYearTrendChart(
            baseMedianSalary = result.medianSalary,
            targetRole = evaluatedRole
        )

        // 4. Google Search Grounding Sources & Queries Card (Compliance with Firebase Grounding Attribution)
        if (result.webSearchQueries.isNotEmpty() ||
            result.groundingSources.isNotEmpty() ||
            result.searchEntryPointHtml.isNotBlank()
        ) {
            GoogleSearchGroundingAttributionCard(
                webSearchQueries = result.webSearchQueries,
                groundingSources = result.groundingSources,
                searchEntryPointHtml = result.searchEntryPointHtml
            )
        }
    }
}

@Composable
private fun SalaryPercentileRangeCanvas(
    minSalary: Int,
    p25Salary: Int,
    medianSalary: Int,
    p75Salary: Int,
    maxSalary: Int
) {
    val span = (maxSalary - minSalary).coerceAtLeast(1).toFloat()
    val p25Frac = ((if (p25Salary > minSalary) p25Salary else minSalary) - minSalary) / span
    val medFrac = (medianSalary - minSalary) / span
    val p75Frac = ((if (p75Salary > medianSalary) p75Salary else maxSalary) - minSalary) / span

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
    ) {
        val barH = 8.dp.toPx()
        val cy = size.height / 2f
        val topY = cy - barH / 2f

        // Base full min..max track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topY),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )

        // Highlighted IQR (25th..75th percentile)
        val iqrStart = (p25Frac.coerceIn(0f, 0.9f)) * size.width
        val iqrEnd = (p75Frac.coerceIn(p25Frac + 0.05f, 1f)) * size.width
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(SalaryPurple.copy(alpha = 0.7f), ScoreGreen)
            ),
            topLeft = Offset(iqrStart, topY),
            size = Size((iqrEnd - iqrStart).coerceAtLeast(8f), barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )

        // Median marker dot
        val medX = (medFrac.coerceIn(0.05f, 0.95f)) * size.width
        drawCircle(
            color = Color.White,
            radius = 7.dp.toPx(),
            center = Offset(medX, cy)
        )
        drawCircle(
            color = SalaryPurple,
            radius = 5.dp.toPx(),
            center = Offset(medX, cy)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendedRolesSalaryComparisonCard(
    benchmarks: List<RoleSalaryComparisonItem>,
    activeRole: String,
    formatter: NumberFormat,
    onSelectRole: ((RoleSalaryComparisonItem) -> Unit)?
) {
    val maxBenchmarkSalary = remember(benchmarks) {
        benchmarks.maxOfOrNull { maxOf(it.maxSalary, it.medianSalary) }?.coerceAtLeast(1) ?: 200_000
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_role_comparison_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = SalaryPurpleContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Recommended job roles comparison",
                            tint = SalaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Resume Fit & Salary Across Recommended Roles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Comparing pay bands & skill alignment for your top ${benchmarks.size} matching roles",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Visual Horizontal Bar Comparison Chart across Recommended Roles
            RoleMedianSalaryComparisonChart(
                benchmarks = benchmarks,
                maxBenchmarkSalary = maxBenchmarkSalary
            )

            benchmarks.forEachIndexed { idx, item ->
                val isSelected = activeRole.equals(item.roleTitle, ignoreCase = true)
                val barColor = when {
                    item.matchScore >= 85 -> ScoreGreen
                    item.matchScore >= 72 -> SalaryPurple
                    else -> ScoreAmber
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        SalaryPurpleContainer.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            SalaryPurple.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .then(
                            if (onSelectRole != null) {
                                Modifier.clickable { onSelectRole(item) }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("salary_role_comparison_item_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Icon(
                                    imageVector = Icons.Default.WorkOutline,
                                    contentDescription = null,
                                    tint = if (isSelected) SalaryPurple else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.roleTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = barColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${item.matchScore}% Fit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Median ${formatter.format(item.medianSalary)}/yr",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SalaryPurple
                            )
                            Text(
                                text = "${formatter.format(item.minSalary)} – ${formatter.format(item.maxSalary)}" +
                                    if (item.yoyTrendPercent.isNotBlank()) " • ${item.yoyTrendPercent}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.compensationSummary.isNotBlank()) {
                            Text(
                                text = item.compensationSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.matchedSkills.isNotEmpty() || item.premiumSkillsToAdd.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.matchedSkills.take(3).forEach { matched ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ScoreGreenContainer.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = "✓ $matched",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ScoreGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                item.premiumSkillsToAdd.take(2).forEach { addSkill ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ScoreAmberContainer.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            text = "+$addSkill boost",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ScoreAmber,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleMedianSalaryComparisonChart(
    benchmarks: List<RoleSalaryComparisonItem>,
    maxBenchmarkSalary: Int
) {
    val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_role_comparison_chart")
    ) {
        val chartHeight = (benchmarks.size * 42 + 12).dp
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val rowH = size.height / benchmarks.size.coerceAtLeast(1)
            val labelWidth = (size.width * 0.36f).coerceAtLeast(80f)
            val valueLabelWidth = 54.dp.toPx()
            val barMaxW = (size.width - labelWidth - valueLabelWidth).coerceAtLeast(40f)

            val rolePaint = Paint().apply {
                color = labelColor
                textSize = 11.sp.toPx()
                isFakeBoldText = true
                isAntiAlias = true
            }
            val valPaint = Paint().apply {
                color = subColor
                textSize = 10.5.sp.toPx()
                textAlign = Paint.Align.RIGHT
                isFakeBoldText = true
                isAntiAlias = true
            }

            benchmarks.forEachIndexed { idx, item ->
                val centerY = idx * rowH + rowH / 2f
                val barH = 12.dp.toPx()
                val topY = centerY - barH / 2f

                val shortTitle = if (item.roleTitle.length > 18) {
                    item.roleTitle.take(16) + "…"
                } else {
                    item.roleTitle
                }
                drawContext.canvas.nativeCanvas.drawText(
                    shortTitle,
                    0f,
                    centerY + 4.dp.toPx(),
                    rolePaint
                )

                // Full background bar
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(labelWidth, topY),
                    size = Size(barMaxW, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                )

                // Range band (min..max)
                val minFrac = (item.minSalary.toFloat() / maxBenchmarkSalary).coerceIn(0.05f, 0.95f)
                val maxFrac = (item.maxSalary.toFloat() / maxBenchmarkSalary).coerceIn(minFrac + 0.04f, 1f)
                val medFrac = (item.medianSalary.toFloat() / maxBenchmarkSalary).coerceIn(minFrac, maxFrac)

                drawRoundRect(
                    color = SalaryPurple.copy(alpha = 0.25f),
                    topLeft = Offset(labelWidth + minFrac * barMaxW, topY),
                    size = Size(((maxFrac - minFrac) * barMaxW).coerceAtLeast(6f), barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                )

                // Active fill up to median
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(SalaryPurple, ScoreGreen)
                    ),
                    topLeft = Offset(labelWidth, topY),
                    size = Size((medFrac * barMaxW).coerceAtLeast(10f), barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                )

                drawContext.canvas.nativeCanvas.drawText(
                    "$${item.medianSalary / 1000}k",
                    size.width,
                    centerY + 4.dp.toPx(),
                    valPaint
                )
            }
        }
    }
}

@Composable
private fun DashboardPercentileChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) SalaryPurpleContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) SalaryPurple else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DashboardFiveYearTrendChart(
    baseMedianSalary: Int,
    targetRole: String
) {
    val projection = remember(baseMedianSalary) {
        ResumeQualityEngine.buildFiveYearSalaryProjection(baseMedianSalary)
    }
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_trend_chart_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "5-Year Projected Salary Trajectory",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Projected growth for ${targetRole.ifBlank { "Target Role" }} (Standard vs Upskilled track)",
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

                projection.forEachIndexed { idx, (_, pair) ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoogleSearchGroundingAttributionCard(
    webSearchQueries: List<String>,
    groundingSources: List<com.example.data.model.GroundingSource>,
    searchEntryPointHtml: String
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_grounding_sources_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "Google Search Grounded Sources",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Grounded in Live Google Search Market Data",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Powered by Gemini 4 Hydrogen with real-time web compensation sources",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (webSearchQueries.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    webSearchQueries.take(4).forEachIndexed { idx, query ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("salary_grounding_query_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = query,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (groundingSources.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Verified Sources:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    groundingSources.take(5).forEachIndexed { idx, source ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(source.uri))
                                        )
                                    }
                                }
                                .testTag("salary_grounding_source_chip_$idx")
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
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = source.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (source.domain.isNotBlank()) {
                                            Text(
                                                text = source.domain,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open source ${source.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (searchEntryPointHtml.isNotBlank()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("salary_search_entry_point_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            settings.javaScriptEnabled = false
                            loadDataWithBaseURL(
                                null,
                                searchEntryPointHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(
                            null,
                            searchEntryPointHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                )
            }
        }
    }
}
