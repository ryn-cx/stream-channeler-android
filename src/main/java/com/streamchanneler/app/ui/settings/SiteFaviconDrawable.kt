// TODO: Validate
package com.streamchanneler.app.ui.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

// TODO: Validate
// The settings tabs and rows are built before the favicons are downloaded, so this draws nothing until its favicon arrives.
internal class SiteFaviconDrawable : Drawable() {
    // TODO: Validate
    private val faviconPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    // TODO: Validate
    var faviconBitmap: Bitmap? = null
        set(downloadedFaviconBitmap) {
            field = downloadedFaviconBitmap
            invalidateSelf()
        }

    // TODO: Validate
    override fun draw(canvas: Canvas) {
        faviconBitmap?.let { shownFaviconBitmap -> canvas.drawBitmap(shownFaviconBitmap, null, bounds, faviconPaint) }
    }

    // TODO: Validate
    override fun setAlpha(alpha: Int) {
        faviconPaint.alpha = alpha
    }

    // TODO: Validate
    override fun setColorFilter(colorFilter: ColorFilter?) {
        faviconPaint.colorFilter = colorFilter
    }

    // TODO: Validate
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
