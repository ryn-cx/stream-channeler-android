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
            "https://viewer:p;a%}+s(s@files.example.com/TV Shows/Some Show! (2026)/Some.Show.S01E06.mkv",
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
    fun encodesQuestionMarkHashAndPercentSignOfFileName() {
        assertEquals(
            "https://files.example.com/%5BBD%5D%20Show%20%231%3F%20100%25%E2%80%99s.mkv",
            CustomMediaVideos.videoLinkFromUrl("https://files.example.com/[BD] Show #1? 100%\u2019s.mkv")
                ?.videoUrlWithoutSignIn,
        )
    }

    // TODO: Validate
    @Test
    fun ignoresPathsThatAreNotHttpsLinks() {
        assertNull(CustomMediaVideos.videoLinkFromUrl("D:\\TV Shows\\Some Show\\Some.Show.S01E06.mkv"))
        assertNull(CustomMediaVideos.videoLinkFromUrl("/mnt/media/Some.Show.S01E06.mkv"))
    }
}
