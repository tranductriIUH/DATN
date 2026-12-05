package com.datn.thungracthongminh.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.datn.thungracthongminh.ui.wave.WavePullToRefresh
import com.datn.thungracthongminh.util.AppStrings
import com.datn.thungracthongminh.util.Strings
import com.datn.thungracthongminh.viewmodel.DashboardViewModel

internal enum class DashboardDestination {
    Overview,
    History,
    Maintenance,
    Settings
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val currentTime by viewModel.currentTime.collectAsStateWithLifecycle()
    val currentDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val fillForecast by viewModel.fillForecast.collectAsStateWithLifecycle()
    val history by viewModel.historyForSelectedDate.collectAsStateWithLifecycle()
    val selectedHistoryDate by viewModel.selectedHistoryDate.collectAsStateWithLifecycle()
    val isSensorUnstable by viewModel.isSensorUnstable.collectAsStateWithLifecycle()
    val deviceFreshness by viewModel.deviceFreshness.collectAsStateWithLifecycle()
    val dataAgeSeconds by viewModel.dataAgeSeconds.collectAsStateWithLifecycle()
    val selfTestState by viewModel.selfTestState.collectAsStateWithLifecycle()
    val maintenanceLogs by viewModel.maintenanceLogs.collectAsStateWithLifecycle()
    val hardwareHealth by viewModel.hardwareHealth.collectAsStateWithLifecycle()
    val alertThreshold by viewModel.alertThreshold.collectAsStateWithLifecycle()
    val isDndEnabled by viewModel.isDndEnabled.collectAsStateWithLifecycle()
    val uiScale by viewModel.uiScale.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val strings = Strings.vi
    val baseDensity = LocalDensity.current
    val appDensity = remember(baseDensity, uiScale) {
        Density(
            density = baseDensity.density * uiScale.factor,
            fontScale = baseDensity.fontScale
        )
    }

    var selectedDestination by rememberSaveable {
        mutableStateOf(DashboardDestination.Overview)
    }
    var maintenanceSheetRaised by rememberSaveable {
        mutableStateOf(false)
    }

    CompositionLocalProvider(LocalDensity provides appDensity) {
        val colors = MaterialTheme.colorScheme
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    DashboardHeader(
                        title = strings.appTitle,
                        currentTime = currentTime,
                        currentDate = currentDate,
                        connectionStatus = connectionStatus,
                        deviceFreshness = deviceFreshness,
                        batteryPct = telemetry?.battery_pct,
                        strings = strings
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .padding(top = innerPadding.calculateTopPadding())
                        .fillMaxSize()
                ) {
                    WavePullToRefresh(
                        isRefreshing = isRefreshing,
                        onRefresh = viewModel::refresh,
                        description = if (isRefreshing) {
                            strings.refreshingDescription
                        } else {
                            strings.pullToRefreshDescription
                        },
                        enabled = selectedDestination != DashboardDestination.Maintenance ||
                            !maintenanceSheetRaised,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        AnimatedContent(
                            targetState = selectedDestination,
                            transitionSpec = {
                                fadeIn(tween(140)).togetherWith(fadeOut(tween(140)))
                            },
                            label = "dashboard destination"
                        ) { destination ->
                            when (destination) {
                                DashboardDestination.Overview -> OverviewPage(
                                    telemetry = telemetry,
                                    deviceFreshness = deviceFreshness,
                                    dataAgeSeconds = dataAgeSeconds,
                                    fillForecast = fillForecast,
                                    isSensorUnstable = isSensorUnstable,
                                    history = history,
                                    strings = strings,
                                    modifier = Modifier.fillMaxSize()
                                )

                                DashboardDestination.Maintenance -> MaintenancePage(
                                    selfTestState = selfTestState,
                                    hardwareHealth = hardwareHealth,
                                    maintenanceLogs = maintenanceLogs,
                                    strings = strings,
                                    onTriggerSelfTest = viewModel::triggerSelfTest,
                                    onSheetRaisedChange = { maintenanceSheetRaised = it },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 84.dp)
                                )

                                DashboardDestination.History -> HistoryPanel(
                                    history = history,
                                    selectedDate = selectedHistoryDate,
                                    strings = strings,
                                    onSelectDate = viewModel::setHistoryDate,
                                    onClose = null,
                                    modifier = Modifier.fillMaxSize()
                                )

                                DashboardDestination.Settings -> SettingsPage(
                                    alertThreshold = alertThreshold,
                                    isDndEnabled = isDndEnabled,
                                    uiScale = uiScale,
                                    themeMode = themeMode,
                                    strings = strings,
                                    onThresholdChange = viewModel::setAlertThreshold,
                                    onDndToggle = viewModel::setDndEnabled,
                                    onUiScaleChange = viewModel::setUiScale,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    DashboardNavigationBar(
                        selectedDestination = selectedDestination,
                        strings = strings,
                        onSelectDestination = { selectedDestination = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

internal fun destinationLabel(
    destination: DashboardDestination,
    strings: AppStrings
): String = when (destination) {
    DashboardDestination.Overview -> strings.overviewTab
    DashboardDestination.History -> strings.historyTab
    DashboardDestination.Maintenance -> strings.maintenanceTab
    DashboardDestination.Settings -> strings.settingsTab
}
