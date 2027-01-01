// TODO: Validate
package com.streamchanneler.app.playback

import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

// TODO: Validate
/**
 * Counts how often the watched media session reported that it stopped.
 *
 * PlaybackMonitor reads the session every 100 ms, which can miss a shorter stop, so this class listens for stops instead.
 */
class StoppedStateReportCounter {
    // TODO: Validate
    private val mainHandler = Handler(Looper.getMainLooper())

    // TODO: Validate
    private var listenedMediaController: MediaController? = null

    // TODO: Validate
    private var stoppedStateReportCount = 0

    // TODO: Validate
    private val stoppedStateCallback = object : MediaController.Callback() {
        // TODO: Validate
        override fun onPlaybackStateChanged(playbackState: PlaybackState?) {
            if (mediaStateOfPlaybackState(playbackState) == MediaState.STOPPED) stoppedStateReportCount++
        }
    }

    // TODO: Validate
    fun observationWithStoppedStateReportCount(
        observedController: MediaController,
        observation: MediaSessionObservation,
    ): MediaSessionObservation {
        if (observedController.sessionToken != listenedMediaController?.sessionToken) {
            stop()
            observedController.registerCallback(stoppedStateCallback, mainHandler)
            listenedMediaController = observedController
        }
        return observation.copy(stoppedStateReportCount = stoppedStateReportCount)
    }

    // TODO: Validate
    fun stop() {
        listenedMediaController?.unregisterCallback(stoppedStateCallback)
        listenedMediaController = null
        stoppedStateReportCount = 0
    }
}
