// TODO: Validate
// This mirrors the website's frontend/src/lib/potentialDuplicateEpisodes.ts. Keep the two in step.
package com.streamchanneler.app.data

import java.text.Normalizer

// TODO: Validate
/** Which version the guide shows when a website lists an episode both subtitled and dubbed. */
enum class SubDubChoice(val settingLabel: String) {
    BOTH("Allow Dub/Sub: Both"),
    SUB("Allow Dub/Sub: Sub"),
    DUB("Allow Dub/Sub: Dub"),
}

// TODO: Validate
data class PotentialDuplicateEpisodeSettings(
    val showsPotentialDuplicateEpisodes: Boolean,
    val subDubChoice: SubDubChoice,
)

// TODO: Validate
private enum class EpisodeLanguage { SUB, DUB }

private const val SUB_MARKER = "sub|subs|subbed|subtitled|subtitles"
private const val DUB_MARKER = "dub|dubs|dubbed"

// A language name in front of a marker, as in "English Dub", is removed with it.
private const val LANGUAGE_WORD =
    "english|japanese|spanish|french|german|italian|portuguese|korean|chinese|mandarin|cantonese|hindi"
private val SUB_MARKER_PATTERN = Regex("\\b(?:$SUB_MARKER)\\b")
private val DUB_MARKER_PATTERN = Regex("\\b(?:$DUB_MARKER)\\b")
private val BRACKETED_MARKER_PATTERN = Regex("[(\\[{][^)\\]}]*\\b(?:$SUB_MARKER|$DUB_MARKER)\\b[^)\\]}]*[)\\]}]")
private val BARE_MARKER_PATTERN = Regex("(?:\\b(?:$LANGUAGE_WORD)\\s+)?\\b(?:$SUB_MARKER|$DUB_MARKER)\\b")
private val NOT_LETTER_OR_DIGIT_PATTERN = Regex("[^\\p{L}\\p{N}]")

// TODO: Validate
/** Lowercase the text and keep only its letters and digits. */
private fun comparableText(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase().replace(NOT_LETTER_OR_DIGIT_PATTERN, "")

// TODO: Validate
/** Return the source website's show, season, and episode names of a video. */
private fun sourceNamesOf(video: GuideVideo): List<String> = listOf(
    video.sourceTitles.titleName.orEmpty(),
    video.sourceTitles.seasonName.orEmpty(),
    video.sourceTitles.episodeName.orEmpty(),
)

// TODO: Validate
/** Return whether the source website's names mark the video as subtitled or dubbed, or null for neither or both. */
private fun languageOf(video: GuideVideo): EpisodeLanguage? {
    val lowercaseSourceNames = sourceNamesOf(video).joinToString(" ").lowercase()
    val isMarkedSub = SUB_MARKER_PATTERN.containsMatchIn(lowercaseSourceNames)
    val isMarkedDub = DUB_MARKER_PATTERN.containsMatchIn(lowercaseSourceNames)
    return when {
        isMarkedSub == isMarkedDub -> null
        isMarkedDub -> EpisodeLanguage.DUB
        else -> EpisodeLanguage.SUB
    }
}

// TODO: Validate
/**
 * Return the source website's names with every sub and dub marker removed, so the subtitled and dubbed versions of
 * one episode give the same key.
 */
private fun namesWithoutSubDubMarkers(video: GuideVideo): String =
    sourceNamesOf(video).joinToString("|") { sourceName ->
        comparableText(sourceName.lowercase().replace(BRACKETED_MARKER_PATTERN, " ").replace(BARE_MARKER_PATTERN, " "))
    }

// TODO: Validate
/**
 * Return the videos of one run of videos in a row that are linked to the same TMDB episode, without the ones the
 * settings hide.
 *
 * Unless potential duplicates are shown, a later video whose site, source episode name, and sub or dub marking match
 * an earlier one is hidden. When the settings choose sub or dub, a video of the other kind is hidden when its site and
 * its names match a kept video of the chosen kind once sub and dub are removed. A video with no counterpart of the
 * chosen kind is always kept.
 */
private fun shownVideosOfTmdbEpisodeRun(
    tmdbEpisodeRun: List<GuideVideo>,
    settings: PotentialDuplicateEpisodeSettings,
): List<GuideVideo> {
    val videosAfterDuplicates = mutableListOf<GuideVideo>()
    for (video in tmdbEpisodeRun) {
        val isPotentialDuplicate = !settings.showsPotentialDuplicateEpisodes &&
            videosAfterDuplicates.any { keptVideo ->
                keptVideo.sourceKey == video.sourceKey &&
                    comparableText(keptVideo.sourceTitles.episodeName.orEmpty()) ==
                    comparableText(video.sourceTitles.episodeName.orEmpty()) &&
                    languageOf(keptVideo) == languageOf(video)
            }
        if (!isPotentialDuplicate) videosAfterDuplicates.add(video)
    }
    if (settings.subDubChoice == SubDubChoice.BOTH) return videosAfterDuplicates

    // TODO: Validate
    // A video with no marker counts as the subtitled version, since the original language is what a dub is set against.
    fun isChosenLanguage(video: GuideVideo): Boolean =
        (languageOf(video) == EpisodeLanguage.DUB) == (settings.subDubChoice == SubDubChoice.DUB)
    return videosAfterDuplicates.filter { video ->
        isChosenLanguage(video) ||
            videosAfterDuplicates.none { chosenLanguageVideo ->
                isChosenLanguage(chosenLanguageVideo) &&
                    chosenLanguageVideo.sourceKey == video.sourceKey &&
                    namesWithoutSubDubMarkers(chosenLanguageVideo) == namesWithoutSubDubMarkers(video)
            }
    }
}

// TODO: Validate
/**
 * Return the videos without the potential duplicates and the sub or dub versions the settings hide. Only videos in a
 * row that are linked to the same TMDB episode are compared.
 */
fun hidePotentialDuplicateEpisodes(
    videos: List<GuideVideo>,
    settings: PotentialDuplicateEpisodeSettings,
): List<GuideVideo> {
    if (settings.showsPotentialDuplicateEpisodes && settings.subDubChoice == SubDubChoice.BOTH) return videos
    val shownVideos = mutableListOf<GuideVideo>()
    var tmdbEpisodeRun = mutableListOf<GuideVideo>()
    for (video in videos) {
        val runTmdbEpisodeId = tmdbEpisodeRun.firstOrNull()?.linkedTmdbEpisodeId
        if (video.linkedTmdbEpisodeId != null && video.linkedTmdbEpisodeId == runTmdbEpisodeId) {
            tmdbEpisodeRun.add(video)
            continue
        }
        shownVideos.addAll(shownVideosOfTmdbEpisodeRun(tmdbEpisodeRun, settings))
        tmdbEpisodeRun = mutableListOf(video)
    }
    shownVideos.addAll(shownVideosOfTmdbEpisodeRun(tmdbEpisodeRun, settings))
    return shownVideos
}
