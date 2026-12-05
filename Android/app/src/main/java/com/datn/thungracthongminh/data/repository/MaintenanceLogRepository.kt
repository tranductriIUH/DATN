package com.datn.thungracthongminh.data.repository

import android.content.Context
import com.datn.thungracthongminh.data.local.AppDatabase
import com.datn.thungracthongminh.data.local.MaintenanceLogDao
import com.datn.thungracthongminh.data.local.MaintenanceLogEntity
import com.datn.thungracthongminh.domain.maintenance.SelfTestResultFormatter
import kotlinx.coroutines.flow.Flow

class MaintenanceLogRepository(
    private val dao: MaintenanceLogDao
) {
    constructor(context: Context) : this(AppDatabase.getDatabase(context).maintenanceLogDao())

    fun getRecent(limit: Int): Flow<List<MaintenanceLogEntity>> = dao.getRecent(limit)

    suspend fun recordSelfTest(timestamp: Long, results: Map<String, String>) {
        dao.insert(
            MaintenanceLogEntity(
                timestamp = timestamp,
                eventCode = "SELF_TEST_RESULT",
                message = "Tự chẩn đoán phần cứng",
                resultSummary = SelfTestResultFormatter.summary(results)
            )
        )
    }
}
