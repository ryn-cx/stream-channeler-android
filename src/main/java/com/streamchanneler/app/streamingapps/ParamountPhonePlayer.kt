// TODO: Validate
package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.PlayerViewWithoutMediaSession
import com.streamchanneler.app.playback.endrules.P4OnScreenElementAppears
import com.streamchanneler.app.playback.endrules.PlaybackEndRule
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// Paramount uses the same video player in the phone apps of Paramount+ and Pluto TV.

// TODO: Validate
fun paramountPhonePlayer(packageName: String) =
    PlayerViewWithoutMediaSession(ViewIdOnScreen(viewId = "$packageName:id/videoPlayerMainRoot"))

// TODO: Validate
fun paramountPhonePlaybackEndRules(packageName: String): List<PlaybackEndRule> = listOf(
    // The player shows this view for about half a second before it plays another video.
    P4OnScreenElementAppears(
        ViewIdOnScreen(viewId = "$packageName:id/playerLoading"),
        checkWhilePaused = true,
        checkInterval = 200L,
    ),
)
