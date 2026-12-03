// TODO: Validate
package com.streamchanneler.app.ui.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import com.streamchanneler.app.ui.common.drawSourceFavicon
import com.streamchanneler.app.ui.common.sourceFaviconWidth

// TODO: Validate
// The settings tabs and rows are built before the favicons are downloaded, so this draws nothing until its favicon arrives.
internal class SiteFaviconDrawable : Drawable() {
    // TODO: Validate
    private val faviconPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    // TODO: Validate
    private val reusableFaviconDestination = Rect()

    // TODO: Validate
    var faviconBitmap: Bitmap? = null
        set(downloadedFaviconBitmap) {
            field = downloadedFaviconBitmap
            // The tab or row set square bounds before the favicon arrived. They keep their height, and their width
            // now follows the favicon's own shape.
            setBounds(bounds.left, bounds.top, bounds.left + sourceFaviconWidth(downloadedFaviconBitmap, bounds.height()), bounds.bottom)
            invalidateSelf()
        }

    // TODO: Validate
    override fun draw(canvas: Canvas) {
        faviconBitmap?.let { shownFaviconBitmap ->
            canvas.drawSourceFavicon(shownFaviconBitmap, bounds, faviconPaint, reusableFaviconDestination)
        }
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
