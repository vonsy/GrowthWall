package com.vonsy.growthwall.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vonsy.growthwall.data.db.MeasurementEntity
import com.vonsy.growthwall.data.db.ProfileEntity
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.MemberRole
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.components.TvActionButton
import com.vonsy.growthwall.ui.components.TvChip
import com.vonsy.growthwall.ui.components.TvDateStepper
import com.vonsy.growthwall.ui.components.TvDoubleStepper
import com.vonsy.growthwall.ui.components.TvFocusableSurface
import com.vonsy.growthwall.ui.theme.AvatarColors
import com.vonsy.growthwall.ui.theme.LocalGrowthPalette
import com.vonsy.growthwall.ui.theme.LocalTvScale
import java.time.LocalDate

@Composable
fun ProfileEditorDialog(
    initialProfile: ProfileEntity?,
    onSave: (ProfileEntity, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val isEdit = initialProfile != null
    val today = remember { LocalDate.now() }
    val initDate = remember(initialProfile) {
        initialProfile?.birthDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: today.minusYears(3)
    }

    var name by remember { mutableStateOf(initialProfile?.name ?: "") }
    var gender by remember { mutableStateOf(initialProfile?.gender ?: Gender.MALE) }
    var role by remember { mutableStateOf(initialProfile?.memberRole ?: MemberRole.CHILD) }
    var birthYear by remember { mutableIntStateOf(initDate.year) }
    var birthMonth by remember { mutableIntStateOf(initDate.monthValue) }
    var birthDay by remember { mutableIntStateOf(initDate.dayOfMonth) }
    var birthHeight by remember { mutableStateOf(initialProfile?.birthHeightCm ?: if (isEdit) null else 50.0) }
    var birthWeight by remember { mutableStateOf(initialProfile?.birthWeightKg ?: if (isEdit) null else 3.30) }
    var fatherHeight by remember { mutableStateOf(initialProfile?.fatherHeightCm) }
    var motherHeight by remember { mutableStateOf(initialProfile?.motherHeightCm) }
    var avatarIndex by remember { mutableIntStateOf(initialProfile?.avatarColorIndex ?: 0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val accent = AvatarColors[avatarIndex.mod(AvatarColors.size)]
    val presetNames = listOf("大宝", "二宝", "小宝", "乐乐", "朵朵", "爸爸", "妈妈")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = tvScale.dp(620f), max = tvScale.dp(780f))
                .clip(RoundedCornerShape(tvScale.dp(18f)))
                .background(palette.surface)
                .border(1.5.dp, palette.border, RoundedCornerShape(tvScale.dp(18f)))
                .padding(tvScale.dp(20f))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(12f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEdit) "编辑成员基础档案" else "新建儿童 / 家庭成员档案",
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(18f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "基础信息一次性录入，后续只需持续追加身高体重测量记录",
                        color = palette.textMuted,
                        fontSize = tvScale.sp(11f)
                    )
                }
                TvActionButton(
                    text = "关闭",
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss
                )
            }

            // Name Input + Quick Remote Preset Chips
            Column(verticalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
                Text(
                    text = "成员昵称 / 姓名（可直接点选常用昵称或输入自定义姓名）",
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11.5f),
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(8f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tvScale.dp(10f)))
                            .background(palette.surfaceElevated)
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(tvScale.dp(10f)))
                            .padding(horizontal = tvScale.dp(14f), vertical = tvScale.dp(10f))
                    ) {
                        if (name.isBlank()) {
                            Text(
                                text = "请输入昵称，例如：乐乐、朵朵...",
                                color = palette.textMuted,
                                fontSize = tvScale.sp(13f)
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = {
                                name = it.take(18)
                                errorMsg = null
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = tvScale.sp(13.5f),
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    presetNames.forEach { preset ->
                        TvChip(
                            label = preset,
                            selected = name == preset,
                            onClick = {
                                name = preset
                                errorMsg = null
                            },
                            accentColor = accent
                        )
                    }
                }
            }

            // Gender + Role + Avatar Color
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("性别：", color = palette.textSecondary, fontSize = tvScale.sp(12f))
                    Gender.entries.forEach { g ->
                        TvChip(
                            label = g.shortZh,
                            selected = gender == g,
                            onClick = { gender = g },
                            accentColor = if (g == Gender.MALE) palette.accentBlue else palette.accentRose
                        )
                    }
                    Spacer(Modifier.width(tvScale.dp(10f)))
                    Text("身份：", color = palette.textSecondary, fontSize = tvScale.sp(12f))
                    MemberRole.entries.forEach { r ->
                        TvChip(
                            label = r.labelZh,
                            selected = role == r,
                            onClick = { role = r },
                            accentColor = palette.accentEmerald
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("主题色：", color = palette.textSecondary, fontSize = tvScale.sp(11.5f))
                    AvatarColors.forEachIndexed { idx, color ->
                        TvFocusableSurface(
                            onClick = { avatarIndex = idx },
                            selected = avatarIndex == idx,
                            accentColor = color,
                            containerColor = color.copy(alpha = 0.25f),
                            focusedContainerColor = color.copy(alpha = 0.55f),
                            selectedContainerColor = color.copy(alpha = 0.45f),
                            shape = CircleShape,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            modifier = Modifier.size(tvScale.dp(24f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(tvScale.dp(12f))
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }
            }

            // Birth Date Stepper
            TvDateStepper(
                label = "出生日期",
                year = birthYear,
                month = birthMonth,
                day = birthDay,
                minYear = 1940,
                maxYear = today.year,
                onDateChange = { y, m, d ->
                    birthYear = y
                    birthMonth = m
                    birthDay = d
                },
                accentColor = accent
            )

            // Birth Height & Weight (Optional)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "出生身长 (选填)",
                        value = birthHeight,
                        unit = "cm",
                        min = 35.0,
                        max = 65.0,
                        coarseStep = 1.0,
                        fineStep = 0.1,
                        decimals = 1,
                        defaultValueWhenNull = 50.0,
                        onValueChange = { birthHeight = it },
                        allowClear = true,
                        accentColor = accent
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "出生体重 (选填)",
                        value = birthWeight,
                        unit = "kg",
                        min = 1.0,
                        max = 6.5,
                        coarseStep = 0.5,
                        fineStep = 0.1,
                        microStep = 0.01,
                        decimals = 2,
                        defaultValueWhenNull = 3.30,
                        onValueChange = { birthWeight = it },
                        allowClear = true,
                        accentColor = accent
                    )
                }
            }

            // Father & Mother Height for Genetic Target Height
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "父亲身高 (用于遗传靶身高)",
                        value = fatherHeight,
                        unit = "cm",
                        min = 140.0,
                        max = 220.0,
                        coarseStep = 5.0,
                        fineStep = 1.0,
                        decimals = 0,
                        defaultValueWhenNull = 175.0,
                        onValueChange = { fatherHeight = it },
                        allowClear = true,
                        accentColor = palette.accentAmber
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "母亲身高 (用于遗传靶身高)",
                        value = motherHeight,
                        unit = "cm",
                        min = 135.0,
                        max = 205.0,
                        coarseStep = 5.0,
                        fineStep = 1.0,
                        decimals = 0,
                        defaultValueWhenNull = 163.0,
                        onValueChange = { motherHeight = it },
                        allowClear = true,
                        accentColor = palette.accentAmber
                    )
                }
            }

            val previewTarget = GrowthCalculator.calculateTargetHeight(gender, fatherHeight, motherHeight)
            if (previewTarget != null) {
                Text(
                    text = "预计遗传靶身高：${String.format("%.1f", previewTarget.targetCm)} cm（区间 ${
                        String.format("%.1f", previewTarget.minCm)
                    }–${String.format("%.1f", previewTarget.maxCm)} cm）",
                    color = palette.accentAmber,
                    fontSize = tvScale.sp(11.5f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = palette.danger,
                    fontSize = tvScale.sp(12f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvActionButton(
                    text = "取消",
                    onClick = onDismiss
                )
                Spacer(Modifier.width(tvScale.dp(10f)))
                TvActionButton(
                    text = if (isEdit) "保存档案修改" else "创建成长档案",
                    icon = Icons.Rounded.Check,
                    primary = true,
                    accentColor = accent,
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            errorMsg = "请先选择或输入成员昵称"
                            return@TvActionButton
                        }
                        val birthStr = String.format("%04d-%02d-%02d", birthYear, birthMonth, birthDay)
                        val entity = (initialProfile ?: ProfileEntity(
                            name = trimmed,
                            genderCode = gender.code,
                            birthDate = birthStr
                        )).copy(
                            name = trimmed,
                            genderCode = gender.code,
                            birthDate = birthStr,
                            memberRoleCode = role.code,
                            birthHeightCm = birthHeight,
                            birthWeightKg = birthWeight,
                            fatherHeightCm = fatherHeight,
                            motherHeightCm = motherHeight,
                            avatarColorIndex = avatarIndex
                        )
                        onSave(entity, isEdit)
                    }
                )
            }
        }
    }
}

@Composable
fun MeasurementEditorDialog(
    profile: ProfileEntity,
    initialMeasurement: MeasurementEntity?,
    latestMeasurement: MeasurementEntity?,
    onSave: (MeasurementEntity, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current
    val isEdit = initialMeasurement != null
    val today = remember { LocalDate.now() }
    val initDate = remember(initialMeasurement) {
        initialMeasurement?.measuredDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    }
    val accent = AvatarColors[profile.avatarColorIndex.mod(AvatarColors.size)]

    var year by remember { mutableIntStateOf(initDate.year) }
    var month by remember { mutableIntStateOf(initDate.monthValue) }
    var day by remember { mutableIntStateOf(initDate.dayOfMonth) }

    var heightCm by remember {
        mutableStateOf<Double?>(
            initialMeasurement?.heightCm ?: latestMeasurement?.heightCm ?: profile.birthHeightCm ?: 95.0
        )
    }
    var weightKg by remember {
        mutableStateOf<Double?>(
            initialMeasurement?.weightKg ?: latestMeasurement?.weightKg ?: profile.birthWeightKg ?: 14.5
        )
    }
    var headCm by remember {
        mutableStateOf(initialMeasurement?.headCircumferenceCm)
    }
    var note by remember { mutableStateOf(initialMeasurement?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickNotes = listOf("居家测量", "儿保体检", "入园体检", "生日纪念", "学校体检")
    val measuredDateIso = String.format("%04d-%02d-%02d", year, month, day)
    val computedAge = GrowthCalculator.ageInMonths(profile.birthDate, measuredDateIso)
    val computedBmi = GrowthCalculator.calculateBmi(heightCm, weightKg)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = tvScale.dp(620f), max = tvScale.dp(760f))
                .clip(RoundedCornerShape(tvScale.dp(18f)))
                .background(palette.surface)
                .border(1.5.dp, palette.border, RoundedCornerShape(tvScale.dp(18f)))
                .padding(tvScale.dp(20f))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(12f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEdit) "编辑 ${profile.name} 的测量记录" else "追加 ${profile.name} 的新测量记录",
                        color = palette.textPrimary,
                        fontSize = tvScale.sp(18f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "对应月龄：${GrowthCalculator.formatAgeChinese(computedAge)}" +
                            (computedBmi?.let { " · 自动计算 BMI ${String.format("%.1f", it)}" } ?: ""),
                        color = palette.accentEmerald,
                        fontSize = tvScale.sp(11.5f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TvActionButton(
                    text = "关闭",
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss
                )
            }

            TvDateStepper(
                label = "测量日期",
                year = year,
                month = month,
                day = day,
                minYear = 1940,
                maxYear = today.year + 1,
                onDateChange = { y, m, d ->
                    year = y
                    month = m
                    day = d
                },
                accentColor = accent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tvScale.dp(10f))
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "身高 / 身长",
                        value = heightCm,
                        unit = "cm",
                        min = 35.0,
                        max = 220.0,
                        coarseStep = 5.0,
                        fineStep = 1.0,
                        microStep = 0.1,
                        decimals = 1,
                        defaultValueWhenNull = latestMeasurement?.heightCm ?: 95.0,
                        onValueChange = {
                            heightCm = it
                            errorMsg = null
                        },
                        allowClear = true,
                        accentColor = accent
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TvDoubleStepper(
                        label = "体重",
                        value = weightKg,
                        unit = "kg",
                        min = 1.0,
                        max = 150.0,
                        coarseStep = 1.0,
                        fineStep = 0.1,
                        microStep = 0.01,
                        decimals = 2,
                        defaultValueWhenNull = latestMeasurement?.weightKg ?: 14.5,
                        onValueChange = {
                            weightKg = it
                            errorMsg = null
                        },
                        allowClear = true,
                        accentColor = palette.accentEmerald
                    )
                }
            }

            TvDoubleStepper(
                label = "头围 (选填，适合 0–5 岁婴幼儿)",
                value = headCm,
                unit = "cm",
                min = 25.0,
                max = 65.0,
                coarseStep = 1.0,
                fineStep = 0.1,
                decimals = 1,
                defaultValueWhenNull = latestMeasurement?.headCircumferenceCm ?: 46.0,
                onValueChange = { headCm = it },
                allowClear = true,
                accentColor = palette.accentViolet
            )

            Column(verticalArrangement = Arrangement.spacedBy(tvScale.dp(6f))) {
                Text(
                    text = "成长里程碑备注（可选点选或输入）",
                    color = palette.textSecondary,
                    fontSize = tvScale.sp(11.5f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tvScale.dp(6f)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tvScale.dp(10f)))
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(tvScale.dp(10f)))
                            .padding(horizontal = tvScale.dp(12f), vertical = tvScale.dp(8f))
                    ) {
                        if (note.isBlank()) {
                            Text(
                                text = "例如：会走路了、幼儿园体检...",
                                color = palette.textMuted,
                                fontSize = tvScale.sp(12f)
                            )
                        }
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it.take(40) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = tvScale.sp(12.5f)
                            ),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    quickNotes.forEach { q ->
                        TvChip(
                            label = q,
                            selected = note == q,
                            onClick = { note = q },
                            accentColor = accent
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = palette.danger,
                    fontSize = tvScale.sp(12f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TvActionButton(text = "取消", onClick = onDismiss)
                Spacer(Modifier.width(tvScale.dp(10f)))
                TvActionButton(
                    text = if (isEdit) "保存修改" else "保存并追加到曲线",
                    icon = Icons.Rounded.Check,
                    primary = true,
                    accentColor = accent,
                    onClick = {
                        if (heightCm == null && weightKg == null && headCm == null) {
                            errorMsg = "请至少填写身高、体重或头围中的一项数据"
                            return@TvActionButton
                        }
                        val entity = (initialMeasurement ?: MeasurementEntity(
                            profileId = profile.id,
                            measuredDate = measuredDateIso
                        )).copy(
                            measuredDate = measuredDateIso,
                            heightCm = heightCm,
                            weightKg = weightKg,
                            headCircumferenceCm = headCm,
                            note = note.trim()
                        )
                        onSave(entity, isEdit)
                    }
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGrowthPalette.current
    val tvScale = LocalTvScale.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = tvScale.dp(420f), max = tvScale.dp(520f))
                .clip(RoundedCornerShape(tvScale.dp(16f)))
                .background(palette.surface)
                .border(1.5.dp, palette.danger.copy(alpha = 0.6f), RoundedCornerShape(tvScale.dp(16f)))
                .padding(tvScale.dp(20f)),
            verticalArrangement = Arrangement.spacedBy(tvScale.dp(12f))
        ) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = tvScale.sp(17f),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                color = palette.textSecondary,
                fontSize = tvScale.sp(12.5f)
            )
            Spacer(Modifier.height(tvScale.dp(4f)))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TvActionButton(text = "取消", onClick = onDismiss)
                Spacer(Modifier.width(tvScale.dp(10f)))
                TvActionButton(
                    text = "确认删除",
                    icon = Icons.Rounded.Delete,
                    danger = true,
                    onClick = onConfirm
                )
            }
        }
    }
}
