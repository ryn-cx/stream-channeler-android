// TODO: Validate
package com.streamchanneler.app.playback

import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import com.streamchanneler.app.data.LocalAppStorage
import com.streamchanneler.app.screenautomation.ScreenAutomationFeature
import com.streamchanneler.app.screenautomation.ScreenAutomationService
import com.streamchanneler.app.screenautomation.StatusMessageOverlay
import com.streamchanneler.app.ui.common.UiColors
import com.streamchanneler.app.ui.common.actionButton
import com.streamchanneler.app.ui.common.dp
import com.streamchanneler.app.ui.common.fullWidthLayoutParams
import com.streamchanneler.app.ui.common.roundedBackground
import com.streamchanneler.app.ui.common.unfocusableTextLabel

// TODO: Validate
/** The menu that Back opens over a streaming app while its video is monitored. */
class PlaybackMenu(
    private val screenAutomationService: ScreenAutomationService,
    private val playbackMonitor: PlaybackMonitor,
    private val videoPlayer: VideoPlayer,
    private val localAppStorage: LocalAppStorage,
) : ScreenAutomationFeature {
    // TODO: Validate
    private val mainHandler = Handler(Looper.getMainLooper())
    // TODO: Validate
    private val windowManager = screenAutomationService.getSystemService(WindowManager::class.java)
    // TODO: Validate
    private val monitoringStoppedOverlay = StatusMessageOverlay(screenAutomationService)
    // TODO: Validate
    private var shownMenuView: View? = null

    // TODO: Validate
    private val playbackMenuKeys = PlaybackMenuKeys(
        canOpenMenu = ::canOpenMenu,
        findOfferedActions = ::offeredActions,
        onMenuChanged = ::showOrRemoveMenuView,
        onActionChosen = ::runChosenAction,
    )

    // TODO: Validate
    private val closeUnusedMenuRunnable = Runnable {
        playbackMenuKeys.closeMenu()
        screenAutomationService.updateKeyEventFiltering()
    }

    // TODO: Validate
    override val filtersKeyEvents: Boolean
        get() = canOpenMenu() || playbackMenuKeys.isMenuOpen || playbackMenuKeys.isSwallowingKey

    // TODO: Validate
    private fun canOpenMenu(): Boolean =
        playbackMonitor.isMonitoredVideoInFront && localAppStorage.opensPlaybackMenuWithBack

    // TODO: Validate
    override fun onServiceConnected() {
        playbackMonitor.connectPlaybackMenu(this)
        screenAutomationService.updateKeyEventFiltering()
    }

    // TODO: Validate
    override fun onServiceDestroyed() {
        playbackMonitor.disconnectPlaybackMenu(this)
        playbackMenuKeys.closeMenu()
    }

    // TODO: Validate
    override fun onKeyEvent(keyEvent: KeyEvent): Boolean {
        val isKeySwallowed = playbackMenuKeys.onKey(keyEvent.keyCode, keyEvent.action == KeyEvent.ACTION_DOWN)
        screenAutomationService.updateKeyEventFiltering()
        return isKeySwallowed
    }

    // TODO: Validate
    fun onMonitoredVideoInFrontChanged() {
        if (!playbackMonitor.isMonitoredVideoInFront) playbackMenuKeys.closeMenu()
        screenAutomationService.updateKeyEventFiltering()
    }

    // TODO: Validate
    fun close() = playbackMenuKeys.closeMenu()

    // TODO: Validate
    private fun offeredActions(): List<PlaybackMenuAction> {
        val monitoredActivePlayback = playbackMonitor.monitoredActivePlayback
        return PlaybackMenuAction.entries.filter { playbackMenuAction ->
            when (playbackMenuAction) {
                PlaybackMenuAction.NEXT_EPISODE ->
                    monitoredActivePlayback != null && videoPlayer.nextVideoAfter(monitoredActivePlayback) != null
                PlaybackMenuAction.PREVIOUS_EPISODE ->
                    monitoredActivePlayback != null && videoPlayer.previousVideoBefore(monitoredActivePlayback) != null
                PlaybackMenuAction.STOP_MONITORING, PlaybackMenuAction.RETURN_TO_GUIDE, PlaybackMenuAction.CLOSE_MENU -> true
            }
        }
    }

    // TODO: Validate
    private fun runChosenAction(chosenAction: PlaybackMenuAction) {
        Log.i(TAG, "The viewer chose ${chosenAction.label}")
        when (chosenAction) {
            PlaybackMenuAction.STOP_MONITORING -> {
                playbackMonitor.stopMonitoring()
                UpNextAnnouncer.shutdown()
                monitoringStoppedOverlay.show("Stopped monitoring", MONITORING_STOPPED_MESSAGE_DURATION)
            }
            PlaybackMenuAction.NEXT_EPISODE ->
                playbackMonitor.pauseAndReturnToGuide(PlaybackOutcome.CHOSE_NEXT_EPISODE)
            PlaybackMenuAction.PREVIOUS_EPISODE ->
                playbackMonitor.pauseAndReturnToGuide(PlaybackOutcome.CHOSE_PREVIOUS_EPISODE)
            PlaybackMenuAction.RETURN_TO_GUIDE -> playbackMonitor.pauseAndReturnToGuide(PlaybackOutcome.LEFT_EARLY)
            // PlaybackMenuKeys closes the menu before it runs any action.
            PlaybackMenuAction.CLOSE_MENU -> Unit
        }
    }

    // TODO: Validate
    private fun showOrRemoveMenuView() {
        mainHandler.removeCallbacks(closeUnusedMenuRunnable)
        shownMenuView?.let { removedMenuView -> runCatching { windowManager.removeView(removedMenuView) } }
        shownMenuView = null
        if (!playbackMenuKeys.isMenuOpen) return
        val addedMenuView = menuView()
        runCatching { windowManager.addView(addedMenuView, menuLayoutParams()) }
            .onSuccess { shownMenuView = addedMenuView }
            .onFailure { Log.w(TAG, "Couldn't show the playback menu", it) }
        mainHandler.postDelayed(closeUnusedMenuRunnable, UNUSED_MENU_VISIBLE_DURATION)
    }

    // TODO: Validate
    private fun menuView(): View = LinearLayout(screenAutomationService).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(16))
        background = roundedBackground(UiColors.SURFACE, UiColors.ACCENT, dp(8).toFloat(), dp(1))
        addView(context.unfocusableTextLabel("Stream Channeler", textSize = 16f, isBold = true))
        playbackMenuKeys.shownActions.forEachIndexed { actionIndex, shownAction ->
            val actionButton = context.actionButton(shownAction.label) {}
            // The menu never has focus, so the highlighted button is activated instead of focused.
            actionButton.isActivated = actionIndex == playbackMenuKeys.highlightedActionIndex
            addView(actionButton, context.fullWidthLayoutParams(topMargin = 8))
        }
        addView(
            context.unfocusableTextLabel("To use Back in the app, stop monitoring first.", color = UiColors.TEXT_MUTED),
            context.fullWidthLayoutParams(topMargin = 10),
        )
    }

    // TODO: Validate
    private fun View.dp(value: Int): Int = context.dp(value)

    // TODO: Validate
    // The window must not take focus. PlaybackMonitor stops monitoring when the streaming app is no longer the active
    // window.
    private fun menuLayoutParams(): WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        x = screenAutomationService.dp(32)
    }

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val TAG = "PlaybackMenu"

        // TODO: Validate
        const val UNUSED_MENU_VISIBLE_DURATION = 8_000L

        // TODO: Validate
        const val MONITORING_STOPPED_MESSAGE_DURATION = 3_000L
    }
}
