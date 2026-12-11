package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.ComunicadoRepository
import com.example.model.ChurchContentConfig
import com.example.model.ChurchData
import com.example.model.ComunicadoUi
import com.example.model.DiscipuladoUi
import com.example.model.FeaturedEventConfig
import com.example.model.LocationConfig
import com.example.model.ScheduleCategory
import com.example.model.ScheduleItem
import java.util.UUID

/**
 * Modal de Acceso Pastoral / Admin con autenticación dual:
 * 1) Cuenta de Google / Correo Autorizado en Firestore
 * 2) PIN maestro de 6 dígitos guardado en configuracion/admin
 */
@Composable
fun AdminPinDialog(
  errorMessage: String?,
  isSignedInWithGoogle: Boolean = false,
  currentUserEmail: String? = null,
  isVerifying: Boolean = false,
  onGoogleAdminAuthSuccess: () -> Unit = {},
  onDismiss: () -> Unit,
  onSubmitPin: (String) -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var pin by remember { mutableStateOf("") }
  var showPin by remember { mutableStateOf(false) }
  var googleLoading by remember { mutableStateOf(false) }
  var localGoogleError by remember { mutableStateOf<String?>(null) }

  val combinedError = localGoogleError ?: errorMessage

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    },
    title = {
      Text(
        text = "Acceso Pastoral / Admin",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(modifier = Modifier.imePadding().verticalScroll(rememberScrollState())) {
        Text(
          text = "Ingresa con un correo administrador autorizado en Google o usando el PIN maestro de 6 dígitos.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
          onClick = {
            localGoogleError = null
            if (isSignedInWithGoogle) {
              onGoogleAdminAuthSuccess()
            } else {
              googleLoading = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  googleLoading = false
                  onGoogleAdminAuthSuccess()
                },
                onAuthError = { msg ->
                  googleLoading = false
                  localGoogleError = msg
                },
                scope = coroutineScope,
                onAuthCancelled = { googleLoading = false },
              )
            }
          },
          enabled = !googleLoading && !isVerifying,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_auth_google_button"),
        ) {
          if (googleLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = MaterialTheme.colorScheme.primary,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Conectando Google...", color = MaterialTheme.colorScheme.primary)
          } else {
            Text(
              text =
                if (isSignedInWithGoogle && !currentUserEmail.isNullOrBlank()) {
                  "Entrar con $currentUserEmail"
                } else {
                  "Validar con Google Autorizado"
                },
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (isSignedInWithGoogle) {
          TextButton(
            onClick = {
              localGoogleError = null
              googleLoading = true
              signOutGoogle(
                credentialManager = credentialManager,
                scope = coroutineScope,
                onSignOutComplete = {
                  onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                      googleLoading = false
                      onGoogleAdminAuthSuccess()
                    },
                    onAuthError = { msg ->
                      googleLoading = false
                      localGoogleError = msg
                    },
                    scope = coroutineScope,
                    onAuthCancelled = { googleLoading = false },
                  )
                },
              )
            },
            modifier = Modifier.align(Alignment.End),
          ) {
            Text(
              text = "Usar otro correo de Google",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        } else {
          Spacer(modifier = Modifier.height(10.dp))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = pin,
          onValueChange = { input ->
            val digits = input.filter { it.isDigit() }
            if (digits.length <= 6) {
              pin = digits
              localGoogleError = null
            }
          },
          label = { Text("PIN maestro de 6 dígitos") },
          singleLine = true,
          isError = combinedError != null,
          visualTransformation =
            if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showPin = !showPin }) {
              Icon(
                imageVector = if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPin) "Ocultar PIN" else "Mostrar PIN",
              )
            }
          },
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.NumberPassword,
              imeAction = ImeAction.Done,
            ),
          keyboardActions = KeyboardActions(onDone = { onSubmitPin(pin) }),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("admin_pin_input"),
        )
        if (combinedError != null) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = combinedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmitPin(pin) },
        enabled = !isVerifying && !googleLoading,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("admin_pin_confirm"),
      ) {
        Text(if (isVerifying) "Validando..." else "Ingresar con PIN")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    },
  )
}

/**
 * Pantalla completa del Panel de Administración para editar en tiempo real:
 * 1) Tarjeta de Evento Destacado
 * 2) Servicios y Discipulados (agregar, editar, eliminar)
 * 3) Ubicación (dirección y enlace/coordenadas de Google Maps)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
  initialConfig: ChurchContentConfig,
  initialComunicado: ComunicadoUi,
  initialDiscipulado: DiscipuladoUi,
  isSignedInWithGoogle: Boolean,
  currentUserEmail: String?,
  isPublishingComunicado: Boolean,
  isPublishingDiscipulado: Boolean,
  onGoogleAuthChanged: () -> Unit,
  onPublishComunicado: (titulo: String, contenido: String, autorNombre: String) -> Unit,
  onPublishDiscipulado: (titulo: String, contenido: String, autorNombre: String) -> Unit,
  onClose: () -> Unit,
  onSave: (FeaturedEventConfig, List<ScheduleItem>, LocationConfig) -> Unit,
  onResetDefaults: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val defaultToday = remember(initialConfig.weeklySchedule) {
    ChurchData.todayScheduleFrom(initialConfig.weeklySchedule)
  }

  // Estado editable de Avisos / Comunicado principal (Firestore en tiempo real)
  var comunicadoTitle by remember(initialComunicado) {
    mutableStateOf(initialComunicado.titulo)
  }
  var comunicadoAuthor by remember(initialComunicado) {
    mutableStateOf(initialComunicado.autorNombre)
  }
  var comunicadoBody by remember(initialComunicado) {
    mutableStateOf(initialComunicado.contenido)
  }
  var comunicadoValidationError by remember { mutableStateOf<String?>(null) }
  var isSigningInGoogle by remember { mutableStateOf(false) }

  // Estado editable de Discipulado Semanal (Firestore en tiempo real)
  var discipuladoTitle by remember(initialDiscipulado) {
    mutableStateOf(initialDiscipulado.titulo)
  }
  var discipuladoBody by remember(initialDiscipulado) {
    mutableStateOf(initialDiscipulado.contenido)
  }
  var discipuladoValidationError by remember { mutableStateOf<String?>(null) }

  // Estado editable del Evento Destacado
  var useAutoToday by remember(initialConfig) {
    mutableStateOf(initialConfig.featuredEvent.useAutoTodaySchedule)
  }
  var featuredDay by remember(initialConfig) {
    mutableStateOf(
      initialConfig.featuredEvent.dayLabel.ifBlank { defaultToday.dayName }
    )
  }
  var featuredTime by remember(initialConfig) {
    mutableStateOf(
      initialConfig.featuredEvent.timeLabel.ifBlank { defaultToday.times.joinToString(" / ") }
    )
  }
  var featuredTitle by remember(initialConfig) {
    mutableStateOf(
      initialConfig.featuredEvent.title.ifBlank { defaultToday.title }
    )
  }
  var featuredSubtitleLocation by remember(initialConfig) {
    mutableStateOf(
      initialConfig.featuredEvent.subtitleAndLocation.ifBlank {
        "${defaultToday.subtitle} • Ubicación: ${defaultToday.location}"
      }
    )
  }

  // Estado editable de Servicios y Discipulados
  val scheduleList = remember(initialConfig) {
    mutableStateListOf<ScheduleItem>().apply { addAll(initialConfig.weeklySchedule) }
  }
  var editingSchedule by remember { mutableStateOf<ScheduleItem?>(null) }
  var isAddingNewSchedule by remember { mutableStateOf(false) }

  // Estado editable de Ubicación
  var addressLine by remember(initialConfig) { mutableStateOf(initialConfig.location.addressLine) }
  var neighborhood by remember(initialConfig) { mutableStateOf(initialConfig.location.neighborhood) }
  var cityState by remember(initialConfig) { mutableStateOf(initialConfig.location.cityState) }
  var mapsLinkOrQuery by remember(initialConfig) {
    mutableStateOf(initialConfig.location.mapsLinkOrQuery)
  }

  var showResetConfirm by remember { mutableStateOf(false) }

  val commitSave = {
    val featuredConfig =
      FeaturedEventConfig(
        useAutoTodaySchedule = useAutoToday,
        dayLabel = featuredDay.trim(),
        timeLabel = featuredTime.trim(),
        title = featuredTitle.trim(),
        subtitleAndLocation = featuredSubtitleLocation.trim(),
      )
    val locationConfig =
      LocationConfig(
        addressLine = addressLine.trim().ifBlank { ChurchData.ADDRESS_DISPLAY },
        neighborhood = neighborhood.trim().ifBlank { ChurchData.NEIGHBORHOOD_DISPLAY },
        cityState = cityState.trim().ifBlank { "Toluca, Estado de México" },
        mapsLinkOrQuery = mapsLinkOrQuery.trim().ifBlank { ChurchData.MAPS_QUERY },
      )
    onSave(featuredConfig, scheduleList.toList(), locationConfig)
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Panel de Administración",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Edición en tiempo real • Mila Toluca",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onClose, modifier = Modifier.testTag("admin_close_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Cerrar panel",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        actions = {
          TextButton(onClick = commitSave, modifier = Modifier.testTag("admin_top_save")) {
            Text(
              text = "Guardar",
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // SECCIÓN DE COMUNICADOS EN TIEMPO REAL
        AdminSectionCard(
          title = "Editar Comunicado / Escribir Aviso",
          subtitle = "Publica avisos, devocionales o mensajes largos en tiempo real para toda la iglesia.",
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Campaign,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    if (isSignedInWithGoogle) {
                      "Conectado: ${currentUserEmail ?: "Cuenta Google"}"
                    } else {
                      "Conecta tu cuenta Google de administrador para publicar en la nube"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              if (!isSignedInWithGoogle) {
                OutlinedButton(
                  onClick = {
                    comunicadoValidationError = null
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
                        comunicadoValidationError = err
                      },
                      scope = coroutineScope,
                      onAuthCancelled = { isSigningInGoogle = false },
                    )
                  },
                  enabled = !isSigningInGoogle,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_google_signin"),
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
                      text = "Iniciar sesión con Google",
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
                  modifier = Modifier.testTag("admin_google_signout"),
                ) {
                  Text(
                    text = "Cambiar cuenta de Google",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = comunicadoTitle,
            onValueChange = {
              if (it.length <= ComunicadoRepository.MAX_TITLE_LENGTH) {
                comunicadoTitle = it
                comunicadoValidationError = null
              }
            },
            label = { Text("Título del comunicado") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("admin_comunicado_title_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = comunicadoAuthor,
            onValueChange = {
              if (it.length <= ComunicadoRepository.MAX_AUTHOR_LENGTH) {
                comunicadoAuthor = it
              }
            },
            label = { Text("Autor o ministerio") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("admin_comunicado_author_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = comunicadoBody,
            onValueChange = {
              if (it.length <= ComunicadoRepository.MAX_BODY_LENGTH) {
                comunicadoBody = it
                comunicadoValidationError = null
              }
            },
            label = { Text("Contenido del aviso / devocional") },
            minLines = 6,
            maxLines = 14,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("admin_comunicado_body_input"),
          )

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${comunicadoBody.length} / ${ComunicadoRepository.MAX_BODY_LENGTH} caracteres",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (comunicadoValidationError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = comunicadoValidationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = {
              val cleanTitle = comunicadoTitle.trim()
              val cleanBody = comunicadoBody.trim()
              when {
                !isSignedInWithGoogle ->
                  comunicadoValidationError = "Primero inicia sesión con Google arriba."
                cleanTitle.isEmpty() ->
                  comunicadoValidationError = "Escribe un título para el comunicado."
                cleanBody.isEmpty() ->
                  comunicadoValidationError = "Escribe el contenido del aviso o devocional."
                else -> {
                  comunicadoValidationError = null
                  onPublishComunicado(
                    cleanTitle,
                    cleanBody,
                    comunicadoAuthor.trim().ifBlank { ComunicadoUi.DEFAULT_AUTHOR },
                  )
                }
              }
            },
            enabled = !isPublishingComunicado,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_comunicado_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            if (isPublishingComunicado) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Publicando...")
            } else {
              Icon(
                imageVector = Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Publicar para todos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // SECCIÓN DE DISCIPULADO SEMANAL EN TIEMPO REAL
        AdminSectionCard(
          title = "Editar Discipulado Semanal",
          subtitle = "Publica el tema, citas bíblicas y puntos del discipulado en tiempo real para todos los usuarios.",
        ) {
          OutlinedTextField(
            value = discipuladoTitle,
            onValueChange = {
              if (it.length <= ComunicadoRepository.MAX_TITLE_LENGTH) {
                discipuladoTitle = it
                discipuladoValidationError = null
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
            modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_title_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = discipuladoBody,
            onValueChange = {
              if (it.length <= ComunicadoRepository.MAX_BODY_LENGTH) {
                discipuladoBody = it
                discipuladoValidationError = null
              }
            },
            label = { Text("Contenido, citas bíblicas y puntos") },
            minLines = 6,
            maxLines = 14,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_body_input"),
          )

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${discipuladoBody.length} / ${ComunicadoRepository.MAX_BODY_LENGTH} caracteres",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (discipuladoValidationError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = discipuladoValidationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = {
              val cleanTitle = discipuladoTitle.trim().ifBlank { DiscipuladoUi.DEFAULT_TITLE }
              val cleanBody = discipuladoBody.trim()
              when {
                !isSignedInWithGoogle ->
                  discipuladoValidationError = "Primero inicia sesión con Google arriba."
                cleanBody.isEmpty() ->
                  discipuladoValidationError = "Escribe el contenido del discipulado semanal."
                else -> {
                  discipuladoValidationError = null
                  onPublishDiscipulado(
                    cleanTitle,
                    cleanBody,
                    DiscipuladoUi.DEFAULT_AUTHOR,
                  )
                }
              }
            },
            enabled = !isPublishingDiscipulado,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_discipulado_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            if (isPublishingDiscipulado) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Publicando...")
            } else {
              Icon(
                imageVector = Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Guardar y Publicar Discipulado",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // SECCIÓN A: Tarjeta de Evento Destacado
        AdminSectionCard(
          title = "1. Tarjeta de Evento Destacado",
          subtitle = "Controla la tarjeta roja principal en la pantalla de Inicio.",
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Modo automático según el día",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (useAutoToday) "Muestra automáticamente el servicio de hoy"
                  else "Muestra el evento personalizado abajo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Switch(
              checked = useAutoToday,
              onCheckedChange = { useAutoToday = it },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                  checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.testTag("admin_featured_auto_switch"),
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          AdminTextField(
            value = featuredDay,
            onValueChange = {
              featuredDay = it
              useAutoToday = false
            },
            label = "Día (ej. Martes)",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = featuredTime,
            onValueChange = {
              featuredTime = it
              useAutoToday = false
            },
            label = "Hora (ej. 6:00 p. m.)",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = featuredTitle,
            onValueChange = {
              featuredTitle = it
              useAutoToday = false
            },
            label = "Título del evento",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = featuredSubtitleLocation,
            onValueChange = {
              featuredSubtitleLocation = it
              useAutoToday = false
            },
            label = "Subtítulo y ubicación",
          )
        }

        // SECCIÓN B: Servicios y Discipulados
        AdminSectionCard(
          title = "2. Servicios y Discipulados",
          subtitle = "Agrega, edita o elimina los horarios semanales de Lunes a Domingo.",
        ) {
          OutlinedButton(
            onClick = { isAddingNewSchedule = true },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_schedule"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Agregar horario",
              color = MaterialTheme.colorScheme.primary,
              style = MaterialTheme.typography.labelLarge,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scheduleList.forEach { item ->
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                  Text(
                    text =
                      "${item.dayName} • ${
                        item.times.joinToString(" / ").ifBlank { "Horario por confirmar" }
                      }",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "${item.subtitle} — ${item.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TextButton(onClick = { editingSchedule = item }) {
                      Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar horario",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = "Editar",
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    TextButton(
                      onClick = {
                        if (scheduleList.size > 1) {
                          scheduleList.removeAll { it.id == item.id }
                        }
                      },
                      enabled = scheduleList.size > 1,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar horario",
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

        // SECCIÓN C: Ubicación
        AdminSectionCard(
          title = "3. Ubicación y Google Maps",
          subtitle = "Actualiza la dirección y el enlace o coordenadas de Google Maps.",
        ) {
          AdminTextField(
            value = addressLine,
            onValueChange = { addressLine = it },
            label = "Calle y número",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = neighborhood,
            onValueChange = { neighborhood = it },
            label = "Colonia / Localidad",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = cityState,
            onValueChange = { cityState = it },
            label = "Ciudad y Estado",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AdminTextField(
            value = mapsLinkOrQuery,
            onValueChange = { mapsLinkOrQuery = it },
            label = "Enlace, coordenadas o búsqueda Google Maps",
          )
        }

        // Botón principal Guardar cambios
        Button(
          onClick = commitSave,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("admin_save_changes_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Guardar cambios",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = { showResetConfirm = true },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Icon(
            imageVector = Icons.Filled.RestartAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Restaurar valores iniciales",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(28.dp))
      }
    }
  }

  if (isAddingNewSchedule || editingSchedule != null) {
    ScheduleItemEditorDialog(
      initialItem = editingSchedule,
      onDismiss = {
        isAddingNewSchedule = false
        editingSchedule = null
      },
      onSaveItem = { savedItem ->
        val existingIdx = scheduleList.indexOfFirst { it.id == savedItem.id }
        if (existingIdx >= 0) {
          scheduleList[existingIdx] = savedItem
        } else {
          scheduleList.add(savedItem)
        }
        isAddingNewSchedule = false
        editingSchedule = null
      },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Restaurar contenido") },
      text = {
        Text("¿Deseas restablecer la tarjeta destacada, los horarios y la ubicación a sus valores originales?")
      },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            onResetDefaults()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Restaurar")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancelar") }
      },
    )
  }
}

@Composable
private fun AdminSectionCard(
  title: String,
  subtitle: String,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
private fun AdminTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    shape = RoundedCornerShape(12.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
      ),
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun ScheduleItemEditorDialog(
  initialItem: ScheduleItem?,
  onDismiss: () -> Unit,
  onSaveItem: (ScheduleItem) -> Unit,
) {
  val dayOptions = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
  var dayName by remember { mutableStateOf(initialItem?.dayName ?: "Lunes") }
  var dayMenuExpanded by remember { mutableStateOf(false) }
  var timesText by remember { mutableStateOf(initialItem?.times?.joinToString(", ") ?: "7:00 p. m.") }
  var title by remember { mutableStateOf(initialItem?.title ?: "") }
  var subtitle by remember { mutableStateOf(initialItem?.subtitle ?: "") }
  var location by remember { mutableStateOf(initialItem?.location ?: "Iglesia") }
  var description by remember { mutableStateOf(initialItem?.description ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text = if (initialItem == null) "Nuevo horario" else "Editar horario",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box {
          Surface(
            onClick = { dayMenuExpanded = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Día: $dayName", style = MaterialTheme.typography.bodyMedium)
              Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
          }
          DropdownMenu(
            expanded = dayMenuExpanded,
            onDismissRequest = { dayMenuExpanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
          ) {
            dayOptions.forEach { option ->
              DropdownMenuItem(
                text = { Text(option) },
                onClick = {
                  dayName = option
                  dayMenuExpanded = false
                },
              )
            }
          }
        }

        AdminTextField(
          value = timesText,
          onValueChange = { timesText = it },
          label = "Horarios (separados por coma)",
        )
        AdminTextField(
          value = title,
          onValueChange = { title = it },
          label = "Título (ej. Casa de Paz)",
        )
        AdminTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = "Subtítulo (ej. Discipulado)",
        )
        AdminTextField(
          value = location,
          onValueChange = { location = it },
          label = "Ubicación",
        )
        AdminTextField(
          value = description,
          onValueChange = { description = it },
          label = "Descripción breve",
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val (calendarDay, dayShort) = ChurchData.calendarDayForName(dayName)
          val parsedTimes =
            timesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
          onSaveItem(
            ScheduleItem(
              id = initialItem?.id ?: UUID.randomUUID().toString(),
              dayOfWeekCalendar = calendarDay,
              dayName = dayName,
              dayShort = dayShort,
              times = parsedTimes,
              title = title.trim().ifBlank { "Servicio" },
              subtitle = subtitle.trim().ifBlank { "Reunión" },
              location = location.trim().ifBlank { "Iglesia" },
              category = initialItem?.category ?: ScheduleCategory.SERVICIO,
              description =
                description.trim().ifBlank { "Reunión semanal de nuestra comunidad." },
            )
          )
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Text("Aplicar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}
