package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class SermonFirestoreDto(
  @DocumentId val id: String = "",
  val titulo: String = "",
  val predicador: String = "",
  val serie: String = "",
  @ServerTimestamp val fecha: Timestamp? = null,
  val plataforma: String = "youtube",
  @get:PropertyName("url_original") @PropertyName("url_original") val urlOriginal: String = "",
  @get:PropertyName("url_embed") @PropertyName("url_embed") val urlEmbed: String = "",
  @get:PropertyName("es_en_vivo") @PropertyName("es_en_vivo") val esEnVivo: Boolean = false,
  val notas: String = "",
  val authorId: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class SermonItem(
  val id: String,
  val titulo: String,
  val predicador: String,
  val serie: String,
  val fechaMillis: Long,
  val plataforma: String,
  val urlOriginal: String,
  val urlEmbed: String,
  val esEnVivo: Boolean,
  val notas: String,
  val authorId: String = "",
) {
  val resolvedEmbedUrl: String
    get() = urlEmbed.ifBlank { convertirUrlEmbed(urlOriginal) }

  val resolvedPlataforma: String
    get() =
      when (plataforma.trim().lowercase(Locale.ROOT)) {
        "facebook" -> "facebook"
        "youtube" -> "youtube"
        else -> detectarPlataformaVideo(urlOriginal)
      }

  val platformDisplayName: String
    get() = if (resolvedPlataforma == "facebook") "Facebook Live" else "YouTube"

  val formattedDate: String
    get() {
      if (fechaMillis <= 0L) return "Reciente"
      val formatter = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))
      return formatter.format(Date(fechaMillis))
    }
}

data class EmbeddedVideoInfo(
  val plataforma: String,
  val urlOriginal: String,
  val urlEmbed: String,
  val isValid: Boolean,
)

data class OfrendasConfig(
  val banco: String = "Transferencia o depósito en iglesia",
  val beneficiario: String = "Iglesia Cristiana Casa de Paz • Lazos de amor",
  val clabe: String = "",
  val numeroCuenta: String = "",
  val conceptoSugerido: String = "Ofrenda / Diezmo",
  val notasAdicionales: String =
    "También puedes entregar tu ofrenda de manera presencial en nuestros servicios de Viernes 7:00 p. m. y Domingos 10:00 a. m. en Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I.",
) {
  val hasBankAccountDetails: Boolean
    get() = clabe.isNotBlank() || numeroCuenta.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class PrayerRequestFirestoreDto(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nombre: String = "",
  val mensaje: String = "",
  val sermonTitulo: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class PrayerRequestItem(
  val id: String,
  val userId: String,
  val nombre: String,
  val mensaje: String,
  val sermonTitulo: String,
  val createdAtMillis: Long,
) {
  val formattedDate: String
    get() {
      if (createdAtMillis <= 0L) return "Reciente"
      val formatter = SimpleDateFormat("d 'de' MMM, h:mm a", Locale.forLanguageTag("es-MX"))
      return formatter.format(Date(createdAtMillis))
    }
}

@Keep
@IgnoreExtraProperties
data class AdminConfigFirestoreDto(
  val pinMaestro: String = DEFAULT_MASTER_PIN_6_DIGITS,
  val correosAutorizados: List<String> = DEFAULT_ADMIN_EMAILS,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    const val DEFAULT_MASTER_PIN_6_DIGITS = "202600"
    val DEFAULT_ADMIN_EMAILS =
      listOf(
        "nestorguzmandesarrollo@gmail.com",
        "neka160925@gmail.com",
      )
  }
}

data class AdminConfigData(
  val pinMaestro: String = AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS,
  val correosAutorizados: List<String> = AdminConfigFirestoreDto.DEFAULT_ADMIN_EMAILS,
)

data class AdminSessionState(
  val isAdminAuthenticated: Boolean = false,
  val adminEmail: String? = null,
  val authMethod: String = "",
)

private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,20}$")

fun detectarPlataformaVideo(urlOriginal: String): String {
  val normalized = urlOriginal.trim().lowercase(Locale.ROOT)
  return if ("facebook.com" in normalized || "fb.watch" in normalized || "fb.com" in normalized) {
    "facebook"
  } else {
    "youtube"
  }
}

fun extraerIdYoutube(urlOriginal: String): String? {
  val trimmed = urlOriginal.trim()
  if (trimmed.isEmpty()) return null
  val withScheme =
    if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true)
    ) {
      trimmed
    } else {
      "https://$trimmed"
    }

  val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
  val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
  val path = uri.path.orEmpty().trim('/')

  if (host == "youtu.be" || host.endsWith(".youtu.be")) {
    val firstSegment = path.substringBefore('/').substringBefore('?')
    return firstSegment.takeIf { YOUTUBE_ID_REGEX.matches(it) }
  }

  if ("youtube.com" in host || "youtube-nocookie.com" in host) {
    val queryPairs =
      uri.rawQuery
        ?.split("&")
        ?.mapNotNull { part ->
          val idx = part.indexOf('=')
          if (idx <= 0) null
          else {
            val key = runCatching { URLDecoder.decode(part.substring(0, idx), "UTF-8") }.getOrNull()
            val value = runCatching { URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrNull()
            if (key != null && value != null) key to value else null
          }
        }
        ?.toMap()
        .orEmpty()

    val vParam = queryPairs["v"]?.trim()
    if (!vParam.isNullOrEmpty() && YOUTUBE_ID_REGEX.matches(vParam)) {
      return vParam
    }

    val segments = path.split('/').filter { it.isNotBlank() }
    if (segments.size >= 2 && segments[0] in setOf("embed", "live", "shorts", "v")) {
      val candidate = segments[1].trim()
      if (YOUTUBE_ID_REGEX.matches(candidate)) {
        return candidate
      }
    }
  }

  return null
}

/**
 * Convierte cualquier enlace de YouTube o Facebook en una URL limpia lista para WebView incrustado.
 */
fun convertirUrlEmbed(urlOriginal: String): String {
  val trimmed = urlOriginal.trim()
  if (trimmed.isEmpty()) return ""

  val normalizedUrl =
    if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true)
    ) {
      trimmed
    } else {
      "https://$trimmed"
    }

  val plataforma = detectarPlataformaVideo(normalizedUrl)
  if (plataforma == "facebook") {
    val encoded = URLEncoder.encode(normalizedUrl, "UTF-8")
    return "https://www.facebook.com/plugins/video.php?href=$encoded&show_text=false&width=560"
  }

  val youtubeId = extraerIdYoutube(normalizedUrl)
  if (!youtubeId.isNullOrBlank()) {
    return "https://www.youtube.com/embed/$youtubeId?autoplay=0&rel=0"
  }

  return normalizedUrl
}

fun buildEmbeddedVideoInfo(urlOriginal: String): EmbeddedVideoInfo {
  val trimmed = urlOriginal.trim()
  if (trimmed.isEmpty()) {
    return EmbeddedVideoInfo(
      plataforma = "youtube",
      urlOriginal = "",
      urlEmbed = "",
      isValid = false,
    )
  }
  val normalizedUrl =
    if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true)
    ) {
      trimmed
    } else {
      "https://$trimmed"
    }
  val plataforma = detectarPlataformaVideo(normalizedUrl)
  val isValid =
    if (plataforma == "facebook") {
      val host = runCatching { URI(normalizedUrl).host?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
      "facebook.com" in host || "fb.watch" in host || "fb.com" in host
    } else {
      extraerIdYoutube(normalizedUrl) != null
    }

  return EmbeddedVideoInfo(
    plataforma = plataforma,
    urlOriginal = normalizedUrl,
    urlEmbed = if (isValid) convertirUrlEmbed(normalizedUrl) else "",
    isValid = isValid,
  )
}

fun extractSeriesOptions(sermons: List<SermonItem>): List<String> =
  sermons
    .asSequence()
    .filter { !it.esEnVivo }
    .map { it.serie.trim() }
    .filter { it.isNotEmpty() }
    .distinctBy { com.example.bible.BibleSearchNormalizer.normalize(it) }
    .toList()

fun filterArchivedSermons(
  sermons: List<SermonItem>,
  searchQuery: String,
  selectedSeries: String?,
): List<SermonItem> {
  val normalizedQuery = com.example.bible.BibleSearchNormalizer.normalize(searchQuery)
  val queryTokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
  val normalizedSeries = selectedSeries?.let { com.example.bible.BibleSearchNormalizer.normalize(it) }
  return sermons
    .asSequence()
    .filter { !it.esEnVivo }
    .filter { sermon ->
      if (normalizedSeries.isNullOrBlank()) true
      else com.example.bible.BibleSearchNormalizer.normalize(sermon.serie) == normalizedSeries
    }
    .filter { sermon ->
      if (queryTokens.isEmpty()) true
      else {
        val searchable =
          com.example.bible.BibleSearchNormalizer.normalize(
            "${sermon.titulo} ${sermon.predicador} ${sermon.serie}"
          )
        queryTokens.all { token -> token in searchable }
      }
    }
    .sortedByDescending { it.fechaMillis }
    .toList()
}
