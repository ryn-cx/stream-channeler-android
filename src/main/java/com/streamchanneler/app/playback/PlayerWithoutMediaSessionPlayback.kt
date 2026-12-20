// TODO: Validate
package com.streamchanneler.app.playback

import android.media.AudioAttributes
import android.media.AudioManager
import com.streamchanneler.app.screenautomation.ForegroundActivityTracker
import com.streamchanneler.app.screenautomation.ScreenAutomationService

// TODO: Validate
data class PlayerWithoutMediaSession(val playerActivityClassName: String)

// TODO: Validate
class PlayerWithoutMediaSessionPlayback(
    private val foregroundActivityTracker: ForegroundActivityTracker,
    private val audioManager: AudioManager,
) {
    // TODO: Validate
    fun mediaSessionObservationOfPlayer(packageName: String, playerWithoutMediaSession: PlayerWithoutMediaSession): MediaSessionObservation? {
        val observedForegroundPackageName = ScreenAutomationService.foregroundPackageName ?: return null
        val observedPlaybackStatus = when {
            observedForegroundPackageName != packageName -> MediaState.PAUSED
            foregroundActivityTracker.lastActivityClassName(packageName) != playerWithoutMediaSession.playerActivityClassName -> MediaState.STOPPED
            isMediaSoundPlaying() -> MediaState.PLAYING
            else -> MediaState.PAUSED
        }

        return MediaSessionObservation(
            packageName = packageName,
            playbackStatus = observedPlaybackStatus,
            position = 0L,
            duration = null,
            mediaTitle = null,
            playbackSpeed = if (observedPlaybackStatus == MediaState.PLAYING) 1f else 0f,
        )
    }

    // TODO: Validate
    private fun isMediaSoundPlaying(): Boolean =
        audioManager.activePlaybackConfigurations.any { audioPlaybackConfiguration ->
            audioPlaybackConfiguration.audioAttributes.usage == AudioAttributes.USAGE_MEDIA
        }
}
