package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.bible.BibliaScreen
import com.example.bible.BibleViewModel
import com.example.model.AppDestination
import com.example.model.ScheduleFilter
import com.example.notifications.EventNotificationManager
import com.example.notifications.FirestoreSyncScheduler
import com.example.ui.ChurchUiState
import com.example.ui.ChurchViewModel
import com.example.ui.MoodWordViewModel
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.admin.AdminPinDialog
import com.example.ui.admin.PredicasAdminScreen
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.SplashScreenOverlay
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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.ui.theme.CasaDePazTheme
import com.example.ui.theme.DarkCharcoalCanvas
import com.example.ui.theme.WarmIvoryPaper
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val churchViewModel: ChurchViewModel by viewModels()
  private var launchIntentSignal by mutableStateOf<Intent?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    super.onCreate(savedInstanceState)
    launchIntentSignal = intent

    runCatching {
      if (FirebaseApp.getApps(this).isEmpty()) {
        FirebaseApp.initializeApp(this)
      }
    }
    FirestoreSyncScheduler.schedulePeriodicSync(this)

    splashScreen.setKeepOnScreenCondition {
      !churchViewModel.uiState.value.isThemeLoaded
    }

    enableEdgeToEdge(
      statusBarStyle =
        SystemBarStyle.auto(
          android.graphics.Color.TRANSPARENT,
          android.graphics.Color.TRANSPARENT,
        ),
      navigationBarStyle =
        SystemBarStyle.auto(
          android.graphics.Color.TRANSPARENT,
          android.graphics.Color.TRANSPARENT,
        ),
    )

    setContent {
      val uiState by churchViewModel.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.isThemeLoaded, uiState.isDarkMode) {
        if (!uiState.isThemeLoaded) return@LaunchedEffect
        val windowBgColor = if (uiState.isDarkMode) DarkCharcoalCanvas else WarmIvoryPaper
        window.setBackgroundDrawable(ColorDrawable(windowBgColor.toArgb()))
        enableEdgeToEdge(
          statusBarStyle =
            if (uiState.isDarkMode) {
              SystemBarStyle.dark(Color(0xFF121110).toArgb())
            } else {
              SystemBarStyle.light(Color(0xFFF2EDE4).toArgb(), Color(0xFFF2EDE4).toArgb())
            },
          navigationBarStyle =
            if (uiState.isDarkMode) {
              SystemBarStyle.dark(Color(0xFF1E1C1A).toArgb())
            } else {
              SystemBarStyle.light(Color(0xFFF2EDE4).toArgb(), Color(0xFFF2EDE4).toArgb())
            },
        )
      }

      if (uiState.isThemeLoaded) {
        CasaDePazTheme(darkTheme = uiState.isDarkMode) {
          CasaDePazApp(
            viewModel = churchViewModel,
            launchIntent = launchIntentSignal,
            onConsumeLaunchIntent = { launchIntentSignal = null },
          )
        }
      } else {
        val neutralStartupBg = if (isSystemInDarkTheme()) DarkCharcoalCanvas else WarmIvoryPaper
        Box(modifier = Modifier.fillMaxSize().background(neutralStartupBg))
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    launchIntentSignal = intent
  }
}

@Composable
fun CasaDePazApp(
  viewModel: ChurchViewModel = viewModel(),
  bibleViewModel: BibleViewModel = viewModel(),
  moodWordViewModel: MoodWordViewModel = viewModel(),
  launchIntent: Intent? = null,
  onConsumeLaunchIntent: () -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val moodUiState by moodWordViewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries

  LaunchedEffect(launchIntent) {
    val activityIntent = launchIntent ?: (context as? Activity)?.intent
    if (activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_EVENTS, false) == true) {
      val eventId = activityIntent.getStringExtra(EventNotificationManager.EXTRA_EVENT_ID)
      viewModel.openEvents(focusedEventId = eventId)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_EVENTS)
    } else if (
      activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_CHAT, false) == true
    ) {
      viewModel.openPastoralChat()
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_CHAT)
    } else if (
      activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_DISCIPULADO, false) == true
    ) {
      val discipuladoId = activityIntent.getStringExtra(EventNotificationManager.EXTRA_DISCIPULADO_ID)
      viewModel.openDiscipulado(focusedDiscipuladoId = discipuladoId)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_DISCIPULADO)
    } else if (
      activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_SERVICES, false) == true
    ) {
      viewModel.selectDestination(AppDestination.SERVICIOS)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_SERVICES)
    } else if (
      activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_PANEL_CHAT, false) == true
    ) {
      val chatId = activityIntent.getStringExtra(EventNotificationManager.EXTRA_ADMIN_CHAT_ID)
      viewModel.openPanelPastoralFromNotification(targetTab = "CONSEJERIA", chatId = chatId)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_PANEL_CHAT)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_ADMIN_CHAT_ID)
    } else if (
      activityIntent?.getBooleanExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_PANEL_PRAYER, false) == true
    ) {
      viewModel.openPanelPastoralFromNotification(targetTab = "ORACION", chatId = null)
      activityIntent.removeExtra(EventNotificationManager.EXTRA_OPEN_PASTORAL_PANEL_PRAYER)
    }
    if (launchIntent != null) {
      onConsumeLaunchIntent()
    }
  }

  LaunchedEffect(Unit) {
    viewModel.checkForUpdates(manual = false)
    val credentialManager = CredentialManager.create(context)
    attemptAutoSignIn(context, credentialManager)
    viewModel.refreshAuthState()
  }

  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.INICIO) }
  var showSplash by rememberSaveable { mutableStateOf(true) }
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val navigateTo: (AppDestination) -> Unit = { destination ->
    currentDestination = destination
    viewModel.selectDestination(destination)
  }

  LaunchedEffect(uiState.currentDestination) {
    currentDestination = uiState.currentDestination
  }

  val activeOverlay =
    when {
      uiState.isAdminPanelOpen -> ActiveOverlayScreen.ADMIN_PANEL
      uiState.isPanelPastoralOpen -> ActiveOverlayScreen.PANEL_PASTORAL
      uiState.isPastoralChatOpen -> ActiveOverlayScreen.PASTORAL_CHAT
      uiState.isMisionVisionOpen -> ActiveOverlayScreen.MISION_VISION
      uiState.isEventsOpen -> ActiveOverlayScreen.EVENTS
      uiState.isAvisosOpen -> ActiveOverlayScreen.AVISOS
      uiState.isEstadoAnimoOpen -> ActiveOverlayScreen.ESTADO_ANIMO
      uiState.isReflexionDelDiaOpen -> ActiveOverlayScreen.REFLEXION_DEL_DIA
      uiState.isPlanSalvacionOpen -> ActiveOverlayScreen.PLAN_SALVACION
      uiState.isCasasDePazOpen -> ActiveOverlayScreen.CASAS_DE_PAZ
      uiState.isSemilleroOpen -> ActiveOverlayScreen.SEMILLERO
      else -> ActiveOverlayScreen.NONE
    }

  val activeSectionLabel =
    when (activeOverlay) {
      ActiveOverlayScreen.ADMIN_PANEL -> "Configuración Iglesia"
      ActiveOverlayScreen.PANEL_PASTORAL -> "Panel Pastoral"
      ActiveOverlayScreen.PASTORAL_CHAT -> "Consejería Pastoral"
      ActiveOverlayScreen.MISION_VISION -> "Misión y Visión"
      ActiveOverlayScreen.EVENTS -> "Calendario y Eventos"
      ActiveOverlayScreen.AVISOS -> "Avisos y Comunicados"
      ActiveOverlayScreen.ESTADO_ANIMO -> "¿Cómo te sientes hoy?"
      ActiveOverlayScreen.REFLEXION_DEL_DIA -> "Reflexión del día"
      ActiveOverlayScreen.PLAN_SALVACION -> "Plan de Salvación"
      ActiveOverlayScreen.CASAS_DE_PAZ -> "Casas de Paz"
      ActiveOverlayScreen.SEMILLERO -> "Semillero"
      ActiveOverlayScreen.NONE ->
        when (currentDestination) {
          AppDestination.INICIO -> "Inicio"
          AppDestination.DISCIPULADO -> "Discipulado"
          AppDestination.SERVICIOS -> "Servicios y Prédicas"
          AppDestination.UBICACION -> "Ubicación"
          AppDestination.BIBLIA -> "Biblia"
        }
    }
  val latestSectionLabel by rememberUpdatedState(activeSectionLabel)

  LaunchedEffect(activeSectionLabel) {
    viewModel.updateCurrentPresenceSection(activeSectionLabel)
  }

  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_RESUME -> {
            viewModel.onAppForegrounded(latestSectionLabel)
            viewModel.onAppResumedForUpdateInstall { intent ->
              runCatching { context.startActivity(intent) }
            }
          }
          Lifecycle.Event.ON_STOP -> {
            viewModel.onAppBackgrounded()
          }
          else -> Unit
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = activeOverlay == ActiveOverlayScreen.NONE && currentDestination != AppDestination.INICIO) {
    navigateTo(AppDestination.INICIO)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = activeOverlay,
      transitionSpec = { fadeIn(animationSpec = tween(280)) togetherWith fadeOut(animationSpec = tween(220)) },
      label = "main_overlay_transition",
      modifier = Modifier.fillMaxSize(),
    ) { overlay ->
      when (overlay) {
        ActiveOverlayScreen.ADMIN_PANEL ->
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

        ActiveOverlayScreen.PANEL_PASTORAL ->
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
            isSendingChatReply = uiState.isSendingChatMessage,
            isSermonsSyncActive = uiState.isSermonsSyncActive,
            initialPastoralTabKey = uiState.panelPastoralInitialTabKey,
            onlineUsers = uiState.onlineUsers,
            usageStats = uiState.usageStats,
            initiallyExpandedPresence = uiState.expandPresenceInPastoralPanel,
            ofrendasConfig = uiState.ofrendasConfig,
            adminSession = uiState.adminSession,
            adminConfig = uiState.adminConfig,
            isSignedInWithGoogle = uiState.isSignedInWithGoogle,
            currentUserEmail = uiState.currentUserEmail,
            isMutating = uiState.isMutatingSermon,
            isMutatingEvent = uiState.isMutatingEvent,
            isMutatingDiscipulado = uiState.isMutatingDiscipulado,
            onGoogleAuthChanged = viewModel::refreshAuthState,
            onCreatePredica = viewModel::createSermon,
            onToggleLive = viewModel::toggleSermonLive,
            onUpdatePredica = viewModel::updateSermonDetails,
            onDeletePredica = viewModel::deleteSermon,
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
            onOpenGeneralChurchAdmin = viewModel::openAdminPanel,
            onSignOutAdmin = {
              viewModel.signOutAdminSession {
                coroutineScope.launch {
                  snackbarHostState.showSnackbar("Sesión de administrador cerrada")
                }
              }
            },
            onClose = viewModel::closePanelPastoral,
          )

        ActiveOverlayScreen.PASTORAL_CHAT ->
          PastoralChatScreen(
            identity = uiState.pastoralChatIdentity,
            thread = uiState.congregantChatThread,
            messages = uiState.congregantChatMessages,
            isSignedInWithGoogle = uiState.isSignedInWithGoogle,
            isSending = uiState.isSendingChatMessage,
            chatError = uiState.pastoralChatError,
            onGoogleAuthSuccess = viewModel::refreshAuthState,
            onSaveCongregantName = viewModel::updateCongregantChatName,
            onSendMessage = viewModel::sendCongregantChatMessage,
            onBack = viewModel::closePastoralChat,
          )

        ActiveOverlayScreen.MISION_VISION ->
          MissionVisionScreen(
            onOpenPlanSalvacion = {
              viewModel.closeMisionVision()
              viewModel.openPlanSalvacion()
            },
            onBack = viewModel::closeMisionVision,
          )

        ActiveOverlayScreen.EVENTS ->
          EventsScreen(
            events = uiState.events,
            isCloudSyncActive = uiState.isEventsSyncActive,
            eventsSyncError = uiState.eventsSyncError,
            isSignedInWithGoogle = uiState.isSignedInWithGoogle,
            onGoogleAuthSuccess = viewModel::refreshAuthState,
            initialFocusedEventId = uiState.focusedEventId,
            onBack = viewModel::closeEvents,
          )

        ActiveOverlayScreen.AVISOS ->
          AvisosComunicadosScreen(
            comunicado = uiState.comunicado,
            isSignedInWithGoogle = uiState.isSignedInWithGoogle,
            isCloudSyncActive = uiState.isCloudSyncActive,
            cloudSyncError = uiState.cloudSyncError,
            onGoogleAuthSuccess = viewModel::refreshAuthState,
            onBack = viewModel::closeAvisos,
          )

        ActiveOverlayScreen.ESTADO_ANIMO ->
          EstadoAnimoScreen(
            state = moodUiState,
            onSelectEmotion = moodWordViewModel::selectEmotion,
            onCustomTextChanged = moodWordViewModel::updateCustomText,
            onRequestWord = moodWordViewModel::requestPastoralWord,
            onUseOfflineFallback = moodWordViewModel::showOfflineFallbackWord,
            onBack = viewModel::closeEstadoAnimo,
          )

        ActiveOverlayScreen.REFLEXION_DEL_DIA ->
          ReflexionDelDiaScreen(
            onBack = viewModel::closeReflexionDelDia,
            onOpenBibleReference = { bookId, chapter, verse ->
              bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
              viewModel.closeReflexionDelDia()
              navigateTo(AppDestination.BIBLIA)
            },
          )

        ActiveOverlayScreen.PLAN_SALVACION ->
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

        ActiveOverlayScreen.CASAS_DE_PAZ ->
          CasasDePazScreen(
            onBack = viewModel::closeCasasDePaz,
          )

        ActiveOverlayScreen.SEMILLERO ->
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

        ActiveOverlayScreen.NONE ->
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
        Row(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .consumeWindowInsets(innerPadding)
              .imePadding()
        ) {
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

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            CasaDePazScreenSwitch(
              currentDestination = currentDestination,
              uiState = uiState,
              bibleViewModel = bibleViewModel,
              onNavigate = navigateTo,
              onOpenPlanSalvacion = viewModel::openPlanSalvacion,
              onOpenCasasDePaz = viewModel::openCasasDePaz,
              onOpenSemillero = viewModel::openSemillero,
              onOpenAvisos = viewModel::openAvisos,
              onOpenEstadoAnimo = viewModel::openEstadoAnimo,
              onOpenReflexionDelDia = viewModel::openReflexionDelDia,
              onOpenMisionVision = viewModel::openMisionVision,
              onOpenEvents = { viewModel.openEvents() },
              onOpenPastoralChat = viewModel::openPastoralChat,
              onFocusedDiscipuladoConsumed = viewModel::clearFocusedDiscipulado,
              onRequestAdminAccess = viewModel::openAdminAuthOrPastoralPanel,
              onPresencePillClick = viewModel::openPanelPastoralFromPresencePill,
              onToggleDarkMode = viewModel::toggleDarkMode,
              onCheckForUpdates = {
                viewModel.checkForUpdates(manual = true) { message ->
                  coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                }
              },
              onSelectFilter = viewModel::selectScheduleFilter,
              onToggleExpand = viewModel::toggleScheduleExpanded,
              onGoogleAuthSuccess = viewModel::refreshAuthState,
              onSyncYoutube = { viewModel.syncAllExternalSermonFeeds(manual = true) },
              onSubmitPrayerRequest = viewModel::submitPrayerRequest,
              onShowMessage = { message ->
                coroutineScope.launch { snackbarHostState.showSnackbar(message) }
              },
            )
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
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontSize = 10.sp,
                          lineHeight = 12.sp,
                          letterSpacing = (-0.3).sp,
                        ),
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      maxLines = 1,
                      softWrap = false,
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
        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .consumeWindowInsets(innerPadding)
              .imePadding()
        ) {
          CasaDePazScreenSwitch(
            currentDestination = currentDestination,
            uiState = uiState,
            bibleViewModel = bibleViewModel,
            onNavigate = navigateTo,
            onOpenPlanSalvacion = viewModel::openPlanSalvacion,
            onOpenCasasDePaz = viewModel::openCasasDePaz,
            onOpenSemillero = viewModel::openSemillero,
            onOpenAvisos = viewModel::openAvisos,
            onOpenEstadoAnimo = viewModel::openEstadoAnimo,
            onOpenReflexionDelDia = viewModel::openReflexionDelDia,
            onOpenMisionVision = viewModel::openMisionVision,
            onOpenEvents = { viewModel.openEvents() },
            onOpenPastoralChat = viewModel::openPastoralChat,
            onFocusedDiscipuladoConsumed = viewModel::clearFocusedDiscipulado,
              onRequestAdminAccess = viewModel::openAdminAuthOrPastoralPanel,
              onPresencePillClick = viewModel::openPanelPastoralFromPresencePill,
              onToggleDarkMode = viewModel::toggleDarkMode,
              onCheckForUpdates = {
                viewModel.checkForUpdates(manual = true) { message ->
                  coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                }
              },
              onSelectFilter = viewModel::selectScheduleFilter,
              onToggleExpand = viewModel::toggleScheduleExpanded,
              onGoogleAuthSuccess = viewModel::refreshAuthState,
              onSyncYoutube = { viewModel.syncAllExternalSermonFeeds(manual = true) },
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

    SplashScreenOverlay(
      visible = showSplash,
      onSplashFinished = { showSplash = false },
    )
  }

  if (uiState.isPinDialogVisible) {
    AdminPinDialog(
      errorMessage = uiState.pinError,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      currentUserEmail = uiState.currentUserEmail,
      isVerifying = uiState.isVerifyingAdminAuth,
      onGoogleAdminAuthSuccess = viewModel::verifyAdminGoogleSignIn,
      onDismiss = viewModel::dismissAdminPinDialog,
      onSubmitPin = viewModel::verifyAdminPin,
    )
  }

  AppUpdateDialog(
    state = uiState.updateDialogState,
    onStartDownload = {
      viewModel.startUpdateDownload { intent ->
        runCatching { context.startActivity(intent) }
          .onFailure {
            coroutineScope.launch {
              snackbarHostState.showSnackbar("No se pudo abrir el instalador de Android.")
            }
          }
      }
    },
    onCancelDownload = viewModel::cancelUpdateDownload,
    onOpenInstallPermissionSettings = {
      viewModel.openUnknownAppSourcesSettings { intent ->
        runCatching { context.startActivity(intent) }
      }
    },
    onRetryInstallApk = {
      viewModel.retryInstallDownloadedApk { intent ->
        runCatching { context.startActivity(intent) }
      }
    },
    onMarkAlreadyInstalled = viewModel::markCurrentUpdateAlreadyInstalled,
    onDismiss = viewModel::dismissUpdateDialog,
  )
}

private enum class ActiveOverlayScreen {
  NONE,
  ADMIN_PANEL,
  PANEL_PASTORAL,
  PASTORAL_CHAT,
  MISION_VISION,
  EVENTS,
  AVISOS,
  ESTADO_ANIMO,
  REFLEXION_DEL_DIA,
  PLAN_SALVACION,
  CASAS_DE_PAZ,
  SEMILLERO,
}

@Composable
private fun CasaDePazScreenSwitch(
  currentDestination: AppDestination,
  uiState: ChurchUiState,
  bibleViewModel: BibleViewModel,
  onNavigate: (AppDestination) -> Unit,
  onOpenPlanSalvacion: () -> Unit,
  onOpenCasasDePaz: () -> Unit,
  onOpenSemillero: () -> Unit,
  onOpenAvisos: () -> Unit,
  onOpenEstadoAnimo: () -> Unit,
  onOpenReflexionDelDia: () -> Unit,
  onOpenMisionVision: () -> Unit,
  onOpenEvents: () -> Unit,
  onOpenPastoralChat: () -> Unit,
  onFocusedDiscipuladoConsumed: () -> Unit,
  onRequestAdminAccess: () -> Unit,
  onPresencePillClick: () -> Unit,
  onToggleDarkMode: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  onGoogleAuthSuccess: () -> Unit,
  onSyncYoutube: () -> Unit,
  onSubmitPrayerRequest: (String, String, String, (Boolean, String) -> Unit) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  AnimatedContent(
    targetState = currentDestination,
    transitionSpec = { fadeIn(animationSpec = tween(280)) togetherWith fadeOut(animationSpec = tween(220)) },
    label = "casa_de_paz_destination_transition",
    modifier = Modifier.fillMaxSize(),
  ) { destination ->
    when (destination) {
      AppDestination.INICIO -> {
        val nowMs = System.currentTimeMillis()
        val upcoming =
          uiState.events.filter { it.fechaMillis >= nowMs - 86_400_000L }
        HomeScreen(
          featuredEvent = uiState.activeFeaturedDisplay,
          locationConfig = uiState.contentConfig.location,
          comunicado = uiState.comunicado,
          todayReflection = uiState.todayReflection,
          isCloudSyncActive = uiState.isCloudSyncActive,
          isAdminAuthenticated = uiState.adminSession.isAdminAuthenticated,
          isDarkMode = uiState.isDarkMode,
          currentAppVersionLabel = uiState.currentAppVersionLabel,
          isCheckingForUpdate = uiState.isCheckingForUpdate,
          eventsCount = upcoming.size,
          nextEventTitle = upcoming.firstOrNull()?.titulo,
          hasUnreadPastorReply = uiState.hasUnreadPastorReply,
          onlineUsersCount = uiState.onlineUsersCount,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          currentUserDisplayName = uiState.currentUserDisplayName,
          currentUserEmail = uiState.currentUserEmail,
          currentUserPhotoUrl = uiState.currentUserPhotoUrl,
          onGoogleAuthChanged = onGoogleAuthSuccess,
          onPresencePillClick = onPresencePillClick,
          onToggleDarkMode = onToggleDarkMode,
          onCheckForUpdates = onCheckForUpdates,
          onNavigate = onNavigate,
          onOpenPlanSalvacion = onOpenPlanSalvacion,
          onOpenCasasDePaz = onOpenCasasDePaz,
          onOpenSemillero = onOpenSemillero,
          onOpenAvisos = onOpenAvisos,
          onOpenEstadoAnimo = onOpenEstadoAnimo,
          onOpenReflexionDelDia = onOpenReflexionDelDia,
          onOpenMisionVision = onOpenMisionVision,
          onOpenEvents = onOpenEvents,
          onOpenPastoralChat = onOpenPastoralChat,
          onRequestAdminAccess = onRequestAdminAccess,
        )
      }
      AppDestination.DISCIPULADO ->
        DiscipuladoScreen(
          discipulados = uiState.discipulados,
          isCloudSyncActive = uiState.isDiscipuladosSyncActive,
          discipuladosSyncError = uiState.discipuladosSyncError,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          onGoogleAuthSuccess = onGoogleAuthSuccess,
          initialFocusedDiscipuladoId = uiState.focusedDiscipuladoId,
          onFocusedDiscipuladoConsumed = onFocusedDiscipuladoConsumed,
        )
      AppDestination.SERVICIOS ->
        ServicesScreen(
          schedules = uiState.filteredSchedules,
          allSchedules = uiState.allSchedules,
          locationConfig = uiState.contentConfig.location,
          selectedFilter = uiState.selectedFilter,
          expandedScheduleId = uiState.expandedScheduleId,
          todayDayOfWeek = uiState.todayDayOfWeek,
          sermons = uiState.videotecaSermons,
          ofrendasConfig = uiState.ofrendasConfig,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          isSermonsSyncActive = uiState.isSermonsSyncActive,
          sermonsSyncError = uiState.sermonsSyncError,
          isSyncingYoutube = uiState.isSyncingExternalFeeds,
          youtubeSyncStatus = uiState.externalFeedsSyncStatus,
          isSubmittingPrayer = uiState.isSubmittingPrayer,
          isAdminAuthenticated = uiState.adminSession.isAdminAuthenticated,
          eventsCount = uiState.events.size,
          hasUnreadPastorReply = uiState.hasUnreadPastorReply,
          onSyncYoutube = onSyncYoutube,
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
