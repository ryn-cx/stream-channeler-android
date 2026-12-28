// TODO: Validate
package com.streamchanneler.app.data

import android.util.Log
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// TODO: Validate
/**
 * The episodes of one browsed channel in a channel order the viewer chose for the channel browse view. They are kept
 * apart from the guide's episodes, so the guide and every other screen keep the channel's default order. The order is
 * dropped when the browse view closes.
 */
class BrowsedChannelOrder(
    private val api: StreamChannelerApi,
    private val mainThreadScope: CoroutineScope,
    val channelId: String,
    val channelOrder: ChannelOrderChoice,
    private var episodeSeed: Int?,
    private val readWatchedEpisodeIds: () -> Set<String>,
    private val onVideosChanged: () -> Unit,
    private val onLoadFailed: (String) -> Unit,
) {
    // TODO: Validate
    var videos: List<GuideVideo> = emptyList()
        private set

    // TODO: Validate
    var hasMoreVideos = false
        private set

    // TODO: Validate
    /** The page load or new episode check that is running. A newer one cancels it, and so does [stop]. */
    private var runningLoadJob: Job? = null

    // TODO: Validate
    /** Loads the first page again, in place of every loaded episode. */
    fun reload() {
        loadPage(videoOffset = 0)
    }

    // TODO: Validate
    fun loadMore() {
        if (!hasMoreVideos || runningLoadJob?.isActive == true) return
        loadPage(videoOffset = videos.size)
    }

    // TODO: Validate
    /** Shuffles only these episodes with a new random seed. The guide's episodes keep their seed. */
    fun shuffle() {
        episodeSeed = Random.nextInt(0, Int.MAX_VALUE)
        reload()
    }

    // TODO: Validate
    /** Makes the server forget the channel's stored episode orders, so new episodes are added, then loads again. */
    fun checkForNewEpisodes() {
        runningLoadJob?.cancel()
        runningLoadJob = mainThreadScope.launch {
            try {
                withContext(Dispatchers.IO) { api.forgetStoredEpisodeOrders(listOf(channelId)) }
            } catch (forgetError: Exception) {
                if (forgetError is CancellationException) throw forgetError
                Log.w(TAG, "Couldn't forget $channelId's stored episode orders", forgetError)
                onLoadFailed("Couldn't check for new episodes: ${describeLoadError(forgetError)}.")
                return@launch
            }
            fetchAndShowPage(videoOffset = 0)
        }
    }

    // TODO: Validate
    /** Drops every answer that arrives after the browse view closed or chose another order. */
    fun stop() {
        runningLoadJob?.cancel()
        runningLoadJob = null
    }

    // TODO: Validate
    /**
     * Copies the watch states of the guide's versions of the same episodes, and the episodes watched on this device,
     * onto these episodes. A video menu action only updates the guide's episodes.
     */
    fun updateWatchStates(guideVideos: List<GuideVideo>) {
        val episodeIdToGuideVideo = guideVideos.associateBy { it.episodeId }
        val watchedEpisodeIds = readWatchedEpisodeIds()
        videos = videos.map { video ->
            val guideVideo = episodeIdToGuideVideo[video.episodeId]
            video.copy(
                watched = (guideVideo?.watched ?: video.watched) || video.episodeId in watchedEpisodeIds,
                watchCompleted = guideVideo?.watchCompleted ?: video.watchCompleted,
                watchId = guideVideo?.watchId ?: video.watchId,
            )
        }
    }

    // TODO: Validate
    private fun loadPage(videoOffset: Int) {
        runningLoadJob?.cancel()
        runningLoadJob = mainThreadScope.launch { fetchAndShowPage(videoOffset) }
    }

    // TODO: Validate
    private suspend fun fetchAndShowPage(videoOffset: Int) {
        val videosPage = try {
            withContext(Dispatchers.IO) {
                api.fetchChannelVideosInChannelOrder(
                    channelId,
                    channelOrder.id,
                    episodeSeed,
                    videoOffset,
                    CHANNEL_ORDER_VIDEOS_PAGE_SIZE,
                )
            }
        } catch (loadError: Exception) {
            if (loadError is CancellationException) throw loadError
            Log.w(TAG, "Couldn't load $channelId's episodes in ${channelOrder.id}", loadError)
            onLoadFailed("Couldn't load the episodes in ${channelOrder.label}: ${describeLoadError(loadError)}.")
            return
        }
        val watchedEpisodeIds = readWatchedEpisodeIds()
        val pageVideos = videosPage.videos.map { video ->
            if (video.episodeId in watchedEpisodeIds) video.copy(watched = true) else video
        }
        videos = if (videoOffset == 0) {
            pageVideos
        } else {
            val loadedEpisodeIds = videos.map { it.episodeId }.toSet()
            videos + pageVideos.filter { it.episodeId !in loadedEpisodeIds }
        }
        hasMoreVideos = videosPage.hasMoreVideos
        onVideosChanged()
    }

    private companion object {
        // TODO: Validate
        const val TAG = "BrowsedChannelOrder"

        // TODO: Validate
        // The channel browse view keeps this many episodes loaded past the shown rows, so each page is that size.
        const val CHANNEL_ORDER_VIDEOS_PAGE_SIZE = 512
    }
}
