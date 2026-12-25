package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.data.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class UpdateCheckOutcome {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckOutcome()
    data class UpToDate(val latestVersion: String) : UpdateCheckOutcome()
    data object Failed : UpdateCheckOutcome()
}

/**
 * Zero-server update checker backed directly by GitHub Releases (with a redirected
 * web-URL fallback for CGNAT IPs that hit GitHub's 60 req/hr unauthenticated API limit).
 */
class AppUpdateChecker {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(false)
            .build()
    }

    suspend fun checkForUpdate(currentVersionRaw: String): UpdateCheckOutcome =
        withContext(Dispatchers.IO) {
            val currentVersion = normalizeVersion(currentVersionRaw)
            val apiOutcome = runCatching { fetchViaApi(currentVersion) }.getOrNull()
            if (apiOutcome != null) {
                return@withContext apiOutcome
            }
            val webOutcome = runCatching { fetchViaWebRedirect(currentVersion) }.getOrNull()
            webOutcome ?: UpdateCheckOutcome.Failed
        }

    private fun fetchViaApi(currentVersion: String): UpdateCheckOutcome? {
        val req = Request.Builder()
            .url(RELEASES_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PulseNet-SpeedTest/$currentVersion")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string()?.takeIf { it.isNotBlank() } ?: return null
            val json = JSONObject(body)
            if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                return null
            }

            val tagRaw = json.optString("tag_name").trim()
            if (tagRaw.isBlank()) return null
            val latestVersion = normalizeVersion(tagRaw)
            if (!isNewerVersion(latestVersion, currentVersion)) {
                return UpdateCheckOutcome.UpToDate(latestVersion)
            }

            val releaseName = json.optString("name").trim().ifBlank { "PulseNet-SpeedTest v$latestVersion" }
            val htmlUrl = json.optString("html_url").trim()
                .takeIf { isTrustedGithubUrl(it) }
                ?: "$RELEASES_TAG_BASE_URL$tagRaw"

            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").trim().lowercase(Locale.US)
                    val dlUrl = asset.optString("browser_download_url").trim()
                    if (name.endsWith(".apk") && isTrustedGithubUrl(dlUrl)) {
                        apkUrl = dlUrl
                        break
                    }
                }
            }

            val notesBody = json.optString("body").orEmpty()
            val parsedNotes = parseReleaseNotes(notesBody)
            val changelogItems = parsedNotes.ifEmpty {
                fetchChangelogFromRepo(latestVersion)
            }

            return UpdateCheckOutcome.UpdateAvailable(
                AppUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = latestVersion,
                    releaseTitle = releaseName,
                    changelogItems = changelogItems,
                    releasePageUrl = htmlUrl,
                    apkDownloadUrl = apkUrl
                )
            )
        }
    }

    private fun fetchViaWebRedirect(currentVersion: String): UpdateCheckOutcome? {
        val req = Request.Builder()
            .url(RELEASES_WEB_URL)
            .head()
            .header("User-Agent", "PulseNet-SpeedTest/$currentVersion")
            .build()

        val finalUrl = try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code !in 300..399) null
                else resp.request.url.toString()
            }
        } catch (_: Throwable) {
            null
        } ?: client.newCall(
            Request.Builder()
                .url(RELEASES_WEB_URL)
                .get()
                .header("User-Agent", "PulseNet-SpeedTest/$currentVersion")
                .build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.request.url.toString()
        }

        if (!isTrustedGithubUrl(finalUrl)) return null
        val marker = "/releases/tag/"
        val idx = finalUrl.indexOf(marker)
        if (idx < 0) return null
        val tagRaw = finalUrl.substring(idx + marker.length)
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore("/")
            .trim()
        if (tagRaw.isBlank()) return null

        val latestVersion = normalizeVersion(tagRaw)
        if (!isNewerVersion(latestVersion, currentVersion)) {
            return UpdateCheckOutcome.UpToDate(latestVersion)
        }

        val changelogItems = fetchChangelogFromRepo(latestVersion)
        return UpdateCheckOutcome.UpdateAvailable(
            AppUpdateInfo(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
                releaseTitle = "PulseNet-SpeedTest v$latestVersion",
                changelogItems = changelogItems,
                releasePageUrl = finalUrl,
                apkDownloadUrl = null
            )
        )
    }

    private fun fetchChangelogFromRepo(targetVersion: String): List<String> {
        return runCatching {
            val req = Request.Builder()
                .url(CHANGELOG_RAW_URL)
                .header("User-Agent", "PulseNet-SpeedTest/updater")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val md = resp.body?.string().orEmpty()
                parseChangelogSection(md, targetVersion)
            }
        }.getOrDefault(emptyList())
    }

    private fun parseChangelogSection(markdown: String, targetVersion: String): List<String> {
        val lines = markdown.lines()
        val exactHeaderPrefix = "## [$targetVersion]"
        var startIdx = lines.indexOfFirst { it.trim().startsWith(exactHeaderPrefix, ignoreCase = true) }
        if (startIdx < 0) {
            startIdx = lines.indexOfFirst { it.trim().startsWith("## [") }
        }
        if (startIdx < 0) return emptyList()

        val sectionLines = buildList {
            for (i in (startIdx + 1) until lines.size) {
                val trimmed = lines[i].trim()
                if (trimmed.startsWith("## ")) break
                if (trimmed.isNotEmpty()) add(trimmed)
            }
        }
        return parseReleaseNotes(sectionLines.joinToString("\n"))
    }

    private fun parseReleaseNotes(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("#") &&
                    !line.contains("Full Changelog", ignoreCase = true) &&
                    !line.matches(COMPARE_URL_REGEX) &&
                    !line.equals("---", ignoreCase = true)
            }
            .map { line ->
                line.removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .replace("**", "")
                    .replace("`", "")
                    .replace(MARKDOWN_LINK_REGEX, "$1")
                    .trim()
            }
            .filter { it.length >= 6 }
            .take(8)
    }

    private fun normalizeVersion(raw: String): String {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.substringBefore("-").substringBefore("+").trim()
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseNumericParts(latest)
        val currentParts = parseNumericParts(current)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseNumericParts(version: String): List<Int> {
        return version.split(".")
            .mapNotNull { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull()
            }
    }

    private fun isTrustedGithubUrl(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        if (!parsed.scheme.equals("https", ignoreCase = true)) return false
        val host = parsed.host.lowercase(Locale.US)
        return host in TRUSTED_HOSTS
    }

    companion object {
        private const val REPO = "km-abir/PulseNet-SpeedTest"
        private const val RELEASES_API_URL = "https://api.github.com/repos/$REPO/releases/latest"
        private const val RELEASES_WEB_URL = "https://github.com/$REPO/releases/latest"
        private const val RELEASES_TAG_BASE_URL = "https://github.com/$REPO/releases/tag/"
        private const val CHANGELOG_RAW_URL = "https://raw.githubusercontent.com/$REPO/main/CHANGELOG.md"

        private val TRUSTED_HOSTS = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com"
        )
        private val COMPARE_URL_REGEX = Regex("^https?://github\\.com/.+/compare/.+$", RegexOption.IGNORE_CASE)
        private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    }
}
