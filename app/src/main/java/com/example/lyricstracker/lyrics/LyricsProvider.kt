package com.example.lyricstracker.lyrics

interface LyricsProvider {
    suspend fun fetch(title: String, artist: String): Result<LyricsTrack?>
}
