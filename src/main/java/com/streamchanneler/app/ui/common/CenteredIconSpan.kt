// TODO: Validate
package com.streamchanneler.app.ui.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.text.style.ReplacementSpan

// TODO: Validate
/**
 * An icon drawn inside a line of text, centered on the text's height and followed by a small gap. ImageSpan can only
 * center an icon from Android 10, and this app supports older versions.
 */
class CenteredIconSpan(
    private val iconDrawable: Drawable,
    private val iconWidth: Int,
    private val iconHeight: Int,
    private val gapAfterIcon: Int,
) : ReplacementSpan() {
    // TODO: Validate
    override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fontMetrics: Paint.FontMetricsInt?): Int {
        // The line keeps the text's own height, so the icon does not make the line taller.
        if (fontMetrics != null) paint.getFontMetricsInt(fontMetrics)
        return iconWidth + gapAfterIcon
    }

    // TODO: Validate
    override fun draw(
        canvas: Canvas,
        text: CharSequence?,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        val textFontMetrics = paint.fontMetricsInt
        val textCenterY = y + (textFontMetrics.ascent + textFontMetrics.descent) / 2
        val iconTop = textCenterY - iconHeight / 2
        val iconLeft = x.toInt()
        iconDrawable.setBounds(iconLeft, iconTop, iconLeft + iconWidth, iconTop + iconHeight)
        iconDrawable.draw(canvas)
    }
}
