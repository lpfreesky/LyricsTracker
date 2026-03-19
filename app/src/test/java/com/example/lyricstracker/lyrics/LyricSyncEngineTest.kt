package com.example.lyricstracker.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricSyncEngineTest {

    @Test
    fun `returns null when there are no lyric lines`() {
        assertNull(LyricSyncEngine.currentLineIndex(emptyList(), positionMs = 1_000))
    }

    @Test
    fun `returns null before first lyric line`() {
        val lines = listOf(
            LyricLine(timestampMs = 5_000, text = "first"),
            LyricLine(timestampMs = 10_000, text = "second")
        )

        assertNull(LyricSyncEngine.currentLineIndex(lines, positionMs = 4_999))
    }

    @Test
    fun `returns the matching line while playback is between timestamps`() {
        val lines = listOf(
            LyricLine(timestampMs = 5_000, text = "first"),
            LyricLine(timestampMs = 10_000, text = "second"),
            LyricLine(timestampMs = 15_000, text = "third")
        )

        assertEquals(1, LyricSyncEngine.currentLineIndex(lines, positionMs = 12_300))
    }

    @Test
    fun `returns the last line after final timestamp`() {
        val lines = listOf(
            LyricLine(timestampMs = 5_000, text = "first"),
            LyricLine(timestampMs = 10_000, text = "second")
        )

        assertEquals(1, LyricSyncEngine.currentLineIndex(lines, positionMs = 99_000))
    }
}
