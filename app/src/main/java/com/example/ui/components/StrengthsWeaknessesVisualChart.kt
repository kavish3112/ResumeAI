package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScoreBreakdown
import com.example.data.model.SkillStrength
import com.example.data.model.SkillWeakness
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import com.example.ui.theme.ScoreRoseContainer
import kotlin.math.roundToInt

enum class DashboardSkillFilter(val label: String) {
    ALL("All"),
    STRENGTHS("Strengths"),
    WEAKNESSES("Weaknesses")
}

data class CompetencyChartPoint(
    val id: String,
    val label: String,
    val shortLabel: String,
    val score: Int,
    val isStrength: Boolean,
    val summaryText: String,
    val actionOrEdgeText: String
)

fun buildCompetencyChartPoints(
    strengths: List<SkillStrength>,
    weaknesses: List<SkillWeakness>,
    breakdown: ScoreBreakdown
): List<CompetencyChartPoint> {
    val baseStrength = ((breakdown.keywordRelevanceScore + breakdown.impactMetricsScore) / 2)
        .coerceIn(74, 92)
    val baseWeakness = ((breakdown.clarityLengthScore + breakdown.formattingStructureScore) / 2 - 22)
        .coerceIn(32, 58)

    val strengthPoints = strengths.mapIndexed { index, item ->
        val score = (baseStrength + 6 - (index * 4)).coerceIn(72, 96)
        CompetencyChartPoint(
            id = "strength_$index",
            label = item.area,
            shortLabel = abbreviateAxisLabel(item.area),
            score = score,
            isStrength = true,
            summaryText = item.details.ifBlank { "Demonstrated competitive capability in ${item.area}." },
            actionOrEdgeText = item.marketAdvantage.ifBlank { "Strong recruiter differentiator for target roles." }
        )
    }

    val weaknessPoints = weaknesses.mapIndexed { index, item ->
        val score = (baseWeakness - (index * 5)).coerceIn(24, 62)
        CompetencyChartPoint(
            id = "weakness_$index",
            label = item.area,
            shortLabel = abbreviateAxisLabel(item.area),
            score = score,
            isStrength = false,
            summaryText = item.impactOnHiring.ifBlank { "May reduce ATS ranking or recruiter confidence." },
            actionOrEdgeText = item.recommendedFix.ifBlank { "Add quantified project evidence addressing ${item.area}." }
        )
    }

    return strengthPoints + weaknessPoints
}

private fun abbreviateAxisLabel(raw: String): String {
    val cleaned = raw.trim()
        .replace("&", "")
        .replace("/", " ")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (cleaned.isEmpty()) return "Skill"
    val first = cleaned.first()
    return if (first.length <= 8) first else first.take(7) + "."
}

/**
 * Recharts-inspired Competency Balance Donut Chart showing Strength vs. Weakness proportion
 * alongside overall balance telemetry.
 */
@Composable
fun CompetencyBalanceDonutCard(
    strengthsCount: Int,
    weaknessesCount: Int,
    overallScore: Int,
    modifier: Modifier = Modifier
) {
    val total = (strengthsCount + weaknessesCount).coerceAtLeast(1)
    val strengthFraction = strengthsCount.toFloat() / total.toFloat()
    val strengthPercent = (strengthFraction * 100f).roundToInt()
    val weaknessFraction = 1f - strengthFraction

    val donutAnim = remember { Animatable(0f) }
    LaunchedEffect(strengthsCount, weaknessesCount, overallScore) {
        donutAnim.snapTo(0f)
        donutAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("competency_balance_donut_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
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
                        color = ScoreGreenContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DonutLarge,
                                contentDescription = "Competency balance donut chart",
                                tint = ScoreGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Skill Balance Ratio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Strengths vs. gap areas across target role criteria",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Recharts-style Donut Canvas
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(124.dp)
                            .testTag("competency_donut_canvas")
                    ) {
                        val strokeWidth = 18.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f
                        )
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )

                        val progress = donutAnim.value
                        val gapDeg = if (strengthsCount > 0 && weaknessesCount > 0) 6f else 0f
                        val strengthSweep = (360f * strengthFraction * progress - gapDeg).coerceAtLeast(0f)
                        val weaknessSweep = (360f * weaknessFraction * progress - gapDeg).coerceAtLeast(0f)

                        if (strengthSweep > 0.5f) {
                            drawArc(
                                color = ScoreGreen,
                                startAngle = -90f,
                                sweepAngle = strengthSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }

                        if (weaknessSweep > 0.5f) {
                            drawArc(
                                color = ScoreAmber,
                                startAngle = -90f + 360f * strengthFraction * progress + gapDeg / 2f,
                                sweepAngle = weaknessSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$strengthPercent%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (strengthPercent >= 50) ScoreGreen else ScoreAmber
                        )
                        Text(
                            text = "Strong",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Legend + KPI Summary Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalanceStatRow(
                        label = "Strong Skill Areas",
                        countText = "$strengthsCount",
                        badgeColor = ScoreGreen,
                        containerColor = ScoreGreenContainer
                    )
                    BalanceStatRow(
                        label = "Weakness / Gaps",
                        countText = "$weaknessesCount",
                        badgeColor = ScoreAmber,
                        containerColor = ScoreAmberContainer
                    )
                    BalanceStatRow(
                        label = "Target Readiness",
                        countText = when {
                            overallScore >= 85 && strengthsCount >= weaknessesCount -> "High"
                            overallScore >= 70 -> "Good"
                            else -> "Needs Focus"
                        },
                        badgeColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceStatRow(
    label: String,
    countText: String,
    badgeColor: Color,
    containerColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = containerColor
            ) {
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Recharts-inspired Interactive Cartesian BarChart displaying Skill Strengths (Green)
 * and Skill Weaknesses (Amber/Rose) against a 75% hiring benchmark threshold, complete
 * with dashed Cartesian gridlines, tap-to-inspect bars, and an animated Tooltip panel.
 */
@Composable
fun SkillStrengthsWeaknessesChartCard(
    allPoints: List<CompetencyChartPoint>,
    selectedFilter: DashboardSkillFilter,
    onSelectFilter: (DashboardSkillFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val visiblePoints = remember(allPoints, selectedFilter) {
        when (selectedFilter) {
            DashboardSkillFilter.ALL -> allPoints
            DashboardSkillFilter.STRENGTHS -> allPoints.filter { it.isStrength }
            DashboardSkillFilter.WEAKNESSES -> allPoints.filter { !it.isStrength }
        }
    }

    var selectedIndex by remember(selectedFilter, visiblePoints.size) { mutableIntStateOf(0) }
    val safeSelectedIndex = selectedIndex.coerceIn(0, (visiblePoints.size - 1).coerceAtLeast(0))

    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(visiblePoints) {
        barAnim.snapTo(0f)
        barAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("strengths_weaknesses_chart_card"),
        shape = RoundedCornerShape(22.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = "Strengths and weaknesses bar chart",
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Strengths vs. Weaknesses Chart",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any bar or chip to inspect hiring impact & fixes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Filter Chips synced with breakdown list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardSkillFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        DashboardSkillFilter.ALL -> allPoints.size
                        DashboardSkillFilter.STRENGTHS -> allPoints.count { it.isStrength }
                        DashboardSkillFilter.WEAKNESSES -> allPoints.count { !it.isStrength }
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text("${filter.label} ($count)", fontWeight = FontWeight.SemiBold) },
                        colors = when (filter) {
                            DashboardSkillFilter.STRENGTHS -> FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScoreGreenContainer,
                                selectedLabelColor = ScoreGreen
                            )
                            DashboardSkillFilter.WEAKNESSES -> FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ScoreAmberContainer,
                                selectedLabelColor = ScoreAmber
                            )
                            DashboardSkillFilter.ALL -> FilterChipDefaults.filterChipColors()
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dashboard_filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = ScoreGreen, label = "Strength (72–96%)")
                ChartLegendDot(color = ScoreAmber, label = "Weakness (<65%)")
                ChartLegendDot(color = primaryColor, label = "75% Target")
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (visiblePoints.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No competencies match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                // Recharts-style Cartesian Canvas BarChart
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                                .testTag("strengths_weaknesses_bar_canvas")
                                .pointerInput(visiblePoints) {
                                    detectTapGestures { offset ->
                                        val yAxisWidth = 36.dp.toPx()
                                        val plotWidth = (size.width - yAxisWidth).coerceAtLeast(1f)
                                        val relX = offset.x - yAxisWidth
                                        if (relX >= 0f && visiblePoints.isNotEmpty()) {
                                            val slot = plotWidth / visiblePoints.size
                                            selectedIndex = (relX / slot).toInt()
                                                .coerceIn(0, visiblePoints.lastIndex)
                                        }
                                    }
                                }
                        ) {
                            val yAxisWidth = 36.dp.toPx()
                            val topPad = 22.dp.toPx()
                            val bottomPad = 26.dp.toPx()
                            val plotWidth = (size.width - yAxisWidth).coerceAtLeast(1f)
                            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                            val yAxisPaint = Paint().apply {
                                color = onSurfaceVariantArgb
                                textSize = 9.5.sp.toPx()
                                textAlign = Paint.Align.RIGHT
                                isAntiAlias = true
                            }

                            // Horizontal CartesianGrid lines
                            listOf(0, 25, 50, 75, 100).forEach { tick ->
                                val frac = tick / 100f
                                val y = topPad + chartHeight * (1f - frac)
                                val isTargetLine = tick == 75
                                drawLine(
                                    color = if (isTargetLine) primaryColor.copy(alpha = 0.65f) else gridColor,
                                    start = Offset(yAxisWidth, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = if (tick == 0 || isTargetLine) 1.4.dp.toPx() else 1.dp.toPx(),
                                    pathEffect = if (tick == 0) null else dashEffect
                                )
                                if (tick == 0 || tick == 50 || tick == 75 || tick == 100) {
                                    drawContext.canvas.nativeCanvas.drawText(
                                        "$tick%",
                                        yAxisWidth - 6.dp.toPx(),
                                        y + 3.dp.toPx(),
                                        yAxisPaint
                                    )
                                }
                            }

                            val slotWidth = plotWidth / visiblePoints.size
                            val barWidth = (slotWidth * 0.48f).coerceIn(16.dp.toPx(), 40.dp.toPx())
                            val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

                            val valuePaint = Paint().apply {
                                color = onSurfaceArgb
                                textSize = 10.sp.toPx()
                                textAlign = Paint.Align.CENTER
                                isFakeBoldText = true
                                isAntiAlias = true
                            }

                            val xLabelPaint = Paint().apply {
                                color = onSurfaceVariantArgb
                                textSize = 9.5.sp.toPx()
                                textAlign = Paint.Align.CENTER
                                isAntiAlias = true
                            }

                            visiblePoints.forEachIndexed { index, point ->
                                val centerX = yAxisWidth + slotWidth * index + slotWidth / 2f
                                val leftX = centerX - barWidth / 2f
                                val isSelected = index == safeSelectedIndex
                                val barColor = when {
                                    point.isStrength -> ScoreGreen
                                    point.score < 42 -> ScoreRose
                                    else -> ScoreAmber
                                }

                                // Track
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(leftX, topPad),
                                    size = Size(barWidth, chartHeight),
                                    cornerRadius = corner
                                )

                                val animatedHeight = ((point.score / 100f) * chartHeight * barAnim.value)
                                    .coerceAtLeast(4.dp.toPx())
                                val barTopY = topPad + chartHeight - animatedHeight

                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            barColor,
                                            barColor.copy(alpha = if (isSelected) 0.88f else 0.65f)
                                        ),
                                        startY = barTopY,
                                        endY = topPad + chartHeight
                                    ),
                                    topLeft = Offset(leftX, barTopY),
                                    size = Size(barWidth, animatedHeight),
                                    cornerRadius = corner
                                )

                                if (isSelected) {
                                    drawRoundRect(
                                        color = Color(onSurfaceArgb).copy(alpha = 0.55f),
                                        topLeft = Offset(leftX, barTopY),
                                        size = Size(barWidth, animatedHeight),
                                        cornerRadius = corner,
                                        style = Stroke(width = 1.6.dp.toPx())
                                    )
                                }

                                valuePaint.color = if (isSelected) barColor.toArgb() else onSurfaceArgb
                                drawContext.canvas.nativeCanvas.drawText(
                                    "${point.score}%",
                                    centerX,
                                    barTopY - 5.dp.toPx(),
                                    valuePaint
                                )

                                xLabelPaint.color = if (isSelected) onSurfaceArgb else onSurfaceVariantArgb
                                xLabelPaint.isFakeBoldText = isSelected
                                drawContext.canvas.nativeCanvas.drawText(
                                    point.shortLabel,
                                    centerX,
                                    size.height - 4.dp.toPx(),
                                    xLabelPaint
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Accessible 48dp+ selector strip matching each bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visiblePoints.forEachIndexed { index, point ->
                                val selected = index == safeSelectedIndex
                                val accent = when {
                                    point.isStrength -> ScoreGreen
                                    point.score < 42 -> ScoreRose
                                    else -> ScoreAmber
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedIndex = index }
                                        .testTag("competency_bar_chip_$index")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = point.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${point.score}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Recharts-style Tooltip Panel
                val activePoint = visiblePoints[safeSelectedIndex]
                AnimatedContent(
                    targetState = activePoint,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                    label = "competency_chart_tooltip"
                ) { point ->
                    val badgeColor = if (point.isStrength) ScoreGreen else ScoreAmber
                    val containerColor = if (point.isStrength) {
                        ScoreGreenContainer.copy(alpha = 0.42f)
                    } else {
                        ScoreAmberContainer.copy(alpha = 0.42f)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("strength_weakness_chart_tooltip"),
                        shape = RoundedCornerShape(14.dp),
                        color = containerColor,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (point.isStrength) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = if (point.isStrength) "Strength area" else "Weakness area",
                                        tint = badgeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = point.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor
                                ) {
                                    Text(
                                        text = if (point.isStrength) "Strength • ${point.score}%" else "Gap • ${point.score}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = point.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 18.sp
                            )
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (point.isStrength) {
                                        "Market Edge: ${point.actionOrEdgeText}"
                                    } else {
                                        "Recommended Fix: ${point.actionOrEdgeText}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
