package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.MoodCitationResolver
import com.example.model.MoodEmotion
import com.example.model.MoodOfflineFallbackStore
import com.example.model.PastoralWordResult
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MoodWordViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

sealed interface MoodGenerationUiState {
  data object Idle : MoodGenerationUiState
  data object Loading : MoodGenerationUiState
  data class Success(val result: PastoralWordResult) : MoodGenerationUiState
  data class Error(val message: String) : MoodGenerationUiState
}

data class MoodScreenState(
  val selectedEmotion: MoodEmotion? = MoodEmotion.ANSIOSO,
  val customFeelingText: String = "",
  val lastShownCitation: String? = null,
  val generationState: MoodGenerationUiState = MoodGenerationUiState.Idle,
)

class MoodWordViewModel(application: Application) : AndroidViewModel(application) {
  private val _uiState = MutableStateFlow(MoodScreenState())
  val uiState: StateFlow<MoodScreenState> = _uiState.asStateFlow()
  private val recentCitations = mutableListOf<String>()

  private val pastoralSystemInstruction = content {
    text(
      "Eres un consejero cristiano cálido, empático y pastoral de la iglesia Lazos de amor en México. " +
        "Respondes SIEMPRE en español natural de México y Latinoamérica (usa trato cercano 'tú' o 'ustedes'; " +
        "NUNCA uses 'vosotros', 'estéis', 'vuestro', 'os', 'venid' ni modismos de España). " +
        "Entrega únicamente JSON válido siguiendo el esquema solicitado: " +
        "1) versiculoTexto: cita bíblica fiel en versión Nueva Traducción Viviente (NTV) o Nueva Versión Internacional (NVI) en español latinoamericano, " +
        "2) versiculoCita: libro, capítulo, versículo y la sigla de la versión entre paréntesis, por ejemplo '(NTV)' o '(NVI)', " +
        "3) reflexion: 2 a 3 líneas claras y cercanas de aliento pastoral en español de México basadas en ese pasaje, " +
        "4) oracion: 1 o 2 líneas breves en primera persona para que la persona pueda orar."
    )
  }

  private val responseSchema =
    Schema.obj(
      properties =
        mapOf(
          "versiculoTexto" to
            Schema.string(
              description =
                "Texto del versículo bíblico en español latinoamericano (preferentemente NTV o NVI, sin vosotros ni estéis)."
            ),
          "versiculoCita" to
            Schema.string(
              description = "Referencia bíblica con sigla de versión, por ejemplo: Salmos 34:18 (NTV)."
            ),
          "reflexion" to
            Schema.string(
              description = "Reflexión breve de 2 a 3 líneas en español de México/Latinoamérica."
            ),
          "oracion" to
            Schema.string(
              description = "Oración corta de 1 a 2 líneas para que el usuario pueda orar."
            ),
        )
    )

  private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = this@MoodWordViewModel.responseSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3-flash-preview",
      generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
      systemInstruction = pastoralSystemInstruction,
    )
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
      systemInstruction = pastoralSystemInstruction,
    )
  }

  fun selectEmotion(emotion: MoodEmotion) {
    _uiState.update {
      it.copy(
        selectedEmotion = emotion,
        customFeelingText = "",
      )
    }
  }

  fun updateCustomText(text: String) {
    if (text.length <= 400) {
      _uiState.update { state ->
        state.copy(
          customFeelingText = text,
          selectedEmotion = if (text.isNotEmpty()) null else state.selectedEmotion,
        )
      }
    }
  }

  fun requestPastoralWord() {
    val snapshot = _uiState.value
    val customText = snapshot.customFeelingText.trim()
    val effectiveEmotion = if (customText.isNotEmpty()) null else snapshot.selectedEmotion
    if (effectiveEmotion == null && customText.isEmpty()) {
      _uiState.update {
        it.copy(
          generationState =
            MoodGenerationUiState.Error(
              "Selecciona un estado de ánimo o escribe brevemente cómo te sientes."
            )
        )
      }
      return
    }

    val previousCitation =
      (snapshot.generationState as? MoodGenerationUiState.Success)?.result?.versiculoCita
        ?: snapshot.lastShownCitation
    val recentSnapshot = recentCitations.toSet()

    val emotionLabel =
      if (customText.isNotEmpty()) "Lo que llevo en el corazón"
      else effectiveEmotion?.label ?: "Lo que llevo en el corazón"

    if (!hasNetworkConnection() || !isFirebaseAvailable()) {
      val offlineResult =
        MoodOfflineFallbackStore.forEmotion(
          emotion = effectiveEmotion,
          customText = customText,
          excludeCitation = previousCitation,
          recentCitations = recentSnapshot,
        )
      publishSuccessResult(offlineResult)
      return
    }

    val citationsToAvoid =
      (recentCitations.takeLast(5) + listOfNotNull(previousCitation))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    val userPrompt = buildString {
      if (customText.isNotEmpty()) {
        appendLine("La persona escribió con sus propias palabras cómo se siente hoy:")
        appendLine("\"$customText\"")
        appendLine(
          "Responde directamente a lo que escribió en español de México/Latinoamérica (sin 'vosotros' ni 'estéis'), eligiendo un versículo en Nueva Traducción Viviente (NTV) o NVI con su sigla en la cita, una reflexión pastoral breve de 2 a 3 líneas y una oración corta de 1 a 2 líneas."
        )
      } else if (effectiveEmotion != null) {
        appendLine("Estado de ánimo seleccionado: ${effectiveEmotion.label}.")
        appendLine(
          "Brinda en español de México/Latinoamérica (sin 'vosotros' ni 'estéis') un versículo bíblico en versión NTV o NVI con su sigla en la cita, una reflexión breve de 2 a 3 líneas y una oración corta de 1 a 2 líneas."
        )
      }
      if (citationsToAvoid.isNotEmpty()) {
        appendLine(
          "IMPORTANTE: NO repitas ninguno de estos versículos ya mostrados anteriormente: ${citationsToAvoid.joinToString(", ")}. Elige un versículo bíblico completamente distinto."
        )
      }
    }

    viewModelScope.launch {
      _uiState.update { it.copy(generationState = MoodGenerationUiState.Loading) }
      try {
        val rawJson =
          runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
              val delta = chunk.text
              if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
              }
            }
            buffer.toString()
          }

        if (rawJson.isBlank()) {
          val fallback =
            MoodOfflineFallbackStore.forEmotion(
              emotion = effectiveEmotion,
              customText = customText,
              excludeCitation = previousCitation,
              recentCitations = recentSnapshot,
            )
          publishSuccessResult(fallback)
          return@launch
        }

        val json = JSONObject(rawJson)
        val versiculoCita = json.getString("versiculoCita").trim()
        val isRepeatedVerse =
          previousCitation != null &&
            (versiculoCita.equals(previousCitation, ignoreCase = true) ||
              MoodCitationResolver.resolve(versiculoCita) ==
                MoodCitationResolver.resolve(previousCitation))

        if (isRepeatedVerse) {
          val distinctFallback =
            MoodOfflineFallbackStore.forEmotion(
              emotion = effectiveEmotion,
              customText = customText,
              excludeCitation = previousCitation,
              recentCitations = recentSnapshot,
            )
          publishSuccessResult(distinctFallback)
          return@launch
        }

        val (bookId, chapter, verse) = MoodCitationResolver.resolve(versiculoCita)
        val result =
          PastoralWordResult(
            emotionLabel = emotionLabel,
            versiculoTexto = json.getString("versiculoTexto").trim(),
            versiculoCita = versiculoCita,
            reflexion = json.getString("reflexion").trim(),
            oracion = json.getString("oracion").trim(),
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            isOfflineFallback = false,
          )
        publishSuccessResult(result)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Firebase AI unavailable or failed; showing local RVR1960 fallback", e)
        val fallback =
          MoodOfflineFallbackStore.forEmotion(
            emotion = effectiveEmotion,
            customText = customText,
            excludeCitation = previousCitation,
            recentCitations = recentSnapshot,
          )
        publishSuccessResult(fallback)
      }
    }
  }

  private fun isFirebaseAvailable(): Boolean =
    runCatching {
      val app = getApplication<Application>()
      if (FirebaseApp.getApps(app).isEmpty()) {
        FirebaseApp.initializeApp(app)
      }
      FirebaseApp.getApps(app).isNotEmpty()
    }.getOrDefault(false)

  fun showOfflineFallbackWord() {
    val snapshot = _uiState.value
    val customText = snapshot.customFeelingText.trim()
    val effectiveEmotion = if (customText.isNotEmpty()) null else snapshot.selectedEmotion
    val previousCitation =
      (snapshot.generationState as? MoodGenerationUiState.Success)?.result?.versiculoCita
        ?: snapshot.lastShownCitation
    val offlineResult =
      MoodOfflineFallbackStore.forEmotion(
        emotion = effectiveEmotion,
        customText = customText,
        excludeCitation = previousCitation,
        recentCitations = recentCitations.toSet(),
      )
    publishSuccessResult(offlineResult)
  }

  private fun publishSuccessResult(result: PastoralWordResult) {
    val cita = result.versiculoCita.trim()
    if (cita.isNotEmpty()) {
      recentCitations.removeAll { it.equals(cita, ignoreCase = true) }
      recentCitations.add(cita)
      if (recentCitations.size > 12) {
        recentCitations.removeAt(0)
      }
    }
    _uiState.update {
      it.copy(
        lastShownCitation = cita.ifEmpty { it.lastShownCitation },
        generationState = MoodGenerationUiState.Success(result),
      )
    }
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  private fun hasNetworkConnection(): Boolean {
    val cm =
      getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE)
        as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }
}
