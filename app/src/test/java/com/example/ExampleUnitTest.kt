package com.example

import com.example.bible.BibleCatalog
import com.example.model.ChurchData
import com.example.model.DailyReflectionCatalog
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun bibleCatalog_hasAll66BooksAndNavigatesChapters() {
    assertEquals(66, BibleCatalog.allBooks.size)
    assertEquals("Génesis", BibleCatalog.bookById(1).name)
    assertEquals("Apocalipsis", BibleCatalog.bookById(66).name)
    assertNull(BibleCatalog.previousChapter(1, 1))
    assertEquals(2 to 1, BibleCatalog.nextChapter(1, 50))
    assertEquals(1 to 50, BibleCatalog.previousChapter(2, 1))
    assertNull(BibleCatalog.nextChapter(66, 22))
  }

  @Test
  fun churchData_defaultPinAndDayMappingAreValid() {
    assertEquals("2026", ChurchData.ADMIN_DEFAULT_PIN)
    assertEquals(Calendar.MONDAY to "LUN", ChurchData.calendarDayForName("Lunes"))
    assertEquals(Calendar.WEDNESDAY to "MIÉ", ChurchData.calendarDayForName("Miércoles"))
  }

  @Test
  fun dailyReflectionCatalog_selectsDistinctVersesByDayAndValidBibleReferences() {
    assertEquals(31, DailyReflectionCatalog.reflections.size)
    val dayOne = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 9) }
    val dayTwo = DailyReflectionCatalog.calendarForOffset(1, dayOne)
    val r1 = DailyReflectionCatalog.reflectionForCalendar(dayOne)
    val r2 = DailyReflectionCatalog.reflectionForCalendar(dayTwo)
    assertNotEquals(r1.id, r2.id)
    DailyReflectionCatalog.reflections.forEach { reflection ->
      val book = BibleCatalog.bookById(reflection.bookId)
      assertTrue(reflection.chapter in 1..book.chapters)
      assertTrue(reflection.verseText.isNotBlank())
      assertTrue(reflection.reflectionBody.isNotBlank())
    }
  }

  @Test
  fun bibleSearch_normalizesAccentsAndCaseWithNfd() {
    assertEquals("genesis", com.example.bible.BibleSearchNormalizer.normalize("Génesis"))
    assertEquals("genesis", com.example.bible.BibleSearchNormalizer.normalize("  GENESIS  "))
    assertEquals("jesus", com.example.bible.BibleSearchNormalizer.normalize("Jesús"))
    assertEquals("corazon", com.example.bible.BibleSearchNormalizer.normalize("Corazón"))
  }

  @Test
  fun bibleSearch_parsesBookNamesAndCitationsAcross66Books() {
    val genesis = BibleCatalog.parseReference("genesis")
    assertEquals(1, genesis?.book?.id)
    assertNull(genesis?.chapter)
    assertNull(genesis?.verse)

    val juan316 = BibleCatalog.parseReference("Juan 3:16")
    assertEquals(43, juan316?.book?.id)
    assertEquals(3, juan316?.chapter)
    assertEquals(16, juan316?.verse)

    val salmos23 = BibleCatalog.parseReference("Salmos 23")
    assertEquals(19, salmos23?.book?.id)
    assertEquals(23, salmos23?.chapter)
    assertNull(salmos23?.verse)

    val corintios = BibleCatalog.parseReference("1 corintios 13:4")
    assertEquals(46, corintios?.book?.id)
    assertEquals(13, corintios?.chapter)
    assertEquals(4, corintios?.verse)

    // Palabras clave no deben confundirse con libros
    assertNull(BibleCatalog.parseReference("amor"))
    assertNull(BibleCatalog.parseReference("fe"))
    assertNull(BibleCatalog.parseReference("principio"))
    assertNull(BibleCatalog.parseReference("jesus"))
  }

  @Test
  fun bibleSearch_findsVersesByKeywordWithoutAccents() {
    val jesusMatches = com.example.bible.BibleOfflineSeed.searchMatches("jesus")
    assertTrue(jesusMatches.any { it.bookName == "Filipenses" && it.chapter == 4 && it.verse == 7 })

    val principioMatches = com.example.bible.BibleOfflineSeed.searchMatches("principio")
    assertTrue(principioMatches.any { it.bookName == "Génesis" && it.chapter == 1 && it.verse == 1 })

    val amorMatches = com.example.bible.BibleOfflineSeed.searchMatches("amor")
    assertTrue(amorMatches.any { it.bookName == "1 Corintios" && it.chapter == 13 && it.verse == 4 })

    val feMatches = com.example.bible.BibleOfflineSeed.searchMatches("fe")
    assertTrue(feMatches.firstOrNull()?.let { it.bookName == "Hebreos" || it.bookName == "Romanos" || it.bookName == "Gálatas" || it.bookName == "Marcos" || it.bookName == "1 Corintios" } == true)
  }
}
