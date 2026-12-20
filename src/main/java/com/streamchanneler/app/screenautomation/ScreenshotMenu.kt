// TODO: Validate
package com.streamchanneler.app.screenautomation

import android.view.KeyEvent

// TODO: Validate
/**
 * A menu that a streaming app sometimes shows over its player, such as an error message, that is closed
 * automatically. The menu is showing when [menuSignature] is read on the screen. [keyCodesToPress] are then pressed to
 * close it. The default presses the button that has focus.
 */
class ScreenshotMenu(
    val menuSignature: TextScreenSignature,
    val keyCodesToPress: List<Int> = listOf(KeyEvent.KEYCODE_DPAD_CENTER),
)
