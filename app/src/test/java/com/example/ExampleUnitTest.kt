package com.example

import com.example.bible.BibleCatalog
import com.example.model.ChurchData
import com.example.model.DailyReflectionCatalog
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

  @Test
  fun moodOfflineFallback_prioritizesCustomTextKeywordsAndAvoidsConsecutiveRepeats() {
    val store = com.example.model.MoodOfflineFallbackStore

    // Prioridad al texto escrito incluso si se pasa una emoción distinta
    val angryResult = store.forEmotion(com.example.model.MoodEmotion.AGRADECIDO, "Tengo mucha ira y estoy enojado")
    assertEquals(com.example.model.MoodEmotion.ENOJADO.label, angryResult.emotionLabel)

    val forgivenessResult = store.forEmotion(null, "Necesito perdón en mi corazón")
    assertEquals("Perdón y Gracia", forgivenessResult.emotionLabel)

    val familyResult = store.forEmotion(null, "Oro por mi familia y mis hijos")
    assertEquals("Familia y Hogar", familyResult.emotionLabel)

    val sickResult = store.forEmotion(null, "Me siento muy enfermo hoy")
    assertEquals(com.example.model.MoodEmotion.ENFERMO.label, sickResult.emotionLabel)

    val sadResult = store.forEmotion(null, "Estoy triste y llorando")
    assertEquals(com.example.model.MoodEmotion.TRISTE.label, sadResult.emotionLabel)

    val fearResult = store.forEmotion(null, "Siento mucho miedo")
    assertEquals(com.example.model.MoodEmotion.MIEDO.label, fearResult.emotionLabel)

    val tiredResult = store.forEmotion(null, "Estoy muy cansado")
    assertEquals(com.example.model.MoodEmotion.CANSADO.label, tiredResult.emotionLabel)

    val gratefulResult = store.forEmotion(null, "Hoy estoy muy agradecido con Dios")
    assertEquals(com.example.model.MoodEmotion.AGRADECIDO.label, gratefulResult.emotionLabel)

    // No repetir versículo consecutivo
    val first = store.forEmotion(com.example.model.MoodEmotion.ANSIOSO, "")
    val second = store.forEmotion(
      emotion = com.example.model.MoodEmotion.ANSIOSO,
      customText = "",
      excludeCitation = first.versiculoCita,
    )
    assertNotEquals(first.versiculoCita, second.versiculoCita)
  }

  @Test
  fun convertirUrlEmbed_handlesYoutubeAndFacebookUrls() {
    assertEquals(
      "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0&rel=0",
      com.example.model.convertirUrlEmbed("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
    )
    assertEquals(
      "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0&rel=0",
      com.example.model.convertirUrlEmbed("https://youtu.be/dQw4w9WgXcQ?si=123"),
    )
    assertEquals(
      "https://www.youtube.com/embed/abc123XYZ00?autoplay=0&rel=0",
      com.example.model.convertirUrlEmbed("https://www.youtube.com/live/abc123XYZ00?feature=share"),
    )

    val fbEmbed =
      com.example.model.convertirUrlEmbed("https://www.facebook.com/MilaToluca/videos/123456789/")
    assertTrue(fbEmbed.startsWith("https://www.facebook.com/plugins/video.php?href="))
    assertTrue(fbEmbed.endsWith("&show_text=false&width=560"))

    val fbWatch = com.example.model.convertirUrlEmbed("https://fb.watch/xyz987/")
    assertTrue(fbWatch.startsWith("https://www.facebook.com/plugins/video.php?href="))
    assertEquals("facebook", com.example.model.detectarPlataformaVideo("https://fb.watch/xyz987/"))
  }

  @Test
  fun filterArchivedSermons_excludesLiveFiltersBySeriesAndNormalizesAccents() {
    val sermons =
      listOf(
        com.example.model.SermonItem(
          id = "1",
          titulo = "Culto En Vivo Hoy",
          predicador = "Pastor Néstor",
          serie = "Casa de Paz",
          fechaMillis = 3000L,
          plataforma = "youtube",
          urlOriginal = "https://youtu.be/abc123XYZ00",
          urlEmbed = "https://www.youtube.com/embed/abc123XYZ00?autoplay=0&rel=0",
          esEnVivo = true,
          notas = "",
        ),
        com.example.model.SermonItem(
          id = "2",
          titulo = "La Fe y el Corazón",
          predicador = "Pastor José",
          serie = "Fundamentos",
          fechaMillis = 2000L,
          plataforma = "youtube",
          urlOriginal = "https://youtu.be/def456UVW00",
          urlEmbed = "https://www.youtube.com/embed/def456UVW00?autoplay=0&rel=0",
          esEnVivo = false,
          notas = "",
        ),
        com.example.model.SermonItem(
          id = "3",
          titulo = "Caminando en Paz",
          predicador = "Pastora Ana",
          serie = "Casa de Paz",
          fechaMillis = 2500L,
          plataforma = "facebook",
          urlOriginal = "https://fb.watch/xyz/",
          urlEmbed = "https://www.facebook.com/plugins/video.php?href=test&show_text=false&width=560",
          esEnVivo = false,
          notas = "",
        ),
      )

    val series = com.example.model.extractSeriesOptions(sermons)
    assertEquals(listOf("Fundamentos", "Casa de Paz"), series)

    val allArchived = com.example.model.filterArchivedSermons(sermons, "", null)
    assertEquals(listOf("3", "2"), allArchived.map { it.id })

    val byAccentInsensitive = com.example.model.filterArchivedSermons(sermons, "corazon jose", null)
    assertEquals(listOf("2"), byAccentInsensitive.map { it.id })

    val bySeries = com.example.model.filterArchivedSermons(sermons, "", "Casa de Paz")
    assertEquals(listOf("3"), bySeries.map { it.id })

    assertTrue(
      com.example.model.AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS.matches(
        Regex("^[0-9]{6}$")
      )
    )
  }

  @Test
  fun githubReleaseParser_comparesTagVersionsNormalizesReposAndDetectsMissingApk() {
    assertEquals("1.0.5", com.example.model.GitHubReleaseParser.cleanTagPrefix("v1.0.5"))
    assertEquals("2.1.0", com.example.model.GitHubReleaseParser.cleanTagPrefix("V2.1.0"))

    assertEquals(
      "nestorguzmandesarrollo-lang/App-mila-",
      com.example.model.GitHubReleaseParser.normalizeRepoSlug("nestorguzmandesarrollo-lang/App-mila-"),
    )
    assertEquals(
      "usuario/mi-repo",
      com.example.model.GitHubReleaseParser.normalizeRepoSlug("https://github.com/usuario/mi-repo"),
    )
    assertEquals(
      "usuario/mi-repo",
      com.example.model.GitHubReleaseParser.normalizeRepoSlug("https://www.github.com/usuario/mi-repo.git/"),
    )
    assertEquals(
      "usuario/mi-repo",
      com.example.model.GitHubReleaseParser.normalizeRepoSlug("https://github.com/usuario/mi-repo/releases/latest"),
    )
    assertNull(com.example.model.GitHubReleaseParser.normalizeRepoSlug("solo-usuario"))
    assertNull(com.example.model.GitHubReleaseParser.normalizeRepoSlug("   "))

    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "1.0"))
    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "v1.0.2"))
    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v2.0.0", "v1.9.99"))
    assertTrue(!com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "v1.0.15"))
    assertTrue(!com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.2", "v1.0.15"))
  }

  @Test
  fun triviaCatalog_containsAllFiveRequiredCategoriesWithValidQuestions() {
    val expectedTitles =
      listOf(
        "Antiguo Testamento",
        "Citas bíblicas",
        "Biblia",
        "Nuevo Testamento",
        "Personajes bíblicos",
      )
    assertEquals(expectedTitles, com.example.model.TriviaCategory.entries.map { it.title })

    com.example.model.TriviaCategory.entries.forEach { category ->
      val questions = com.example.model.TriviaCatalog.questionsForCategory(category)
      assertTrue("La categoría ${category.title} debe tener preguntas", questions.size >= 5)
      questions.forEach { q ->
        assertTrue(q.question.isNotBlank())
        assertEquals(4, q.options.size)
        assertTrue(q.correctIndex in q.options.indices)
        assertTrue(q.reference.isNotBlank())
        assertTrue(q.explanation.isNotBlank())
      }
    }
  }

  @Test
  fun articleCatalog_containsSubtitleTypesAndValidBibleReferences() {
    assertEquals("Lecturas bíblicas para crecer", com.example.model.ArticleCatalog.SECTION_SUBTITLE)
    assertEquals(
      "Artículos y Reflexiones para fortalecer la fe",
      com.example.model.ArticleCatalog.COLLECTION_TITLE,
    )
    val articles = com.example.model.ArticleCatalog.articles
    assertTrue(articles.size >= 4)
    assertTrue(articles.any { it.type == com.example.model.ArticleType.ARTICULO })
    assertTrue(articles.any { it.type == com.example.model.ArticleType.REFLEXION })

    articles.forEach { article ->
      assertTrue(article.title.isNotBlank())
      assertTrue(article.excerpt.isNotBlank())
      assertTrue(article.verseText.isNotBlank())
      assertTrue(article.verseReference.isNotBlank())
      assertTrue(article.paragraphs.isNotEmpty())
      assertTrue(article.practicalStep.isNotBlank())
      assertTrue(article.prayer.isNotBlank())
      val book = BibleCatalog.bookById(article.bibleBookId)
      assertTrue(article.bibleChapter in 1..book.chapters)
    }
  }

  @Test
  fun globalFontScale_respectsMinMaxBoundsAndSteps() {
    val repo = com.example.data.ChurchContentRepository
    assertEquals(1.0f, repo.DEFAULT_FONT_SCALE, 0.0001f)
    assertEquals(0.85f, repo.MIN_FONT_SCALE, 0.0001f)
    assertEquals(1.35f, repo.MAX_FONT_SCALE, 0.0001f)
    assertEquals(0.1f, repo.FONT_SCALE_STEP, 0.0001f)

    assertEquals(0.9f, repo.stepFontScale(1.0f, -0.1f), 0.0001f)
    assertEquals(0.85f, repo.stepFontScale(0.9f, -0.1f), 0.0001f)
    assertEquals(0.85f, repo.stepFontScale(0.85f, -0.1f), 0.0001f)

    assertEquals(1.1f, repo.stepFontScale(1.0f, 0.1f), 0.0001f)
    assertEquals(1.2f, repo.stepFontScale(1.1f, 0.1f), 0.0001f)
    assertEquals(1.3f, repo.stepFontScale(1.2f, 0.1f), 0.0001f)
    assertEquals(1.35f, repo.stepFontScale(1.3f, 0.1f), 0.0001f)
    assertEquals(1.35f, repo.stepFontScale(1.35f, 0.1f), 0.0001f)

    assertEquals(0.85f, repo.normalizeFontScale(0.4f), 0.0001f)
    assertEquals(1.35f, repo.normalizeFontScale(2.0f), 0.0001f)
  }

  @Test
  fun readingPlanCatalog_coversAll66BooksAnd1189ChaptersAcross365And180Days() {
    val oneYear =
      com.example.bible.ReadingPlanCatalog.planFor(com.example.bible.ReadingPlanDuration.ONE_YEAR)
    val sixMonths =
      com.example.bible.ReadingPlanCatalog.planFor(com.example.bible.ReadingPlanDuration.SIX_MONTHS)

    assertEquals(365, oneYear.size)
    assertEquals(180, sixMonths.size)
    assertEquals("Génesis 1–3", oneYear.first().portionLabel)
    assertEquals("Génesis 1–6", sixMonths.first().portionLabel)

    val expectedCanonicalChapters =
      BibleCatalog.allBooks.flatMap { book ->
        (1..book.chapters).map { chapter -> book.id to chapter }
      }
    assertEquals(1189, expectedCanonicalChapters.size)

    fun flattenPlanChapters(days: List<com.example.bible.ReadingPlanDay>): List<Pair<Int, Int>> =
      days.flatMap { day ->
        day.segments.flatMap { seg ->
          (seg.startChapter..seg.endChapter).map { chap -> seg.bookId to chap }
        }
      }

    assertEquals(expectedCanonicalChapters, flattenPlanChapters(oneYear))
    assertEquals(expectedCanonicalChapters, flattenPlanChapters(sixMonths))
  }

  @Test
  fun readingPlanUiState_tracksIndependentProgressAndFilters() {
    val state =
      com.example.bible.ReadingPlanUiState(
        selectedDuration = com.example.bible.ReadingPlanDuration.ONE_YEAR,
        selectedFilter = com.example.bible.ReadingPlanFilter.COMPLETED,
        completedOneYearDays = setOf(1, 2, 10),
        completedSixMonthsDays = setOf(4),
      )
    assertEquals(3, state.completedCount)
    assertEquals(365, state.totalDays)
    assertEquals(1, state.progressPercent)
    assertEquals(listOf(1, 2, 10), state.visibleDays.map { it.dayNumber })

    val sixMonthsState =
      state.copy(
        selectedDuration = com.example.bible.ReadingPlanDuration.SIX_MONTHS,
        selectedFilter = com.example.bible.ReadingPlanFilter.ALL,
      )
    assertEquals(1, sixMonthsState.completedCount)
    assertEquals(180, sixMonthsState.totalDays)
    assertEquals(setOf(1, 2, 10), sixMonthsState.completedOneYearDays)
  }

  @Test
  fun dailyPrayerCatalog_hasAllEightCategoriesAndValidWhatsAppFormatting() {
    val expectedCategories =
      listOf(
        "Oración de la mañana",
        "Oración de la noche",
        "Oración por la familia",
        "Oración por sanidad y fortaleza",
        "Oración de gratitud",
        "Oración por provisión y trabajo",
        "Oración de perdón y paz interior",
        "Oración de intercesión",
      )
    val prayers = com.example.model.DailyPrayerCatalog.prayers
    assertEquals(8, prayers.size)
    assertEquals(expectedCategories, prayers.map { it.category })

    prayers.forEach { prayer ->
      assertTrue(prayer.id.isNotBlank())
      assertTrue(prayer.title.isNotBlank())
      assertTrue(prayer.prayerText.isNotBlank())
      assertTrue(prayer.verseText.isNotBlank())
      assertTrue(prayer.verseReference.isNotBlank())

      val shareText = com.example.model.DailyPrayerCatalog.buildWhatsAppShareText(prayer)
      assertTrue(shareText.contains("*Oración del Día — Lazos de amor*"))
      assertTrue(shareText.contains("*${prayer.title}*"))
      assertTrue(shareText.contains(prayer.prayerText))
      assertTrue(shareText.contains(prayer.verseText))
      assertTrue(shareText.contains(prayer.verseReference))

      val shareUrl = com.example.model.DailyPrayerCatalog.buildWhatsAppShareUrl(prayer)
      assertTrue(shareUrl.startsWith("https://wa.me/?text="))
      assertTrue(!shareUrl.contains(" "))
      assertTrue(!shareUrl.contains("\n"))
      val decoded = java.net.URLDecoder.decode(shareUrl.removePrefix("https://wa.me/?text="), "UTF-8")
      assertEquals(shareText, decoded)
    }
  }

  @Test
  fun concordance_sortsAlphabeticallyIgnoringOpeningPunctuationAndAccents() {
    val entries =
      listOf(
        com.example.bible.ConcordanceVerseEntry(19, "Salmos", 121, 1, "¿De dónde vendrá mi socorro?"),
        com.example.bible.ConcordanceVerseEntry(6, "Josué", 1, 9, "¡Mira que te mando que te esfuerces!"),
        com.example.bible.ConcordanceVerseEntry(1, "Génesis", 1, 1, "\"En el principio creó Dios los cielos."),
        com.example.bible.ConcordanceVerseEntry(46, "1 Corintios", 13, 4, "El amor es sufrido."),
        com.example.bible.ConcordanceVerseEntry(23, "Isaías", 41, 10, "Ánimo, no temas, porque yo estoy contigo."),
      )

    val sorted = com.example.bible.ConcordanceTextUtils.sortVersesAlphabetically(entries)
    assertEquals(
      listOf(
        "Ánimo, no temas, porque yo estoy contigo.",
        "¿De dónde vendrá mi socorro?",
        "El amor es sufrido.",
        "\"En el principio creó Dios los cielos.",
        "¡Mira que te mando que te esfuerces!",
      ),
      sorted.map { it.text },
    )
  }

  @Test
  fun concordance_supportsSingleWordSearchWithSpacesStrippedAndExactHighlightRanges() {
    val corpus = com.example.bible.ConcordanceIndexBuilder.buildDefaultCorpus()
    val index = com.example.bible.ConcordanceIndexBuilder.buildIndex(corpus)

    assertTrue(index.verses.size >= 100)

    // Si el usuario escribe espacios, toma la palabra sin espacios e ignora tildes/mayúsculas
    assertEquals("corazon", com.example.bible.ConcordanceTextUtils.extractSingleWordToken("  Corazón "))
    assertEquals("paz", com.example.bible.ConcordanceTextUtils.extractSingleWordToken("pa z"))

    val corazonMatches = com.example.bible.ConcordanceIndexBuilder.searchMatchingTerms(index, " co razón ")
    val corazonTerm = corazonMatches.firstOrNull { it.normalizedTerm == "corazon" }
    assertTrue(corazonTerm != null && corazonTerm.count >= 5)

    // Despliegue exacto para esa palabra en orden alfabético español
    val corazonVerses =
      com.example.bible.ConcordanceIndexBuilder.filterVersesForExactWord(
        index = index,
        normalizedWord = corazonTerm!!.normalizedTerm,
      )
    assertEquals(corazonTerm.count, corazonVerses.size)
    corazonVerses.forEach { entry ->
      val words = com.example.bible.ConcordanceTextUtils.tokenizeNormalizedWords(entry.text)
      assertTrue(words.contains("corazon"))
    }

    // Resaltado exacto preservando tildes originales
    val sampleText = "Guarda tu corazón, porque del corazón mana la vida."
    val ranges =
      com.example.bible.ConcordanceTextUtils.findHighlightRanges(
        originalText = sampleText,
        queryTokens = listOf("corazon"),
        exactWordOnly = true,
      )
    val highlightedWords = ranges.map { sampleText.substring(it.first, it.last + 1) }
    assertEquals(listOf("corazón", "corazón"), highlightedWords)
  }

  @Test
  fun concordance_resolvesBiblicalDefinitionsAndSafeFallbacks() {
    assertNull(com.example.bible.ConcordanceDictionary.resolve(null, emptyList()))

    val loveTerm = com.example.bible.ConcordanceTermItem("amor", "Amor", count = 12)
    val loveVerses =
      listOf(
        com.example.bible.ConcordanceVerseEntry(46, "1 Corintios", 13, 4, "El amor es sufrido."),
        com.example.bible.ConcordanceVerseEntry(62, "1 Juan", 4, 8, "Dios es amor."),
      )
    val loveDef = com.example.bible.ConcordanceDictionary.resolve(loveTerm, loveVerses)
    assertTrue(loveDef != null && loveDef.isFromDictionary)
    assertEquals("Amor", loveDef?.wordDisplay)
    assertEquals(2, loveDef?.occurrenceCount)
    assertTrue(loveDef?.description?.isNotBlank() == true)
    assertTrue(loveDef?.originalRootLine?.contains("agápē") == true)

    // Forma flexionada/alias con mayúsculas o tildes
    val aliasTerm = com.example.bible.ConcordanceTermItem("corazón", "CORAZÓN", count = 4)
    val aliasDef = com.example.bible.ConcordanceDictionary.resolve(aliasTerm, emptyList())
    assertTrue(aliasDef != null && aliasDef.isFromDictionary)
    assertEquals("Corazón", aliasDef?.wordDisplay)
    assertEquals(4, aliasDef?.occurrenceCount)
    assertTrue(aliasDef?.originalRootLine?.contains("kardía") == true)

    // Palabra sin entrada curada: resumen seguro basado en los versículos y primera referencia
    val fallbackTerm = com.example.bible.ConcordanceTermItem("firmamento", "firmamento", count = 1)
    val fallbackVerses =
      listOf(
        com.example.bible.ConcordanceVerseEntry(
          19,
          "Salmos",
          19,
          1,
          "Los cielos cuentan la gloria de Dios, y el firmamento anuncia la obra de sus manos.",
        )
      )
    val fallbackDef = com.example.bible.ConcordanceDictionary.resolve(fallbackTerm, fallbackVerses)
    assertTrue(fallbackDef != null && !fallbackDef.isFromDictionary)
    assertEquals("Firmamento", fallbackDef?.wordDisplay)
    assertTrue(fallbackDef?.description?.contains("Salmos 19:1") == true)
    assertNull(fallbackDef?.originalRootLine)
  }

  @Test
  fun concordanceShareHelper_buildsThreeBlockMessageAndSafeWebUrlTruncation() {
    assertNull(com.example.bible.ConcordanceShareHelper.buildPayload(null, null, null))

    val term = com.example.bible.ConcordanceTermItem("paz", "Paz", count = 45)
    val definition =
      com.example.bible.ConcordanceDictionary.resolve(
        term = term,
        verses = emptyList(),
      )
    val manyVerses =
      (1..45).map { idx ->
        com.example.bible.ConcordanceVerseEntry(
          bookId = 43,
          bookName = "Juan",
          chapter = 14,
          verse = idx,
          text =
            "Versículo de prueba número $idx con enseñanza clara sobre la paz que Dios da al corazón creyente en Cristo Jesús.",
        )
      }

    val payload =
      com.example.bible.ConcordanceShareHelper.buildPayload(
        term = term,
        definition = definition,
        allSortedVerses = manyVerses,
      )!!

    // Bloque 1: Encabezado
    val headerIdx = payload.fullMessage.indexOf("*Concordancia - Lazos de amor*")
    val titleIdx = payload.fullMessage.indexOf("*Paz* (45 apariciones)")
    // Bloque 2: Definición bíblica y raíz original
    val defIdx = payload.fullMessage.indexOf(definition!!.description)
    val rootIdx = payload.fullMessage.indexOf("*Raíz original:*")
    // Bloque 3: Todos los versículos (más allá del límite paginado de 30 en pantalla)
    val firstVerseIdx = payload.fullMessage.indexOf("*Juan 14:1:*")
    val lastVerseIdx = payload.fullMessage.indexOf("*Juan 14:45:*")

    assertTrue(headerIdx == 0)
    assertTrue(titleIdx > headerIdx)
    assertTrue(defIdx > titleIdx)
    assertTrue(rootIdx > defIdx)
    assertTrue(firstVerseIdx > rootIdx)
    assertTrue(lastVerseIdx > firstVerseIdx)
    assertEquals(45, payload.totalVersesCount)

    // Límite seguro de URL web (~3,500 chars) sin partir ningún versículo a la mitad
    assertTrue(payload.wasTruncatedForWebUrl)
    assertTrue(payload.webUrlMessage.length <= com.example.bible.ConcordanceShareHelper.WEB_URL_SAFE_CHAR_LIMIT)
    assertTrue(payload.webIncludedVersesCount in 1 until 45)
    assertTrue(payload.webUrl.startsWith("https://wa.me/?text="))

    val includedVerse = manyVerses[payload.webIncludedVersesCount - 1]
    val excludedVerse = manyVerses[payload.webIncludedVersesCount]
    assertTrue(payload.webUrlMessage.contains("*${includedVerse.reference}:* ${includedVerse.text}"))
    assertFalse(payload.webUrlMessage.contains("*${excludedVerse.reference}:*"))
    assertFalse(payload.webUrlMessage.contains("número ${payload.webIncludedVersesCount + 1} "))
  }
}
