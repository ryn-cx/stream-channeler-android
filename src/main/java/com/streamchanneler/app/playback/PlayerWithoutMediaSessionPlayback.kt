// TODO: Validate
package com.streamchanneler.app.playback

import android.media.AudioAttributes
import android.media.AudioManager
import com.streamchanneler.app.screenautomation.ForegroundActivityTracker
import com.streamchanneler.app.screenautomation.OnScreenElement
import com.streamchanneler.app.screenautomation.ScreenAutomationService
import com.streamchanneler.app.screenautomation.findOnScreenElementInActiveWindow

// TODO: Validate
sealed interface PlayerWithoutMediaSession

// TODO: Validate
data class PlayerActivityWithoutMediaSession(val playerActivityClassName: String) : PlayerWithoutMediaSession

// TODO: Validate
/**
 * A player that is recognised by a view that shows for as long as the player is open.
 *
 * Android combines the window changes that happen within the accessibility service's notification timeout, so the service
 * does not always hear that a player's activity opened.
 */
data class PlayerViewWithoutMediaSession(val playerView: OnScreenElement) : PlayerWithoutMediaSession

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
            !isPlayerOpen(packageName, playerWithoutMediaSession) -> MediaState.STOPPED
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
    private fun isPlayerOpen(packageName: String, playerWithoutMediaSession: PlayerWithoutMediaSession): Boolean =
        when (playerWithoutMediaSession) {
            is PlayerActivityWithoutMediaSession ->
                foregroundActivityTracker.lastActivityClassName(packageName) == playerWithoutMediaSession.playerActivityClassName
            is PlayerViewWithoutMediaSession ->
                findOnScreenElementInActiveWindow(packageName, playerWithoutMediaSession.playerView) != null
        }

    // TODO: Validate
    private fun isMediaSoundPlaying(): Boolean =
        audioManager.activePlaybackConfigurations.any { audioPlaybackConfiguration ->
            audioPlaybackConfiguration.audioAttributes.usage == AudioAttributes.USAGE_MEDIA
        }
}
