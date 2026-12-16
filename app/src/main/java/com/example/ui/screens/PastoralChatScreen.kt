package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.PastoralChatRepository
import com.example.model.PastoralChatIdentity
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastoralChatScreen(
  identity: PastoralChatIdentity,
  thread: PastoralChatThread?,
  messages: List<PastoralChatMessage>,
  isSignedInWithGoogle: Boolean,
  isSending: Boolean,
  chatError: String?,
  onGoogleAuthSuccess: () -> Unit,
  onSaveCongregantName: (String) -> Unit,
  onSendMessage: (String, onDone: (Boolean, String) -> Unit) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val listState = rememberLazyListState()

  var draftText by rememberSaveable { mutableStateOf("") }
  var localError by remember { mutableStateOf<String?>(null) }
  var isSigningIn by remember { mutableStateOf(false) }
  var showNameDialog by remember { mutableStateOf(false) }

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
              Column {
                Text(
                  text = "Consejería Pastoral",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Chat privado 1 a 1 • Equipo Pastoral Lazos de amor",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            },
            navigationIcon = {
              IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("pastoral_chat_back"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Volver",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            },
            actions = {
              TextButton(
                onClick = { showNameDialog = true },
                modifier = Modifier.testTag("pastoral_chat_edit_name"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Editar tu nombre",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Mi nombre",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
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
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
      }
    },
    bottomBar = {
      if (isSignedInWithGoogle) {
        // Barra inferior de escritura siempre visible y protegida por navigationBarsPadding + imePadding
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
            contentAlignment = Alignment.Center,
          ) {
            Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline)
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = draftText,
                  onValueChange = {
                    if (it.length <= PastoralChatRepository.MAX_MESSAGE_LENGTH) {
                      draftText = it
                      localError = null
                    }
                  },
                  placeholder = { Text("Escribe tu mensaje al equipo pastoral...") },
                  minLines = 1,
                  maxLines = 4,
                  shape = RoundedCornerShape(18.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = MaterialTheme.colorScheme.background,
                      unfocusedContainerColor = MaterialTheme.colorScheme.background,
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                  modifier = Modifier.weight(1f).testTag("pastoral_chat_input"),
                )

                val canSend = draftText.trim().isNotEmpty() && !isSending
                Surface(
                  modifier = Modifier.size(50.dp),
                  shape = CircleShape,
                  color =
                    if (canSend) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ) {
                  IconButton(
                    onClick = {
                      val toSend = draftText.trim()
                      if (toSend.isEmpty()) return@IconButton
                      localError = null
                      onSendMessage(toSend) { ok, errMsg ->
                        if (ok) {
                          draftText = ""
                        } else {
                          localError = errMsg
                        }
                      }
                    },
                    enabled = canSend,
                    modifier = Modifier.testTag("pastoral_chat_send_button"),
                  ) {
                    if (isSending) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensaje",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxSize()
            .let { mod ->
              if (!isSignedInWithGoogle) mod.navigationBarsPadding() else mod
            },
      ) {
        // Cinta informativa de privacidad y nombre visible
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = WarmGoldAccent,
              modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Conversación confidencial con el Equipo Pastoral",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Mostrando como: ${identity.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (!isSignedInWithGoogle) {
          // Puerta de acceso con Google Sign-In para garantizar privacidad 1 a 1 en Firestore
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              shadowElevation = 2.dp,
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  modifier = Modifier.size(56.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Forum,
                      contentDescription = null,
                      modifier = Modifier.size(28.dp),
                    )
                  }
                }
                Text(
                  text = "Habla en privado con un Pastor",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Inicia sesión con tu cuenta de Google para abrir tu chat privado 1 a 1. Solo tú y el Equipo Pastoral de Lazos de amor podrán ver tus mensajes.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (localError != null) {
                  Text(
                    text = localError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Button(
                  onClick = {
                    localError = null
                    isSigningIn = true
                    onGoogleSignInClicked(
                      context = context,
                      credentialManager = credentialManager,
                      onAuthSuccess = {
                        isSigningIn = false
                        onGoogleAuthSuccess()
                      },
                      onAuthError = { err ->
                        isSigningIn = false
                        localError = err
                      },
                      scope = coroutineScope,
                      onAuthCancelled = { isSigningIn = false },
                    )
                  },
                  enabled = !isSigningIn,
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier =
                    Modifier.fillMaxWidth().height(50.dp).testTag("pastoral_chat_google_signin"),
                ) {
                  if (isSigningIn) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = MaterialTheme.colorScheme.onPrimary,
                      strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Conectando...")
                  } else {
                    Text("Conectar con Google", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        } else {
          if (thread?.archivado == true) {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
              Text(
                text =
                  "Esta conversación fue cerrada por el equipo pastoral. Si escribes un nuevo mensaje se reabrirá automáticamente.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }

          val activeError =
            (localError ?: chatError)?.takeUnless { err ->
              val lower = err.lowercase()
              lower.contains("offline") ||
                lower.contains("failed to get document") ||
                lower.contains("unavailable")
            }
          if (activeError != null) {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            ) {
              Text(
                text = activeError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (messages.isEmpty()) {
              item {
                PastoralChatEmptyState(
                  onSelectStarter = { starter ->
                    draftText = starter
                    localError = null
                  },
                )
              }
            } else {
              items(items = messages, key = { it.id }) { msg ->
                PastoralChatBubble(message = msg)
              }
            }
          }
        }
      }
    }
  }

  if (showNameDialog) {
    CongregantNameDialog(
      initialName = identity.congregantName,
      onDismiss = { showNameDialog = false },
      onSave = { updated ->
        onSaveCongregantName(updated)
        showNameDialog = false
      },
    )
  }
}

@Composable
fun PastoralChatBubble(
  message: PastoralChatMessage,
  isPastorPerspective: Boolean = false,
) {
  val isDark = LocalIsDarkTheme.current
  val alignEnd = if (isPastorPerspective) message.isFromPastor else !message.isFromPastor

  // Burbuja guinda para el congregante; marfil/carbón con borde dorado para el pastor
  val isPastorBubble = message.isFromPastor
  val bubbleContainer =
    if (isPastorBubble) {
      if (isDark) Color(0xFF24211E) else Color(0xFFFAF7F2)
    } else {
      MaterialTheme.colorScheme.primary
    }
  val bubbleContent =
    if (isPastorBubble) {
      MaterialTheme.colorScheme.onSurface
    } else {
      MaterialTheme.colorScheme.onPrimary
    }
  val bubbleBorder =
    if (isPastorBubble) {
      BorderStroke(1.3.dp, WarmGoldAccent)
    } else {
      null
    }
  val bubbleShape =
    if (alignEnd) {
      RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
      RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 310.dp),
      shape = bubbleShape,
      color = bubbleContainer,
      contentColor = bubbleContent,
      border = bubbleBorder,
      shadowElevation = if (isPastorBubble) 1.dp else 2.dp,
    ) {
      Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(
          text =
            if (isPastorBubble) "✨ ${message.nombreEmisor}"
            else message.nombreEmisor,
          style = MaterialTheme.typography.labelSmall,
          color =
            if (isPastorBubble) {
              if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary
            } else {
              bubbleContent.copy(alpha = 0.86f)
            },
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = message.texto,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
          color = bubbleContent,
        )
        if (message.formattedHour.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            Text(
              text = message.formattedHour,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (isPastorBubble) MaterialTheme.colorScheme.onSurfaceVariant
                else bubbleContent.copy(alpha = 0.78f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PastoralChatEmptyState(
  onSelectStarter: (String) -> Unit,
) {
  val starters =
    remember {
      listOf(
        "Hola, me gustaría pedir oración por mi familia.",
        "Quisiera platicar y recibir consejo bíblico.",
        "¿Podemos agendar un momento para consejería?",
      )
    }

  Surface(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "💬 Estamos aquí para escucharte",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "Escríbenos con toda confianza. Tu mensaje llega directamente al Equipo Pastoral de Lazos de amor y recibirás una notificación cuando te respondamos.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Puedes empezar con una idea rápida:",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
      )
      starters.forEach { prompt ->
        SuggestionChip(
          onClick = { onSelectStarter(prompt) },
          label = {
            Text(
              text = prompt,
              style = MaterialTheme.typography.bodySmall,
            )
          },
          colors =
            SuggestionChipDefaults.suggestionChipColors(
              containerColor = MaterialTheme.colorScheme.background,
              labelColor = MaterialTheme.colorScheme.onSurface,
            ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        )
      }
    }
  }
}

@Composable
private fun CongregantNameDialog(
  initialName: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var nameInput by remember(initialName) { mutableStateOf(initialName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = { Text("Tu nombre en el chat") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Es opcional. Puedes escribir tu nombre o dejarlo en blanco si prefieres mantenerte anónimo.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = nameInput,
          onValueChange = { if (it.length <= PastoralChatRepository.MAX_NAME_LENGTH) nameInput = it },
          label = { Text("Tu nombre (opcional)") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("pastoral_chat_name_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(nameInput) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("pastoral_chat_name_save"),
      ) {
        Text("Guardar")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    },
  )
}
