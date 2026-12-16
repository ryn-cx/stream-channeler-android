// TODO: Validate
package com.streamchanneler.app.playback.custommedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Base64

// TODO: Validate
class CustomMediaVideosTest {
    // TODO: Validate
    @Test
    fun movesUserNameAndPasswordFromLinkToAuthorizationHeader() {
        val customMediaVideoLink = CustomMediaVideos.videoLinkFromUrl(
            "https://viewer:p%3Ba%25%7D%2Bs%28s@files.example.com/TV%20Shows/Some%20Show!%20(2026)/Some.Show.S01E06.mkv",
        )
        assertEquals(
            "https://files.example.com/TV%20Shows/Some%20Show!%20(2026)/Some.Show.S01E06.mkv",
            customMediaVideoLink?.videoUrlWithoutSignIn,
        )
        val expectedCredentials = Base64.getEncoder().encodeToString("viewer:p;a%}+s(s".toByteArray())
        assertEquals("Basic $expectedCredentials", customMediaVideoLink?.basicAuthorizationHeader)
    }

    // TODO: Validate
    @Test
    fun keepsLinkWithoutUserNameAsIs() {
        assertEquals(
            CustomMediaVideoLink("https://files.example.com/Some.Movie.2020.mp4", basicAuthorizationHeader = null),
            CustomMediaVideos.videoLinkFromUrl("https://files.example.com/Some.Movie.2020.mp4"),
        )
    }

    // TODO: Validate
    @Test
    fun ignoresPathsThatAreNotHttpsLinks() {
        assertNull(CustomMediaVideos.videoLinkFromUrl("D:\\TV Shows\\Some Show\\Some.Show.S01E06.mkv"))
        assertNull(CustomMediaVideos.videoLinkFromUrl("/mnt/media/Some.Show.S01E06.mkv"))
    }
}
