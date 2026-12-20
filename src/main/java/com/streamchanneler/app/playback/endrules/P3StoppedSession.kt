// TODO: Validate
package com.streamchanneler.app.playback.endrules

import com.streamchanneler.app.playback.MediaState

// TODO: Validate
class P3StoppedSession : PlaybackEndRule {
    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? =
        if (playbackEndCheck.observation.playbackStatus == MediaState.STOPPED) true else null

    // TODO: Validate
    override fun hasVideoEndedWithoutSession(now: Long): Boolean? = true
}
