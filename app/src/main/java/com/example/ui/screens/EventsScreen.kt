package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.model.ChurchEventItem
import com.example.model.EventImageCodec
import com.example.model.formatEventDayKey
import com.example.notifications.EventNotificationManager
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.bounceOnPress
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val WEEKDAY_HEADERS = listOf("D", "L", "M", "M", "J", "V", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
  events: List<ChurchEventItem>,
  isCloudSyncActive: Boolean,
  eventsSyncError: String?,
  isSignedInWithGoogle: Boolean = true,
  onGoogleAuthSuccess: () -> Unit = {},
  initialFocusedEventId: String? = null,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  val initialCal = remember { Calendar.getInstance() }
  var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
  var displayMonthZeroBased by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

  val todayKey = remember { formatEventDayKey(System.currentTimeMillis()) }
  var selectedDayKey by remember { mutableStateOf<String?>(null) }
  var selectedEventDetail by remember { mutableStateOf<ChurchEventItem?>(null) }

  var hasNotifPermission by remember {
    mutableStateOf(EventNotificationManager.hasNotificationPermission(context))
  }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { granted -> hasNotifPermission = granted },
    )

  LaunchedEffect(Unit) {
    EventNotificationManager.ensureChannel(context)
    hasNotifPermission = EventNotificationManager.hasNotificationPermission(context)
  }

  LaunchedEffect(initialFocusedEventId, events) {
    if (!initialFocusedEventId.isNullOrBlank()) {
      val match = events.firstOrNull { it.id == initialFocusedEventId }
      if (match != null) {
        val cal = Calendar.getInstance().apply { timeInMillis = match.fechaMillis }
        displayYear = cal.get(Calendar.YEAR)
        displayMonthZeroBased = cal.get(Calendar.MONTH)
        selectedDayKey = match.dayKey
        selectedEventDetail = match
      }
    }
  }

  val eventsByDay = remember(events) { events.groupBy { it.dayKey } }
  val monthTitle =
    remember(displayYear, displayMonthZeroBased) {
      val cal =
        Calendar.getInstance().apply {
          set(Calendar.YEAR, displayYear)
          set(Calendar.MONTH, displayMonthZeroBased)
          set(Calendar.DAY_OF_MONTH, 1)
        }
      val fmt = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-MX"))
      fmt.format(cal.time).replaceFirstChar { it.uppercase() }
    }

  val visibleEvents =
    remember(events, displayYear, displayMonthZeroBased, selectedDayKey) {
      val dayFilter = selectedDayKey
      if (!dayFilter.isNullOrBlank()) {
        val exactDay = events.filter { it.dayKey == dayFilter }
        if (exactDay.isNotEmpty()) exactDay else events
      } else {
        val monthPrefix = String.format(Locale.US, "%04d-%02d-", displayYear, displayMonthZeroBased + 1)
        val inMonth = events.filter { it.dayKey.startsWith(monthPrefix) }
        inMonth.ifEmpty { events }
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "📅 Calendario y Eventos",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                if (isCloudSyncActive) "Sincronizado en tiempo real • Lazos de amor"
                else "Lazos de amor • Recordatorios automáticos",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 14.dp else 20.dp

      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (!isCloudSyncActive && !isSignedInWithGoogle) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Conecta tu cuenta de Google para sincronizar el calendario de eventos en tiempo real.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (authError != null) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = authError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = {
                    authError = null
                    isSigningIn = true
                    onGoogleSignInClicked(
                      context = context,
                      credentialManager = credentialManager,
                      onAuthSuccess = {
                        isSigningIn = false
                        onGoogleAuthSuccess()
                      },
                      onAuthError = { msg ->
                        isSigningIn = false
                        authError = msg
                      },
                      scope = coroutineScope,
                      onAuthCancelled = { isSigningIn = false },
                    )
                  },
                  enabled = !isSigningIn,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("events_google_signin_button"),
                ) {
                  if (isSigningIn) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = MaterialTheme.colorScheme.primary,
                      strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Conectando...", color = MaterialTheme.colorScheme.primary)
                  } else {
                    Text(
                      text = "Sincronizar con Google",
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
          }
        }

        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  modifier = Modifier.size(40.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  contentColor = MaterialTheme.colorScheme.primary,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.NotificationsActive,
                      contentDescription = null,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Recibe avisos de nuevos eventos",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Activa notificaciones para recibir recordatorios 1 día y 2 horas antes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Button(
                  onClick = {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  },
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.testTag("events_enable_notifications_button"),
                ) {
                  Text("Activar", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }

        if (!eventsSyncError.isNullOrBlank()) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CloudOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Mostrando eventos guardados sin conexión ($eventsSyncError).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Calendario mensual interactivo con miniaturas en cada día con evento
        item {
          MonthlyVisualCalendarCard(
            year = displayYear,
            monthZeroBased = displayMonthZeroBased,
            monthTitle = monthTitle,
            todayKey = todayKey,
            selectedDayKey = selectedDayKey,
            eventsByDay = eventsByDay,
            onPrevMonth = {
              val cal =
                Calendar.getInstance().apply {
                  set(Calendar.YEAR, displayYear)
                  set(Calendar.MONTH, displayMonthZeroBased)
                  add(Calendar.MONTH, -1)
                }
              displayYear = cal.get(Calendar.YEAR)
              displayMonthZeroBased = cal.get(Calendar.MONTH)
              selectedDayKey = null
            },
            onNextMonth = {
              val cal =
                Calendar.getInstance().apply {
                  set(Calendar.YEAR, displayYear)
                  set(Calendar.MONTH, displayMonthZeroBased)
                  add(Calendar.MONTH, 1)
                }
              displayYear = cal.get(Calendar.YEAR)
              displayMonthZeroBased = cal.get(Calendar.MONTH)
              selectedDayKey = null
            },
            onGoToday = {
              val now = Calendar.getInstance()
              displayYear = now.get(Calendar.YEAR)
              displayMonthZeroBased = now.get(Calendar.MONTH)
              selectedDayKey = null
            },
            onDayClicked = { dayKey, dayEvents ->
              selectedDayKey = if (selectedDayKey == dayKey) null else dayKey
              if (dayEvents.isNotEmpty()) {
                selectedEventDetail = dayEvents.first()
              }
            },
          )
        }

        // Encabezado de lista de eventos
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (!selectedDayKey.isNullOrBlank() && eventsByDay[selectedDayKey].orEmpty().isNotEmpty()) {
                  "EVENTOS DEL DÍA SELECCIONADO"
                } else {
                  "PRÓXIMOS EVENTOS (${events.size})"
                },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            if (selectedDayKey != null) {
              TextButton(onClick = { selectedDayKey = null }) {
                Text("Ver todos", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }

        if (visibleEvents.isEmpty()) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth().testTag("events_empty_state"),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Surface(
                  modifier = Modifier.size(52.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  contentColor = MaterialTheme.colorScheme.primary,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.CalendarMonth,
                      contentDescription = null,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "No hay eventos programados aún",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    "Cuando el equipo pastoral publique un nuevo evento, aparecerá aquí con su foto en el calendario y recibirás una notificación automática.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(items = visibleEvents, key = { it.id }) { event ->
            EventListCard(
              event = event,
              onClick = { selectedEventDetail = event },
            )
          }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }

  val activeDetail = selectedEventDetail
  if (activeDetail != null) {
    EventDetailDialog(
      event = activeDetail,
      onShare = {
        val shareText =
          buildString {
            appendLine("📅 ${activeDetail.titulo} — Lazos de amor")
            appendLine("Fecha: ${activeDetail.formattedFullDate}")
            appendLine("Hora: ${activeDetail.horaTexto}")
            appendLine("Lugar: ${activeDetail.lugar}")
            if (activeDetail.descripcion.isNotBlank()) {
              appendLine()
              appendLine(activeDetail.descripcion)
            }
          }
        val intent =
          Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, activeDetail.titulo)
            putExtra(Intent.EXTRA_TEXT, shareText)
          }
        context.startActivity(Intent.createChooser(intent, "Compartir evento"))
      },
      onDismiss = { selectedEventDetail = null },
    )
  }
}

@Composable
private fun MonthlyVisualCalendarCard(
  year: Int,
  monthZeroBased: Int,
  monthTitle: String,
  todayKey: String,
  selectedDayKey: String?,
  eventsByDay: Map<String, List<ChurchEventItem>>,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onGoToday: () -> Unit,
  onDayClicked: (String, List<ChurchEventItem>) -> Unit,
) {
  val cells =
    remember(year, monthZeroBased) {
      buildMonthCalendarCells(year = year, monthZeroBased = monthZeroBased)
    }
  val rows = remember(cells) { cells.chunked(7) }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("events_monthly_calendar_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      // Encabezado del mes
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onPrevMonth,
          modifier = Modifier.size(48.dp).testTag("calendar_prev_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Mes anterior",
            tint = MaterialTheme.colorScheme.primary,
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
          )
          TextButton(
            onClick = onGoToday,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
          ) {
            Text(
              text = "Ir a hoy",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        IconButton(
          onClick = onNextMonth,
          modifier = Modifier.size(48.dp).testTag("calendar_next_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Mes siguiente",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Nombres de días de la semana
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        WEEKDAY_HEADERS.forEach { dayLetter ->
          Text(
            text = dayLetter,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Celdas del calendario mensual
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { week ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            week.forEach { dayNumber ->
              if (dayNumber == null) {
                Spacer(modifier = Modifier.weight(1f).aspectRatio(0.95f))
              } else {
                val dayKey = formatEventDayKey(year, monthZeroBased, dayNumber)
                val dayEvents = eventsByDay[dayKey].orEmpty()
                val isToday = dayKey == todayKey
                val isSelected = dayKey == selectedDayKey

                CalendarDayCell(
                  dayNumber = dayNumber,
                  dayKey = dayKey,
                  dayEvents = dayEvents,
                  isToday = isToday,
                  isSelected = isSelected,
                  onClick = { onDayClicked(dayKey, dayEvents) },
                  modifier = Modifier.weight(1f).aspectRatio(0.95f),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CalendarDayCell(
  dayNumber: Int,
  dayKey: String,
  dayEvents: List<ChurchEventItem>,
  isToday: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasEvent = dayEvents.isNotEmpty()
  val firstEvent = dayEvents.firstOrNull()
  val thumbnailBitmap =
    remember(firstEvent?.id, firstEvent?.imagenBase64) {
      firstEvent?.imagenBase64
        ?.takeIf { it.isNotBlank() }
        ?.let { EventImageCodec.decodeBase64ToBitmap(it)?.asImageBitmap() }
    }

  val crimsonHighlight = MaterialTheme.colorScheme.primary
  val targetBorderColor =
    when {
      hasEvent -> crimsonHighlight
      isSelected -> crimsonHighlight
      isToday -> crimsonHighlight.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }
  val borderColor by
    animateColorAsState(
      targetValue = targetBorderColor,
      animationSpec = tween(220),
      label = "calendar_cell_border",
    )
  val borderWidth = if (hasEvent || isSelected) 2.dp else 1.dp
  val cellShape = RoundedCornerShape(10.dp)
  val cellInteraction = remember { MutableInteractionSource() }

  Box(
    modifier =
      modifier
        .bounceOnPress(cellInteraction, pressedScale = 0.94f)
        .clip(cellShape)
        .background(
          when {
            hasEvent && thumbnailBitmap == null -> crimsonHighlight.copy(alpha = 0.14f)
            isToday -> crimsonHighlight.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
          }
        )
        .border(width = borderWidth, color = borderColor, shape = cellShape)
        .clickable(interactionSource = cellInteraction, indication = null, onClick = onClick)
        .testTag("calendar_day_$dayKey"),
  ) {
    if (thumbnailBitmap != null) {
      Image(
        bitmap = thumbnailBitmap,
        contentDescription = firstEvent?.titulo ?: "Evento del día $dayNumber",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Black.copy(alpha = 0.58f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.45f),
                  )
              )
            )
      )
    }

    Text(
      text = dayNumber.toString(),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (hasEvent || isToday) FontWeight.ExtraBold else FontWeight.Medium,
      color =
        when {
          thumbnailBitmap != null -> Color.White
          hasEvent || isToday -> crimsonHighlight
          else -> MaterialTheme.colorScheme.onSurface
        },
      modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 5.dp, vertical = 3.dp),
    )

    if (hasEvent && thumbnailBitmap == null) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 5.dp)
            .size(7.dp)
            .clip(CircleShape)
            .background(crimsonHighlight)
      )
    }

    if (dayEvents.size > 1) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = crimsonHighlight,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
      ) {
        Text(
          text = "+${dayEvents.size - 1}",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventListCard(
  event: ChurchEventItem,
  onClick: () -> Unit,
) {
  val thumbnailBitmap =
    remember(event.id, event.imagenBase64) {
      event.imagenBase64
        .takeIf { it.isNotBlank() }
        ?.let { EventImageCodec.decodeBase64ToBitmap(it)?.asImageBitmap() }
    }

  val interactionSource = remember { MutableInteractionSource() }
  Card(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .bounceOnPress(interactionSource)
        .testTag("event_card_${event.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(74.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      ) {
        if (thumbnailBitmap != null) {
          Image(
            bitmap = thumbnailBitmap,
            contentDescription = event.titulo,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Event,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(30.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = event.titulo,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          InfoBadgePill(
            text = event.formattedDateTimeSummary,
            icon = Icons.Filled.Schedule,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary,
          )
          InfoBadgePill(
            text = event.lugar,
            icon = Icons.Filled.LocationOn,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            borderColor = MaterialTheme.colorScheme.outline,
          )
        }
        if (event.descripcion.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = event.descripcion,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventDetailDialog(
  event: ChurchEventItem,
  onShare: () -> Unit,
  onDismiss: () -> Unit,
) {
  val fullBitmap =
    remember(event.id, event.imagenBase64) {
      event.imagenBase64
        .takeIf { it.isNotBlank() }
        ?.let { EventImageCodec.decodeBase64ToBitmap(it)?.asImageBitmap() }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text = event.titulo,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (fullBitmap != null) {
          Image(
            bitmap = fullBitmap,
            contentDescription = event.titulo,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          InfoBadgePill(
            text = event.formattedFullDate,
            icon = Icons.Filled.CalendarMonth,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary,
          )
          InfoBadgePill(
            text = event.horaTexto,
            icon = Icons.Filled.Schedule,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary,
          )
        }

        InfoBadgePill(
          text = event.lugar,
          icon = Icons.Filled.LocationOn,
          containerColor = MaterialTheme.colorScheme.background,
          contentColor = MaterialTheme.colorScheme.onSurface,
          borderColor = MaterialTheme.colorScheme.outline,
        )

        if (event.descripcion.isNotBlank()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Text(
            text = event.descripcion,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Text("Cerrar")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onShare,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
      ) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Compartir", color = MaterialTheme.colorScheme.primary)
      }
    },
  )
}

internal fun buildMonthCalendarCells(year: Int, monthZeroBased: Int): List<Int?> {
  val cal =
    Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, 1)
    }
  val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
  val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
  return (0 until totalCells).map { idx ->
    val day = idx - firstDayOffset + 1
    if (day in 1..daysInMonth) day else null
  }
}
