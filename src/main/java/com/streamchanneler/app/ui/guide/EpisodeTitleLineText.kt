// TODO: Validate
package com.streamchanneler.app.ui.guide

import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.streamchanneler.app.data.EpisodeTitleLine
import com.streamchanneler.app.data.EpisodeTitleWebsite
import com.streamchanneler.app.ui.common.CenteredIconSpan
import com.streamchanneler.app.ui.common.ImageLoader
import com.streamchanneler.app.ui.common.SourceFaviconDrawable
import com.streamchanneler.app.ui.common.TmdbLogoDrawable
import com.streamchanneler.app.ui.common.UiColors
import com.streamchanneler.app.ui.common.dp
import com.streamchanneler.app.ui.common.sourceFaviconWidth

// TODO: Validate
// The character a span replaces with an icon.
private const val OBJECT_REPLACEMENT_CHARACTER = "￼"

// TODO: Validate
/** How opaque the other website's part in parentheses is, so it reads as grayed out next to the main text. */
private const val DIFFERING_OTHER_WEBSITE_ALPHA = 0.7f

// TODO: Validate
/**
 * Return a title line's text the way the website's episode cards write it. The label comes first, and only the line's
 * text is bold. The other website's differing version follows in parentheses and grayed out, after that website's icon
 * sized to the text's height.
 *
 * TODO: Warning: This docstring was AI generated.
 */
internal fun titleLineText(
    label: String?,
    lineText: CharSequence?,
    isBold: Boolean,
    differingOtherWebsiteLine: EpisodeTitleLine?,
    otherWebsiteIcon: Drawable?,
    lineTextView: TextView,
): CharSequence {
    val shownLineText = SpannableStringBuilder()
    // The line's bold is a span on its main text, so the grayed out part in parentheses can stay regular weight.
    appendLabelAndText(shownLineText, label, lineText, isBold)
    if (differingOtherWebsiteLine == null) return shownLineText
    val differingPartStart = shownLineText.length
    shownLineText.append(" (")
    if (otherWebsiteIcon != null) {
        otherWebsiteIcon.alpha = (255 * DIFFERING_OTHER_WEBSITE_ALPHA).toInt()
        val iconHeight = lineTextView.textSize.toInt()
        val iconWidth = if (otherWebsiteIcon is TmdbLogoDrawable) {
            iconHeight * 2
        } else {
            sourceFaviconWidth(otherWebsiteIcon.intrinsicWidth, otherWebsiteIcon.intrinsicHeight, iconHeight)
        }
        shownLineText.append(
            OBJECT_REPLACEMENT_CHARACTER,
            CenteredIconSpan(otherWebsiteIcon, iconWidth, iconHeight, gapAfterIcon = lineTextView.context.dp(4)),
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }
    appendLabelAndText(
        shownLineText,
        differingOtherWebsiteLine.label,
        differingOtherWebsiteLine.text,
        differingOtherWebsiteLine.isBold,
    )
    shownLineText.append(")")
    shownLineText.setSpan(
        ForegroundColorSpan(ColorUtils.setAlphaComponent(UiColors.TEXT_MUTED, (255 * DIFFERING_OTHER_WEBSITE_ALPHA).toInt())),
        differingPartStart,
        shownLineText.length,
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
    )
    return shownLineText
}

// TODO: Validate
/** Append the label and a space before the text. A line without text writes nothing, not even its label. */
private fun appendLabelAndText(shownLineText: SpannableStringBuilder, label: String?, lineText: CharSequence?, isBold: Boolean) {
    if (lineText == null) return
    if (label != null) shownLineText.append(label).append(" ")
    val boldPartStart = shownLineText.length
    shownLineText.append(lineText)
    if (isBold) shownLineText.setSpan(StyleSpan(Typeface.BOLD), boldPartStart, shownLineText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
}

// TODO: Validate
/**
 * Return the icon of the website whose differing values are put in parentheses, or null when there is none or the
 * source's favicon has not loaded yet.
 */
internal fun differingOtherWebsiteIcon(
    differingOtherWebsite: EpisodeTitleWebsite?,
    sourceFaviconUrl: String?,
    imageLoader: ImageLoader,
): Drawable? = when (differingOtherWebsite) {
    EpisodeTitleWebsite.TMDB -> TmdbLogoDrawable()
    EpisodeTitleWebsite.SOURCE -> imageLoader.cachedBitmap(sourceFaviconUrl)?.let(::SourceFaviconDrawable)
    null -> null
}
