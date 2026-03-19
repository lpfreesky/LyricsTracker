package com.example.lyricstracker.ui.main

import com.example.lyricstracker.lyrics.LyricsTrack
import com.example.lyricstracker.playback.PlaybackSnapshot

sealed interface MainUiState {
    data object LoadingPlayback : MainUiState
    data object PermissionRequired : MainUiState
    data object NoActivePlayback : MainUiState
    data class LoadingLyrics(val playback: PlaybackSnapshot) : MainUiState
    data class UnsyncedLyrics(val playback: PlaybackSnapshot) : MainUiState
    data class ShowingLyrics(
        val playback: PlaybackSnapshot,
        val lyricsTrack: LyricsTrack,
        val currentLineIndex: Int?
    ) : MainUiState
    data class Error(val message: String) : MainUiState
}
