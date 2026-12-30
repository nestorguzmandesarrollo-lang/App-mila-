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
  val cleanVersion: String
    get() = GitHubReleaseParser.cleanTagPrefix(tagName)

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

sealed interface ManualUpdateStatus {
  data object Idle : ManualUpdateStatus

  data class Checking(val repoSlug: String) : ManualUpdateStatus

  data class UpToDate(
    val repoSlug: String,
    val currentVersion: String,
    val latestVersion: String,
  ) : ManualUpdateStatus

  data class UpdateAvailable(
    val repoSlug: String,
    val currentVersion: String,
    val release: AppReleaseInfo,
  ) : ManualUpdateStatus

  data class RepoNotFound(val repoSlug: String) : ManualUpdateStatus

  data class NoReleasesPublished(val repoSlug: String) : ManualUpdateStatus

  data class NoApkAsset(
    val repoSlug: String,
    val tagName: String,
  ) : ManualUpdateStatus

  data class Error(val message: String) : ManualUpdateStatus
}

sealed interface ParsedReleaseOutcome {
  data class Ready(val release: AppReleaseInfo) : ParsedReleaseOutcome
  data class MissingApkAsset(val tagName: String) : ParsedReleaseOutcome
  data object InvalidOrEmpty : ParsedReleaseOutcome
}

object GitHubReleaseParser {
  private val VALID_SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]+$")

  fun cleanTagPrefix(rawTagOrVersion: String): String =
    rawTagOrVersion.trim().removePrefix("v").removePrefix("V").trim()

  /**
   * Normaliza tanto formato corto ("usuario/repositorio") como URLs completas
   * ("https://github.com/usuario/repositorio", con o sin ".git", "/releases", etc.)
   * devolviendo estrictamente "usuario/repositorio" o null si el formato es inválido.
   */
  fun normalizeRepoSlug(rawInput: String): String? {
    var candidate = rawInput.trim()
    if (candidate.isEmpty()) return null

    candidate = candidate.substringBefore('?').substringBefore('#').trim()

    val lower = candidate.lowercase(Locale.ROOT)
    candidate =
      when {
        lower.startsWith("https://") -> candidate.substring(8)
        lower.startsWith("http://") -> candidate.substring(7)
        else -> candidate
      }

    val noSchemeLower = candidate.lowercase(Locale.ROOT)
    candidate =
      when {
        noSchemeLower.startsWith("www.github.com/") -> candidate.substring("www.github.com/".length)
        noSchemeLower.startsWith("github.com/") -> candidate.substring("github.com/".length)
        noSchemeLower.startsWith("api.github.com/repos/") ->
          candidate.substring("api.github.com/repos/".length)
        else -> candidate
      }

    val parts =
      candidate
        .trim('/')
        .split('/')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    if (parts.size < 2) return null

    val owner = parts[0]
    val repo = parts[1].removeSuffix(".git").removeSuffix(".GIT").trim()

    if (owner.isEmpty() || repo.isEmpty()) return null
    if (owner == "." || owner == ".." || repo == "." || repo == "..") return null
    if (!VALID_SEGMENT_REGEX.matches(owner) || !VALID_SEGMENT_REGEX.matches(repo)) return null

    return "$owner/$repo"
  }

  fun parseReleaseOutcome(jsonBody: String): ParsedReleaseOutcome =
    runCatching {
      val root = JSONObject(jsonBody)
      val tagName = root.optString("tag_name", "").trim()
      if (tagName.isEmpty()) return@runCatching ParsedReleaseOutcome.InvalidOrEmpty

      val assets = root.optJSONArray("assets")
      var apkUrl = ""
      var apkName = ""
      var apkSize = 0L

      if (assets != null) {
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
      }

      if (apkUrl.isEmpty()) {
        return@runCatching ParsedReleaseOutcome.MissingApkAsset(tagName)
      }

      ParsedReleaseOutcome.Ready(
        AppReleaseInfo(
          tagName = tagName,
          releaseName = root.optCleanString("name").ifBlank { tagName },
          releaseNotes = root.optCleanString("body"),
          apkDownloadUrl = apkUrl,
          apkFileName = apkName,
          apkSizeBytes = apkSize,
          publishedAt = root.optCleanString("published_at"),
        )
      )
    }.getOrDefault(ParsedReleaseOutcome.InvalidOrEmpty)

  fun parseLatestRelease(jsonBody: String): AppReleaseInfo? =
    (parseReleaseOutcome(jsonBody) as? ParsedReleaseOutcome.Ready)?.release

  private fun JSONObject.optCleanString(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }

  fun parseVersionSegments(rawTagOrVersion: String): List<Int> {
    val cleaned = cleanTagPrefix(rawTagOrVersion)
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
