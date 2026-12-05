package com.datn.thungracthongminh.data.model

data class TelemetryData(
    val pir: Int = 0,
    val distance_cm: Float? = null,
    val fill_pct: Float? = null,
    val weight_g: Float? = null,
    val lid: String = "idle",
    val stuck: Boolean = false,
    val bin_full: Boolean = false,
    val open_total_s: Int = 0,
    val battery_pct: Int? = null,
    val sensor_status: SensorStatusData? = null,
    val connection_probe: Boolean = false,
    val receivedAtMs: Long = System.currentTimeMillis()
)

data class SensorStatusData(
    val ultrasonic: String? = null
)
