package com.streamchanneler.app.streamingapps

import android.view.KeyEvent
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.playback.endrules.P5PositionReset
import com.streamchanneler.app.profiles.P1AccessibilityClickedProfileScreen
import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.screenautomation.ScreenRegion
import com.streamchanneler.app.screenautomation.ScreenshotButton
import com.streamchanneler.app.screenautomation.ScreenshotMenu
import com.streamchanneler.app.screenautomation.TextScreenSignature
import com.streamchanneler.app.screenautomation.ViewIdAndTextOnScreen
import com.streamchanneler.app.screenautomation.ViewIdOnScreen

// TODO: Validate
val huluSite = StreamingSite(
    pluginKey = "Hulu",
    apps = listOf(
        StreamingApp(
            packageName = "com.hulu.livingroomplus",
            appLink = { video ->
                lastPathSegmentOfVideoUrl(video.url)?.let { huluContentId -> "hulu://video/?contentId=$huluContentId&play=true" }
            },
            isClosedBeforeOpeningLinks = true,
            playbackEndRules = {
                listOf(
                    // P1MediaTitleChange and P2MediaIdChange do not work because Hulu does not use a media title or
                    // media ID.
                    P3StoppedSession(),
                )
            },
            skipIntroButton = ScreenshotButton("SKIP INTRO"),
            skipRecapButton = ScreenshotButton("SKIP RECAP"),
            nextEpisodeAutoplayCancelButtonsInScreenshots = listOf(
                // Displayed at the end of a series or movie.
                ScreenshotButton(
                    buttonText = "More to Watch",
                    keyCodesToPress = listOf(KeyEvent.KEYCODE_BACK),
                    // "More to Watch" text is also displayed on the screen if you click keypad down while a video is
                    // playing so it needs to specifically detect the one shown when a video is near its end.
                    textRegion = ScreenRegion(100, 330, 400, 460),
                ),
                // Displayed at the end of an episode in the middle of a series.
                ScreenshotButton(
                    buttonText = "WATCH CREDITS",
                    keyCodesToPress = listOf(KeyEvent.KEYCODE_BACK),
                ),
            ),
            profileScreen = P2RemoteButtonProfileScreen(
                profileScreenSignature = TextScreenSignature(
                    shownText = "Who's watching?",
                    textRegion = ScreenRegion(100, 72, 1799, 144),
                ),
            ),
            automaticallyClosedMenus = listOf(
                ScreenshotMenu(
                    menuSignature = TextScreenSignature(
                        shownText = "We're having trouble playing this",
                        textRegion = ScreenRegion(100, 320, 1240, 430),
                    ),
                ),
            ),
        ),
        // TODO: Validate
        // The phone app.
        StreamingApp(
            packageName = "com.hulu.plus",
            appLink = { video -> addWwwToUrl(video.url) },
            // The media session never has a title or a media ID, and it keeps playing when the next video starts. Hulu always
            // plays something else afterwards, even after a movie or the last episode of a series.
            playbackEndRules = { listOf(P5PositionReset()) },
            nextEpisodeCard = NextEpisodeCard(shownElement = ViewIdOnScreen(viewId = "com.hulu.plus:id/end_card_timer")),
            skipIntroButton = ViewIdAndTextOnScreen(viewId = "com.hulu.plus:id/skip_intro_button", viewText = "SKIP INTRO"),
            skipRecapButton = ViewIdAndTextOnScreen(viewId = "com.hulu.plus:id/skip_intro_button", viewText = "SKIP RECAP"),
            profileScreen = P1AccessibilityClickedProfileScreen(
                profileNameFromDescription = Regex("""^(?!Add New Profile$)(.+) Profile$"""),
            ),
        ),
    ),
)
