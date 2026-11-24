package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ScoreCategoryBarItem(
    val id: String,
    val shortLabel: String,
    val fullTitle: String,
    val score: Int,
    val color: Color,
    val diagnosticTip: String
)

/**
 * ResumeScoreCard Component
 *
 * Displays:
 * 1. An animated radial Gauge Chart for the overall resume score (0-100) with grade & tier zones.
 * 2. An interactive Recharts-inspired Bar Chart breaking down Impact, Clarity, Keywords, and Format scores
 *    with dashed gridlines, Y-axis scale ticks, animated gradient bars, and tap-to-inspect tooltips.
 */
@Composable
fun ResumeScoreCard(
    score: Int,
    grade: String,
    scoreExplanation: String,
    breakdown: ScoreBreakdown,
    modifier: Modifier = Modifier
) {
    val clampedScore = score.coerceIn(0, 100)
    var animationTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(clampedScore, breakdown) {
        animationTriggered = true
    }

    val animatedScoreNumber by animateIntAsState(
        targetValue = if (animationTriggered) clampedScore else 0,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "resume_score_counter"
    )

    val scoreColor = when {
        clampedScore >= 85 -> ScoreGreen
        clampedScore >= 70 -> MaterialTheme.colorScheme.primary
        clampedScore >= 55 -> ScoreAmber
        else -> ScoreRose
    }

    val scoreTierLabel = when {
        clampedScore >= 85 -> "Top Match"
        clampedScore >= 70 -> "Strong Fit"
        clampedScore >= 55 -> "Competitive"
        else -> "Needs Work"
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val categories = remember(breakdown, primaryColor, secondaryColor, tertiaryColor) {
        listOf(
            ScoreCategoryBarItem(
                id = "impact",
                shortLabel = "Impact",
                fullTitle = "Quantified Impact & Metrics",
                score = breakdown.impactMetricsScore.coerceIn(0, 100),
                color = if (breakdown.impactMetricsScore >= 70) ScoreGreen else ScoreAmber,
                diagnosticTip = if (breakdown.impactMetricsScore >= 75) {
                    "Strong use of measurable outcomes, percentages, and delivery metrics."
                } else {
                    "Add numbers, latency/cost savings, or revenue impact to experience bullets."
                }
            ),
            ScoreCategoryBarItem(
                id = "clarity",
                shortLabel = "Clarity",
                fullTitle = "Clarity, Brevity & Readability",
                score = breakdown.clarityLengthScore.coerceIn(0, 100),
                color = secondaryColor,
                diagnosticTip = if (breakdown.clarityLengthScore >= 75) {
                    "Concise action-led phrasing that recruiters can scan in under 8 seconds."
                } else {
                    "Trim multi-line bullets to crisp 1-2 line statements starting with strong verbs."
                }
            ),
            ScoreCategoryBarItem(
                id = "keywords",
                shortLabel = "Keywords",
                fullTitle = "Keyword & Role Optimization",
                score = breakdown.keywordRelevanceScore.coerceIn(0, 100),
                color = primaryColor,
                diagnosticTip = if (breakdown.keywordRelevanceScore >= 75) {
                    "High alignment with ATS role keywords and domain-specific tooling."
                } else {
                    "Weave target role tools, frameworks, and domain keywords into recent roles."
                }
            ),
            ScoreCategoryBarItem(
                id = "format",
                shortLabel = "Format",
                fullTitle = "ATS Structure & Formatting",
                score = breakdown.formattingStructureScore.coerceIn(0, 100),
                color = tertiaryColor,
                diagnosticTip = if (breakdown.formattingStructureScore >= 75) {
                    "Clean section hierarchy that parses reliably across modern ATS engines."
                } else {
                    "Standardize section headings (Summary, Skills, Experience, Education)."
                }
            )
        )
    }

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val selectedCategory = categories[selectedCategoryIndex.coerceIn(0, categories.lastIndex)]

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_score_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Card Header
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Resume Score Card",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Resume Score & Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Overall ATS gauge & category metrics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scoreColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Grade $grade",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Responsive Layout: Side-by-side on tablets/wide screens, stacked on compact screens
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        GaugeChartSection(
                            targetScore = clampedScore,
                            animatedScoreNumber = animatedScoreNumber,
                            scoreColor = scoreColor,
                            tierLabel = scoreTierLabel,
                            modifier = Modifier.weight(0.92f)
                        )
                        CategoryBarChartSection(
                            categories = categories,
                            selectedIndex = selectedCategoryIndex,
                            onSelectCategory = { selectedCategoryIndex = it },
                            modifier = Modifier.weight(1.08f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        GaugeChartSection(
                            targetScore = clampedScore,
                            animatedScoreNumber = animatedScoreNumber,
                            scoreColor = scoreColor,
                            tierLabel = scoreTierLabel,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CategoryBarChartSection(
                            categories = categories,
                            selectedIndex = selectedCategoryIndex,
                            onSelectCategory = { selectedCategoryIndex = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Category Interactive Tooltip Card (Recharts-style hover/click inspector)
            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "category_tooltip_transition"
            ) { activeCategory ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("score_category_tooltip"),
                    shape = RoundedCornerShape(16.dp),
                    color = activeCategory.color.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, activeCategory.color.copy(alpha = 0.28f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(activeCategory.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeCategory.fullTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${activeCategory.score}/100",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = activeCategory.color
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeCategory.diagnosticTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            if (scoreExplanation.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Score calculation explanation",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = scoreExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeChartSection(
    targetScore: Int,
    animatedScoreNumber: Int,
    scoreColor: Color,
    tierLabel: String,
    modifier: Modifier = Modifier
) {
    val gaugeAnim = remember { Animatable(0f) }
    LaunchedEffect(targetScore) {
        gaugeAnim.snapTo(0f)
        gaugeAnim.animateTo(
            targetValue = targetScore / 100f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryZoneColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Overall score gauge chart",
                        tint = scoreColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Overall Score Gauge",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scoreColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = tierLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .size(196.dp)
                        .testTag("resume_score_gauge_canvas")
                ) {
                    val startAngle = 150f
                    val totalSweep = 240f
                    val strokePx = 18.dp.toPx()
                    val inset = strokePx / 2f + 14.dp.toPx()
                    val arcSize = Size(
                        width = (size.width - inset * 2f).coerceAtLeast(24f),
                        height = (size.height - inset * 2f).coerceAtLeast(24f)
                    )
                    val topLeft = Offset(inset, inset)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val arcRadius = arcSize.width / 2f

                    // Outer subtle tier reference bands (Rose -> Amber -> Primary -> Green)
                    val outerRadius = arcRadius + strokePx * 0.72f
                    val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                    val outerSize = Size(outerRadius * 2f, outerRadius * 2f)
                    val zoneSegments = listOf(
                        Triple(0f, 0.54f, ScoreRose.copy(alpha = 0.35f)),
                        Triple(0.55f, 0.69f, ScoreAmber.copy(alpha = 0.40f)),
                        Triple(0.70f, 0.84f, primaryZoneColor.copy(alpha = 0.40f)),
                        Triple(0.85f, 1.00f, ScoreGreen.copy(alpha = 0.45f))
                    )
                    zoneSegments.forEach { (startFrac, endFrac, zoneColor) ->
                        drawArc(
                            color = zoneColor,
                            startAngle = startAngle + (startFrac * totalSweep),
                            sweepAngle = ((endFrac - startFrac) * totalSweep).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = outerTopLeft,
                            size = outerSize,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Main background track arc
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Animated progress arc
                    val currentProgress = gaugeAnim.value.coerceIn(0f, 1f)
                    val sweep = currentProgress * totalSweep
                    if (sweep > 0.5f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    scoreColor.copy(alpha = 0.72f),
                                    scoreColor,
                                    scoreColor
                                ),
                                center = center
                            ),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    // Gauge tick marks & labels (0, 25, 50, 75, 100)
                    val labelPaint = android.graphics.Paint().apply {
                        color = onSurfaceVariantArgb
                        textSize = 9.5.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    val tickValues = listOf(0, 25, 50, 75, 100)
                    tickValues.forEach { tick ->
                        val frac = tick / 100f
                        val angleRad = ((startAngle + frac * totalSweep) * PI / 180.0)
                        val innerTickR = arcRadius - strokePx * 0.85f
                        val outerTickR = arcRadius - strokePx * 0.58f
                        drawLine(
                            color = Color(onSurfaceVariantArgb).copy(alpha = 0.45f),
                            start = Offset(
                                x = center.x + (cos(angleRad) * innerTickR).toFloat(),
                                y = center.y + (sin(angleRad) * innerTickR).toFloat()
                            ),
                            end = Offset(
                                x = center.x + (cos(angleRad) * outerTickR).toFloat(),
                                y = center.y + (sin(angleRad) * outerTickR).toFloat()
                            ),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        if (tick == 0 || tick == 50 || tick == 100) {
                            val labelR = arcRadius - strokePx * 1.32f
                            val lx = center.x + (cos(angleRad) * labelR).toFloat()
                            val ly = center.y + (sin(angleRad) * labelR).toFloat() + 3.dp.toPx()
                            drawContext.canvas.nativeCanvas.drawText(
                                tick.toString(),
                                lx,
                                ly,
                                labelPaint
                            )
                        }
                    }

                    // Indicator dot + subtle needle pointer at current sweep tip
                    val indicatorAngleRad = ((startAngle + sweep) * PI / 180.0)
                    val tipX = center.x + (cos(indicatorAngleRad) * arcRadius).toFloat()
                    val tipY = center.y + (sin(indicatorAngleRad) * arcRadius).toFloat()
                    val pointerInnerR = arcRadius - strokePx * 0.9f
                    drawLine(
                        color = Color(onSurfaceArgb).copy(alpha = 0.35f),
                        start = Offset(
                            x = center.x + (cos(indicatorAngleRad) * pointerInnerR).toFloat(),
                            y = center.y + (sin(indicatorAngleRad) * pointerInnerR).toFloat()
                        ),
                        end = Offset(tipX, tipY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 7.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                    drawCircle(
                        color = scoreColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                }

                // Centered numeric score readout inside the gauge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    Text(
                        text = "$animatedScoreNumber",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "out of 100",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBarChartSection(
    categories: List<ScoreCategoryBarItem>,
    selectedIndex: Int,
    onSelectCategory: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(categories) {
        barAnim.snapTo(0f)
        barAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Category score breakdown bar chart",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Tap bar to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .testTag("resume_score_bar_canvas")
                    .pointerInput(categories) {
                        detectTapGestures { offset ->
                            val yAxisWidth = 34.dp.toPx()
                            val plotWidth = (size.width - yAxisWidth).coerceAtLeast(1f)
                            val relX = offset.x - yAxisWidth
                            if (relX >= 0f && categories.isNotEmpty()) {
                                val slot = plotWidth / categories.size
                                val idx = (relX / slot).toInt().coerceIn(0, categories.lastIndex)
                                onSelectCategory(idx)
                            }
                        }
                    }
            ) {
                val yAxisWidth = 34.dp.toPx()
                val topPadding = 20.dp.toPx()
                val bottomPadding = 24.dp.toPx()
                val plotWidth = (size.width - yAxisWidth).coerceAtLeast(1f)
                val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(24f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                val yAxisPaint = android.graphics.Paint().apply {
                    color = onSurfaceVariantArgb
                    textSize = 9.5.sp.toPx()
                    textAlign = android.graphics.Paint.Align.RIGHT
                    isAntiAlias = true
                }

                // Recharts-style horizontal dashed gridlines (0, 25, 50, 75, 100)
                val gridTicks = listOf(0, 25, 50, 75, 100)
                gridTicks.forEach { tick ->
                    val frac = tick / 100f
                    val y = topPadding + chartHeight * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(yAxisWidth, y),
                        end = Offset(size.width, y),
                        strokeWidth = if (tick == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                        pathEffect = if (tick == 0) null else dashEffect
                    )
                    if (tick == 0 || tick == 50 || tick == 100) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "$tick%",
                            yAxisWidth - 6.dp.toPx(),
                            y + 3.dp.toPx(),
                            yAxisPaint
                        )
                    }
                }

                if (categories.isEmpty()) return@Canvas

                val slotWidth = plotWidth / categories.size
                val barWidth = (slotWidth * 0.46f).coerceIn(18.dp.toPx(), 42.dp.toPx())
                val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                val valuePaint = android.graphics.Paint().apply {
                    color = onSurfaceArgb
                    textSize = 11.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }

                val xLabelPaint = android.graphics.Paint().apply {
                    color = onSurfaceVariantArgb
                    textSize = 10.5.sp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                }

                categories.forEachIndexed { index, item ->
                    val centerX = yAxisWidth + slotWidth * index + slotWidth / 2f
                    val leftX = centerX - barWidth / 2f
                    val isSelected = index == selectedIndex

                    // Full-height subtle background column track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(leftX, topPadding),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = corner
                    )

                    val animatedHeight = ((item.score / 100f) * chartHeight * barAnim.value)
                        .coerceAtLeast(4.dp.toPx())
                    val barTopY = topPadding + chartHeight - animatedHeight

                    // Animated gradient bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                item.color,
                                item.color.copy(alpha = if (isSelected) 0.85f else 0.65f)
                            ),
                            startY = barTopY,
                            endY = topPadding + chartHeight
                        ),
                        topLeft = Offset(leftX, barTopY),
                        size = Size(barWidth, animatedHeight),
                        cornerRadius = corner
                    )

                    if (isSelected) {
                        drawRoundRect(
                            color = Color(onSurfaceArgb).copy(alpha = 0.45f),
                            topLeft = Offset(leftX, barTopY),
                            size = Size(barWidth, animatedHeight),
                            cornerRadius = corner,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }

                    // Value label above bar
                    valuePaint.color = if (isSelected) item.color.toArgb() else onSurfaceArgb
                    drawContext.canvas.nativeCanvas.drawText(
                        "${item.score}%",
                        centerX,
                        barTopY - 6.dp.toPx(),
                        valuePaint
                    )

                    // Category label below X-axis
                    xLabelPaint.color = if (isSelected) onSurfaceArgb else onSurfaceVariantArgb
                    xLabelPaint.isFakeBoldText = isSelected
                    drawContext.canvas.nativeCanvas.drawText(
                        item.shortLabel,
                        centerX,
                        size.height - 4.dp.toPx(),
                        xLabelPaint
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(10.dp))

            // Accessible 48dp+ category selector chips matching each bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) item.color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) item.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCategory(index) }
                            .testTag("score_category_bar_$index")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = item.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) item.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.score}%",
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
}
