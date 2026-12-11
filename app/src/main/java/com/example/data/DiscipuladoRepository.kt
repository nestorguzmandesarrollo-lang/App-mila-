package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DiscipuladoFirestoreDto
import com.example.model.DiscipuladoUi
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Context.discipuladoDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "discipulado_semanal_store")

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

  private val keyTitulo = stringPreferencesKey("discipulado_titulo")
  private val keyContenido = stringPreferencesKey("discipulado_contenido")
  private val keyAutorNombre = stringPreferencesKey("discipulado_autor")
  private val keyUpdatedAtMillis = longPreferencesKey("discipulado_updated_millis")
  private val keyFromCloud = booleanPreferencesKey("discipulado_from_cloud")

  fun observeLocalDiscipulado(): Flow<DiscipuladoUi> =
    appContext.discipuladoDataStore.data.map { prefs ->
      val titulo = prefs[keyTitulo]
      val contenido = prefs[keyContenido]
      if (titulo.isNullOrBlank() || contenido.isNullOrBlank()) {
        DiscipuladoUi()
      } else {
        DiscipuladoUi(
          titulo = titulo,
          contenido = contenido,
          autorNombre = prefs[keyAutorNombre] ?: DiscipuladoUi.DEFAULT_AUTHOR,
          updatedAtMillis = prefs[keyUpdatedAtMillis] ?: 0L,
          isFromCloud = prefs[keyFromCloud] ?: false,
        )
      }
    }

  /**
   * Listener en tiempo real (addSnapshotListener) sobre iglesia/discipulado_semanal.
   * Debe suscribirse únicamente cuando existe un usuario autenticado.
   */
  fun observeCloudDiscipulado(): Flow<DiscipuladoUi?> = callbackFlow {
    val firestore = db
    val firebaseAuth = auth
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      trySend(null)
      close()
      return@callbackFlow
    }

    val docRef =
      firestore
        .collection(ComunicadoRepository.COLLECTION_IGLESIA)
        .document(DOC_DISCIPULADO_SEMANAL)

    val registration =
      docRef.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.GET, docRef.path)
          }
          close(error)
          return@addSnapshotListener
        }

        if (snapshot != null && snapshot.exists()) {
          val dto =
            snapshot.toObject(
              DiscipuladoFirestoreDto::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          if (dto != null && dto.titulo.isNotBlank() && dto.contenido.isNotBlank()) {
            val resolvedTime = (dto.updatedAt ?: dto.createdAt ?: Timestamp.now()).toDate().time
            val discipulado =
              DiscipuladoUi(
                titulo = dto.titulo,
                contenido = dto.contenido,
                autorNombre = dto.autorNombre.ifBlank { DiscipuladoUi.DEFAULT_AUTHOR },
                updatedAtMillis = resolvedTime,
                isFromCloud = true,
              )
            launch { saveLocalCache(discipulado) }
            trySend(discipulado)
          } else {
            trySend(null)
          }
        } else {
          trySend(null)
        }
      }

    awaitClose { registration.remove() }
  }

  suspend fun publishDiscipulado(
    titulo: String,
    contenido: String,
    autorNombre: String,
  ): Result<DiscipuladoUi> {
    val cleanTitle = titulo.trim().ifBlank { DiscipuladoUi.DEFAULT_TITLE }
    val cleanBody = contenido.trim()
    val cleanAuthor = autorNombre.trim().ifBlank { DiscipuladoUi.DEFAULT_AUTHOR }
    val docPath = "${ComunicadoRepository.COLLECTION_IGLESIA}/$DOC_DISCIPULADO_SEMANAL"

    return try {
      require(cleanTitle.length <= ComunicadoRepository.MAX_TITLE_LENGTH) {
        "El título no puede exceder ${ComunicadoRepository.MAX_TITLE_LENGTH} caracteres."
      }
      require(cleanBody.isNotEmpty() && cleanBody.length <= ComunicadoRepository.MAX_BODY_LENGTH) {
        "El contenido debe tener entre 1 y ${ComunicadoRepository.MAX_BODY_LENGTH} caracteres."
      }
      require(cleanAuthor.length <= ComunicadoRepository.MAX_AUTHOR_LENGTH) {
        "El nombre del autor no puede exceder ${ComunicadoRepository.MAX_AUTHOR_LENGTH} caracteres."
      }

      val firestore =
        db ?: error("Firebase no está configurado en esta compilación (falta google-services.json).")
      val uid =
        auth?.currentUser?.uid
          ?: error("Inicia sesión con tu cuenta de administrador de Google para publicar.")

      val docRef =
        firestore
          .collection(ComunicadoRepository.COLLECTION_IGLESIA)
          .document(DOC_DISCIPULADO_SEMANAL)

      val existingSnapshot = docRef.get().await()

      if (!existingSnapshot.exists()) {
        val createPayload =
          mapOf(
            "titulo" to cleanTitle,
            "contenido" to cleanBody,
            "autorNombre" to cleanAuthor,
            "authorId" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(createPayload).await()
      } else {
        val updatePayload =
          mapOf(
            "titulo" to cleanTitle,
            "contenido" to cleanBody,
            "autorNombre" to cleanAuthor,
            "authorId" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updatePayload).await()
      }

      val published =
        DiscipuladoUi(
          titulo = cleanTitle,
          contenido = cleanBody,
          autorNombre = cleanAuthor,
          updatedAtMillis = System.currentTimeMillis(),
          isFromCloud = true,
        )
      saveLocalCache(published)
      Result.success(published)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun saveLocalCache(discipulado: DiscipuladoUi) {
    appContext.discipuladoDataStore.edit { prefs ->
      prefs[keyTitulo] = discipulado.titulo
      prefs[keyContenido] = discipulado.contenido
      prefs[keyAutorNombre] = discipulado.autorNombre
      prefs[keyUpdatedAtMillis] = discipulado.updatedAtMillis
      prefs[keyFromCloud] = discipulado.isFromCloud
    }
  }

  companion object {
    const val DOC_DISCIPULADO_SEMANAL = "discipulado_semanal"
  }
}
