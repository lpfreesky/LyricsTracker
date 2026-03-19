package com.example.lyricstracker.lyrics

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcLibLyricsProviderTest {

    @Test
    fun `returns synced lyrics when api includes syncedLyrics`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "trackName": "Song",
                  "artistName": "Artist",
                  "syncedLyrics": "[00:01.00]Line one"
                }
                """.trimIndent()
            )
        )
        server.start()

        try {
            val provider = LrcLibLyricsProvider(baseUrl = server.url("/").toString())

            val result = provider.fetch("Song", "Artist").getOrThrow()

            requireNotNull(result)
            assertEquals("lrclib", result.source)
            assertEquals("Song", result.title)
            assertEquals("Artist", result.artist)
            assertEquals(listOf(LyricLine(timestampMs = 1_000, text = "Line one")), result.lines)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `returns null when api responds without synced lyrics`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "trackName": "Song",
                  "artistName": "Artist",
                  "plainLyrics": "Only plain text"
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setBody("[]"))
        server.enqueue(MockResponse().setBody("[]"))
        server.start()

        try {
            val provider = LrcLibLyricsProvider(baseUrl = server.url("/").toString())

            val result = provider.fetch("Song", "Artist").getOrThrow()

            assertNull(result)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `falls back to search when get response does not include synced lyrics`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "trackName": "Song",
                  "artistName": "Artist",
                  "plainLyrics": "Only plain text"
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  {
                    "trackName": "Song",
                    "artistName": "Artist",
                    "plainLyrics": "Only plain text"
                  },
                  {
                    "trackName": "Song (Live)",
                    "artistName": "Artist",
                    "syncedLyrics": "[00:01.50]Recovered line"
                  }
                ]
                """.trimIndent()
            )
        )
        server.start()

        try {
            val provider = LrcLibLyricsProvider(baseUrl = server.url("/").toString())

            val result = provider.fetch("Song", "Artist").getOrThrow()

            requireNotNull(result)
            assertEquals("Song (Live)", result.title)
            assertEquals(listOf(LyricLine(timestampMs = 1_500, text = "Recovered line")), result.lines)
            assertTrue(server.takeRequest().path!!.startsWith("/api/get"))
            assertTrue(server.takeRequest().path!!.startsWith("/api/search"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `falls back to title only search when title and artist search finds no synced lyrics`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "trackName": "风中的承诺",
                  "artistName": "李翊君",
                  "plainLyrics": "Only plain text"
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setBody("[]"))
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  {
                    "trackName": "风中的承诺",
                    "artistName": "群星",
                    "syncedLyrics": "[00:02.00]终于找到了"
                  }
                ]
                """.trimIndent()
            )
        )
        server.start()

        try {
            val provider = LrcLibLyricsProvider(baseUrl = server.url("/").toString())

            val result = provider.fetch("风中的承诺", "李翊君").getOrThrow()

            requireNotNull(result)
            assertEquals("风中的承诺", result.title)
            assertEquals("群星", result.artist)
            assertEquals(listOf(LyricLine(timestampMs = 2_000, text = "终于找到了")), result.lines)
            assertTrue(server.takeRequest().path!!.contains("artist_name=%E6%9D%8E%E7%BF%8A%E5%90%9B"))
            assertTrue(server.takeRequest().path!!.contains("artist_name=%E6%9D%8E%E7%BF%8A%E5%90%9B"))
            val titleOnlyRequest = server.takeRequest().path!!
            assertTrue(titleOnlyRequest.startsWith("/api/search"))
            assertTrue(titleOnlyRequest.contains("track_name=%E9%A3%8E%E4%B8%AD%E7%9A%84%E6%89%BF%E8%AF%BA"))
            assertTrue(!titleOnlyRequest.contains("artist_name="))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `wraps http failures as failed results`() = runTest {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(500))
        server.start()

        try {
            val provider = LrcLibLyricsProvider(baseUrl = server.url("/").toString())

            val result = provider.fetch("Song", "Artist")

            check(result.isFailure)
        } finally {
            server.shutdown()
        }
    }
}
