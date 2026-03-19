package com.example.lyricstracker.lyrics

class CachingLyricsRepository(
    private val provider: LyricsProvider
) : LyricsRepository {
    private val cache = mutableMapOf<String, Result<LyricsTrack?>>()

    override suspend fun getLyrics(title: String, artist: String): Result<LyricsTrack?> {
        val key = "${title.trim().lowercase()}::${artist.trim().lowercase()}"
        return cache.getOrPut(key) { provider.fetch(title, artist) }
    }
}
