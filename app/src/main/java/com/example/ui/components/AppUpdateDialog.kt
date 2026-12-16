package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppUpdateDialogState
import java.util.Locale

@Composable
fun AppUpdateDialog(
  state: AppUpdateDialogState,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onOpenInstallPermissionSettings: () -> Unit,
  onRetryInstallApk: () -> Unit,
  onMarkAlreadyInstalled: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (state is AppUpdateDialogState.Hidden) return

  AlertDialog(
    onDismissRequest = {
      if (state !is AppUpdateDialogState.Downloading) onDismiss()
    },
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Surface(
        modifier = Modifier.size(50.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              when (state) {
                is AppUpdateDialogState.Downloading -> Icons.Filled.Download
                is AppUpdateDialogState.NeedsInstallPermission -> Icons.Filled.Security
                else -> Icons.Filled.SystemUpdate
              },
            contentDescription = null,
            modifier = Modifier.size(26.dp),
          )
        }
      }
    },
    title = {
      Text(
        text =
          when (state) {
            is AppUpdateDialogState.UpdateAvailable -> "Actualización disponible"
            is AppUpdateDialogState.Downloading -> "Descargando actualización"
            is AppUpdateDialogState.NeedsInstallPermission -> "Permiso requerido"
            is AppUpdateDialogState.ReadyToInstall -> "Instalación lista"
            is AppUpdateDialogState.Error -> "No se pudo actualizar"
            AppUpdateDialogState.Hidden -> ""
          },
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (state) {
          is AppUpdateDialogState.UpdateAvailable -> {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              InfoBadgePill(
                text = "Nueva: ${state.release.tagName}",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              )
              if (state.release.formattedSizeMb.isNotBlank()) {
                Text(
                  text = state.release.formattedSizeMb,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = "Versión actual: ${state.currentVersionLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "Hay una nueva versión de Lazos de amor lista para descargarse e instalarse directamente desde la app.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val displayNotes =
              state.release.releaseNotes
                .trim()
                .takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) }
                ?: "Mejoras generales de diseño y rendimiento"
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = displayNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          is AppUpdateDialogState.Downloading -> {
            Text(
              text = "Descargando ${state.release.tagName} (${state.release.apkFileName})...",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
              progress = { state.progress.coerceIn(0f, 1f) },
              color = MaterialTheme.colorScheme.primary,
              trackColor = MaterialTheme.colorScheme.primaryContainer,
              modifier =
                Modifier.fillMaxWidth()
                  .height(10.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .testTag("update_download_progress"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${state.percent}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = formatProgressBytes(state.downloadedBytes, state.totalBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          is AppUpdateDialogState.NeedsInstallPermission -> {
            Text(
              text =
                "La descarga de ${state.release.tagName} llegó al 100%. Para continuar con la instalación automática, habilita \"Permitir de esta fuente\" para Lazos de amor en Ajustes.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          is AppUpdateDialogState.ReadyToInstall -> {
            Text(
              text =
                "El paquete ${state.release.tagName} está listo en el dispositivo. Si el instalador de Android no se abrió automáticamente, pulsa el botón abajo.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          is AppUpdateDialogState.Error -> {
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          AppUpdateDialogState.Hidden -> Unit
        }
      }
    },
    confirmButton = {
      when (state) {
        is AppUpdateDialogState.UpdateAvailable -> {
          Button(
            onClick = onStartDownload,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.testTag("update_now_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Actualizar Ahora", fontWeight = FontWeight.Bold)
          }
        }

        is AppUpdateDialogState.Downloading -> {
          TextButton(
            onClick = onCancelDownload,
            modifier = Modifier.testTag("update_cancel_download_button"),
          ) {
            Text("Cancelar", color = MaterialTheme.colorScheme.primary)
          }
        }

        is AppUpdateDialogState.NeedsInstallPermission -> {
          Button(
            onClick = onOpenInstallPermissionSettings,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.testTag("update_permission_settings_button"),
          ) {
            Text("Permitir instalación")
          }
        }

        is AppUpdateDialogState.ReadyToInstall -> {
          Button(
            onClick = onRetryInstallApk,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.testTag("update_retry_install_button"),
          ) {
            Text("Instalar ahora")
          }
        }

        is AppUpdateDialogState.Error -> {
          if (state.release != null) {
            Button(
              onClick = onStartDownload,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
              Text("Reintentar")
            }
          } else {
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
          }
        }

        AppUpdateDialogState.Hidden -> Unit
      }
    },
    dismissButton = {
      when (state) {
        is AppUpdateDialogState.UpdateAvailable -> {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onMarkAlreadyInstalled) {
              Text("Ya la tengo", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onDismiss) {
              Text("Más tarde", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        is AppUpdateDialogState.NeedsInstallPermission,
        is AppUpdateDialogState.ReadyToInstall -> {
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        is AppUpdateDialogState.Error -> {
          if (state.release != null) {
            TextButton(onClick = onDismiss) {
              Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        is AppUpdateDialogState.Downloading,
        AppUpdateDialogState.Hidden -> Unit
      }
    },
  )
}

private fun formatProgressBytes(downloaded: Long, total: Long): String {
  val downloadedMb = downloaded / (1024.0 * 1024.0)
  return if (total > 0L) {
    val totalMb = total / (1024.0 * 1024.0)
    String.format(Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb)
  } else {
    String.format(Locale.US, "%.1f MB", downloadedMb)
  }
}
