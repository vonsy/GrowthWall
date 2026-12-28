package com.vonsy.growthwall

import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.standards.ReferenceCurveRepository
import com.vonsy.growthwall.domain.GrowthCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class GrowthStandardsAndMathTest {

    private fun loadRepo(): ReferenceCurveRepository {
        val assetsDir = File("src/main/assets")
        return ReferenceCurveRepository { relPath ->
            FileInputStream(File(assetsDir, relPath))
        }
    }

    @Test
    fun bothWhoAndChinaNhcAssetsParseCompletely() {
        val repo = loadRepo()

        val who = repo.getDataset(GrowthStandardId.WHO)
        val nhc = repo.getDataset(GrowthStandardId.CHINA_NHC)

        for (metric in GrowthMetric.entries) {
            for (gender in Gender.entries) {
                val whoSeries = who.getSeries(metric, gender)
                val nhcSeries = nhc.getSeries(metric, gender)
                assertNotNull("WHO missing $metric $gender", whoSeries)
                assertNotNull("NHC missing $metric $gender", nhcSeries)
                assertTrue("WHO empty $metric $gender", whoSeries!!.points.isNotEmpty())
                assertTrue("NHC empty $metric $gender", nhcSeries!!.points.isNotEmpty())
            }
        }

        // WHO height covers 0 to 228 months (0-19y)
        val whoBoysHeight = who.getSeries(GrowthStandardId.WHO.let { GrowthMetric.HEIGHT }, Gender.MALE)!!
        assertEquals(0.0, whoBoysHeight.minMonth, 0.01)
        assertEquals(228.0, whoBoysHeight.maxMonth, 0.01)

        // China NHC height covers WS/T 423-2022 (0-81m) + WS/T 612-2018 (84-216m / 7-18y)
        val nhcBoysHeight = nhc.getSeries(GrowthMetric.HEIGHT, Gender.MALE)!!
        assertEquals(0.0, nhcBoysHeight.minMonth, 0.01)
        assertEquals(216.0, nhcBoysHeight.maxMonth, 0.01)
    }

    @Test
    fun chinaNhcMatchesOfficialWst423AndWst612Values() {
        val repo = loadRepo()
        val boysWeight = repo.getSeries(GrowthStandardId.CHINA_NHC, GrowthMetric.WEIGHT, Gender.MALE)!!
        val boysHeight = repo.getSeries(GrowthStandardId.CHINA_NHC, GrowthMetric.HEIGHT, Gender.MALE)!!
        val girlsHeight = repo.getSeries(GrowthStandardId.CHINA_NHC, GrowthMetric.HEIGHT, Gender.FEMALE)!!

        // Official WS/T 423-2022 表A.1: 3-year-old boy weight median = 14.6 kg
        val w36 = GrowthCalculator.interpolateReferencePoint(boysWeight, 36.0)!!
        assertEquals(14.6, w36.p50, 0.05)

        // Official WS/T 612-2018 表A.1: 18-year-old boy height median = 171.42 cm
        val h18m = GrowthCalculator.interpolateReferencePoint(boysHeight, 216.0)!!
        assertEquals(171.42, h18m.p50, 0.05)

        // Official WS/T 612-2018 表A.2: 18-year-old girl height median = 160.01 cm
        val h18f = GrowthCalculator.interpolateReferencePoint(girlsHeight, 216.0)!!
        assertEquals(160.01, h18f.p50, 0.05)
    }

    @Test
    fun evaluateAtMedianGivesZeroZScoreAnd50thPercentile() {
        val repo = loadRepo()
        val whoBoysHeight = repo.getSeries(GrowthStandardId.WHO, GrowthMetric.HEIGHT, Gender.MALE)!!
        val ref24 = GrowthCalculator.interpolateReferencePoint(whoBoysHeight, 24.0)!!

        val eval = GrowthCalculator.evaluateMeasurement(24.0, ref24.p50, whoBoysHeight)!!
        assertEquals(0.0, eval.zScore, 0.05)
        assertEquals(50.0, eval.percentile, 1.0)

        val nhcGirlsWeight = repo.getSeries(GrowthStandardId.CHINA_NHC, GrowthMetric.WEIGHT, Gender.FEMALE)!!
        val refNhc36 = GrowthCalculator.interpolateReferencePoint(nhcGirlsWeight, 36.0)!!
        val evalNhc = GrowthCalculator.evaluateMeasurement(36.0, refNhc36.p50, nhcGirlsWeight)!!
        assertEquals(0.0, evalNhc.zScore, 0.05)
        assertEquals(50.0, evalNhc.percentile, 1.0)
    }

    @Test
    fun ageBmiAndTargetHeightCalculationsAreAccurate() {
        val months = GrowthCalculator.ageInMonths("2022-06-15", "2024-06-15")
        assertEquals(24.0, months, 0.1)

        val bmi = GrowthCalculator.calculateBmi(100.0, 16.0)!!
        assertEquals(16.0, bmi, 0.05)

        val boyTarget = GrowthCalculator.calculateTargetHeight(Gender.MALE, 178.0, 165.0)!!
        assertEquals(178.0, boyTarget.targetCm, 0.05)

        val girlTarget = GrowthCalculator.calculateTargetHeight(Gender.FEMALE, 178.0, 165.0)!!
        assertEquals(165.0, girlTarget.targetCm, 0.05)
    }

    @Test
    fun m3ThemeStylePersistenceAndCycleWorkCorrectly() {
        val styles = com.vonsy.growthwall.ui.theme.M3ThemeStyle.entries
        assertEquals(6, styles.size)
        for (style in styles) {
            assertEquals(style, com.vonsy.growthwall.ui.theme.M3ThemeStyle.fromCode(style.code))
            val scheme = style.toColorScheme()
            val palette = com.vonsy.growthwall.ui.theme.buildGrowthPalette(style, scheme)
            assertEquals(style.isDark, palette.isDark)
        }
        // Legacy migration when theme_style preference is absent
        assertEquals(
            com.vonsy.growthwall.ui.theme.M3ThemeStyle.OCEAN_DARK,
            com.vonsy.growthwall.ui.theme.M3ThemeStyle.fromCode(null, legacyIsDark = true)
        )
        assertEquals(
            com.vonsy.growthwall.ui.theme.M3ThemeStyle.OCEAN_LIGHT,
            com.vonsy.growthwall.ui.theme.M3ThemeStyle.fromCode(null, legacyIsDark = false)
        )
        // Cycling wraps cleanly around all 6 themes
        var cur = styles.first()
        repeat(styles.size) { cur = cur.next() }
        assertEquals(styles.first(), cur)
    }
}
