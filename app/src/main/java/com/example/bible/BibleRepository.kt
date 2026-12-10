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
 * Repositorio bíblico multi-versión en español latinoamericano (NTV, NVI, DHH y RV1960).
 * Descarga capítulos completos desde la API pública de Bolls
 * (https://bolls.life/get-text/{codigoVersion}/{bookNumber}/{chapter}/),
 * persiste la versión elegida en DataStore y mantiene caché offline separada por versión.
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
      val cachedFile = cacheFileFor(translation, bookId, chapter)
      if (cachedFile.exists()) {
        runCatching { parseChapterJson(cachedFile.readText()) }
          .getOrNull()
          ?.takeIf { it.isNotEmpty() }
          ?.let { return@withContext BibleChapterResult.Success(verses = it) }
      }

      // Descargar capítulo completo desde Bolls Bible API en la traducción seleccionada
      var remoteResult: List<BibleVerse>? = null
      for (slug in translation.apiSlugs) {
        remoteResult = fetchChapterFromSlug(slug, bookId, chapter, cachedFile)
        if (!remoteResult.isNullOrEmpty()) break
      }

      if (!remoteResult.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(verses = remoteResult)
      }

      // Respaldo local integrado para capítulos base cuando no hay internet
      val fallback = BibleOfflineSeed.chaptersFor(translation)[bookId to chapter]
      if (!fallback.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(
          verses = fallback,
          isOfflineFallback = true,
        )
      }

      BibleChapterResult.Error(
        "No se pudo cargar este capítulo en ${translation.displayAcronym} sin conexión. Verifica tu acceso a internet e inténtalo de nuevo."
      )
    }

  private fun fetchChapterFromSlug(
    translationSlug: String,
    bookId: Int,
    chapter: Int,
    cachedFile: File,
  ): List<BibleVerse>? =
    runCatching {
      val url = buildChapterUrl(translationSlug, bookId, chapter)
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

  suspend fun searchKeyword(
    query: String,
    translation: BibleTranslation = BibleTranslation.DEFAULT,
  ): List<BibleSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      val normalizedQuery = BibleSearchNormalizer.normalize(trimmed)
      if (normalizedQuery.length < 2) return@withContext emptyList()

      val remoteMatches = fetchRemoteKeywordMatches(trimmed, normalizedQuery, translation)
      val localMatches =
        BibleOfflineSeed.searchMatches(
          normalizedQuery = normalizedQuery,
          translation = translation,
          cachedChapters = readCachedChaptersFor(translation),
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
    translation: BibleTranslation,
  ): List<BibleSearchMatch> {
    for (slug in translation.apiSlugs) {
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

  private fun readCachedChaptersFor(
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
    fun buildChapterUrl(translationSlug: String, bookId: Int, chapter: Int): String =
      "https://bolls.life/get-text/$translationSlug/$bookId/$chapter/"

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
 * Semilla local de capítulos esenciales y versículos clave en español de México / Latinoamérica
 * (NTV por defecto, con respaldo clásico para RVR1960 si el usuario elige esa versión)
 * para garantizar lectura inmediata y búsqueda sin tildes incluso sin conexión.
 */
internal object BibleOfflineSeed {
  val latamChapters: Map<Pair<Int, Int>, List<BibleVerse>> =
    mapOf(
      (19 to 23) to
        listOf(
          BibleVerse(1, "El Señor es mi pastor; tengo todo lo que necesito."),
          BibleVerse(2, "En verdes prados me deja descansar; me conduce junto a arroyos tranquilos."),
          BibleVerse(3, "Él renueva mis fuerzas. Me guía por sendas correctas, y así da honra a su nombre."),
          BibleVerse(4, "Aun cuando yo pase por el valle más oscuro, no temeré, porque tú estás a mi lado. Tu vara y tu cayado me protegen y me confortan."),
          BibleVerse(5, "Me preparas un banquete en presencia de mis enemigos. Me honras ungiendo mi cabeza con aceite. Mi copa se desborda de bendiciones."),
          BibleVerse(6, "Ciertamente tu bondad y tu amor inagotable me seguirán todos los días de mi vida, y en la casa del Señor viviré por siempre."),
        ),
      (43 to 3) to
        listOf(
          BibleVerse(1, "Había un hombre llamado Nicodemo, un líder religioso judío de los fariseos."),
          BibleVerse(16, "Pues Dios amó tanto al mundo que dio a su único Hijo, para que todo el que crea en él no se pierda, sino que tenga vida eterna."),
          BibleVerse(17, "Dios no envió a su Hijo al mundo para condenar al mundo, sino para salvarlo por medio de él."),
        ),
      (50 to 4) to
        listOf(
          BibleVerse(4, "Estén siempre llenos de alegría en el Señor. Lo repito: ¡alégrense!"),
          BibleVerse(6, "No se preocupen por nada; en cambio, oren por todo. Díganle a Dios lo que necesitan y denle gracias por todo lo que él ha hecho."),
          BibleVerse(7, "Así experimentarán la paz de Dios, que supera todo lo que podemos entender. La paz de Dios cuidará su corazón y su mente mientras vivan en Cristo Jesús."),
          BibleVerse(13, "Pues todo lo puedo hacer por medio de Cristo, quien me da las fuerzas."),
        ),
      (1 to 1) to
        listOf(
          BibleVerse(1, "En el principio, Dios creó los cielos y la tierra."),
          BibleVerse(2, "La tierra no tenía forma y estaba vacía, y la oscuridad cubría las aguas profundas; y el Espíritu de Dios se movía en el aire sobre la superficie de las aguas."),
          BibleVerse(3, "Entonces Dios dijo: «Que haya luz», y hubo luz."),
        ),
    )

  private val rv1960Chapters: Map<Pair<Int, Int>, List<BibleVerse>> =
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

  fun chaptersFor(translation: BibleTranslation): Map<Pair<Int, Int>, List<BibleVerse>> =
    when (translation) {
      BibleTranslation.RV1960 -> rv1960Chapters
      BibleTranslation.NTV, BibleTranslation.NVI, BibleTranslation.DHH -> latamChapters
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

  fun searchMatches(
    normalizedQuery: String,
    translation: BibleTranslation = BibleTranslation.DEFAULT,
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

    // Priorizar caché local completo descargado de esta versión y luego semilla integrada
    collectFrom(cachedChapters)
    collectFrom(chaptersFor(translation))

    extraSearchVerses.forEach { match ->
      if (BibleSearchNormalizer.normalize(match.text).contains(normalizedQuery)) {
        merged.putIfAbsent(Triple(match.bookId, match.chapter, match.verse), match)
      }
    }

    return BibleRepository.prioritizeWholeWordMatches(merged.values.toList(), normalizedQuery)
  }
}
