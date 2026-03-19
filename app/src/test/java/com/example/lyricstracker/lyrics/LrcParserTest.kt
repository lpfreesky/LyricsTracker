package com.example.lyricstracker.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parses timestamped lyrics into ordered lyric lines`() {
        val parsed = LrcParser.parse(
            """
            [00:01.23]Hello
            [00:05.50]World
            """.trimIndent()
        )

        assertEquals(
            listOf(
                LyricLine(timestampMs = 1_230, text = "Hello"),
                LyricLine(timestampMs = 5_500, text = "World")
            ),
            parsed
        )
    }

    @Test
    fun `ignores invalid lines and empty lyric text`() {
        val parsed = LrcParser.parse(
            """
            not-a-lyric-line
            [00:01.00]
            [00:02.00]Visible
            """.trimIndent()
        )

        assertEquals(
            listOf(LyricLine(timestampMs = 2_000, text = "Visible")),
            parsed
        )
    }

    @Test
    fun `duplicates lyric text for multiple timestamps on a single line`() {
        val parsed = LrcParser.parse("[00:01.00][00:02.50]Echo")

        assertEquals(
            listOf(
                LyricLine(timestampMs = 1_000, text = "Echo"),
                LyricLine(timestampMs = 2_500, text = "Echo")
            ),
            parsed
        )
    }
}
