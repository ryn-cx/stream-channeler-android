// TODO: Validate
package com.streamchanneler.app.playback.endrules

import com.streamchanneler.app.playback.MediaState

// TODO: Validate
/** The video has ended when its position stays at the end of the length that the app reports for the video. */
class P6ReachedReportedEnd(private val endsWhenPausedNearEnd: Boolean = false) : PlaybackEndRule {
    // TODO: Validate
    private var playingAtEndSince: Long? = null

    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? {
        val observation = playbackEndCheck.observation
        val reportedDuration = observation.duration ?: return null
        if (endsWhenPausedNearEnd && observation.playbackStatus == MediaState.PAUSED) {
            return if (observation.position >= reportedDuration - LONGEST_TIME_LEFT_WHEN_PAUSED) true else null
        }
        if (observation.playbackStatus != MediaState.PLAYING || observation.position < reportedDuration) {
            playingAtEndSince = null
            return null
        }
        val stayedAtEndSince = playingAtEndSince ?: playbackEndCheck.now.also { playingAtEndSince = it }
        return if (playbackEndCheck.now - stayedAtEndSince >= SHORTEST_STAY_AT_END) true else null
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val LONGEST_TIME_LEFT_WHEN_PAUSED = 2_000L

        // TODO: Validate
        const val SHORTEST_STAY_AT_END = 2_000L
    }
}
