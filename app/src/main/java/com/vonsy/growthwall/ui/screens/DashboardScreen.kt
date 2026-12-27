package com.vonsy.growthwall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.model.AgeRangePreset
import com.vonsy.growthwall.data.model.CurveDisplayMode
import com.vonsy.growthwall.data.model.EnrichedMeasurement
import com.vonsy.growthwall.data.model.GrowthEvaluation
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.RatingLevel
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.ActiveDialog
import com.vonsy.growthwall.ui.GrowthUiState
import com.vonsy.growthwall.ui.components.GrowthChartCanvas
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.components.TvChip
import com.vonsy.growthwall.ui.theme.AvatarColors
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale

@Composable
fun DashboardScreen(
    state: GrowthUiState,
    onSelectMetric: (GrowthMetric) -> Unit,
    onSelectStandard: (GrowthStandardId) -> Unit,
    onSelectDisplayMode: (CurveDisplayMode) -> Unit,
    onSelectAgeRange: (AgeRangePreset) -> Unit,
    onStepPoint: (Int) -> Unit,
    onOpenDialog: (ActiveDialog) -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val profile = state.activeProfile ?: return
    val memberAccent = AvatarColors[profile.avatarColorIndex.mod(AvatarColors.size)]
    val metricPoints = state.enrichedMeasurements.filter { it.valueFor(state.selectedMetric) != null }
    val focusedRecord = metricPoints.firstOrNull { it.id == state.focusedMeasurementId } ?: metricPoints.lastOrNull()
    val focusedIndex = metricPoints.indexOfFirst { it.id == focusedRecord?.id }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
    ) {
        // Top Control Bar: Metrics + Standard Switcher + Mode + Add Measurement CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GrowthMetric.entries.forEach { metric ->
                    TvChip(
                        label = metric.labelZh,
                        selected = state.selectedMetric == metric,
                        onClick = { onSelectMetric(metric) },
                        accentColor = memberAccent
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvActionButton(
                    text = state.selectedStandard.shortLabelZh,
                    icon = Icons.Rounded.SwapHoriz,
                    onClick = { onSelectStandard(state.selectedStandard.toggle()) },
                    selected = true,
                    accentColor = palette.accentEmerald
                )
                TvChip(
                    label = if (state.displayMode == CurveDisplayMode.PERCENTILE) "百分位 P" else "标准差 SD",
                    selected = false,
                    onClick = {
                        val next = if (state.displayMode == CurveDisplayMode.PERCENTILE) {
                            CurveDisplayMode.SD
                        } else {
                            CurveDisplayMode.PERCENTILE
                        }
                        onSelectDisplayMode(next)
                    },
                    accentColor = palette.accentBlue
                )
                TvActionButton(
                    text = "新增测量",
                    icon = Icons.Rounded.Add,
                    onClick = { onOpenDialog(ActiveDialog.AddMeasurement(profile)) },
                    primary = true,
                    accentColor = memberAccent
                )
            }
        }

        // Main Split Content: Big Chart (Left ~71%) + Clinical Insight Panel (Right ~29%)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(12f))
        ) {
            // Left: Growth Chart + Bottom Age Range & Point Stepper
            Column(
                modifier = Modifier
                    .weight(0.71f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
            ) {
                // Subtitle banner inside chart column
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${profile.name} · ${profile.gender.shortZh} · 现龄 ${
                            GrowthCalculator.formatAgeChinese(GrowthCalculator.currentAgeInMonths(profile.birthDate))
                        } · ${state.selectedStandard.labelZh}",
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(13f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.selectedStandard.subtitleZh,
                        color = palette.textMuted,
                        fontSize = tvScale.sp(10.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GrowthChartCanvas(
                    series = state.primarySeries,
                    measurements = state.enrichedMeasurements,
                    metric = state.selectedMetric,
                    displayMode = state.displayMode,
                    ageRangePreset = state.ageRangePreset,
                    focusedMeasurementId = focusedRecord?.id,
                    accentColor = memberAccent,
                    targetHeight = state.targetHeight,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                // Bottom Chart Toolbar: Age Range Presets + Milestone Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(tvScale.dp(5f)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AgeRangePreset.entries.forEach { preset ->
                            TvChip(
                                label = preset.labelZh,
                                selected = state.ageRangePreset == preset,
                                onClick = { onSelectAgeRange(preset) },
                                accentColor = palette.accentBlue
                            )
                        }
                    }

                    if (metricPoints.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TvActionButton(
                                text = "上一点",
                                icon = Icons.Rounded.ChevronLeft,
                                onClick = { onStepPoint(-1) },
                                enabled = focusedIndex > 0,
                                accentColor = memberAccent
                            )
                            Text(
                                text = "${focusedIndex + 1}/${metricPoints.size}",
                                color = palette.textSecondary,
                                fontSize = tvScale.sp(11f),
                                fontWeight = FontWeight.Medium
                            )
                            TvActionButton(
                                text = "下一点",
                                icon = Icons.Rounded.ChevronRight,
                                onClick = { onStepPoint(1) },
                                enabled = focusedIndex in 0 until metricPoints.lastIndex,
                                accentColor = memberAccent
                            )
                        }
                    }
                }
            }

            // Right: Insight & Dual-Standard Comparison Column
            Column(
                modifier = Modifier
                    .weight(0.29f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(tvScale.dp(9f))
            ) {
                FocusedMeasurementCard(
                    record = focusedRecord,
                    metric = state.selectedMetric,
                    primaryEval = state.latestPrimaryEval,
                    standardId = state.selectedStandard,
                    accentColor = memberAccent
                )

                DualStandardCompareCard(
                    primaryEval = state.latestPrimaryEval,
                    alternateEval = state.latestAlternateEval,
                    primaryStd = state.selectedStandard,
                    alternateStd = state.selectedStandard.toggle()
                )

                if (state.targetHeight != null) {
                    InfoCard(title = "遗传靶身高参考") {
                        Text(
                            text = "${String.format("%.1f", state.targetHeight.targetCm)} cm",
                            color = palette.accentAmber,
                            fontSize = tvScale.sp(18f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "浮动区间 ${String.format("%.1f", state.targetHeight.minCm)} – ${
                                String.format("%.1f", state.targetHeight.maxCm)
                            } cm",
                            color = palette.textMuted,
                            fontSize = tvScale.sp(10.5f)
                        )
                        Text(
                            text = "父 ${profile.fatherHeightCm?.let { String.format("%.0f", it) } ?: "-"} · 母 ${
                                profile.motherHeightCm?.let { String.format("%.0f", it) } ?: "-"
                            } cm",
                            color = palette.textSecondary,
                            fontSize = tvScale.sp(10.5f)
                        )
                    }
                }

                // Latest Overview Mini-Card
                val latestAny = state.enrichedMeasurements.lastOrNull()
                if (latestAny != null) {
                    InfoCard(title = "最近一次综合记录 (${latestAny.measuredDate})") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStat("身高", latestAny.heightCm?.let { String.format("%.1f cm", it) } ?: "—")
                            MiniStat("体重", latestAny.weightKg?.let { String.format("%.2f kg", it) } ?: "—")
                            MiniStat("BMI", latestAny.bmi?.let { String.format("%.1f", it) } ?: "—")
                        }
                        if (latestAny.note.isNotBlank()) {
                            Spacer(Modifier.height(tvScale.dp(4f)))
                            Text(
                                text = "备注：${latestAny.note}",
                                color = palette.textMuted,
                                fontSize = tvScale.sp(10.5f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedMeasurementCard(
    record: EnrichedMeasurement?,
    metric: GrowthMetric,
    primaryEval: GrowthEvaluation?,
    standardId: GrowthStandardId,
    accentColor: Color
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    InfoCard(title = "当前焦点数据 · ${metric.labelZh}") {
        if (record == null || record.valueFor(metric) == null) {
            Text(
                text = "暂无「${metric.labelZh}」测量记录",
                color = palette.textMuted,
                fontSize = tvScale.sp(12f)
            )
            Text(
                text = "点击右上角「新增测量」开始记录成长轨迹。",
                color = palette.textSecondary,
                fontSize = tvScale.sp(10.5f)
            )
            return@InfoCard
        }

        val value = record.valueFor(metric)!!
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))
        ) {
            Text(
                text = String.format("%.${metric.decimals}f", value),
                color = accentColor,
                fontSize = tvScale.sp(26f),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = metric.unit,
                color = palette.textSecondary,
                fontSize = tvScale.sp(13f),
                modifier = Modifier.padding(bottom = tvScale.dp(4f))
            )
        }

        Text(
            text = "${GrowthCalculator.formatAgeChinese(record.ageMonths)} · ${record.measuredDate}",
            color = palette.textSecondary,
            fontSize = tvScale.sp(11.5f),
            fontWeight = FontWeight.Medium
        )

        if (primaryEval != null) {
            val badgeColor = ratingColor(primaryEval.ratingLevel)
            Row(
                modifier = Modifier
                    .padding(top = tvScale.dp(4f))
                    .clip(RoundedCornerShape(tvScale.dp(6f)))
                    .background(badgeColor.copy(alpha = 0.18f))
                    .padding(horizontal = tvScale.dp(8f), vertical = tvScale.dp(3f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${standardId.shortLabelZh} · ${primaryEval.ratingLabelZh}",
                    color = badgeColor,
                    fontSize = tvScale.sp(11f),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(tvScale.dp(4f)))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("百分位", "P${String.format("%.1f", primaryEval.percentile)}", accentColor)
                MiniStat(
                    "Z 值",
                    "${if (primaryEval.zScore >= 0) "+" else ""}${String.format("%.2f", primaryEval.zScore)} SD"
                )
                MiniStat(
                    "较 P50",
                    "${if (primaryEval.deltaFromMedian >= 0) "+" else ""}${
                        String.format("%.${metric.decimals}f", primaryEval.deltaFromMedian)
                    }"
                )
            }
        } else {
            Text(
                text = "当前月龄超出「${standardId.shortLabelZh}」此指标范围，可切换标准查看。",
                color = palette.textMuted,
                fontSize = tvScale.sp(10.5f)
            )
        }

        val velocityText = when (metric) {
            GrowthMetric.HEIGHT -> record.heightVelocityCmPerYear?.let {
                "生长速率：${if (it >= 0) "+" else ""}${String.format("%.1f", it)} cm/年"
            }
            GrowthMetric.WEIGHT -> record.weightVelocityKgPerYear?.let {
                "增长速率：${if (it >= 0) "+" else ""}${String.format("%.1f", it)} kg/年"
            }
            else -> null
        }
        if (velocityText != null) {
            Text(
                text = velocityText,
                color = palette.accentEmerald,
                fontSize = tvScale.sp(11f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = tvScale.dp(2f))
            )
        }

        if (record.note.isNotBlank()) {
            Text(
                text = "里程碑：${record.note}",
                color = palette.textMuted,
                fontSize = tvScale.sp(10.5f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DualStandardCompareCard(
    primaryEval: GrowthEvaluation?,
    alternateEval: GrowthEvaluation?,
    primaryStd: GrowthStandardId,
    alternateStd: GrowthStandardId
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    if (primaryEval == null && alternateEval == null) return

    InfoCard(title = "双标准实时对照 (卫健委 vs WHO)") {
        CompareRow(
            stdLabel = primaryStd.shortLabelZh,
            eval = primaryEval,
            highlighted = true
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border.copy(alpha = 0.7f))
        )
        CompareRow(
            stdLabel = alternateStd.shortLabelZh,
            eval = alternateEval,
            highlighted = false
        )
    }
}

@Composable
private fun CompareRow(
    stdLabel: String,
    eval: GrowthEvaluation?,
    highlighted: Boolean
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stdLabel,
            color = if (highlighted) palette.textPrimary else palette.textSecondary,
            fontSize = tvScale.sp(11f),
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
        )
        if (eval != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(8f))) {
                Text(
                    text = "P${String.format("%.1f", eval.percentile)}",
                    color = ratingColor(eval.ratingLevel),
                    fontSize = tvScale.sp(12f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${if (eval.zScore >= 0) "+" else ""}${String.format("%.2f", eval.zScore)}SD",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(10.5f)
                )
            }
        } else {
            Text(
                text = "未覆盖该年龄",
                color = palette.textMuted,
                fontSize = tvScale.sp(10.5f)
            )
        }
    }
}

@Composable
fun InfoCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tvScale.cardRadius))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(tvScale.cardRadius))
            .padding(tvScale.dp(12f)),
        verticalArrangement = Arrangement.spacedBy(tvScale.dp(5f))
    ) {
        Text(
            text = title,
            color = palette.textMuted,
            fontSize = tvScale.sp(10.5f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        content()
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    valueColor: Color = LocalGrowthPalette.current.textPrimary
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    Column {
        Text(
            text = label,
            color = palette.textMuted,
            fontSize = tvScale.sp(9.5f)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = tvScale.sp(12f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ratingColor(level: RatingLevel): Color {
    val palette = LocalGrowthPalette.current
    return when (level) {
        RatingLevel.LOW -> palette.danger
        RatingLevel.BELOW_AVG -> palette.accentAmber
        RatingLevel.NORMAL -> palette.accentEmerald
        RatingLevel.ABOVE_AVG -> palette.accentBlue
        RatingLevel.HIGH -> palette.accentViolet
    }
}
