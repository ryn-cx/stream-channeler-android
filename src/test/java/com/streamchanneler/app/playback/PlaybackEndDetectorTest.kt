// TODO: Validate
package com.streamchanneler.app.playback

import com.streamchanneler.app.playback.endrules.P4OnScreenElementAppears
import com.streamchanneler.app.playback.endrules.P3StoppedSession
import com.streamchanneler.app.playback.endrules.P1MediaTitleChange
import com.streamchanneler.app.playback.endrules.PlaybackEndRule
import com.streamchanneler.app.playback.endrules.P5PositionReset
import com.streamchanneler.app.playback.endrules.P6ReachedReportedEnd
import com.streamchanneler.app.screenautomation.ViewIdAndTextOnScreen
import com.streamchanneler.app.screenautomation.ViewIdOnScreen
import com.streamchanneler.app.streamingapps.primeVideoSite
import org.junit.Assert.assertEquals
import org.junit.Test

// TODO: Validate
class PlaybackEndDetectorTest {
    // TODO: Validate
    private val launchedAt = 1_000_000L

    // TODO: Validate
    private val videoDuration = 30 * 60_000L

    // TODO: Validate
    private fun netflixMediaSessionObservation(
        playbackStatus: MediaState,
        position: Long,
        duration: Long? = videoDuration,
        mediaTitle: String? = "Episode 1",
        playbackSpeed: Float = 1f,
    ) = MediaSessionObservation("com.netflix.ninja", playbackStatus, position, duration, mediaTitle, playbackSpeed)

    // TODO: Validate
    private fun newPlaybackEndDetector(playbackEndRules: List<PlaybackEndRule>) =
        PlaybackEndDetector(launchedAt, videoDuration, playbackEndRules)

    // TODO: Validate
    private fun disneyPlusObservation(position: Long) =
        netflixMediaSessionObservation(MediaState.PLAYING, position, duration = null, mediaTitle = "The Simpsons")

    // TODO: Validate
    @Test
    fun disneyPlusAutoplayingTheNextEpisodeFinishes() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P5PositionReset()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, disneyPlusObservation(0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 1_276_000, disneyPlusObservation(1_276_402)),
        )
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 1_282_000, disneyPlusObservation(1_367)),
        )
    }

    // TODO: Validate
    @Test
    fun disneyPlusRestartingBeforeHalfwayKeepsWatching() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P5PositionReset()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, disneyPlusObservation(0))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 840_000, disneyPlusObservation(14 * 60_000L))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 846_000, disneyPlusObservation(1_000)),
        )
    }

    // TODO: Validate
    @Test
    fun disneyPlusRewindingPartWayKeepsWatching() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P5PositionReset()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, disneyPlusObservation(0))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 600_000, disneyPlusObservation(10 * 60_000L))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 610_000, disneyPlusObservation(3 * 60_000L)),
        )
    }

    // TODO: Validate
    @Test
    fun stoppingCountsAsFinishedRightAway() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P3StoppedSession()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 5 * 60_000L))
        assertEquals(WatchStatus.FINISHED, playbackEndDetector.watchStatusAfterPoll(launchedAt + 6_000, null))
    }

    // TODO: Validate
    @Test
    fun pausingNeverEndsTheVideo() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P3StoppedSession(), P1MediaTitleChange()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 60_000))
        repeat(20) { secondsPaused ->
            assertEquals(
                WatchStatus.STILL_WATCHING,
                playbackEndDetector.watchStatusAfterPoll(launchedAt + 6_000 + secondsPaused * 60_000L, netflixMediaSessionObservation(MediaState.PAUSED, 60_000)),
            )
        }
    }

    // TODO: Validate
    @Test
    fun differentTitleFinishes() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P1MediaTitleChange()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 10_000, netflixMediaSessionObservation(MediaState.PLAYING, 5 * 60_000L))
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 15_000, netflixMediaSessionObservation(MediaState.PLAYING, 0, mediaTitle = "Episode 2")),
        )
    }

    // TODO: Validate
    @Test
    fun givesUpWhenPlaybackNeverStarts() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P3StoppedSession()))
        assertEquals(WatchStatus.STILL_WATCHING, playbackEndDetector.watchStatusAfterPoll(launchedAt + 60_000, null))
        assertEquals(WatchStatus.NEVER_STARTED, playbackEndDetector.watchStatusAfterPoll(launchedAt + 4 * 60_000L, null))
    }

    // TODO: Validate
    private fun primeVideoObservation(playbackStatus: MediaState, position: Long, mediaId: String) =
        MediaSessionObservation(
            "com.amazon.amazonvideo.livingroom",
            playbackStatus,
            position,
            duration = null,
            mediaTitle = null,
            playbackSpeed = 1f,
            mediaId = mediaId,
        )

    // TODO: Validate
    @Test
    fun primeVideoAutoplayingTheNextEpisodeFinishes() {
        val primeVideoTvApp =
            primeVideoSite.apps.single { primeVideoApp -> primeVideoApp.packageName == "com.amazon.amazonvideo.livingroom" }
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = primeVideoTvApp.playbackEndRules())
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, primeVideoObservation(MediaState.PLAYING, 1_190_248, "episode 1"))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 100_000, primeVideoObservation(MediaState.PLAYING, 1_290_000, "episode 1"))
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 101_000, primeVideoObservation(MediaState.BUFFERING, 0, "episode 2")),
        )
    }

    // TODO: Validate
    @Test
    fun primeVideoPrerollAdKeepsWatching() {
        val primeVideoTvApp =
            primeVideoSite.apps.single { primeVideoApp -> primeVideoApp.packageName == "com.amazon.amazonvideo.livingroom" }
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = primeVideoTvApp.playbackEndRules())
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, primeVideoObservation(MediaState.PLAYING, 0, "ad"))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 35_000, primeVideoObservation(MediaState.PLAYING, 30_000, "ad"))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 36_000, primeVideoObservation(MediaState.PLAYING, 0, "episode 1")),
        )
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 1_000_000, primeVideoObservation(MediaState.PLAYING, 20 * 60_000L, "episode 1"))
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 1_001_000, primeVideoObservation(MediaState.PLAYING, 0, "episode 2")),
        )
    }

    // TODO: Validate
    @Test
    fun upNextCardOnScreenFinishes() {
        var isUpNextCardShowing = false
        val playbackEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(
                P4OnScreenElementAppears(ViewIdOnScreen("upNextCardLabelText")) { _, _ -> isUpNextCardShowing },
            ),
        )
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 10_000, netflixMediaSessionObservation(MediaState.PLAYING, 5 * 60_000L)),
        )
        isUpNextCardShowing = true
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 11_000, netflixMediaSessionObservation(MediaState.PLAYING, videoDuration - 9_000)),
        )
    }

    // TODO: Validate
    @Test
    fun skipCreditsButtonFinishesButSkipIntroDoesNot() {
        var skipButtonText = "Skip Intro"
        val skipCreditsButton = ViewIdAndTextOnScreen("skip_segment_button", "SKIP CREDITS")
        val playbackEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(
                P4OnScreenElementAppears(skipCreditsButton) { _, wantedOnScreenElement ->
                    wantedOnScreenElement === skipCreditsButton && skipButtonText.equals("SKIP CREDITS", ignoreCase = true)
                },
            ),
        )
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 60_000, netflixMediaSessionObservation(MediaState.PLAYING, 55_000)),
        )
        skipButtonText = "Skip Credits"
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(launchedAt + 61_000, netflixMediaSessionObservation(MediaState.PLAYING, videoDuration - 60_000)),
        )
    }

    // TODO: Validate
    @Test
    fun endCardWhileStoppedFinishes() {
        val endCard = ViewIdOnScreen("up_next_play_btn")
        var isEndCardShowing = false
        val playbackEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(P4OnScreenElementAppears(endCard) { _, _ -> isEndCardShowing }),
        )
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        isEndCardShowing = true
        val stoppedAtEndObservation = netflixMediaSessionObservation(MediaState.STOPPED, videoDuration)
        assertEquals(WatchStatus.FINISHED, playbackEndDetector.watchStatusAfterPoll(launchedAt + 10_000, stoppedAtEndObservation))
    }

    // TODO: Validate
    @Test
    fun loadingScreenFinishesOnlyWhenItAppearsAgainAfterPlaybackStarted() {
        var isLoadingScreenShowing = true
        val playbackEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(
                P4OnScreenElementAppears(ViewIdOnScreen("splash_include"), ignoresElementShownAtStart = true) { _, _ -> isLoadingScreenShowing },
            ),
        )
        val playingObservation = netflixMediaSessionObservation(MediaState.PLAYING, 0)
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, playingObservation)
        assertEquals(WatchStatus.STILL_WATCHING, playbackEndDetector.watchStatusAfterPoll(launchedAt + 6_000, playingObservation))
        isLoadingScreenShowing = false
        assertEquals(WatchStatus.STILL_WATCHING, playbackEndDetector.watchStatusAfterPoll(launchedAt + 7_000, playingObservation))
        isLoadingScreenShowing = true
        assertEquals(WatchStatus.FINISHED, playbackEndDetector.watchStatusAfterPoll(launchedAt + 8_000, playingObservation))
    }

    // TODO: Validate
    @Test
    fun briefStopFinishesOnlyWhenBriefStopsAreDetected() {
        val briefStopEndDetector = newPlaybackEndDetector(listOf(P3StoppedSession(detectsBriefStops = true)))
        val simpleEndDetector = newPlaybackEndDetector(listOf(P3StoppedSession()))
        val playingObservation = netflixMediaSessionObservation(MediaState.PLAYING, 0).copy(stoppedStateReportCount = 1)
        val playingAfterBriefStopObservation = playingObservation.copy(stoppedStateReportCount = 2)
        for (endDetector in listOf(briefStopEndDetector, simpleEndDetector)) {
            endDetector.watchStatusAfterPoll(launchedAt + 5_000, playingObservation)
            assertEquals(WatchStatus.STILL_WATCHING, endDetector.watchStatusAfterPoll(launchedAt + 6_000, playingObservation))
        }
        assertEquals(
            WatchStatus.FINISHED,
            briefStopEndDetector.watchStatusAfterPoll(launchedAt + 7_000, playingAfterBriefStopObservation),
        )
        assertEquals(
            WatchStatus.STILL_WATCHING,
            simpleEndDetector.watchStatusAfterPoll(launchedAt + 7_000, playingAfterBriefStopObservation),
        )
    }

    // TODO: Validate
    @Test
    fun onScreenElementWhilePausedFinishesOnlyWhenCheckedWhilePaused() {
        val endTime = ViewIdAndTextOnScreen("current_time", "--")
        var isEndTimeShowing = false
        val uncheckedWhilePausedEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(P4OnScreenElementAppears(endTime) { _, _ -> isEndTimeShowing }),
        )
        val checkedWhilePausedEndDetector = newPlaybackEndDetector(
            playbackEndRules = listOf(P4OnScreenElementAppears(endTime, checkWhilePaused = true) { _, _ -> isEndTimeShowing }),
        )
        val playingObservation = netflixMediaSessionObservation(MediaState.PLAYING, 0)
        val pausedAtEndObservation = netflixMediaSessionObservation(MediaState.PAUSED, 0)
        uncheckedWhilePausedEndDetector.watchStatusAfterPoll(launchedAt + 5_000, playingObservation)
        checkedWhilePausedEndDetector.watchStatusAfterPoll(launchedAt + 5_000, playingObservation)
        isEndTimeShowing = true
        assertEquals(
            WatchStatus.STILL_WATCHING,
            uncheckedWhilePausedEndDetector.watchStatusAfterPoll(launchedAt + 10_000, pausedAtEndObservation),
        )
        assertEquals(
            WatchStatus.FINISHED,
            checkedWhilePausedEndDetector.watchStatusAfterPoll(launchedAt + 10_000, pausedAtEndObservation),
        )
    }

    // TODO: Validate
    @Test
    fun onlyPausingAtTheReportedEndFinishes() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P6ReachedReportedEnd(endsWhenPausedNearEnd = true)))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 10_000,
                netflixMediaSessionObservation(MediaState.PAUSED, videoDuration / 2),
            ),
        )
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 15_000,
                netflixMediaSessionObservation(MediaState.PLAYING, videoDuration - 935),
            ),
        )
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 20_000,
                netflixMediaSessionObservation(MediaState.PAUSED, videoDuration - 935),
            ),
        )
    }

    // TODO: Validate
    @Test
    fun playingAtTheReportedEndFinishesAfterTwoSeconds() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P6ReachedReportedEnd()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 10_000,
                netflixMediaSessionObservation(MediaState.PLAYING, videoDuration),
            ),
        )
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 10_200,
                netflixMediaSessionObservation(MediaState.PLAYING, videoDuration),
            ),
        )
        assertEquals(
            WatchStatus.FINISHED,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 12_000,
                netflixMediaSessionObservation(MediaState.PLAYING, videoDuration),
            ),
        )
    }

    // TODO: Validate
    @Test
    fun startingTheNextVideoRightAfterTheReportedEndKeepsWatching() {
        val playbackEndDetector = newPlaybackEndDetector(playbackEndRules = listOf(P6ReachedReportedEnd()))
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 5_000, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        playbackEndDetector.watchStatusAfterPoll(
            launchedAt + 10_000,
            netflixMediaSessionObservation(MediaState.PLAYING, videoDuration),
        )
        playbackEndDetector.watchStatusAfterPoll(launchedAt + 10_200, netflixMediaSessionObservation(MediaState.PLAYING, 0))
        assertEquals(
            WatchStatus.STILL_WATCHING,
            playbackEndDetector.watchStatusAfterPoll(
                launchedAt + 12_500,
                netflixMediaSessionObservation(MediaState.PLAYING, 2_300),
            ),
        )
    }
}
