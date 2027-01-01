// TODO: Validate
package com.streamchanneler.app.screenautomation

import android.graphics.Bitmap
import android.graphics.Rect

// TODO: Validate
data class ScreenRegion(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    // TODO: Validate
    fun containsTextCenter(textBounds: Rect, screenPixels: ScreenPixels): Boolean {
        val textReferenceCenterX = textBounds.centerX() * REFERENCE_SCREEN_WIDTH / screenPixels.width
        val textReferenceCenterY = textBounds.centerY() * REFERENCE_SCREEN_HEIGHT / screenPixels.height
        return textReferenceCenterX in left..right && textReferenceCenterY in top..bottom
    }
}


// TODO: Validate
/**
 * A screenshot of the whole screen.
 *
 * The screenshot's bitmap is not recycled by hand. Android frees the bitmap's memory when the garbage collector
 * collects this object, so nothing may keep a reference to a screenshot after it has been used.
 */
class ScreenPixels(val screenBitmap: Bitmap) {
    // TODO: Validate
    val width: Int
        get() = screenBitmap.width

    // TODO: Validate
    val height: Int
        get() = screenBitmap.height
}


// TODO: Validate
/** Text that a streaming app only shows on one screen, so reading the text tells which screen is showing. */
sealed interface ScreenSignature

// TODO: Validate
/** The screen is showing when [shownText] is read with its center inside [textRegion]. */
data class TextScreenSignature(val shownText: String, val textRegion: ScreenRegion) : ScreenSignature {
    // TODO: Validate
    /** Returns whether [shownText] was read with its center inside [textRegion], given the bounds of every read text. */
    fun isShownIn(shownTextBoundsByText: Map<String, Rect>, screenPixels: ScreenPixels): Boolean {
        val shownTextBounds = shownTextBoundsByText[shownText] ?: return false
        return textRegion.containsTextCenter(shownTextBounds, screenPixels)
    }
}

// TODO: Validate
/**
 * The screen is showing when the saved profile's name is read with its center inside [profileNameRegion]. It is
 * used for profile screens that have no fixed text of their own.
 */
data class SavedProfileNameScreenSignature(val profileNameRegion: ScreenRegion) : ScreenSignature {
    // TODO: Validate
    fun textScreenSignatureOfProfileName(savedProfileName: String): TextScreenSignature =
        TextScreenSignature(savedProfileName, profileNameRegion)
}

// TODO: Validate
const val REFERENCE_SCREEN_WIDTH = 1920
// TODO: Validate
const val REFERENCE_SCREEN_HEIGHT = 1080
