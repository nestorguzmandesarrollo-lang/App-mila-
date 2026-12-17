package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DiscipuladoFirestoreDto
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.formatDiscipuladoDate
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.concurrent.TimeUnit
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

private val Context.discipuladosDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "discipulados_cache_store")

class DiscipuladoRepository(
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
  private val keyDiscipuladosCache = stringPreferencesKey("discipulados_cached_json")
  private val keyNotifiedDiscipuladoIds = stringSetPreferencesKey("notified_discipulado_ids")
  private val keyHasSeededBaseline = booleanPreferencesKey("discipulados_notif_baseline_seeded")

  fun observeLocalDiscipulados(): Flow<List<DiscipuladoItem>> =
    appContext.discipuladosDataStore.data.map { prefs ->
      prefs[keyDiscipuladosCache]?.let(::decodeDiscipulados) ?: emptyList()
    }

  /**
   * Escucha en tiempo real la colección "discipulados" mediante addSnapshotListener
   * ordenada por fecha_millis descendente (sin usar Source.SERVER).
   */
  fun observeCloudDiscipulados(): Flow<List<DiscipuladoItem>> = callbackFlow {
    val firestore = db
    val firebaseAuth = auth
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      close()
      return@callbackFlow
    }

    val query =
      firestore
        .collection(COLLECTION_DISCIPULADOS)
        .whereGreaterThan("fecha_millis", 0L)
        .orderBy("fecha_millis", Query.Direction.DESCENDING)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_DISCIPULADOS)
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull { doc -> mapDocumentToDiscipulado(doc) }
            ?.sortedByDescending { it.effectiveFechaMillis }
            .orEmpty()

        launch { saveLocalDiscipulados(items) }
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  /**
   * Consulta puntual a la colección "discipulados" (usada por WorkManager cada 15 min)
   * manteniendo la misma consulta alineada con firestore.rules y actualizando la caché local.
   */
  suspend fun fetchCloudDiscipuladosOnce(): Result<List<DiscipuladoItem>> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase no está disponible."))
    val uid = auth?.currentUser?.uid
    if (uid.isNullOrBlank()) {
      return Result.failure(IllegalStateException("Sesión no autenticada para leer discipulados."))
    }

    return try {
      runCatching { firestore.enableNetwork() }
      val snapshot =
        firestore
          .collection(COLLECTION_DISCIPULADOS)
          .whereGreaterThan("fecha_millis", 0L)
          .orderBy("fecha_millis", Query.Direction.DESCENDING)
          .get()
          .await()

      val items =
        snapshot.documents
          .mapNotNull { doc -> mapDocumentToDiscipulado(doc) }
          .sortedByDescending { it.effectiveFechaMillis }

      saveLocalDiscipulados(items)
      Result.success(items)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isFirestoreOfflineOrTransientError(e)) {
        handleFirestoreError(e, OperationType.LIST, COLLECTION_DISCIPULADOS)
      }
      Result.failure(e)
    }
  }

  /**
   * Devuelve únicamente los discipulados nuevos aún no notificados en DataStore, evitando
   * ráfagas de estudios históricos en la primera sincronización.
   */
  suspend fun claimUnnotifiedDiscipulados(
    items: List<DiscipuladoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<DiscipuladoItem> {
    val newlyDetected = mutableListOf<DiscipuladoItem>()
    appContext.discipuladosDataStore.edit { prefs ->
      val hasBaseline = prefs[keyHasSeededBaseline] ?: false
      val alreadyNotified = prefs[keyNotifiedDiscipuladoIds].orEmpty()
      val updatedSet = alreadyNotified.toMutableSet()

      if (!hasBaseline) {
        prefs[keyHasSeededBaseline] = true
        if (items.isNotEmpty()) {
          val sorted = items.sortedByDescending { it.effectiveFechaMillis }
          val newest = sorted.first()
          val oneDayMs = TimeUnit.DAYS.toMillis(1)
          if (newest.id.isNotBlank() &&
            newest.id !in alreadyNotified &&
            newest.effectiveFechaMillis >= nowMillis - oneDayMs
          ) {
            newlyDetected.add(newest)
          }
          sorted.forEach { if (it.id.isNotBlank()) updatedSet.add(it.id) }
          prefs[keyNotifiedDiscipuladoIds] = updatedSet.toList().takeLast(200).toSet()
        }
      } else {
        items.forEach { item ->
          if (item.id.isNotBlank() && item.id !in alreadyNotified) {
            newlyDetected.add(item)
            updatedSet.add(item.id)
          }
        }
        if (newlyDetected.isNotEmpty()) {
          prefs[keyNotifiedDiscipuladoIds] = updatedSet.toList().takeLast(200).toSet()
        }
      }
    }
    return newlyDetected
  }

  /**
   * Guarda un nuevo estudio directamente en la colección "discipulados" de Firestore
   * mediante .add(payload) con PersistentCacheSettings y addOnSuccessListener/addOnFailureListener,
   * sin cancelar la operación por latencia móvil.
   */
  suspend fun createDiscipulado(
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long = System.currentTimeMillis(),
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onBackgroundError: ((Throwable) -> Unit)? = null,
  ): Result<DiscipuladoItem> {
    val cleanTitle = titulo.trim()
    val cleanPasaje = pasaje.trim()
    val resolvedFechaMillis = fechaMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
    val cleanFecha = fecha.trim().ifBlank { formatDiscipuladoDate(resolvedFechaMillis) }
    val cleanResumen = resumen.trim()
    val cleanContenido = contenido.trim()
    val cleanPreguntas = preguntas.trim()
    val cleanVersiculos = sanitizeVersiculos(versiculos)
    val docPath = COLLECTION_DISCIPULADOS

    return try {
      validateInputs(
        titulo = cleanTitle,
        pasaje = cleanPasaje,
        fecha = cleanFecha,
        fechaMillis = resolvedFechaMillis,
        resumen = cleanResumen,
        contenido = cleanContenido,
        preguntas = cleanPreguntas,
        versiculos = cleanVersiculos,
      )

      val firestore =
        db ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val uid =
        auth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google de administrador arriba para publicar en Firestore.")

      runCatching { firestore.enableNetwork() }

      val versiculosPayload =
        cleanVersiculos.map { versiculo ->
          mapOf(
            "cita" to versiculo.cita,
            "texto" to versiculo.texto,
          )
        }

      val payload =
        mapOf(
          "titulo" to cleanTitle,
          "pasaje" to cleanPasaje,
          "contenido" to cleanContenido,
          "preguntas" to cleanPreguntas,
          "fecha_millis" to resolvedFechaMillis,
          "fecha" to cleanFecha,
          "resumen" to cleanResumen,
          "palabra" to cleanContenido,
          "versiculos" to versiculosPayload,
          "authorId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val writeTask = firestore.collection(COLLECTION_DISCIPULADOS).add(payload)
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
        DiscipuladoItem(
          id = docRef.id,
          titulo = cleanTitle,
          fecha = cleanFecha,
          resumen = cleanResumen,
          palabra = cleanContenido,
          versiculos = cleanVersiculos,
          authorId = uid,
          createdAtMillis = resolvedFechaMillis,
          pasaje = cleanPasaje,
          contenido = cleanContenido,
          preguntas = cleanPreguntas,
          fechaMillis = resolvedFechaMillis,
        )

      val currentLocal = observeLocalDiscipulados().first()
      saveLocalDiscipulados(
        (listOf(created) + currentLocal.filterNot { it.id == created.id })
          .sortedByDescending { it.effectiveFechaMillis }
      )

      Result.success(created)
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException(
          "La subida a Firestore superó ${WRITE_TIMEOUT_MS / 1000}s sin respuesta del servidor. Verifica tu conexión a internet.",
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

  suspend fun updateDiscipulado(
    discipuladoId: String,
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onBackgroundError: ((Throwable) -> Unit)? = null,
  ): Result<DiscipuladoItem> {
    val cleanTitle = titulo.trim()
    val cleanPasaje = pasaje.trim()
    val resolvedFechaMillis = fechaMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
    val cleanFecha = fecha.trim().ifBlank { formatDiscipuladoDate(resolvedFechaMillis) }
    val cleanResumen = resumen.trim()
    val cleanContenido = contenido.trim()
    val cleanPreguntas = preguntas.trim()
    val cleanVersiculos = sanitizeVersiculos(versiculos)
    val docPath = "$COLLECTION_DISCIPULADOS/$discipuladoId"

    return try {
      require(discipuladoId.isNotBlank()) { "ID de discipulado inválido." }
      validateInputs(
        titulo = cleanTitle,
        pasaje = cleanPasaje,
        fecha = cleanFecha,
        fechaMillis = resolvedFechaMillis,
        resumen = cleanResumen,
        contenido = cleanContenido,
        preguntas = cleanPreguntas,
        versiculos = cleanVersiculos,
      )

      val firestore =
        db ?: error("Firebase no está disponible en esta compilación.")
      val uid =
        auth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google de administrador para editar el discipulado en Firestore.")

      runCatching { firestore.enableNetwork() }

      val versiculosPayload =
        cleanVersiculos.map { versiculo ->
          mapOf(
            "cita" to versiculo.cita,
            "texto" to versiculo.texto,
          )
        }

      val writeTask =
        firestore
          .collection(COLLECTION_DISCIPULADOS)
          .document(discipuladoId)
          .update(
            mapOf(
              "titulo" to cleanTitle,
              "pasaje" to cleanPasaje,
              "contenido" to cleanContenido,
              "preguntas" to cleanPreguntas,
              "fecha_millis" to resolvedFechaMillis,
              "fecha" to cleanFecha,
              "resumen" to cleanResumen,
              "palabra" to cleanContenido,
              "versiculos" to versiculosPayload,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )

      withTimeout(WRITE_TIMEOUT_MS) {
        suspendCancellableCoroutine<Unit> { cont ->
          writeTask
            .addOnSuccessListener {
              if (cont.isActive) cont.resume(Unit)
            }
            .addOnFailureListener { err ->
              if (cont.isActive) {
                cont.resumeWithException(err)
              } else if (!isFirestoreOfflineOrTransientError(err)) {
                handleFirestoreError(err, OperationType.UPDATE, docPath)
                onBackgroundError?.invoke(err)
              }
            }
        }
      }

      val currentLocal = observeLocalDiscipulados().first()
      val existing = currentLocal.firstOrNull { it.id == discipuladoId }
      val updated =
        DiscipuladoItem(
          id = discipuladoId,
          titulo = cleanTitle,
          fecha = cleanFecha,
          resumen = cleanResumen,
          palabra = cleanContenido,
          versiculos = cleanVersiculos,
          authorId = existing?.authorId?.ifBlank { uid } ?: uid,
          createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0L } ?: resolvedFechaMillis,
          pasaje = cleanPasaje,
          contenido = cleanContenido,
          preguntas = cleanPreguntas,
          fechaMillis = resolvedFechaMillis,
        )
      saveLocalDiscipulados(
        (listOf(updated) + currentLocal.filterNot { it.id == updated.id })
          .sortedByDescending { it.effectiveFechaMillis }
      )

      Result.success(updated)
    } catch (e: TimeoutCancellationException) {
      val timeoutErr =
        IllegalStateException(
          "La actualización en Firestore superó ${WRITE_TIMEOUT_MS / 1000}s sin respuesta. Verifica tu conexión.",
          e,
        )
      handleFirestoreError(timeoutErr, OperationType.UPDATE, docPath)
      Result.failure(timeoutErr)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteDiscipulado(
    discipuladoId: String,
    onBackgroundError: ((Throwable) -> Unit)? = null,
  ): Result<Unit> {
    val docPath = "$COLLECTION_DISCIPULADOS/$discipuladoId"
    return try {
      require(discipuladoId.isNotBlank()) { "ID de discipulado inválido." }
      val firestore = db ?: error("Firebase no está disponible en esta compilación.")
      auth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google de administrador para eliminar el discipulado en Firestore.")

      runCatching { firestore.enableNetwork() }

      val deleteTask =
        firestore
          .collection(COLLECTION_DISCIPULADOS)
          .document(discipuladoId)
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

      val updatedLocal = observeLocalDiscipulados().first().filterNot { it.id == discipuladoId }
      saveLocalDiscipulados(updatedLocal)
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

  private fun sanitizeVersiculos(versiculos: List<DiscipuladoVersiculo>): List<DiscipuladoVersiculo> =
    versiculos
      .mapNotNull { item ->
        val cita = item.cita.trim().take(MAX_VERSE_CITA_LENGTH)
        if (cita.isBlank()) null
        else DiscipuladoVersiculo(cita = cita, texto = item.texto.trim().take(MAX_VERSE_TEXT_LENGTH))
      }
      .take(MAX_VERSICULOS)

  private fun validateInputs(
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
  ) {
    require(titulo.isNotEmpty() && titulo.length <= MAX_TITLE_LENGTH) {
      "El título del discipulado debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
    }
    require(pasaje.length <= MAX_PASAJE_LENGTH) {
      "El pasaje bíblico no puede exceder $MAX_PASAJE_LENGTH caracteres."
    }
    require(fecha.isNotEmpty() && fecha.length <= MAX_FECHA_LENGTH) {
      "Indica la fecha del discipulado (1 a $MAX_FECHA_LENGTH caracteres)."
    }
    require(fechaMillis > 0L) {
      "La fecha numérica del discipulado es inválida."
    }
    require(resumen.length <= MAX_RESUMEN_LENGTH) {
      "El resumen no puede exceder $MAX_RESUMEN_LENGTH caracteres."
    }
    require(contenido.isNotEmpty() && contenido.length <= MAX_PALABRA_LENGTH) {
      "Escribe el contenido o enseñanza completa (1 a $MAX_PALABRA_LENGTH caracteres)."
    }
    require(preguntas.length <= MAX_PREGUNTAS_LENGTH) {
      "Las preguntas de reflexión no pueden exceder $MAX_PREGUNTAS_LENGTH caracteres."
    }
    require(versiculos.size <= MAX_VERSICULOS) {
      "Puedes agregar hasta $MAX_VERSICULOS versículos clave por estudio."
    }
  }

  private fun mapDocumentToDiscipulado(doc: DocumentSnapshot): DiscipuladoItem? {
    val dto =
      runCatching {
        doc.toObject(
          DiscipuladoFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull()

    val titulo = (dto?.titulo?.ifBlank { null } ?: doc.getString("titulo")).orEmpty().trim()
    if (titulo.isBlank()) return null

    val rawFechaMillis = (doc.get("fecha_millis") as? Number)?.toLong() ?: 0L
    val fallbackTimestampMillis =
      (dto?.createdAt ?: dto?.updatedAt ?: doc.getTimestamp("createdAt") ?: doc.getTimestamp("updatedAt") ?: Timestamp.now())
        .toDate()
        .time
    val resolvedFechaMillis =
      dto?.fechaMillis?.takeIf { it > 0L }
        ?: rawFechaMillis.takeIf { it > 0L }
        ?: fallbackTimestampMillis

    val rawContenido =
      (dto?.contenido?.ifBlank { null }
        ?: doc.getString("contenido")?.ifBlank { null }
        ?: dto?.palabra?.ifBlank { null }
        ?: doc.getString("palabra"))
        .orEmpty()
    val rawPasaje = (dto?.pasaje?.ifBlank { null } ?: doc.getString("pasaje")).orEmpty().trim()
    val rawPreguntas = (dto?.preguntas?.ifBlank { null } ?: doc.getString("preguntas")).orEmpty().trim()
    val rawResumen = (dto?.resumen?.ifBlank { null } ?: doc.getString("resumen")).orEmpty().trim()
    val rawFecha = (dto?.fecha?.ifBlank { null } ?: doc.getString("fecha")).orEmpty().trim()
    val resolvedFecha = rawFecha.ifBlank { formatDiscipuladoDate(resolvedFechaMillis) }
    val rawAuthorId = (dto?.authorId?.ifBlank { null } ?: doc.getString("authorId")).orEmpty()

    val versiculos =
      if (dto != null) {
        dto.versiculos.mapNotNull { verse ->
          val cita = verse.cita.trim()
          if (cita.isBlank()) null else DiscipuladoVersiculo(cita = cita, texto = verse.texto.trim())
        }
      } else {
        (doc.get("versiculos") as? List<*>)
          ?.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val cita = (map["cita"] as? String).orEmpty().trim()
            if (cita.isBlank()) null
            else DiscipuladoVersiculo(cita = cita, texto = (map["texto"] as? String).orEmpty().trim())
          }
          .orEmpty()
      }

    return DiscipuladoItem(
      id = doc.id,
      titulo = titulo,
      fecha = resolvedFecha,
      resumen = rawResumen,
      palabra = rawContenido,
      versiculos = versiculos,
      authorId = rawAuthorId,
      createdAtMillis = fallbackTimestampMillis,
      pasaje = rawPasaje,
      contenido = rawContenido,
      preguntas = rawPreguntas,
      fechaMillis = resolvedFechaMillis,
    )
  }

  private suspend fun saveLocalDiscipulados(items: List<DiscipuladoItem>) {
    appContext.discipuladosDataStore.edit { prefs ->
      prefs[keyDiscipuladosCache] = encodeDiscipulados(items)
    }
  }

  internal fun encodeDiscipulados(items: List<DiscipuladoItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      val versesArray = JSONArray()
      item.versiculos.forEach { verse ->
        versesArray.put(
          JSONObject()
            .put("cita", verse.cita)
            .put("texto", verse.texto)
        )
      }
      array.put(
        JSONObject()
          .put("id", item.id)
          .put("titulo", item.titulo)
          .put("pasaje", item.pasaje)
          .put("contenido", item.effectiveContenido)
          .put("preguntas", item.preguntas)
          .put("fechaMillis", item.effectiveFechaMillis)
          .put("fecha", item.fecha)
          .put("resumen", item.resumen)
          .put("palabra", item.effectiveContenido)
          .put("versiculos", versesArray)
          .put("authorId", item.authorId)
          .put("createdAtMillis", item.createdAtMillis)
      )
    }
    return array.toString()
  }

  internal fun decodeDiscipulados(raw: String): List<DiscipuladoItem> =
    runCatching {
      val array = JSONArray(raw)
      val list = ArrayList<DiscipuladoItem>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val titulo = obj.optString("titulo", "")
        if (titulo.isNotBlank()) {
          val versesJson = obj.optJSONArray("versiculos")
          val verses = mutableListOf<DiscipuladoVersiculo>()
          if (versesJson != null) {
            for (v in 0 until versesJson.length()) {
              val vObj = versesJson.optJSONObject(v) ?: continue
              val cita = vObj.optString("cita", "").trim()
              if (cita.isNotBlank()) {
                verses.add(
                  DiscipuladoVersiculo(
                    cita = cita,
                    texto = vObj.optString("texto", "").trim(),
                  )
                )
              }
            }
          }
          val createdAtMillis = obj.optLong("createdAtMillis", 0L)
          val fechaMillis = obj.optLong("fechaMillis", 0L).takeIf { it > 0L } ?: createdAtMillis
          val palabra = obj.optString("palabra", "")
          val contenido = obj.optString("contenido", "").ifBlank { palabra }
          list.add(
            DiscipuladoItem(
              id = obj.getString("id"),
              titulo = titulo,
              fecha = obj.optString("fecha", ""),
              resumen = obj.optString("resumen", ""),
              palabra = contenido,
              versiculos = verses,
              authorId = obj.optString("authorId", ""),
              createdAtMillis = createdAtMillis,
              pasaje = obj.optString("pasaje", ""),
              contenido = contenido,
              preguntas = obj.optString("preguntas", ""),
              fechaMillis = fechaMillis,
            )
          )
        }
      }
      list.sortedByDescending { it.effectiveFechaMillis }
    }.getOrDefault(emptyList())

  companion object {
    const val COLLECTION_DISCIPULADOS = "discipulados"
    const val WRITE_TIMEOUT_MS = 45_000L
    const val FAST_ACK_WAIT_MS = 3_000L
    const val MAX_TITLE_LENGTH = 200
    const val MAX_PASAJE_LENGTH = 300
    const val MAX_FECHA_LENGTH = 100
    const val MAX_RESUMEN_LENGTH = 1000
    const val MAX_PALABRA_LENGTH = 30000
    const val MAX_PREGUNTAS_LENGTH = 5000
    const val MAX_VERSICULOS = 30
    const val MAX_VERSE_CITA_LENGTH = 120
    const val MAX_VERSE_TEXT_LENGTH = 1200
  }
}
