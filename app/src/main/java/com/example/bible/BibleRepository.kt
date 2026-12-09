package com.example.bible

import android.content.Context
import android.net.Uri
import androidx.core.text.HtmlCompat
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

sealed interface BibleChapterResult {
  data class Success(
    val verses: List<BibleVerse>,
    val isOfflineFallback: Boolean = false,
  ) : BibleChapterResult

  data class Error(val message: String) : BibleChapterResult
}

/**
 * Repositorio bíblico para Reina-Valera 1960 (RV1960).
 * Descarga capítulos completos desde la API pública de Bolls (https://bolls.life/get-text/RV1960/...)
 * y guarda automáticamente cada capítulo en caché local para lectura sin conexión.
 */
class BibleRepository(private val context: Context) {

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()

  private val cacheDir: File by lazy {
    File(context.filesDir, "bible_cache").apply { mkdirs() }
  }

  suspend fun getChapter(bookId: Int, chapter: Int): BibleChapterResult =
    withContext(Dispatchers.IO) {
      val cachedFile = File(cacheDir, "rv1960_${bookId}_${chapter}.json")
      if (cachedFile.exists()) {
        runCatching { parseChapterJson(cachedFile.readText()) }
          .getOrNull()
          ?.takeIf { it.isNotEmpty() }
          ?.let { return@withContext BibleChapterResult.Success(verses = it) }
      }

      // Descargar capítulo completo desde Bolls Bible API (slug oficial: RV1960)
      val remoteResult =
        fetchChapterFromSlug("RV1960", bookId, chapter, cachedFile)
          ?: fetchChapterFromSlug("RVR1960", bookId, chapter, cachedFile)

      if (!remoteResult.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(verses = remoteResult)
      }

      // Respaldo local integrado para capítulos base cuando no hay internet
      val fallback = BibleOfflineSeed.chapters[bookId to chapter]
      if (!fallback.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(
          verses = fallback,
          isOfflineFallback = true,
        )
      }

      BibleChapterResult.Error(
        "No se pudo cargar este capítulo sin conexión. Verifica tu acceso a internet e inténtalo nuevamente."
      )
    }

  private fun fetchChapterFromSlug(
    translationSlug: String,
    bookId: Int,
    chapter: Int,
    cachedFile: File,
  ): List<BibleVerse>? =
    runCatching {
      val url = "https://bolls.life/get-text/$translationSlug/$bookId/$chapter/"
      val request =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", "MilaTolucaAndroid/1.0")
          .get()
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        val body = response.body?.string().orEmpty()
        val parsed = parseChapterJson(body)
        if (parsed.isNotEmpty()) {
          cachedFile.writeText(body)
        }
        parsed
      }
    }.getOrNull()?.takeIf { it.isNotEmpty() }

  suspend fun searchKeyword(query: String): List<BibleSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      val normalizedQuery = BibleSearchNormalizer.normalize(trimmed)
      if (normalizedQuery.length < 2) return@withContext emptyList()

      val remoteMatches = fetchRemoteKeywordMatches(trimmed, normalizedQuery)
      val localMatches =
        BibleOfflineSeed.searchMatches(
          normalizedQuery = normalizedQuery,
          cachedChapters = readAllCachedChapters(),
        )

      val merged = LinkedHashMap<Triple<Int, Int, Int>, BibleSearchMatch>()
      remoteMatches.forEach { match ->
        merged[Triple(match.bookId, match.chapter, match.verse)] = match
      }
      localMatches.forEach { match ->
        merged.putIfAbsent(Triple(match.bookId, match.chapter, match.verse), match)
      }

      prioritizeWholeWordMatches(merged.values.toList(), normalizedQuery).take(50)
    }

  private fun fetchRemoteKeywordMatches(
    rawQuery: String,
    normalizedQuery: String,
  ): List<BibleSearchMatch> {
    val firstAttempt = queryBollsSearch("RV1960", rawQuery)
    if (firstAttempt.isNotEmpty()) return firstAttempt

    // Si el usuario buscó sin tildes (ej. "jesus", "espiritu", "corazon"), reintentar con tilde
    val accentedVariant = COMMON_SPANISH_ACCENT_VARIANTS[normalizedQuery]
    if (accentedVariant != null && accentedVariant != rawQuery) {
      val secondAttempt = queryBollsSearch("RV1960", accentedVariant)
      if (secondAttempt.isNotEmpty()) return secondAttempt
    }

    return emptyList()
  }

  private fun queryBollsSearch(
    translationSlug: String,
    searchTerm: String,
  ): List<BibleSearchMatch> =
    runCatching {
      val encoded = Uri.encode(searchTerm)
      val url =
        "https://bolls.life/v2/find/$translationSlug?search=$encoded&match_case=false&limit=50&page=1"
      val request =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", "MilaTolucaAndroid/1.0")
          .get()
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        val body = response.body?.string().orEmpty()
        parseSearchJson(body)
      }
    }.getOrDefault(emptyList())

  private fun readAllCachedChapters(): Map<Pair<Int, Int>, List<BibleVerse>> {
    val result = mutableMapOf<Pair<Int, Int>, List<BibleVerse>>()
    cacheDir.listFiles()?.forEach { file ->
      val parts = file.nameWithoutExtension.split("_")
      if (parts.size == 3) {
        val bookId = parts[1].toIntOrNull()
        val chapter = parts[2].toIntOrNull()
        if (bookId != null && chapter != null) {
          val parsed = runCatching { parseChapterJson(file.readText()) }.getOrNull()
          if (!parsed.isNullOrEmpty()) {
            result[bookId to chapter] = parsed
          }
        }
      }
    }
    return result
  }

  private fun parseChapterJson(rawJson: String): List<BibleVerse> {
    val array = JSONArray(rawJson)
    val list = ArrayList<BibleVerse>(array.length())
    for (i in 0 until array.length()) {
      val obj = array.getJSONObject(i)
      val verseNum = obj.optInt("verse", i + 1)
      val cleanText = cleanBibleHtml(obj.optString("text", ""))
      if (cleanText.isNotBlank()) {
        list.add(BibleVerse(number = verseNum, text = cleanText))
      }
    }
    return list
  }

  private fun parseSearchJson(rawJson: String): List<BibleSearchMatch> {
    val trimmed = rawJson.trim()
    val results =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("results") ?: return emptyList()
        else -> return emptyList()
      }
    val matches = ArrayList<BibleSearchMatch>(results.length())
    for (i in 0 until results.length()) {
      val item = results.getJSONObject(i)
      val bookId = item.optInt("book", 1)
      val chapter = item.optInt("chapter", 1)
      val verse = item.optInt("verse", 1)
      val text = cleanBibleHtml(item.optString("text", ""))
      if (text.isNotBlank()) {
        matches.add(
          BibleSearchMatch(
            bookId = bookId,
            bookName = BibleCatalog.bookById(bookId).name,
            chapter = chapter,
            verse = verse,
            text = text,
          )
        )
      }
    }
    return matches
  }

  private fun cleanBibleHtml(raw: String): String {
    val withoutStrongs = raw.replace(Regex("<S>.*?</S>", RegexOption.IGNORE_CASE), "")
    val spanned = HtmlCompat.fromHtml(withoutStrongs, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
    return spanned.replace(Regex("\\s+"), " ").trim()
  }

  companion object {
    private val COMMON_SPANISH_ACCENT_VARIANTS: Map<String, String> =
      mapOf(
        "jesus" to "Jesús",
        "jehova" to "Jehová",
        "senor" to "Señor",
        "espiritu" to "Espíritu",
        "corazon" to "corazón",
        "sabiduria" to "sabiduría",
        "oracion" to "oración",
        "salvacion" to "salvación",
        "perdon" to "perdón",
        "bendicion" to "bendición",
        "creo" to "creó",
        "genesis" to "Génesis",
        "moises" to "Moisés",
        "isaias" to "Isaías",
        "jeremias" to "Jeremías",
        "maria" to "María",
        "jose" to "José",
        "resurreccion" to "resurrección",
        "consolacion" to "consolación",
      )

    internal fun prioritizeWholeWordMatches(
      matches: List<BibleSearchMatch>,
      normalizedQuery: String,
    ): List<BibleSearchMatch> {
      if (matches.isEmpty() || normalizedQuery.isBlank()) return matches
      val wholeWordRegex = Regex("\\b${Regex.escape(normalizedQuery)}\\b")
      val (exactWord, partial) =
        matches.partition { match ->
          wholeWordRegex.containsMatchIn(BibleSearchNormalizer.normalize(match.text))
        }
      return exactWord + partial
    }
  }
}

/**
 * Semilla local de capítulos esenciales y versículos clave (Reina-Valera 1960)
 * para garantizar disponibilidad inmediata y búsqueda sin tildes incluso sin conexión.
 */
internal object BibleOfflineSeed {
  val chapters: Map<Pair<Int, Int>, List<BibleVerse>> =
    mapOf(
      (19 to 23) to
        listOf(
          BibleVerse(1, "Jehová es mi pastor; nada me faltará."),
          BibleVerse(2, "En lugares de delicados pastos me hará descansar; junto a aguas de reposo me pastoreará."),
          BibleVerse(3, "Confortará mi alma; me guiará por sendas de justicia por amor de su nombre."),
          BibleVerse(4, "Aunque ande en valle de sombra de muerte, no temeré mal alguno, porque tú estarás conmigo; tu vara y tu cayado me infundirán aliento."),
          BibleVerse(5, "Aderezas mesa delante de mí en presencia de mis angustiadores; unges mi cabeza con aceite; mi copa está rebosando."),
          BibleVerse(6, "Ciertamente el bien y la misericordia me seguirán todos los días de mi vida, y en la casa de Jehová moraré por largos días."),
        ),
      (43 to 3) to
        listOf(
          BibleVerse(1, "Había un hombre de los fariseos que se llamaba Nicodemo, un principal entre los judíos."),
          BibleVerse(16, "Porque de tal manera amó Dios al mundo, que ha dado a su Hijo unigénito, para que todo aquel que en él cree, no se pierda, mas tenga vida eterna."),
          BibleVerse(17, "Porque no envió Dios a su Hijo al mundo para condenar al mundo, sino para que el mundo sea salvo por él."),
        ),
      (50 to 4) to
        listOf(
          BibleVerse(4, "Regocijaos en el Señor siempre. Otra vez digo: ¡Regocijaos!"),
          BibleVerse(6, "Por nada estéis afanosos, sino sean conocidas vuestras peticiones delante de Dios en toda oración y ruego, con acción de gracias."),
          BibleVerse(7, "Y la paz de Dios, que sobrepasa todo entendimiento, guardará vuestros corazones y vuestros pensamientos en Cristo Jesús."),
          BibleVerse(13, "Todo lo puedo en Cristo que me fortalece."),
        ),
      (1 to 1) to
        listOf(
          BibleVerse(1, "En el principio creó Dios los cielos y la tierra."),
          BibleVerse(2, "Y la tierra estaba desordenada y vacía, y las tinieblas estaban sobre la faz del abismo, y el Espíritu de Dios se movía sobre la faz de las aguas."),
          BibleVerse(3, "Y dijo Dios: Sea la luz; y fue la luz."),
        ),
    )

  val extraSearchVerses: List<BibleSearchMatch> =
    listOf(
      BibleSearchMatch(43, "Juan", 1, 1, "En el principio era el Verbo, y el Verbo era con Dios, y el Verbo era Dios."),
      BibleSearchMatch(43, "Juan", 14, 6, "Jesús le dijo: Yo soy el camino, y la verdad, y la vida; nadie viene al Padre, sino por mí."),
      BibleSearchMatch(43, "Juan", 14, 27, "La paz os dejo, mi paz os doy; yo no os la doy como el mundo la da. No se turbe vuestro corazón, ni tenga miedo."),
      BibleSearchMatch(45, "Romanos", 5, 1, "Justificados, pues, por la fe, tenemos paz para con Dios por medio de nuestro Señor Jesucristo."),
      BibleSearchMatch(45, "Romanos", 8, 28, "Y sabemos que a los que aman a Dios, todas las cosas les ayudan a bien, esto es, a los que conforme a su propósito son llamados."),
      BibleSearchMatch(45, "Romanos", 10, 17, "Así que la fe es por el oír, y el oír, por la palabra de Dios."),
      BibleSearchMatch(46, "1 Corintios", 13, 4, "El amor es sufrido, es benigno; el amor no tiene envidia, el amor no es jactancioso, no se envanece."),
      BibleSearchMatch(46, "1 Corintios", 13, 13, "Y ahora permanecen la fe, la esperanza y el amor, estos tres; pero el mayor de ellos es el amor."),
      BibleSearchMatch(46, "1 Corintios", 16, 14, "Todas vuestras cosas sean hechas con amor."),
      BibleSearchMatch(48, "Gálatas", 5, 22, "Mas el fruto del Espíritu es amor, gozo, paz, paciencia, benignidad, bondad, fe."),
      BibleSearchMatch(58, "Hebreos", 11, 1, "Es, pues, la fe la certeza de lo que se espera, la convicción de lo que no se ve."),
      BibleSearchMatch(58, "Hebreos", 11, 6, "Pero sin fe es imposible agradar a Dios; porque es necesario que el que se acerca a Dios crea que le hay, y que es galardonador de los que le buscan."),
      BibleSearchMatch(62, "1 Juan", 4, 8, "El que no ama, no ha conocido a Dios; porque Dios es amor."),
      BibleSearchMatch(20, "Proverbios", 3, 5, "Fíate de Jehová de todo tu corazón, y no te apoyes en tu propia prudencia."),
      BibleSearchMatch(23, "Isaías", 41, 10, "No temas, porque yo estoy contigo; no desmayes, porque yo soy tu Dios que te esfuerzo; siempre te ayudaré, siempre te sustentaré con la diestra de mi justicia."),
      BibleSearchMatch(19, "Salmos", 34, 18, "Cercano está Jehová a los quebrantados de corazón; y salva a los contritos de espíritu."),
      BibleSearchMatch(19, "Salmos", 119, 105, "Lámpara es a mis pies tu palabra, y lumbrera a mi camino."),
      BibleSearchMatch(6, "Josué", 1, 9, "Mira que te mando que te esfuerces y seas valiente; no temas ni desmayes, porque Jehová tu Dios estará contigo en dondequiera que vayas."),
      BibleSearchMatch(40, "Mateo", 11, 28, "Venid a mí todos los que estáis trabajados y cargados, y yo os haré descansar."),
      BibleSearchMatch(41, "Marcos", 11, 22, "Respondiendo Jesús, les dijo: Tened fe en Dios."),
      BibleSearchMatch(59, "Santiago", 1, 5, "Y si alguno de vosotros tiene falta de sabiduría, pídala a Dios, el cual da a todos abundantemente y sin reproche, y le será dada."),
    )

  fun searchMatches(
    normalizedQuery: String,
    cachedChapters: Map<Pair<Int, Int>, List<BibleVerse>> = emptyMap(),
  ): List<BibleSearchMatch> {
    if (normalizedQuery.isBlank()) return emptyList()
    val merged = LinkedHashMap<Triple<Int, Int, Int>, BibleSearchMatch>()

    fun collectFrom(chaptersMap: Map<Pair<Int, Int>, List<BibleVerse>>) {
      chaptersMap.forEach { (key, verses) ->
        val (bookId, chapter) = key
        val bookName = BibleCatalog.bookById(bookId).name
        verses.forEach { verse ->
          val normalizedText = BibleSearchNormalizer.normalize(verse.text)
          if (normalizedText.contains(normalizedQuery)) {
            merged.putIfAbsent(
              Triple(bookId, chapter, verse.number),
              BibleSearchMatch(
                bookId = bookId,
                bookName = bookName,
                chapter = chapter,
                verse = verse.number,
                text = verse.text,
              ),
            )
          }
        }
      }
    }

    // Priorizar caché local completo descargado y luego semilla integrada
    collectFrom(cachedChapters)
    collectFrom(chapters)

    extraSearchVerses.forEach { match ->
      if (BibleSearchNormalizer.normalize(match.text).contains(normalizedQuery)) {
        merged.putIfAbsent(Triple(match.bookId, match.chapter, match.verse), match)
      }
    }

    return BibleRepository.prioritizeWholeWordMatches(merged.values.toList(), normalizedQuery)
  }
}
