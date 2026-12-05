package com.tasbi_master.app.data.update

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Download state for an update APK.
 *
 * [Progress] is emitted while bytes are written, [Completed] once the file is
 * ready for [ApkUpdateInstaller.startInstall], and [Failed] for any recoverable
 * error. UI layers can map [Failed.reason] to localized strings.
 */
sealed interface ApkDownloadState {

    data class Progress(
        val bytesDownloaded: Long,
        val totalBytes: Long?,
        val percent: Int?
    ) : ApkDownloadState

    data class Completed(
        val apkFile: File,
        val sizeBytes: Long
    ) : ApkDownloadState

    data class Failed(
        val reason: ApkDownloadErrorReason,
        val message: String,
        val httpStatusCode: Int? = null,
        val cause: Throwable? = null
    ) : ApkDownloadState
}

enum class ApkDownloadErrorReason {
    /** The URL was malformed or did not use HTTPS. */
    INVALID_URL,

    /** The request could not reach the server (offline, timeout, DNS/TLS, missing permission). */
    NETWORK,

    /** The server returned a non-2xx HTTP status. */
    HTTP,

    /** The server returned no bytes. */
    EMPTY_RESPONSE,

    /** The downloaded bytes are not a ZIP/APK archive. */
    INVALID_APK,

    /** The APK exceeded [ApkUpdateInstaller.MAX_DOWNLOAD_BYTES]. */
    TOO_LARGE,

    /** The updates directory or destination file could not be written. */
    STORAGE,

    /** Any other unexpected failure. */
    UNKNOWN
}

/**
 * Result of asking the system to install a downloaded APK.
 *
 * When the user has not granted "Install unknown apps", [PermissionRequired]
 * carries the Settings intent that should be launched next.
 */
sealed interface ApkInstallResult {

    /** The package installer was launched. */
    data object Started : ApkInstallResult

    /** The user must allow installs from this app in Settings first. */
    data class PermissionRequired(val settingsIntent: Intent) : ApkInstallResult

    data class Failed(
        val reason: ApkInstallErrorReason,
        val message: String,
        val cause: Throwable? = null
    ) : ApkInstallResult
}

enum class ApkInstallErrorReason {
    FILE_MISSING,
    FILE_PROVIDER,
    NO_INSTALLER,
    SECURITY,
    UNKNOWN
}

/**
 * Downloads a GitHub release APK and hands it to the system package installer.
 *
 * Uses only platform APIs: [HttpURLConnection] for the HTTPS download,
 * [FileProvider] to expose the file, and coroutines/Flow for progress. No
 * third-party dependency is required.
 *
 * APKs are stored under `<cacheDir|filesDir>/updates/`, which are the paths
 * exposed by the `file_paths.xml` FileProvider configuration. The helper keeps
 * only the application context and performs no UI work.
 *
 * Typical (not yet wired) usage:
 * ```
 * installer.download(apkDownloadUrl).collect { state ->
 *     when (state) {
 *         is ApkDownloadState.Progress -> { /* update progress */ }
 *         is ApkDownloadState.Completed -> {
 *             when (val install = installer.startInstall(state.apkFile)) {
 *                 is ApkInstallResult.PermissionRequired ->
 *                     startActivity(install.settingsIntent)
 *                 else -> Unit
 *             }
 *         }
 *         is ApkDownloadState.Failed -> { /* show error */ }
 *     }
 * }
 * ```
 */
class ApkUpdateInstaller(
    context: Context,
    useCacheDir: Boolean = true
) {
    private val appContext: Context = context.applicationContext

    private val downloadDirectory: File = File(
        if (useCacheDir) appContext.cacheDir else appContext.filesDir,
        UPDATES_DIRECTORY
    )

    private val userAgent: String by lazy {
        "TasbihMaster/${currentVersionName()} (Android)"
    }

    /**
     * Downloads [apkDownloadUrl] into the updates directory.
     *
     * The flow is cold and runs on [Dispatchers.IO]. It emits [ApkDownloadState.Progress]
     * as bytes arrive, then exactly one of [ApkDownloadState.Completed] or
     * [ApkDownloadState.Failed]. Cancellation is propagated.
     */
    fun download(apkDownloadUrl: String): Flow<ApkDownloadState> = flow {
        val url = try {
            URL(apkDownloadUrl)
        } catch (e: MalformedURLException) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.INVALID_URL,
                    message = "Invalid download URL: ${e.message}",
                    cause = e
                )
            )
            return@flow
        }

        if (!url.protocol.equals("https", ignoreCase = true)) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.INVALID_URL,
                    message = "Only HTTPS download URLs are supported"
                )
            )
            return@flow
        }

        if (!downloadDirectory.exists() && !downloadDirectory.mkdirs()) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.STORAGE,
                    message = "Could not create download directory: ${downloadDirectory.absolutePath}"
                )
            )
            return@flow
        }

        // Remove partial files left by a previous interrupted download.
        downloadDirectory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(PART_SUFFIX, ignoreCase = true) }
            ?.forEach { it.delete() }

        val targetFile = File(downloadDirectory, fileNameFor(url))
        val tempFile = File(downloadDirectory, targetFile.name + PART_SUFFIX)

        var connection: HttpURLConnection? = null
        var input: InputStream? = null
        var output: OutputStream? = null

        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty(
                    "Accept",
                    "application/vnd.android.package-archive, application/octet-stream, */*"
                )
            }

            val status = connection.responseCode
            if (status !in 200..299) {
                val body = connection.errorStream
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                emit(
                    ApkDownloadState.Failed(
                        reason = ApkDownloadErrorReason.HTTP,
                        message = "Server returned HTTP $status" +
                            body
                                ?.takeIf { it.isNotBlank() }
                                ?.let { ": ${it.take(300)}" }
                                .orEmpty(),
                        httpStatusCode = status
                    )
                )
                return@flow
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
            input = BufferedInputStream(connection.inputStream)
            output = BufferedOutputStream(FileOutputStream(tempFile))

            emit(
                ApkDownloadState.Progress(
                    bytesDownloaded = 0L,
                    totalBytes = totalBytes,
                    percent = totalBytes?.let { 0 }
                )
            )

            val buffer = ByteArray(BUFFER_SIZE)
            var downloadedBytes = 0L
            var lastPercent = -1
            var lastProgressBytes = 0L

            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read < 0) break

                output.write(buffer, 0, read)
                downloadedBytes += read

                if (downloadedBytes > MAX_DOWNLOAD_BYTES) {
                    emit(
                        ApkDownloadState.Failed(
                            reason = ApkDownloadErrorReason.TOO_LARGE,
                            message = "APK exceeds the ${MAX_DOWNLOAD_BYTES / (1024 * 1024)} MB download limit"
                        )
                    )
                    return@flow
                }

                val percent = totalBytes?.let { total ->
                    ((downloadedBytes * 100L) / total).toInt().coerceIn(0, 100)
                }
                val shouldEmit = if (totalBytes != null) {
                    percent != lastPercent
                } else {
                    downloadedBytes - lastProgressBytes >= PROGRESS_STEP_BYTES
                }
                if (shouldEmit) {
                    emit(ApkDownloadState.Progress(downloadedBytes, totalBytes, percent))
                    lastPercent = percent ?: lastPercent
                    lastProgressBytes = downloadedBytes
                }
            }

            // Close before renaming so the file handle is released.
            output.flush()
            output.close()
            output = null
            input.close()
            input = null

            if (downloadedBytes <= 0L) {
                emit(
                    ApkDownloadState.Failed(
                        reason = ApkDownloadErrorReason.EMPTY_RESPONSE,
                        message = "The server returned an empty APK"
                    )
                )
                return@flow
            }

            if (!isApkArchive(tempFile)) {
                emit(
                    ApkDownloadState.Failed(
                        reason = ApkDownloadErrorReason.INVALID_APK,
                        message = "The downloaded file is not a valid APK archive"
                    )
                )
                return@flow
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                try {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                } catch (e: IOException) {
                    emit(
                        ApkDownloadState.Failed(
                            reason = ApkDownloadErrorReason.STORAGE,
                            message = "Could not store the downloaded APK: " +
                                (e.message ?: e.javaClass.simpleName),
                            cause = e
                        )
                    )
                    return@flow
                }
            }

            emit(ApkDownloadState.Completed(targetFile, targetFile.length()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.NETWORK,
                    message = "Network error: ${e.message ?: e.javaClass.simpleName}",
                    cause = e
                )
            )
        } catch (e: SecurityException) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.NETWORK,
                    message = "Network access denied: ${e.message ?: "missing INTERNET permission"}",
                    cause = e
                )
            )
        } catch (e: Exception) {
            emit(
                ApkDownloadState.Failed(
                    reason = ApkDownloadErrorReason.UNKNOWN,
                    message = "Unexpected download failure: ${e.message ?: e.javaClass.simpleName}",
                    cause = e
                )
            )
        } finally {
            try {
                output?.close()
            } catch (_: IOException) {
            }
            try {
                input?.close()
            } catch (_: IOException) {
            }
            connection?.disconnect()
            if (tempFile.exists()) tempFile.delete()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * True when this app may currently install APKs. On Android 8.0+ this reads
     * the user's "Install unknown apps" grant for the package.
     */
    @Suppress("ObsoleteSdkInt")
    fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            appContext.packageManager.canRequestPackageInstalls()

    /**
     * Builds the Settings screen where the user grants "Install unknown apps"
     * for this package. The intent carries `FLAG_ACTIVITY_NEW_TASK` when
     * [launchContext] is not an Activity.
     */
    @Suppress("ObsoleteSdkInt")
    fun unknownSourcesSettingsIntent(launchContext: Context = appContext): Intent {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            )
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${appContext.packageName}")
            )
        }
        if (launchContext !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return intent
    }

    /**
     * Launches the unknown-sources Settings screen. Returns false when no
     * Settings activity could handle the intent.
     */
    @Suppress("ObsoleteSdkInt")
    fun openUnknownSourcesSettings(launchContext: Context = appContext): Boolean {
        return try {
            launchContext.startActivity(unknownSourcesSettingsIntent(launchContext))
            true
        } catch (_: ActivityNotFoundException) {
            // Some OEMs ignore the package-specific URI; fall back to the global screen.
            try {
                val fallback = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                if (launchContext !is Activity) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                launchContext.startActivity(fallback)
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    /**
     * Builds the `ACTION_VIEW` intent that hands [apkFile] to the system
     * installer through the FileProvider authority `"${packageName}.fileprovider"`.
     *
     * `FLAG_ACTIVITY_NEW_TASK` is added when [launchContext] is not an Activity.
     */
    fun buildInstallIntent(apkFile: File, launchContext: Context = appContext): Intent {
        require(apkFile.isFile) { "APK file not found: ${apkFile.absolutePath}" }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}$FILE_PROVIDER_SUFFIX",
            apkFile
        )

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            // Ensures the read grant is attached even for installers that only
            // inspect ClipData.
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (launchContext !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Checks the install permission and, when allowed, starts the package
     * installer for [apkFile]. Returns [ApkInstallResult.PermissionRequired]
     * instead of throwing when the user must grant unknown-sources access.
     */
    fun startInstall(apkFile: File, launchContext: Context = appContext): ApkInstallResult {
        if (!apkFile.isFile) {
            return ApkInstallResult.Failed(
                reason = ApkInstallErrorReason.FILE_MISSING,
                message = "APK file not found: ${apkFile.absolutePath}"
            )
        }

        if (!canInstallPackages()) {
            return ApkInstallResult.PermissionRequired(unknownSourcesSettingsIntent(launchContext))
        }

        return try {
            launchContext.startActivity(buildInstallIntent(apkFile, launchContext))
            ApkInstallResult.Started
        } catch (e: ActivityNotFoundException) {
            ApkInstallResult.Failed(
                reason = ApkInstallErrorReason.NO_INSTALLER,
                message = "No activity found to install the APK",
                cause = e
            )
        } catch (e: SecurityException) {
            ApkInstallResult.Failed(
                reason = ApkInstallErrorReason.SECURITY,
                message = "The installer rejected the APK URI: ${e.message}",
                cause = e
            )
        } catch (e: IllegalArgumentException) {
            ApkInstallResult.Failed(
                reason = ApkInstallErrorReason.FILE_PROVIDER,
                message = "FileProvider could not expose ${apkFile.name}: ${e.message}",
                cause = e
            )
        } catch (e: Exception) {
            ApkInstallResult.Failed(
                reason = ApkInstallErrorReason.UNKNOWN,
                message = "Unexpected install failure: ${e.message ?: e.javaClass.simpleName}",
                cause = e
            )
        }
    }

    /** Deletes previously downloaded APKs and partial files. */
    fun clearDownloadedApks() {
        downloadDirectory.listFiles()?.forEach { file ->
            val isApk = file.isFile && file.name.endsWith(APK_EXTENSION, ignoreCase = true)
            val isPartial = file.isFile && file.name.endsWith(PART_SUFFIX, ignoreCase = true)
            if (isApk || isPartial) file.delete()
        }
    }

    private fun fileNameFor(url: URL): String {
        val rawName = url.path.substringAfterLast('/').ifBlank { DEFAULT_APK_NAME }
        val baseName = rawName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(MAX_FILE_NAME_LENGTH)
            .ifBlank { DEFAULT_APK_NAME }
        return if (baseName.endsWith(APK_EXTENSION, ignoreCase = true)) {
            baseName
        } else {
            "$baseName$APK_EXTENSION"
        }
    }

    private fun isApkArchive(file: File): Boolean {
        if (!file.isFile || file.length() < 4L) return false
        return file.inputStream().use { stream ->
            val header = ByteArray(4)
            val read = stream.read(header)
            read >= 2 &&
                header[0] == 'P'.code.toByte() &&
                header[1] == 'K'.code.toByte()
        }
    }

    private fun currentVersionName(): String {
        val packageManager = appContext.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                appContext.packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(appContext.packageName, 0)
        }
        return info.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "0"
    }

    companion object {
        const val UPDATES_DIRECTORY = "updates"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"

        private const val FILE_PROVIDER_SUFFIX = ".fileprovider"
        private const val PART_SUFFIX = ".part"
        private const val APK_EXTENSION = ".apk"
        private const val DEFAULT_APK_NAME = "TasbihMaster-update.apk"
        private const val MAX_FILE_NAME_LENGTH = 96
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE = 8 * 1024
        private const val PROGRESS_STEP_BYTES = 256L * 1024L
        private const val MAX_DOWNLOAD_BYTES = 200L * 1024 * 1024
    }
}
