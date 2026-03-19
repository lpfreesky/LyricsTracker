package com.example.lyricstracker.lyrics

object LyricSyncEngine {
    fun currentLineIndex(lines: List<LyricLine>, positionMs: Long): Int? {
        if (lines.isEmpty() || positionMs < lines.first().timestampMs) {
            return null
        }

        var low = 0
        var high = lines.lastIndex
        var result = 0

        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return result
    }
}
