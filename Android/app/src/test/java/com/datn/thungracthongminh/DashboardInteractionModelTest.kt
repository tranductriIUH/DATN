package com.datn.thungracthongminh

import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.ui.screen.DashboardDestination
import com.datn.thungracthongminh.ui.screen.historyAxisScale
import com.datn.thungracthongminh.ui.screen.isHistoryDateSelectable
import com.datn.thungracthongminh.ui.screen.maintenanceParameterLabel
import com.datn.thungracthongminh.ui.screen.showNavigationLabels
import com.datn.thungracthongminh.ui.screen.useExpandedTextLayout
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardInteractionModelTest {
    @Test
    fun futureHistoryDatesAreDisabledWhileTodayAndPastRemainSelectable() {
        val today = LocalDate.of(2026, 7, 21)

        assertTrue(isHistoryDateSelectable(today.minusDays(1).utcMillis(), today))
        assertTrue(isHistoryDateSelectable(today.utcMillis(), today))
        assertFalse(isHistoryDateSelectable(today.plusDays(1).utcMillis(), today))
    }

    @Test
    fun historyAxisExposesPercentAndKilogramScales() {
        val scale = historyAxisScale(
            listOf(
                telemetry(fillPct = 62f, weightG = 1_240f),
                telemetry(fillPct = 36f, weightG = 720f)
            )
        )

        assertEquals(listOf(0, 25, 50, 75, 100), scale.fillPercentTicks)
        assertEquals(0f, scale.weightKgTicks.first(), 0.001f)
        assertTrue(scale.weightKgTicks.last() >= 1.24f)
        assertEquals(3, scale.weightKgTicks.size)
    }

    @Test
    fun navigationKeepsFourEqualDestinationsInOrder() {
        assertEquals(
            listOf(
                DashboardDestination.Overview,
                DashboardDestination.History,
                DashboardDestination.Maintenance,
                DashboardDestination.Settings
            ),
            DashboardDestination.entries
        )
    }

    @Test
    fun largeSystemTextUsesExpandedLayoutsAndIconOnlyNavigation() {
        assertFalse(useExpandedTextLayout(1.0f))
        assertTrue(useExpandedTextLayout(1.3f))
        assertTrue(showNavigationLabels(1.3f))
        assertFalse(showNavigationLabels(2.0f))
    }

    @Test
    fun maintenanceUsesConsumerFacingVietnameseHardwareLabels() {
        assertEquals("Đóng mở nắp", maintenanceParameterLabel("servo"))
        assertEquals("Đo mức rác", maintenanceParameterLabel("ultrasonic"))
        assertEquals("Đo cân nặng rác", maintenanceParameterLabel("hx711"))
        assertEquals("Phát hiện người đến gần", maintenanceParameterLabel("pir"))
    }

    private fun LocalDate.utcMillis(): Long =
        atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun telemetry(fillPct: Float, weightG: Float) = TelemetryEntity(
        timestamp = 0L,
        fillPct = fillPct,
        weightG = weightG,
        distanceCm = 0f,
        lidState = "closed",
        stuck = false,
        binFull = false
    )
}
