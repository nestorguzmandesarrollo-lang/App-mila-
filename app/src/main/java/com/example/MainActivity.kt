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
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.bible.BibliaScreen
import com.example.bible.BibleViewModel
import com.example.bible.ReadingPlanViewModel
import com.example.data.ChurchContentRepository
import com.example.model.AppDestination
import com.example.model.ArticleCatalog
import com.example.model.ChurchArticle
import com.example.model.ScheduleFilter
import com.example.model.TriviaCategory
import com.example.notifications.EventNotificationManager
import com.example.bible.ConcordanceViewModel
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
import com.example.ui.screens.ConcordanceScreen
import com.example.ui.screens.DiscipuladoScreen
import com.example.ui.screens.EstadoAnimoScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MissionVisionScreen
import com.example.ui.screens.PastoralChatScreen
import com.example.ui.screens.PlanSalvacionScreen
import com.example.ui.screens.PlanesLecturaScreen
import com.example.ui.screens.ReflexionDelDiaScreen
import com.example.ui.screens.SemilleroScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.TriviaGameScreen
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.CasaDePazTheme
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkCharcoalCanvas
import com.example.ui.theme.DarkElevatedSurface
import com.example.ui.theme.DisplayFontFamily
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
      statusBarStyle = SystemBarStyle.dark(DarkCharcoalCanvas.toArgb()),
      navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
    )

    setContent {
      val churchViewModel: ChurchViewModel = viewModel()
      val uiState by churchViewModel.uiState.collectAsStateWithLifecycle()
      val notificationNav by pendingNotificationNav.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.isDarkMode) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.dark(DarkCharcoalCanvas.toArgb()),
          navigationBarStyle =
            if (uiState.isDarkMode) {
              SystemBarStyle.dark(DarkCardSurface.toArgb())
            } else {
              SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb())
            },
        )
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
  concordanceViewModel: ConcordanceViewModel = viewModel(),
  moodWordViewModel: MoodWordViewModel = viewModel(),
  readingPlanViewModel: ReadingPlanViewModel = viewModel(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries
  val baseDensity = LocalDensity.current
  val scaledDensity =
    remember(baseDensity, uiState.globalFontScale) {
      Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * uiState.globalFontScale,
      )
    }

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

  val anyOverlayOpen =
    uiState.isAdminPanelOpen ||
      uiState.isPanelPastoralOpen ||
      uiState.isEventsScreenOpen ||
      uiState.isPastoralChatOpen ||
      uiState.isAvisosOpen ||
      uiState.isEstadoAnimoOpen ||
      uiState.isReflexionDelDiaOpen ||
      uiState.isPlanesLecturaOpen ||
      uiState.isConcordanciaOpen ||
      uiState.isSettingsOpen ||
      uiState.isMissionVisionOpen ||
      uiState.isPlanSalvacionOpen ||
      uiState.isCasasDePazOpen ||
      uiState.isSemilleroOpen

  Box(modifier = Modifier.fillMaxSize()) {
    BackHandler(enabled = currentDestination != AppDestination.INICIO && !anyOverlayOpen) {
      navigateTo(AppDestination.INICIO)
    }

    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
      val useNavigationRail = maxWidth >= 600.dp

      if (useNavigationRail) {
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = {
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
              SnackbarHost(hostState = snackbarHostState)
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            CompositionLocalProvider(LocalDensity provides baseDensity) {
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
            }

            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
              CompositionLocalProvider(LocalDensity provides baseDensity) {
                LazosDeAmorTopBar(
                  fontScale = uiState.globalFontScale,
                  onDecreaseFont = viewModel::decreaseGlobalFontScale,
                  onIncreaseFont = viewModel::increaseGlobalFontScale,
                  useStatusBarInsets = false,
                )
              }

              CompositionLocalProvider(LocalDensity provides scaledDensity) {
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  AnimatedVisibility(
                    visible =
                      uiState.shouldShowDailyReflectionBanner &&
                        uiState.activeTriviaCategory == null &&
                        uiState.activeArticleId == null,
                    enter = expandVertically() + fadeIn(tween(160)),
                    exit = shrinkVertically() + fadeOut(tween(150)),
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
                      anyOverlayOpen = anyOverlayOpen,
                      uiState = uiState,
                      bibleViewModel = bibleViewModel,
                      concordanceViewModel = concordanceViewModel,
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
                      onOpenPlanesLectura = viewModel::openPlanesLectura,
                      onOpenConcordancia = {
                        concordanceViewModel.ensureIndexLoaded()
                        viewModel.openConcordancia()
                      },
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
      } else {
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0),
          snackbarHost = {
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
              SnackbarHost(hostState = snackbarHostState)
            }
          },
          topBar = {
            CompositionLocalProvider(LocalDensity provides baseDensity) {
              LazosDeAmorTopBar(
                fontScale = uiState.globalFontScale,
                onDecreaseFont = viewModel::decreaseGlobalFontScale,
                onIncreaseFont = viewModel::increaseGlobalFontScale,
                useStatusBarInsets = true,
              )
            }
          },
          bottomBar = {
            CompositionLocalProvider(LocalDensity provides baseDensity) {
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
            }
          },
        ) { innerPadding ->
          CompositionLocalProvider(LocalDensity provides scaledDensity) {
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
                enter = expandVertically() + fadeIn(tween(160)),
                exit = shrinkVertically() + fadeOut(tween(150)),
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
                  anyOverlayOpen = anyOverlayOpen,
                  uiState = uiState,
                  bibleViewModel = bibleViewModel,
                  concordanceViewModel = concordanceViewModel,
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
                  onOpenPlanesLectura = viewModel::openPlanesLectura,
                  onOpenConcordancia = {
                    concordanceViewModel.ensureIndexLoaded()
                    viewModel.openConcordancia()
                  },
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

    // Vistas secundarias sobre el Scaffold persistente: regreso inmediato sin desmontar Inicio
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
      FastScreenOverlay(visible = uiState.isMissionVisionOpen) {
      MissionVisionScreen(
        onOpenPlanSalvacion = {
          viewModel.closeMissionVision()
          viewModel.openPlanSalvacion()
        },
        onBack = viewModel::closeMissionVision,
      )
    }

    FastScreenOverlay(visible = uiState.isPlanSalvacionOpen) {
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

    FastScreenOverlay(visible = uiState.isPlanesLecturaOpen) {
      val readingPlanState by readingPlanViewModel.uiState.collectAsStateWithLifecycle()
      PlanesLecturaScreen(
        state = readingPlanState,
        onSelectDuration = readingPlanViewModel::selectDuration,
        onSelectFilter = readingPlanViewModel::selectFilter,
        onSelectMonthFilter = readingPlanViewModel::selectMonthFilter,
        onToggleDay = readingPlanViewModel::toggleDayCompleted,
        onResetActivePlan = readingPlanViewModel::resetActivePlanProgress,
        onOpenBiblePortion = { bookId, chapter ->
          bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = null)
          viewModel.closePlanesLectura()
          navigateTo(AppDestination.BIBLIA)
        },
        onBack = viewModel::closePlanesLectura,
      )
    }

    FastScreenOverlay(visible = uiState.isConcordanciaOpen) {
      val concordanceState by concordanceViewModel.uiState.collectAsStateWithLifecycle()
      ConcordanceScreen(
        state = concordanceState,
        onEnsureLoaded = concordanceViewModel::ensureIndexLoaded,
        onRetryIndex = concordanceViewModel::retryIndex,
        onQueryChange = concordanceViewModel::updateSearchQuery,
        onSubmitSearch = concordanceViewModel::submitSearch,
        onClearSearch = concordanceViewModel::clearSearch,
        onSelectTerm = concordanceViewModel::selectTerm,
        onClearSelectedTerm = concordanceViewModel::clearSelectedTerm,
        onLoadMoreVerses = concordanceViewModel::loadMoreVerses,
        onOpenVerseInBible = { bookId, chapter, verse ->
          bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
          viewModel.closeConcordancia()
          navigateTo(AppDestination.BIBLIA)
        },
        onBack = viewModel::closeConcordancia,
      )
    }

    FastScreenOverlay(visible = uiState.isCasasDePazOpen) {
      CasasDePazScreen(onBack = viewModel::closeCasasDePaz)
    }

    FastScreenOverlay(visible = uiState.isSemilleroOpen) {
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

    FastScreenOverlay(visible = uiState.isAvisosOpen) {
      AvisosComunicadosScreen(
        comunicado = uiState.comunicado,
        isSignedInWithGoogle = uiState.isSignedInWithGoogle,
        isCloudSyncActive = uiState.isCloudSyncActive,
        cloudSyncError = uiState.cloudSyncError,
        onGoogleAuthSuccess = viewModel::refreshAuthState,
        onBack = viewModel::closeAvisos,
      )
    }

    FastScreenOverlay(visible = uiState.isEstadoAnimoOpen) {
      val moodUiState by moodWordViewModel.uiState.collectAsStateWithLifecycle()
      EstadoAnimoScreen(
        state = moodUiState,
        onSelectEmotion = moodWordViewModel::selectEmotion,
        onCustomTextChanged = moodWordViewModel::updateCustomText,
        onRequestWord = moodWordViewModel::requestPastoralWord,
        onUseOfflineFallback = moodWordViewModel::showOfflineFallbackWord,
        onBack = viewModel::closeEstadoAnimo,
      )
    }

    FastScreenOverlay(visible = uiState.isReflexionDelDiaOpen) {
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

    FastScreenOverlay(visible = uiState.isEventsScreenOpen) {
      EventsScreen(
        events = uiState.events,
        isCloudSyncActive = uiState.isEventsSyncActive,
        eventsSyncError = uiState.eventsSyncError,
        initialFocusedEventId = uiState.focusedEventId,
        onBack = viewModel::closeEvents,
      )
    }

    FastScreenOverlay(visible = uiState.isPastoralChatOpen) {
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

    FastScreenOverlay(visible = uiState.isSettingsOpen) {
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

    FastScreenOverlay(visible = uiState.isPanelPastoralOpen) {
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

    FastScreenOverlay(visible = uiState.isAdminPanelOpen) {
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
    } // end CompositionLocalProvider(LocalDensity provides scaledDensity) for overlays
  }

  CompositionLocalProvider(LocalDensity provides scaledDensity) {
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
}

@Composable
private fun LazosDeAmorTopBar(
  fontScale: Float,
  onDecreaseFont: () -> Unit,
  onIncreaseFont: () -> Unit,
  useStatusBarInsets: Boolean,
) {
  val canDecrease = fontScale > ChurchContentRepository.MIN_FONT_SCALE + 0.001f
  val canIncrease = fontScale < ChurchContentRepository.MAX_FONT_SCALE - 0.001f

  Surface(
    color = DarkCharcoalCanvas,
    contentColor = PureWhite,
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth().testTag("global_top_bar"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .then(if (useStatusBarInsets) Modifier.statusBarsPadding() else Modifier)
          .padding(start = 18.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Lazos de amor",
        fontFamily = DisplayFontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("global_top_bar_title"),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TopBarFontScaleButton(
          label = "A-",
          contentDescription = "Disminuir tamaño de letra",
          enabled = canDecrease,
          onClick = onDecreaseFont,
          testTag = "global_font_decrease_button",
        )
        TopBarFontScaleButton(
          label = "A+",
          contentDescription = "Aumentar tamaño de letra",
          enabled = canIncrease,
          onClick = onIncreaseFont,
          testTag = "global_font_increase_button",
        )
      }
    }
  }
}

@Composable
private fun TopBarFontScaleButton(
  label: String,
  contentDescription: String,
  enabled: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .semantics { this.contentDescription = contentDescription }
        .clickable(enabled = enabled, onClick = onClick)
        .testTag(testTag),
  ) {
    Surface(
      modifier =
        Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 36.dp)
          .graphicsLayer { alpha = if (enabled) 1f else 0.38f },
      shape = RoundedCornerShape(10.dp),
      color = DarkElevatedSurface,
      contentColor = PureWhite,
      border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.24f)),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      ) {
        Text(
          text = label,
          fontFamily = BodyFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = PureWhite,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun FastScreenOverlay(
  visible: Boolean,
  content: @Composable () -> Unit,
) {
  AnimatedVisibility(
    visible = visible,
    enter =
      fadeIn(animationSpec = tween(durationMillis = 160)) +
        slideInVertically(animationSpec = tween(durationMillis = 160)) { it / 28 },
    exit = fadeOut(animationSpec = tween(durationMillis = 150)),
  ) {
    content()
  }
}

@Composable
private fun PersistentTabContainer(
  currentDestination: AppDestination,
  modifier: Modifier = Modifier,
  tabContent: @Composable (AppDestination) -> Unit,
) {
  val visitedDestinations = remember { mutableStateListOf(AppDestination.INICIO) }
  if (currentDestination !in visitedDestinations) {
    visitedDestinations.add(currentDestination)
  }

  Layout(
    content = {
      visitedDestinations.forEach { destination ->
        key(destination) {
          Box(modifier = Modifier.fillMaxSize()) {
            tabContent(destination)
          }
        }
      }
    },
    modifier = modifier.fillMaxSize(),
  ) { measurables, constraints ->
    val activeIndex = visitedDestinations.indexOf(currentDestination)
    val activePlaceable =
      if (activeIndex in measurables.indices) {
        measurables[activeIndex].measure(constraints)
      } else {
        null
      }
    layout(constraints.maxWidth, constraints.maxHeight) {
      activePlaceable?.place(0, 0)
    }
  }
}

@Composable
private fun CasaDePazScreenSwitch(
  currentDestination: AppDestination,
  anyOverlayOpen: Boolean,
  uiState: ChurchUiState,
  bibleViewModel: BibleViewModel,
  concordanceViewModel: ConcordanceViewModel,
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
  onOpenPlanesLectura: () -> Unit,
  onOpenConcordancia: () -> Unit,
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
  PersistentTabContainer(
    currentDestination = currentDestination,
    modifier = Modifier.fillMaxSize(),
  ) { destination ->
    when (destination) {
      AppDestination.INICIO -> {
        var lastTriviaCategory by remember { mutableStateOf<TriviaCategory?>(null) }
        if (uiState.activeTriviaCategory != null) {
          lastTriviaCategory = uiState.activeTriviaCategory
        }
        var lastArticle by remember { mutableStateOf<ChurchArticle?>(null) }
        val selectedArticle = uiState.activeArticleId?.let(ArticleCatalog::articleById)
        if (selectedArticle != null) {
          lastArticle = selectedArticle
        }

        Box(modifier = Modifier.fillMaxSize()) {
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
            onOpenPlanesLectura = onOpenPlanesLectura,
            onOpenConcordancia = onOpenConcordancia,
            onOpenTriviaCategory = onOpenTriviaCategory,
            onOpenArticle = { article -> onOpenArticle(article.id) },
            onRequestAdminAccess = onRequestAdminAccess,
          )

          FastScreenOverlay(
            visible = uiState.activeTriviaCategory != null && lastTriviaCategory != null
          ) {
            val categoryToShow = lastTriviaCategory
            if (categoryToShow != null) {
              val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
              TriviaGameScreen(
                category = categoryToShow,
                fontSizeSp = bibleUiState.fontSizeSp,
                onIncreaseFontSize = bibleViewModel::increaseFontSize,
                onDecreaseFontSize = bibleViewModel::decreaseFontSize,
                onBack = onCloseTriviaCategory,
              )
            }
          }

          FastScreenOverlay(visible = selectedArticle != null && lastArticle != null) {
            val articleToShow = lastArticle
            if (articleToShow != null) {
              val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
              ArticuloLecturaScreen(
                article = articleToShow,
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
            }
          }
        }
      }
      AppDestination.DISCIPULADO ->
        DiscipuladoScreen(
          discipulados = uiState.discipulados,
          isCloudSyncActive = uiState.isDiscipuladoCloudSyncActive,
          discipuladosSyncError = uiState.discipuladoSyncError,
          isSignedInWithGoogle = uiState.isSignedInWithGoogle,
          onGoogleAuthSuccess = onGoogleAuthSuccess,
          isActiveTab = currentDestination == AppDestination.DISCIPULADO && !anyOverlayOpen,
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
      AppDestination.BIBLIA ->
        BibliaScreen(
          viewModel = bibleViewModel,
          concordanceViewModel = concordanceViewModel,
        )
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
