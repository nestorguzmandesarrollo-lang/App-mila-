package com.example

import com.example.bible.BibleCatalog
import com.example.model.ChurchData
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
