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
    assertEquals(39, BibleCatalog.oldTestamentBooks.size)
    assertEquals(27, BibleCatalog.newTestamentBooks.size)
    assertEquals("Génesis", BibleCatalog.oldTestamentBooks.first().name)
    assertEquals("Malaquías", BibleCatalog.oldTestamentBooks.last().name)
    assertEquals("Mateo", BibleCatalog.newTestamentBooks.first().name)
    assertEquals("Apocalipsis", BibleCatalog.newTestamentBooks.last().name)
    assertEquals("Génesis", BibleCatalog.bookById(1).name)
    assertEquals("Apocalipsis", BibleCatalog.bookById(66).name)
    assertNull(BibleCatalog.bookByIdOrNull(67))
    assertNull(BibleCatalog.previousChapter(1, 1))
    assertEquals(2 to 1, BibleCatalog.nextChapter(1, 50))
    assertEquals(1 to 50, BibleCatalog.previousChapter(2, 1))
    assertNull(BibleCatalog.nextChapter(66, 22))

    // Exclusión estricta de libros deuterocanónicos / apócrifos y adiciones de Ester/Daniel
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Tobías"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Judit 5:2"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Sabiduría 3:1"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Eclesiástico"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Sirácides 2:1"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Baruc 3"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("1 Macabeos 2:1"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("2 Macabeos"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Ester 11:1"))
    assertTrue(BibleCatalog.isExcludedApocryphalQuery("Daniel 13:1"))
    assertTrue(!BibleCatalog.isExcludedApocryphalQuery("sabiduría"))
    assertNull(BibleCatalog.parseReference("Tobías 4:5"))
    assertNull(BibleCatalog.parseReference("Eclesiástico 1:1"))
    assertNull(BibleCatalog.parseReference("1 Macabeos 2:1"))
    assertNull(BibleCatalog.parseReference("Ester 11"))
    assertNull(BibleCatalog.parseReference("Daniel 13:1"))
    assertTrue(BibleCatalog.isCanonicalChapter(17, 10))
    assertTrue(!BibleCatalog.isCanonicalChapter(17, 11))
    assertTrue(BibleCatalog.isCanonicalChapter(27, 12))
    assertTrue(!BibleCatalog.isCanonicalChapter(27, 13))
    assertTrue(!BibleCatalog.isCanonicalChapter(67, 1))

    // Códigos USFM canónicos únicos para los 66 libros
    assertEquals(66, BibleCatalog.allBooks.map { it.usfmCode }.distinct().size)
    assertEquals("GEN", BibleCatalog.bookById(1).usfmCode)
    assertEquals("PSA", BibleCatalog.bookById(19).usfmCode)
    assertEquals("JHN", BibleCatalog.bookById(43).usfmCode)
    assertEquals("REV", BibleCatalog.bookById(66).usfmCode)

    // Dos versiones cristianas verificadas dentro de la app (RVR clásica y BLP lenguaje actual)
    assertEquals(com.example.bible.BibleTranslation.RVR, com.example.bible.BibleTranslation.DEFAULT)
    assertEquals(
      listOf("RVR", "BLP"),
      com.example.bible.BibleTranslation.entries.map { it.code },
    )
    assertEquals(
      com.example.bible.BibleTranslation.RVR,
      com.example.bible.BibleTranslation.fromCode("RV1960"),
    )
    assertEquals(
      com.example.bible.BibleTranslation.RVR,
      com.example.bible.BibleTranslation.fromCode("LBLA"),
    )
    assertEquals(
      com.example.bible.BibleTranslation.BLP,
      com.example.bible.BibleTranslation.fromCode("NTV"),
    )
    assertEquals(
      com.example.bible.BibleTranslation.BLP,
      com.example.bible.BibleTranslation.fromCode("NVI"),
    )
    assertEquals(
      com.example.bible.BibleTranslation.BLP,
      com.example.bible.BibleTranslation.fromCode("DHH"),
    )

    // Detección estricta de mensajes de protesta / bloqueo por derechos de autor
    assertTrue(
      com.example.bible.BibleRepository.isCopyrightOrProtestText(
        "Biblica, Inc. me prohibió usar la traducción NIV en esta plataforma."
      )
    )
    assertTrue(
      com.example.bible.BibleRepository.isCopyrightOrProtestText(
        "Este texto fue removido por derechos de autor."
      )
    )
    assertTrue(
      !com.example.bible.BibleRepository.isCopyrightOrProtestText(
        "Jehová es mi pastor; nada me faltará."
      )
    )

    val randomVerse = com.example.bible.BibleOfflineSeed.randomCanonicalVerse()
    assertTrue(BibleCatalog.isCanonicalChapter(randomVerse.bookId, randomVerse.chapter))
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
  fun githubReleaseParser_comparesTagVersionsAccurately() {
    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "1.0"))
    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "v1.0.2"))
    assertTrue(com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v2.0.0", "v1.9.99"))
    assertTrue(!com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.15", "v1.0.15"))
    assertTrue(!com.example.model.GitHubReleaseParser.isRemoteVersionNewer("v1.0.2", "v1.0.15"))
  }

  @Test
  fun presenceHelpers_filterFiveMinuteWindowOwnDeviceAndResolveDisplayName() {
    assertEquals(25_000L, com.example.model.PRESENCE_HEARTBEAT_INTERVAL_MS)
    assertEquals(300_000L, com.example.model.PRESENCE_ACTIVE_WINDOW_MS)

    assertEquals(
      "María López",
      com.example.model.resolvePresenceDisplayName("  María López ", "maria@gmail.com"),
    )
    assertEquals(
      "Carlos Ruiz",
      com.example.model.resolvePresenceDisplayName("", "carlos@gmail.com", " Carlos Ruiz "),
    )
    assertEquals(
      "pastor@lazosdeamor.mx",
      com.example.model.resolvePresenceDisplayName("   ", " pastor@lazosdeamor.mx "),
    )
    assertEquals(
      com.example.model.PRESENCE_DEFAULT_NAME,
      com.example.model.resolvePresenceDisplayName(null, ""),
    )

    val now = 1_700_000_000_000L
    val items =
      listOf(
        com.example.model.OnlineUserPresence(
          deviceId = "d1",
          nombre = "Activo 4 min",
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          seccionActual = "Biblia",
          enLinea = true,
          ultimaActividadMillis = now - 240_000L,
        ),
        com.example.model.OnlineUserPresence(
          deviceId = "d2",
          nombre = "Pastor Néstor",
          rol = com.example.model.PRESENCE_ROLE_ADMIN,
          seccionActual = "Panel Pastoral",
          enLinea = true,
          ultimaActividadMillis = now - 10_000L,
        ),
        com.example.model.OnlineUserPresence(
          deviceId = "d3",
          nombre = "Fantasma Expirado 6 min",
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          seccionActual = "Inicio",
          enLinea = true,
          ultimaActividadMillis = now - 360_000L,
        ),
        com.example.model.OnlineUserPresence(
          deviceId = "d4",
          nombre = "Desconectado Explícito",
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          seccionActual = "Inicio",
          enLinea = false,
          ultimaActividadMillis = now - 5_000L,
        ),
        com.example.model.OnlineUserPresence(
          deviceId = "own_dev",
          nombre = "Dispositivo Propio",
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          seccionActual = "Inicio",
          enLinea = true,
          ultimaActividadMillis = now - 400_000L,
        ),
      )

    val active =
      com.example.model.filterActivePresence(
        items = items,
        nowMillis = now,
        ownDeviceId = "own_dev",
      )
    assertEquals(listOf("d2", "d1", "own_dev"), active.map { it.deviceId })

    val fallbackOnly =
      com.example.model.filterActivePresence(
        items = emptyList(),
        nowMillis = now,
        ownDeviceId = "own_dev",
        ownFallbackPresence =
          com.example.model.OnlineUserPresence(
            deviceId = "own_dev",
            nombre = "Yo",
            rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
            seccionActual = "Inicio",
            enLinea = true,
            ultimaActividadMillis = now,
          ),
      )
    assertEquals(1, fallbackOnly.size)
    assertEquals("own_dev", fallbackOnly.first().deviceId)

    assertEquals("Justo ahora", com.example.model.formatPresenceElapsed(now - 5_000L, now))
    assertEquals("Hace 30 s", com.example.model.formatPresenceElapsed(now - 30_000L, now))
    assertEquals("Hace 1 min", com.example.model.formatPresenceElapsed(now - 75_000L, now))
  }

  @Test
  fun congregationUsageStats_separatesVerifiedGmailAndVisitorsAndDeduplicatesLinkedDevice() {
    assertEquals(
      "uid_ana",
      com.example.model.resolveMemberDocumentId(" uid_ana ", "Ana@Gmail.com", "dev_1"),
    )
    assertEquals(
      "ana_gmail_com",
      com.example.model.resolveMemberDocumentId("", " Ana@Gmail.com ", "dev_1"),
    )
    assertEquals(
      "dev_1",
      com.example.model.resolveMemberDocumentId(null, "   ", "dev_1"),
    )

    val today = "2026-12-18"
    val yesterday = "2026-12-17"
    val members =
      listOf(
        // Primera cuenta Google en dev_1
        com.example.model.AppMemberUsageRecord(
          documentId = "uid_ana",
          deviceId = "dev_1",
          nombre = "Ana Gómez",
          correo = "ana@gmail.com",
          fotoUrl = "https://lh3.googleusercontent.com/ana.jpg",
          identificadoGoogle = true,
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          fechaRegistroMillis = 1_000L,
          ultimaConexionMillis = 5_000L,
          diaActivo = today,
          modeloDispositivo = "Pixel 8",
          versionApp = "1.2",
        ),
        // Segunda cuenta Google distinta usando el mismo teléfono dev_1 (registro independiente)
        com.example.model.AppMemberUsageRecord(
          documentId = "uid_carlos",
          deviceId = "dev_1",
          nombre = "Carlos Pérez",
          correo = "carlos@gmail.com",
          fotoUrl = "https://lh3.googleusercontent.com/carlos.jpg",
          identificadoGoogle = true,
          rol = com.example.model.PRESENCE_ROLE_CONGREGANT,
          fechaRegistroMillis = 2_000L,
          ultimaConexionMillis = 6_000L,
          diaActivo = today,
          modeloDispositivo = "Pixel 8",
          versionApp = "1.2",
        ),
        // Registro visitante previo del mismo dispositivo dev_1 (debe deduplicarse)
        com.example.model.AppMemberUsageRecord(
          documentId = "dev_1",
          deviceId = "dev_1",
          nombre = com.example.model.PRESENCE_VISITOR_NAME,
          identificadoGoogle = false,
          ultimaConexionMillis = 3_000L,
          diaActivo = today,
          modeloDispositivo = "Pixel 8",
          versionApp = "1.2",
        ),
        // Visitante puro activo ayer
        com.example.model.AppMemberUsageRecord(
          documentId = "dev_2",
          deviceId = "dev_2",
          nombre = com.example.model.PRESENCE_VISITOR_NAME,
          identificadoGoogle = false,
          ultimaConexionMillis = 4_000L,
          diaActivo = yesterday,
          modeloDispositivo = "Samsung A54",
          versionApp = "1.1",
        ),
      )

    val stats =
      com.example.model.computeCongregationUsageStats(
        onlineUsers = emptyList(),
        registeredMembers = members,
        todayKey = today,
      )

    assertEquals(1, stats.onlineNowCount) // Siempre mínimo 1
    assertEquals(2, stats.activeTodayCount) // Ana y Carlos activos hoy (dev_1 visitante deduplicado)
    assertEquals(3, stats.totalMembersCount) // Ana + Carlos + dev_2
    assertEquals(listOf("uid_carlos", "uid_ana"), stats.verifiedGoogleMembers.map { it.documentId })
    assertEquals(listOf("dev_2"), stats.visitorMembers.map { it.documentId })
  }

  @Test
  fun youtubeRssAndChannelExtraction_parseVideosThumbnailsAndDeduplicate() {
    val sampleHtml =
      """<html><head><meta itemprop="identifier" content="UCabcdefghij123456789012"></head><body>{"channelId":"UCabcdefghij123456789012"}</body></html>"""
    assertEquals(
      "UCabcdefghij123456789012",
      com.example.model.extractChannelIdFromYoutubeHtml(sampleHtml),
    )

    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/" xmlns="http://www.w3.org/2005/Atom">
        <title>Mila Toluca</title>
        <entry>
          <id>yt:video:dQw4w9WgXcQ</id>
          <yt:videoId>dQw4w9WgXcQ</yt:videoId>
          <title>Culto Dominical — La Gracia de Dios</title>
          <link rel="alternate" href="https://www.youtube.com/watch?v=dQw4w9WgXcQ"/>
          <author><name>Lazos de amor</name></author>
          <published>2026-12-10T16:00:00Z</published>
          <media:group><media:description>Romanos 8:1</media:description></media:group>
        </entry>
      </feed>
      """.trimIndent()

    val parsed = com.example.model.YouTubeRssParser.parseFeedXml(xml)
    assertEquals(1, parsed.size)
    val rssItem = parsed.first()
    assertEquals("Culto Dominical — La Gracia de Dios", rssItem.titulo)
    assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", rssItem.resolvedThumbnailUrl)
    assertEquals(
      "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1&playsinline=1&rel=0&enablejsapi=1",
      rssItem.integratedEmbedUrl(autoplay = true),
    )
    assertEquals(
      "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=0&playsinline=1&rel=0&enablejsapi=1",
      rssItem.integratedEmbedUrl(autoplay = false),
    )

    val cloudItem =
      rssItem.copy(
        id = "dQw4w9WgXcQ",
        titulo = "Culto Dominical (Editado)",
        authorId = "pastor_uid",
      )
    val merged = com.example.model.mergeVideotecaSermons(listOf(cloudItem), parsed)
    assertEquals(1, merged.size)
    assertEquals("Culto Dominical (Editado)", merged.first().titulo)

    val audioInfo =
      com.example.model.buildEmbeddedVideoInfo("https://cdn.iglesia.org/audio/sermon1.mp3")
    assertTrue(audioInfo.isValid)
    assertEquals("audio", audioInfo.plataforma)
  }

  @Test
  fun spotifyRssParser_extractsEpisodesAudioEnclosuresAndDeduplicatesWithCloud() {
    assertTrue(com.example.model.isValidSpotifyRssUrl(""))
    assertTrue(com.example.model.isValidSpotifyRssUrl("https://anchor.fm/s/12345abc/podcast/rss"))
    assertTrue(!com.example.model.isValidSpotifyRssUrl("not-a-url"))

    val rssXml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
        <channel>
          <title>Prédicas Lazos de amor</title>
          <itunes:author>Iglesia Lazos de amor</itunes:author>
          <itunes:image href="https://cdn.example.com/podcast-cover.jpg" />
          <item>
            <title><![CDATA[Caminando en Fe — Domingo]]></title>
            <description><![CDATA[<p>Basado en <b>Hebreos 11:1</b>. Un mensaje de esperanza.</p>]]></description>
            <link>https://podcasters.spotify.com/pod/show/lazos/episodes/caminando-en-fe</link>
            <guid isPermaLink="false">ep-guid-2026/12:01</guid>
            <pubDate>Sun, 13 Dec 2026 16:00:00 GMT</pubDate>
            <enclosure url="https://d3ctxlq1ktw2nl.cloudfront.net/staging/audio/fe.mp3" length="12345678" type="audio/mpeg" />
          </item>
        </channel>
      </rss>
      """.trimIndent()

    val episodes = com.example.model.SpotifyRssParser.parseFeedXml(rssXml)
    assertEquals(1, episodes.size)
    val ep = episodes.first()
    assertEquals("Caminando en Fe — Domingo", ep.titulo)
    assertEquals("Iglesia Lazos de amor", ep.predicador)
    assertEquals("spotify_audio", ep.tipo)
    assertEquals("spotify_audio", ep.plataforma)
    assertEquals("🎧 Audio Spotify", ep.platformDisplayName)
    assertTrue(ep.isSpotifyAudio)
    assertTrue(ep.isNativeAudioPlayable)
    assertEquals("https://d3ctxlq1ktw2nl.cloudfront.net/staging/audio/fe.mp3", ep.resolvedAudioStreamUrl)
    assertEquals("https://cdn.example.com/podcast-cover.jpg", ep.resolvedThumbnailUrl)
    assertTrue(ep.id.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
    assertTrue(ep.notas.contains("Hebreos 11:1"))

    val cloudCopy = ep.copy(titulo = "Caminando en Fe (Firestore)")
    val merged =
      com.example.model.mergeVideotecaSermons(
        cloudSermons = listOf(cloudCopy),
        youtubeRssSermons = emptyList(),
        spotifyRssSermons = episodes,
      )
    assertEquals(1, merged.size)
    assertEquals("Caminando en Fe (Firestore)", merged.first().titulo)

    assertEquals("00:00", com.example.ui.components.formatAudioTime(0L))
    assertEquals("02:05", com.example.ui.components.formatAudioTime(125_000L))
    assertEquals("1:01:05", com.example.ui.components.formatAudioTime(3_665_000L))
  }

  @Test
  fun nativeYoutubePlayerFallback_detectsRestrictedEmbedErrorsAndWatchUrl() {
    assertEquals("dQw4w9WgXcQ", com.example.model.extractCleanYouTubeId("dQw4w9WgXcQ"))
    assertEquals("dQw4w9WgXcQ", com.example.model.extractCleanYouTubeId("dQw4w9WgXcQ?si=abc123&t=42"))
    assertEquals("dQw4w9WgXcQ", com.example.model.extractCleanYouTubeId("https://youtu.be/dQw4w9WgXcQ?si=xyz987&t=15"))
    assertEquals("dQw4w9WgXcQ", com.example.model.extractCleanYouTubeId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=90s&feature=share"))
    assertEquals("abc123XYZ00", com.example.model.extractCleanYouTubeId("https://www.youtube.com/live/abc123XYZ00?si=999"))
    assertEquals("Sh0rtS_1234", com.example.model.extractCleanYouTubeId("https://youtube.com/shorts/Sh0rtS_1234?feature=share"))
    assertEquals("", com.example.model.extractCleanYouTubeId("shortId"))
    assertEquals("", com.example.model.extractCleanYouTubeId("https://youtu.be/tooLongVideoId12345"))

    assertEquals(
      "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      com.example.ui.components.buildYouTubeWatchUrl("https://youtu.be/dQw4w9WgXcQ?si=123"),
    )
    assertTrue(
      com.example.ui.components.shouldFallbackToExternalYouTubeApp(
        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER
      )
    )
    assertTrue(
      !com.example.ui.components.shouldFallbackToExternalYouTubeApp(
        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerError.HTML_5_PLAYER
      )
    )
    assertTrue(
      com.example.ui.components.isYouTubeStateStalled(
        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.BUFFERING
      )
    )
    assertTrue(
      com.example.ui.components.isYouTubeStateStalled(
        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.UNKNOWN
      )
    )
    assertTrue(
      !com.example.ui.components.isYouTubeStateStalled(
        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.PLAYING
      )
    )
  }
}

