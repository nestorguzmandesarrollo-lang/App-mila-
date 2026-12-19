package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.MoodEmotion
import com.example.ui.MoodGenerationUiState
import com.example.ui.MoodWordViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Lazos de amor", appName)
  }

  @Test
  fun `mood viewmodel enforces mutual exclusion and avoids consecutive verse repeats`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = MoodWordViewModel(app)

    // Inicialmente ANSIOSO está seleccionado; al escribir una letra se deselecciona automáticamente
    assertEquals(MoodEmotion.ANSIOSO, viewModel.uiState.value.selectedEmotion)
    viewModel.updateCustomText("M")
    assertNull(viewModel.uiState.value.selectedEmotion)
    assertEquals("M", viewModel.uiState.value.customFeelingText)

    // Al tocar una tarjeta arriba, limpia el cuadro de texto
    viewModel.selectEmotion(MoodEmotion.TRISTE)
    assertEquals(MoodEmotion.TRISTE, viewModel.uiState.value.selectedEmotion)
    assertEquals("", viewModel.uiState.value.customFeelingText)

    // Pedir dos veces seguidas el mismo sentimiento entrega versículos distintos
    viewModel.showOfflineFallbackWord()
    val first = (viewModel.uiState.value.generationState as MoodGenerationUiState.Success).result
    viewModel.showOfflineFallbackWord()
    val second = (viewModel.uiState.value.generationState as MoodGenerationUiState.Success).result
    assertNotEquals(first.versiculoCita, second.versiculoCita)

    // Escribir texto con palabras clave tiene prioridad y devuelve palabra acorde
    viewModel.updateCustomText("Necesito perdón para mi familia")
    assertNull(viewModel.uiState.value.selectedEmotion)
    viewModel.showOfflineFallbackWord()
    val customResult = (viewModel.uiState.value.generationState as MoodGenerationUiState.Success).result
    assertTrue(customResult.versiculoTexto.isNotBlank())
    assertEquals("Perdón y Gracia", customResult.emotionLabel)
  }

  @Test
  fun `sermon repository persists dual admin session and clears on sign out`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.SermonRepository(context, db = null, auth = null)

      val wrongPinResult = repo.verifyAdminMasterPin("123456")
      assertTrue(wrongPinResult.isFailure)

      val shortPinResult = repo.verifyAdminMasterPin("2026")
      assertTrue(shortPinResult.isFailure)

      val okResult =
        repo.verifyAdminMasterPin(
          com.example.model.AdminConfigFirestoreDto.DEFAULT_MASTER_PIN_6_DIGITS
        )
      assertTrue(okResult.isSuccess)
      assertEquals(true, okResult.getOrNull()?.isAdminAuthenticated)

      val persisted = repo.observeAdminSession().first()
      assertTrue(persisted.isAdminAuthenticated)

      repo.clearAdminSession()
      val afterLogout = repo.observeAdminSession().first()
      assertFalse(afterLogout.isAdminAuthenticated)
    }
  }

  @Test
  fun `church viewmodel starts in free congregant mode without forced login`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = com.example.ui.ChurchViewModel(app)
    val state = viewModel.uiState.value
    assertEquals(com.example.model.AppDestination.INICIO, state.currentDestination)
    assertFalse(state.isPinDialogVisible)
    assertFalse(state.isPanelPastoralOpen)
    assertFalse(state.isAdminPanelOpen)
  }

  @Test
  fun `app update repository parses release json persists tag and builds fileprovider intent`() {
    runBlocking {
      val json =
        """
        {
          "tag_name": "v1.0.15",
          "name": "Casa de Paz v1.0.15",
          "body": "Mejoras en Prédicas y Panel Pastoral.",
          "published_at": "2026-12-09T20:00:00Z",
          "assets": [
            {
              "name": "checksums.txt",
              "size": 120,
              "browser_download_url": "https://github.com/nestorguzmandesarrollo-lang/App-mila-/releases/download/v1.0.15/checksums.txt"
            },
            {
              "name": "app-debug.apk",
              "size": 24576000,
              "browser_download_url": "https://github.com/nestorguzmandesarrollo-lang/App-mila-/releases/download/v1.0.15/app-debug.apk"
            }
          ]
        }
        """.trimIndent()
      val release = com.example.model.GitHubReleaseParser.parseLatestRelease(json)
      assertEquals("v1.0.15", release?.tagName)
      assertEquals("app-debug.apk", release?.apkFileName)
      assertEquals(
        "https://github.com/nestorguzmandesarrollo-lang/App-mila-/releases/download/v1.0.15/app-debug.apk",
        release?.apkDownloadUrl,
      )

      val nullBodyJson =
        """
        {
          "tag_name": "v1.0.16",
          "name": null,
          "body": null,
          "published_at": null,
          "assets": [
            {
              "name": "app-debug.apk",
              "size": 1024,
              "browser_download_url": "https://github.com/nestorguzmandesarrollo-lang/App-mila-/releases/download/v1.0.16/app-debug.apk"
            }
          ]
        }
        """.trimIndent()
      val nullBodyRelease = com.example.model.GitHubReleaseParser.parseLatestRelease(nullBodyJson)
      assertEquals("", nullBodyRelease?.releaseNotes)
      assertEquals("v1.0.16", nullBodyRelease?.releaseName)

      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.AppUpdateRepository(context)

      assertEquals("mila_update.apk", repo.targetApkFile.name)
      repo.markVersionAsInstalled("v1.0.21")
      assertEquals("v1.0.21", repo.getCurrentVersionLabel())

      val dummyApk = repo.targetApkFile
      dummyApk.writeText("apk-bytes")
      val intent = repo.createInstallApkIntent(dummyApk)
      assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
      assertEquals("application/vnd.android.package-archive", intent.type)
      assertTrue(intent.data.toString().contains(".fileprovider/updates/mila_update.apk"))
      assertTrue(
        (intent.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
      )
      dummyApk.delete()
    }
  }

  @Test
  fun `dark mode preference persists in repository and viewmodel toggles state`() {
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val repo = com.example.data.ChurchContentRepository(app)
      repo.setDarkMode(false)
      assertFalse(repo.isDarkModeFlow.first())

      repo.setDarkMode(true)
      assertTrue(repo.isDarkModeFlow.first())

      repo.setDarkMode(false)
      val viewModel = com.example.ui.ChurchViewModel(app)
      assertFalse(viewModel.uiState.value.isDarkMode)
      viewModel.toggleDarkMode()
      assertTrue(viewModel.uiState.value.isDarkMode)
    }
  }

  @Test
  fun `location maps uri builder targets Lazos de amor geo uri navigation and whatsapp share`() {
    val defaultViewUri =
      com.example.ui.screens.buildChurchGoogleMapsUri(
        mapsLinkOrQuery = "Iglesia Cristiana Lazos de amor",
        isNavigation = false,
      )
    assertEquals(
      "geo:0,0?q=Iglesia+Cristiana+Lazos+de+amor",
      defaultViewUri.toString(),
    )

    val defaultNavUri =
      com.example.ui.screens.buildChurchGoogleMapsUri(
        mapsLinkOrQuery = "",
        isNavigation = true,
      )
    assertEquals(
      "google.navigation:q=Iglesia+Cristiana+Lazos+de+amor",
      defaultNavUri.toString(),
    )

    val webSearchUrl =
      com.example.ui.screens.buildChurchGoogleMapsWebFallbackUrl(
        mapsLinkOrQuery = "Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I",
        isNavigation = false,
      )
    assertEquals(
      "https://www.google.com/maps/search/?api=1&query=Iglesia+Cristiana+Lazos+de+amor",
      webSearchUrl,
    )

    val cidUrlUri =
      com.example.ui.screens.buildChurchGoogleMapsUri(
        mapsLinkOrQuery = "https://maps.google.com/?cid=1234567890",
        isNavigation = false,
      )
    assertEquals("https://maps.google.com/?cid=1234567890", cidUrlUri.toString())

    val shareText =
      com.example.ui.screens.buildWhatsAppLocationShareText(
        addressText = com.example.ui.screens.OFFICIAL_CHURCH_ADDRESS,
        mapsLinkOrQuery = "",
      )
    assertTrue(shareText.contains("Iglesia Cristiana Lazos de amor"))
    assertTrue(shareText.contains("Calle Independencia Nte. 70"))
    assertTrue(shareText.contains("A 180m de Vía José López Portillo"))
    assertTrue(shareText.contains("https://www.google.com/maps/search/"))
  }

  @Test
  fun `event image codec resizes to max 350px jpeg base64 under 100kb and decodes cleanly`() {
    val largeBitmap = android.graphics.Bitmap.createBitmap(1200, 900, android.graphics.Bitmap.Config.ARGB_8888)
    val base64 = com.example.model.EventImageCodec.compressBitmapToBase64(largeBitmap)
    assertTrue(base64.isNotBlank())
    assertTrue(base64.length <= com.example.model.EventImageCodec.MAX_BASE64_LENGTH)
    val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
    assertTrue(decodedBytes.size < com.example.model.EventImageCodec.MAX_JPEG_BYTES)

    val decoded = com.example.model.EventImageCodec.decodeBase64ToBitmap(base64)
    assertTrue(decoded != null)
    assertEquals(350, decoded!!.width)
    assertEquals(263, decoded.height)
    largeBitmap.recycle()
  }

  @Test
  fun `event repository deduplicates notifications and schedules 1d and 2h reminders`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.EventRepository(context, db = null, auth = null)
      val now = 1_800_000_000_000L
      val twoDaysAhead = now + 2 * 86_400_000L
      val event =
        com.example.model.ChurchEventItem(
          id = "evt_test_unique_${System.nanoTime()}",
          titulo = "Vigilia de Oración",
          descripcion = "Noche especial de adoración",
          fechaMillis = twoDaysAhead,
          horaTexto = "7:00 p. m.",
          lugar = "Lazos de amor",
        )

      val firstClaim = repo.claimUnnotifiedEvents(listOf(event))
      assertEquals(1, firstClaim.size)
      val secondClaim = repo.claimUnnotifiedEvents(listOf(event))
      assertTrue(secondClaim.isEmpty())

      val specs = com.example.notifications.EventNotificationManager.computeReminderSpecs(event, now)
      assertEquals(2, specs.size)
      assertEquals(
        com.example.notifications.EventNotificationManager.REMINDER_TYPE_ONE_DAY,
        specs[0].reminderType,
      )
      assertEquals(twoDaysAhead - 86_400_000L, specs[0].triggerAtMillis)
      assertEquals(
        com.example.notifications.EventNotificationManager.REMINDER_TYPE_TWO_HOURS,
        specs[1].reminderType,
      )
      assertEquals(twoDaysAhead - 7_200_000L, specs[1].triggerAtMillis)
    }
  }

  @Test
  fun `monthly calendar cells align weekday offset and days in month`() {
    val december2026Cells = com.example.ui.screens.buildMonthCalendarCells(year = 2026, monthZeroBased = 11)
    assertTrue(december2026Cells.size % 7 == 0)
    assertEquals(31, december2026Cells.filterNotNull().size)
    assertEquals(1, december2026Cells.filterNotNull().first())
    assertEquals(31, december2026Cells.filterNotNull().last())
  }

  @Test
  fun `bible repository defaults to RVR persists BLP parses HelloAO and rejects protest notices`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.bible.BibleRepository(context)
      assertEquals(com.example.bible.BibleTranslation.RVR, com.example.bible.BibleTranslation.DEFAULT)

      repo.saveSelectedTranslation(com.example.bible.BibleTranslation.BLP)
      assertEquals(com.example.bible.BibleTranslation.BLP, repo.getSavedTranslation())

      repo.saveSelectedTranslation(com.example.bible.BibleTranslation.RVR)
      assertEquals(com.example.bible.BibleTranslation.RVR, repo.getSavedTranslation())

      // Parseo válido de Free Use Bible API (helloao.org)
      val helloAoJson =
        """
        {
          "chapter": {
            "number": 23,
            "content": [
              {"type": "heading", "content": ["El buen pastor"]},
              {"type": "verse", "number": 1, "content": ["El Señor es mi pastor;", {"text": "nada me faltará."}]},
              {"type": "verse", "number": 2, "content": ["En verdes prados me hace descansar."]}
            ]
          }
        }
        """.trimIndent()
      val parsedHelloAo = repo.parseChapterJson(helloAoJson)
      assertEquals(2, parsedHelloAo.size)
      assertEquals("El Señor es mi pastor; nada me faltará.", parsedHelloAo[0].text)

      // Rechazo automático de cualquier respuesta con mensaje de protesta o derechos de autor
      val protestChapterJson =
        """
        [
          {"verse": 1, "text": "En el principio creó Dios los cielos y la tierra."},
          {"verse": 2, "text": "Biblica, Inc. me prohibió usar la traducción NIV en este sitio."}
        ]
        """.trimIndent()
      assertTrue(repo.parseChapterJson(protestChapterJson).isEmpty())

      val mixedSearchJson =
        """
        [
          {"book": 43, "chapter": 3, "verse": 16, "text": "Porque de tal manera amó Dios al mundo"},
          {"book": 43, "chapter": 3, "verse": 17, "text": "Biblica, Inc. me prohibió usar la traducción NVI"},
          {"book": 67, "chapter": 1, "verse": 1, "text": "Libro de Tobías apócrifo"},
          {"book": 17, "chapter": 11, "verse": 1, "text": "Adición apócrifa de Ester"},
          {"book": 27, "chapter": 13, "verse": 1, "text": "Adición apócrifa de Daniel"}
        ]
        """.trimIndent()
      val filtered = repo.parseSearchJson(mixedSearchJson)
      assertEquals(1, filtered.size)
      assertEquals(43, filtered.first().bookId)
      assertEquals("Juan", filtered.first().bookName)
    }
  }

  @Test
  fun `pastoral chat repository generates stable device chat_id persists name and deduplicates notifications`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.PastoralChatRepository(context, db = null, auth = null)

      val firstIdentity = repo.getOrCreateIdentity()
      assertTrue(firstIdentity.chatId.startsWith("chat_"))
      val secondIdentity = repo.getOrCreateIdentity()
      assertEquals(firstIdentity.chatId, secondIdentity.chatId)

      val renamed = repo.saveCongregantName("Carlos Hernández")
      assertEquals(firstIdentity.chatId, renamed.chatId)
      assertEquals("Carlos Hernández", renamed.congregantName)

      val msgId = "pastor_msg_${System.nanoTime()}"
      val pastorMsg =
        com.example.model.PastoralChatMessage(
          id = msgId,
          ownerUid = "uid_1",
          texto = "Con gusto oramos contigo hoy.",
          emisor = com.example.model.EMISOR_PASTOR,
          nombreEmisor = com.example.model.DEFAULT_PASTOR_NAME,
          timestampMillis = 1_800_000_000_000L,
        )
      val firstClaim = repo.claimUnnotifiedPastorMessages(listOf(pastorMsg))
      assertEquals(1, firstClaim.size)
      val secondClaim = repo.claimUnnotifiedPastorMessages(listOf(pastorMsg))
      assertTrue(secondClaim.isEmpty())
    }
  }

  @Test
  fun `discipulado repository preserves multiline teaching verses and deduplicates notifications`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.DiscipuladoRepository(context, db = null, auth = null)
      val now = 1_800_000_000_000L
      val study =
        com.example.model.DiscipuladoItem(
          id = "disc_test_${System.nanoTime()}",
          titulo = "Caminando en Unidad",
          pasaje = "Efesios 4:1-6",
          contenido = "Primer párrafo de enseñanza.\n\nSegundo párrafo con propósito.",
          preguntas = "1. ¿Cómo practicas la unidad esta semana?",
          fechaMillis = now,
          fecha = "10 de diciembre de 2026",
          resumen = "Estudio sobre el amor fraternal en la iglesia.",
          palabra = "Primer párrafo de enseñanza.\n\nSegundo párrafo con propósito.",
          versiculos =
            listOf(
              com.example.model.DiscipuladoVersiculo(
                cita = "Juan 13:34",
                texto = "Un mandamiento nuevo os doy: Que os améis unos a otros.",
              ),
              com.example.model.DiscipuladoVersiculo(
                cita = "Efesios 4:3",
                texto = "",
              ),
            ),
          authorId = "uid_admin",
          createdAtMillis = now,
        )

      val encoded = repo.encodeDiscipulados(listOf(study))
      val decoded = repo.decodeDiscipulados(encoded)
      assertEquals(1, decoded.size)
      assertEquals(study.titulo, decoded.first().titulo)
      assertEquals(study.pasaje, decoded.first().pasaje)
      assertEquals(study.contenido, decoded.first().effectiveContenido)
      assertEquals(study.preguntas, decoded.first().preguntas)
      assertEquals(study.fechaMillis, decoded.first().effectiveFechaMillis)
      assertEquals(study.palabra, decoded.first().palabra)
      assertEquals(2, decoded.first().versiculos.size)
      assertEquals("Juan 13:34", decoded.first().versiculos[0].cita)

      val firstClaim = repo.claimUnnotifiedDiscipulados(listOf(study), nowMillis = now)
      assertEquals(1, firstClaim.size)
      val secondClaim = repo.claimUnnotifiedDiscipulados(listOf(study), nowMillis = now)
      assertTrue(secondClaim.isEmpty())

      val shareText = com.example.model.buildDiscipuladoShareText(study)
      assertTrue(shareText.contains("Caminando en Unidad"))
      assertTrue(shareText.contains("Efesios 4:1-6"))
      assertTrue(shareText.contains("Juan 13:34"))
      assertTrue(shareText.contains("Primer párrafo de enseñanza."))
      assertTrue(shareText.contains("¿Cómo practicas la unidad esta semana?"))
    }
  }

  @Test
  fun `bottom navigation exposes 5 spaced tabs with Discipulado and moves Mision y Vision to Home overlay`() {
    val entries = com.example.model.AppDestination.entries
    assertEquals(
      listOf(
        com.example.model.AppDestination.INICIO,
        com.example.model.AppDestination.DISCIPULADO,
        com.example.model.AppDestination.SERVICIOS,
        com.example.model.AppDestination.BIBLIA,
        com.example.model.AppDestination.UBICACION,
      ),
      entries,
    )

    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = com.example.ui.ChurchViewModel(app)
    assertFalse(viewModel.uiState.value.isMisionVisionOpen)

    viewModel.openMisionVision()
    assertTrue(viewModel.uiState.value.isMisionVisionOpen)

    viewModel.closeMisionVision()
    assertFalse(viewModel.uiState.value.isMisionVisionOpen)

    viewModel.openDiscipulado("disc_123")
    assertEquals(com.example.model.AppDestination.DISCIPULADO, viewModel.uiState.value.currentDestination)
    assertEquals("disc_123", viewModel.uiState.value.focusedDiscipuladoId)

    viewModel.clearFocusedDiscipulado()
    assertNull(viewModel.uiState.value.focusedDiscipuladoId)
  }
}

