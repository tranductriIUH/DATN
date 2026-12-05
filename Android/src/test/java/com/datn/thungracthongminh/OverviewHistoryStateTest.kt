package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.screen.OverviewHistoryAction
import com.datn.thungracthongminh.ui.screen.OverviewHistoryMode
import com.datn.thungracthongminh.ui.screen.reduceOverviewHistoryMode
import org.junit.Assert.assertEquals
import org.junit.Test

class OverviewHistoryStateTest {
    @Test
    fun historyIconOpensIntegratedHistory() {
        assertEquals(
            OverviewHistoryMode.HISTORY,
            reduceOverviewHistoryMode(
                current = OverviewHistoryMode.SUMMARY,
                action = OverviewHistoryAction.HISTORY_ICON
            )
        )
    }

    @Test
    fun upwardSwipeTogglesBetweenSummaryAndHistory() {
        assertEquals(
            OverviewHistoryMode.HISTORY,
            reduceOverviewHistoryMode(
                current = OverviewHistoryMode.SUMMARY,
                action = OverviewHistoryAction.UPWARD_SWIPE
            )
        )
        assertEquals(
            OverviewHistoryMode.SUMMARY,
            reduceOverviewHistoryMode(
                current = OverviewHistoryMode.HISTORY,
                action = OverviewHistoryAction.UPWARD_SWIPE
            )
        )
    }

    @Test
    fun closeAlwaysReturnsToDefaultSummary() {
        OverviewHistoryMode.entries.forEach { current ->
            assertEquals(
                OverviewHistoryMode.SUMMARY,
                reduceOverviewHistoryMode(
                    current = current,
                    action = OverviewHistoryAction.CLOSE
                )
            )
        }
    }
}
