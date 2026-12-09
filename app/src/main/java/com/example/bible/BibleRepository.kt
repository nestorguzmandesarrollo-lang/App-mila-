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
 * Repositorio bíblico para Reina-Valera 1960 (RVR1960).
 * Combina consultas en vivo a la API gratuita de Bolls (bolls.life)
 * con caché local persistente en almacenamiento interno y capítulos base integrados
 * para lectura y búsqueda sin conexión.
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
      val cachedFile = File(cacheDir, "rvr1960_${bookId}_${chapter}.json")
      if (cachedFile.exists()) {
        runCatching { parseChapterJson(cachedFile.readText()) }
          .getOrNull()
          ?.takeIf { it.isNotEmpty() }
          ?.let { return@withContext BibleChapterResult.Success(verses = it) }
      }

      // Intentar obtener capítulo en línea desde Bolls Bible API (RVR1960)
      val remoteResult =
        runCatching {
          val url = "https://bolls.life/get-text/RVR1960/$bookId/$chapter/"
          val request = Request.Builder().url(url).get().build()
          client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            val parsed = parseChapterJson(body)
            if (parsed.isNotEmpty()) {
              cachedFile.writeText(body)
            }
            parsed
          }
        }.getOrNull()

      if (!remoteResult.isNullOrEmpty()) {
        return@withContext BibleChapterResult.Success(verses = remoteResult)
      }

      // Respaldo local integrado para capítulos clave cuando no hay internet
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

  suspend fun searchKeyword(query: String): List<BibleSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2) return@withContext emptyList()

      val remoteMatches =
        runCatching {
          val encoded = Uri.encode(trimmed)
          val url = "https://bolls.life/v2/find/RVR1960/?search=$encoded&limit=50&page=1"
          val request = Request.Builder().url(url).get().build()
          client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            parseSearchJson(body)
          }
        }.getOrNull()

      if (!remoteMatches.isNullOrEmpty()) {
        return@withContext remoteMatches
      }

      // Búsqueda local de respaldo en capítulos cacheados y semilla integrada
      searchLocalFallback(trimmed)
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
    val root = JSONObject(rawJson)
    val results = root.optJSONArray("results") ?: return emptyList()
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

  private fun searchLocalFallback(query: String): List<BibleSearchMatch> {
    val normalizedQuery = query.lowercase()
    val matches = mutableListOf<BibleSearchMatch>()

    BibleOfflineSeed.chapters.forEach { (key, verses) ->
      val (bookId, chapter) = key
      val bookName = BibleCatalog.bookById(bookId).name
      verses.forEach { verse ->
        if (verse.text.lowercase().contains(normalizedQuery)) {
          matches.add(
            BibleSearchMatch(
              bookId = bookId,
              bookName = bookName,
              chapter = chapter,
              verse = verse.number,
              text = verse.text,
            )
          )
        }
      }
    }

    cacheDir.listFiles()?.forEach { file ->
      val parts = file.nameWithoutExtension.split("_")
      if (parts.size == 3) {
        val bookId = parts[1].toIntOrNull()
        val chapter = parts[2].toIntOrNull()
        if (bookId != null && chapter != null && !BibleOfflineSeed.chapters.containsKey(bookId to chapter)) {
          val bookName = BibleCatalog.bookById(bookId).name
          runCatching { parseChapterJson(file.readText()) }.getOrNull()?.forEach { verse ->
            if (verse.text.lowercase().contains(normalizedQuery)) {
              matches.add(
                BibleSearchMatch(
                  bookId = bookId,
                  bookName = bookName,
                  chapter = chapter,
                  verse = verse.number,
                  text = verse.text,
                )
              )
            }
          }
        }
      }
    }

    return matches.take(50)
  }

  private fun cleanBibleHtml(raw: String): String {
    // Eliminar etiquetas Strong o notas internas si aparecen
    val withoutStrongs = raw.replace(Regex("<S>.*?</S>", RegexOption.IGNORE_CASE), "")
    val spanned = HtmlCompat.fromHtml(withoutStrongs, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
    return spanned.replace(Regex("\\s+"), " ").trim()
  }
}

/**
 * Semilla local de capítulos esenciales (Reina-Valera 1960) para garantizar
 * disponibilidad inmediata incluso sin conexión a internet.
 */
private object BibleOfflineSeed {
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
}
