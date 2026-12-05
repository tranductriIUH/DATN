package com.datn.thungracthongminh.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

class SensorDiagnostics {
    private val readings = mutableListOf<Float>()
    
    private val _isSensorUnstable = MutableStateFlow(false)
    val isSensorUnstable: StateFlow<Boolean> = _isSensorUnstable.asStateFlow()

    fun addReading(distanceCm: Float) {
        if (distanceCm < 0f) {
            _isSensorUnstable.value = true
            return
        }

        readings.add(distanceCm)
        if (readings.size > WINDOW_SIZE) {
            readings.removeAt(0)
        }

        if (readings.size == WINDOW_SIZE) {
            val mean = readings.average()
            val variance = readings.map { (it - mean) * (it - mean) }.sum() / WINDOW_SIZE
            val stdDev = sqrt(variance)
            _isSensorUnstable.value = stdDev > STDEV_THRESHOLD
        } else {
            _isSensorUnstable.value = false
        }
    }

    companion object {
        private const val WINDOW_SIZE = 5
        private const val STDEV_THRESHOLD = 15.0 // standard deviation threshold in cm
    }
}
