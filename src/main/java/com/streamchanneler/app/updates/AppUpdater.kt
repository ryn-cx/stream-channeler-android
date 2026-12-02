// TODO: Validate
package com.streamchanneler.app.updates

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.streamchanneler.app.BuildConfig
import com.streamchanneler.app.data.openHttpConnection
import java.io.IOException
import java.util.concurrent.Executors
import org.json.JSONObject

// TODO: Validate
sealed interface AppUpdateState {
    // TODO: Validate
    data object NotChecked : AppUpdateState

    // TODO: Validate
    data object Checking : AppUpdateState

    // TODO: Validate
    data object UpToDate : AppUpdateState

    // TODO: Validate
    data class UpdateAvailable(val releaseVersionName: String) : AppUpdateState

    // TODO: Validate
    data class Installing(val releaseVersionName: String) : AppUpdateState

    // TODO: Validate
    data class Failed(val failureMessage: String) : AppUpdateState
}

// TODO: Validate
/** Finds the newest GitHub release of the app and installs its APK over the running app. */
object AppUpdater {
    // TODO: Validate
    private const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/ryn-cx/stream-channeler-android/releases/latest"
    // TODO: Validate
    private const val RELEASE_DOWNLOAD_URL = "https://github.com/ryn-cx/stream-channeler-android/releases/download"
    // TODO: Validate
    private const val RELEASE_APK_NAME = "stream-channeler-release.apk"

    // TODO: Validate
    private val mainHandler = Handler(Looper.getMainLooper())
    // TODO: Validate
    private val updateExecutor = Executors.newSingleThreadExecutor()

    // TODO: Validate
    var appUpdateState: AppUpdateState = AppUpdateState.NotChecked
        private set

    // TODO: Validate
    /** Called on the main thread whenever [appUpdateState] changes. */
    var onAppUpdateStateChanged: (() -> Unit)? = null

    // TODO: Validate
    fun checkForUpdate() {
        showAppUpdateState(AppUpdateState.Checking)
        updateExecutor.execute {
            val checkedAppUpdateState = try {
                val releaseVersionName = fetchLatestDownloadableReleaseVersionName()
                if (releaseVersionName != null && isNewerVersion(releaseVersionName, BuildConfig.VERSION_NAME)) {
                    AppUpdateState.UpdateAvailable(releaseVersionName)
                } else {
                    AppUpdateState.UpToDate
                }
            } catch (_: IOException) {
                AppUpdateState.Failed("Couldn't check for updates")
            }
            mainHandler.post { showAppUpdateState(checkedAppUpdateState) }
        }
    }

    // TODO: Validate
    fun installUpdate(context: Context, releaseVersionName: String) {
        val applicationContext = context.applicationContext
        showAppUpdateState(AppUpdateState.Installing(releaseVersionName))
        updateExecutor.execute {
            try {
                downloadAndInstallRelease(applicationContext, releaseVersionName)
            } catch (_: IOException) {
                mainHandler.post { showAppUpdateState(AppUpdateState.Failed("Couldn't download the update")) }
            }
        }
    }

    // TODO: Validate
    internal fun showAppUpdateState(newAppUpdateState: AppUpdateState) {
        appUpdateState = newAppUpdateState
        onAppUpdateStateChanged?.invoke()
    }

    // TODO: Validate
    /** Returns null while the latest release's APK is not uploaded yet. */
    private fun fetchLatestDownloadableReleaseVersionName(): String? {
        val connection = openHttpConnection(LATEST_RELEASE_API_URL)
        try {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode !in 200..299) throw IOException("GitHub returned ${connection.responseCode}")
            val latestReleaseJson = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            // The deploy workflow publishes the release first and uploads the APK a few minutes later,
            // so the release is listed before its APK can be downloaded.
            val releaseAssetsJson = latestReleaseJson.getJSONArray("assets")
            val releaseApkIsUploaded = (0 until releaseAssetsJson.length()).any { releaseAssetIndex ->
                val releaseAssetJson = releaseAssetsJson.getJSONObject(releaseAssetIndex)
                releaseAssetJson.getString("name") == RELEASE_APK_NAME && releaseAssetJson.getString("state") == "uploaded"
            }
            if (!releaseApkIsUploaded) return null
            // Release tags are the version name with a leading "v", as the deploy workflow expects.
            return latestReleaseJson.getString("tag_name").removePrefix("v")
        } finally {
            connection.disconnect()
        }
    }

    // TODO: Validate
    private fun downloadAndInstallRelease(applicationContext: Context, releaseVersionName: String) {
        val packageInstaller = applicationContext.packageManager.packageInstaller
        val sessionParams = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(applicationContext.packageName)
            // Android 12+ skips the confirmation when this app installed the version being replaced.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val installSessionId = packageInstaller.createSession(sessionParams)
        packageInstaller.openSession(installSessionId).use { installSession ->
            try {
                val connection = openHttpConnection("$RELEASE_DOWNLOAD_URL/v$releaseVersionName/$RELEASE_APK_NAME")
                try {
                    if (connection.responseCode !in 200..299) throw IOException("GitHub returned ${connection.responseCode}")
                    connection.inputStream.use { apkInputStream ->
                        installSession.openWrite(RELEASE_APK_NAME, 0, connection.contentLengthLong).use { sessionOutputStream ->
                            apkInputStream.copyTo(sessionOutputStream)
                            installSession.fsync(sessionOutputStream)
                        }
                    }
                } finally {
                    connection.disconnect()
                }
                installSession.commit(installResultIntentSender(applicationContext, installSessionId))
            } catch (downloadException: IOException) {
                installSession.abandon()
                throw downloadException
            }
        }
    }

    // TODO: Validate
    private fun installResultIntentSender(applicationContext: Context, installSessionId: Int): IntentSender {
        // The installer adds the result extras to the intent, so the intent must be mutable.
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(
            applicationContext,
            installSessionId,
            Intent(applicationContext, AppUpdateInstallReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag,
        ).intentSender
    }
}

// TODO: Validate
/** Compares dot-separated version names such as "0.10.2" number by number. */
internal fun isNewerVersion(releaseVersionName: String, installedVersionName: String): Boolean {
    val releaseVersionNumbers = releaseVersionName.split('.').map { it.toInt() }
    val installedVersionNumbers = installedVersionName.split('.').map { it.toInt() }
    for (versionPartIndex in 0 until maxOf(releaseVersionNumbers.size, installedVersionNumbers.size)) {
        val releaseVersionNumber = releaseVersionNumbers.getOrElse(versionPartIndex) { 0 }
        val installedVersionNumber = installedVersionNumbers.getOrElse(versionPartIndex) { 0 }
        if (releaseVersionNumber != installedVersionNumber) return releaseVersionNumber > installedVersionNumber
    }
    return false
}
