package com.example.lyricstracker.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lyricstracker.lyrics.LyricSyncEngine
import com.example.lyricstracker.lyrics.LyricsRepository
import com.example.lyricstracker.lyrics.LyricsTrack
import com.example.lyricstracker.playback.NotificationAccessChecker
import com.example.lyricstracker.playback.PlaybackMonitor
import com.example.lyricstracker.playback.PlaybackSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.SocketException
import java.net.UnknownHostException

class MainViewModel(
    private val notificationAccessChecker: NotificationAccessChecker,
    private val playbackMonitor: PlaybackMonitor,
    private val lyricsRepository: LyricsRepository,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow<MainUiState>(MainUiState.LoadingPlayback)
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var lastSongKey: String? = null
    private var lastTrack: LyricsTrack? = null

    fun refresh() {
        observeJob?.cancel()

        if (!notificationAccessChecker.hasAccess()) {
            _uiState.value = MainUiState.PermissionRequired
            return
        }

        observeJob = viewModelScope.launch(mainDispatcher) {
            _uiState.value = MainUiState.LoadingPlayback
            playbackMonitor.observeActivePlayback().collect { snapshot ->
                if (snapshot == null) {
                    _uiState.value = MainUiState.NoActivePlayback
                } else {
                    updateFromPlayback(snapshot)
                }
            }
        }
    }

    private suspend fun updateFromPlayback(snapshot: PlaybackSnapshot) {
        val songKey = "${snapshot.title}::${snapshot.artist}"
        val track = if (songKey == lastSongKey && lastTrack != null) {
            lastTrack
        } else {
            _uiState.value = MainUiState.LoadingLyrics(snapshot)
            val result = withContext(ioDispatcher) {
                lyricsRepository.getLyrics(snapshot.title, snapshot.artist)
            }
            result.fold(
                onSuccess = { lyrics ->
                    lastSongKey = songKey
                    lastTrack = lyrics
                    lyrics
                },
                onFailure = { error ->
                    _uiState.value = MainUiState.Error(error.toUserMessage())
                    return
                }
            )
        }

        if (track == null || track.lines.isEmpty()) {
            _uiState.value = MainUiState.UnsyncedLyrics(snapshot)
            return
        }

        _uiState.value = MainUiState.ShowingLyrics(
            playback = snapshot,
            lyricsTrack = track,
            currentLineIndex = LyricSyncEngine.currentLineIndex(track.lines, snapshot.positionMs)
        )
    }

    private fun Throwable.toUserMessage(): String {
        val rawMessage = message.orEmpty()
        return when {
            this is UnknownHostException -> {
                "Unable to reach the lyrics service. Check your network connection and try again."
            }
            this is SocketException && rawMessage.contains("missing INTERNET permission", ignoreCase = true) -> {
                "The app is missing internet permission. Reinstall with the latest build and try again."
            }
            rawMessage.isNotBlank() -> rawMessage
            else -> "Lyrics request failed"
        }
    }
}
