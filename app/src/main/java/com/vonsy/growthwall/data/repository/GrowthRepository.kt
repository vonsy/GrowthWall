package com.vonsy.growthwall.data.repository

import com.vonsy.growthwall.data.db.GrowthDao
import com.vonsy.growthwall.data.db.MeasurementEntity
import com.vonsy.growthwall.data.db.ProfileEntity
import com.vonsy.growthwall.data.model.EnrichedMeasurement
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.MemberRole
import com.vonsy.growthwall.data.model.ReferenceSeries
import com.vonsy.growthwall.data.model.ReferenceStandardDataset
import com.vonsy.growthwall.data.standards.ReferenceCurveRepository
import com.vonsy.growthwall.domain.GrowthCalculator
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt

class GrowthRepository(
    private val dao: GrowthDao,
    val referenceCurves: ReferenceCurveRepository
) {
    fun observeAllProfiles(): Flow<List<ProfileEntity>> = dao.observeAllProfiles()

    fun observeMeasurements(profileId: Long): Flow<List<MeasurementEntity>> =
        dao.observeMeasurementsForProfile(profileId)

    fun getStandardDataset(standardId: GrowthStandardId): ReferenceStandardDataset =
        referenceCurves.getDataset(standardId)

    fun getReferenceSeries(
        standardId: GrowthStandardId,
        metric: GrowthMetric,
        gender: Gender
    ): ReferenceSeries? = referenceCurves.getSeries(standardId, metric, gender)

    suspend fun createProfile(
        profile: ProfileEntity,
        autoInsertBirthMeasurement: Boolean = true
    ): Long {
        val id = dao.insertProfile(profile)
        if (autoInsertBirthMeasurement && (profile.birthHeightCm != null || profile.birthWeightKg != null)) {
            dao.insertMeasurement(
                MeasurementEntity(
                    profileId = id,
                    measuredDate = profile.birthDate,
                    heightCm = profile.birthHeightCm,
                    weightKg = profile.birthWeightKg,
                    note = "出生记录"
                )
            )
        }
        return id
    }

    suspend fun updateProfile(profile: ProfileEntity) = dao.updateProfile(profile)

    suspend fun deleteProfile(profile: ProfileEntity) = dao.deleteProfile(profile)

    suspend fun addMeasurement(measurement: MeasurementEntity): Long =
        dao.insertMeasurement(measurement)

    suspend fun updateMeasurement(measurement: MeasurementEntity) =
        dao.updateMeasurement(measurement)

    suspend fun deleteMeasurement(measurementId: Long) =
        dao.deleteMeasurementById(measurementId)

    /**
     * Enrich raw measurements with exact age, BMI, percentile/Z-score evaluations, and growth velocity.
     */
    fun enrichMeasurements(
        profile: ProfileEntity,
        rawList: List<MeasurementEntity>,
        standardId: GrowthStandardId
    ): List<EnrichedMeasurement> {
        val sorted = rawList.sortedWith(compareBy({ it.measuredDate }, { it.id }))
        val gender = profile.gender
        val heightSeries = referenceCurves.getSeries(standardId, GrowthMetric.HEIGHT, gender)
        val weightSeries = referenceCurves.getSeries(standardId, GrowthMetric.WEIGHT, gender)
        val bmiSeries = referenceCurves.getSeries(standardId, GrowthMetric.BMI, gender)
        val headSeries = referenceCurves.getSeries(standardId, GrowthMetric.HEAD, gender)

        var lastHeightAge: Double? = null
        var lastHeightVal: Double? = null
        var lastWeightAge: Double? = null
        var lastWeightVal: Double? = null

        return sorted.map { m ->
            val ageMonths = GrowthCalculator.ageInMonths(profile.birthDate, m.measuredDate)
            val bmi = GrowthCalculator.calculateBmi(m.heightCm, m.weightKg)

            val hEval = m.heightCm?.let { GrowthCalculator.evaluateMeasurement(ageMonths, it, heightSeries) }
            val wEval = m.weightKg?.let { GrowthCalculator.evaluateMeasurement(ageMonths, it, weightSeries) }
            val bEval = bmi?.let { GrowthCalculator.evaluateMeasurement(ageMonths, it, bmiSeries) }
            val headEval = m.headCircumferenceCm?.let { GrowthCalculator.evaluateMeasurement(ageMonths, it, headSeries) }

            val hVelocity = if (m.heightCm != null && lastHeightAge != null && lastHeightVal != null) {
                val deltaMonths = ageMonths - lastHeightAge!!
                if (deltaMonths >= 0.4) {
                    val cmPerYear = (m.heightCm - lastHeightVal!!) / (deltaMonths / 12.0)
                    (cmPerYear * 10.0).roundToInt() / 10.0
                } else null
            } else null

            val wVelocity = if (m.weightKg != null && lastWeightAge != null && lastWeightVal != null) {
                val deltaMonths = ageMonths - lastWeightAge!!
                if (deltaMonths >= 0.4) {
                    val kgPerYear = (m.weightKg - lastWeightVal!!) / (deltaMonths / 12.0)
                    (kgPerYear * 10.0).roundToInt() / 10.0
                } else null
            } else null

            if (m.heightCm != null) {
                lastHeightAge = ageMonths
                lastHeightVal = m.heightCm
            }
            if (m.weightKg != null) {
                lastWeightAge = ageMonths
                lastWeightVal = m.weightKg
            }

            EnrichedMeasurement(
                id = m.id,
                profileId = m.profileId,
                measuredDate = m.measuredDate,
                ageMonths = ageMonths,
                heightCm = m.heightCm,
                weightKg = m.weightKg,
                headCircumferenceCm = m.headCircumferenceCm,
                bmi = bmi,
                note = m.note,
                heightEval = hEval,
                weightEval = wEval,
                bmiEval = bEval,
                headEval = headEval,
                heightVelocityCmPerYear = hVelocity,
                weightVelocityKgPerYear = wVelocity
            )
        }
    }

    /**
     * Populate realistic sample family profiles (a 4.5-year-old boy and a 1.5-year-old girl)
     * so users can experience the big-screen curves immediately after sideloading.
     */
    suspend fun seedDemoFamily(): Long {
        val today = LocalDate.now()

        val boyBirth = today.minusMonths(54) // 4岁6个月
        val boyId = dao.insertProfile(
            ProfileEntity(
                name = "乐乐 (示例)",
                genderCode = Gender.MALE.code,
                birthDate = boyBirth.toString(),
                memberRoleCode = MemberRole.CHILD.code,
                birthHeightCm = 50.8,
                birthWeightKg = 3.45,
                fatherHeightCm = 178.0,
                motherHeightCm = 165.0,
                avatarColorIndex = 0,
                notes = "示例儿童档案，可随时编辑或删除"
            )
        )
        val boyRecords = listOf(
            Triple(0L, Triple(50.8, 3.45, 34.4), "出生体检"),
            Triple(3L, Triple(62.2, 6.70, 40.6), "满百天体检"),
            Triple(6L, Triple(68.8, 8.35, 43.5), "半岁添加辅食"),
            Triple(12L, Triple(77.2, 10.20, 46.2), "周岁体检 · 独立行走"),
            Triple(18L, Triple(83.6, 11.65, 47.6), "一岁半体检"),
            Triple(24L, Triple(89.1, 13.00, 48.5), "两周岁体检"),
            Triple(30L, Triple(94.0, 14.15, 49.1), "两岁半"),
            Triple(36L, Triple(98.6, 15.20, 49.7), "入园体检"),
            Triple(42L, Triple(102.5, 16.40, null), "幼儿园春季体检"),
            Triple(48L, Triple(106.4, 17.55, null), "四周岁生日量身高"),
            Triple(54L, Triple(109.8, 18.60, null), "近期居家测量")
        ).map { (months, vals, note) ->
            MeasurementEntity(
                profileId = boyId,
                measuredDate = boyBirth.plusMonths(months).toString(),
                heightCm = vals.first,
                weightKg = vals.second,
                headCircumferenceCm = vals.third,
                note = note
            )
        }
        dao.insertMeasurements(boyRecords)

        val girlBirth = today.minusMonths(20) // 1岁8个月
        val girlId = dao.insertProfile(
            ProfileEntity(
                name = "朵朵 (示例)",
                genderCode = Gender.FEMALE.code,
                birthDate = girlBirth.toString(),
                memberRoleCode = MemberRole.CHILD.code,
                birthHeightCm = 49.6,
                birthWeightKg = 3.25,
                fatherHeightCm = 178.0,
                motherHeightCm = 165.0,
                avatarColorIndex = 1,
                notes = "示例女童档案，可随时编辑或删除"
            )
        )
        val girlRecords = listOf(
            Triple(0L, Triple(49.6, 3.25, 33.8), "出生记录"),
            Triple(1L, Triple(54.8, 4.45, 36.8), "满月体检"),
            Triple(3L, Triple(61.1, 6.20, 39.8), "三个月儿保"),
            Triple(6L, Triple(67.6, 7.85, 42.5), "半岁体检"),
            Triple(9L, Triple(72.1, 8.80, 44.1), "九个月体检"),
            Triple(12L, Triple(75.9, 9.60, 45.2), "周岁体检"),
            Triple(16L, Triple(80.6, 10.65, 46.2), "一岁四个月"),
            Triple(20L, Triple(84.8, 11.55, 47.0), "最新记录")
        ).map { (months, vals, note) ->
            MeasurementEntity(
                profileId = girlId,
                measuredDate = girlBirth.plusMonths(months).toString(),
                heightCm = vals.first,
                weightKg = vals.second,
                headCircumferenceCm = vals.third,
                note = note
            )
        }
        dao.insertMeasurements(girlRecords)

        return boyId
    }

    /**
     * Export all local profiles & measurements into a human-readable JSON backup string.
     */
    suspend fun exportBackupJson(): String {
        val profiles = dao.getAllProfilesOnce()
        val allMeasurements = dao.getAllMeasurementsOnce().groupBy { it.profileId }

        val root = JSONObject()
        root.put("app", "GrowthWall")
        root.put("schemaVersion", 1)
        root.put("exportedAt", LocalDate.now().toString())

        val profilesArr = JSONArray()
        for (p in profiles) {
            val po = JSONObject()
            po.put("name", p.name)
            po.put("genderCode", p.genderCode)
            po.put("birthDate", p.birthDate)
            po.put("memberRoleCode", p.memberRoleCode)
            p.birthHeightCm?.let { po.put("birthHeightCm", it) }
            p.birthWeightKg?.let { po.put("birthWeightKg", it) }
            p.fatherHeightCm?.let { po.put("fatherHeightCm", it) }
            p.motherHeightCm?.let { po.put("motherHeightCm", it) }
            po.put("avatarColorIndex", p.avatarColorIndex)
            po.put("notes", p.notes)

            val mArr = JSONArray()
            for (m in allMeasurements[p.id].orEmpty()) {
                val mo = JSONObject()
                mo.put("measuredDate", m.measuredDate)
                m.heightCm?.let { mo.put("heightCm", it) }
                m.weightKg?.let { mo.put("weightKg", it) }
                m.headCircumferenceCm?.let { mo.put("headCircumferenceCm", it) }
                mo.put("note", m.note)
                mArr.put(mo)
            }
            po.put("measurements", mArr)
            profilesArr.put(po)
        }
        root.put("profiles", profilesArr)
        return root.toString(2)
    }
}
