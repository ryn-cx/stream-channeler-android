package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.profiles.P3RemoteButtonPinEntry
import com.streamchanneler.app.profiles.PinKeypad
import com.streamchanneler.app.screenautomation.ScreenRegion
import com.streamchanneler.app.screenautomation.TextScreenSignature

// TODO: Validate
val youTubeSite = StreamingSite(
    pluginKey = "YouTube",
    apps = listOf(
        StreamingApp(
            packageName = "com.google.android.youtube.tv",
            isLinkReopenedAfterProfilePicked = true,
            playbackStartConfirmationTime = 5_000L,
            playbackEndRules = {
                listOf(
                    // YouTube is slow to update the title for some reason so it needs a small wait.
                    P1MediaTitleChange(),
                )
            },
            profileScreen = P2RemoteButtonProfileScreen(
                profileScreenSignature = TextScreenSignature(
                    shownText = "Watch as guest",
                    textRegion = ScreenRegion(843, 880, 1077, 983),
                ),
            ),
            // The keypad is three rows of 1 to 9 with the 0 under the 7, and focus starts on 1.
            pinEntry = P3RemoteButtonPinEntry(
                pinScreenSignature = TextScreenSignature(
                    shownText = "Enter your code",
                    textRegion = ScreenRegion(90, 360, 720, 460),
                ),
                pinKeypad = PinKeypad(listOf("123", "456", "789", "0")),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = "com.google.android.youtube",
            // The session stops before the "Up next in 8" countdown, so the next video never has to be detected.
            playbackEndRules = { listOf(P3StoppedSession()) },
        ),
    ),
)
