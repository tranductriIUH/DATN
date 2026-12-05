package com.datn.thungracthongminh.domain.maintenance

enum class DeviceFreshness {
    WAITING,
    FRESH,
    STALE;

    companion object {
        const val STALE_AFTER_MS = 90_000L

        fun status(lastReceivedAtMs: Long?, nowMs: Long): DeviceFreshness = when {
            lastReceivedAtMs == null -> WAITING
            nowMs - lastReceivedAtMs >= STALE_AFTER_MS -> STALE
            else -> FRESH
        }

        fun ageSeconds(lastReceivedAtMs: Long?, nowMs: Long): Long? =
            lastReceivedAtMs?.let { ((nowMs - it).coerceAtLeast(0L)) / 1_000L }

        fun isPicoOnline(lastReceivedAtMs: Long?, nowMs: Long): Boolean =
            status(lastReceivedAtMs, nowMs) == FRESH
    }
}
