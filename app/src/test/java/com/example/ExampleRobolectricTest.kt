package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.model.MoodEmotion
import com.example.ui.MoodGenerationUiState
import com.example.ui.MoodWordViewModel
import com.example.ui.screens.ConcordanceScreen
import com.example.ui.theme.CasaDePazTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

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

      val noApkJson =
        """{"tag_name":"v1.2.0","assets":[{"name":"notes.txt","browser_download_url":"https://example.com/notes.txt"}]}"""
      val missingApkOutcome = com.example.model.GitHubReleaseParser.parseReleaseOutcome(noApkJson)
      assertTrue(missingApkOutcome is com.example.model.ParsedReleaseOutcome.MissingApkAsset)

      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.data.AppUpdateRepository(context)

      assertEquals("app-update.apk", repo.targetApkFile.name)
      assertEquals("updates", repo.targetApkFile.parentFile?.name)
      repo.markVersionAsInstalled("v1.0.21")
      assertEquals("v1.0.21", repo.getCurrentVersionLabel())

      val saveResult = repo.saveGithubRepoSlug("https://github.com/IglesiaMila/AppToluca.git")
      assertEquals("IglesiaMila/AppToluca", saveResult.getOrNull())
      assertEquals("IglesiaMila/AppToluca", repo.observeGithubRepoSlug().first())
      assertTrue(repo.saveGithubRepoSlug("invalido").isFailure)

      val dummyApk = repo.targetApkFile
      dummyApk.writeText("apk-bytes")
      val intent = repo.createInstallApkIntent(dummyApk)
      assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
      assertEquals("application/vnd.android.package-archive", intent.type)
      assertTrue(intent.data.toString().contains(".fileprovider/updates/app-update.apk"))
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
  fun `event image codec resizes to max 350px jpeg base64 under 120kb and decodes cleanly`() {
    val largeBitmap = android.graphics.Bitmap.createBitmap(1200, 900, android.graphics.Bitmap.Config.ARGB_8888)
    val base64 = com.example.model.EventImageCodec.compressBitmapToBase64(largeBitmap)
    assertTrue(base64.isNotBlank())
    assertTrue(base64.length <= com.example.model.EventImageCodec.MAX_BASE64_LENGTH)
    val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
    assertTrue(decodedBytes.size <= com.example.model.EventImageCodec.MAX_JPEG_BYTES)

    val decoded = com.example.model.EventImageCodec.decodeBase64ToBitmap(base64)
    assertTrue(decoded != null)
    assertEquals(com.example.model.EventImageCodec.MAX_DIMENSION_PX, decoded!!.width)
    assertTrue(decoded.height in 260..265)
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
          lugar = "Mila Toluca",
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
  fun `bible repository defaults to RVR and persists selected Spanish translation`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = com.example.bible.BibleRepository(context)
      assertEquals(com.example.bible.BibleTranslation.RVR, com.example.bible.BibleTranslation.DEFAULT)

      repo.saveSelectedTranslation(com.example.bible.BibleTranslation.BLP)
      assertEquals(com.example.bible.BibleTranslation.BLP, repo.getSavedTranslation())

      repo.saveSelectedTranslation(com.example.bible.BibleTranslation.RVR)
      assertEquals(com.example.bible.BibleTranslation.RVR, repo.getSavedTranslation())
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
  fun `church viewmodel opens and closes trivia and articles within inicio tab`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = com.example.ui.ChurchViewModel(app)

    assertEquals(com.example.model.AppDestination.INICIO, viewModel.uiState.value.currentDestination)
    assertNull(viewModel.uiState.value.activeTriviaCategory)
    assertNull(viewModel.uiState.value.activeArticleId)

    // Abrir categoría de trivia mantiene la pestaña INICIO activa (para conservar la barra inferior)
    viewModel.openTriviaCategory(com.example.model.TriviaCategory.ANTIGUO_TESTAMENTO)
    assertEquals(com.example.model.AppDestination.INICIO, viewModel.uiState.value.currentDestination)
    assertEquals(
      com.example.model.TriviaCategory.ANTIGUO_TESTAMENTO,
      viewModel.uiState.value.activeTriviaCategory,
    )
    assertNull(viewModel.uiState.value.activeArticleId)

    // Al volver a tocar INICIO estando ya en INICIO, regresa a la portada principal
    viewModel.selectDestination(com.example.model.AppDestination.INICIO)
    assertNull(viewModel.uiState.value.activeTriviaCategory)

    // Abrir artículo y luego cerrar artículo
    val firstArticle = com.example.model.ArticleCatalog.articles.first()
    viewModel.openArticle(firstArticle.id)
    assertEquals(com.example.model.AppDestination.INICIO, viewModel.uiState.value.currentDestination)
    assertEquals(firstArticle.id, viewModel.uiState.value.activeArticleId)
    assertNull(viewModel.uiState.value.activeTriviaCategory)

    viewModel.closeArticle()
    assertNull(viewModel.uiState.value.activeArticleId)
  }

  @Test
  fun `daily reflection store defaults to 8am, computes next trigger, and deduplicates same-day delivery`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val store = com.example.notifications.DailyReflectionNotificationStore(context)
      val initial = store.getPrefs()
      assertEquals(8, initial.hour)
      assertEquals(0, initial.minute)
      assertFalse(initial.enabled)

      val tz = java.util.TimeZone.getTimeZone("America/Mexico_City")
      val morningCal =
        java.util.Calendar.getInstance(tz).apply {
          set(2026, java.util.Calendar.DECEMBER, 30, 7, 15, 0)
          set(java.util.Calendar.MILLISECOND, 0)
        }
      val todayKey =
        com.example.notifications.DailyReflectionNotificationStore.localDateKey(
          morningCal.timeInMillis,
          tz,
        )
      assertEquals("2026-12-30", todayKey)

      // Antes de las 8:00 a. m. programa para hoy a las 8:00 a. m.
      val triggerBeforeEight =
        com.example.notifications.DailyReflectionNotificationStore.computeNextTriggerAtMillis(
          hour = 8,
          minute = 0,
          nowMillis = morningCal.timeInMillis,
          lastNotifiedDateKey = "",
          timeZone = tz,
        )
      val triggerCal1 =
        java.util.Calendar.getInstance(tz).apply { timeInMillis = triggerBeforeEight }
      assertEquals(30, triggerCal1.get(java.util.Calendar.DAY_OF_MONTH))
      assertEquals(8, triggerCal1.get(java.util.Calendar.HOUR_OF_DAY))
      assertEquals(0, triggerCal1.get(java.util.Calendar.MINUTE))

      // Si ya se notificó hoy, programa para mañana a las 8:00 a. m.
      val triggerAlreadyNotified =
        com.example.notifications.DailyReflectionNotificationStore.computeNextTriggerAtMillis(
          hour = 8,
          minute = 0,
          nowMillis = morningCal.timeInMillis,
          lastNotifiedDateKey = todayKey,
          timeZone = tz,
        )
      val triggerCal2 =
        java.util.Calendar.getInstance(tz).apply { timeInMillis = triggerAlreadyNotified }
      assertEquals(31, triggerCal2.get(java.util.Calendar.DAY_OF_MONTH))

      // Después de la hora configurada programa para mañana
      val afternoonCal =
        java.util.Calendar.getInstance(tz).apply {
          set(2026, java.util.Calendar.DECEMBER, 30, 9, 30, 0)
          set(java.util.Calendar.MILLISECOND, 0)
        }
      val triggerAfterEight =
        com.example.notifications.DailyReflectionNotificationStore.computeNextTriggerAtMillis(
          hour = 8,
          minute = 0,
          nowMillis = afternoonCal.timeInMillis,
          lastNotifiedDateKey = "",
          timeZone = tz,
        )
      val triggerCal3 =
        java.util.Calendar.getInstance(tz).apply { timeInMillis = triggerAfterEight }
      assertEquals(31, triggerCal3.get(java.util.Calendar.DAY_OF_MONTH))

      // Persistencia en DataStore
      val updatedEnabled = store.setEnabled(true)
      assertTrue(updatedEnabled.enabled)
      val updatedTime = store.setTime(6, 45)
      assertEquals(6, updatedTime.hour)
      assertEquals(45, updatedTime.minute)
      assertEquals(
        "6:45 a. m.",
        com.example.notifications.DailyReflectionNotificationStore.formatTime12Hour(6, 45),
      )

      store.markNotifiedToday(todayKey)
      assertFalse(
        com.example.notifications.DailyReflectionNotificationStore.isDueTodayAndUnnotified(
          store.getPrefs(),
          afternoonCal.timeInMillis,
          tz,
        ),
      )
    }
  }

  @Test
  fun `daily reflection notification intent opens full screen and dismisses fallback banner`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = com.example.ui.ChurchViewModel(app)

    viewModel.handleNotificationIntent(
      openEvents = false,
      eventId = null,
      openPastoralChat = false,
      openDailyReflection = true,
    )

    assertTrue(viewModel.uiState.value.isReflexionDelDiaOpen)
    assertFalse(viewModel.uiState.value.shouldShowDailyReflectionBanner)

    viewModel.closeReflexionDelDia()
    assertFalse(viewModel.uiState.value.isReflexionDelDiaOpen)
    assertFalse(viewModel.uiState.value.shouldShowDailyReflectionBanner)
  }

  @Test
  fun `concordance screen opens searches selects word shows alphabetical verses and changes word without crashing`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val churchViewModel = com.example.ui.ChurchViewModel(app)
    val concordanceViewModel = com.example.bible.ConcordanceViewModel(app)
    val mainLooperShadow = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
    concordanceViewModel.ensureIndexLoaded()

    // Drenar el Main Looper mientras termina la indexación en segundo plano
    val indexDeadline = System.currentTimeMillis() + 5000L
    while (concordanceViewModel.uiState.value.isLoadingIndex && System.currentTimeMillis() < indexDeadline) {
      Thread.sleep(30L)
      mainLooperShadow.idle()
    }
    mainLooperShadow.idle()

    assertFalse(concordanceViewModel.uiState.value.isLoadingIndex)
    assertTrue(concordanceViewModel.uiState.value.matchingTerms.isNotEmpty())

    churchViewModel.openConcordancia()
    assertTrue(churchViewModel.uiState.value.isConcordanciaOpen)

    concordanceViewModel.updateSearchQuery(" cora zón ")
    assertEquals("corazón", concordanceViewModel.uiState.value.searchQuery)

    mainLooperShadow.idleFor(java.time.Duration.ofMillis(250L))
    Thread.sleep(40L)
    mainLooperShadow.idle()
    val corazonTerm =
      concordanceViewModel.uiState.value.matchingTerms.firstOrNull {
        it.normalizedTerm == "corazon"
      }
    assertTrue(corazonTerm != null)

    concordanceViewModel.selectTerm(corazonTerm!!)
    val selectDeadline = System.currentTimeMillis() + 3000L
    while (concordanceViewModel.uiState.value.selectedTerm == null && System.currentTimeMillis() < selectDeadline) {
      Thread.sleep(30L)
      mainLooperShadow.idle()
    }
    mainLooperShadow.idle()
    assertEquals("corazon", concordanceViewModel.uiState.value.selectedTerm?.normalizedTerm)
    assertEquals("Corazón", concordanceViewModel.uiState.value.selectedDefinition?.wordDisplay)
    assertTrue(
      concordanceViewModel.uiState.value.selectedDefinition?.originalRootLine?.contains("kardía") == true
    )
    assertTrue(concordanceViewModel.uiState.value.verses.isNotEmpty())

    concordanceViewModel.clearSelectedTerm()
    assertNull(concordanceViewModel.uiState.value.selectedTerm)
    assertNull(concordanceViewModel.uiState.value.selectedDefinition)

    churchViewModel.closeConcordancia()
    assertFalse(churchViewModel.uiState.value.isConcordanciaOpen)
  }

  @Test
  fun `concordance compose screen renders terms error retry and selected verses safely`() {
    var retried = false
    var ensureCalled = false
    var selectedWord: com.example.bible.ConcordanceTermItem? = null
    val sampleTerm =
      com.example.bible.ConcordanceTermItem(
        normalizedTerm = "paz",
        displayTerm = "Paz",
        count = 2,
      )
    val sampleVerses =
      listOf(
        com.example.bible.ConcordanceVerseEntry(
          bookId = 43,
          bookName = "Juan",
          chapter = 14,
          verse = 27,
          text = "La paz os dejo, mi paz os doy.",
        ),
        com.example.bible.ConcordanceVerseEntry(
          bookId = 50,
          bookName = "Filipenses",
          chapter = 4,
          verse = 7,
          text = "Y la paz de Dios guardará vuestros corazones.",
        ),
      )

    var uiState by
      androidx.compose.runtime.mutableStateOf(
        com.example.bible.ConcordanceUiState(
          isLoadingIndex = false,
          totalIndexedVerses = 2,
          matchingTerms = listOf(sampleTerm),
        )
      )

    composeTestRule.setContent {
      CasaDePazTheme {
        ConcordanceScreen(
          state = uiState,
          onEnsureLoaded = { ensureCalled = true },
          onRetryIndex = { retried = true },
          onQueryChange = {},
          onSubmitSearch = {},
          onClearSearch = {},
          onSelectTerm = { term ->
            selectedWord = term
            uiState =
              uiState.copy(
                selectedTerm = term,
                selectedDefinition =
                  com.example.bible.ConcordanceDictionary.resolve(term, sampleVerses),
                activeHighlightTokens = listOf(term.normalizedTerm),
                verses = sampleVerses,
              )
          },
          onClearSelectedTerm = {
            uiState =
              uiState.copy(
                selectedTerm = null,
                selectedDefinition = null,
                verses = emptyList(),
              )
          },
          onLoadMoreVerses = {},
          onOpenVerseInBible = { _, _, _ -> },
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    assertTrue(ensureCalled)
    composeTestRule.onNodeWithTag("concordancia_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("concordancia_share_whatsapp_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("concordancia_term_paz").assertIsDisplayed().performClick()

    composeTestRule.waitForIdle()
    assertEquals("paz", selectedWord?.normalizedTerm)
    composeTestRule.onNodeWithTag("concordancia_selected_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_pill").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_title").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_description").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_definition_root").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_list").performScrollToNode(hasTestTag("concordancia_share_whatsapp_button"))
    composeTestRule.onNodeWithTag("concordancia_share_whatsapp_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("concordancia_list").performScrollToNode(hasTestTag("concordancia_verse_43_14_27"))
    composeTestRule.onNodeWithTag("concordancia_verse_43_14_27").assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_list").performScrollToNode(hasTestTag("concordancia_change_word_button"))
    composeTestRule.onNodeWithTag("concordancia_change_word_button").performClick()

    composeTestRule.waitForIdle()
    assertNull(uiState.selectedTerm)
    composeTestRule.onNodeWithTag("concordancia_definition_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("concordancia_share_whatsapp_button").assertDoesNotExist()

    uiState = uiState.copy(errorMessage = "Error temporal de índice")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("concordancia_error_state").assertIsDisplayed()
    composeTestRule.onNodeWithTag("concordancia_retry_button").performClick()
    assertTrue(retried)
  }
}

