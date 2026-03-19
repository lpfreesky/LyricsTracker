package com.example.lyricstracker

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.tooling.preview.Preview
import com.example.lyricstracker.lyrics.LyricLine
import com.example.lyricstracker.lyrics.LyricsTrack
import com.example.lyricstracker.playback.PlaybackSnapshot
import com.example.lyricstracker.ui.main.LyricsTrackerScreen
import com.example.lyricstracker.ui.main.MainUiState
import com.example.lyricstracker.ui.main.MainViewModel
import com.example.lyricstracker.ui.main.MainViewModelFactory
import com.example.lyricstracker.ui.theme.LyricsTrackerTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LyricsTrackerTheme {
                LyricsTrackerScreen(
                    uiState = uiState,
                    onOpenNotificationAccess = ::openNotificationAccessSettings,
                    onRetry = viewModel::refresh
                )
            }
        }

        viewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun openNotificationAccessSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        } else {
            Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
        }
        startActivity(intent)
    }
}

@Preview(showBackground = true)
@Composable
fun LyricsTrackerScreenPreview() {
    LyricsTrackerTheme {
        LyricsTrackerScreen(
            uiState = MainUiState.ShowingLyrics(
                playback = PlaybackSnapshot(
                    playerPackage = "com.example.player",
                    title = "Preview Song",
                    artist = "Preview Artist",
                    isPlaying = true,
                    positionMs = 42_000,
                    durationMs = 180_000
                ),
                lyricsTrack = LyricsTrack(
                    source = "preview",
                    title = "Preview Song",
                    artist = "Preview Artist",
                    lines = listOf(
                        LyricLine(40_000, "Line one"),
                        LyricLine(45_000, "Line two")
                    )
                ),
                currentLineIndex = 0
            ),
            onOpenNotificationAccess = {},
            onRetry = {}
        )
    }
}
