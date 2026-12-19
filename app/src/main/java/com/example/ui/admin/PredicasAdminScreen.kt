package com.example.ui.admin

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.ComunicadoRepository
import com.example.data.SermonRepository
import com.example.model.AdminConfigData
import com.example.model.AdminSessionState
import com.example.model.ChurchEventItem
import com.example.model.CongregationUsageStats
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.OfrendasConfig
import com.example.model.OnlineUserPresence
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
import com.example.model.PrayerRequestItem
import com.example.model.SermonItem
import com.example.model.buildEmbeddedVideoInfo
import com.example.model.formatPresenceElapsed
import com.example.ui.components.InfoBadgePill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private enum class PastoralTab(val label: String) {
  PREDICAS("Prédicas"),
  DISCIPULADOS("Discipulados"),
  EVENTOS("Eventos"),
  CONSEJERIA("Consejería"),
  ORACION("Oración"),
  IGLESIA("Iglesia y Acceso"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredicasAdminScreen(
  sermons: List<SermonItem>,
  events: List<ChurchEventItem>,
  discipulados: List<DiscipuladoItem> = emptyList(),
  prayerRequests: List<PrayerRequestItem>,
  prayerRequestsError: String?,
  adminChatThreads: List<PastoralChatThread> = emptyList(),
  selectedAdminChatId: String? = null,
  adminChatMessages: List<PastoralChatMessage> = emptyList(),
  adminChatsError: String? = null,
  isSendingChatReply: Boolean = false,
  isSermonsSyncActive: Boolean = false,
  initialPastoralTabKey: String = "PREDICAS",
  onlineUsers: List<OnlineUserPresence> = emptyList(),
  usageStats: CongregationUsageStats = CongregationUsageStats(),
  initiallyExpandedPresence: Boolean = false,
  ofrendasConfig: OfrendasConfig,
  adminSession: AdminSessionState,
  adminConfig: AdminConfigData,
  isSignedInWithGoogle: Boolean,
  currentUserEmail: String?,
  isMutating: Boolean,
  isMutatingEvent: Boolean,
  isMutatingDiscipulado: Boolean = false,
  onGoogleAuthChanged: () -> Unit,
  onCreatePredica: (
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    esEnVivo: Boolean,
    fechaMillis: Long,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onToggleLive: (sermonId: String, esEnVivo: Boolean, onDone: (Boolean, String) -> Unit) -> Unit,
  onUpdatePredica: (
    sermonId: String,
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onDeletePredica: (sermonId: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onCreateDiscipulado: (
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
  onUpdateDiscipulado: (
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
  ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
  onDeleteDiscipulado: (discipuladoId: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
  onCreateEvent: (
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onUpdateEvent: (
    eventoId: String,
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  onDeleteEvent: (eventoId: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onDeletePrayerRequest: (peticionId: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onSelectAdminChatThread: (String?) -> Unit = {},
  onSendPastorChatReply: (PastoralChatThread, String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
  onSetAdminChatArchived: (String, Boolean, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
  onSaveOfrendasConfig: (OfrendasConfig, onDone: () -> Unit) -> Unit,
  onSaveAdminAccessConfig: (
    pinMaestro: String,
    correos: List<String>,
    youtubeChannelId: String,
    spotifyRssUrl: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onOpenGeneralChurchAdmin: () -> Unit,
  onSignOutAdmin: () -> Unit,
  onClose: () -> Unit,
) {
  var activeTab by rememberSaveable {
    mutableStateOf(
      PastoralTab.entries.firstOrNull { it.name == initialPastoralTabKey } ?: PastoralTab.PREDICAS
    )
  }
  LaunchedEffect(initialPastoralTabKey) {
    PastoralTab.entries.firstOrNull { it.name == initialPastoralTabKey }?.let { requested ->
      activeTab = requested
    }
  }
  var isPresenceExpanded by rememberSaveable { mutableStateOf(initiallyExpandedPresence) }
  LaunchedEffect(initiallyExpandedPresence) {
    if (initiallyExpandedPresence) {
      isPresenceExpanded = true
    }
  }
  val mainScrollState = rememberScrollState()
  BackHandler {
    if (activeTab == PastoralTab.CONSEJERIA && selectedAdminChatId != null) {
      onSelectAdminChatThread(null)
    } else {
      onClose()
    }
  }

  val context = LocalContext.current
  LaunchedEffect(Unit) {
    ComunicadoRepository.enableFirestoreNetwork(context)
    onGoogleAuthChanged()
  }
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isSigningInGoogle by remember { mutableStateOf(false) }
  var feedbackMessage by remember { mutableStateOf<String?>(null) }
  var isFeedbackError by remember { mutableStateOf(false) }
  var statusDialogTitle by remember { mutableStateOf<String?>(null) }
  var statusDialogBody by remember { mutableStateOf<String?>(null) }
  var statusDialogIsError by remember { mutableStateOf(false) }

  var titulo by remember { mutableStateOf("") }
  var predicador by remember { mutableStateOf("") }
  var serie by remember { mutableStateOf("") }
  var sermonFechaMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  var urlOriginal by remember { mutableStateOf("") }
  var notas by remember { mutableStateOf("") }
  var esEnVivo by remember { mutableStateOf(false) }

  var editingSermon by remember { mutableStateOf<SermonItem?>(null) }
  var deletingSermon by remember { mutableStateOf<SermonItem?>(null) }

  var banco by remember(ofrendasConfig) { mutableStateOf(ofrendasConfig.banco) }
  var beneficiario by remember(ofrendasConfig) { mutableStateOf(ofrendasConfig.beneficiario) }
  var clabe by remember(ofrendasConfig) { mutableStateOf(ofrendasConfig.clabe) }
  var numeroCuenta by remember(ofrendasConfig) { mutableStateOf(ofrendasConfig.numeroCuenta) }
  var conceptoSugerido by remember(ofrendasConfig) { mutableStateOf(ofrendasConfig.conceptoSugerido) }

  var pinMaestroInput by remember(adminConfig) { mutableStateOf(adminConfig.pinMaestro) }
  var correosInput by remember(adminConfig) {
    mutableStateOf(adminConfig.correosAutorizados.joinToString("\n"))
  }
  var youtubeChannelIdInput by remember(adminConfig) {
    mutableStateOf(adminConfig.youtubeChannelId)
  }
  var spotifyRssUrlInput by remember(adminConfig) {
    mutableStateOf(adminConfig.spotifyRssUrl)
  }

  val embedPreview = remember(urlOriginal) { buildEmbeddedVideoInfo(urlOriginal) }
  val formattedSermonDate =
    remember(sermonFechaMillis) {
      SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))
        .format(Date(sermonFechaMillis))
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Panel Pastoral",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                listOfNotNull(
                  adminSession.authMethod.takeIf { it.isNotBlank() },
                  adminSession.adminEmail ?: currentUserEmail,
                ).joinToString(" • ").ifBlank { "Sesión Admin Activa" },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onClose, modifier = Modifier.testTag("predicas_admin_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Volver a la app",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        actions = {
          TextButton(
            onClick = onSignOutAdmin,
            modifier = Modifier.testTag("admin_logout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = "Cerrar sesión Admin",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Salir",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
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
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(mainScrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Pestañas exclusivas del Panel Pastoral
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val unreadChatsCount = remember(adminChatThreads) {
            adminChatThreads.count { it.noLeidoAdmin && !it.archivado }
          }
          PastoralTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val labelText =
              when {
                tab == PastoralTab.CONSEJERIA && unreadChatsCount > 0 ->
                  "${tab.label} ($unreadChatsCount)"
                tab == PastoralTab.ORACION && prayerRequests.isNotEmpty() ->
                  "${tab.label} (${prayerRequests.size})"
                tab == PastoralTab.EVENTOS && events.isNotEmpty() ->
                  "${tab.label} (${events.size})"
                tab == PastoralTab.DISCIPULADOS && discipulados.isNotEmpty() ->
                  "${tab.label} (${discipulados.size})"
                else -> tab.label
              }
            FilterChip(
              selected = selected,
              onClick = { activeTab = tab },
              leadingIcon = {
                Icon(
                  imageVector =
                    when (tab) {
                      PastoralTab.PREDICAS -> Icons.Filled.LiveTv
                      PastoralTab.DISCIPULADOS -> Icons.Filled.AutoStories
                      PastoralTab.EVENTOS -> Icons.Filled.Event
                      PastoralTab.CONSEJERIA -> Icons.Filled.Forum
                      PastoralTab.ORACION -> Icons.Filled.VolunteerActivism
                      PastoralTab.IGLESIA -> Icons.Filled.Settings
                    },
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(labelText, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                  containerColor = MaterialTheme.colorScheme.surface,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  iconColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.testTag("pastoral_tab_${tab.name.lowercase()}"),
            )
          }
        }

        // Panel de Estadísticas de Uso de la Congregación (miembros_app + en línea ahora)
        PastoralUsageStatsCard(
          usageStats = usageStats,
        )

        // Tarjeta desplegable de presencia en vivo ("Quiénes están conectados")
        OnlinePresencePastoralCard(
          onlineUsers = onlineUsers,
          expanded = isPresenceExpanded,
          onToggleExpanded = { isPresenceExpanded = !isPresenceExpanded },
        )

        // Estado de conexión Google para operaciones en Firestore
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text =
                  if (isSignedInWithGoogle) {
                    "Nube conectada: ${currentUserEmail ?: "Cuenta Google"}"
                  } else {
                    "Conecta tu Google Autorizado para publicar en Firestore y leer peticiones en la nube"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (!isSignedInWithGoogle) {
              OutlinedButton(
                onClick = {
                  feedbackMessage = null
                  isSigningInGoogle = true
                  onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                      isSigningInGoogle = false
                      onGoogleAuthChanged()
                    },
                    onAuthError = { err ->
                      isSigningInGoogle = false
                      isFeedbackError = true
                      feedbackMessage = err
                    },
                    scope = coroutineScope,
                    onAuthCancelled = { isSigningInGoogle = false },
                  )
                },
                enabled = !isSigningInGoogle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier =
                  Modifier.fillMaxWidth().height(48.dp).testTag("predicas_admin_google_signin"),
              ) {
                if (isSigningInGoogle) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Iniciando sesión...", color = MaterialTheme.colorScheme.primary)
                } else {
                  Text(
                    text = "Conectar cuenta Google",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            } else {
              TextButton(
                onClick = {
                  signOutGoogle(
                    credentialManager = credentialManager,
                    scope = coroutineScope,
                    onSignOutComplete = onGoogleAuthChanged,
                  )
                },
              ) {
                Text("Cambiar cuenta de Google", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }

        if (feedbackMessage != null) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color =
              if (isFeedbackError) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.primaryContainer,
            border =
              BorderStroke(
                1.dp,
                if (isFeedbackError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
              ),
          ) {
            Text(
              text = feedbackMessage!!,
              style = MaterialTheme.typography.bodySmall,
              color =
                if (isFeedbackError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        when (activeTab) {
          PastoralTab.PREDICAS -> {
            // Formulario de creación
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = "Publicar Nueva Prédica",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Pega un enlace de YouTube, Facebook o audio y se guardará directo en Firebase.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                  value = titulo,
                  onValueChange = { if (it.length <= SermonRepository.MAX_TITLE_LENGTH) titulo = it },
                  label = { Text("Título de la prédica") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("admin_predica_title_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                  value = predicador,
                  onValueChange = {
                    if (it.length <= SermonRepository.MAX_PREACHER_LENGTH) predicador = it
                  },
                  label = { Text("Predicador") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("admin_predica_preacher_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                  onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = sermonFechaMillis }
                    DatePickerDialog(
                      context,
                      { _, year, month, dayOfMonth ->
                        val picked =
                          Calendar.getInstance().apply {
                            set(year, month, dayOfMonth, 12, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                          }
                        sermonFechaMillis = picked.timeInMillis
                      },
                      cal.get(Calendar.YEAR),
                      cal.get(Calendar.MONTH),
                      cal.get(Calendar.DAY_OF_MONTH),
                    ).show()
                  },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .defaultMinSize(minHeight = 52.dp)
                      .testTag("admin_predica_date_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Fecha de la prédica",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = formattedSermonDate,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                  value = serie,
                  onValueChange = { if (it.length <= SermonRepository.MAX_SERIES_LENGTH) serie = it },
                  label = { Text("Serie (opcional, ej. Casa de Paz)") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("admin_predica_series_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                  value = urlOriginal,
                  onValueChange = {
                    if (it.length <= SermonRepository.MAX_URL_LENGTH) urlOriginal = it
                  },
                  label = { Text("Enlace del video (YouTube, Facebook o audio)") },
                  placeholder = { Text("https://youtu.be/... o https://...") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("admin_predica_url_input"),
                )

                if (urlOriginal.isNotBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  val detectedPlatformLabel =
                    when (embedPreview.plataforma) {
                      "facebook" -> "Facebook"
                      "audio" -> "Audio"
                      else -> "YouTube"
                    }
                  InfoBadgePill(
                    text =
                      if (embedPreview.isValid) {
                        "Detectado: $detectedPlatformLabel"
                      } else {
                        "Enlace no reconocido"
                      },
                    icon = if (embedPreview.isValid) Icons.Filled.CheckCircle else null,
                    containerColor =
                      if (embedPreview.isValid) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                  value = notas,
                  onValueChange = { if (it.length <= SermonRepository.MAX_NOTES_LENGTH) notas = it },
                  label = { Text("Cita bíblica / Resumen (opcional)") },
                  minLines = 3,
                  maxLines = 8,
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("admin_predica_notes_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Transmitiendo En Vivo Ahora",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        if (esEnVivo) "Se mostrará destacada arriba con indicador EN VIVO"
                        else "Se guardará directamente en la Videoteca",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Switch(
                    checked = esEnVivo,
                    onCheckedChange = { esEnVivo = it },
                    colors =
                      SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                      ),
                    modifier = Modifier.testTag("admin_predica_live_switch"),
                  )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                  onClick = {
                    when {
                      titulo.isBlank() -> {
                        isFeedbackError = true
                        feedbackMessage = "Escribe un título para la prédica."
                      }
                      predicador.isBlank() -> {
                        isFeedbackError = true
                        feedbackMessage = "Escribe el nombre del predicador."
                      }
                      !embedPreview.isValid -> {
                        isFeedbackError = true
                        feedbackMessage = "Ingresa un enlace válido de YouTube, Facebook o audio."
                      }
                      else -> {
                        feedbackMessage = null
                        onCreatePredica(
                          titulo,
                          predicador,
                          serie,
                          urlOriginal,
                          notas,
                          esEnVivo,
                          sermonFechaMillis,
                        ) { ok, msg ->
                          isFeedbackError = !ok
                          feedbackMessage = msg
                          statusDialogIsError = !ok
                          statusDialogTitle =
                            if (ok) "¡Prédica publicada!" else "Error al publicar en Firestore"
                          statusDialogBody = msg
                          if (ok) {
                            titulo = ""
                            predicador = ""
                            serie = ""
                            sermonFechaMillis = System.currentTimeMillis()
                            urlOriginal = ""
                            notas = ""
                            esEnVivo = false
                          }
                        }
                      }
                    }
                  },
                  enabled = !isMutating,
                  modifier =
                    Modifier.fillMaxWidth()
                      .defaultMinSize(minHeight = 52.dp)
                      .testTag("admin_predica_publish_button"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  if (isMutating) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = MaterialTheme.colorScheme.onPrimary,
                      strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardando...")
                  } else {
                    Icon(
                      imageVector = Icons.Filled.CloudUpload,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Guardar Prédica en Videoteca",
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            }

            // Lista de transmisiones y prédicas
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Transmisiones y Videoteca (${sermons.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }
                Text(
                  text =
                    if (isSermonsSyncActive) {
                      "☁️ Videoteca sincronizada en vivo (${sermons.size} en la nube). Enciende o apaga En Vivo al iniciar o terminar."
                    } else {
                      "Enciende o apaga el interruptor En Vivo al iniciar o terminar el servicio."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (isSermonsSyncActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (sermons.isEmpty()) {
                  Text(
                    text = "No hay prédicas registradas todavía.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  sermons.forEach { item ->
                    Surface(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.background,
                      border =
                        BorderStroke(
                          width = if (item.esEnVivo) 1.4.dp else 1.dp,
                          color =
                            if (item.esEnVivo) Color(0xFFC62828)
                            else MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                      Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                          Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                          ) {
                            Text(
                              text =
                                if (item.esEnVivo) "🔴 EN VIVO • ${item.platformDisplayName}"
                                else "${item.platformDisplayName} • ${item.formattedDate}",
                              style = MaterialTheme.typography.labelSmall,
                              color =
                                if (item.esEnVivo) Color(0xFFC62828)
                                else MaterialTheme.colorScheme.primary,
                              fontWeight = FontWeight.Bold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                              text = item.titulo,
                              style = MaterialTheme.typography.titleSmall,
                              color = MaterialTheme.colorScheme.onSurface,
                              fontWeight = FontWeight.Bold,
                              maxLines = 2,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                              text =
                                if (item.serie.isNotBlank()) "${item.predicador} • ${item.serie}"
                                else item.predicador,
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 2,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                          Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                              text = "En vivo",
                              style = MaterialTheme.typography.labelSmall,
                              color =
                                if (item.esEnVivo) Color(0xFFC62828)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              softWrap = false,
                            )
                            Switch(
                              checked = item.esEnVivo,
                              onCheckedChange = { nextState ->
                                onToggleLive(item.id, nextState) { ok, msg ->
                                  isFeedbackError = !ok
                                  feedbackMessage = msg
                                }
                              },
                              colors =
                                SwitchDefaults.colors(
                                  checkedThumbColor = Color.White,
                                  checkedTrackColor = Color(0xFFC62828),
                                ),
                              modifier = Modifier.testTag("admin_predica_switch_${item.id}"),
                            )
                          }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          TextButton(
                            onClick = { editingSermon = item },
                            modifier = Modifier.testTag("admin_predica_edit_${item.id}"),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Edit,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                              text = "Editar notas",
                              color = MaterialTheme.colorScheme.primary,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                          TextButton(
                            onClick = { deletingSermon = item },
                            modifier = Modifier.testTag("admin_predica_delete_${item.id}"),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Delete,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                              text = "Eliminar",
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // Datos Bancarios
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Datos Bancarios (Dar Ofrenda)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }
                OutlinedTextField(
                  value = beneficiario,
                  onValueChange = { beneficiario = it },
                  label = { Text("Beneficiario") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = banco,
                  onValueChange = { banco = it },
                  label = { Text("Banco / Institución") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = clabe,
                  onValueChange = { clabe = it },
                  label = { Text("CLABE interbancaria") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = numeroCuenta,
                  onValueChange = { numeroCuenta = it },
                  label = { Text("Número de cuenta / tarjeta (opcional)") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = conceptoSugerido,
                  onValueChange = { conceptoSugerido = it },
                  label = { Text("Concepto sugerido") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                  onClick = {
                    onSaveOfrendasConfig(
                      ofrendasConfig.copy(
                        beneficiario = beneficiario.trim().ifBlank { ofrendasConfig.beneficiario },
                        banco = banco.trim().ifBlank { ofrendasConfig.banco },
                        clabe = clabe.trim(),
                        numeroCuenta = numeroCuenta.trim(),
                        conceptoSugerido = conceptoSugerido.trim().ifBlank { "Ofrenda / Diezmo" },
                      )
                    ) {
                      isFeedbackError = false
                      feedbackMessage = "Datos de ofrenda guardados."
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                  Text("Guardar datos de ofrenda", color = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }

          PastoralTab.DISCIPULADOS -> {
            DiscipuladoAdminSection(
              discipulados = discipulados,
              isSignedInWithGoogle = isSignedInWithGoogle,
              isMutating = isMutatingDiscipulado,
              onCreateDiscipulado = onCreateDiscipulado,
              onUpdateDiscipulado = onUpdateDiscipulado,
              onDeleteDiscipulado = onDeleteDiscipulado,
              onFeedback = { isError, message ->
                isFeedbackError = isError
                feedbackMessage = message
              },
              onScrollToTop = {
                coroutineScope.launch { mainScrollState.animateScrollTo(0) }
              },
            )
          }

          PastoralTab.EVENTOS -> {
            EventAdminSection(
              events = events,
              isSignedInWithGoogle = isSignedInWithGoogle,
              isMutating = isMutatingEvent,
              onCreateEvent = onCreateEvent,
              onUpdateEvent = onUpdateEvent,
              onDeleteEvent = onDeleteEvent,
              onFeedback = { isError, message ->
                isFeedbackError = isError
                feedbackMessage = message
              },
              onScrollToTop = {
                coroutineScope.launch { mainScrollState.animateScrollTo(0) }
              },
            )
          }

          PastoralTab.CONSEJERIA -> {
            PastoralChatAdminSection(
              threads = adminChatThreads,
              selectedChatId = selectedAdminChatId,
              selectedMessages = adminChatMessages,
              adminChatsError = adminChatsError,
              isSignedInWithGoogle = isSignedInWithGoogle,
              isSendingReply = isSendingChatReply,
              onSelectThread = onSelectAdminChatThread,
              onSendPastorReply = onSendPastorChatReply,
              onSetThreadArchived = onSetAdminChatArchived,
              onFeedback = { isError, message ->
                isFeedbackError = isError
                feedbackMessage = message
              },
            )
          }

          PastoralTab.ORACION -> {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.VolunteerActivism,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Peticiones de Oración (${prayerRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }
                Text(
                  text = "Lee las peticiones enviadas por los congregantes desde la app.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (prayerRequestsError != null) {
                  Text(
                    text = prayerRequestsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                } else if (prayerRequests.isEmpty()) {
                  Text(
                    text =
                      if (isSignedInWithGoogle) {
                        "No hay peticiones de oración registradas en este momento."
                      } else {
                        "Conecta tu cuenta Google de administrador arriba para leer las peticiones enviadas en la nube."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  prayerRequests.forEach { item ->
                    Surface(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.background,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                      Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = item.nombre,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                          )
                          Text(
                            text = item.formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                          )
                        }
                        if (item.sermonTitulo.isNotBlank()) {
                          Spacer(modifier = Modifier.height(3.dp))
                          Text(
                            text = "Durante: ${item.sermonTitulo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                          text = item.mensaje,
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.End,
                        ) {
                          TextButton(
                            onClick = {
                              onDeletePrayerRequest(item.id) { ok, msg ->
                                isFeedbackError = !ok
                                feedbackMessage = msg
                              }
                            },
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Delete,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                              text = "Marcar atendida",
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          PastoralTab.IGLESIA -> {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Avisos, Horarios y Ubicación",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Administra comunicados principales, tarjeta destacada de hoy, horarios semanales y ubicación.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = onOpenGeneralChurchAdmin,
                  modifier =
                    Modifier.fillMaxWidth()
                      .defaultMinSize(minHeight = 52.dp)
                      .testTag("pastoral_open_church_admin"),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  Text(
                    text = "Abrir Editor de Iglesia y Comunicados",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }

            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Seguridad y Accesos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                }
                OutlinedTextField(
                  value = pinMaestroInput,
                  onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }
                    if (digits.length <= 6) pinMaestroInput = digits
                  },
                  label = { Text("PIN maestro de 6 dígitos") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = correosInput,
                  onValueChange = { correosInput = it },
                  label = { Text("Correos autorizados (uno por línea)") },
                  minLines = 3,
                  maxLines = 6,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = youtubeChannelIdInput,
                  onValueChange = { youtubeChannelIdInput = it },
                  label = { Text("ID del Canal de YouTube (opcional, UC...)") },
                  placeholder = { Text("Por defecto sincroniza @milatoluca") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier.fillMaxWidth().testTag("admin_youtube_channel_id_input"),
                )
                OutlinedTextField(
                  value = spotifyRssUrlInput,
                  onValueChange = { if (it.length <= 500) spotifyRssUrlInput = it },
                  label = { Text("Enlace RSS de Spotify for Creators (opcional)") },
                  placeholder = { Text("https://anchor.fm/s/.../podcast/rss") },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier.fillMaxWidth().testTag("admin_spotify_rss_url_input"),
                )
                OutlinedButton(
                  onClick = {
                    val emails =
                      correosInput
                        .split("\n", ",", ";")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSaveAdminAccessConfig(
                      pinMaestroInput,
                      emails,
                      youtubeChannelIdInput,
                      spotifyRssUrlInput,
                    ) { ok, msg ->
                      isFeedbackError = !ok
                      feedbackMessage = msg
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                  Text(
                    text = "Guardar accesos, YouTube y Spotify",
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedButton(
                  onClick = onSignOutAdmin,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Cerrar sesión Admin",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(28.dp))
      }
    }
  }

  val targetEdit = editingSermon
  if (targetEdit != null) {
    PredicaEditDialog(
      initial = targetEdit,
      onDismiss = { editingSermon = null },
      onSave = { newTitulo, newPredicador, newSerie, newUrl, newNotas ->
        onUpdatePredica(
          targetEdit.id,
          newTitulo,
          newPredicador,
          newSerie,
          newUrl,
          newNotas,
        ) { ok, msg ->
          isFeedbackError = !ok
          feedbackMessage = msg
          if (ok) editingSermon = null
        }
      },
    )
  }

  val targetDelete = deletingSermon
  if (targetDelete != null) {
    AlertDialog(
      onDismissRequest = { deletingSermon = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Eliminar prédica") },
      text = {
        Text("¿Seguro que deseas eliminar \"${targetDelete.titulo}\" de la lista de prédicas?")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeletePredica(targetDelete.id) { ok, msg ->
              isFeedbackError = !ok
              feedbackMessage = msg
              deletingSermon = null
            }
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Eliminar")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingSermon = null }) { Text("Cancelar") }
      },
    )
  }

  val alertTitle = statusDialogTitle
  val alertBody = statusDialogBody
  if (alertTitle != null && alertBody != null) {
    AlertDialog(
      onDismissRequest = {
        statusDialogTitle = null
        statusDialogBody = null
      },
      containerColor =
        if (statusDialogIsError) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surface,
      icon = {
        Icon(
          imageVector =
            if (statusDialogIsError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
          contentDescription = null,
          tint =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(32.dp),
        )
      },
      title = {
        Text(
          text = alertTitle,
          fontWeight = FontWeight.Bold,
          color =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text = alertBody,
          color =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (statusDialogIsError) FontWeight.SemiBold else FontWeight.Normal,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            statusDialogTitle = null
            statusDialogBody = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (statusDialogIsError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              contentColor =
                if (statusDialogIsError) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Aceptar")
        }
      },
    )
  }
}

@Composable
private fun PredicaEditDialog(
  initial: SermonItem,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, String) -> Unit,
) {
  var titulo by remember(initial) { mutableStateOf(initial.titulo) }
  var predicador by remember(initial) { mutableStateOf(initial.predicador) }
  var serie by remember(initial) { mutableStateOf(initial.serie) }
  var urlOriginal by remember(initial) { mutableStateOf(initial.urlOriginal) }
  var notas by remember(initial) { mutableStateOf(initial.notas) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text("Editar Prédica y Notas") },
    text = {
      Column(
        modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = titulo,
          onValueChange = { if (it.length <= SermonRepository.MAX_TITLE_LENGTH) titulo = it },
          label = { Text("Título") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = predicador,
          onValueChange = {
            if (it.length <= SermonRepository.MAX_PREACHER_LENGTH) predicador = it
          },
          label = { Text("Predicador") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = serie,
          onValueChange = { if (it.length <= SermonRepository.MAX_SERIES_LENGTH) serie = it },
          label = { Text("Serie") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = urlOriginal,
          onValueChange = { if (it.length <= SermonRepository.MAX_URL_LENGTH) urlOriginal = it },
          label = { Text("URL YouTube / Facebook") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notas,
          onValueChange = { if (it.length <= SermonRepository.MAX_NOTES_LENGTH) notas = it },
          label = { Text("Notas / Citas bíblicas") },
          minLines = 4,
          maxLines = 10,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(titulo, predicador, serie, urlOriginal, notas) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Text("Guardar cambios")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}

@Composable
private fun OnlinePresencePastoralCard(
  onlineUsers: List<OnlineUserPresence>,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        1.dp,
        if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onToggleExpanded)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("pastoral_presence_card_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (onlineUsers.size == 1) "🟢 Quiénes están conectados (1)"
              else "🟢 Quiénes están conectados (${onlineUsers.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              if (expanded) "Dispositivos activos en los últimos 5 minutos"
              else "Toca para ver nombre, rol y sección actual",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector =
            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription =
            if (expanded) "Ocultar conectados" else "Mostrar conectados",
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          if (onlineUsers.isEmpty()) {
            Text(
              text = "No hay dispositivos conectados en los últimos 5 minutos.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          } else {
            val nowMillis = System.currentTimeMillis()
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(14.dp)
                  .testTag("pastoral_presence_user_list"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              onlineUsers.forEach { user ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(34.dp)
                          .clip(CircleShape)
                          .background(
                            if (user.isAdminRole) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector =
                          if (user.isAdminRole) Icons.Filled.AdminPanelSettings
                          else Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = user.nombre,
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurface,
                          fontWeight = FontWeight.SemiBold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                          shape = RoundedCornerShape(50),
                          color =
                            if (user.isAdminRole) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                          border =
                            BorderStroke(
                              1.dp,
                              if (user.isAdminRole) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                              else MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                          Text(
                            text = user.rol,
                            style = MaterialTheme.typography.labelSmall,
                            color =
                              if (user.isAdminRole) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text =
                          "Sección: ${user.seccionActual} • ${formatPresenceElapsed(user.ultimaActividadMillis, nowMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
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

