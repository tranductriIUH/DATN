package com.datn.thungracthongminh.domain.maintenance

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceFreshnessTest {
    @Test
    fun noTelemetryIsWaitingForFirstPacket() {
        assertEquals(DeviceFreshness.WAITING, DeviceFreshness.status(lastReceivedAtMs = null, nowMs = 10_000))
        assertEquals(false, DeviceFreshness.isPicoOnline(lastReceivedAtMs = null, nowMs = 10_000))
    }

    @Test
    fun recentTelemetryIsFresh() {
        assertEquals(DeviceFreshness.FRESH, DeviceFreshness.status(lastReceivedAtMs = 10_000, nowMs = 99_999))
        assertEquals(true, DeviceFreshness.isPicoOnline(lastReceivedAtMs = 10_000, nowMs = 99_999))
    }

    @Test
    fun telemetryOlderThanNinetySecondsIsStale() {
        assertEquals(DeviceFreshness.STALE, DeviceFreshness.status(lastReceivedAtMs = 10_000, nowMs = 100_000))
        assertEquals(false, DeviceFreshness.isPicoOnline(lastReceivedAtMs = 10_000, nowMs = 100_000))
    }
}
