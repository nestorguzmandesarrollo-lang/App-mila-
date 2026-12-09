package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.model.AppDestination
import com.example.model.ChurchData
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChurchUiState(
  val currentDestination: AppDestination = AppDestination.INICIO,
  val selectedFilter: ScheduleFilter = ScheduleFilter.ALL,
  val expandedScheduleId: String? = null,
  val todayDayOfWeek: Int = ChurchData.todayCalendarDay(),
  val todaySchedule: ScheduleItem = ChurchData.todaySchedule(),
  val allSchedules: List<ScheduleItem> = ChurchData.weeklySchedule,
) {
  val filteredSchedules: List<ScheduleItem>
    get() =
      when (selectedFilter) {
        ScheduleFilter.ALL -> allSchedules
        ScheduleFilter.WEEKDAYS ->
          allSchedules.filter {
            it.dayOfWeekCalendar in
              listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY)
          }
        ScheduleFilter.WEEKEND ->
          allSchedules.filter {
            it.dayOfWeekCalendar in
              listOf(Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
          }
      }
}

class ChurchViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(ChurchUiState())
  val uiState: StateFlow<ChurchUiState> = _uiState.asStateFlow()

  fun selectDestination(destination: AppDestination) {
    _uiState.update { it.copy(currentDestination = destination) }
  }

  fun selectScheduleFilter(filter: ScheduleFilter) {
    _uiState.update { it.copy(selectedFilter = filter) }
  }

  fun toggleScheduleExpanded(scheduleId: String) {
    _uiState.update { state ->
      val nextId = if (state.expandedScheduleId == scheduleId) null else scheduleId
      state.copy(expandedScheduleId = nextId)
    }
  }
}
