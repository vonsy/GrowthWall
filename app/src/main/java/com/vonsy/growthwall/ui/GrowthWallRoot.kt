package com.vonsy.growthwall.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.ui.components.MemberAvatar
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.components.TvFocusableSurface
import com.vonsy.growthwall.ui.dialogs.ConfirmDeleteDialog
import com.vonsy.growthwall.ui.dialogs.MeasurementEditorDialog
import com.vonsy.growthwall.ui.dialogs.ProfileEditorDialog
import com.vonsy.growthwall.ui.screens.DashboardScreen
import com.vonsy.growthwall.ui.screens.MeasurementsScreen
import com.vonsy.growthwall.ui.screens.ProfilesSettingsScreen
import com.vonsy.growthwall.ui.screens.StandardsExplorerScreen
import com.vonsy.growthwall.ui.theme.AvatarColors
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import kotlinx.coroutines.delay

@Composable
fun GrowthWallRoot(
    state: GrowthUiState,
    viewModel: GrowthViewModel
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val context = LocalContext.current

    // Auto-clear toast after 3.2s
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(3200)
            viewModel.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = tvScale.overscanH, vertical = tvScale.overscanV)
    ) {
        if (state.isLoading) {
            Text(
                text = "正在载入成长墙...",
                color = palette.textSecondary,
                fontSize = tvScale.sp(16f),
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (state.profiles.isEmpty() && state.navSection != MainNavSection.STANDARDS) {
            WelcomeOnboardingStage(
                onCreateFirstProfile = { viewModel.openDialog(ActiveDialog.CreateProfile) },
                onLoadDemoFamily = { viewModel.loadDemoFamily() },
                onBrowseStandards = { viewModel.selectNavSection(MainNavSection.STANDARDS) }
            )
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(14f))
            ) {
                // Left TV Navigation Rail (Material Design 3)
                TvSidebar(
                    state = state,
                    onSelectProfile = viewModel::selectProfile,
                    onSelectNav = viewModel::selectNavSection,
                    onAddProfile = { viewModel.openDialog(ActiveDialog.CreateProfile) },
                    onCycleTheme = viewModel::cycleThemeStyle
                )

                // Right Main Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (state.navSection) {
                        MainNavSection.CHART -> DashboardScreen(
                            state = state,
                            onSelectMetric = viewModel::selectMetric,
                            onSelectStandard = viewModel::selectStandard,
                            onSelectDisplayMode = viewModel::selectDisplayMode,
                            onSelectAgeRange = viewModel::selectAgeRange,
                            onStepPoint = viewModel::stepFocusedMeasurement,
                            onOpenDialog = viewModel::openDialog
                        )

                        MainNavSection.RECORDS -> MeasurementsScreen(
                            state = state,
                            onOpenDialog = viewModel::openDialog
                        )

                        MainNavSection.STANDARDS -> StandardsExplorerScreen(
                            initialStandard = state.selectedStandard,
                            initialGender = state.activeProfile?.gender ?: Gender.MALE,
                            datasetProvider = viewModel::getStandardDataset
                        )

                        MainNavSection.PROFILES -> ProfilesSettingsScreen(
                            state = state,
                            onSelectProfile = viewModel::selectProfile,
                            onOpenDialog = viewModel::openDialog,
                            onSelectThemeStyle = viewModel::selectThemeStyle,
                            onSelectTvSizeMode = viewModel::setTvSizeMode,
                            onLoadDemo = viewModel::loadDemoFamily,
                            onExportBackup = { viewModel.exportBackupToAppFiles(context) }
                        )
                    }
                }
            }
        }

        // M3 Snackbar / Toast Pill
        if (state.toastMessage != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = tvScale.dp(8f))
                    .clip(CircleShape)
                    .background(palette.primaryContainer)
                    .border(1.5.dp, palette.primary, CircleShape)
                    .padding(horizontal = tvScale.dp(18f), vertical = tvScale.dp(8f))
            ) {
                Text(
                    text = state.toastMessage,
                    color = palette.onPrimaryContainer,
                    fontSize = tvScale.sp(12.5f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Active Modal Dialogs
    when (val dlg = state.activeDialog) {
        ActiveDialog.None -> Unit

        ActiveDialog.CreateProfile -> ProfileEditorDialog(
            initialProfile = null,
            onSave = viewModel::saveProfile,
            onDismiss = viewModel::dismissDialog
        )

        is ActiveDialog.EditProfile -> ProfileEditorDialog(
            initialProfile = dlg.profile,
            onSave = viewModel::saveProfile,
            onDismiss = viewModel::dismissDialog
        )

        is ActiveDialog.AddMeasurement -> MeasurementEditorDialog(
            profile = dlg.profile,
            initialMeasurement = null,
            latestMeasurement = state.rawMeasurements.lastOrNull(),
            onSave = viewModel::saveMeasurement,
            onDismiss = viewModel::dismissDialog
        )

        is ActiveDialog.EditMeasurement -> MeasurementEditorDialog(
            profile = dlg.profile,
            initialMeasurement = dlg.measurement,
            latestMeasurement = state.rawMeasurements.lastOrNull(),
            onSave = viewModel::saveMeasurement,
            onDismiss = viewModel::dismissDialog
        )

        is ActiveDialog.ConfirmDeleteProfile -> ConfirmDeleteDialog(
            title = "删除成员档案「${dlg.profile.name}」？",
            message = "此操作将永久删除该成员及其全部历史测量记录，无法撤销。",
            onConfirm = { viewModel.deleteProfile(dlg.profile) },
            onDismiss = viewModel::dismissDialog
        )

        is ActiveDialog.ConfirmDeleteMeasurement -> ConfirmDeleteDialog(
            title = "删除测量记录 (${dlg.measurement.measuredDate})？",
            message = "确认删除这条身高/体重测量记录吗？删除后曲线将立即重新计算。",
            onConfirm = { viewModel.deleteMeasurement(dlg.measurement) },
            onDismiss = viewModel::dismissDialog
        )
    }
}

@Composable
private fun TvSidebar(
    state: GrowthUiState,
    onSelectProfile: (Long) -> Unit,
    onSelectNav: (MainNavSection) -> Unit,
    onAddProfile: () -> Unit,
    onCycleTheme: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    Column(
        modifier = Modifier
            .width(tvScale.sidebarWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(tvScale.cardRadius))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(tvScale.cardRadius))
            .padding(tvScale.dp(10f)),
        verticalArrangement = Arrangement.spacedBy(tvScale.dp(8f))
    ) {
        // Brand Header
        Column(modifier = Modifier.padding(horizontal = tvScale.dp(6f), vertical = tvScale.dp(2f))) {
            Text(
                text = "成长墙",
                color = palette.primary,
                fontSize = tvScale.sp(18f),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "GrowthWall · M3",
                color = palette.textMuted,
                fontSize = tvScale.sp(10f),
                fontWeight = FontWeight.Medium
            )
        }

        // Main Navigation Tabs (M3 Navigation Rail pill indicators)
        val navItems: List<Pair<MainNavSection, ImageVector>> = listOf(
            MainNavSection.CHART to Icons.AutoMirrored.Rounded.ShowChart,
            MainNavSection.RECORDS to Icons.AutoMirrored.Rounded.FormatListBulleted,
            MainNavSection.STANDARDS to Icons.AutoMirrored.Rounded.MenuBook,
            MainNavSection.PROFILES to Icons.Rounded.People
        )

        Column(verticalArrangement = Arrangement.spacedBy(tvScale.dp(5f))) {
            navItems.forEach { (section, icon) ->
                val isSelected = state.navSection == section
                TvFocusableSurface(
                    onClick = { onSelectNav(section) },
                    selected = isSelected,
                    accentColor = palette.primary,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.45f),
                    selectedContainerColor = palette.secondaryContainer,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = tvScale.dp(12f), vertical = tvScale.dp(8f)),
                    modifier = Modifier.fillMaxWidth()
                ) { isFocused ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = when {
                                isFocused -> palette.primary
                                isSelected -> palette.onSecondaryContainer
                                else -> palette.textMuted
                            },
                            modifier = Modifier.size(tvScale.dp(16f))
                        )
                        Spacer(Modifier.width(tvScale.dp(8f)))
                        Text(
                            text = section.labelZh,
                            color = when {
                                isFocused -> palette.textPrimary
                                isSelected -> palette.onSecondaryContainer
                                else -> palette.textSecondary
                            },
                            fontSize = tvScale.sp(12.5f),
                            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border)
        )

        // Family Members Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tvScale.dp(6f)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "家庭成员 (${state.profiles.size})",
                color = palette.textMuted,
                fontSize = tvScale.sp(10.5f),
                fontWeight = FontWeight.SemiBold
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(5f))
        ) {
            items(state.profiles, key = { it.id }) { profile ->
                val isSelected = profile.id == state.activeProfile?.id
                val color = AvatarColors[profile.avatarColorIndex.mod(AvatarColors.size)]
                TvFocusableSurface(
                    onClick = { onSelectProfile(profile.id) },
                    selected = isSelected,
                    accentColor = color,
                    containerColor = palette.surfaceElevated.copy(alpha = 0.48f),
                    selectedContainerColor = palette.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(tvScale.dp(12f)),
                    contentPadding = PaddingValues(horizontal = tvScale.dp(8f), vertical = tvScale.dp(6f)),
                    modifier = Modifier.fillMaxWidth()
                ) { isFocused ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MemberAvatar(name = profile.name, color = color, sizeDp = 26f)
                        Spacer(Modifier.width(tvScale.dp(8f)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                color = if (isSelected || isFocused) palette.textPrimary else palette.textSecondary,
                                fontSize = tvScale.sp(12f),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.gender.shortZh,
                                color = color,
                                fontSize = tvScale.sp(9.5f)
                            )
                        }
                    }
                }
            }
        }

        // Quick M3 Theme Style Switcher Pill
        TvActionButton(
            text = "主题: ${state.themeStyle.labelZh}",
            icon = Icons.Rounded.Palette,
            onClick = onCycleTheme,
            accentColor = palette.primary,
            modifier = Modifier.fillMaxWidth()
        )

        TvActionButton(
            text = "新建成员",
            icon = Icons.Rounded.Add,
            onClick = onAddProfile,
            primary = true,
            accentColor = palette.primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WelcomeOnboardingStage(
    onCreateFirstProfile: () -> Unit,
    onLoadDemoFamily: () -> Unit,
    onBrowseStandards: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(tvScale.dp(24f)))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(tvScale.dp(24f)))
            .padding(tvScale.dp(36f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(14f))
        ) {
            Text(
                text = "成长墙 · GrowthWall",
                color = palette.primary,
                fontSize = tvScale.sp(34f),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Every inch, every milestone, right on your big screen.",
                color = palette.textSecondary,
                fontSize = tvScale.sp(15f),
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "专为 65\"–100\" 电视大屏打造的家庭儿童生长曲线记录仪\n内置国家卫健委 (WS/T 423-2022 · WS/T 612-2018) 与世界卫生组织 (WHO) 双权威标准 · Material Design 3 · 纯本地离线无 GMS",
                color = palette.textMuted,
                fontSize = tvScale.sp(12.5f),
                lineHeight = tvScale.sp(20f)
            )
            Spacer(Modifier.height(tvScale.dp(8f)))
            Row(horizontalArrangement = Arrangement.spacedBy(tvScale.dp(14f))) {
                TvActionButton(
                    text = "创建首位成员档案",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateFirstProfile,
                    primary = true,
                    accentColor = palette.primary
                )
                TvActionButton(
                    text = "载入示例家庭数据体验",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onLoadDemoFamily,
                    selected = true,
                    accentColor = palette.primary
                )
                TvActionButton(
                    text = "先浏览 WHO / 卫健委标准表",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    onClick = onBrowseStandards,
                    accentColor = palette.tertiary
                )
            }
        }
    }
}
