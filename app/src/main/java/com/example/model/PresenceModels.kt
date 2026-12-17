package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

const val PRESENCE_COLLECTION = "presencia"
const val PRESENCE_HEARTBEAT_INTERVAL_MS = 35_000L
const val PRESENCE_ACTIVE_WINDOW_MS = 120_000L
const val PRESENCE_FUTURE_SKEW_MS = 60_000L
const val PRESENCE_DEFAULT_NAME = "Miembro de Lazos de amor"
const val PRESENCE_ROLE_ADMIN = "Pastor / Admin"
const val PRESENCE_ROLE_CONGREGANT = "Congregante"

@Keep
@IgnoreExtraProperties
data class PresenceFirestoreDto(
  val nombre: String = PRESENCE_DEFAULT_NAME,
  val rol: String = PRESENCE_ROLE_CONGREGANT,
  val seccionActual: String = "Inicio",
  val enLinea: Boolean = false,
  val ultimaActividad: Timestamp? = null,
)

data class OnlineUserPresence(
  val deviceId: String,
  val nombre: String,
  val rol: String,
  val seccionActual: String,
  val enLinea: Boolean,
  val ultimaActividadMillis: Long,
) {
  val isAdminRole: Boolean
    get() = rol == PRESENCE_ROLE_ADMIN
}

fun resolvePresenceDisplayName(
  congregantName: String?,
  userEmail: String?,
): String {
  val cleanedChatName = congregantName?.trim().orEmpty()
  if (cleanedChatName.isNotBlank()) return cleanedChatName

  val cleanedEmail = userEmail?.trim().orEmpty()
  if (cleanedEmail.isNotBlank()) return cleanedEmail

  return PRESENCE_DEFAULT_NAME
}

fun filterActivePresence(
  items: List<OnlineUserPresence>,
  nowMillis: Long = System.currentTimeMillis(),
  maxAgeMillis: Long = PRESENCE_ACTIVE_WINDOW_MS,
): List<OnlineUserPresence> =
  items
    .asSequence()
    .filter { item ->
      if (!item.enLinea || item.ultimaActividadMillis <= 0L) return@filter false
      val ageMillis = nowMillis - item.ultimaActividadMillis
      ageMillis <= maxAgeMillis && ageMillis >= -PRESENCE_FUTURE_SKEW_MS
    }
    .sortedWith(
      compareByDescending<OnlineUserPresence> { it.ultimaActividadMillis }
        .thenBy { it.nombre.lowercase() }
    )
    .toList()

fun formatPresenceElapsed(
  lastActivityMillis: Long,
  nowMillis: Long = System.currentTimeMillis(),
): String {
  val diffSeconds = ((nowMillis - lastActivityMillis) / 1000L).coerceAtLeast(0L)
  return when {
    diffSeconds < 15L -> "Justo ahora"
    diffSeconds < 60L -> "Hace $diffSeconds s"
    else -> "Hace ${diffSeconds / 60L} min"
  }
}
