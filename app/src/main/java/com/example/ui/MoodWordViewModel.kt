package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.MoodEmotion
import com.example.model.MoodOfflineFallbackStore
import com.example.model.PastoralWordResult
import com.google.firebase.Firebase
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
  val generationState: MoodGenerationUiState = MoodGenerationUiState.Idle,
)

class MoodWordViewModel(application: Application) : AndroidViewModel(application) {
  private val _uiState = MutableStateFlow(MoodScreenState())
  val uiState: StateFlow<MoodScreenState> = _uiState.asStateFlow()

  private val pastoralSystemInstruction = content {
    text(
      "Eres un consejero cristiano cálido, empático y pastoral de la iglesia Mila Toluca. " +
        "Respondes SIEMPRE en español con fidelidad bíblica y esperanza en Cristo. " +
        "Entrega únicamente JSON válido siguiendo el esquema solicitado: " +
        "1) versiculoTexto: cita exacta en versión Reina-Valera 1960 (RVR1960), " +
        "2) versiculoCita: libro, capítulo, versículo y '(RVR1960)', " +
        "3) reflexion: 2 a 3 líneas claras y cercanas de aliento pastoral basadas en ese pasaje, " +
        "4) oracion: 1 o 2 líneas breves en primera persona para que el usuario pueda orar."
    )
  }

  private val responseSchema =
    Schema.obj(
      properties =
        mapOf(
          "versiculoTexto" to
            Schema.string(
              description = "Texto exacto del versículo bíblico en versión Reina-Valera 1960."
            ),
          "versiculoCita" to
            Schema.string(
              description = "Referencia bíblica exacta, por ejemplo: Salmos 34:18 (RVR1960)."
            ),
          "reflexion" to
            Schema.string(
              description = "Reflexión breve de 2 a 3 líneas de aliento basada en el versículo."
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
    _uiState.update { it.copy(selectedEmotion = emotion) }
  }

  fun updateCustomText(text: String) {
    if (text.length <= 400) {
      _uiState.update { it.copy(customFeelingText = text) }
    }
  }

  fun requestPastoralWord() {
    val snapshot = _uiState.value
    val emotion = snapshot.selectedEmotion
    val customText = snapshot.customFeelingText.trim()
    if (emotion == null && customText.isEmpty()) {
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

    val emotionLabel = emotion?.label ?: "Lo que llevo en el corazón"
    if (!hasNetworkConnection()) {
      val offlineResult = MoodOfflineFallbackStore.forEmotion(emotion, customText)
      _uiState.update {
        it.copy(generationState = MoodGenerationUiState.Success(offlineResult))
      }
      return
    }

    val userPrompt = buildString {
      if (emotion != null) {
        appendLine("Estado de ánimo seleccionado: ${emotion.label}.")
      }
      if (customText.isNotEmpty()) {
        appendLine("Lo que la persona expresó con sus propias palabras: \"$customText\"")
      }
      appendLine(
        "Brinda un versículo bíblico en versión Reina-Valera 1960, una reflexión breve de 2 a 3 líneas y una oración corta de 1 a 2 líneas."
      )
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
          _uiState.update {
            it.copy(
              generationState =
                MoodGenerationUiState.Error(
                  "No se recibió respuesta del servicio. Intenta nuevamente."
                )
            )
          }
          return@launch
        }

        val json = JSONObject(rawJson)
        val result =
          PastoralWordResult(
            emotionLabel = emotionLabel,
            versiculoTexto = json.getString("versiculoTexto").trim(),
            versiculoCita = json.getString("versiculoCita").trim(),
            reflexion = json.getString("reflexion").trim(),
            oracion = json.getString("oracion").trim(),
            isOfflineFallback = false,
          )
        _uiState.update { it.copy(generationState = MoodGenerationUiState.Success(result)) }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI generation timed out after fallback attempt", e)
        _uiState.update {
          it.copy(
            generationState =
              MoodGenerationUiState.Error(
                "La consulta tardó demasiado. Verifica tu conexión o intenta de nuevo."
              )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Firebase AI generation failed", e)
        _uiState.update {
          it.copy(
            generationState =
              MoodGenerationUiState.Error(
                e.localizedMessage ?: "No se pudo obtener la respuesta de Gemini."
              )
          )
        }
      }
    }
  }

  fun showOfflineFallbackWord() {
    val snapshot = _uiState.value
    val offlineResult =
      MoodOfflineFallbackStore.forEmotion(snapshot.selectedEmotion, snapshot.customFeelingText.trim())
    _uiState.update {
      it.copy(generationState = MoodGenerationUiState.Success(offlineResult))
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
