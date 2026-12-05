package com.datn.thungracthongminh.domain.maintenance

import com.datn.thungracthongminh.data.model.EventData

enum class SelfTestPhase {
    IDLE,
    RUNNING,
    COMPLETED,
    TIMED_OUT,
    COOLDOWN,
    UNAVAILABLE
}

data class SelfTestUiState(
    val phase: SelfTestPhase = SelfTestPhase.IDLE,
    val message: String = "Sẵn sàng kiểm tra",
    val requestId: String? = null,
    val startedAtMs: Long? = null,
    val completedAtMs: Long? = null,
    val results: Map<String, String> = emptyMap()
)

/**
 * Keeps the single allowed maintenance command predictable: no concurrent run,
 * a real timeout, and a small cooldown after every run.
 */
class SelfTestController(
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    private var lastStartedAtMs: Long? = null
    private var state = SelfTestUiState()

    fun start(nowMs: Long, isConnected: Boolean): SelfTestUiState {
        if (!isConnected) {
            state = state.copy(
                phase = SelfTestPhase.UNAVAILABLE,
                message = "Pico chưa kết nối. Không thể chạy tự chẩn đoán."
            )
            return state
        }

        val lastStarted = lastStartedAtMs
        if (lastStarted != null && nowMs - lastStarted < cooldownMs) {
            state = state.copy(
                phase = SelfTestPhase.COOLDOWN,
                message = "Vui lòng chờ trước khi chạy lại tự chẩn đoán."
            )
            return state
        }

        lastStartedAtMs = nowMs
        state = SelfTestUiState(
            phase = SelfTestPhase.RUNNING,
            message = "Đang chờ Pico hoàn tất Servo, siêu âm, HX711 và PIR.",
            requestId = "self-test-$nowMs",
            startedAtMs = nowMs
        )
        return state
    }

    fun tick(nowMs: Long): SelfTestUiState {
        val startedAt = state.startedAtMs
        if (state.phase == SelfTestPhase.RUNNING && startedAt != null && nowMs - startedAt >= timeoutMs) {
            state = state.copy(
                phase = SelfTestPhase.TIMED_OUT,
                message = "Pico chưa trả kết quả tự chẩn đoán. Hãy kiểm tra kết nối rồi thử lại."
            )
        }
        val lastStarted = lastStartedAtMs
        if (state.phase == SelfTestPhase.COOLDOWN && lastStarted != null && nowMs - lastStarted >= cooldownMs) {
            state = state.copy(
                phase = SelfTestPhase.IDLE,
                message = "Sẵn sàng chạy lại tự chẩn đoán."
            )
        }
        return state
    }

    fun onEvent(event: EventData, nowMs: Long): SelfTestUiState {
        if (state.phase != SelfTestPhase.RUNNING || event.code != SELF_TEST_RESULT) return state
        val responseRequestId = event.value?.get(REQUEST_ID)?.toString()
        if (responseRequestId == null || responseRequestId != state.requestId) return state

        state = state.copy(
            phase = SelfTestPhase.COMPLETED,
            message = "Đã nhận kết quả tự chẩn đoán.",
            completedAtMs = nowMs,
            results = event.value.orEmpty()
                .filterKeys { it != REQUEST_ID }
                .mapValues { (_, value) -> value.toString() }
        )
        return state
    }

    companion object {
        const val SELF_TEST_RESULT = "SELF_TEST_RESULT"
        const val REQUEST_ID = "request_id"
        const val DEFAULT_TIMEOUT_MS = 30_000L
        const val DEFAULT_COOLDOWN_MS = 15_000L
    }
}
