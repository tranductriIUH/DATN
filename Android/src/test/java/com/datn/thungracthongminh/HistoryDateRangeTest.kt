package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.screen.historyDayRange
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryDateRangeTest {
    @Test
    fun selectedDayProducesLocalStartAndExclusiveNextDay() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val date = LocalDate.of(2026, 7, 9)

        val range = historyDayRange(date, zone)

        assertEquals(
            date.atStartOfDay(zone).toInstant().toEpochMilli(),
            range.startInclusiveMs
        )
        assertEquals(
            date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            range.endExclusiveMs
        )
        assertTrue(range.endExclusiveMs > range.startInclusiveMs)
    }
}
