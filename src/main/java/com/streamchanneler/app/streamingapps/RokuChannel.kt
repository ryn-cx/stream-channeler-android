package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.PlayerViewWithoutMediaSession
import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P4OnScreenElementAppears
import com.streamchanneler.app.screenautomation.TextOnScreen
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
private const val PACKAGE_NAME = "com.roku.web.trc"

// TODO: Validate
val rokuChannelSite = StreamingSite(
    pluginKey = "The Roku Channel",
    apps = listOf(
        // TODO: Validate
        StreamingApp(
            packageName = PACKAGE_NAME,
            isSupportedDevice = ::isTelevision,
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
        // TODO: Validate
        // The phone app, which is a different app with the same package name.
        StreamingApp(
            packageName = PACKAGE_NAME,
            isSupportedDevice = ::isNotTelevision,
            // The link only opens the video's page, so the viewer has to press "Watch now".
            appLink = { video ->
                lastPathSegmentOfVideoUrl(video.url)?.let { rokuContentId ->
                    "https://app.mobile.roku.com/rokuapp/content/episode/$rokuContentId"
                }
            },
            playerWithoutMediaSession = PlayerViewWithoutMediaSession(ViewIdOnScreen(viewId = "player_view")),
            playbackEndRules = {
                listOf(
                    // The player shows its "Now Playing" loading screen, sometimes for only half a second, before it
                    // plays another video.
                    P4OnScreenElementAppears(
                        ViewIdOnScreen(viewId = "splash_include"),
                        checkWhilePaused = true,
                        checkInterval = 200L,
                        // The sound of a new video starts while this loading screen is still showing.
                        ignoresElementShownAtStart = true,
                    ),
                )
            },
            nextEpisodeCard = NextEpisodeCard(shownElement = TextOnScreen("Up Next:")),
        ),
    ),
)
