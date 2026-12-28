package com.vonsy.growthwall.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vonsy.growthwall.data.db.MeasurementEntity
import com.vonsy.growthwall.data.db.ProfileEntity
import com.vonsy.growthwall.data.model.AgeRangePreset
import com.vonsy.growthwall.data.model.CurveDisplayMode
import com.vonsy.growthwall.data.model.EnrichedMeasurement
import com.vonsy.growthwall.data.model.GrowthEvaluation
import com.vonsy.growthwall.data.model.GrowthMetric
import com.vonsy.growthwall.data.model.GrowthStandardId
import com.vonsy.growthwall.data.model.ReferenceSeries
import com.vonsy.growthwall.data.model.TargetHeightRange
import com.vonsy.growthwall.data.repository.GrowthRepository
import com.vonsy.growthwall.domain.GrowthCalculator
import com.vonsy.growthwall.ui.theme.M3ThemeStyle
import com.vonsy.growthwall.ui.theme.TvSizeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainNavSection(val labelZh: String) {
    CHART("生长曲线"),
    RECORDS("测量记录"),
    STANDARDS("参考标准"),
    PROFILES("档案设置")
}

sealed interface ActiveDialog {
    data object None : ActiveDialog
    data object CreateProfile : ActiveDialog
    data class EditProfile(val profile: ProfileEntity) : ActiveDialog
    data class AddMeasurement(val profile: ProfileEntity) : ActiveDialog
    data class EditMeasurement(val profile: ProfileEntity, val measurement: MeasurementEntity) : ActiveDialog
    data class ConfirmDeleteProfile(val profile: ProfileEntity) : ActiveDialog
    data class ConfirmDeleteMeasurement(val measurement: MeasurementEntity) : ActiveDialog
}

data class GrowthUiState(
    val isLoading: Boolean = true,
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfile: ProfileEntity? = null,
    val rawMeasurements: List<MeasurementEntity> = emptyList(),
    val enrichedMeasurements: List<EnrichedMeasurement> = emptyList(),
    val selectedStandard: GrowthStandardId = GrowthStandardId.CHINA_NHC,
    val selectedMetric: GrowthMetric = GrowthMetric.HEIGHT,
    val displayMode: CurveDisplayMode = CurveDisplayMode.PERCENTILE,
    val ageRangePreset: AgeRangePreset = AgeRangePreset.AUTO,
    val primarySeries: ReferenceSeries? = null,
    val secondarySeries: ReferenceSeries? = null, // Alternate standard for quick comparison
    val latestPrimaryEval: GrowthEvaluation? = null,
    val latestAlternateEval: GrowthEvaluation? = null,
    val targetHeight: TargetHeightRange? = null,
    val focusedMeasurementId: Long? = null,
    val navSection: MainNavSection = MainNavSection.CHART,
    val activeDialog: ActiveDialog = ActiveDialog.None,
    val themeStyle: M3ThemeStyle = M3ThemeStyle.OCEAN_DARK,
    val tvSizeMode: TvSizeMode = TvSizeMode.STANDARD_65_75,
    val toastMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GrowthViewModel(
    private val repository: GrowthRepository,
    private val prefs: SharedPreferences
) : ViewModel() {

    private val _selectedProfileId = MutableStateFlow<Long?>(null)
    private val _selectedStandard = MutableStateFlow(
        if (prefs.getString("standard", GrowthStandardId.CHINA_NHC.code) == GrowthStandardId.WHO.code) {
            GrowthStandardId.WHO
        } else {
            GrowthStandardId.CHINA_NHC
        }
    )
    private val _selectedMetric = MutableStateFlow(GrowthMetric.HEIGHT)
    private val _displayMode = MutableStateFlow(CurveDisplayMode.PERCENTILE)
    private val _ageRangePreset = MutableStateFlow(AgeRangePreset.AUTO)
    private val _focusedMeasurementId = MutableStateFlow<Long?>(null)
    private val _navSection = MutableStateFlow(MainNavSection.CHART)
    private val _activeDialog = MutableStateFlow<ActiveDialog>(ActiveDialog.None)
    private val _themeStyle = MutableStateFlow(
        M3ThemeStyle.fromCode(
            code = prefs.getString("theme_style", null),
            legacyIsDark = prefs.getBoolean("is_dark", true)
        )
    )
    private val _tvSizeMode = MutableStateFlow(TvSizeMode.fromCode(prefs.getString("tv_size", null)))
    private val _toastMessage = MutableStateFlow<String?>(null)

    private val profilesFlow = repository.observeAllProfiles()

    private val activeProfileFlow = combine(profilesFlow, _selectedProfileId) { list, selId ->
        if (list.isEmpty()) null
        else list.firstOrNull { it.id == selId } ?: list.first()
    }

    private val rawMeasurementsFlow = activeProfileFlow.flatMapLatest { profile ->
        if (profile == null) flowOf(emptyList())
        else repository.observeMeasurements(profile.id)
    }

    private data class ChartControls(
        val standard: GrowthStandardId,
        val metric: GrowthMetric,
        val displayMode: CurveDisplayMode,
        val ageRange: AgeRangePreset,
        val focusedId: Long?
    )

    private data class ShellPrefs(
        val nav: MainNavSection,
        val dialog: ActiveDialog,
        val themeStyle: M3ThemeStyle,
        val sizeMode: TvSizeMode,
        val toast: String?
    )

    private val controlsFlow = combine(
        _selectedStandard,
        _selectedMetric,
        _displayMode,
        _ageRangePreset,
        _focusedMeasurementId
    ) { std, metric, mode, age, focusedId ->
        ChartControls(std, metric, mode, age, focusedId)
    }

    private val shellFlow = combine(
        _navSection,
        _activeDialog,
        _themeStyle,
        _tvSizeMode,
        _toastMessage
    ) { nav, dialog, themeStyle, sizeMode, toast ->
        ShellPrefs(nav, dialog, themeStyle, sizeMode, toast)
    }

    val uiState: StateFlow<GrowthUiState> = combine(
        profilesFlow,
        activeProfileFlow,
        rawMeasurementsFlow,
        controlsFlow,
        shellFlow
    ) { profiles, activeProfile, rawList, ctrl, shell ->
        val enriched = if (activeProfile != null) {
            repository.enrichMeasurements(activeProfile, rawList, ctrl.standard)
        } else {
            emptyList()
        }

        val primarySeries = activeProfile?.let {
            repository.getReferenceSeries(ctrl.standard, ctrl.metric, it.gender)
        }
        val altStandard = ctrl.standard.toggle()
        val secondarySeries = activeProfile?.let {
            repository.getReferenceSeries(altStandard, ctrl.metric, it.gender)
        }

        val metricPoints = enriched.filter { it.valueFor(ctrl.metric) != null }
        val focusedItem = metricPoints.firstOrNull { it.id == ctrl.focusedId } ?: metricPoints.lastOrNull()

        val latestPrimaryEval = focusedItem?.evaluationFor(ctrl.metric)
        val latestAltEval = if (focusedItem != null && secondarySeries != null) {
            focusedItem.valueFor(ctrl.metric)?.let { v ->
                GrowthCalculator.evaluateMeasurement(focusedItem.ageMonths, v, secondarySeries)
            }
        } else null

        val targetHeight = activeProfile?.let {
            GrowthCalculator.calculateTargetHeight(it.gender, it.fatherHeightCm, it.motherHeightCm)
        }

        GrowthUiState(
            isLoading = false,
            profiles = profiles,
            activeProfile = activeProfile,
            rawMeasurements = rawList,
            enrichedMeasurements = enriched,
            selectedStandard = ctrl.standard,
            selectedMetric = ctrl.metric,
            displayMode = ctrl.displayMode,
            ageRangePreset = ctrl.ageRange,
            primarySeries = primarySeries,
            secondarySeries = secondarySeries,
            latestPrimaryEval = latestPrimaryEval,
            latestAlternateEval = latestAltEval,
            targetHeight = targetHeight,
            focusedMeasurementId = focusedItem?.id,
            navSection = shell.nav,
            activeDialog = shell.dialog,
            themeStyle = shell.themeStyle,
            tvSizeMode = shell.sizeMode,
            toastMessage = shell.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GrowthUiState()
    )

    fun selectProfile(profileId: Long) {
        _selectedProfileId.value = profileId
        _focusedMeasurementId.value = null
    }

    fun selectStandard(standardId: GrowthStandardId) {
        _selectedStandard.value = standardId
        prefs.edit().putString("standard", standardId.code).apply()
    }

    fun selectMetric(metric: GrowthMetric) {
        _selectedMetric.value = metric
        _focusedMeasurementId.value = null
    }

    fun selectDisplayMode(mode: CurveDisplayMode) {
        _displayMode.value = mode
    }

    fun selectAgeRange(preset: AgeRangePreset) {
        _ageRangePreset.value = preset
    }

    fun selectNavSection(section: MainNavSection) {
        _navSection.value = section
    }

    fun focusMeasurement(id: Long?) {
        _focusedMeasurementId.value = id
    }

    fun stepFocusedMeasurement(direction: Int) {
        val state = uiState.value
        val metricPoints = state.enrichedMeasurements.filter { it.valueFor(state.selectedMetric) != null }
        if (metricPoints.isEmpty()) return
        val currentIdx = metricPoints.indexOfFirst { it.id == state.focusedMeasurementId }
            .let { if (it < 0) metricPoints.lastIndex else it }
        val nextIdx = (currentIdx + direction).coerceIn(0, metricPoints.lastIndex)
        _focusedMeasurementId.value = metricPoints[nextIdx].id
    }

    fun selectThemeStyle(style: M3ThemeStyle) {
        _themeStyle.value = style
        prefs.edit()
            .putString("theme_style", style.code)
            .putBoolean("is_dark", style.isDark)
            .apply()
        showToast("已切换并保存主题：${style.labelZh} (${style.subtitleZh})")
    }

    fun cycleThemeStyle() {
        selectThemeStyle(_themeStyle.value.next())
    }

    fun setTvSizeMode(mode: TvSizeMode) {
        _tvSizeMode.value = mode
        prefs.edit().putString("tv_size", mode.code).apply()
    }

    fun openDialog(dialog: ActiveDialog) {
        _activeDialog.value = dialog
    }

    fun dismissDialog() {
        _activeDialog.value = ActiveDialog.None
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun saveProfile(profile: ProfileEntity, isEdit: Boolean) {
        viewModelScope.launch {
            if (isEdit) {
                repository.updateProfile(profile)
                showToast("已更新 ${profile.name} 的档案")
            } else {
                val newId = repository.createProfile(profile, autoInsertBirthMeasurement = true)
                _selectedProfileId.value = newId
                _navSection.value = MainNavSection.CHART
                showToast("已创建 ${profile.name} 的成长档案")
            }
            _activeDialog.value = ActiveDialog.None
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            if (_selectedProfileId.value == profile.id) {
                _selectedProfileId.value = null
            }
            _activeDialog.value = ActiveDialog.None
            showToast("已删除档案：${profile.name}")
        }
    }

    fun saveMeasurement(measurement: MeasurementEntity, isEdit: Boolean) {
        viewModelScope.launch {
            if (isEdit) {
                repository.updateMeasurement(measurement)
                _focusedMeasurementId.value = measurement.id
                showToast("已更新测量记录 (${measurement.measuredDate})")
            } else {
                val id = repository.addMeasurement(measurement)
                _focusedMeasurementId.value = id
                showToast("已追加测量记录 (${measurement.measuredDate})")
            }
            _activeDialog.value = ActiveDialog.None
        }
    }

    fun deleteMeasurement(measurement: MeasurementEntity) {
        viewModelScope.launch {
            repository.deleteMeasurement(measurement.id)
            if (_focusedMeasurementId.value == measurement.id) {
                _focusedMeasurementId.value = null
            }
            _activeDialog.value = ActiveDialog.None
            showToast("已删除 ${measurement.measuredDate} 的记录")
        }
    }

    fun loadDemoFamily() {
        viewModelScope.launch {
            val firstId = repository.seedDemoFamily()
            _selectedProfileId.value = firstId
            _navSection.value = MainNavSection.CHART
            showToast("已载入示例家庭数据（乐乐 & 朵朵）")
        }
    }

    fun exportBackupToAppFiles(context: Context) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                val dir = context.getExternalFilesDir(null) ?: context.filesDir
                val file = java.io.File(dir, "growthwall_backup_${java.time.LocalDate.now()}.json")
                file.writeText(json, Charsets.UTF_8)
                file.absolutePath
            }.onSuccess { path ->
                showToast("已导出本地备份：$path")
            }.onFailure { err ->
                showToast("导出失败：${err.message}")
            }
        }
    }

    fun getStandardDataset(standardId: GrowthStandardId) = repository.getStandardDataset(standardId)

    class Factory(
        private val repository: GrowthRepository,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val prefs = context.getSharedPreferences("growthwall_prefs", Context.MODE_PRIVATE)
            return GrowthViewModel(repository, prefs) as T
        }
    }
}
