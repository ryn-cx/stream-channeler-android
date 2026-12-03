// TODO: Validate
package com.streamchanneler.app.screenautomation

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.Display
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// TODO: Validate
const val MINIMUM_SCREENSHOT_INTERVAL = 350L

// TODO: Validate
class AccessibilityScreenshots(private val accessibilityService: AccessibilityService) {
    // TODO: Validate
    private var lastScreenshotRequestedAt: Long? = null

    // TODO: Validate
    /**
     * Takes a screenshot of the screen and waits for it, for up to [SCREENSHOT_TIMEOUT].
     *
     * Returns null when the screenshot fails or does not arrive in time. Only one screenshot is taken at a time. A
     * call that comes while another screenshot is being taken, or too soon after the last screenshot, waits first.
     */
    @Synchronized
    fun takeScreenshotNow(): ScreenPixels? {
        // AccessibilityService.takeScreenshot only exists on Android 11 and newer.
        if (!canTakeScreenshots) return null
        // Android refuses a screenshot that is requested too soon after the last one. The callers run on separate
        // threads and do not know about each other, so the wait happens here.
        lastScreenshotRequestedAt?.let { previousScreenshotRequestedAt ->
            val timeUntilAndroidAllowsScreenshot =
                previousScreenshotRequestedAt + MINIMUM_SCREENSHOT_INTERVAL - SystemClock.uptimeMillis()
            if (timeUntilAndroidAllowsScreenshot > 0) Thread.sleep(timeUntilAndroidAllowsScreenshot)
        }
        lastScreenshotRequestedAt = SystemClock.uptimeMillis()
        return requestScreenshotAndWaitForIt()
    }

    // TODO: Validate
    @RequiresApi(Build.VERSION_CODES.R)
    private fun requestScreenshotAndWaitForIt(): ScreenPixels? {
        val screenshotSucceededOrFailed = CountDownLatch(1)
        // Android passes the callback below to the system server, and the system server keeps the callback until its
        // own garbage collector runs. Everything the callback holds stays in memory until then. A screenshot is about
        // 8 MB, so the app runs out of memory within a minute if the callback keeps holding every screenshot.
        // For that reason this function takes the pixels out of takenScreenPixels before it returns, and the callback
        // does not store the pixels once this function has stopped waiting.
        var takenScreenPixels: ScreenPixels? = null
        var isStillWaitingForScreenshot = true
        // The callback and this function run on different threads. Both threads only read and change the two
        // variables above while holding this lock, so the two threads take turns.
        val screenshotHandOffLock = Any()
        accessibilityService.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            // This executor runs the callback on the background thread that Android delivers the screenshot on. The
            // main thread's executor is not used, so that copying the screenshot does not hold up the main thread.
            { screenshotDelivery -> screenshotDelivery.run() },
            object : AccessibilityService.TakeScreenshotCallback {
                // TODO: Validate
                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                    synchronized(screenshotHandOffLock) {
                        if (isStillWaitingForScreenshot) {
                            takenScreenPixels = readablePixelsOfScreenshot(screenshot)
                        } else {
                            // The screenshot arrived after the wait timed out, so nobody will use it. Its hardware
                            // buffer still has to be closed to free the buffer's memory.
                            screenshot.hardwareBuffer.close()
                        }
                    }
                    screenshotSucceededOrFailed.countDown()
                }

                // TODO: Validate
                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "Couldn't take a screenshot: $errorCode")
                    screenshotSucceededOrFailed.countDown()
                }
            },
        )
        screenshotSucceededOrFailed.await(SCREENSHOT_TIMEOUT, TimeUnit.MILLISECONDS)
        // Either the callback stored the pixels first and they are returned here, or the wait ended first and the
        // callback throws its screenshot away when it arrives. Both ways, the callback is left holding no pixels.
        return synchronized(screenshotHandOffLock) {
            isStillWaitingForScreenshot = false
            takenScreenPixels.also { takenScreenPixels = null }
        }
    }

    // TODO: Validate
    @RequiresApi(Build.VERSION_CODES.R)
    private fun readablePixelsOfScreenshot(screenshot: AccessibilityService.ScreenshotResult): ScreenPixels {
        val screenHardwareBitmap = Bitmap.wrapHardwareBuffer(screenshot.hardwareBuffer, screenshot.colorSpace)!!
        try {
            // A hardware bitmap's pixels cannot be read, so the pixels are copied into a normal bitmap once.
            return ScreenPixels(screenHardwareBitmap.copy(Bitmap.Config.ARGB_8888, false))
        } finally {
            screenHardwareBitmap.recycle()
            screenshot.hardwareBuffer.close()
        }
    }

    // TODO: Validate
    companion object {
        // TODO: Validate
        private const val TAG = "AccessibilityScreenshots"

        // TODO: Validate
        private const val SCREENSHOT_TIMEOUT = 3_000L

        // TODO: Validate
        @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
        val canTakeScreenshots = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    }
}
