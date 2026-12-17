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
import com.google.firebase.firestore.Query
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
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
  private val keyEventsCache = stringPreferencesKey("eventos_cached_json")
  private val keyNotifiedEventIds = stringSetPreferencesKey("notified_event_ids")

  fun observeLocalEvents(): Flow<List<ChurchEventItem>> =
    appContext.eventosDataStore.data.map { prefs ->
      prefs[keyEventsCache]?.let(::decodeEvents) ?: emptyList()
    }

  /**
   * Escucha en tiempo real la colección "eventos" mediante addSnapshotListener
   * (sin usar Source.SERVER), filtrada y ordenada por fecha_millis ascendente
   * en alineación 1:1 con firestore.rules.
   */
  fun observeCloudEvents(): Flow<List<ChurchEventItem>> = callbackFlow {
    val firestore = db
    val firebaseAuth = auth
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      close()
      return@callbackFlow
    }

    val query =
      firestore
        .collection(COLLECTION_EVENTOS)
        .whereGreaterThan("fecha_millis", 0L)
        .orderBy("fecha_millis", Query.Direction.ASCENDING)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_EVENTOS)
          }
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
   * alineada con firestore.rules y actualizando la caché local.
   */
  suspend fun fetchCloudEventsOnce(): Result<List<ChurchEventItem>> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase no está disponible."))
    val uid = auth?.currentUser?.uid
    if (uid.isNullOrBlank()) {
      return Result.failure(IllegalStateException("Sesión no autenticada para leer eventos."))
    }

    return try {
      runCatching { firestore.enableNetwork() }
      val snapshot =
        firestore
          .collection(COLLECTION_EVENTOS)
          .whereGreaterThan("fecha_millis", 0L)
          .orderBy("fecha_millis", Query.Direction.ASCENDING)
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
   * Publica un nuevo evento en la colección "eventos" de Firestore con PersistentCacheSettings
   * y addOnSuccessListener/addOnFailureListener, asegurando compresión < 100 KB sin cancelar por latencia móvil.
   */
  suspend fun createEvent(
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onBackgroundError: ((Throwable) -> Unit)? = null,
  ): Result<ChurchEventItem> {
    val cleanTitle = titulo.trim()
    val cleanDescription = descripcion.trim()
    val cleanHora = horaTexto.trim()
    val cleanPlace = lugar.trim()
    var cleanImage = imagenBase64.trim()
    val docPath = COLLECTION_EVENTOS

    return try {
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
      if (cleanImage.isNotEmpty()) {
        cleanImage = EventImageCodec.ensureUnderMaxSizeBase64(cleanImage)
      }
      require(cleanImage.length <= EventImageCodec.MAX_BASE64_LENGTH) {
        "La imagen comprimida supera el límite permitido (< 100 KB) para Firestore."
      }

      val firestore =
        db ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val uid =
        auth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google autorizada arriba para publicar el evento.")

      runCatching { firestore.enableNetwork() }

      val payload =
        mapOf(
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

      val writeTask = firestore.collection(COLLECTION_EVENTOS).add(payload)
      val docRef: DocumentReference =
        withTimeout(WRITE_TIMEOUT_MS) {
          suspendCancellableCoroutine { cont ->
            writeTask
              .addOnSuccessListener { createdRef ->
                if (cont.isActive) cont.resume(createdRef)
              }
              .addOnFailureListener { err ->
                if (cont.isActive) {
                  cont.resumeWithException(err)
                } else if (!isFirestoreOfflineOrTransientError(err)) {
                  handleFirestoreError(err, OperationType.WRITE, docPath)
                  onBackgroundError?.invoke(err)
                }
              }
          }
        }

      val created =
        ChurchEventItem(
          id = docRef.id,
          titulo = cleanTitle,
          descripcion = cleanDescription,
          fechaMillis = fechaMillis,
          horaTexto = cleanHora,
          lugar = cleanPlace,
          imagenBase64 = cleanImage,
          authorId = uid,
        )

      val currentLocal = observeLocalEvents().first()
      saveLocalEvents(
        (listOf(created) + currentLocal.filterNot { it.id == created.id })
          .sortedBy { it.fechaMillis }
      )

      Result.success(created)
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException(
          "La subida del evento a Firestore superó ${WRITE_TIMEOUT_MS / 1000}s sin respuesta del servidor. Verifica tu conexión a internet.",
          e,
        )
      handleFirestoreError(timeoutErr, OperationType.WRITE, docPath)
      Result.failure(timeoutErr)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteEvent(
    eventoId: String,
    onBackgroundError: ((Throwable) -> Unit)? = null,
  ): Result<Unit> {
    val docPath = "$COLLECTION_EVENTOS/$eventoId"
    return try {
      require(eventoId.isNotBlank()) { "ID de evento inválido." }
      val firestore = db ?: error("Firebase no está disponible en esta compilación.")
      auth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google autorizada para eliminar el evento.")

      runCatching { firestore.enableNetwork() }

      val deleteTask =
        firestore
          .collection(COLLECTION_EVENTOS)
          .document(eventoId)
          .delete()

      withTimeout(WRITE_TIMEOUT_MS) {
        suspendCancellableCoroutine<Unit> { cont ->
          deleteTask
            .addOnSuccessListener {
              if (cont.isActive) cont.resume(Unit)
            }
            .addOnFailureListener { err ->
              if (cont.isActive) {
                cont.resumeWithException(err)
              } else if (!isFirestoreOfflineOrTransientError(err)) {
                handleFirestoreError(err, OperationType.DELETE, docPath)
                onBackgroundError?.invoke(err)
              }
            }
        }
      }

      val updatedLocal = observeLocalEvents().first().filterNot { it.id == eventoId }
      saveLocalEvents(updatedLocal)
      Result.success(Unit)
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException(
          "La eliminación en Firestore superó ${WRITE_TIMEOUT_MS / 1000}s sin respuesta. Verifica tu conexión.",
          e,
        )
      handleFirestoreError(timeoutErr, OperationType.DELETE, docPath)
      Result.failure(timeoutErr)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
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
    const val WRITE_TIMEOUT_MS = 45_000L
    const val FAST_ACK_WAIT_MS = 3_000L
    const val MAX_TITLE_LENGTH = 160
    const val MAX_DESCRIPTION_LENGTH = 4000
    const val MAX_HORA_LENGTH = 60
    const val MAX_LUGAR_LENGTH = 200
  }
}
