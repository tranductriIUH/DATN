package com.datn.thungracthongminh.domain

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MaintenanceTracker(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("datn_servo_prefs", Context.MODE_PRIVATE)
    
    private val _servoCycleCount = MutableStateFlow(prefs.getInt("cycle_count", 0))
    val servoCycleCount: StateFlow<Int> = _servoCycleCount.asStateFlow()

    private val _needsMaintenance = MutableStateFlow(prefs.getInt("cycle_count", 0) >= MAINTENANCE_LIMIT)
    val needsMaintenance: StateFlow<Boolean> = _needsMaintenance.asStateFlow()

    private var lastLidState: String = "idle"

    fun trackLidState(newLidState: String) {
        val normalizedNew = newLidState.lowercase()
        // If lid transitions to "open", increment cycle count
        if (normalizedNew == "open" && lastLidState != "open" && lastLidState != "idle") {
            incrementCycleCount()
        }
        if (normalizedNew != "idle") {
            lastLidState = normalizedNew
        }
    }

    private fun incrementCycleCount() {
        val newCount = _servoCycleCount.value + 1
        _servoCycleCount.value = newCount
        _needsMaintenance.value = newCount >= MAINTENANCE_LIMIT
        prefs.edit().putInt("cycle_count", newCount).apply()
    }

    fun resetCycleCount() {
        _servoCycleCount.value = 0
        _needsMaintenance.value = false
        prefs.edit().putInt("cycle_count", 0).apply()
    }

    companion object {
        const val MAINTENANCE_LIMIT = 100 // Threshold for warning (demo)
    }
}
