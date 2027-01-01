package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
val tubiSite = StreamingSite(
    pluginKey = "Tubi",
    apps = listOf(
        StreamingApp(
            packageName = "com.tubitv",
            isSupportedDevice = ::isTelevision,
            playbackEndRules = {
                listOf(
                    P1MediaTitleChange(),
                )
            },
            nextEpisodeCard = NextEpisodeCard(shownElement = ViewIdOnScreen(viewId = "com.tubitv:id/up_next_text")),
        ),
        // TODO: Validate
        // The phone app, which has the same package name.
        StreamingApp(
            packageName = "com.tubitv",
            isSupportedDevice = ::isNotTelevision,
            playbackEndRules = {
                listOf(
                    // Episodes in the middle of a series automatically play the next episode of the series.
                    // The last episode of a series automatically plays the first episode of a new series.
                    P1MediaTitleChange(),
                    // Movies have a 10 second countdown after the movie eneds before the next movie plays.
                    P3StoppedSession(),
                )
            },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "com.tubitv:id/autoplay_layout"),
                autoplayCancelButtons = listOf(ViewIdOnScreen(viewId = "com.tubitv:id/toggle_button")),
            ),
            skipIntroButton = ViewIdOnScreen(viewId = "com.tubitv:id/skip_intro"),
        ),
    ),
)

