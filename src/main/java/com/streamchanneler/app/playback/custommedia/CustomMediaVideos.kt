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
    // The scheme, the user name and password with the host, and everything after the host of an http or https address.
    private val WEB_ADDRESS_PATTERN = Regex("^(https?://)([^/]*)(.*)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    // TODO: Validate
    // The characters that encodeURIComponent in a browser leaves as they are, so an encoded link reads the same as one
    // copied from a browser.
    private const val CHARACTERS_LEFT_AS_THEY_ARE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.!~*'()"

    // TODO: Validate
    /**
     * Returns a custom media path, which the server stores as plain text, with its user name, password, and everything
     * after the host URL encoded, or the path unchanged when it is not an http or https address. A "?", "#", or "%"
     * after the host is part of a file name, so it is encoded too.
     */
    fun encodedWebAddress(customMediaPath: String): String {
        val webAddressMatch = WEB_ADDRESS_PATTERN.matchEntire(customMediaPath) ?: return customMediaPath
        val (scheme, authority, pathAfterHost) = webAddressMatch.destructured
        val signInEnd = authority.lastIndexOf('@')
        val host = authority.substring(signInEnd + 1)
        val encodedSignIn = if (signInEnd == -1) {
            ""
        } else {
            val signIn = authority.substring(0, signInEnd)
            val passwordStart = signIn.indexOf(':')
            if (passwordStart == -1) {
                "${percentEncoded(signIn)}@"
            } else {
                "${percentEncoded(signIn.substring(0, passwordStart))}:${percentEncoded(signIn.substring(passwordStart + 1))}@"
            }
        }
        val encodedPathAfterHost = pathAfterHost.split('/').joinToString("/") { pathSegment -> percentEncoded(pathSegment) }
        return "$scheme$encodedSignIn$host$encodedPathAfterHost"
    }

    // TODO: Validate
    private fun percentEncoded(plainText: String): String = buildString {
        for (utf8Byte in plainText.toByteArray(Charsets.UTF_8)) {
            val character = (utf8Byte.toInt() and 0xFF).toChar()
            if (character in CHARACTERS_LEFT_AS_THEY_ARE) {
                append(character)
            } else {
                append('%').append("%02X".format(utf8Byte.toInt() and 0xFF))
            }
        }
    }

    // TODO: Validate
    fun videoLinkFromUrl(plainVideoUrl: String): CustomMediaVideoLink? {
        val videoUrl = encodedWebAddress(plainVideoUrl)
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
