// TODO: Validate
package com.streamchanneler.app.playback.endrules

import com.streamchanneler.app.playback.MediaState
import com.streamchanneler.app.screenautomation.OnScreenElement
import com.streamchanneler.app.screenautomation.findOnScreenElementInActiveWindow

// TODO: Validate
class P4OnScreenElementAppears(
    private val onScreenElement: OnScreenElement,
    private val checkWhilePaused: Boolean = false,
    private val isOnScreenElementShowing: (packageName: String, onScreenElement: OnScreenElement) -> Boolean =
        { packageName, shownOnScreenElement -> findOnScreenElementInActiveWindow(packageName, shownOnScreenElement) != null },
) : PlaybackEndRule {
    private var lastOnScreenElementCheckAt: Long? = null

    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? {
        val observation = playbackEndCheck.observation
        val isStatusChecked = observation.playbackStatus == MediaState.PLAYING ||
            observation.playbackStatus == MediaState.STOPPED ||
            (checkWhilePaused && observation.playbackStatus == MediaState.PAUSED)
        if (!isStatusChecked) return null
        val previousOnScreenElementCheckAt = lastOnScreenElementCheckAt
        if (previousOnScreenElementCheckAt != null && playbackEndCheck.now - previousOnScreenElementCheckAt < ON_SCREEN_ELEMENT_CHECK_INTERVAL) {
            return null
        }
        lastOnScreenElementCheckAt = playbackEndCheck.now
        return if (isOnScreenElementShowing(observation.packageName, onScreenElement)) true else null
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val ON_SCREEN_ELEMENT_CHECK_INTERVAL = 1_000L
    }
}
