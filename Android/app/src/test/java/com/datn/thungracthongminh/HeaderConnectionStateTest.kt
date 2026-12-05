package com.datn.thungracthongminh

import com.datn.thungracthongminh.data.mqtt.MqttConnectionStatus
import com.datn.thungracthongminh.domain.maintenance.DeviceFreshness
import com.datn.thungracthongminh.ui.screen.HeaderConnectionState
import com.datn.thungracthongminh.ui.screen.headerConnectionState
import com.datn.thungracthongminh.util.Strings
import org.junit.Assert.assertEquals
import org.junit.Test

class HeaderConnectionStateTest {
    @Test
    fun connectionCopyIsVietnameseOnly() {
        assertEquals("Đã kết nối", Strings.vi.connectionOnline)
        assertEquals("Đang kết nối", Strings.vi.connectionConnecting)
        assertEquals("Chờ thùng rác", Strings.vi.connectionWaitingForDevice)
        assertEquals("Mất tín hiệu", Strings.vi.connectionSignalLost)
        assertEquals("Ngoại tuyến", Strings.vi.connectionOffline)
    }

    @Test
    fun connectedRequiresBrokerAndFreshBinTelemetry() {
        assertEquals(
            HeaderConnectionState.CONNECTED,
            headerConnectionState(MqttConnectionStatus.ONLINE, DeviceFreshness.FRESH)
        )
        assertEquals(
            HeaderConnectionState.WAITING_FOR_DEVICE,
            headerConnectionState(MqttConnectionStatus.ONLINE, DeviceFreshness.WAITING)
        )
        assertEquals(
            HeaderConnectionState.SIGNAL_LOST,
            headerConnectionState(MqttConnectionStatus.ONLINE, DeviceFreshness.STALE)
        )
    }

    @Test
    fun brokerStateOverridesCachedTelemetry() {
        assertEquals(
            HeaderConnectionState.CONNECTING,
            headerConnectionState(MqttConnectionStatus.CONNECTING, DeviceFreshness.FRESH)
        )
        assertEquals(
            HeaderConnectionState.OFFLINE,
            headerConnectionState(MqttConnectionStatus.OFFLINE, DeviceFreshness.FRESH)
        )
    }
}
