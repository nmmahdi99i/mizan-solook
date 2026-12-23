package com.solook.mizan.ui.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solook.mizan.domain.engine.toPersianDigits
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.ui.theme.MizanThemeExtras
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure Compose Canvas multi-axis progression line chart with:
 * - Individual colored paths per selected SpiritualAxis
 * - Dashed active capacity ceiling (C_active) when a single axis is focused
 * - Golden subjective mood overlay (1..10 scaled to chart height) for real-vs-computed calibration
 */
@Composable
fun MultiAxisTrendChart(
    points: List<ChartDayPoint>,
    selectedAxes: Set<SpiritualAxis>,
    showMoodOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val extras = MizanThemeExtras.colors
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val moodColor = extras.goldAccent

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "هنوز داده‌ای در این بازه ثبت نشده است",
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    val singleAxis = if (selectedAxes.size == 1) selectedAxes.first() else null
    var rawMax = 50.0
    for (pt in points) {
        for (axis in selectedAxes) {
            rawMax = max(rawMax, pt.scores[axis])
        }
        if (singleAxis != null) {
            rawMax = max(rawMax, pt.capacities[singleAxis])
        }
    }
    // Round up nicely to nearest multiple of 25
    val maxY = (ceil(rawMax / 25.0) * 25.0).coerceAtLeast(50.0)
    val midY = maxY / 2.0

    val axisColorMap = selectedAxes.associateWith { extras.colorForAxis(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis numeric ticks
            Column(
                modifier = Modifier
                    .height(210.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = maxY.toInt().toString().toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = midY.toInt().toString().toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = "۰",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }

            // Main Canvas plot area
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(210.dp)
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                val width = size.width
                val height = size.height
                if (width <= 0f || height <= 0f) return@Canvas

                // 1. Horizontal reference grid lines
                val gridLines = 4
                for (i in 0..gridLines) {
                    val y = height * (i.toFloat() / gridLines.toFloat())
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun xForIndex(index: Int): Float {
                    return if (points.size == 1) {
                        width / 2f
                    } else {
                        // Chronological progression left-to-right (oldest -> newest)
                        (index.toFloat() / (points.size - 1).toFloat()) * width
                    }
                }

                fun yForValue(value: Double): Float {
                    val norm = (value / maxY).coerceIn(0.0, 1.0).toFloat()
                    return height - (norm * height)
                }

                // 2. Optional dashed active capacity line when focusing a single axis
                if (singleAxis != null) {
                    val capColor = axisColorMap.getValue(singleAxis).copy(alpha = 0.55f)
                    val capPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xForIndex(idx)
                        val y = yForValue(pt.capacities[singleAxis])
                        if (idx == 0) capPath.moveTo(x, y) else capPath.lineTo(x, y)
                    }
                    if (points.size == 1) {
                        val y = yForValue(points[0].capacities[singleAxis])
                        drawLine(
                            color = capColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    } else {
                        drawPath(
                            path = capPath,
                            color = capColor,
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }

                // 3. Draw each selected axis trend line
                for (axis in selectedAxes) {
                    val color = axisColorMap.getValue(axis)
                    if (points.size == 1) {
                        val cx = xForIndex(0)
                        val cy = yForValue(points[0].scores[axis])
                        drawCircle(color = color, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    } else {
                        val path = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = xForIndex(idx)
                            val y = yForValue(pt.scores[axis])
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        // Highlight latest point
                        val lastX = xForIndex(points.lastIndex)
                        val lastY = yForValue(points.last().scores[axis])
                        drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
                    }
                }

                // 4. Optional golden subjective mood overlay (1..10 mapped to 0..maxY)
                if (showMoodOverlay) {
                    val moodCoords = mutableListOf<Offset>()
                    points.forEachIndexed { idx, pt ->
                        val p = pt.subjectivePeace
                        val c = pt.subjectiveConnection
                        val avgMood: Double? = when {
                            p != null && c != null -> (p + c) / 2.0
                            p != null -> p.toDouble()
                            c != null -> c.toDouble()
                            else -> null
                        }
                        if (avgMood != null) {
                            val scaledVal = (avgMood / 10.0) * maxY
                            moodCoords += Offset(xForIndex(idx), yForValue(scaledVal))
                        }
                    }

                    if (moodCoords.size >= 2) {
                        val moodPath = Path()
                        moodCoords.forEachIndexed { i, off ->
                            if (i == 0) moodPath.moveTo(off.x, off.y) else moodPath.lineTo(off.x, off.y)
                        }
                        drawPath(
                            path = moodPath,
                            color = moodColor.copy(alpha = 0.8f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                    moodCoords.forEach { pt ->
                        drawCircle(
                            color = moodColor,
                            radius = 3.5.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        // X-axis date labels (start, middle, end)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().labelFa,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            if (points.size >= 3) {
                Text(
                    text = points[points.size / 2].labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
            if (points.size >= 2) {
                Text(
                    text = points.last().labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

/**
 * Circular animated Canvas ring for 40-day Chehelleh mastery tracking.
 */
@Composable
fun ChehellehProgressRing(
    currentDay: Int,
    targetDays: Int,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val extras = MizanThemeExtras.colors
    val isCompleted = currentDay >= targetDays
    val ringColor = if (isCompleted) extras.goldAccent else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val animatedSweep by animateFloatAsState(
        targetValue = (progressFraction.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 550),
        label = "chehelleh_sweep"
    )

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(60.dp)) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currentDay.toString().toPersianDigits(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ringColor
            )
            Text(
                text = "از ${targetDays.toString().toPersianDigits()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
