package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChurchContentRepository
import com.example.model.AppDestination
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.FeaturedEventConfig
import com.example.model.LocationConfig
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChurchUiState(
  val currentDestination: AppDestination = AppDestination.INICIO,
  val selectedFilter: ScheduleFilter = ScheduleFilter.ALL,
  val expandedScheduleId: String? = null,
  val todayDayOfWeek: Int = ChurchData.todayCalendarDay(),
  val contentConfig: ChurchContentConfig = ChurchContentConfig(),
  val isPinDialogVisible: Boolean = false,
  val pinError: String? = null,
  val isAdminPanelOpen: Boolean = false,
  val isPlanSalvacionOpen: Boolean = false,
  val isCasasDePazOpen: Boolean = false,
) {
  val allSchedules: List<ScheduleItem>
    get() = contentConfig.weeklySchedule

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

  /**
   * Evento mostrado en la tarjeta roja destacada de Inicio.
   * Si el administrador configuró un evento personalizado, se muestra ese;
   * de lo contrario, se calcula automáticamente el evento del día actual.
   */
  val activeFeaturedDisplay: FeaturedEventDisplay
    get() {
      val custom = contentConfig.featuredEvent
      if (!custom.useAutoTodaySchedule && custom.title.isNotBlank()) {
        return FeaturedEventDisplay(
          badgeText = "HOY • ${custom.dayLabel.ifBlank { "DESTACADO" }.uppercase()}",
          timeText = custom.timeLabel,
          title = custom.title,
          subtitleAndLocation = custom.subtitleAndLocation,
        )
      }
      val today = ChurchData.todayScheduleFrom(allSchedules)
      return FeaturedEventDisplay(
        badgeText = "HOY • ${today.dayName.uppercase()}",
        timeText = today.times.joinToString(" / "),
        title = today.title,
        subtitleAndLocation = "${today.subtitle} • Ubicación: ${today.location}",
      )
    }
}

data class FeaturedEventDisplay(
  val badgeText: String,
  val timeText: String,
  val title: String,
  val subtitleAndLocation: String,
)

class ChurchViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ChurchContentRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(ChurchUiState())
  val uiState: StateFlow<ChurchUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      repository.contentFlow.collect { savedConfig ->
        _uiState.update { it.copy(contentConfig = savedConfig) }
      }
    }
  }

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

  fun openAdminPinDialog() {
    _uiState.update { it.copy(isPinDialogVisible = true, pinError = null) }
  }

  fun dismissAdminPinDialog() {
    _uiState.update { it.copy(isPinDialogVisible = false, pinError = null) }
  }

  fun verifyAdminPin(pin: String) {
    if (pin.trim() == ChurchData.ADMIN_DEFAULT_PIN) {
      _uiState.update {
        it.copy(isPinDialogVisible = false, pinError = null, isAdminPanelOpen = true)
      }
    } else {
      _uiState.update { it.copy(pinError = "Clave incorrecta. Intenta nuevamente.") }
    }
  }

  fun closeAdminPanel() {
    _uiState.update { it.copy(isAdminPanelOpen = false) }
  }

  fun openPlanSalvacion() {
    _uiState.update { it.copy(isPlanSalvacionOpen = true) }
  }

  fun closePlanSalvacion() {
    _uiState.update { it.copy(isPlanSalvacionOpen = false) }
  }

  fun openCasasDePaz() {
    _uiState.update { it.copy(isCasasDePazOpen = true) }
  }

  fun closeCasasDePaz() {
    _uiState.update { it.copy(isCasasDePazOpen = false) }
  }

  fun saveAdminChanges(
    featuredEvent: FeaturedEventConfig,
    schedules: List<ScheduleItem>,
    location: LocationConfig,
    onCompleted: () -> Unit,
  ) {
    val updated =
      ChurchContentConfig(
        featuredEvent = featuredEvent,
        weeklySchedule = schedules,
        location = location,
      )
    viewModelScope.launch {
      repository.saveContent(updated)
      _uiState.update { it.copy(contentConfig = updated, isAdminPanelOpen = false) }
      onCompleted()
    }
  }

  fun resetDefaultContent(onCompleted: () -> Unit) {
    viewModelScope.launch {
      repository.resetDefaults()
      onCompleted()
    }
  }
}
