// TODO: Validate
package com.streamchanneler.app.playback

import android.graphics.Rect
import android.util.Log
import android.view.KeyEvent
import com.streamchanneler.app.screenautomation.RemoteButtons
import com.streamchanneler.app.screenautomation.ScreenAutomationService
import com.streamchanneler.app.screenautomation.ScreenPixels
import com.streamchanneler.app.screenautomation.ScreenTextReader
import com.streamchanneler.app.screenautomation.ScreenshotButton
import com.streamchanneler.app.screenautomation.ScreenshotMenu
import com.streamchanneler.app.streamingapps.PlayerButtonKind
import com.streamchanneler.app.streamingapps.StreamingApp
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

// TODO: Validate
/**
 * Reads the text in screenshots of a streaming app to click its skip buttons, cancel its next episode autoplay, and close
 * menus such as error messages. One class does all three so that each check reads the screen only once.
 */
class ScreenshotPlayerAutomation(
    private val buttonTextByPlayerButtonKind: Map<PlayerButtonKind, String>,
    private val nextEpisodeAutoplayCancelButtons: List<ScreenshotButton>,
    private val automaticallyClosedMenus: List<ScreenshotMenu>,
) {
    // TODO: Validate
    private val nextEpisodeAutoplayCancelButtonTexts = nextEpisodeAutoplayCancelButtons.map { it.buttonText }.toSet()

    // TODO: Validate
    private val skipButtonCheckExecutor = Executors.newSingleThreadExecutor()
    // TODO: Validate
    private val screenTextReader = ScreenTextReader()
    // TODO: Validate
    private val isSkipButtonCheckRunning = AtomicBoolean(false)

    // TODO: Validate
    private val lastClickAtByButtonText = ConcurrentHashMap<String, Long>()

    // TODO: Validate
    private val pressedCancelButtonTextsStillShowing = ConcurrentHashMap.newKeySet<String>()

    // TODO: Validate
    fun startClickingShownButtons(
        packageName: String,
        clickedPlayerButtonKinds: Set<PlayerButtonKind>,
        clicksNextEpisodeAutoplayCancelButton: Boolean,
        isAppPlaying: Boolean,
    ) {
        val clickedButtonLabelByText = buttonTextByPlayerButtonKind
            .filterKeys { it in clickedPlayerButtonKinds }
            .entries
            .associate { (clickedPlayerButtonKind, clickedButtonText) -> clickedButtonText to clickedPlayerButtonKind.label } +
            nextEpisodeAutoplayCancelButtons
                .filter { clicksNextEpisodeAutoplayCancelButton && (isAppPlaying || !it.isPressedOnlyWhilePlaying) }
                .associate { it.buttonText to it.buttonText }
        if (clickedButtonLabelByText.isEmpty() && automaticallyClosedMenus.isEmpty()) return
        if (!isSkipButtonCheckRunning.compareAndSet(false, true)) return
        skipButtonCheckExecutor.execute {
            try {
                clickShownButtons(packageName, clickedButtonLabelByText)
            } finally {
                isSkipButtonCheckRunning.set(false)
            }
        }
    }

    // TODO: Validate
    fun close() {
        skipButtonCheckExecutor.execute { screenTextReader.close() }
        skipButtonCheckExecutor.shutdown()
    }

    // TODO: Validate
    private fun clickShownButtons(packageName: String, clickedButtonLabelByText: Map<String, String>) {
        val connectedService = ScreenAutomationService.connectedService ?: return
        if (ScreenAutomationService.foregroundPackageName != packageName) return
        val screenPixels = connectedService.screenshots.takeScreenshotNow() ?: return
        val shownButtonTextBoundsByText = screenTextReader.boundsOfShownButtonTexts(
            screenPixels,
            buttonTextByPlayerButtonKind.values +
                nextEpisodeAutoplayCancelButtonTexts +
                automaticallyClosedMenus.map { it.menuSignature.shownText },
        ).filter { (shownButtonText, shownButtonTextBounds) ->
            shownButtonText !in nextEpisodeAutoplayCancelButtonTexts ||
                cancelButtonShownAt(shownButtonText, shownButtonTextBounds, screenPixels) != null
        }
        pressedCancelButtonTextsStillShowing.retainAll(shownButtonTextBoundsByText.keys)
        val firstShownMenu = automaticallyClosedMenus.firstOrNull { automaticallyClosedMenu ->
            automaticallyClosedMenu.menuSignature.isShownIn(shownButtonTextBoundsByText, screenPixels)
        }
        // The player's buttons are not clicked while a menu covers the player, because the key presses would go to the menu.
        if (firstShownMenu != null) {
            closeShownMenu(packageName, firstShownMenu)
            return
        }
        val firstShownCancelButtonText = nextEpisodeAutoplayCancelButtons
            .firstOrNull { cancelButton -> cancelButton.buttonText in shownButtonTextBoundsByText }
            ?.buttonText
        for ((clickedButtonText, clickedButtonLabel) in clickedButtonLabelByText) {
            val shownButtonTextBounds = shownButtonTextBoundsByText[clickedButtonText] ?: continue
            val isCancelButton = clickedButtonText in nextEpisodeAutoplayCancelButtonTexts
            if (isCancelButton && clickedButtonText != firstShownCancelButtonText) continue
            if (clickedButtonText in pressedCancelButtonTextsStillShowing) continue
            if (isCancelButton) pressedCancelButtonTextsStillShowing += clickedButtonText
            if (!recordPressIfRepeatDelayPassed(clickedButtonText)) continue
            Log.i(TAG, "Clicking $clickedButtonLabel in $packageName")
            val cancelButtonKeyCodes = cancelButtonShownAt(clickedButtonText, shownButtonTextBounds, screenPixels)?.keyCodesToPress
            RemoteButtons.press(cancelButtonKeyCodes ?: listOf(KeyEvent.KEYCODE_DPAD_CENTER), 0L)
        }
    }

    // TODO: Validate
    private fun closeShownMenu(packageName: String, shownMenu: ScreenshotMenu) {
        val shownMenuText = shownMenu.menuSignature.shownText
        if (!recordPressIfRepeatDelayPassed(shownMenuText)) return
        Log.i(TAG, "Closing the \"$shownMenuText\" menu in $packageName")
        RemoteButtons.press(shownMenu.keyCodesToPress, 0L)
    }

    // TODO: Validate
    /**
     * Returns false when [pressedText] was pressed less than [REPEAT_CLICK_DELAY] ago. Otherwise records the press time
     * of [pressedText] as now and returns true.
     */
    private fun recordPressIfRepeatDelayPassed(pressedText: String): Boolean {
        val now = System.currentTimeMillis()
        val lastPressAt = lastClickAtByButtonText[pressedText]
        if (lastPressAt != null && now - lastPressAt < REPEAT_CLICK_DELAY) return false
        lastClickAtByButtonText[pressedText] = now
        return true
    }

    // TODO: Validate
    private fun cancelButtonShownAt(shownButtonText: String, shownButtonTextBounds: Rect, screenPixels: ScreenPixels): ScreenshotButton? =
        nextEpisodeAutoplayCancelButtons.firstOrNull { cancelButton ->
            cancelButton.buttonText == shownButtonText &&
                (cancelButton.textRegion == null || cancelButton.textRegion.containsCenterOf(shownButtonTextBounds, screenPixels))
        }

    // TODO: Validate
    companion object {
        // TODO: Validate
        private const val TAG = "ScreenshotPlayerAutomation"

        // TODO: Validate
        private const val REPEAT_CLICK_DELAY = 5_000L

        // TODO: Validate
        /** Returns null when [streamingApp] has nothing for screenshots to find. */
        fun ofStreamingApp(streamingApp: StreamingApp): ScreenshotPlayerAutomation? {
            if (
                streamingApp.skipButtonTextsInScreenshots.isEmpty() &&
                streamingApp.nextEpisodeAutoplayCancelButtonsInScreenshots.isEmpty() &&
                streamingApp.automaticallyClosedMenus.isEmpty()
            ) {
                return null
            }
            return ScreenshotPlayerAutomation(
                streamingApp.skipButtonTextsInScreenshots,
                streamingApp.nextEpisodeAutoplayCancelButtonsInScreenshots,
                streamingApp.automaticallyClosedMenus,
            )
        }
    }
}
