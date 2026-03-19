package com.example.lyricstracker.playback

import kotlinx.coroutines.flow.Flow

interface PlaybackMonitor {
    fun observeActivePlayback(): Flow<PlaybackSnapshot?>
}
