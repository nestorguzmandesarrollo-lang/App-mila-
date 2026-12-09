package com.example.bible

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
}
