package com.example.bible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReadingPlanUiState(
  val selectedDuration: ReadingPlanDuration = ReadingPlanDuration.ONE_YEAR,
  val selectedFilter: ReadingPlanFilter = ReadingPlanFilter.ALL,
  val selectedMonthFilter: Int? = null,
  val completedOneYearDays: Set<Int> = emptySet(),
  val completedSixMonthsDays: Set<Int> = emptySet(),
  val oneYearDays: List<ReadingPlanDay> = ReadingPlanCatalog.planFor(ReadingPlanDuration.ONE_YEAR),
  val sixMonthsDays: List<ReadingPlanDay> = ReadingPlanCatalog.planFor(ReadingPlanDuration.SIX_MONTHS),
) {
  val activeDays: List<ReadingPlanDay>
    get() =
      when (selectedDuration) {
        ReadingPlanDuration.ONE_YEAR -> oneYearDays
        ReadingPlanDuration.SIX_MONTHS -> sixMonthsDays
      }

  val activeCompletedDays: Set<Int>
    get() =
      when (selectedDuration) {
        ReadingPlanDuration.ONE_YEAR -> completedOneYearDays
        ReadingPlanDuration.SIX_MONTHS -> completedSixMonthsDays
      }

  val completedCount: Int
    get() = activeCompletedDays.size

  val totalDays: Int
    get() = selectedDuration.totalDays

  val progressFraction: Float
    get() = if (totalDays <= 0) 0f else completedCount.toFloat() / totalDays.toFloat()

  val progressPercent: Int
    get() = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

  val visibleDays: List<ReadingPlanDay>
    get() {
      val completedSet = activeCompletedDays
      return activeDays.filter { day ->
        val matchesMonth = selectedMonthFilter == null || day.monthIndex == selectedMonthFilter
        if (!matchesMonth) return@filter false
        val isDone = day.dayNumber in completedSet
        when (selectedFilter) {
          ReadingPlanFilter.ALL -> true
          ReadingPlanFilter.PENDING -> !isDone
          ReadingPlanFilter.COMPLETED -> isDone
        }
      }
    }
}

class ReadingPlanViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ReadingPlanRepository(application.applicationContext)
  private val _uiState = MutableStateFlow(ReadingPlanUiState())
  val uiState: StateFlow<ReadingPlanUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      repository.storedStateFlow.collect { stored ->
        _uiState.update { current ->
          val sanitizedMonth =
            current.selectedMonthFilter?.takeIf { it in 1..stored.selectedDuration.monthCount }
          current.copy(
            selectedDuration = stored.selectedDuration,
            selectedMonthFilter = sanitizedMonth,
            completedOneYearDays = stored.completedOneYearDays,
            completedSixMonthsDays = stored.completedSixMonthsDays,
          )
        }
      }
    }
  }

  fun selectDuration(duration: ReadingPlanDuration) {
    if (_uiState.value.selectedDuration == duration) return
    _uiState.update {
      it.copy(
        selectedDuration = duration,
        selectedMonthFilter = null,
      )
    }
    viewModelScope.launch {
      repository.saveSelectedDuration(duration)
    }
  }

  fun selectFilter(filter: ReadingPlanFilter) {
    _uiState.update { it.copy(selectedFilter = filter) }
  }

  fun selectMonthFilter(monthIndex: Int?) {
    _uiState.update { current ->
      val nextMonth =
        if (monthIndex == null || monthIndex == current.selectedMonthFilter) null
        else monthIndex.coerceIn(1, current.selectedDuration.monthCount)
      current.copy(selectedMonthFilter = nextMonth)
    }
  }

  fun toggleDayCompleted(dayNumber: Int) {
    val current = _uiState.value
    val duration = current.selectedDuration
    if (dayNumber !in 1..duration.totalDays) return

    val activeSet = current.activeCompletedDays
    val nextCompleted = dayNumber !in activeSet
    val updatedSet =
      if (nextCompleted) activeSet + dayNumber else activeSet - dayNumber

    _uiState.update { state ->
      when (duration) {
        ReadingPlanDuration.ONE_YEAR -> state.copy(completedOneYearDays = updatedSet)
        ReadingPlanDuration.SIX_MONTHS -> state.copy(completedSixMonthsDays = updatedSet)
      }
    }

    viewModelScope.launch {
      repository.setDayCompleted(
        duration = duration,
        dayNumber = dayNumber,
        completed = nextCompleted,
      )
    }
  }

  fun resetActivePlanProgress() {
    val duration = _uiState.value.selectedDuration
    _uiState.update { state ->
      when (duration) {
        ReadingPlanDuration.ONE_YEAR -> state.copy(completedOneYearDays = emptySet())
        ReadingPlanDuration.SIX_MONTHS -> state.copy(completedSixMonthsDays = emptySet())
      }
    }
    viewModelScope.launch {
      repository.resetPlan(duration)
    }
  }
}
