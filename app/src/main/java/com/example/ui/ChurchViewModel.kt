package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.authStateFlow
import com.example.data.ChurchContentRepository
import com.example.data.ComunicadoRepository
import com.example.data.DiscipuladoRepository
import com.example.model.AppDestination
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.ComunicadoUi
import com.example.model.DailyReflection
import com.example.model.DailyReflectionCatalog
import com.example.model.DiscipuladoUi
import com.example.model.FeaturedEventConfig
import com.example.model.LocationConfig
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChurchUiState(
  val currentDestination: AppDestination = AppDestination.INICIO,
  val selectedFilter: ScheduleFilter = ScheduleFilter.ALL,
  val expandedScheduleId: String? = null,
  val todayDayOfWeek: Int = ChurchData.todayCalendarDay(),
  val contentConfig: ChurchContentConfig = ChurchContentConfig(),
  val comunicado: ComunicadoUi = ComunicadoUi(),
  val discipulado: DiscipuladoUi = DiscipuladoUi(),
  val isSignedInWithGoogle: Boolean = false,
  val currentUserEmail: String? = null,
  val isCloudSyncActive: Boolean = false,
  val cloudSyncError: String? = null,
  val isDiscipuladoCloudSyncActive: Boolean = false,
  val discipuladoSyncError: String? = null,
  val isPublishingComunicado: Boolean = false,
  val isPublishingDiscipulado: Boolean = false,
  val isPinDialogVisible: Boolean = false,
  val pinError: String? = null,
  val isAdminPanelOpen: Boolean = false,
  val isPlanSalvacionOpen: Boolean = false,
  val isCasasDePazOpen: Boolean = false,
  val isSemilleroOpen: Boolean = false,
  val isAvisosOpen: Boolean = false,
  val isEstadoAnimoOpen: Boolean = false,
  val isReflexionDelDiaOpen: Boolean = false,
  val isDiscipuladoSemanalOpen: Boolean = false,
) {
  val todayReflection: DailyReflection
    get() = DailyReflectionCatalog.reflectionForOffset(0)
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

private sealed interface ComunicadoSyncEvent {
  data class Synced(val comunicado: ComunicadoUi?) : ComunicadoSyncEvent
  data class Error(val message: String) : ComunicadoSyncEvent
}

private sealed interface DiscipuladoSyncEvent {
  data class Synced(val discipulado: DiscipuladoUi?) : DiscipuladoSyncEvent
  data class Error(val message: String) : DiscipuladoSyncEvent
}

class ChurchViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ChurchContentRepository(application.applicationContext)
  private val comunicadoRepository = ComunicadoRepository(application.applicationContext)
  private val discipuladoRepository = DiscipuladoRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(ChurchUiState())
  val uiState: StateFlow<ChurchUiState> = _uiState.asStateFlow()

  private var authObserverJob: Job? = null

  init {
    viewModelScope.launch {
      repository.contentFlow.collect { savedConfig ->
        _uiState.update { it.copy(contentConfig = savedConfig) }
      }
    }
    observeAuthAndComunicado()
  }

  private fun observeAuthAndComunicado() {
    authObserverJob?.cancel()
    authObserverJob =
      viewModelScope.launch {
        launch {
          comunicadoRepository.observeLocalComunicado().collect { local ->
            _uiState.update { state ->
              if (!state.isCloudSyncActive || !state.comunicado.isFromCloud) {
                state.copy(comunicado = local)
              } else {
                state
              }
            }
          }
        }

        launch {
          discipuladoRepository.observeLocalDiscipulado().collect { local ->
            _uiState.update { state ->
              if (!state.isDiscipuladoCloudSyncActive || !state.discipulado.isFromCloud) {
                state.copy(discipulado = local)
              } else {
                state
              }
            }
          }
        }

        val firebaseAuth =
          runCatching {
            val app = getApplication<Application>()
            if (FirebaseApp.getApps(app).isEmpty()) {
              FirebaseApp.initializeApp(app)
            }
            if (FirebaseApp.getApps(app).isNotEmpty()) Firebase.auth else null
          }.getOrNull() ?: return@launch

        launch {
          firebaseAuth
            .authStateFlow()
            .distinctUntilChanged { old, new -> old?.uid == new?.uid && old?.email == new?.email }
            .collectLatest { user ->
              _uiState.update {
                it.copy(
                  isSignedInWithGoogle = user != null,
                  currentUserEmail = user?.email,
                  cloudSyncError = null,
                  discipuladoSyncError = null,
                )
              }
              if (user == null) {
                _uiState.update {
                  it.copy(
                    isCloudSyncActive = false,
                    isDiscipuladoCloudSyncActive = false,
                  )
                }
              } else {
                launch {
                  comunicadoRepository
                    .observeCloudComunicado()
                    .map<ComunicadoUi?, ComunicadoSyncEvent> { cloud ->
                      ComunicadoSyncEvent.Synced(cloud)
                    }
                    .catch { error ->
                      val firestoreError =
                        generateSequence(error) { it.cause }
                          .filterIsInstance<FirebaseFirestoreException>()
                          .firstOrNull()
                      if (firestoreError == null && error is CancellationException) throw error
                      val rootError = firestoreError ?: error
                      emit(
                        ComunicadoSyncEvent.Error(
                          rootError.localizedMessage ?: "No se pudo sincronizar con la nube"
                        )
                      )
                    }
                    .collect { event ->
                      when (event) {
                        is ComunicadoSyncEvent.Synced -> {
                          _uiState.update { state ->
                            state.copy(
                              comunicado = event.comunicado ?: state.comunicado,
                              isCloudSyncActive = true,
                              cloudSyncError = null,
                            )
                          }
                        }
                        is ComunicadoSyncEvent.Error -> {
                          _uiState.update { state ->
                            state.copy(
                              isCloudSyncActive = false,
                              cloudSyncError = event.message,
                            )
                          }
                        }
                      }
                    }
                }

                launch {
                  discipuladoRepository
                    .observeCloudDiscipulado()
                    .map<DiscipuladoUi?, DiscipuladoSyncEvent> { cloud ->
                      DiscipuladoSyncEvent.Synced(cloud)
                    }
                    .catch { error ->
                      val firestoreError =
                        generateSequence(error) { it.cause }
                          .filterIsInstance<FirebaseFirestoreException>()
                          .firstOrNull()
                      if (firestoreError == null && error is CancellationException) throw error
                      val rootError = firestoreError ?: error
                      emit(
                        DiscipuladoSyncEvent.Error(
                          rootError.localizedMessage ?: "No se pudo sincronizar con la nube"
                        )
                      )
                    }
                    .collect { event ->
                      when (event) {
                        is DiscipuladoSyncEvent.Synced -> {
                          _uiState.update { state ->
                            state.copy(
                              discipulado = event.discipulado ?: state.discipulado,
                              isDiscipuladoCloudSyncActive = true,
                              discipuladoSyncError = null,
                            )
                          }
                        }
                        is DiscipuladoSyncEvent.Error -> {
                          _uiState.update { state ->
                            state.copy(
                              isDiscipuladoCloudSyncActive = false,
                              discipuladoSyncError = event.message,
                            )
                          }
                        }
                      }
                    }
                }
              }
            }
        }
      }
  }

  fun refreshAuthState() {
    val user =
      runCatching {
        val app = getApplication<Application>()
        if (FirebaseApp.getApps(app).isNotEmpty()) Firebase.auth.currentUser else null
      }.getOrNull()
    _uiState.update {
      it.copy(
        isSignedInWithGoogle = user != null,
        currentUserEmail = user?.email,
      )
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

  fun openSemillero() {
    _uiState.update { it.copy(isSemilleroOpen = true) }
  }

  fun closeSemillero() {
    _uiState.update { it.copy(isSemilleroOpen = false) }
  }

  fun openAvisos() {
    _uiState.update { it.copy(isAvisosOpen = true) }
  }

  fun closeAvisos() {
    _uiState.update { it.copy(isAvisosOpen = false) }
  }

  fun openEstadoAnimo() {
    _uiState.update { it.copy(isEstadoAnimoOpen = true) }
  }

  fun closeEstadoAnimo() {
    _uiState.update { it.copy(isEstadoAnimoOpen = false) }
  }

  fun openReflexionDelDia() {
    _uiState.update { it.copy(isReflexionDelDiaOpen = true) }
  }

  fun closeReflexionDelDia() {
    _uiState.update { it.copy(isReflexionDelDiaOpen = false) }
  }

  fun openDiscipuladoSemanal() {
    _uiState.update { it.copy(isDiscipuladoSemanalOpen = true) }
  }

  fun closeDiscipuladoSemanal() {
    _uiState.update { it.copy(isDiscipuladoSemanalOpen = false) }
  }

  fun publishDiscipulado(
    titulo: String,
    contenido: String,
    autorNombre: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    if (_uiState.value.isPublishingDiscipulado) return
    viewModelScope.launch {
      _uiState.update { it.copy(isPublishingDiscipulado = true) }
      val result =
        discipuladoRepository.publishDiscipulado(
          titulo = titulo,
          contenido = contenido,
          autorNombre = autorNombre,
        )
      result.fold(
        onSuccess = { published ->
          _uiState.update {
            it.copy(
              isPublishingDiscipulado = false,
              discipulado = published,
              isDiscipuladoCloudSyncActive = true,
              discipuladoSyncError = null,
            )
          }
          onSuccess()
        },
        onFailure = { err ->
          _uiState.update { it.copy(isPublishingDiscipulado = false) }
          val message =
            when {
              err is FirebaseFirestoreException &&
                err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Tu cuenta actual de Google no tiene permisos de administrador en Firestore."
              else -> err.localizedMessage ?: "No se pudo guardar el discipulado semanal."
            }
          onError(message)
        },
      )
    }
  }

  fun publishComunicado(
    titulo: String,
    contenido: String,
    autorNombre: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    if (_uiState.value.isPublishingComunicado) return
    viewModelScope.launch {
      _uiState.update { it.copy(isPublishingComunicado = true) }
      val result =
        comunicadoRepository.publishComunicado(
          titulo = titulo,
          contenido = contenido,
          autorNombre = autorNombre,
        )
      result.fold(
        onSuccess = { published ->
          _uiState.update {
            it.copy(
              isPublishingComunicado = false,
              comunicado = published,
              isCloudSyncActive = true,
              cloudSyncError = null,
            )
          }
          onSuccess()
        },
        onFailure = { err ->
          _uiState.update { it.copy(isPublishingComunicado = false) }
          val message =
            when {
              err is FirebaseFirestoreException &&
                err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Tu cuenta actual de Google no tiene permisos de administrador en Firestore."
              else -> err.localizedMessage ?: "No se pudo publicar el comunicado."
            }
          onError(message)
        },
      )
    }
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
