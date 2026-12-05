package com.datn.thungracthongminh.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.datn.thungracthongminh.data.mqtt.MqttManager
import com.datn.thungracthongminh.widget.BinWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar

class MqttForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastAlertCode: String? = null
    private var lastTelemetryAlertCode: String? = null

    companion object {
        private var suppressUntil: Long = 0L

        fun suppressAlertsForDump() {
            suppressUntil = System.currentTimeMillis() + 10 * 60 * 1000 // 10 minutes suppression
        }

        fun isAlertSuppressed(): Boolean {
            return System.currentTimeMillis() < suppressUntil
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)

        serviceScope.launch {
            MqttManager.event
                .collect { event ->
                    if (event.code.isBlank()) return@collect
                    if (isAlertSuppressed()) return@collect

                    val prefs = getSharedPreferences("settings", MODE_PRIVATE)
                    val isDndEnabled = prefs.getBoolean("is_dnd_enabled", false)

                    val alert = NotificationHelper.localizedAlertForCode(event.code)
                    val alertCode = event.code.uppercase()
                    if (alert != null) {
                        if (alertCode != lastAlertCode) {
                            lastAlertCode = alertCode
                            val isSilent = if (isDndEnabled) {
                                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                                currentHour >= 22 || currentHour < 6
                            } else {
                                false
                            }
                            NotificationHelper.showAlertNotification(
                                context = this@MqttForegroundService,
                                title = alert.first,
                                message = alert.second,
                                silent = isSilent
                            )
                        }
                    } else if (alertCode == "BIN_OK" || alertCode == "NORMAL" || alertCode == "OK") {
                        lastAlertCode = null
                    }
                }
        }

        serviceScope.launch {
            MqttManager.telemetry
                .collect { telemetry ->
                    // Trigger Widget update
                    BinWidgetProvider.updateWidget(this@MqttForegroundService, telemetry)

                    if (isAlertSuppressed()) return@collect

                    val prefs = getSharedPreferences("settings", MODE_PRIVATE)
                    val alertThreshold = prefs.getInt("alert_threshold", 80)
                    val isDndEnabled = prefs.getBoolean("is_dnd_enabled", false)

                    val alertCode = NotificationHelper.telemetryAlertCode(telemetry)
                    if (alertCode == null) {
                        lastTelemetryAlertCode = null
                        return@collect
                    }

                    // Filter based on user threshold settings
                    val fillPct = telemetry.fill_pct ?: 0f
                    if ((alertCode == "BIN_FULL" || alertCode == "BIN_ALMOST_FULL") && fillPct < alertThreshold) {
                        return@collect
                    }

                    if (alertCode != lastTelemetryAlertCode) {
                        val alert = NotificationHelper.localizedTelemetryAlert(telemetry)
                        if (alert != null) {
                            lastTelemetryAlertCode = alertCode
                            val isSilent = if (isDndEnabled) {
                                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                                currentHour >= 22 || currentHour < 6
                            } else {
                                false
                            }
                            NotificationHelper.showAlertNotification(
                                context = this@MqttForegroundService,
                                title = alert.first,
                                message = alert.second,
                                silent = isSilent
                            )
                        }
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationHelper.getForegroundNotification(this)
        startForeground(NotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
        MqttManager.connect()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        MqttManager.disconnect()
        serviceScope.cancel()
        super.onDestroy()
    }
}
