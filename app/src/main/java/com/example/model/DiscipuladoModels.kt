package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class DiscipuladoFirestoreDto(
  @DocumentId val id: String = "",
  val titulo: String = "",
  val contenido: String = "",
  val autorNombre: String = "",
  val authorId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DiscipuladoUi(
  val titulo: String = DEFAULT_TITLE,
  val contenido: String = DEFAULT_BODY,
  val autorNombre: String = DEFAULT_AUTHOR,
  val updatedAtMillis: Long = 0L,
  val isFromCloud: Boolean = false,
) {
  val formattedDate: String
    get() {
      if (updatedAtMillis <= 0L) return "Estudio semanal • Mila Toluca"
      val formatter =
        SimpleDateFormat("d 'de' MMMM 'de' yyyy • h:mm a", Locale.forLanguageTag("es-MX"))
      return "Actualizado el ${formatter.format(Date(updatedAtMillis))}"
    }

  val previewSummary: String
    get() =
      contenido
        .lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: "Tema, citas bíblicas y puntos de la semana"

  companion object {
    const val DEFAULT_TITLE = "Tema semanal de Discipulado"
    const val DEFAULT_AUTHOR = "Mila Toluca • Discipulado"
    const val DEFAULT_BODY =
      "Aún no se ha publicado el discipulado de esta semana en la nube.\n\n" +
        "Nos reunimos cada miércoles a las 6:00 p. m. y 7:00 p. m. en Mila Toluca para crecer juntos en la Palabra de Dios.\n\n" +
        "Si eres administrador, puedes tocar \"Editar (Admin)\" para publicar el tema, las citas bíblicas y los puntos clave para toda la iglesia."
  }
}
