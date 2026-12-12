package com.jian.nemo.feature.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.usecase.statistics.HeatmapDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityHeatmapUiState(
    val heatmapData: List<HeatmapDay> = emptyList(),
    val panoramaData: MemoryPanoramaData = MemoryPanoramaData(),
    val streak: Int = 0,
    val longestStreak: Int = 0,
    val totalActiveDays: Int = 0,
    val bestDayCount: Int = 0,
    val bestDayDate: Long = 0,
    val dailyAverage: Int = 0,
    val todayCount: Int = 0,
    val isLoading: Boolean = true,
    val settingIconStyle: SettingIconStyle = SettingIconStyle.VIBRANT_SOLID
)

data class MemoryPanoramaData(
    val totalCount: Int = 0,
    val buckets: List<PanoramaBucket> = emptyList()
)

data class PanoramaBucket(
    val id: String,
    val label: String,
    val count: Int,
    val ratio: Float,
    val color: String
)

@HiltViewModel
class ActivityHeatmapViewModel @Inject constructor(
    private val preloadCache: StatisticsPreloadCache,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<ActivityHeatmapUiState> = _uiState.asStateFlow()

    init {
        preloadCache.ensureHeatmapStarted()
        observeHeatmapSnapshot()
        observeSettings()
    }

    private fun buildInitialState(): ActivityHeatmapUiState {
        val cached = preloadCache.heatmapState.value
        val style = preloadCache.settingIconStyleState.value
        return if (cached != null) {
            ActivityHeatmapUiState(
                heatmapData = cached.heatmapData,
                panoramaData = cached.panoramaData,
                streak = cached.streak,
                longestStreak = cached.longestStreak,
                totalActiveDays = cached.totalActiveDays,
                bestDayCount = cached.bestDayCount,
                bestDayDate = cached.bestDayDate,
                dailyAverage = cached.dailyAverage,
                todayCount = cached.todayCount,
                isLoading = false,
                settingIconStyle = style
            )
        } else {
            ActivityHeatmapUiState(settingIconStyle = style)
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingIconStyleFlow.collect { style ->
                _uiState.update { it.copy(settingIconStyle = style) }
            }
        }
    }

    private fun observeHeatmapSnapshot() {
        viewModelScope.launch {
            preloadCache.heatmapState
                .filterNotNull()
                .collect { snapshot ->
                    _uiState.update {
                        it.copy(
                            heatmapData = snapshot.heatmapData,
                            panoramaData = snapshot.panoramaData,
                            streak = snapshot.streak,
                            longestStreak = snapshot.longestStreak,
                            totalActiveDays = snapshot.totalActiveDays,
                            bestDayCount = snapshot.bestDayCount,
                            bestDayDate = snapshot.bestDayDate,
                            dailyAverage = snapshot.dailyAverage,
                            todayCount = snapshot.todayCount,
                            isLoading = false
                        )
                    }
                }
        }
    }
}
