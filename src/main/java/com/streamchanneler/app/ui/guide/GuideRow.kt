// TODO: Validate
package com.streamchanneler.app.ui.guide

import com.streamchanneler.app.data.DEFAULT_MINIMUM_VIDEO_LENGTH
import com.streamchanneler.app.data.GuideChannel
import com.streamchanneler.app.data.GuideVideo
import java.util.Calendar
import kotlin.math.roundToInt

// TODO: Validate
data class ScheduledVideo(
    val video: GuideVideo,
    val startMinute: Int,
    val length: Int,
) {
    // TODO: Validate
    val endMinute: Int
        get() = startMinute + length
}

// TODO: Validate
data class GuideRow(
    val channel: GuideChannel,
    val scheduledVideos: List<ScheduledVideo>,
    val isCurrentChannelRow: Boolean,
    val isFavorite: Boolean,
    val channelStatusText: String?,
    val isLoadingMoreVideos: Boolean,
    val isWaitingForVideos: Boolean,
    /** The text shown where the row's videos would be, or null when the row has videos. */
    val messageInsteadOfVideos: String?,
) {
    // TODO: Validate
    val scheduledLength: Int = scheduledVideos.sumOf { it.length }

    // TODO: Validate
    val lastFocusableVideoIndex: Int
        get() = when {
            // The message takes the place of the first video, so focus does not move to the channel label.
            messageInsteadOfVideos != null -> 0
            channel.hasMoreVideos -> scheduledVideos.size
            else -> scheduledVideos.lastIndex
        }

    // TODO: Validate
    fun isLoadMoreVideosIndex(videoIndex: Int): Boolean = channel.hasMoreVideos && videoIndex == scheduledVideos.size
}

// TODO: Validate
internal val GuideChannel.displayName: String
    get() = name ?: "Untitled channel"

// TODO: Validate
fun scheduleChannelVideos(
    videos: List<GuideVideo>,
    minimumVideoLength: Int = DEFAULT_MINIMUM_VIDEO_LENGTH,
    textFittingLength: ((GuideVideo) -> Int)? = null,
): List<ScheduledVideo> {
    var nextStartMinute = 0
    return videos.map { video ->
        val videoLength = textFittingLength?.invoke(video)
            ?: maxOf(1, minimumVideoLength, ((video.duration ?: FALLBACK_VIDEO_DURATION) / 60).roundToInt())
        ScheduledVideo(video, nextStartMinute, videoLength).also { nextStartMinute += videoLength }
    }
}

// TODO: Validate
fun startOfCurrentHalfHourSlot(now: Long): Long = Calendar.getInstance().apply {
    timeInMillis = now
    set(Calendar.MINUTE, if (get(Calendar.MINUTE) < 30) 0 else 30)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

// TODO: Validate
/**
 * Returns the channels whose episodes should be loaded, most urgent first: the visible rows, then the rows after them.
 *
 * TODO: Warning: This docstring was AI generated.
 */
fun channelIdsInVideoLoadOrder(guideRows: List<GuideRow>, visibleRowRange: IntRange): List<String> {
    val rowCountAhead =
        if (visibleRowRange.last < 20) VIDEO_ROWS_AHEAD_BEFORE_SCROLLING else VIDEO_ROWS_AHEAD_WHILE_SCROLLING
    return guideRows
        .drop(visibleRowRange.first)
        .take(visibleRowRange.count() + rowCountAhead)
        .map { it.channel.id }
}

// How many rows past the last visible one have their episodes loaded, before and after the viewer has scrolled past
// the first page of 20 channels.
// TODO: Validate
private const val VIDEO_ROWS_AHEAD_BEFORE_SCROLLING = 40
// TODO: Validate
private const val VIDEO_ROWS_AHEAD_WHILE_SCROLLING = 100

// TODO: Validate
private const val FALLBACK_VIDEO_DURATION = 1800.0
