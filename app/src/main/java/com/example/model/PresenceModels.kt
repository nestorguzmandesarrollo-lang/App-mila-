package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val PRESENCE_COLLECTION = "presencia"
const val APP_MEMBERS_COLLECTION = "miembros_app"
const val PRESENCE_HEARTBEAT_INTERVAL_MS = 25_000L
const val PRESENCE_ACTIVE_WINDOW_MS = 300_000L
const val PRESENCE_FUTURE_SKEW_MS = 60_000L
const val PRESENCE_DEFAULT_NAME = "Miembro de Lazos de amor"
const val PRESENCE_VISITOR_NAME = "Visitante / Sin vincular"
const val PRESENCE_ROLE_ADMIN = "Pastor / Admin"
const val PRESENCE_ROLE_CONGREGANT = "Congregante"

@Keep
@IgnoreExtraProperties
data class PresenceFirestoreDto(
  val nombre: String = PRESENCE_DEFAULT_NAME,
  val rol: String = PRESENCE_ROLE_CONGREGANT,
  val seccionActual: String = "Inicio",
  val enLinea: Boolean = false,
  val ultimaActividadMillis: Long = 0L,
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

data class AppMemberUsageRecord(
  val documentId: String,
  val deviceId: String,
  val nombre: String,
  val correo: String = "",
  val fotoUrl: String = "",
  val identificadoGoogle: Boolean = false,
  val rol: String = PRESENCE_ROLE_CONGREGANT,
  val fechaRegistroMillis: Long = 0L,
  val ultimaConexionMillis: Long = 0L,
  val diaActivo: String = "",
  val modeloDispositivo: String = "Android",
  val versionApp: String = "1.0",
) {
  val isAdminRole: Boolean
    get() = rol == PRESENCE_ROLE_ADMIN

  val isVerifiedGoogleMember: Boolean
    get() = identificadoGoogle || correo.isNotBlank()
}

data class CongregationUsageStats(
  val onlineNowCount: Int = 1,
  val activeTodayCount: Int = 1,
  val totalMembersCount: Int = 1,
  val verifiedGoogleMembers: List<AppMemberUsageRecord> = emptyList(),
  val visitorMembers: List<AppMemberUsageRecord> = emptyList(),
) {
  val recentMembers: List<AppMemberUsageRecord>
    get() =
      (verifiedGoogleMembers + visitorMembers).sortedWith(
        compareByDescending<AppMemberUsageRecord> { it.ultimaConexionMillis }
          .thenBy { it.nombre.lowercase() }
      )
}

fun resolvePresenceDisplayName(
  congregantName: String?,
  userEmail: String?,
  googleDisplayName: String? = null,
): String {
  val cleanedChatName = congregantName?.trim().orEmpty()
  if (cleanedChatName.isNotBlank()) return cleanedChatName

  val cleanedGoogleName = googleDisplayName?.trim().orEmpty()
  if (cleanedGoogleName.isNotBlank()) return cleanedGoogleName

  val cleanedEmail = userEmail?.trim().orEmpty()
  if (cleanedEmail.isNotBlank()) return cleanedEmail

  return PRESENCE_DEFAULT_NAME
}

fun resolveMemberDocumentId(
  googleUid: String?,
  googleEmail: String?,
  deviceId: String,
): String {
  val cleanUid = googleUid?.trim()?.takeIf { it.isNotBlank() }
  if (cleanUid != null) return cleanUid

  val normalizedEmail =
    googleEmail
      ?.trim()
      ?.lowercase()
      ?.replace(Regex("[^a-z0-9_\\-]"), "_")
      ?.trim('_')
      ?.takeIf { it.isNotBlank() }
  if (normalizedEmail != null) return normalizedEmail

  return deviceId.trim()
}

fun formatActiveDayKey(nowMillis: Long = System.currentTimeMillis()): String {
  val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  return formatter.format(Date(nowMillis))
}

fun filterActivePresence(
  items: List<OnlineUserPresence>,
  nowMillis: Long = System.currentTimeMillis(),
  maxAgeMillis: Long = PRESENCE_ACTIVE_WINDOW_MS,
  ownDeviceId: String? = null,
  ownFallbackPresence: OnlineUserPresence? = null,
): List<OnlineUserPresence> {
  val normalizedOwnId = ownDeviceId?.trim()?.takeIf { it.isNotBlank() }
  val byDevice = LinkedHashMap<String, OnlineUserPresence>()

  items.forEach { item ->
    if (!item.enLinea) return@forEach
    val isOwnDevice = normalizedOwnId != null && item.deviceId == normalizedOwnId
    if (!isOwnDevice) {
      if (item.ultimaActividadMillis <= 0L) return@forEach
      val ageMillis = nowMillis - item.ultimaActividadMillis
      if (ageMillis > maxAgeMillis || ageMillis < -PRESENCE_FUTURE_SKEW_MS) return@forEach
    }
    val existing = byDevice[item.deviceId]
    if (existing == null || item.ultimaActividadMillis >= existing.ultimaActividadMillis) {
      byDevice[item.deviceId] =
        if (isOwnDevice && item.ultimaActividadMillis <= 0L) {
          item.copy(ultimaActividadMillis = nowMillis)
        } else {
          item
        }
    }
  }

  if (ownFallbackPresence != null && ownFallbackPresence.enLinea && ownFallbackPresence.deviceId.isNotBlank()) {
    if (!byDevice.containsKey(ownFallbackPresence.deviceId)) {
      byDevice[ownFallbackPresence.deviceId] = ownFallbackPresence
    }
  }

  return byDevice.values.sortedWith(
    compareByDescending<OnlineUserPresence> { it.ultimaActividadMillis }
      .thenBy { it.nombre.lowercase() }
  )
}

fun computeCongregationUsageStats(
  onlineUsers: List<OnlineUserPresence>,
  registeredMembers: List<AppMemberUsageRecord>,
  todayKey: String = formatActiveDayKey(),
  ownMemberFallback: AppMemberUsageRecord? = null,
): CongregationUsageStats {
  val byDocument = LinkedHashMap<String, AppMemberUsageRecord>()
  registeredMembers.forEach { member ->
    val key = member.documentId.ifBlank { member.deviceId }
    if (key.isBlank()) return@forEach
    val existing = byDocument[key]
    if (existing == null || member.ultimaConexionMillis >= existing.ultimaConexionMillis) {
      byDocument[key] = member
    }
  }

  if (ownMemberFallback != null) {
    val fallbackKey = ownMemberFallback.documentId.ifBlank { ownMemberFallback.deviceId }
    if (fallbackKey.isNotBlank()) {
      val existing = byDocument[fallbackKey]
      if (existing == null) {
        byDocument[fallbackKey] = ownMemberFallback
      } else if (ownMemberFallback.ultimaConexionMillis > existing.ultimaConexionMillis) {
        byDocument[fallbackKey] =
          existing.copy(
            deviceId = ownMemberFallback.deviceId.ifBlank { existing.deviceId },
            nombre = ownMemberFallback.nombre,
            correo = ownMemberFallback.correo.ifBlank { existing.correo },
            fotoUrl = ownMemberFallback.fotoUrl.ifBlank { existing.fotoUrl },
            identificadoGoogle = ownMemberFallback.identificadoGoogle || existing.identificadoGoogle,
            rol = ownMemberFallback.rol,
            ultimaConexionMillis = ownMemberFallback.ultimaConexionMillis,
            diaActivo = ownMemberFallback.diaActivo,
            modeloDispositivo = ownMemberFallback.modeloDispositivo,
            versionApp = ownMemberFallback.versionApp,
          )
      }
    }
  }

  val allDeduped = byDocument.values.toList()
  val verifiedDeviceIds =
    allDeduped
      .asSequence()
      .filter { it.isVerifiedGoogleMember && it.deviceId.isNotBlank() }
      .map { it.deviceId }
      .toSet()

  val verifiedMembers =
    allDeduped
      .filter { it.isVerifiedGoogleMember }
      .sortedWith(
        compareByDescending<AppMemberUsageRecord> { it.ultimaConexionMillis }
          .thenBy { it.nombre.lowercase() }
      )

  val visitorMembers =
    allDeduped
      .filter { member ->
        !member.isVerifiedGoogleMember &&
          member.deviceId !in verifiedDeviceIds &&
          member.documentId !in verifiedDeviceIds
      }
      .sortedWith(
        compareByDescending<AppMemberUsageRecord> { it.ultimaConexionMillis }
          .thenBy { it.nombre.lowercase() }
      )

  val combined = verifiedMembers + visitorMembers
  val onlineCount = onlineUsers.size.coerceAtLeast(1)
  val activeTodayCount = combined.count { it.diaActivo == todayKey }.coerceAtLeast(1)
  val totalMembersCount = combined.size.coerceAtLeast(1)

  return CongregationUsageStats(
    onlineNowCount = onlineCount,
    activeTodayCount = activeTodayCount,
    totalMembersCount = totalMembersCount,
    verifiedGoogleMembers = verifiedMembers,
    visitorMembers = visitorMembers,
  )
}

fun formatPresenceElapsed(
  lastActivityMillis: Long,
  nowMillis: Long = System.currentTimeMillis(),
): String {
  if (lastActivityMillis <= 0L) return "Reciente"
  val diffSeconds = ((nowMillis - lastActivityMillis) / 1000L).coerceAtLeast(0L)
  return when {
    diffSeconds < 15L -> "Justo ahora"
    diffSeconds < 60L -> "Hace $diffSeconds s"
    diffSeconds < 3600L -> "Hace ${diffSeconds / 60L} min"
    diffSeconds < 86_400L -> "Hace ${diffSeconds / 3600L} h"
    else -> {
      val formatter = SimpleDateFormat("dd MMM yyyy", Locale("es", "MX"))
      formatter.format(Date(lastActivityMillis))
    }
  }
}
