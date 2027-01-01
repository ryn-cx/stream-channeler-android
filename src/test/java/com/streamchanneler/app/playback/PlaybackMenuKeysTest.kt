// TODO: Validate
package com.streamchanneler.app.playback

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// TODO: Validate
class PlaybackMenuKeysTest {
    // TODO: Validate
    private var isMonitoredVideoInFront = true
    // TODO: Validate
    private val chosenActions = mutableListOf<PlaybackMenuAction>()
    // TODO: Validate
    private var wasSwallowingKeyWhenActionRan = false
    // TODO: Validate
    private val playbackMenuKeys: PlaybackMenuKeys = PlaybackMenuKeys(
        canOpenMenu = { isMonitoredVideoInFront },
        findOfferedActions = { PlaybackMenuAction.entries },
        onMenuChanged = {},
        onActionChosen = ::recordChosenAction,
    )

    // TODO: Validate
    private fun recordChosenAction(chosenAction: PlaybackMenuAction) {
        chosenActions += chosenAction
        wasSwallowingKeyWhenActionRan = playbackMenuKeys.isSwallowingKey
    }

    // TODO: Validate
    /** Presses and releases the key, and returns whether the streaming app received both. */
    private fun pressReachesStreamingApp(keyCode: Int): Boolean {
        val isPressSwallowed = playbackMenuKeys.onKey(keyCode, isKeyDown = true)
        val isReleaseSwallowed = playbackMenuKeys.onKey(keyCode, isKeyDown = false)
        assertEquals(isPressSwallowed, isReleaseSwallowed)
        return !isPressSwallowed
    }

    // TODO: Validate
    @Test
    fun backOpensAndClosesTheMenuWithoutReachingTheStreamingApp() {
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_BACK))
        assertTrue(playbackMenuKeys.isMenuOpen)
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_BACK))
        assertFalse(playbackMenuKeys.isMenuOpen)
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_BACK))
        assertTrue(playbackMenuKeys.isMenuOpen)
    }

    // TODO: Validate
    @Test
    fun backReachesTheStreamingAppAfterMonitoringStops() {
        pressReachesStreamingApp(KeyEvent.KEYCODE_BACK)
        pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(listOf(PlaybackMenuAction.STOP_MONITORING), chosenActions)
        isMonitoredVideoInFront = false
        assertTrue(pressReachesStreamingApp(KeyEvent.KEYCODE_BACK))
    }

    // TODO: Validate
    @Test
    fun closeMenuIsTheLastButtonAndClosesTheMenu() {
        pressReachesStreamingApp(KeyEvent.KEYCODE_BACK)
        repeat(PlaybackMenuAction.entries.size) { pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_CENTER))
        assertEquals(listOf(PlaybackMenuAction.CLOSE_MENU), chosenActions)
        assertFalse(playbackMenuKeys.isMenuOpen)
    }

    // TODO: Validate
    @Test
    fun holdingBackOnlyOpensTheMenu() {
        repeat(3) {
            assertTrue(playbackMenuKeys.onKey(KeyEvent.KEYCODE_BACK, isKeyDown = true))
        }
        assertTrue(playbackMenuKeys.isMenuOpen)
    }

    // TODO: Validate
    @Test
    fun okRunsTheHighlightedActionAndClosesTheMenu() {
        pressReachesStreamingApp(KeyEvent.KEYCODE_BACK)
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_DOWN))
        assertFalse(pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_CENTER))
        assertEquals(listOf(PlaybackMenuAction.NEXT_EPISODE), chosenActions)
        assertTrue(wasSwallowingKeyWhenActionRan)
        assertFalse(playbackMenuKeys.isMenuOpen)
        assertFalse(playbackMenuKeys.isSwallowingKey)
    }

    // TODO: Validate
    @Test
    fun keysGoToTheStreamingAppWhileTheMenuIsClosed() {
        assertTrue(pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(pressReachesStreamingApp(KeyEvent.KEYCODE_DPAD_CENTER))
        isMonitoredVideoInFront = false
        assertTrue(pressReachesStreamingApp(KeyEvent.KEYCODE_BACK))
        assertFalse(playbackMenuKeys.isMenuOpen)
    }
}
