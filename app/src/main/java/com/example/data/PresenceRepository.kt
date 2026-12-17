package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OnlineUserPresence
import com.example.model.PRESENCE_COLLECTION
import com.example.model.PRESENCE_DEFAULT_NAME
import com.example.model.PRESENCE_ROLE_CONGREGANT
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine

private val Context.presenceDeviceDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "presence_device_store")

class PresenceRepository(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val DEVICE_ID = stringPreferencesKey("presence_device_id")
  }

  @Volatile
  private var cachedDeviceId: String? = null

  suspend fun getOrCreateDeviceId(): String {
    cachedDeviceId?.takeIf { it.isNotBlank() }?.let { return it }

    val existing =
      runCatching { appContext.presenceDeviceDataStore.data.first()[Keys.DEVICE_ID] }
        .getOrNull()
        ?.trim()
        .orEmpty()
    if (existing.isNotBlank()) {
      cachedDeviceId = existing
      return existing
    }

    val generated = "dev_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    runCatching {
      appContext.presenceDeviceDataStore.edit { prefs ->
        val stored = prefs[Keys.DEVICE_ID]?.trim().orEmpty()
        if (stored.isBlank()) {
          prefs[Keys.DEVICE_ID] = generated
        }
      }
    }
    val persisted =
      runCatching { appContext.presenceDeviceDataStore.data.first()[Keys.DEVICE_ID] }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: generated
    cachedDeviceId = persisted
    return persisted
  }

  fun observeOnlineUsers(): Flow<List<OnlineUserPresence>> = callbackFlow {
    if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      trySend(emptyList())
      awaitClose {}
      return@callbackFlow
    }

    val firestore = ComunicadoRepository.resolveFirestore(appContext)
    if (firestore == null) {
      trySend(emptyList())
      awaitClose {}
      return@callbackFlow
    }

    val registration =
      firestore
        .collection(PRESENCE_COLLECTION)
        .whereEqualTo("enLinea", true)
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            close(error)
            return@addSnapshotListener
          }
          val items =
            snapshot?.documents.orEmpty().mapNotNull { doc ->
              val enLinea = doc.getBoolean("enLinea") ?: false
              if (!enLinea) return@mapNotNull null
              val ultimaActividadMillis =
                doc
                  .getTimestamp(
                    "ultimaActividad",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
                  ?.toDate()
                  ?.time ?: 0L
              OnlineUserPresence(
                deviceId = doc.id,
                nombre =
                  doc.getString("nombre")?.trim()?.takeIf { it.isNotBlank() }
                    ?: PRESENCE_DEFAULT_NAME,
                rol =
                  doc.getString("rol")?.trim()?.takeIf { it.isNotBlank() }
                    ?: PRESENCE_ROLE_CONGREGANT,
                seccionActual =
                  doc.getString("seccionActual")?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Inicio",
                enLinea = true,
                ultimaActividadMillis = ultimaActividadMillis,
              )
            }
          trySend(items)
        }

    awaitClose { registration.remove() }
  }

  suspend fun writeOnlineHeartbeat(
    nombre: String,
    rol: String,
    seccionActual: String,
  ): Result<Unit> {
    if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      return Result.success(Unit)
    }
    val firestore =
      ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firestore no disponible."))
    val deviceId = getOrCreateDeviceId()

    val payload =
      hashMapOf<String, Any>(
        "nombre" to nombre.ifBlank { PRESENCE_DEFAULT_NAME },
        "rol" to rol.ifBlank { PRESENCE_ROLE_CONGREGANT },
        "seccionActual" to seccionActual.ifBlank { "Inicio" },
        "enLinea" to true,
        "ultimaActividad" to FieldValue.serverTimestamp(),
      )

    return suspendCancellableCoroutine { cont ->
      firestore
        .collection(PRESENCE_COLLECTION)
        .document(deviceId)
        .set(payload)
        .addOnSuccessListener {
          if (cont.isActive) cont.resume(Result.success(Unit))
        }
        .addOnFailureListener { err ->
          if (cont.isActive) cont.resume(Result.failure(err))
        }
    }
  }

  suspend fun markOffline(): Result<Unit> {
    if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      return Result.success(Unit)
    }
    val firestore =
      ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firestore no disponible."))
    val deviceId = cachedDeviceId?.takeIf { it.isNotBlank() } ?: getOrCreateDeviceId()

    val payload =
      hashMapOf<String, Any>(
        "enLinea" to false,
        "ultimaActividad" to FieldValue.serverTimestamp(),
      )

    return suspendCancellableCoroutine { cont ->
      firestore
        .collection(PRESENCE_COLLECTION)
        .document(deviceId)
        .set(payload, SetOptions.merge())
        .addOnSuccessListener {
          if (cont.isActive) cont.resume(Result.success(Unit))
        }
        .addOnFailureListener { err ->
          if (cont.isActive) cont.resume(Result.failure(err))
        }
    }
  }
}
