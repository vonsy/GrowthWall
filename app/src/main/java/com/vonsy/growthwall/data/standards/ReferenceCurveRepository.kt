package com.vonsy.growthwall.data.standards

import android.content.Context
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.ReferencePoint
import com.vonsy.growthwall.data.model.ReferenceSeries
import com.vonsy.growthwall.data.model.ReferenceStandardDataset
import org.json.JSONObject
import java.io.InputStream

/**
 * Read-only repository for built-in WHO (2006/2007) and China NHC (WS/T 423-2022 & WS/T 612-2018)
 * clinical growth reference curves.
 */
class ReferenceCurveRepository(
    private val assetOpener: (String) -> InputStream
) {
    private val datasets: Map<GrowthStandardId, ReferenceStandardDataset> by lazy {
        GrowthStandardId.entries.associateWith { id ->
            assetOpener(id.assetFileName).use { stream ->
                parseStandardJson(id, stream.bufferedReader(Charsets.UTF_8).readText())
            }
        }
    }

    fun getDataset(standardId: GrowthStandardId): ReferenceStandardDataset =
        datasets.getValue(standardId)

    fun getSeries(
        standardId: GrowthStandardId,
        metric: GrowthMetric,
        gender: Gender
    ): ReferenceSeries? = getDataset(standardId).getSeries(metric, gender)

    fun getAllDatasets(): List<ReferenceStandardDataset> =
        listOf(getDataset(GrowthStandardId.CHINA_NHC), getDataset(GrowthStandardId.WHO))

    companion object {
        fun fromContext(context: Context): ReferenceCurveRepository {
            val appContext = context.applicationContext
            return ReferenceCurveRepository { fileName -> appContext.assets.open(fileName) }
        }

        internal fun parseStandardJson(
            standardId: GrowthStandardId,
            jsonText: String
        ): ReferenceStandardDataset {
            val root = JSONObject(jsonText)
            val name = root.optString("name", standardId.labelZh)
            val shortName = root.optString("shortName", standardId.shortLabelZh)
            val description = root.optString("description", standardId.subtitleZh)
            val indicatorsObj = root.getJSONObject("indicators")

            val seriesMap = mutableMapOf<Pair<GrowthMetric, Gender>, ReferenceSeries>()
            for (metric in GrowthMetric.entries) {
                if (!indicatorsObj.has(metric.code)) continue
                val metricObj = indicatorsObj.getJSONObject(metric.code)
                for (gender in Gender.entries) {
                    val sexKey = if (gender == Gender.MALE) "male" else "female"
                    if (!metricObj.has(sexKey)) continue
                    val arr = metricObj.getJSONArray(sexKey)
                    val points = ArrayList<ReferencePoint>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        points.add(
                            ReferencePoint(
                                ageMonths = o.getDouble("m"),
                                p3 = o.getDouble("p3"),
                                p10 = o.getDouble("p10"),
                                p25 = o.getDouble("p25"),
                                p50 = o.getDouble("p50"),
                                p75 = o.getDouble("p75"),
                                p90 = o.getDouble("p90"),
                                p97 = o.getDouble("p97"),
                                sdNeg3 = o.getDouble("sdn3"),
                                sdNeg2 = o.getDouble("sdn2"),
                                sdNeg1 = o.getDouble("sdn1"),
                                sd0 = o.getDouble("sd0"),
                                sdPos1 = o.getDouble("sdp1"),
                                sdPos2 = o.getDouble("sdp2"),
                                sdPos3 = o.getDouble("sdp3"),
                                l = if (o.has("l")) o.getDouble("l") else null,
                                m = if (o.has("M")) o.getDouble("M") else null,
                                s = if (o.has("s")) o.getDouble("s") else null
                            )
                        )
                    }
                    seriesMap[metric to gender] = ReferenceSeries(
                        standardId = standardId,
                        metric = metric,
                        gender = gender,
                        points = points
                    )
                }
            }

            return ReferenceStandardDataset(
                id = standardId,
                name = name,
                shortName = shortName,
                description = description,
                seriesMap = seriesMap
            )
        }
    }
}
