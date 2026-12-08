package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeAnalysisResult
import com.example.data.model.SalaryEstimateRecord
import com.example.ui.theme.SalaryPurple
import com.example.ui.theme.SalaryPurpleContainer
import com.example.ui.theme.ScoreAmber
import com.example.ui.theme.ScoreAmberContainer
import com.example.ui.theme.ScoreGreen
import com.example.ui.theme.ScoreGreenContainer
import com.example.ui.theme.ScoreRose
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale

@Composable
fun CareerProgressTrackerCard(
    analyses: List<ResumeAnalysisResult>,
    salaryHistory: List<SalaryEstimateRecord>,
    onDeleteSalaryRecord: ((String) -> Unit)? = null,
    onClearSalaryHistory: (() -> Unit)? = null,
    onSelectSalaryRecord: ((SalaryEstimateRecord) -> Unit)? = null,
    onSelectAnalysis: ((ResumeAnalysisResult) -> Unit)? = null,
    modifier: Modifier = Modifier,
    showSavedEntriesList: Boolean = true
) {
    val chronologicalScores = remember(analyses) {
        analyses.sortedBy { it.timestamp }.takeLast(10)
    }
    val chronologicalSalaries = remember(salaryHistory) {
        salaryHistory.filter { it.medianSalary > 0 }.sortedBy { it.timestamp }.takeLast(10)
    }

    val latestScore = chronologicalScores.lastOrNull()?.overallScore
    val firstScore = chronologicalScores.firstOrNull()?.overallScore
    val scoreDelta = if (chronologicalScores.size >= 2 && latestScore != null && firstScore != null) {
        latestScore - firstScore
    } else null

    val latestSalary = chronologicalSalaries.lastOrNull()?.medianSalary
    val firstSalary = chronologicalSalaries.firstOrNull()?.medianSalary
    val salaryDelta = if (chronologicalSalaries.size >= 2 && latestSalary != null && firstSalary != null) {
        latestSalary - firstSalary
    } else null

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("career_progress_tracker_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = "Career Progress Over Time",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Career Progress Over Time",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Room-saved resume scores & salary estimates",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (salaryHistory.isNotEmpty() && onClearSalaryHistory != null) {
                    TextButton(
                        onClick = onClearSalaryHistory,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_salary_history_button")
                    ) {
                        Text("Clear Salaries", color = ScoreRose)
                    }
                }
            }

            // KPI Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressKpiBox(
                    title = "Latest Score",
                    value = latestScore?.let { "$it%" } ?: "--",
                    deltaLabel = scoreDelta?.let {
                        when {
                            it > 0 -> "+$it pts"
                            it < 0 -> "$it pts"
                            else -> "Steady"
                        }
                    } ?: "${chronologicalScores.size} saved",
                    accentColor = if ((scoreDelta ?: 0) >= 0) ScoreGreen else ScoreAmber,
                    containerColor = if ((scoreDelta ?: 0) >= 0) ScoreGreenContainer else ScoreAmberContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("progress_score_kpi")
                )
                ProgressKpiBox(
                    title = "Latest Salary",
                    value = latestSalary?.let { "$${it / 1000}k" } ?: "--",
                    deltaLabel = salaryDelta?.let {
                        val k = it / 1000
                        when {
                            k > 0 -> "+$${k}k"
                            k < 0 -> "-$${-k}k"
                            else -> "Steady"
                        }
                    } ?: "${chronologicalSalaries.size} saved",
                    accentColor = SalaryPurple,
                    containerColor = SalaryPurpleContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("progress_salary_kpi")
                )
            }

            if (chronologicalScores.isEmpty() && chronologicalSalaries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("career_progress_empty_state")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "No historical progress snapshots yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Run a Resume Analysis or Gemini Salary Estimate to automatically log score and compensation milestones into Room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Historical Resume Score Trajectory Chart
                if (chronologicalScores.isNotEmpty()) {
                    TrajectoryLineChartCard(
                        title = "Resume ATS Score History (${chronologicalScores.size})",
                        points = chronologicalScores.map { res ->
                            ChartDatum(
                                label = SimpleDateFormat("M/d", Locale.getDefault()).format(Date(res.timestamp)),
                                value = res.overallScore.toFloat(),
                                formattedValue = "${res.overallScore}%",
                                roleHint = res.targetRole
                            )
                        },
                        lineColor = ScoreGreen,
                        minFloor = 0f,
                        maxCeiling = 100f,
                        canvasTestTag = "career_score_history_canvas"
                    )
                }

                // Historical Salary Estimate Trajectory Chart
                if (chronologicalSalaries.isNotEmpty()) {
                    val minSal = (chronologicalSalaries.minOf { it.medianSalary } * 0.85f).coerceAtLeast(10_000f)
                    val maxSal = (chronologicalSalaries.maxOf { it.medianSalary } * 1.12f).coerceAtLeast(minSal + 10_000f)
                    TrajectoryLineChartCard(
                        title = "Median Salary Estimate History (${chronologicalSalaries.size})",
                        points = chronologicalSalaries.map { rec ->
                            ChartDatum(
                                label = SimpleDateFormat("M/d", Locale.getDefault()).format(Date(rec.timestamp)),
                                value = rec.medianSalary.toFloat(),
                                formattedValue = "$${rec.medianSalary / 1000}k",
                                roleHint = rec.targetRole
                            )
                        },
                        lineColor = SalaryPurple,
                        minFloor = minSal,
                        maxCeiling = maxSal,
                        canvasTestTag = "career_salary_history_canvas"
                    )
                }

                // Room-Saved Salary Estimates List
                if (showSavedEntriesList && salaryHistory.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Saved Salary Estimate Snapshots (${salaryHistory.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    salaryHistory.take(8).forEachIndexed { index, record ->
                        SavedSalaryHistoryRow(
                            record = record,
                            index = index,
                            onClick = { onSelectSalaryRecord?.invoke(record) },
                            onDelete = if (onDeleteSalaryRecord != null) {
                                { onDeleteSalaryRecord(record.id) }
                            } else null
                        )
                    }
                }

                // Quick clickable recent score snapshots if callback supplied
                if (showSavedEntriesList && onSelectAnalysis != null && analyses.isNotEmpty() && salaryHistory.isEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                        text = "Recent Score Snapshots (${analyses.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    analyses.take(4).forEachIndexed { index, analysis ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAnalysis(analysis) }
                                .testTag("progress_analysis_row_$index"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = analysis.targetRole,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(analysis.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${analysis.overallScore}% (${analysis.scoreGrade})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ScoreGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ChartDatum(
    val label: String,
    val value: Float,
    val formattedValue: String,
    val roleHint: String
)

@Composable
private fun ProgressKpiBox(
    title: String,
    value: String,
    deltaLabel: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = deltaLabel,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun TrajectoryLineChartCard(
    title: String,
    points: List<ChartDatum>,
    lineColor: Color,
    minFloor: Float,
    maxCeiling: Float,
    canvasTestTag: String
) {
    val labelColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val valueColorArgb = lineColor.toArgb()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = lineColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                points.lastOrNull()?.let { latest ->
                    Text(
                        text = latest.roleHint.take(18),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .testTag(canvasTestTag)
            ) {
                val padTop = 18.dp.toPx()
                val padBottom = 20.dp.toPx()
                val padSide = 18.dp.toPx()
                val chartW = (size.width - padSide * 2f).coerceAtLeast(10f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(10f)
                val span = (maxCeiling - minFloor).coerceAtLeast(1f)

                for (i in 0..2) {
                    val y = padTop + chartH * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padSide, y),
                        end = Offset(size.width - padSide, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                val labelPaint = Paint().apply {
                    color = labelColorArgb
                    textSize = 9.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val valPaint = Paint().apply {
                    color = valueColorArgb
                    textSize = 9.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }

                if (points.size == 1) {
                    val p = points.first()
                    val cx = size.width / 2f
                    val norm = ((p.value - minFloor) / span).coerceIn(0.1f, 0.9f)
                    val cy = padTop + chartH * (1f - norm)
                    drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 12.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    drawContext.canvas.nativeCanvas.drawText(p.formattedValue, cx, (cy - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()), valPaint)
                    drawContext.canvas.nativeCanvas.drawText(p.label, cx, size.height - 3.dp.toPx(), labelPaint)
                    return@Canvas
                }

                val stepX = chartW / (points.size - 1).coerceAtLeast(1)
                val linePath = Path()
                val areaPath = Path()

                points.forEachIndexed { idx, datum ->
                    val x = padSide + idx * stepX
                    val norm = ((datum.value - minFloor) / span).coerceIn(0f, 1f)
                    val y = padTop + chartH * (1f - norm)

                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        areaPath.moveTo(x, padTop + chartH)
                        areaPath.lineTo(x, y)
                    } else {
                        val prevX = padSide + (idx - 1) * stepX
                        val prevNorm = ((points[idx - 1].value - minFloor) / span).coerceIn(0f, 1f)
                        val prevY = padTop + chartH * (1f - prevNorm)
                        val midX = (prevX + x) / 2f
                        linePath.cubicTo(midX, prevY, midX, y, x, y)
                        areaPath.cubicTo(midX, prevY, midX, y, x, y)
                    }
                    if (idx == points.lastIndex) {
                        areaPath.lineTo(x, padTop + chartH)
                        areaPath.close()
                    }
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.01f)),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEachIndexed { idx, datum ->
                    val x = padSide + idx * stepX
                    val norm = ((datum.value - minFloor) / span).coerceIn(0f, 1f)
                    val y = padTop + chartH * (1f - norm)
                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
                    drawContext.canvas.nativeCanvas.drawText(
                        datum.formattedValue,
                        x,
                        (y - 8.dp.toPx()).coerceAtLeast(10.dp.toPx()),
                        valPaint
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        datum.label,
                        x,
                        size.height - 3.dp.toPx(),
                        labelPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedSalaryHistoryRow(
    record: SalaryEstimateRecord,
    index: Int,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val formatter = remember(record.currency) {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
            runCatching {
                if (record.currency.length == 3) {
                    currency = Currency.getInstance(record.currency.uppercase(Locale.US))
                }
            }
        }
    }
    val dateLabel = remember(record.timestamp) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(record.timestamp))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("salary_history_row_$index"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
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
                Surface(
                    shape = CircleShape,
                    color = SalaryPurpleContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            tint = SalaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.targetRole,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.experienceLevel} • ${record.location}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$dateLabel • ${record.sourceBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatter.format(record.medianSalary)}/yr",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalaryPurple
                    )
                    Text(
                        text = "${formatter.format(record.minSalary)}–${formatter.format(record.maxSalary)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_salary_record_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete salary estimate",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
