package com.vonsy.growthwall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.db.MeasurementEntity
import com.vonsy.growthwall.data.model.EnrichedMeasurement
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.ActiveDialog
import com.vonsy.growthwall.ui.GrowthUiState
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.theme.AvatarColors
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale

@Composable
fun MeasurementsScreen(
    state: GrowthUiState,
    onOpenDialog: (ActiveDialog) -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val profile = state.activeProfile ?: return
    val memberAccent = AvatarColors[profile.avatarColorIndex.mod(AvatarColors.size)]
    val rawById = state.rawMeasurements.associateBy { it.id }
    val descending = state.enrichedMeasurements.asReversed()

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
                    text = "${profile.name} · 测量记录明细 (${descending.size} 条)",
                    color = palette.textPrimary,
                    fontSize = tvScale.sp(18f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "当前评价参考：${state.selectedStandard.labelZh} · 按测量日期倒序排列",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(11f)
                )
            }
            TvActionButton(
                text = "追加测量记录",
                icon = Icons.Rounded.Add,
                onClick = { onOpenDialog(ActiveDialog.AddMeasurement(profile)) },
                primary = true,
                accentColor = memberAccent
            )
        }

        // Table Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tvScale.dp(10f)))
                .background(palette.surfaceElevated)
                .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(8f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell("测量日期 / 月龄", Modifier.weight(1.25f))
            HeaderCell("身高 (cm)", Modifier.weight(1.0f))
            HeaderCell("体重 (kg)", Modifier.weight(1.0f))
            HeaderCell("BMI", Modifier.weight(0.75f))
            HeaderCell("头围 (cm)", Modifier.weight(0.75f))
            HeaderCell("里程碑备注", Modifier.weight(1.35f))
            HeaderCell("操作", Modifier.weight(1.1f))
        }

        if (descending.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tvScale.cardRadius))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(tvScale.cardRadius)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
                ) {
                    Text(
                        text = "还没有记录过测量数据",
                        color = palette.textSecondary,
                        fontSize = tvScale.sp(15f),
                        fontWeight = FontWeight.SemiBold
                    )
                    TvActionButton(
                        text = "立即录入第一条测量记录",
                        icon = Icons.Rounded.Add,
                        onClick = { onOpenDialog(ActiveDialog.AddMeasurement(profile)) },
                        primary = true,
                        accentColor = memberAccent
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = tvScale.dp(12f)),
                verticalArrangement = Arrangement.spacedBy(tvScale.dp(6f))
            ) {
                items(descending, key = { it.id }) { item ->
                    val raw = rawById[item.id]
                    MeasurementRowItem(
                        item = item,
                        raw = raw,
                        accentColor = memberAccent,
                        onEdit = { entity ->
                            onOpenDialog(ActiveDialog.EditMeasurement(profile, entity))
                        },
                        onDelete = { entity ->
                            onOpenDialog(ActiveDialog.ConfirmDeleteMeasurement(entity))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    Text(
        text = text,
        color = palette.textMuted,
        fontSize = tvScale.sp(11f),
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
    )
}

@Composable
private fun MeasurementRowItem(
    item: EnrichedMeasurement,
    raw: MeasurementEntity?,
    accentColor: androidx.compose.ui.graphics.Color,
    onEdit: (MeasurementEntity) -> Unit,
    onDelete: (MeasurementEntity) -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tvScale.dp(10f)))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(tvScale.dp(10f)))
            .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(9f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.25f)) {
            Text(
                text = item.measuredDate,
                color = palette.textPrimary,
                fontSize = tvScale.sp(12.5f),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = GrowthCalculator.formatAgeChinese(item.ageMonths),
                color = palette.textMuted,
                fontSize = tvScale.sp(10.5f)
            )
        }

        MetricCell(
            valueText = item.heightCm?.let { String.format("%.1f", it) } ?: "—",
            pctText = item.heightEval?.let { "P${String.format("%.0f", it.percentile)}" },
            pctColor = item.heightEval?.let { ratingColor(it.ratingLevel) } ?: palette.textMuted,
            modifier = Modifier.weight(1.0f)
        )

        MetricCell(
            valueText = item.weightKg?.let { String.format("%.2f", it) } ?: "—",
            pctText = item.weightEval?.let { "P${String.format("%.0f", it.percentile)}" },
            pctColor = item.weightEval?.let { ratingColor(it.ratingLevel) } ?: palette.textMuted,
            modifier = Modifier.weight(1.0f)
        )

        MetricCell(
            valueText = item.bmi?.let { String.format("%.1f", it) } ?: "—",
            pctText = item.bmiEval?.let { "P${String.format("%.0f", it.percentile)}" },
            pctColor = item.bmiEval?.let { ratingColor(it.ratingLevel) } ?: palette.textMuted,
            modifier = Modifier.weight(0.75f)
        )

        MetricCell(
            valueText = item.headCircumferenceCm?.let { String.format("%.1f", it) } ?: "—",
            pctText = item.headEval?.let { "P${String.format("%.0f", it.percentile)}" },
            pctColor = item.headEval?.let { ratingColor(it.ratingLevel) } ?: palette.textMuted,
            modifier = Modifier.weight(0.75f)
        )

        Text(
            text = item.note.ifBlank { "—" },
            color = palette.textSecondary,
            fontSize = tvScale.sp(11.5f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1.35f)
                .padding(end = tvScale.dp(6f))
        )

        Row(
            modifier = Modifier.weight(1.1f),
            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))
        ) {
            if (raw != null) {
                TvActionButton(
                    text = "编辑",
                    icon = Icons.Rounded.Edit,
                    onClick = { onEdit(raw) },
                    accentColor = accentColor
                )
                TvActionButton(
                    text = "删",
                    icon = Icons.Rounded.Delete,
                    onClick = { onDelete(raw) },
                    danger = true
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    valueText: String,
    pctText: String?,
    pctColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    Column(modifier = modifier) {
        Text(
            text = valueText,
            color = palette.textPrimary,
            fontSize = tvScale.sp(12.5f),
            fontWeight = FontWeight.SemiBold
        )
        if (pctText != null) {
            Text(
                text = pctText,
                color = pctColor,
                fontSize = tvScale.sp(10f),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
