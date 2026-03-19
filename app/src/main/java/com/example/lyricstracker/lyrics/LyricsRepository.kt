package com.example.lyricstracker.lyrics

interface LyricsRepository {
    suspend fun getLyrics(title: String, artist: String): Result<LyricsTrack?>
}
