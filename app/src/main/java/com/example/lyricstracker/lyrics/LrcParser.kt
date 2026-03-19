package com.example.lyricstracker.lyrics

object LrcParser {
    private val timestampRegex = Regex("""\[(\d{2}):(\d{2})[.:](\d{2,3})]""")

    fun parse(input: String): List<LyricLine> {
        return input
            .lineSequence()
            .flatMap { rawLine ->
                val matches = timestampRegex.findAll(rawLine).toList()
                if (matches.isEmpty()) {
                    emptySequence()
                } else {
                    val lyricText = timestampRegex.replace(rawLine, "").trim()
                    if (lyricText.isBlank()) {
                        emptySequence()
                    } else {
                        matches.asSequence().map { match ->
                            LyricLine(
                                timestampMs = parseTimestampMs(
                                    minutes = match.groupValues[1],
                                    seconds = match.groupValues[2],
                                    fractional = match.groupValues[3]
                                ),
                                text = lyricText
                            )
                        }
                    }
                }
            }
            .sortedBy { it.timestampMs }
            .toList()
    }

    private fun parseTimestampMs(minutes: String, seconds: String, fractional: String): Long {
        val fractionMs = when (fractional.length) {
            2 -> fractional.toLong() * 10
            3 -> fractional.toLong()
            else -> 0L
        }

        return minutes.toLong() * 60_000 + seconds.toLong() * 1_000 + fractionMs
    }
}
