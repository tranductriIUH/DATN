package com.datn.thungracthongminh.domain.maintenance

import com.datn.thungracthongminh.data.model.EventData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfTestControllerTest {
    private val controller = SelfTestController(timeoutMs = 30_000, cooldownMs = 15_000)

    @Test
    fun startRequiresAnActiveMqttConnection() {
        val state = controller.start(nowMs = 1_000, isConnected = false)

        assertEquals(SelfTestPhase.UNAVAILABLE, state.phase)
        assertTrue(state.message.contains("kết nối"))
    }

    @Test
    fun startMovesToRunningAndTimesOutOnlyAfterDeadline() {
        val started = controller.start(nowMs = 1_000, isConnected = true)

        assertEquals("self-test-1000", started.requestId)
        assertEquals(SelfTestPhase.RUNNING, controller.tick(nowMs = 30_999).phase)
        assertEquals(SelfTestPhase.TIMED_OUT, controller.tick(nowMs = 31_000).phase)
    }

    @Test
    fun resultCompletesSelfTestAndPreservesEachSensorResult() {
        val started = controller.start(nowMs = 1_000, isConnected = true)
        val state = controller.onEvent(
            EventData(
                code = "SELF_TEST_RESULT",
                value = mapOf(
                    "request_id" to started.requestId.orEmpty(),
                    "servo" to "OK",
                    "ultrasonic" to "ERROR_ECHO"
                )
            ),
            nowMs = 2_000
        )

        assertEquals(SelfTestPhase.COMPLETED, state.phase)
        assertEquals("OK", state.results["servo"])
        assertEquals("ERROR_ECHO", state.results["ultrasonic"])
    }

    @Test
    fun resultFromAnotherRequestIsIgnored() {
        val started = controller.start(nowMs = 1_000, isConnected = true)
        val state = controller.onEvent(
            EventData(
                code = "SELF_TEST_RESULT",
                value = mapOf("request_id" to "old-request", "servo" to "OK")
            ),
            nowMs = 2_000
        )

        assertEquals("self-test-1000", started.requestId)
        assertEquals(SelfTestPhase.RUNNING, state.phase)
        assertTrue(state.results.isEmpty())
    }

    @Test
    fun startIsBlockedUntilCooldownExpires() {
        val started = controller.start(nowMs = 1_000, isConnected = true)
        controller.onEvent(
            EventData(
                code = "SELF_TEST_RESULT",
                value = mapOf("request_id" to started.requestId.orEmpty())
            ),
            nowMs = 2_000
        )

        assertEquals(SelfTestPhase.COOLDOWN, controller.start(nowMs = 15_999, isConnected = true).phase)
        assertEquals(SelfTestPhase.RUNNING, controller.start(nowMs = 16_000, isConnected = true).phase)
    }

    @Test
    fun maintenanceLogSummaryUsesKnownSensorOrder() {
        val summary = SelfTestResultFormatter.summary(
            mapOf("pir" to "OK", "servo" to "OK", "hx711" to "ERROR_TIMEOUT")
        )

        assertEquals("servo: OK | hx711: ERROR_TIMEOUT | pir: OK", summary)
    }
}
