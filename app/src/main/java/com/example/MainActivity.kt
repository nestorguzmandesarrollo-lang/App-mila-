package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDestination
import com.example.ui.ChurchViewModel
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationScreen
import com.example.ui.screens.MissionVisionScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.theme.CasaDePazTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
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
fun CasaDePazApp(viewModel: ChurchViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val destinations = AppDestination.entries
  val pagerState =
    rememberPagerState(
      initialPage = destinations.indexOf(uiState.currentDestination),
      pageCount = { destinations.size },
    )
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  // Sync pager swipes -> ViewModel state
  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.currentPage }.collect { pageIndex ->
      val destination = destinations.getOrNull(pageIndex)
      if (destination != null && destination != uiState.currentDestination) {
        viewModel.selectDestination(destination)
      }
    }
  }

  val navigateTo: (AppDestination) -> Unit = { destination ->
    viewModel.selectDestination(destination)
    coroutineScope.launch {
      pagerState.animateScrollToPage(destinations.indexOf(destination))
    }
  }

  BackHandler(enabled = uiState.currentDestination != AppDestination.INICIO) {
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
            containerColor = MaterialTheme.colorScheme.background,
            header = {
              Spacer(modifier = Modifier.height(12.dp))
              ChurchEmblemImage(size = 48.dp)
              Spacer(modifier = Modifier.height(12.dp))
            },
            modifier = Modifier.fillMaxHeight(),
          ) {
            destinations.forEach { destination ->
              val selected = destination == uiState.currentDestination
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
            CasaDePazPager(
              pagerState = pagerState,
              uiState = uiState,
              onNavigate = navigateTo,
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
          Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.background,
              tonalElevation = 0.dp,
              windowInsets = WindowInsets.navigationBars,
            ) {
              destinations.forEach { destination ->
                val selected = destination == uiState.currentDestination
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
          CasaDePazPager(
            pagerState = pagerState,
            uiState = uiState,
            onNavigate = navigateTo,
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
}

@Composable
private fun CasaDePazPager(
  pagerState: androidx.compose.foundation.pager.PagerState,
  uiState: com.example.ui.ChurchUiState,
  onNavigate: (AppDestination) -> Unit,
  onSelectFilter: (com.example.model.ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  HorizontalPager(
    state = pagerState,
    modifier = Modifier.fillMaxSize(),
  ) { pageIndex ->
    when (AppDestination.entries[pageIndex]) {
      AppDestination.INICIO ->
        HomeScreen(
          todaySchedule = uiState.todaySchedule,
          onNavigate = onNavigate,
        )
      AppDestination.MISION -> MissionVisionScreen()
      AppDestination.SERVICIOS ->
        ServicesScreen(
          schedules = uiState.filteredSchedules,
          selectedFilter = uiState.selectedFilter,
          expandedScheduleId = uiState.expandedScheduleId,
          todayDayOfWeek = uiState.todayDayOfWeek,
          onSelectFilter = onSelectFilter,
          onToggleExpand = onToggleExpand,
        )
      AppDestination.UBICACION ->
        LocationScreen(
          onShowMessage = onShowMessage,
        )
    }
  }
}
