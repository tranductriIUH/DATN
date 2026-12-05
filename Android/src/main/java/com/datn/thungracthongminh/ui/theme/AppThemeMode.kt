package com.datn.thungracthongminh.ui.theme

enum class AppThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): AppThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: LIGHT
    }
}
