package com.datn.thungracthongminh.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "telemetry_history")
data class TelemetryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val fillPct: Float,
    val weightG: Float,
    val distanceCm: Float,
    val lidState: String,
    val stuck: Boolean,
    val binFull: Boolean
)
