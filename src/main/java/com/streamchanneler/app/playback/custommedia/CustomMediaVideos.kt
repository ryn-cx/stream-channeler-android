// TODO: Validate
package com.streamchanneler.app.playback.custommedia

import com.streamchanneler.app.data.GuideVideo
import java.net.URI
import java.net.URLDecoder
import java.util.Base64

// TODO: Validate
/**
 * A custom media file that the app's own player can stream. The user name and password are not part of
 * videoUrlWithoutSignIn, because the player sends them in basicAuthorizationHeader instead.
 */
data class CustomMediaVideoLink(val videoUrlWithoutSignIn: String, val basicAuthorizationHeader: String?)

// TODO: Validate
object CustomMediaVideos {
    // TODO: Validate
    private const val CUSTOM_MEDIA_PLUGIN_KEY = "Custom Media"

    // TODO: Validate
    fun customMediaVideoLinkOfGuideVideo(video: GuideVideo): CustomMediaVideoLink? =
        if (video.pluginKey == CUSTOM_MEDIA_PLUGIN_KEY) videoLinkFromUrl(video.url) else null

    // TODO: Validate
    fun videoLinkFromUrl(videoUrl: String): CustomMediaVideoLink? {
        val videoUri = runCatching { URI(videoUrl) }.getOrNull() ?: return null
        if (videoUri.scheme?.lowercase() != "https" || videoUri.host == null) return null
        val encodedSignIn = videoUri.rawUserInfo ?: return CustomMediaVideoLink(videoUrl, basicAuthorizationHeader = null)
        val userName = decodePercentEncoding(encodedSignIn.substringBefore(':'))
        val password = decodePercentEncoding(encodedSignIn.substringAfter(':', ""))
        // The player's HTTP client does not sign in with a user name and password that are written in the link, so
        // they are sent in the header that HTTP basic sign-in uses.
        val encodedCredentials = Base64.getEncoder().encodeToString("$userName:$password".toByteArray(Charsets.UTF_8))
        return CustomMediaVideoLink(
            videoUrlWithoutSignIn = videoUrl.replaceFirst("$encodedSignIn@", ""),
            basicAuthorizationHeader = "Basic $encodedCredentials",
        )
    }

    // TODO: Validate
    // URLDecoder reads a plus sign as a space, which it is not in this part of a link, so plus signs are kept.
    private fun decodePercentEncoding(encodedText: String): String =
        URLDecoder.decode(encodedText.replace("+", "%2B"), "UTF-8")
}
