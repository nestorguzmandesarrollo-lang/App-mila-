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
data class ComunicadoFirestoreDto(
  @DocumentId val id: String = "",
  val titulo: String = "",
  val contenido: String = "",
  val autorNombre: String = "",
  val authorId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ComunicadoUi(
  val titulo: String = DEFAULT_TITLE,
  val contenido: String = DEFAULT_BODY,
  val autorNombre: String = DEFAULT_AUTHOR,
  val updatedAtMillis: Long = 0L,
  val isFromCloud: Boolean = false,
) {
  val formattedDate: String
    get() {
      if (updatedAtMillis <= 0L) return "Aviso permanente • Mila Toluca"
      val formatter = SimpleDateFormat("d 'de' MMMM 'de' yyyy • h:mm a", Locale.forLanguageTag("es-MX"))
      return "Actualizado el ${formatter.format(Date(updatedAtMillis))}"
    }

  val previewSummary: String
    get() =
      contenido
        .lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: "Toca para leer el comunicado completo"

  companion object {
    const val DEFAULT_TITLE = "Bienvenidos a Mila Toluca"
    const val DEFAULT_AUTHOR = "Mila Toluca • Administración"
    const val DEFAULT_BODY =
      "Nos alegra caminar contigo cada semana como familia en San Lorenzo Tepaltitlán.\n\n" +
        "En este espacio compartiremos los avisos importantes, devocionales pastorales y comunicados especiales para toda nuestra congregación.\n\n" +
        "Te esperamos en nuestras reuniones semanales y Casas de Paz para seguir creciendo juntos en la Palabra de Dios."
  }
}
