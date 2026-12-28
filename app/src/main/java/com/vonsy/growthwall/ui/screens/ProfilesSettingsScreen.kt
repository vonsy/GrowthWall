package com.vonsy.growthwall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.BuildConfig
import com.vonsy.growthwall.data.db.ProfileEntity
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.ActiveDialog
import com.vonsy.growthwall.ui.GrowthUiState
import com.vonsy.growthwall.ui.components.M3ThemeSwatchCard
import com.vonsy.growthwall.ui.components.MemberAvatar
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.components.TvChip
import com.vonsy.growthwall.ui.theme.AvatarColors
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import com.vonsy.growthwall.ui.theme.M3ThemeStyle
import com.vonsy.growthwall.ui.theme.TvSizeMode

@Composable
fun ProfilesSettingsScreen(
    state: GrowthUiState,
    onSelectProfile: (Long) -> Unit,
    onOpenDialog: (ActiveDialog) -> Unit,
    onSelectThemeStyle: (M3ThemeStyle) -> Unit,
    onSelectTvSizeMode: (TvSizeMode) -> Unit,
    onLoadDemo: () -> Unit,
    onExportBackup: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(tvScale.dp(14f))
    ) {
        // Left Column (58%): Family Member Profiles
        Column(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "家庭成员基础档案 (${state.profiles.size})",
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(18f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "一次性录入出生日期与遗传身高信息，支持多子女/全家切换",
                        color = palette.textMuted,
                        fontSize = tvScale.sp(11f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(8f))) {
                    TvActionButton(
                        text = "载入示例家庭",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onLoadDemo,
                        accentColor = palette.accentAmber
                    )
                    TvActionButton(
                        text = "新建档案",
                        icon = Icons.Rounded.Add,
                        onClick = { onOpenDialog(ActiveDialog.CreateProfile) },
                        primary = true,
                        accentColor = palette.primary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = tvScale.dp(12f)),
                verticalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
            ) {
                items(state.profiles, key = { it.id }) { profile ->
                    ProfileManagementCard(
                        profile = profile,
                        isActive = profile.id == state.activeProfile?.id,
                        onSelect = { onSelectProfile(profile.id) },
                        onEdit = { onOpenDialog(ActiveDialog.EditProfile(profile)) },
                        onDelete = { onOpenDialog(ActiveDialog.ConfirmDeleteProfile(profile)) }
                    )
                }
            }
        }

        // Right Column (42%): Material Design 3 Theme Styles + 65"-100" TV Display & Offline Backup
        Column(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
        ) {
            InfoCard(title = "Material Design 3 主题风格（自动记住上次选择）") {
                Text(
                    text = "当前风格：${state.themeStyle.labelZh} · ${state.themeStyle.subtitleZh}",
                    color = palette.primary,
                    fontSize = tvScale.sp(11.5f),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(tvScale.dp(2f)))
                val styleRows = M3ThemeStyle.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
                    styleRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))
                        ) {
                            rowItems.forEach { style ->
                                M3ThemeSwatchCard(
                                    style = style,
                                    selected = state.themeStyle == style,
                                    onClick = { onSelectThemeStyle(style) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(tvScale.dp(6f)))
                Text(
                    text = "65\"–100\" 大屏视距缩放补偿",
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11.5f),
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))
                ) {
                    TvSizeMode.entries.forEach { mode ->
                        TvChip(
                            label = mode.labelZh,
                            selected = state.tvSizeMode == mode,
                            onClick = { onSelectTvSizeMode(mode) },
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            InfoCard(title = "本地离线数据备份") {
                Text(
                    text = "所有档案与测量记录均加密保存于电视本机 SQLite 数据库中，无需联网、无需账号、零云端上传。",
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11f)
                )
                Spacer(Modifier.height(tvScale.dp(4f)))
                TvActionButton(
                    text = "导出本地 JSON 备份文件",
                    icon = Icons.Rounded.SaveAlt,
                    onClick = onExportBackup,
                    accentColor = palette.accentEmerald,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            InfoCard(title = "关于 成长墙 GrowthWall") {
                Text(
                    text = "版本 v${BuildConfig.VERSION_NAME} · Android TV 大屏专版",
                    color = palette.textPrimary,
                    fontSize = tvScale.sp(12f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "• 兼容 Android 9.0 (API 28) 及更新系统\n• 零 GMS / Google Play 服务依赖，国内主流电视盒子即装即用\n• 内置 WHO 2006/2007 与国家卫健委 WS/T 423-2022 / WS/T 612-2018 权威只读标准\n• 声明：本软件仅作家庭成长记录与统计可视化参考，不构成医疗诊断建议。",
                    color = palette.textMuted,
                    fontSize = tvScale.sp(10.5f),
                    lineHeight = tvScale.sp(16f)
                )
            }
        }
    }
}

@Composable
private fun ProfileManagementCard(
    profile: ProfileEntity,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val accent = AvatarColors[profile.avatarColorIndex.mod(AvatarColors.size)]
    val ageStr = GrowthCalculator.formatAgeChinese(GrowthCalculator.currentAgeInMonths(profile.birthDate))
    val target = GrowthCalculator.calculateTargetHeight(profile.gender, profile.fatherHeightCm, profile.motherHeightCm)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tvScale.cardRadius))
            .background(if (isActive) accent.copy(alpha = 0.12f) else palette.surface)
            .border(
                width = if (isActive) 1.8.dp else 1.dp,
                color = if (isActive) accent else palette.border,
                shape = RoundedCornerShape(tvScale.cardRadius)
            )
            .padding(tvScale.dp(12f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            MemberAvatar(name = profile.name, color = accent, sizeDp = 42f)
            Spacer(Modifier.width(tvScale.dp(12f)))
            Column(verticalArrangement = Arrangement.spacedBy(tvScale.dp(2f))) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
                ) {
                    Text(
                        text = profile.name,
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(14.5f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${profile.gender.labelZh} · ${profile.memberRole.labelZh}",
                        color = accent,
                        fontSize = tvScale.sp(11f),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isActive) {
                        Text(
                            text = "当前展示中",
                            color = palette.accentEmerald,
                            fontSize = tvScale.sp(10.5f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "出生日期：${profile.birthDate}（现龄 $ageStr）" +
                        (target?.let { " · 遗传靶身高 ${String.format("%.1f", it.targetCm)} cm" } ?: ""),
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
            if (!isActive) {
                TvActionButton(
                    text = "切换",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = onSelect,
                    primary = true,
                    accentColor = accent
                )
            }
            TvActionButton(
                text = "编辑",
                icon = Icons.Rounded.Edit,
                onClick = onEdit,
                accentColor = accent
            )
            TvActionButton(
                text = "删除",
                icon = Icons.Rounded.Delete,
                onClick = onDelete,
                danger = true
            )
        }
    }
}
