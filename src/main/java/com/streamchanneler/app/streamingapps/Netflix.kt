package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.P5PositionReset
import com.streamchanneler.app.playback.endrules.P6ReachedReportedEnd
import com.streamchanneler.app.profiles.P1AccessibilityClickedProfileScreen
import com.streamchanneler.app.profiles.P1PinFieldOnScreen
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.profiles.P3RemoteButtonPinEntry
import com.streamchanneler.app.profiles.PinKeypad
import com.streamchanneler.app.profiles.ProfileList
import com.streamchanneler.app.profiles.ProfileListDirection
import com.streamchanneler.app.screenautomation.ViewIdOnScreen
import com.streamchanneler.app.screenautomation.ViewIdWithTextInsideOnScreen

// Netflix sucks, it basically needs to be navigated blindly.
// The PIN field's view ID is a number that can change between versions, so the PIN screen is recognised by its text.
// TODO: Validate
private val phonePinEntry = P1PinFieldOnScreen { windowNodes ->
    val isOnPinScreen = windowNodes.any { windowNode -> windowNode.text?.toString() == "Enter your PIN to access this profile." }
    if (isOnPinScreen) windowNodes.firstOrNull { windowNode -> windowNode.isEditable } else null
}

// TODO: Validate
val netflixSite = StreamingSite(
    pluginKey = "Netflix",
    apps = listOf(
        StreamingApp(
            packageName = "com.netflix.ninja",
            // Magic parameter that is required for some reason.
            launchExtras = mapOf("source" to "30"),
            appLink = { video -> addWwwToUrl(video.url) },
            // Netflix really just sucks.
            playbackEndRules = { listOf(P5PositionReset()) },
            profileScreen = P2RemoteButtonProfileScreen(profileList = ProfileList(ProfileListDirection.TOP_TO_BOTTOM)),
            pinEntry = P3RemoteButtonPinEntry(
                typesPinWithNumberKeys = true,
                pinKeypad = PinKeypad(listOf("123", "456", "789", "0")),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = "com.netflix.mediaclient",
            appLink = { video -> addWwwToUrl(video.url) },
            playbackEndRules = {
                listOf(
                    // The next episode started.
                    P1MediaTitleChange(),
                    // Nothing plays next after a movie or the last episode of a series. The session then keeps reporting
                    // that the video is playing, with a position that stays at the reported length.
                    P6ReachedReportedEnd(),
                )
            },
            // Netflix skips the credits and starts the next episode unless "Watch Credits" is pressed.
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "PostPlayNextEpisodicSeamless"),
                autoplayCancelButtons = listOf(ViewIdOnScreen(viewId = "WatchCreditsButtonTestTag")),
            ),
            skipIntroButton = ViewIdWithTextInsideOnScreen(viewId = "skipCreditsButtonTestTag", textInsideView = "SKIP INTRO"),
            skipRecapButton = ViewIdWithTextInsideOnScreen(viewId = "skipCreditsButtonTestTag", textInsideView = "SKIP RECAP"),
            profileScreen = P1AccessibilityClickedProfileScreen(
                profileNameFromDescription = Regex("""^\d+ of \d+ items\. (?!Edit profiles\.$)(.+?)\.(?: PIN protected\.)?$"""),
                // Netflix zooms its profiles in one after another, so the tops of the profiles in one row are a few pixels
                // apart when the profile screen opens.
                hasUnevenProfileRows = true,
            ),
            pinEntry = phonePinEntry,
        ),
    ),
)

