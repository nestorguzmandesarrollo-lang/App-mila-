package com.example.bible

import android.content.Context
import android.net.Uri
import androidx.core.text.HtmlCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

private val Context.biblePrefsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "mila_bible_preferences")

sealed interface BibleChapterResult {
  data class Success(
    val verses: List<BibleVerse>,
    val isOfflineFallback: Boolean = false,
  ) : BibleChapterResult

  data class Error(val message: String) : BibleChapterResult
}

/**
 * Repositorio bíblico 100% integrado en la app con dos traducciones cristianas completas
 * y de libre distribución en español (RVR clásica y BLP lenguaje actual / Biblia Libre),
 * estrictamente limitadas a los 66 libros canónicos (39 AT y 27 NT).
 * Valida todas las fuentes abiertas (Free Use Bible API, Bolls y GetBible) y descarta
 * automáticamente cualquier respuesta con avisos de derechos de autor o protesta.
 */
class BibleRepository(private val context: Context) {

  private val keySelectedTranslation = stringPreferencesKey("selected_bible_translation")

  val selectedTranslationFlow: Flow<BibleTranslation> =
    context.biblePrefsDataStore.data.map { prefs ->
      BibleTranslation.fromCode(prefs[keySelectedTranslation])
    }

  suspend fun getSavedTranslation(): BibleTranslation = selectedTranslationFlow.first()

  suspend fun saveSelectedTranslation(translation: BibleTranslation) {
    context.biblePrefsDataStore.edit { prefs ->
      prefs[keySelectedTranslation] = translation.code
    }
  }

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .build()

  private val cacheDir: File by lazy {
    File(context.filesDir, "bible_cache").apply { mkdirs() }
  }

  internal fun cacheFileFor(translation: BibleTranslation, bookId: Int, chapter: Int): File =
    File(cacheDir, "${translation.code.lowercase()}_${bookId}_${chapter}.json")

  suspend fun getChapter(
    bookId: Int,
    chapter: Int,
    translation: BibleTranslation = BibleTranslation.DEFAULT,
  ): BibleChapterResult =
    withContext(Dispatchers.IO) {
      val canonicalBook = BibleCatalog.bookByIdOrNull(bookId)
      if (canonicalBook == null || chapter !in 1..canonicalBook.chapters) {
        return@withContext BibleChapterResult.Error(
          "Este libro o capítulo no pertenece al canon bíblico de 66 libros."
        )
      }

      val cachedFile = cacheFileFor(translation, bookId, chapter)
      if (cachedFile.exists()) {
        val cachedVerses = runCatching { parseChapterJson(cachedFile.readText()) }.getOrNull()
        if (!cachedVerses.isNullOrEmpty() && !containsCopyrightOrProtestNotice(cachedVerses)) {
          return@withContext BibleChapterResult.Success(verses = cachedVerses)
        }
        // Eliminar automáticamente cualquier caché dañada o contaminada por avisos de derechos de autor
        runCatching { cachedFile.delete() }
      }

      // 1. Fuente abierta principal de libre distribución: Free Use Bible API (bible.helloao.org)
      var remoteResult: List<BibleVerse>? = null
      for (helloAoId in translation.helloAoIds) {
        remoteResult = fetchChapterFromHelloAo(helloAoId, canonicalBook, chapter, cachedFile)
        if (!remoteResult.isNullOrEmpty()) break
      }

      // 2. Respaldo abierto verificado: Bolls Bible API (descartando cualquier aviso de protesta)
      if (remoteResult.isNullOrEmpty()) {
        for (slug in translation.bollsSlugs) {
          remoteResult = fetchChapterFromBolls(slug, bookId, chapter, cachedFile)
          if (!remoteResult.isNullOrEmpty()) break
        }
      }

      // 3. Respaldo abierto adicional: GetBible v2 API (dominio público)
      if (remoteResult.isNullOrEmpty()) {
        for (slug in translation.getBibleSlugs) {
          remoteResult = fetchChapterFromGetBible(slug, bookId, chapter, cachedFile)
          if (!remoteResult.isNullOrEmpty()) break
        }
      }

      if (!remoteResult.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(verses = remoteResult)
      }

      // 4. Respaldo local integrado para capítulos base sin conexión
      val fallback = BibleOfflineSeed.chaptersFor(translation)[bookId to chapter]
      if (!fallback.isNullOrEmpty() && !containsCopyrightOrProtestNotice(fallback)) {
        return@withContext BibleChapterResult.Success(
          verses = fallback,
          isOfflineFallback = true,
        )
      }

      BibleChapterResult.Error(
        "No se pudo cargar ${canonicalBook.name} $chapter en ${translation.displayAcronym}. Verifica tu conexión o intenta con la otra versión disponible."
      )
    }

  private fun fetchChapterFromHelloAo(
    translationId: String,
    book: BibleBook,
    chapter: Int,
    cachedFile: File,
  ): List<BibleVerse>? =
    runCatching {
      if (!BibleCatalog.isCanonicalChapter(book.id, chapter)) return@runCatching null
      val url = buildHelloAoChapterUrl(translationId, book.usfmCode, chapter)
      val body = executeGet(url) ?: return@runCatching null
      val parsed = parseHelloAoChapterJson(body)
      if (parsed.isNotEmpty() && !containsCopyrightOrProtestNotice(parsed)) {
        saveNormalizedCache(cachedFile, parsed)
        parsed
      } else {
        null
      }
    }.getOrNull()

  private fun fetchChapterFromBolls(
    translationSlug: String,
    bookId: Int,
    chapter: Int,
    cachedFile: File,
  ): List<BibleVerse>? =
    runCatching {
      if (!BibleCatalog.isCanonicalChapter(bookId, chapter)) return@runCatching null
      val url = buildChapterUrl(translationSlug, bookId, chapter)
      val body = executeGet(url) ?: return@runCatching null
      val parsed = parseBollsChapterJson(body)
      if (parsed.isNotEmpty() && !containsCopyrightOrProtestNotice(parsed)) {
        saveNormalizedCache(cachedFile, parsed)
        parsed
      } else {
        null
      }
    }.getOrNull()

  private fun fetchChapterFromGetBible(
    translationSlug: String,
    bookId: Int,
    chapter: Int,
    cachedFile: File,
  ): List<BibleVerse>? =
    runCatching {
      if (!BibleCatalog.isCanonicalChapter(bookId, chapter)) return@runCatching null
      val url = buildGetBibleChapterUrl(translationSlug, bookId, chapter)
      val body = executeGet(url) ?: return@runCatching null
      val parsed = parseGetBibleChapterJson(body)
      if (parsed.isNotEmpty() && !containsCopyrightOrProtestNotice(parsed)) {
        saveNormalizedCache(cachedFile, parsed)
        parsed
      } else {
        null
      }
    }.getOrNull()

  private fun executeGet(url: String): String? {
    val request =
      Request.Builder()
        .url(url)
        .header("Accept", "application/json")
        .header("User-Agent", "LazosDeAmorAndroid/1.0")
        .get()
        .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return null
      return response.body?.string()?.takeIf { it.isNotBlank() }
    }
  }

  private fun saveNormalizedCache(file: File, verses: List<BibleVerse>) {
    runCatching {
      val array = JSONArray()
      verses.forEach { verse ->
        array.put(
          JSONObject().apply {
            put("verse", verse.number)
            put("text", verse.text)
          }
        )
      }
      file.writeText(array.toString())
    }
  }

  suspend fun searchKeyword(
    query: String,
    translation: BibleTranslation = BibleTranslation.DEFAULT,
  ): List<BibleSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      val normalizedQuery = BibleSearchNormalizer.normalize(trimmed)
      if (normalizedQuery.length < 2) return@withContext emptyList()
      if (BibleCatalog.isExcludedApocryphalQuery(trimmed)) return@withContext emptyList()

      val remoteMatches = fetchRemoteKeywordMatches(trimmed, normalizedQuery, translation)
      val localMatches =
        BibleOfflineSeed.searchMatches(
          normalizedQuery = normalizedQuery,
          translation = translation,
          cachedChapters = readCachedChaptersFor(translation),
        )

      val merged = LinkedHashMap<Triple<Int, Int, Int>, BibleSearchMatch>()
      remoteMatches.forEach { match ->
        if (
          BibleCatalog.isCanonicalChapter(match.bookId, match.chapter) &&
            !isCopyrightOrProtestText(match.text)
        ) {
          merged[Triple(match.bookId, match.chapter, match.verse)] = match
        }
      }
      localMatches.forEach { match ->
        if (
          BibleCatalog.isCanonicalChapter(match.bookId, match.chapter) &&
            !isCopyrightOrProtestText(match.text)
        ) {
          merged.putIfAbsent(Triple(match.bookId, match.chapter, match.verse), match)
        }
      }

      prioritizeWholeWordMatches(merged.values.toList(), normalizedQuery).take(50)
    }

  private fun fetchRemoteKeywordMatches(
    rawQuery: String,
    normalizedQuery: String,
    translation: BibleTranslation,
  ): List<BibleSearchMatch> {
    for (slug in translation.bollsSlugs) {
      val firstAttempt = queryBollsSearch(slug, rawQuery)
      if (firstAttempt.isNotEmpty()) return firstAttempt

      // Si el usuario buscó sin tildes (ej. "jesus", "espiritu", "corazon"), reintentar con tilde
      val accentedVariant = COMMON_SPANISH_ACCENT_VARIANTS[normalizedQuery]
      if (accentedVariant != null && accentedVariant != rawQuery) {
        val secondAttempt = queryBollsSearch(slug, accentedVariant)
        if (secondAttempt.isNotEmpty()) return secondAttempt
      }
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
      val body = executeGet(url) ?: return@runCatching emptyList()
      parseSearchJson(body)
    }.getOrDefault(emptyList())

  internal fun readCachedChaptersFor(
    translation: BibleTranslation,
  ): Map<Pair<Int, Int>, List<BibleVerse>> {
    val prefix = "${translation.code.lowercase()}_"
    val result = mutableMapOf<Pair<Int, Int>, List<BibleVerse>>()
    cacheDir.listFiles()?.forEach { file ->
      val baseName = file.nameWithoutExtension
      if (!baseName.startsWith(prefix)) return@forEach
      val parts = baseName.removePrefix(prefix).split("_")
      if (parts.size == 2) {
        val bookId = parts[0].toIntOrNull()
        val chapter = parts[1].toIntOrNull()
        if (bookId != null && chapter != null && BibleCatalog.isCanonicalChapter(bookId, chapter)) {
          val parsed = runCatching { parseChapterJson(file.readText()) }.getOrNull()
          if (!parsed.isNullOrEmpty() && !containsCopyrightOrProtestNotice(parsed)) {
            result[bookId to chapter] = parsed
          } else {
            runCatching { file.delete() }
          }
        }
      }
    }
    return result
  }

  internal fun parseChapterJson(rawJson: String): List<BibleVerse> {
    val trimmed = rawJson.trim()
    val verses =
      when {
        trimmed.startsWith("[") -> parseBollsChapterJson(trimmed)
        trimmed.startsWith("{") -> {
          val obj = JSONObject(trimmed)
          when {
            obj.has("chapter") -> parseHelloAoChapterJson(trimmed)
            obj.has("verses") -> parseGetBibleChapterJson(trimmed)
            else -> emptyList()
          }
        }
        else -> emptyList()
      }
    if (containsCopyrightOrProtestNotice(verses)) return emptyList()
    return verses
  }

  internal fun parseBollsChapterJson(rawJson: String): List<BibleVerse> {
    val array = JSONArray(rawJson)
    val list = ArrayList<BibleVerse>(array.length())
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val verseNum = obj.optInt("verse", i + 1)
      val cleanText = cleanBibleHtml(obj.optString("text", ""))
      if (verseNum >= 1 && cleanText.isNotBlank()) {
        list.add(BibleVerse(number = verseNum, text = cleanText))
      }
    }
    if (containsCopyrightOrProtestNotice(list)) return emptyList()
    return list
  }

  internal fun parseHelloAoChapterJson(rawJson: String): List<BibleVerse> {
    val root = JSONObject(rawJson)
    val chapterObj = root.optJSONObject("chapter") ?: return emptyList()
    val contentArray = chapterObj.optJSONArray("content") ?: return emptyList()
    val list = ArrayList<BibleVerse>(contentArray.length())

    for (i in 0 until contentArray.length()) {
      val item = contentArray.optJSONObject(i) ?: continue
      if (!item.optString("type").equals("verse", ignoreCase = true)) continue
      val verseNum = item.optInt("number", 0)
      if (verseNum <= 0) continue

      val rawText = extractHelloAoVerseText(item)
      val cleanText = cleanBibleHtml(rawText)
      if (cleanText.isNotBlank()) {
        list.add(BibleVerse(number = verseNum, text = cleanText))
      }
    }
    if (containsCopyrightOrProtestNotice(list)) return emptyList()
    return list
  }

  private fun extractHelloAoVerseText(verseObj: JSONObject): String {
    val contentArray = verseObj.optJSONArray("content")
    if (contentArray != null) {
      val sb = StringBuilder()
      for (j in 0 until contentArray.length()) {
        val part = contentArray.opt(j)
        val fragment =
          when (part) {
            is String -> part
            is JSONObject -> {
              when {
                part.has("text") -> part.optString("text", "")
                part.has("heading") -> ""
                else -> ""
              }
            }
            else -> ""
          }
        if (fragment.isNotBlank()) {
          if (sb.isNotEmpty() && !sb.endsWith(" ") && !fragment.startsWith(",") && !fragment.startsWith(".") && !fragment.startsWith(";") && !fragment.startsWith(":") && !fragment.startsWith("?") && !fragment.startsWith("!")) {
            sb.append(' ')
          }
          sb.append(fragment.trim())
        }
      }
      val combined = sb.toString().trim()
      if (combined.isNotEmpty()) return combined
    }
    return verseObj.optString("text", "")
  }

  internal fun parseGetBibleChapterJson(rawJson: String): List<BibleVerse> {
    val root = JSONObject(rawJson)
    val versesArray = root.optJSONArray("verses") ?: return emptyList()
    val list = ArrayList<BibleVerse>(versesArray.length())
    for (i in 0 until versesArray.length()) {
      val item = versesArray.optJSONObject(i) ?: continue
      val verseNum = item.optInt("verse", i + 1)
      val cleanText = cleanBibleHtml(item.optString("text", ""))
      if (verseNum >= 1 && cleanText.isNotBlank()) {
        list.add(BibleVerse(number = verseNum, text = cleanText))
      }
    }
    if (containsCopyrightOrProtestNotice(list)) return emptyList()
    return list
  }

  internal fun parseSearchJson(rawJson: String): List<BibleSearchMatch> {
    val trimmed = rawJson.trim()
    val results =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("results") ?: return emptyList()
        else -> return emptyList()
      }
    val matches = ArrayList<BibleSearchMatch>(results.length())
    for (i in 0 until results.length()) {
      val item = results.optJSONObject(i) ?: continue
      val bookId = item.optInt("book", -1)
      val chapter = item.optInt("chapter", -1)
      val verse = item.optInt("verse", -1)
      // Filtro estricto al canon de 66 libros y capítulos canónicos (excluye deuterocanónicos y adiciones)
      val canonicalBook = BibleCatalog.bookByIdOrNull(bookId) ?: continue
      if (chapter !in 1..canonicalBook.chapters || verse < 1) continue

      val text = cleanBibleHtml(item.optString("text", ""))
      if (text.isNotBlank() && !isCopyrightOrProtestText(text)) {
        matches.add(
          BibleSearchMatch(
            bookId = canonicalBook.id,
            bookName = canonicalBook.name,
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
    fun buildHelloAoChapterUrl(translationId: String, usfmCode: String, chapter: Int): String =
      "https://bible.helloao.org/api/$translationId/$usfmCode/$chapter.json"

    fun buildChapterUrl(translationSlug: String, bookId: Int, chapter: Int): String =
      "https://bolls.life/get-text/$translationSlug/$bookId/$chapter/"

    fun buildGetBibleChapterUrl(translationSlug: String, bookId: Int, chapter: Int): String =
      "https://api.getbible.net/v2/$translationSlug/$bookId/$chapter.json"

    private val COPYRIGHT_OR_PROTEST_MARKERS: List<String> =
      listOf(
        "biblica, inc",
        "biblica inc",
        "prohibio usar",
        "me prohibio",
        "derechos de autor",
        "copyright",
        "dmca",
        "takedown",
        "traduccion niv",
        "traduccion nvi",
        "traduccion ntv",
        "traduccion lbla",
        "tyndale house",
        "lockman foundation",
        "zondervan",
        "crossway",
        "prohibited me from",
        "forbidden to use",
        "removed due to",
        "no esta disponible por derechos",
        "texto bloqueado",
      )

    /**
     * Detecta cualquier mensaje de protesta, bloqueo o aviso de derechos de autor
     * (ej. "Biblica, Inc. me prohibió usar la traducción NIV...") en un versículo.
     */
    internal fun isCopyrightOrProtestText(rawText: String): Boolean {
      if (rawText.isBlank()) return false
      val normalized = BibleSearchNormalizer.normalize(rawText)
      return COPYRIGHT_OR_PROTEST_MARKERS.any { marker -> marker in normalized }
    }

    /**
     * Valida que ningún versículo del capítulo contenga avisos de derechos de autor o protesta.
     * Si se detecta texto alterado en cualquier versículo, descarta toda la respuesta de esa fuente.
     */
    internal fun containsCopyrightOrProtestNotice(verses: List<BibleVerse>): Boolean {
      if (verses.isEmpty()) return false
      return verses.any { verse -> isCopyrightOrProtestText(verse.text) }
    }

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
 * Semilla local de capítulos esenciales y versículos clave en español cristiano
 * (RVR clásica y BLP lenguaje actual / Biblia Libre), estrictamente verificados dentro
 * del canon de 66 libros, para lectura inmediata y búsqueda sin conexión.
 */
internal object BibleOfflineSeed {
  val blpChapters: Map<Pair<Int, Int>, List<BibleVerse>> =
    mapOf(
      (19 to 23) to
        listOf(
          BibleVerse(1, "El Señor es mi pastor; nada me faltará."),
          BibleVerse(2, "Él me hace descansar en verdes prados y me guía junto a aguas tranquilas."),
          BibleVerse(3, "Renueva mis fuerzas y me conduce por caminos rectos, haciendo honor a su nombre."),
          BibleVerse(4, "Aunque camine por el valle más oscuro, no tendré miedo, porque tú estás conmigo; tu vara y tu cayado me protegen y me dan paz."),
          BibleVerse(5, "Preparas un banquete delante de mí frente a mis adversarios; unges mi cabeza con aceite y mi copa rebosa de bendición."),
          BibleVerse(6, "Ciertamente tu bondad y tu amor me acompañarán todos los días de mi vida, y en la casa del Señor viviré para siempre."),
        ),
      (43 to 3) to
        listOf(
          BibleVerse(1, "Había un líder religioso de los fariseos llamado Nicodemo, hombre importante entre los judíos."),
          BibleVerse(16, "Porque tanto amó Dios al mundo que dio a su Hijo único, para que todo el que crea en él no se pierda, sino que tenga vida eterna."),
          BibleVerse(17, "Dios no envió a su Hijo al mundo para condenarlo, sino para salvar al mundo por medio de él."),
        ),
      (50 to 4) to
        listOf(
          BibleVerse(4, "Alégrense siempre en el Señor. Se lo repito: ¡alégrense!"),
          BibleVerse(6, "No se angustien por nada; más bien, en toda situación presenten a Dios sus peticiones mediante la oración y la acción de gracias."),
          BibleVerse(7, "Y la paz de Dios, que supera todo entendimiento humano, cuidará sus corazones y sus pensamientos en Cristo Jesús."),
          BibleVerse(13, "Todo lo puedo hacer por medio de Cristo, quien me da las fuerzas."),
        ),
      (1 to 1) to
        listOf(
          BibleVerse(1, "En el principio creó Dios los cielos y la tierra."),
          BibleVerse(2, "La tierra no tenía forma y estaba vacía; la oscuridad cubría el abismo, y el Espíritu de Dios se movía sobre las aguas."),
          BibleVerse(3, "Entonces dijo Dios: «Haya luz», y hubo luz."),
        ),
    )

  private val rvrChapters: Map<Pair<Int, Int>, List<BibleVerse>> =
    mapOf(
      (19 to 23) to
        listOf(
          BibleVerse(1, "Jehová es mi pastor; nada me faltará."),
          BibleVerse(2, "En lugares de delicados pastos me hará yacer: junto a aguas de reposo me pastoreará."),
          BibleVerse(3, "Confortará mi alma; guiaráme por sendas de justicia por amor de su nombre."),
          BibleVerse(4, "Aunque ande en valle de sombra de muerte, no temeré mal alguno; porque tú estarás conmigo: tu vara y tu cayado me infundirán aliento."),
          BibleVerse(5, "Aderezarás mesa delante de mí, en presencia de mis angustiadores: ungiste mi cabeza con aceite: mi copa está rebosando."),
          BibleVerse(6, "Ciertamente el bien y la misericordia me seguirán todos los días de mi vida: y en la casa de Jehová moraré por largos días."),
        ),
      (43 to 3) to
        listOf(
          BibleVerse(1, "Y había un hombre de los fariseos que se llamaba Nicodemo, príncipe de los judíos."),
          BibleVerse(16, "Porque de tal manera amó Dios al mundo, que ha dado a su Hijo unigénito, para que todo aquel que en él cree, no se pierda, mas tenga vida eterna."),
          BibleVerse(17, "Porque no envió Dios a su Hijo al mundo, para que condene al mundo, mas para que el mundo sea salvo por él."),
        ),
      (50 to 4) to
        listOf(
          BibleVerse(4, "Gozaos en el Señor siempre: otra vez digo: Que os gocéis."),
          BibleVerse(6, "Por nada estéis afanosos; sino sean notorias vuestras peticiones delante de Dios en toda oración y ruego, con hacimiento de gracias."),
          BibleVerse(7, "Y la paz de Dios, que sobrepuja todo entendimiento, guardará vuestros corazones y vuestros entendimientos en Cristo Jesús."),
          BibleVerse(13, "Todo lo puedo en Cristo que me fortalece."),
        ),
      (1 to 1) to
        listOf(
          BibleVerse(1, "En el principio creó Dios los cielos y la tierra."),
          BibleVerse(2, "Y la tierra estaba desordenada y vacía, y las tinieblas estaban sobre la faz del abismo, y el Espíritu de Dios se movía sobre la faz de las aguas."),
          BibleVerse(3, "Y dijo Dios: Sea la luz: y fue la luz."),
        ),
    )

  fun chaptersFor(translation: BibleTranslation): Map<Pair<Int, Int>, List<BibleVerse>> =
    when (translation) {
      BibleTranslation.RVR -> rvrChapters
      BibleTranslation.BLP -> blpChapters
    }

  val extraSearchVerses: List<BibleSearchMatch> =
    listOf(
      BibleSearchMatch(43, "Juan", 1, 1, "En el principio la Palabra ya existía. La Palabra estaba con Dios, y la Palabra era Dios."),
      BibleSearchMatch(43, "Juan", 14, 6, "Jesús le contestó: Yo soy el camino, la verdad y la vida; nadie puede ir al Padre si no es por medio de mí."),
      BibleSearchMatch(43, "Juan", 14, 27, "Les dejo un regalo: paz en la mente y en el corazón. Y la paz que yo doy es un regalo que el mundo no puede dar. Así que no se angustien ni tengan miedo."),
      BibleSearchMatch(45, "Romanos", 5, 1, "Por lo tanto, ya que fuimos hechos justos a los ojos de Dios por medio de la fe, tenemos paz con Dios gracias a lo que Jesucristo nuestro Señor hizo por nosotros."),
      BibleSearchMatch(45, "Romanos", 8, 28, "Y sabemos que Dios hace que todas las cosas cooperen para el bien de quienes lo aman y son llamados según el propósito que él tiene para ellos."),
      BibleSearchMatch(45, "Romanos", 10, 17, "Así que la fe viene por oír, es decir, por oír la Buena Noticia acerca de Cristo."),
      BibleSearchMatch(46, "1 Corintios", 13, 4, "El amor es paciente y bondadoso. El amor no es celoso ni fanfarrón ni orgulloso."),
      BibleSearchMatch(46, "1 Corintios", 13, 13, "Tres cosas durarán para siempre: la fe, la esperanza y el amor; y la mayor de las tres es el amor."),
      BibleSearchMatch(46, "1 Corintios", 16, 14, "Y hagan todo con amor."),
      BibleSearchMatch(48, "Gálatas", 5, 22, "En cambio, la clase de fruto que el Espíritu produce en nuestra vida es: amor, alegría, paz, paciencia, gentileza, bondad, fidelidad."),
      BibleSearchMatch(58, "Hebreos", 11, 1, "La fe demuestra la realidad de lo que esperamos; es la evidencia de las cosas que no podemos ver."),
      BibleSearchMatch(58, "Hebreos", 11, 6, "De hecho, sin fe es imposible agradar a Dios. Todo el que desee acercarse a Dios debe creer que él existe y que él recompensa a los que lo buscan con sinceridad."),
      BibleSearchMatch(62, "1 Juan", 4, 8, "Pero el que no ama no conoce a Dios, porque Dios es amor."),
      BibleSearchMatch(20, "Proverbios", 3, 5, "Confía en el Señor con todo tu corazón; no dependas de tu propio entendimiento."),
      BibleSearchMatch(23, "Isaías", 41, 10, "No tengas miedo, porque yo estoy contigo; no te desalientes, porque yo soy tu Dios. Te daré fuerzas y te ayudaré; te sostendré con mi mano derecha victoriosa."),
      BibleSearchMatch(19, "Salmos", 34, 18, "El Señor está cerca de los que tienen quebrantado el corazón; él rescata a los de espíritu destrozado."),
      BibleSearchMatch(19, "Salmos", 119, 105, "Tu palabra es una lámpara que guía mis pies y una luz para mi camino."),
      BibleSearchMatch(6, "Josué", 1, 9, "Mi mandato es: ¡Sé fuerte y valiente! No tengas miedo ni te desanimes, porque el Señor tu Dios está contigo dondequiera que vayas."),
      BibleSearchMatch(40, "Mateo", 11, 28, "Luego dijo Jesús: Vengan a mí todos los que están cansados y llevan cargas pesadas, y yo les daré descanso."),
      BibleSearchMatch(41, "Marcos", 11, 22, "Entonces Jesús les dijo a los discípulos: Tengan fe en Dios."),
      BibleSearchMatch(59, "Santiago", 1, 5, "Si necesitan sabiduría, pídansela a nuestro generoso Dios, y él se la dará; no los reprenderá por pedirla."),
    )

  fun randomCanonicalVerse(random: Random = Random.Default): BibleSearchMatch {
    val canonicalPool =
      extraSearchVerses.filter { BibleCatalog.isCanonicalChapter(it.bookId, it.chapter) }
    return canonicalPool[random.nextInt(canonicalPool.size)]
  }

  fun searchMatches(
    normalizedQuery: String,
    translation: BibleTranslation = BibleTranslation.DEFAULT,
    cachedChapters: Map<Pair<Int, Int>, List<BibleVerse>> = emptyMap(),
  ): List<BibleSearchMatch> {
    if (normalizedQuery.isBlank() || BibleCatalog.isExcludedApocryphalQuery(normalizedQuery)) {
      return emptyList()
    }
    val merged = LinkedHashMap<Triple<Int, Int, Int>, BibleSearchMatch>()

    fun collectFrom(chaptersMap: Map<Pair<Int, Int>, List<BibleVerse>>) {
      chaptersMap.forEach { (key, verses) ->
        val (bookId, chapter) = key
        val book = BibleCatalog.bookByIdOrNull(bookId) ?: return@forEach
        if (chapter !in 1..book.chapters) return@forEach
        verses.forEach { verse ->
          val normalizedText = BibleSearchNormalizer.normalize(verse.text)
          if (normalizedText.contains(normalizedQuery)) {
            merged.putIfAbsent(
              Triple(bookId, chapter, verse.number),
              BibleSearchMatch(
                bookId = bookId,
                bookName = book.name,
                chapter = chapter,
                verse = verse.number,
                text = verse.text,
              ),
            )
          }
        }
      }
    }

    // Priorizar caché local completo descargado de esta versión y luego semilla integrada
    collectFrom(cachedChapters)
    collectFrom(chaptersFor(translation))

    extraSearchVerses.forEach { match ->
      if (
        BibleCatalog.isCanonicalChapter(match.bookId, match.chapter) &&
          BibleSearchNormalizer.normalize(match.text).contains(normalizedQuery)
      ) {
        merged.putIfAbsent(Triple(match.bookId, match.chapter, match.verse), match)
      }
    }

    return BibleRepository.prioritizeWholeWordMatches(merged.values.toList(), normalizedQuery)
  }
}
