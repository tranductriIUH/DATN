package com.datn.thungracthongminh.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.datn.thungracthongminh.data.local.AppDatabase
import com.datn.thungracthongminh.data.local.TelemetryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.datn.thungracthongminh.ACTION_DUMP_TRASH") {
            val notificationId = intent.getIntExtra("notification_id", -1)
            if (notificationId != -1) {
                try {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                } catch (e: SecurityException) {
                    // Ignore security exception for cancel notification
                }
            }

            // Suppress alerts for 10 minutes in MQTT Service
            MqttForegroundService.suppressAlertsForDump()

            // Insert 0% fill virtual entity to local database to reset warnings immediately on UI
            val db = AppDatabase.getDatabase(context)
            val telemetryDao = db.telemetryDao()
            
            CoroutineScope(Dispatchers.IO).launch {
                telemetryDao.insert(
                    TelemetryEntity(
                        timestamp = System.currentTimeMillis(),
                        fillPct = 0f,
                        weightG = 0f,
                        distanceCm = 60f,
                        lidState = "closed",
                        stuck = false,
                        binFull = false
                    )
                )
            }
        }
    }
}
