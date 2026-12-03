// TODO: Validate
package com.streamchanneler.app.playback.googledrive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// TODO: Validate
class GoogleDriveVideosTest {
    // TODO: Validate
    @Test
    fun parsesFileIdFromViewLink() {
        assertEquals(
            "1AbC-dEf_123",
            GoogleDriveVideos.fileIdFromUrl("https://drive.google.com/file/d/1AbC-dEf_123/view"),
        )
    }

    // TODO: Validate
    @Test
    fun ignoresLinksThatAreNotDriveFileLinks() {
        assertNull(GoogleDriveVideos.fileIdFromUrl("https://www.netflix.com/watch/123"))
        assertNull(GoogleDriveVideos.fileIdFromUrl("https://drive.google.com/drive/folders/1AbC-dEf_123"))
        assertNull(GoogleDriveVideos.fileIdFromUrl("https://archive.org/details/SomeItem"))
        assertNull(GoogleDriveVideos.fileIdFromUrl("https://notdrive.google.com/file/d/1AbC-dEf_123/view"))
    }

    // TODO: Validate
    @Test
    fun buildsDirectDownloadStreamUrl() {
        assertEquals(
            "https://drive.usercontent.google.com/download?id=1AbC-dEf_123&export=download&confirm=t",
            GoogleDriveVideos.streamUrl("1AbC-dEf_123"),
        )
    }
}
