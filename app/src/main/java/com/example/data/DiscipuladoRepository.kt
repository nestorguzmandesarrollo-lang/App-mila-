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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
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
   * Escucha en tiempo real la colección "discipulados" ordenada por createdAt descendente.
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
        .orderBy("createdAt", Query.Direction.DESCENDING)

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
            ?.sortedByDescending { it.createdAtMillis }
            .orEmpty()

        launch { saveLocalDiscipulados(items) }
        trySend(items)
      }

    awaitClose { registration.remove() }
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
          val sorted = items.sortedByDescending { it.createdAtMillis }
          val newest = sorted.first()
          val oneDayMs = TimeUnit.DAYS.toMillis(1)
          if (newest.id.isNotBlank() &&
            newest.id !in alreadyNotified &&
            newest.createdAtMillis >= nowMillis - oneDayMs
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

  suspend fun createDiscipulado(
    titulo: String,
    fecha: String,
    resumen: String,
    palabra: String,
    versiculos: List<DiscipuladoVersiculo>,
  ): Result<DiscipuladoItem> {
    val cleanTitle = titulo.trim()
    val cleanFecha = fecha.trim()
    val cleanResumen = resumen.trim()
    val cleanPalabra = palabra.trim()
    val cleanVersiculos = sanitizeVersiculos(versiculos)
    val discipuladoId = "disc_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    val docPath = "$COLLECTION_DISCIPULADOS/$discipuladoId"

    return try {
      validateInputs(
        titulo = cleanTitle,
        fecha = cleanFecha,
        resumen = cleanResumen,
        palabra = cleanPalabra,
        versiculos = cleanVersiculos,
      )

      val firestore =
        db ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val uid =
        auth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google autorizada arriba para publicar el discipulado.")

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
          "fecha" to cleanFecha,
          "resumen" to cleanResumen,
          "palabra" to cleanPalabra,
          "versiculos" to versiculosPayload,
          "authorId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val setTask = firestore.collection(COLLECTION_DISCIPULADOS).document(discipuladoId).set(payload)
      setTask.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.WRITE, docPath)
        }
      }
      withTimeoutOrNull(2000L) { setTask.await() }

      val created =
        DiscipuladoItem(
          id = discipuladoId,
          titulo = cleanTitle,
          fecha = cleanFecha,
          resumen = cleanResumen,
          palabra = cleanPalabra,
          versiculos = cleanVersiculos,
          authorId = uid,
          createdAtMillis = System.currentTimeMillis(),
        )

      val currentLocal = observeLocalDiscipulados().first()
      saveLocalDiscipulados(
        (listOf(created) + currentLocal.filterNot { it.id == created.id })
          .sortedByDescending { it.createdAtMillis }
      )

      Result.success(created)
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
    fecha: String,
    resumen: String,
    palabra: String,
    versiculos: List<DiscipuladoVersiculo>,
  ): Result<DiscipuladoItem> {
    val cleanTitle = titulo.trim()
    val cleanFecha = fecha.trim()
    val cleanResumen = resumen.trim()
    val cleanPalabra = palabra.trim()
    val cleanVersiculos = sanitizeVersiculos(versiculos)
    val docPath = "$COLLECTION_DISCIPULADOS/$discipuladoId"

    return try {
      require(discipuladoId.isNotBlank()) { "ID de discipulado inválido." }
      validateInputs(
        titulo = cleanTitle,
        fecha = cleanFecha,
        resumen = cleanResumen,
        palabra = cleanPalabra,
        versiculos = cleanVersiculos,
      )

      val firestore =
        db ?: error("Firebase no está disponible en esta compilación.")
      val uid =
        auth?.currentUser?.uid
          ?: error("Conecta tu cuenta Google autorizada para editar el discipulado.")

      val versiculosPayload =
        cleanVersiculos.map { versiculo ->
          mapOf(
            "cita" to versiculo.cita,
            "texto" to versiculo.texto,
          )
        }

      val updateTask =
        firestore
          .collection(COLLECTION_DISCIPULADOS)
          .document(discipuladoId)
          .update(
            mapOf(
              "titulo" to cleanTitle,
              "fecha" to cleanFecha,
              "resumen" to cleanResumen,
              "palabra" to cleanPalabra,
              "versiculos" to versiculosPayload,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
      updateTask.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.UPDATE, docPath)
        }
      }
      withTimeoutOrNull(2000L) { updateTask.await() }

      val currentLocal = observeLocalDiscipulados().first()
      val existing = currentLocal.firstOrNull { it.id == discipuladoId }
      val updated =
        DiscipuladoItem(
          id = discipuladoId,
          titulo = cleanTitle,
          fecha = cleanFecha,
          resumen = cleanResumen,
          palabra = cleanPalabra,
          versiculos = cleanVersiculos,
          authorId = existing?.authorId?.ifBlank { uid } ?: uid,
          createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
        )
      saveLocalDiscipulados(
        (listOf(updated) + currentLocal.filterNot { it.id == updated.id })
          .sortedByDescending { it.createdAtMillis }
      )

      Result.success(updated)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteDiscipulado(discipuladoId: String): Result<Unit> {
    val docPath = "$COLLECTION_DISCIPULADOS/$discipuladoId"
    return try {
      require(discipuladoId.isNotBlank()) { "ID de discipulado inválido." }
      val firestore = db ?: error("Firebase no está disponible en esta compilación.")
      auth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google autorizada para eliminar el discipulado.")

      val delTask = firestore.collection(COLLECTION_DISCIPULADOS).document(discipuladoId).delete()
      delTask.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.DELETE, docPath)
        }
      }
      withTimeoutOrNull(2000L) { delTask.await() }
      val updatedLocal = observeLocalDiscipulados().first().filterNot { it.id == discipuladoId }
      saveLocalDiscipulados(updatedLocal)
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
    fecha: String,
    resumen: String,
    palabra: String,
    versiculos: List<DiscipuladoVersiculo>,
  ) {
    require(titulo.isNotEmpty() && titulo.length <= MAX_TITLE_LENGTH) {
      "El título del discipulado debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
    }
    require(fecha.isNotEmpty() && fecha.length <= MAX_FECHA_LENGTH) {
      "Indica la fecha del discipulado (1 a $MAX_FECHA_LENGTH caracteres)."
    }
    require(resumen.isNotEmpty() && resumen.length <= MAX_RESUMEN_LENGTH) {
      "Escribe brevemente de qué trató el discipulado (1 a $MAX_RESUMEN_LENGTH caracteres)."
    }
    require(palabra.isNotEmpty() && palabra.length <= MAX_PALABRA_LENGTH) {
      "Escribe la palabra o enseñanza completa (1 a $MAX_PALABRA_LENGTH caracteres)."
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
      }.getOrNull() ?: return null

    if (dto.titulo.isBlank()) return null
    val resolvedMillis = (dto.createdAt ?: dto.updatedAt ?: Timestamp.now()).toDate().time

    return DiscipuladoItem(
      id = doc.id,
      titulo = dto.titulo,
      fecha = dto.fecha.ifBlank { "Estudio bíblico" },
      resumen = dto.resumen,
      palabra = dto.palabra,
      versiculos =
        dto.versiculos
          .mapNotNull { verse ->
            val cita = verse.cita.trim()
            if (cita.isBlank()) null else DiscipuladoVersiculo(cita = cita, texto = verse.texto.trim())
          },
      authorId = dto.authorId,
      createdAtMillis = resolvedMillis,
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
          .put("fecha", item.fecha)
          .put("resumen", item.resumen)
          .put("palabra", item.palabra)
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
          list.add(
            DiscipuladoItem(
              id = obj.getString("id"),
              titulo = titulo,
              fecha = obj.optString("fecha", ""),
              resumen = obj.optString("resumen", ""),
              palabra = obj.optString("palabra", ""),
              versiculos = verses,
              authorId = obj.optString("authorId", ""),
              createdAtMillis = obj.optLong("createdAtMillis", 0L),
            )
          )
        }
      }
      list.sortedByDescending { it.createdAtMillis }
    }.getOrDefault(emptyList())

  companion object {
    const val COLLECTION_DISCIPULADOS = "discipulados"
    const val MAX_TITLE_LENGTH = 200
    const val MAX_FECHA_LENGTH = 100
    const val MAX_RESUMEN_LENGTH = 1000
    const val MAX_PALABRA_LENGTH = 30000
    const val MAX_VERSICULOS = 30
    const val MAX_VERSE_CITA_LENGTH = 120
    const val MAX_VERSE_TEXT_LENGTH = 1200
  }
}
