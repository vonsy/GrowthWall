package com.vonsy.growthwall.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.model.AgeRangePreset
import com.vonsy.growthwall.data.model.CurveDisplayMode
import com.vonsy.growthwall.data.model.EnrichedMeasurement
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.ReferencePoint
import com.vonsy.growthwall.data.model.ReferenceSeries
import com.vonsy.growthwall.data.model.TargetHeightRange
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Big-screen 4K-ready Android TV Growth Chart Canvas.
 * Renders official WHO or China NHC reference bands (P3-P97 or ±3SD),
 * optional mid-parental target height line, child's actual trajectory,
 * and interactive focus callout on the selected milestone point.
 */
@Composable
fun GrowthChartCanvas(
    series: ReferenceSeries?,
    measurements: List<EnrichedMeasurement>,
    metric: GrowthMetric,
    displayMode: CurveDisplayMode,
    ageRangePreset: AgeRangePreset,
    focusedMeasurementId: Long?,
    accentColor: Color,
    targetHeight: TargetHeightRange?,
    modifier: Modifier = Modifier
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    val metricPoints = remember(measurements, metric) {
        measurements.mapNotNull { m ->
            val v = m.valueFor(metric) ?: return@mapNotNull null
            m to v
        }.sortedBy { it.first.ageMonths }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(tvScale.cardRadius))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(tvScale.cardRadius))
            .padding(tvScale.dp(10f))
    ) {
        if (series == null || series.points.isEmpty()) {
            Text(
                text = "当前标准暂未收录此年龄段「${metric.labelZh}」参考曲线",
                color = palette.textMuted,
                fontSize = tvScale.sp(14f),
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = tvScale.factor
            val padLeft = 56f * scale
            val padRight = 52f * scale
            val padTop = 24f * scale
            val padBottom = 38f * scale

            val plotLeft = padLeft
            val plotRight = size.width - padRight
            val plotTop = padTop
            val plotBottom = size.height - padBottom
            val plotW = (plotRight - plotLeft).coerceAtLeast(10f)
            val plotH = (plotBottom - plotTop).coerceAtLeast(10f)

            // 1. Determine X-axis month range
            val seriesMinM = series.minMonth
            val seriesMaxM = series.maxMonth
            val (minMonth, maxMonth) = computeAgeWindow(
                preset = ageRangePreset,
                seriesMinM = seriesMinM,
                seriesMaxM = seriesMaxM,
                childAges = metricPoints.map { it.first.ageMonths }
            )

            // 2. Filter reference points within window (with 1 knot padding on each side)
            val allPts = series.points
            val firstIdx = allPts.indexOfLast { it.ageMonths <= minMonth }.coerceAtLeast(0)
            val lastIdx = allPts.indexOfFirst { it.ageMonths >= maxMonth }.let {
                if (it < 0) allPts.lastIndex else it
            }
            val visibleRef = allPts.subList(firstIdx, (lastIdx + 1).coerceAtMost(allPts.size))

            // 3. Determine Y-axis min/max covering both visible reference curves and child measurements
            val lowRefValues = visibleRef.map { if (displayMode == CurveDisplayMode.PERCENTILE) it.p3 else it.sdNeg3 }
            val highRefValues = visibleRef.map { if (displayMode == CurveDisplayMode.PERCENTILE) it.p97 else it.sdPos3 }
            val visibleChildValues = metricPoints
                .filter { it.first.ageMonths in (minMonth - 1.0)..(maxMonth + 1.0) }
                .map { it.second }

            var rawMinY = (lowRefValues.minOrNull() ?: 0.0)
            var rawMaxY = (highRefValues.maxOrNull() ?: 100.0)
            if (visibleChildValues.isNotEmpty()) {
                rawMinY = min(rawMinY, visibleChildValues.min())
                rawMaxY = max(rawMaxY, visibleChildValues.max())
            }
            if (metric == GrowthMetric.HEIGHT && targetHeight != null && maxMonth >= 180.0) {
                rawMaxY = max(rawMaxY, targetHeight.targetCm + 4.0)
            }
            val ySpan = (rawMaxY - rawMinY).coerceAtLeast(2.0)
            val yStep = niceStep(ySpan / 6.0)
            val minY = floor((rawMinY - ySpan * 0.05) / yStep) * yStep
            val maxY = ceil((rawMaxY + ySpan * 0.06) / yStep) * yStep

            fun xOf(month: Double): Float {
                val frac = ((month - minMonth) / (maxMonth - minMonth).coerceAtLeast(1.0)).toFloat()
                return plotLeft + frac * plotW
            }

            fun yOf(value: Double): Float {
                val frac = ((value - minY) / (maxY - minY).coerceAtLeast(0.1)).toFloat()
                return plotBottom - frac * plotH
            }

            // Prepare crisp native text paints for 10-foot TV legibility
            val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textMuted.toArgb()
                textSize = 11.5f * scale * density
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val curveLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.textSecondary.toArgb()
                textSize = 10.5f * scale * density
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            // 4. Draw horizontal Y grid lines & Y axis ticks
            var yTick = minY
            var guard = 0
            while (yTick <= maxY + yStep * 0.01 && guard < 20) {
                val py = yOf(yTick)
                if (py in (plotTop - 2f)..(plotBottom + 2f)) {
                    drawLine(
                        color = palette.chartGrid,
                        start = Offset(plotLeft, py),
                        end = Offset(plotRight, py),
                        strokeWidth = 1f * scale
                    )
                    axisPaint.textAlign = Paint.Align.RIGHT
                    val label = if (yStep >= 1.0) "${yTick.toInt()}" else String.format("%.1f", yTick)
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        plotLeft - 8f * scale,
                        py + 4f * scale * density,
                        axisPaint
                    )
                }
                yTick += yStep
                guard++
            }
            // Y-axis unit header
            axisPaint.textAlign = Paint.Align.LEFT
            drawContext.canvas.nativeCanvas.drawText(
                metric.unit,
                6f * scale,
                plotTop - 6f * scale,
                axisPaint
            )

            // 5. Draw vertical X grid lines & age ticks
            val ageSpan = maxMonth - minMonth
            val xStepMonths = when {
                ageSpan <= 18.0 -> 3.0
                ageSpan <= 36.0 -> 6.0
                ageSpan <= 90.0 -> 12.0
                ageSpan <= 156.0 -> 12.0
                else -> 24.0
            }
            val firstTick = ceil(minMonth / xStepMonths) * xStepMonths
            var xTick = firstTick
            guard = 0
            while (xTick <= maxMonth + 0.01 && guard < 30) {
                val px = xOf(xTick)
                if (px in (plotLeft - 2f)..(plotRight + 2f)) {
                    drawLine(
                        color = palette.chartGrid.copy(alpha = 0.7f),
                        start = Offset(px, plotTop),
                        end = Offset(px, plotBottom),
                        strokeWidth = 1f * scale
                    )
                    axisPaint.textAlign = Paint.Align.CENTER
                    drawContext.canvas.nativeCanvas.drawText(
                        GrowthCalculator.formatAxisAge(xTick),
                        px,
                        plotBottom + 18f * scale * density / 1.3f,
                        axisPaint
                    )
                }
                xTick += xStepMonths
                guard++
            }

            // 6. Helper to sample reference curve cleanly clamped to [minMonth, maxMonth]
            val sampledRef = buildSampledPoints(series, minMonth, maxMonth, steps = 72)

            // 7. Draw translucent reference bands (outer, mid, inner)
            if (sampledRef.size >= 2) {
                if (displayMode == CurveDisplayMode.PERCENTILE) {
                    drawBandFill(sampledRef, { it.p3 }, { it.p97 }, ::xOf, ::yOf, palette.chartBandOuter)
                    drawBandFill(sampledRef, { it.p10 }, { it.p90 }, ::xOf, ::yOf, palette.chartBandMid)
                    drawBandFill(sampledRef, { it.p25 }, { it.p75 }, ::xOf, ::yOf, palette.chartBandInner)
                } else {
                    drawBandFill(sampledRef, { it.sdNeg3 }, { it.sdPos3 }, ::xOf, ::yOf, palette.chartBandOuter)
                    drawBandFill(sampledRef, { it.sdNeg2 }, { it.sdPos2 }, ::xOf, ::yOf, palette.chartBandMid)
                    drawBandFill(sampledRef, { it.sdNeg1 }, { it.sdPos1 }, ::xOf, ::yOf, palette.chartBandInner)
                }

                // 8. Draw the 7 reference curves + right-edge labels with collision avoidance
                data class CurveSpec(
                    val label: String,
                    val selector: (ReferencePoint) -> Double,
                    val isMedian: Boolean,
                    val isExtreme: Boolean
                )

                val specs = if (displayMode == CurveDisplayMode.PERCENTILE) {
                    listOf(
                        CurveSpec("P97", { it.p97 }, isMedian = false, isExtreme = true),
                        CurveSpec("P90", { it.p90 }, isMedian = false, isExtreme = false),
                        CurveSpec("P75", { it.p75 }, isMedian = false, isExtreme = false),
                        CurveSpec("P50", { it.p50 }, isMedian = true, isExtreme = false),
                        CurveSpec("P25", { it.p25 }, isMedian = false, isExtreme = false),
                        CurveSpec("P10", { it.p10 }, isMedian = false, isExtreme = false),
                        CurveSpec("P3", { it.p3 }, isMedian = false, isExtreme = true)
                    )
                } else {
                    listOf(
                        CurveSpec("+3SD", { it.sdPos3 }, isMedian = false, isExtreme = true),
                        CurveSpec("+2SD", { it.sdPos2 }, isMedian = false, isExtreme = false),
                        CurveSpec("+1SD", { it.sdPos1 }, isMedian = false, isExtreme = false),
                        CurveSpec("中位", { it.sd0 }, isMedian = true, isExtreme = false),
                        CurveSpec("-1SD", { it.sdNeg1 }, isMedian = false, isExtreme = false),
                        CurveSpec("-2SD", { it.sdNeg2 }, isMedian = false, isExtreme = false),
                        CurveSpec("-3SD", { it.sdNeg3 }, isMedian = false, isExtreme = true)
                    )
                }

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f * scale, 6f * scale), 0f)
                val labelPositions = mutableListOf<Triple<String, Float, Boolean>>()

                for (spec in specs) {
                    val path = Path()
                    sampledRef.forEachIndexed { idx, pt ->
                        val px = xOf(pt.ageMonths)
                        val py = yOf(spec.selector(pt))
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = when {
                            spec.isMedian -> palette.chartMedianLine
                            spec.isExtreme -> palette.chartBandLine.copy(alpha = 0.75f)
                            else -> palette.chartBandLine
                        },
                        style = Stroke(
                            width = if (spec.isMedian) 2.2f * scale else 1.2f * scale,
                            pathEffect = if (spec.isMedian) dashEffect else null,
                            cap = StrokeCap.Round
                        )
                    )
                    val endY = yOf(spec.selector(sampledRef.last()))
                    labelPositions.add(Triple(spec.label, endY, spec.isMedian))
                }

                // Draw right-edge labels with minimal spacing to prevent overlap
                val minLabelGap = 13f * scale * density
                var lastDrawnY = -1000f
                for ((lbl, rawY, isMed) in labelPositions) {
                    val drawnY = max(rawY, lastDrawnY + minLabelGap).coerceIn(plotTop + 8f, plotBottom)
                    curveLabelPaint.color = if (isMed) palette.textPrimary.toArgb() else palette.textMuted.toArgb()
                    curveLabelPaint.textAlign = Paint.Align.LEFT
                    drawContext.canvas.nativeCanvas.drawText(
                        lbl,
                        plotRight + 6f * scale,
                        drawnY + 3.5f * scale * density,
                        curveLabelPaint
                    )
                    lastDrawnY = drawnY
                }
            }

            // 9. Optional Mid-Parental Target Height marker on Height chart
            if (metric == GrowthMetric.HEIGHT && targetHeight != null && targetHeight.targetCm in minY..maxY) {
                val ty = yOf(targetHeight.targetCm)
                drawLine(
                    color = palette.accentAmber.copy(alpha = 0.75f),
                    start = Offset(plotLeft, ty),
                    end = Offset(plotRight, ty),
                    strokeWidth = 1.6f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * scale, 6f * scale), 0f)
                )
                val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentAmber.toArgb()
                    textSize = 10f * scale * density
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "遗传靶身高 ${String.format("%.1f", targetHeight.targetCm)} cm",
                    plotRight - 8f * scale,
                    ty - 5f * scale,
                    targetPaint
                )
            }

            // 10. Draw child's actual measurement curve & points
            val visiblePoints = metricPoints.filter {
                it.first.ageMonths in minMonth..maxMonth
            }

            if (visiblePoints.size >= 2) {
                val userPath = Path()
                visiblePoints.forEachIndexed { idx, (m, v) ->
                    val px = xOf(m.ageMonths)
                    val py = yOf(v)
                    if (idx == 0) userPath.moveTo(px, py) else userPath.lineTo(px, py)
                }
                // Soft glow under the trajectory line for living-room visibility
                drawPath(
                    path = userPath,
                    color = accentColor.copy(alpha = 0.25f),
                    style = Stroke(
                        width = 8f * scale,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = userPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.85f), accentColor)
                    ),
                    style = Stroke(
                        width = 3.4f * scale,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // 11. Draw data dots and highlight focused milestone point
            visiblePoints.forEach { (m, v) ->
                val px = xOf(m.ageMonths)
                val py = yOf(v)
                val isFocused = (m.id == focusedMeasurementId)

                if (isFocused) {
                    // Crosshair guide lines
                    drawLine(
                        color = accentColor.copy(alpha = 0.45f),
                        start = Offset(px, plotTop),
                        end = Offset(px, plotBottom),
                        strokeWidth = 1.3f * scale,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
                    )
                    drawLine(
                        color = accentColor.copy(alpha = 0.35f),
                        start = Offset(plotLeft, py),
                        end = Offset(plotRight, py),
                        strokeWidth = 1.1f * scale,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)
                    )
                    // Outer halo ring
                    drawCircle(
                        color = accentColor.copy(alpha = 0.28f),
                        radius = 12f * scale,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.5f * scale,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 4.2f * scale,
                        center = Offset(px, py)
                    )
                } else {
                    drawCircle(
                        color = palette.surface,
                        radius = 5f * scale,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 3.6f * scale,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBandFill(
    points: List<ReferencePoint>,
    low: (ReferencePoint) -> Double,
    high: (ReferencePoint) -> Double,
    xOf: (Double) -> Float,
    yOf: (Double) -> Float,
    color: Color
) {
    val path = Path()
    points.forEachIndexed { idx, pt ->
        val px = xOf(pt.ageMonths)
        val py = yOf(high(pt))
        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    for (i in points.lastIndex downTo 0) {
        val pt = points[i]
        path.lineTo(xOf(pt.ageMonths), yOf(low(pt)))
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun buildSampledPoints(
    series: ReferenceSeries,
    minMonth: Double,
    maxMonth: Double,
    steps: Int
): List<ReferencePoint> {
    val clampedMin = max(minMonth, series.minMonth)
    val clampedMax = min(maxMonth, series.maxMonth)
    if (clampedMax <= clampedMin) return emptyList()
    val result = ArrayList<ReferencePoint>(steps + 1)
    for (i in 0..steps) {
        val m = clampedMin + (clampedMax - clampedMin) * (i.toDouble() / steps)
        GrowthCalculator.interpolateReferencePoint(series, m)?.let { result.add(it) }
    }
    return result
}

private fun computeAgeWindow(
    preset: AgeRangePreset,
    seriesMinM: Double,
    seriesMaxM: Double,
    childAges: List<Double>
): Pair<Double, Double> {
    if (preset != AgeRangePreset.AUTO && preset.minMonths != null && preset.maxMonths != null) {
        val lo = preset.minMonths.coerceIn(seriesMinM, max(seriesMinM, seriesMaxM - 6.0))
        val hi = preset.maxMonths.coerceIn(lo + 6.0, seriesMaxM)
        return lo to hi
    }
    if (childAges.isEmpty()) {
        return seriesMinM to min(seriesMaxM, 60.0)
    }
    val maxChildAge = childAges.max()
    val smartMax = when {
        maxChildAge <= 18.0 -> 24.0
        maxChildAge <= 32.0 -> 36.0
        maxChildAge <= 54.0 -> 60.0
        maxChildAge <= 78.0 -> 84.0
        maxChildAge <= 132.0 -> 144.0
        else -> seriesMaxM
    }
    val hi = min(seriesMaxM, max(smartMax, maxChildAge + 6.0)).coerceAtLeast(seriesMinM + 12.0)
    return seriesMinM to hi
}

private fun niceStep(rawStep: Double): Double {
    val magnitude = Math.pow(10.0, floor(Math.log10(rawStep.coerceAtLeast(0.01))))
    val normalized = rawStep / magnitude
    val nice = when {
        normalized <= 1.2 -> 1.0
        normalized <= 2.5 -> 2.0
        normalized <= 5.5 -> 5.0
        else -> 10.0
    }
    return nice * magnitude
}
