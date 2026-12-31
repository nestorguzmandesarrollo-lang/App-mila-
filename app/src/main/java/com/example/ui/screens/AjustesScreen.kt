package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppReleaseInfo
import com.example.model.GitHubReleaseParser
import com.example.model.ManualUpdateStatus
import com.example.ui.components.InfoBadgePill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
  savedRepoSlug: String,
  currentVersionLabel: String,
  manualUpdateStatus: ManualUpdateStatus,
  isDarkMode: Boolean,
  onToggleDarkMode: () -> Unit,
  onSaveRepository: (rawInput: String, onResult: (Boolean, String) -> Unit) -> Unit,
  onCheckUpdatesNow: (rawInput: String) -> Unit,
  onOpenUpdateDialogForRelease: (AppReleaseInfo) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val focusManager = LocalFocusManager.current
  val scrollState = rememberScrollState()

  var repoInput by rememberSaveable(savedRepoSlug) { mutableStateOf(savedRepoSlug) }
  var saveFeedbackMessage by remember { mutableStateOf<String?>(null) }
  var saveFeedbackIsError by remember { mutableStateOf(false) }

  LaunchedEffect(savedRepoSlug) {
    if (repoInput.isBlank()) {
      repoInput = savedRepoSlug
    }
  }

  val cleanedPreview = remember(repoInput) { GitHubReleaseParser.normalizeRepoSlug(repoInput) }
  val isChecking = manualUpdateStatus is ManualUpdateStatus.Checking

  val triggerSaveRepo = {
    focusManager.clearFocus()
    onSaveRepository(repoInput) { success, normalizedOrError ->
      if (success) {
        repoInput = normalizedOrError
        saveFeedbackIsError = false
        saveFeedbackMessage = "Repositorio guardado: $normalizedOrError"
      } else {
        saveFeedbackIsError = true
        saveFeedbackMessage = normalizedOrError
      }
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Ajustes",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Preferencias y actualizaciones internas",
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
            modifier = Modifier.testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Volver a Inicio",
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
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .imePadding()
          .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 24.dp

      Column(
        modifier =
          Modifier.widthIn(max = 640.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Sección 1: Apariencia y versión actual
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Apariencia e información",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  modifier = Modifier.size(40.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                      contentDescription = null,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Modo oscuro",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = if (isDarkMode) "Tema cálido oscuro activo" else "Tema claro editorial activo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = isDarkMode,
                onCheckedChange = { onToggleDarkMode() },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.testTag("settings_dark_mode_switch"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Versión instalada",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              InfoBadgePill(
                text =
                  if (currentVersionLabel != BuildConfig.VERSION_NAME) {
                    "v${BuildConfig.VERSION_NAME} ($currentVersionLabel)"
                  } else {
                    "v${BuildConfig.VERSION_NAME}"
                  },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // Sección 2: Actualizaciones de la App (GitHub Releases público + DataStore)
        Card(
          modifier = Modifier.fillMaxWidth().testTag("settings_updates_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Actualizaciones de la App",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.testTag("settings_updates_section_title"),
                )
                Text(
                  text = "Consulta lanzamientos públicos en GitHub sin token ni inicio de sesión.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            OutlinedTextField(
              value = repoInput,
              onValueChange = { updated ->
                repoInput = updated
                saveFeedbackMessage = null
              },
              label = { Text("Repositorio de GitHub (usuario/repositorio)") },
              placeholder = { Text("usuario/repositorio o https://github.com/...") },
              singleLine = true,
              trailingIcon = {
                if (repoInput.isNotEmpty()) {
                  IconButton(
                    onClick = {
                      repoInput = ""
                      saveFeedbackMessage = null
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Clear,
                      contentDescription = "Limpiar repositorio",
                    )
                  }
                }
              },
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = KeyboardType.Uri,
                  imeAction = ImeAction.Done,
                ),
              keyboardActions = KeyboardActions(onDone = { triggerSaveRepo() }),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  focusedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("settings_github_repo_input"),
            )

            if (cleanedPreview != null && cleanedPreview != repoInput.trim()) {
              Text(
                text = "Se guardará como: $cleanedPreview",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            } else {
              Text(
                text = "Ejemplo: usuario/repositorio o https://github.com/usuario/repositorio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            AnimatedVisibility(visible = saveFeedbackMessage != null) {
              val feedback = saveFeedbackMessage.orEmpty()
              Surface(
                shape = RoundedCornerShape(12.dp),
                color =
                  if (saveFeedbackIsError) {
                    MaterialTheme.colorScheme.errorContainer
                  } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = feedback,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (saveFeedbackIsError) {
                      MaterialTheme.colorScheme.onErrorContainer
                    } else {
                      MaterialTheme.colorScheme.primary
                    },
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }

            OutlinedButton(
              onClick = triggerSaveRepo,
              enabled = !isChecking,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("settings_save_repo_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Guardar repositorio",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }

            Button(
              onClick = {
                focusManager.clearFocus()
                val normalized = GitHubReleaseParser.normalizeRepoSlug(repoInput)
                if (normalized != null) {
                  repoInput = normalized
                }
                onCheckUpdatesNow(repoInput)
              },
              enabled = !isChecking,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("settings_check_updates_button"),
            ) {
              if (isChecking) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buscando...", fontWeight = FontWeight.Bold)
              } else {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buscar actualizaciones ahora", fontWeight = FontWeight.Bold)
              }
            }

            UpdateStatusInlineCard(
              status = manualUpdateStatus,
              savedRepoSlug = savedRepoSlug,
              onOpenUpdateDialog = onOpenUpdateDialogForRelease,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UpdateStatusInlineCard(
  status: ManualUpdateStatus,
  savedRepoSlug: String,
  onOpenUpdateDialog: (AppReleaseInfo) -> Unit,
) {
  val (icon, tint, containerColor, text) =
    when (status) {
      ManualUpdateStatus.Idle ->
        StatusPresentation(
          icon = Icons.Filled.Info,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          containerColor = MaterialTheme.colorScheme.background,
          text = "Repositorio activo: $savedRepoSlug. También verificamos automáticamente al abrir la app.",
        )

      is ManualUpdateStatus.Checking ->
        StatusPresentation(
          icon = Icons.Filled.Refresh,
          tint = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          text = "Consultando GitHub Releases para ${status.repoSlug}...",
        )

      is ManualUpdateStatus.UpToDate ->
        StatusPresentation(
          icon = Icons.Filled.CheckCircle,
          tint = Color(0xFF1F7A3E),
          containerColor = Color(0xFF1F7A3E).copy(alpha = 0.10f),
          text =
            "Ya estás en la última versión (${status.currentVersion}). Último lanzamiento en ${status.repoSlug}: ${status.latestVersion}.",
        )

      is ManualUpdateStatus.UpdateAvailable ->
        StatusPresentation(
          icon = Icons.Filled.SystemUpdate,
          tint = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          text =
            "¡Nueva versión ${status.release.tagName} disponible en ${status.repoSlug}! (Versión instalada: ${status.currentVersion}).",
        )

      is ManualUpdateStatus.RepoNotFound ->
        StatusPresentation(
          icon = Icons.Filled.ErrorOutline,
          tint = MaterialTheme.colorScheme.error,
          containerColor = MaterialTheme.colorScheme.errorContainer,
          text =
            "El repositorio \"${status.repoSlug}\" no existe o es privado. Verifica el usuario y el nombre del repositorio.",
        )

      is ManualUpdateStatus.NoReleasesPublished ->
        StatusPresentation(
          icon = Icons.Filled.Info,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          containerColor = MaterialTheme.colorScheme.background,
          text =
            "El repositorio \"${status.repoSlug}\" aún no tiene Releases publicados en GitHub.",
        )

      is ManualUpdateStatus.NoApkAsset ->
        StatusPresentation(
          icon = Icons.Filled.Info,
          tint = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          text =
            "El release ${status.tagName} de \"${status.repoSlug}\" todavía no tiene un archivo .apk adjunto en assets.",
        )

      is ManualUpdateStatus.Error ->
        StatusPresentation(
          icon = Icons.Filled.ErrorOutline,
          tint = MaterialTheme.colorScheme.error,
          containerColor = MaterialTheme.colorScheme.errorContainer,
          text = status.message,
        )
    }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("settings_update_status_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(20.dp).padding(top = 1.dp),
        )
        Text(
          text = text,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f).testTag("settings_update_status_text"),
        )
      }

      if (status is ManualUpdateStatus.UpdateAvailable) {
        Button(
          onClick = { onOpenUpdateDialog(status.release) },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Ver notas y actualizar ahora", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

private data class StatusPresentation(
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val tint: Color,
  val containerColor: Color,
  val text: String,
)
