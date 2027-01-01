package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.playback.endrules.P6ReachedReportedEnd
import com.streamchanneler.app.profiles.P1AccessibilityClickedProfileScreen
import com.streamchanneler.app.profiles.P1PinFieldOnScreen
import com.streamchanneler.app.profiles.PinKeypad
import com.streamchanneler.app.profiles.P3RemoteButtonPinEntry
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.screenautomation.ContentDescriptionOnScreen
import com.streamchanneler.app.screenautomation.TextScreenSignature
import com.streamchanneler.app.screenautomation.ScreenRegion
import com.streamchanneler.app.screenautomation.ScreenshotButton
import com.streamchanneler.app.screenautomation.ViewIdOnScreen
import com.streamchanneler.app.screenautomation.childNodes

private val pinFieldFromDescription = Regex("""^Enter a \d+-digit code\.$""")

// The PIN field does not have a view ID, but a view inside it describes it.
// TODO: Validate
private val phonePinEntry = P1PinFieldOnScreen { windowNodes ->
    windowNodes.firstOrNull { windowNode ->
        windowNode.isEditable && windowNode.childNodes.any { childNode ->
            childNode.contentDescription?.let(pinFieldFromDescription::matches) == true
        }
    }
}

// TODO: Validate
val hboMaxSite = StreamingSite(
    pluginKey = "HBO Max",
    apps = listOf(
        StreamingApp(
            packageName = "com.wbd.stream",
            isSupportedDevice = ::isTelevision,
            playbackEndRules = {
                listOf(
                    P1MediaTitleChange(),
                    // P1MediaTitleChange would technically work for the last episode of a series and movies but there
                    // is a long delay because a page displays suggestions for a while before auto playing the top
                    // suggestion. So detecting the stopped session is a better user experience.
                    // P2MediaIdChange does not work because HBO Max does not use media ID.
                    P3StoppedSession(),
                )
            },
            // This is displayed when the credits start but does not automatically do anything so nothing needs to be
            // done. 
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "com.wbd.stream:id/up_next_root"),
            ),
            skipIntroButton = ScreenshotButton("Skip Intro"),
            profileScreen = P2RemoteButtonProfileScreen(
                profileScreenSignature = TextScreenSignature(
                    shownText = "Who's Watching?",
                    textRegion = ScreenRegion(700, 150, 1219, 239),
                ),
            ),
            pinEntry = P3RemoteButtonPinEntry(
                pinScreenSignature = TextScreenSignature(
                    shownText = "Enter Your Profile PIN",
                    textRegion = ScreenRegion(645, 150, 1274, 214),
                ),
                pinKeypad = PinKeypad(listOf("123", "456", "789", " 0")),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = "com.wbd.stream",
            isSupportedDevice = ::isNotTelevision,
            // HBO Max opens its home page instead of the video after a profile is picked.
            isLinkReopenedAfterProfilePicked = true,
            playbackEndRules = {
                listOf(
                    // The next episode started.
                    P1MediaTitleChange(),
                    // Nothing plays next after a movie or the last episode of a series. The session then keeps reporting
                    // that the video is playing, with a position that stays at the reported length.
                    P6ReachedReportedEnd(),
                )
            },
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "com.wbd.stream:id/up_next_root"),
            ),
            skipIntroButton = ContentDescriptionOnScreen(Regex("^Skip Intro, Button$")),
            skipRecapButton = ContentDescriptionOnScreen(Regex("^Skip Recap, Button$")),
            profileScreen = P1AccessibilityClickedProfileScreen(
                profileNameFromDescription = Regex("""^(.+), Profile(?: Requires PIN to enter,)? Button"""),
            ),
            pinEntry = phonePinEntry,
        ),
    ),
)
