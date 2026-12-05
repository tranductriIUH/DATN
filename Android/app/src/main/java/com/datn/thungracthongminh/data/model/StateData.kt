package com.datn.thungracthongminh.data.model

data class StateData(
    val lid: String = "idle",
    val countdown_s: Int = 0,
    val open_total_s: Int = 0,
    val display: String = "idle"
)
