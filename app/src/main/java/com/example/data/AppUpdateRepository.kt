package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.AppReleaseInfo
import com.example.model.GitHubReleaseParser
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

private val Context.updateDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "app_update_store")

sealed interface UpdateCheckResult {
  data class UpdateAvailable(
    val release: AppReleaseInfo,
    val currentVersionLabel: String,
  ) : UpdateCheckResult

  data class UpToDate(
    val currentVersionLabel: String,
    val latestTag: String,
  ) : UpdateCheckResult

  data class Error(val message: String) : UpdateCheckResult
}

class AppUpdateRepository(
  context: Context,
) {
  private val appContext = context.applicationContext

  private val keyInstalledTag = stringPreferencesKey("installed_release_tag")
  private val keySkippedTag = stringPreferencesKey("skipped_release_tag")
  private val keyPendingTag = stringPreferencesKey("pending_install_tag")
  private val keyPendingBaselineTime = longPreferencesKey("pending_baseline_update_time")

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()
  }

  val targetApkFile: File
    get() = File(appContext.cacheDir, APK_FILE_NAME)

  fun observeCurrentVersionLabel(): Flow<String> =
    appContext.updateDataStore.data.map { prefs ->
      prefs[keyInstalledTag]?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
    }

  suspend fun reconcilePendingInstallIfUpdated() {
    val prefs = appContext.updateDataStore.data.first()
    val pendingTag = prefs[keyPendingTag].orEmpty()
    val baselineTime = prefs[keyPendingBaselineTime] ?: 0L
    if (pendingTag.isNotBlank() && baselineTime > 0L) {
      val currentUpdateTime = currentPackageLastUpdateTime()
      if (currentUpdateTime > baselineTime) {
        appContext.updateDataStore.edit { editable ->
          editable[keyInstalledTag] = pendingTag
          editable.remove(keyPendingTag)
          editable.remove(keyPendingBaselineTime)
          editable.remove(keySkippedTag)
        }
        runCatching {
          val cached = targetApkFile
          if (cached.exists()) cached.delete()
        }
      }
    }
  }

  suspend fun getCurrentVersionLabel(): String {
    reconcilePendingInstallIfUpdated()
    val prefs = appContext.updateDataStore.data.first()
    return prefs[keyInstalledTag]?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
  }

  suspend fun markVersionAsInstalled(tagName: String) {
    appContext.updateDataStore.edit { prefs ->
      prefs[keyInstalledTag] = tagName.trim()
      prefs.remove(keyPendingTag)
      prefs.remove(keyPendingBaselineTime)
      prefs.remove(keySkippedTag)
    }
  }

  suspend fun markVersionSkipped(tagName: String) {
    appContext.updateDataStore.edit { prefs ->
      prefs[keySkippedTag] = tagName.trim()
    }
  }

  suspend fun recordPendingInstallation(tagName: String) {
    val baseline = currentPackageLastUpdateTime()
    appContext.updateDataStore.edit { prefs ->
      prefs[keyPendingTag] = tagName.trim()
      prefs[keyPendingBaselineTime] = baseline
    }
  }

  suspend fun checkForUpdate(ignoreSkipped: Boolean): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      try {
        reconcilePendingInstallIfUpdated()
        val prefs = appContext.updateDataStore.data.first()
        val currentVersion =
          prefs[keyInstalledTag]?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        val skippedTag = prefs[keySkippedTag].orEmpty()

        val release =
          fetchLatestReleaseFromApi()
            ?: return@withContext UpdateCheckResult.Error(
              "No hay lanzamientos con APK publicados en GitHub Releases."
            )

        if (!ignoreSkipped && skippedTag.equals(release.tagName, ignoreCase = true)) {
          return@withContext UpdateCheckResult.UpToDate(
            currentVersionLabel = currentVersion,
            latestTag = release.tagName,
          )
        }

        if (GitHubReleaseParser.isRemoteVersionNewer(release.tagName, currentVersion)) {
          UpdateCheckResult.UpdateAvailable(
            release = release,
            currentVersionLabel = currentVersion,
          )
        } else {
          UpdateCheckResult.UpToDate(
            currentVersionLabel = currentVersion,
            latestTag = release.tagName,
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        UpdateCheckResult.Error(
          e.localizedMessage ?: "No se pudo verificar si hay actualizaciones."
        )
      }
    }

  private fun fetchLatestReleaseFromApi(): AppReleaseInfo? {
    val latestReq =
      Request.Builder()
        .url(LATEST_RELEASE_URL)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", USER_AGENT)
        .build()

    httpClient.newCall(latestReq).execute().use { response ->
      if (response.isSuccessful) {
        val body = response.body?.string().orEmpty()
        GitHubReleaseParser.parseLatestRelease(body)?.let { return it }
      }
    }

    // Respaldo por si el release más reciente está marcado como prerelease
    val listReq =
      Request.Builder()
        .url(RELEASES_LIST_URL)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", USER_AGENT)
        .build()

    httpClient.newCall(listReq).execute().use { response ->
      if (!response.isSuccessful) return null
      val body = response.body?.string().orEmpty()
      val arr = runCatching { JSONArray(body) }.getOrNull() ?: return null
      for (i in 0 until arr.length()) {
        val itemJson = arr.optJSONObject(i)?.toString() ?: continue
        val parsed = GitHubReleaseParser.parseLatestRelease(itemJson)
        if (parsed != null) return parsed
      }
    }
    return null
  }

  suspend fun downloadApk(
    release: AppReleaseInfo,
    onProgress: (progress: Float, percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      val partFile = File(appContext.cacheDir, "$APK_FILE_NAME.part")
      val finalFile = targetApkFile
      try {
        if (partFile.exists()) partFile.delete()
        if (finalFile.exists()) finalFile.delete()

        val request =
          Request.Builder()
            .url(release.apkDownloadUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("Error HTTP ${response.code} al descargar el APK.")
          }
          val body = response.body ?: error("El archivo APK recibido está vacío.")
          val totalBytes =
            body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes.coerceAtLeast(0L)

          var downloaded = 0L
          var lastReportedPercent = -1

          body.byteStream().use { input ->
            FileOutputStream(partFile).use { output ->
              val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
              while (true) {
                ensureActive()
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read

                val progress =
                  if (totalBytes > 0L) {
                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                  } else {
                    0f
                  }
                val percent = (progress * 100f).toInt().coerceIn(0, 100)
                if (percent != lastReportedPercent || downloaded == totalBytes) {
                  lastReportedPercent = percent
                  onProgress(progress, percent, downloaded, totalBytes)
                }
              }
              output.flush()
            }
          }
        }

        if (!partFile.exists() || partFile.length() <= 0L) {
          error("La descarga del APK no se completó correctamente.")
        }
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
          partFile.copyTo(finalFile, overwrite = true)
          partFile.delete()
        }

        onProgress(1f, 100, finalFile.length(), finalFile.length())
        Result.success(finalFile)
      } catch (e: CancellationException) {
        runCatching { if (partFile.exists()) partFile.delete() }
        throw e
      } catch (e: Exception) {
        runCatching { if (partFile.exists()) partFile.delete() }
        Result.failure(e)
      }
    }

  fun canRequestPackageInstalls(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun createManageUnknownAppSourcesIntent(): Intent =
    Intent(
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      Uri.parse("package:${appContext.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

  fun createInstallApkIntent(apkFile: File): Intent {
    val contentUri =
      FileProvider.getUriForFile(
        appContext,
        "${appContext.packageName}.fileprovider",
        apkFile,
      )
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  private fun currentPackageLastUpdateTime(): Long =
    runCatching {
      val info =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          appContext.packageManager.getPackageInfo(
            appContext.packageName,
            PackageManager.PackageInfoFlags.of(0),
          )
        } else {
          @Suppress("DEPRECATION")
          appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }
      info.lastUpdateTime
    }.getOrDefault(0L)

  companion object {
    const val REPO_OWNER = "nestorguzmandesarrollo-lang"
    const val REPO_NAME = "App-mila-"
    const val LATEST_RELEASE_URL =
      "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_LIST_URL =
      "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"
    const val APK_FILE_NAME = "mila_update.apk"
    private const val USER_AGENT = "MilaToluca-AndroidUpdater"
  }
}
