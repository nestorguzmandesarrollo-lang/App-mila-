package com.example.model

import java.util.Locale
import org.json.JSONObject

data class AppReleaseInfo(
  val tagName: String,
  val releaseName: String,
  val releaseNotes: String,
  val apkDownloadUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
  val publishedAt: String,
) {
  val formattedSizeMb: String
    get() =
      if (apkSizeBytes <= 0L) ""
      else String.format(Locale.US, "%.1f MB", apkSizeBytes / (1024.0 * 1024.0))
}

sealed interface AppUpdateDialogState {
  data object Hidden : AppUpdateDialogState

  data class UpdateAvailable(
    val release: AppReleaseInfo,
    val currentVersionLabel: String,
  ) : AppUpdateDialogState

  data class Downloading(
    val release: AppReleaseInfo,
    val progress: Float,
    val percent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : AppUpdateDialogState

  data class NeedsInstallPermission(
    val release: AppReleaseInfo,
  ) : AppUpdateDialogState

  data class ReadyToInstall(
    val release: AppReleaseInfo,
  ) : AppUpdateDialogState

  data class Error(
    val release: AppReleaseInfo?,
    val message: String,
  ) : AppUpdateDialogState
}

object GitHubReleaseParser {
  fun parseLatestRelease(jsonBody: String): AppReleaseInfo? =
    runCatching {
      val root = JSONObject(jsonBody)
      val tagName = root.optString("tag_name", "").trim()
      if (tagName.isEmpty()) return null

      val assets = root.optJSONArray("assets") ?: return null
      var apkUrl = ""
      var apkName = ""
      var apkSize = 0L

      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name", "").trim()
        val downloadUrl = asset.optString("browser_download_url", "").trim()
        if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
          apkUrl = downloadUrl
          apkName = name
          apkSize = asset.optLong("size", 0L)
          break
        }
      }

      if (apkUrl.isEmpty()) return null

      AppReleaseInfo(
        tagName = tagName,
        releaseName = root.optCleanString("name").ifBlank { tagName },
        releaseNotes = root.optCleanString("body"),
        apkDownloadUrl = apkUrl,
        apkFileName = apkName,
        apkSizeBytes = apkSize,
        publishedAt = root.optCleanString("published_at"),
      )
    }.getOrNull()

  private fun JSONObject.optCleanString(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }

  fun parseVersionSegments(rawTagOrVersion: String): List<Int> {
    val cleaned = rawTagOrVersion.trim().removePrefix("v").removePrefix("V")
    if (cleaned.isEmpty()) return emptyList()
    return cleaned
      .split('.', '-', '_')
      .mapNotNull { token ->
        val digits = token.takeWhile { it.isDigit() }
        digits.toIntOrNull()
      }
  }

  fun isRemoteVersionNewer(remoteTag: String, currentTagOrVersion: String): Boolean {
    val remote = parseVersionSegments(remoteTag)
    val current = parseVersionSegments(currentTagOrVersion)
    if (remote.isEmpty()) return false
    if (current.isEmpty()) return true

    val maxLen = maxOf(remote.size, current.size)
    for (i in 0 until maxLen) {
      val r = remote.getOrElse(i) { 0 }
      val c = current.getOrElse(i) { 0 }
      if (r > c) return true
      if (r < c) return false
    }
    return false
  }
}
