// TODO: Validate
package com.streamchanneler.app.streamingapps

import com.streamchanneler.app.data.GuideVideo
import com.streamchanneler.app.playback.custommedia.CustomMediaSignIn
import com.streamchanneler.app.playback.custommedia.CustomMediaVideos
import com.streamchanneler.app.playback.endrules.P3StoppedSession

// TODO: Validate
// The server stores custom media paths as plain text, so spaces and other characters in file names are encoded before
// a player opens the link. The user name and password stay in the link, and the players sign in with them.
private fun encodedCustomMediaLink(video: GuideVideo): String = CustomMediaVideos.encodedWebAddress(video.url)

// TODO: Validate
/**
 * Returns the link that VLC or MX Player opens for a custom media video, with the user name and password of the user's
 * matching custom media sign-in in the link. Both players sign in with a user name and password written in the link.
 */
fun customMediaLinkWithSignIn(video: GuideVideo, customMediaSignIns: List<CustomMediaSignIn>): String =
    CustomMediaVideos.encodedWebAddressWithSignIn(video.url, customMediaSignIns)

// TODO: Validate
// VLC and MX Player only open an https link with a "video/*" type. Without a type, starting either player fails with an
// ActivityNotFoundException.
private const val CUSTOM_MEDIA_MIME_TYPE = "video/*"

// TODO: Validate
val vlcApp = StreamingApp(
    packageName = "org.videolan.vlc",
    appLink = ::encodedCustomMediaLink,
    launchMimeType = CUSTOM_MEDIA_MIME_TYPE,
    // VLC closes its player when the video ends, which ends its media session.
    playbackEndRules = { listOf(P3StoppedSession()) },
)

// TODO: Validate
val mxPlayerApp = StreamingApp(
    packageName = "com.mxtech.videoplayer.ad",
    appLink = ::encodedCustomMediaLink,
    launchMimeType = CUSTOM_MEDIA_MIME_TYPE,
    playbackEndRules = { listOf(P3StoppedSession()) },
)

// TODO: Validate
val customMediaSite = StreamingSite(
    pluginKey = "Custom Media",
    apps = listOf(vlcApp, mxPlayerApp),
)

// TODO: Validate
/** The player that custom media opens in. Stream Channeler's own player has no streaming app. */
enum class CustomMediaPlayer(val settingLabel: String, val streamingApp: StreamingApp?) {
    VLC("VLC", vlcApp),
    MX_PLAYER("MX Player", mxPlayerApp),
    STREAM_CHANNELER("Stream Channeler's own player", null),
}
