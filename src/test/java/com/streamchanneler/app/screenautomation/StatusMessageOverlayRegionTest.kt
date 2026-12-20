// TODO: Validate
package com.streamchanneler.app.screenautomation

import com.streamchanneler.app.profiles.P2RemoteButtonProfileScreen
import com.streamchanneler.app.profiles.P3RemoteButtonPinEntry
import com.streamchanneler.app.streamingapps.StreamingApp
import com.streamchanneler.app.streamingapps.StreamingApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// TODO: Validate
/**
 * Checks that [StatusMessageOverlay.SCREEN_REGION] does not cover text that is read on a screen that is not shown over
 * a video. Only the profile screen and the PIN screen are checked, because the status message is shown while they are
 * read.
 *
 * Text that is read over a video is left out on purpose: the skip buttons, the next episode autoplay cancel buttons
 * such as Peacock's "WATCH CREDITS", and the automatically closed menus. The status message is not shown while the
 * player buttons are pressed, and Peacock's "WATCH CREDITS" button is inside the region.
 */
class StatusMessageOverlayRegionTest {
    // TODO: Validate
    @Test
    fun noScreenShownWithoutAVideoIsRecognisedByTextUnderTheStatusMessage() {
        val regionsCoveredByStatusMessage = StreamingApps.all.flatMap { streamingApp ->
            regionsReadWithoutAVideo(streamingApp)
                .filter { (_, screenRegion) -> screenRegion.overlaps(StatusMessageOverlay.SCREEN_REGION) }
                .map { (screenName, screenRegion) -> "${streamingApp.packageName} $screenName $screenRegion" }
        }
        assertEquals(emptyList<String>(), regionsCoveredByStatusMessage)
    }

    // TODO: Validate
    @Test
    fun someRegionsReadWithoutAVideoAreChecked() {
        // Makes sure the first test does not pass only because it found no regions to check.
        assertTrue(StreamingApps.all.flatMap(::regionsReadWithoutAVideo).isNotEmpty())
    }

    // TODO: Validate
    private fun regionsReadWithoutAVideo(streamingApp: StreamingApp): List<Pair<String, ScreenRegion>> {
        val profileScreenRegion = when (
            val profileScreenSignature = (streamingApp.profileScreen as? P2RemoteButtonProfileScreen)?.profileScreenSignature
        ) {
            is TextScreenSignature -> profileScreenSignature.textRegion
            is SavedProfileNameScreenSignature -> profileScreenSignature.profileNameRegion
            null -> null
        }
        val pinScreenRegion = (streamingApp.pinEntry as? P3RemoteButtonPinEntry)?.pinScreenSignature?.textRegion
        return listOfNotNull(
            profileScreenRegion?.let { "profile screen" to it },
            pinScreenRegion?.let { "PIN screen" to it },
        )
    }

    // TODO: Validate
    private fun ScreenRegion.overlaps(otherScreenRegion: ScreenRegion): Boolean =
        left <= otherScreenRegion.right && otherScreenRegion.left <= right &&
            top <= otherScreenRegion.bottom && otherScreenRegion.top <= bottom
}
