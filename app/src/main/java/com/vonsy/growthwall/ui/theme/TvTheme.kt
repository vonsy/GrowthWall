package com.vonsy.growthwall.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

/**
 * Curated Material Design 3 (https://m3.material.io/) theme styles optimized for 65"-100" Android TVs.
 * Each preset defines a complete M3 tonal ColorScheme (primary, secondary, tertiary, and tonal surface containers).
 */
enum class M3ThemeStyle(
    val code: String,
    val labelZh: String,
    val subtitleZh: String,
    val isDark: Boolean,
    val previewBg: Color,
    val previewPrimary: Color,
    val previewContainer: Color,
    val previewTertiary: Color
) {
    OCEAN_DARK(
        code = "M3_OCEAN_DARK",
        labelZh = "深海蓝调",
        subtitleZh = "M3 暗色 · 客厅影院推荐",
        isDark = true,
        previewBg = Color(0xFF0F1419),
        previewPrimary = Color(0xFF9ECAFF),
        previewContainer = Color(0xFF00497D),
        previewTertiary = Color(0xFFD7BEE4)
    ),
    BASELINE_DARK(
        code = "M3_BASELINE_DARK",
        labelZh = "经典暗夜紫",
        subtitleZh = "M3 官方经典 Baseline",
        isDark = true,
        previewBg = Color(0xFF141218),
        previewPrimary = Color(0xFFD0BCFF),
        previewContainer = Color(0xFF4F378B),
        previewTertiary = Color(0xFFEFB8C8)
    ),
    FOREST_DARK(
        code = "M3_FOREST_DARK",
        labelZh = "森林护眼绿",
        subtitleZh = "M3 暗色 · 柔和护眼",
        isDark = true,
        previewBg = Color(0xFF101511),
        previewPrimary = Color(0xFF94D7A2),
        previewContainer = Color(0xFF11522A),
        previewTertiary = Color(0xFFA2CED9)
    ),
    OCEAN_LIGHT(
        code = "M3_OCEAN_LIGHT",
        labelZh = "晴空蔚蓝",
        subtitleZh = "M3 浅色 · 清爽通透",
        isDark = false,
        previewBg = Color(0xFFF8F9FF),
        previewPrimary = Color(0xFF0061A4),
        previewContainer = Color(0xFFD1E4FF),
        previewTertiary = Color(0xFF6B5778)
    ),
    WARM_LIGHT(
        code = "M3_WARM_LIGHT",
        labelZh = "暖阳陶土",
        subtitleZh = "M3 浅色 · 温馨家居",
        isDark = false,
        previewBg = Color(0xFFFFF8F5),
        previewPrimary = Color(0xFF984716),
        previewContainer = Color(0xFFFFDBCA),
        previewTertiary = Color(0xFF655F31)
    ),
    BASELINE_LIGHT(
        code = "M3_BASELINE_LIGHT",
        labelZh = "经典极简白",
        subtitleZh = "M3 官方浅色 Baseline",
        isDark = false,
        previewBg = Color(0xFFFEF7FF),
        previewPrimary = Color(0xFF6750A4),
        previewContainer = Color(0xFFEADDFF),
        previewTertiary = Color(0xFF7D5260)
    );

    fun next(): M3ThemeStyle {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    fun toColorScheme(): ColorScheme = when (this) {
        OCEAN_DARK -> darkColorScheme(
            primary = Color(0xFF9ECAFF),
            onPrimary = Color(0xFF003258),
            primaryContainer = Color(0xFF00497D),
            onPrimaryContainer = Color(0xFFD1E4FF),
            secondary = Color(0xFFBBC7DB),
            onSecondary = Color(0xFF253140),
            secondaryContainer = Color(0xFF3B4858),
            onSecondaryContainer = Color(0xFFD7E3F7),
            tertiary = Color(0xFFD7BEE4),
            onTertiary = Color(0xFF3B2948),
            tertiaryContainer = Color(0xFF523F5F),
            onTertiaryContainer = Color(0xFFF2DAFF),
            background = Color(0xFF0F1419),
            onBackground = Color(0xFFE0E2E8),
            surface = Color(0xFF0F1419),
            onSurface = Color(0xFFE0E2E8),
            surfaceVariant = Color(0xFF43474E),
            onSurfaceVariant = Color(0xFFC3C7CF),
            surfaceContainerLowest = Color(0xFF0A0F14),
            surfaceContainerLow = Color(0xFF171C22),
            surfaceContainer = Color(0xFF1B2026),
            surfaceContainerHigh = Color(0xFF262B31),
            surfaceContainerHighest = Color(0xFF31363D),
            outline = Color(0xFF8D9199),
            outlineVariant = Color(0xFF43474E),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        BASELINE_DARK -> darkColorScheme(
            primary = Color(0xFFD0BCFF),
            onPrimary = Color(0xFF381E72),
            primaryContainer = Color(0xFF4F378B),
            onPrimaryContainer = Color(0xFFEADDFF),
            secondary = Color(0xFFCCC2DC),
            onSecondary = Color(0xFF332D41),
            secondaryContainer = Color(0xFF4A4458),
            onSecondaryContainer = Color(0xFFE8DEF8),
            tertiary = Color(0xFFEFB8C8),
            onTertiary = Color(0xFF492532),
            tertiaryContainer = Color(0xFF633B48),
            onTertiaryContainer = Color(0xFFFFD8E4),
            background = Color(0xFF141218),
            onBackground = Color(0xFFE6E0E9),
            surface = Color(0xFF141218),
            onSurface = Color(0xFFE6E0E9),
            surfaceVariant = Color(0xFF49454F),
            onSurfaceVariant = Color(0xFFCAC4D0),
            surfaceContainerLowest = Color(0xFF0F0D13),
            surfaceContainerLow = Color(0xFF1D1B20),
            surfaceContainer = Color(0xFF211F26),
            surfaceContainerHigh = Color(0xFF2B2930),
            surfaceContainerHighest = Color(0xFF36343B),
            outline = Color(0xFF938F99),
            outlineVariant = Color(0xFF49454F),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )

        FOREST_DARK -> darkColorScheme(
            primary = Color(0xFF94D7A2),
            onPrimary = Color(0xFF003919),
            primaryContainer = Color(0xFF11522A),
            onPrimaryContainer = Color(0xFFB0F4BC),
            secondary = Color(0xFFB8CCB9),
            onSecondary = Color(0xFF243427),
            secondaryContainer = Color(0xFF3A4B3C),
            onSecondaryContainer = Color(0xFFD4E8D4),
            tertiary = Color(0xFFA2CED9),
            onTertiary = Color(0xFF01363F),
            tertiaryContainer = Color(0xFF204D56),
            onTertiaryContainer = Color(0xFFBEEAF6),
            background = Color(0xFF101511),
            onBackground = Color(0xFFE0E4DD),
            surface = Color(0xFF101511),
            onSurface = Color(0xFFE0E4DD),
            surfaceVariant = Color(0xFF414941),
            onSurfaceVariant = Color(0xFFC1C9BF),
            surfaceContainerLowest = Color(0xFF0B0F0C),
            surfaceContainerLow = Color(0xFF181D19),
            surfaceContainer = Color(0xFF1C211D),
            surfaceContainerHigh = Color(0xFF262C27),
            surfaceContainerHighest = Color(0xFF313732),
            outline = Color(0xFF8B938A),
            outlineVariant = Color(0xFF414941),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        OCEAN_LIGHT -> lightColorScheme(
            primary = Color(0xFF0061A4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1E4FF),
            onPrimaryContainer = Color(0xFF001D36),
            secondary = Color(0xFF535F70),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD7E3F7),
            onSecondaryContainer = Color(0xFF101C2B),
            tertiary = Color(0xFF6B5778),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF2DAFF),
            onTertiaryContainer = Color(0xFF251431),
            background = Color(0xFFF8F9FF),
            onBackground = Color(0xFF191C20),
            surface = Color(0xFFF8F9FF),
            onSurface = Color(0xFF191C20),
            surfaceVariant = Color(0xFFDFE2EB),
            onSurfaceVariant = Color(0xFF43474E),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF2F3FA),
            surfaceContainer = Color(0xFFECEEF4),
            surfaceContainerHigh = Color(0xFFE6E8EE),
            surfaceContainerHighest = Color(0xFFE0E2E8),
            outline = Color(0xFF73777F),
            outlineVariant = Color(0xFFC3C7CF),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )

        WARM_LIGHT -> lightColorScheme(
            primary = Color(0xFF984716),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDBCA),
            onPrimaryContainer = Color(0xFF341100),
            secondary = Color(0xFF765848),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFDBCA),
            onSecondaryContainer = Color(0xFF2B160A),
            tertiary = Color(0xFF655F31),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFECE4AA),
            onTertiaryContainer = Color(0xFF1F1C00),
            background = Color(0xFFFFF8F5),
            onBackground = Color(0xFF221A15),
            surface = Color(0xFFFFF8F5),
            onSurface = Color(0xFF221A15),
            surfaceVariant = Color(0xFFF4DED4),
            onSurfaceVariant = Color(0xFF52443C),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFCF1EB),
            surfaceContainer = Color(0xFFF6EBE5),
            surfaceContainerHigh = Color(0xFFF0E5DF),
            surfaceContainerHighest = Color(0xFFEAE0DA),
            outline = Color(0xFF85736B),
            outlineVariant = Color(0xFFD7C2B8),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )

        BASELINE_LIGHT -> lightColorScheme(
            primary = Color(0xFF6750A4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEADDFF),
            onPrimaryContainer = Color(0xFF21005D),
            secondary = Color(0xFF625B71),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE8DEF8),
            onSecondaryContainer = Color(0xFF1D192B),
            tertiary = Color(0xFF7D5260),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD8E4),
            onTertiaryContainer = Color(0xFF31111D),
            background = Color(0xFFFEF7FF),
            onBackground = Color(0xFF1D1B20),
            surface = Color(0xFFFEF7FF),
            onSurface = Color(0xFF1D1B20),
            surfaceVariant = Color(0xFFE7E0EC),
            onSurfaceVariant = Color(0xFF49454F),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F2FA),
            surfaceContainer = Color(0xFFF3EDF7),
            surfaceContainerHigh = Color(0xFFECE6F0),
            surfaceContainerHighest = Color(0xFFE6E0E9),
            outline = Color(0xFF79747E),
            outlineVariant = Color(0xFFCAC4D0),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        )
    }

    companion object {
        fun fromCode(code: String?, legacyIsDark: Boolean = true): M3ThemeStyle {
            entries.firstOrNull { it.code == code }?.let { return it }
            return if (legacyIsDark) OCEAN_DARK else OCEAN_LIGHT
        }
    }
}

/**
 * Semantic M3-backed palette bridging MaterialTheme.colorScheme roles with growth-chart visualization colors.
 */
@Immutable
data class GrowthWallPalette(
    val style: M3ThemeStyle,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceFocused: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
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
    val danger: Color,
    val dangerContainer: Color
)

fun buildGrowthPalette(style: M3ThemeStyle, cs: ColorScheme): GrowthWallPalette {
    val isDark = style.isDark
    return GrowthWallPalette(
        style = style,
        isDark = isDark,
        background = cs.background,
        surface = if (isDark) cs.surfaceContainerLow else cs.surfaceContainerLowest,
        surfaceElevated = cs.surfaceContainerHigh,
        surfaceFocused = cs.surfaceContainerHighest,
        primary = cs.primary,
        onPrimary = cs.onPrimary,
        primaryContainer = cs.primaryContainer,
        onPrimaryContainer = cs.onPrimaryContainer,
        secondaryContainer = cs.secondaryContainer,
        onSecondaryContainer = cs.onSecondaryContainer,
        tertiary = cs.tertiary,
        tertiaryContainer = cs.tertiaryContainer,
        border = cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
        focusRing = cs.primary,
        textPrimary = cs.onSurface,
        textSecondary = cs.onSurfaceVariant,
        textMuted = cs.outline,
        accentBlue = cs.primary,
        accentRose = if (isDark) Color(0xFFFF8FAB) else Color(0xFFD81B60),
        accentEmerald = if (isDark) Color(0xFF6EE7B7) else Color(0xFF1B8A5A),
        accentAmber = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309),
        accentViolet = cs.tertiary,
        chartGrid = cs.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.65f),
        chartBandOuter = cs.primary.copy(alpha = if (isDark) 0.08f else 0.07f),
        chartBandMid = cs.primary.copy(alpha = if (isDark) 0.13f else 0.12f),
        chartBandInner = cs.primary.copy(alpha = if (isDark) 0.19f else 0.17f),
        chartMedianLine = cs.onSurfaceVariant,
        chartBandLine = cs.outline.copy(alpha = if (isDark) 0.55f else 0.6f),
        danger = cs.error,
        dangerContainer = cs.errorContainer
    )
}

val AvatarColors = listOf(
    Color(0xFF4DA3FF), // M3 Sky Blue
    Color(0xFFF47296), // M3 Rose
    Color(0xFF4ADE80), // M3 Emerald
    Color(0xFFFBBF24), // M3 Amber
    Color(0xFFB794F6), // M3 Lavender
    Color(0xFF2DD4BF), // M3 Teal
    Color(0xFFFB923C), // M3 Terracotta
    Color(0xFF818CF8)  // M3 Indigo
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

private val DefaultColorScheme = M3ThemeStyle.OCEAN_DARK.toColorScheme()
val LocalGrowthPalette = staticCompositionLocalOf {
    buildGrowthPalette(M3ThemeStyle.OCEAN_DARK, DefaultColorScheme)
}
val LocalTvScale = staticCompositionLocalOf {
    TvAdaptiveScale(
        factor = 1f,
        overscanH = 28.dp,
        overscanV = 18.dp,
        sidebarWidth = 182.dp,
        cardRadius = 16.dp
    )
}

@Composable
fun GrowthWallTheme(
    themeStyle: M3ThemeStyle,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    sizeMode: TvSizeMode,
    content: @Composable () -> Unit
) {
    val colorScheme = themeStyle.toColorScheme()
    val palette = buildGrowthPalette(themeStyle, colorScheme)

    // Base Android TV 1080p viewport is 960x540dp; 4K native viewports can be 1280x720dp or 1920x1080dp.
    val viewportFactor = minOf(viewportWidthDp / 960f, viewportHeightDp / 540f).coerceIn(0.88f, 1.85f)
    val effectiveFactor = (viewportFactor * sizeMode.multiplier).coerceIn(0.88f, 2.0f)

    val tvScale = TvAdaptiveScale(
        factor = effectiveFactor,
        overscanH = (26f * viewportFactor).dp,
        overscanV = (16f * viewportFactor).dp,
        sidebarWidth = (182f * viewportFactor).dp,
        cardRadius = (16f * effectiveFactor).dp // M3 Large container shape
    )

    val m3Shapes = Shapes(
        small = RoundedCornerShape((8f * effectiveFactor).dp),
        medium = RoundedCornerShape((12f * effectiveFactor).dp),
        large = RoundedCornerShape((16f * effectiveFactor).dp),
        extraLarge = RoundedCornerShape((24f * effectiveFactor).dp)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = m3Shapes
    ) {
        CompositionLocalProvider(
            LocalGrowthPalette provides palette,
            LocalTvScale provides tvScale,
            content = content
        )
    }
}
