package com.datn.thungracthongminh.domain.maintenance

object SelfTestResultFormatter {
    fun summary(results: Map<String, String>): String =
        listOf("servo", "ultrasonic", "hx711", "pir")
            .mapNotNull { name -> results[name]?.let { "$name: $it" } }
            .joinToString(separator = " | ")
            .ifBlank { "Không có dữ liệu chi tiết" }
}
