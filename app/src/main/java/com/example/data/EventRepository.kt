package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChurchEventItem
import com.example.model.EventFirestoreDto
import com.example.model.EventImageCodec
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

private val Context.eventosDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "eventos_cache_store")

class EventRepository(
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
  private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val keyEventsCache = stringPreferencesKey("eventos_cached_json")
  private val keyNotifiedEventIds = stringSetPreferencesKey("notified_event_ids")

  fun observeLocalEvents(): Flow<List<ChurchEventItem>> =
    appContext.eventosDataStore.data.map { prefs ->
      prefs[keyEventsCache]?.let(::decodeEvents) ?: emptyList()
    }

  /**
   * Escucha en tiempo real la colección "eventos" mediante addSnapshotListener
   * sin exigir inicio de sesión con Google a los congregantes.
   */
  fun observeCloudEvents(): Flow<List<ChurchEventItem>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    if (firestore == null) {
      close()
      return@callbackFlow
    }

    val query = firestore.collection(COLLECTION_EVENTOS)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          handleFirestoreError(error, OperationType.LIST, COLLECTION_EVENTOS)
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull { doc -> mapDocumentToEvent(doc) }
            ?.sortedBy { it.fechaMillis }
            .orEmpty()

        launch { saveLocalEvents(items) }
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  /**
   * Consulta puntual a la colección "eventos" (usada por WorkManager cada 15 min)
   * sin exigir login previo, actualizando la caché local.
   */
  suspend fun fetchCloudEventsOnce(): Result<List<ChurchEventItem>> {
    val firestore =
      db ?: ComunicadoRepository.resolveFirestore(appContext)
        ?: return Result.failure(IllegalStateException("Firebase no está disponible."))

    return try {
      runCatching { firestore.enableNetwork() }
      val snapshot =
        firestore
          .collection(COLLECTION_EVENTOS)
          .get()
          .await()

      val items =
        snapshot.documents
          .mapNotNull { doc -> mapDocumentToEvent(doc) }
          .sortedBy { it.fechaMillis }

      saveLocalEvents(items)
      Result.success(items)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isFirestoreOfflineOrTransientError(e)) {
        handleFirestoreError(e, OperationType.LIST, COLLECTION_EVENTOS)
      }
      Result.failure(e)
    }
  }

  /**
   * Devuelve únicamente los eventos que aún no habían sido notificados en DataStore y los registra
   * para no duplicar notificaciones locales en futuras aperturas o sincronizaciones.
   */
  suspend fun claimUnnotifiedEvents(events: List<ChurchEventItem>): List<ChurchEventItem> {
    if (events.isEmpty()) return emptyList()
    val newlyDetected = mutableListOf<ChurchEventItem>()
    appContext.eventosDataStore.edit { prefs ->
      val alreadyNotified = prefs[keyNotifiedEventIds].orEmpty()
      val updatedSet = alreadyNotified.toMutableSet()
      events.forEach { event ->
        if (event.id.isNotBlank() && event.id !in alreadyNotified) {
          newlyDetected.add(event)
          updatedSet.add(event.id)
        }
      }
      if (newlyDetected.isNotEmpty()) {
        prefs[keyNotifiedEventIds] = updatedSet.toList().takeLast(200).toSet()
      }
    }
    return newlyDetected
  }

  /**
   * Publica un nuevo evento directamente en la colección "eventos" de Firestore
   * mediante .add(datos) esperando addOnSuccessListener { docRef -> ... } / addOnFailureListener
   * sin retardos ni simulación local.
   */
  fun createEvent(
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onSuccess: (item: ChurchEventItem, projectId: String) -> Unit,
    onFailure: (Throwable) -> Unit,
  ) {
    val cleanTitle = titulo.trim()
    val cleanDescription = descripcion.trim()
    val cleanHora = horaTexto.trim()
    val cleanPlace = lugar.trim()
    val cleanImage = imagenBase64.trim()

    try {
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_TITLE_LENGTH) {
        "El título del evento debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
      }
      require(cleanDescription.length <= MAX_DESCRIPTION_LENGTH) {
        "La descripción no puede exceder $MAX_DESCRIPTION_LENGTH caracteres."
      }
      require(fechaMillis > 0L) {
        "Selecciona una fecha y hora válida para el evento."
      }
      require(cleanHora.isNotEmpty() && cleanHora.length <= MAX_HORA_LENGTH) {
        "Indica la hora del evento (máximo $MAX_HORA_LENGTH caracteres)."
      }
      require(cleanPlace.isNotEmpty() && cleanPlace.length <= MAX_LUGAR_LENGTH) {
        "Indica el lugar del evento (1 a $MAX_LUGAR_LENGTH caracteres)."
      }
      require(cleanImage.length <= EventImageCodec.MAX_BASE64_LENGTH) {
        "La imagen comprimida supera el límite permitido (< 100 KB) para Firestore."
      }

      val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        error(
          "Este APK usa google-services.json de marcador local (projectId: $projectId). Configura el google-services.json real para guardar en Firebase Console."
        )
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid = firebaseAuth?.currentUser?.uid ?: "admin_pin"

      runCatching { firestore.enableNetwork() }

      val datos =
        hashMapOf<String, Any>(
          "titulo" to cleanTitle,
          "descripcion" to cleanDescription,
          "fecha_millis" to fechaMillis,
          "hora_texto" to cleanHora,
          "lugar" to cleanPlace,
          "imagen_base64" to cleanImage,
          "authorId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      fun buildItem(docId: String): ChurchEventItem =
        ChurchEventItem(
          id = docId,
          titulo = cleanTitle,
          descripcion = cleanDescription,
          fechaMillis = fechaMillis,
          horaTexto = cleanHora,
          lugar = cleanPlace,
          imagenBase64 = cleanImage,
          authorId = uid,
        )

      firestore
        .collection(COLLECTION_EVENTOS)
        .add(datos)
        .addOnSuccessListener { docRef ->
          val created = buildItem(docRef.id)
          onSuccess(created, projectId)
        }
        .addOnFailureListener { e ->
          handleFirestoreError(e, OperationType.WRITE, COLLECTION_EVENTOS)
          onFailure(e)
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, COLLECTION_EVENTOS)
      onFailure(e)
    }
  }

  /**
   * Actualiza un evento existente directamente en Firestore mediante
   * collection("eventos").document(eventoId).update(...) sin duplicar el documento.
   */
  fun updateEvent(
    eventoId: String,
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onSuccess: (item: ChurchEventItem, projectId: String) -> Unit,
    onFailure: (Throwable) -> Unit,
  ) {
    val cleanId = eventoId.trim()
    val cleanTitle = titulo.trim()
    val cleanDescription = descripcion.trim()
    val cleanHora = horaTexto.trim()
    val cleanPlace = lugar.trim()
    val cleanImage = imagenBase64.trim()
    val docPath = "$COLLECTION_EVENTOS/$cleanId"

    try {
      require(cleanId.isNotBlank()) { "ID de evento inválido." }
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_TITLE_LENGTH) {
        "El título del evento debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
      }
      require(cleanDescription.length <= MAX_DESCRIPTION_LENGTH) {
        "La descripción no puede exceder $MAX_DESCRIPTION_LENGTH caracteres."
      }
      require(fechaMillis > 0L) {
        "Selecciona una fecha y hora válida para el evento."
      }
      require(cleanHora.isNotEmpty() && cleanHora.length <= MAX_HORA_LENGTH) {
        "Indica la hora del evento (máximo $MAX_HORA_LENGTH caracteres)."
      }
      require(cleanPlace.isNotEmpty() && cleanPlace.length <= MAX_LUGAR_LENGTH) {
        "Indica el lugar del evento (1 a $MAX_LUGAR_LENGTH caracteres)."
      }
      require(cleanImage.length <= MAX_STORED_BASE64_LENGTH) {
        "La imagen comprimida supera el límite permitido para Firestore."
      }

      val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        error(
          "Este APK usa google-services.json de marcador local (projectId: $projectId). Configura el google-services.json real para actualizar en Firebase Console."
        )
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid = firebaseAuth?.currentUser?.uid ?: "admin_pin"

      runCatching { firestore.enableNetwork() }

      val datos =
        hashMapOf<String, Any>(
          "titulo" to cleanTitle,
          "descripcion" to cleanDescription,
          "fecha_millis" to fechaMillis,
          "hora_texto" to cleanHora,
          "lugar" to cleanPlace,
          "imagen_base64" to cleanImage,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val updated =
        ChurchEventItem(
          id = cleanId,
          titulo = cleanTitle,
          descripcion = cleanDescription,
          fechaMillis = fechaMillis,
          horaTexto = cleanHora,
          lugar = cleanPlace,
          imagenBase64 = cleanImage,
          authorId = uid,
        )

      firestore
        .collection(COLLECTION_EVENTOS)
        .document(cleanId)
        .update(datos)
        .addOnSuccessListener {
          cacheScope.launch {
            runCatching {
              val currentLocal = observeLocalEvents().first()
              val mergedLocal =
                (listOf(updated) + currentLocal.filterNot { it.id == cleanId })
                  .sortedBy { it.fechaMillis }
              saveLocalEvents(mergedLocal)
            }
          }
          onSuccess(updated, projectId)
        }
        .addOnFailureListener { e ->
          handleFirestoreError(e, OperationType.UPDATE, docPath)
          onFailure(e)
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      onFailure(e)
    }
  }

  fun deleteEvent(
    eventoId: String,
    onSuccess: () -> Unit,
    onFailure: (Throwable) -> Unit,
  ) {
    val docPath = "$COLLECTION_EVENTOS/$eventoId"
    try {
      require(eventoId.isNotBlank()) { "ID de evento inválido." }
      val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        error(
          "Este APK usa google-services.json de marcador local (projectId: $projectId)."
        )
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")

      runCatching { firestore.enableNetwork() }

      firestore
        .collection(COLLECTION_EVENTOS)
        .document(eventoId)
        .delete()
        .addOnSuccessListener {
          cacheScope.launch {
            runCatching {
              val updatedLocal = observeLocalEvents().first().filterNot { it.id == eventoId }
              saveLocalEvents(updatedLocal)
            }
          }
          onSuccess()
        }
        .addOnFailureListener { e ->
          handleFirestoreError(e, OperationType.DELETE, docPath)
          onFailure(e)
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      onFailure(e)
    }
  }

  private fun mapDocumentToEvent(doc: DocumentSnapshot): ChurchEventItem? {
    val dto =
      runCatching {
        doc.toObject(
          EventFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull()

    val titulo = (dto?.titulo?.ifBlank { null } ?: doc.getString("titulo")).orEmpty().trim()
    val resolvedFechaMillis =
      dto?.fechaMillis?.takeIf { it > 0L }
        ?: (doc.get("fecha_millis") as? Number)?.toLong()?.takeIf { it > 0L }
        ?: 0L

    if (titulo.isBlank() || resolvedFechaMillis <= 0L) return null

    val descripcion = (dto?.descripcion?.ifBlank { null } ?: doc.getString("descripcion")).orEmpty()
    val horaTexto = (dto?.horaTexto?.ifBlank { null } ?: doc.getString("hora_texto")).orEmpty()
    val lugar = (dto?.lugar?.ifBlank { null } ?: doc.getString("lugar")).orEmpty()
    val imagenBase64 = (dto?.imagenBase64?.ifBlank { null } ?: doc.getString("imagen_base64")).orEmpty()
    val authorId = (dto?.authorId?.ifBlank { null } ?: doc.getString("authorId")).orEmpty()

    return ChurchEventItem(
      id = doc.id,
      titulo = titulo,
      descripcion = descripcion,
      fechaMillis = resolvedFechaMillis,
      horaTexto = horaTexto.ifBlank { "Por confirmar" },
      lugar = lugar.ifBlank { "Iglesia Lazos de amor" },
      imagenBase64 = imagenBase64,
      authorId = authorId,
    )
  }

  private suspend fun saveLocalEvents(items: List<ChurchEventItem>) {
    appContext.eventosDataStore.edit { prefs ->
      prefs[keyEventsCache] = encodeEvents(items)
    }
  }

  private fun encodeEvents(items: List<ChurchEventItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      array.put(
        JSONObject()
          .put("id", item.id)
          .put("titulo", item.titulo)
          .put("descripcion", item.descripcion)
          .put("fechaMillis", item.fechaMillis)
          .put("horaTexto", item.horaTexto)
          .put("lugar", item.lugar)
          .put("imagenBase64", item.imagenBase64)
          .put("authorId", item.authorId)
      )
    }
    return array.toString()
  }

  private fun decodeEvents(raw: String): List<ChurchEventItem> =
    runCatching {
      val array = JSONArray(raw)
      val list = ArrayList<ChurchEventItem>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val fechaMillis = obj.optLong("fechaMillis", 0L)
        val titulo = obj.optString("titulo", "")
        if (titulo.isNotBlank() && fechaMillis > 0L) {
          list.add(
            ChurchEventItem(
              id = obj.getString("id"),
              titulo = titulo,
              descripcion = obj.optString("descripcion", ""),
              fechaMillis = fechaMillis,
              horaTexto = obj.optString("horaTexto", "Por confirmar"),
              lugar = obj.optString("lugar", "Iglesia Lazos de amor"),
              imagenBase64 = obj.optString("imagenBase64", ""),
              authorId = obj.optString("authorId", ""),
            )
          )
        }
      }
      list.sortedBy { it.fechaMillis }
    }.getOrDefault(emptyList())

  companion object {
    const val COLLECTION_EVENTOS = "eventos"
    const val SERVER_CONFIRM_TIMEOUT_MS = 25_000L
    const val MAX_TITLE_LENGTH = 160
    const val MAX_DESCRIPTION_LENGTH = 4000
    const val MAX_HORA_LENGTH = 60
    const val MAX_LUGAR_LENGTH = 200
    const val MAX_STORED_BASE64_LENGTH = 450_000
  }
}
