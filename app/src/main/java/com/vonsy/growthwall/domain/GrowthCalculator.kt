package com.vonsy.growthwall.domain

import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthEvaluation
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.RatingLevel
import com.vonsy.growthwall.data.model.ReferencePoint
import com.vonsy.growthwall.data.model.ReferenceSeries
import com.vonsy.growthwall.data.model.TargetHeightRange
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object GrowthCalculator {

    private const val DAYS_PER_MONTH = 30.4375

    /**
     * Exact age in fractional months between birthDate ("YYYY-MM-DD") and measuredDate ("YYYY-MM-DD").
     */
    fun ageInMonths(birthDateIso: String, measuredDateIso: String): Double {
        val birth = runCatching { LocalDate.parse(birthDateIso) }.getOrNull() ?: return 0.0
        val measured = runCatching { LocalDate.parse(measuredDateIso) }.getOrNull() ?: return 0.0
        val days = ChronoUnit.DAYS.between(birth, measured)
        return (days / DAYS_PER_MONTH).coerceAtLeast(0.0)
    }

    fun currentAgeInMonths(birthDateIso: String, today: LocalDate = LocalDate.now()): Double {
        return ageInMonths(birthDateIso, today.toString())
    }

    fun calculateBmi(heightCm: Double?, weightKg: Double?): Double? {
        if (heightCm == null || weightKg == null || heightCm <= 10.0 || weightKg <= 0.1) return null
        val hMeters = heightCm / 100.0
        val bmi = weightKg / (hMeters * hMeters)
        return (bmi * 10.0).roundToInt() / 10.0
    }

    /**
     * Standard mid-parental genetic target height (CMH / FPH method used in Chinese pediatrics).
     * Boy = (father + mother + 13) / 2 ± 5 cm
     * Girl = (father + mother - 13) / 2 ± 5 cm
     */
    fun calculateTargetHeight(
        gender: Gender,
        fatherHeightCm: Double?,
        motherHeightCm: Double?
    ): TargetHeightRange? {
        if (fatherHeightCm == null || motherHeightCm == null) return null
        if (fatherHeightCm !in 120.0..230.0 || motherHeightCm !in 120.0..220.0) return null
        val target = when (gender) {
            Gender.MALE -> (fatherHeightCm + motherHeightCm + 13.0) / 2.0
            Gender.FEMALE -> (fatherHeightCm + motherHeightCm - 13.0) / 2.0
        }
        val rounded = (target * 10.0).roundToInt() / 10.0
        return TargetHeightRange(
            targetCm = rounded,
            minCm = rounded - 5.0,
            maxCm = rounded + 5.0
        )
    }

    /**
     * Linearly interpolate a ReferencePoint at any fractional ageMonths within the series range.
     */
    fun interpolateReferencePoint(series: ReferenceSeries, ageMonths: Double): ReferencePoint? {
        val pts = series.points
        if (pts.isEmpty()) return null
        if (ageMonths < pts.first().ageMonths - 0.05 || ageMonths > pts.last().ageMonths + 0.05) {
            return null
        }
        val clamped = ageMonths.coerceIn(pts.first().ageMonths, pts.last().ageMonths)

        // Binary search for bracketing points
        var lo = 0
        var hi = pts.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (pts[mid].ageMonths <= clamped) lo = mid else hi = mid
        }
        val a = pts[lo]
        val b = pts[hi]
        if (lo == hi || abs(b.ageMonths - a.ageMonths) < 1e-9) return a

        val t = (clamped - a.ageMonths) / (b.ageMonths - a.ageMonths)
        fun lerp(v0: Double, v1: Double) = v0 + (v1 - v0) * t
        fun lerpNullable(v0: Double?, v1: Double?): Double? =
            if (v0 != null && v1 != null) lerp(v0, v1) else null

        return ReferencePoint(
            ageMonths = clamped,
            p3 = lerp(a.p3, b.p3),
            p10 = lerp(a.p10, b.p10),
            p25 = lerp(a.p25, b.p25),
            p50 = lerp(a.p50, b.p50),
            p75 = lerp(a.p75, b.p75),
            p90 = lerp(a.p90, b.p90),
            p97 = lerp(a.p97, b.p97),
            sdNeg3 = lerp(a.sdNeg3, b.sdNeg3),
            sdNeg2 = lerp(a.sdNeg2, b.sdNeg2),
            sdNeg1 = lerp(a.sdNeg1, b.sdNeg1),
            sd0 = lerp(a.sd0, b.sd0),
            sdPos1 = lerp(a.sdPos1, b.sdPos1),
            sdPos2 = lerp(a.sdPos2, b.sdPos2),
            sdPos3 = lerp(a.sdPos3, b.sdPos3),
            l = lerpNullable(a.l, b.l),
            m = lerpNullable(a.m, b.m),
            s = lerpNullable(a.s, b.s)
        )
    }

    /**
     * Evaluate a measurement value at ageMonths against a ReferenceSeries.
     * Uses LMS Box-Cox (with WHO SD23 restriction for |Z| > 3) when LMS params exist,
     * and piecewise-SD interpolation (per NHC WS/T 423-2022 & WS/T 612-2018) otherwise.
     */
    fun evaluateMeasurement(
        ageMonths: Double,
        value: Double,
        series: ReferenceSeries?
    ): GrowthEvaluation? {
        if (series == null || value <= 0.0) return null
        val ref = interpolateReferencePoint(series, ageMonths) ?: return null

        val zScore = if (ref.l != null && ref.m != null && ref.s != null) {
            computeWhoLmsZScore(value, ref.l, ref.m, ref.s)
        } else {
            computePiecewiseSdZScore(value, ref)
        }.coerceIn(-6.0, 6.0)

        val percentile = (normalCdf(zScore) * 100.0).coerceIn(0.1, 99.9)
        val (ratingLabel, ratingLevel) = classifyGrowth(series.metric, zScore)

        return GrowthEvaluation(
            standardId = series.standardId,
            metric = series.metric,
            ageMonths = ageMonths,
            value = value,
            zScore = (zScore * 100.0).roundToInt() / 100.0,
            percentile = (percentile * 10.0).roundToInt() / 10.0,
            medianAtAge = (ref.p50 * 100.0).roundToInt() / 100.0,
            deltaFromMedian = ((value - ref.p50) * 100.0).roundToInt() / 100.0,
            ratingLabelZh = ratingLabel,
            ratingLevel = ratingLevel
        )
    }

    private fun computeWhoLmsZScore(value: Double, l: Double, m: Double, s: Double): Double {
        val rawZ = if (abs(l) < 1e-7) {
            ln(value / m) / s
        } else {
            ((value / m).pow(l) - 1.0) / (l * s)
        }
        // Apply WHO restricted SD23 adjustment beyond ±3 SD to prevent Box-Cox blow-up
        return when {
            rawZ > 3.0 -> {
                val sd3pos = lmsVal(l, m, s, 3.0)
                val sd2pos = lmsVal(l, m, s, 2.0)
                val sd23 = (sd3pos - sd2pos).coerceAtLeast(1e-6)
                3.0 + (value - sd3pos) / sd23
            }
            rawZ < -3.0 -> {
                val sd3neg = lmsVal(l, m, s, -3.0)
                val sd2neg = lmsVal(l, m, s, -2.0)
                val sd23 = (sd2neg - sd3neg).coerceAtLeast(1e-6)
                -3.0 + (value - sd3neg) / sd23
            }
            else -> rawZ
        }
    }

    private fun lmsVal(l: Double, m: Double, s: Double, z: Double): Double {
        return if (abs(l) < 1e-7) m * exp(s * z) else m * (1.0 + l * s * z).pow(1.0 / l)
    }

    private fun computePiecewiseSdZScore(value: Double, ref: ReferencePoint): Double {
        val knots = doubleArrayOf(
            ref.sdNeg3, ref.sdNeg2, ref.sdNeg1, ref.sd0, ref.sdPos1, ref.sdPos2, ref.sdPos3
        )
        val zs = doubleArrayOf(-3.0, -2.0, -1.0, 0.0, 1.0, 2.0, 3.0)
        if (value <= knots[0]) {
            val step = (knots[1] - knots[0]).coerceAtLeast(1e-6)
            return -3.0 + (value - knots[0]) / step
        }
        if (value >= knots[6]) {
            val step = (knots[6] - knots[5]).coerceAtLeast(1e-6)
            return 3.0 + (value - knots[6]) / step
        }
        for (i in 0 until 6) {
            if (value >= knots[i] && value <= knots[i + 1]) {
                val span = (knots[i + 1] - knots[i]).coerceAtLeast(1e-6)
                return zs[i] + (value - knots[i]) / span
            }
        }
        return 0.0
    }

    /**
     * High-precision standard normal cumulative distribution function Φ(z).
     * Uses Abramowitz & Stegun formula 7.1.26 (max error < 1.5e-7).
     */
    fun normalCdf(z: Double): Double {
        val x = z / sqrt(2.0)
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        val erf = sign * y
        return 0.5 * (1.0 + erf)
    }

    private fun classifyGrowth(metric: GrowthMetric, z: Double): Pair<String, RatingLevel> {
        return when (metric) {
            GrowthMetric.BMI -> when {
                z < -2.0 -> "偏瘦 (<-2SD)" to RatingLevel.LOW
                z < -1.0 -> "偏瘦倾向" to RatingLevel.BELOW_AVG
                z <= 1.0 -> "体型匀称" to RatingLevel.NORMAL
                z <= 2.0 -> "超重趋势" to RatingLevel.ABOVE_AVG
                else -> "偏胖 (>+2SD)" to RatingLevel.HIGH
            }
            else -> when {
                z < -2.0 -> "下等 (<-2SD)" to RatingLevel.LOW
                z < -1.0 -> "中下等" to RatingLevel.BELOW_AVG
                z <= 1.0 -> "中等水平" to RatingLevel.NORMAL
                z <= 2.0 -> "中上等" to RatingLevel.ABOVE_AVG
                else -> "上等 (>+2SD)" to RatingLevel.HIGH
            }
        }
    }

    /**
     * Format age in months into readable Chinese string for TV display.
     */
    fun formatAgeChinese(ageMonths: Double): String {
        if (ageMonths < 0.15) return "出生"
        val totalMonths = ageMonths.roundToInt()
        val years = totalMonths / 12
        val months = totalMonths % 12
        return when {
            years == 0 -> "${months}个月"
            months == 0 -> "${years}岁"
            else -> "${years}岁${months}个月"
        }
    }

    /**
     * Short axis tick label for TV chart X-axis.
     */
    fun formatAxisAge(ageMonths: Double): String {
        val rounded = ageMonths.roundToInt()
        return when {
            rounded == 0 -> "出生"
            rounded % 12 == 0 -> "${rounded / 12}岁"
            rounded < 24 -> "${rounded}月"
            else -> "${rounded / 12}岁${rounded % 12}月"
        }
    }
}
