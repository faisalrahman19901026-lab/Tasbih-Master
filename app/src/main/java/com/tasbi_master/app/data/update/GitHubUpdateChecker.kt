package com.tasbi_master.app.data.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Result of a GitHub release check.
 *
 * The states are UI-agnostic. The UI layer can map [Error.reason] and the
 * version fields to localized string resources instead of displaying [Error.message],
 * which is a technical detail intended for logs/diagnostics.
 */
sealed interface UpdateResult {

    /** A newer release exists and has a downloadable APK asset. */
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseName: String?,
        val releaseNotes: String?,
        val releaseUrl: String?,
        val apkDownloadUrl: String,
        val apkSizeBytes: Long?
    ) : UpdateResult

    /** The installed version is equal to or newer than the latest release. */
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String
    ) : UpdateResult

    /** The check could not be completed. */
    data class Error(
        val reason: ErrorReason,
        val message: String,
        val httpStatusCode: Int? = null,
        val latestVersion: String? = null,
        val cause: Throwable? = null
    ) : UpdateResult

    enum class ErrorReason {
        /** GitHub could not be reached (offline, timeout, DNS/TLS, or missing permission). */
        NETWORK,

        /** GitHub responded with a non-2xx HTTP status. */
        HTTP,

        /** The response was not valid release JSON or lacked a version tag. */
        INVALID_RESPONSE,

        /** The release is newer but does not contain a downloadable .apk asset. */
        NO_APK_ASSET,

        /** Any other unexpected failure. */
        UNKNOWN
    }
}

/**
 * Lightweight GitHub release checker for Tasbih Master.
 *
 * Uses only platform APIs: [HttpURLConnection] for the HTTPS request, [org.json]
 * for parsing, and coroutines for the background call. No third-party networking
 * or JSON dependency is required.
 *
 * The checker keeps only the application context, performs no caching, and never
 * throws for normal failures: it returns [UpdateResult.Error] instead.
 */
class GitHubUpdateChecker(
    context: Context,
    private val owner: String = DEFAULT_OWNER,
    private val repo: String = DEFAULT_REPO
) {
    private val appContext: Context = context.applicationContext

    /**
     * Fetches the latest release from the GitHub API and compares its tag name
     * with the installed versionName.
     */
    suspend fun checkForUpdate(): UpdateResult = withContext(Dispatchers.IO) {
        val currentVersion = currentVersionName()
        val connection = try {
            openConnection(currentVersion)
        } catch (e: IOException) {
            return@withContext UpdateResult.Error(
                reason = UpdateResult.ErrorReason.NETWORK,
                message = "Network error: ${e.message ?: e.javaClass.simpleName}",
                cause = e
            )
        }
        try {
            val status = connection.responseCode
            val body = readBody(connection, status)
            if (status !in 200..299) {
                return@withContext UpdateResult.Error(
                    reason = UpdateResult.ErrorReason.HTTP,
                    message = "GitHub API returned HTTP $status" +
                        body
                            ?.takeIf { it.isNotBlank() }
                            ?.let { ": ${it.take(300)}" }
                            .orEmpty(),
                    httpStatusCode = status
                )
            }
            parseRelease(currentVersion, body.orEmpty())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            UpdateResult.Error(
                reason = UpdateResult.ErrorReason.NETWORK,
                message = "Network error: ${e.message ?: e.javaClass.simpleName}",
                cause = e
            )
        } catch (e: JSONException) {
            UpdateResult.Error(
                reason = UpdateResult.ErrorReason.INVALID_RESPONSE,
                message = "Invalid GitHub release response: ${e.message}",
                cause = e
            )
        } catch (e: SecurityException) {
            UpdateResult.Error(
                reason = UpdateResult.ErrorReason.NETWORK,
                message = "Network access denied: ${e.message ?: "missing INTERNET permission"}",
                cause = e
            )
        } catch (e: Exception) {
            UpdateResult.Error(
                reason = UpdateResult.ErrorReason.UNKNOWN,
                message = "Unexpected update check failure: ${e.message ?: e.javaClass.simpleName}",
                cause = e
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(currentVersion: String): HttpURLConnection {
        val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
        return (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "TasbihMaster/$currentVersion (Android)")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
    }

    private fun readBody(connection: HttpURLConnection, status: Int): String? {
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }

    private fun parseRelease(currentVersion: String, body: String): UpdateResult {
        if (body.isBlank()) {
            return UpdateResult.Error(
                reason = UpdateResult.ErrorReason.INVALID_RESPONSE,
                message = "GitHub returned an empty response"
            )
        }

        val json = JSONObject(body)
        val tagName = if (json.isNull("tag_name")) "" else json.optString("tag_name").trim()
        if (tagName.isEmpty()) {
            return UpdateResult.Error(
                reason = UpdateResult.ErrorReason.INVALID_RESPONSE,
                message = "GitHub response did not include a tag_name"
            )
        }

        val latestVersion = normalizeVersion(tagName)
        if (latestVersion.isEmpty()) {
            return UpdateResult.Error(
                reason = UpdateResult.ErrorReason.INVALID_RESPONSE,
                message = "Release tag '$tagName' does not contain a version"
            )
        }

        if (!VersionComparator.isNewer(latestVersion, currentVersion)) {
            return UpdateResult.UpToDate(
                currentVersion = currentVersion,
                latestVersion = latestVersion
            )
        }

        val apk = findApkAsset(json.optJSONArray("assets"))
            ?: return UpdateResult.Error(
                reason = UpdateResult.ErrorReason.NO_APK_ASSET,
                message = "Release $tagName has no downloadable .apk asset",
                latestVersion = latestVersion
            )

        return UpdateResult.UpdateAvailable(
            currentVersion = currentVersion,
            latestVersion = latestVersion,
            releaseName = if (json.isNull("name")) null else json.optString("name").takeIf { it.isNotBlank() },
            releaseNotes = if (json.isNull("body")) null else json.optString("body").takeIf { it.isNotBlank() },
            releaseUrl = if (json.isNull("html_url")) null else json.optString("html_url").takeIf { it.isNotBlank() },
            apkDownloadUrl = apk.downloadUrl,
            apkSizeBytes = apk.sizeBytes
        )
    }

    /**
     * Returns the first APK asset in release order. GitHub lists assets in the
     * order they were uploaded, which is sufficient for a single-APK release.
     */
    private fun findApkAsset(assets: JSONArray?): ApkAsset? {
        if (assets == null) return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = if (asset.isNull("name")) "" else asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val downloadUrl =
                if (asset.isNull("browser_download_url")) "" else asset.optString("browser_download_url")
            if (downloadUrl.isBlank()) continue
            val sizeBytes = asset.optLong("size", -1L).takeIf { it >= 0L }
            return ApkAsset(downloadUrl, sizeBytes)
        }
        return null
    }

    private fun currentVersionName(): String {
        val packageManager = appContext.packageManager
        val packageName = appContext.packageName
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        return info.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "0"
    }

    private data class ApkAsset(
        val downloadUrl: String,
        val sizeBytes: Long?
    )

    companion object {
        const val DEFAULT_OWNER = "faisalrahman19901026-lab"
        const val DEFAULT_REPO = "Tasbih-Master"

        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}

/**
 * Compares dotted version strings numerically.
 *
 * - A leading `v`/`V` is ignored, so `v1.0.0` equals `1.0.0`.
 * - Build metadata (`+...`) is ignored.
 * - Missing components count as zero, so `1.0` equals `1.0.0`.
 * - A pre-release (`-beta`) is older than the same numeric version.
 */
internal object VersionComparator {

    fun isNewer(latest: String, current: String): Boolean = compare(latest, current) > 0

    fun compare(latest: String, current: String): Int {
        val a = ParsedVersion.parse(latest)
        val b = ParsedVersion.parse(current)
        val length = maxOf(a.numbers.size, b.numbers.size)
        for (index in 0 until length) {
            val left = a.numbers.getOrElse(index) { 0 }
            val right = b.numbers.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return comparePreRelease(a.preRelease, b.preRelease)
    }

    private fun comparePreRelease(left: String?, right: String?): Int {
        if (left == null && right == null) return 0
        if (left == null) return 1
        if (right == null) return -1

        val leftParts = left.split('.')
        val rightParts = right.split('.')
        for (index in 0 until maxOf(leftParts.size, rightParts.size)) {
            val a = leftParts.getOrNull(index) ?: return -1
            val b = rightParts.getOrNull(index) ?: return 1
            val aNumber = a.toIntOrNull()
            val bNumber = b.toIntOrNull()
            val result = when {
                aNumber != null && bNumber != null -> aNumber.compareTo(bNumber)
                aNumber != null -> -1
                bNumber != null -> 1
                else -> a.compareTo(b)
            }
            if (result != 0) return result
        }
        return 0
    }

    private data class ParsedVersion(
        val numbers: List<Int>,
        val preRelease: String?
    ) {
        companion object {
            private val NUMBER = Regex("\\d+")

            fun parse(raw: String): ParsedVersion {
                val cleaned = raw.trim()
                    .removePrefix("v")
                    .removePrefix("V")
                    .substringBefore('+')
                val core = cleaned.substringBefore('-')
                val preRelease = cleaned
                    .substringAfter('-', missingDelimiterValue = "")
                    .takeIf { it.isNotBlank() }
                val numbers = NUMBER.findAll(core)
                    .mapNotNull { it.value.toIntOrNull() }
                    .toList()
                return ParsedVersion(numbers.ifEmpty { listOf(0) }, preRelease)
            }
        }
    }
}

/** Strips a leading `v`/`V` and build metadata for display and comparison. */
private fun normalizeVersion(raw: String): String =
    raw.trim().removePrefix("v").removePrefix("V").substringBefore('+').trim()
