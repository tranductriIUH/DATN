package com.datn.thungracthongminh.data.model

data class DevicePacket(
    val msg_type: String,
    val device_id: String,
    val ts_ms: Long,
    val data: Any? = null
)
