// TODO: Validate
package com.streamchanneler.app.playback.endrules

import com.streamchanneler.app.playback.MediaSessionObservation

// TODO: Validate
class P1MediaTitleChange(val detectsBriefTitles: Boolean = false) : PlaybackEndRule {
    // TODO: Validate
    private var startedMediaTitle: String? = null

    // YouTube sometimes starts playing a video, then immediately stops and asks for the user's profile, which
    // changes the media title before the real video plays. startedPlayingAt is used to wait for a video to play for a
    // specific amount of time before it will be considered started.
    // TODO: Validate
    override fun onPlaybackStarted(now: Long, observation: MediaSessionObservation) {
        startedMediaTitle = observation.mediaTitle
    }

    // TODO: Validate
    override fun hasVideoEnded(playbackEndCheck: PlaybackEndCheck): Boolean? {
        val observedMediaTitle = playbackEndCheck.observation.mediaTitle ?: return null
        val knownStartedMediaTitle = startedMediaTitle
        if (knownStartedMediaTitle == null) {
            startedMediaTitle = observedMediaTitle
            return null
        }
        return if (observedMediaTitle != knownStartedMediaTitle) true else null
    }
}
