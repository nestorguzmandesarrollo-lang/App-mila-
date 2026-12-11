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
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.screens.AvisosComunicadosScreen
import com.example.ui.screens.CasasDePazScreen
import com.example.ui.screens.DiscipuladoSemanalScreen
import com.example.ui.screens.EstadoAnimoScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MissionVisionScreen
import com.example.ui.screens.PlanSalvacionScreen
import com.example.ui.screens.ReflexionDelDiaScreen
import com.example.ui.screens.SemilleroScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.theme.CasaDePazTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color(0xFFF8F9FA).toArgb(), Color(0xFFF8F9FA).toArgb()),
      navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
    )
    setContent {
      CasaDePazTheme {
        CasaDePazApp()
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
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val moodUiState by moodWordViewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries

  LaunchedEffect(Unit) {
    val credentialManager = CredentialManager.create(context)
    attemptAutoSignIn(context, credentialManager)
    viewModel.refreshAuthState()
  }

  // Navegación por estado local persistente ante rotación (Inicio, Misión, Servicios, Ubicación, Biblia)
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
      initialDiscipulado = uiState.discipulado,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      currentUserEmail = uiState.currentUserEmail,
      isPublishingComunicado = uiState.isPublishingComunicado,
      isPublishingDiscipulado = uiState.isPublishingDiscipulado,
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
      onPublishDiscipulado = { titulo, contenido, autorNombre ->
        viewModel.publishDiscipulado(
          titulo = titulo,
          contenido = contenido,
          autorNombre = autorNombre,
          onSuccess = {
            viewModel.closeAdminPanel()
            coroutineScope.launch {
              snackbarHostState.showSnackbar("Discipulado semanal publicado en tiempo real para todos")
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

  if (uiState.isDiscipuladoSemanalOpen) {
    DiscipuladoSemanalScreen(
      discipulado = uiState.discipulado,
      isSignedInWithGoogle = uiState.isSignedInWithGoogle,
      currentUserEmail = uiState.currentUserEmail,
      isCloudSyncActive = uiState.isDiscipuladoCloudSyncActive,
      cloudSyncError = uiState.discipuladoSyncError,
      isPublishing = uiState.isPublishingDiscipulado,
      onGoogleAuthSuccess = viewModel::refreshAuthState,
      onPublishDiscipulado = viewModel::publishDiscipulado,
      onBack = viewModel::closeDiscipuladoSemanal,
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
              onOpenDiscipuladoSemanal = viewModel::openDiscipuladoSemanal,
              onRequestAdminAccess = viewModel::openAdminPinDialog,
              onSelectFilter = viewModel::selectScheduleFilter,
              onToggleExpand = viewModel::toggleScheduleExpanded,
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
            onOpenDiscipuladoSemanal = viewModel::openDiscipuladoSemanal,
            onRequestAdminAccess = viewModel::openAdminPinDialog,
            onSelectFilter = viewModel::selectScheduleFilter,
            onToggleExpand = viewModel::toggleScheduleExpanded,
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
      onDismiss = viewModel::dismissAdminPinDialog,
      onSubmitPin = viewModel::verifyAdminPin,
    )
  }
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
  onOpenDiscipuladoSemanal: () -> Unit,
  onRequestAdminAccess: () -> Unit,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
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
          discipulado = uiState.discipulado,
          todayReflection = uiState.todayReflection,
          isCloudSyncActive = uiState.isCloudSyncActive,
          onNavigate = onNavigate,
          onOpenPlanSalvacion = onOpenPlanSalvacion,
          onOpenCasasDePaz = onOpenCasasDePaz,
          onOpenSemillero = onOpenSemillero,
          onOpenAvisos = onOpenAvisos,
          onOpenEstadoAnimo = onOpenEstadoAnimo,
          onOpenReflexionDelDia = onOpenReflexionDelDia,
          onOpenDiscipuladoSemanal = onOpenDiscipuladoSemanal,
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
          onSelectFilter = onSelectFilter,
          onToggleExpand = onToggleExpand,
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
