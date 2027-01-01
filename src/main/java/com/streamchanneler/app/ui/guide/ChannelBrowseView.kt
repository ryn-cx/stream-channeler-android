// TODO: Validate
package com.streamchanneler.app.ui.guide

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.graphics.Rect
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.text.SpannableStringBuilder
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.streamchanneler.app.data.EpisodeTitleChoice
import com.streamchanneler.app.data.GuideChannel
import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.data.buildDetailTitleLines
import com.streamchanneler.app.data.getShownAirDate
import com.streamchanneler.app.data.getShownDuration
import com.streamchanneler.app.ui.common.ImageLoader
import com.streamchanneler.app.ui.common.SourceFaviconImageView
import com.streamchanneler.app.ui.common.UiColors
import com.streamchanneler.app.ui.common.actionButton
import com.streamchanneler.app.ui.common.dp
import com.streamchanneler.app.ui.common.dpFloat
import com.streamchanneler.app.ui.common.roundedBackground
import java.util.UUID

// TODO: Validate
/** How many episodes are kept loaded past the shown rows. This is the size of one page of episodes. */
private const val EXTRA_LOADED_EPISODE_COUNT = 512

// TODO: Validate
/**
 * A full screen list of a channel's loaded episodes, shown over the guide like a TV app's episode list. Each row has
 * the episode's place in the channel, its still, its titles, and its description. Choosing a row plays it, holding
 * select opens its menu, and a page of episodes is kept loaded past the shown rows.
 *
 * TODO: Warning: This docstring was AI generated.
 */
class ChannelBrowseView(
    context: Context,
    private val imageLoader: ImageLoader,
    private val listener: Listener,
) : LinearLayout(context) {
    // TODO: Validate
    interface Listener {
        // TODO: Validate
        fun onBrowsedVideoChosen(channel: GuideChannel, video: GuideVideo)

        // TODO: Validate
        fun onBrowsedVideoMenuRequested(channel: GuideChannel, video: GuideVideo)

        // TODO: Validate
        fun onBrowsedVideosNearEnd(channel: GuideChannel)

        // TODO: Validate
        fun onBrowsedChannelShuffleEpisodesChosen(channel: GuideChannel)

        // TODO: Validate
        fun onBrowsedChannelReorderEpisodesChosen(channel: GuideChannel)

        // TODO: Validate
        fun onBrowsedChannelRefreshEpisodesChosen(channel: GuideChannel)
    }

    // TODO: Validate
    var shownChannel: GuideChannel? = null
        private set

    // TODO: Validate
    private var episodeTitleChoice: EpisodeTitleChoice? = null

    // TODO: Validate
    private val channelNameText = singleLineText(context, 24f, UiColors.TEXT).apply { setTypeface(typeface, Typeface.BOLD) }

    // TODO: Validate
    private val channelAuthorText = singleLineText(context, 14f, UiColors.TEXT_MUTED)

    // TODO: Validate
    private val channelOrderText = singleLineText(context, 14f, UiColors.TEXT).apply {
        setTypeface(typeface, Typeface.BOLD)
        visibility = View.GONE
    }

    // TODO: Validate
    private val shuffleEpisodesButton: Button = context.actionButton("Shuffle Episodes") {
        shownChannel?.let(listener::onBrowsedChannelShuffleEpisodesChosen)
    }

    // TODO: Validate
    private val reorderEpisodesButton: Button = context.actionButton("Reorder Episodes") {
        shownChannel?.let(listener::onBrowsedChannelReorderEpisodesChosen)
    }

    // TODO: Validate
    private val refreshEpisodesButton: Button = context.actionButton("Refresh Episodes") {
        shownChannel?.let(listener::onBrowsedChannelRefreshEpisodesChosen)
    }

    // TODO: Validate
    private val channelActionButtonRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        for (channelActionButton in listOf(shuffleEpisodesButton, refreshEpisodesButton, reorderEpisodesButton)) {
            addView(channelActionButton, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = context.dp(8) })
        }
    }

    // TODO: Validate
    private val episodeRowsAdapter = EpisodeRowsAdapter()

    // TODO: Validate
    private val episodeRowsList = RecyclerView(context).apply {
        layoutManager = InstantFocusScrollingLayoutManager(context)
        adapter = episodeRowsAdapter
        clipToPadding = false
        setPadding(context.dp(4), context.dp(4), context.dp(4), context.dp(24))
        // The rows change size when focused only through their border, so item animations only make focus jump.
        itemAnimator = null
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(UiColors.BACKGROUND)
        setPadding(context.dp(32), context.dp(24), context.dp(32), 0)
        isClickable = true
        addView(channelNameText, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(
            channelAuthorText,
            LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(0, context.dp(4), 0, context.dp(12)) },
        )
        // The author line's bottom margin already separates the header from the buttons, so this line sits up against it.
        addView(
            channelOrderText,
            LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(0, -context.dp(8), 0, context.dp(12)) },
        )
        addView(
            channelActionButtonRow,
            LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(0, 0, 0, context.dp(16)) },
        )
        addView(episodeRowsList, LayoutParams(MATCH_PARENT, 0, 1f))
    }

    // TODO: Validate
    fun show(channel: GuideChannel, shownEpisodeTitleChoice: EpisodeTitleChoice, showsRefreshEpisodesButton: Boolean) {
        shownChannel = null
        showChannelOrderLabel(null)
        // Refreshing a channel's episodes needs an account, like the guide's channel menu.
        refreshEpisodesButton.visibility = if (showsRefreshEpisodesButton) View.VISIBLE else View.GONE
        showChannel(channel, shownEpisodeTitleChoice)
        visibility = View.VISIBLE
        episodeRowsList.scrollToPosition(0)
        episodeRowsList.post { episodeRowsList.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus() }
    }

    // TODO: Validate
    fun hide() {
        visibility = View.GONE
        shownChannel = null
        showChannelOrderLabel(null)
        episodeRowsAdapter.showVideos(emptyList())
    }

    // TODO: Validate
    /** Shows which channel order the episodes are in, or hides the line while they are in the channel's default order. */
    fun showChannelOrderLabel(channelOrderLabel: String?) {
        channelOrderText.text = channelOrderLabel?.let { "In $it order" }.orEmpty()
        channelOrderText.visibility = if (channelOrderLabel == null) View.GONE else View.VISIBLE
    }

    // TODO: Validate
    /** Shows the channel's latest videos, such as a newly loaded page or a new order, in place of the shown ones. */
    fun showChannel(channel: GuideChannel, shownEpisodeTitleChoice: EpisodeTitleChoice) {
        shownChannel = channel
        episodeTitleChoice = shownEpisodeTitleChoice
        channelNameText.text = channel.displayName
        // The guide's detail panel names a channel's maker the same way.
        channelAuthorText.text = channel.authorUsername?.let { "by $it" }.orEmpty()
        episodeRowsAdapter.showVideos(channel.videos)
    }

    // TODO: Validate
    /**
     * Moves focus up or down one row itself instead of leaving it to the focus search. When up or down is held, the
     * focus search can look for the next row before it is laid out, find nothing, and leave focus on a row that has
     * scrolled off the screen. Here the next row is scrolled to first when it is not laid out yet, and focused once it
     * is. Up from the first row focuses the channel's buttons above the rows, and down from those buttons focuses the
     * first row on the screen.
     *
     * TODO: Warning: This docstring was AI generated.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val rowStep = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN -> 1
            KeyEvent.KEYCODE_DPAD_UP -> -1
            else -> return super.dispatchKeyEvent(event)
        }
        if (visibility != View.VISIBLE) return super.dispatchKeyEvent(event)
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val isChannelActionButtonFocused = channelActionButtonRow.hasFocus()
        if (isChannelActionButtonFocused && rowStep < 0) return true
        val focusedRowView = episodeRowsList.focusedChild
        val focusedRowIndex = focusedRowView?.let(episodeRowsList::getChildAdapterPosition) ?: RecyclerView.NO_POSITION
        if (focusedRowIndex == 0 && rowStep < 0) {
            shuffleEpisodesButton.requestFocus()
            return true
        }
        val lastRowIndex = episodeRowsAdapter.itemCount - 1
        if (lastRowIndex < 0) return true
        val nextFocusedRowIndex = if (isChannelActionButtonFocused || focusedRowIndex == RecyclerView.NO_POSITION) {
            // Focus was lost, so it comes back on the first row that is on the screen.
            (episodeRowsList.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition().coerceAtLeast(0)
        } else {
            (focusedRowIndex + rowStep).coerceIn(0, lastRowIndex)
        }
        focusRow(nextFocusedRowIndex)
        return true
    }

    // TODO: Validate
    /** Focuses the row at an index, scrolling to it first when it is not laid out. */
    private fun focusRow(rowIndex: Int) {
        val laidOutRowView = episodeRowsList.findViewHolderForAdapterPosition(rowIndex)?.itemView
        if (laidOutRowView != null) {
            laidOutRowView.requestFocus()
            return
        }
        episodeRowsList.scrollToPosition(rowIndex)
        episodeRowsList.post { episodeRowsList.findViewHolderForAdapterPosition(rowIndex)?.itemView?.requestFocus() }
    }

    // TODO: Validate
    /** Keeps focus on the rows, so moving past the list's edge does not focus the guide behind it. */
    override fun focusSearch(focused: View?, direction: Int): View? {
        val nextFocusedView = super.focusSearch(focused, direction)
        var nextFocusedViewAncestor = nextFocusedView?.parent
        while (nextFocusedViewAncestor != null && nextFocusedViewAncestor != this) {
            nextFocusedViewAncestor = nextFocusedViewAncestor.parent
        }
        return if (nextFocusedViewAncestor == this) nextFocusedView else focused
    }

    // TODO: Validate
    fun openFocusedVideoMenu(): Boolean {
        val channel = shownChannel ?: return false
        val focusedRowView = episodeRowsList.focusedChild ?: return false
        val focusedVideoIndex = episodeRowsList.getChildAdapterPosition(focusedRowView)
        val focusedVideo = channel.videos.getOrNull(focusedVideoIndex) ?: return false
        listener.onBrowsedVideoMenuRequested(channel, focusedVideo)
        return true
    }

    // TODO: Validate
    private inner class EpisodeRowsAdapter : RecyclerView.Adapter<EpisodeRowViewHolder>() {
        // TODO: Validate
        private var shownVideos: List<GuideVideo> = emptyList()

        init {
            // Stable ids keep the focused row focused when the list is replaced after a reorder.
            setHasStableIds(true)
        }

        // TODO: Validate
        @SuppressLint("NotifyDataSetChanged")
        fun showVideos(videos: List<GuideVideo>) {
            val previousVideos = shownVideos
            shownVideos = videos
            val onlyAppendedVideos = videos.size > previousVideos.size &&
                previousVideos.indices.all { videoIndex -> videos[videoIndex] == previousVideos[videoIndex] }
            if (onlyAppendedVideos) {
                notifyItemRangeInserted(previousVideos.size, videos.size - previousVideos.size)
            } else {
                notifyDataSetChanged()
            }
        }

        // TODO: Validate
        override fun getItemCount(): Int = shownVideos.size

        // TODO: Validate
        override fun getItemId(position: Int): Long =
            UUID.fromString(shownVideos[position].episodeId).let { it.mostSignificantBits xor it.leastSignificantBits }

        // TODO: Validate
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EpisodeRowViewHolder =
            EpisodeRowViewHolder(context)

        // TODO: Validate
        override fun onBindViewHolder(holder: EpisodeRowViewHolder, position: Int) {
            val video = shownVideos[position]
            holder.showVideo(video, position, episodeTitleChoice ?: return)
            val channel = shownChannel ?: return
            // Keeps a whole page loaded past every shown row, so the next page is already there when it is reached.
            if (channel.hasMoreVideos && position >= shownVideos.size - EXTRA_LOADED_EPISODE_COUNT) {
                listener.onBrowsedVideosNearEnd(channel)
            }
        }
    }

    // TODO: Validate
    /**
     * An episode row laid out like a TV app's episode list: the episode's place in the channel, its still, then its
     * titles written like the website's episode cards, with the air date and duration on the right and the
     * description underneath.
     *
     * TODO: Warning: This docstring was AI generated.
     */
    private inner class EpisodeRowViewHolder(context: Context) : RecyclerView.ViewHolder(LinearLayout(context)) {
        // TODO: Validate
        private val channelPositionText = singleLineText(context, 22f, UiColors.TEXT_MUTED).apply {
            gravity = Gravity.CENTER
        }

        // TODO: Validate
        private val thumbnailImage = SixteenByNineImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(UiColors.SURFACE_RAISED)
        }

        // TODO: Validate
        private val sourceFaviconImage = SourceFaviconImageView(context)

        // TODO: Validate
        private val titleNameText = singleLineText(context, 16f, UiColors.TEXT)

        // TODO: Validate
        private val airDateAndDurationText = singleLineText(context, 13f, UiColors.TEXT_MUTED)

        // TODO: Validate
        private val seasonAndEpisodeLinesText = singleLineText(context, 13f, UiColors.TEXT_MUTED)

        // TODO: Validate
        private val descriptionText = singleLineText(context, 12f, UiColors.TEXT_MUTED).apply { maxLines = 2 }

        // TODO: Validate
        private var shownVideo: GuideVideo? = null

        init {
            // The name row is the website icon and the name on the left, and the air date and duration stacked on the
            // right, like on the website's cards.
            val nameRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(
                    sourceFaviconImage,
                    LayoutParams(WRAP_CONTENT, context.dp(18)).apply { marginEnd = context.dp(8) },
                )
                addView(titleNameText, LayoutParams(0, WRAP_CONTENT, 1f))
                addView(
                    airDateAndDurationText,
                    LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = context.dp(12) },
                )
            }
            val textColumn = LinearLayout(context).apply {
                orientation = VERTICAL
                addView(nameRow, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(seasonAndEpisodeLinesText, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(
                    descriptionText,
                    LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(2) },
                )
            }
            (itemView as LinearLayout).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    setMargins(0, context.dp(2), 0, context.dp(2))
                }
                setPadding(context.dp(4), context.dp(4), context.dp(12), context.dp(4))
                background = rowBackground(context)
                isFocusable = true
                isClickable = true
                addView(channelPositionText, LayoutParams(context.dp(48), WRAP_CONTENT))
                addView(
                    thumbnailImage,
                    LayoutParams(context.dp(128), WRAP_CONTENT).apply { marginEnd = context.dp(14) },
                )
                addView(textColumn, LayoutParams(0, WRAP_CONTENT, 1f))
                setOnClickListener {
                    val channel = shownChannel ?: return@setOnClickListener
                    shownVideo?.let { chosenVideo -> listener.onBrowsedVideoChosen(channel, chosenVideo) }
                }
                setOnLongClickListener {
                    val channel = shownChannel ?: return@setOnLongClickListener false
                    shownVideo?.let { chosenVideo -> listener.onBrowsedVideoMenuRequested(channel, chosenVideo) }
                    true
                }
            }
        }

        // TODO: Validate
        fun showVideo(video: GuideVideo, videoIndex: Int, shownEpisodeTitleChoice: EpisodeTitleChoice) {
            shownVideo = video
            channelPositionText.text = (videoIndex + 1).toString()
            // Watched episodes are faded like on the website's channel page.
            itemView.alpha = if (video.watched) 0.4f else 1f
            val thumbnailUrl = video.thumbnailUrl
            thumbnailImage.tag = thumbnailUrl
            thumbnailImage.setImageBitmap(imageLoader.cachedBitmap(thumbnailUrl))
            imageLoader.loadBitmap(thumbnailUrl) { loadedBitmap ->
                if (thumbnailImage.tag == thumbnailUrl) thumbnailImage.setImageBitmap(loadedBitmap)
            }
            imageLoader.showImageInView(sourceFaviconImage, video.faviconUrl)
            val description = video.description?.trim().orEmpty()
            descriptionText.text = description
            descriptionText.visibility = if (description.isEmpty()) View.GONE else View.VISIBLE
            showTitleText(video, shownEpisodeTitleChoice)
            val detailTitleLines = buildDetailTitleLines(video, shownEpisodeTitleChoice)
            if (detailTitleLines.showsSourceFavicon && imageLoader.cachedBitmap(video.faviconUrl) == null) {
                // The text is written without the favicon in parentheses until the favicon loads, and then again with it.
                imageLoader.loadBitmap(video.faviconUrl) {
                    if (shownVideo == video) showTitleText(video, shownEpisodeTitleChoice)
                }
            }
        }

        // TODO: Validate
        private fun showTitleText(video: GuideVideo, shownEpisodeTitleChoice: EpisodeTitleChoice) {
            val detailTitleLines = buildDetailTitleLines(video, shownEpisodeTitleChoice)
            val otherWebsiteIcon = differingOtherWebsiteIcon(detailTitleLines.differingOtherWebsite, video.faviconUrl, imageLoader)
            val titleNameLine = detailTitleLines.titleNameLine
            titleNameText.text = if (titleNameLine == null) {
                ""
            } else {
                titleLineText(
                    titleNameLine.label,
                    titleNameLine.text,
                    isBold = true,
                    titleNameLine.differingOtherWebsiteLine,
                    otherWebsiteIcon,
                    titleNameText,
                )
            }
            airDateAndDurationText.text = listOfNotNull(
                getShownAirDate(video, shownEpisodeTitleChoice)?.let(::formatAirDate),
                getShownDuration(video, shownEpisodeTitleChoice)?.let(::formatVideoDuration),
            ).joinToString("  ·  ")
            // The season and episode lines share one line so each row stays short.
            val seasonAndEpisodeLinesTogether = SpannableStringBuilder()
            for (seasonOrEpisodeLine in detailTitleLines.seasonAndEpisodeLines) {
                if (seasonAndEpisodeLinesTogether.isNotEmpty()) seasonAndEpisodeLinesTogether.append("  ·  ")
                seasonAndEpisodeLinesTogether.append(
                    titleLineText(
                        seasonOrEpisodeLine.label,
                        seasonOrEpisodeLine.text,
                        seasonOrEpisodeLine.isBold,
                        seasonOrEpisodeLine.differingOtherWebsiteLine,
                        otherWebsiteIcon,
                        seasonAndEpisodeLinesText,
                    ),
                )
            }
            seasonAndEpisodeLinesText.text = seasonAndEpisodeLinesTogether
            seasonAndEpisodeLinesText.visibility =
                if (seasonAndEpisodeLinesTogether.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    // TODO: Validate
    private fun singleLineText(context: Context, textSizeInSp: Float, textColor: Int): TextView = TextView(context).apply {
        textSize = textSizeInSp
        setTextColor(textColor)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    // TODO: Validate
    private fun rowBackground(context: Context): StateListDrawable {
        val cornerRadius = context.dpFloat(8f)
        return StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_focused),
                roundedBackground(UiColors.SURFACE_RAISED, UiColors.ACCENT, cornerRadius, context.dp(3)),
            )
            addState(intArrayOf(), roundedBackground(UiColors.SURFACE, UiColors.SURFACE, cornerRadius, context.dp(3)))
        }
    }
}

// TODO: Validate
/** An image view that is always 16:9, like the episode stills on the website's cards. */
private class SixteenByNineImageView(context: Context) : ImageView(context) {
    // TODO: Validate
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val imageWidth = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(imageWidth, imageWidth * 9 / 16)
    }
}

// TODO: Validate
/**
 * A list layout that scrolls a newly focused row into view at once instead of smoothly. A smooth scroll falls behind
 * when up or down is held, and the focused row ends up off the screen.
 *
 * TODO: Warning: This docstring was AI generated.
 */
private class InstantFocusScrollingLayoutManager(context: Context) : LinearLayoutManager(context) {
    // TODO: Validate
    override fun requestChildRectangleOnScreen(
        parent: RecyclerView,
        child: View,
        rect: Rect,
        immediate: Boolean,
        focusedChildVisible: Boolean,
    ): Boolean = super.requestChildRectangleOnScreen(parent, child, rect, true, focusedChildVisible)
}
