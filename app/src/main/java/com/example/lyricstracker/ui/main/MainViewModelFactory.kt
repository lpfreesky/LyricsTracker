package com.example.lyricstracker.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.lyricstracker.lyrics.CachingLyricsRepository
import com.example.lyricstracker.lyrics.LrcLibLyricsProvider
import com.example.lyricstracker.playback.AndroidNotificationAccessChecker
import com.example.lyricstracker.playback.AndroidPlaybackMonitor

class MainViewModelFactory(
    private val appContext: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(
                notificationAccessChecker = AndroidNotificationAccessChecker(appContext),
                playbackMonitor = AndroidPlaybackMonitor(appContext),
                lyricsRepository = CachingLyricsRepository(LrcLibLyricsProvider())
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
