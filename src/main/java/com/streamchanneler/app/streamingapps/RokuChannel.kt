// TODO: Validate
package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange

// TODO: Validate
val rokuChannelSite = StreamingSite(
    pluginKey = "The Roku Channel",
    apps = listOf(
        // TODO: Validate
        StreamingApp(
            packageName = "com.roku.web.trc",
            appLink = { video ->
                lastPathSegmentOfVideoUrl(video.url)?.let { rokuContentId ->
                    "roku://trc/content/episode/$rokuContentId?action=play"
                }
            },
            playbackEndRules = {
                listOf(
                    P1MediaTitleChange(),
                )
            },
        ),
    ),
)
