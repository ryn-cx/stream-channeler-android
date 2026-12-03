// TODO: Validate
package com.streamchanneler.app.ui.common

import android.animation.TimeAnimator
import android.content.Context
import android.graphics.Canvas
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView

// TODO: Validate
/**
 * A single line of text that scrolls sideways like a marquee when it is too wide to fit. The line shows its start for
 * a moment, then scrolls left at a steady speed with a second copy of the text following after a gap. When the copy
 * reaches the starting position the line is back where it began, so it pauses again and repeats. A line that fits
 * does not move.
 *
 * The text view is measured at its full width and drawn twice, offset by a float amount on every frame. While it
 * scrolls, the text view draws into a hardware layer, so the moving text is filtered between pixels instead of being
 * snapped to whole pixels, which looked like the text moved in steps. TextView's own marquee does not pause at the
 * start of each pass, which is why this does not use it.
 */
class AutoScrollingTextLine(context: Context, val textView: TextView) : FrameLayout(context) {
    // TODO: Validate
    private val scrollPixelsPerSecond = context.dpFloat(SCROLL_DP_PER_SECOND)

    // TODO: Validate
    private val gapBeforeTextCopyWidth = context.dp(GAP_BEFORE_TEXT_COPY_DP)

    // TODO: Validate
    private var overflowWidth = 0

    // TODO: Validate
    private var scrolledText: CharSequence? = null

    // TODO: Validate
    private var scrollOffset = 0f

    // TODO: Validate
    /** How far one pass scrolls: the text and the gap, so the copy ends where the text began. */
    private val scrollPassWidth: Float
        get() = (textView.measuredWidth + gapBeforeTextCopyWidth).toFloat()

    // TODO: Validate
    private var scrollAnimator: TimeAnimator? = null

    // TODO: Validate
    private val startScrollPassRunnable = Runnable { startScrollPass() }

    init {
        textView.maxLines = 1
        // Keeps the text from being drawn outside this view while it moves.
        clipChildren = true
        addView(textView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    // TODO: Validate
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val unlimitedMeasureSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        textView.measure(unlimitedMeasureSpec, unlimitedMeasureSpec)
        setMeasuredDimension(
            View.resolveSize(textView.measuredWidth, widthMeasureSpec),
            View.resolveSize(textView.measuredHeight, heightMeasureSpec),
        )
    }

    // TODO: Validate
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val lineWidth = right - left
        val fullTextWidth = textView.measuredWidth
        val laidOutOverflowWidth = maxOf(0, fullTextWidth - lineWidth)
        val textLeft = when {
            laidOutOverflowWidth > 0 -> 0
            (textView.gravity and Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.CENTER_HORIZONTAL -> (lineWidth - fullTextWidth) / 2
            (textView.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK) == Gravity.END -> lineWidth - fullTextWidth
            else -> 0
        }
        textView.layout(textLeft, 0, textLeft + fullTextWidth, textView.measuredHeight)
        if (laidOutOverflowWidth != overflowWidth || textView.text != scrolledText) {
            overflowWidth = laidOutOverflowWidth
            scrolledText = textView.text
            restartScrolling()
        }
    }

    // TODO: Validate
    override fun dispatchDraw(canvas: Canvas) {
        if (overflowWidth == 0) {
            super.dispatchDraw(canvas)
            return
        }
        canvas.save()
        canvas.translate(-scrollOffset, 0f)
        super.dispatchDraw(canvas)
        canvas.translate(scrollPassWidth, 0f)
        super.dispatchDraw(canvas)
        canvas.restore()
    }

    // TODO: Validate
    /** Show the start of the text again. When the text does not fit, start the scrolling cycle over. */
    fun restartScrolling() {
        stopScrolling()
        if (overflowWidth > 0 && isAttachedToWindow) postDelayed(startScrollPassRunnable, PAUSE_AT_START_MILLISECONDS)
    }

    // TODO: Validate
    private fun stopScrolling() {
        removeCallbacks(startScrollPassRunnable)
        scrollAnimator?.setTimeListener(null)
        scrollAnimator?.cancel()
        scrollAnimator = null
        textView.setLayerType(View.LAYER_TYPE_NONE, null)
        scrollOffset = 0f
        invalidate()
    }

    // TODO: Validate
    private fun startScrollPass() {
        textView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        // A time animator calls back on every frame with the time since it started, and it keeps running when the
        // device's animation scale is turned down, unlike a ValueAnimator with a duration.
        scrollAnimator = TimeAnimator().apply {
            setTimeListener { _, totalMilliseconds, _ ->
                val passScrollOffset = totalMilliseconds / 1000f * scrollPixelsPerSecond
                if (passScrollOffset >= scrollPassWidth) {
                    stopScrolling()
                    postDelayed(startScrollPassRunnable, PAUSE_AT_START_MILLISECONDS)
                } else {
                    scrollOffset = passScrollOffset
                    invalidate()
                }
            }
            start()
        }
    }

    // TODO: Validate
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        restartScrolling()
    }

    // TODO: Validate
    override fun onDetachedFromWindow() {
        stopScrolling()
        super.onDetachedFromWindow()
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val PAUSE_AT_START_MILLISECONDS = 2_000L

        // TODO: Validate
        const val SCROLL_DP_PER_SECOND = 40f

        // TODO: Validate
        const val GAP_BEFORE_TEXT_COPY_DP = 48
    }
}
