// TODO: Validate
package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
val pbsSite = StreamingSite(
    pluginKey = "PBS",
    apps = listOf(
        // TODO: Validate
        StreamingApp(
            packageName = "com.pbs.video",
            appLink = { video -> addWwwToUrl(video.url) },
            playbackEndRules = {
                listOf(
                    // The next video autoplays.
                    P1MediaTitleChange(),
                    // Nothing autoplays after the up next card is closed.
                    P3StoppedSession(),
                )
            },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "com.pbs.video:id/tv_up_next_label"),
                autoplayCancelButtons = listOf(ViewIdOnScreen(viewId = "com.pbs.video:id/ib_close_up_next")),
            ),
        ),
    ),
)

