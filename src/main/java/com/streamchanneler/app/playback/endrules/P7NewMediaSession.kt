// TODO: Validate
package com.streamchanneler.app.playback.endrules

import android.media.session.MediaSession
import com.streamchanneler.app.playback.MediaSessionObservation

// TODO: Validate
/** The video has ended when the app replaces its media session. */
class P7NewMediaSession : PlaybackEndRule {
    // TODO: Validate
    private var startedSessionToken: MediaSession.Token? = null

    // TODO: Validate
    override fun onPlaybackStarted(now: Long, observation: MediaSessionObservation) {
        startedSessionToken = observation.sessionToken
    }

    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? =
        if (playbackEndCheck.observation.sessionToken != startedSessionToken) true else null
}
