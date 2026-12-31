package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import com.example.ui.components.WrapFlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.buildDiscipuladoShareText
import com.example.notifications.EventNotificationManager
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscipuladoScreen(
  discipulados: List<DiscipuladoItem>,
  isCloudSyncActive: Boolean,
  discipuladosSyncError: String?,
  isSignedInWithGoogle: Boolean = true,
  onGoogleAuthSuccess: () -> Unit = {},
  initialFocusedDiscipuladoId: String? = null,
  onFocusedDiscipuladoConsumed: () -> Unit = {},
  onBack: (() -> Unit)? = null,
  isActiveTab: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }
  var selectedDiscipulado by remember { mutableStateOf<DiscipuladoItem?>(null) }

  BackHandler(enabled = isActiveTab && (selectedDiscipulado != null || onBack != null)) {
    if (selectedDiscipulado != null) {
      selectedDiscipulado = null
    } else {
      onBack?.invoke()
    }
  }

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

  LaunchedEffect(initialFocusedDiscipuladoId, discipulados) {
    if (!initialFocusedDiscipuladoId.isNullOrBlank()) {
      val match = discipulados.firstOrNull { it.id == initialFocusedDiscipuladoId }
      if (match != null) {
        selectedDiscipulado = match
        onFocusedDiscipuladoConsumed()
      }
    }
  }

  fun shareViaWhatsApp(item: DiscipuladoItem) {
    val shareText = buildDiscipuladoShareText(item)
    val whatsAppIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_SUBJECT, item.titulo)
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    val launchedWhatsApp = runCatching { context.startActivity(whatsAppIntent) }.isSuccess
    if (!launchedWhatsApp) {
      val fallback =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, item.titulo)
          putExtra(Intent.EXTRA_TEXT, shareText)
        }
      runCatching {
        context.startActivity(Intent.createChooser(fallback, "Compartir discipulado"))
      }
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      val activeDetail = selectedDiscipulado
      if (activeDetail != null) {
        TopAppBar(
          windowInsets = WindowInsets(0, 0, 0, 0),
          title = {
            Column {
              Text(
                text = "Lectura de Discipulado",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = activeDetail.fecha.ifBlank { "Lazos de amor • Discipulado" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = { selectedDiscipulado = null },
              modifier = Modifier.testTag("discipulado_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver a la lista de discipulados",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          },
          actions = {
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(buildDiscipuladoShareText(activeDetail)))
                coroutineScope.launch {
                  snackbarHostState.showSnackbar("Estudio copiado al portapapeles")
                }
              },
              modifier = Modifier.testTag("discipulado_topbar_copy_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copiar estudio",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = { shareViaWhatsApp(activeDetail) },
              modifier = Modifier.testTag("discipulado_topbar_share_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = "Compartir por WhatsApp",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 22.dp

      AnimatedContent(
        targetState = selectedDiscipulado,
        transitionSpec = {
          fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(150))
        },
        label = "discipulado_detail_transition",
        modifier = Modifier.fillMaxSize(),
      ) { detail ->
        if (detail == null) {
          DiscipuladoListContent(
            discipulados = discipulados,
            isCloudSyncActive = isCloudSyncActive,
            isSignedInWithGoogle = isSignedInWithGoogle,
            isSigningIn = isSigningIn,
            authError = authError,
            hasNotifPermission = hasNotifPermission,
            discipuladosSyncError = discipuladosSyncError,
            horizontalPadding = horizontalPadding,
            onSignInClick = {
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
            onRequestNotifPermission = {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onSelectDiscipulado = { selectedDiscipulado = it },
          )
        } else {
          DiscipuladoDetailContent(
            item = detail,
            horizontalPadding = horizontalPadding,
            onCopy = {
              clipboardManager.setText(AnnotatedString(buildDiscipuladoShareText(detail)))
              coroutineScope.launch {
                snackbarHostState.showSnackbar("Estudio copiado al portapapeles")
              }
            },
            onShareWhatsApp = { shareViaWhatsApp(detail) },
          )
        }
      }
    }
  }
}

@Composable
private fun DiscipuladoListContent(
  discipulados: List<DiscipuladoItem>,
  isCloudSyncActive: Boolean,
  isSignedInWithGoogle: Boolean,
  isSigningIn: Boolean,
  authError: String?,
  hasNotifPermission: Boolean,
  discipuladosSyncError: String?,
  horizontalPadding: androidx.compose.ui.unit.Dp,
  onSignInClick: () -> Unit,
  onRequestNotifPermission: () -> Unit,
  onSelectDiscipulado: (DiscipuladoItem) -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        PageTitleHeader(
          title = "Discipulado",
          subtitle = "Palabra impartida",
          eyebrow =
            if (isCloudSyncActive) "Sincronizado en tiempo real · Lazos de amor"
            else "Estudios Bíblicos · Lazos de amor",
          modifier = Modifier.testTag("discipulado_header"),
        )
      }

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
                text = "Conecta tu cuenta de Google para recibir los estudios de Discipulado en tiempo real.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (authError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = authError,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Medium,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedButton(
                onClick = onSignInClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("discipulado_google_signin_button"),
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
                  text = "Recibe avisos de nuevos discipulados",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Activa las notificaciones para enterarte cuando se publique un nuevo estudio.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Button(
                onClick = onRequestNotifPermission,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.testTag("discipulado_enable_notifications_button"),
              ) {
                Text("Activar", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      if (!discipuladosSyncError.isNullOrBlank()) {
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
                text = "Mostrando estudios guardados sin conexión ($discipuladosSyncError).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "ESTUDIOS DE DISCIPULADO (${discipulados.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Más recientes primero",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (discipulados.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("discipulado_empty_state"),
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
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "Aún no hay discipulados publicados",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  "Cuando el equipo pastoral publique una enseñanza de discipulado, aparecerá aquí con sus versículos clave y recibirás una notificación.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(
          items = discipulados,
          key = { it.id },
          contentType = { "discipulado_card" },
        ) { item ->
          DiscipuladoListCard(
            item = item,
            onClick = { onSelectDiscipulado(item) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun DiscipuladoListCard(
  item: DiscipuladoItem,
  onClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val interactionSource = remember { MutableInteractionSource() }
  val accentColor = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary

  Card(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .bounceOnPress(interactionSource)
        .testTag("discipulado_card_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      WrapFlowRow(
        horizontalSpacing = 8.dp,
        verticalSpacing = 6.dp,
      ) {
        InfoBadgePill(
          text = item.fecha,
          icon = Icons.Filled.CalendarMonth,
          containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          contentColor = MaterialTheme.colorScheme.primary,
        )
        if (item.pasaje.isNotBlank()) {
          InfoBadgePill(
            text = item.pasaje,
            icon = Icons.Filled.MenuBook,
            containerColor = accentColor.copy(alpha = 0.14f),
            contentColor = accentColor,
          )
        } else if (item.versiculos.isNotEmpty()) {
          InfoBadgePill(
            text = item.versiculosCountLabel,
            icon = Icons.Filled.MenuBook,
            containerColor = accentColor.copy(alpha = 0.14f),
            contentColor = accentColor,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = item.titulo,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      val previewText = item.resumen.ifBlank { item.effectiveContenido }
      if (previewText.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = previewText,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Toca para leer la enseñanza completa",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun DiscipuladoDetailContent(
  item: DiscipuladoItem,
  horizontalPadding: androidx.compose.ui.unit.Dp,
  onCopy: () -> Unit,
  onShareWhatsApp: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    SelectionContainer {
      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        PageTitleHeader(
          title = item.titulo,
          subtitle = item.fecha,
          eyebrow = "DISCIPULADO · LAZOS DE AMOR",
        )

        if (item.pasaje.isNotBlank()) {
          InfoBadgePill(
            text = "Pasaje: ${item.pasaje}",
            icon = Icons.Filled.MenuBook,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary,
          )
        }

        if (item.resumen.isNotBlank()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "¿DE QUÉ TRATÓ?",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = item.resumen,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (item.versiculos.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "VERSÍCULOS CLAVE (${item.versiculos.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }

            item.versiculos.forEach { versiculo ->
              DiscipuladoVerseCard(versiculo = versiculo)
            }
          }
        }

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "PALABRA IMPARTIDA",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = item.effectiveContenido,
              style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("discipulado_detail_palabra"),
            )
          }
        }

        if (item.preguntas.isNotBlank()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.QuestionAnswer,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "PREGUNTAS DE REFLEXIÓN",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = item.preguntas,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("discipulado_detail_preguntas"),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onCopy,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("discipulado_copy_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Copiar estudio",
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Button(
            onClick = onShareWhatsApp,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp).testTag("discipulado_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "WhatsApp",
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
      }
    }
  }
}

@Composable
private fun DiscipuladoVerseCard(versiculo: DiscipuladoVersiculo) {
  val isDark = LocalIsDarkTheme.current
  val accentColor = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.width(5.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .background(accentColor)
      )
      Column(modifier = Modifier.weight(1f).padding(14.dp)) {
        Text(
          text = versiculo.cita,
          style = MaterialTheme.typography.titleSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
        if (versiculo.texto.isNotBlank()) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "\"${versiculo.texto}\"",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
