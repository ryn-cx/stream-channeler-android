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
    private val serverSignIn = CustomMediaSignIn("https://files.example.com/", "server user", "server password")

    // TODO: Validate
    private val folderSignIn = CustomMediaSignIn("https://files.example.com/TV Shows/", "someone", "p@ss:w/rd ü")

    // TODO: Validate
    @Test
    fun picksSignInWithLongestMatchingPrefix() {
        assertEquals(
            folderSignIn,
            CustomMediaVideos.matchingCustomMediaSignIn(
                "https://files.example.com/TV Shows/Some Show/Some.Show.S01E06.mkv",
                listOf(serverSignIn, folderSignIn),
            ),
        )
        assertEquals(
            serverSignIn,
            CustomMediaVideos.matchingCustomMediaSignIn("https://files.example.com/Movies/Some.Movie.mkv", listOf(folderSignIn, serverSignIn)),
        )
        assertNull(CustomMediaVideos.matchingCustomMediaSignIn("https://other.example.com/Some.Movie.mkv", listOf(serverSignIn)))
    }

    // TODO: Validate
    @Test
    fun doesNotMatchAnotherServerWhoseAddressStartsWithTheSignInPrefix() {
        val signInWithoutEndingSlash = CustomMediaSignIn("https://files.example.com", "server user", "server password")
        assertEquals(
            signInWithoutEndingSlash,
            CustomMediaVideos.matchingCustomMediaSignIn("https://files.example.com/Some.Movie.mkv", listOf(signInWithoutEndingSlash)),
        )
        for (pathOnAnotherServer in listOf(
            "https://files.example.com.other.example/Some.Movie.mkv",
            "https://files.example.com@other.example/Some.Movie.mkv",
            "https://files.example.com:password@other.example/Some.Movie.mkv",
            "https://files.example.com:8443/Some.Movie.mkv",
            "https://files.example.com?@other.example/Some.Movie.mkv",
        )) {
            assertNull(CustomMediaVideos.matchingCustomMediaSignIn(pathOnAnotherServer, listOf(signInWithoutEndingSlash)))
            assertEquals(
                CustomMediaVideos.encodedWebAddress(pathOnAnotherServer),
                CustomMediaVideos.encodedWebAddressWithSignIn(pathOnAnotherServer, listOf(signInWithoutEndingSlash)),
            )
        }
    }

    // TODO: Validate
    @Test
    fun putsMatchingSignInIntoEncodedLink() {
        assertEquals(
            "https://someone:p%40ss%3Aw%2Frd%20%C3%BC@files.example.com/TV%20Shows/Some.Show.S01E06.mkv",
            CustomMediaVideos.encodedWebAddressWithSignIn(
                "https://files.example.com/TV Shows/Some.Show.S01E06.mkv",
                listOf(folderSignIn),
            ),
        )
    }

    // TODO: Validate
    @Test
    fun keepsSignInWrittenInPathWhenNoSignInMatches() {
        assertEquals(
            "https://viewer:old@files.example.com/Some.Movie.mkv",
            CustomMediaVideos.encodedWebAddressWithSignIn("https://viewer:old@files.example.com/Some.Movie.mkv", listOf(folderSignIn)),
        )
    }

    // TODO: Validate
    @Test
    fun percentEncodesPercentSignHashAndQuestionMarkOfSignIn() {
        val signInWithEscapeLikePassword = CustomMediaSignIn("https://files.example.com/", "some one", "100%41#?&+")
        assertEquals(
            "https://some%20one:100%2541%23%3F%26%2B@files.example.com/Some.Movie.mkv",
            CustomMediaVideos.encodedWebAddressWithSignIn("https://files.example.com/Some.Movie.mkv", listOf(signInWithEscapeLikePassword)),
        )
        val expectedCredentials = Base64.getEncoder().encodeToString("some one:100%41#?&+".toByteArray())
        assertEquals(
            "Basic $expectedCredentials",
            CustomMediaVideos.videoLinkFromUrl("https://files.example.com/Some.Movie.mkv", listOf(signInWithEscapeLikePassword))
                ?.basicAuthorizationHeader,
        )
    }

    // TODO: Validate
    @Test
    fun replacesSignInWrittenInPathWithMatchingSignIn() {
        val signInForWrittenSignIn = CustomMediaSignIn("https://viewer:old@files.example.com/", "someone", "new")
        assertEquals(
            "https://someone:new@files.example.com/Some.Movie.mkv",
            CustomMediaVideos.encodedWebAddressWithSignIn("https://viewer:old@files.example.com/Some.Movie.mkv", listOf(signInForWrittenSignIn)),
        )
    }

    // TODO: Validate
    @Test
    fun opensOnlyHttpAndHttpsPaths() {
        assertEquals(true, CustomMediaVideos.isWebAddress("https://files.example.com/Some.Movie.mkv"))
        assertEquals(true, CustomMediaVideos.isWebAddress("HTTP://files.example.com/Some.Movie.mkv"))
        assertEquals(false, CustomMediaVideos.isWebAddress("javascript:alert(1)"))
        assertEquals(false, CustomMediaVideos.isWebAddress("file:///storage/emulated/0/Movies/Some.Movie.mkv"))
        assertEquals(false, CustomMediaVideos.isWebAddress("D:\\TV Shows\\Some.Show.S01E06.mkv"))
        val signInForEverything = CustomMediaSignIn("", "someone", "secret")
        assertEquals("javascript:alert(1)", CustomMediaVideos.encodedWebAddressWithSignIn("javascript:alert(1)", listOf(signInForEverything)))
        assertNull(CustomMediaVideos.videoLinkFromUrl("http://files.example.com/Some.Movie.mkv", listOf(signInForEverything)))
    }

    // TODO: Validate
    @Test
    fun sendsMatchingSignInInAuthorizationHeader() {
        val customMediaVideoLink = CustomMediaVideos.videoLinkFromUrl(
            "https://files.example.com/TV Shows/Some.Show.S01E06.mkv",
            listOf(serverSignIn, folderSignIn),
        )
        assertEquals("https://files.example.com/TV%20Shows/Some.Show.S01E06.mkv", customMediaVideoLink?.videoUrlWithoutSignIn)
        val expectedCredentials = Base64.getEncoder().encodeToString("someone:p@ss:w/rd ü".toByteArray())
        assertEquals("Basic $expectedCredentials", customMediaVideoLink?.basicAuthorizationHeader)
    }

    // TODO: Validate
    @Test
    fun ignoresPathsThatAreNotHttpsLinks() {
        assertNull(CustomMediaVideos.videoLinkFromUrl("D:\\TV Shows\\Some Show\\Some.Show.S01E06.mkv"))
        assertNull(CustomMediaVideos.videoLinkFromUrl("/mnt/media/Some.Show.S01E06.mkv"))
    }
}
