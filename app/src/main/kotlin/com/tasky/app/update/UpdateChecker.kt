package com.tasky.app.update

import com.tasky.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/** Details of a newer release found on GitHub. */
data class UpdateInfo(
    val versionName: String,
    /** Direct download URL of the release's .apk asset, or null if the release has none. */
    val apkUrl: String?,
    /** Human-facing release page. */
    val releaseUrl: String,
    val notes: String,
)

sealed interface UpdateResult {
    data class Available(val info: UpdateInfo) : UpdateResult
    data object UpToDate : UpdateResult
    data class Error(val message: String) : UpdateResult
}

/**
 * Checks the project's GitHub Releases for a version newer than the installed one.
 * No third-party HTTP library; uses [HttpURLConnection] on the IO dispatcher.
 */
@Singleton
class UpdateChecker @Inject constructor() {

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val json = fetchLatestRelease() ?: return@withContext UpdateResult.Error("No releases found")
            val tag = json.optString("tag_name").ifBlank {
                return@withContext UpdateResult.Error("Release has no version tag")
            }
            val latest = normalize(tag)
            val current = normalize(BuildConfig.VERSION_NAME)
            if (compareVersions(latest, current) <= 0) {
                return@withContext UpdateResult.UpToDate
            }
            val apkUrl = json.optJSONArray("assets")?.let { assets ->
                (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                    ?.optString("browser_download_url")
            }
            UpdateResult.Available(
                UpdateInfo(
                    versionName = tag,
                    apkUrl = apkUrl?.ifBlank { null },
                    releaseUrl = json.optString("html_url", REPO_RELEASES_URL),
                    notes = json.optString("body").trim(),
                ),
            )
        } catch (e: Exception) {
            UpdateResult.Error(e.message ?: "Could not check for updates")
        }
    }

    private fun fetchLatestRelease(): JSONObject? {
        val connection = (URL(API_LATEST_RELEASE).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            // A generic client name only; never any user-identifying data.
            setRequestProperty("User-Agent", "Tasky-Android")
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    /** Strips a leading "v" and keeps only the dotted numeric core (e.g. "v1.2.0-beta" -> "1.2.0"). */
    private fun normalize(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .takeWhile { it.isDigit() || it == '.' }
            .split(".")
            .mapNotNull { it.toIntOrNull() }

    private fun compareVersions(a: List<Int>, b: List<Int>): Int {
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val diff = (a.getOrElse(i) { 0 }) - (b.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }

    companion object {
        const val REPO_OWNER = "ArmaLv"
        const val REPO_NAME = "Tasky"
        const val API_LATEST_RELEASE = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val REPO_RELEASES_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    }
}
