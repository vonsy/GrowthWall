package com.vonsy.growthwall.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.model.CurveDisplayMode
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.ReferencePoint
import com.vonsy.growthwall.data.model.ReferenceStandardDataset
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.components.TvChip
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import kotlinx.coroutines.launch
import kotlin.math.ceil

/**
 * Built-in read-only Reference Standards Explorer for WHO (2006/2007) and China NHC (WS/T 423-2022 & WS/T 612-2018).
 * Fully supports Android TV D-Pad row-by-row scrolling, PageUp/PageDown/Channel keys,
 * explicit pagination buttons, and quick age-jump chips.
 */
@Composable
fun StandardsExplorerScreen(
    initialStandard: GrowthStandardId,
    initialGender: Gender,
    datasetProvider: (GrowthStandardId) -> ReferenceStandardDataset
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val coroutineScope = rememberCoroutineScope()

    var standardId by remember { mutableStateOf(initialStandard) }
    var gender by remember { mutableStateOf(initialGender) }
    var metric by remember { mutableStateOf(GrowthMetric.HEIGHT) }
    var mode by remember { mutableStateOf(CurveDisplayMode.PERCENTILE) }

    val dataset = remember(standardId) { datasetProvider(standardId) }
    val series = remember(dataset, metric, gender) { dataset.getSeries(metric, gender) }
    val points = series?.points.orEmpty()
    val listState = rememberLazyListState()

    // Reset to top whenever dataset filters change
    LaunchedEffect(standardId, gender, metric) {
        listState.scrollToItem(0)
    }

    val visibleCount by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(8)
        }
    }
    val pageStep by remember {
        derivedStateOf {
            (visibleCount - 1).coerceAtLeast(6)
        }
    }
    val totalPages by remember(points.size, pageStep) {
        derivedStateOf {
            if (points.isEmpty()) 1 else ceil(points.size.toDouble() / pageStep).toInt().coerceAtLeast(1)
        }
    }
    val currentPage by remember(points.size, pageStep) {
        derivedStateOf {
            if (points.isEmpty()) 1
            else ((listState.firstVisibleItemIndex / pageStep) + 1).coerceIn(1, totalPages)
        }
    }
    val canScrollUp by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val canScrollDown by remember(points.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            points.isNotEmpty() && lastVisible < points.lastIndex
        }
    }

    fun scrollByPage(deltaPages: Int) {
        if (points.isEmpty()) return
        val target = (listState.firstVisibleItemIndex + deltaPages * pageStep)
            .coerceIn(0, points.lastIndex)
        coroutineScope.launch {
            listState.animateScrollToItem(target)
        }
    }

    fun jumpToAgeMonths(targetMonths: Double) {
        if (points.isEmpty()) return
        val idx = points.indexOfFirst { it.ageMonths >= targetMonths }
            .let { if (it < 0) points.lastIndex else it }
        coroutineScope.launch {
            listState.animateScrollToItem(idx)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
    ) {
        // Title & Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "内置只读参考标准库 · ${dataset.name}",
                    color = palette.textPrimary,
                    fontSize = tvScale.sp(18f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${dataset.description}（只读内置，离线可用 · 方向键上下可逐行滚动，支持翻页与按年龄跳转）",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(10.5f)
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
                        accentColor = palette.primary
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
                        accentColor = palette.primary
                    )
                }
                TvChip(
                    label = if (mode == CurveDisplayMode.PERCENTILE) "百分位 P" else "标准差 SD",
                    selected = true,
                    onClick = {
                        mode = if (mode == CurveDisplayMode.PERCENTILE) CurveDisplayMode.SD else CurveDisplayMode.PERCENTILE
                    },
                    accentColor = palette.tertiary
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
                .clip(RoundedCornerShape(tvScale.dp(12f)))
                .background(palette.surfaceElevated)
                .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(8f))
        ) {
            headers.forEachIndexed { idx, title ->
                Text(
                    text = title,
                    color = if (idx == 4) palette.primary else palette.textMuted,
                    fontSize = tvScale.sp(11f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(if (idx == 0) 1.35f else 1f)
                )
            }
        }

        // Scrollable TV-Focusable Data Table + Visual Scrollbar Indicator
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.PageDown, Key.ChannelDown -> {
                                    scrollByPage(1)
                                    true
                                }
                                Key.PageUp, Key.ChannelUp -> {
                                    scrollByPage(-1)
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    },
                contentPadding = PaddingValues(vertical = tvScale.dp(2f)),
                verticalArrangement = Arrangement.spacedBy(tvScale.dp(4f))
            ) {
                itemsIndexed(
                    items = points,
                    key = { _, pt -> "${standardId.code}_${metric.code}_${gender.code}_${pt.ageMonths}" }
                ) { index, pt ->
                    StandardTableRow(
                        point = pt,
                        metric = metric,
                        mode = mode,
                        isEven = index % 2 == 0,
                        onRowActivate = {
                            // Pressing OK/Center on a row advances by one page for fast remote browsing
                            scrollByPage(1)
                        }
                    )
                }
            }

            // Visual Scroll Track Indicator (helps TV viewers see exact position in long tables)
            if (points.size > visibleCount) {
                val progress = (listState.firstVisibleItemIndex.toFloat() /
                    (points.size - visibleCount).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val thumbFraction = (visibleCount.toFloat() / points.size.toFloat()).coerceIn(0.10f, 0.5f)
                Box(
                    modifier = Modifier
                        .width(tvScale.dp(6f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        val topWeight = (progress * (1f - thumbFraction)).coerceAtLeast(0.0001f)
                        val bottomWeight = ((1f - progress) * (1f - thumbFraction)).coerceAtLeast(0.0001f)
                        if (progress > 0.001f) {
                            Box(modifier = Modifier.weight(topWeight))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(thumbFraction)
                                .clip(CircleShape)
                                .background(palette.primary)
                        )
                        if (progress < 0.999f) {
                            Box(modifier = Modifier.weight(bottomWeight))
                        }
                    }
                }
            }
        }

        // Bottom TV Pagination & Quick Age-Jump Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tvScale.dp(12f)))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(tvScale.dp(12f)))
                .padding(horizontal = tvScale.dp(12f), vertical = tvScale.dp(6f)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick Age Jump Chips tailored to the active series max age
            val maxM = series?.maxMonth ?: 0.0
            val jumpMarks = remember(maxM) {
                listOf(
                    "0岁" to 0.0,
                    "1岁" to 12.0,
                    "3岁" to 36.0,
                    "5岁" to 60.0,
                    "7岁" to 84.0,
                    "12岁" to 144.0,
                    "18岁" to 216.0
                ).filter { it.second <= maxM + 0.1 }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(5f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "快速跳转:",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(10.5f),
                    fontWeight = FontWeight.Medium
                )
                jumpMarks.forEach { (label, months) ->
                    TvChip(
                        label = label,
                        selected = false,
                        onClick = { jumpToAgeMonths(months) },
                        accentColor = palette.primary
                    )
                }
            }

            // Explicit Paging Buttons + Page Readout
            Row(
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "第 $currentPage / $totalPages 页 · 共 ${points.size} 行",
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11f),
                    fontWeight = FontWeight.SemiBold
                )
                TvActionButton(
                    text = "首页",
                    icon = Icons.Rounded.VerticalAlignTop,
                    onClick = {
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    },
                    enabled = canScrollUp,
                    accentColor = palette.primary
                )
                TvActionButton(
                    text = "上一页",
                    icon = Icons.Rounded.KeyboardArrowUp,
                    onClick = { scrollByPage(-1) },
                    enabled = canScrollUp,
                    accentColor = palette.primary
                )
                TvActionButton(
                    text = "下一页",
                    icon = Icons.Rounded.KeyboardArrowDown,
                    onClick = { scrollByPage(1) },
                    enabled = canScrollDown,
                    primary = canScrollDown,
                    accentColor = palette.primary
                )
                TvActionButton(
                    text = "末页",
                    icon = Icons.Rounded.VerticalAlignBottom,
                    onClick = {
                        if (points.isNotEmpty()) {
                            coroutineScope.launch { listState.animateScrollToItem(points.lastIndex) }
                        }
                    },
                    enabled = canScrollDown,
                    accentColor = palette.primary
                )
            }
        }
    }
}

@Composable
private fun StandardTableRow(
    point: ReferencePoint,
    metric: GrowthMetric,
    mode: CurveDisplayMode,
    isEven: Boolean,
    onRowActivate: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val vals = if (mode == CurveDisplayMode.PERCENTILE) {
        listOf(point.p3, point.p10, point.p25, point.p50, point.p75, point.p90, point.p97)
    } else {
        listOf(point.sdNeg3, point.sdNeg2, point.sdNeg1, point.sd0, point.sdPos1, point.sdPos2, point.sdPos3)
    }

    val shape = RoundedCornerShape(tvScale.dp(10f))
    val rowBg = when {
        isFocused -> palette.primaryContainer.copy(alpha = 0.75f)
        isEven -> palette.surface
        else -> palette.surfaceElevated.copy(alpha = 0.45f)
    }
    val rowBorderColor = if (isFocused) palette.primary else palette.border.copy(alpha = 0.45f)
    val rowBorderWidth = if (isFocused) 2.dp else 1.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .border(BorderStroke(rowBorderWidth, rowBorderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onRowActivate
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(7.5f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val primaryTextColor = if (isFocused) palette.onPrimaryContainer else palette.textPrimary
        val secondaryTextColor = if (isFocused) palette.onPrimaryContainer else palette.textSecondary
        val medianColor = if (isFocused) palette.onPrimaryContainer else palette.primary

        Text(
            text = "${GrowthCalculator.formatAgeChinese(point.ageMonths)} (${
                if (point.ageMonths == point.ageMonths.toInt().toDouble()) "${point.ageMonths.toInt()}月" else "${point.ageMonths}月"
            })",
            color = primaryTextColor,
            fontSize = tvScale.sp(11.5f),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1.35f)
        )
        vals.forEachIndexed { idx, v ->
            Text(
                text = String.format("%.${metric.decimals}f", v),
                color = if (idx == 3) medianColor else secondaryTextColor,
                fontSize = tvScale.sp(11.5f),
                fontWeight = if (idx == 3 || isFocused) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
