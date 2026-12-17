package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.ComunicadoFirestoreDto
import com.example.model.ComunicadoUi
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Source
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await

private val Context.comunicadoDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "avisos_comunicado_store")

class ComunicadoRepository(
  context: Context,
  private val db: FirebaseFirestore?,
  private val auth: FirebaseAuth?,
) {
  constructor(context: Context) : this(
    context = context.applicationContext,
    db = resolveFirestore(context.applicationContext),
    auth = resolveAuth(context.applicationContext),
  )

  private val appContext = context.applicationContext

  private val keyTitulo = stringPreferencesKey("comunicado_titulo")
  private val keyContenido = stringPreferencesKey("comunicado_contenido")
  private val keyAutorNombre = stringPreferencesKey("comunicado_autor")
  private val keyUpdatedAtMillis = longPreferencesKey("comunicado_updated_millis")
  private val keyFromCloud = booleanPreferencesKey("comunicado_from_cloud")

  /**
   * Respaldo local en DataStore para lectura inmediata incluso sin conexión a internet.
   */
  fun observeLocalComunicado(): Flow<ComunicadoUi> =
    appContext.comunicadoDataStore.data.map { prefs ->
      val titulo = prefs[keyTitulo]
      val contenido = prefs[keyContenido]
      if (titulo.isNullOrBlank() || contenido.isNullOrBlank()) {
        ComunicadoUi()
      } else {
        ComunicadoUi(
          titulo = titulo,
          contenido = contenido,
          autorNombre = prefs[keyAutorNombre] ?: ComunicadoUi.DEFAULT_AUTHOR,
          updatedAtMillis = prefs[keyUpdatedAtMillis] ?: 0L,
          isFromCloud = prefs[keyFromCloud] ?: false,
        )
      }
    }

  /**
   * Listener en tiempo real (addSnapshotListener) sobre iglesia/comunicado_principal.
   */
  fun observeCloudComunicado(): Flow<ComunicadoUi?> = callbackFlow {
    val firestore = db ?: resolveFirestore(appContext)
    if (firestore == null) {
      trySend(null)
      close()
      return@callbackFlow
    }

    val docRef = firestore.collection(COLLECTION_IGLESIA).document(DOC_COMUNICADO_PRINCIPAL)
    val registration =
      docRef.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          handleFirestoreError(error, OperationType.GET, docRef.path)
          close(error)
          return@addSnapshotListener
        }

        if (snapshot != null && snapshot.exists()) {
          val dto =
            snapshot.toObject(
              ComunicadoFirestoreDto::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          if (dto != null && dto.titulo.isNotBlank() && dto.contenido.isNotBlank()) {
            val resolvedTime = (dto.updatedAt ?: dto.createdAt ?: Timestamp.now()).toDate().time
            val comunicado =
              ComunicadoUi(
                titulo = dto.titulo,
                contenido = dto.contenido,
                autorNombre = dto.autorNombre.ifBlank { ComunicadoUi.DEFAULT_AUTHOR },
                updatedAtMillis = resolvedTime,
                isFromCloud = true,
              )
            launch { saveLocalCache(comunicado) }
            trySend(comunicado)
          } else {
            trySend(null)
          }
        } else {
          trySend(null)
        }
      }

    awaitClose { registration.remove() }
  }

  suspend fun publishComunicado(
    titulo: String,
    contenido: String,
    autorNombre: String,
  ): Result<ComunicadoUi> {
    val cleanTitle = titulo.trim()
    val cleanBody = contenido.trim()
    val cleanAuthor = autorNombre.trim().ifBlank { ComunicadoUi.DEFAULT_AUTHOR }
    val docPath = "$COLLECTION_IGLESIA/$DOC_COMUNICADO_PRINCIPAL"

    return try {
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_TITLE_LENGTH) {
        "El título debe tener entre 1 y $MAX_TITLE_LENGTH caracteres."
      }
      require(cleanBody.isNotEmpty() && cleanBody.length <= MAX_BODY_LENGTH) {
        "El contenido debe tener entre 1 y $MAX_BODY_LENGTH caracteres."
      }
      require(cleanAuthor.length <= MAX_AUTHOR_LENGTH) {
        "El nombre del autor no puede exceder $MAX_AUTHOR_LENGTH caracteres."
      }

      val projectId = resolveActiveProjectId(appContext)
      if (isPlaceholderFirebaseConfig(appContext)) {
        error(
          "Este APK usa google-services.json de marcador local (projectId: $projectId). Configura el google-services.json real para guardar en Firebase Console."
        )
      }

      val firestore =
        db
          ?: resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación (revisa google-services.json).")
      val uid = (auth ?: resolveAuth(appContext))?.currentUser?.uid ?: "admin_pin"

      val docRef = firestore.collection(COLLECTION_IGLESIA).document(DOC_COMUNICADO_PRINCIPAL)
      runCatching { firestore.enableNetwork() }
      val existsInCache =
        runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)

      val writeTask =
        if (!existsInCache) {
          val createPayload =
            mapOf(
              "titulo" to cleanTitle,
              "contenido" to cleanBody,
              "autorNombre" to cleanAuthor,
              "authorId" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          docRef.set(createPayload)
        } else {
          val updatePayload =
            mapOf(
              "titulo" to cleanTitle,
              "contenido" to cleanBody,
              "autorNombre" to cleanAuthor,
              "authorId" to uid,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          docRef.update(updatePayload)
        }
      suspendCancellableCoroutine { cont ->
        writeTask
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }

      val published =
        ComunicadoUi(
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

  private suspend fun saveLocalCache(comunicado: ComunicadoUi) {
    appContext.comunicadoDataStore.edit { prefs ->
      prefs[keyTitulo] = comunicado.titulo
      prefs[keyContenido] = comunicado.contenido
      prefs[keyAutorNombre] = comunicado.autorNombre
      prefs[keyUpdatedAtMillis] = comunicado.updatedAtMillis
      prefs[keyFromCloud] = comunicado.isFromCloud
    }
  }

  companion object {
    const val COLLECTION_IGLESIA = "iglesia"
    const val DOC_COMUNICADO_PRINCIPAL = "comunicado_principal"
    const val MAX_TITLE_LENGTH = 160
    const val MAX_BODY_LENGTH = 10000
    const val MAX_AUTHOR_LENGTH = 120

    @Volatile private var configuredFirestore: FirebaseFirestore? = null

    private fun ensureFirebaseInitialized(context: Context): Boolean =
      runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
          FirebaseApp.initializeApp(context)
        }
        FirebaseApp.getApps(context).isNotEmpty()
      }.getOrDefault(false)

    fun resolveFirestore(context: Context): FirebaseFirestore? {
      if (!ensureFirebaseInitialized(context)) return null
      configuredFirestore?.let { return it }
      synchronized(this) {
        configuredFirestore?.let { return it }
        return runCatching {
          val instance = FirebaseFirestore.getInstance()
          runCatching {
            val settings =
              FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            instance.firestoreSettings = settings
          }
          configuredFirestore = instance
          instance
        }.getOrNull()
      }
    }

    fun enableFirestoreNetwork(context: Context) {
      val firestore = resolveFirestore(context) ?: return
      runCatching {
        firestore.enableNetwork().addOnFailureListener { err ->
          if (!isFirestoreOfflineOrTransientError(err)) {
            handleFirestoreError(err, OperationType.WRITE, "enableNetwork")
          }
        }
      }
    }

    fun resolveActiveProjectId(context: Context): String {
      if (!ensureFirebaseInitialized(context)) return "no-inicializado"
      return runCatching { FirebaseApp.getInstance().options.projectId }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: "sin-project-id"
    }

    fun resolveDatabaseId(@Suppress("UNUSED_PARAMETER") context: Context): String = "(default)"

    fun isPlaceholderFirebaseConfig(context: Context): Boolean {
      if (!ensureFirebaseInitialized(context)) return false
      val options = runCatching { FirebaseApp.getInstance().options }.getOrNull() ?: return false
      return options.projectId == "mila-toluca-local-marker" ||
        options.apiKey == "local-build-marker-key"
    }

    fun resolveAuth(context: Context): FirebaseAuth? {
      if (!ensureFirebaseInitialized(context)) return null
      return runCatching { Firebase.auth }.getOrNull()
    }
  }
}
