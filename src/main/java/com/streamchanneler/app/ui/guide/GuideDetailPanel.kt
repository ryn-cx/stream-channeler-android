// TODO: Validate
package com.streamchanneler.app.ui.guide

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import com.streamchanneler.app.data.EpisodeTitleChoice
import com.streamchanneler.app.data.EpisodeDetailTitleLines
import com.streamchanneler.app.data.EpisodeTitleLine
import com.streamchanneler.app.data.EpisodeTitleWebsite
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.data.detailTitleLinesOf
import com.streamchanneler.app.data.shownAirDateOf
import com.streamchanneler.app.data.shownDurationOf
import com.streamchanneler.app.data.formatNumberWithoutTrailingZero
import com.streamchanneler.app.ui.common.AutoScrollingTextLine
import com.streamchanneler.app.ui.common.CenteredIconSpan
import com.streamchanneler.app.ui.common.ImageLoader
import com.streamchanneler.app.ui.common.SourceFaviconDrawable
import com.streamchanneler.app.ui.common.SourceFaviconImageView
import com.streamchanneler.app.ui.common.TmdbLogoDrawable
import com.streamchanneler.app.ui.common.UiColors
import com.streamchanneler.app.ui.common.dp
import com.streamchanneler.app.ui.common.dpFloat
import com.streamchanneler.app.ui.common.fullWidthLayoutParams
import com.streamchanneler.app.ui.common.roundedBackground
import com.streamchanneler.app.ui.common.sourceFaviconWidth
import com.streamchanneler.app.ui.common.unfocusableTextLabel

// TODO: Validate
private sealed interface ShownGuideDetails {
    // TODO: Validate
    data class Video(
        val scheduledVideo: ScheduledVideo,
        val windowStart: Long,
        val episodeTitleChoice: EpisodeTitleChoice,
    ) : ShownGuideDetails

    // TODO: Validate
    data class Channel(val guideRow: GuideRow) : ShownGuideDetails

    // TODO: Validate
    data class LoadMoreVideos(val guideRow: GuideRow) : ShownGuideDetails
}

// TODO: Validate
/** One line of the detail panel's show name or episode lines. */
private data class DetailPanelTextLine(
    val text: CharSequence,
    val isBold: Boolean = false,
    /** The other website's version of the line, shown in parentheses after its icon, or null when there is none. */
    val differingOtherWebsiteText: String? = null,
)

// TODO: Validate
internal class GuideDetailPanel(context: Context, private val imageLoader: ImageLoader, thumbnailHeight: Int) {
    // TODO: Validate
    private var shownGuideDetails: ShownGuideDetails? = null

    // TODO: Validate
    private var shownDifferingOtherWebsite: EpisodeTitleWebsite? = null

    // TODO: Validate
    private var shownSourceFaviconUrl: String? = null

    // TODO: Validate
    private fun isAlreadyShowing(guideDetailsToShow: ShownGuideDetails): Boolean {
        // The guide shows the focused cell again after every rebuild. Filling the panel lays the screen out
        // again, so the panel skips details it already shows.
        if (shownGuideDetails == guideDetailsToShow) return true
        shownGuideDetails = guideDetailsToShow
        return false
    }

    // TODO: Validate
    private val thumbnailImage = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = roundedBackground(UiColors.SURFACE, UiColors.BORDER, context.dpFloat(4f), 0)
        clipToOutline = true
    }
    // TODO: Validate
    private val channelNameText =
        context.unfocusableTextLabel("", 12f, UiColors.ACCENT, isBold = true).apply { isAllCaps = true }
    // TODO: Validate
    private val titleLinesColumn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    // TODO: Validate
    private val seasonAndEpisodeLinesColumn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    // TODO: Validate
    private val airDateColumn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    // TODO: Validate
    private val airingTimeAndDurationColumn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    // TODO: Validate
    private val sourceFaviconImage = SourceFaviconImageView(context)
    // TODO: Validate
    private val actionHintText = context.unfocusableTextLabel("", 14f, UiColors.TEXT_SECONDARY)
    // TODO: Validate
    private val descriptionText = context.unfocusableTextLabel("", 14f, UiColors.TEXT_SECONDARY).apply {
        gravity = Gravity.START or Gravity.TOP
        ellipsize = TextUtils.TruncateAt.END
        visibility = View.GONE
        addOnLayoutChangeListener { descriptionView, _, top, _, bottom, _, _, _, _ ->
            val fittingLineCount = maxOf(1, (bottom - top) / (descriptionView as TextView).lineHeight)
            if (descriptionView.maxLines != fittingLineCount) descriptionView.post { descriptionView.maxLines = fittingLineCount }
        }
    }

    // TODO: Validate
    val view: View

    init {
        val sourceFaviconAndTitleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            addView(
                sourceFaviconImage,
                LinearLayout.LayoutParams(WRAP_CONTENT, context.dp(20)).apply {
                    marginEnd = context.dp(8)
                    // Lines the favicon up with the first line of the 19sp show name.
                    topMargin = context.dp(4)
                },
            )
            addView(titleLinesColumn, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        val infoColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(channelNameText)
            addView(sourceFaviconAndTitleRow, context.fullWidthLayoutParams(4))
            addView(airDateColumn, context.fullWidthLayoutParams(2))
            addView(seasonAndEpisodeLinesColumn, context.fullWidthLayoutParams(2))
            addView(airingTimeAndDurationColumn, context.fullWidthLayoutParams(2))
            addView(actionHintText, context.fullWidthLayoutParams(8))
        }
        val thumbnailAndInfoRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(context.dp(20), context.dp(16), context.dp(16), context.dp(12))
            addView(
                thumbnailImage,
                LinearLayout.LayoutParams(thumbnailHeight * 16 / 9, thumbnailHeight).apply { marginEnd = context.dp(16) },
            )
            addView(infoColumn, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        val descriptionColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(16), context.dp(16), context.dp(20), context.dp(12))
            addView(descriptionText, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(thumbnailAndInfoRow, LinearLayout.LayoutParams(0, MATCH_PARENT, 0.58f))
            addView(descriptionColumn, LinearLayout.LayoutParams(0, MATCH_PARENT, 0.42f))
        }
    }

    // TODO: Validate
    fun showVideo(scheduledVideo: ScheduledVideo, windowStart: Long, episodeTitleChoice: EpisodeTitleChoice) {
        if (isAlreadyShowing(ShownGuideDetails.Video(scheduledVideo, windowStart, episodeTitleChoice))) return
        val video = scheduledVideo.video
        channelNameText.isVisible = false
        val detailTitleLines = detailTitleLinesOf(video, episodeTitleChoice)
        showVideoTitleLines(video, detailTitleLines)
        val shownVideoDetails = shownGuideDetails
        val linesShowSourceFavicon = detailTitleLines.differingOtherWebsite == EpisodeTitleWebsite.SOURCE &&
            (listOfNotNull(detailTitleLines.titleNameLine) + detailTitleLines.seasonAndEpisodeLines)
                .any { it.differingOtherWebsiteText != null }
        if (linesShowSourceFavicon && imageLoader.cachedBitmap(video.faviconUrl) == null) {
            // The lines are shown without the favicon until it loads, and are then shown again with it.
            imageLoader.loadBitmap(video.faviconUrl) {
                if (shownGuideDetails == shownVideoDetails) showVideoTitleLines(video, detailTitleLines)
            }
        }
        val videoDescription = video.description?.trim().orEmpty()
        descriptionText.text = videoDescription
        descriptionText.isVisible = videoDescription.isNotEmpty()
        showMutedDetailLine(airDateColumn, shownAirDateOf(video, episodeTitleChoice)?.let { "Aired: ${formatAirDate(it)}" })
        val videoAiringStart = windowStart + scheduledVideo.startMinute * MILLISECONDS_PER_MINUTE
        val videoAiringEnd = windowStart + scheduledVideo.endMinute * MILLISECONDS_PER_MINUTE
        showMutedDetailLine(
            airingTimeAndDurationColumn,
            listOfNotNull(
                shownDurationOf(video, episodeTitleChoice)?.let { "Duration: ${formatVideoDuration(it)}" },
                "Airing: ${formatSlotTime(videoAiringStart)} - ${formatSlotTime(videoAiringEnd)}",
            ).joinToString(" · "),
        )
        imageLoader.showImageInView(sourceFaviconImage, video.faviconUrl)
        imageLoader.showImageInView(thumbnailImage, video.thumbnailUrl)
        actionHintText.isVisible = false
    }

    // TODO: Validate
    /** Show the episode's show name line and its season and episode lines. */
    private fun showVideoTitleLines(video: GuideVideo, detailTitleLines: EpisodeDetailTitleLines) {
        shownDifferingOtherWebsite = detailTitleLines.differingOtherWebsite
        shownSourceFaviconUrl = video.faviconUrl
        showTitleLines(listOfNotNull(detailTitleLines.titleNameLine?.let(::detailPanelTextLineOf)))
        showSeasonAndEpisodeLines(detailTitleLines.seasonAndEpisodeLines.map(::detailPanelTextLineOf))
    }

    // TODO: Validate
    private fun detailPanelTextLineOf(episodeTitleLine: EpisodeTitleLine): DetailPanelTextLine =
        DetailPanelTextLine(episodeTitleLine.text, episodeTitleLine.isBold, episodeTitleLine.differingOtherWebsiteText)

    // TODO: Validate
    /**
     * Return the icon of the website whose differing values the shown lines put in parentheses, or null when there
     * is none or the source's favicon has not loaded yet.
     */
    private fun differingOtherWebsiteIcon(): Drawable? = when (shownDifferingOtherWebsite) {
        EpisodeTitleWebsite.TMDB -> TmdbLogoDrawable()
        EpisodeTitleWebsite.SOURCE ->
            imageLoader.cachedBitmap(shownSourceFaviconUrl)?.let(::SourceFaviconDrawable)
        null -> null
    }

    // TODO: Validate
    /**
     * Return the line's text, followed by the other website's differing version in parentheses with that website's
     * icon in front of it, sized to the text's height.
     */
    private fun detailPanelLineText(shownLine: DetailPanelTextLine, lineTextView: TextView, isBold: Boolean): CharSequence {
        val lineText = SpannableStringBuilder(shownLine.text)
        // The line's bold is a span on its main text, so the grayed out part in parentheses can stay regular weight.
        if (isBold) lineText.setSpan(StyleSpan(Typeface.BOLD), 0, lineText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val differingOtherWebsiteText = shownLine.differingOtherWebsiteText ?: return lineText
        val differingPartStart = lineText.length
        lineText.append(" (")
        differingOtherWebsiteIcon()?.let { otherWebsiteIcon ->
            otherWebsiteIcon.alpha = (255 * DIFFERING_OTHER_WEBSITE_ALPHA).toInt()
            val iconHeight = lineTextView.textSize.toInt()
            val iconWidth = if (otherWebsiteIcon is TmdbLogoDrawable) {
                iconHeight * 2
            } else {
                sourceFaviconWidth(otherWebsiteIcon.intrinsicWidth, otherWebsiteIcon.intrinsicHeight, iconHeight)
            }
            lineText.append(
                OBJECT_REPLACEMENT_CHARACTER,
                CenteredIconSpan(otherWebsiteIcon, iconWidth, iconHeight, gapAfterIcon = lineTextView.context.dp(4)),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        lineText.append(differingOtherWebsiteText).append(")")
        lineText.setSpan(
            ForegroundColorSpan(ColorUtils.setAlphaComponent(UiColors.TEXT_MUTED, (255 * DIFFERING_OTHER_WEBSITE_ALPHA).toInt())),
            differingPartStart,
            lineText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        return lineText
    }

    // TODO: Validate
    private fun showTitleLines(titleLines: List<DetailPanelTextLine>) {
        showAutoScrollingLines(titleLinesColumn, titleLines, textSize = 19f, textColor = UiColors.TEXT, isEveryLineBold = true)
    }

    // TODO: Validate
    private fun showSeasonAndEpisodeLines(seasonAndEpisodeLines: List<DetailPanelTextLine>) {
        showAutoScrollingLines(seasonAndEpisodeLinesColumn, seasonAndEpisodeLines, textSize = 14f, textColor = UiColors.TEXT_MUTED, isEveryLineBold = false)
        seasonAndEpisodeLinesColumn.isVisible = seasonAndEpisodeLines.isNotEmpty()
    }

    // TODO: Validate
    /**
     * Replace the column's lines with one single line per text. A line too wide to fit scrolls sideways, and the new
     * lines start that cycle from the start of their text.
     */
    private fun showAutoScrollingLines(
        column: LinearLayout,
        shownLines: List<DetailPanelTextLine>,
        textSize: Float,
        textColor: Int,
        isEveryLineBold: Boolean,
    ) {
        column.removeAllViews()
        for (shownLine in shownLines) {
            val lineTextView = column.context.unfocusableTextLabel("", textSize, textColor)
            lineTextView.text = detailPanelLineText(shownLine, lineTextView, isBold = isEveryLineBold || shownLine.isBold)
            column.addView(
                AutoScrollingTextLine(column.context, lineTextView),
                column.context.fullWidthLayoutParams(),
            )
        }
    }

    // TODO: Validate
    /** Show a single small muted line in the column, or hide the column when the line's text is null. */
    private fun showMutedDetailLine(column: LinearLayout, mutedLineText: String?) {
        showAutoScrollingLines(
            column,
            listOfNotNull(mutedLineText?.let(::DetailPanelTextLine)),
            textSize = 13f,
            textColor = UiColors.TEXT_MUTED,
            isEveryLineBold = false,
        )
        column.isVisible = mutedLineText != null
    }

    // TODO: Validate
    private fun hideAirDateAndAiringTimeLines() {
        showMutedDetailLine(airDateColumn, null)
        showMutedDetailLine(airingTimeAndDurationColumn, null)
    }

    // TODO: Validate
    fun showChannel(guideRow: GuideRow) {
        if (isAlreadyShowing(ShownGuideDetails.Channel(guideRow))) return
        channelNameText.text = formatNumberWithoutTrailingZero(guideRow.channel.number)?.let { "Channel $it" } ?: "Channel"
        channelNameText.isVisible = true
        descriptionText.isVisible = false
        val channelName = guideRow.channel.displayName
        val shownChannelName = if (guideRow.isFavorite) {
            SpannableString("★ $channelName").apply {
                setSpan(ForegroundColorSpan(UiColors.STAR), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else {
            channelName
        }
        showTitleLines(listOf(DetailPanelTextLine(shownChannelName)))
        val channelAuthorUsername = guideRow.channel.authorUsername
        showSeasonAndEpisodeLines(listOfNotNull(channelAuthorUsername?.let { DetailPanelTextLine("by $it") }))
        hideAirDateAndAiringTimeLines()
        sourceFaviconImage.isVisible = false
        imageLoader.showImageInView(thumbnailImage, guideRow.scheduledVideos.firstOrNull()?.video?.thumbnailUrl)
        val channelStatusText = guideRow.channelStatusText
        actionHintText.text = channelStatusText ?: ""
        actionHintText.isVisible = channelStatusText != null
    }

    // TODO: Validate
    fun showLoadMoreVideos(guideRow: GuideRow) {
        if (isAlreadyShowing(ShownGuideDetails.LoadMoreVideos(guideRow))) return
        channelNameText.text = guideRow.channel.displayName
        channelNameText.isVisible = true
        descriptionText.isVisible = false
        showTitleLines(listOf(DetailPanelTextLine("Load more episodes")))
        showSeasonAndEpisodeLines(listOf(DetailPanelTextLine("${guideRow.scheduledVideos.size} videos loaded")))
        hideAirDateAndAiringTimeLines()
        sourceFaviconImage.isVisible = false
        thumbnailImage.isVisible = false
        actionHintText.isVisible = true
        actionHintText.text = guideRow.channelStatusText ?: "Press Select to load more of this channel's episodes"
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        // The character a span replaces with an icon.
        const val OBJECT_REPLACEMENT_CHARACTER = "\uFFFC"

        // TODO: Validate
        /** How opaque the other website's part in parentheses is, so it reads as grayed out next to the main text. */
        const val DIFFERING_OTHER_WEBSITE_ALPHA = 0.7f
    }
}
