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
    assertEquals("Mila Toluca", appName)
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
  fun `openstreetmap location resolver builds valid interactive embed url`() {
    val defaultCoords =
      com.example.ui.screens.resolveCoordinatesForLocation(
        "Calle Independencia 76, San Lorenzo Tepaltitlan, Toluca, Estado de Mexico"
      )
    assertEquals(19.316865, defaultCoords.latitude, 0.0001)
    assertEquals(-99.626047, defaultCoords.longitude, 0.0001)

    val osmUrl = com.example.ui.screens.buildOpenStreetMapEmbedUrl(defaultCoords)
    assertTrue(osmUrl.startsWith("https://www.openstreetmap.org/export/embed.html?"))
    assertTrue(osmUrl.contains("layer=mapnik"))
    assertTrue(osmUrl.contains("marker=19.316865,-99.626047"))

    val customCoords =
      com.example.ui.screens.resolveCoordinatesForLocation("https://maps.google.com/?q=19.290100,-99.655200")
    assertEquals(19.290100, customCoords.latitude, 0.0001)
    assertEquals(-99.655200, customCoords.longitude, 0.0001)
  }
}
