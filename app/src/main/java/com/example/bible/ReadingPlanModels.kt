package com.example.bible

enum class ReadingPlanDuration(
  val storageKey: String,
  val label: String,
  val shortSublabel: String,
  val totalDays: Int,
  val monthCount: Int,
) {
  ONE_YEAR(
    storageKey = "ONE_YEAR",
    label = "1 año",
    shortSublabel = "365 días",
    totalDays = 365,
    monthCount = 12,
  ),
  SIX_MONTHS(
    storageKey = "SIX_MONTHS",
    label = "6 meses",
    shortSublabel = "180 días",
    totalDays = 180,
    monthCount = 6,
  );

  companion object {
    fun fromStorageKey(raw: String?): ReadingPlanDuration =
      entries.firstOrNull { it.storageKey == raw } ?: ONE_YEAR
  }
}

enum class ReadingPlanFilter(val label: String) {
  ALL("Todos"),
  PENDING("Pendientes"),
  COMPLETED("Completados"),
}

data class ReadingPortionSegment(
  val bookId: Int,
  val bookName: String,
  val startChapter: Int,
  val endChapter: Int,
  val testament: BibleTestament,
) {
  fun formatLabel(): String =
    if (startChapter == endChapter) {
      "$bookName $startChapter"
    } else {
      "$bookName $startChapter–$endChapter"
    }
}

data class ReadingPlanDay(
  val dayNumber: Int,
  val monthIndex: Int,
  val segments: List<ReadingPortionSegment>,
  val portionLabel: String,
  val testamentLabel: String,
  val primaryBookId: Int,
  val primaryStartChapter: Int,
)

object ReadingPlanCatalog {
  private data class FlatChapterRef(
    val book: BibleBook,
    val chapter: Int,
  )

  private val canonicalChapterList: List<FlatChapterRef> by lazy {
    buildList(1189) {
      BibleCatalog.allBooks.forEach { book ->
        for (chap in 1..book.chapters) {
          add(FlatChapterRef(book = book, chapter = chap))
        }
      }
    }
  }

  private val oneYearPlan: List<ReadingPlanDay> by lazy {
    buildPlan(ReadingPlanDuration.ONE_YEAR)
  }

  private val sixMonthsPlan: List<ReadingPlanDay> by lazy {
    buildPlan(ReadingPlanDuration.SIX_MONTHS)
  }

  fun planFor(duration: ReadingPlanDuration): List<ReadingPlanDay> =
    when (duration) {
      ReadingPlanDuration.ONE_YEAR -> oneYearPlan
      ReadingPlanDuration.SIX_MONTHS -> sixMonthsPlan
    }

  internal fun buildPlan(duration: ReadingPlanDuration): List<ReadingPlanDay> {
    val chapters = canonicalChapterList
    val totalChapters = chapters.size
    val totalDays = duration.totalDays

    return (1..totalDays).map { day ->
      val startIndex = ((day - 1) * totalChapters) / totalDays
      val endExclusive = (day * totalChapters) / totalDays
      val slice = chapters.subList(startIndex, endExclusive)

      val segments = mutableListOf<ReadingPortionSegment>()
      for (ref in slice) {
        val last = segments.lastOrNull()
        if (last != null && last.bookId == ref.book.id && ref.chapter == last.endChapter + 1) {
          segments[segments.lastIndex] = last.copy(endChapter = ref.chapter)
        } else {
          segments.add(
            ReadingPortionSegment(
              bookId = ref.book.id,
              bookName = ref.book.name,
              startChapter = ref.chapter,
              endChapter = ref.chapter,
              testament = ref.book.testament,
            )
          )
        }
      }

      val hasOld = segments.any { it.testament == BibleTestament.ANTIGUO }
      val hasNew = segments.any { it.testament == BibleTestament.NUEVO }
      val testamentLabel =
        when {
          hasOld && hasNew -> "AT · NT"
          hasOld -> "AT"
          else -> "NT"
        }

      val monthIndex = (((day - 1) * duration.monthCount) / totalDays) + 1
      val firstSegment = segments.first()

      ReadingPlanDay(
        dayNumber = day,
        monthIndex = monthIndex,
        segments = segments,
        portionLabel = segments.joinToString(", ") { it.formatLabel() },
        testamentLabel = testamentLabel,
        primaryBookId = firstSegment.bookId,
        primaryStartChapter = firstSegment.startChapter,
      )
    }
  }
}
