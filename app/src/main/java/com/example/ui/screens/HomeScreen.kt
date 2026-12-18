package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.model.AppDestination
import com.example.model.ComunicadoUi
import com.example.model.DailyReflection
import com.example.model.LocationConfig
import com.example.ui.FeaturedEventDisplay
import com.example.ui.components.AnimatedChurchEmblem
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.bounceOnPress
import com.example.ui.theme.DarkHeroBannerEnd
import com.example.ui.theme.DarkHeroBannerStart
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class HomeExploreGridItem(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val testTag: String,
  val isProtagonist: Boolean = false,
  val protagonistTag: String? = null,
  val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
  featuredEvent: FeaturedEventDisplay,
  locationConfig: LocationConfig,
  comunicado: ComunicadoUi,
  todayReflection: DailyReflection,
  isCloudSyncActive: Boolean,
  isAdminAuthenticated: Boolean = false,
  isDarkMode: Boolean = false,
  currentAppVersionLabel: String = "1.0",
  isCheckingForUpdate: Boolean = false,
  eventsCount: Int = 0,
  nextEventTitle: String? = null,
  hasUnreadPastorReply: Boolean = false,
  onlineUsersCount: Int = 1,
  isSignedInWithGoogle: Boolean = false,
  currentUserDisplayName: String? = null,
  currentUserEmail: String? = null,
  currentUserPhotoUrl: String? = null,
  onGoogleAuthChanged: () -> Unit = {},
  onPresencePillClick: () -> Unit = {},
  onToggleDarkMode: () -> Unit = {},
  onCheckForUpdates: () -> Unit = {},
  onNavigate: (AppDestination) -> Unit,
  onOpenPlanSalvacion: () -> Unit,
  onOpenCasasDePaz: () -> Unit,
  onOpenSemillero: () -> Unit,
  onOpenAvisos: () -> Unit,
  onOpenEstadoAnimo: () -> Unit,
  onOpenReflexionDelDia: () -> Unit,
  onOpenMisionVision: () -> Unit = {},
  onOpenEvents: () -> Unit = {},
  onOpenPastoralChat: () -> Unit = {},
  onRequestAdminAccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val coroutineScope = rememberCoroutineScope()

  // Estado discreto para acceso oculto manteniendo presionado el logo 3 segundos
  var holdProgress by remember { mutableFloatStateOf(0f) }

  // Estado discreto para acceso oculto tocando 5 veces seguidas el título "Lazos de amor"
  var tapCount by remember { mutableIntStateOf(0) }
  var lastTapTimeMs by remember { mutableLongStateOf(0L) }

  val exploreItems =
    remember(
      todayReflection,
      comunicado.titulo,
      locationConfig.addressLine,
      eventsCount,
      nextEventTitle,
      hasUnreadPastorReply,
      onOpenEstadoAnimo,
      onOpenReflexionDelDia,
      onOpenPastoralChat,
      onOpenMisionVision,
      onOpenAvisos,
      onOpenEvents,
      onNavigate,
      onOpenPlanSalvacion,
      onOpenCasasDePaz,
      onOpenSemillero,
    ) {
      val eventsSubtitle =
        when {
          !nextEventTitle.isNullOrBlank() -> "Próximo: $nextEventTitle"
          eventsCount > 0 -> "$eventsCount eventos próximos"
          else -> "Próximos eventos y fechas"
        }
      listOf(
        HomeExploreGridItem(
          title = "¿Cómo te sientes hoy?",
          subtitle = "Palabra bíblica según tu ánimo",
          icon = Icons.Filled.VolunteerActivism,
          testTag = "home_card_estado_animo",
          isProtagonist = true,
          protagonistTag = "Para ti",
          onClick = onOpenEstadoAnimo,
        ),
        HomeExploreGridItem(
          title = "Hablar con un Pastor",
          subtitle =
            if (hasUnreadPastorReply) "Tienes una nueva respuesta pastoral"
            else "Consejería privada 1 a 1",
          icon = Icons.Filled.Forum,
          testTag = "home_card_consejeria_pastoral",
          isProtagonist = true,
          protagonistTag = if (hasUnreadPastorReply) "Nuevo" else "Privado",
          onClick = onOpenPastoralChat,
        ),
        HomeExploreGridItem(
          title = "Reflexión del día",
          subtitle = todayReflection.verseReference,
          icon = Icons.Filled.WbSunny,
          testTag = "home_card_reflexion_del_dia",
          isProtagonist = true,
          protagonistTag = "Hoy",
          onClick = onOpenReflexionDelDia,
        ),
        HomeExploreGridItem(
          title = "Calendario y Eventos",
          subtitle = eventsSubtitle,
          icon = Icons.Filled.Event,
          testTag = "home_card_eventos",
          onClick = onOpenEvents,
        ),
        HomeExploreGridItem(
          title = "Avisos y Comunicados",
          subtitle = comunicado.titulo,
          icon = Icons.Filled.Campaign,
          testTag = "home_card_avisos",
          onClick = onOpenAvisos,
        ),
        HomeExploreGridItem(
          title = "Servicios y Prédicas",
          subtitle = "En vivo, videoteca y horarios",
          icon = Icons.Filled.CalendarMonth,
          testTag = "home_card_servicios",
          onClick = { onNavigate(AppDestination.SERVICIOS) },
        ),
        HomeExploreGridItem(
          title = "Biblia",
          subtitle = "NTV, NVI, DHH y RVR1960",
          icon = Icons.Filled.MenuBook,
          testTag = "home_card_biblia",
          onClick = { onNavigate(AppDestination.BIBLIA) },
        ),
        HomeExploreGridItem(
          title = "Plan de Salvación",
          subtitle = "El mensaje de Jesús y fe",
          icon = Icons.Filled.AutoAwesome,
          testTag = "home_card_plan_salvacion",
          onClick = onOpenPlanSalvacion,
        ),
        HomeExploreGridItem(
          title = "Casas de Paz",
          subtitle = "Casa 1 y 2 • Lunes y Jueves",
          icon = Icons.Filled.Home,
          testTag = "home_card_casas_de_paz",
          onClick = onOpenCasasDePaz,
        ),
        HomeExploreGridItem(
          title = "Semillero",
          subtitle = "Formación y crecimiento",
          icon = Icons.Filled.Spa,
          testTag = "home_card_semillero",
          onClick = onOpenSemillero,
        ),
        HomeExploreGridItem(
          title = "Misión y Visión",
          subtitle = "Nuestro propósito y pilares",
          icon = Icons.Filled.Favorite,
          testTag = "home_card_mision",
          onClick = onOpenMisionVision,
        ),
        HomeExploreGridItem(
          title = "Ubicación",
          subtitle = locationConfig.addressLine,
          icon = Icons.Filled.LocationOn,
          testTag = "home_card_ubicacion",
          onClick = { onNavigate(AppDestination.UBICACION) },
        ),
      )
    }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isCompactHeight = maxHeight < 660.dp
    val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 22.dp
    val emblemSize = if (isCompactHeight) 142.dp else 164.dp

    Column(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = horizontalPadding, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Barra superior rápida con indicador de comunidad e interruptor de Modo Oscuro (🌙 / ☀️)
      HomeTopBar(
        isDarkMode = isDarkMode,
        onToggleDarkMode = onToggleDarkMode,
      )

      Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

      // Logotipo circular superior con gesto oculto de 3 segundos para Administrador
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.pointerInput(Unit) {
              detectTapGestures(
                onPress = {
                  val holdJob =
                    coroutineScope.launch {
                      val totalMs = 3000L
                      val stepMs = 50L
                      var elapsed = 0L
                      delay(250L)
                      elapsed = 250L
                      while (elapsed < totalMs) {
                        holdProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                        delay(stepMs)
                        elapsed += stepMs
                      }
                      holdProgress = 0f
                      onRequestAdminAccess()
                    }
                  tryAwaitRelease()
                  holdJob.cancel()
                  holdProgress = 0f
                }
              )
            }
            .testTag("home_emblem_image"),
      ) {
        AnimatedChurchEmblem(
          size = emblemSize,
          glowIntensity = 0.95f,
          shadowElevation = 6.dp,
        )
        if (holdProgress > 0f) {
          CircularProgressIndicator(
            progress = { holdProgress },
            modifier = Modifier.size(emblemSize + 8.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
          )
        }
      }

      Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 6.dp))

      // Título con gesto oculto de 5 toques consecutivos para Administrador
      Text(
        text = "Lazos de amor",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier =
          Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              val now = System.currentTimeMillis()
              tapCount = if (now - lastTapTimeMs <= 1200L) tapCount + 1 else 1
              lastTapTimeMs = now
              if (tapCount >= 5) {
                tapCount = 0
                onRequestAdminAccess()
              }
            }
            .testTag("home_title_casa_de_paz"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      Box(
        modifier =
          Modifier.width(56.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                )
              )
            )
      )

      Spacer(modifier = Modifier.height(10.dp))

      OnlinePresenceHomePill(
        onlineUsersCount = onlineUsersCount,
        isAdminAuthenticated = isAdminAuthenticated,
        onClick = onPresencePillClick,
      )

      Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

      // Tarjeta destacada para el evento del día
      TodayHighlightCard(
        featuredEvent = featuredEvent,
        onClick = { onNavigate(AppDestination.SERVICIOS) },
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Tarjeta visible de Avisos y Comunicados (sincronizada en tiempo real)
      ComunicadoHighlightCard(
        comunicado = comunicado,
        isCloudSyncActive = isCloudSyncActive,
        onClick = onOpenAvisos,
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Cuadrícula compacta de 2 columnas bajo "EXPLORA NUESTRA IGLESIA"
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "EXPLORA NUESTRA IGLESIA",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${exploreItems.size} secciones",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }

        val rows = remember(exploreItems) { exploreItems.chunked(2) }
        rows.forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rowItems.forEach { item ->
              HomeGridNavigationCard(
                item = item,
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Tarjeta discreta de identificación opcional con cuenta Google (acceso libre para visitantes)
      GoogleMemberIdentityCard(
        isSignedInWithGoogle = isSignedInWithGoogle,
        displayName = currentUserDisplayName,
        email = currentUserEmail,
        photoUrl = currentUserPhotoUrl,
        onAuthChanged = onGoogleAuthChanged,
      )

      Spacer(modifier = Modifier.height(12.dp))

      TextButton(
        onClick = onCheckForUpdates,
        enabled = !isCheckingForUpdate,
        modifier = Modifier.testTag("home_check_updates_button"),
      ) {
        Text(
          text =
            if (isCheckingForUpdate) "🔄 Buscando actualizaciones..."
            else "🔄 Buscar actualizaciones",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Text(
        text = "Versión instalada: $currentAppVersionLabel",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(4.dp))

      TextButton(
        onClick = onRequestAdminAccess,
        modifier = Modifier.testTag("home_pastoral_admin_button"),
      ) {
        Text(
          text =
            if (isAdminAuthenticated) "🔓 Panel Pastoral (Sesión Admin Activa)"
            else "🔒 Acceso Pastoral / Admin",
          style = MaterialTheme.typography.labelMedium,
          color =
            if (isAdminAuthenticated) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}

@Composable
private fun HomeTopBar(
  isDarkMode: Boolean,
  onToggleDarkMode: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 2.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
        )
        Text(
          text = "Casa de Paz • Toluca",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    val toggleDescription =
      if (isDarkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro"
    val toggleInteraction = remember { MutableInteractionSource() }
    val animatedIconTint by
      animateColorAsState(
        targetValue = if (isDarkMode) WarmGoldAccent else MaterialTheme.colorScheme.primary,
        animationSpec = tween(240),
        label = "home_theme_icon_tint",
      )

    Surface(
      onClick = onToggleDarkMode,
      interactionSource = toggleInteraction,
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 3.dp,
      tonalElevation = 0.dp,
      modifier =
        Modifier.height(48.dp)
          .bounceOnPress(toggleInteraction)
          .semantics { contentDescription = toggleDescription }
          .testTag("home_theme_toggle_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
          contentDescription = null,
          tint = animatedIconTint,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isDarkMode) "☀️ Claro" else "🌙 Oscuro",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
private fun OnlinePresenceHomePill(
  onlineUsersCount: Int,
  isAdminAuthenticated: Boolean,
  onClick: () -> Unit,
) {
  val label =
    if (onlineUsersCount == 1) "🟢 1 conectado ahora"
    else "🟢 $onlineUsersCount conectados ahora"
  val containerColor =
    if (isAdminAuthenticated) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surface
  val borderColor =
    if (isAdminAuthenticated) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.outline

  val pillContent: @Composable () -> Unit = {
    Surface(
      shape = RoundedCornerShape(50),
      color = containerColor,
      border = BorderStroke(1.dp, borderColor),
      shadowElevation = 1.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (isAdminAuthenticated) {
          Text(
            text = "Ver",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  if (isAdminAuthenticated) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(50))
          .clickable(onClick = onClick)
          .padding(horizontal = 4.dp, vertical = 4.dp)
          .semantics {
            contentDescription = "$label. Toca para ver quiénes están conectados en el Panel Pastoral."
          }
          .testTag("home_online_presence_pill"),
    ) {
      pillContent()
    }
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.semantics { contentDescription = label }
          .testTag("home_online_presence_pill"),
    ) {
      pillContent()
    }
  }
}

@Composable
private fun GoogleMemberIdentityCard(
  isSignedInWithGoogle: Boolean,
  displayName: String?,
  email: String?,
  photoUrl: String?,
  onAuthChanged: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isAuthBusy by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("home_google_identity_card"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (isSignedInWithGoogle) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isSignedInWithGoogle) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
              model = photoUrl,
              contentDescription = "Foto de perfil de cuenta Google",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
            )
          } else {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().ifBlank { "Miembro" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              ) {
                Text(
                  text = stringResource(R.string.home_google_identity_verified_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            if (!email.isNullOrBlank()) {
              Text(
                text = email,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          TextButton(
            onClick = {
              if (isAuthBusy) return@TextButton
              isAuthBusy = true
              authError = null
              signOutGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = {
                  isAuthBusy = false
                  onAuthChanged()
                },
              )
            },
            enabled = !isAuthBusy,
            modifier =
              Modifier.defaultMinSize(minHeight = 48.dp)
                .testTag("home_google_signout_button"),
          ) {
            Text(
              text = stringResource(R.string.home_google_identity_signout),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AccountCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.home_google_identity_title),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.home_google_identity_subtitle),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        OutlinedButton(
          onClick = {
            if (isAuthBusy) return@OutlinedButton
            isAuthBusy = true
            authError = null
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isAuthBusy = false
                onAuthChanged()
              },
              onAuthError = { err ->
                isAuthBusy = false
                authError = err
              },
              scope = scope,
              onAuthCancelled = {
                isAuthBusy = false
              },
            )
          },
          enabled = !isAuthBusy,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          colors =
            ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.primary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("home_google_identify_button"),
        ) {
          if (isAuthBusy) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.primary,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Text(
              text = stringResource(R.string.home_google_identity_cta),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      if (!authError.isNullOrBlank()) {
        Text(
          text = authError.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
private fun HomeGridNavigationCard(
  item: HomeExploreGridItem,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current
  val accentColor = MaterialTheme.colorScheme.primary
  val goldColor = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary
  val interactionSource = remember { MutableInteractionSource() }

  val targetBorderColor =
    if (item.isProtagonist) {
      if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.45f)
    } else {
      MaterialTheme.colorScheme.outline
    }
  val animatedBorderColor by
    animateColorAsState(
      targetValue = targetBorderColor,
      animationSpec = tween(220),
      label = "home_grid_border",
    )

  val cardBorder =
    BorderStroke(
      width = if (item.isProtagonist) 1.4.dp else 1.dp,
      color = animatedBorderColor,
    )

  val iconContainerColor by
    animateColorAsState(
      targetValue =
        if (item.isProtagonist) {
          if (isDark) WarmGoldAccent.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.15f)
        } else {
          accentColor.copy(alpha = 0.15f)
        },
      animationSpec = tween(220),
      label = "home_grid_icon_bg",
    )

  val iconTint by
    animateColorAsState(
      targetValue = if (item.isProtagonist && isDark) WarmGoldAccent else accentColor,
      animationSpec = tween(220),
      label = "home_grid_icon_tint",
    )

  Card(
    onClick = item.onClick,
    interactionSource = interactionSource,
    modifier = modifier.bounceOnPress(interactionSource).testTag(item.testTag),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = cardBorder,
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .then(
            if (item.isProtagonist) {
              Modifier.background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      goldColor.copy(alpha = if (isDark) 0.10f else 0.07f),
                      Color.Transparent,
                    )
                )
              )
            } else {
              Modifier
            }
          )
          .padding(14.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = iconContainerColor,
            contentColor = iconTint,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = item.icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          if (item.isProtagonist && !item.protagonistTag.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(50),
              color =
                if (isDark) WarmGoldAccent.copy(alpha = 0.20f)
                else accentColor.copy(alpha = 0.12f),
              contentColor = if (isDark) WarmGoldAccent else accentColor,
            ) {
              Text(
                text = item.protagonistTag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = item.subtitle,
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

@Composable
private fun ComunicadoHighlightCard(
  comunicado: ComunicadoUi,
  isCloudSyncActive: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Card(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .bounceOnPress(interactionSource)
        .testTag("home_avisos_highlight_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        InfoBadgePill(
          text = "AVISOS Y COMUNICADOS",
          icon = Icons.Filled.Campaign,
          containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
          contentColor = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = if (isCloudSyncActive) "En vivo" else "Guardado",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = comunicado.titulo,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = comunicado.formattedDate,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = comunicado.previewSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Leer comunicado completo",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun TodayHighlightCard(
  featuredEvent: FeaturedEventDisplay,
  onClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val gradientColors =
    if (isDark) {
      listOf(DarkHeroBannerStart, DarkHeroBannerEnd)
    } else {
      listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    }
  val contentInk = if (isDark) IvoryText else MaterialTheme.colorScheme.onPrimary
  val interactionSource = remember { MutableInteractionSource() }

  Card(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .bounceOnPress(interactionSource)
        .testTag("home_today_card"),
    shape = RoundedCornerShape(22.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = Color.Transparent,
        contentColor = contentInk,
      ),
    border =
      if (isDark) BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.35f)) else null,
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(colors = gradientColors))
          .padding(16.dp)
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InfoBadgePill(
            text = featuredEvent.badgeText,
            icon = Icons.Filled.Schedule,
            containerColor =
              if (isDark) WarmGoldAccent.copy(alpha = 0.22f)
              else contentInk.copy(alpha = 0.18f),
            contentColor = if (isDark) WarmGoldAccent else contentInk,
          )
          if (featuredEvent.timeText.isNotBlank()) {
            Text(
              text = featuredEvent.timeText,
              style = MaterialTheme.typography.titleSmall,
              color = contentInk,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = featuredEvent.title,
              style = MaterialTheme.typography.headlineSmall,
              color = contentInk,
            )
            if (featuredEvent.subtitleAndLocation.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = featuredEvent.subtitleAndLocation,
                style = MaterialTheme.typography.bodyMedium,
                color = contentInk.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Ver agenda semanal",
            tint = contentInk,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
