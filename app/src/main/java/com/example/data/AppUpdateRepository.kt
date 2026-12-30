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
import com.example.model.ParsedReleaseOutcome
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.UnknownHostException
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
    val repoSlug: String,
  ) : UpdateCheckResult

  data class UpToDate(
    val currentVersionLabel: String,
    val latestTag: String,
    val repoSlug: String,
  ) : UpdateCheckResult

  data class RepoNotFound(val repoSlug: String) : UpdateCheckResult

  data class NoReleasesPublished(val repoSlug: String) : UpdateCheckResult

  data class NoApkAsset(
    val repoSlug: String,
    val tagName: String,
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
  private val keyGithubRepoSlug = stringPreferencesKey("github_repo_slug")

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .build()
  }

  val updatesCacheDir: File
    get() = File(appContext.cacheDir, UPDATES_SUBDIR).apply { if (!exists()) mkdirs() }

  val targetApkFile: File
    get() = File(updatesCacheDir, APK_FILE_NAME)

  fun observeGithubRepoSlug(): Flow<String> =
    appContext.updateDataStore.data.map { prefs ->
      prefs[keyGithubRepoSlug]?.let(GitHubReleaseParser::normalizeRepoSlug) ?: DEFAULT_REPO_SLUG
    }

  suspend fun getSavedGithubRepoSlug(): String {
    val stored = appContext.updateDataStore.data.first()[keyGithubRepoSlug]
    return stored?.let(GitHubReleaseParser::normalizeRepoSlug) ?: DEFAULT_REPO_SLUG
  }

  suspend fun saveGithubRepoSlug(rawInput: String): Result<String> {
    val normalized =
      GitHubReleaseParser.normalizeRepoSlug(rawInput)
        ?: return Result.failure(
          IllegalArgumentException(
            "Formato inválido. Usa usuario/repositorio o pega la URL de GitHub."
          )
        )

    appContext.updateDataStore.edit { prefs ->
      val previous = prefs[keyGithubRepoSlug]
      prefs[keyGithubRepoSlug] = normalized
      if (!previous.equals(normalized, ignoreCase = true)) {
        prefs.remove(keySkippedTag)
        prefs.remove(keyPendingTag)
        prefs.remove(keyPendingBaselineTime)
        prefs.remove(keyInstalledTag)
      }
    }
    return Result.success(normalized)
  }

  fun observeCurrentVersionLabel(): Flow<String> =
    appContext.updateDataStore.data.map { prefs ->
      resolveEffectiveInstalledVersion(prefs[keyInstalledTag])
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
    return resolveEffectiveInstalledVersion(prefs[keyInstalledTag])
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

  suspend fun checkForUpdate(
    ignoreSkipped: Boolean,
    repoInputOverride: String? = null,
  ): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      try {
        reconcilePendingInstallIfUpdated()
        val prefs = appContext.updateDataStore.data.first()
        val currentVersion = resolveEffectiveInstalledVersion(prefs[keyInstalledTag])
        val skippedTag = prefs[keySkippedTag].orEmpty()

        val repoSlug =
          if (repoInputOverride != null) {
            GitHubReleaseParser.normalizeRepoSlug(repoInputOverride)
              ?: return@withContext UpdateCheckResult.Error(
                "Formato inválido. Usa usuario/repositorio o pega la URL de GitHub."
              )
          } else {
            prefs[keyGithubRepoSlug]?.let(GitHubReleaseParser::normalizeRepoSlug)
              ?: DEFAULT_REPO_SLUG
          }

        when (val apiFetch = fetchLatestReleaseFromApi(repoSlug)) {
          is ApiFetchOutcome.FoundRelease -> {
            val release = apiFetch.release
            if (!ignoreSkipped && skippedTag.equals(release.tagName, ignoreCase = true)) {
              return@withContext UpdateCheckResult.UpToDate(
                currentVersionLabel = currentVersion,
                latestTag = release.tagName,
                repoSlug = repoSlug,
              )
            }

            if (GitHubReleaseParser.isRemoteVersionNewer(release.tagName, currentVersion)) {
              UpdateCheckResult.UpdateAvailable(
                release = release,
                currentVersionLabel = currentVersion,
                repoSlug = repoSlug,
              )
            } else {
              UpdateCheckResult.UpToDate(
                currentVersionLabel = currentVersion,
                latestTag = release.tagName,
                repoSlug = repoSlug,
              )
            }
          }

          is ApiFetchOutcome.RepoNotFound -> UpdateCheckResult.RepoNotFound(repoSlug)
          is ApiFetchOutcome.NoReleases -> UpdateCheckResult.NoReleasesPublished(repoSlug)
          is ApiFetchOutcome.MissingApk -> UpdateCheckResult.NoApkAsset(repoSlug, apiFetch.tagName)
          is ApiFetchOutcome.HttpError -> UpdateCheckResult.Error(apiFetch.message)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: UnknownHostException) {
        UpdateCheckResult.Error("Sin conexión a internet. Verifica tu red e intenta de nuevo.")
      } catch (e: IOException) {
        UpdateCheckResult.Error(
          "Error de conexión al consultar GitHub: ${e.localizedMessage ?: "revisa tu internet"}."
        )
      } catch (e: Exception) {
        UpdateCheckResult.Error(
          e.localizedMessage ?: "No se pudo verificar si hay actualizaciones."
        )
      }
    }

  private sealed interface ApiFetchOutcome {
    data class FoundRelease(val release: AppReleaseInfo) : ApiFetchOutcome
    data object RepoNotFound : ApiFetchOutcome
    data object NoReleases : ApiFetchOutcome
    data class MissingApk(val tagName: String) : ApiFetchOutcome
    data class HttpError(val message: String) : ApiFetchOutcome
  }

  private fun fetchLatestReleaseFromApi(repoSlug: String): ApiFetchOutcome {
    val latestUrl = latestReleaseUrlFor(repoSlug)
    val latestReq =
      Request.Builder()
        .url(latestUrl)
        .header("Accept", ACCEPT_HEADER)
        .header("User-Agent", USER_AGENT)
        .build()

    httpClient.newCall(latestReq).execute().use { response ->
      when (response.code) {
        in 200..299 -> {
          val body = response.body?.string().orEmpty()
          return when (val outcome = GitHubReleaseParser.parseReleaseOutcome(body)) {
            is ParsedReleaseOutcome.Ready -> ApiFetchOutcome.FoundRelease(outcome.release)
            is ParsedReleaseOutcome.MissingApkAsset -> ApiFetchOutcome.MissingApk(outcome.tagName)
            ParsedReleaseOutcome.InvalidOrEmpty -> ApiFetchOutcome.NoReleases
          }
        }
        404 -> Unit // Verificar abajo si no existe el repositorio o si aún no tiene Releases
        403, 429 ->
          return ApiFetchOutcome.HttpError(
            "Límite temporal de consultas a la API de GitHub alcanzado (HTTP ${response.code}). Intenta más tarde."
          )
        else ->
          return ApiFetchOutcome.HttpError(
            "Error HTTP ${response.code} al consultar GitHub Releases."
          )
      }
    }

    // Confirmar si el repositorio existe públicamente
    val repoCheckReq =
      Request.Builder()
        .url(repoMetadataUrlFor(repoSlug))
        .header("Accept", ACCEPT_HEADER)
        .header("User-Agent", USER_AGENT)
        .build()

    httpClient.newCall(repoCheckReq).execute().use { repoResp ->
      when (repoResp.code) {
        404 -> return ApiFetchOutcome.RepoNotFound
        403, 429 ->
          return ApiFetchOutcome.HttpError(
            "Límite temporal de consultas a la API de GitHub alcanzado (HTTP ${repoResp.code})."
          )
        !in 200..299 ->
          return ApiFetchOutcome.HttpError(
            "Error HTTP ${repoResp.code} al verificar el repositorio en GitHub."
          )
      }
    }

    // Respaldo por si el único release publicado está marcado como prerelease
    val listReq =
      Request.Builder()
        .url(releasesListUrlFor(repoSlug))
        .header("Accept", ACCEPT_HEADER)
        .header("User-Agent", USER_AGENT)
        .build()

    httpClient.newCall(listReq).execute().use { response ->
      if (!response.isSuccessful) {
        return ApiFetchOutcome.NoReleases
      }
      val body = response.body?.string().orEmpty()
      val arr = runCatching { JSONArray(body) }.getOrNull() ?: return ApiFetchOutcome.NoReleases
      if (arr.length() == 0) return ApiFetchOutcome.NoReleases

      var missingApkTag: String? = null
      for (i in 0 until arr.length()) {
        val itemJson = arr.optJSONObject(i)?.toString() ?: continue
        when (val outcome = GitHubReleaseParser.parseReleaseOutcome(itemJson)) {
          is ParsedReleaseOutcome.Ready -> return ApiFetchOutcome.FoundRelease(outcome.release)
          is ParsedReleaseOutcome.MissingApkAsset -> {
            if (missingApkTag == null) missingApkTag = outcome.tagName
          }
          ParsedReleaseOutcome.InvalidOrEmpty -> Unit
        }
      }
      return if (missingApkTag != null) {
        ApiFetchOutcome.MissingApk(missingApkTag)
      } else {
        ApiFetchOutcome.NoReleases
      }
    }
  }

  private fun resolveEffectiveInstalledVersion(storedInstalledTag: String?): String {
    val buildVersion = BuildConfig.VERSION_NAME.trim().ifBlank { "1.0" }
    val stored = storedInstalledTag?.trim().orEmpty()
    if (stored.isBlank()) return buildVersion
    return if (GitHubReleaseParser.isRemoteVersionNewer(stored, buildVersion)) {
      stored
    } else {
      buildVersion
    }
  }

  suspend fun downloadApk(
    release: AppReleaseInfo,
    onProgress: (progress: Float, percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      val dir = updatesCacheDir
      val partFile = File(dir, "$APK_FILE_NAME.part")
      val finalFile = File(dir, APK_FILE_NAME)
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
    const val DEFAULT_REPO_SLUG = "$REPO_OWNER/$REPO_NAME"
    const val UPDATES_SUBDIR = "updates"
    const val APK_FILE_NAME = "app-update.apk"
    private const val ACCEPT_HEADER = "application/vnd.github+json"
    private const val USER_AGENT = "MilaToluca-AndroidUpdater"

    fun latestReleaseUrlFor(repoSlug: String): String =
      "https://api.github.com/repos/$repoSlug/releases/latest"

    fun repoMetadataUrlFor(repoSlug: String): String =
      "https://api.github.com/repos/$repoSlug"

    fun releasesListUrlFor(repoSlug: String): String =
      "https://api.github.com/repos/$repoSlug/releases?per_page=1"
  }
}
