package com.example.lyricstracker.playback

data class PlaybackSnapshot(
    val playerPackage: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long
)
