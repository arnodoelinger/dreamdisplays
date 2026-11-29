package com.dreamdisplays.media.source.youtube.cookie

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YtCookieScopeTest {
    @Test
    fun `youtube urls get cookies`() {
        assertTrue(YtCookieManager.isYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YtCookieManager.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(YtCookieManager.isYouTubeUrl("https://music.youtube.com/watch?v=x"))
    }

    @Test
    fun `other sites never get cookies`() {
        assertFalse(YtCookieManager.isYouTubeUrl("https://mail.example.com/delete?all=1"))
        assertFalse(YtCookieManager.isYouTubeUrl("https://youtube.com.evil.net/watch"))
        assertFalse(YtCookieManager.isYouTubeUrl("https://notyoutube.com/watch"))
        assertFalse(YtCookieManager.isYouTubeUrl("https://www.twitch.tv/somechannel"))
        assertFalse(YtCookieManager.isYouTubeUrl("not a url"))
    }

    @Test
    fun `only youtube and google cookies are kept`() {
        assertTrue(YtCookieManager.isYouTubeCookieDomain(".youtube.com"))
        assertTrue(YtCookieManager.isYouTubeCookieDomain("accounts.google.com"))
        assertFalse(YtCookieManager.isYouTubeCookieDomain(".mybank.com"))
        assertFalse(YtCookieManager.isYouTubeCookieDomain(".google.com.evil.net"))
        assertFalse(YtCookieManager.isYouTubeCookieDomain("evilgoogle.com"))
    }
}
