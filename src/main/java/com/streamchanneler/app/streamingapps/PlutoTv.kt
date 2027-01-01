// TODO: Validate
package com.streamchanneler.app.streamingapps

import android.net.Uri
import android.view.KeyEvent
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P5PositionReset
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
private fun onDemandPath(video: GuideVideo): String =
    Uri.parse(video.url).pathSegments.drop(1).filterNot { it == "details" }.joinToString("/")

// TODO: Validate
private fun videoAppLink(video: GuideVideo): String = "plutotv://pluto.tv/${onDemandPath(video)}"

// TODO: Validate
private fun leanbackVideoAppLink(video: GuideVideo): String = "plutotv://${onDemandPath(video)}"

// TODO: Validate
private fun isLeanbackVersion(installedVersionName: String): Boolean = installedVersionName.endsWith("-leanback")

// TODO: Validate
val plutoTvSite = StreamingSite(
    pluginKey = "Pluto TV",
    apps = listOf(
        // TODO: Validate
        StreamingApp(
            packageName = "tv.pluto.android",
            isSupportedDevice = ::isTelevision,
            isSupportedVersion = { installedVersionName -> !isLeanbackVersion(installedVersionName) },
            appLink = ::videoAppLink,
            // Pluto has ads but the media title does not change.
            // Pluto TV only reports a video's title for about 0.1 seconds, when the video starts.
            playbackEndRules = { listOf(P1MediaTitleChange(detectsBriefTitles = true)) },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "tv.pluto.android:id/nextEpsBtn"),
                autoplayCancelKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER),
            ),
        ),
        // Older version of the app.
        StreamingApp(
            packageName = "tv.pluto.android",
            isSupportedVersion = ::isLeanbackVersion,
            appLink = ::leanbackVideoAppLink,
            // There's basically nothing for this app.
            playbackEndRules = { listOf(P5PositionReset()) },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "tv.pluto.android:id/countdown_title"),
                autoplayCancelButtons = listOf(ViewIdOnScreen(viewId = "tv.pluto.android:id/watch_credit_button")),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = "tv.pluto.android",
            isSupportedDevice = ::isNotTelevision,
            appLink = ::videoAppLink,
            playerWithoutMediaSession = paramountPhonePlayer("tv.pluto.android"),
            playbackEndRules = { paramountPhonePlaybackEndRules("tv.pluto.android") },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "tv.pluto.android:id/upNextCard"),
                autoplayCancelButtons = listOf(ViewIdOnScreen(viewId = "tv.pluto.android:id/upNextCloseButton")),
            ),
        ),
    ),
)
