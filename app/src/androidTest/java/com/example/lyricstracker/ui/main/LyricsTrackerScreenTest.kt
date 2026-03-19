package com.example.lyricstracker.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lyricstracker.lyrics.LyricLine
import com.example.lyricstracker.lyrics.LyricsTrack
import com.example.lyricstracker.playback.PlaybackSnapshot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricsTrackerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsPermissionPrompt() {
        composeRule.setContent {
            LyricsTrackerScreen(
                uiState = MainUiState.PermissionRequired,
                onOpenNotificationAccess = {},
                onRetry = {}
            )
        }

        composeRule.onNodeWithText("Notification access required").assertIsDisplayed()
        composeRule.onNodeWithText("Open notification access").assertIsDisplayed()
    }

    @Test
    fun showsUnsyncedMessage() {
        composeRule.setContent {
            LyricsTrackerScreen(
                uiState = MainUiState.UnsyncedLyrics(previewPlayback()),
                onOpenNotificationAccess = {},
                onRetry = {}
            )
        }

        composeRule.onNodeWithText("Lyrics were found, but this track does not provide synced lines.")
            .assertIsDisplayed()
    }

    @Test
    fun showsHighlightedLyrics() {
        composeRule.setContent {
            LyricsTrackerScreen(
                uiState = MainUiState.ShowingLyrics(
                    playback = previewPlayback(),
                    lyricsTrack = LyricsTrack(
                        source = "preview",
                        title = "Preview Song",
                        artist = "Preview Artist",
                        lines = listOf(
                            LyricLine(timestampMs = 1_000, text = "Line one"),
                            LyricLine(timestampMs = 2_000, text = "Line two")
                        )
                    ),
                    currentLineIndex = 0
                ),
                onOpenNotificationAccess = {},
                onRetry = {}
            )
        }

        composeRule.onNodeWithText("Preview Song").assertIsDisplayed()
        composeRule.onNodeWithText("Line one").assertIsDisplayed()
        composeRule.onNodeWithText("Line two").assertIsDisplayed()
    }

    private fun previewPlayback() = PlaybackSnapshot(
        playerPackage = "com.example.player",
        title = "Preview Song",
        artist = "Preview Artist",
        isPlaying = true,
        positionMs = 42_000,
        durationMs = 180_000
    )
}
