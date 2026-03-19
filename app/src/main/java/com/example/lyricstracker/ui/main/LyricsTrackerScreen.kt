package com.example.lyricstracker.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.lyricstracker.lyrics.LyricLine

@Composable
fun LyricsTrackerScreen(
    uiState: MainUiState,
    onOpenNotificationAccess: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize()) {
        when (uiState) {
            MainUiState.LoadingPlayback -> CenterMessage(
                title = "Looking for active playback",
                subtitle = "Open your music player and start a track."
            ) {
                CircularProgressIndicator()
            }

            MainUiState.PermissionRequired -> CenterMessage(
                title = "Notification access required",
                subtitle = "Grant notification access so LyricsTracker can read active media sessions."
            ) {
                Button(onClick = onOpenNotificationAccess) {
                    Text("Open notification access")
                }
            }

            MainUiState.NoActivePlayback -> CenterMessage(
                title = "No active playback",
                subtitle = "Play a song in any supported player, then tap retry."
            ) {
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }

            is MainUiState.LoadingLyrics -> PlaybackPanel(
                title = uiState.playback.title,
                artist = uiState.playback.artist,
                playerPackage = uiState.playback.playerPackage,
                progress = uiState.playback.positionMs,
                duration = uiState.playback.durationMs
            ) {
                CircularProgressIndicator()
            }

            is MainUiState.UnsyncedLyrics -> PlaybackPanel(
                title = uiState.playback.title,
                artist = uiState.playback.artist,
                playerPackage = uiState.playback.playerPackage,
                progress = uiState.playback.positionMs,
                duration = uiState.playback.durationMs
            ) {
                Text(
                    text = "Lyrics were found, but this track does not provide synced lines.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            is MainUiState.ShowingLyrics -> PlaybackPanel(
                title = uiState.playback.title,
                artist = uiState.playback.artist,
                playerPackage = uiState.playback.playerPackage,
                progress = uiState.playback.positionMs,
                duration = uiState.playback.durationMs
            ) {
                LyricsList(
                    lines = uiState.lyricsTrack.lines,
                    currentLineIndex = uiState.currentLineIndex
                )
            }

            is MainUiState.Error -> CenterMessage(
                title = "Lyrics request failed",
                subtitle = uiState.message
            ) {
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(
    title: String,
    subtitle: String,
    action: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Text(text = subtitle, style = MaterialTheme.typography.bodyLarge)
        action()
    }
}

@Composable
private fun PlaybackPanel(
    title: String,
    artist: String,
    playerPackage: String,
    progress: Long,
    duration: Long,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(text = artist, style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "Player: $playerPackage", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "${formatMs(progress)} / ${formatMs(duration)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        content()
    }
}

@Composable
private fun LyricsList(
    lines: List<LyricLine>,
    currentLineIndex: Int?
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(lines) { index, line ->
            val isCurrent = currentLineIndex == index
            Text(
                text = line.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isCurrent) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                style = if (isCurrent) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.bodyLarge
                }
            )
        }
    }
}

private fun formatMs(value: Long): String {
    val totalSeconds = (value.coerceAtLeast(0L) / 1_000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
