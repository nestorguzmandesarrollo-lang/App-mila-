package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.bible.BibliaScreen
import com.example.bible.BibleViewModel
import com.example.model.AppDestination
import com.example.model.ArticleCatalog
import com.example.model.ScheduleFilter
import com.example.model.TriviaCategory
import com.example.notifications.EventNotificationManager
import com.example.ui.ChurchUiState
import com.example.ui.ChurchViewModel
import com.example.ui.MoodWordViewModel
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.admin.AdminPinDialog
import com.example.ui.admin.PredicasAdminScreen
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AjustesScreen
import com.example.ui.screens.ArticuloLecturaScreen
import com.example.ui.screens.AvisosComunicadosScreen
import com.example.ui.screens.CasasDePazScreen
import com.example.ui.screens.DiscipuladoScreen
import com.example.ui.screens.EstadoAnimoScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MissionVisionScreen
import com.example.ui.screens.PastoralChatScreen
import com.example.ui.screens.PlanSalvacionScreen
import com.example.ui.screens.ReflexionDelDiaScreen
import com.example.ui.screens.SemilleroScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.TriviaGameScreen
import com.example.ui.theme.CasaDePazTheme
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkCharcoalCanvas
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private data class NotificationNavPayload(
  val openEvents: Boolean,
  val eventId: String?,
  val openPastoralChat: Boolean,
  val openDailyReflection: Boolean = false,
  val nonce: Long = System.nanoTime(),
)

class MainActivity : ComponentActivity() {
  private val pendingNotificationNav = MutableStateFlow<NotificationNavPayload?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractNotificationNav(intent)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color(0xFFF8F9FA).toArgb(), Color(0xFFF8F9FA).toArgb()),
      navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
    )

    setContent {
      val churchViewModel: ChurchViewModel = viewModel()
      val uiState by churchViewModel.uiState.collectAsStateWithLifecycle()
      val notificationNav by pendingNotificationNav.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.isDarkMode) {
        if (uiState.isDarkMode) {
          enableEdgeToEdge(
            statusBarStyle =
              SystemBarStyle.dark(DarkCharcoalCanvas.toArgb()),
            navigationBarStyle =
              SystemBarStyle.dark(DarkCardSurface.toArgb()),
          )
        } else {
          enableEdgeToEdge(
            statusBarStyle =
              SystemBarStyle.light(Color(0xFFF8F9FA).toArgb(), Color(0xFFF8F9FA).toArgb()),
            navigationBarStyle =
              SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
          )
        }
      }

      LaunchedEffect(notificationNav) {
        val target = notificationNav ?: return@LaunchedEffect
        churchViewModel.handleNotificationIntent(
          openEvents = target.openEvents,
          eventId = target.eventId,
          openPastoralChat = target.openPastoralChat,
          openDailyReflection = target.openDailyReflection,
        )
        pendingNotificationNav.value = null
      }

      CasaDePazTheme(darkTheme = uiState.isDarkMode) {
        var showSplash by rememberSaveable { mutableStateOf(true) }
        Box(modifier = Modifier.fillMaxSize()) {
          CasaDePazApp(viewModel = churchViewModel)
          SplashScreenOverlay(
            visible = showSplash,
            onSplashFinished = { showSplash = false },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractNotificationNav(intent)
  }

  private fun extractNotificationNav(intent: Intent?) {
    if (intent == null) return
    val openEvents =
      intent.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_EVENTS, false)
    val eventId = intent.getStringExtra(EventNotificationManager.EXTRA_EVENT_ID)
    val openPastoralChat =
      intent.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_CHAT, false)
    val openDailyReflection =
      intent.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_DAILY_REFLECTION, false)
    if (openEvents || openPastoralChat || openDailyReflection) {
      pendingNotificationNav.value =
        NotificationNavPayload(
          openEvents = openEvents,
          eventId = eventId,
          openPastoralChat = openPastoralChat,
          openDailyReflection = openDailyReflection,
        )
    }
  }
}

@Composable
fun CasaDePazApp(
  viewModel: ChurchViewModel = viewModel(),
  bibleViewModel: BibleViewModel = viewModel(),
  moodWordViewModel: MoodWordViewModel = viewModel(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val moodUiState by moodWordViewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries

  val unknownSourcesLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) {
      viewModel.retryApkInstall { installIntent ->
        runCatching { context.startActivity(installIntent) }
      }
    }

  LaunchedEffect(Unit) {
    val credentialManager = CredentialManager.create(context)
    attemptAutoSignIn(context, credentialManager)
    viewModel.refreshAuthState()
    viewModel.refreshNotificationCapability()
    viewModel.checkForUpdates(ignoreSkipped = false)
  }

  // Navegación por estado local persistente ante rotación (Inicio, Misión, Servicios, Ubicación, Biblia)
  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.INICIO) }
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val navigateTo: (AppDestination) -> Unit = { destination ->
    currentDestination = destination
    viewModel.selectDestination(destination)
  }

  when {
    uiState.isAdminPanelOpen -> {
      AdminPanelScreen(
        initialConfig = uiState.contentConfig,
        initialComunicado = uiState.comunicado,
        isSignedInWithGoogle = uiState.isSignedInWithGoogle,
        currentUserEmail = uiState.currentUserEmail,
        isPublishingComunicado = uiState.isPublishingComunicado,
        onGoogleAuthChanged = viewModel::refreshAuthState,
        onPublishComunicado = { titulo, contenido, autorNombre ->
          viewModel.publishComunicado(
            titulo = titulo,
            contenido = contenido,
            autorNombre = autorNombre,
            onSuccess = {
              viewModel.closeAdminPanel()
              coroutineScope.launch {
                snackbarHostState.showSnackbar("Comunicado publicado en tiempo real para toda la iglesia")
              }
            },
            onError = { errorMsg ->
              coroutineScope.launch {
                snackbarHostState.showSnackbar(errorMsg)
              }
            },
          )
        },
        onClose = viewModel::closeAdminPanel,
        onSave = { featured, schedules, location ->
          viewModel.saveAdminChanges(
            featuredEvent = featured,
            schedules = schedules,
            location = location,
            onCompleted = {
              coroutineScope.launch {
                snackbarHostState.showSnackbar("Cambios guardados correctamente")
              }
            },
          )
        },
        onResetDefaults = {
          viewModel.resetDefaultContent {
            viewModel.closeAdminPanel()
            coroutineScope.launch {
              snackbarHostState.showSnackbar("Contenido restaurado a valores iniciales")
            }
          }
        },
      )
    }

    uiState.isPanelPastoralOpen -> {
      PredicasAdminScreen(
        sermons = uiState.sermons,
        events = uiState.events,
        discipulados = uiState.discipulados,
        prayerRequests = uiState.prayerRequests,
        prayerRequestsError = uiState.prayerRequestsError,
        adminChatThreads = uiState.adminChatThreads,
        selectedAdminChatId = uiState.selectedAdminChatId,
        adminChatMessages = uiState.adminChatMessages,
        adminChatsError = uiState.adminChatsError,
        isSendingChatReply = uiState.isSendingPastorReply,
        isSermonsSyncActive = uiState.isSermonsSyncActive,
        ofrendasConfig = uiState.ofrendasConfig,
        adminSession = uiState.adminSession,
        adminConfig = uiState.adminConfig,
        isSignedInWithGoogle = uiState.isSignedInWithGoogle,
        currentUserEmail = uiState.currentUserEmail,
        isMutating = uiState.isMutatingSermon,
        isMutatingEvent = uiState.isMutatingEvent,
        isMutatingDiscipulado = uiState.isMutatingDiscipulado,
        onGoogleAuthChanged = viewModel::refreshAuthState,
        onCreatePredica = viewModel::createPredica,
        onToggleLive = viewModel::toggleSermonLive,
        onUpdatePredica = viewModel::updatePredica,
        onDeletePredica = viewModel::deletePredica,
        onCreateDiscipulado = viewModel::createDiscipulado,
        onUpdateDiscipulado = viewModel::updateDiscipulado,
        onDeleteDiscipulado = viewModel::deleteDiscipulado,
        onCreateEvent = viewModel::createEvent,
        onUpdateEvent = viewModel::updateEvent,
        onDeleteEvent = viewModel::deleteEvent,
        onDeletePrayerRequest = viewModel::deletePrayerRequest,
        onSelectAdminChatThread = viewModel::selectAdminChatThread,
        onSendPastorChatReply = viewModel::sendPastorChatReply,
        onSetAdminChatArchived = viewModel::setAdminChatArchived,
        onSaveOfrendasConfig = viewModel::saveOfrendasConfig,
        onSaveAdminAccessConfig = viewModel::saveAdminAccessConfig,
        onOpenGeneralChurchAdmin = viewModel::openGeneralChurchAdminFromPastoral,
        onSignOutAdmin = viewModel::signOutAdmin,
        onClose = viewModel::closePanelPastoral,
      )
    }

    uiState.isEventsScreenOpen -> {
      EventsScreen(
        events = uiState.events,
        isCloudSyncActive = uiState.isEventsSyncActive,
        eventsSyncError = uiState.eventsSyncError,
        initialFocusedEventId = uiState.focusedEventId,
        onBack = viewModel::closeEvents,
      )
    }

    uiState.isPastoralChatOpen -> {
      PastoralChatScreen(
        identity = uiState.chatIdentity,
        thread = uiState.congregantThread,
        messages = uiState.congregantMessages,
        isSignedInWithGoogle = uiState.isSignedInWithGoogle,
        isSending = uiState.isSendingChatMessage,
        chatError = uiState.congregantChatError,
        onGoogleAuthSuccess = viewModel::refreshAuthState,
        onSaveCongregantName = viewModel::saveCongregantName,
        onSendMessage = viewModel::sendCongregantMessage,
        onBack = viewModel::closePastoralChat,
      )
    }

    uiState.isAvisosOpen -> {
      AvisosComunicadosScreen(
        comunicado = uiState.comunicado,
        isSignedInWithGoogle = uiState.isSignedInWithGoogle,
        isCloudSyncActive = uiState.isCloudSyncActive,
        cloudSyncError = uiState.cloudSyncError,
        onGoogleAuthSuccess = viewModel::refreshAuthState,
        onBack = viewModel::closeAvisos,
      )
    }

    uiState.isEstadoAnimoOpen -> {
      EstadoAnimoScreen(
        state = moodUiState,
        onSelectEmotion = moodWordViewModel::selectEmotion,
        onCustomTextChanged = moodWordViewModel::updateCustomText,
        onRequestWord = moodWordViewModel::requestPastoralWord,
        onUseOfflineFallback = moodWordViewModel::showOfflineFallbackWord,
        onBack = viewModel::closeEstadoAnimo,
      )
    }

    uiState.isReflexionDelDiaOpen -> {
      ReflexionDelDiaScreen(
        onBack = viewModel::closeReflexionDelDia,
        onOpenBibleReference = { bookId, chapter, verse ->
          bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
          viewModel.closeReflexionDelDia()
          navigateTo(AppDestination.BIBLIA)
        },
        notificationPrefs = uiState.dailyReflectionPrefs,
        canPostNotifications = uiState.canDeliverBackgroundNotification,
        onSetReminderEnabled = viewModel::setDailyReflectionReminderEnabled,
        onSetReminderTime = viewModel::setDailyReflectionReminderTime,
        onScreenOpened = viewModel::markDailyReflectionReadToday,
        onRefreshNotificationPermission = viewModel::refreshNotificationCapability,
      )
    }

    uiState.isSettingsOpen -> {
      AjustesScreen(
        savedRepoSlug = uiState.githubRepoSlug,
        currentVersionLabel = uiState.currentVersionLabel,
        manualUpdateStatus = uiState.manualUpdateStatus,
        isDarkMode = uiState.isDarkMode,
        onToggleDarkMode = viewModel::toggleDarkMode,
        onSaveRepository = { rawInput, onDone ->
          viewModel.saveGithubRepo(rawInput = rawInput, onDone = onDone)
        },
        onCheckUpdatesNow = viewModel::checkForUpdatesFromSettings,
        onOpenUpdateDialogForRelease = viewModel::openUpdateDialogForRelease,
        onBack = viewModel::closeSettings,
      )
    }

    uiState.isMissionVisionOpen -> {
      MissionVisionScreen(
        onOpenPlanSalvacion = {
          viewModel.closeMissionVision()
          viewModel.openPlanSalvacion()
        },
        onBack = viewModel::closeMissionVision,
      )
    }

    uiState.isPlanSalvacionOpen -> {
      PlanSalvacionScreen(
        onBack = viewModel::closePlanSalvacion,
        onGoToBible = {
          viewModel.closePlanSalvacion()
          navigateTo(AppDestination.BIBLIA)
        },
        onGoToServices = {
          viewModel.closePlanSalvacion()
          navigateTo(AppDestination.SERVICIOS)
        },
      )
    }

    uiState.isCasasDePazOpen -> {
      CasasDePazScreen(
        onBack = viewModel::closeCasasDePaz,
      )
    }

    uiState.isSemilleroOpen -> {
      SemilleroScreen(
        onBack = viewModel::closeSemillero,
        onGoToBible = {
          viewModel.closeSemillero()
          navigateTo(AppDestination.BIBLIA)
        },
        onGoToServices = {
          viewModel.closeSemillero()
          navigateTo(AppDestination.SERVICIOS)
        },
      )
    }

    else -> {
      BackHandler(enabled = currentDestination != AppDestination.INICIO) {
        navigateTo(AppDestination.INICIO)
      }

      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
      ) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                header = {
                  Spacer(modifier = Modifier.height(12.dp))
                  ChurchEmblemImage(size = 48.dp)
                  Spacer(modifier = Modifier.height(12.dp))
                },
                modifier = Modifier.fillMaxHeight(),
              ) {
                destinations.forEach { destination ->
                  val selected = destination == currentDestination
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateTo(destination) },
                    icon = {
                      Icon(
                        imageVector =
                          if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = destination.label,
                      )
                    },
                    label = {
                      Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    colors =
                      NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      ),
                    modifier = Modifier.testTag(destination.testTag),
                  )
                }
              }

              VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

              Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                AnimatedVisibility(
                  visible =
                    uiState.shouldShowDailyReflectionBanner &&
                      uiState.activeTriviaCategory == null &&
                      uiState.activeArticleId == null,
                  enter = expandVertically() + fadeIn(),
                  exit = shrinkVertically() + fadeOut(),
                ) {
                  DailyReflectionTopBanner(
                    verseReference = uiState.todayReflection.verseReference,
                    verseText = uiState.todayReflection.verseText,
                    onOpenReflection = viewModel::openReflexionDelDia,
                    onDismiss = viewModel::dismissDailyReflectionBannerToday,
                  )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  CasaDePazScreenSwitch(
                    currentDestination = currentDestination,
                    uiState = uiState,
                    bibleViewModel = bibleViewModel,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onOpenSettings = viewModel::openSettings,
                    onNavigate = navigateTo,
                    onOpenPlanSalvacion = viewModel::openPlanSalvacion,
                    onOpenMissionVision = viewModel::openMissionVision,
                    onOpenCasasDePaz = viewModel::openCasasDePaz,
                    onOpenSemillero = viewModel::openSemillero,
                    onOpenAvisos = viewModel::openAvisos,
                    onOpenEstadoAnimo = viewModel::openEstadoAnimo,
                    onOpenReflexionDelDia = viewModel::openReflexionDelDia,
                    onOpenTriviaCategory = viewModel::openTriviaCategory,
                    onCloseTriviaCategory = viewModel::closeTriviaCategory,
                    onOpenArticle = viewModel::openArticle,
                    onCloseArticle = viewModel::closeArticle,
                    onOpenEvents = { viewModel.openEvents() },
                    onOpenPastoralChat = viewModel::openPastoralChat,
                    onRequestAdminAccess = viewModel::openAdminPinDialog,
                    onSelectFilter = viewModel::selectScheduleFilter,
                    onToggleExpand = viewModel::toggleScheduleExpanded,
                    onGoogleAuthSuccess = viewModel::refreshAuthState,
                    onSubmitPrayerRequest = viewModel::submitPrayerRequest,
                    onShowMessage = { message ->
                      coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                    },
                  )
                }
              }
            }
          }
        } else {
          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
              Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface,
                  tonalElevation = 0.dp,
                  windowInsets = WindowInsets.navigationBars,
                ) {
                  destinations.forEach { destination ->
                    val selected = destination == currentDestination
                    NavigationBarItem(
                      selected = selected,
                      onClick = { navigateTo(destination) },
                      icon = {
                        Icon(
                          imageVector =
                            if (selected) destination.selectedIcon else destination.unselectedIcon,
                          contentDescription = destination.label,
                        )
                      },
                      label = {
                        Text(
                          text = destination.label,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      colors =
                        NavigationBarItemDefaults.colors(
                          selectedIconColor = MaterialTheme.colorScheme.primary,
                          selectedTextColor = MaterialTheme.colorScheme.primary,
                          indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                      modifier = Modifier.testTag(destination.testTag),
                    )
                  }
                }
              }
            },
          ) { innerPadding ->
            Column(
              modifier =
                Modifier.fillMaxSize()
                  .padding(innerPadding)
                  .windowInsetsPadding(WindowInsets(0))
            ) {
              AnimatedVisibility(
                visible =
                  uiState.shouldShowDailyReflectionBanner &&
                    uiState.activeTriviaCategory == null &&
                    uiState.activeArticleId == null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                DailyReflectionTopBanner(
                  verseReference = uiState.todayReflection.verseReference,
                  verseText = uiState.todayReflection.verseText,
                  onOpenReflection = viewModel::openReflexionDelDia,
                  onDismiss = viewModel::dismissDailyReflectionBannerToday,
                )
              }

              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                CasaDePazScreenSwitch(
                  currentDestination = currentDestination,
                  uiState = uiState,
                  bibleViewModel = bibleViewModel,
                  onToggleDarkMode = viewModel::toggleDarkMode,
                  onOpenSettings = viewModel::openSettings,
                  onNavigate = navigateTo,
                  onOpenPlanSalvacion = viewModel::openPlanSalvacion,
                  onOpenMissionVision = viewModel::openMissionVision,
                  onOpenCasasDePaz = viewModel::openCasasDePaz,
                  onOpenSemillero = viewModel::openSemillero,
                  onOpenAvisos = viewModel::openAvisos,
                  onOpenEstadoAnimo = viewModel::openEstadoAnimo,
                  onOpenReflexionDelDia = viewModel::openReflexionDelDia,
                  onOpenTriviaCategory = viewModel::openTriviaCategory,
                  onCloseTriviaCategory = viewModel::closeTriviaCategory,
                  onOpenArticle = viewModel::openArticle,
                  onCloseArticle = viewModel::closeArticle,
                  onOpenEvents = { viewModel.openEvents() },
                  onOpenPastoralChat = viewModel::openPastoralChat,
                  onRequestAdminAccess = viewModel::openAdminPinDialog,
                  onSelectFilter = viewModel::selectScheduleFilter,
                  onToggleExpand = viewModel::toggleScheduleExpanded,
                  onGoogleAuthSuccess = viewModel::refreshAuthState,
                  onSubmitPrayerRequest = viewModel::submitPrayerRequest,
                  onShowMessage = { message ->
                    coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (uiState.isPinDialogVisible) {
    AdminPinDialog(
      errorMessage = uiState.pinError,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      currentUserEmail = uiState.currentUserEmail,
      isVerifying = uiState.isVerifyingAdminAccess,
      onGoogleAdminAuthSuccess = viewModel::verifyGoogleAdminAccess,
      onDismiss = viewModel::dismissAdminPinDialog,
      onSubmitPin = viewModel::verifyAdminPin,
    )
  }

  AppUpdateDialog(
    state = uiState.appUpdateDialogState,
    onStartDownload = {
      viewModel.startUpdateDownload { installIntent ->
        runCatching { context.startActivity(installIntent) }
      }
    },
    onCancelDownload = viewModel::cancelUpdateDownload,
    onOpenInstallPermissionSettings = {
      runCatching {
        unknownSourcesLauncher.launch(viewModel.buildUnknownSourcesSettingsIntent())
      }
    },
    onRetryInstallApk = {
      viewModel.retryApkInstall { installIntent ->
        runCatching { context.startActivity(installIntent) }
      }
    },
    onMarkAlreadyInstalled = viewModel::markCurrentAvailableUpdateAsInstalled,
    onDismiss = viewModel::dismissUpdateDialog,
  )
}

@Composable
private fun CasaDePazScreenSwitch(
  currentDestination: AppDestination,
  uiState: ChurchUiState,
  bibleViewModel: BibleViewModel,
  onToggleDarkMode: () -> Unit,
  onOpenSettings: () -> Unit,
  onNavigate: (AppDestination) -> Unit,
  onOpenPlanSalvacion: () -> Unit,
  onOpenMissionVision: () -> Unit,
  onOpenCasasDePaz: () -> Unit,
  onOpenSemillero: () -> Unit,
  onOpenAvisos: () -> Unit,
  onOpenEstadoAnimo: () -> Unit,
  onOpenReflexionDelDia: () -> Unit,
  onOpenTriviaCategory: (TriviaCategory) -> Unit,
  onCloseTriviaCategory: () -> Unit,
  onOpenArticle: (String) -> Unit,
  onCloseArticle: () -> Unit,
  onOpenEvents: () -> Unit,
  onOpenPastoralChat: () -> Unit,
  onRequestAdminAccess: () -> Unit,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  onGoogleAuthSuccess: () -> Unit,
  onSubmitPrayerRequest: (nombre: String, mensaje: String, sermonTitulo: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()

  Crossfade(
    targetState = currentDestination,
    animationSpec = tween(durationMillis = 180),
    label = "casa_de_paz_destination_crossfade",
    modifier = Modifier.fillMaxSize(),
  ) { destination ->
    when (destination) {
      AppDestination.INICIO -> {
        val selectedTrivia = uiState.activeTriviaCategory
        val selectedArticle = uiState.activeArticleId?.let(ArticleCatalog::articleById)
        when {
          selectedTrivia != null ->
            TriviaGameScreen(
              category = selectedTrivia,
              fontSizeSp = bibleUiState.fontSizeSp,
              onIncreaseFontSize = bibleViewModel::increaseFontSize,
              onDecreaseFontSize = bibleViewModel::decreaseFontSize,
              onBack = onCloseTriviaCategory,
            )
          selectedArticle != null ->
            ArticuloLecturaScreen(
              article = selectedArticle,
              fontSizeSp = bibleUiState.fontSizeSp,
              onIncreaseFontSize = bibleViewModel::increaseFontSize,
              onDecreaseFontSize = bibleViewModel::decreaseFontSize,
              onOpenBibleReference = { bookId, chapter, verse ->
                bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
                onCloseArticle()
                onNavigate(AppDestination.BIBLIA)
              },
              onBack = onCloseArticle,
            )
          else ->
            HomeScreen(
              featuredEvent = uiState.activeFeaturedDisplay,
              locationConfig = uiState.contentConfig.location,
              comunicado = uiState.comunicado,
              latestDiscipulado = uiState.latestDiscipulado,
              todayReflection = uiState.todayReflection,
              isCloudSyncActive = uiState.isCloudSyncActive,
              isDarkMode = uiState.isDarkMode,
              onToggleDarkMode = onToggleDarkMode,
              onOpenSettings = onOpenSettings,
              onNavigate = onNavigate,
              onOpenPlanSalvacion = onOpenPlanSalvacion,
              onOpenMissionVision = onOpenMissionVision,
              onOpenCasasDePaz = onOpenCasasDePaz,
              onOpenSemillero = onOpenSemillero,
              onOpenAvisos = onOpenAvisos,
              onOpenEstadoAnimo = onOpenEstadoAnimo,
              onOpenReflexionDelDia = onOpenReflexionDelDia,
              onOpenTriviaCategory = onOpenTriviaCategory,
              onOpenArticle = { article -> onOpenArticle(article.id) },
              onRequestAdminAccess = onRequestAdminAccess,
            )
        }
      }
      AppDestination.DISCIPULADO ->
        DiscipuladoScreen(
          discipulados = uiState.discipulados,
          isCloudSyncActive = uiState.isDiscipuladoCloudSyncActive,
          discipuladosSyncError = uiState.discipuladoSyncError,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          onGoogleAuthSuccess = onGoogleAuthSuccess,
        )
      AppDestination.SERVICIOS ->
        ServicesScreen(
          schedules = uiState.filteredSchedules,
          allSchedules = uiState.allSchedules,
          locationConfig = uiState.contentConfig.location,
          selectedFilter = uiState.selectedFilter,
          expandedScheduleId = uiState.expandedScheduleId,
          todayDayOfWeek = uiState.todayDayOfWeek,
          sermons = uiState.sermons,
          ofrendasConfig = uiState.ofrendasConfig,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          isSermonsSyncActive = uiState.isSermonsSyncActive,
          sermonsSyncError = uiState.sermonsSyncError,
          isSubmittingPrayer = uiState.isSubmittingPrayer,
          isAdminAuthenticated = uiState.adminSession.isAdminAuthenticated,
          eventsCount = uiState.events.size,
          hasUnreadPastorReply = uiState.hasUnreadPastorReply,
          onOpenEvents = onOpenEvents,
          onOpenPastoralChat = onOpenPastoralChat,
          onSelectFilter = onSelectFilter,
          onToggleExpand = onToggleExpand,
          onGoogleAuthSuccess = onGoogleAuthSuccess,
          onOpenSermonAdmin = onRequestAdminAccess,
          onSubmitPrayerRequest = onSubmitPrayerRequest,
        )
      AppDestination.UBICACION ->
        LocationScreen(
          locationConfig = uiState.contentConfig.location,
          onShowMessage = onShowMessage,
          onOpenCasasDePaz = onOpenCasasDePaz,
        )
      AppDestination.BIBLIA -> BibliaScreen(viewModel = bibleViewModel)
    }
  }
}

@Composable
private fun DailyReflectionTopBanner(
  verseReference: String,
  verseText: String,
  onOpenReflection: () -> Unit,
  onDismiss: () -> Unit,
) {
  Surface(
    color = CrimsonPrimary,
    contentColor = PureWhite,
    shadowElevation = 2.dp,
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpenReflection)
        .testTag("daily_reflection_fallback_banner"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        modifier = Modifier.size(32.dp),
        shape = CircleShape,
        color = PureWhite.copy(alpha = 0.18f),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.WbSunny,
            contentDescription = null,
            tint = PureWhite,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Reflexión del día · Lazos de amor",
          style = MaterialTheme.typography.labelMedium,
          color = PureWhite,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "\"$verseText\" — $verseReference",
          style = MaterialTheme.typography.bodySmall,
          color = PureWhite.copy(alpha = 0.92f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = "Leer",
        style = MaterialTheme.typography.labelMedium,
        color = PureWhite,
        fontWeight = FontWeight.Bold,
      )

      IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("daily_reflection_banner_dismiss_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Cerrar aviso",
          tint = PureWhite,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
