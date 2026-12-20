// TODO: Validate
package com.streamchanneler.app.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.widget.ImageView
import kotlin.math.roundToInt

// TODO: Validate
// Some sources, such as the premium subscriptions on The Roku Channel, have a favicon that is a wide tile instead of a
// square. A favicon may be drawn wider than it is tall, but never more than this many times its height.
const val SOURCE_FAVICON_MAX_WIDTH_TO_HEIGHT_RATIO = 1.5f

// TODO: Validate
/**
 * Return how wide a source favicon is drawn when it is drawn [shownFaviconHeight] tall. The width follows the
 * favicon image's own aspect ratio, up to [SOURCE_FAVICON_MAX_WIDTH_TO_HEIGHT_RATIO] times the height. A favicon whose
 * size is not known yet, such as one that has not loaded, is drawn as a square.
 */
fun sourceFaviconWidth(faviconImageWidth: Int, faviconImageHeight: Int, shownFaviconHeight: Int): Int {
    if (faviconImageWidth <= 0 || faviconImageHeight <= 0) return shownFaviconHeight
    val faviconImageWidthToHeightRatio = faviconImageWidth.toFloat() / faviconImageHeight
    val shownFaviconWidthToHeightRatio = faviconImageWidthToHeightRatio.coerceAtMost(SOURCE_FAVICON_MAX_WIDTH_TO_HEIGHT_RATIO)
    return (shownFaviconHeight * shownFaviconWidthToHeightRatio).roundToInt()
}

// TODO: Validate
/** Return how wide [faviconBitmap] is drawn when it is drawn [shownFaviconHeight] tall, or a square's width when it is null. */
fun sourceFaviconWidth(faviconBitmap: Bitmap?, shownFaviconHeight: Int): Int =
    sourceFaviconWidth(faviconBitmap?.width ?: 0, faviconBitmap?.height ?: 0, shownFaviconHeight)

// TODO: Validate
/**
 * Draw the favicon as large as it fits inside [faviconBox], centered and keeping its aspect ratio, so it is neither
 * cropped nor stretched. [reusableFaviconDestination] is overwritten, so the guide grid does not allocate a Rect on
 * every frame.
 */
fun Canvas.drawSourceFavicon(faviconBitmap: Bitmap, faviconBox: Rect, faviconPaint: Paint, reusableFaviconDestination: Rect) {
    if (faviconBitmap.width <= 0 || faviconBitmap.height <= 0 || faviconBox.isEmpty) return
    val faviconScale = minOf(
        faviconBox.width().toFloat() / faviconBitmap.width,
        faviconBox.height().toFloat() / faviconBitmap.height,
    )
    val fittedFaviconWidth = (faviconBitmap.width * faviconScale).roundToInt()
    val fittedFaviconHeight = (faviconBitmap.height * faviconScale).roundToInt()
    val fittedFaviconLeft = faviconBox.left + (faviconBox.width() - fittedFaviconWidth) / 2
    val fittedFaviconTop = faviconBox.top + (faviconBox.height() - fittedFaviconHeight) / 2
    reusableFaviconDestination.set(
        fittedFaviconLeft,
        fittedFaviconTop,
        fittedFaviconLeft + fittedFaviconWidth,
        fittedFaviconTop + fittedFaviconHeight,
    )
    drawBitmap(faviconBitmap, null, reusableFaviconDestination, faviconPaint)
}

// TODO: Validate
/** A source favicon that fits inside its bounds without being cropped or stretched. */
class SourceFaviconDrawable(faviconBitmap: Bitmap? = null) : Drawable() {
    // TODO: Validate
    private val faviconPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    // TODO: Validate
    private val reusableFaviconDestination = Rect()

    // TODO: Validate
    // The settings tabs and rows are built before the favicons are downloaded, so this draws nothing until its favicon arrives.
    var faviconBitmap: Bitmap? = faviconBitmap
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
    override fun getIntrinsicWidth(): Int = faviconBitmap?.width ?: -1

    // TODO: Validate
    override fun getIntrinsicHeight(): Int = faviconBitmap?.height ?: -1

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

// TODO: Validate
/**
 * An image view for a source favicon. Its height comes from its layout params, and its width follows the favicon as
 * [sourceFaviconWidth] says. The default FIT_CENTER scale type fits the favicon inside without cropping or stretching.
 */
class SourceFaviconImageView(context: Context) : ImageView(context) {
    // TODO: Validate
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val shownFaviconHeight = MeasureSpec.getSize(heightMeasureSpec)
        val shownFavicon = drawable
        val shownFaviconWidth = sourceFaviconWidth(
            shownFavicon?.intrinsicWidth ?: 0,
            shownFavicon?.intrinsicHeight ?: 0,
            shownFaviconHeight,
        )
        setMeasuredDimension(shownFaviconWidth, shownFaviconHeight)
    }
}
