package com.vonsy.growthwall.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import kotlin.math.roundToInt

/**
 * TV D-Pad & Clickable focusable surface with crisp 10-foot luminous focus ring and subtle scale.
 */
@Composable
fun TvFocusableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = LocalGrowthPalette.current.focusRing,
    containerColor: Color = LocalGrowthPalette.current.surface,
    focusedContainerColor: Color = LocalGrowthPalette.current.surfaceFocused,
    selectedContainerColor: Color = accentColor.copy(alpha = 0.18f),
    shape: Shape = RoundedCornerShape(LocalTvScale.current.cardRadius),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    enabled: Boolean = true,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val palette = LocalGrowthPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "tv_focus_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> containerColor.copy(alpha = 0.45f)
            isFocused -> focusedContainerColor
            selected -> selectedContainerColor
            else -> containerColor
        },
        animationSpec = tween(durationMillis = 120),
        label = "tv_focus_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused && enabled -> accentColor
            selected -> accentColor.copy(alpha = 0.65f)
            else -> palette.border
        },
        animationSpec = tween(durationMillis = 120),
        label = "tv_focus_border"
    )
    val borderWidth = if (isFocused && enabled) 2.5.dp else if (selected) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .onPreviewKeyEvent { event ->
                if (enabled && event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content(isFocused)
    }
}

@Composable
fun TvActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    primary: Boolean = false,
    danger: Boolean = false,
    accentColor: Color = LocalGrowthPalette.current.primary,
    enabled: Boolean = true
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current
    val resolvedAccent = if (danger) palette.danger else accentColor

    // M3 Filled Primary / Filled Tonal / Outlined Pill Button mapping
    val container = when {
        danger -> palette.dangerContainer.copy(alpha = 0.72f)
        primary -> palette.primaryContainer
        selected -> palette.secondaryContainer
        else -> palette.surfaceElevated
    }
    val focusedContainer = when {
        danger -> palette.danger
        primary -> palette.primary
        else -> palette.surfaceFocused
    }
    val selectedContainer = when {
        danger -> palette.dangerContainer
        else -> palette.secondaryContainer
    }

    TvFocusableSurface(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        accentColor = resolvedAccent,
        containerColor = container,
        focusedContainerColor = focusedContainer,
        selectedContainerColor = selectedContainer,
        shape = CircleShape, // M3 full pill button shape
        contentPadding = PaddingValues(horizontal = scale.dp(15f), vertical = scale.dp(8f)),
        enabled = enabled
    ) { isFocused ->
        val contentColor = when {
            !enabled -> palette.textMuted
            isFocused && (primary || danger) -> palette.onPrimary
            isFocused -> palette.textPrimary
            danger -> palette.danger
            primary -> palette.onPrimaryContainer
            selected -> palette.onSecondaryContainer
            else -> palette.textSecondary
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(scale.dp(16f))
                )
                Spacer(Modifier.width(scale.dp(6f)))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = scale.sp(12.5f),
                fontWeight = if (isFocused || selected || primary) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TvChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalGrowthPalette.current.primary
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current

    // M3 Filter Chip: 10dp rounded rect with tonal secondaryContainer fill when selected
    TvFocusableSurface(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        accentColor = accentColor,
        containerColor = palette.surfaceElevated.copy(alpha = 0.85f),
        focusedContainerColor = palette.surfaceFocused,
        selectedContainerColor = palette.primaryContainer,
        shape = RoundedCornerShape(scale.dp(10f)),
        contentPadding = PaddingValues(horizontal = scale.dp(12f), vertical = scale.dp(6.5f))
    ) { isFocused ->
        Text(
            text = label,
            color = when {
                isFocused -> palette.textPrimary
                selected -> palette.onPrimaryContainer
                else -> palette.textSecondary
            },
            fontSize = scale.sp(11.5f),
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun M3ThemeSwatchCard(
    style: com.vonsy.growthwall.ui.theme.M3ThemeStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current

    TvFocusableSurface(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        accentColor = palette.primary,
        containerColor = palette.surfaceElevated.copy(alpha = 0.72f),
        focusedContainerColor = palette.surfaceFocused,
        selectedContainerColor = palette.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(scale.dp(12f)),
        contentPadding = PaddingValues(horizontal = scale.dp(10f), vertical = scale.dp(8f))
    ) { isFocused ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(scale.dp(8f))
        ) {
            // M3 mini color-role preview medallion (surface + primary + container + tertiary)
            Box(
                modifier = Modifier
                    .size(scale.dp(28f))
                    .clip(CircleShape)
                    .background(style.previewBg)
                    .border(1.5.dp, style.previewPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(scale.dp(7f))
                            .clip(CircleShape)
                            .background(style.previewPrimary)
                    )
                    Box(
                        modifier = Modifier
                            .size(scale.dp(7f))
                            .clip(CircleShape)
                            .background(style.previewTertiary)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selected) "${style.labelZh} ✓" else style.labelZh,
                    color = when {
                        isFocused -> palette.textPrimary
                        selected -> palette.onPrimaryContainer
                        else -> palette.textPrimary
                    },
                    fontSize = scale.sp(11.5f),
                    fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.subtitleZh,
                    color = if (selected && !isFocused) palette.onPrimaryContainer.copy(alpha = 0.8f) else palette.textMuted,
                    fontSize = scale.sp(9.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MemberAvatar(
    name: String,
    color: Color,
    sizeDp: Float = 36f
) {
    val scale = LocalTvScale.current
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(scale.dp(sizeDp))
            .clip(CircleShape)
            .background(color.copy(alpha = 0.22f))
            .border(1.5.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = color,
            fontSize = scale.sp(sizeDp * 0.42f),
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * TV-remote friendly numeric stepper so parents never struggle with soft keyboards
 * when entering height (cm), weight (kg), head circumference (cm), or date fields.
 */
@Composable
fun TvDoubleStepper(
    label: String,
    value: Double?,
    unit: String,
    min: Double,
    max: Double,
    coarseStep: Double,
    fineStep: Double,
    decimals: Int,
    defaultValueWhenNull: Double,
    onValueChange: (Double?) -> Unit,
    microStep: Double? = null,
    allowClear: Boolean = false,
    accentColor: Color = LocalGrowthPalette.current.focusRing
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current

    fun adjust(delta: Double) {
        val base = value ?: defaultValueWhenNull
        val factor = when (decimals) {
            0 -> 1.0
            1 -> 10.0
            else -> 100.0
        }
        val next = ((base + delta).coerceIn(min, max) * factor).roundToInt() / factor
        onValueChange(next)
    }

    val formatted = value?.let { String.format("%.${decimals}f %s", it, unit) } ?: "未填写"

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(scale.dp(12f)))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(scale.dp(12f)))
            .padding(horizontal = scale.dp(12f), vertical = scale.dp(8f)),
        verticalArrangement = Arrangement.spacedBy(scale.dp(6f))
    ) {
        Row(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scale.dp(8f))
            ) {
                Text(
                    text = label,
                    color = palette.textSecondary,
                    fontSize = scale.sp(11.5f),
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatted,
                    color = if (value != null) accentColor else palette.textMuted,
                    fontSize = scale.sp(15f),
                    fontWeight = FontWeight.Bold
                )
            }
            if (allowClear && value != null) {
                TvChip(
                    label = "清空",
                    selected = false,
                    onClick = { onValueChange(null) },
                    accentColor = palette.danger
                )
            }
        }
        Row(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(scale.dp(4.5f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val steps = buildList {
                add(-coarseStep)
                add(-fineStep)
                if (microStep != null) add(-microStep)
                if (microStep != null) add(microStep)
                add(fineStep)
                add(coarseStep)
            }
            steps.forEach { delta ->
                val sign = if (delta > 0) "+" else "-"
                TvStepperChip(
                    label = "$sign${formatStep(kotlin.math.abs(delta))}",
                    onClick = { adjust(delta) },
                    accentColor = accentColor,
                    modifier = androidx.compose.ui.Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TvStepperChip(
    label: String,
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current

    TvFocusableSurface(
        onClick = onClick,
        modifier = modifier,
        selected = false,
        accentColor = accentColor,
        containerColor = palette.surface.copy(alpha = 0.85f),
        focusedContainerColor = palette.primaryContainer,
        shape = RoundedCornerShape(scale.dp(9f)),
        contentPadding = PaddingValues(horizontal = scale.dp(4f), vertical = scale.dp(6f))
    ) { isFocused ->
        Text(
            text = label,
            color = if (isFocused) palette.onPrimaryContainer else palette.textPrimary,
            fontSize = scale.sp(10.5f),
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private fun formatStep(step: Double): String {
    return if (step == step.roundToInt().toDouble()) {
        step.roundToInt().toString()
    } else {
        java.math.BigDecimal.valueOf(step).stripTrailingZeros().toPlainString()
    }
}

/**
 * TV-remote friendly Year / Month / Day date selector (zero keyboard needed).
 */
@Composable
fun TvDateStepper(
    label: String,
    year: Int,
    month: Int,
    day: Int,
    minYear: Int = 1940,
    maxYear: Int = 2035,
    onDateChange: (Int, Int, Int) -> Unit,
    accentColor: Color = LocalGrowthPalette.current.focusRing
) {
    val palette = LocalGrowthPalette.current
    val scale = LocalTvScale.current

    fun clampDay(y: Int, m: Int, d: Int): Int {
        val maxD = when (m) {
            2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return d.coerceIn(1, maxD)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(scale.dp(10f)))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(scale.dp(10f)))
            .padding(horizontal = scale.dp(12f), vertical = scale.dp(8f)),
        verticalArrangement = Arrangement.spacedBy(scale.dp(6f))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = scale.sp(11.5f),
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(scale.dp(12f)))
            Text(
                text = String.format("%04d-%02d-%02d", year, month, day),
                color = accentColor,
                fontSize = scale.sp(15f),
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(scale.dp(6f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvChip(
                label = "年 -",
                selected = false,
                onClick = {
                    val ny = (year - 1).coerceAtLeast(minYear)
                    onDateChange(ny, month, clampDay(ny, month, day))
                },
                accentColor = accentColor
            )
            TvChip(
                label = "年 +",
                selected = false,
                onClick = {
                    val ny = (year + 1).coerceAtMost(maxYear)
                    onDateChange(ny, month, clampDay(ny, month, day))
                },
                accentColor = accentColor
            )
            TvChip(
                label = "月 -",
                selected = false,
                onClick = {
                    val nm = if (month <= 1) 12 else month - 1
                    onDateChange(year, nm, clampDay(year, nm, day))
                },
                accentColor = accentColor
            )
            TvChip(
                label = "月 +",
                selected = false,
                onClick = {
                    val nm = if (month >= 12) 1 else month + 1
                    onDateChange(year, nm, clampDay(year, nm, day))
                },
                accentColor = accentColor
            )
            TvChip(
                label = "日 -",
                selected = false,
                onClick = {
                    val nd = if (day <= 1) clampDay(year, month, 31) else day - 1
                    onDateChange(year, month, nd)
                },
                accentColor = accentColor
            )
            TvChip(
                label = "日 +",
                selected = false,
                onClick = {
                    val maxD = clampDay(year, month, 31)
                    val nd = if (day >= maxD) 1 else day + 1
                    onDateChange(year, month, nd)
                },
                accentColor = accentColor
            )
        }
    }
}
