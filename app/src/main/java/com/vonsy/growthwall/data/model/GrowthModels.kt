package com.vonsy.growthwall.data.model

enum class Gender(val code: String, val labelZh: String, val shortZh: String) {
    MALE("MALE", "男", "男孩"),
    FEMALE("FEMALE", "女", "女孩");

    companion object {
        fun fromCode(code: String): Gender =
            entries.firstOrNull { it.code == code } ?: MALE
    }
}

enum class MemberRole(val code: String, val labelZh: String) {
    CHILD("CHILD", "儿童"),
    FAMILY("FAMILY", "家庭成员");

    companion object {
        fun fromCode(code: String): MemberRole =
            entries.firstOrNull { it.code == code } ?: CHILD
    }
}

enum class GrowthStandardId(
    val code: String,
    val labelZh: String,
    val shortLabelZh: String,
    val subtitleZh: String,
    val assetFileName: String
) {
    CHINA_NHC(
        code = "CHINA_NHC",
        labelZh = "中国卫健委标准",
        shortLabelZh = "卫健委标准",
        subtitleZh = "WS/T 423-2022 (0–7岁) · WS/T 612-2018 (7–18岁身高)",
        assetFileName = "standards/nhc_standards.json"
    ),
    WHO(
        code = "WHO",
        labelZh = "世界卫生组织 WHO",
        shortLabelZh = "WHO 标准",
        subtitleZh = "WHO 2006 (0–5岁) · WHO 2007 (5–19岁)",
        assetFileName = "standards/who_standards.json"
    );

    fun toggle(): GrowthStandardId = when (this) {
        CHINA_NHC -> WHO
        WHO -> CHINA_NHC
    }
}

enum class GrowthMetric(
    val code: String,
    val labelZh: String,
    val unit: String,
    val decimals: Int
) {
    HEIGHT("HEIGHT", "身高 / 身长", "cm", 1),
    WEIGHT("WEIGHT", "体重", "kg", 2),
    BMI("BMI", "体质指数 BMI", "kg/m²", 1),
    HEAD("HEAD", "头围", "cm", 1)
}

enum class CurveDisplayMode(val labelZh: String) {
    PERCENTILE("百分位 (P3–P97)"),
    SD("标准差 (±3SD)")
}

enum class AgeRangePreset(
    val labelZh: String,
    val minMonths: Double?,
    val maxMonths: Double?
) {
    AUTO("智能适配", null, null),
    AGE_0_2("0–2岁", 0.0, 24.0),
    AGE_0_5("0–5岁", 0.0, 60.0),
    AGE_0_7("0–7岁", 0.0, 84.0),
    AGE_2_12("2–12岁", 24.0, 144.0),
    AGE_0_18("0–18岁", 0.0, 216.0)
}

/**
 * Immutable read-only knot on a clinical growth reference curve.
 */
data class ReferencePoint(
    val ageMonths: Double,
    val p3: Double,
    val p10: Double,
    val p25: Double,
    val p50: Double,
    val p75: Double,
    val p90: Double,
    val p97: Double,
    val sdNeg3: Double,
    val sdNeg2: Double,
    val sdNeg1: Double,
    val sd0: Double,
    val sdPos1: Double,
    val sdPos2: Double,
    val sdPos3: Double,
    val l: Double? = null,
    val m: Double? = null,
    val s: Double? = null
)

data class ReferenceSeries(
    val standardId: GrowthStandardId,
    val metric: GrowthMetric,
    val gender: Gender,
    val points: List<ReferencePoint>
) {
    val minMonth: Double get() = points.firstOrNull()?.ageMonths ?: 0.0
    val maxMonth: Double get() = points.lastOrNull()?.ageMonths ?: 0.0
}

data class ReferenceStandardDataset(
    val id: GrowthStandardId,
    val name: String,
    val shortName: String,
    val description: String,
    val seriesMap: Map<Pair<GrowthMetric, Gender>, ReferenceSeries>
) {
    fun getSeries(metric: GrowthMetric, gender: Gender): ReferenceSeries? =
        seriesMap[metric to gender]
}

enum class RatingLevel {
    LOW,        // < -2SD / < P3
    BELOW_AVG,  // -2SD .. -1SD / P3 .. P15
    NORMAL,     // -1SD .. +1SD / P15 .. P85
    ABOVE_AVG,  // +1SD .. +2SD / P85 .. P97
    HIGH        // > +2SD / > P97
}

data class GrowthEvaluation(
    val standardId: GrowthStandardId,
    val metric: GrowthMetric,
    val ageMonths: Double,
    val value: Double,
    val zScore: Double,
    val percentile: Double,
    val medianAtAge: Double,
    val deltaFromMedian: Double,
    val ratingLabelZh: String,
    val ratingLevel: RatingLevel
)

data class TargetHeightRange(
    val targetCm: Double,
    val minCm: Double,
    val maxCm: Double
)

/**
 * UI-ready measurement paired with computed age, BMI, and evaluations against the active standard.
 */
data class EnrichedMeasurement(
    val id: Long,
    val profileId: Long,
    val measuredDate: String,
    val ageMonths: Double,
    val heightCm: Double?,
    val weightKg: Double?,
    val headCircumferenceCm: Double?,
    val bmi: Double?,
    val note: String,
    val heightEval: GrowthEvaluation?,
    val weightEval: GrowthEvaluation?,
    val bmiEval: GrowthEvaluation?,
    val headEval: GrowthEvaluation?,
    val heightVelocityCmPerYear: Double?,
    val weightVelocityKgPerYear: Double?
) {
    fun valueFor(metric: GrowthMetric): Double? = when (metric) {
        GrowthMetric.HEIGHT -> heightCm
        GrowthMetric.WEIGHT -> weightKg
        GrowthMetric.BMI -> bmi
        GrowthMetric.HEAD -> headCircumferenceCm
    }

    fun evaluationFor(metric: GrowthMetric): GrowthEvaluation? = when (metric) {
        GrowthMetric.HEIGHT -> heightEval
        GrowthMetric.WEIGHT -> weightEval
        GrowthMetric.BMI -> bmiEval
        GrowthMetric.HEAD -> headEval
    }
}
