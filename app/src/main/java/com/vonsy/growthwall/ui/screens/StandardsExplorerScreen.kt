package com.vonsy.growthwall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.model.CurveDisplayMode
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.ReferenceStandardDataset
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.components.TvChip
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale

/**
 * Built-in read-only Reference Standards Explorer for WHO (2006/2007) and China NHC (WS/T 423-2022 & WS/T 612-2018).
 */
@Composable
fun StandardsExplorerScreen(
    initialStandard: GrowthStandardId,
    initialGender: Gender,
    datasetProvider: (GrowthStandardId) -> ReferenceStandardDataset
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    var standardId by remember { mutableStateOf(initialStandard) }
    var gender by remember { mutableStateOf(initialGender) }
    var metric by remember { mutableStateOf(GrowthMetric.HEIGHT) }
    var mode by remember { mutableStateOf(CurveDisplayMode.PERCENTILE) }

    val dataset = remember(standardId) { datasetProvider(standardId) }
    val series = remember(dataset, metric, gender) { dataset.getSeries(metric, gender) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "内置只读参考标准库 · ${dataset.name}",
                    color = palette.textPrimary,
                    fontSize = tvScale.sp(18f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${dataset.description}（只读内置，离线可用）",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(11f)
                )
            }
        }

        // Filter Chips Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
                GrowthStandardId.entries.forEach { std ->
                    TvChip(
                        label = std.labelZh,
                        selected = standardId == std,
                        onClick = { standardId = std },
                        accentColor = palette.accentEmerald
                    )
                }
                Gender.entries.forEach { g ->
                    TvChip(
                        label = g.shortZh,
                        selected = gender == g,
                        onClick = { gender = g },
                        accentColor = if (g == Gender.MALE) palette.accentBlue else palette.accentRose
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
                GrowthMetric.entries.forEach { m ->
                    TvChip(
                        label = m.labelZh,
                        selected = metric == m,
                        onClick = { metric = m },
                        accentColor = palette.accentBlue
                    )
                }
                TvChip(
                    label = if (mode == CurveDisplayMode.PERCENTILE) "百分位 P" else "标准差 SD",
                    selected = true,
                    onClick = {
                        mode = if (mode == CurveDisplayMode.PERCENTILE) CurveDisplayMode.SD else CurveDisplayMode.PERCENTILE
                    },
                    accentColor = palette.accentViolet
                )
            }
        }

        // Table Header
        val headers = if (mode == CurveDisplayMode.PERCENTILE) {
            listOf("年龄 / 月龄", "P3", "P10", "P25", "P50 (中位)", "P75", "P90", "P97")
        } else {
            listOf("年龄 / 月龄", "-3SD", "-2SD", "-1SD", "0SD (中位)", "+1SD", "+2SD", "+3SD")
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tvScale.dp(10f)))
                .background(palette.surfaceElevated)
                .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(8f))
        ) {
            headers.forEachIndexed { idx, title ->
                Text(
                    text = title,
                    color = if (idx == 4) palette.accentEmerald else palette.textMuted,
                    fontSize = tvScale.sp(11f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(if (idx == 0) 1.3f else 1f)
                )
            }
        }

        val points = series?.points.orEmpty()
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = tvScale.dp(12f)),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(4f))
        ) {
            items(points, key = { "${standardId.code}_${metric.code}_${gender.code}_${it.ageMonths}" }) { pt ->
                val vals = if (mode == CurveDisplayMode.PERCENTILE) {
                    listOf(pt.p3, pt.p10, pt.p25, pt.p50, pt.p75, pt.p90, pt.p97)
                } else {
                    listOf(pt.sdNeg3, pt.sdNeg2, pt.sdNeg1, pt.sd0, pt.sdPos1, pt.sdPos2, pt.sdPos3)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tvScale.dp(8f)))
                        .background(palette.surface)
                        .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(tvScale.dp(8f)))
                        .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(7f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${GrowthCalculator.formatAgeChinese(pt.ageMonths)} (${
                            if (pt.ageMonths == pt.ageMonths.toInt().toDouble()) "${pt.ageMonths.toInt()}月" else "${pt.ageMonths}月"
                        })",
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(11.5f),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1.3f)
                    )
                    vals.forEachIndexed { idx, v ->
                        Text(
                            text = String.format("%.${metric.decimals}f", v),
                            color = if (idx == 3) palette.accentEmerald else palette.textSecondary,
                            fontSize = tvScale.sp(11.5f),
                            fontWeight = if (idx == 3) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
