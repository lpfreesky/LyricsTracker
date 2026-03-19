package com.example.lyricstracker.lyrics

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class LrcLibLyricsProvider(
    private val client: OkHttpClient = OkHttpClient(),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LyricsProvider {

    override suspend fun fetch(title: String, artist: String): Result<LyricsTrack?> = withContext(ioDispatcher) {
        runCatching {
            fetchExact(title, artist)
                ?: fetchFromSearch(title, artist)
                ?: fetchFromSearch(title, artist = null)
        }
    }

    private fun fetchExact(title: String, artist: String): LyricsTrack? {
        val body = performRequest(
            endpoint = "/api/get",
            title = title,
            artist = artist,
            allowNotFound = true
        ) ?: return null

        val payload = json.decodeFromString<LrcLibResponse>(body)
        return payload.toLyricsTrack(fallbackTitle = title, fallbackArtist = artist)
    }

    private fun fetchFromSearch(title: String, artist: String?): LyricsTrack? {
        val body = performRequest(
            endpoint = "/api/search",
            title = title,
            artist = artist,
            allowNotFound = true
        ) ?: return null

        val payloads = json.decodeFromString<List<LrcLibResponse>>(body)
        return payloads.firstNotNullOfOrNull { payload ->
            payload.toLyricsTrack(fallbackTitle = title, fallbackArtist = artist.orEmpty())
        }
    }

    private fun performRequest(
        endpoint: String,
        title: String,
        artist: String?,
        allowNotFound: Boolean
    ): String? {
        val url = "${baseUrl.trimEnd('/')}$endpoint".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .apply {
                if (!artist.isNullOrBlank()) {
                    addQueryParameter("artist_name", artist)
                }
            }
            .build()

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (allowNotFound && response.code == 404) {
                return null
            }
            if (!response.isSuccessful) {
                error("LRCLIB request failed with HTTP ${response.code}")
            }

            return response.body?.string().orEmpty()
        }
    }

    private fun LrcLibResponse.toLyricsTrack(
        fallbackTitle: String,
        fallbackArtist: String
    ): LyricsTrack? {
        val syncedLyrics = syncedLyrics?.takeIf { it.isNotBlank() } ?: return null
        val lines = LrcParser.parse(syncedLyrics)
        if (lines.isEmpty()) {
            return null
        }

        return LyricsTrack(
            source = "lrclib",
            title = trackName ?: fallbackTitle,
            artist = artistName ?: fallbackArtist,
            lines = lines
        )
    }

    @Serializable
    private data class LrcLibResponse(
        val trackName: String? = null,
        val artistName: String? = null,
        val syncedLyrics: String? = null
    )

    private companion object {
        const val DEFAULT_BASE_URL = "https://lrclib.net"
    }
}
