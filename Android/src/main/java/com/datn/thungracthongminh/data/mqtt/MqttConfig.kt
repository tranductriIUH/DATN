package com.datn.thungracthongminh.data.mqtt

import com.datn.thungracthongminh.BuildConfig

enum class MqttProfile {
    DEV_HIVEMQ_PUBLIC,
    EMQX_CLOUD
}

object MqttConfig {
    private val activeProfile: MqttProfile
        get() = when (BuildConfig.MQTT_PROFILE.lowercase()) {
            "emqx", "emqx_cloud" -> MqttProfile.EMQX_CLOUD
            else -> MqttProfile.DEV_HIVEMQ_PUBLIC
        }

    val BROKER_URL: String
        get() = when (activeProfile) {
            MqttProfile.DEV_HIVEMQ_PUBLIC -> "tcp://broker.hivemq.com:1883"
            MqttProfile.EMQX_CLOUD -> "ssl://${BuildConfig.MQTT_EMQX_HOST}:8883"
        }

    val USERNAME: String?
        get() = when (activeProfile) {
            MqttProfile.DEV_HIVEMQ_PUBLIC -> null
            MqttProfile.EMQX_CLOUD -> BuildConfig.MQTT_EMQX_USERNAME.takeIf { it.isNotBlank() }
        }

    val PASSWORD: String?
        get() = when (activeProfile) {
            MqttProfile.DEV_HIVEMQ_PUBLIC -> null
            MqttProfile.EMQX_CLOUD -> BuildConfig.MQTT_EMQX_PASSWORD.takeIf { it.isNotBlank() }
        }

    const val CLIENT_ID_PREFIX = "andr_smartbin_"
    val TOPIC_ROOT: String
        get() = when (activeProfile) {
            MqttProfile.DEV_HIVEMQ_PUBLIC -> "datn/thungrac/"
            MqttProfile.EMQX_CLOUD -> "datn/thungrac/bin01/"
        }
    val TOPIC_TELEMETRY: String get() = "${TOPIC_ROOT}telemetry"
    val TOPIC_STATE: String get() = "${TOPIC_ROOT}state"
    val TOPIC_EVENT: String get() = "${TOPIC_ROOT}event"
    val TOPIC_COMMAND: String get() = "${TOPIC_ROOT}command"
    const val QOS = 1
    const val RECONNECT_DELAY_MS = 5000L
}
