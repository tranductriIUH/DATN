package com.datn.thungracthongminh.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceLogDao {
    @Insert
    suspend fun insert(entry: MaintenanceLogEntity)

    @Query("SELECT * FROM maintenance_log ORDER BY timestamp DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<MaintenanceLogEntity>>
}
