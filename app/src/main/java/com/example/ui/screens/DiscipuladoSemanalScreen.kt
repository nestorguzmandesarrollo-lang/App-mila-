package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.ComunicadoRepository
import com.example.model.ChurchData
import com.example.model.DiscipuladoUi
import com.example.ui.admin.AdminPinDialog
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscipuladoSemanalScreen(
  discipulado: DiscipuladoUi,
  isSignedInWithGoogle: Boolean,
  currentUserEmail: String?,
  isCloudSyncActive: Boolean,
  cloudSyncError: String?,
  isPublishing: Boolean,
  onGoogleAuthSuccess: () -> Unit,
  onPublishDiscipulado: (
    titulo: String,
    contenido: String,
    autorNombre: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isEditing by rememberSaveable { mutableStateOf(false) }
  var showAdminPinPrompt by remember { mutableStateOf(false) }
  var pinError by remember { mutableStateOf<String?>(null) }

  var draftTitle by remember(discipulado) { mutableStateOf(discipulado.titulo) }
  var draftBody by remember(discipulado) { mutableStateOf(discipulado.contenido) }
  var editError by remember { mutableStateOf<String?>(null) }
  var publishStatusMessage by remember { mutableStateOf<String?>(null) }

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  BackHandler {
    if (isEditing) {
      isEditing = false
      editError = null
    } else {
      onBack()
    }
  }

  val openAdminEditor: () -> Unit = {
    pinError = null
    showAdminPinPrompt = true
  }

  val shareDiscipulado = {
    val shareBody = buildString {
      appendLine("Discipulado Semanal • Mila Toluca")
      appendLine(discipulado.titulo)
      appendLine(discipulado.formattedDate)
      appendLine()
      appendLine(discipulado.contenido)
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Discipulado Semanal - ${discipulado.titulo}")
        putExtra(Intent.EXTRA_TEXT, shareBody)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir Discipulado Semanal"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Discipulado Semanal",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = {
              if (isEditing) {
                isEditing = false
                editError = null
              } else {
                onBack()
              }
            },
            modifier = Modifier.testTag("discipulado_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        actions = {
          if (!isEditing) {
            TextButton(
              onClick = openAdminEditor,
              modifier = Modifier.testTag("discipulado_top_admin_edit"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Admin",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          IconButton(
            onClick = shareDiscipulado,
            modifier = Modifier.testTag("discipulado_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir discipulado semanal",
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
      val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp

      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 18.dp),
      ) {
        PageTitleHeader(
          title = if (isEditing) "Editar Discipulado Semanal" else discipulado.titulo,
          subtitle = discipulado.formattedDate,
          eyebrow = "Mila Toluca • Estudio Bíblico Semanal",
          modifier = Modifier.testTag("discipulado_header"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InfoBadgePill(
            text =
              when {
                isCloudSyncActive -> "Sincronizado en tiempo real"
                discipulado.isFromCloud -> "Respaldo guardado (sin conexión)"
                else -> "Estudio local"
              },
            icon = if (isCloudSyncActive) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
        }

        AnimatedVisibility(visible = publishStatusMessage != null) {
          Column {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              modifier = Modifier.fillMaxWidth().testTag("discipulado_status_banner"),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = publishStatusMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (!isSignedInWithGoogle) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text =
                  if (isEditing) {
                    "Conecta tu cuenta Google de administrador para guardar y publicar el discipulado en la nube."
                  } else {
                    "Conecta tu cuenta de Google para recibir las actualizaciones semanales del discipulado al instante."
                  },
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
                modifier =
                  Modifier.fillMaxWidth().height(48.dp).testTag("discipulado_google_signin"),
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
        } else if (cloudSyncError != null && !isEditing) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(
              text = "Mostrando el último estudio guardado en este dispositivo ($cloudSyncError).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isEditing) {
          // Vista pública para todos los usuarios (conservando saltos de línea y formato)
          Card(
            modifier = Modifier.fillMaxWidth().testTag("discipulado_body_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.MenuBook,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "TEMA Y PUNTOS DE LA SEMANA",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(16.dp))

              SelectionContainer {
                Text(
                  text = discipulado.contenido,
                  style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("discipulado_contenido_text"),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = openAdminEditor,
              modifier = Modifier.weight(1f).height(48.dp).testTag("discipulado_edit_admin_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Editar (Admin)",
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = shareDiscipulado,
              modifier = Modifier.weight(1f).height(48.dp).testTag("discipulado_share_cta"),
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Compartir", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        } else {
          // Vista de edición exclusiva para administrador
          Card(
            modifier = Modifier.fillMaxWidth().testTag("discipulado_editor_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text =
                  if (isSignedInWithGoogle) {
                    "Modo Administrador activo • ${currentUserEmail ?: "Google"}"
                  } else {
                    "Modo Administrador activo • Conecta Google arriba para guardar"
                  },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )

              Spacer(modifier = Modifier.height(12.dp))

              OutlinedTextField(
                value = draftTitle,
                onValueChange = {
                  if (it.length <= ComunicadoRepository.MAX_TITLE_LENGTH) {
                    draftTitle = it
                    editError = null
                  }
                },
                label = { Text("Título o tema de la semana") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("discipulado_editor_title_input"),
              )

              Spacer(modifier = Modifier.height(12.dp))

              OutlinedTextField(
                value = draftBody,
                onValueChange = {
                  if (it.length <= ComunicadoRepository.MAX_BODY_LENGTH) {
                    draftBody = it
                    editError = null
                  }
                },
                label = { Text("Contenido del discipulado") },
                placeholder = {
                  Text("Escribe aquí el tema, citas bíblicas y puntos del discipulado semanal...")
                },
                minLines = 8,
                maxLines = 18,
                shape = RoundedCornerShape(12.dp),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("discipulado_editor_body_input"),
              )

              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "${draftBody.length} / ${ComunicadoRepository.MAX_BODY_LENGTH} caracteres",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (editError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = editError!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    isEditing = false
                    editError = null
                  },
                  enabled = !isPublishing,
                  modifier = Modifier.weight(1f).height(48.dp).testTag("discipulado_cancel_button"),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Button(
                  onClick = {
                    val cleanTitle = draftTitle.trim().ifBlank { DiscipuladoUi.DEFAULT_TITLE }
                    val cleanBody = draftBody.trim()
                    when {
                      !isSignedInWithGoogle ->
                        editError = "Primero inicia sesión con Google arriba para publicar."
                      cleanBody.isEmpty() ->
                        editError = "Escribe el contenido del discipulado semanal."
                      else -> {
                        editError = null
                        onPublishDiscipulado(
                          cleanTitle,
                          cleanBody,
                          DiscipuladoUi.DEFAULT_AUTHOR,
                          {
                            isEditing = false
                            publishStatusMessage =
                              "Actualizado en tiempo real para todos los usuarios."
                          },
                          { errMsg -> editError = errMsg },
                        )
                      }
                    }
                  },
                  enabled = !isPublishing,
                  modifier = Modifier.weight(1.4f).height(48.dp).testTag("discipulado_save_button"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  if (isPublishing) {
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
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar y Publicar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showAdminPinPrompt) {
    AdminPinDialog(
      errorMessage = pinError,
      onDismiss = {
        showAdminPinPrompt = false
        pinError = null
      },
      onSubmitPin = { enteredPin ->
        if (enteredPin.trim() == ChurchData.ADMIN_DEFAULT_PIN) {
          showAdminPinPrompt = false
          pinError = null
          draftTitle = discipulado.titulo
          draftBody = discipulado.contenido
          publishStatusMessage = null
          editError = null
          isEditing = true
        } else {
          pinError = "Clave incorrecta. Intenta nuevamente."
        }
      },
    )
  }
}
