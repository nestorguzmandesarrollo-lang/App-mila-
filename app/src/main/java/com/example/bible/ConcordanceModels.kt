package com.example.bible

import com.example.model.DailyReflectionCatalog
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class ConcordanceVerseEntry(
  val bookId: Int,
  val bookName: String,
  val chapter: Int,
  val verse: Int,
  val text: String,
) {
  val reference: String
    get() = "$bookName $chapter:$verse"
}

data class ConcordanceTermItem(
  val normalizedTerm: String,
  val displayTerm: String,
  val count: Int,
  val isCombination: Boolean = false,
  val queryTokens: List<String> = listOf(normalizedTerm),
)

data class ConcordanceIndex(
  val verses: List<ConcordanceVerseEntry>,
  val terms: List<ConcordanceTermItem>,
  val versesByTerm: Map<String, List<ConcordanceVerseEntry>>,
)

object ConcordanceTextUtils {
  private val WORD_REGEX = Regex("\\p{L}{2,}")
  private val NON_LETTER_DIGIT_REGEX = Regex("[^\\p{L}\\p{N}]")
  private val WHITESPACE_REGEX = Regex("\\s+")
  private val LEADING_IGNORED_CHARS: Set<Char> =
    setOf('¿', '¡', '"', '\'', '«', '»', '“', '”', '‘', '’', '(', '[', '—', '-', '…', '.', ',', ';', ':')

  fun createSpanishBaseCollator(): Collator {
    val collator =
      runCatching { Collator.getInstance(Locale.forLanguageTag("es")) }
        .getOrElse { Collator.getInstance(Locale("es", "ES")) }
    runCatching {
      collator.strength = Collator.PRIMARY
      collator.decomposition = Collator.CANONICAL_DECOMPOSITION
    }
    return collator
  }

  fun createSpanishTertiaryCollator(): Collator {
    val collator =
      runCatching { Collator.getInstance(Locale.forLanguageTag("es")) }
        .getOrElse { Collator.getInstance(Locale("es", "ES")) }
    runCatching {
      collator.strength = Collator.TERTIARY
      collator.decomposition = Collator.CANONICAL_DECOMPOSITION
    }
    return collator
  }

  fun safeNormalize(rawInput: String?): String {
    val text = rawInput?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return runCatching { BibleSearchNormalizer.normalize(text) }
      .getOrElse { text.lowercase(Locale.ROOT) }
  }

  /**
   * Prepara el texto del versículo para ordenamiento alfabético ignorando
   * signos de apertura (¿, ¡), comillas y espacios iniciales.
   */
  fun sortableVerseKey(rawText: String?): String {
    val safeText = rawText?.trim().orEmpty()
    if (safeText.isEmpty()) return ""
    return safeText
      .trimStart { ch -> ch.isWhitespace() || ch in LEADING_IGNORED_CHARS }
      .trim()
  }

  fun sortVersesAlphabetically(verses: List<ConcordanceVerseEntry>): List<ConcordanceVerseEntry> {
    if (verses.size <= 1) return verses
    val validVerses = verses.filter { it.text.isNotBlank() && it.bookName.isNotBlank() }
    if (validVerses.size <= 1) return validVerses
    return runCatching {
      val primaryCollator = createSpanishBaseCollator()
      val tertiaryCollator = createSpanishTertiaryCollator()
      validVerses.sortedWith { a, b ->
        val keyA = sortableVerseKey(a.text)
        val keyB = sortableVerseKey(b.text)
        val primary = primaryCollator.compare(keyA, keyB)
        if (primary != 0) return@sortedWith primary
        val tertiary = tertiaryCollator.compare(keyA, keyB)
        if (tertiary != 0) return@sortedWith tertiary
        compareValuesBy(a, b, { it.bookId }, { it.chapter }, { it.verse })
      }
    }.getOrElse {
      validVerses.sortedBy { safeNormalize(sortableVerseKey(it.text)) }
    }
  }

  fun tokenizeNormalizedWords(rawInput: String?): List<String> {
    val safeText = rawInput?.trim().orEmpty()
    if (safeText.isEmpty()) return emptyList()
    return WORD_REGEX
      .findAll(safeText)
      .map { match -> safeNormalize(match.value) }
      .filter { it.length >= 2 }
      .toList()
  }

  fun extractSingleWordToken(rawQuery: String?): String {
    val withoutSpaces = rawQuery?.replace(WHITESPACE_REGEX, "").orEmpty()
    if (withoutSpaces.isBlank()) return ""
    return safeNormalize(withoutSpaces)
      .replace(NON_LETTER_DIGIT_REGEX, "")
  }

  /**
   * Encuentra los rangos exactos en [originalText] correspondientes a [queryTokens]
   * usando escaneo directo de límites de palabra (sin Regex lookbehind) y preservando tildes.
   */
  fun findHighlightRanges(
    originalText: String?,
    queryTokens: List<String>,
    exactWordOnly: Boolean = true,
  ): List<IntRange> {
    val safeText = originalText ?: return emptyList()
    if (safeText.isBlank()) return emptyList()

    val cleanTokens =
      queryTokens
        .map { extractSingleWordToken(it) }
        .filter { it.length >= 2 }
        .distinct()
    if (cleanTokens.isEmpty()) return emptyList()

    return runCatching {
      val normBuilder = StringBuilder(safeText.length)
      val normToOriginalIndex = ArrayList<Int>(safeText.length)

      for (origIdx in safeText.indices) {
        val decomposed = Normalizer.normalize(safeText[origIdx].toString(), Normalizer.Form.NFD)
        for (ch in decomposed) {
          if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
          normBuilder.append(ch.lowercaseChar())
          normToOriginalIndex.add(origIdx)
        }
      }

      val normalizedText = normBuilder.toString()
      if (normalizedText.isEmpty()) return@runCatching emptyList()

      val rawRanges = mutableListOf<IntRange>()
      for (token in cleanTokens) {
        var searchStart = 0
        while (searchStart <= normalizedText.length - token.length) {
          val foundIdx = normalizedText.indexOf(token, startIndex = searchStart)
          if (foundIdx < 0) break

          val leftOk = foundIdx == 0 || !normalizedText[foundIdx - 1].isLetterOrDigit()
          val endExclusive = foundIdx + token.length
          val rightOk =
            if (exactWordOnly) {
              endExclusive == normalizedText.length || !normalizedText[endExclusive].isLetterOrDigit()
            } else {
              true
            }

          if (leftOk && rightOk) {
            var actualEndInclusive = endExclusive - 1
            if (!exactWordOnly) {
              var extend = endExclusive
              while (extend < normalizedText.length && normalizedText[extend].isLetter()) {
                actualEndInclusive = extend
                extend++
              }
            }
            val startOrig = normToOriginalIndex.getOrNull(foundIdx)
            val endOrig = normToOriginalIndex.getOrNull(actualEndInclusive)
            if (startOrig != null && endOrig != null && startOrig <= endOrig) {
              rawRanges.add(startOrig..endOrig)
            }
          }
          searchStart = foundIdx + 1
        }
      }

      if (rawRanges.isEmpty()) return@runCatching emptyList()
      val sorted = rawRanges.sortedBy { it.first }
      val merged = ArrayList<IntRange>(sorted.size)
      var current = sorted.first()
      for (i in 1 until sorted.size) {
        val next = sorted[i]
        if (next.first <= current.last + 1) {
          current = current.first..maxOf(current.last, next.last)
        } else {
          merged.add(current)
          current = next
        }
      }
      merged.add(current)
      merged
    }.getOrDefault(emptyList())
  }
}

object ConcordanceIndexCache {
  @Volatile
  private var cachedKey: Int = -1

  @Volatile
  private var cachedIndex: ConcordanceIndex? = null

  fun getIfMatches(cachedChapterCount: Int): ConcordanceIndex? {
    val current = cachedIndex
    return if (current != null && cachedKey == cachedChapterCount) current else null
  }

  fun put(cachedChapterCount: Int, index: ConcordanceIndex) {
    cachedKey = cachedChapterCount
    cachedIndex = index
  }

  fun clear() {
    cachedKey = -1
    cachedIndex = null
  }
}

object ConcordanceIndexBuilder {
  private val SPANISH_STOP_WORDS: Set<String> =
    setOf(
      "al", "algo", "algun", "alguna", "algunas", "alguno", "algunos", "ante", "antes",
      "aquel", "aquella", "aquellas", "aquello", "aquellos", "aqui", "asi", "aun", "aunque",
      "bajo", "cada", "casi", "como", "con", "contra", "cual", "cuales", "cuando", "cuanto",
      "de", "del", "desde", "donde", "dos", "el", "ella", "ellas", "ello", "ellos", "en",
      "entre", "era", "eran", "eres", "es", "esa", "esas", "ese", "eso", "esos", "esta",
      "estaba", "estaban", "estan", "estas", "este", "esto", "estos", "fue", "fueron",
      "ha", "habia", "han", "has", "hasta", "hay", "he", "hemos", "hizo", "hoy",
      "la", "las", "le", "les", "lo", "los", "mas", "me", "mi", "mia", "mio", "mis", "mismo",
      "mucho", "muchos", "muy", "nada", "ni", "no", "nos", "nosotros", "nuestra", "nuestro",
      "nuestros", "nuestras", "o", "os", "otra", "otras", "otro", "otros", "para", "pero",
      "por", "porque", "pues", "que", "quien", "quienes", "se", "sea", "sean", "ser",
      "sera", "seran", "si", "sido", "siempre", "sin", "sino", "sobre", "sois", "solo",
      "somos", "son", "soy", "su", "sus", "suya", "suyo", "tal", "tambien", "tan",
      "tanto", "te", "tengo", "ti", "tiene", "tienen", "toda", "todas", "todo", "todos",
      "tu", "tus", "tuya", "tuyo", "un", "una", "unas", "uno", "unos", "vosotros",
      "vuestra", "vuestro", "vuestros", "vuestras", "ya", "yo",
    )

  private val WORD_REGEX = Regex("\\p{L}{2,}")

  fun buildDefaultCorpus(
    cachedChapters: Map<Pair<Int, Int>, List<BibleVerse>> = emptyMap(),
  ): List<ConcordanceVerseEntry> {
    val merged = LinkedHashMap<Triple<Int, Int, Int>, ConcordanceVerseEntry>()

    fun addValidatedVerse(
      bookId: Int,
      bookName: String?,
      chapter: Int,
      verseNumber: Int,
      rawText: String?,
    ) {
      val book = BibleCatalog.bookByIdOrNull(bookId) ?: return
      if (chapter !in 1..book.chapters || verseNumber < 1) return
      val cleanText = rawText?.trim().orEmpty()
      if (cleanText.isEmpty() || BibleRepository.isCopyrightOrProtestText(cleanText)) return
      val safeBookName = bookName?.takeIf { it.isNotBlank() } ?: book.name
      merged.putIfAbsent(
        Triple(bookId, chapter, verseNumber),
        ConcordanceVerseEntry(bookId, safeBookName, chapter, verseNumber, cleanText),
      )
    }

    // 1. Capítulos descargados en caché local por el usuario (prioridad si existen)
    cachedChapters.forEach { (key, verses) ->
      val (bookId, chapter) = key
      verses.forEach { verse ->
        addValidatedVerse(bookId, null, chapter, verse.number, verse.text)
      }
    }

    // 2. Capítulos base RVR integrados en la app
    BibleOfflineSeed.chaptersFor(BibleTranslation.RVR).forEach { (key, verses) ->
      val (bookId, chapter) = key
      verses.forEach { verse ->
        addValidatedVerse(bookId, null, chapter, verse.number, verse.text)
      }
    }

    // 3. Corpus bíblico completo de concordancia (Antiguo y Nuevo Testamento)
    ConcordanceVerseCorpus.verses.forEach { entry ->
      addValidatedVerse(entry.bookId, entry.bookName, entry.chapter, entry.verse, entry.text)
    }

    // 4. Versículos semilla de búsqueda y reflexiones del día
    BibleOfflineSeed.extraSearchVerses.forEach { match ->
      addValidatedVerse(match.bookId, match.bookName, match.chapter, match.verse, match.text)
    }

    DailyReflectionCatalog.reflections.forEach { reflection ->
      addValidatedVerse(
        bookId = reflection.bookId,
        bookName = null,
        chapter = reflection.chapter,
        verseNumber = reflection.verseNumber,
        rawText = reflection.verseText,
      )
    }

    return merged.values.toList()
  }

  fun buildIndex(verses: List<ConcordanceVerseEntry>): ConcordanceIndex {
    val versesByTerm = LinkedHashMap<String, MutableList<ConcordanceVerseEntry>>()
    val surfaceFormsByTerm = HashMap<String, MutableMap<String, Int>>()
    val spanishLocale = Locale.forLanguageTag("es")

    verses.forEach { entry ->
      val safeText = entry.text.trim()
      if (safeText.isEmpty() || entry.bookName.isBlank()) return@forEach

      val seenInVerse = HashSet<String>()
      WORD_REGEX.findAll(safeText).forEach { match ->
        val rawWord = match.value
        val norm = ConcordanceTextUtils.safeNormalize(rawWord)
        if (norm.length < 2 || norm in SPANISH_STOP_WORDS) return@forEach

        val formCounts = surfaceFormsByTerm.getOrPut(norm) { HashMap() }
        val lowerRaw = rawWord.lowercase(spanishLocale)
        formCounts[lowerRaw] = (formCounts[lowerRaw] ?: 0) + 1

        if (seenInVerse.add(norm)) {
          versesByTerm.getOrPut(norm) { ArrayList() }.add(entry)
        }
      }
    }

    val collator = ConcordanceTextUtils.createSpanishBaseCollator()
    val terms =
      versesByTerm.entries
        .map { (norm, list) ->
          val bestLower =
            surfaceFormsByTerm[norm]
              ?.entries
              ?.maxWithOrNull { a, b ->
                val aAccented = a.key.any { it.code > 127 }
                val bAccented = b.key.any { it.code > 127 }
                when {
                  a.value != b.value -> a.value.compareTo(b.value)
                  aAccented != bAccented -> aAccented.compareTo(bAccented)
                  else -> 0
                }
              }
              ?.key ?: norm
          val display = formatTermForDisplay(bestLower)
          ConcordanceTermItem(
            normalizedTerm = norm,
            displayTerm = display,
            count = list.size,
            isCombination = false,
            queryTokens = listOf(norm),
          )
        }
        .sortedWith { a, b ->
          runCatching { collator.compare(a.displayTerm, b.displayTerm) }
            .getOrElse { a.normalizedTerm.compareTo(b.normalizedTerm) }
        }

    return ConcordanceIndex(
      verses = verses,
      terms = terms,
      versesByTerm = versesByTerm,
    )
  }

  private fun formatTermForDisplay(lowerWord: String): String {
    if (lowerWord.isEmpty()) return lowerWord
    val first = lowerWord.first().uppercaseChar()
    return first + lowerWord.substring(1)
  }

  fun searchMatchingTerms(
    index: ConcordanceIndex,
    rawQuery: String?,
  ): List<ConcordanceTermItem> {
    val token = ConcordanceTextUtils.extractSingleWordToken(rawQuery)
    if (token.isEmpty()) return index.terms

    val exact = ArrayList<ConcordanceTermItem>()
    val prefix = ArrayList<ConcordanceTermItem>()
    val contains = ArrayList<ConcordanceTermItem>()

    index.terms.forEach { term ->
      when {
        term.normalizedTerm == token -> exact.add(term)
        term.normalizedTerm.startsWith(token) -> prefix.add(term)
        term.normalizedTerm.contains(token) -> contains.add(term)
      }
    }
    return exact + prefix + contains
  }

  fun filterVersesForExactWord(
    index: ConcordanceIndex,
    normalizedWord: String?,
  ): List<ConcordanceVerseEntry> {
    val cleanWord = ConcordanceTextUtils.extractSingleWordToken(normalizedWord)
    if (cleanWord.length < 2) return emptyList()
    val matching = index.versesByTerm[cleanWord].orEmpty()
    return ConcordanceTextUtils.sortVersesAlphabetically(matching)
  }
}
