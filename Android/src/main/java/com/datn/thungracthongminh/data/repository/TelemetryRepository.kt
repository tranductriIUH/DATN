package com.datn.thungracthongminh.data.repository

import android.content.Context
import com.datn.thungracthongminh.data.local.AppDatabase
import com.datn.thungracthongminh.data.local.TelemetryDao
import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.data.model.TelemetryData
import com.datn.thungracthongminh.data.mqtt.MqttManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class TelemetryRepository(
    private val telemetryDao: TelemetryDao,
    private val mqttManager: MqttManager,
    externalScope: CoroutineScope
) {
    constructor(
        context: Context,
        mqttManager: MqttManager = MqttManager,
        externalScope: CoroutineScope
    ) : this(
        telemetryDao = AppDatabase.getDatabase(context).telemetryDao(),
        mqttManager = mqttManager,
        externalScope = externalScope
    )

    init {
        externalScope.launch {
            mqttManager.telemetry
                .drop(1)
                .collect { telemetry ->
                    telemetryDao.insert(telemetry.toEntity())
                }
        }
    }

    fun getRecent(limit: Int): Flow<List<TelemetryEntity>> = telemetryDao.getRecent(limit)

    fun getBetween(
        startInclusiveMs: Long,
        endExclusiveMs: Long
    ): Flow<List<TelemetryEntity>> = telemetryDao.getBetween(
        startInclusiveMs = startInclusiveMs,
        endExclusiveMs = endExclusiveMs
    )

    suspend fun deleteOlderThan(timestamp: Long): Int = telemetryDao.deleteOlderThan(timestamp)

    private fun TelemetryData.toEntity(): TelemetryEntity {
        return TelemetryEntity(
            timestamp = receivedAtMs,
            fillPct = fill_pct ?: 0f,
            weightG = weight_g ?: 0f,
            distanceCm = distance_cm ?: 0f,
            lidState = lid,
            stuck = stuck,
            binFull = bin_full
        )
    }
}
