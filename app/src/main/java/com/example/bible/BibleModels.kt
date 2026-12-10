package com.example.bible

import java.text.Normalizer
import java.util.Locale

enum class BibleTranslation(
  val code: String,
  val displayAcronym: String,
  val fullName: String,
  val shortSubtitle: String,
  val apiSlugs: List<String>,
) {
  NTV(
    code = "NTV",
    displayAcronym = "NTV",
    fullName = "Nueva Traducción Viviente",
    shortSubtitle = "Español latinoamericano claro",
    apiSlugs = listOf("NTV"),
  ),
  NVI(
    code = "NVI",
    displayAcronym = "NVI",
    fullName = "Nueva Versión Internacional",
    shortSubtitle = "Clara, fiel y contemporánea",
    apiSlugs = listOf("NVI", "NVI2022"),
  ),
  DHH(
    code = "DHH",
    displayAcronym = "DHH",
    fullName = "Dios Habla Hoy",
    shortSubtitle = "Lenguaje sencillo y actual",
    apiSlugs = listOf("DHH", "DHH94I"),
  ),
  RV1960(
    code = "RV1960",
    displayAcronym = "RVR1960",
    fullName = "Reina-Valera 1960",
    shortSubtitle = "Traducción clásica tradicional",
    apiSlugs = listOf("RV1960", "RVR1960"),
  );

  companion object {
    val DEFAULT: BibleTranslation = NTV

    fun fromCode(code: String?): BibleTranslation =
      entries.firstOrNull {
        it.code.equals(code, ignoreCase = true) ||
          it.displayAcronym.equals(code, ignoreCase = true)
      } ?: DEFAULT
  }
}

enum class BibleTestament(val label: String) {
  ANTIGUO("Antiguo Testamento"),
  NUEVO("Nuevo Testamento"),
}

data class BibleBook(
  val id: Int,
  val name: String,
  val shortName: String,
  val chapters: Int,
  val testament: BibleTestament,
)

data class BibleVerse(
  val number: Int,
  val text: String,
)

data class BibleSearchMatch(
  val bookId: Int,
  val bookName: String,
  val chapter: Int,
  val verse: Int,
  val text: String,
)

data class BibleReferenceQuery(
  val book: BibleBook,
  val chapter: Int? = null,
  val verse: Int? = null,
)

object BibleSearchNormalizer {
  private val COMBINING_DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
  private val MULTI_SPACE = Regex("\\s+")

  /**
   * Normaliza texto eliminando tildes/diacríticos (Normalizer.Form.NFD),
   * convirtiendo a minúsculas y colapsando espacios repetidos.
   */
  fun normalize(input: String): String {
    if (input.isBlank()) return ""
    val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
    return COMBINING_DIACRITICS
      .replace(decomposed, "")
      .lowercase(Locale.ROOT)
      .replace(MULTI_SPACE, " ")
      .trim()
  }
}

object BibleCatalog {
  val allBooks: List<BibleBook> =
    listOf(
      // Antiguo Testamento (39 libros)
      BibleBook(1, "Génesis", "Gén", 50, BibleTestament.ANTIGUO),
      BibleBook(2, "Éxodo", "Éxo", 40, BibleTestament.ANTIGUO),
      BibleBook(3, "Levítico", "Lev", 27, BibleTestament.ANTIGUO),
      BibleBook(4, "Números", "Núm", 36, BibleTestament.ANTIGUO),
      BibleBook(5, "Deuteronomio", "Deut", 34, BibleTestament.ANTIGUO),
      BibleBook(6, "Josué", "Jos", 24, BibleTestament.ANTIGUO),
      BibleBook(7, "Jueces", "Jue", 21, BibleTestament.ANTIGUO),
      BibleBook(8, "Rut", "Rut", 4, BibleTestament.ANTIGUO),
      BibleBook(9, "1 Samuel", "1 Sam", 31, BibleTestament.ANTIGUO),
      BibleBook(10, "2 Samuel", "2 Sam", 24, BibleTestament.ANTIGUO),
      BibleBook(11, "1 Reyes", "1 Rey", 22, BibleTestament.ANTIGUO),
      BibleBook(12, "2 Reyes", "2 Rey", 25, BibleTestament.ANTIGUO),
      BibleBook(13, "1 Crónicas", "1 Cró", 29, BibleTestament.ANTIGUO),
      BibleBook(14, "2 Crónicas", "2 Cró", 36, BibleTestament.ANTIGUO),
      BibleBook(15, "Esdras", "Esd", 10, BibleTestament.ANTIGUO),
      BibleBook(16, "Nehemías", "Neh", 13, BibleTestament.ANTIGUO),
      BibleBook(17, "Ester", "Est", 10, BibleTestament.ANTIGUO),
      BibleBook(18, "Job", "Job", 42, BibleTestament.ANTIGUO),
      BibleBook(19, "Salmos", "Sal", 150, BibleTestament.ANTIGUO),
      BibleBook(20, "Proverbios", "Prov", 31, BibleTestament.ANTIGUO),
      BibleBook(21, "Eclesiastés", "Ecl", 12, BibleTestament.ANTIGUO),
      BibleBook(22, "Cantares", "Cant", 8, BibleTestament.ANTIGUO),
      BibleBook(23, "Isaías", "Isa", 66, BibleTestament.ANTIGUO),
      BibleBook(24, "Jeremías", "Jer", 52, BibleTestament.ANTIGUO),
      BibleBook(25, "Lamentaciones", "Lam", 5, BibleTestament.ANTIGUO),
      BibleBook(26, "Ezequiel", "Eze", 48, BibleTestament.ANTIGUO),
      BibleBook(27, "Daniel", "Dan", 12, BibleTestament.ANTIGUO),
      BibleBook(28, "Oseas", "Ose", 14, BibleTestament.ANTIGUO),
      BibleBook(29, "Joel", "Joel", 3, BibleTestament.ANTIGUO),
      BibleBook(30, "Amós", "Amós", 9, BibleTestament.ANTIGUO),
      BibleBook(31, "Abdías", "Abd", 1, BibleTestament.ANTIGUO),
      BibleBook(32, "Jonás", "Jon", 4, BibleTestament.ANTIGUO),
      BibleBook(33, "Miqueas", "Miq", 7, BibleTestament.ANTIGUO),
      BibleBook(34, "Nahúm", "Nah", 3, BibleTestament.ANTIGUO),
      BibleBook(35, "Habacuc", "Hab", 3, BibleTestament.ANTIGUO),
      BibleBook(36, "Sofonías", "Sof", 3, BibleTestament.ANTIGUO),
      BibleBook(37, "Hageo", "Hag", 2, BibleTestament.ANTIGUO),
      BibleBook(38, "Zacarías", "Zac", 14, BibleTestament.ANTIGUO),
      BibleBook(39, "Malaquías", "Mal", 4, BibleTestament.ANTIGUO),
      // Nuevo Testamento (27 libros)
      BibleBook(40, "Mateo", "Mat", 28, BibleTestament.NUEVO),
      BibleBook(41, "Marcos", "Mar", 16, BibleTestament.NUEVO),
      BibleBook(42, "Lucas", "Luc", 24, BibleTestament.NUEVO),
      BibleBook(43, "Juan", "Juan", 21, BibleTestament.NUEVO),
      BibleBook(44, "Hechos", "Hch", 28, BibleTestament.NUEVO),
      BibleBook(45, "Romanos", "Rom", 16, BibleTestament.NUEVO),
      BibleBook(46, "1 Corintios", "1 Cor", 16, BibleTestament.NUEVO),
      BibleBook(47, "2 Corintios", "2 Cor", 13, BibleTestament.NUEVO),
      BibleBook(48, "Gálatas", "Gál", 6, BibleTestament.NUEVO),
      BibleBook(49, "Efesios", "Efe", 6, BibleTestament.NUEVO),
      BibleBook(50, "Filipenses", "Fil", 4, BibleTestament.NUEVO),
      BibleBook(51, "Colosenses", "Col", 4, BibleTestament.NUEVO),
      BibleBook(52, "1 Tesalonicenses", "1 Tes", 5, BibleTestament.NUEVO),
      BibleBook(53, "2 Tesalonicenses", "2 Tes", 3, BibleTestament.NUEVO),
      BibleBook(54, "1 Timoteo", "1 Tim", 6, BibleTestament.NUEVO),
      BibleBook(55, "2 Timoteo", "2 Tim", 4, BibleTestament.NUEVO),
      BibleBook(56, "Tito", "Tito", 3, BibleTestament.NUEVO),
      BibleBook(57, "Filemón", "Flm", 1, BibleTestament.NUEVO),
      BibleBook(58, "Hebreos", "Heb", 13, BibleTestament.NUEVO),
      BibleBook(59, "Santiago", "Stg", 5, BibleTestament.NUEVO),
      BibleBook(60, "1 Pedro", "1 Ped", 5, BibleTestament.NUEVO),
      BibleBook(61, "2 Pedro", "2 Ped", 3, BibleTestament.NUEVO),
      BibleBook(62, "1 Juan", "1 Jn", 5, BibleTestament.NUEVO),
      BibleBook(63, "2 Juan", "2 Jn", 1, BibleTestament.NUEVO),
      BibleBook(64, "3 Juan", "3 Jn", 1, BibleTestament.NUEVO),
      BibleBook(65, "Judas", "Jud", 1, BibleTestament.NUEVO),
      BibleBook(66, "Apocalipsis", "Apoc", 22, BibleTestament.NUEVO),
    )

  private val CITATION_REGEX = Regex("^(.+?)\\s+(\\d+)(?:\\s*[:.,]\\s*(\\d+))?$")
  private val COMPACT_ORDINAL_REGEX = Regex("^([123])([a-z]+.*)$")

  private val normalizedBookAliases: Map<String, Int> =
    mapOf(
      "salmo" to 19,
      "proverbio" to 20,
      "cantar" to 22,
      "cantar de los cantares" to 22,
      "hecho" to 44,
      "hechos de los apostoles" to 44,
      "romano" to 45,
      "1 corintio" to 46,
      "2 corintio" to 47,
      "galata" to 48,
      "efesio" to 49,
      "filipense" to 50,
      "colosense" to 51,
      "1 tesalonicense" to 52,
      "2 tesalonicense" to 53,
      "hebreo" to 58,
      "revelacion" to 66,
      "1 jn" to 62,
      "2 jn" to 63,
      "3 jn" to 64,
      "jn" to 43,
      "mt" to 40,
      "mc" to 41,
      "lc" to 42,
    )

  private val normalizedNameByBookId: Map<Int, String> by lazy {
    allBooks.associate { it.id to BibleSearchNormalizer.normalize(it.name) }
  }

  private val normalizedShortByBookId: Map<Int, String> by lazy {
    allBooks.associate { it.id to BibleSearchNormalizer.normalize(it.shortName) }
  }

  fun bookById(id: Int): BibleBook = allBooks.firstOrNull { it.id == id } ?: allBooks.first()

  fun previousChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
    if (chapter > 1) return bookId to (chapter - 1)
    val prevBook = allBooks.firstOrNull { it.id == bookId - 1 } ?: return null
    return prevBook.id to prevBook.chapters
  }

  fun nextChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
    val currentBook = bookById(bookId)
    if (chapter < currentBook.chapters) return bookId to (chapter + 1)
    val nextBook = allBooks.firstOrNull { it.id == bookId + 1 } ?: return null
    return nextBook.id to 1
  }

  fun findBookByQuery(rawBookQuery: String): BibleBook? {
    val clean = normalizeBookToken(rawBookQuery)
    if (clean.isEmpty()) return null

    // 1. Coincidencia exacta por nombre completo, abreviatura o alias conocido
    allBooks.firstOrNull { book ->
      normalizedNameByBookId[book.id] == clean || normalizedShortByBookId[book.id] == clean
    }?.let { return it }

    normalizedBookAliases[clean]?.let { aliasId ->
      return bookById(aliasId)
    }

    // 2. Coincidencia por prefijo (mínimo 3 caracteres para evitar falsos positivos como "fe")
    if (clean.length >= 3) {
      allBooks.firstOrNull { book ->
        val fullName = normalizedNameByBookId.getValue(book.id)
        val shortName = normalizedShortByBookId.getValue(book.id)
        fullName.startsWith(clean) || shortName.startsWith(clean)
      }?.let { return it }
    }

    return null
  }

  fun parseReference(rawQuery: String): BibleReferenceQuery? {
    val normalized = BibleSearchNormalizer.normalize(rawQuery)
    if (normalized.isEmpty()) return null

    // Intentar primero cita con capítulo y/o versículo: "Juan 3:16", "Salmos 23", "1 Corintios 13:4"
    val citationMatch = CITATION_REGEX.matchEntire(normalized)
    if (citationMatch != null) {
      val bookPart = citationMatch.groupValues[1]
      val chapter = citationMatch.groupValues[2].toIntOrNull()
      val verse = citationMatch.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull()
      val matchedBook = findBookByQuery(bookPart)
      if (matchedBook != null && chapter != null && chapter in 1..matchedBook.chapters) {
        if (verse == null || verse >= 1) {
          return BibleReferenceQuery(book = matchedBook, chapter = chapter, verse = verse)
        }
      }
    }

    // Intentar solo nombre de libro: "genesis", "Génesis", "Salmos", "1 Samuel"
    val bookOnly = findBookByQuery(normalized)
    if (bookOnly != null) {
      return BibleReferenceQuery(book = bookOnly, chapter = null, verse = null)
    }

    return null
  }

  private fun normalizeBookToken(raw: String): String {
    var token = BibleSearchNormalizer.normalize(raw).replace(".", "")
    token =
      token
        .replace(Regex("^(1ra|1a|primera|primero)\\s+"), "1 ")
        .replace(Regex("^(2da|2a|segunda|segundo)\\s+"), "2 ")
        .replace(Regex("^(3ra|3a|tercera|tercero)\\s+"), "3 ")
    val compactMatch = COMPACT_ORDINAL_REGEX.matchEntire(token)
    if (compactMatch != null) {
      token = "${compactMatch.groupValues[1]} ${compactMatch.groupValues[2]}"
    }
    return token.trim()
  }
}
