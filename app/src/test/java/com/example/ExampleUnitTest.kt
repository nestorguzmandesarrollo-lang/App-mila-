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
}
