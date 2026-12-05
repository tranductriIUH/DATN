package com.datn.thungracthongminh.util

enum class AppUiScale(
    val storageValue: String,
    val factor: Float
) {
    // Never scale below the platform baseline: 48dp controls must remain 48dp.
    SMALL("small", 1f),
    DEFAULT("default", 1.06f),
    LARGE("large", 1.14f);

    companion object {
        fun fromStorage(value: String?): AppUiScale {
            return entries.firstOrNull { it.storageValue == value } ?: LARGE
        }
    }
}
