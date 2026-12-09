package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.example.ui.ChurchUiState
import com.example.ui.ChurchViewModel
import com.example.ui.MoodWordViewModel
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.admin.AdminPinDialog
import com.example.ui.admin.PredicasAdminScreen
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.screens.AvisosComunicadosScreen
import com.example.ui.screens.CasasDePazScreen
import com.example.ui.screens.EstadoAnimoScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MissionVisionScreen
import com.example.ui.screens.PlanSalvacionScreen
import com.example.ui.screens.ReflexionDelDiaScreen
import com.example.ui.screens.SemilleroScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.theme.CasaDePazTheme
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    runCatching {
      if (FirebaseApp.getApps(this).isEmpty()) {
        FirebaseApp.initializeApp(this)
      }
    }
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color(0xFFF8F9FA).toArgb(), Color(0xFFF8F9FA).toArgb()),
      navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
    )
    setContent {
      val churchViewModel: ChurchViewModel = viewModel()
      val uiState by churchViewModel.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.isDarkMode) {
        enableEdgeToEdge(
          statusBarStyle =
            if (uiState.isDarkMode) {
              SystemBarStyle.dark(Color(0xFF121110).toArgb())
            } else {
              SystemBarStyle.light(Color(0xFFF7F4EF).toArgb(), Color(0xFFF7F4EF).toArgb())
            },
          navigationBarStyle =
            if (uiState.isDarkMode) {
              SystemBarStyle.dark(Color(0xFF1E1C1A).toArgb())
            } else {
              SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb())
            },
        )
      }

      CasaDePazTheme(darkTheme = uiState.isDarkMode) {
        CasaDePazApp(viewModel = churchViewModel)
      }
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
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val moodUiState by moodWordViewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries

  LaunchedEffect(Unit) {
    viewModel.checkForUpdates(manual = false)
    val credentialManager = CredentialManager.create(context)
    attemptAutoSignIn(context, credentialManager)
    viewModel.refreshAuthState()
  }

  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          viewModel.onAppResumedForUpdateInstall { intent ->
            runCatching { context.startActivity(intent) }
          }
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.INICIO) }
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val navigateTo: (AppDestination) -> Unit = { destination ->
    currentDestination = destination
    viewModel.selectDestination(destination)
  }

  if (uiState.isAdminPanelOpen) {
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
    return
  }

  if (uiState.isPanelPastoralOpen) {
    PredicasAdminScreen(
      sermons = uiState.sermons,
      prayerRequests = uiState.prayerRequests,
      prayerRequestsError = uiState.prayerRequestsError,
      ofrendasConfig = uiState.ofrendasConfig,
      adminSession = uiState.adminSession,
      adminConfig = uiState.adminConfig,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      currentUserEmail = uiState.currentUserEmail,
      isMutating = uiState.isMutatingSermon,
      onGoogleAuthChanged = viewModel::refreshAuthState,
      onCreatePredica = viewModel::createSermon,
      onToggleLive = viewModel::toggleSermonLive,
      onUpdatePredica = viewModel::updateSermonDetails,
      onDeletePredica = viewModel::deleteSermon,
      onDeletePrayerRequest = viewModel::deletePrayerRequest,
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
    return
  }

  if (uiState.isAvisosOpen) {
    AvisosComunicadosScreen(
      comunicado = uiState.comunicado,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      isCloudSyncActive = uiState.isCloudSyncActive,
      cloudSyncError = uiState.cloudSyncError,
      onGoogleAuthSuccess = viewModel::refreshAuthState,
      onBack = viewModel::closeAvisos,
    )
    return
  }

  if (uiState.isEstadoAnimoOpen) {
    EstadoAnimoScreen(
      state = moodUiState,
      onSelectEmotion = moodWordViewModel::selectEmotion,
      onCustomTextChanged = moodWordViewModel::updateCustomText,
      onRequestWord = moodWordViewModel::requestPastoralWord,
      onUseOfflineFallback = moodWordViewModel::showOfflineFallbackWord,
      onBack = viewModel::closeEstadoAnimo,
    )
    return
  }

  if (uiState.isReflexionDelDiaOpen) {
    ReflexionDelDiaScreen(
      onBack = viewModel::closeReflexionDelDia,
      onOpenBibleReference = { bookId, chapter, verse ->
        bibleViewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
        viewModel.closeReflexionDelDia()
        navigateTo(AppDestination.BIBLIA)
      },
    )
    return
  }

  if (uiState.isPlanSalvacionOpen) {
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
    return
  }

  if (uiState.isCasasDePazOpen) {
    CasasDePazScreen(
      onBack = viewModel::closeCasasDePaz,
    )
    return
  }

  if (uiState.isSemilleroOpen) {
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
    return
  }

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
              onRequestAdminAccess = viewModel::openAdminAuthOrPastoralPanel,
              onToggleDarkMode = viewModel::toggleDarkMode,
              onCheckForUpdates = {
                viewModel.checkForUpdates(manual = true) { message ->
                  coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                }
              },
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
        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .windowInsetsPadding(WindowInsets(0))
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
              onRequestAdminAccess = viewModel::openAdminAuthOrPastoralPanel,
              onToggleDarkMode = viewModel::toggleDarkMode,
              onCheckForUpdates = {
                viewModel.checkForUpdates(manual = true) { message ->
                  coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                }
              },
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
  onRequestAdminAccess: () -> Unit,
  onToggleDarkMode: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  onGoogleAuthSuccess: () -> Unit,
  onSubmitPrayerRequest: (String, String, String, (Boolean, String) -> Unit) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  Crossfade(
    targetState = currentDestination,
    animationSpec = tween(durationMillis = 180),
    label = "casa_de_paz_destination_crossfade",
    modifier = Modifier.fillMaxSize(),
  ) { destination ->
    when (destination) {
      AppDestination.INICIO ->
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
          onToggleDarkMode = onToggleDarkMode,
          onCheckForUpdates = onCheckForUpdates,
          onNavigate = onNavigate,
          onOpenPlanSalvacion = onOpenPlanSalvacion,
          onOpenCasasDePaz = onOpenCasasDePaz,
          onOpenSemillero = onOpenSemillero,
          onOpenAvisos = onOpenAvisos,
          onOpenEstadoAnimo = onOpenEstadoAnimo,
          onOpenReflexionDelDia = onOpenReflexionDelDia,
          onRequestAdminAccess = onRequestAdminAccess,
        )
      AppDestination.MISION ->
        MissionVisionScreen(
          onOpenPlanSalvacion = onOpenPlanSalvacion,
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
