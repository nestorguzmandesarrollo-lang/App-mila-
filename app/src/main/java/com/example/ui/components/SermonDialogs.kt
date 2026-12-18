package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.OfrendasConfig
import com.example.model.SermonItem
import com.example.model.extraerIdYoutube

@Composable
fun OfrendasDialog(
  ofrendasConfig: OfrendasConfig,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var copiedField by remember { mutableStateOf<String?>(null) }

  val copyText: (String, String) -> Unit = { label, value ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
    copiedField = label
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Icon(
        imageVector = Icons.Filled.AccountBalance,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = "Ofrendas y Diezmos",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        ) {
          Text(
            text =
              "\"Cada uno dé como propuso en su corazón: no con tristeza, ni por necesidad, porque Dios ama al dador alegre.\"\n— 2 Corintios 9:7 (RVR1960)",
            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(12.dp),
          )
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "DATOS PARA TRANSFERENCIA",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            OfferingRow(label = "Beneficiario", value = ofrendasConfig.beneficiario)
            OfferingRow(label = "Banco / Medio", value = ofrendasConfig.banco)
            if (ofrendasConfig.clabe.isNotBlank()) {
              CopyableOfferingRow(
                label = "CLABE Interbancaria",
                value = ofrendasConfig.clabe,
                isCopied = copiedField == "CLABE",
                onCopy = { copyText("CLABE", ofrendasConfig.clabe) },
              )
            }
            if (ofrendasConfig.numeroCuenta.isNotBlank()) {
              CopyableOfferingRow(
                label = "Número de cuenta",
                value = ofrendasConfig.numeroCuenta,
                isCopied = copiedField == "Cuenta",
                onCopy = { copyText("Cuenta", ofrendasConfig.numeroCuenta) },
              )
            }
            OfferingRow(label = "Concepto sugerido", value = ofrendasConfig.conceptoSugerido)
            if (!ofrendasConfig.hasBankAccountDetails) {
              Text(
                text =
                  "La tesorería puede registrar o actualizar la CLABE y número de cuenta desde el Panel de Administración.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Text(
          text = ofrendasConfig.notasAdicionales,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        modifier = Modifier.testTag("ofrendas_close_button"),
      ) {
        Text("Entendido")
      }
    },
  )
}

@Composable
private fun OfferingRow(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun CopyableOfferingRow(
  label: String,
  value: String,
  isCopied: Boolean,
  onCopy: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )
    }
    IconButton(onClick = onCopy) {
      Icon(
        imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
        contentDescription = "Copiar $label",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
fun PrayerRequestDialog(
  sermonTitulo: String,
  isSubmitting: Boolean,
  isSignedInWithGoogle: Boolean,
  onOpenPastoralChat: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onSubmit: (nombre: String, mensaje: String, onDone: (Boolean, String) -> Unit) -> Unit,
) {
  val context = LocalContext.current
  var nombre by remember { mutableStateOf("") }
  var mensaje by remember { mutableStateOf("") }
  var feedbackMessage by remember { mutableStateOf<String?>(null) }
  var wasSuccess by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    icon = {
      Icon(
        imageVector = Icons.Filled.VolunteerActivism,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = "Enviar Petición de Oración",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (sermonTitulo.isNotBlank()) {
          Text(
            text = "Prédica: $sermonTitulo",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text = "Nuestro equipo pastoral e intercesores estarán orando por tu petición.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = nombre,
          onValueChange = { if (it.length <= 100) nombre = it },
          label = { Text("Tu nombre (opcional)") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("prayer_name_input"),
        )

        OutlinedTextField(
          value = mensaje,
          onValueChange = {
            if (it.length <= 1500) {
              mensaje = it
              feedbackMessage = null
            }
          },
          label = { Text("¿Cómo podemos orar por ti hoy?") },
          minLines = 3,
          maxLines = 6,
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          modifier = Modifier.fillMaxWidth().testTag("prayer_message_input"),
        )

        if (!isSignedInWithGoogle) {
          Text(
            text = "Si aún no conectas tu cuenta Google, puedes enviarla también por WhatsApp o mensaje.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (feedbackMessage != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color =
              if (wasSuccess) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Text(
              text = feedbackMessage!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        if (onOpenPastoralChat != null) {
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenPastoralChat()
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().testTag("prayer_dialog_open_pastoral_chat"),
          ) {
            Icon(
              imageVector = Icons.Filled.Forum,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "💬 Hablar en privado con un Pastor",
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    },
    confirmButton = {
      if (wasSuccess) {
        Button(
          onClick = onDismiss,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Listo")
        }
      } else {
        Button(
          onClick = {
            val cleanMsg = mensaje.trim()
            if (cleanMsg.isEmpty()) {
              feedbackMessage = "Escribe brevemente tu petición de oración."
              return@Button
            }
            if (isSignedInWithGoogle) {
              onSubmit(nombre.trim(), cleanMsg) { ok, msg ->
                wasSuccess = ok
                feedbackMessage = msg
              }
            } else {
              val shareText = buildString {
                appendLine("Petición de oración • Lazos de amor")
                if (nombre.isNotBlank()) appendLine("Nombre: ${nombre.trim()}")
                if (sermonTitulo.isNotBlank()) appendLine("Durante: $sermonTitulo")
                appendLine()
                appendLine(cleanMsg)
              }
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, "Petición de oración - Lazos de amor")
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(intent, "Enviar petición de oración"))
              wasSuccess = true
              feedbackMessage = "Petición lista para enviar a tu líder o grupo de oración."
            }
          },
          enabled = !isSubmitting,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.testTag("prayer_submit_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text(if (isSignedInWithGoogle) "Enviar petición" else "Enviar por mensaje")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SermonDetailDialog(
  sermon: SermonItem,
  onDismiss: () -> Unit,
  onOpenOfrendas: () -> Unit,
  onOpenPrayerRequest: () -> Unit,
) {
  val context = LocalContext.current
  val externalUrl = sermon.urlOriginal.ifBlank { sermon.resolvedEmbedUrl }
  val shareWhatsAppAction: () -> Unit = {
    val shareText = buildString {
      appendLine("🙏 *${sermon.titulo}*")
      appendLine("Predicador: ${sermon.predicador}")
      appendLine("Fecha: ${sermon.formattedDate}")
      if (sermon.serie.isNotBlank()) appendLine("Serie: ${sermon.serie}")
      if (externalUrl.isNotBlank()) {
        appendLine()
        appendLine(externalUrl)
      }
      append("Iglesia Cristiana Casa de Paz • Lazos de amor")
    }
    val whatsappIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    runCatching { context.startActivity(whatsappIntent) }
      .onFailure {
        val fallbackIntent =
          Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, sermon.titulo)
            putExtra(Intent.EXTRA_TEXT, shareText)
          }
        context.startActivity(Intent.createChooser(fallbackIntent, "Compartir prédica por WhatsApp"))
      }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      tonalElevation = 4.dp,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InfoBadgePill(
            text = if (sermon.serie.isNotBlank()) sermon.serie else sermon.platformDisplayName,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
          IconButton(
            onClick = {
              val shareText = buildString {
                appendLine("${sermon.titulo} — ${sermon.predicador}")
                if (sermon.serie.isNotBlank()) appendLine("Serie: ${sermon.serie}")
                appendLine(externalUrl)
              }
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, sermon.titulo)
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(intent, "Compartir prédica"))
            },
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir prédica",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (sermon.isNativeAudioPlayable) {
          NativeAudioPlayer(
            audioUrl = sermon.resolvedAudioStreamUrl,
            spotifyUrl = sermon.urlOriginal,
            title = sermon.titulo,
            preacher = sermon.predicador,
            thumbnailUrl = sermon.resolvedThumbnailUrl,
            isSpotifyAudio = sermon.isSpotifyAudio,
          )
        } else {
          VideoPlayerEmbed(
            urlEmbed = sermon.integratedEmbedUrl(autoplay = true),
            urlOriginal = sermon.urlOriginal,
            showExternalLink = false,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = sermon.titulo,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${sermon.predicador} • ${sermon.formattedDate}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedButton(
            onClick = shareWhatsAppAction,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier =
              Modifier.defaultMinSize(minHeight = 48.dp)
                .testTag("sermon_share_whatsapp_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Compartir por WhatsApp",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          if (externalUrl.isNotBlank() && !sermon.isSpotifyAudio) {
            val externalLabel =
              when {
                extraerIdYoutube(externalUrl) != null -> "Abrir en YouTube"
                "facebook.com" in externalUrl.lowercase() || "fb.watch" in externalUrl.lowercase() ->
                  "Abrir en Facebook"
                else -> "Abrir en app externa"
              }
            TextButton(
              onClick = {
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                }
              },
              modifier =
                Modifier.defaultMinSize(minHeight = 48.dp)
                  .testTag("sermon_open_youtube_external_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = externalLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "NOTAS DE ESTUDIO Y CITAS",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            sermon.notas.ifBlank {
              "No se agregaron notas de estudio adicionales para esta prédica."
            },
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenOfrendas,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dar Ofrenda", color = MaterialTheme.colorScheme.primary)
          }
          OutlinedButton(
            onClick = onOpenPrayerRequest,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            Icon(
              imageVector = Icons.Filled.VolunteerActivism,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Oración", color = MaterialTheme.colorScheme.primary)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Cerrar reproductor")
        }
      }
    }
  }
}
