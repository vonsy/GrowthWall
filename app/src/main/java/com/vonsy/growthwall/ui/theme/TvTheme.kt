package com.vonsy.growthwall.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class TvSizeMode(val code: String, val labelZh: String, val multiplier: Float) {
    STANDARD_65_75("STANDARD", "65–75寸 标准", 1.0f),
    LARGE_85_100("LARGE", "85–100寸 巨幕", 1.08f),
    EXTRA_LARGE("XLARGE", "超清晰大字", 1.18f);

    companion object {
        fun fromCode(code: String?): TvSizeMode =
            entries.firstOrNull { it.code == code } ?: STANDARD_65_75
    }
}

@Immutable
data class GrowthWallPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceFocused: Color,
    val border: Color,
    val focusRing: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBlue: Color,
    val accentRose: Color,
    val accentEmerald: Color,
    val accentAmber: Color,
    val accentViolet: Color,
    val chartGrid: Color,
    val chartBandOuter: Color,
    val chartBandMid: Color,
    val chartBandInner: Color,
    val chartMedianLine: Color,
    val chartBandLine: Color,
    val danger: Color
)

val DarkTvPalette = GrowthWallPalette(
    isDark = true,
    background = Color(0xFF0A1120),
    surface = Color(0xFF111B2E),
    surfaceElevated = Color(0xFF17243D),
    surfaceFocused = Color(0xFF1F3254),
    border = Color(0xFF243554),
    focusRing = Color(0xFF38BDF8),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF7D91B0),
    accentBlue = Color(0xFF38BDF8),
    accentRose = Color(0xFFFB7185),
    accentEmerald = Color(0xFF34D399),
    accentAmber = Color(0xFFFBBF24),
    accentViolet = Color(0xFFA78BFA),
    chartGrid = Color(0xFF1E2D47),
    chartBandOuter = Color(0x1438BDF8),
    chartBandMid = Color(0x1E38BDF8),
    chartBandInner = Color(0x2B38BDF8),
    chartMedianLine = Color(0xFF94A3B8),
    chartBandLine = Color(0xFF3B5175),
    danger = Color(0xFFF87171)
)

val LightTvPalette = GrowthWallPalette(
    isDark = false,
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE8EFF8),
    surfaceFocused = Color(0xFFDBEAFE),
    border = Color(0xFFCBD5E1),
    focusRing = Color(0xFF0284C7),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    accentBlue = Color(0xFF0284C7),
    accentRose = Color(0xFFE11D48),
    accentEmerald = Color(0xFF059669),
    accentAmber = Color(0xFFD97706),
    accentViolet = Color(0xFF7C3AED),
    chartGrid = Color(0xFFE2E8F0),
    chartBandOuter = Color(0x140284C7),
    chartBandMid = Color(0x200284C7),
    chartBandInner = Color(0x2E0284C7),
    chartMedianLine = Color(0xFF475569),
    chartBandLine = Color(0xFF94A3B8),
    danger = Color(0xFFDC2626)
)

val AvatarColors = listOf(
    Color(0xFF38BDF8), // Sky
    Color(0xFFFB7185), // Rose
    Color(0xFF34D399), // Emerald
    Color(0xFFFBBF24), // Amber
    Color(0xFFA78BFA), // Violet
    Color(0xFF2DD4BF), // Teal
    Color(0xFFFB923C), // Orange
    Color(0xFF60A5FA)  // Blue
)

/**
 * Adaptive layout metrics scaling smoothly across 65" to 100" TVs (1080p and native 4K viewports).
 */
@Immutable
data class TvAdaptiveScale(
    val factor: Float,
    val overscanH: Dp,
    val overscanV: Dp,
    val sidebarWidth: Dp,
    val cardRadius: Dp
) {
    fun dp(base: Float): Dp = (base * factor).dp
    fun sp(base: Float): TextUnit = (base * factor).sp
}

val LocalGrowthPalette = staticCompositionLocalOf { DarkTvPalette }
val LocalTvScale = staticCompositionLocalOf {
    TvAdaptiveScale(
        factor = 1f,
        overscanH = 28.dp,
        overscanV = 18.dp,
        sidebarWidth = 176.dp,
        cardRadius = 14.dp
    )
}

@Composable
fun GrowthWallTheme(
    isDark: Boolean,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    sizeMode: TvSizeMode,
    content: @Composable () -> Unit
) {
    val palette = if (isDark) DarkTvPalette else LightTvPalette
    // Base Android TV 1080p viewport is 960x540dp; 4K native viewports can be 1280x720dp or 1920x1080dp.
    val viewportFactor = minOf(viewportWidthDp / 960f, viewportHeightDp / 540f).coerceIn(0.88f, 1.85f)
    val effectiveFactor = (viewportFactor * sizeMode.multiplier).coerceIn(0.88f, 2.0f)

    val tvScale = TvAdaptiveScale(
        factor = effectiveFactor,
        overscanH = (26f * viewportFactor).dp,
        overscanV = (16f * viewportFactor).dp,
        sidebarWidth = (176f * viewportFactor).dp,
        cardRadius = (14f * effectiveFactor).dp
    )

    CompositionLocalProvider(
        LocalGrowthPalette provides palette,
        LocalTvScale provides tvScale,
        content = content
    )
}
