package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChatPastoralFirestoreDto
import com.example.model.DEFAULT_CONGREGANTE_NAME
import com.example.model.DEFAULT_PASTOR_NAME
import com.example.model.EMISOR_CONGREGANTE
import com.example.model.EMISOR_PASTOR
import com.example.model.MensajePastoralFirestoreDto
import com.example.model.PastoralChatIdentity
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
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
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private val Context.pastoralChatDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "mila_pastoral_chat_prefs")

class PastoralChatRepository(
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
  private val keyChatId = stringPreferencesKey("pastoral_chat_id")
  private val keyCongregantName = stringPreferencesKey("pastoral_congregant_name")
  private val keyNotifiedPastorMsgIds = stringSetPreferencesKey("notified_pastor_msg_ids")
  private val keyNotifiedAdminThreadEvents = stringSetPreferencesKey("notified_admin_thread_events")
  private val keyAdminInboxBaselineSeeded = booleanPreferencesKey("admin_inbox_notif_baseline_seeded")

  fun observeLocalIdentity(): Flow<PastoralChatIdentity> =
    appContext.pastoralChatDataStore.data.map { prefs ->
      PastoralChatIdentity(
        chatId = prefs[keyChatId].orEmpty(),
        congregantName = prefs[keyCongregantName].orEmpty(),
      )
    }

  /**
   * Garantiza que exista un chat_id único persistido en DataStore para este dispositivo.
   */
  suspend fun getOrCreateIdentity(defaultName: String = ""): PastoralChatIdentity {
    var resolved = PastoralChatIdentity()
    appContext.pastoralChatDataStore.edit { prefs ->
      val existingId = prefs[keyChatId]?.trim().orEmpty()
      val chatId =
        if (existingId.isNotBlank()) {
          existingId
        } else {
          "chat_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        }
      prefs[keyChatId] = chatId

      val existingName = prefs[keyCongregantName]?.trim().orEmpty()
      val finalName =
        if (existingName.isNotBlank()) {
          existingName
        } else {
          defaultName.trim().take(MAX_NAME_LENGTH).also { candidate ->
            if (candidate.isNotBlank()) {
              prefs[keyCongregantName] = candidate
            }
          }
        }
      resolved = PastoralChatIdentity(chatId = chatId, congregantName = finalName)
    }
    return resolved
  }

  suspend fun saveCongregantName(name: String): PastoralChatIdentity {
    val clean = name.trim().take(MAX_NAME_LENGTH)
    var updated = getOrCreateIdentity()
    appContext.pastoralChatDataStore.edit { prefs ->
      if (clean.isBlank()) {
        prefs.remove(keyCongregantName)
      } else {
        prefs[keyCongregantName] = clean
      }
      updated = PastoralChatIdentity(chatId = prefs[keyChatId].orEmpty(), congregantName = clean)
    }
    return updated
  }

  /**
   * Registra IDs de mensajes del pastor ya notificados y devuelve únicamente los nuevos.
   */
  suspend fun claimUnnotifiedPastorMessages(messages: List<PastoralChatMessage>): List<PastoralChatMessage> {
    val pastorMessages = messages.filter { it.isFromPastor && it.id.isNotBlank() }
    if (pastorMessages.isEmpty()) return emptyList()
    val newlyDetected = mutableListOf<PastoralChatMessage>()
    appContext.pastoralChatDataStore.edit { prefs ->
      val seen = prefs[keyNotifiedPastorMsgIds].orEmpty()
      val updated = seen.toMutableSet()
      pastorMessages.forEach { msg ->
        if (msg.id !in seen) {
          newlyDetected.add(msg)
          updated.add(msg.id)
        }
      }
      if (newlyDetected.isNotEmpty()) {
        prefs[keyNotifiedPastorMsgIds] = updated.toList().takeLast(200).toSet()
      }
    }
    return newlyDetected
  }

  /**
   * Marca mensajes existentes del pastor como vistos localmente para no disparar notificaciones
   * repetidas cuando el congregante tiene la pantalla de chat abierta.
   */
  suspend fun markPastorMessagesNotified(messages: List<PastoralChatMessage>) {
    val ids = messages.filter { it.isFromPastor && it.id.isNotBlank() }.map { it.id }
    if (ids.isEmpty()) return
    appContext.pastoralChatDataStore.edit { prefs ->
      val updated = prefs[keyNotifiedPastorMsgIds].orEmpty().toMutableSet()
      if (updated.addAll(ids)) {
        prefs[keyNotifiedPastorMsgIds] = updated.toList().takeLast(200).toSet()
      }
    }
  }

  /**
   * Registra en DataStore los hilos con mensajes nuevos del congregante ya notificados
   * para dispositivos con sesión pastoral activa y evita alertas duplicadas.
   */
  suspend fun claimUnnotifiedAdminThreads(
    threads: List<PastoralChatThread>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<PastoralChatThread> {
    val unreadThreads =
      threads.filter {
        it.noLeidoAdmin &&
          !it.archivado &&
          it.chatId.isNotBlank() &&
          it.ultimoMensaje.isNotBlank()
      }
    val newlyDetected = mutableListOf<PastoralChatThread>()
    appContext.pastoralChatDataStore.edit { prefs ->
      val hasBaseline = prefs[keyAdminInboxBaselineSeeded] ?: false
      val seen = prefs[keyNotifiedAdminThreadEvents].orEmpty()
      val updated = seen.toMutableSet()

      if (!hasBaseline) {
        prefs[keyAdminInboxBaselineSeeded] = true
        if (unreadThreads.isNotEmpty()) {
          val sorted = unreadThreads.sortedByDescending { it.fechaActualizacionMillis }
          val newest = sorted.first()
          val newestKey = adminThreadEventKey(newest)
          val oneHourMs = TimeUnit.HOURS.toMillis(1)
          if (newestKey !in seen && newest.fechaActualizacionMillis >= nowMillis - oneHourMs) {
            newlyDetected.add(newest)
          }
          sorted.forEach { updated.add(adminThreadEventKey(it)) }
          prefs[keyNotifiedAdminThreadEvents] = updated.toList().takeLast(200).toSet()
        }
      } else {
        unreadThreads.forEach { thread ->
          val key = adminThreadEventKey(thread)
          if (key !in seen) {
            newlyDetected.add(thread)
            updated.add(key)
          }
        }
        if (newlyDetected.isNotEmpty()) {
          prefs[keyNotifiedAdminThreadEvents] = updated.toList().takeLast(200).toSet()
        }
      }
    }
    return newlyDetected
  }

  suspend fun markAdminThreadsNotified(threads: List<PastoralChatThread>) {
    val keys =
      threads
        .filter { it.noLeidoAdmin && !it.archivado && it.chatId.isNotBlank() && it.ultimoMensaje.isNotBlank() }
        .map(::adminThreadEventKey)
    if (keys.isEmpty()) return
    appContext.pastoralChatDataStore.edit { prefs ->
      val updated = prefs[keyNotifiedAdminThreadEvents].orEmpty().toMutableSet()
      if (updated.addAll(keys)) {
        prefs[keyNotifiedAdminThreadEvents] = updated.toList().takeLast(200).toSet()
      }
    }
  }

  private fun adminThreadEventKey(thread: PastoralChatThread): String =
    "${thread.chatId}_${thread.fechaActualizacionMillis}_${thread.ultimoMensaje.hashCode()}"

  fun observeCongregantThread(chatId: String): Flow<PastoralChatThread?> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank() || chatId.isBlank()) {
      trySend(null)
      close()
      return@callbackFlow
    }

    val docRef = firestore.collection(COLLECTION_CHATS).document(chatId)
    val registration =
      docRef.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.GET, "$COLLECTION_CHATS/$chatId")
          }
          close(error)
          return@addSnapshotListener
        }
        val thread = snapshot?.takeIf { it.exists() }?.let(::mapDocumentToThread)
        trySend(thread)
      }

    awaitClose { registration.remove() }
  }

  fun observeCongregantMessages(chatId: String): Flow<List<PastoralChatMessage>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank() || chatId.isBlank()) {
      trySend(emptyList())
      close()
      return@callbackFlow
    }

    // Filtro whereEqualTo("ownerUid", uid) alineado 1:1 con firestore.rules (sin índice compuesto)
    val query =
      firestore
        .collection(COLLECTION_CHATS)
        .document(chatId)
        .collection(SUBCOLLECTION_MENSAJES)
        .whereEqualTo("ownerUid", uid)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(
              error,
              OperationType.LIST,
              "$COLLECTION_CHATS/$chatId/$SUBCOLLECTION_MENSAJES",
            )
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull(::mapDocumentToMessage)
            ?.sortedBy { it.timestampMillis }
            .orEmpty()
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  fun observeAdminThreads(): Flow<List<PastoralChatThread>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank()) {
      close()
      return@callbackFlow
    }

    val query =
      firestore
        .collection(COLLECTION_CHATS)
        .orderBy("fecha_actualizacion", Query.Direction.DESCENDING)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_CHATS)
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull(::mapDocumentToThread)
            ?.sortedByDescending { it.fechaActualizacionMillis }
            .orEmpty()
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  fun observeAdminMessages(chatId: String): Flow<List<PastoralChatMessage>> = callbackFlow {
    val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext)
    val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
    val uid = firebaseAuth?.currentUser?.uid
    if (firestore == null || firebaseAuth == null || uid.isNullOrBlank() || chatId.isBlank()) {
      trySend(emptyList())
      close()
      return@callbackFlow
    }

    val query =
      firestore
        .collection(COLLECTION_CHATS)
        .document(chatId)
        .collection(SUBCOLLECTION_MENSAJES)
        .orderBy("timestamp", Query.Direction.ASCENDING)

    val registration =
      query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          if (isFirestoreOfflineOrTransientError(error)) {
            return@addSnapshotListener
          }
          if (firebaseAuth.currentUser?.uid == uid) {
            handleFirestoreError(
              error,
              OperationType.LIST,
              "$COLLECTION_CHATS/$chatId/$SUBCOLLECTION_MENSAJES",
            )
          }
          close(error)
          return@addSnapshotListener
        }

        val items =
          snapshot?.documents
            ?.mapNotNull(::mapDocumentToMessage)
            ?.sortedBy { it.timestampMillis }
            .orEmpty()
        trySend(items)
      }

    awaitClose { registration.remove() }
  }

  suspend fun sendCongregantMessage(
    chatId: String,
    congregantName: String,
    text: String,
    threadExists: Boolean,
  ): Result<Unit> {
    val cleanText = text.trim()
    val cleanName = congregantName.trim().ifBlank { DEFAULT_CONGREGANTE_NAME }.take(MAX_NAME_LENGTH)
    val docPath = "$COLLECTION_CHATS/$chatId"

    return try {
      require(chatId.isNotBlank()) { "No se encontró el identificador del chat." }
      require(cleanText.isNotEmpty() && cleanText.length <= MAX_MESSAGE_LENGTH) {
        "Escribe un mensaje de entre 1 y $MAX_MESSAGE_LENGTH caracteres."
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      val uid =
        firebaseAuth?.currentUser?.uid
          ?: error("Inicia sesión con tu cuenta Google para escribir al equipo pastoral.")
      runCatching { firestore.enableNetwork() }

      val threadRef = firestore.collection(COLLECTION_CHATS).document(chatId)
      val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val messageRef = threadRef.collection(SUBCOLLECTION_MENSAJES).document(messageId)
      val preview = cleanText.take(MAX_PREVIEW_LENGTH)

      val shouldCreate = !threadExists

      val batch = firestore.batch()
      if (shouldCreate) {
        val threadPayload =
          mapOf(
            "chat_id" to chatId,
            "ownerUid" to uid,
            "nombre_congregante" to cleanName,
            "ultimo_mensaje" to preview,
            "fecha_actualizacion" to FieldValue.serverTimestamp(),
            "no_leido_admin" to true,
            "no_leido_congregante" to false,
            "archivado" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        batch.set(threadRef, threadPayload)
      } else {
        val threadUpdate =
          mapOf(
            "nombre_congregante" to cleanName,
            "ultimo_mensaje" to preview,
            "fecha_actualizacion" to FieldValue.serverTimestamp(),
            "no_leido_admin" to true,
            "no_leido_congregante" to false,
            "archivado" to false,
          )
        batch.update(threadRef, threadUpdate)
      }

      val messagePayload =
        mapOf(
          "ownerUid" to uid,
          "texto" to cleanText,
          "emisor" to EMISOR_CONGREGANTE,
          "nombre_emisor" to cleanName,
          "timestamp" to FieldValue.serverTimestamp(),
        )
      batch.set(messageRef, messagePayload)

      // Con PersistentCacheSettings, commit() escribe de inmediato en caché local y sincroniza
      // automáticamente en segundo plano aunque el cliente esté sincronizando o sin conexión.
      val commitTask = batch.commit()
      commitTask.addOnSuccessListener {
        // Confirmado en Firestore
      }
      commitTask.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.WRITE, docPath)
        }
      }
      withTimeoutOrNull(1800L) { commitTask.await() }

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

  suspend fun sendPastorReply(
    thread: PastoralChatThread,
    text: String,
    pastorDisplayName: String = DEFAULT_PASTOR_NAME,
  ): Result<Unit> {
    val cleanText = text.trim()
    val cleanPastorName = pastorDisplayName.trim().ifBlank { DEFAULT_PASTOR_NAME }.take(MAX_NAME_LENGTH)
    val docPath = "$COLLECTION_CHATS/${thread.chatId}"

    return try {
      require(thread.chatId.isNotBlank() && thread.ownerUid.isNotBlank()) {
        "Conversación inválida."
      }
      require(cleanText.isNotEmpty() && cleanText.length <= MAX_MESSAGE_LENGTH) {
        "Escribe una respuesta de entre 1 y $MAX_MESSAGE_LENGTH caracteres."
      }

      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid
        ?: error("Conecta tu cuenta Google pastoral para responder.")
      runCatching { firestore.enableNetwork() }

      val threadRef = firestore.collection(COLLECTION_CHATS).document(thread.chatId)
      val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val messageRef = threadRef.collection(SUBCOLLECTION_MENSAJES).document(messageId)
      val preview = cleanText.take(MAX_PREVIEW_LENGTH)

      val batch = firestore.batch()
      batch.set(
        messageRef,
        mapOf(
          "ownerUid" to thread.ownerUid,
          "texto" to cleanText,
          "emisor" to EMISOR_PASTOR,
          "nombre_emisor" to cleanPastorName,
          "timestamp" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        threadRef,
        mapOf(
          "ultimo_mensaje" to preview,
          "fecha_actualizacion" to FieldValue.serverTimestamp(),
          "no_leido_admin" to false,
          "no_leido_congregante" to true,
          "archivado" to false,
        ),
      )
      val commitTask = batch.commit()
      commitTask.addOnSuccessListener {
        // Confirmado en Firestore
      }
      commitTask.addOnFailureListener { err ->
        if (!isFirestoreOfflineOrTransientError(err)) {
          handleFirestoreError(err, OperationType.WRITE, docPath)
        }
      }
      withTimeoutOrNull(1800L) { commitTask.await() }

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

  suspend fun markThreadReadByAdmin(chatId: String): Result<Unit> {
    val docPath = "$COLLECTION_CHATS/$chatId"
    return try {
      if (chatId.isBlank()) return Result.success(Unit)
      val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext) ?: return Result.success(Unit)
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      if (firebaseAuth?.currentUser?.uid.isNullOrBlank()) return Result.success(Unit)
      runCatching { firestore.enableNetwork() }
      val task =
        firestore
          .collection(COLLECTION_CHATS)
          .document(chatId)
          .update(
            mapOf(
              "no_leido_admin" to false,
              "fecha_actualizacion" to FieldValue.serverTimestamp(),
            )
          )
      withTimeoutOrNull(1500L) { task.await() }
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

  suspend fun markThreadReadByCongregant(chatId: String): Result<Unit> {
    val docPath = "$COLLECTION_CHATS/$chatId"
    return try {
      if (chatId.isBlank()) return Result.success(Unit)
      val firestore = db ?: ComunicadoRepository.resolveFirestore(appContext) ?: return Result.success(Unit)
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      if (firebaseAuth?.currentUser?.uid.isNullOrBlank()) return Result.success(Unit)
      runCatching { firestore.enableNetwork() }
      val task =
        firestore
          .collection(COLLECTION_CHATS)
          .document(chatId)
          .update(
            mapOf(
              "no_leido_congregante" to false,
              "fecha_actualizacion" to FieldValue.serverTimestamp(),
            )
          )
      withTimeoutOrNull(1500L) { task.await() }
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

  suspend fun setThreadArchived(chatId: String, archived: Boolean): Result<Unit> {
    val docPath = "$COLLECTION_CHATS/$chatId"
    return try {
      require(chatId.isNotBlank()) { "Conversación inválida." }
      val firestore =
        db
          ?: ComunicadoRepository.resolveFirestore(appContext)
          ?: error("Firebase no está disponible en esta compilación.")
      val firebaseAuth = auth ?: ComunicadoRepository.resolveAuth(appContext)
      firebaseAuth?.currentUser?.uid ?: error("Conecta tu cuenta Google pastoral.")
      runCatching { firestore.enableNetwork() }

      val task =
        firestore
          .collection(COLLECTION_CHATS)
          .document(chatId)
          .update(
            mapOf(
              "archivado" to archived,
              "no_leido_admin" to false,
              "fecha_actualizacion" to FieldValue.serverTimestamp(),
            )
          )
      withTimeoutOrNull(1800L) { task.await() }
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

  private fun mapDocumentToThread(doc: DocumentSnapshot): PastoralChatThread? {
    val dto =
      runCatching {
        doc.toObject(
          ChatPastoralFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull() ?: return null

    if (dto.ownerUid.isBlank()) return null

    return PastoralChatThread(
      chatId = dto.chatId.ifBlank { doc.id },
      ownerUid = dto.ownerUid,
      nombreCongregante = dto.nombreCongregante.ifBlank { DEFAULT_CONGREGANTE_NAME },
      ultimoMensaje = dto.ultimoMensaje,
      fechaActualizacionMillis = dto.fechaActualizacion?.toDate()?.time ?: 0L,
      noLeidoAdmin = dto.noLeidoAdmin,
      noLeidoCongregante = dto.noLeidoCongregante,
      archivado = dto.archivado,
      createdAtMillis = dto.createdAt?.toDate()?.time ?: dto.fechaActualizacion?.toDate()?.time ?: 0L,
    )
  }

  private fun mapDocumentToMessage(doc: DocumentSnapshot): PastoralChatMessage? {
    val dto =
      runCatching {
        doc.toObject(
          MensajePastoralFirestoreDto::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }.getOrNull() ?: return null

    if (dto.texto.isBlank()) return null

    return PastoralChatMessage(
      id = doc.id,
      ownerUid = dto.ownerUid,
      texto = dto.texto,
      emisor = dto.emisor.ifBlank { EMISOR_CONGREGANTE },
      nombreEmisor =
        dto.nombreEmisor.ifBlank {
          if (dto.emisor == EMISOR_PASTOR) DEFAULT_PASTOR_NAME else DEFAULT_CONGREGANTE_NAME
        },
      timestampMillis = dto.timestamp?.toDate()?.time ?: 0L,
    )
  }

  companion object {
    const val COLLECTION_CHATS = "chats_pastorales"
    const val SUBCOLLECTION_MENSAJES = "mensajes"
    const val MAX_NAME_LENGTH = 100
    const val MAX_MESSAGE_LENGTH = 2000
    const val MAX_PREVIEW_LENGTH = 500
  }
}
