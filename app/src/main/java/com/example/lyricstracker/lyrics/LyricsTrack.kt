package com.example.lyricstracker.lyrics

data class LyricsTrack(
    val source: String,
    val title: String,
    val artist: String,
    val lines: List<LyricLine>
)
