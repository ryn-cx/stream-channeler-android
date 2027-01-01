// TODO: Validate
package com.streamchanneler.app.profiles

import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.streamchanneler.app.data.LocalAppStorage
import com.streamchanneler.app.screenautomation.boundsOnScreen
import com.streamchanneler.app.screenautomation.clickableNodeCovering
import com.streamchanneler.app.screenautomation.flattenNodes

// TODO: Validate
class AccessibilityClickedProfilePicker(
    private val localAppStorage: LocalAppStorage,
    private val mainHandler: Handler,
    private val activeWindowRootNode: () -> AccessibilityNodeInfo?,
    private val showWaitingMessage: (ProfilePickerSession) -> Unit,
    private val showStep: (ProfilePickerSession, String) -> Unit,
) {
    // TODO: Validate
    private var isEventDetectionPosted = false

    // TODO: Validate
    fun onArmedAppWindowChanged(armedSession: ProfilePickerSession, profileScreen: P1AccessibilityClickedProfileScreen) {
        if (!armedSession.detectsScreensAndPlayback) return
        if (armedSession.isWindowPolled) return
        if (isEventDetectionPosted) return
        isEventDetectionPosted = true
        mainHandler.post {
            isEventDetectionPosted = false
            if (armedSession.detectsScreensAndPlayback) detectProfileOrPinScreen(armedSession, profileScreen)
        }
    }

    // TODO: Validate
    private fun detectProfileOrPinScreen(
        armedSession: ProfilePickerSession,
        profileScreen: P1AccessibilityClickedProfileScreen,
    ) {
        if (armedSession.isPinEntryScheduled.get()) return
        val savedProfile = localAppStorage.savedStreamingProfile(armedSession.armedStreamingApp)
        val windowNodes = flattenNodes(activeWindowRootNode() ?: return)
        if (!armedSession.hasPickedProfile && clickProfile(windowNodes, armedSession, profileScreen, savedProfile)) {
            waitForNextScreenAfterProfileClick(armedSession, profileScreen, waitsForPinScreen = savedProfile.entersPin)
            return
        }
        if (savedProfile.entersPin && isPinScreenShowing(windowNodes, armedSession)) {
            enterPinAfterPinScreenLoads(armedSession, savedProfile.pinToEnter)
            return
        }
        clickPlayButton(windowNodes, armedSession, profileScreen)
    }

    // TODO: Validate
    private fun waitForNextScreenAfterProfileClick(
        armedSession: ProfilePickerSession,
        profileScreen: P1AccessibilityClickedProfileScreen,
        waitsForPinScreen: Boolean,
    ) {
        armedSession.pauseDetection()
        armedSession.markProfilePicked()
        showStep(armedSession, profilePickedStep(waitsForPinScreen))
        if (!waitsForPinScreen) reopenLinkAfterDelay(armedSession)
        resumeDetectionAfterClick(armedSession) {
            if (waitsForPinScreen) {
                pollWindowWhileWaitingUntil(armedSession, profileScreen) { armedSession.hasEnteredPin }
            } else if (profileScreen.playButtonOnScreen != null) {
                pollWindowWhileWaitingUntil(armedSession, profileScreen) {
                    armedSession.hasClickedPlayButton
                }
            }
        }
    }

    // TODO: Validate
    private fun clickPlayButton(
        windowNodes: List<AccessibilityNodeInfo>,
        armedSession: ProfilePickerSession,
        profileScreen: P1AccessibilityClickedProfileScreen,
    ) {
        if (armedSession.hasClickedPlayButton) return
        val playButtonNode = profileScreen.playButtonOnScreen?.playButtonNode(windowNodes) ?: return
        val playButtonClickTarget = clickableNodeCovering(playButtonNode, windowNodes) ?: return
        showStep(armedSession, "Video page detected. Pressing play")
        armedSession.markPlayButtonClicked()
        if (!playButtonClickTarget.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            Log.w(PROFILE_PICKER_TAG, "${armedSession.streamingSiteName} didn't accept the play button click")
        }
    }

    // TODO: Validate
    private fun pollWindowWhileWaitingUntil(
        armedSession: ProfilePickerSession,
        profileScreen: P1AccessibilityClickedProfileScreen,
        hasFinishedWaiting: () -> Boolean,
    ) {
        if (!armedSession.detectsScreensAndPlayback || hasFinishedWaiting()) {
            armedSession.isWindowPolled = false
            return
        }
        armedSession.isWindowPolled = true
        detectProfileOrPinScreen(armedSession, profileScreen)
        mainHandler.postDelayed(
            { pollWindowWhileWaitingUntil(armedSession, profileScreen, hasFinishedWaiting) },
            WINDOW_POLL_INTERVAL,
        )
    }

    // TODO: Validate
    private fun resumeDetectionAfterClick(
        armedSession: ProfilePickerSession,
        onDetectionResumed: () -> Unit = {},
    ) {
        mainHandler.postDelayed(
            {
                if (armedSession.detectsScreensAndPlayback || !armedSession.isArmed) return@postDelayed
                showWaitingMessage(armedSession)
                onDetectionResumed()
            },
            DETECTION_PAUSE_AFTER_CLICK,
        )
    }

    // TODO: Validate
    private fun clickProfile(
        windowNodes: List<AccessibilityNodeInfo>,
        armedSession: ProfilePickerSession,
        profileScreen: P1AccessibilityClickedProfileScreen,
        savedProfile: SavedStreamingProfile,
    ): Boolean {
        val profileClickTarget = savedProfileClickTarget(windowNodes, profileScreen, savedProfile) ?: return false
        showStep(
            armedSession,
            when {
                savedProfile.name.isNotEmpty() -> "Profile screen detected. Picking ${savedProfile.name}"
                savedProfile.number > 0 -> "Profile screen detected. Picking profile ${savedProfile.number}"
                else -> "Profile screen detected. Picking the highlighted profile"
            },
        )
        val isProfileClickAccepted = profileClickTarget.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        if (!isProfileClickAccepted) {
            Log.w(PROFILE_PICKER_TAG, "${armedSession.streamingSiteName} didn't accept the profile click")
        }
        return isProfileClickAccepted
    }

    // TODO: Validate
    private fun describedProfiles(
        windowNodes: List<AccessibilityNodeInfo>,
        profileScreen: P1AccessibilityClickedProfileScreen,
    ): List<DescribedProfile> {
        val profileScreenViewId = profileScreen.profileScreenViewId
        val isProfileScreenShowing = profileScreenViewId == null ||
            windowNodes.any { windowNode -> windowNode.viewIdResourceName == profileScreenViewId }
        if (!isProfileScreenShowing) return emptyList()
        return windowNodes
            .mapNotNull { windowNode ->
                val nodeDescription = windowNode.contentDescription?.toString() ?: return@mapNotNull null
                val describedProfileName = profileScreen.profileNameFromDescription.find(nodeDescription)?.groupValues?.get(1)
                    ?: return@mapNotNull null
                clickableNodeCovering(windowNode, windowNodes)
                    ?.let { profileClickTarget -> DescribedProfile(profileClickTarget, describedProfileName.trim()) }
            }
            .distinctBy { describedProfile -> describedProfile.clickTarget }
    }

    // TODO: Validate
    private fun savedProfileClickTarget(
        windowNodes: List<AccessibilityNodeInfo>,
        profileScreen: P1AccessibilityClickedProfileScreen,
        savedProfile: SavedStreamingProfile,
    ): AccessibilityNodeInfo? {
        val describedProfiles = describedProfiles(windowNodes, profileScreen)
        return when {
            savedProfile.name.isNotEmpty() -> describedProfiles
                .firstOrNull { describedProfile -> describedProfile.name.equals(savedProfile.name, ignoreCase = true) }
            savedProfile.number > 0 -> profilesInReadingOrder(describedProfiles, profileScreen).getOrNull(savedProfile.number - 1)
            else -> describedProfiles.firstOrNull { describedProfile -> describedProfile.clickTarget.isFocused }
        }?.clickTarget
    }

    // TODO: Validate
    private fun profilesInReadingOrder(
        describedProfiles: List<DescribedProfile>,
        profileScreen: P1AccessibilityClickedProfileScreen,
    ): List<DescribedProfile> {
        if (!profileScreen.hasUnevenProfileRows) {
            return describedProfiles.sortedWith(
                compareBy(
                    { describedProfile -> describedProfile.clickTarget.boundsOnScreen.top },
                    { describedProfile -> describedProfile.clickTarget.boundsOnScreen.left },
                ),
            )
        }
        val profileRows = mutableListOf<MutableList<DescribedProfile>>()
        for (describedProfile in describedProfiles.sortedBy { it.clickTarget.boundsOnScreen.centerY() }) {
            val lastRowBounds = profileRows.lastOrNull()?.first()?.clickTarget?.boundsOnScreen
            if (lastRowBounds != null && describedProfile.clickTarget.boundsOnScreen.centerY() < lastRowBounds.bottom) {
                profileRows.last().add(describedProfile)
            } else {
                profileRows.add(mutableListOf(describedProfile))
            }
        }
        return profileRows.flatMap { profileRow -> profileRow.sortedBy { it.clickTarget.boundsOnScreen.left } }
    }

    // TODO: Validate
    private fun enterPin(
        windowNodes: List<AccessibilityNodeInfo>,
        armedSession: ProfilePickerSession,
        profilePin: String,
    ): Boolean {
        val pinFieldNode = pinFieldNodeOnScreen(windowNodes, armedSession)
        if (pinFieldNode != null) {
            showStep(armedSession, "Entering the PIN")
            armedSession.markPinEntered()
            armedSession.pauseDetection()
            val typedPinArguments = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, profilePin)
            }
            if (!pinFieldNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, typedPinArguments)) {
                Log.w(PROFILE_PICKER_TAG, "${armedSession.streamingSiteName} didn't accept the typed PIN")
            }
            clickPinSubmitButtonAfterDelay(armedSession)
            return true
        }
        val pinKeyNodes = pinKeyNodesOnScreen(windowNodes, armedSession)
        if (pinKeyNodes.isEmpty()) return false
        val digitToKeyNode = pinKeyNodes.associateBy { it.text?.toString()?.trim() }
        val pinKeyClickTargets = profilePin.map { pinDigit ->
            clickableNodeCovering(digitToKeyNode.getValue(pinDigit.toString()), windowNodes)!!
        }
        showStep(armedSession, "Entering the PIN")
        armedSession.markPinEntered()
        armedSession.pauseDetection()
        pinKeyClickTargets.forEachIndexed { keyIndex, pinKeyClickTarget ->
            mainHandler.postDelayed(
                { pinKeyClickTarget.performAction(AccessibilityNodeInfo.ACTION_CLICK) },
                keyIndex * DELAY_BETWEEN_PIN_CLICKS,
            )
        }
        return true
    }

    // TODO: Validate
    private fun clickPinSubmitButtonAfterDelay(armedSession: ProfilePickerSession) {
        val submitButtonText = (armedSession.armedStreamingApp.pinEntry as? P1PinFieldOnScreen)?.submitButtonText ?: return
        mainHandler.postDelayed(
            {
                if (!armedSession.isArmed) return@postDelayed
                val windowNodes = flattenNodes(activeWindowRootNode() ?: return@postDelayed)
                val submitButtonClickTarget = windowNodes
                    .firstOrNull { windowNode -> windowNode.text?.toString() == submitButtonText }
                    ?.let { submitButtonNode -> clickableNodeCovering(submitButtonNode, windowNodes) }
                if (submitButtonClickTarget?.performAction(AccessibilityNodeInfo.ACTION_CLICK) != true) {
                    Log.w(PROFILE_PICKER_TAG, "${armedSession.streamingSiteName} didn't accept the $submitButtonText click")
                }
            },
            PIN_SUBMIT_DELAY,
        )
    }

    // TODO: Validate
    private fun enterPinAfterPinScreenLoads(armedSession: ProfilePickerSession, profilePin: String) {
        if (!armedSession.isPinEntryScheduled.compareAndSet(false, true)) return

        // TODO: Validate
        val enterPinRunnable = Runnable {
            armedSession.skipCurrentWait = null
            armedSession.isPinEntryScheduled.set(false)
            if (!armedSession.detectsScreensAndPlayback) return@Runnable
            val loadedPinScreenWindowNodes = flattenNodes(activeWindowRootNode() ?: return@Runnable)
            if (enterPin(loadedPinScreenWindowNodes, armedSession, profilePin)) {
                reopenLinkAfterDelay(armedSession)
                resumeDetectionAfterClick(armedSession)
            }
        }
        armedSession.skipCurrentWait = {
            mainHandler.removeCallbacks(enterPinRunnable)
            enterPinRunnable.run()
        }
        if (!armedSession.hasEnteredPin) showStep(armedSession, "PIN screen detected")
        mainHandler.postDelayed(enterPinRunnable, PIN_SCREEN_LOAD_TIME)
    }

    // TODO: Validate
    private fun reopenLinkAfterDelay(armedSession: ProfilePickerSession) {
        val reopenLinkAfterProfilePicked = armedSession.reopenLinkAfterProfilePicked ?: return
        mainHandler.postDelayed(
            {
                if (!armedSession.isArmed) return@postDelayed
                showStep(armedSession, "Reopening the video")
                reopenLinkAfterProfilePicked()
            },
            LINK_REOPEN_DELAY,
        )
    }

    // TODO: Validate
    private fun isPinScreenShowing(windowNodes: List<AccessibilityNodeInfo>, armedSession: ProfilePickerSession): Boolean =
        pinFieldNodeOnScreen(windowNodes, armedSession) != null || pinKeyNodesOnScreen(windowNodes, armedSession).isNotEmpty()

    // TODO: Validate
    private fun pinFieldNodeOnScreen(
        windowNodes: List<AccessibilityNodeInfo>,
        armedSession: ProfilePickerSession,
    ): AccessibilityNodeInfo? =
        (armedSession.armedStreamingApp.pinEntry as? P1PinFieldOnScreen)?.pinFieldNode(windowNodes)

    // TODO: Validate
    private fun pinKeyNodesOnScreen(
        windowNodes: List<AccessibilityNodeInfo>,
        armedSession: ProfilePickerSession,
    ): List<AccessibilityNodeInfo> =
        (armedSession.armedStreamingApp.pinEntry as? P2PinKeysOnScreen)?.pinKeyNodes(windowNodes).orEmpty()

    // TODO: Validate
    private class DescribedProfile(val clickTarget: AccessibilityNodeInfo, val name: String)

    // TODO: Validate
    private companion object {
        // TODO: Validate
        const val DELAY_BETWEEN_PIN_CLICKS = 250L

        // TODO: Validate
        const val PIN_SCREEN_LOAD_TIME = 1_000L

        // TODO: Validate
        const val PIN_SUBMIT_DELAY = 500L

        // TODO: Validate
        const val DETECTION_PAUSE_AFTER_CLICK = 2_000L

        // TODO: Validate
        const val WINDOW_POLL_INTERVAL = 100L
    }
}
