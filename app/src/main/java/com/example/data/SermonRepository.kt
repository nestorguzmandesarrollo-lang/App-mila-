package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AdminConfigData
import com.example.model.AdminConfigFirestoreDto
import com.example.model.AdminSessionState
import com.example.model.OfrendasConfig
import com.example.model.PrayerRequestFirestoreDto
import com.example.model.PrayerRequestItem
import com.example.model.SermonFirestoreDto
import com.example.model.SermonItem
import com.example.model.buildEmbeddedVideoInfo
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

private val Context.sermonesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "sermones_cache_store")

class SermonRepository(
  context: Context,
  private val db: FirebaseFirestore?,
  private val auth: FirebaseAuth?,
) {
  constructor(context: Context) : this(
    context = context.applicationContext,
    db = ComunicadoRepository.resolveFirestore(context.applicationContext),
    auth = ComunicadoRepository.resolveAuth(context.applicationContext),
  )

  private val appContext = context.applicationContext
  private val keySermonsCache = stringPreferencesKey("sermones_cached_json")
  private val keyOfrendasJson = stringPreferencesKey("ofrendas_config_json")
  private val keyAdminActive = booleanPreferencesKey("admin_session_active")
  private val keyAdminEmail = stringPreferencesKey("admin_session_email")
  private val keyAdminMethod = stringPreferencesKey("admin_session_method")
  private val keyCachedMasterPin = stringPreferencesKey("admin_cached_pin_6d")
  private val keyNotifiedSermonIds = stringSetPreferencesKey("notified_sermon_ids")
  private val keySermonsBaselineSeeded = booleanPreferencesKey("sermons_notif_baseline_seeded")
  private val keyNotifiedPrayerIds = stringSetPreferencesKey("notified_prayer_ids")
  private val keyPrayersBaselineSeeded = booleanPreferencesKey("prayers_notif_baseline_seeded")

  fun observeLocalSermons(): Flow<List<SermonItem>> =
    appContext.sermonesDataStore.data.map { prefs ->
      prefs[keySermonsCache]?.let(::decodeSermons) ?: emptyList()
    }

  fun observeOfrendasConfig(): Flow<OfrendasConfig> =
    appContext.sermonesDataStore.data.map { prefs ->
      prefs[keyOfrendasJson]?.let(::decodeOfrendasConfig) ?: OfrendasConfig()
    }

  fun observeAdminSession(): Flow<AdminSessionState> =
    appContext.sermonesDataStore.data.map { prefs ->
      AdminSessionState(
        isAdminAuthenticated = prefs[keyAdminActive] ?: false,
        adminEmail = prefs[keyAdminEmail],
        authMethod = prefs[keyAdminMethod].orEmpty(),
      )
    }

  suspend fun saveAdminSession(
    isActive: Boolean,
    adminEmail: String?,
    authMethod: String,
  ) {
    appContext.sermonesDataStore.edit { prefs ->
      prefs[keyAdminActive] = isActive
      if (adminEmail != null) {
        prefs[keyAdminEmail] = adminEmail
      } else {
        prefs.remove(keyAdminEmail)
      }
      prefs[keyAdminMethod] = authMethod
    }
  }

  suspend fun clearAdminSession() {
    appContext.sermonesDataStore.edit { prefs ->
      prefs[keyAdminActive] = false
      prefs.remove(keyAdminEmail)
      prefs.remove(keyAdminMethod)
    }
  }

  suspend fun saveOfrendasConfig(config: OfrendasConfig) {
    appContext.sermonesDataStore.edit { prefs ->
      prefs[keyOfrendasJson] = encodeOfrendasConfig(config)
    }
  }

  /**
   * Valida si un PIN maestro de 6 dígitos coincide con configuracion/admin en Firestore
   * (o respaldo local si aún no se ha configurado la nube o está sin conexión).
   */
  suspend fun verifyAdminMasterPin(pinInput: String): Result<AdminSessionState> {
    val cleanPin = pinInput.trim()
    if (!cleanPin.matches(Regex("^[0-9]{6}$"))) {
      return Result.failure(
        IllegalArgumentException("Ingresa un PIN maestro válido de 6 dígitos.")
      )
    }

    val expectedPin = resolveCurrentMasterPin()
    return if (cleanPin == expectedPin) {
      val currentEmail = auth?.currentUser?.email
      val session =
        AdminSessionState(
          isAdminAuthenticated = true,
          adminEmail = currentEmail,
          authMethod = "PIN maestro",
        )
      saveAdminSession(
        isActive = true,
        adminEmail = currentEmail,
        authMethod = "PIN maestro",
      )
      Result.success(session)
    } else {
      Result.failure(IllegalArgumentException("PIN maestro incorrecto. Verifica e intenta de nuevo."))
    }
  }

  private suspend fun resolveCurrentMasterPin(): String {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val currentUid = firebaseAuth?.currentUser?.uid
    if (firestore != null && !currentUid.isNullOrBlank()) {
      val cloudPin =
        runCatching {
          val doc = firestore.collection(COLLECTION_CONFIGURACION).document(DOC_ADMIN_CONFIG).get().await()
          doc.getString("pinMaestro")?.takeIf { it.matches(Regex("^[0-9]{6}$")) }
        }.getOrNull()
      if (!cloudPin.isNullOrBlank()) {
        appContext.sermonesDataStore.edit { it[keyCachedMasterPin] = cloudPin }
        return cloudPin
      }
    }
    val cachedPin = appContext.sermonesDataStore.data.first()[keyCachedMasterPin]
    return cachedPin?.takeIf { it.matches(Regex("^[0-9]{6}$")) }
      ?: AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS
  }

  /**
   * Verifica si la cuenta de Google autenticada está autorizada en:
   * 1) lista de administradores iniciales verificados,
   * 2) colección admins/{uid}, o
   * 3) configuracion/admin -> correosAutorizados.
   */
  suspend fun verifyCurrentGoogleUserAsAdmin(): Result<AdminSessionState> {
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val user =
      firebaseAuth?.currentUser
        ?: return Result.failure(IllegalStateException("Primero inicia sesión con Google."))
    val email =
      user.email?.trim()?.lowercase(Locale.ROOT)
        ?: return Result.failure(IllegalStateException("Tu cuenta Google no tiene correo visible."))

    if (email in AdminConfigFirestoreDto.DEFAULT_ADMIN_EMAILS.map { it.lowercase(Locale.ROOT) }) {
      val session =
        AdminSessionState(
          isAdminAuthenticated = true,
          adminEmail = user.email,
          authMethod = "Correo Autorizado",
        )
      saveAdminSession(true, user.email, "Correo Autorizado")
      return Result.success(session)
    }

    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    if (firestore != null) {
      val inAdminsCollection =
        runCatching {
          firestore.collection(COLLECTION_ADMINS).document(user.uid).get().await().exists()
        }.getOrDefault(false)
      if (inAdminsCollection) {
        val session =
          AdminSessionState(
            isAdminAuthenticated = true,
            adminEmail = user.email,
            authMethod = "Correo Autorizado",
          )
        saveAdminSession(true, user.email, "Correo Autorizado")
        return Result.success(session)
      }

      val inConfigEmails =
        runCatching {
          val configDoc =
            firestore.collection(COLLECTION_CONFIGURACION).document(DOC_ADMIN_CONFIG).get().await()
          val dto = configDoc.toObject(AdminConfigFirestoreDto::class.java)
          dto?.correosAutorizados?.any { it.trim().equals(email, ignoreCase = true) } == true
        }.getOrDefault(false)
      if (inConfigEmails) {
        val session =
          AdminSessionState(
            isAdminAuthenticated = true,
            adminEmail = user.email,
            authMethod = "Correo Autorizado",
          )
        saveAdminSession(true, user.email, "Correo Autorizado")
        return Result.success(session)
      }
    }

    return Result.failure(
      IllegalAccessException(
        "El correo ${user.email} no está en la lista de administradores autorizados."
      )
    )
  }

  suspend fun fetchAdminConfig(): AdminConfigData {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val currentUid = firebaseAuth?.currentUser?.uid
    if (firestore != null && !currentUid.isNullOrBlank()) {
      val cloud =
        runCatching {
          val snap = firestore.collection(COLLECTION_CONFIGURACION).document(DOC_ADMIN_CONFIG).get().await()
          val dto = snap.toObject(AdminConfigFirestoreDto::class.java)
          if (dto != null) {
            AdminConfigData(
              pinMaestro =
                dto.pinMaestro.takeIf { it.matches(Regex("^[0-9]{6}$")) }
                  ?: AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS,
              correosAutorizados =
                dto.correosAutorizados.ifEmpty { AdminConfigFirestoreDto.DEFAULT_ADMIN_EMAILS },
            )
          } else null
        }.getOrNull()
      if (cloud != null) return cloud
    }
    return AdminConfigData()
  }

  suspend fun saveAdminConfig(pinMaestro: String, correosAutorizados: List<String>): Result<Unit> {
    val cleanPin = pinMaestro.trim()
    val cleanEmails =
      correosAutorizados
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() && "@" in it }
        .distinct()
        .take(20)
    return try {
      require(cleanPin.matches(Regex("^[0-9]{6}$"))) {
        "El PIN maestro debe tener exactamente 6 dígitos numéricos."
      }
      appContext.sermonesDataStore.edit { it[keyCachedMasterPin] = cleanPin }
      val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid = firebaseAuth?.currentUser?.uid
      if (firestore != null && !uid.isNullOrBlank()) {
        firestore
          .collection(COLLECTION_CONFIGURACION)
          .document(DOC_ADMIN_CONFIG)
          .set(
            mapOf(
              "pinMaestro" to cleanPin,
              "correosAutorizados" to cleanEmails,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_CONFIGURACION/$DOC_ADMIN_CONFIG")
      Result.failure(e)
    }
  }

  /**
   * Escucha en tiempo real la colección "predicas" mediante addSnapshotListener.
   */
  fun observeCloudSermons(): Flow<List<SermonItem>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      close()
      return@callbackFlow
    }

    val query =
      firestore
        .collection(COLLECTION_PREDICAS)
        .whereIn("es_en_vivo", listOf(true, false))

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_PREDICAS)
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull { doc -> mapDocumentToSermon(doc) }
            ?.sortedByDescending { it.fechaMillis }
            .orEmpty()

        launch { saveLocalSermons(items) }
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  suspend fun fetchCloudSermonsOnce(): Result<List<SermonItem>> {
    val firestore =
      db ?: ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firebase no está disponible."))
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (uid.isNullOrBlank()) {
      return Result.failure(IllegalStateException("Sesión no autenticada para leer prédicas."))
    }

    return try {
      runCatching { firestore.enableNetwork() }
      val snapshot =
        firestore
          .collection(COLLECTION_PREDICAS)
          .whereIn("es_en_vivo", listOf(true, false))
          .get()
          .await()

      val items =
        snapshot.documents
          .mapNotNull { doc -> mapDocumentToSermon(doc) }
          .sortedByDescending { it.fechaMillis }

      saveLocalSermons(items)
      Result.success(items)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isFirestoreOfflineOrTransientError(e)) {
        handleFirestoreError(e, OperationType.LIST, COLLECTION_PREDICAS)
      }
      Result.failure(e)
    }
  }

  suspend fun claimUnnotifiedSermons(
    items: List<SermonItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<SermonItem> {
    val newlyDetected = mutableListOf<SermonItem>()
    appContext.sermonesDataStore.edit { prefs ->
      val hasBaseline = prefs[keySermonsBaselineSeeded] ?: false
      val alreadyNotified = prefs[keyNotifiedSermonIds].orEmpty()
      val updatedSet = alreadyNotified.toMutableSet()

      if (!hasBaseline) {
        prefs[keySermonsBaselineSeeded] = true
        if (items.isNotEmpty()) {
          val sorted = items.sortedByDescending { it.fechaMillis }
          val newest = sorted.first()
          val oneDayMs = TimeUnit.DAYS.toMillis(1)
          if (newest.id.isNotBlank() &&
            newest.id !in alreadyNotified &&
            newest.fechaMillis >= nowMillis - oneDayMs
          ) {
            newlyDetected.add(newest)
          }
          sorted.forEach { if (it.id.isNotBlank()) updatedSet.add(it.id) }
          prefs[keyNotifiedSermonIds] = updatedSet.toList().takeLast(200).toSet()
        }
      } else {
        items.forEach { item ->
          if (item.id.isNotBlank() && item.id !in alreadyNotified) {
            newlyDetected.add(item)
            updatedSet.add(item.id)
          }
        }
        if (newlyDetected.isNotEmpty()) {
          prefs[keyNotifiedSermonIds] = updatedSet.toList().takeLast(200).toSet()
        }
      }
    }
    return newlyDetected
  }

  suspend fun claimUnnotifiedPrayerRequests(
    items: List<PrayerRequestItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<PrayerRequestItem> {
    val newlyDetected = mutableListOf<PrayerRequestItem>()
    appContext.sermonesDataStore.edit { prefs ->
      val hasBaseline = prefs[keyPrayersBaselineSeeded] ?: false
      val alreadyNotified = prefs[keyNotifiedPrayerIds].orEmpty()
      val updatedSet = alreadyNotified.toMutableSet()

      if (!hasBaseline) {
        prefs[keyPrayersBaselineSeeded] = true
        if (items.isNotEmpty()) {
          val sorted = items.sortedByDescending { it.createdAtMillis }
          val newest = sorted.first()
          val oneHourMs = TimeUnit.HOURS.toMillis(1)
          if (newest.id.isNotBlank() &&
            newest.id !in alreadyNotified &&
            newest.createdAtMillis >= nowMillis - oneHourMs
          ) {
            newlyDetected.add(newest)
          }
          sorted.forEach { if (it.id.isNotBlank()) updatedSet.add(it.id) }
          prefs[keyNotifiedPrayerIds] = updatedSet.toList().takeLast(200).toSet()
        }
      } else {
        items.forEach { item ->
          if (item.id.isNotBlank() && item.id !in alreadyNotified) {
            newlyDetected.add(item)
            updatedSet.add(item.id)
          }
        }
        if (newlyDetected.isNotEmpty()) {
          prefs[keyNotifiedPrayerIds] = updatedSet.toList().takeLast(200).toSet()
        }
      }
    }
    return newlyDetected
  }

  /**
   * Escucha en tiempo real todas las peticiones de oración enviadas por los congregantes
   * para el Panel Pastoral.
   */
  fun observeAllPrayerRequests(): Flow<List<PrayerRequestItem>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      close()
      return@callbackFlow
    }

    val query = firestore.collection(COLLECTION_PETICIONES)
    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_PETICIONES)
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull { doc -> mapDocumentToPrayerRequest(doc) }
            ?.sortedByDescending { it.createdAtMillis }
            .orEmpty()
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  suspend fun createSermon(
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
    esEnVivo: Boolean,
  ): Result<SermonItem> {
    val cleanTitle = titulo.trim()
    val cleanPreacher = predicador.trim()
    val cleanSeries = serie.trim()
    val cleanNotes = notas.trim()
    val embedInfo = buildEmbeddedVideoInfo(urlOriginal)
    val sermonId = "predica_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    val docPath = "$COLLECTION_PREDICAS/$sermonId"

    return try {
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_TITLE_LENGTH) {
        "El título debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
      }
      require(cleanPreacher.isNotEmpty() && cleanPreacher.length <= MAX_PREACHER_LENGTH) {
        "El nombre del predicador debe tener entre 1 y $MAX_PREACHER_LENGTH caracteres."
      }
      require(cleanSeries.length <= MAX_SERIES_LENGTH) {
        "La serie no puede exceder $MAX_SERIES_LENGTH caracteres."
      }
      require(embedInfo.isValid && embedInfo.urlOriginal.length <= MAX_URL_LENGTH) {
        "Ingresa una URL válida de YouTube o Facebook Live."
      }
      require(cleanNotes.length <= MAX_NOTES_LENGTH) {
        "Las notas no pueden exceder $MAX_NOTES_LENGTH caracteres."
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid =
        firebaseAuth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google autorizada arriba para publicar en la nube.")

      val payload =
        mapOf(
          "titulo" to cleanTitle,
          "predicador" to cleanPreacher,
          "serie" to cleanSeries,
          "fecha" to FieldValue.serverTimestamp(),
          "plataforma" to embedInfo.plataforma,
          "url_original" to embedInfo.urlOriginal,
          "url_embed" to embedInfo.urlEmbed,
          "es_en_vivo" to esEnVivo,
          "notas" to cleanNotes,
          "authorId" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      runCatching { firestore.enableNetwork() }
      val task = firestore.collection(COLLECTION_PREDICAS).document(sermonId).set(payload)
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.WRITE, docPath)
        }
      }
      withTimeoutOrNull(3000L) { task.await() }

      Result.success(
        SermonItem(
          id = sermonId,
          titulo = cleanTitle,
          predicador = cleanPreacher,
          serie = cleanSeries,
          fechaMillis = System.currentTimeMillis(),
          plataforma = embedInfo.plataforma,
          urlOriginal = embedInfo.urlOriginal,
          urlEmbed = embedInfo.urlEmbed,
          esEnVivo = esEnVivo,
          notas = cleanNotes,
          authorId = uid,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(
          SermonItem(
            id = sermonId,
            titulo = cleanTitle,
            predicador = cleanPreacher,
            serie = cleanSeries,
            fechaMillis = System.currentTimeMillis(),
            plataforma = embedInfo.plataforma,
            urlOriginal = embedInfo.urlOriginal,
            urlEmbed = embedInfo.urlEmbed,
            esEnVivo = esEnVivo,
            notas = cleanNotes,
            authorId = auth?.currentUser?.uid.orEmpty(),
          )
        )
      } else {
        handleFirestoreError(e, OperationType.WRITE, docPath)
        Result.failure(e)
      }
    }
  }

  suspend fun toggleLiveStatus(sermonId: String, esEnVivo: Boolean): Result<Unit> {
    val docPath = "$COLLECTION_PREDICAS/$sermonId"
    return try {
      require(sermonId.isNotBlank()) { "ID de prédica inválido." }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google para cambiar el estado En Vivo.")

      runCatching { firestore.enableNetwork() }
      val task =
        firestore
          .collection(COLLECTION_PREDICAS)
          .document(sermonId)
          .update(
            mapOf(
              "es_en_vivo" to esEnVivo,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.UPDATE, docPath)
        }
      }
      withTimeoutOrNull(3000L) { task.await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(Unit)
      } else {
        handleFirestoreError(e, OperationType.UPDATE, docPath)
        Result.failure(e)
      }
    }
  }

  suspend fun updateSermonDetails(
    sermonId: String,
    titulo: String,
    predicador: String,
    serie: String,
    urlOriginal: String,
    notas: String,
  ): Result<Unit> {
    val docPath = "$COLLECTION_PREDICAS/$sermonId"
    val cleanTitle = titulo.trim()
    val cleanPreacher = predicador.trim()
    val cleanSeries = serie.trim()
    val cleanNotes = notas.trim()
    val embedInfo = buildEmbeddedVideoInfo(urlOriginal)

    return try {
      require(sermonId.isNotBlank()) { "ID de prédica inválido." }
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_TITLE_LENGTH) {
        "El título debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
      }
      require(cleanPreacher.isNotEmpty() && cleanPreacher.length <= MAX_PREACHER_LENGTH) {
        "El predicador debe tener entre 1 y $MAX_PREACHER_LENGTH caracteres."
      }
      require(cleanSeries.length <= MAX_SERIES_LENGTH) {
        "La serie no puede exceder $MAX_SERIES_LENGTH caracteres."
      }
      require(embedInfo.isValid && embedInfo.urlOriginal.length <= MAX_URL_LENGTH) {
        "Ingresa una URL válida de YouTube o Facebook."
      }
      require(cleanNotes.length <= MAX_NOTES_LENGTH) {
        "Las notas no pueden exceder $MAX_NOTES_LENGTH caracteres."
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google para editar la prédica.")

      runCatching { firestore.enableNetwork() }
      val task =
        firestore
          .collection(COLLECTION_PREDICAS)
          .document(sermonId)
          .update(
            mapOf(
              "titulo" to cleanTitle,
              "predicador" to cleanPreacher,
              "serie" to cleanSeries,
              "plataforma" to embedInfo.plataforma,
              "url_original" to embedInfo.urlOriginal,
              "url_embed" to embedInfo.urlEmbed,
              "notas" to cleanNotes,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.UPDATE, docPath)
        }
      }
      withTimeoutOrNull(3000L) { task.await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(Unit)
      } else {
        handleFirestoreError(e, OperationType.UPDATE, docPath)
        Result.failure(e)
      }
    }
  }

  suspend fun deleteSermon(sermonId: String): Result<Unit> {
    val docPath = "$COLLECTION_PREDICAS/$sermonId"
    return try {
      require(sermonId.isNotBlank()) { "ID de prédica inválido." }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google para eliminar la prédica.")

      runCatching { firestore.enableNetwork() }
      val task = firestore.collection(COLLECTION_PREDICAS).document(sermonId).delete()
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.DELETE, docPath)
        }
      }
      withTimeoutOrNull(3000L) { task.await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(Unit)
      } else {
        handleFirestoreError(e, OperationType.DELETE, docPath)
        Result.failure(e)
      }
    }
  }

  suspend fun submitPrayerRequest(
    nombre: String,
    mensaje: String,
    sermonTitulo: String,
  ): Result<Unit> {
    val cleanName = nombre.trim().ifBlank { "Miembro de Casa de Paz" }.take(100)
    val cleanMessage = mensaje.trim()
    val cleanSermonTitle = sermonTitulo.trim().take(MAX_TITLE_LENGTH)
    val peticionId = "pet_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    val docPath = "$COLLECTION_PETICIONES/$peticionId"

    return try {
      require(cleanMessage.isNotEmpty() && cleanMessage.length <= 1500) {
        "Escribe tu petición de oración (máximo 1500 caracteres)."
      }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Sin conexión con Firebase.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid =
        firebaseAuth?.currentUser?.uid ?: error("Usuario no autenticado en la nube.")

      runCatching { firestore.enableNetwork() }
      val payload =
        hashMapOf<String, Any>(
          "userId" to uid,
          "nombre" to cleanName,
          "mensaje" to cleanMessage,
          "sermonTitulo" to cleanSermonTitle,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      val task = firestore.collection(COLLECTION_PETICIONES).document(peticionId).set(payload)
      task.addOnSuccessListener {
        // Confirmación inmediata en nube registrada correctamente
      }
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.WRITE, docPath)
        }
      }
      withTimeoutOrNull(2500L) { task.await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(Unit)
      } else {
        handleFirestoreError(e, OperationType.WRITE, docPath)
        Result.failure(e)
      }
    }
  }

  suspend fun deletePrayerRequest(peticionId: String): Result<Unit> {
    val docPath = "$COLLECTION_PETICIONES/$peticionId"
    return try {
      require(peticionId.isNotBlank()) { "ID inválido." }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid ?: error("Conecta tu cuenta Google autorizada.")
      runCatching { firestore.enableNetwork() }
      val task = firestore.collection(COLLECTION_PETICIONES).document(peticionId).delete()
      task.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.DELETE, docPath)
        }
      }
      withTimeoutOrNull(3000L) { task.await() }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isFirestoreOfflineOrTransientError(e)) {
        Result.success(Unit)
      } else {
        handleFirestoreError(e, OperationType.DELETE, docPath)
        Result.failure(e)
      }
    }
  }

  private fun mapDocumentToSermon(doc: DocumentSnapshot): SermonItem? {
    val dto =
      runCatching {
        doc.toObject(
          SermonFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull() ?: return null

    if (dto.titulo.isBlank()) return null
    val resolvedMillis =
      (dto.fecha ?: dto.updatedAt ?: Timestamp.now()).toDate().time
    val info =
      if (dto.urlEmbed.isBlank() && dto.urlOriginal.isNotBlank()) {
        buildEmbeddedVideoInfo(dto.urlOriginal)
      } else {
        null
      }

    return SermonItem(
      id = doc.id,
      titulo = dto.titulo,
      predicador = dto.predicador.ifBlank { "Lazos de amor" },
      serie = dto.serie,
      fechaMillis = resolvedMillis,
      plataforma = dto.plataforma.ifBlank { info?.plataforma ?: "youtube" },
      urlOriginal = dto.urlOriginal,
      urlEmbed = dto.urlEmbed.ifBlank { info?.urlEmbed.orEmpty() },
      esEnVivo = dto.esEnVivo,
      notas = dto.notas,
      authorId = dto.authorId,
    )
  }

  private fun mapDocumentToPrayerRequest(doc: DocumentSnapshot): PrayerRequestItem? {
    val dto =
      runCatching {
        doc.toObject(
          PrayerRequestFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull() ?: return null

    if (dto.mensaje.isBlank()) return null
    val resolvedMillis = (dto.createdAt ?: Timestamp.now()).toDate().time
    return PrayerRequestItem(
      id = doc.id,
      userId = dto.userId,
      nombre = dto.nombre.ifBlank { "Miembro de Casa de Paz" },
      mensaje = dto.mensaje,
      sermonTitulo = dto.sermonTitulo,
      createdAtMillis = resolvedMillis,
    )
  }

  private suspend fun saveLocalSermons(items: List<SermonItem>) {
    appContext.sermonesDataStore.edit { prefs ->
      prefs[keySermonsCache] = encodeSermons(items)
    }
  }

  private fun encodeSermons(items: List<SermonItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      array.put(
        JSONObject()
          .put("id", item.id)
          .put("titulo", item.titulo)
          .put("predicador", item.predicador)
          .put("serie", item.serie)
          .put("fechaMillis", item.fechaMillis)
          .put("plataforma", item.plataforma)
          .put("urlOriginal", item.urlOriginal)
          .put("urlEmbed", item.urlEmbed)
          .put("esEnVivo", item.esEnVivo)
          .put("notas", item.notas)
          .put("authorId", item.authorId)
      )
    }
    return array.toString()
  }

  private fun decodeSermons(raw: String): List<SermonItem> =
    runCatching {
      val array = JSONArray(raw)
      val list = ArrayList<SermonItem>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(
          SermonItem(
            id = obj.getString("id"),
            titulo = obj.getString("titulo"),
            predicador = obj.optString("predicador", "Lazos de amor"),
            serie = obj.optString("serie", ""),
            fechaMillis = obj.optLong("fechaMillis", 0L),
            plataforma = obj.optString("plataforma", "youtube"),
            urlOriginal = obj.optString("urlOriginal", ""),
            urlEmbed = obj.optString("urlEmbed", ""),
            esEnVivo = obj.optBoolean("esEnVivo", false),
            notas = obj.optString("notas", ""),
            authorId = obj.optString("authorId", ""),
          )
        )
      }
      list.sortedByDescending { it.fechaMillis }
    }.getOrDefault(emptyList())

  private fun encodeOfrendasConfig(config: OfrendasConfig): String =
    JSONObject()
      .put("banco", config.banco)
      .put("beneficiario", config.beneficiario)
      .put("clabe", config.clabe)
      .put("numeroCuenta", config.numeroCuenta)
      .put("conceptoSugerido", config.conceptoSugerido)
      .put("notasAdicionales", config.notasAdicionales)
      .toString()

  private fun decodeOfrendasConfig(raw: String): OfrendasConfig =
    runCatching {
      val obj = JSONObject(raw)
      OfrendasConfig(
        banco = obj.optString("banco", "Transferencia o depósito en iglesia"),
        beneficiario = obj.optString("beneficiario", "Iglesia Cristiana Casa de Paz • Lazos de amor"),
        clabe = obj.optString("clabe", ""),
        numeroCuenta = obj.optString("numeroCuenta", ""),
        conceptoSugerido = obj.optString("conceptoSugerido", "Ofrenda / Diezmo"),
        notasAdicionales =
          obj.optString(
            "notasAdicionales",
            "También puedes entregar tu ofrenda de manera presencial en nuestros servicios de Viernes 7:00 p. m. y Domingos 10:00 a. m. en Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I.",
          ).replace("Calle Independencia No. 76", "Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I"),
      )
    }.getOrDefault(OfrendasConfig())

  companion object {
    const val COLLECTION_PREDICAS = "predicas"
    const val COLLECTION_PETICIONES = "peticiones_oracion"
    const val COLLECTION_CONFIGURACION = "configuracion"
    const val COLLECTION_ADMINS = "admins"
    const val DOC_ADMIN_CONFIG = "admin"
    const val MAX_TITLE_LENGTH = 160
    const val MAX_PREACHER_LENGTH = 120
    const val MAX_SERIES_LENGTH = 100
    const val MAX_URL_LENGTH = 1000
    const val MAX_NOTES_LENGTH = 5000
  }
}
