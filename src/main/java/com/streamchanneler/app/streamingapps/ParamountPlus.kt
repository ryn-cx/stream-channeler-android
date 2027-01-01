package com.streamchanneler.app.streamingapps

import android.view.KeyEvent
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.profiles.P1AccessibilityClickedProfileScreen
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.screenautomation.ContentDescriptionOnScreen
import com.streamchanneler.app.screenautomation.PressedWithOkButton
import com.streamchanneler.app.screenautomation.TextScreenSignature
import com.streamchanneler.app.screenautomation.ScreenRegion
import com.streamchanneler.app.screenautomation.ViewIdAndTextOnScreen
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
private const val PHONE_PACKAGE_NAME = "com.cbs.app"

// TODO: Validate
// The phone app opens its home page for a movie's own link, but it plays the movie from a link to an episode.
private fun phoneAppLink(video: GuideVideo): String =
    addWwwToUrl(video.url).replace("/movies/video/", "/shows/video/")

// TODO: Validate
val paramountPlusSite = StreamingSite(
    pluginKey = "Paramount+",
    apps = listOf(
        StreamingApp(
            packageName = "com.cbs.ott",
            appLink = { video -> addWwwToUrl(video.url) },
            // Paramount+ fails to open a link when it is already running.
            isClosedBeforeOpeningLinks = true,
            playbackEndRules = { listOf(P1MediaTitleChange()) },
            skipIntroButton = PressedWithOkButton(
                ViewIdAndTextOnScreen(
                    viewId = "com.cbs.ott:id/btnSkipIntro",
                    viewText = "SKIP INTRO"
                )
            ),
            skipRecapButton = PressedWithOkButton(
                ViewIdAndTextOnScreen(
                    viewId = "com.cbs.ott:id/btnSkipIntro",
                    viewText = "SKIP RECAP"
                )
            ),
            skipAdButton = PressedWithOkButton(ContentDescriptionOnScreen(Regex("^Skip$"))),
            nextEpisodeCard = NextEpisodeCard(
                shownElement = ViewIdOnScreen(viewId = "com.cbs.ott:id/nextEpsBtn"),
                autoplayCancelKeyCodes = listOf(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER),
            ),
            profileScreen = P2RemoteButtonProfileScreen(
                profileScreenSignature = TextScreenSignature(
                    shownText = "Who's Watching?",
                    textRegion = ScreenRegion(200, 40, 600, 240),
                ),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = PHONE_PACKAGE_NAME,
            appLink = ::phoneAppLink,
            playerWithoutMediaSession = paramountPhonePlayer(PHONE_PACKAGE_NAME),
            playbackEndRules = { paramountPhonePlaybackEndRules(PHONE_PACKAGE_NAME) },
            nextEpisodeCard = NextEpisodeCard(shownElement = ViewIdOnScreen(viewId = "$PHONE_PACKAGE_NAME:id/videoPlayerEndCardFrame")),
            skipIntroButton = ViewIdAndTextOnScreen(viewId = "$PHONE_PACKAGE_NAME:id/btnSkipIntro", viewText = "SKIP"),
            skipAdButton = ContentDescriptionOnScreen(Regex("^Skip$")),
            profileScreen = P1AccessibilityClickedProfileScreen(
                profileNameFromDescription = Regex("""^(?!(?:Add Profile|Edit Profiles)$)(.+)$"""),
                // The description of a profile is only its name, so described buttons on other screens would match too.
                profileScreenViewId = "profile_avatar",
            ),
        ),
    ),
)
