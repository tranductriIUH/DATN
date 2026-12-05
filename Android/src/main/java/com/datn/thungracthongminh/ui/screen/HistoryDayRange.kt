package com.datn.thungracthongminh.ui.screen

import java.time.LocalDate
import java.time.ZoneId

internal data class HistoryDayRange(
    val startInclusiveMs: Long,
    val endExclusiveMs: Long
)

internal fun historyDayRange(
    date: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault()
): HistoryDayRange {
    return HistoryDayRange(
        startInclusiveMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli(),
        endExclusiveMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    )
}
