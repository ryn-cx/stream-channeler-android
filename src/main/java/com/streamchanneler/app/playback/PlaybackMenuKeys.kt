// TODO: Validate
package com.streamchanneler.app.playback

import android.view.KeyEvent
import com.streamchanneler.app.screenautomation.isBackKeyCode
import com.streamchanneler.app.screenautomation.isOkKeyCode

// TODO: Validate
enum class PlaybackMenuAction(val label: String) {
    STOP_MONITORING("Stop monitoring"),
    NEXT_EPISODE("Next episode"),
    PREVIOUS_EPISODE("Previous episode"),
    RETURN_TO_GUIDE("Return to guide"),
    CLOSE_MENU("Close menu"),
}

// TODO: Validate
/** Decides which remote buttons the playback menu uses, and which ones the streaming app receives. */
class PlaybackMenuKeys(
    private val canOpenMenu: () -> Boolean,
    private val findOfferedActions: () -> List<PlaybackMenuAction>,
    private val onMenuChanged: () -> Unit,
    private val onActionChosen: (PlaybackMenuAction) -> Unit,
) {
    // TODO: Validate
    /** The actions in the open menu, or an empty list while the menu is closed. */
    var shownActions: List<PlaybackMenuAction> = emptyList()
        private set

    // TODO: Validate
    var highlightedActionIndex = 0
        private set

    // TODO: Validate
    private val swallowedKeyCodesStillHeld = mutableSetOf<Int>()

    // TODO: Validate
    val isMenuOpen: Boolean
        get() = shownActions.isNotEmpty()

    // TODO: Validate
    val isSwallowingKey: Boolean
        get() = swallowedKeyCodesStillHeld.isNotEmpty()

    // TODO: Validate
    /** Returns true when the streaming app must not receive the key. */
    fun onKey(keyCode: Int, isKeyDown: Boolean): Boolean {
        // The release of a swallowed key is swallowed too, even when its press closed the menu.
        if (!isKeyDown) return swallowedKeyCodesStillHeld.remove(keyCode)
        val isHeldKeyRepeating = keyCode in swallowedKeyCodesStillHeld
        val isKeySwallowed = when {
            isMenuOpen && keyCode == KeyEvent.KEYCODE_DPAD_UP -> moveHighlight(-1)
            isMenuOpen && keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> moveHighlight(1)
            // Holding Back or OK must not count as pressing it again.
            isHeldKeyRepeating -> true
            isBackKeyCode(keyCode) -> openOrCloseMenu()
            !isMenuOpen -> false
            isOkKeyCode(keyCode) -> chooseHighlightedAction(keyCode)
            // Left and Right would seek in the video behind the menu.
            else -> keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        }
        if (isKeySwallowed) swallowedKeyCodesStillHeld += keyCode
        return isKeySwallowed
    }

    // TODO: Validate
    fun closeMenu() {
        if (!isMenuOpen) return
        shownActions = emptyList()
        onMenuChanged()
    }

    // TODO: Validate
    /** Returns false when the menu can't open, so that the streaming app receives Back. */
    private fun openOrCloseMenu(): Boolean {
        if (isMenuOpen) {
            closeMenu()
            return true
        }
        if (!canOpenMenu()) return false
        shownActions = findOfferedActions()
        highlightedActionIndex = 0
        onMenuChanged()
        return true
    }

    // TODO: Validate
    private fun moveHighlight(actionCountToMove: Int): Boolean {
        highlightedActionIndex = (highlightedActionIndex + actionCountToMove).coerceIn(shownActions.indices)
        onMenuChanged()
        return true
    }

    // TODO: Validate
    private fun chooseHighlightedAction(okKeyCode: Int): Boolean {
        // This is recorded before the action runs, because the action can stop monitoring. The service would then stop
        // receiving keys, and the streaming app would receive the release of OK.
        swallowedKeyCodesStillHeld += okKeyCode
        val chosenAction = shownActions[highlightedActionIndex]
        closeMenu()
        onActionChosen(chosenAction)
        return true
    }
}
