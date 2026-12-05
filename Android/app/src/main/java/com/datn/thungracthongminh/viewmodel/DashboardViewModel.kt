package com.datn.thungracthongminh.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.data.local.MaintenanceLogEntity
import com.datn.thungracthongminh.data.model.EventData
import com.datn.thungracthongminh.data.model.StateData
import com.datn.thungracthongminh.data.model.TelemetryData
import com.datn.thungracthongminh.data.mqtt.MqttConnectionStatus
import com.datn.thungracthongminh.data.mqtt.MqttManager
import com.datn.thungracthongminh.data.repository.TelemetryRepository
import com.datn.thungracthongminh.data.repository.MaintenanceLogRepository
import com.datn.thungracthongminh.domain.PredictionEngine
import com.datn.thungracthongminh.domain.MaintenanceTracker
import com.datn.thungracthongminh.domain.SensorDiagnostics
import com.datn.thungracthongminh.domain.maintenance.DeviceFreshness
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthEvaluator
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthSnapshot
import com.datn.thungracthongminh.domain.maintenance.SelfTestController
import com.datn.thungracthongminh.domain.maintenance.SelfTestPhase
import com.datn.thungracthongminh.domain.maintenance.SelfTestUiState
import com.datn.thungracthongminh.ui.screen.historyDayRange
import com.datn.thungracthongminh.ui.theme.AppThemeMode
import com.datn.thungracthongminh.util.AppUiScale
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DashboardViewModel @JvmOverloads constructor(
    application: Application,
    private val mqttManager: MqttManager = MqttManager
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)

    private val _alertThreshold = MutableStateFlow(prefs.getInt("alert_threshold", 80))
    val alertThreshold: StateFlow<Int> = _alertThreshold

    private val _isDndEnabled = MutableStateFlow(prefs.getBoolean("is_dnd_enabled", false))
    val isDndEnabled: StateFlow<Boolean> = _isDndEnabled

    private val _uiScale = MutableStateFlow(
        AppUiScale.fromStorage(
            prefs.getString("ui_scale_ui_remake", AppUiScale.DEFAULT.storageValue)
        )
    )
    val uiScale: StateFlow<AppUiScale> = _uiScale

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromStorage(prefs.getString("theme_mode", AppThemeMode.LIGHT.storageValue))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode

    private val _selectedHistoryDate = MutableStateFlow<LocalDate?>(LocalDate.now())
    val selectedHistoryDate: StateFlow<LocalDate?> = _selectedHistoryDate

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    fun setAlertThreshold(value: Int) {
        prefs.edit().putInt("alert_threshold", value).apply()
        _alertThreshold.value = value
    }

    fun setDndEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_dnd_enabled", enabled).apply()
        _isDndEnabled.value = enabled
    }

    fun setUiScale(scale: AppUiScale) {
        prefs.edit().putString("ui_scale_ui_remake", scale.storageValue).apply()
        _uiScale.value = scale
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.storageValue).apply()
        _themeMode.value = mode
    }

    fun setHistoryDate(date: LocalDate?) {
        _selectedHistoryDate.value = date
    }

    fun refresh() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        _nowMs.value = System.currentTimeMillis()
        mqttManager.connect()
        viewModelScope.launch {
            delay(900)
            _isRefreshing.value = false
        }
    }

    private val repository = TelemetryRepository(application, mqttManager, viewModelScope)
    private val maintenanceTracker = MaintenanceTracker(application)
    private val sensorDiagnostics = SensorDiagnostics()
    private val maintenanceLogRepository = MaintenanceLogRepository(application)
    private val selfTestController = SelfTestController()

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM")
    private val _currentTime = MutableStateFlow(LocalTime.now().format(timeFormatter))
    private val _currentDate = MutableStateFlow(LocalDate.now().format(dateFormatter))
    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    private val _selfTestState = MutableStateFlow(SelfTestUiState())

    val telemetry: StateFlow<TelemetryData?> = mqttManager.telemetry
        .map<TelemetryData, TelemetryData?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val deviceState: StateFlow<StateData?> = mqttManager.state
        .map<StateData, StateData?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val latestEvent: StateFlow<EventData?> = mqttManager.event
        .map<EventData, EventData?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isConnected: StateFlow<Boolean> = mqttManager.isConnected
    val connectionStatus: StateFlow<MqttConnectionStatus> = mqttManager.connectionStatus
    val currentTime: StateFlow<String> = _currentTime
    val currentDate: StateFlow<String> = _currentDate
    val selfTestState: StateFlow<SelfTestUiState> = _selfTestState

    val deviceFreshness: StateFlow<DeviceFreshness> = combine(
        mqttManager.lastTelemetryReceivedAt,
        _nowMs
    ) { lastReceivedAt, nowMs ->
        DeviceFreshness.status(lastReceivedAt, nowMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeviceFreshness.WAITING)

    val dataAgeSeconds: StateFlow<Long?> = combine(
        mqttManager.lastTelemetryReceivedAt,
        _nowMs
    ) { lastReceivedAt, nowMs ->
        DeviceFreshness.ageSeconds(lastReceivedAt, nowMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val telemetryHistory: StateFlow<List<TelemetryEntity>> = repository.getRecent(50)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val historyForSelectedDate: StateFlow<List<TelemetryEntity>> = _selectedHistoryDate
        .flatMapLatest { selectedDate ->
            if (selectedDate == null) {
                repository.getRecent(50)
            } else {
                val range = historyDayRange(selectedDate, ZoneId.systemDefault())
                repository.getBetween(
                    startInclusiveMs = range.startInclusiveMs,
                    endExclusiveMs = range.endExclusiveMs
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val maintenanceLogs: StateFlow<List<MaintenanceLogEntity>> = maintenanceLogRepository.getRecent(20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hardwareHealth: StateFlow<HardwareHealthSnapshot> = combine(
        _selfTestState,
        maintenanceLogs
    ) { selfTest, logs ->
        when {
            selfTest.results.isNotEmpty() -> HardwareHealthEvaluator.evaluate(selfTest.results)
            logs.isNotEmpty() -> HardwareHealthEvaluator.fromSummary(logs.first().resultSummary)
            else -> HardwareHealthEvaluator.evaluate(emptyMap())
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HardwareHealthEvaluator.evaluate(emptyMap())
    )

    // Advanced features flows
    val fillForecast: StateFlow<String> = repository.getRecent(10)
        .map(PredictionEngine::calculateFillForecast)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "N/A"
        )

    val servoCycleCount: StateFlow<Int> = maintenanceTracker.servoCycleCount
    val needsMaintenance: StateFlow<Boolean> = maintenanceTracker.needsMaintenance
    val isSensorUnstable: StateFlow<Boolean> = sensorDiagnostics.isSensorUnstable

    init {
        startClock()

        // Track servo lid cycles
        viewModelScope.launch {
            mqttManager.state.collect { state ->
                maintenanceTracker.trackLidState(state.lid)
            }
        }

        // Monitor sensor diagnostics
        viewModelScope.launch {
            mqttManager.telemetry.collect { tel ->
                tel.distance_cm?.let {
                    sensorDiagnostics.addReading(it)
                }
            }
        }

        viewModelScope.launch {
            mqttManager.event.collect { event ->
                val previous = _selfTestState.value
                val next = selfTestController.onEvent(event, System.currentTimeMillis())
                _selfTestState.value = next
                if (previous.phase != SelfTestPhase.COMPLETED && next.phase == SelfTestPhase.COMPLETED) {
                    maintenanceLogRepository.recordSelfTest(
                        timestamp = next.completedAtMs ?: System.currentTimeMillis(),
                        results = next.results
                    )
                }
            }
        }
    }

    fun triggerSelfTest() {
        val nowMs = System.currentTimeMillis()
        val picoIsOnline = mqttManager.isConnected.value && DeviceFreshness.isPicoOnline(
            lastReceivedAtMs = mqttManager.lastTelemetryReceivedAt.value,
            nowMs = nowMs
        )
        val next = selfTestController.start(
            nowMs = nowMs,
            isConnected = picoIsOnline
        )
        _selfTestState.value = next
        if (next.phase == SelfTestPhase.RUNNING) {
            next.requestId?.let(mqttManager::publishSelfTestCommand)
        }
    }

    fun resetServoCycleCount() {
        maintenanceTracker.resetCycleCount()
    }

    private fun startClock() {
        viewModelScope.launch {
            while (isActive) {
                _currentTime.value = LocalTime.now().format(timeFormatter)
                _currentDate.value = LocalDate.now().format(dateFormatter)
                _nowMs.value = System.currentTimeMillis()
                _selfTestState.value = selfTestController.tick(_nowMs.value)
                delay(1_000)
            }
        }
    }

}
