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
  private val COMBINING_MARK_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
  private val LEADING_IGNORED_CHARS: Set<Char> =
    setOf('¿', '¡', '"', '\'', '«', '»', '“', '”', '‘', '’', '(', '[', '—', '-', '…', '.', ',', ';', ':')

  fun createSpanishBaseCollator(): Collator =
    Collator.getInstance(Locale.forLanguageTag("es")).apply {
      strength = Collator.PRIMARY
      decomposition = Collator.CANONICAL_DECOMPOSITION
    }

  fun createSpanishTertiaryCollator(): Collator =
    Collator.getInstance(Locale.forLanguageTag("es")).apply {
      strength = Collator.TERTIARY
      decomposition = Collator.CANONICAL_DECOMPOSITION
    }

  /**
   * Prepara el texto del versículo para ordenamiento alfabético ignorando
   * signos de apertura (¿, ¡), comillas y espacios iniciales.
   */
  fun sortableVerseKey(rawText: String): String =
    rawText
      .trimStart { ch -> ch.isWhitespace() || ch in LEADING_IGNORED_CHARS }
      .trim()

  fun sortVersesAlphabetically(verses: List<ConcordanceVerseEntry>): List<ConcordanceVerseEntry> {
    if (verses.size <= 1) return verses
    val primaryCollator = createSpanishBaseCollator()
    val tertiaryCollator = createSpanishTertiaryCollator()
    return verses.sortedWith { a, b ->
      val keyA = sortableVerseKey(a.text)
      val keyB = sortableVerseKey(b.text)
      val primary = primaryCollator.compare(keyA, keyB)
      if (primary != 0) return@sortedWith primary
      val tertiary = tertiaryCollator.compare(keyA, keyB)
      if (tertiary != 0) return@sortedWith tertiary
      compareValuesBy(a, b, { it.bookId }, { it.chapter }, { it.verse })
    }
  }

  fun tokenizeNormalizedWords(rawInput: String): List<String> {
    if (rawInput.isBlank()) return emptyList()
    return WORD_REGEX
      .findAll(rawInput)
      .map { match -> BibleSearchNormalizer.normalize(match.value) }
      .filter { it.length >= 2 }
      .toList()
  }

  fun extractQueryTokens(rawQuery: String): List<String> =
    tokenizeNormalizedWords(rawQuery).distinct()

  /**
   * Encuentra los rangos exactos en [originalText] correspondientes a cada token de [queryTokens],
   * ignorando mayúsculas, minúsculas y tildes/diacríticos en español.
   */
  fun findHighlightRanges(
    originalText: String,
    queryTokens: List<String>,
    exactWordOnly: Boolean = true,
  ): List<IntRange> {
    val cleanTokens =
      queryTokens
        .map { BibleSearchNormalizer.normalize(it) }
        .filter { it.length >= 2 }
        .distinct()
    if (originalText.isBlank() || cleanTokens.isEmpty()) return emptyList()

    val normBuilder = StringBuilder(originalText.length)
    val normToOriginalIndex = ArrayList<Int>(originalText.length)

    for (origIdx in originalText.indices) {
      val decomposed = Normalizer.normalize(originalText[origIdx].toString(), Normalizer.Form.NFD)
      for (ch in decomposed) {
        if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
        normBuilder.append(ch.lowercaseChar())
        normToOriginalIndex.add(origIdx)
      }
    }

    val normalizedText = normBuilder.toString()
    if (normalizedText.isEmpty()) return emptyList()

    val rawRanges = mutableListOf<IntRange>()
    for (token in cleanTokens) {
      val pattern =
        if (exactWordOnly) {
          Regex("(?<![\\p{L}\\p{N}])${Regex.escape(token)}(?![\\p{L}\\p{N}])")
        } else {
          Regex("(?<![\\p{L}\\p{N}])${Regex.escape(token)}[\\p{L}]*")
        }
      pattern.findAll(normalizedText).forEach { match ->
        val startOrig = normToOriginalIndex.getOrNull(match.range.first) ?: return@forEach
        val endOrig = normToOriginalIndex.getOrNull(match.range.last) ?: return@forEach
        rawRanges.add(startOrig..endOrig)
      }
    }

    if (rawRanges.isEmpty()) return emptyList()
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
    return merged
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

    // 1. Capítulos descargados en caché local por el usuario (prioridad si existen)
    cachedChapters.forEach { (key, verses) ->
      val (bookId, chapter) = key
      val book = BibleCatalog.bookByIdOrNull(bookId) ?: return@forEach
      if (chapter !in 1..book.chapters) return@forEach
      verses.forEach { verse ->
        if (verse.number >= 1 && verse.text.isNotBlank() && !BibleRepository.isCopyrightOrProtestText(verse.text)) {
          merged.putIfAbsent(
            Triple(bookId, chapter, verse.number),
            ConcordanceVerseEntry(bookId, book.name, chapter, verse.number, verse.text.trim()),
          )
        }
      }
    }

    // 2. Capítulos base RVR integrados en la app
    BibleOfflineSeed.chaptersFor(BibleTranslation.RVR).forEach { (key, verses) ->
      val (bookId, chapter) = key
      val book = BibleCatalog.bookByIdOrNull(bookId) ?: return@forEach
      if (chapter !in 1..book.chapters) return@forEach
      verses.forEach { verse ->
        merged.putIfAbsent(
          Triple(bookId, chapter, verse.number),
          ConcordanceVerseEntry(bookId, book.name, chapter, verse.number, verse.text.trim()),
        )
      }
    }

    // 3. Corpus bíblico completo de concordancia (Antiguo y Nuevo Testamento)
    ConcordanceVerseCorpus.verses.forEach { entry ->
      if (BibleCatalog.isCanonicalChapter(entry.bookId, entry.chapter)) {
        merged.putIfAbsent(Triple(entry.bookId, entry.chapter, entry.verse), entry)
      }
    }

    // 4. Versículos semilla de búsqueda y reflexiones del día
    BibleOfflineSeed.extraSearchVerses.forEach { match ->
      if (BibleCatalog.isCanonicalChapter(match.bookId, match.chapter)) {
        merged.putIfAbsent(
          Triple(match.bookId, match.chapter, match.verse),
          ConcordanceVerseEntry(match.bookId, match.bookName, match.chapter, match.verse, match.text.trim()),
        )
      }
    }

    DailyReflectionCatalog.reflections.forEach { reflection ->
      if (reflection.verseNumber >= 1 && BibleCatalog.isCanonicalChapter(reflection.bookId, reflection.chapter)) {
        val book = BibleCatalog.bookById(reflection.bookId)
        merged.putIfAbsent(
          Triple(reflection.bookId, reflection.chapter, reflection.verseNumber),
          ConcordanceVerseEntry(
            bookId = book.id,
            bookName = book.name,
            chapter = reflection.chapter,
            verse = reflection.verseNumber,
            text = reflection.verseText.trim(),
          ),
        )
      }
    }

    return merged.values.toList()
  }

  fun buildIndex(verses: List<ConcordanceVerseEntry>): ConcordanceIndex {
    val versesByTerm = LinkedHashMap<String, MutableList<ConcordanceVerseEntry>>()
    val surfaceFormsByTerm = HashMap<String, MutableMap<String, Int>>()

    verses.forEach { entry ->
      val seenInVerse = HashSet<String>()
      WORD_REGEX.findAll(entry.text).forEach { match ->
        val rawWord = match.value
        val norm = BibleSearchNormalizer.normalize(rawWord)
        if (norm.length < 2 || norm in SPANISH_STOP_WORDS) return@forEach

        val formCounts = surfaceFormsByTerm.getOrPut(norm) { HashMap() }
        val lowerRaw = rawWord.lowercase(Locale.forLanguageTag("es"))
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
        .sortedWith { a, b -> collator.compare(a.displayTerm, b.displayTerm) }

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
    rawQuery: String,
  ): List<ConcordanceTermItem> {
    val tokens = ConcordanceTextUtils.extractQueryTokens(rawQuery)
    if (tokens.isEmpty()) return index.terms

    if (tokens.size == 1) {
      val token = tokens.first()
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

    val combinedMatches = filterVerses(index, tokens, exactWordOnly = false)
    val result = ArrayList<ConcordanceTermItem>()
    if (combinedMatches.isNotEmpty()) {
      result.add(
        ConcordanceTermItem(
          normalizedTerm = tokens.joinToString(" "),
          displayTerm = tokens.joinToString(" + ") { formatTermForDisplay(it) },
          count = combinedMatches.size,
          isCombination = true,
          queryTokens = tokens,
        )
      )
    }

    val seenTerms = HashSet<String>()
    tokens.forEach { token ->
      index.terms.forEach { term ->
        if (
          (term.normalizedTerm == token || term.normalizedTerm.startsWith(token)) &&
            seenTerms.add(term.normalizedTerm)
        ) {
          result.add(term)
        }
      }
    }
    return result
  }

  fun filterVerses(
    index: ConcordanceIndex,
    tokens: List<String>,
    exactWordOnly: Boolean = true,
  ): List<ConcordanceVerseEntry> {
    val cleanTokens =
      tokens
        .map { BibleSearchNormalizer.normalize(it) }
        .filter { it.length >= 2 }
        .distinct()
    if (cleanTokens.isEmpty()) return emptyList()

    if (exactWordOnly && cleanTokens.size == 1) {
      val single = index.versesByTerm[cleanTokens.first()].orEmpty()
      return ConcordanceTextUtils.sortVersesAlphabetically(single)
    }

    val matching =
      index.verses.filter { entry ->
        val verseWords = ConcordanceTextUtils.tokenizeNormalizedWords(entry.text)
        cleanTokens.all { token ->
          if (exactWordOnly) {
            verseWords.any { it == token }
          } else {
            verseWords.any { it == token || it.startsWith(token) }
          }
        }
      }
    return ConcordanceTextUtils.sortVersesAlphabetically(matching)
  }
}
