// TODO: Validate
package com.streamchanneler.app.playback

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.playback.custommedia.CustomMediaVideos
import com.streamchanneler.app.streamChannelerApp
import com.streamchanneler.app.streamingapps.StreamingApp
import com.streamchanneler.app.streamingapps.customMediaLinkWithSignIn
import com.streamchanneler.app.streamingapps.customMediaSite
import com.streamchanneler.app.streamingapps.findStreamingSite

// TODO: Validate
sealed class playVideoResult {
    // TODO: Validate
    data class Launched(
        val launchedPackageName: String,
        val launchedStreamingApp: StreamingApp?,
    ) : playVideoResult()

    // TODO: Validate
    data class Failed(val reason: String) : playVideoResult()
}

// TODO: Validate
object StreamingAppLauncher {
    // TODO: Validate
    private const val TAG = "StreamingAppLauncher"

    // TODO: Validate
    /** Opens the video in its app. */
    fun playVideo(context: Context, video: GuideVideo): playVideoResult {
        val streamingSite =
            findStreamingSite(video)
                // The is only possible if the user is using an old version of the app that does not support a new
                // plugin that was added to the backend.
                ?: return playVideoResult.Failed("This version of the app does not support the URL ${video.url}")

        if (streamingSite === customMediaSite) return playCustomMediaVideo(context, video)

        val installedStreamingApp = streamingSite.apps.firstOrNull { it.isInstalled(context.packageManager) }
            ?: return playVideoResult.Failed("Install ${streamingSite.pluginKey} to play this video.")

        return playVideoInApp(context, installedStreamingApp, video)
            ?:playVideoResult.Failed("${streamingSite.pluginKey} could not open this video.")
    }

    // TODO: Validate
    /** Opens a custom media video in the player chosen in the settings, instead of the first installed player. */
    private fun playCustomMediaVideo(context: Context, video: GuideVideo): playVideoResult {
        val customMediaPlayer = context.streamChannelerApp.localAppStorage.customMediaPlayer
        val customMediaPlayerApp = customMediaPlayer.streamingApp
            ?: return playVideoResult.Failed("${customMediaPlayer.settingLabel} can only play https links.")
        // Only http and https links are given to a player. A path such as "D:\Videos\Movie.mkv" is on another device.
        if (!CustomMediaVideos.isWebAddress(video.url)) {
            return playVideoResult.Failed("This custom media file is not saved as an http or https link.")
        }
        if (!customMediaPlayerApp.isInstalled(context.packageManager)) {
            return playVideoResult.Failed("Install ${customMediaPlayer.settingLabel} to play this video.")
        }
        val customMediaSignIns = context.streamChannelerApp.localAppStorage.customMediaSignIns
        return playVideoInApp(context, customMediaPlayerApp, video, customMediaLinkWithSignIn(video, customMediaSignIns))
            ?: playVideoResult.Failed("${customMediaPlayer.settingLabel} could not open this video.")
    }

    // TODO: Validate
    private fun playVideoInApp(
        context: Context,
        installedStreamingApp: StreamingApp,
        video: GuideVideo,
        videoAppLink: String? = installedStreamingApp.appLink(video),
    ): playVideoResult.Launched? {
        val isAppLinkIntentUrl = videoAppLink?.startsWith("intent:") == true
        if (videoAppLink != null && isAppLinkIntentUrl) {
            launchAppIntentUrl(context, videoAppLink, installedStreamingApp)?.let { launchedPackageName ->
                return playVideoResult.Launched(launchedPackageName, installedStreamingApp)
            }
        }
        val videoUri = videoAppLink?.takeUnless { isAppLinkIntentUrl }?.let(Uri::parse) ?: Uri.parse(video.url)
        val installedPackageName = installedStreamingApp.packageName
        val appIntent = viewIntent(videoUri, installedStreamingApp).setPackage(installedPackageName)
        if (installedStreamingApp.isClosedBeforeOpeningLinks) {
            context.getSystemService(ActivityManager::class.java).killBackgroundProcesses(installedPackageName)
            Log.i(TAG, "Closed $installedPackageName so it starts fresh with the link")
        }
        // A custom media link can have the user's custom media password in it, which must not be written to the log.
        val loggedVideoLink = videoUri.encodedUserInfo?.let { videoUri.toString().replaceFirst("$it@", "") } ?: videoUri.toString()
        if (!startActivityLoggingRefusals(context, appIntent, installedPackageName, loggedVideoLink)) return null
        return playVideoResult.Launched(installedPackageName, installedStreamingApp)
    }

    // TODO: Validate
    private fun launchAppIntentUrl(context: Context, appIntentUrl: String, streamingApp: StreamingApp): String? {
        val appIntent = Intent.parseUri(appIntentUrl, Intent.URI_INTENT_SCHEME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appIntent.selector = null
        val targetPackageName = appIntent.component?.packageName ?: appIntent.`package`
        if (targetPackageName != streamingApp.packageName) {
            Log.w(TAG, "$appIntentUrl opens $targetPackageName, which isn't a ${streamingApp.site.pluginKey} app")
            return null
        }
        return if (startActivityLoggingRefusals(context, appIntent, targetPackageName, appIntentUrl)) targetPackageName else null
    }

    // TODO: Validate
    private fun startActivityLoggingRefusals(
        context: Context,
        appIntent: Intent,
        targetPackageName: String?,
        openedLinkText: String,
    ): Boolean = try {
        context.startActivity(appIntent)
        true
    } catch (appNotFound: ActivityNotFoundException) {
        Log.w(TAG, "$targetPackageName can't open $openedLinkText", appNotFound)
        false
    } catch (appRefused: SecurityException) {
        Log.w(TAG, "$targetPackageName refused $openedLinkText", appRefused)
        false
    }

    // TODO: Validate
    private fun viewIntent(videoUri: Uri, streamingApp: StreamingApp): Intent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(videoUri, streamingApp.launchMimeType)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { streamingApp.launchExtras.forEach { (extraName, extraValue) -> putExtra(extraName, extraValue) } }
}
