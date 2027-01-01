package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.auth.authStateFlow
import com.example.data.AppUpdateRepository
import com.example.data.ChurchContentRepository
import com.example.data.ComunicadoRepository
import com.example.data.DiscipuladoRepository
import com.example.data.EventRepository
import com.example.data.PastoralChatRepository
import com.example.data.SermonRepository
import com.example.data.UpdateCheckResult
import com.example.model.AdminConfigData
import com.example.model.AdminSessionState
import com.example.model.AppDestination
import com.example.model.AppReleaseInfo
import com.example.model.AppUpdateDialogState
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.ChurchEventItem
import com.example.model.ComunicadoUi
import com.example.model.DailyReflection
import com.example.model.DailyReflectionCatalog
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.FeaturedEventConfig
import com.example.model.GitHubReleaseParser
import com.example.model.LocationConfig
import com.example.model.ManualUpdateStatus
import com.example.model.OfrendasConfig
import com.example.model.PastoralChatIdentity
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
import com.example.model.PrayerRequestItem
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import com.example.model.SermonItem
import com.example.model.TriviaCategory
import com.example.notifications.DailyReflectionNotificationPrefs
import com.example.notifications.DailyReflectionNotificationStore
import com.example.notifications.EventNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
  val isDarkMode: Boolean = false,
  val globalFontScale: Float = ChurchContentRepository.DEFAULT_FONT_SCALE,
  val comunicado: ComunicadoUi = ComunicadoUi(),
  val discipulados: List<DiscipuladoItem> = emptyList(),
  val isSignedInWithGoogle: Boolean = false,
  val currentUserEmail: String? = null,
  val isCloudSyncActive: Boolean = false,
  val cloudSyncError: String? = null,
  val isDiscipuladoCloudSyncActive: Boolean = false,
  val discipuladoSyncError: String? = null,
  val isPublishingComunicado: Boolean = false,
  val isMutatingDiscipulado: Boolean = false,
  val isPinDialogVisible: Boolean = false,
  val pinError: String? = null,
  val isVerifyingAdminAccess: Boolean = false,
  val isPanelPastoralOpen: Boolean = false,
  val isAdminPanelOpen: Boolean = false,
  val adminSession: AdminSessionState = AdminSessionState(),
  val adminConfig: AdminConfigData = AdminConfigData(),
  val sermons: List<SermonItem> = emptyList(),
  val ofrendasConfig: OfrendasConfig = OfrendasConfig(),
  val isSermonsSyncActive: Boolean = false,
  val sermonsSyncError: String? = null,
  val isMutatingSermon: Boolean = false,
  val prayerRequests: List<PrayerRequestItem> = emptyList(),
  val prayerRequestsError: String? = null,
  val isSubmittingPrayer: Boolean = false,
  val events: List<ChurchEventItem> = emptyList(),
  val isEventsSyncActive: Boolean = false,
  val eventsSyncError: String? = null,
  val isMutatingEvent: Boolean = false,
  val isEventsScreenOpen: Boolean = false,
  val focusedEventId: String? = null,
  val chatIdentity: PastoralChatIdentity = PastoralChatIdentity(),
  val congregantThread: PastoralChatThread? = null,
  val congregantMessages: List<PastoralChatMessage> = emptyList(),
  val congregantChatError: String? = null,
  val isSendingChatMessage: Boolean = false,
  val isPastoralChatOpen: Boolean = false,
  val adminChatThreads: List<PastoralChatThread> = emptyList(),
  val selectedAdminChatId: String? = null,
  val adminChatMessages: List<PastoralChatMessage> = emptyList(),
  val adminChatsError: String? = null,
  val isSendingPastorReply: Boolean = false,
  val currentVersionLabel: String = BuildConfig.VERSION_NAME,
  val githubRepoSlug: String = AppUpdateRepository.DEFAULT_REPO_SLUG,
  val manualUpdateStatus: ManualUpdateStatus = ManualUpdateStatus.Idle,
  val appUpdateDialogState: AppUpdateDialogState = AppUpdateDialogState.Hidden,
  val isSettingsOpen: Boolean = false,
  val isMissionVisionOpen: Boolean = false,
  val isPlanSalvacionOpen: Boolean = false,
  val isCasasDePazOpen: Boolean = false,
  val isSemilleroOpen: Boolean = false,
  val isAvisosOpen: Boolean = false,
  val isEstadoAnimoOpen: Boolean = false,
  val isReflexionDelDiaOpen: Boolean = false,
  val isPlanesLecturaOpen: Boolean = false,
  val isConcordanciaOpen: Boolean = false,
  val activeTriviaCategory: TriviaCategory? = null,
  val activeArticleId: String? = null,
  val dailyReflectionPrefs: DailyReflectionNotificationPrefs = DailyReflectionNotificationPrefs(),
  val isDailyReflectionPrefsLoaded: Boolean = false,
  val canDeliverBackgroundNotification: Boolean = true,
  val todayReflection: DailyReflection = DailyReflectionCatalog.reflectionForOffset(0),
) {
  val latestDiscipulado: DiscipuladoItem?
    get() = discipulados.firstOrNull()

  val shouldShowDailyReflectionBanner: Boolean
    get() {
      if (!isDailyReflectionPrefsLoaded) return false
      val todayKey = DailyReflectionNotificationStore.localDateKey()
      val unreadToday = dailyReflectionPrefs.lastReadDateKey != todayKey
      val dismissedToday = dailyReflectionPrefs.lastBannerDismissedDateKey == todayKey
      if (!unreadToday || dismissedToday) return false
      return !dailyReflectionPrefs.enabled ||
        !canDeliverBackgroundNotification ||
        DailyReflectionNotificationStore.isDueTodayAndUnnotified(dailyReflectionPrefs)
    }

  val allSchedules: List<ScheduleItem>
    get() = contentConfig.weeklySchedule

  val hasUnreadPastorReply: Boolean
    get() = congregantThread?.noLeidoCongregante == true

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

private sealed interface ListSyncEvent<out T> {
  data class Synced<T>(val items: List<T>) : ListSyncEvent<T>
  data class Error(val message: String) : ListSyncEvent<Nothing>
}

private sealed interface SingleSyncEvent<out T> {
  data class Synced<T>(val item: T?) : SingleSyncEvent<T>
  data class Error(val message: String) : SingleSyncEvent<Nothing>
}

class ChurchViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = ChurchContentRepository(appContext)
  private val comunicadoRepository = ComunicadoRepository(appContext)
  private val discipuladoRepository = DiscipuladoRepository(appContext)
  private val sermonRepository = SermonRepository(appContext)
  private val eventRepository = EventRepository(appContext)
  private val pastoralChatRepository = PastoralChatRepository(appContext)
  private val appUpdateRepository = AppUpdateRepository(appContext)
  private val dailyReflectionStore = DailyReflectionNotificationStore(appContext)

  private val _uiState = MutableStateFlow(ChurchUiState())
  val uiState: StateFlow<ChurchUiState> = _uiState.asStateFlow()

  private var authObserverJob: Job? = null
  private var adminCloudObserverJob: Job? = null
  private var adminChatMessagesJob: Job? = null
  private var updateDownloadJob: Job? = null
  private var pendingDownloadedApk: File? = null
  private var pendingDownloadRelease: AppReleaseInfo? = null
  private var returnToPastoralPanelOnCloseAdmin = false

  init {
    viewModelScope.launch {
      repository.contentFlow.collect { savedConfig ->
        _uiState.update { it.copy(contentConfig = savedConfig) }
      }
    }
    viewModelScope.launch {
      repository.isDarkModeFlow.collect { enabled ->
        _uiState.update { it.copy(isDarkMode = enabled) }
      }
    }
    viewModelScope.launch {
      repository.globalFontScaleFlow.collect { scale ->
        _uiState.update { it.copy(globalFontScale = scale) }
      }
    }
    viewModelScope.launch {
      sermonRepository.observeOfrendasConfig().collect { config ->
        _uiState.update { it.copy(ofrendasConfig = config) }
      }
    }
    viewModelScope.launch {
      sermonRepository.observeAdminSession().collect { session ->
        _uiState.update { it.copy(adminSession = session) }
        refreshAdminCloudObservers()
      }
    }
    viewModelScope.launch {
      appUpdateRepository.reconcilePendingInstallIfUpdated()
      appUpdateRepository.observeCurrentVersionLabel().collect { label ->
        _uiState.update { it.copy(currentVersionLabel = label) }
      }
    }
    viewModelScope.launch {
      appUpdateRepository.observeGithubRepoSlug().collect { slug ->
        _uiState.update { it.copy(githubRepoSlug = slug) }
      }
    }
    viewModelScope.launch {
      val identity = pastoralChatRepository.getOrCreateIdentity()
      _uiState.update { it.copy(chatIdentity = identity) }
      pastoralChatRepository.observeLocalIdentity().collect { updated ->
        _uiState.update { it.copy(chatIdentity = updated) }
      }
    }
    viewModelScope.launch {
      dailyReflectionStore.prefsFlow.collect { prefs ->
        val canPost = EventNotificationManager.canPostNotifications(appContext)
        _uiState.update {
          it.copy(
            dailyReflectionPrefs = prefs,
            isDailyReflectionPrefsLoaded = true,
            canDeliverBackgroundNotification = canPost,
          )
        }
        if (prefs.enabled && canPost) {
          EventNotificationManager.scheduleDailyReflectionAlarm(
            context = appContext,
            hour = prefs.hour,
            minute = prefs.minute,
            lastNotifiedDateKey = prefs.lastNotifiedDateKey,
          )
        }
      }
    }
    observeAuthAndCloudData()
  }

  private fun resolveFirebaseAuth() =
    runCatching {
      val app = getApplication<Application>()
      if (FirebaseApp.getApps(app).isEmpty()) {
        FirebaseApp.initializeApp(app)
      }
      if (FirebaseApp.getApps(app).isNotEmpty()) Firebase.auth else null
    }.getOrNull()

  private fun observeAuthAndCloudData() {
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
          discipuladoRepository.observeLocalDiscipulados().collect { local ->
            _uiState.update { state ->
              if (!state.isDiscipuladoCloudSyncActive) {
                state.copy(discipulados = local)
              } else {
                state
              }
            }
          }
        }

        launch {
          sermonRepository.observeLocalSermons().collect { local ->
            _uiState.update { state ->
              if (!state.isSermonsSyncActive && state.sermons.isEmpty()) {
                state.copy(sermons = local)
              } else if (!state.isSermonsSyncActive) {
                state.copy(sermons = local)
              } else {
                state
              }
            }
          }
        }

        launch {
          eventRepository.observeLocalEvents().collect { local ->
            _uiState.update { state ->
              if (!state.isEventsSyncActive) {
                state.copy(events = local)
              } else {
                state
              }
            }
          }
        }

        val firebaseAuth = resolveFirebaseAuth() ?: return@launch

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
                  sermonsSyncError = null,
                  eventsSyncError = null,
                  congregantChatError = null,
                )
              }
              refreshAdminCloudObservers()

              if (user == null) {
                _uiState.update {
                  it.copy(
                    isCloudSyncActive = false,
                    isDiscipuladoCloudSyncActive = false,
                    isSermonsSyncActive = false,
                    isEventsSyncActive = false,
                    congregantThread = null,
                    congregantMessages = emptyList(),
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
                      emit(ComunicadoSyncEvent.Error(extractReadableError(error, "No se pudo sincronizar con la nube")))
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
                    .observeCloudDiscipulados()
                    .map<List<DiscipuladoItem>, ListSyncEvent<DiscipuladoItem>> {
                      ListSyncEvent.Synced(it)
                    }
                    .catch { error ->
                      emit(
                        ListSyncEvent.Error(
                          extractReadableError(error, "No se pudo sincronizar con la nube")
                        )
                      )
                    }
                    .collect { event ->
                      when (event) {
                        is ListSyncEvent.Synced -> {
                          _uiState.update { state ->
                            state.copy(
                              discipulados = event.items,
                              isDiscipuladoCloudSyncActive = true,
                              discipuladoSyncError = null,
                            )
                          }
                        }
                        is ListSyncEvent.Error -> {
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

                launch {
                  sermonRepository
                    .observeCloudSermons()
                    .map<List<SermonItem>, ListSyncEvent<SermonItem>> { ListSyncEvent.Synced(it) }
                    .catch { error ->
                      emit(ListSyncEvent.Error(extractReadableError(error, "No se pudo sincronizar la videoteca")))
                    }
                    .collect { event ->
                      when (event) {
                        is ListSyncEvent.Synced -> {
                          _uiState.update {
                            it.copy(
                              sermons = event.items,
                              isSermonsSyncActive = true,
                              sermonsSyncError = null,
                            )
                          }
                        }
                        is ListSyncEvent.Error -> {
                          _uiState.update {
                            it.copy(
                              isSermonsSyncActive = false,
                              sermonsSyncError = event.message,
                            )
                          }
                        }
                      }
                    }
                }

                launch {
                  eventRepository
                    .observeCloudEvents()
                    .map<List<ChurchEventItem>, ListSyncEvent<ChurchEventItem>> { ListSyncEvent.Synced(it) }
                    .catch { error ->
                      emit(ListSyncEvent.Error(extractReadableError(error, "No se pudo sincronizar eventos")))
                    }
                    .collect { event ->
                      when (event) {
                        is ListSyncEvent.Synced -> {
                          _uiState.update {
                            it.copy(
                              events = event.items,
                              isEventsSyncActive = true,
                              eventsSyncError = null,
                            )
                          }
                          val newlyClaimed = eventRepository.claimUnnotifiedEvents(event.items)
                          newlyClaimed.forEach { newEvt ->
                            EventNotificationManager.notifyNewEvent(appContext, newEvt)
                          }
                          val nowMs = System.currentTimeMillis()
                          event.items.filter { it.fechaMillis > nowMs }.forEach { upcoming ->
                            EventNotificationManager.scheduleRemindersForEvent(appContext, upcoming)
                          }
                        }
                        is ListSyncEvent.Error -> {
                          _uiState.update {
                            it.copy(
                              isEventsSyncActive = false,
                              eventsSyncError = event.message,
                            )
                          }
                        }
                      }
                    }
                }

                launch {
                  val ensuredIdentity =
                    pastoralChatRepository.getOrCreateIdentity(
                      defaultName = user.displayName.orEmpty(),
                    )
                  val activeChatId = ensuredIdentity.chatId
                  if (activeChatId.isNotBlank()) {
                    launch {
                      pastoralChatRepository
                        .observeCongregantThread(activeChatId)
                        .map<PastoralChatThread?, SingleSyncEvent<PastoralChatThread>> {
                          SingleSyncEvent.Synced(it)
                        }
                        .catch { error ->
                          emit(SingleSyncEvent.Error(extractReadableError(error, "No se pudo sincronizar consejería")))
                        }
                        .collect { event ->
                          when (event) {
                            is SingleSyncEvent.Synced -> {
                              _uiState.update {
                                it.copy(
                                  congregantThread = event.item,
                                  congregantChatError = null,
                                )
                              }
                            }
                            is SingleSyncEvent.Error -> {
                              _uiState.update { it.copy(congregantChatError = event.message) }
                            }
                          }
                        }
                    }

                    launch {
                      pastoralChatRepository
                        .observeCongregantMessages(activeChatId)
                        .map<List<PastoralChatMessage>, ListSyncEvent<PastoralChatMessage>> {
                          ListSyncEvent.Synced(it)
                        }
                        .catch { error ->
                          emit(ListSyncEvent.Error(extractReadableError(error, "No se pudieron cargar mensajes")))
                        }
                        .collect { event ->
                          when (event) {
                            is ListSyncEvent.Synced -> {
                              _uiState.update {
                                it.copy(
                                  congregantMessages = event.items,
                                  congregantChatError = null,
                                )
                              }
                              if (_uiState.value.isPastoralChatOpen) {
                                pastoralChatRepository.markPastorMessagesNotified(event.items)
                                pastoralChatRepository.markThreadReadByCongregant(activeChatId)
                              } else {
                                val newPastorReplies =
                                  pastoralChatRepository.claimUnnotifiedPastorMessages(event.items)
                                val latestReply = newPastorReplies.lastOrNull()
                                if (latestReply != null) {
                                  EventNotificationManager.notifyPastorReply(
                                    context = appContext,
                                    senderName = latestReply.nombreEmisor,
                                    messagePreview = latestReply.texto,
                                    messageId = latestReply.id,
                                  )
                                }
                              }
                            }
                            is ListSyncEvent.Error -> {
                              _uiState.update { it.copy(congregantChatError = event.message) }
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
  }

  private fun refreshAdminCloudObservers() {
    val state = _uiState.value
    val isSignedIn = state.isSignedInWithGoogle
    val isAdmin = state.adminSession.isAdminAuthenticated

    if (!isSignedIn || !isAdmin) {
      adminCloudObserverJob?.cancel()
      adminCloudObserverJob = null
      adminChatMessagesJob?.cancel()
      adminChatMessagesJob = null
      _uiState.update {
        it.copy(
          prayerRequests = emptyList(),
          prayerRequestsError = null,
          adminChatThreads = emptyList(),
          adminChatMessages = emptyList(),
          adminChatsError = null,
        )
      }
      return
    }

    if (adminCloudObserverJob?.isActive == true) return

    adminCloudObserverJob =
      viewModelScope.launch {
        launch {
          val fetchedConfig = sermonRepository.fetchAdminConfig()
          _uiState.update { it.copy(adminConfig = fetchedConfig) }
        }

        launch {
          sermonRepository
            .observeAllPrayerRequests()
            .map<List<PrayerRequestItem>, ListSyncEvent<PrayerRequestItem>> {
              ListSyncEvent.Synced(it)
            }
            .catch { error ->
              emit(
                ListSyncEvent.Error(
                  extractReadableError(
                    error,
                    "No se pudieron leer peticiones de oración (verifica permisos de admin).",
                  )
                )
              )
            }
            .collect { event ->
              when (event) {
                is ListSyncEvent.Synced -> {
                  _uiState.update {
                    it.copy(
                      prayerRequests = event.items,
                      prayerRequestsError = null,
                    )
                  }
                }
                is ListSyncEvent.Error -> {
                  _uiState.update { it.copy(prayerRequestsError = event.message) }
                }
              }
            }
        }

        launch {
          pastoralChatRepository
            .observeAdminThreads()
            .map<List<PastoralChatThread>, ListSyncEvent<PastoralChatThread>> {
              ListSyncEvent.Synced(it)
            }
            .catch { error ->
              emit(
                ListSyncEvent.Error(
                  extractReadableError(
                    error,
                    "No se pudieron cargar chats pastorales (verifica permisos de admin).",
                  )
                )
              )
            }
            .collect { event ->
              when (event) {
                is ListSyncEvent.Synced -> {
                  _uiState.update {
                    it.copy(
                      adminChatThreads = event.items,
                      adminChatsError = null,
                    )
                  }
                }
                is ListSyncEvent.Error -> {
                  _uiState.update { it.copy(adminChatsError = event.message) }
                }
              }
            }
        }
      }
  }

  private fun extractReadableError(error: Throwable, fallback: String): String {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
      return "Tu cuenta actual de Google no tiene permisos de administrador en Firestore."
    }
    return (firestoreError ?: error).localizedMessage ?: fallback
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
    refreshAdminCloudObservers()
  }

  fun toggleDarkMode() {
    val next = !_uiState.value.isDarkMode
    _uiState.update { it.copy(isDarkMode = next) }
    viewModelScope.launch {
      repository.setDarkMode(next)
    }
  }

  fun decreaseGlobalFontScale() {
    updateGlobalFontScale(
      ChurchContentRepository.stepFontScale(
        _uiState.value.globalFontScale,
        -ChurchContentRepository.FONT_SCALE_STEP,
      )
    )
  }

  fun increaseGlobalFontScale() {
    updateGlobalFontScale(
      ChurchContentRepository.stepFontScale(
        _uiState.value.globalFontScale,
        ChurchContentRepository.FONT_SCALE_STEP,
      )
    )
  }

  private fun updateGlobalFontScale(nextScale: Float) {
    if (kotlin.math.abs(nextScale - _uiState.value.globalFontScale) < 0.001f) return
    _uiState.update { it.copy(globalFontScale = nextScale) }
    viewModelScope.launch {
      repository.setGlobalFontScale(nextScale)
    }
  }

  fun selectDestination(destination: AppDestination) {
    _uiState.update { state ->
      if (destination == AppDestination.INICIO && state.currentDestination == AppDestination.INICIO) {
        state.copy(activeTriviaCategory = null, activeArticleId = null)
      } else {
        state.copy(currentDestination = destination)
      }
    }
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
    if (_uiState.value.adminSession.isAdminAuthenticated) {
      _uiState.update { it.copy(isPanelPastoralOpen = true, isPinDialogVisible = false, pinError = null) }
    } else {
      _uiState.update { it.copy(isPinDialogVisible = true, pinError = null) }
    }
  }

  fun dismissAdminPinDialog() {
    _uiState.update { it.copy(isPinDialogVisible = false, pinError = null, isVerifyingAdminAccess = false) }
  }

  fun verifyAdminPin(pin: String) {
    if (_uiState.value.isVerifyingAdminAccess) return
    viewModelScope.launch {
      _uiState.update { it.copy(isVerifyingAdminAccess = true, pinError = null) }
      val result = sermonRepository.verifyAdminMasterPin(pin)
      result.fold(
        onSuccess = { session ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAccess = false,
              isPinDialogVisible = false,
              pinError = null,
              adminSession = session,
              isPanelPastoralOpen = true,
            )
          }
          refreshAdminCloudObservers()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAccess = false,
              pinError = err.message ?: "PIN incorrecto. Intenta nuevamente.",
            )
          }
        },
      )
    }
  }

  fun verifyGoogleAdminAccess() {
    if (_uiState.value.isVerifyingAdminAccess) return
    refreshAuthState()
    viewModelScope.launch {
      _uiState.update { it.copy(isVerifyingAdminAccess = true, pinError = null) }
      val result = sermonRepository.verifyCurrentGoogleUserAsAdmin()
      result.fold(
        onSuccess = { session ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAccess = false,
              isPinDialogVisible = false,
              pinError = null,
              adminSession = session,
              isPanelPastoralOpen = true,
            )
          }
          refreshAdminCloudObservers()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAccess = false,
              pinError = err.message ?: "Cuenta Google no autorizada como administrador.",
            )
          }
        },
      )
    }
  }

  fun signOutAdmin() {
    viewModelScope.launch {
      sermonRepository.clearAdminSession()
      returnToPastoralPanelOnCloseAdmin = false
      _uiState.update {
        it.copy(
          adminSession = AdminSessionState(),
          isPanelPastoralOpen = false,
          isAdminPanelOpen = false,
          selectedAdminChatId = null,
        )
      }
    }
  }

  fun closePanelPastoral() {
    _uiState.update { it.copy(isPanelPastoralOpen = false) }
  }

  fun openGeneralChurchAdminFromPastoral() {
    returnToPastoralPanelOnCloseAdmin = true
    _uiState.update {
      it.copy(
        isPanelPastoralOpen = false,
        isAdminPanelOpen = true,
      )
    }
  }

  fun closeAdminPanel() {
    val reopenPastoral =
      returnToPastoralPanelOnCloseAdmin && _uiState.value.adminSession.isAdminAuthenticated
    returnToPastoralPanelOnCloseAdmin = false
    _uiState.update {
      it.copy(
        isAdminPanelOpen = false,
        isPanelPastoralOpen = reopenPastoral,
      )
    }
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
    markDailyReflectionReadToday()
  }

  fun closeReflexionDelDia() {
    _uiState.update { it.copy(isReflexionDelDiaOpen = false) }
  }

  fun refreshNotificationCapability() {
    val canPost = EventNotificationManager.canPostNotifications(appContext)
    val prefs = _uiState.value.dailyReflectionPrefs
    val freshReflection = DailyReflectionCatalog.reflectionForOffset(0)
    _uiState.update {
      it.copy(
        canDeliverBackgroundNotification = canPost,
        todayReflection = freshReflection,
      )
    }
    if (prefs.enabled && canPost) {
      EventNotificationManager.scheduleDailyReflectionAlarm(
        context = appContext,
        hour = prefs.hour,
        minute = prefs.minute,
        lastNotifiedDateKey = prefs.lastNotifiedDateKey,
      )
    }
  }

  fun setDailyReflectionReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val updated = dailyReflectionStore.setEnabled(enabled)
      val canPost = EventNotificationManager.canPostNotifications(appContext)
      _uiState.update {
        it.copy(
          dailyReflectionPrefs = updated,
          canDeliverBackgroundNotification = canPost,
        )
      }
      if (enabled && canPost) {
        EventNotificationManager.scheduleDailyReflectionAlarm(
          context = appContext,
          hour = updated.hour,
          minute = updated.minute,
          lastNotifiedDateKey = updated.lastNotifiedDateKey,
        )
      } else if (!enabled) {
        EventNotificationManager.cancelDailyReflectionAlarm(appContext)
      }
    }
  }

  fun setDailyReflectionReminderTime(hour: Int, minute: Int) {
    viewModelScope.launch {
      val updated = dailyReflectionStore.setTime(hour, minute)
      val canPost = EventNotificationManager.canPostNotifications(appContext)
      _uiState.update {
        it.copy(
          dailyReflectionPrefs = updated,
          canDeliverBackgroundNotification = canPost,
        )
      }
      if (updated.enabled && canPost) {
        EventNotificationManager.scheduleDailyReflectionAlarm(
          context = appContext,
          hour = updated.hour,
          minute = updated.minute,
          lastNotifiedDateKey = updated.lastNotifiedDateKey,
        )
      }
    }
  }

  fun markDailyReflectionReadToday() {
    val todayKey = DailyReflectionNotificationStore.localDateKey()
    val freshReflection = DailyReflectionCatalog.reflectionForOffset(0)
    _uiState.update {
      it.copy(
        dailyReflectionPrefs = it.dailyReflectionPrefs.copy(lastReadDateKey = todayKey),
        todayReflection = freshReflection,
      )
    }
    viewModelScope.launch {
      dailyReflectionStore.markReadToday(todayKey)
    }
  }

  fun dismissDailyReflectionBannerToday() {
    val todayKey = DailyReflectionNotificationStore.localDateKey()
    _uiState.update {
      it.copy(
        dailyReflectionPrefs = it.dailyReflectionPrefs.copy(lastBannerDismissedDateKey = todayKey),
      )
    }
    viewModelScope.launch {
      dailyReflectionStore.markBannerDismissedToday(todayKey)
    }
  }

  fun openSettings() {
    _uiState.update { it.copy(isSettingsOpen = true) }
  }

  fun closeSettings() {
    _uiState.update { it.copy(isSettingsOpen = false) }
  }

  fun openMissionVision() {
    _uiState.update { it.copy(isMissionVisionOpen = true) }
  }

  fun closeMissionVision() {
    _uiState.update { it.copy(isMissionVisionOpen = false) }
  }

  fun openPlanesLectura() {
    _uiState.update { it.copy(isPlanesLecturaOpen = true) }
  }

  fun closePlanesLectura() {
    _uiState.update { it.copy(isPlanesLecturaOpen = false) }
  }

  fun openConcordancia() {
    _uiState.update { it.copy(isConcordanciaOpen = true) }
  }

  fun closeConcordancia() {
    _uiState.update { it.copy(isConcordanciaOpen = false) }
  }

  fun openTriviaCategory(category: TriviaCategory) {
    _uiState.update {
      it.copy(
        currentDestination = AppDestination.INICIO,
        activeTriviaCategory = category,
        activeArticleId = null,
      )
    }
  }

  fun closeTriviaCategory() {
    _uiState.update { it.copy(activeTriviaCategory = null) }
  }

  fun openArticle(articleId: String) {
    _uiState.update {
      it.copy(
        currentDestination = AppDestination.INICIO,
        activeArticleId = articleId,
        activeTriviaCategory = null,
      )
    }
  }

  fun closeArticle() {
    _uiState.update { it.copy(activeArticleId = null) }
  }

  fun openEvents(focusedEventId: String? = null) {
    _uiState.update {
      it.copy(
        isEventsScreenOpen = true,
        focusedEventId = focusedEventId?.takeIf { id -> id.isNotBlank() },
      )
    }
  }

  fun closeEvents() {
    _uiState.update { it.copy(isEventsScreenOpen = false, focusedEventId = null) }
  }

  fun openPastoralChat() {
    _uiState.update { it.copy(isPastoralChatOpen = true) }
    viewModelScope.launch {
      val identity = pastoralChatRepository.getOrCreateIdentity()
      val msgs = _uiState.value.congregantMessages
      pastoralChatRepository.markPastorMessagesNotified(msgs)
      if (identity.chatId.isNotBlank()) {
        pastoralChatRepository.markThreadReadByCongregant(identity.chatId)
      }
    }
  }

  fun closePastoralChat() {
    _uiState.update { it.copy(isPastoralChatOpen = false) }
  }

  fun handleNotificationIntent(
    openEvents: Boolean,
    eventId: String?,
    openPastoralChat: Boolean,
    openDailyReflection: Boolean = false,
  ) {
    when {
      openDailyReflection -> {
        closeAllOverlays()
        _uiState.update { it.copy(currentDestination = AppDestination.INICIO) }
        openReflexionDelDia()
      }
      openPastoralChat -> {
        closeAllOverlays()
        openPastoralChat()
      }
      openEvents -> {
        closeAllOverlays()
        openEvents(focusedEventId = eventId)
      }
    }
  }

  private fun closeAllOverlays() {
    returnToPastoralPanelOnCloseAdmin = false
    _uiState.update {
      it.copy(
        isAdminPanelOpen = false,
        isPanelPastoralOpen = false,
        isPlanSalvacionOpen = false,
        isCasasDePazOpen = false,
        isSemilleroOpen = false,
        isAvisosOpen = false,
        isEstadoAnimoOpen = false,
        isReflexionDelDiaOpen = false,
        isEventsScreenOpen = false,
        isPastoralChatOpen = false,
        isSettingsOpen = false,
        isMissionVisionOpen = false,
        isPlanesLecturaOpen = false,
        isConcordanciaOpen = false,
        activeTriviaCategory = null,
        activeArticleId = null,
      )
    }
  }

  fun createDiscipulado(
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingDiscipulado) return
    _uiState.update { it.copy(isMutatingDiscipulado = true) }
    discipuladoRepository.createDiscipulado(
      titulo = titulo,
      pasaje = pasaje,
      fecha = fecha,
      fechaMillis = fechaMillis,
      resumen = resumen,
      contenido = contenido,
      preguntas = preguntas,
      versiculos = versiculos,
      onSuccess = { _, _ ->
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onDone(true, "Discipulado publicado correctamente.")
      },
      onFailure = { err ->
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onDone(false, extractReadableError(err, "No se pudo guardar el discipulado."))
      },
    )
  }

  fun updateDiscipulado(
    discipuladoId: String,
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingDiscipulado) return
    _uiState.update { it.copy(isMutatingDiscipulado = true) }
    discipuladoRepository.updateDiscipulado(
      discipuladoId = discipuladoId,
      titulo = titulo,
      pasaje = pasaje,
      fecha = fecha,
      fechaMillis = fechaMillis,
      resumen = resumen,
      contenido = contenido,
      preguntas = preguntas,
      versiculos = versiculos,
      onSuccess = { _, _ ->
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onDone(true, "Discipulado actualizado.")
      },
      onFailure = { err ->
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onDone(false, extractReadableError(err, "No se pudo actualizar el discipulado."))
      },
    )
  }

  fun deleteDiscipulado(
    discipuladoId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    discipuladoRepository.deleteDiscipulado(
      discipuladoId = discipuladoId,
      onSuccess = { onDone(true, "Discipulado eliminado.") },
      onFailure = { err ->
        onDone(false, extractReadableError(err, "No se pudo eliminar el discipulado."))
      },
    )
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
          onError(extractReadableError(err, "No se pudo publicar el comunicado."))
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
      val reopenPastoral =
        returnToPastoralPanelOnCloseAdmin && _uiState.value.adminSession.isAdminAuthenticated
      returnToPastoralPanelOnCloseAdmin = false
      _uiState.update {
        it.copy(
          contentConfig = updated,
          isAdminPanelOpen = false,
          isPanelPastoralOpen = reopenPastoral,
        )
      }
      onCompleted()
    }
  }

  fun resetDefaultContent(onCompleted: () -> Unit) {
    viewModelScope.launch {
      repository.resetDefaults()
      onCompleted()
    }
  }

  fun createPredica(
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    esEnVivo: Boolean,
    fechaMillis: Long = System.currentTimeMillis(),
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingSermon) return
    viewModelScope.launch {
      _uiState.update { it.copy(isMutatingSermon = true) }
      val result =
        sermonRepository.createSermon(
          titulo = titulo,
          predicador = predicador,
          serie = serie,
          urlOriginal = urlOriginal,
          notas = notas,
          esEnVivo = esEnVivo,
          fechaMillis = fechaMillis,
        )
      _uiState.update { it.copy(isMutatingSermon = false) }
      result.fold(
        onSuccess = { onDone(true, "Prédica publicada correctamente.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo publicar la prédica."))
        },
      )
    }
  }

  fun toggleSermonLive(
    sermonId: String,
    esEnVivo: Boolean,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = sermonRepository.toggleLiveStatus(sermonId, esEnVivo)
      result.fold(
        onSuccess = {
          onDone(
            true,
            if (esEnVivo) "Transmisión marcada EN VIVO."
            else "Transmisión movida a la videoteca.",
          )
        },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo cambiar el estado En Vivo."))
        },
      )
    }
  }

  fun updatePredica(
    sermonId: String,
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingSermon) return
    viewModelScope.launch {
      _uiState.update { it.copy(isMutatingSermon = true) }
      val result =
        sermonRepository.updateSermonDetails(
          sermonId = sermonId,
          titulo = titulo,
          predicador = predicador,
          serie = serie,
          urlOriginal = urlOriginal,
          notas = notas,
        )
      _uiState.update { it.copy(isMutatingSermon = false) }
      result.fold(
        onSuccess = { onDone(true, "Prédica y notas actualizadas.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudieron guardar los cambios."))
        },
      )
    }
  }

  fun deletePredica(
    sermonId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = sermonRepository.deleteSermon(sermonId)
      result.fold(
        onSuccess = { onDone(true, "Prédica eliminada.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo eliminar la prédica."))
        },
      )
    }
  }

  fun saveOfrendasConfig(config: OfrendasConfig, onDone: () -> Unit) {
    viewModelScope.launch {
      sermonRepository.saveOfrendasConfig(config)
      onDone()
    }
  }

  fun saveAdminAccessConfig(
    pinMaestro: String,
    correos: List<String>,
    youtubeChannelId: String = "",
    spotifyRssUrl: String = "",
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result =
        sermonRepository.saveAdminConfig(
          pinMaestro = pinMaestro,
          correosAutorizados = correos,
          youtubeChannelId = youtubeChannelId,
          spotifyRssUrl = spotifyRssUrl,
        )
      result.fold(
        onSuccess = {
          val refreshed = sermonRepository.fetchAdminConfig()
          _uiState.update { it.copy(adminConfig = refreshed) }
          onDone(true, "Configuración de acceso guardada.")
        },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo guardar la configuración de acceso."))
        },
      )
    }
  }

  fun submitPrayerRequest(
    nombre: String,
    mensaje: String,
    sermonTitulo: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isSubmittingPrayer) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingPrayer = true) }
      val result = sermonRepository.submitPrayerRequest(nombre, mensaje, sermonTitulo)
      _uiState.update { it.copy(isSubmittingPrayer = false) }
      result.fold(
        onSuccess = { onDone(true, "Tu petición de oración fue enviada al equipo pastoral.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo enviar la petición de oración."))
        },
      )
    }
  }

  fun deletePrayerRequest(
    peticionId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = sermonRepository.deletePrayerRequest(peticionId)
      result.fold(
        onSuccess = { onDone(true, "Petición marcada como atendida.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo actualizar la petición."))
        },
      )
    }
  }

  fun createEvent(
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingEvent) return
    _uiState.update { it.copy(isMutatingEvent = true) }
    eventRepository.createEvent(
      titulo = titulo,
      descripcion = descripcion,
      fechaMillis = fechaMillis,
      horaTexto = horaTexto,
      lugar = lugar,
      imagenBase64 = imagenBase64,
      onSuccess = { created, _ ->
        _uiState.update { it.copy(isMutatingEvent = false) }
        EventNotificationManager.scheduleRemindersForEvent(appContext, created)
        onDone(true, "Evento publicado y recordatorios programados.")
      },
      onFailure = { err ->
        _uiState.update { it.copy(isMutatingEvent = false) }
        onDone(false, extractReadableError(err, "No se pudo publicar el evento."))
      },
    )
  }

  fun updateEvent(
    eventoId: String,
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isMutatingEvent) return
    _uiState.update { it.copy(isMutatingEvent = true) }
    eventRepository.updateEvent(
      eventoId = eventoId,
      titulo = titulo,
      descripcion = descripcion,
      fechaMillis = fechaMillis,
      horaTexto = horaTexto,
      lugar = lugar,
      imagenBase64 = imagenBase64,
      onSuccess = { updated, _ ->
        _uiState.update { it.copy(isMutatingEvent = false) }
        EventNotificationManager.scheduleRemindersForEvent(appContext, updated)
        onDone(true, "Evento actualizado correctamente.")
      },
      onFailure = { err ->
        _uiState.update { it.copy(isMutatingEvent = false) }
        onDone(false, extractReadableError(err, "No se pudo actualizar el evento."))
      },
    )
  }

  fun deleteEvent(
    eventoId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    eventRepository.deleteEvent(
      eventoId = eventoId,
      onSuccess = {
        EventNotificationManager.cancelRemindersForEvent(appContext, eventoId)
        onDone(true, "Evento eliminado del calendario.")
      },
      onFailure = { err ->
        onDone(false, extractReadableError(err, "No se pudo eliminar el evento."))
      },
    )
  }

  fun saveCongregantName(name: String) {
    viewModelScope.launch {
      val updated = pastoralChatRepository.saveCongregantName(name)
      _uiState.update { it.copy(chatIdentity = updated) }
    }
  }

  fun sendCongregantMessage(text: String, onDone: (Boolean, String) -> Unit) {
    if (_uiState.value.isSendingChatMessage) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSendingChatMessage = true) }
      val identity =
        pastoralChatRepository.getOrCreateIdentity(
          defaultName = _uiState.value.chatIdentity.congregantName,
        )
      val state = _uiState.value
      val result =
        pastoralChatRepository.sendCongregantMessage(
          chatId = identity.chatId,
          congregantName = identity.congregantName,
          text = text,
          threadExists = state.congregantThread != null,
        )
      _uiState.update { it.copy(isSendingChatMessage = false) }
      result.fold(
        onSuccess = { onDone(true, "Mensaje enviado.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo enviar tu mensaje."))
        },
      )
    }
  }

  fun selectAdminChatThread(chatId: String?) {
    adminChatMessagesJob?.cancel()
    adminChatMessagesJob = null

    if (chatId.isNullOrBlank()) {
      _uiState.update {
        it.copy(
          selectedAdminChatId = null,
          adminChatMessages = emptyList(),
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        selectedAdminChatId = chatId,
        adminChatMessages = emptyList(),
      )
    }

    adminChatMessagesJob =
      viewModelScope.launch {
        launch {
          pastoralChatRepository.markThreadReadByAdmin(chatId)
        }
        pastoralChatRepository
          .observeAdminMessages(chatId)
          .map<List<PastoralChatMessage>, ListSyncEvent<PastoralChatMessage>> {
            ListSyncEvent.Synced(it)
          }
          .catch { error ->
            emit(ListSyncEvent.Error(extractReadableError(error, "No se pudieron leer mensajes")))
          }
          .collect { event ->
            when (event) {
              is ListSyncEvent.Synced -> {
                _uiState.update {
                  it.copy(
                    adminChatMessages = event.items,
                    adminChatsError = null,
                  )
                }
              }
              is ListSyncEvent.Error -> {
                _uiState.update { it.copy(adminChatsError = event.message) }
              }
            }
          }
      }
  }

  fun sendPastorChatReply(
    thread: PastoralChatThread,
    text: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isSendingPastorReply) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSendingPastorReply = true) }
      val result = pastoralChatRepository.sendPastorReply(thread = thread, text = text)
      _uiState.update { it.copy(isSendingPastorReply = false) }
      result.fold(
        onSuccess = { onDone(true, "Respuesta enviada.") },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo enviar la respuesta pastoral."))
        },
      )
    }
  }

  fun setAdminChatArchived(
    chatId: String,
    archived: Boolean,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = pastoralChatRepository.setThreadArchived(chatId = chatId, archived = archived)
      result.fold(
        onSuccess = {
          onDone(
            true,
            if (archived) "Conversación archivada." else "Conversación restaurada a activas.",
          )
        },
        onFailure = { err ->
          onDone(false, extractReadableError(err, "No se pudo actualizar la conversación."))
        },
      )
    }
  }

  fun saveGithubRepo(
    rawInput: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = appUpdateRepository.saveGithubRepoSlug(rawInput)
      result.fold(
        onSuccess = { normalized ->
          _uiState.update {
            it.copy(
              githubRepoSlug = normalized,
              manualUpdateStatus = ManualUpdateStatus.Idle,
            )
          }
          onDone(true, normalized)
        },
        onFailure = { err ->
          onDone(false, err.localizedMessage ?: "Formato inválido de repositorio.")
        },
      )
    }
  }

  fun checkForUpdates(ignoreSkipped: Boolean = false) {
    if (_uiState.value.appUpdateDialogState is AppUpdateDialogState.Downloading) return
    viewModelScope.launch(Dispatchers.IO) {
      when (val result = appUpdateRepository.checkForUpdate(ignoreSkipped = ignoreSkipped)) {
        is UpdateCheckResult.UpdateAvailable -> {
          pendingDownloadRelease = result.release
          _uiState.update {
            it.copy(
              manualUpdateStatus =
                ManualUpdateStatus.UpdateAvailable(
                  repoSlug = result.repoSlug,
                  currentVersion = result.currentVersionLabel,
                  release = result.release,
                ),
              appUpdateDialogState =
                AppUpdateDialogState.UpdateAvailable(
                  release = result.release,
                  currentVersionLabel = result.currentVersionLabel,
                ),
            )
          }
        }
        is UpdateCheckResult.UpToDate -> {
          _uiState.update { state ->
            state.copy(
              manualUpdateStatus =
                ManualUpdateStatus.UpToDate(
                  repoSlug = result.repoSlug,
                  currentVersion = result.currentVersionLabel,
                  latestVersion = result.latestTag,
                ),
              appUpdateDialogState =
                if (ignoreSkipped) {
                  AppUpdateDialogState.Error(
                    release = null,
                    message = "Ya tienes la versión más reciente (${result.currentVersionLabel}).",
                  )
                } else {
                  state.appUpdateDialogState
                },
            )
          }
        }
        is UpdateCheckResult.RepoNotFound -> {
          if (ignoreSkipped) {
            _uiState.update {
              it.copy(manualUpdateStatus = ManualUpdateStatus.RepoNotFound(result.repoSlug))
            }
          }
        }
        is UpdateCheckResult.NoReleasesPublished -> {
          if (ignoreSkipped) {
            _uiState.update {
              it.copy(manualUpdateStatus = ManualUpdateStatus.NoReleasesPublished(result.repoSlug))
            }
          }
        }
        is UpdateCheckResult.NoApkAsset -> {
          if (ignoreSkipped) {
            _uiState.update {
              it.copy(
                manualUpdateStatus =
                  ManualUpdateStatus.NoApkAsset(result.repoSlug, result.tagName)
              )
            }
          }
        }
        is UpdateCheckResult.Error -> {
          if (ignoreSkipped) {
            _uiState.update {
              it.copy(
                manualUpdateStatus = ManualUpdateStatus.Error(result.message),
                appUpdateDialogState =
                  AppUpdateDialogState.Error(
                    release = null,
                    message = result.message,
                  ),
              )
            }
          }
        }
      }
    }
  }

  fun checkForUpdatesFromSettings(rawInput: String) {
    if (_uiState.value.appUpdateDialogState is AppUpdateDialogState.Downloading) return
    val normalized = GitHubReleaseParser.normalizeRepoSlug(rawInput)
    if (normalized == null) {
      _uiState.update {
        it.copy(
          manualUpdateStatus =
            ManualUpdateStatus.Error(
              "Formato inválido. Usa usuario/repositorio o pega la URL de GitHub."
            )
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        githubRepoSlug = normalized,
        manualUpdateStatus = ManualUpdateStatus.Checking(normalized),
      )
    }

    viewModelScope.launch(Dispatchers.IO) {
      appUpdateRepository.saveGithubRepoSlug(normalized)
      when (
        val result =
          appUpdateRepository.checkForUpdate(
            ignoreSkipped = true,
            repoInputOverride = normalized,
          )
      ) {
        is UpdateCheckResult.UpdateAvailable -> {
          pendingDownloadRelease = result.release
          _uiState.update {
            it.copy(
              manualUpdateStatus =
                ManualUpdateStatus.UpdateAvailable(
                  repoSlug = result.repoSlug,
                  currentVersion = result.currentVersionLabel,
                  release = result.release,
                ),
              appUpdateDialogState =
                AppUpdateDialogState.UpdateAvailable(
                  release = result.release,
                  currentVersionLabel = result.currentVersionLabel,
                ),
            )
          }
        }
        is UpdateCheckResult.UpToDate -> {
          _uiState.update {
            it.copy(
              manualUpdateStatus =
                ManualUpdateStatus.UpToDate(
                  repoSlug = result.repoSlug,
                  currentVersion = result.currentVersionLabel,
                  latestVersion = result.latestTag,
                )
            )
          }
        }
        is UpdateCheckResult.RepoNotFound -> {
          _uiState.update {
            it.copy(manualUpdateStatus = ManualUpdateStatus.RepoNotFound(result.repoSlug))
          }
        }
        is UpdateCheckResult.NoReleasesPublished -> {
          _uiState.update {
            it.copy(manualUpdateStatus = ManualUpdateStatus.NoReleasesPublished(result.repoSlug))
          }
        }
        is UpdateCheckResult.NoApkAsset -> {
          _uiState.update {
            it.copy(
              manualUpdateStatus = ManualUpdateStatus.NoApkAsset(result.repoSlug, result.tagName)
            )
          }
        }
        is UpdateCheckResult.Error -> {
          _uiState.update {
            it.copy(manualUpdateStatus = ManualUpdateStatus.Error(result.message))
          }
        }
      }
    }
  }

  fun openUpdateDialogForRelease(release: AppReleaseInfo) {
    pendingDownloadRelease = release
    _uiState.update {
      it.copy(
        appUpdateDialogState =
          AppUpdateDialogState.UpdateAvailable(
            release = release,
            currentVersionLabel = it.currentVersionLabel,
          )
      )
    }
  }

  fun startUpdateDownload(onReadyToInstallIntent: (Intent) -> Unit) {
    val release =
      when (val current = _uiState.value.appUpdateDialogState) {
        is AppUpdateDialogState.UpdateAvailable -> current.release
        is AppUpdateDialogState.Error -> current.release ?: pendingDownloadRelease
        else -> pendingDownloadRelease
      } ?: return

    pendingDownloadRelease = release
    updateDownloadJob?.cancel()
    updateDownloadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            appUpdateDialogState =
              AppUpdateDialogState.Downloading(
                release = release,
                progress = 0f,
                percent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes.coerceAtLeast(0L),
              )
          )
        }

        val result =
          appUpdateRepository.downloadApk(release) { progress, percent, downloadedBytes, totalBytes ->
            _uiState.update { state ->
              if (state.appUpdateDialogState is AppUpdateDialogState.Downloading) {
                state.copy(
                  appUpdateDialogState =
                    AppUpdateDialogState.Downloading(
                      release = release,
                      progress = progress,
                      percent = percent,
                      downloadedBytes = downloadedBytes,
                      totalBytes = totalBytes,
                    )
                )
              } else {
                state
              }
            }
          }

        result.fold(
          onSuccess = { apkFile ->
            pendingDownloadedApk = apkFile
            appUpdateRepository.recordPendingInstallation(release.tagName)
            if (appUpdateRepository.canRequestPackageInstalls()) {
              _uiState.update {
                it.copy(appUpdateDialogState = AppUpdateDialogState.ReadyToInstall(release))
              }
              onReadyToInstallIntent(appUpdateRepository.createInstallApkIntent(apkFile))
            } else {
              _uiState.update {
                it.copy(appUpdateDialogState = AppUpdateDialogState.NeedsInstallPermission(release))
              }
            }
          },
          onFailure = { err ->
            if (err is CancellationException) return@fold
            _uiState.update {
              it.copy(
                appUpdateDialogState =
                  AppUpdateDialogState.Error(
                    release = release,
                    message = err.localizedMessage ?: "No se pudo descargar el APK.",
                  )
              )
            }
          },
        )
      }
  }

  fun cancelUpdateDownload() {
    updateDownloadJob?.cancel()
    updateDownloadJob = null
    _uiState.update { it.copy(appUpdateDialogState = AppUpdateDialogState.Hidden) }
  }

  fun buildUnknownSourcesSettingsIntent(): Intent =
    appUpdateRepository.createManageUnknownAppSourcesIntent()

  fun retryApkInstall(onInstallIntent: (Intent) -> Unit) {
    val file = pendingDownloadedApk ?: appUpdateRepository.targetApkFile
    val release = pendingDownloadRelease
    if (!file.exists()) {
      _uiState.update {
        it.copy(
          appUpdateDialogState =
            AppUpdateDialogState.Error(
              release = release,
              message = "El archivo descargado no se encontró. Descarga nuevamente.",
            )
        )
      }
      return
    }
    if (appUpdateRepository.canRequestPackageInstalls()) {
      if (release != null) {
        _uiState.update {
          it.copy(appUpdateDialogState = AppUpdateDialogState.ReadyToInstall(release))
        }
      }
      onInstallIntent(appUpdateRepository.createInstallApkIntent(file))
    } else if (release != null) {
      _uiState.update {
        it.copy(appUpdateDialogState = AppUpdateDialogState.NeedsInstallPermission(release))
      }
    }
  }

  fun markCurrentAvailableUpdateAsInstalled() {
    val tag =
      when (val state = _uiState.value.appUpdateDialogState) {
        is AppUpdateDialogState.UpdateAvailable -> state.release.tagName
        is AppUpdateDialogState.ReadyToInstall -> state.release.tagName
        else -> pendingDownloadRelease?.tagName
      }.orEmpty()

    _uiState.update { it.copy(appUpdateDialogState = AppUpdateDialogState.Hidden) }
    if (tag.isNotBlank()) {
      viewModelScope.launch {
        appUpdateRepository.markVersionAsInstalled(tag)
      }
    }
  }

  fun dismissUpdateDialog() {
    val current = _uiState.value.appUpdateDialogState
    _uiState.update { it.copy(appUpdateDialogState = AppUpdateDialogState.Hidden) }
    if (current is AppUpdateDialogState.UpdateAvailable) {
      viewModelScope.launch {
        appUpdateRepository.markVersionSkipped(current.release.tagName)
      }
    }
  }
}
