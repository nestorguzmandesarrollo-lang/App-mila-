package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class DiscipuladoVersiculoDto(
  val cita: String = "",
  val texto: String = "",
)

@Keep
@IgnoreExtraProperties
data class DiscipuladoFirestoreDto(
  @DocumentId val id: String = "",
  val titulo: String = "",
  val pasaje: String = "",
  val contenido: String = "",
  val preguntas: String = "",
  @get:PropertyName("fecha_millis") @PropertyName("fecha_millis") val fechaMillis: Long = 0L,
  val fecha: String = "",
  val resumen: String = "",
  val palabra: String = "",
  val versiculos: List<DiscipuladoVersiculoDto> = emptyList(),
  val authorId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DiscipuladoVersiculo(
  val cita: String,
  val texto: String = "",
)

data class DiscipuladoItem(
  val id: String,
  val titulo: String,
  val fecha: String,
  val resumen: String = "",
  val palabra: String = "",
  val versiculos: List<DiscipuladoVersiculo> = emptyList(),
  val authorId: String = "",
  val createdAtMillis: Long = 0L,
  val pasaje: String = "",
  val contenido: String = palabra,
  val preguntas: String = "",
  val fechaMillis: Long = createdAtMillis,
) {
  val effectiveContenido: String
    get() = contenido.ifBlank { palabra }

  val effectiveFechaMillis: Long
    get() = fechaMillis.takeIf { it > 0L } ?: createdAtMillis

  val versiculosCountLabel: String
    get() =
      when (versiculos.size) {
        0 -> "Sin versículos"
        1 -> "1 versículo clave"
        else -> "${versiculos.size} versículos clave"
      }
}

fun formatDiscipuladoDate(millis: Long = System.currentTimeMillis()): String {
  val formatter = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))
  return formatter.format(Date(millis))
}

fun buildDiscipuladoShareText(item: DiscipuladoItem): String =
  buildString {
    appendLine("📖 *Discipulado · Lazos de amor*")
    appendLine("*${item.titulo}*")
    if (item.pasaje.isNotBlank()) {
      appendLine("✝️ Pasaje: ${item.pasaje}")
    }
    if (item.fecha.isNotBlank()) {
      appendLine("📅 ${item.fecha}")
    }
    if (item.resumen.isNotBlank()) {
      appendLine()
      appendLine("*¿De qué trató?*")
      appendLine(item.resumen)
    }
    if (item.versiculos.isNotEmpty()) {
      appendLine()
      appendLine("*Versículos clave:*")
      item.versiculos.forEach { versiculo ->
        if (versiculo.texto.isNotBlank()) {
          appendLine("• *${versiculo.cita}*: \"${versiculo.texto}\"")
        } else {
          appendLine("• *${versiculo.cita}*")
        }
      }
    }
    val body = item.effectiveContenido
    if (body.isNotBlank()) {
      appendLine()
      appendLine("*Palabra impartida:*")
      appendLine(body)
    }
    if (item.preguntas.isNotBlank()) {
      appendLine()
      appendLine("*Preguntas de reflexión:*")
      appendLine(item.preguntas)
    }
  }.trim()
