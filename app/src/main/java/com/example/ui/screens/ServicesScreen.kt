package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import com.example.ui.components.WrapFlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.model.LocationConfig
import com.example.model.OfrendasConfig
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import com.example.model.SermonItem
import com.example.model.extractSeriesOptions
import com.example.model.filterArchivedSermons
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.LiveSermonHighlightCard
import com.example.ui.components.OfrendasDialog
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.PrayerRequestDialog
import com.example.ui.components.SermonArchiveCard
import com.example.ui.components.SermonDetailDialog
import com.example.ui.components.bounceOnPress

private enum class ServicesSectionTab(val label: String) {
  PREDICAS("En Vivo y Videoteca"),
  HORARIOS("Horarios Semanales"),
}

@Composable
fun ServicesScreen(
  schedules: List<ScheduleItem>,
  allSchedules: List<ScheduleItem>,
  locationConfig: LocationConfig,
  selectedFilter: ScheduleFilter,
  expandedScheduleId: String?,
  todayDayOfWeek: Int,
  sermons: List<SermonItem>,
  ofrendasConfig: OfrendasConfig,
  isSignedInWithGoogle: Boolean,
  isSermonsSyncActive: Boolean,
  sermonsSyncError: String?,
  isSyncingYoutube: Boolean = false,
  youtubeSyncStatus: String? = null,
  isSubmittingPrayer: Boolean,
  isAdminAuthenticated: Boolean = false,
  eventsCount: Int = 0,
  hasUnreadPastorReply: Boolean = false,
  onSyncYoutube: () -> Unit = {},
  onOpenEvents: () -> Unit = {},
  onOpenPastoralChat: () -> Unit = {},
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  onGoogleAuthSuccess: () -> Unit,
  onOpenSermonAdmin: () -> Unit,
  onSubmitPrayerRequest: (nombre: String, mensaje: String, sermonTitulo: String, onDone: (Boolean, String) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  LaunchedEffect(Unit) {
    onSyncYoutube()
  }

  var selectedSection by rememberSaveable { mutableStateOf(ServicesSectionTab.PREDICAS) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedSeries by rememberSaveable { mutableStateOf<String?>(null) }

  var activeSermonDetail by remember { mutableStateOf<SermonItem?>(null) }
  var showOfrendasDialog by remember { mutableStateOf(false) }
  var prayerTargetSermonTitle by remember { mutableStateOf<String?>(null) }
  var isSigningInGoogle by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  val liveSermon = remember(sermons) { sermons.firstOrNull { it.esEnVivo } }
  val seriesOptions = remember(sermons) { extractSeriesOptions(sermons) }
  val archivedSermons =
    remember(sermons, searchQuery, selectedSeries) {
      filterArchivedSermons(sermons, searchQuery, selectedSeries)
    }

  val shareScheduleAction = {
    val shareBody = buildShareScheduleText(allSchedules, locationConfig.fullAddress)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Horarios - Lazos de amor")
        putExtra(Intent.EXTRA_TEXT, shareBody)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir horarios"))
  }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp

    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().imePadding(),
      contentPadding = PaddingValues(start = horizontalPadding, top = 20.dp, end = horizontalPadding, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column {
          PageTitleHeader(
            title = "Servicios y Prédicas",
            eyebrow = "Transmisiones • Videoteca • Horarios",
            titleStyle =
              MaterialTheme.typography.headlineMedium.copy(
                fontSize = 22.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.25).sp,
              ),
            titleMaxLines = 2,
            trailingContent = {
              Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = onOpenSermonAdmin,
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier =
                    Modifier.defaultMinSize(minHeight = 48.dp)
                      .testTag("services_admin_predicas_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (isAdminAuthenticated) "Panel Pastoral" else "Admin Prédicas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }

                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ) {
                  IconButton(
                    onClick = shareScheduleAction,
                    modifier = Modifier.testTag("header_share_schedule_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Share,
                      contentDescription = "Compartir horarios",
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            },
            modifier = Modifier.testTag("services_header"),
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Selector de sección entre En Vivo / Videoteca y Horarios Semanales
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ServicesSectionTab.entries.forEach { tab ->
              val selected = tab == selectedSection
              FilterChip(
                selected = selected,
                onClick = { selectedSection = tab },
                leadingIcon = {
                  Icon(
                    imageVector =
                      if (tab == ServicesSectionTab.PREDICAS) Icons.Filled.LiveTv
                      else Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = {
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.primary,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.weight(1f).testTag("services_tab_${tab.name.lowercase()}"),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          val eventsCardInteraction = remember { MutableInteractionSource() }
          Surface(
            onClick = onOpenEvents,
            interactionSource = eventsCardInteraction,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
            shadowElevation = 2.dp,
            tonalElevation = 0.dp,
            modifier =
              Modifier.fillMaxWidth()
                .bounceOnPress(eventsCardInteraction)
                .testTag("services_open_events_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                contentColor = MaterialTheme.colorScheme.primary,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Event,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "📅 Calendario y Eventos",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (eventsCount > 0) "$eventsCount eventos próximos en Lazos de amor"
                    else "Consulta las próximas fechas especiales",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Abrir calendario de eventos",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          val chatCardInteraction = remember { MutableInteractionSource() }
          Surface(
            onClick = onOpenPastoralChat,
            interactionSource = chatCardInteraction,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
            shadowElevation = 2.dp,
            tonalElevation = 0.dp,
            modifier =
              Modifier.fillMaxWidth()
                .bounceOnPress(chatCardInteraction)
                .testTag("services_open_pastoral_chat_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                contentColor = MaterialTheme.colorScheme.primary,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Forum,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "💬 Hablar con un Pastor",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (hasUnreadPastorReply) "Tienes una nueva respuesta en Consejería"
                    else "Chat privado 1 a 1 de consejería y oración",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Abrir chat pastoral",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      // Estado En Vivo destacado (visible arriba si existe transmisión activa)
      if (liveSermon != null) {
        item(key = "live_${liveSermon.id}") {
          LiveSermonHighlightCard(
            sermon = liveSermon,
            onOpenOfrendas = { showOfrendasDialog = true },
            onOpenPrayerRequest = { prayerTargetSermonTitle = liveSermon.titulo },
            suppressEmbeddedPlayer = activeSermonDetail != null,
          )
        }
      }

      if (selectedSection == ServicesSectionTab.PREDICAS) {
        if (!isSermonsSyncActive && !isSignedInWithGoogle) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Sincronización opcional con Google: entra libremente y conecta Google solo si deseas sincronizar la nube en tiempo real.",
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
                    isSigningInGoogle = true
                    onGoogleAuthSuccess.let { refreshCallback ->
                      onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                          isSigningInGoogle = false
                          refreshCallback()
                        },
                        onAuthError = { msg ->
                          isSigningInGoogle = false
                          authError = msg
                        },
                        scope = coroutineScope,
                        onAuthCancelled = { isSigningInGoogle = false },
                      )
                    }
                  },
                  enabled = !isSigningInGoogle,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier =
                    Modifier.fillMaxWidth().height(48.dp).testTag("sermons_google_signin_button"),
                ) {
                  if (isSigningInGoogle) {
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
        } else if (sermonsSyncError != null) {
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
                  text = "Mostrando respaldo local de prédicas ($sermonsSyncError).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        item {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "VIDEOTECA DE PRÉDICAS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = onSyncYoutube,
                enabled = !isSyncingYoutube,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier =
                  Modifier.defaultMinSize(minHeight = 48.dp)
                    .testTag("sermons_sync_youtube_button"),
              ) {
                if (isSyncingYoutube) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (isSyncingYoutube) "Sincronizando..." else "↻ Sincronizar",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val sermonsCountLabel =
              if (sermons.size == 1) "1 prédica" else "${sermons.size} prédicas"
            val syncStatusLabel =
              when {
                !youtubeSyncStatus.isNullOrBlank() ->
                  "☁️ $youtubeSyncStatus · $sermonsCountLabel"
                isSermonsSyncActive ->
                  "☁️ Videoteca sincronizada · $sermonsCountLabel disponibles"
                isSignedInWithGoogle && sermonsSyncError == null ->
                  "☁️ Conectando videoteca en vivo..."
                else ->
                  "☁️ YouTube @milatoluca y Spotify · $sermonsCountLabel disponibles"
              }

            Surface(
              modifier = Modifier.fillMaxWidth().testTag("sermons_sync_status_indicator"),
              shape = RoundedCornerShape(10.dp),
              color =
                if (isSermonsSyncActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surface,
              border =
                BorderStroke(
                  width = 1.dp,
                  color =
                    if (isSermonsSyncActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.outline,
                ),
            ) {
              Text(
                text = syncStatusLabel,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (isSermonsSyncActive) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSermonsSyncActive) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Buscar por título o predicador...") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(
                      imageVector = Icons.Filled.Clear,
                      contentDescription = "Limpiar búsqueda",
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surface,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
              modifier = Modifier.fillMaxWidth().testTag("sermon_search_input"),
            )

            if (seriesOptions.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = selectedSeries == null,
                  onClick = { selectedSeries = null },
                  label = { Text("Todas las series") },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primary,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                      containerColor = MaterialTheme.colorScheme.surface,
                      labelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                seriesOptions.forEach { series ->
                  val isSelected = selectedSeries == series
                  FilterChip(
                    selected = isSelected,
                    onClick = { selectedSeries = if (isSelected) null else series },
                    label = { Text(series) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                      ),
                  )
                }
              }
            }
          }
        }

        if (archivedSermons.isEmpty()) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth().testTag("sermon_empty_state"),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Filled.VideoLibrary,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text =
                    if (searchQuery.isNotBlank() || selectedSeries != null) {
                      "No se encontraron prédicas con ese filtro"
                    } else {
                      "Aún no hay prédicas archivadas en la videoteca"
                    },
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    "Cuando finalice una transmisión en vivo o se agregue una enseñanza en Admin Prédicas, aparecerá aquí ordenada por fecha.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedButton(
                    onClick = { showOfrendasDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  ) {
                    Text("💛 Dar Ofrenda", color = MaterialTheme.colorScheme.primary)
                  }
                  Button(
                    onClick = { prayerTargetSermonTitle = "" },
                    shape = RoundedCornerShape(12.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                      ),
                  ) {
                    Text("🙏 Petición de Oración")
                  }
                }
              }
            }
          }
        } else {
          items(
            items = archivedSermons,
            key = { it.id },
            contentType = { "sermon_card" },
          ) { sermon ->
            SermonArchiveCard(
              sermon = sermon,
              onClick = { activeSermonDetail = sermon },
            )
          }
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScheduleFilter.entries.forEach { filter ->
              val selected = filter == selectedFilter
              FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                  Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
              )
            }
          }
        }

        items(
          items = schedules,
          key = { it.id },
          contentType = { "schedule_card" },
        ) { item ->
          val isToday = item.dayOfWeekCalendar == todayDayOfWeek
          val isExpanded = expandedScheduleId == item.id

          ScheduleDayCard(
            item = item,
            isToday = isToday,
            isExpanded = isExpanded,
            onClick = { onToggleExpand(item.id) },
          )
        }

        item {
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedButton(
            onClick = shareScheduleAction,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_schedule_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Compartir horarios de la semana",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }

  val detailSermon = activeSermonDetail
  if (detailSermon != null) {
    SermonDetailDialog(
      sermon = detailSermon,
      onDismiss = { activeSermonDetail = null },
      onOpenOfrendas = { showOfrendasDialog = true },
      onOpenPrayerRequest = { prayerTargetSermonTitle = detailSermon.titulo },
    )
  }

  if (showOfrendasDialog) {
    OfrendasDialog(
      ofrendasConfig = ofrendasConfig,
      onDismiss = { showOfrendasDialog = false },
    )
  }

  val prayerSermon = prayerTargetSermonTitle
  if (prayerSermon != null) {
    PrayerRequestDialog(
      sermonTitulo = prayerSermon,
      isSubmitting = isSubmittingPrayer,
      isSignedInWithGoogle = isSignedInWithGoogle,
      onOpenPastoralChat = onOpenPastoralChat,
      onDismiss = { prayerTargetSermonTitle = null },
      onSubmit = { nombre, mensaje, onDone ->
        onSubmitPrayerRequest(nombre, mensaje, prayerSermon, onDone)
      },
    )
  }
}

@Composable
private fun ScheduleDayCard(
  item: ScheduleItem,
  isToday: Boolean,
  isExpanded: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val animatedBorderColor by
    animateColorAsState(
      targetValue =
        if (isToday || isExpanded) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline,
      animationSpec = tween(220),
      label = "schedule_card_border",
    )

  Card(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .bounceOnPress(interactionSource)
        .testTag("schedule_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border =
      BorderStroke(
        width = if (isToday || isExpanded) 1.5.dp else 1.dp,
        color = animatedBorderColor,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isToday) 3.dp else 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          modifier = Modifier.width(56.dp),
          shape = RoundedCornerShape(14.dp),
          color =
            if (isToday) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primaryContainer,
          contentColor =
            if (isToday) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.primary,
        ) {
          Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = item.dayShort,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            if (isToday) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "HOY",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = item.dayName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Icon(
              imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (isExpanded) "Ocultar detalles" else "Ver detalles",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(10.dp))

          WrapFlowRow(
            horizontalSpacing = 8.dp,
            verticalSpacing = 8.dp,
          ) {
            if (item.times.isNotEmpty()) {
              item.times.forEach { time ->
                InfoBadgePill(
                  text = time,
                  icon = Icons.Filled.Schedule,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            } else {
              InfoBadgePill(
                text = "Reunión de sábado",
                icon = Icons.Filled.Schedule,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }

            InfoBadgePill(
              text = item.location,
              icon = Icons.Filled.LocationOn,
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              borderColor = MaterialTheme.colorScheme.outline,
            )
          }
        }
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter =
          expandVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
          ) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column {
          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = item.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private fun buildShareScheduleText(
  schedules: List<ScheduleItem>,
  fullAddress: String,
): String = buildString {
  appendLine("Servicios y Discipulados - Lazos de amor")
  appendLine("Dirección: $fullAddress")
  appendLine()
  schedules.forEach { item ->
    val timeText =
      if (item.times.isEmpty()) "Horario de sábado" else item.times.joinToString(" y ")
    appendLine("• ${item.dayName} ($timeText): ${item.title} (${item.subtitle}) — Ubicación: ${item.location}")
  }
}
