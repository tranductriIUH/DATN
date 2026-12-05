package com.datn.thungracthongminh.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.datn.thungracthongminh.R
import com.datn.thungracthongminh.data.model.TelemetryData
import java.util.concurrent.atomic.AtomicInteger
import com.datn.thungracthongminh.util.Strings

object NotificationHelper {
    const val FOREGROUND_CHANNEL_ID = "datn_foreground_channel"
    const val ALERT_CHANNEL_ID = "datn_alert_channel"
    const val FOREGROUND_NOTIFICATION_ID = 1001

    private const val ALERT_NOTIFICATION_ID_BASE = 2000
    private val notificationIdCounter = AtomicInteger(ALERT_NOTIFICATION_ID_BASE)

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val foregroundChannel = NotificationChannel(
            FOREGROUND_CHANNEL_ID,
            "Dịch vụ thùng rác thông minh",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Trạng thái dịch vụ chạy nền"
            setSound(null, null)
            enableVibration(false)
        }

        val alertAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Cảnh báo thùng rác thông minh",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Cảnh báo quan trọng từ thùng rác"
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, alertAudioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 150, 300)
        }

        notificationManager.createNotificationChannels(listOf(foregroundChannel, alertChannel))
    }

    fun getForegroundNotification(context: Context): Notification {
        createNotificationChannels(context)

        return NotificationCompat.Builder(context, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Thùng rác thông minh")
            .setContentText("Dịch vụ đang chạy ngầm")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    fun showAlertNotification(context: Context, title: String, message: String, silent: Boolean = false) {
        createNotificationChannels(context)

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notificationId = notificationIdCounter.incrementAndGet()
        val strings = Strings.vi
        val actionLabel = strings.dumpBinActionLabel

        val dumpIntent = android.content.Intent(context, NotificationActionReceiver::class.java).apply {
            action = "com.datn.thungracthongminh.ACTION_DUMP_TRASH"
            putExtra("notification_id", notificationId)
        }
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            notificationId,
            dumpIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .addAction(R.drawable.ic_launcher_foreground, actionLabel, pendingIntent)

        if (silent) {
            notificationBuilder
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
        } else {
            notificationBuilder
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
        }

        NotificationManagerCompat.from(context).notify(
            notificationId,
            notificationBuilder.build()
        )
    }

    fun localizedAlertForCode(code: String): Pair<String, String>? {
        val strings = Strings.vi
        return when (code.uppercase()) {
            "BIN_FULL" -> strings.deviceStatus to strings.binFullWarning
            "STUCK" -> strings.deviceStatus to strings.lidOpenWarning
            "SENSOR_FAIL" -> strings.deviceStatus to strings.sensorOfflineWarning
            else -> null
        }
    }

    fun telemetryAlertCode(telemetry: TelemetryData): String? {
        val fillPct = telemetry.fill_pct ?: 0f
        val weightG = telemetry.weight_g ?: 0f
        val ultrasonicStatus = telemetry.sensor_status?.ultrasonic?.lowercase()

        return when {
            telemetry.bin_full || fillPct >= 90f -> "BIN_FULL"
            weightG >= 2000f -> "OVERWEIGHT"
            telemetry.stuck || telemetry.lid.equals("stuck", ignoreCase = true) -> "STUCK"
            fillPct >= 80f -> "BIN_ALMOST_FULL"
            ultrasonicStatus == "error" -> "ULTRASONIC_ERROR"
            else -> null
        }
    }

    fun localizedTelemetryAlert(telemetry: TelemetryData): Pair<String, String>? {
        val strings = Strings.vi
        return when (telemetryAlertCode(telemetry)) {
            "BIN_FULL" -> strings.deviceStatus to strings.binFullWarning
            "OVERWEIGHT" -> strings.deviceStatus to strings.overweightWarning
            "STUCK" -> strings.deviceStatus to strings.lidOpenWarning
            "BIN_ALMOST_FULL" -> strings.deviceStatus to strings.binAlmostFull
            "ULTRASONIC_ERROR" -> strings.deviceStatus to strings.sensorOfflineWarning
            else -> null
        }
    }
}
