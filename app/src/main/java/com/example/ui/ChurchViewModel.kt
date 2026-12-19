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
import com.example.data.PresenceRepository
import com.example.data.SermonRepository
import com.example.data.UpdateCheckResult
import com.example.data.isFirestoreOfflineOrTransientError
import com.example.model.AdminConfigData
import com.example.model.AdminSessionState
import com.example.model.AppDestination
import com.example.model.AppMemberUsageRecord
import com.example.model.AppUpdateDialogState
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.ChurchEventItem
import com.example.model.ComunicadoUi
import com.example.model.CongregationUsageStats
import com.example.model.DailyReflection
import com.example.model.DailyReflectionCatalog
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.FeaturedEventConfig
import com.example.model.LocationConfig
import com.example.model.OfrendasConfig
import com.example.model.OnlineUserPresence
import com.example.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.model.PRESENCE_DEFAULT_NAME
import com.example.model.PRESENCE_HEARTBEAT_INTERVAL_MS
import com.example.model.PRESENCE_ROLE_ADMIN
import com.example.model.PRESENCE_ROLE_CONGREGANT
import com.example.model.PRESENCE_VISITOR_NAME
import com.example.model.PastoralChatIdentity
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
import com.example.model.PrayerRequestItem
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import com.example.model.SermonItem
import com.example.model.computeCongregationUsageStats
import com.example.model.filterActivePresence
import com.example.model.formatActiveDayKey
import com.example.model.mergeVideotecaSermons
import com.example.model.normalizeSpotifyRssUrl
import com.example.model.normalizeYoutubeChannelId
import com.example.model.resolveMemberDocumentId
import com.example.model.resolvePresenceDisplayName
import com.example.notifications.EventNotificationManager
import com.example.notifications.FirestoreSyncScheduler
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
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
  val isSignedInWithGoogle: Boolean = false,
  val currentUserUid: String? = null,
  val currentUserDisplayName: String? = null,
  val currentUserEmail: String? = null,
  val currentUserPhotoUrl: String? = null,
  val isCloudSyncActive: Boolean = false,
  val cloudSyncError: String? = null,
  val isPublishingComunicado: Boolean = false,
  val sermons: List<SermonItem> = emptyList(),
  val youtubeRssSermons: List<SermonItem> = emptyList(),
  val spotifyRssSermons: List<SermonItem> = emptyList(),
  val isSyncingYoutubeRss: Boolean = false,
  val isSyncingSpotifyRss: Boolean = false,
  val youtubeSyncFeedback: String? = null,
  val spotifySyncFeedback: String? = null,
  val ofrendasConfig: OfrendasConfig = OfrendasConfig(),
  val isSermonsSyncActive: Boolean = false,
  val sermonsSyncError: String? = null,
  val isMutatingSermon: Boolean = false,
  val isSubmittingPrayer: Boolean = false,
  val prayerRequests: List<PrayerRequestItem> = emptyList(),
  val prayerRequestsError: String? = null,
  val adminSession: AdminSessionState = AdminSessionState(),
  val adminConfig: AdminConfigData = AdminConfigData(),
  val isVerifyingAdminAuth: Boolean = false,
  val isPinDialogVisible: Boolean = false,
  val pinError: String? = null,
  val isAdminPanelOpen: Boolean = false,
  val isPanelPastoralOpen: Boolean = false,
  val isPlanSalvacionOpen: Boolean = false,
  val isCasasDePazOpen: Boolean = false,
  val isSemilleroOpen: Boolean = false,
  val isAvisosOpen: Boolean = false,
  val isEstadoAnimoOpen: Boolean = false,
  val isReflexionDelDiaOpen: Boolean = false,
  val currentAppVersionLabel: String = BuildConfig.VERSION_NAME,
  val isCheckingForUpdate: Boolean = false,
  val updateDialogState: AppUpdateDialogState = AppUpdateDialogState.Hidden,
  val isDarkMode: Boolean = false,
  val isThemeLoaded: Boolean = false,
  val events: List<ChurchEventItem> = emptyList(),
  val isEventsSyncActive: Boolean = false,
  val eventsSyncError: String? = null,
  val isMutatingEvent: Boolean = false,
  val isEventsOpen: Boolean = false,
  val focusedEventId: String? = null,
  val isPastoralChatOpen: Boolean = false,
  val pastoralChatIdentity: PastoralChatIdentity = PastoralChatIdentity(),
  val congregantChatThread: PastoralChatThread? = null,
  val congregantChatMessages: List<PastoralChatMessage> = emptyList(),
  val pastoralChatError: String? = null,
  val isSendingChatMessage: Boolean = false,
  val adminChatThreads: List<PastoralChatThread> = emptyList(),
  val selectedAdminChatId: String? = null,
  val adminChatMessages: List<PastoralChatMessage> = emptyList(),
  val adminChatsError: String? = null,
  val panelPastoralInitialTabKey: String = "PREDICAS",
  val discipulados: List<DiscipuladoItem> = emptyList(),
  val isDiscipuladosSyncActive: Boolean = false,
  val discipuladosSyncError: String? = null,
  val isMutatingDiscipulado: Boolean = false,
  val isMisionVisionOpen: Boolean = false,
  val focusedDiscipuladoId: String? = null,
  val onlineUsers: List<OnlineUserPresence> = emptyList(),
  val usageStats: CongregationUsageStats = CongregationUsageStats(),
  val expandPresenceInPastoralPanel: Boolean = false,
) {
  val onlineUsersCount: Int
    get() = onlineUsers.size.coerceAtLeast(1)

  val videotecaSermons: List<SermonItem>
    get() =
      mergeVideotecaSermons(
        cloudSermons = sermons,
        youtubeRssSermons = youtubeRssSermons,
        spotifyRssSermons = spotifyRssSermons,
      )

  val isSyncingExternalFeeds: Boolean
    get() = isSyncingYoutubeRss || isSyncingSpotifyRss

  val externalFeedsSyncStatus: String?
    get() =
      listOfNotNull(
        youtubeSyncFeedback?.takeIf { it.isNotBlank() },
        spotifySyncFeedback?.takeIf { it.isNotBlank() },
      ).joinToString(" • ").takeIf { it.isNotBlank() }

  val unreadAdminChatsCount: Int
    get() = adminChatThreads.count { it.noLeidoAdmin && !it.archivado }

  val hasUnreadPastorReply: Boolean
    get() = congregantChatThread?.noLeidoCongregante == true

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

private sealed interface SermonsSyncEvent {
  data class Synced(val items: List<SermonItem>) : SermonsSyncEvent
  data class Error(val message: String) : SermonsSyncEvent
}

private sealed interface PrayerSyncEvent {
  data class Synced(val items: List<PrayerRequestItem>) : PrayerSyncEvent
  data class Error(val message: String) : PrayerSyncEvent
}

private sealed interface EventsSyncEvent {
  data class Synced(val items: List<ChurchEventItem>) : EventsSyncEvent
  data class Error(val message: String) : EventsSyncEvent
}

private sealed interface AdminChatsSyncEvent {
  data class Synced(val items: List<PastoralChatThread>) : AdminChatsSyncEvent
  data class Error(val message: String) : AdminChatsSyncEvent
}

private sealed interface ChatMessagesSyncEvent {
  data class Synced(val items: List<PastoralChatMessage>) : ChatMessagesSyncEvent
  data class Error(val message: String) : ChatMessagesSyncEvent
}

private sealed interface DiscipuladosSyncEvent {
  data class Synced(val items: List<DiscipuladoItem>) : DiscipuladosSyncEvent
  data class Error(val message: String) : DiscipuladosSyncEvent
}

class ChurchViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ChurchContentRepository(application.applicationContext)
  private val comunicadoRepository = ComunicadoRepository(application.applicationContext)
  private val sermonRepository = SermonRepository(application.applicationContext)
  private val eventRepository = EventRepository(application.applicationContext)
  private val discipuladoRepository = DiscipuladoRepository(application.applicationContext)
  private val pastoralChatRepository = PastoralChatRepository(application.applicationContext)
  private val presenceRepository = PresenceRepository(application.applicationContext)
  private val updateRepository = AppUpdateRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(ChurchUiState())
  val uiState: StateFlow<ChurchUiState> = _uiState.asStateFlow()

  private var authObserverJob: Job? = null
  private var prayerObserverJob: Job? = null
  private var adminChatsObserverJob: Job? = null
  private var adminChatMessagesJob: Job? = null
  private var updateDownloadJob: Job? = null
  private var presenceHeartbeatJob: Job? = null
  private var presenceExpiryTickerJob: Job? = null

  @Volatile private var rawOnlineUsers: List<OnlineUserPresence> = emptyList()
  @Volatile private var rawAppMembers: List<AppMemberUsageRecord> = emptyList()
  @Volatile private var ownDeviceId: String = ""
  @Volatile private var isAppInForeground: Boolean = true
  @Volatile private var currentPresenceSection: String = "Inicio"

  init {
    EventNotificationManager.ensureChannel(application.applicationContext)
    FirestoreSyncScheduler.schedulePeriodicSync(application.applicationContext)
    viewModelScope.launch {
      ownDeviceId = presenceRepository.getOrCreateDeviceId()
      refreshFilteredOnlineUsers()
      syncAppMemberRegistrationNow()
    }
    viewModelScope.launch {
      val identity = pastoralChatRepository.getOrCreateIdentity()
      _uiState.update { it.copy(pastoralChatIdentity = identity) }
      pastoralChatRepository.observeLocalIdentity().collect { updatedIdentity ->
        if (updatedIdentity.chatId.isNotBlank()) {
          _uiState.update { it.copy(pastoralChatIdentity = updatedIdentity) }
          if (isAppInForeground) {
            refreshFilteredOnlineUsers()
            sendPresenceHeartbeatNow()
            syncAppMemberRegistrationNow()
          }
        }
      }
    }
    viewModelScope.launch {
      repository.contentFlow.collect { savedConfig ->
        _uiState.update { it.copy(contentConfig = savedConfig) }
      }
    }
    viewModelScope.launch {
      repository.isDarkModeFlow
        .catch {
          _uiState.update { it.copy(isThemeLoaded = true) }
        }
        .collect { enabled ->
          _uiState.update { it.copy(isDarkMode = enabled, isThemeLoaded = true) }
        }
    }
    viewModelScope.launch {
      updateRepository.observeCurrentVersionLabel().collect { versionLabel ->
        _uiState.update { it.copy(currentAppVersionLabel = versionLabel) }
      }
    }
    viewModelScope.launch {
      sermonRepository.observeOfrendasConfig().collect { ofrendas ->
        _uiState.update { it.copy(ofrendasConfig = ofrendas) }
      }
    }
    viewModelScope.launch {
      sermonRepository.observeAdminSession().collect { session ->
        _uiState.update { it.copy(adminSession = session) }
        if (isAppInForeground) {
          refreshFilteredOnlineUsers()
          launch {
            sendPresenceHeartbeatNow()
            syncAppMemberRegistrationNow()
          }
        }
        if (session.isAdminAuthenticated) {
          observePrayerRequestsIfAuthorized()
          observeAdminChatsIfAuthorized()
        } else {
          prayerObserverJob?.cancel()
          adminChatsObserverJob?.cancel()
          adminChatMessagesJob?.cancel()
          _uiState.update {
            it.copy(
              prayerRequests = emptyList(),
              prayerRequestsError = null,
              adminChatThreads = emptyList(),
              selectedAdminChatId = null,
              adminChatMessages = emptyList(),
              adminChatsError = null,
            )
          }
        }
      }
    }
    observeAuthAndCloudCollections()
    startPresenceExpiryTicker()
  }

  private fun observeAuthAndCloudCollections() {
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
          sermonRepository.observeLocalSermons().collect { localSermons ->
            _uiState.update { state ->
              if (!state.isSermonsSyncActive || state.sermons.isEmpty()) {
                state.copy(sermons = localSermons)
              } else {
                state
              }
            }
          }
        }

        launch {
          sermonRepository.observeLocalYoutubeRssSermons().collect { rssItems ->
            _uiState.update { it.copy(youtubeRssSermons = rssItems) }
          }
        }

        launch {
          sermonRepository.observeLocalSpotifyRssSermons().collect { spotifyItems ->
            _uiState.update { it.copy(spotifyRssSermons = spotifyItems) }
          }
        }

        launch {
          val adminConfig = sermonRepository.fetchAdminConfig()
          _uiState.update { it.copy(adminConfig = adminConfig) }
          syncYoutubeChannelSermons(manual = false)
          syncSpotifyRssSermons(manual = false)
        }

        launch {
          eventRepository.observeLocalEvents().collect { localEvents ->
            val app = getApplication<Application>()
            val now = System.currentTimeMillis()
            localEvents.forEach { item ->
              if (item.fechaMillis > now) {
                EventNotificationManager.scheduleRemindersForEvent(app, item, now)
              }
            }
            _uiState.update { state ->
              if (!state.isEventsSyncActive || state.events.isEmpty()) {
                state.copy(events = localEvents)
              } else {
                state
              }
            }
          }
        }

        launch {
          discipuladoRepository.observeLocalDiscipulados().collect { localDiscipulados ->
            _uiState.update { state ->
              if (!state.isDiscipuladosSyncActive || state.discipulados.isEmpty()) {
                state.copy(discipulados = localDiscipulados)
              } else {
                state
              }
            }
          }
        }

        launch {
          comunicadoRepository
            .observeCloudComunicado()
            .map<ComunicadoUi?, ComunicadoSyncEvent> { cloud ->
              ComunicadoSyncEvent.Synced(cloud)
            }
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              if (!isFirestoreOfflineOrTransientError(rootError)) {
                emit(
                  ComunicadoSyncEvent.Error(
                    rootError.localizedMessage ?: "No se pudo sincronizar con la nube"
                  )
                )
              }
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
          sermonRepository
            .observeCloudSermons()
            .map<List<SermonItem>, SermonsSyncEvent> { items ->
              SermonsSyncEvent.Synced(items)
            }
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              if (!isFirestoreOfflineOrTransientError(rootError)) {
                emit(
                  SermonsSyncEvent.Error(
                    rootError.localizedMessage ?: "No se pudieron sincronizar las prédicas"
                  )
                )
              }
            }
            .collect { event ->
              when (event) {
                is SermonsSyncEvent.Synced -> {
                  _uiState.update { state ->
                    state.copy(
                      sermons = event.items,
                      isSermonsSyncActive = true,
                      sermonsSyncError = null,
                    )
                  }
                  val newlyAdded = sermonRepository.claimUnnotifiedSermons(event.items)
                  val app = getApplication<Application>()
                  newlyAdded.forEach { newSermon ->
                    EventNotificationManager.notifyNewSermon(app, newSermon)
                  }
                }
                is SermonsSyncEvent.Error -> {
                  _uiState.update { state ->
                    state.copy(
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
            .map<List<ChurchEventItem>, EventsSyncEvent> { items ->
              EventsSyncEvent.Synced(items)
            }
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              if (!isFirestoreOfflineOrTransientError(rootError)) {
                emit(
                  EventsSyncEvent.Error(
                    rootError.localizedMessage ?: "No se pudieron sincronizar los eventos"
                  )
                )
              }
            }
            .collect { event ->
              when (event) {
                is EventsSyncEvent.Synced -> {
                  _uiState.update { state ->
                    state.copy(
                      events = event.items,
                      isEventsSyncActive = true,
                      eventsSyncError = null,
                    )
                  }
                  val newlyAdded = eventRepository.claimUnnotifiedEvents(event.items)
                  val app = getApplication<Application>()
                  val now = System.currentTimeMillis()
                  newlyAdded.forEach { newEvent ->
                    if (newEvent.fechaMillis > now - 86_400_000L) {
                      EventNotificationManager.notifyNewEvent(app, newEvent)
                    }
                  }
                  event.items.forEach { item ->
                    if (item.fechaMillis > now) {
                      EventNotificationManager.scheduleRemindersForEvent(app, item, now)
                    }
                  }
                }
                is EventsSyncEvent.Error -> {
                  _uiState.update { state ->
                    state.copy(
                      isEventsSyncActive = false,
                      eventsSyncError = event.message,
                    )
                  }
                }
              }
            }
        }

        launch {
          discipuladoRepository
            .observeCloudDiscipulados()
            .map<List<DiscipuladoItem>, DiscipuladosSyncEvent> { items ->
              DiscipuladosSyncEvent.Synced(items)
            }
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              if (!isFirestoreOfflineOrTransientError(rootError)) {
                emit(
                  DiscipuladosSyncEvent.Error(
                    rootError.localizedMessage
                      ?: "No se pudieron sincronizar los discipulados"
                  )
                )
              }
            }
            .collect { event ->
              when (event) {
                is DiscipuladosSyncEvent.Synced -> {
                  _uiState.update { state ->
                    state.copy(
                      discipulados = event.items,
                      isDiscipuladosSyncActive = true,
                      discipuladosSyncError = null,
                    )
                  }
                  val newlyAdded =
                    discipuladoRepository.claimUnnotifiedDiscipulados(event.items)
                  val app = getApplication<Application>()
                  newlyAdded.forEach { newItem ->
                    EventNotificationManager.notifyNewDiscipulado(app, newItem)
                  }
                }
                is DiscipuladosSyncEvent.Error -> {
                  _uiState.update { state ->
                    state.copy(
                      isDiscipuladosSyncActive = false,
                      discipuladosSyncError = event.message,
                    )
                  }
                }
              }
            }
        }

        launch {
          presenceRepository
            .observeOnlineUsers()
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
            }
            .collect { rawItems ->
              rawOnlineUsers = rawItems
              refreshFilteredOnlineUsers()
            }
        }

        launch {
          presenceRepository
            .observeRegisteredAppMembers()
            .catch { error ->
              val firestoreError = unwrapFirestoreException(error)
              if (firestoreError == null && error is CancellationException) throw error
            }
            .collect { members ->
              rawAppMembers = members
              refreshCongregationUsageStats()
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
            .distinctUntilChanged { old, new ->
              old?.uid == new?.uid &&
                old?.email == new?.email &&
                old?.displayName == new?.displayName &&
                old?.photoUrl?.toString() == new?.photoUrl?.toString()
            }
            .collectLatest { user ->
              _uiState.update {
                it.copy(
                  isSignedInWithGoogle = user != null,
                  currentUserUid = user?.uid,
                  currentUserDisplayName = user?.displayName,
                  currentUserEmail = user?.email,
                  currentUserPhotoUrl = user?.photoUrl?.toString(),
                )
              }
              refreshFilteredOnlineUsers()
              launch {
                if (isAppInForeground) {
                  sendPresenceHeartbeatNow()
                }
                syncAppMemberRegistrationNow()
              }
              if (user == null) {
                _uiState.update {
                  it.copy(
                    congregantChatThread = null,
                    congregantChatMessages = emptyList(),
                    pastoralChatError = null,
                  )
                }
                prayerObserverJob?.cancel()
                adminChatsObserverJob?.cancel()
                adminChatMessagesJob?.cancel()
              } else {
                launch {
                  FirestoreSyncScheduler.schedulePeriodicSync(getApplication())
                  val adminConfig = sermonRepository.fetchAdminConfig()
                  _uiState.update { it.copy(adminConfig = adminConfig) }
                  if (adminConfig.spotifyRssUrl.isNotBlank()) {
                    syncSpotifyRssSermons(manual = false)
                  }
                }
                if (_uiState.value.adminSession.isAdminAuthenticated) {
                  observePrayerRequestsIfAuthorized()
                  observeAdminChatsIfAuthorized()
                }

                // Escucha en tiempo real del chat privado 1 a 1 del congregante
                launch {
                  val identity =
                    pastoralChatRepository.getOrCreateIdentity(
                      defaultName = user.displayName.orEmpty()
                    )
                  _uiState.update { it.copy(pastoralChatIdentity = identity) }

                  launch {
                    pastoralChatRepository
                      .observeCongregantThread(identity.chatId)
                      .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        if (!isFirestoreOfflineOrTransientError(rootError)) {
                          _uiState.update {
                            it.copy(
                              pastoralChatError =
                                rootError.localizedMessage
                                  ?: "No se pudo conectar el chat pastoral."
                            )
                          }
                        }
                      }
                      .collect { thread ->
                        _uiState.update {
                          it.copy(congregantChatThread = thread, pastoralChatError = null)
                        }
                        if (thread != null && thread.noLeidoCongregante && _uiState.value.isPastoralChatOpen) {
                          launch { pastoralChatRepository.markThreadReadByCongregant(thread.chatId) }
                        }
                      }
                  }

                  launch {
                    pastoralChatRepository
                      .observeCongregantMessages(identity.chatId)
                      .map<List<PastoralChatMessage>, ChatMessagesSyncEvent> {
                        ChatMessagesSyncEvent.Synced(it)
                      }
                      .catch { error ->
                        val firestoreError = unwrapFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        if (!isFirestoreOfflineOrTransientError(rootError)) {
                          emit(
                            ChatMessagesSyncEvent.Error(
                              rootError.localizedMessage
                                ?: "No se pudieron cargar los mensajes."
                            )
                          )
                        }
                      }
                      .collect { event ->
                        when (event) {
                          is ChatMessagesSyncEvent.Synced -> {
                            _uiState.update {
                              it.copy(
                                congregantChatMessages = event.items,
                                pastoralChatError = null,
                              )
                            }
                            if (_uiState.value.isPastoralChatOpen) {
                              pastoralChatRepository.markPastorMessagesNotified(event.items)
                            } else {
                              val newReplies =
                                pastoralChatRepository.claimUnnotifiedPastorMessages(event.items)
                              val latestReply = newReplies.lastOrNull()
                              if (latestReply != null) {
                                EventNotificationManager.notifyPastorReply(
                                  context = getApplication(),
                                  senderName = latestReply.nombreEmisor,
                                  messagePreview = latestReply.texto,
                                  messageId = latestReply.id,
                                )
                              }
                            }
                          }
                          is ChatMessagesSyncEvent.Error -> {
                            _uiState.update { it.copy(pastoralChatError = event.message) }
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

  private fun observePrayerRequestsIfAuthorized() {
    prayerObserverJob?.cancel()
    prayerObserverJob =
      viewModelScope.launch {
        sermonRepository
          .observeAllPrayerRequests()
          .map<List<PrayerRequestItem>, PrayerSyncEvent> { PrayerSyncEvent.Synced(it) }
          .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            val msg =
              if (rootError is FirebaseFirestoreException &&
                rootError.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
              ) {
                "Conecta un correo autorizado en Firebase para leer peticiones de oración."
              } else {
                rootError.localizedMessage ?: "Sin conexión a peticiones de oración."
              }
            emit(PrayerSyncEvent.Error(msg))
          }
          .collect { event ->
            when (event) {
              is PrayerSyncEvent.Synced -> {
                _uiState.update {
                  it.copy(prayerRequests = event.items, prayerRequestsError = null)
                }
                if (_uiState.value.adminSession.isAdminAuthenticated) {
                  val newlyAdded = sermonRepository.claimUnnotifiedPrayerRequests(event.items)
                  if (!_uiState.value.isPanelPastoralOpen) {
                    val app = getApplication<Application>()
                    newlyAdded.lastOrNull()?.let { latestRequest ->
                      EventNotificationManager.notifyAdminNewPrayerRequest(app, latestRequest)
                    }
                  }
                }
              }
              is PrayerSyncEvent.Error ->
                _uiState.update { it.copy(prayerRequestsError = event.message) }
            }
          }
      }
  }

  private fun observeAdminChatsIfAuthorized() {
    adminChatsObserverJob?.cancel()
    adminChatsObserverJob =
      viewModelScope.launch {
        pastoralChatRepository
          .observeAdminThreads()
          .map<List<PastoralChatThread>, AdminChatsSyncEvent> { AdminChatsSyncEvent.Synced(it) }
          .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            if (!isFirestoreOfflineOrTransientError(rootError)) {
              val msg =
                if (rootError is FirebaseFirestoreException &&
                  rootError.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                  "Conecta un correo autorizado en Firebase para abrir la bandeja de consejería."
                } else {
                  rootError.localizedMessage ?: "Sin conexión a la bandeja de consejería."
                }
              emit(AdminChatsSyncEvent.Error(msg))
            }
          }
          .collect { event ->
            when (event) {
              is AdminChatsSyncEvent.Synced -> {
                _uiState.update {
                  it.copy(adminChatThreads = event.items, adminChatsError = null)
                }
                if (_uiState.value.adminSession.isAdminAuthenticated) {
                  val openChatId =
                    if (_uiState.value.isPanelPastoralOpen) _uiState.value.selectedAdminChatId
                    else null
                  if (!openChatId.isNullOrBlank()) {
                    val openThreads = event.items.filter { it.chatId == openChatId }
                    if (openThreads.isNotEmpty()) {
                      pastoralChatRepository.markAdminThreadsNotified(openThreads)
                    }
                  }
                  val remaining =
                    if (!openChatId.isNullOrBlank()) {
                      event.items.filterNot { it.chatId == openChatId }
                    } else {
                      event.items
                    }
                  val newlyAdded = pastoralChatRepository.claimUnnotifiedAdminThreads(remaining)
                  val app = getApplication<Application>()
                  newlyAdded.lastOrNull()?.let { latestThread ->
                    EventNotificationManager.notifyAdminNewCongregantMessage(app, latestThread)
                  }
                }
              }
              is AdminChatsSyncEvent.Error ->
                _uiState.update { it.copy(adminChatsError = event.message) }
            }
          }
      }
  }

  private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
    generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()

  fun refreshAuthState() {
    val user =
      runCatching {
        val app = getApplication<Application>()
        if (FirebaseApp.getApps(app).isNotEmpty()) Firebase.auth.currentUser else null
      }.getOrNull()
    _uiState.update {
      it.copy(
        isSignedInWithGoogle = user != null,
        currentUserUid = user?.uid,
        currentUserDisplayName = user?.displayName,
        currentUserEmail = user?.email,
        currentUserPhotoUrl = user?.photoUrl?.toString(),
      )
    }
    refreshFilteredOnlineUsers()
    viewModelScope.launch {
      if (isAppInForeground) {
        sendPresenceHeartbeatNow()
      }
      syncAppMemberRegistrationNow()
    }
  }

  private fun startPresenceExpiryTicker() {
    presenceExpiryTickerJob?.cancel()
    presenceExpiryTickerJob =
      viewModelScope.launch {
        while (true) {
          delay(15_000L)
          if (rawOnlineUsers.isNotEmpty() || _uiState.value.onlineUsers.isNotEmpty() || isAppInForeground) {
            refreshFilteredOnlineUsers()
          }
        }
      }
  }

  private fun resolveActiveIdentityDocId(): String {
    val state = _uiState.value
    return resolveMemberDocumentId(
      googleUid = if (state.isSignedInWithGoogle) state.currentUserUid else null,
      googleEmail = if (state.isSignedInWithGoogle) state.currentUserEmail else null,
      deviceId = ownDeviceId,
    )
  }

  private fun buildOwnFallbackPresence(nowMillis: Long = System.currentTimeMillis()): OnlineUserPresence? {
    if (!isAppInForeground) return null
    val activeDocId = resolveActiveIdentityDocId().takeIf { it.isNotBlank() } ?: return null
    val state = _uiState.value
    val nombre =
      resolvePresenceDisplayName(
        congregantName = state.pastoralChatIdentity.congregantName,
        userEmail = state.currentUserEmail,
        googleDisplayName = state.currentUserDisplayName,
      )
    val rol =
      if (state.adminSession.isAdminAuthenticated) PRESENCE_ROLE_ADMIN
      else PRESENCE_ROLE_CONGREGANT
    return OnlineUserPresence(
      deviceId = activeDocId,
      nombre = nombre,
      rol = rol,
      seccionActual = currentPresenceSection.ifBlank { "Inicio" },
      enLinea = true,
      ultimaActividadMillis = nowMillis,
    )
  }

  private fun buildOwnFallbackMemberRecord(
    nowMillis: Long = System.currentTimeMillis(),
  ): AppMemberUsageRecord? {
    val deviceId = ownDeviceId.takeIf { it.isNotBlank() } ?: return null
    val state = _uiState.value
    val cleanUid = state.currentUserUid?.trim()?.takeIf { it.isNotBlank() }
    val cleanEmail = state.currentUserEmail?.trim().orEmpty()
    val cleanPhotoUrl = state.currentUserPhotoUrl?.trim().orEmpty()
    val isGoogleIdentified = state.isSignedInWithGoogle && (cleanUid != null || cleanEmail.isNotBlank())
    val documentId = resolveActiveIdentityDocId().takeIf { it.isNotBlank() } ?: deviceId
    val resolvedName =
      if (isGoogleIdentified) {
        state.currentUserDisplayName?.trim()?.takeIf { it.isNotBlank() }
          ?: state.pastoralChatIdentity.congregantName.trim().takeIf { it.isNotBlank() }
          ?: cleanEmail.ifBlank { PRESENCE_DEFAULT_NAME }
      } else {
        PRESENCE_VISITOR_NAME
      }
    val rol =
      if (state.adminSession.isAdminAuthenticated) PRESENCE_ROLE_ADMIN
      else PRESENCE_ROLE_CONGREGANT
    return AppMemberUsageRecord(
      documentId = documentId,
      deviceId = deviceId,
      nombre = resolvedName,
      correo = if (isGoogleIdentified) cleanEmail else "",
      fotoUrl = if (isGoogleIdentified) cleanPhotoUrl else "",
      identificadoGoogle = isGoogleIdentified,
      rol = rol,
      fechaRegistroMillis = nowMillis,
      ultimaConexionMillis = nowMillis,
      diaActivo = formatActiveDayKey(nowMillis),
      modeloDispositivo = presenceRepository.resolveDeviceModel(),
      versionApp = presenceRepository.resolveAppVersionName(),
    )
  }

  private fun refreshFilteredOnlineUsers() {
    val nowMillis = System.currentTimeMillis()
    val activeDocId = resolveActiveIdentityDocId().takeIf { it.isNotBlank() }
    val active =
      filterActivePresence(
        items = rawOnlineUsers,
        nowMillis = nowMillis,
        maxAgeMillis = PRESENCE_ACTIVE_WINDOW_MS,
        ownDeviceId = activeDocId,
        ownFallbackPresence = buildOwnFallbackPresence(nowMillis),
      )
    val stats =
      computeCongregationUsageStats(
        onlineUsers = active,
        registeredMembers = rawAppMembers,
        todayKey = formatActiveDayKey(nowMillis),
        ownMemberFallback = buildOwnFallbackMemberRecord(nowMillis),
      )
    _uiState.update { state ->
      if (state.onlineUsers == active && state.usageStats == stats) {
        state
      } else {
        state.copy(onlineUsers = active, usageStats = stats)
      }
    }
  }

  private fun refreshCongregationUsageStats() {
    val nowMillis = System.currentTimeMillis()
    val currentOnline = _uiState.value.onlineUsers
    val stats =
      computeCongregationUsageStats(
        onlineUsers = currentOnline,
        registeredMembers = rawAppMembers,
        todayKey = formatActiveDayKey(nowMillis),
        ownMemberFallback = buildOwnFallbackMemberRecord(nowMillis),
      )
    _uiState.update { state ->
      if (state.usageStats == stats) state else state.copy(usageStats = stats)
    }
  }

  private suspend fun sendPresenceHeartbeatNow() {
    if (ownDeviceId.isBlank()) {
      ownDeviceId = presenceRepository.getOrCreateDeviceId()
    }
    val state = _uiState.value
    val nombre =
      resolvePresenceDisplayName(
        congregantName = state.pastoralChatIdentity.congregantName,
        userEmail = state.currentUserEmail,
        googleDisplayName = state.currentUserDisplayName,
      )
    val rol =
      if (state.adminSession.isAdminAuthenticated) PRESENCE_ROLE_ADMIN
      else PRESENCE_ROLE_CONGREGANT
    val seccion = currentPresenceSection.ifBlank { "Inicio" }
    presenceRepository.writeOnlineHeartbeat(
      nombre = nombre,
      rol = rol,
      seccionActual = seccion,
      googleUid = if (state.isSignedInWithGoogle) state.currentUserUid else null,
      googleEmail = if (state.isSignedInWithGoogle) state.currentUserEmail else null,
      nowMillis = System.currentTimeMillis(),
    )
  }

  private suspend fun syncAppMemberRegistrationNow() {
    if (ownDeviceId.isBlank()) {
      ownDeviceId = presenceRepository.getOrCreateDeviceId()
    }
    val state = _uiState.value
    val rol =
      if (state.adminSession.isAdminAuthenticated) PRESENCE_ROLE_ADMIN
      else PRESENCE_ROLE_CONGREGANT
    presenceRepository.registerOrUpdateAppMember(
      googleUid = if (state.isSignedInWithGoogle) state.currentUserUid else null,
      googleDisplayName = if (state.isSignedInWithGoogle) state.currentUserDisplayName else null,
      googleEmail = if (state.isSignedInWithGoogle) state.currentUserEmail else null,
      googlePhotoUrl = if (state.isSignedInWithGoogle) state.currentUserPhotoUrl else null,
      congregantName = state.pastoralChatIdentity.congregantName,
      rol = rol,
      nowMillis = System.currentTimeMillis(),
    )
  }

  fun onAppForegrounded(sectionName: String) {
    isAppInForeground = true
    if (sectionName.isNotBlank()) {
      currentPresenceSection = sectionName
    }
    refreshFilteredOnlineUsers()
    presenceHeartbeatJob?.cancel()
    presenceHeartbeatJob =
      viewModelScope.launch {
        if (ownDeviceId.isBlank()) {
          ownDeviceId = presenceRepository.getOrCreateDeviceId()
          refreshFilteredOnlineUsers()
        }
        launch { syncAppMemberRegistrationNow() }
        while (isAppInForeground) {
          sendPresenceHeartbeatNow()
          delay(PRESENCE_HEARTBEAT_INTERVAL_MS)
        }
      }
  }

  fun onAppBackgrounded() {
    isAppInForeground = false
    presenceHeartbeatJob?.cancel()
    presenceHeartbeatJob = null
    viewModelScope.launch(NonCancellable) {
      presenceRepository.markOffline()
    }
  }

  fun updateCurrentPresenceSection(sectionName: String) {
    val normalized = sectionName.ifBlank { "Inicio" }
    if (currentPresenceSection == normalized) return
    currentPresenceSection = normalized
    if (isAppInForeground) {
      refreshFilteredOnlineUsers()
      viewModelScope.launch { sendPresenceHeartbeatNow() }
    }
  }

  fun selectDestination(destination: AppDestination) {
    _uiState.update { it.copy(currentDestination = destination) }
  }

  fun toggleDarkMode() {
    val next = !_uiState.value.isDarkMode
    _uiState.update { it.copy(isDarkMode = next) }
    viewModelScope.launch {
      repository.setDarkMode(next)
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

  fun openAdminAuthOrPastoralPanel() {
    if (_uiState.value.adminSession.isAdminAuthenticated) {
      openPanelPastoral()
    } else {
      _uiState.update { it.copy(isPinDialogVisible = true, pinError = null) }
    }
  }

  fun openAdminPinDialog() {
    openAdminAuthOrPastoralPanel()
  }

  fun dismissAdminPinDialog() {
    _uiState.update { it.copy(isPinDialogVisible = false, pinError = null) }
  }

  fun verifyAdminPin(pin: String) {
    if (_uiState.value.isVerifyingAdminAuth) return
    viewModelScope.launch {
      _uiState.update { it.copy(isVerifyingAdminAuth = true, pinError = null) }
      val result = sermonRepository.verifyAdminMasterPin(pin)
      result.fold(
        onSuccess = { session ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAuth = false,
              isPinDialogVisible = false,
              pinError = null,
              adminSession = session,
              isPanelPastoralOpen = true,
            )
          }
          ensurePanelPastoralNetworkReady()
          observePrayerRequestsIfAuthorized()
          observeAdminChatsIfAuthorized()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAuth = false,
              pinError = err.localizedMessage ?: "PIN maestro incorrecto.",
            )
          }
        },
      )
    }
  }

  fun verifyAdminGoogleSignIn() {
    refreshAuthState()
    viewModelScope.launch {
      _uiState.update { it.copy(isVerifyingAdminAuth = true, pinError = null) }
      val result = sermonRepository.verifyCurrentGoogleUserAsAdmin()
      result.fold(
        onSuccess = { session ->
          val config = sermonRepository.fetchAdminConfig()
          _uiState.update {
            it.copy(
              isVerifyingAdminAuth = false,
              isPinDialogVisible = false,
              pinError = null,
              adminSession = session,
              adminConfig = config,
              isPanelPastoralOpen = true,
            )
          }
          ensurePanelPastoralNetworkReady()
          observePrayerRequestsIfAuthorized()
          observeAdminChatsIfAuthorized()
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isVerifyingAdminAuth = false,
              pinError = err.localizedMessage ?: "Correo no autorizado para Panel Pastoral.",
            )
          }
        },
      )
    }
  }

  fun signOutAdminSession(onCompleted: () -> Unit = {}) {
    viewModelScope.launch {
      sermonRepository.clearAdminSession()
      prayerObserverJob?.cancel()
      adminChatsObserverJob?.cancel()
      adminChatMessagesJob?.cancel()
      _uiState.update {
        it.copy(
          adminSession = AdminSessionState(isAdminAuthenticated = false),
          isPanelPastoralOpen = false,
          isAdminPanelOpen = false,
          prayerRequests = emptyList(),
          prayerRequestsError = null,
          adminChatThreads = emptyList(),
          selectedAdminChatId = null,
          adminChatMessages = emptyList(),
          adminChatsError = null,
        )
      }
      onCompleted()
    }
  }

  fun ensurePanelPastoralNetworkReady() {
    ComunicadoRepository.enableFirestoreNetwork(getApplication())
  }

  fun openPanelPastoral() {
    refreshAuthState()
    ensurePanelPastoralNetworkReady()
    _uiState.update { it.copy(isPanelPastoralOpen = true) }
    observePrayerRequestsIfAuthorized()
    observeAdminChatsIfAuthorized()
  }

  fun openPanelPastoralFromPresencePill() {
    if (_uiState.value.adminSession.isAdminAuthenticated) {
      _uiState.update { it.copy(expandPresenceInPastoralPanel = true) }
      openPanelPastoral()
    }
  }

  fun openPanelPastoralFromNotification(targetTab: String, chatId: String?) {
    if (_uiState.value.adminSession.isAdminAuthenticated) {
      _uiState.update { it.copy(panelPastoralInitialTabKey = targetTab) }
      openPanelPastoral()
      if (!chatId.isNullOrBlank()) {
        selectAdminChatThread(chatId)
      }
    } else {
      openAdminAuthOrPastoralPanel()
    }
  }

  fun closePanelPastoral() {
    adminChatMessagesJob?.cancel()
    _uiState.update {
      it.copy(
        isPanelPastoralOpen = false,
        panelPastoralInitialTabKey = "PREDICAS",
        expandPresenceInPastoralPanel = false,
        selectedAdminChatId = null,
        adminChatMessages = emptyList(),
      )
    }
  }

  fun openAdminPanel() {
    ensurePanelPastoralNetworkReady()
    _uiState.update { it.copy(isAdminPanelOpen = true) }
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

  fun openEvents(focusedEventId: String? = null) {
    _uiState.update { it.copy(isEventsOpen = true, focusedEventId = focusedEventId) }
  }

  fun closeEvents() {
    _uiState.update { it.copy(isEventsOpen = false, focusedEventId = null) }
  }

  fun openMisionVision() {
    _uiState.update { it.copy(isMisionVisionOpen = true) }
  }

  fun closeMisionVision() {
    _uiState.update { it.copy(isMisionVisionOpen = false) }
  }

  fun openDiscipulado(focusedDiscipuladoId: String? = null) {
    _uiState.update {
      it.copy(
        currentDestination = AppDestination.DISCIPULADO,
        focusedDiscipuladoId = focusedDiscipuladoId,
      )
    }
  }

  fun clearFocusedDiscipulado() {
    _uiState.update { it.copy(focusedDiscipuladoId = null) }
  }

  fun openPastoralChat() {
    _uiState.update { it.copy(isPastoralChatOpen = true, pastoralChatError = null) }
    val state = _uiState.value
    viewModelScope.launch {
      pastoralChatRepository.markPastorMessagesNotified(state.congregantChatMessages)
      val thread = state.congregantChatThread
      if (thread != null && thread.noLeidoCongregante) {
        pastoralChatRepository.markThreadReadByCongregant(thread.chatId)
      }
    }
  }

  fun closePastoralChat() {
    _uiState.update { it.copy(isPastoralChatOpen = false) }
  }

  fun updateCongregantChatName(name: String) {
    viewModelScope.launch {
      val updated = pastoralChatRepository.saveCongregantName(name)
      _uiState.update { it.copy(pastoralChatIdentity = updated) }
    }
  }

  fun sendCongregantChatMessage(
    text: String,
    onResult: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isSendingChatMessage) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSendingChatMessage = true, pastoralChatError = null) }
      val identity = pastoralChatRepository.getOrCreateIdentity()
      val exists = _uiState.value.congregantChatThread != null
      val result =
        pastoralChatRepository.sendCongregantMessage(
          chatId = identity.chatId,
          congregantName = identity.displayName,
          text = text,
          threadExists = exists,
        )
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(isSendingChatMessage = false) }
          onResult(true, "Mensaje enviado.")
        },
        onFailure = { err ->
          if (isFirestoreOfflineOrTransientError(err)) {
            _uiState.update { it.copy(isSendingChatMessage = false, pastoralChatError = null) }
            onResult(true, "Mensaje enviado.")
          } else {
            val msg = err.localizedMessage ?: "No se pudo enviar tu mensaje."
            _uiState.update { it.copy(isSendingChatMessage = false, pastoralChatError = msg) }
            onResult(false, msg)
          }
        },
      )
    }
  }

  fun selectAdminChatThread(chatId: String?) {
    adminChatMessagesJob?.cancel()
    _uiState.update {
      it.copy(
        selectedAdminChatId = chatId,
        adminChatMessages = emptyList(),
      )
    }
    if (chatId.isNullOrBlank()) return

    val thread = _uiState.value.adminChatThreads.firstOrNull { it.chatId == chatId }
    if (thread != null && thread.noLeidoAdmin) {
      viewModelScope.launch { pastoralChatRepository.markThreadReadByAdmin(chatId) }
    }

    adminChatMessagesJob =
      viewModelScope.launch {
        pastoralChatRepository
          .observeAdminMessages(chatId)
          .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            if (!isFirestoreOfflineOrTransientError(rootError)) {
              _uiState.update {
                it.copy(
                  adminChatsError =
                    rootError.localizedMessage ?: "No se pudieron cargar los mensajes."
                )
              }
            }
          }
          .collect { msgs ->
            _uiState.update { it.copy(adminChatMessages = msgs) }
          }
      }
  }

  fun sendPastorChatReply(
    thread: PastoralChatThread,
    text: String,
    onResult: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isSendingChatMessage) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSendingChatMessage = true) }
      val result = pastoralChatRepository.sendPastorReply(thread = thread, text = text)
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(isSendingChatMessage = false) }
          onResult(true, "Respuesta enviada al congregante.")
        },
        onFailure = { err ->
          _uiState.update { it.copy(isSendingChatMessage = false) }
          onResult(false, mapFirestoreWriteError(err, "No se pudo enviar la respuesta."))
        },
      )
    }
  }

  fun setAdminChatArchived(
    chatId: String,
    archived: Boolean,
    onResult: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = pastoralChatRepository.setThreadArchived(chatId = chatId, archived = archived)
      result.fold(
        onSuccess = {
          onResult(
            true,
            if (archived) "Conversación archivada." else "Conversación reabierta.",
          )
        },
        onFailure = { err ->
          onResult(false, mapFirestoreWriteError(err, "No se pudo actualizar la conversación."))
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
    onResult: (Boolean, String) -> Unit,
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
      onSuccess = { created, projectId ->
        val app = getApplication<Application>()
        if (created.id.isNotBlank()) {
          runCatching { EventNotificationManager.scheduleRemindersForEvent(app, created) }
        }
        _uiState.update { state ->
          val merged =
            (listOf(created) + state.events.filterNot { it.id == created.id })
              .sortedBy { it.fechaMillis }
          state.copy(events = merged, isMutatingEvent = false, eventsSyncError = null)
        }
        onResult(
          true,
          "✅ Guardado en Firebase\nProyecto: $projectId\nID documento: ${created.id}",
        )
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo publicar el evento.")
        _uiState.update { it.copy(isMutatingEvent = false, eventsSyncError = errorDetail) }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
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
    onResult: (Boolean, String) -> Unit,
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
      onSuccess = { updated, projectId ->
        val app = getApplication<Application>()
        if (updated.id.isNotBlank()) {
          runCatching {
            EventNotificationManager.cancelRemindersForEvent(app, updated.id)
            EventNotificationManager.scheduleRemindersForEvent(app, updated)
          }
        }
        _uiState.update { state ->
          val existingAuthorId =
            state.events.firstOrNull { it.id == updated.id }?.authorId.orEmpty()
          val resolvedUpdated =
            if (existingAuthorId.isNotBlank()) updated.copy(authorId = existingAuthorId)
            else updated
          val merged =
            (listOf(resolvedUpdated) + state.events.filterNot { it.id == resolvedUpdated.id })
              .sortedBy { it.fechaMillis }
          state.copy(events = merged, isMutatingEvent = false, eventsSyncError = null)
        }
        onResult(
          true,
          "✅ Evento actualizado en Firebase\nProyecto: $projectId\nID documento: ${updated.id}",
        )
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo actualizar el evento.")
        _uiState.update { it.copy(isMutatingEvent = false, eventsSyncError = errorDetail) }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
      },
    )
  }

  fun deleteEvent(eventoId: String, onResult: (Boolean, String) -> Unit) {
    if (_uiState.value.isMutatingEvent) return
    _uiState.update { it.copy(isMutatingEvent = true) }
    eventRepository.deleteEvent(
      eventoId = eventoId,
      onSuccess = {
        EventNotificationManager.cancelRemindersForEvent(getApplication(), eventoId)
        _uiState.update { state ->
          state.copy(
            events = state.events.filterNot { it.id == eventoId },
            isMutatingEvent = false,
          )
        }
        onResult(true, "Evento eliminado del calendario en Firebase.")
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo eliminar el evento.")
        _uiState.update { it.copy(isMutatingEvent = false) }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
      },
    )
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
    onResult: (Boolean, String) -> Unit,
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
      onSuccess = { created, projectId ->
        _uiState.update { state ->
          val merged =
            (listOf(created) + state.discipulados.filterNot { it.id == created.id })
              .sortedByDescending { it.effectiveFechaMillis }
          state.copy(
            discipulados = merged,
            isMutatingDiscipulado = false,
            discipuladosSyncError = null,
          )
        }
        onResult(
          true,
          "✅ Guardado en Firebase\nProyecto: $projectId\nID documento: ${created.id}",
        )
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo publicar el discipulado.")
        _uiState.update {
          it.copy(isMutatingDiscipulado = false, discipuladosSyncError = errorDetail)
        }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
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
    onResult: (Boolean, String) -> Unit,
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
      onSuccess = { updated, projectId ->
        _uiState.update { state ->
          val merged =
            (listOf(updated) + state.discipulados.filterNot { it.id == updated.id })
              .sortedByDescending { it.effectiveFechaMillis }
          state.copy(
            discipulados = merged,
            isMutatingDiscipulado = false,
            discipuladosSyncError = null,
          )
        }
        onResult(
          true,
          "✅ Guardado en Firebase\nProyecto: $projectId\nID documento: ${updated.id}",
        )
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo actualizar el discipulado.")
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
      },
    )
  }

  fun deleteDiscipulado(discipuladoId: String, onResult: (Boolean, String) -> Unit) {
    if (_uiState.value.isMutatingDiscipulado) return
    _uiState.update { it.copy(isMutatingDiscipulado = true) }
    discipuladoRepository.deleteDiscipulado(
      discipuladoId = discipuladoId,
      onSuccess = {
        _uiState.update { state ->
          state.copy(
            discipulados = state.discipulados.filterNot { it.id == discipuladoId },
            isMutatingDiscipulado = false,
          )
        }
        onResult(true, "Discipulado eliminado de Firestore.")
      },
      onFailure = { err ->
        val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
        val errorDetail = mapFirestoreWriteError(err, "No se pudo eliminar el discipulado.")
        _uiState.update { it.copy(isMutatingDiscipulado = false) }
        onResult(
          false,
          "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
        )
      },
    )
  }

  fun syncYoutubeChannelSermons(manual: Boolean = false) {
    if (_uiState.value.isSyncingYoutubeRss) return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isSyncingYoutubeRss = true,
          youtubeSyncFeedback = if (manual) "Sincronizando videos de @milatoluca..." else null,
        )
      }
      val currentConfig = _uiState.value.adminConfig
      val result =
        sermonRepository.syncOfficialYoutubeChannel(
          overrideChannelId = currentConfig.youtubeChannelId,
          existingCloudSermons = _uiState.value.sermons,
        )
      result.fold(
        onSuccess = { items ->
          _uiState.update { state ->
            state.copy(
              isSyncingYoutubeRss = false,
              youtubeRssSermons =
                if (items.isNotEmpty()) items else state.youtubeRssSermons,
              youtubeSyncFeedback =
                if (manual) {
                  "YouTube sincronizado (${items.size} videos de @milatoluca)"
                } else {
                  null
                },
            )
          }
        },
        onFailure = { err ->
          _uiState.update { state ->
            state.copy(
              isSyncingYoutubeRss = false,
              youtubeSyncFeedback =
                if (manual) {
                  err.localizedMessage ?: "No se pudo sincronizar con YouTube."
                } else {
                  null
                },
            )
          }
        },
      )
    }
  }

  fun syncSpotifyRssSermons(manual: Boolean = false) {
    if (_uiState.value.isSyncingSpotifyRss) return
    viewModelScope.launch {
      val currentUrl = _uiState.value.adminConfig.spotifyRssUrl
      if (currentUrl.isBlank()) {
        val refreshedConfig = sermonRepository.fetchAdminConfig()
        _uiState.update { it.copy(adminConfig = refreshedConfig) }
      }
      val rssUrl = _uiState.value.adminConfig.spotifyRssUrl
      if (rssUrl.isBlank()) {
        _uiState.update {
          it.copy(
            spotifyRssSermons = emptyList(),
            isSyncingSpotifyRss = false,
            spotifySyncFeedback = null,
          )
        }
        return@launch
      }

      _uiState.update {
        it.copy(
          isSyncingSpotifyRss = true,
          spotifySyncFeedback = if (manual) "Sincronizando audios de Spotify..." else null,
        )
      }
      val result =
        sermonRepository.syncSpotifyRssFeed(
          rssUrlOverride = rssUrl,
          existingCloudSermons = _uiState.value.sermons,
        )
      result.fold(
        onSuccess = { items ->
          _uiState.update { state ->
            state.copy(
              isSyncingSpotifyRss = false,
              spotifyRssSermons = items,
              spotifySyncFeedback =
                if (manual) {
                  "Spotify sincronizado (${items.size} audios)"
                } else {
                  null
                },
            )
          }
        },
        onFailure = { err ->
          _uiState.update { state ->
            state.copy(
              isSyncingSpotifyRss = false,
              spotifySyncFeedback =
                if (manual) {
                  err.localizedMessage ?: "No se pudo sincronizar Spotify RSS."
                } else {
                  null
                },
            )
          }
        },
      )
    }
  }

  fun syncAllExternalSermonFeeds(manual: Boolean = false) {
    syncYoutubeChannelSermons(manual = manual)
    syncSpotifyRssSermons(manual = manual)
  }

  fun createSermon(
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    esEnVivo: Boolean,
    fechaMillis: Long = System.currentTimeMillis(),
    onResult: (Boolean, String) -> Unit,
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
      result.fold(
        onSuccess = { (created, projectId) ->
          _uiState.update { state ->
            val merged = (listOf(created) + state.sermons.filterNot { it.id == created.id })
            state.copy(isMutatingSermon = false, sermons = merged)
          }
          onResult(
            true,
            "✅ Guardado en Firebase\nProyecto: $projectId\nID documento: ${created.id}",
          )
        },
        onFailure = { err ->
          val projectId = ComunicadoRepository.resolveActiveProjectId(getApplication())
          val errorDetail = mapFirestoreWriteError(err, "No se pudo guardar la prédica.")
          _uiState.update { it.copy(isMutatingSermon = false) }
          onResult(
            false,
            "❌ Error Firebase (Proyecto: $projectId): $errorDetail",
          )
        },
      )
    }
  }

  fun toggleSermonLive(
    sermonId: String,
    esEnVivo: Boolean,
    onResult: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = sermonRepository.toggleLiveStatus(sermonId = sermonId, esEnVivo = esEnVivo)
      result.fold(
        onSuccess = {
          onResult(
            true,
            if (esEnVivo) "Transmisión marcada EN VIVO."
            else "Transmisión finalizada y movida a la videoteca.",
          )
        },
        onFailure = { err ->
          onResult(false, mapFirestoreWriteError(err, "No se pudo cambiar el estado En Vivo."))
        },
      )
    }
  }

  fun updateSermonDetails(
    sermonId: String,
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    onResult: (Boolean, String) -> Unit,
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
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(isMutatingSermon = false) }
          onResult(true, "Notas y detalles actualizados correctamente.")
        },
        onFailure = { err ->
          _uiState.update { it.copy(isMutatingSermon = false) }
          onResult(false, mapFirestoreWriteError(err, "No se pudieron actualizar los cambios."))
        },
      )
    }
  }

  fun deleteSermon(sermonId: String, onResult: (Boolean, String) -> Unit) {
    viewModelScope.launch {
      val result = sermonRepository.deleteSermon(sermonId)
      result.fold(
        onSuccess = { onResult(true, "Prédica eliminada.") },
        onFailure = { err ->
          onResult(false, mapFirestoreWriteError(err, "No se pudo eliminar la prédica."))
        },
      )
    }
  }

  fun deletePrayerRequest(peticionId: String, onResult: (Boolean, String) -> Unit) {
    viewModelScope.launch {
      val result = sermonRepository.deletePrayerRequest(peticionId)
      result.fold(
        onSuccess = { onResult(true, "Petición atendida y archivada.") },
        onFailure = { err ->
          onResult(false, mapFirestoreWriteError(err, "No se pudo eliminar la petición."))
        },
      )
    }
  }

  fun saveOfrendasConfig(config: OfrendasConfig, onCompleted: () -> Unit) {
    viewModelScope.launch {
      sermonRepository.saveOfrendasConfig(config)
      _uiState.update { it.copy(ofrendasConfig = config) }
      onCompleted()
    }
  }

  fun saveAdminAccessConfig(
    pinMaestro: String,
    correosAutorizados: List<String>,
    youtubeChannelId: String = "",
    spotifyRssUrl: String = "",
    onResult: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val cleanChannelId = normalizeYoutubeChannelId(youtubeChannelId)
      val cleanSpotifyRssUrl = normalizeSpotifyRssUrl(spotifyRssUrl)
      val result =
        sermonRepository.saveAdminConfig(
          pinMaestro = pinMaestro,
          correosAutorizados = correosAutorizados,
          youtubeChannelId = cleanChannelId,
          spotifyRssUrl = cleanSpotifyRssUrl,
        )
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              adminConfig =
                AdminConfigData(
                  pinMaestro = pinMaestro.trim(),
                  correosAutorizados = correosAutorizados,
                  youtubeChannelId = cleanChannelId,
                  spotifyRssUrl = cleanSpotifyRssUrl,
                )
            )
          }
          syncYoutubeChannelSermons(manual = false)
          syncSpotifyRssSermons(manual = false)
          onResult(true, "Configuración de acceso pastoral, YouTube y Spotify guardada.")
        },
        onFailure = { err ->
          onResult(false, mapFirestoreWriteError(err, "No se pudo guardar la configuración pastoral."))
        },
      )
    }
  }

  fun submitPrayerRequest(
    nombre: String,
    mensaje: String,
    sermonTitulo: String,
    onResult: (Boolean, String) -> Unit,
  ) {
    if (_uiState.value.isSubmittingPrayer) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingPrayer = true) }
      val result = sermonRepository.submitPrayerRequest(nombre, mensaje, sermonTitulo)
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(isSubmittingPrayer = false) }
          onResult(true, "Tu petición de oración fue enviada al equipo pastoral.")
        },
        onFailure = { err ->
          _uiState.update { it.copy(isSubmittingPrayer = false) }
          onResult(false, mapFirestoreWriteError(err, "No se pudo enviar tu petición de oración."))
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
      try {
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
            onError(mapFirestoreWriteError(err, "No se pudo publicar el comunicado."))
          },
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(isPublishingComunicado = false) }
        onError(mapFirestoreWriteError(e, "No se pudo publicar el comunicado."))
      } finally {
        _uiState.update { it.copy(isPublishingComunicado = false) }
      }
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

  fun checkForUpdates(
    manual: Boolean,
    onFeedbackMessage: (String) -> Unit = {},
  ) {
    if (_uiState.value.isCheckingForUpdate ||
      _uiState.value.updateDialogState is AppUpdateDialogState.Downloading
    ) {
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isCheckingForUpdate = true) }
      when (val result = updateRepository.checkForUpdate(ignoreSkipped = manual)) {
        is UpdateCheckResult.UpdateAvailable -> {
          _uiState.update {
            it.copy(
              isCheckingForUpdate = false,
              currentAppVersionLabel = result.currentVersionLabel,
              updateDialogState =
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
              isCheckingForUpdate = false,
              currentAppVersionLabel = result.currentVersionLabel,
            )
          }
          if (manual) {
            onFeedbackMessage("Tu app está actualizada (${result.currentVersionLabel}).")
          }
        }
        is UpdateCheckResult.Error -> {
          _uiState.update { it.copy(isCheckingForUpdate = false) }
          if (manual) {
            onFeedbackMessage(result.message)
          }
        }
      }
    }
  }

  fun startUpdateDownload(onLaunchIntent: (Intent) -> Unit) {
    val release =
      when (val dialog = _uiState.value.updateDialogState) {
        is AppUpdateDialogState.UpdateAvailable -> dialog.release
        is AppUpdateDialogState.Error -> dialog.release
        else -> null
      } ?: return

    updateDownloadJob?.cancel()
    updateDownloadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            updateDialogState =
              AppUpdateDialogState.Downloading(
                release = release,
                progress = 0f,
                percent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes,
              )
          )
        }

        val downloadResult =
          updateRepository.downloadApk(release) { progress, percent, downloadedBytes, totalBytes ->
            _uiState.update {
              it.copy(
                updateDialogState =
                  AppUpdateDialogState.Downloading(
                    release = release,
                    progress = progress,
                    percent = percent,
                    downloadedBytes = downloadedBytes,
                    totalBytes = totalBytes,
                  )
              )
            }
          }

        downloadResult.fold(
          onSuccess = { apkFile ->
            if (updateRepository.canRequestPackageInstalls()) {
              updateRepository.recordPendingInstallation(release.tagName)
              _uiState.update {
                it.copy(updateDialogState = AppUpdateDialogState.ReadyToInstall(release))
              }
              onLaunchIntent(updateRepository.createInstallApkIntent(apkFile))
            } else {
              _uiState.update {
                it.copy(updateDialogState = AppUpdateDialogState.NeedsInstallPermission(release))
              }
              onLaunchIntent(updateRepository.createManageUnknownAppSourcesIntent())
            }
          },
          onFailure = { err ->
            _uiState.update {
              it.copy(
                updateDialogState =
                  AppUpdateDialogState.Error(
                    release = release,
                    message = err.localizedMessage ?: "Error al descargar la actualización.",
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
    _uiState.update { it.copy(updateDialogState = AppUpdateDialogState.Hidden) }
  }

  fun openUnknownAppSourcesSettings(onLaunchIntent: (Intent) -> Unit) {
    onLaunchIntent(updateRepository.createManageUnknownAppSourcesIntent())
  }

  fun retryInstallDownloadedApk(onLaunchIntent: (Intent) -> Unit) {
    val release =
      when (val dialog = _uiState.value.updateDialogState) {
        is AppUpdateDialogState.NeedsInstallPermission -> dialog.release
        is AppUpdateDialogState.ReadyToInstall -> dialog.release
        else -> null
      } ?: return

    val apkFile = updateRepository.targetApkFile
    if (!apkFile.exists() || apkFile.length() <= 0L) {
      _uiState.update {
        it.copy(
          updateDialogState =
            AppUpdateDialogState.Error(
              release = release,
              message = "El archivo APK ya no está en caché. Pulsa Reintentar.",
            )
        )
      }
      return
    }

    if (updateRepository.canRequestPackageInstalls()) {
      viewModelScope.launch {
        updateRepository.recordPendingInstallation(release.tagName)
        _uiState.update {
          it.copy(updateDialogState = AppUpdateDialogState.ReadyToInstall(release))
        }
        onLaunchIntent(updateRepository.createInstallApkIntent(apkFile))
      }
    } else {
      _uiState.update {
        it.copy(updateDialogState = AppUpdateDialogState.NeedsInstallPermission(release))
      }
      onLaunchIntent(updateRepository.createManageUnknownAppSourcesIntent())
    }
  }

  fun onAppResumedForUpdateInstall(onLaunchIntent: (Intent) -> Unit) {
    val state = _uiState.value.updateDialogState
    if (state is AppUpdateDialogState.NeedsInstallPermission &&
      updateRepository.canRequestPackageInstalls()
    ) {
      retryInstallDownloadedApk(onLaunchIntent)
    } else {
      viewModelScope.launch { updateRepository.reconcilePendingInstallIfUpdated() }
    }
  }

  fun markCurrentUpdateAlreadyInstalled() {
    val release =
      (_uiState.value.updateDialogState as? AppUpdateDialogState.UpdateAvailable)?.release ?: return
    viewModelScope.launch {
      updateRepository.markVersionSkipped(release.tagName)
      _uiState.update { it.copy(updateDialogState = AppUpdateDialogState.Hidden) }
    }
  }

  fun dismissUpdateDialog() {
    if (_uiState.value.updateDialogState !is AppUpdateDialogState.Downloading) {
      _uiState.update { it.copy(updateDialogState = AppUpdateDialogState.Hidden) }
    }
  }

  private fun mapFirestoreWriteError(err: Throwable, fallback: String): String {
    val firestoreErr = unwrapFirestoreException(err)
    val rawMessage = firestoreErr?.message ?: err.message ?: err.localizedMessage
    return when {
      firestoreErr != null && firestoreErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
        "Error Firestore (${firestoreErr.code.name}): ${rawMessage ?: "Sin permisos de administrador en Firestore."}"
      firestoreErr != null ->
        "Error Firestore (${firestoreErr.code.name}): ${rawMessage ?: fallback}"
      else -> rawMessage?.takeIf { it.isNotBlank() } ?: fallback
    }
  }
}
