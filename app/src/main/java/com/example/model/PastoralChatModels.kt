package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val EMISOR_CONGREGANTE = "congregante"
const val EMISOR_PASTOR = "pastor"
const val DEFAULT_CONGREGANTE_NAME = "Miembro de Lazos de amor"
const val DEFAULT_PASTOR_NAME = "Equipo Pastoral Lazos de amor"

/**
 * Identidad local persistida en DataStore para el chat privado de consejería del dispositivo.
 */
data class PastoralChatIdentity(
  val chatId: String = "",
  val congregantName: String = "",
) {
  val displayName: String
    get() = congregantName.trim().ifBlank { DEFAULT_CONGREGANTE_NAME }
}

/**
 * Hilo de conversación privada 1 a 1 almacenado en chats_pastorales/{chatId}.
 */
data class PastoralChatThread(
  val chatId: String,
  val ownerUid: String,
  val nombreCongregante: String,
  val ultimoMensaje: String,
  val fechaActualizacionMillis: Long,
  val noLeidoAdmin: Boolean,
  val noLeidoCongregante: Boolean,
  val archivado: Boolean,
  val createdAtMillis: Long = fechaActualizacionMillis,
) {
  val formattedTime: String
    get() = formatChatTimestamp(fechaActualizacionMillis)
}

/**
 * Mensaje individual almacenado en chats_pastorales/{chatId}/mensajes/{mensajeId}.
 */
data class PastoralChatMessage(
  val id: String,
  val ownerUid: String,
  val texto: String,
  val emisor: String,
  val nombreEmisor: String,
  val timestampMillis: Long,
) {
  val isFromPastor: Boolean
    get() = emisor == EMISOR_PASTOR

  val formattedHour: String
    get() = formatMessageHour(timestampMillis)
}

@Keep
@IgnoreExtraProperties
data class ChatPastoralFirestoreDto(
  @get:PropertyName("chat_id") @set:PropertyName("chat_id")
  var chatId: String = "",
  var ownerUid: String = "",
  @get:PropertyName("nombre_congregante") @set:PropertyName("nombre_congregante")
  var nombreCongregante: String = "",
  @get:PropertyName("ultimo_mensaje") @set:PropertyName("ultimo_mensaje")
  var ultimoMensaje: String = "",
  @get:PropertyName("fecha_actualizacion") @set:PropertyName("fecha_actualizacion")
  var fechaActualizacion: Timestamp? = null,
  @get:PropertyName("no_leido_admin") @set:PropertyName("no_leido_admin")
  var noLeidoAdmin: Boolean = false,
  @get:PropertyName("no_leido_congregante") @set:PropertyName("no_leido_congregante")
  var noLeidoCongregante: Boolean = false,
  var archivado: Boolean = false,
  var createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MensajePastoralFirestoreDto(
  var ownerUid: String = "",
  var texto: String = "",
  var emisor: String = EMISOR_CONGREGANTE,
  @get:PropertyName("nombre_emisor") @set:PropertyName("nombre_emisor")
  var nombreEmisor: String = "",
  var timestamp: Timestamp? = null,
)

fun formatChatTimestamp(millis: Long): String {
  if (millis <= 0L) return ""
  val locale = Locale("es", "MX")
  val now = System.currentTimeMillis()
  val diff = now - millis
  return when {
    diff < 60_000L -> "Ahora"
    diff < 86_400_000L -> SimpleDateFormat("h:mm a", locale).format(Date(millis))
    else -> SimpleDateFormat("d MMM, h:mm a", locale).format(Date(millis))
  }
}

fun formatMessageHour(millis: Long): String {
  if (millis <= 0L) return ""
  return SimpleDateFormat("h:mm a", Locale("es", "MX")).format(Date(millis))
}
