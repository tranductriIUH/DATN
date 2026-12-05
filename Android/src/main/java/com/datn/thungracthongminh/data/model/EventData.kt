package com.datn.thungracthongminh.data.model

data class EventData(
    val code: String = "",
    val level: String = "info",
    val message: String = "",
    val value: Map<String, Any>? = null
)
