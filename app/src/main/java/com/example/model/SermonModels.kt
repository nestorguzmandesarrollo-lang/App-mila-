package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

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
  val thumbnailUrl: String = "",
) {
  val isFromYoutubeRss: Boolean
    get() = authorId == "youtube_rss"

  val resolvedEmbedUrl: String
    get() = urlEmbed.ifBlank { convertirUrlEmbed(urlOriginal) }

  val resolvedThumbnailUrl: String
    get() {
      if (thumbnailUrl.isNotBlank()) return thumbnailUrl
      val ytId = extraerIdYoutube(urlOriginal) ?: extraerIdYoutube(urlEmbed)
      return if (!ytId.isNullOrBlank()) "https://i.ytimg.com/vi/$ytId/hqdefault.jpg" else ""
    }

  fun integratedEmbedUrl(autoplay: Boolean): String {
    if (resolvedPlataforma == "youtube") {
      val ytId = extraerIdYoutube(urlOriginal) ?: extraerIdYoutube(urlEmbed)
      if (!ytId.isNullOrBlank()) {
        val autoFlag = if (autoplay) 1 else 0
        return "https://www.youtube-nocookie.com/embed/$ytId?autoplay=$autoFlag&rel=0"
      }
    }
    return resolvedEmbedUrl
  }

  val resolvedPlataforma: String
    get() =
      when (plataforma.trim().lowercase(Locale.ROOT)) {
        "facebook" -> "facebook"
        "youtube" -> "youtube"
        "audio" -> "audio"
        else -> detectarPlataformaVideo(urlOriginal)
      }

  val platformDisplayName: String
    get() =
      when (resolvedPlataforma) {
        "facebook" -> "Facebook Live"
        "audio" -> "Audio"
        else -> "YouTube"
      }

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
  val youtubeChannelId: String = "",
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
  val youtubeChannelId: String = "",
)

data class AdminSessionState(
  val isAdminAuthenticated: Boolean = false,
  val adminEmail: String? = null,
  val authMethod: String = "",
)

private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,20}$")
private val YOUTUBE_CHANNEL_ID_REGEX = Regex("^UC[A-Za-z0-9_-]{10,40}$")
private val AUDIO_EXT_REGEX = Regex(".*\\.(mp3|m4a|aac|wav|ogg|opus|flac)(\\?.*|#.*)?$", RegexOption.IGNORE_CASE)

fun isDirectAudioStreamUrl(url: String): Boolean =
  AUDIO_EXT_REGEX.matches(url.trim())

fun detectarPlataformaVideo(urlOriginal: String): String {
  val normalized = urlOriginal.trim().lowercase(Locale.ROOT)
  return when {
    "facebook.com" in normalized || "fb.watch" in normalized || "fb.com" in normalized -> "facebook"
    extraerIdYoutube(urlOriginal) != null -> "youtube"
    isDirectAudioStreamUrl(normalized) ||
      "soundcloud.com" in normalized ||
      "open.spotify.com" in normalized ||
      "spotify.com" in normalized ||
      "anchor.fm" in normalized ||
      "podcasts.apple.com" in normalized ||
      "ivoox.com" in normalized ||
      "podbean.com" in normalized ||
      "drive.google.com" in normalized -> "audio"
    else -> "youtube"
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
  val normalizedHost =
    runCatching { URI(normalizedUrl).host?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
  val hasValidWebHost =
    (normalizedUrl.startsWith("http://", ignoreCase = true) ||
      normalizedUrl.startsWith("https://", ignoreCase = true)) &&
      normalizedHost.contains(".") &&
      !normalizedHost.contains(" ")

  val plataforma =
    when {
      "facebook.com" in normalizedHost || "fb.watch" in normalizedHost || "fb.com" in normalizedHost ->
        "facebook"
      extraerIdYoutube(normalizedUrl) != null -> "youtube"
      hasValidWebHost -> "audio"
      else -> detectarPlataformaVideo(normalizedUrl)
    }

  val isValid =
    when (plataforma) {
      "facebook" ->
        "facebook.com" in normalizedHost ||
          "fb.watch" in normalizedHost ||
          "fb.com" in normalizedHost
      "youtube" -> extraerIdYoutube(normalizedUrl) != null
      "audio" -> hasValidWebHost
      else -> false
    }

  return EmbeddedVideoInfo(
    plataforma = plataforma,
    urlOriginal = normalizedUrl,
    urlEmbed =
      if (!isValid) ""
      else if (plataforma == "audio") normalizedUrl
      else convertirUrlEmbed(normalizedUrl),
    isValid = isValid,
  )
}

fun normalizeYoutubeChannelId(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isBlank()) return ""
  val channelSegment =
    if ("youtube.com/channel/" in trimmed.lowercase(Locale.ROOT)) {
      trimmed.substringAfter("/channel/").substringBefore("/").substringBefore("?").trim()
    } else {
      trimmed
    }
  return channelSegment
}

fun isValidYoutubeChannelId(channelId: String): Boolean {
  val clean = normalizeYoutubeChannelId(channelId)
  return clean.isBlank() || YOUTUBE_CHANNEL_ID_REGEX.matches(clean)
}

fun extractChannelIdFromYoutubeHtml(html: String): String? {
  if (html.isBlank()) return null
  val patterns =
    listOf(
      Regex(""""channelId"\s*:\s*"(UC[A-Za-z0-9_-]{10,40})""""),
      Regex(""""externalId"\s*:\s*"(UC[A-Za-z0-9_-]{10,40})""""),
      Regex("""youtube\.com/channel/(UC[A-Za-z0-9_-]{10,40})"""),
      Regex("""<meta[^>]+itemprop\s*=\s*"identifier"[^>]+content\s*=\s*"(UC[A-Za-z0-9_-]{10,40})""""),
    )
  for (regex in patterns) {
    val found = regex.find(html)?.groupValues?.getOrNull(1)?.trim()
    if (!found.isNullOrBlank() && YOUTUBE_CHANNEL_ID_REGEX.matches(found)) {
      return found
    }
  }
  return null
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

fun mergeVideotecaSermons(
  cloudSermons: List<SermonItem>,
  youtubeRssSermons: List<SermonItem>,
): List<SermonItem> {
  if (youtubeRssSermons.isEmpty()) return cloudSermons.sortedByDescending { it.fechaMillis }
  val seenKeys = HashSet<String>(cloudSermons.size + youtubeRssSermons.size)
  val merged = ArrayList<SermonItem>(cloudSermons.size + youtubeRssSermons.size)

  cloudSermons.forEach { sermon ->
    val key = extraerIdYoutube(sermon.urlOriginal) ?: sermon.urlOriginal.trim().lowercase(Locale.ROOT)
    if (key.isNotBlank()) seenKeys.add(key)
    merged.add(sermon)
  }

  youtubeRssSermons.forEach { rss ->
    val key = extraerIdYoutube(rss.urlOriginal) ?: rss.urlOriginal.trim().lowercase(Locale.ROOT)
    if (key.isBlank() || key !in seenKeys) {
      if (key.isNotBlank()) seenKeys.add(key)
      merged.add(rss)
    }
  }

  return merged.sortedByDescending { it.fechaMillis }
}

object YouTubeRssParser {
  fun parseFeedXml(xml: String): List<SermonItem> {
    if (xml.isBlank()) return emptyList()
    return runCatching {
      val factory =
        DocumentBuilderFactory.newInstance().apply {
          isNamespaceAware = true
        }
      val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
      doc.documentElement.normalize()

      val feedTitle = firstDirectChildText(doc.documentElement, "title")
      val entryNodes = doc.documentElement.getElementsByTagName("entry")
      val items = ArrayList<SermonItem>(entryNodes.length)

      for (i in 0 until entryNodes.length) {
        val entry = entryNodes.item(i) as? Element ?: continue
        val videoId =
          firstDescendantTextByLocalName(entry, "videoId")
            .ifBlank {
              firstDirectChildText(entry, "id").substringAfterLast(":")
            }
            .trim()
        val titulo = firstDirectChildText(entry, "title").trim()
        if (videoId.isBlank() || titulo.isBlank()) continue

        val authorEl = firstDirectChildElement(entry, "author")
        val authorName =
          (authorEl?.let { firstDirectChildText(it, "name") }.orEmpty())
            .ifBlank { feedTitle }
            .ifBlank { "Lazos de amor" }
            .trim()

        val publishedRaw = firstDirectChildText(entry, "published").trim()
        val fechaMillis = parseIsoDateMillis(publishedRaw)
        val linkUrl =
          findAlternateLink(entry).ifBlank { "https://www.youtube.com/watch?v=$videoId" }
        val description =
          firstDescendantTextByLocalName(entry, "description")
            .trim()
            .take(500)

        items.add(
          SermonItem(
            id = "yt_rss_$videoId",
            titulo = titulo,
            predicador = authorName,
            serie = "Canal YouTube",
            fechaMillis = fechaMillis,
            plataforma = "youtube",
            urlOriginal = linkUrl,
            urlEmbed = "https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&rel=0",
            esEnVivo = false,
            notas = description,
            authorId = "youtube_rss",
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
          )
        )
      }

      items.sortedByDescending { it.fechaMillis }
    }.getOrDefault(emptyList())
  }

  private fun firstDirectChildElement(parent: Element, localName: String): Element? {
    val children = parent.childNodes
    for (i in 0 until children.length) {
      val el = children.item(i) as? Element ?: continue
      if ((el.localName ?: el.tagName) == localName) return el
    }
    return null
  }

  private fun firstDirectChildText(parent: Element, localName: String): String =
    firstDirectChildElement(parent, localName)?.textContent.orEmpty()

  private fun firstDescendantTextByLocalName(parent: Element, localName: String): String {
    val byNs = parent.getElementsByTagNameNS("*", localName)
    if (byNs.length > 0) return byNs.item(0)?.textContent.orEmpty()
    val byTag = parent.getElementsByTagName(localName)
    if (byTag.length > 0) return byTag.item(0)?.textContent.orEmpty()
    return ""
  }

  private fun findAlternateLink(entry: Element): String {
    val links = entry.getElementsByTagName("link")
    for (i in 0 until links.length) {
      val el = links.item(i) as? Element ?: continue
      val rel = el.getAttribute("rel")
      val href = el.getAttribute("href").trim()
      if ((rel.isBlank() || rel == "alternate") && href.isNotBlank()) {
        return href
      }
    }
    return ""
  }

  private fun parseIsoDateMillis(raw: String): Long {
    if (raw.isBlank()) return System.currentTimeMillis()
    val patterns =
      listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
      )
    for (pattern in patterns) {
      val parsed =
        runCatching {
          SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
          }.parse(raw)?.time
        }.getOrNull()
      if (parsed != null && parsed > 0L) return parsed
    }
    return System.currentTimeMillis()
  }
}

