package com.datn.thungracthongminh.domain.maintenance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareHealthEvaluatorTest {
    @Test
    fun noSelfTestResultProducesUnknownHealth() {
        val health = HardwareHealthEvaluator.evaluate(emptyMap())

        assertEquals(HardwareHealthLevel.UNKNOWN, health.overall)
        assertEquals(0, health.passedCount)
        assertEquals(4, health.parameters.size)
        assertTrue(health.parameters.all { it.level == HardwareHealthLevel.UNKNOWN })
    }

    @Test
    fun allOkResultsProduceOneHundredPercentHealth() {
        val health = HardwareHealthEvaluator.evaluate(
            mapOf(
                "servo" to "OK",
                "ultrasonic" to "OK",
                "hx711" to "OK",
                "pir" to "OK"
            )
        )

        assertEquals(HardwareHealthLevel.HEALTHY, health.overall)
        assertEquals(100, health.healthPercent)
        assertEquals(4, health.passedCount)
        assertTrue(health.parameters.all { it.level == HardwareHealthLevel.HEALTHY })
    }

    @Test
    fun oneHardwareErrorProducesDegradedHealthAndIdentifiesParameter() {
        val health = HardwareHealthEvaluator.evaluate(
            mapOf(
                "servo" to "OK",
                "ultrasonic" to "ERROR_ECHO",
                "hx711" to "OK",
                "pir" to "OK"
            )
        )

        assertEquals(HardwareHealthLevel.DEGRADED, health.overall)
        assertEquals(75, health.healthPercent)
        assertFalse(health.parameters.first { it.key == "ultrasonic" }.isHealthy)
    }

    @Test
    fun persistedMaintenanceSummaryCanRestoreHealthParameters() {
        val health = HardwareHealthEvaluator.fromSummary(
            "servo: OK | ultrasonic: ERROR_ECHO | hx711: OK | pir: OK"
        )

        assertEquals(75, health.healthPercent)
        assertEquals("ERROR_ECHO", health.parameters.first { it.key == "ultrasonic" }.value)
    }
}
