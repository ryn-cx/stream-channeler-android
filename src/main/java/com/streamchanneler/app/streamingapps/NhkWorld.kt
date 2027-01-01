package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.PlayerActivityWithoutMediaSession
import com.streamchanneler.app.playback.endrules.P4OnScreenElementAppears
import com.streamchanneler.app.screenautomation.ViewIdAndTextOnScreen

private const val TV_PACKAGE_NAME = "jp.or.nhk.nhkworld.tv"

// TODO: Validate
val nhkWorldSite = StreamingSite(
    pluginKey = "NHK World",
    apps = listOf(
        StreamingApp(
            packageName = TV_PACKAGE_NAME,
            // The phone app has the same package name, but it can't open a video from a link.
            isSupportedDevice = ::isTelevision,
            appLink = { video ->
                lastPathSegmentOfVideoUrl(video.url)?.let { videoEpisodeId ->
                    "intent:#Intent;component=$TV_PACKAGE_NAME/$TV_PACKAGE_NAME.ui.MainActivity;" +
                            "S.VideoEpisodeId=$videoEpisodeId;end"
                }
            },
            playerWithoutMediaSession = PlayerActivityWithoutMediaSession(
                playerActivityClassName = "$TV_PACKAGE_NAME.ui.player.VodPlayerActivity",
            ),
            playbackEndRules = {
                listOf(
                    P4OnScreenElementAppears(
                        ViewIdAndTextOnScreen(viewId = "$TV_PACKAGE_NAME:id/current_time", viewText = "--"),
                        checkWhilePaused = true,
                    ),
                )
            },
        ),
    ),
)
