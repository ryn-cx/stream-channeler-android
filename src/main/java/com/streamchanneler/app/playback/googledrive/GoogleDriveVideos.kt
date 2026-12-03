// TODO: Validate
package com.streamchanneler.app.playback.googledrive

import com.streamchanneler.app.data.GuideVideo
import java.net.URI
import java.net.URLEncoder

// TODO: Validate
object GoogleDriveVideos {
    // TODO: Validate
    private const val GOOGLE_DRIVE_HOST = "drive.google.com"

    // TODO: Validate
    fun googleDriveFileIdOfGuideVideo(video: GuideVideo): String? = fileIdFromUrl(video.url)

    // TODO: Validate
    fun fileIdFromUrl(videoUrl: String): String? {
        val videoUri = runCatching { URI(videoUrl) }.getOrNull() ?: return null
        if (videoUri.host?.lowercase() != GOOGLE_DRIVE_HOST) return null
        val videoPathSegments = videoUri.path.orEmpty().split("/").filter { it.isNotEmpty() }
        if (videoPathSegments.size < 3 || videoPathSegments[0] != "file" || videoPathSegments[1] != "d") return null
        return videoPathSegments[2]
    }

    // TODO: Validate
    // The file's "view" page is a web page, while this download link answers with the video itself and supports
    // range requests, so the player can seek in it. confirm=t skips Drive's "can't scan this file for viruses"
    // page that large files otherwise get.
    fun streamUrl(googleDriveFileId: String): String =
        "https://drive.usercontent.google.com/download?id=${URLEncoder.encode(googleDriveFileId, "UTF-8")}" +
            "&export=download&confirm=t"
}
