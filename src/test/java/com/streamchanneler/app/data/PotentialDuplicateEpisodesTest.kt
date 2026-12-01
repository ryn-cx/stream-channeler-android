// TODO: Validate
package com.streamchanneler.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

// TODO: Validate
class PotentialDuplicateEpisodesTest {
    // TODO: Validate
    private fun video(
        episodeId: String,
        linkedTmdbEpisodeId: String?,
        sourceEpisodeName: String,
        sourceTitleName: String = "Show",
        sourceKey: String = "Netflix",
    ): GuideVideo {
        val sourceTitles = EpisodeTitles(sourceTitleName, 1.0, "Season 1", 1.0, sourceEpisodeName, null, null)
        return GuideVideo(
            episodeId,
            sourceTitles,
            if (linkedTmdbEpisodeId == null) null else sourceTitles,
            "https://netflix.com/watch/$episodeId",
            null,
            60.0,
            null,
            null,
            "Netflix",
            false,
            titleId = "test",
            sourceKey = sourceKey,
            mediaType = null,
            linkedTmdbEpisodeId = linkedTmdbEpisodeId,
        )
    }

    // TODO: Validate
    private val videos = listOf(
        video("a", "t1", "Pilot"),
        video("b", "t1", "pilot!"),
        video("c", "t1", "Pilot", sourceKey = "Hulu"),
        video("d", "t2", "Two", sourceTitleName = "Show (Sub)"),
        video("e", "t2", "Two", sourceTitleName = "Show (Dub)"),
        video("f", "t3", "Three"),
        video("g", "t3", "Three (English Dub)"),
        video("h", null, "Unlinked"),
        video("i", null, "Unlinked"),
    )

    // TODO: Validate
    private fun shownEpisodeIds(showsPotentialDuplicateEpisodes: Boolean, subDubChoice: SubDubChoice): String =
        hidePotentialDuplicateEpisodes(videos, PotentialDuplicateEpisodeSettings(showsPotentialDuplicateEpisodes, subDubChoice))
            .joinToString("") { it.episodeId }

    // TODO: Validate
    @Test
    fun hidesSameSiteDuplicatesAndKeepsSubAndDubVersions() {
        assertEquals("acdefghi", shownEpisodeIds(false, SubDubChoice.BOTH))
    }

    // TODO: Validate
    @Test
    fun showsEverythingWhenDuplicatesAreShownAndBothVersionsAreAllowed() {
        assertEquals("abcdefghi", shownEpisodeIds(true, SubDubChoice.BOTH))
    }

    // TODO: Validate
    @Test
    fun keepsOnlyTheSubtitledOrUnmarkedVersionWhenSubIsChosen() {
        assertEquals("acdfhi", shownEpisodeIds(false, SubDubChoice.SUB))
    }

    // TODO: Validate
    @Test
    fun keepsOnlyTheDubbedVersionWhenDubIsChosen() {
        assertEquals("aceghi", shownEpisodeIds(false, SubDubChoice.DUB))
    }
}
