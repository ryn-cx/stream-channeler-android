// TODO: Validate
package com.streamchanneler.app.playback.endrules

import com.streamchanneler.app.playback.MediaSessionObservation
import com.streamchanneler.app.playback.MediaState

// TODO: Validate
class P3StoppedSession(val detectsBriefStops: Boolean = false) : PlaybackEndRule {
    // TODO: Validate
    private var stoppedStateReportCountAtPlaybackStart = 0

    // TODO: Validate
    override fun onPlaybackStarted(now: Long, observation: MediaSessionObservation) {
        stoppedStateReportCountAtPlaybackStart = observation.stoppedStateReportCount
    }

    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? {
        val observation = playbackEndCheck.observation
        val hadBriefStop = detectsBriefStops && observation.stoppedStateReportCount > stoppedStateReportCountAtPlaybackStart
        return if (observation.playbackStatus == MediaState.STOPPED || hadBriefStop) true else null
    }

    // TODO: Validate
    override fun hasVideoEndedWithoutSession(now: Long): Boolean? = true
}
