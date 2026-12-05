package com.datn.thungracthongminh.domain

import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.util.Strings

object PredictionEngine {
    /**
     * Estimates time remaining (in minutes/hours) to reach 90% capacity.
     * Returns a Vietnamese string.
     */
    fun calculateFillForecast(history: List<TelemetryEntity>): String {
        val strings = Strings.vi
        if (history.size < 2) return String.format(strings.fillForecast, "N/A")

        // 1. Sort history by timestamp ascending
        val sortedHistory = history.sortedBy { it.timestamp }
        val latest = sortedHistory.last()
        val oldest = sortedHistory.first()

        val latestFill = latest.fillPct
        if (latestFill >= 90f) {
            return String.format(strings.fillForecast, "Đã đầy")
        }

        // Calculate rate of change in % per minute
        val timeDiffMin = (latest.timestamp - oldest.timestamp) / 60000.0
        if (timeDiffMin <= 0.5) return String.format(strings.fillForecast, "N/A") // not enough time elapsed

        val fillDiff = latestFill - oldest.fillPct
        val rateOfChange = fillDiff / timeDiffMin // % per minute

        if (rateOfChange <= 0.0) {
            return String.format(strings.fillForecast, "Không tăng")
        }

        val remainingFill = 90f - latestFill
        val remainingMinutes = (remainingFill / rateOfChange).toInt()

        val timeStr = if (remainingMinutes < 60) {
            "${remainingMinutes}p"
        } else {
            val hours = remainingMinutes / 60
            val mins = remainingMinutes % 60
            "${hours}h ${mins}p"
        }

        return String.format(strings.fillForecast, "~$timeStr")
    }
}
