package com.jian.nemo.feature.statistics.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.domain.model.LearningStats
import com.jian.nemo.core.domain.model.StudyRecord
import com.jian.nemo.core.domain.repository.StudyRecordRepository
import com.jian.nemo.core.domain.usecase.statistics.GetLearningStatsUseCase
import com.jian.nemo.core.domain.usecase.statistics.GetReviewForecastUseCase
import com.jian.nemo.core.domain.usecase.statistics.GetHeatmapDataUseCase
import com.jian.nemo.core.domain.usecase.statistics.HeatmapDay
import com.jian.nemo.core.domain.model.ReviewForecast
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class LearningCalendarViewModel @Inject constructor(
    private val getLearningStatsUseCase: GetLearningStatsUseCase,
    private val getReviewForecastUseCase: GetReviewForecastUseCase,
    private val getHeatmapDataUseCase: GetHeatmapDataUseCase,
    private val studyRecordRepository: StudyRecordRepository,
    private val settingsRepository: com.jian.nemo.core.domain.repository.SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearningCalendarUiState())
    val uiState: StateFlow<LearningCalendarUiState> = _uiState.asStateFlow()

    private val _selectedDate = MutableStateFlow(epochDayToZeroTimeDate(DateTimeUtils.getLearningDay(4)))
    private var lastLogicalTodayEpoch: Long? = null

    init {
        loadInitialData()
        observeSelectedDate()
    }

    private fun epochDayToZeroTimeDate(epochDay: Long): Date {
        val localDate = java.time.LocalDate.ofEpochDay(epochDay)
        return Calendar.getInstance().apply {
            set(localDate.year, localDate.monthValue - 1, localDate.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    private fun dateToEpochDay(date: Date): Long {
        val cal = Calendar.getInstance().apply { time = date }
        return java.time.LocalDate.of(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        ).toEpochDay()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadInitialData() {
        viewModelScope.launch {
            getLearningStatsUseCase()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { stats ->
                    _uiState.update { it.copy(todayStats = stats) }
                }
        }

        viewModelScope.launch {
            getReviewForecastUseCase()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { forecastList ->
                    val forecastMap = forecastList.associateBy { it.date }
                    _uiState.update { it.copy(weekForecast = forecastMap) }
                }
        }

        viewModelScope.launch {
            getHeatmapDataUseCase()
                .collect { data ->
                    _uiState.update { it.copy(heatmapData = data) }
                }
        }

        viewModelScope.launch {
            settingsRepository.learningDayResetHourFlow
                .map { resetHour -> DateTimeUtils.getLearningDay(resetHour) }
                .distinctUntilChanged()
                .onEach { today ->
                    val prevToday = lastLogicalTodayEpoch
                    lastLogicalTodayEpoch = today
                    _uiState.update { it.copy(todayEpochDay = today) }
                    if (prevToday == null || dateToEpochDay(_selectedDate.value) == prevToday) {
                        _selectedDate.value = epochDayToZeroTimeDate(today)
                    }
                }
                .flatMapLatest { today ->
                    val startDay = today - 90
                    studyRecordRepository.getRecordsBetween(startDay, today)
                }
                .collect { records ->
                    val map = records.associateBy { it.date }
                    _uiState.update { state ->
                        state.copy(recordsMap = state.recordsMap + map)
                    }
                }
        }
    }

    /**
     * 确保指定月份的记录已加载
     */
    fun loadMonthRecords(startEpoch: Long, endEpoch: Long) {
        viewModelScope.launch {
            studyRecordRepository.getRecordsBetween(startEpoch, endEpoch).collect { records ->
                val map = records.associateBy { it.date }
                _uiState.update { state ->
                    state.copy(recordsMap = state.recordsMap + map)
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSelectedDate() {
        viewModelScope.launch {
            combine(_selectedDate, settingsRepository.learningDayResetHourFlow) { date, resetHour ->
                dateToEpochDay(date) to DateTimeUtils.getLearningDay(resetHour)
            }
                .distinctUntilChanged()
                .flatMapLatest { (epochDay, todayEpochDay) ->
                    if (epochDay < todayEpochDay) {
                        studyRecordRepository.getRecordByDate(epochDay)
                    } else {
                        flowOf(null)
                    }
                }
                .collect { record ->
                    _uiState.update { it.copy(selectedDateRecord = record) }
                }
        }

        viewModelScope.launch {
            _selectedDate.collect { date ->
                _uiState.update { it.copy(selectedDate = date) }
            }
        }
    }

    fun onDateSelected(date: Date) {
        _selectedDate.value = getDateWithZeroTime(date)
    }

    private fun getDateWithZeroTime(date: Date): Date {
        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.time
    }
}

data class LearningCalendarUiState(
    val isLoading: Boolean = false,
    val selectedDate: Date = Date(),
    val todayStats: LearningStats? = null,
    val weekForecast: Map<Long, ReviewForecast> = emptyMap(),
    val heatmapData: List<HeatmapDay> = emptyList(),
    val recordsMap: Map<Long, StudyRecord> = emptyMap(),
    val selectedDateRecord: StudyRecord? = null,
    val todayEpochDay: Long = DateTimeUtils.getLearningDay(4),
    val error: String? = null
)
