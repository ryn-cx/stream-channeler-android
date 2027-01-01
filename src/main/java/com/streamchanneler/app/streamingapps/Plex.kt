package com.streamchanneler.app.streamingapps

import android.view.KeyEvent
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.screenautomation.PressedWithOkButton
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
private const val PACKAGE_NAME = "com.plexapp.android"

// TODO: Validate
// Plex's phone app only opens the page of a video from https://watch.plex.tv/movie/..., but it plays the video from
// https://watch.plex.tv/watch/movie/....
private fun phoneAppLink(video: GuideVideo): String =
    video.url.replaceFirst(Regex("""^https://watch\.plex\.tv/(?=(?:movie|show)/)"""), "https://watch.plex.tv/watch/")

// TODO: Validate
val plexSite = StreamingSite(
    pluginKey = "Plex",
    apps = listOf(
        // TODO: Validate
        StreamingApp(
            packageName = PACKAGE_NAME,
            isSupportedDevice = ::isTelevision,
            // An end screen is always show before the next video is autoplayed.
            playbackEndRules = { listOf(P3StoppedSession()) },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "player-postplay-next"),
                autoplayCancelKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_LEFT),
            ),
            skipCreditsButton = PressedWithOkButton(ViewIdOnScreen(viewId = "player-marker-credits-button")),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = PACKAGE_NAME,
            isSupportedDevice = ::isNotTelevision,
            appLink = ::phoneAppLink,
            // An end screen always shows before the next video is autoplayed.
            playbackEndRules = { listOf(P3StoppedSession()) },
            skipCreditsButton = ViewIdOnScreen(viewId = "player-marker-credits-button"),
        ),
    ),
)
