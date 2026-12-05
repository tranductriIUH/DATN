package com.datn.thungracthongminh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.result.contract.ActivityResultContracts
import com.datn.thungracthongminh.service.MqttForegroundService
import com.datn.thungracthongminh.service.NotificationHelper
import com.datn.thungracthongminh.ui.screen.DashboardScreen
import com.datn.thungracthongminh.ui.theme.AppThemeMode
import com.datn.thungracthongminh.ui.theme.ThungRacThongMinhTheme
import com.datn.thungracthongminh.viewmodel.DashboardViewModel
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    private val xin_quyen = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        chay_mqtt()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        NotificationHelper.createNotificationChannels(this)
        xin_quyen_thong_bao()
        setContent {
            val du_lieu: DashboardViewModel = viewModel()
            val giao_dien by du_lieu.themeMode.collectAsStateWithLifecycle()
            val man_hinh = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, man_hinh).apply {
                    isAppearanceLightStatusBars = giao_dien == AppThemeMode.LIGHT
                    isAppearanceLightNavigationBars = giao_dien == AppThemeMode.LIGHT
                }
            }
            ThungRacThongMinhTheme(
                darkTheme = giao_dien == AppThemeMode.DARK
            ) {
                DashboardScreen(viewModel = du_lieu)
            }
        }
    }

    private fun xin_quyen_thong_bao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            xin_quyen.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            chay_mqtt()
        }
    }

    private fun chay_mqtt() {
        val lenh = Intent(this, MqttForegroundService::class.java)
        ContextCompat.startForegroundService(this, lenh)
    }
}
