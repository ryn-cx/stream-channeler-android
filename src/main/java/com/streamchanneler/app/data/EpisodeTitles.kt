// TODO: Validate
package com.streamchanneler.app.data

import org.json.JSONObject

// TODO: Validate
/** Which website's titles the guide shows for episodes that are linked to TMDB. */
enum class EpisodeTitleChoice(val settingLabel: String, val primaryWebsite: EpisodeTitleWebsite, val showsOtherWebsiteDifferences: Boolean) {
    TMDB_WITH_SOURCE_DIFFERENCES("TMDB + Source Differences", EpisodeTitleWebsite.TMDB, showsOtherWebsiteDifferences = true),
    SOURCE_WITH_TMDB_DIFFERENCES("Source + TMDB Differences", EpisodeTitleWebsite.SOURCE, showsOtherWebsiteDifferences = true),
    TMDB("TMDB", EpisodeTitleWebsite.TMDB, showsOtherWebsiteDifferences = false),
    SOURCE("Source", EpisodeTitleWebsite.SOURCE, showsOtherWebsiteDifferences = false),
}

// TODO: Validate
/** One of the two websites an episode's titles can come from. */
enum class EpisodeTitleWebsite {
    TMDB,
    SOURCE,
    ;

    // TODO: Validate
    val otherWebsite: EpisodeTitleWebsite
        get() = if (this == TMDB) SOURCE else TMDB
}

// TODO: Validate
/** One website's names, numbers, air date, and duration for an episode, its season, and its show. */
data class EpisodeTitles(
    val titleName: String?,
    val seasonNumber: Double?,
    val seasonName: String?,
    val episodeNumber: Double?,
    val episodeName: String?,
    /** The air date as the API sends it, such as 2024-05-01T00:00:00. */
    val airDate: String?,
    val duration: Double?,
) {
    // TODO: Validate
    fun toJson(): JSONObject = JSONObject()
        .put("title_name", titleName ?: JSONObject.NULL)
        .put("season_number", seasonNumber ?: JSONObject.NULL)
        .put("season_name", seasonName ?: JSONObject.NULL)
        .put("episode_number", episodeNumber ?: JSONObject.NULL)
        .put("episode_name", episodeName ?: JSONObject.NULL)
        .put("air_date", airDate ?: JSONObject.NULL)
        .put("duration", duration ?: JSONObject.NULL)

    // TODO: Validate
    companion object {
        // TODO: Validate
        fun fromJson(episodeTitlesJson: JSONObject): EpisodeTitles = EpisodeTitles(
            titleName = episodeTitlesJson.optNullableString("title_name"),
            seasonNumber = episodeTitlesJson.optNullableDouble("season_number"),
            seasonName = episodeTitlesJson.optNullableString("season_name"),
            episodeNumber = episodeTitlesJson.optNullableDouble("episode_number"),
            episodeName = episodeTitlesJson.optNullableString("episode_name"),
            airDate = episodeTitlesJson.optNullableString("air_date"),
            duration = episodeTitlesJson.optNullableDouble("duration"),
        )
    }
}

// TODO: Validate
/** The show name and the episode label that a guide button shows. */
data class GuideButtonTitles(val titleName: String?, val episodeLabel: String)

// TODO: Validate
/** One line of an episode's titles in the guide's detail panel. */
data class EpisodeTitleLine(
    /** The line's text, or null when only the other website has the line and it is shown in parentheses alone. */
    val text: String?,
    /** Whether the line's text is bold. A label stays regular weight, like on the website's episode cards. */
    val isBold: Boolean = false,
    /** A label written before the text, such as "Video:", or null when the line has none. */
    val label: String? = null,
    /** The other website's version of the line, shown in parentheses after it, or null when the two do not differ. */
    val differingOtherWebsiteLine: EpisodeTitleLine? = null,
)

// TODO: Validate
/** The show name line and the season and episode lines of the guide's detail panel. */
data class EpisodeDetailTitleLines(
    val titleNameLine: EpisodeTitleLine?,
    val seasonAndEpisodeLines: List<EpisodeTitleLine>,
    /** The website whose differing values are shown in parentheses, or null when the lines show none. */
    val differingOtherWebsite: EpisodeTitleWebsite?,
) {
    // TODO: Validate
    /** Whether the lines show the source's favicon in front of a differing value in parentheses. */
    val showsSourceFavicon: Boolean
        get() = differingOtherWebsite == EpisodeTitleWebsite.SOURCE &&
            (listOfNotNull(titleNameLine) + seasonAndEpisodeLines).any { it.differingOtherWebsiteLine != null }
}

// TODO: Validate
/**
 * Return a guide button's show name and episode label from one website's titles. The label is the season and
 * episode numbering joined with the episode name, or Movie for a movie.
 */
fun buildGuideButtonTitles(episodeTitles: EpisodeTitles, video: GuideVideo): GuideButtonTitles {
    if (video.isInternetArchiveUploaderVideo) {
        val episodeName = episodeTitles.episodeName ?: "Untitled"
        // Without a title name the episode's name moves up to the title row, so that row is not left empty.
        return if (episodeTitles.titleName == null) {
            GuideButtonTitles(episodeName, "")
        } else {
            GuideButtonTitles(episodeTitles.titleName, episodeName)
        }
    }
    if (video.showsMovieLabel) return GuideButtonTitles(episodeTitles.titleName, "Movie")
    val seasonNumberText = formatNumberWithoutTrailingZero(episodeTitles.seasonNumber)
    val episodeNumberText = formatNumberWithoutTrailingZero(episodeTitles.episodeNumber)
    val seasonAndEpisodeNumbering = when {
        seasonNumberText != null && episodeNumberText != null -> "S$seasonNumberText Ep$episodeNumberText"
        episodeNumberText != null -> "Ep$episodeNumberText"
        else -> null
    }
    return GuideButtonTitles(
        episodeTitles.titleName,
        listOfNotNull(seasonAndEpisodeNumbering, episodeTitles.episodeName).joinToString(" · "),
    )
}

// TODO: Validate
/**
 * Return whether any value differs from the value it is paired with. Only letters and digits are compared, case is
 * ignored, and a missing value counts as empty.
 */
fun anyPairedValueDiffers(valuePairs: List<Pair<String?, String?>>): Boolean =
    valuePairs.any { (firstValue, secondValue) -> valueForComparison(firstValue) != valueForComparison(secondValue) }

// TODO: Validate
private fun valueForComparison(comparedValue: String?): String =
    comparedValue.orEmpty().replace(NOT_LETTER_OR_DIGIT_REGEX, "").lowercase()

// TODO: Validate
private val NOT_LETTER_OR_DIGIT_REGEX = Regex("[^\\p{L}\\p{N}]")

// TODO: Validate
/** Return the titles that one website has for the episode, or null when that is TMDB and the episode is not linked. */
private fun getWebsiteTitles(video: GuideVideo, website: EpisodeTitleWebsite): EpisodeTitles? = when (website) {
    EpisodeTitleWebsite.TMDB -> video.tmdbTitles
    EpisodeTitleWebsite.SOURCE -> video.sourceTitles
}

// TODO: Validate
/**
 * Return the primary website's line with the other website's version of it in parentheses when the two differ. When
 * the primary website has no line, the other website's line is shown on its own.
 */
private fun primaryLineWithDifferingOtherLine(
    primaryLine: EpisodeTitleLine?,
    otherLine: EpisodeTitleLine?,
    otherLineDiffers: Boolean,
): EpisodeTitleLine? = when {
    // Like the website's episode cards, a line only the other website has is shown alone in parentheses when it
    // differs, and is left out otherwise.
    otherLineDiffers && otherLine != null ->
        (primaryLine ?: EpisodeTitleLine(text = null)).copy(differingOtherWebsiteLine = otherLine)
    else -> primaryLine
}

// TODO: Validate
/** Return whether a season name only restates its number, such as Season 2. Case is ignored. */
private fun seasonNameMatchesSeasonNumber(seasonNumberText: String, seasonName: String): Boolean =
    seasonName.trim().lowercase() == "season $seasonNumberText"

// TODO: Validate
/** Return a season line that combines the season number and name without repeating a name that only restates the number. */
private fun buildSeasonLine(episodeTitles: EpisodeTitles): EpisodeTitleLine? {
    // Season 0 is TMDB's specials, so a number is only missing when it is null.
    val seasonNumberText = formatNumberWithoutTrailingZero(episodeTitles.seasonNumber)
    val seasonName = episodeTitles.seasonName
    val seasonLineText = when {
        seasonNumberText == null -> seasonName?.let { "Season $it" }
        seasonName == null -> "Season $seasonNumberText"
        seasonNameMatchesSeasonNumber(seasonNumberText, seasonName) -> seasonName
        else -> "Season $seasonNumberText ∙ $seasonName"
    }
    return seasonLineText?.let(::EpisodeTitleLine)
}

// TODO: Validate
/** Return an episode line of the episode's name prefixed by its episode number when it has one. */
private fun buildEpisodeLine(episodeTitles: EpisodeTitles): EpisodeTitleLine {
    val episodeName = episodeTitles.episodeName ?: "Untitled"
    val episodeNumberText = formatNumberWithoutTrailingZero(episodeTitles.episodeNumber)
    return EpisodeTitleLine(if (episodeNumberText == null) episodeName else "$episodeNumberText. $episodeName", isBold = true)
}

// TODO: Validate
/**
 * Return a season name for comparing the two websites' seasons, or null when the name is missing or only restates the
 * season number, such as Season 1.
 */
private fun seasonNameForComparison(episodeTitles: EpisodeTitles): String? {
    val seasonName = episodeTitles.seasonName ?: return null
    val seasonNumberText = formatNumberWithoutTrailingZero(episodeTitles.seasonNumber)
    if (seasonNumberText != null && seasonNameMatchesSeasonNumber(seasonNumberText, seasonName)) return null
    return seasonName
}

// TODO: Validate
/** Return the season and episode line of a YouTube channel video. TMDB calls them season and episode, and YouTube calls them playlist and video. */
private fun buildYouTubeSeasonAndEpisodeLines(
    episodeTitles: EpisodeTitles,
    website: EpisodeTitleWebsite,
): Pair<EpisodeTitleLine?, EpisodeTitleLine?> {
    val (seasonLabel, episodeLabel) = when (website) {
        EpisodeTitleWebsite.TMDB -> "Season:" to "Episode:"
        EpisodeTitleWebsite.SOURCE -> "Playlist:" to "Video:"
    }
    return episodeTitles.seasonName?.let { EpisodeTitleLine(it, label = seasonLabel) } to
        episodeTitles.episodeName?.let { EpisodeTitleLine(it, isBold = true, label = episodeLabel) }
}

// TODO: Validate
/** Return an episode line of only the episode's name, which is all an Internet Archive uploader's upload shows. */
private fun buildEpisodeNameOnlyLine(episodeTitles: EpisodeTitles): EpisodeTitleLine? =
    episodeTitles.episodeName?.let { EpisodeTitleLine(it, isBold = true) }

// TODO: Validate
/** Return the text of an uploader's upload's name row: the title name, or the episode's name when it has none. */
private fun getUploaderNameRowText(episodeTitles: EpisodeTitles): String? =
    episodeTitles.titleName ?: episodeTitles.episodeName

// TODO: Validate
/**
 * Return the detail panel's title lines for one of an Internet Archive uploader's uploads, which show only the
 * episode's name. With a title name, the episode's name is the line under it. Without one, the episode's name moves
 * up into the title row, so that row is not left empty.
 */
private fun buildInternetArchiveUploaderDetailTitleLines(
    video: GuideVideo,
    episodeTitleChoice: EpisodeTitleChoice,
): EpisodeDetailTitleLines {
    val isLinkedToTmdb = video.tmdbTitles != null
    val primaryWebsite = if (isLinkedToTmdb) episodeTitleChoice.primaryWebsite else EpisodeTitleWebsite.SOURCE
    val primaryTitles = getWebsiteTitles(video, primaryWebsite)!!
    val otherTitles = if (isLinkedToTmdb) getWebsiteTitles(video, primaryWebsite.otherWebsite) else null
    val showsDifferences = otherTitles != null && episodeTitleChoice.showsOtherWebsiteDifferences
    val primaryNameRowText = getUploaderNameRowText(primaryTitles)
    val otherNameRowText = otherTitles?.let(::getUploaderNameRowText)
    // A name row missing on one side is replaced by the other side's, so it is not a difference.
    val titleNameLine = primaryLineWithDifferingOtherLine(
        (primaryNameRowText ?: otherNameRowText)?.let(::EpisodeTitleLine),
        otherNameRowText?.let(::EpisodeTitleLine),
        showsDifferences && primaryNameRowText != null && otherNameRowText != null &&
            anyPairedValueDiffers(listOf(primaryNameRowText to otherNameRowText)),
    )
    // The other website's episode line is only compared when that website also shows it under a title name.
    val otherEpisodeLine = otherTitles?.takeIf { it.titleName != null }?.let(::buildEpisodeNameOnlyLine)
    val episodeLines = if (primaryTitles.titleName == null) {
        emptyList()
    } else {
        listOfNotNull(
            primaryLineWithDifferingOtherLine(
                buildEpisodeNameOnlyLine(primaryTitles),
                otherEpisodeLine,
                showsDifferences && anyPairedValueDiffers(listOf(primaryTitles.episodeName to otherTitles?.episodeName)),
            ),
        )
    }
    return EpisodeDetailTitleLines(
        titleNameLine,
        episodeLines,
        differingOtherWebsite = if (showsDifferences) primaryWebsite.otherWebsite else null,
    )
}

// TODO: Validate
/** Return one website's season and episode lines, or Movie for a movie. */
private fun buildSeasonAndEpisodeLines(
    video: GuideVideo,
    episodeTitles: EpisodeTitles,
    website: EpisodeTitleWebsite,
): List<EpisodeTitleLine> = when {
    video.showsMovieLabel -> listOf(EpisodeTitleLine("Movie"))
    video.isYouTubeChannelVideo -> buildYouTubeSeasonAndEpisodeLines(episodeTitles, website).toList().filterNotNull()
    else -> listOfNotNull(buildSeasonLine(episodeTitles), buildEpisodeLine(episodeTitles))
}

// TODO: Validate
/**
 * Return the air date the detail panel shows: the primary website's date, or the other website's when the primary
 * one has none. An episode that is not linked to TMDB shows its own date.
 */
fun getShownAirDate(video: GuideVideo, episodeTitleChoice: EpisodeTitleChoice): String? {
    val primaryWebsite = episodeTitleChoice.primaryWebsite
    return getWebsiteTitles(video, primaryWebsite)?.airDate ?: getWebsiteTitles(video, primaryWebsite.otherWebsite)?.airDate
}

// TODO: Validate
/**
 * Return the duration the detail panel shows: the primary website's duration, or the other website's when the
 * primary one has none. An episode that is not linked to TMDB shows its own duration.
 */
fun getShownDuration(video: GuideVideo, episodeTitleChoice: EpisodeTitleChoice): Double? {
    val primaryWebsite = episodeTitleChoice.primaryWebsite
    return getWebsiteTitles(video, primaryWebsite)?.duration ?: getWebsiteTitles(video, primaryWebsite.otherWebsite)?.duration
}

// TODO: Validate
/**
 * Return the detail panel's title lines for an episode as the episode title choice says. The primary website's lines
 * are shown, and the two difference choices add the other website's version of a line in parentheses after it
 * wherever the two differ. An episode that is not linked to TMDB shows its own lines with nothing in parentheses. A
 * missing show name is replaced by the other website's.
 */
fun buildDetailTitleLines(video: GuideVideo, episodeTitleChoice: EpisodeTitleChoice): EpisodeDetailTitleLines {
    if (video.isInternetArchiveUploaderVideo) return buildInternetArchiveUploaderDetailTitleLines(video, episodeTitleChoice)
    if (video.tmdbTitles == null) {
        return EpisodeDetailTitleLines(
            video.sourceTitles.titleName?.let(::EpisodeTitleLine),
            buildSeasonAndEpisodeLines(video, video.sourceTitles, EpisodeTitleWebsite.SOURCE),
            differingOtherWebsite = null,
        )
    }
    val primaryWebsite = episodeTitleChoice.primaryWebsite
    val otherWebsite = primaryWebsite.otherWebsite
    val primaryTitles = getWebsiteTitles(video, primaryWebsite)!!
    val otherTitles = getWebsiteTitles(video, otherWebsite)!!
    if (!episodeTitleChoice.showsOtherWebsiteDifferences) {
        return EpisodeDetailTitleLines(
            (primaryTitles.titleName ?: otherTitles.titleName)?.let(::EpisodeTitleLine),
            buildSeasonAndEpisodeLines(video, primaryTitles, primaryWebsite),
            differingOtherWebsite = null,
        )
    }

    // A show name missing on one side is replaced by the other side's, so it is not a difference.
    val titleNameDiffers = primaryTitles.titleName != null && otherTitles.titleName != null &&
        anyPairedValueDiffers(listOf(primaryTitles.titleName to otherTitles.titleName))
    val titleNameLine = primaryLineWithDifferingOtherLine(
        (primaryTitles.titleName ?: otherTitles.titleName)?.let(::EpisodeTitleLine),
        otherTitles.titleName?.let(::EpisodeTitleLine),
        titleNameDiffers,
    )
    val seasonNumberPair =
        formatNumberWithoutTrailingZero(primaryTitles.seasonNumber) to formatNumberWithoutTrailingZero(otherTitles.seasonNumber)
    val episodeNumberAndNamePairs = listOf(
        formatNumberWithoutTrailingZero(primaryTitles.episodeNumber) to formatNumberWithoutTrailingZero(otherTitles.episodeNumber),
        primaryTitles.episodeName to otherTitles.episodeName,
    )
    val episodeDiffers = anyPairedValueDiffers(episodeNumberAndNamePairs)
    val seasonAndEpisodeLines = when {
        video.showsMovieLabel -> listOf(EpisodeTitleLine("Movie"))
        video.isYouTubeChannelVideo -> {
            val (primaryPlaylistLine, primaryVideoLine) = buildYouTubeSeasonAndEpisodeLines(primaryTitles, primaryWebsite)
            val (otherPlaylistLine, otherVideoLine) = buildYouTubeSeasonAndEpisodeLines(otherTitles, otherWebsite)
            val playlistDiffers = anyPairedValueDiffers(listOf(seasonNumberPair, primaryTitles.seasonName to otherTitles.seasonName))
            listOfNotNull(
                primaryLineWithDifferingOtherLine(primaryPlaylistLine, otherPlaylistLine, playlistDiffers),
                primaryLineWithDifferingOtherLine(primaryVideoLine, otherVideoLine, episodeDiffers),
            )
        }
        else -> {
            val primarySeasonNameForComparison = seasonNameForComparison(primaryTitles)
            val otherSeasonNameForComparison = seasonNameForComparison(otherTitles)
            // A season name missing on one side, or one that only restates the season number, is not treated as a
            // difference.
            val seasonNamePairsForComparison =
                if (primarySeasonNameForComparison != null && otherSeasonNameForComparison != null) {
                    listOf(primarySeasonNameForComparison to otherSeasonNameForComparison)
                } else {
                    emptyList()
                }
            val seasonDiffers = anyPairedValueDiffers(listOf(seasonNumberPair) + seasonNamePairsForComparison)
            listOfNotNull(
                primaryLineWithDifferingOtherLine(buildSeasonLine(primaryTitles), buildSeasonLine(otherTitles), seasonDiffers),
                primaryLineWithDifferingOtherLine(buildEpisodeLine(primaryTitles), buildEpisodeLine(otherTitles), episodeDiffers),
            )
        }
    }
    return EpisodeDetailTitleLines(titleNameLine, seasonAndEpisodeLines, otherWebsite)
}
