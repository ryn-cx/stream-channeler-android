package com.streamchanneler.app.streamingapps

import android.view.KeyEvent
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.screenautomation.PressedWithOkButton
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

val plexSite = StreamingSite(
    pluginKey = "Plex",
    apps = listOf(
        StreamingApp(
            packageName = "com.plexapp.android",
            // An end screen is always show before the next video is autoplayed.
            playbackEndRules = { listOf(P3StoppedSession()) },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "player-postplay-next"),
                autoplayCancelKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_LEFT),
            ),
            skipCreditsButton = PressedWithOkButton(ViewIdOnScreen(viewId = "player-marker-credits-button")),
        ),
    ),
)
