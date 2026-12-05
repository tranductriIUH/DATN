package com.datn.thungracthongminh.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TelemetryDao {
    @Insert
    suspend fun insert(entity: TelemetryEntity)

    @Query("SELECT * FROM telemetry_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<TelemetryEntity>>

    @Query(
        "SELECT * FROM telemetry_history " +
            "WHERE timestamp >= :startInclusiveMs AND timestamp < :endExclusiveMs " +
            "ORDER BY timestamp DESC"
    )
    fun getBetween(
        startInclusiveMs: Long,
        endExclusiveMs: Long
    ): Flow<List<TelemetryEntity>>

    @Query("DELETE FROM telemetry_history WHERE timestamp < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long): Int
}
