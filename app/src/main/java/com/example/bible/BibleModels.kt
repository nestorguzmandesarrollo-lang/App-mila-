package com.example.bible

import java.text.Normalizer
import java.util.Locale

enum class BibleTranslation(
  val code: String,
  val displayAcronym: String,
  val shortLabel: String,
  val fullName: String,
  val shortSubtitle: String,
  val helloAoIds: List<String>,
  val bollsSlugs: List<String>,
  val getBibleSlugs: List<String>,
) {
  RVR(
    code = "RVR",
    displayAcronym = "RVR",
    shortLabel = "Reina-Valera",
    fullName = "Reina-Valera",
    shortSubtitle = "Versión clásica cristiana · 66 libros",
    helloAoIds = listOf("spa_r09", "spa_rvg"),
    bollsSlugs = listOf("RV1960", "RV1909", "RV2004"),
    getBibleSlugs = listOf("valera"),
  ),
  BLP(
    code = "BLP",
    displayAcronym = "BLP",
    shortLabel = "Lenguaje Actual",
    fullName = "Lenguaje Actual / Biblia Libre",
    shortSubtitle = "Español moderno libre · 66 libros",
    helloAoIds = listOf("spa_vbl", "spa_bes", "spa_blm"),
    bollsSlugs = listOf("PDT", "RV2004"),
    getBibleSlugs = emptyList(),
  );

  companion object {
    val DEFAULT: BibleTranslation = RVR

    private val LEGACY_CONTEMPORARY_CODES: Set<String> =
      setOf("blp", "nvi", "nvi2022", "ntv", "dhh", "pdt", "vbl", "bes", "blm", "spa_vbl", "spa_bes", "spa_blm")

    fun fromCode(code: String?): BibleTranslation {
      val clean = code?.trim()?.lowercase(Locale.ROOT).orEmpty()
      if (clean.isEmpty()) return DEFAULT
      if (clean in LEGACY_CONTEMPORARY_CODES) return BLP
      return entries.firstOrNull {
        it.code.equals(clean, ignoreCase = true) ||
          it.displayAcronym.equals(clean, ignoreCase = true) ||
          it.helloAoIds.any { id -> id.equals(clean, ignoreCase = true) } ||
          it.bollsSlugs.any { slug -> slug.equals(clean, ignoreCase = true) } ||
          it.getBibleSlugs.any { slug -> slug.equals(clean, ignoreCase = true) }
      } ?: DEFAULT
    }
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
  val usfmCode: String,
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
  const val CANONICAL_OLD_TESTAMENT_COUNT = 39
  const val CANONICAL_NEW_TESTAMENT_COUNT = 27
  const val CANONICAL_TOTAL_BOOKS = 66

  /**
   * Canon bíblico cristiano evangélico estricto de 66 libros:
   * - 39 libros del Antiguo Testamento (Génesis a Malaquías, IDs 1..39)
   * - 27 libros del Nuevo Testamento (Mateo a Apocalipsis, IDs 40..66)
   * Excluye explícitamente todos los libros deuterocanónicos y apócrifos,
   * así como adiciones no canónicas de Ester (caps. 11+) y Daniel (caps. 13+).
   */
  val allBooks: List<BibleBook> =
    listOf(
      // Antiguo Testamento (39 libros: Génesis a Malaquías)
      BibleBook(1, "Génesis", "Gén", 50, BibleTestament.ANTIGUO, "GEN"),
      BibleBook(2, "Éxodo", "Éxo", 40, BibleTestament.ANTIGUO, "EXO"),
      BibleBook(3, "Levítico", "Lev", 27, BibleTestament.ANTIGUO, "LEV"),
      BibleBook(4, "Números", "Núm", 36, BibleTestament.ANTIGUO, "NUM"),
      BibleBook(5, "Deuteronomio", "Deut", 34, BibleTestament.ANTIGUO, "DEU"),
      BibleBook(6, "Josué", "Jos", 24, BibleTestament.ANTIGUO, "JOS"),
      BibleBook(7, "Jueces", "Jue", 21, BibleTestament.ANTIGUO, "JDG"),
      BibleBook(8, "Rut", "Rut", 4, BibleTestament.ANTIGUO, "RUT"),
      BibleBook(9, "1 Samuel", "1 Sam", 31, BibleTestament.ANTIGUO, "1SA"),
      BibleBook(10, "2 Samuel", "2 Sam", 24, BibleTestament.ANTIGUO, "2SA"),
      BibleBook(11, "1 Reyes", "1 Rey", 22, BibleTestament.ANTIGUO, "1KI"),
      BibleBook(12, "2 Reyes", "2 Rey", 25, BibleTestament.ANTIGUO, "2KI"),
      BibleBook(13, "1 Crónicas", "1 Cró", 29, BibleTestament.ANTIGUO, "1CH"),
      BibleBook(14, "2 Crónicas", "2 Cró", 36, BibleTestament.ANTIGUO, "2CH"),
      BibleBook(15, "Esdras", "Esd", 10, BibleTestament.ANTIGUO, "EZR"),
      BibleBook(16, "Nehemías", "Neh", 13, BibleTestament.ANTIGUO, "NEH"),
      BibleBook(17, "Ester", "Est", 10, BibleTestament.ANTIGUO, "EST"),
      BibleBook(18, "Job", "Job", 42, BibleTestament.ANTIGUO, "JOB"),
      BibleBook(19, "Salmos", "Sal", 150, BibleTestament.ANTIGUO, "PSA"),
      BibleBook(20, "Proverbios", "Prov", 31, BibleTestament.ANTIGUO, "PRO"),
      BibleBook(21, "Eclesiastés", "Ecl", 12, BibleTestament.ANTIGUO, "ECC"),
      BibleBook(22, "Cantares", "Cant", 8, BibleTestament.ANTIGUO, "SNG"),
      BibleBook(23, "Isaías", "Isa", 66, BibleTestament.ANTIGUO, "ISA"),
      BibleBook(24, "Jeremías", "Jer", 52, BibleTestament.ANTIGUO, "JER"),
      BibleBook(25, "Lamentaciones", "Lam", 5, BibleTestament.ANTIGUO, "LAM"),
      BibleBook(26, "Ezequiel", "Eze", 48, BibleTestament.ANTIGUO, "EZK"),
      BibleBook(27, "Daniel", "Dan", 12, BibleTestament.ANTIGUO, "DAN"),
      BibleBook(28, "Oseas", "Ose", 14, BibleTestament.ANTIGUO, "HOS"),
      BibleBook(29, "Joel", "Joel", 3, BibleTestament.ANTIGUO, "JOL"),
      BibleBook(30, "Amós", "Amós", 9, BibleTestament.ANTIGUO, "AMO"),
      BibleBook(31, "Abdías", "Abd", 1, BibleTestament.ANTIGUO, "OBA"),
      BibleBook(32, "Jonás", "Jon", 4, BibleTestament.ANTIGUO, "JON"),
      BibleBook(33, "Miqueas", "Miq", 7, BibleTestament.ANTIGUO, "MIC"),
      BibleBook(34, "Nahúm", "Nah", 3, BibleTestament.ANTIGUO, "NAM"),
      BibleBook(35, "Habacuc", "Hab", 3, BibleTestament.ANTIGUO, "HAB"),
      BibleBook(36, "Sofonías", "Sof", 3, BibleTestament.ANTIGUO, "ZEP"),
      BibleBook(37, "Hageo", "Hag", 2, BibleTestament.ANTIGUO, "HAG"),
      BibleBook(38, "Zacarías", "Zac", 14, BibleTestament.ANTIGUO, "ZEC"),
      BibleBook(39, "Malaquías", "Mal", 4, BibleTestament.ANTIGUO, "MAL"),
      // Nuevo Testamento (27 libros: Mateo a Apocalipsis)
      BibleBook(40, "Mateo", "Mat", 28, BibleTestament.NUEVO, "MAT"),
      BibleBook(41, "Marcos", "Mar", 16, BibleTestament.NUEVO, "MRK"),
      BibleBook(42, "Lucas", "Luc", 24, BibleTestament.NUEVO, "LUK"),
      BibleBook(43, "Juan", "Juan", 21, BibleTestament.NUEVO, "JHN"),
      BibleBook(44, "Hechos", "Hch", 28, BibleTestament.NUEVO, "ACT"),
      BibleBook(45, "Romanos", "Rom", 16, BibleTestament.NUEVO, "ROM"),
      BibleBook(46, "1 Corintios", "1 Cor", 16, BibleTestament.NUEVO, "1CO"),
      BibleBook(47, "2 Corintios", "2 Cor", 13, BibleTestament.NUEVO, "2CO"),
      BibleBook(48, "Gálatas", "Gál", 6, BibleTestament.NUEVO, "GAL"),
      BibleBook(49, "Efesios", "Efe", 6, BibleTestament.NUEVO, "EPH"),
      BibleBook(50, "Filipenses", "Fil", 4, BibleTestament.NUEVO, "PHP"),
      BibleBook(51, "Colosenses", "Col", 4, BibleTestament.NUEVO, "COL"),
      BibleBook(52, "1 Tesalonicenses", "1 Tes", 5, BibleTestament.NUEVO, "1TH"),
      BibleBook(53, "2 Tesalonicenses", "2 Tes", 3, BibleTestament.NUEVO, "2TH"),
      BibleBook(54, "1 Timoteo", "1 Tim", 6, BibleTestament.NUEVO, "1TI"),
      BibleBook(55, "2 Timoteo", "2 Tim", 4, BibleTestament.NUEVO, "2TI"),
      BibleBook(56, "Tito", "Tito", 3, BibleTestament.NUEVO, "TIT"),
      BibleBook(57, "Filemón", "Flm", 1, BibleTestament.NUEVO, "PHM"),
      BibleBook(58, "Hebreos", "Heb", 13, BibleTestament.NUEVO, "HEB"),
      BibleBook(59, "Santiago", "Stg", 5, BibleTestament.NUEVO, "JAS"),
      BibleBook(60, "1 Pedro", "1 Ped", 5, BibleTestament.NUEVO, "1PE"),
      BibleBook(61, "2 Pedro", "2 Ped", 3, BibleTestament.NUEVO, "2PE"),
      BibleBook(62, "1 Juan", "1 Jn", 5, BibleTestament.NUEVO, "1JN"),
      BibleBook(63, "2 Juan", "2 Jn", 1, BibleTestament.NUEVO, "2JN"),
      BibleBook(64, "3 Juan", "3 Jn", 1, BibleTestament.NUEVO, "3JN"),
      BibleBook(65, "Judas", "Jud", 1, BibleTestament.NUEVO, "JUD"),
      BibleBook(66, "Apocalipsis", "Apoc", 22, BibleTestament.NUEVO, "REV"),
    )

  val oldTestamentBooks: List<BibleBook> by lazy {
    allBooks.filter { it.testament == BibleTestament.ANTIGUO }
  }

  val newTestamentBooks: List<BibleBook> by lazy {
    allBooks.filter { it.testament == BibleTestament.NUEVO }
  }

  /**
   * Libros deuterocanónicos y apócrifos excluidos explícitamente del índice,
   * del buscador de citas/libros y de versículos aleatorios.
   */
  private val EXCLUDED_APOCRYPHAL_BOOK_TOKENS: Set<String> =
    setOf(
      "tobias",
      "tobit",
      "tob",
      "judit",
      "judith",
      "jdt",
      "sabiduria de salomon",
      "libro de la sabiduria",
      "eclesiastico",
      "eclo",
      "siracides",
      "siracida",
      "sirac",
      "sirach",
      "ben sira",
      "sira",
      "baruc",
      "baruch",
      "bar",
      "carta de jeremias",
      "macabeos",
      "macabeo",
      "1 macabeos",
      "2 macabeos",
      "3 macabeos",
      "4 macabeos",
      "1 mac",
      "2 mac",
      "3 mac",
      "4 mac",
      "1 maccabees",
      "2 maccabees",
      "adiciones de ester",
      "ester griego",
      "resto de ester",
      "suplementos de ester",
      "adiciones de daniel",
      "susana",
      "bel y el dragon",
      "oracion de azarias",
      "cantico de los tres jovenes",
      "1 esdras",
      "2 esdras",
      "3 esdras",
      "4 esdras",
      "oracion de manases",
    )

  private val CITATION_REGEX = Regex("^(.+?)\\s+(\\d+)(?:\\s*[:.,]\\s*(\\d+))?$")
  private val COMPACT_ORDINAL_REGEX = Regex("^([1234])([a-z]+.*)$")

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

  fun isCanonicalBookId(bookId: Int): Boolean = bookId in 1..CANONICAL_TOTAL_BOOKS

  fun bookByIdOrNull(id: Int): BibleBook? = allBooks.firstOrNull { it.id == id }

  fun bookById(id: Int): BibleBook = bookByIdOrNull(id) ?: allBooks.first()

  /**
   * Verifica que el libro pertenezca al canon de 66 libros (1..66) y que el capítulo
   * esté estrictamente dentro del rango canónico (ej. Ester 1..10, Daniel 1..12).
   */
  fun isCanonicalChapter(bookId: Int, chapter: Int): Boolean {
    val book = bookByIdOrNull(bookId) ?: return false
    return chapter in 1..book.chapters
  }

  /**
   * Detecta si la consulta nombra explícitamente un libro deuterocanónico/apócrifo
   * o una cita a capítulos apócrifos (ej. "Tobías 4:5", "1 Macabeos 2", "Eclesiástico",
   * "Sirácides", "Baruc", "Judit", "Sabiduría 3:1", "Ester 11", "Daniel 13:1").
   */
  fun isExcludedApocryphalQuery(rawQuery: String): Boolean {
    val normalized = BibleSearchNormalizer.normalize(rawQuery)
    if (normalized.isEmpty()) return false

    val normalizedToken = normalizeBookToken(normalized)
    if (normalizedToken in EXCLUDED_APOCRYPHAL_BOOK_TOKENS) return true

    val citationMatch = CITATION_REGEX.matchEntire(normalized)
    if (citationMatch != null) {
      val bookPart = normalizeBookToken(citationMatch.groupValues[1])
      val chapter = citationMatch.groupValues[2].toIntOrNull()
      if (bookPart in EXCLUDED_APOCRYPHAL_BOOK_TOKENS || bookPart == "sabiduria" || bookPart == "sab") {
        return true
      }
      // Bloquear explícitamente capítulos apócrifos añadidos a Ester (>10) y Daniel (>12)
      val matchedCanonical = findCanonicalBookInternal(bookPart)
      if (matchedCanonical != null && chapter != null && chapter > matchedCanonical.chapters) {
        return true
      }
    }

    return false
  }

  fun previousChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
    if (!isCanonicalBookId(bookId)) return null
    if (chapter > 1) return bookId to (chapter - 1)
    val prevBook = bookByIdOrNull(bookId - 1) ?: return null
    return prevBook.id to prevBook.chapters
  }

  fun nextChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
    val currentBook = bookByIdOrNull(bookId) ?: return null
    if (chapter < currentBook.chapters) return bookId to (chapter + 1)
    val nextBook = bookByIdOrNull(bookId + 1) ?: return null
    return nextBook.id to 1
  }

  fun findBookByQuery(rawBookQuery: String): BibleBook? {
    if (isExcludedApocryphalQuery(rawBookQuery)) return null
    val clean = normalizeBookToken(rawBookQuery)
    if (clean.isEmpty()) return null
    return findCanonicalBookInternal(clean)
  }

  private fun findCanonicalBookInternal(clean: String): BibleBook? {
    if (clean.isEmpty() || clean in EXCLUDED_APOCRYPHAL_BOOK_TOKENS) return null

    // 1. Coincidencia exacta por nombre completo, abreviatura o alias conocido
    allBooks.firstOrNull { book ->
      normalizedNameByBookId[book.id] == clean || normalizedShortByBookId[book.id] == clean
    }?.let { return it }

    normalizedBookAliases[clean]?.let { aliasId ->
      return bookByIdOrNull(aliasId)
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
    if (isExcludedApocryphalQuery(normalized)) return null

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
        .replace(Regex("^(4ta|4a|cuarta|cuarto)\\s+"), "4 ")
    val compactMatch = COMPACT_ORDINAL_REGEX.matchEntire(token)
    if (compactMatch != null) {
      token = "${compactMatch.groupValues[1]} ${compactMatch.groupValues[2]}"
    }
    return token.trim()
  }
}
