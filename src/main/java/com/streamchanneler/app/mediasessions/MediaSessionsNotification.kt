// TODO: Validate
package com.streamchanneler.app.mediasessions

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import com.streamchanneler.app.R
import com.streamchanneler.app.playback.MediaSessionObservation
import com.streamchanneler.app.playback.MediaState
import com.streamchanneler.app.playback.mediaSessionObservationOfController

// TODO: Validate
/** A silent notification for debugging that lists every active media session and updates once a second. */
class MediaSessionsNotification(private val context: Context, private val mediaSessions: MediaSessions) {
    // TODO: Validate
    private val mainHandler = Handler(Looper.getMainLooper())

    // TODO: Validate
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    // TODO: Validate
    private val updateNotificationRunnable = object : Runnable {
        // TODO: Validate
        override fun run() {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(mediaSessions.activeMediaControllers()))
            mainHandler.postDelayed(this, UPDATE_INTERVAL)
        }
    }

    // TODO: Validate
    fun start() {
        // Low importance keeps the notification silent but still shows its icon in the status bar.
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Media sessions (debugging)", NotificationManager.IMPORTANCE_LOW),
        )
        mainHandler.removeCallbacks(updateNotificationRunnable)
        mainHandler.post(updateNotificationRunnable)
    }

    // TODO: Validate
    fun stop() {
        mainHandler.removeCallbacks(updateNotificationRunnable)
        notificationManager.cancel(NOTIFICATION_ID)
    }

    // TODO: Validate
    private fun buildNotification(activeMediaControllers: List<MediaController>?): Notification {
        val mediaSessionDescriptions = activeMediaControllers.orEmpty().map(::describeMediaSession)
        val notificationTitle = when {
            activeMediaControllers == null -> "Notification access is off"
            mediaSessionDescriptions.isEmpty() -> "No media sessions"
            else -> mediaSessionDescriptions.first().lineSequence().first()
        }
        // The title already shows the first line of the first media session.
        val notificationText = mediaSessionDescriptions.joinToString("\n\n").substringAfter("\n", "")
        // Android lists the media session that is most likely in use first, so the icon shows that session's state.
        val firstMediaState = activeMediaControllers?.firstOrNull()?.let { mediaSessionObservationOfController(it).playbackStatus }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(
                when (firstMediaState) {
                    MediaState.PLAYING, MediaState.BUFFERING -> android.R.drawable.ic_media_play
                    MediaState.PAUSED -> android.R.drawable.ic_media_pause
                    MediaState.STOPPED, null -> R.drawable.ic_media_stop
                },
            )
            .setContentTitle(notificationTitle)
            .setContentText(notificationText)
            .setStyle(Notification.BigTextStyle().bigText(notificationText))
            .setShowWhen(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    // TODO: Validate
    private fun describeMediaSession(mediaController: MediaController): String {
        val observation = mediaSessionObservationOfController(mediaController)
        return listOf(
            "${describePlaybackState(mediaController.playbackState)} · ${describePosition(observation)}",
            observation.mediaTitle ?: "No title",
            observation.packageName,
        ).joinToString("\n")
    }

    // TODO: Validate
    private fun describePosition(observation: MediaSessionObservation): String {
        val formattedPosition = DateUtils.formatElapsedTime(observation.position / DateUtils.SECOND_IN_MILLIS)
        val duration = observation.duration ?: return formattedPosition
        return "$formattedPosition / ${DateUtils.formatElapsedTime(duration / DateUtils.SECOND_IN_MILLIS)}"
    }

    // TODO: Validate
    /** Name the exact state that the app reported, because MediaState counts several different states as stopped. */
    private fun describePlaybackState(playbackState: PlaybackState?): String = when (playbackState?.state) {
        null -> "NO STATE"
        PlaybackState.STATE_NONE -> "NONE"
        PlaybackState.STATE_STOPPED -> "STOPPED"
        PlaybackState.STATE_PAUSED -> "PAUSED"
        PlaybackState.STATE_PLAYING -> "PLAYING"
        PlaybackState.STATE_FAST_FORWARDING -> "FAST FORWARDING"
        PlaybackState.STATE_REWINDING -> "REWINDING"
        PlaybackState.STATE_BUFFERING -> "BUFFERING"
        PlaybackState.STATE_ERROR -> "ERROR"
        PlaybackState.STATE_CONNECTING -> "CONNECTING"
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> "SKIPPING TO PREVIOUS"
        PlaybackState.STATE_SKIPPING_TO_NEXT -> "SKIPPING TO NEXT"
        PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> "SKIPPING TO QUEUE ITEM"
        else -> "STATE ${playbackState.state}"
    }

    // TODO: Validate
    companion object {
        // TODO: Validate
        private const val CHANNEL_ID = "mediaSessions"

        // TODO: Validate
        private const val NOTIFICATION_ID = 1

        // TODO: Validate
        private const val UPDATE_INTERVAL = 1_000L

        // TODO: Validate
        /** Android 13 and newer only show an app's notifications after the user allows them. */
        fun needsNotificationPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    }
}
