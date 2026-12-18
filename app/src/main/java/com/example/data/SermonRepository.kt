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
import com.example.model.SpotifyRssParser
import com.example.model.YouTubeRssParser
import com.example.model.buildEmbeddedVideoInfo
import com.example.model.extractChannelIdFromYoutubeHtml
import com.example.model.extraerIdYoutube
import com.example.model.isValidSpotifyRssUrl
import com.example.model.isValidYoutubeChannelId
import com.example.model.normalizeSpotifyRssUrl
import com.example.model.normalizeYoutubeChannelId
import com.example.model.sanitizeFirestoreDocId
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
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
  private val keyYoutubeChannelId = stringPreferencesKey("admin_youtube_channel_id")
  private val keyYoutubeRssSermonsCache = stringPreferencesKey("youtube_rss_sermons_json")
  private val keySpotifyRssUrl = stringPreferencesKey("admin_spotify_rss_url")
  private val keySpotifyRssSermonsCache = stringPreferencesKey("spotify_rss_sermons_json")
  private val keyNotifiedSermonIds = stringSetPreferencesKey("notified_sermon_ids")
  private val keySermonsBaselineSeeded = booleanPreferencesKey("sermons_notif_baseline_seeded")
  private val keyNotifiedPrayerIds = stringSetPreferencesKey("notified_prayer_ids")
  private val keyPrayersBaselineSeeded = booleanPreferencesKey("prayers_notif_baseline_seeded")

  fun observeLocalSermons(): Flow<List<SermonItem>> =
    appContext.sermonesDataStore.data.map { prefs ->
      prefs[keySermonsCache]?.let(::decodeSermons) ?: emptyList()
    }

  fun observeLocalYoutubeRssSermons(): Flow<List<SermonItem>> =
    appContext.sermonesDataStore.data.map { prefs ->
      prefs[keyYoutubeRssSermonsCache]?.let(::decodeSermons) ?: emptyList()
    }

  fun observeLocalSpotifyRssSermons(): Flow<List<SermonItem>> =
    appContext.sermonesDataStore.data.map { prefs ->
      prefs[keySpotifyRssSermonsCache]?.let(::decodeSermons) ?: emptyList()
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
    val prefs = runCatching { appContext.sermonesDataStore.data.first() }.getOrNull()
    val cachedPin =
      prefs?.get(keyCachedMasterPin)?.takeIf { it.matches(Regex("^[0-9]{6}$")) }
        ?: AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS
    val cachedYoutubeChannelId = prefs?.get(keyYoutubeChannelId).orEmpty()
    val cachedSpotifyRssUrl = prefs?.get(keySpotifyRssUrl).orEmpty()

    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    if (firestore != null && !ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
      val cloud =
        runCatching {
          val snap = firestore.collection(COLLECTION_CONFIGURACION).document(DOC_ADMIN_CONFIG).get().await()
          val dto = snap.toObject(AdminConfigFirestoreDto::class.java)
          if (dto != null) {
            val cleanPin =
              dto.pinMaestro.takeIf { it.matches(Regex("^[0-9]{6}$")) } ?: cachedPin
            val cleanChannelId = normalizeYoutubeChannelId(dto.youtubeChannelId)
            val cleanSpotifyRssUrl = normalizeSpotifyRssUrl(dto.spotifyRssUrl)
            appContext.sermonesDataStore.edit {
              it[keyCachedMasterPin] = cleanPin
              it[keyYoutubeChannelId] = cleanChannelId
              it[keySpotifyRssUrl] = cleanSpotifyRssUrl
            }
            AdminConfigData(
              pinMaestro = cleanPin,
              correosAutorizados =
                dto.correosAutorizados.ifEmpty { AdminConfigFirestoreDto.DEFAULT_ADMIN_EMAILS },
              youtubeChannelId = cleanChannelId,
              spotifyRssUrl = cleanSpotifyRssUrl,
            )
          } else null
        }.getOrNull()
      if (cloud != null) return cloud
    }
    return AdminConfigData(
      pinMaestro = cachedPin,
      correosAutorizados = AdminConfigFirestoreDto.DEFAULT_ADMIN_EMAILS,
      youtubeChannelId = cachedYoutubeChannelId,
      spotifyRssUrl = cachedSpotifyRssUrl,
    )
  }

  suspend fun saveAdminConfig(
    pinMaestro: String,
    correosAutorizados: List<String>,
    youtubeChannelId: String = "",
    spotifyRssUrl: String = "",
  ): Result<Unit> {
    val cleanPin = pinMaestro.trim()
    val cleanChannelId = normalizeYoutubeChannelId(youtubeChannelId)
    val cleanSpotifyRssUrl = normalizeSpotifyRssUrl(spotifyRssUrl)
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
      require(isValidYoutubeChannelId(cleanChannelId)) {
        "El ID del canal de YouTube debe comenzar con UC (ej. UCxxxx...) o quedar vacío."
      }
      require(isValidSpotifyRssUrl(cleanSpotifyRssUrl)) {
        "Ingresa un enlace RSS válido de Spotify for Creators (https://...) o déjalo vacío."
      }
      appContext.sermonesDataStore.edit {
        it[keyCachedMasterPin] = cleanPin
        it[keyYoutubeChannelId] = cleanChannelId
        it[keySpotifyRssUrl] = cleanSpotifyRssUrl
        if (cleanSpotifyRssUrl.isBlank()) {
          it.remove(keySpotifyRssSermonsCache)
        }
      }
      val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
      if (firestore != null && !ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        runCatching { firestore.enableNetwork() }
        val payload =
          mapOf(
            "pinMaestro" to cleanPin,
            "correosAutorizados" to cleanEmails,
            "youtubeChannelId" to cleanChannelId,
            "spotifyRssUrl" to cleanSpotifyRssUrl,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        suspendCancellableCoroutine { cont ->
          firestore
            .collection(COLLECTION_CONFIGURACION)
            .document(DOC_ADMIN_CONFIG)
            .set(payload, SetOptions.merge())
            .addOnSuccessListener {
              if (cont.isActive) cont.resume(Unit)
            }
            .addOnFailureListener { err ->
              if (cont.isActive) cont.resumeWithException(err)
            }
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_CONFIGURACION/$DOC_ADMIN_CONFIG")
      Result.failure(e)
    }
  }

  suspend fun syncOfficialYoutubeChannel(
    overrideChannelId: String = "",
    existingCloudSermons: List<SermonItem> = emptyList(),
  ): Result<List<SermonItem>> {
    return try {
      val channelId = resolveOrFetchYoutubeChannelId(overrideChannelId)
      if (!isValidYoutubeChannelId(channelId) || channelId.isBlank()) {
        return Result.failure(
          IllegalStateException("No se pudo obtener el ID del canal de YouTube (@milatoluca).")
        )
      }

      val xmlText =
        withContext(Dispatchers.IO) {
          fetchUrlText("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
        }
      val parsed = YouTubeRssParser.parseFeedXml(xmlText)
      if (parsed.isNotEmpty()) {
        appContext.sermonesDataStore.edit { prefs ->
          prefs[keyYoutubeRssSermonsCache] = encodeSermons(parsed)
        }
        syncYoutubeSermonsToFirestore(parsed, existingCloudSermons)
      }
      Result.success(parsed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun resolveOrFetchYoutubeChannelId(overrideChannelId: String): String {
    val cleanOverride = normalizeYoutubeChannelId(overrideChannelId)
    if (cleanOverride.isNotBlank() && isValidYoutubeChannelId(cleanOverride)) {
      appContext.sermonesDataStore.edit { prefs ->
        prefs[keyYoutubeChannelId] = cleanOverride
      }
      return cleanOverride
    }

    val cached =
      runCatching { appContext.sermonesDataStore.data.first()[keyYoutubeChannelId].orEmpty() }
        .getOrDefault("")
    if (cached.isNotBlank() && isValidYoutubeChannelId(cached)) {
      return cached
    }

    val html = withContext(Dispatchers.IO) { fetchUrlText(OFFICIAL_YOUTUBE_HANDLE_URL) }
    val discovered =
      extractChannelIdFromYoutubeHtml(html)
        ?: error("No se encontró el channelId UC... en $OFFICIAL_YOUTUBE_HANDLE_URL.")
    appContext.sermonesDataStore.edit { prefs ->
      prefs[keyYoutubeChannelId] = discovered
    }
    return discovered
  }

  private fun fetchUrlText(urlString: String, sourceName: String = "YouTube"): String {
    val endpoint = URL(urlString)
    val conn =
      (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        instanceFollowRedirects = true
        connectTimeout = 12_000
        readTimeout = 12_000
        setRequestProperty(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36",
        )
        setRequestProperty("Accept-Language", "es-MX,es;q=0.9,en;q=0.8")
      }
    return try {
      val code = conn.responseCode
      if (code !in 200..299) {
        error("No se pudo conectar con $sourceName (HTTP $code).")
      }
      conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
      conn.disconnect()
    }
  }

  suspend fun syncSpotifyRssFeed(
    rssUrlOverride: String = "",
    existingCloudSermons: List<SermonItem> = emptyList(),
  ): Result<List<SermonItem>> {
    return try {
      val cachedUrl =
        runCatching { appContext.sermonesDataStore.data.first()[keySpotifyRssUrl].orEmpty() }
          .getOrDefault("")
      val resolvedUrl = normalizeSpotifyRssUrl(rssUrlOverride).ifBlank { normalizeSpotifyRssUrl(cachedUrl) }
      if (resolvedUrl.isBlank()) {
        appContext.sermonesDataStore.edit { prefs ->
          prefs.remove(keySpotifyRssSermonsCache)
        }
        return Result.success(emptyList())
      }
      if (!isValidSpotifyRssUrl(resolvedUrl)) {
        return Result.failure(
          IllegalArgumentException("El enlace RSS de Spotify for Creators no es válido.")
        )
      }

      val xmlText =
        withContext(Dispatchers.IO) {
          fetchUrlText(resolvedUrl, sourceName = "Spotify for Creators RSS")
        }
      val parsed = SpotifyRssParser.parseFeedXml(xmlText)
      appContext.sermonesDataStore.edit { prefs ->
        prefs[keySpotifyRssUrl] = resolvedUrl
        prefs[keySpotifyRssSermonsCache] = encodeSermons(parsed)
      }
      if (parsed.isNotEmpty()) {
        syncSpotifySermonsToFirestore(parsed, existingCloudSermons)
      }
      Result.success(parsed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun syncSpotifySermonsToFirestore(
    rssItems: List<SermonItem>,
    existingCloudSermons: List<SermonItem>,
  ) {
    if (rssItems.isEmpty() || ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) return
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext) ?: return
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid ?: "spotify_rss"

    val existingIds = existingCloudSermons.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }.toHashSet()
    val existingAudioUrls =
      existingCloudSermons
        .flatMap { listOf(it.urlEmbed.trim().lowercase(Locale.ROOT), it.urlOriginal.trim().lowercase(Locale.ROOT)) }
        .filter { it.isNotBlank() }
        .toHashSet()

    val nowMillis = System.currentTimeMillis()
    runCatching { firestore.enableNetwork() }

    for (item in rssItems) {
      val docId = item.id.ifBlank { sanitizeFirestoreDocId(item.guid.ifBlank { item.urlEmbed }, prefix = "sp_") }
      val audioKey = item.urlEmbed.trim().lowercase(Locale.ROOT)
      if (docId.isBlank() || docId in existingIds || (audioKey.isNotBlank() && audioKey in existingAudioUrls)) {
        continue
      }

      val alreadyExistsInServer =
        runCatching {
          firestore.collection(COLLECTION_PREDICAS).document(docId).get().await().exists()
        }.getOrNull()
      if (alreadyExistsInServer == true) continue

      val fechaValue = Timestamp(Date(minOf(item.fechaMillis, nowMillis)))
      val payload =
        hashMapOf<String, Any>(
          "titulo" to item.titulo.take(MAX_TITLE_LENGTH),
          "predicador" to item.predicador.ifBlank { "Lazos de amor" }.take(MAX_PREACHER_LENGTH),
          "serie" to item.serie.take(MAX_SERIES_LENGTH),
          "fecha" to fechaValue,
          "plataforma" to "spotify_audio",
          "tipo" to "spotify_audio",
          "url_original" to item.urlOriginal.take(MAX_URL_LENGTH),
          "url_embed" to item.urlEmbed.take(MAX_URL_LENGTH),
          "es_en_vivo" to false,
          "notas" to item.notas.take(MAX_NOTES_LENGTH),
          "authorId" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val writeResult =
        runCatching {
          suspendCancellableCoroutine<Unit> { cont ->
            firestore
              .collection(COLLECTION_PREDICAS)
              .document(docId)
              .set(payload, SetOptions.merge())
              .addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
              .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
          }
        }
      if (writeResult.isFailure) {
        val err = writeResult.exceptionOrNull()
        val isPermDenied =
          err is com.google.firebase.firestore.FirebaseFirestoreException &&
            err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        if (isPermDenied) break
      }
    }
  }

  private suspend fun syncYoutubeSermonsToFirestore(
    rssItems: List<SermonItem>,
    existingCloudSermons: List<SermonItem>,
  ) {
    if (rssItems.isEmpty() || ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) return
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext) ?: return
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid ?: "youtube_rss"

    val existingVideoIds =
      existingCloudSermons
        .flatMap { sermon ->
          listOfNotNull(
            sermon.id.takeIf { it.isNotBlank() },
            extraerIdYoutube(sermon.urlOriginal),
            extraerIdYoutube(sermon.urlEmbed),
          )
        }
        .toHashSet()

    val nowMillis = System.currentTimeMillis()
    runCatching { firestore.enableNetwork() }

    for (item in rssItems) {
      val videoId = extraerIdYoutube(item.urlOriginal)?.trim().orEmpty()
      if (videoId.isBlank() || videoId in existingVideoIds) continue

      val alreadyExistsInServer =
        runCatching {
          firestore.collection(COLLECTION_PREDICAS).document(videoId).get().await().exists()
        }.getOrNull()
      if (alreadyExistsInServer == true) continue

      val fechaValue = Timestamp(Date(minOf(item.fechaMillis, nowMillis)))
      val payload =
        hashMapOf<String, Any>(
          "titulo" to item.titulo.take(MAX_TITLE_LENGTH),
          "predicador" to item.predicador.ifBlank { "Lazos de amor" }.take(MAX_PREACHER_LENGTH),
          "serie" to item.serie.take(MAX_SERIES_LENGTH),
          "fecha" to fechaValue,
          "plataforma" to "youtube",
          "url_original" to item.urlOriginal.take(MAX_URL_LENGTH),
          "url_embed" to item.urlEmbed.take(MAX_URL_LENGTH),
          "es_en_vivo" to false,
          "notas" to item.notas.take(MAX_NOTES_LENGTH),
          "authorId" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val writeResult =
        runCatching {
          suspendCancellableCoroutine<Unit> { cont ->
            firestore
              .collection(COLLECTION_PREDICAS)
              .document(videoId)
              .set(payload, SetOptions.merge())
              .addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
              .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
          }
        }
      // Si un congregante sin sesión admin recibe PERMISSION_DENIED, conservamos los videos en DataStore sin bloquear la pantalla.
      if (writeResult.isFailure) {
        val err = writeResult.exceptionOrNull()
        val isPermDenied =
          err is com.google.firebase.firestore.FirebaseFirestoreException &&
            err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        if (isPermDenied) break
      }
    }
  }

  /**
   * Escucha en tiempo real la colección "predicas" mediante addSnapshotListener
   * sin exigir inicio de sesión con Google a los congregantes.
   */
  fun observeCloudSermons(): Flow<List<SermonItem>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    if (firestore == null) {
      close()
      return@callbackFlow
    }

    val query = firestore.collection(COLLECTION_PREDICAS)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          handleFirestoreError(error, OperationType.LIST, COLLECTION_PREDICAS)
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

    return try {
      runCatching { firestore.enableNetwork() }
      val snapshot =
        firestore
          .collection(COLLECTION_PREDICAS)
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
    fechaMillis: Long = System.currentTimeMillis(),
  ): Result<Pair<SermonItem, String>> {
    val cleanTitle = titulo.trim()
    val cleanPreacher = predicador.trim()
    val cleanSeries = serie.trim()
    val cleanNotes = notas.trim()
    val embedInfo = buildEmbeddedVideoInfo(urlOriginal)
    val nowMillis = System.currentTimeMillis()
    val resolvedFechaMillis = if (fechaMillis > 0L) fechaMillis else nowMillis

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
        "Ingresa un enlace válido de YouTube, Facebook o audio (https://...)."
      }
      require(cleanNotes.length <= MAX_NOTES_LENGTH) {
        "Las notas no pueden exceder $MAX_NOTES_LENGTH caracteres."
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

      val fechaFirestoreValue: Any =
        if (abs(nowMillis - resolvedFechaMillis) <= 300_000L) {
          FieldValue.serverTimestamp()
        } else {
          Timestamp(Date(minOf(resolvedFechaMillis, nowMillis)))
        }

      val payload =
        mapOf(
          "titulo" to cleanTitle,
          "predicador" to cleanPreacher,
          "serie" to cleanSeries,
          "fecha" to fechaFirestoreValue,
          "plataforma" to embedInfo.plataforma,
          "url_original" to embedInfo.urlOriginal,
          "url_embed" to embedInfo.urlEmbed,
          "es_en_vivo" to esEnVivo,
          "notas" to cleanNotes,
          "authorId" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      runCatching { firestore.enableNetwork() }
      val createdId =
        suspendCancellableCoroutine { cont ->
          firestore
            .collection(COLLECTION_PREDICAS)
            .add(payload)
            .addOnSuccessListener { docRef ->
              if (cont.isActive) cont.resume(docRef.id)
            }
            .addOnFailureListener { err ->
              if (cont.isActive) cont.resumeWithException(err)
            }
        }

      val created =
        SermonItem(
          id = createdId,
          titulo = cleanTitle,
          predicador = cleanPreacher,
          serie = cleanSeries,
          fechaMillis = resolvedFechaMillis,
          plataforma = embedInfo.plataforma,
          urlOriginal = embedInfo.urlOriginal,
          urlEmbed = embedInfo.urlEmbed,
          esEnVivo = esEnVivo,
          notas = cleanNotes,
          authorId = uid,
        )
      Result.success(created to projectId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, COLLECTION_PREDICAS)
      Result.failure(e)
    }
  }

  suspend fun toggleLiveStatus(sermonId: String, esEnVivo: Boolean): Result<Unit> {
    val docPath = "$COLLECTION_PREDICAS/$sermonId"
    return try {
      require(sermonId.isNotBlank()) { "ID de prédica inválido." }
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
        error("Este APK usa google-services.json de marcador local (projectId: $projectId).")
      }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")

      runCatching { firestore.enableNetwork() }
      suspendCancellableCoroutine { cont ->
        firestore
          .collection(COLLECTION_PREDICAS)
          .document(sermonId)
          .update(
            mapOf(
              "es_en_vivo" to esEnVivo,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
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
        "Ingresa una URL válida de YouTube, Facebook o audio."
      }
      require(cleanNotes.length <= MAX_NOTES_LENGTH) {
        "Las notas no pueden exceder $MAX_NOTES_LENGTH caracteres."
      }
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
        error("Este APK usa google-services.json de marcador local (projectId: $projectId).")
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")

      runCatching { firestore.enableNetwork() }
      suspendCancellableCoroutine { cont ->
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
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSermon(sermonId: String): Result<Unit> {
    val docPath = "$COLLECTION_PREDICAS/$sermonId"
    return try {
      require(sermonId.isNotBlank()) { "ID de prédica inválido." }
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
        error("Este APK usa google-services.json de marcador local (projectId: $projectId).")
      }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")

      runCatching { firestore.enableNetwork() }
      suspendCancellableCoroutine { cont ->
        firestore
          .collection(COLLECTION_PREDICAS)
          .document(sermonId)
          .delete()
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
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
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
        error("Este APK usa google-services.json de marcador local (projectId: $projectId).")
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
      suspendCancellableCoroutine { cont ->
        firestore
          .collection(COLLECTION_PETICIONES)
          .document(peticionId)
          .set(payload)
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePrayerRequest(peticionId: String): Result<Unit> {
    val docPath = "$COLLECTION_PETICIONES/$peticionId"
    return try {
      require(peticionId.isNotBlank()) { "ID inválido." }
      if (ComunicadoRepository.isPlaceholderFirebaseConfig(appContext)) {
        val projectId = ComunicadoRepository.resolveActiveProjectId(appContext)
        error("Este APK usa google-services.json de marcador local (projectId: $projectId).")
      }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible.")
      runCatching { firestore.enableNetwork() }
      suspendCancellableCoroutine { cont ->
        firestore
          .collection(COLLECTION_PETICIONES)
          .document(peticionId)
          .delete()
          .addOnSuccessListener {
            if (cont.isActive) cont.resume(Unit)
          }
          .addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
          }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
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

    val resolvedPlatform =
      when {
        dto.tipo.equals("spotify_audio", ignoreCase = true) -> "spotify_audio"
        dto.plataforma.isNotBlank() -> dto.plataforma
        else -> info?.plataforma ?: "youtube"
      }

    return SermonItem(
      id = doc.id,
      titulo = dto.titulo,
      predicador = dto.predicador.ifBlank { "Lazos de amor" },
      serie = dto.serie,
      fechaMillis = resolvedMillis,
      plataforma = resolvedPlatform,
      tipo = dto.tipo,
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
          .put("tipo", item.tipo)
          .put("urlOriginal", item.urlOriginal)
          .put("urlEmbed", item.urlEmbed)
          .put("esEnVivo", item.esEnVivo)
          .put("notas", item.notas)
          .put("authorId", item.authorId)
          .put("thumbnailUrl", item.thumbnailUrl)
          .put("guid", item.guid)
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
            tipo = obj.optString("tipo", ""),
            urlOriginal = obj.optString("urlOriginal", ""),
            urlEmbed = obj.optString("urlEmbed", ""),
            esEnVivo = obj.optBoolean("esEnVivo", false),
            notas = obj.optString("notas", ""),
            authorId = obj.optString("authorId", ""),
            thumbnailUrl = obj.optString("thumbnailUrl", ""),
            guid = obj.optString("guid", ""),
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
    const val OFFICIAL_YOUTUBE_HANDLE_URL = "https://www.youtube.com/@milatoluca"
    const val COLLECTION_PREDICAS = "predicas"
    const val COLLECTION_PETICIONES = "peticiones_oracion"
    const val COLLECTION_CONFIGURACION = "configuracion"
    const val COLLECTION_ADMINS = "admins"
    const val DOC_ADMIN_CONFIG = "admin"
    const val SERVER_CONFIRM_TIMEOUT_MS = 25_000L
    const val MAX_TITLE_LENGTH = 160
    const val MAX_PREACHER_LENGTH = 120
    const val MAX_SERIES_LENGTH = 100
    const val MAX_URL_LENGTH = 1000
    const val MAX_NOTES_LENGTH = 5000
  }
}
