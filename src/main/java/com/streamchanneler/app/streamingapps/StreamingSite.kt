// TODO: Validate
package com.streamchanneler.app.streamingapps

import android.net.Uri
import com.streamchanneler.app.data.GuideVideo

// TODO: Validate
data class StreamingSite(
    val pluginKey: String,
    val apps: List<StreamingApp>,
    val isVideoUnplayable: (video: GuideVideo) -> Boolean = { false },
)

// TODO: Validate
val ALL_STREAMING_SITES = listOf(
    netflixSite,
    youTubeSite,
    primeVideoSite,
    huluSite,
    disneyPlusSite,
    hboMaxSite,
    tubiSite,
    plutoTvSite,
    peacockSite,
    paramountPlusSite,
    crunchyrollSite,
    hidiveSite,
    pbsSite,
    nhkWorldSite,
    rokuChannelSite,
    plexSite,
    customMediaSite,
)

// TODO: Validate
fun findStreamingSite(video: GuideVideo): StreamingSite? {
    // TMDB's videos are trailers and extras hosted on YouTube, so they open in the YouTube app.
    if (video.pluginKey == "TMDB" && Uri.parse(video.url).host == "www.youtube.com") return youTubeSite
    return ALL_STREAMING_SITES.firstOrNull { streamingSite -> streamingSite.pluginKey == video.pluginKey }
}
