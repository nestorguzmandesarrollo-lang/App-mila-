package com.example.data

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.APP_MEMBERS_COLLECTION
import com.example.model.AppMemberUsageRecord
import com.example.model.OnlineUserPresence
import com.example.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.model.PRESENCE_COLLECTION
import com.example.model.PRESENCE_DEFAULT_NAME
import com.example.model.PRESENCE_ROLE_CONGREGANT
import com.example.model.PRESENCE_VISITOR_NAME
import com.example.model.filterActivePresence
import com.example.model.formatActiveDayKey
import com.example.model.resolveMemberDocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.util.Collections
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
    val REGISTERED_DOC_IDS = stringSetPreferencesKey("presence_registered_doc_ids_v2")
  }

  @Volatile
  private var cachedDeviceId: String? = null

  @Volatile
  private var lastOnlinePresenceDocId: String? = null

  private val verifiedMemberDocIds: MutableSet<String> =
    Collections.synchronizedSet(mutableSetOf())

  fun resolveDeviceModel(): String =
    Build.MODEL?.trim()?.takeIf { it.isNotBlank() } ?: "Android"

  fun resolveAppVersionName(): String =
    BuildConfig.VERSION_NAME.trim().takeIf { it.isNotBlank() } ?: "1.0"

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

  private fun resolveCurrentAuthDocIdSync(
    fallbackDeviceId: String,
    preferredUid: String? = null,
    preferredEmail: String? = null,
  ): String {
    val authUser = runCatching { ComunicadoRepository.resolveAuth(appContext)?.currentUser }.getOrNull()
    val uid = preferredUid?.trim()?.takeIf { it.isNotBlank() } ?: authUser?.uid
    val email = preferredEmail?.trim()?.takeIf { it.isNotBlank() } ?: authUser?.email
    return resolveMemberDocumentId(
      googleUid = uid,
      googleEmail = email,
      deviceId = fallbackDeviceId,
    )
  }

  fun observeOnlineUsers(): Flow<List<OnlineUserPresence>> = callbackFlow {
    val fallbackDeviceId = getOrCreateDeviceId()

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
            if (isFirestoreOfflineOrTransientError(error)) {
              return@addSnapshotListener
            }
            close(error)
            return@addSnapshotListener
          }
          val nowMillis = System.currentTimeMillis()
          val currentOwnDocId = resolveCurrentAuthDocIdSync(fallbackDeviceId)
          val rawItems =
            snapshot?.documents.orEmpty().mapNotNull { doc ->
              val enLinea = doc.getBoolean("enLinea") ?: false
              if (!enLinea) return@mapNotNull null

              val explicitMillis =
                (doc.get("ultimaActividadMillis") as? Number)?.toLong()?.takeIf { it > 0L }
              val serverMillis =
                doc
                  .getTimestamp(
                    "ultimaActividad",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
                  ?.toDate()
                  ?.time
                  ?.takeIf { it > 0L }
              val ultimaActividadMillis =
                explicitMillis ?: serverMillis ?: if (doc.id == currentOwnDocId) nowMillis else 0L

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

          val activeItems =
            filterActivePresence(
              items = rawItems,
              nowMillis = nowMillis,
              maxAgeMillis = PRESENCE_ACTIVE_WINDOW_MS,
              ownDeviceId = currentOwnDocId,
            )
          trySend(activeItems)
        }

    awaitClose { registration.remove() }
  }

  suspend fun writeOnlineHeartbeat(
    nombre: String,
    rol: String,
    seccionActual: String,
    googleUid: String? = null,
    googleEmail: String? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<Unit> {
    if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      return Result.success(Unit)
    }
    val firestore =
      ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firestore no disponible."))
    val deviceId = getOrCreateDeviceId()
    val presenceDocId =
      resolveCurrentAuthDocIdSync(
        fallbackDeviceId = deviceId,
        preferredUid = googleUid,
        preferredEmail = googleEmail,
      )

    // Si cambió de cuenta en el mismo teléfono, marca la presencia anterior fuera de línea sin borrar miembros_app
    val previousDocId = lastOnlinePresenceDocId
    if (!previousDocId.isNullOrBlank() && previousDocId != presenceDocId) {
      val offlinePayload =
        hashMapOf<String, Any>(
          "enLinea" to false,
          "ultimaActividadMillis" to nowMillis,
          "ultimaActividad" to FieldValue.serverTimestamp(),
        )
      runCatching {
        firestore
          .collection(PRESENCE_COLLECTION)
          .document(previousDocId)
          .set(offlinePayload, SetOptions.merge())
      }
    }
    lastOnlinePresenceDocId = presenceDocId

    val payload =
      hashMapOf<String, Any>(
        "deviceId" to deviceId,
        "nombre" to nombre.ifBlank { PRESENCE_DEFAULT_NAME },
        "rol" to rol.ifBlank { PRESENCE_ROLE_CONGREGANT },
        "seccionActual" to seccionActual.ifBlank { "Inicio" },
        "enLinea" to true,
        "ultimaActividadMillis" to nowMillis,
        "ultimaActividad" to FieldValue.serverTimestamp(),
      )

    return suspendCancellableCoroutine { cont ->
      firestore
        .collection(PRESENCE_COLLECTION)
        .document(presenceDocId)
        .set(payload, SetOptions.merge())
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
    val activeDocId = resolveCurrentAuthDocIdSync(fallbackDeviceId = deviceId)
    val docIdsToMark = linkedSetOf(activeDocId)
    lastOnlinePresenceDocId?.takeIf { it.isNotBlank() }?.let { docIdsToMark.add(it) }

    val payload =
      hashMapOf<String, Any>(
        "enLinea" to false,
        "ultimaActividadMillis" to System.currentTimeMillis(),
        "ultimaActividad" to FieldValue.serverTimestamp(),
      )

    var lastResult: Result<Unit> = Result.success(Unit)
    docIdsToMark.forEach { targetDocId ->
      lastResult =
        suspendCancellableCoroutine { cont ->
          firestore
            .collection(PRESENCE_COLLECTION)
            .document(targetDocId)
            .set(payload, SetOptions.merge())
            .addOnSuccessListener {
              if (cont.isActive) cont.resume(Result.success(Unit))
            }
            .addOnFailureListener { err ->
              if (cont.isActive) cont.resume(Result.failure(err))
            }
        }
    }
    return lastResult
  }

  suspend fun registerOrUpdateAppMember(
    googleUid: String?,
    googleDisplayName: String?,
    googleEmail: String?,
    googlePhotoUrl: String?,
    congregantName: String?,
    rol: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<Unit> {
    if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      return Result.success(Unit)
    }
    val firestore =
      ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firestore no disponible."))
    val deviceId = getOrCreateDeviceId()
    val authUser = runCatching { ComunicadoRepository.resolveAuth(appContext)?.currentUser }.getOrNull()

    val cleanUid =
      googleUid?.trim()?.takeIf { it.isNotBlank() }
        ?: authUser?.uid?.trim()?.takeIf { it.isNotBlank() }
    val cleanEmail =
      googleEmail?.trim()?.takeIf { it.isNotBlank() }
        ?: authUser?.email?.trim()?.takeIf { it.isNotBlank() }
        ?: ""
    val cleanDisplayName =
      googleDisplayName?.trim()?.takeIf { it.isNotBlank() }
        ?: authUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
    val cleanPhotoUrl =
      googlePhotoUrl?.trim()?.takeIf { it.isNotBlank() }
        ?: authUser?.photoUrl?.toString()?.trim()?.takeIf { it.isNotBlank() }
        ?: ""

    val isGoogleIdentified = cleanUid != null || cleanEmail.isNotBlank()
    val documentId =
      resolveMemberDocumentId(
        googleUid = cleanUid,
        googleEmail = cleanEmail,
        deviceId = deviceId,
      )

    val resolvedName =
      if (isGoogleIdentified) {
        cleanDisplayName
          ?: congregantName?.trim()?.takeIf { it.isNotBlank() }
          ?: cleanEmail.ifBlank { PRESENCE_DEFAULT_NAME }
      } else {
        PRESENCE_VISITOR_NAME
      }

    val docRef = firestore.collection(APP_MEMBERS_COLLECTION).document(documentId)

    val shouldIncludeFirstRegistration =
      if (documentId in verifiedMemberDocIds) {
        false
      } else {
        val remoteHasFechaRegistro =
          suspendCancellableCoroutine<Boolean?> { cont ->
            docRef
              .get()
              .addOnSuccessListener { snap ->
                val hasTimestamp = snap.exists() && snap.get("fechaRegistro") != null
                if (cont.isActive) cont.resume(hasTimestamp)
              }
              .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
              }
          }
        when (remoteHasFechaRegistro) {
          true -> {
            verifiedMemberDocIds.add(documentId)
            markLocalDocRegistered(documentId)
            false
          }
          false -> true
          null -> !isLocallyMarkedRegistered(documentId)
        }
      }

    val payload =
      hashMapOf<String, Any>(
        "deviceId" to deviceId,
        "nombre" to resolvedName,
        "correo" to cleanEmail,
        "fotoUrl" to cleanPhotoUrl,
        "identificadoGoogle" to isGoogleIdentified,
        "rol" to rol.ifBlank { PRESENCE_ROLE_CONGREGANT },
        "ultimaConexionMillis" to nowMillis,
        "diaActivo" to formatActiveDayKey(nowMillis),
        "modeloDispositivo" to resolveDeviceModel(),
        "versionApp" to resolveAppVersionName(),
      )
    if (shouldIncludeFirstRegistration) {
      payload["fechaRegistro"] = FieldValue.serverTimestamp()
      payload["fechaRegistroMillis"] = nowMillis
    }

    val writeResult =
      suspendCancellableCoroutine { cont ->
        docRef
          .set(payload, SetOptions.merge())
          .addOnSuccessListener {
            verifiedMemberDocIds.add(documentId)
            if (cont.isActive) cont.resume(Result.success(Unit))
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resume(Result.failure(err))
          }
      }

    if (writeResult.isSuccess) {
      if (shouldIncludeFirstRegistration) {
        markLocalDocRegistered(documentId)
      }
      if (isGoogleIdentified && documentId != deviceId) {
        runCatching {
          firestore.collection(APP_MEMBERS_COLLECTION).document(deviceId).delete()
        }
      }
    }

    return writeResult
  }

  fun observeRegisteredAppMembers(): Flow<List<AppMemberUsageRecord>> = callbackFlow {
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
        .collection(APP_MEMBERS_COLLECTION)
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            if (isFirestoreOfflineOrTransientError(error)) {
              return@addSnapshotListener
            }
            close(error)
            return@addSnapshotListener
          }

          val members =
            snapshot?.documents.orEmpty().map { doc ->
              val fechaRegistroMillis =
                doc
                  .getTimestamp(
                    "fechaRegistro",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
                  ?.toDate()
                  ?.time
                  ?: (doc.get("fechaRegistroMillis") as? Number)?.toLong()
                  ?: 0L
              val ultimaConexionMillis =
                (doc.get("ultimaConexionMillis") as? Number)?.toLong()?.takeIf { it > 0L }
                  ?: fechaRegistroMillis
              val correo = doc.getString("correo")?.trim().orEmpty()
              val identificadoGoogle =
                doc.getBoolean("identificadoGoogle") ?: correo.isNotBlank()
              val defaultName =
                if (identificadoGoogle) PRESENCE_DEFAULT_NAME else PRESENCE_VISITOR_NAME
              AppMemberUsageRecord(
                documentId = doc.id,
                deviceId =
                  doc.getString("deviceId")?.trim()?.takeIf { it.isNotBlank() } ?: doc.id,
                nombre =
                  doc.getString("nombre")?.trim()?.takeIf { it.isNotBlank() } ?: defaultName,
                correo = correo,
                fotoUrl = doc.getString("fotoUrl")?.trim().orEmpty(),
                identificadoGoogle = identificadoGoogle,
                rol =
                  doc.getString("rol")?.trim()?.takeIf { it.isNotBlank() }
                    ?: PRESENCE_ROLE_CONGREGANT,
                fechaRegistroMillis = fechaRegistroMillis,
                ultimaConexionMillis = ultimaConexionMillis,
                diaActivo = doc.getString("diaActivo")?.trim().orEmpty(),
                modeloDispositivo =
                  doc.getString("modeloDispositivo")?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Android",
                versionApp =
                  doc.getString("versionApp")?.trim()?.takeIf { it.isNotBlank() }
                    ?: "1.0",
              )
            }
          trySend(members)
        }

    awaitClose { registration.remove() }
  }

  private suspend fun isLocallyMarkedRegistered(docId: String): Boolean =
    runCatching {
      appContext.presenceDeviceDataStore.data.first()[Keys.REGISTERED_DOC_IDS]?.contains(docId)
        ?: false
    }.getOrDefault(false)

  private suspend fun markLocalDocRegistered(docId: String) {
    runCatching {
      appContext.presenceDeviceDataStore.edit { prefs ->
        val updated = (prefs[Keys.REGISTERED_DOC_IDS] ?: emptySet()) + docId
        prefs[Keys.REGISTERED_DOC_IDS] = updated
      }
    }
  }
}
