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
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        startMqttForegroundService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        NotificationHelper.createNotificationChannels(this)
        requestNotificationPermission()
        setContent {
            val dashboardViewModel: DashboardViewModel = viewModel()
            val themeMode by dashboardViewModel.themeMode.collectAsStateWithLifecycle()
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = themeMode == AppThemeMode.LIGHT
                    isAppearanceLightNavigationBars = themeMode == AppThemeMode.LIGHT
                }
            }
            ThungRacThongMinhTheme(
                darkTheme = themeMode == AppThemeMode.DARK
            ) {
                DashboardScreen(viewModel = dashboardViewModel)
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                startMqttForegroundService()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            startMqttForegroundService()
        }
    }

    private fun startMqttForegroundService() {
        val intent = Intent(this, MqttForegroundService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}
