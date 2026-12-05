package com.datn.thungracthongminh.domain.maintenance

enum class HardwareHealthLevel {
    UNKNOWN,
    HEALTHY,
    DEGRADED
}

data class HardwareHealthParameter(
    val key: String,
    val label: String,
    val value: String,
    val level: HardwareHealthLevel
) {
    val isHealthy: Boolean get() = level == HardwareHealthLevel.HEALTHY
}

data class HardwareHealthSnapshot(
    val overall: HardwareHealthLevel,
    val healthPercent: Int,
    val passedCount: Int,
    val parameters: List<HardwareHealthParameter>
)

object HardwareHealthEvaluator {
    private val hardware = listOf(
        "servo" to "Động cơ Servo",
        "ultrasonic" to "Cảm biến HC-SR04",
        "hx711" to "Cảm biến tải HX711",
        "pir" to "Cảm biến PIR"
    )

    fun evaluate(results: Map<String, String>): HardwareHealthSnapshot {
        val parameters = hardware.map { (key, label) ->
            val value = results[key]
            HardwareHealthParameter(
                key = key,
                label = label,
                value = value ?: "Chưa kiểm tra",
                level = when {
                    value == null -> HardwareHealthLevel.UNKNOWN
                    value.equals("OK", ignoreCase = true) -> HardwareHealthLevel.HEALTHY
                    else -> HardwareHealthLevel.DEGRADED
                }
            )
        }
        val passed = parameters.count { it.isHealthy }
        val known = parameters.count { it.level != HardwareHealthLevel.UNKNOWN }
        val overall = when {
            known == 0 -> HardwareHealthLevel.UNKNOWN
            passed == hardware.size -> HardwareHealthLevel.HEALTHY
            else -> HardwareHealthLevel.DEGRADED
        }
        return HardwareHealthSnapshot(
            overall = overall,
            healthPercent = if (known == 0) 0 else passed * 100 / hardware.size,
            passedCount = passed,
            parameters = parameters
        )
    }

    fun fromSummary(summary: String): HardwareHealthSnapshot {
        val results = summary
            .split("|")
            .mapNotNull { item ->
                val separator = item.indexOf(':')
                if (separator <= 0) return@mapNotNull null
                val key = item.substring(0, separator).trim()
                val value = item.substring(separator + 1).trim()
                if (key.isBlank() || value.isBlank()) null else key to value
            }
            .toMap()
        return evaluate(results)
    }
}
