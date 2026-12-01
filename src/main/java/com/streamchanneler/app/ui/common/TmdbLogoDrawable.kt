// TODO: Validate
package com.streamchanneler.app.ui.common

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable

// TODO: Validate
/**
 * TMDB's short logo: the word TMDB in dark blue on a rounded badge with TMDB's green to blue gradient. It is drawn in
 * code like the website's tmdb-short.svg, because vector drawables cannot draw text. The badge is twice as wide as it
 * is tall.
 */
class TmdbLogoDrawable : Drawable() {
    // TODO: Validate
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // TODO: Validate
    private val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0d253f")
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    // TODO: Validate
    private val badgeBounds = RectF()

    // TODO: Validate
    override fun draw(canvas: Canvas) {
        badgeBounds.set(bounds)
        badgePaint.shader = LinearGradient(
            badgeBounds.left,
            0f,
            badgeBounds.right,
            0f,
            intArrayOf(Color.parseColor("#90cea1"), Color.parseColor("#3cbec9"), Color.parseColor("#00b3e5")),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP,
        )
        val cornerRadius = badgeBounds.height() * BADGE_CORNER_RADIUS_FRACTION
        canvas.drawRoundRect(badgeBounds, cornerRadius, cornerRadius, badgePaint)
        wordPaint.textSize = badgeBounds.height() * WORD_HEIGHT_FRACTION
        // Scales the word so it fills the same share of the badge's width as in the website's logo.
        wordPaint.textScaleX = 1f
        wordPaint.textScaleX = badgeBounds.width() * WORD_WIDTH_FRACTION / wordPaint.measureText(TMDB_WORD)
        val wordBaseline = badgeBounds.centerY() - (wordPaint.ascent() + wordPaint.descent()) / 2f
        canvas.drawText(TMDB_WORD, badgeBounds.centerX(), wordBaseline, wordPaint)
    }

    // TODO: Validate
    override fun setAlpha(alpha: Int) {
        badgePaint.alpha = alpha
        wordPaint.alpha = alpha
    }

    // TODO: Validate
    override fun setColorFilter(colorFilter: ColorFilter?) {
        badgePaint.colorFilter = colorFilter
        wordPaint.colorFilter = colorFilter
    }

    // TODO: Validate
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val TMDB_WORD = "TMDB"

        // TODO: Validate
        // These fractions match the website's tmdb-short.svg, a 575 by 290 badge with 150 high text 440 wide.
        const val BADGE_CORNER_RADIUS_FRACTION = 28f / 290f

        // TODO: Validate
        const val WORD_HEIGHT_FRACTION = 150f / 290f

        // TODO: Validate
        const val WORD_WIDTH_FRACTION = 440f / 575f
    }
}
