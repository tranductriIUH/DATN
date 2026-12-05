package com.datn.thungracthongminh.data.mqtt

import android.util.Log
import com.datn.thungracthongminh.data.model.EventData
import com.datn.thungracthongminh.data.model.StateData
import com.datn.thungracthongminh.data.model.TelemetryData
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/**
 * Singleton MQTT manager responsible for connecting to the broker,
 * subscribing to device topics, parsing incoming messages, and
 * exposing reactive StateFlow streams for the UI layer.
 */
object MqttManager {

    private const val TAG = "MqttManager"

    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ── Reactive state flows ──────────────────────────────────────────
    private val _telemetry = MutableStateFlow(TelemetryData())
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _state = MutableStateFlow(StateData())
    val state: StateFlow<StateData> = _state.asStateFlow()

    private val _event = MutableStateFlow(EventData())
    val event: StateFlow<EventData> = _event.asStateFlow()

    private val _lastTelemetryReceivedAt = MutableStateFlow<Long?>(null)
    val lastTelemetryReceivedAt: StateFlow<Long?> = _lastTelemetryReceivedAt.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _connectionStatus = MutableStateFlow(MqttConnectionStatus.OFFLINE)
    val connectionStatus: StateFlow<MqttConnectionStatus> = _connectionStatus.asStateFlow()

    // ── MQTT client ───────────────────────────────────────────────────
    private var mqttClient: MqttAsyncClient? = null
    private var isReconnecting = false

    /**
     * Initialize and connect the MQTT client to the broker.
     * Safe to call multiple times — will no-op if already connected.
     */
    fun connect() {
        if (mqttClient?.isConnected == true) {
            Log.d(TAG, "Already connected, skipping connect()")
            _connectionStatus.value = MqttConnectionStatus.ONLINE
            return
        }

        _connectionStatus.value = MqttConnectionStatus.CONNECTING
        scope.launch {
            try {
                val clientId = MqttConfig.CLIENT_ID_PREFIX + System.currentTimeMillis()
                val client = MqttAsyncClient(
                    MqttConfig.BROKER_URL,
                    clientId,
                    MemoryPersistence()
                )

                client.setCallback(mqttCallback)
                mqttClient = client

                val options = MqttConnectOptions().apply {
                    isAutomaticReconnect = false  // We handle reconnection ourselves
                    isCleanSession = true
                    connectionTimeout = 15
                    keepAliveInterval = 30
                    MqttConfig.USERNAME?.let { userName = it }
                    MqttConfig.PASSWORD?.let { password = it.toCharArray() }
                }

                Log.d(TAG, "Connecting to ${MqttConfig.BROKER_URL} as $clientId")
                client.connect(options, null, connectListener)
            } catch (e: MqttException) {
                Log.e(TAG, "Failed to create MQTT client", e)
                _isConnected.value = false
                _connectionStatus.value = MqttConnectionStatus.OFFLINE
                scheduleReconnect()
            }
        }
    }

    /**
     * Disconnect from the broker and release resources.
     */
    fun disconnect() {
        try {
            mqttClient?.let { client ->
                if (client.isConnected) {
                    client.disconnect()
                    Log.d(TAG, "Disconnected from broker")
                }
            }
        } catch (e: MqttException) {
            Log.e(TAG, "Error during disconnect", e)
        } finally {
            _isConnected.value = false
            _connectionStatus.value = MqttConnectionStatus.OFFLINE
            mqttClient = null
        }
    }

    // ── Connection listener ───────────────────────────────────────────
    private val connectListener = object : IMqttActionListener {
        override fun onSuccess(asyncActionToken: IMqttToken?) {
            Log.d(TAG, "Connected successfully")
            _isConnected.value = true
            _connectionStatus.value = MqttConnectionStatus.ONLINE
            isReconnecting = false
            subscribeToTopics()
        }

        override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
            Log.e(TAG, "Connection failed", exception)
            _isConnected.value = false
            _connectionStatus.value = MqttConnectionStatus.OFFLINE
            scheduleReconnect()
        }
    }

    // ── MQTT callback ─────────────────────────────────────────────────
    private val mqttCallback = object : MqttCallback {
        override fun connectionLost(cause: Throwable?) {
            Log.w(TAG, "Connection lost", cause)
            _isConnected.value = false
            _connectionStatus.value = MqttConnectionStatus.CONNECTING
            scheduleReconnect()
        }

        override fun messageArrived(topic: String?, message: MqttMessage?) {
            val payload = message?.payload?.toString(Charsets.UTF_8) ?: return
            Log.d(TAG, "Message on $topic: $payload")

            scope.launch {
                try {
                    handleMessage(topic, payload)
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing message on $topic", e)
                }
            }
        }

        override fun deliveryComplete(token: IMqttDeliveryToken?) {
            // No action needed for QoS acknowledgement
        }
    }

    // ── Topic subscription ────────────────────────────────────────────
    private fun subscribeToTopics() {
        val topics = arrayOf(
            MqttConfig.TOPIC_TELEMETRY,
            MqttConfig.TOPIC_STATE,
            MqttConfig.TOPIC_EVENT
        )
        val qosLevels = intArrayOf(
            MqttConfig.QOS,
            MqttConfig.QOS,
            MqttConfig.QOS
        )

        try {
            mqttClient?.subscribe(topics, qosLevels, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    Log.d(TAG, "Subscribed to: ${topics.joinToString()}")
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    Log.e(TAG, "Subscribe failed", exception)
                }
            })
        } catch (e: MqttException) {
            Log.e(TAG, "Subscribe error", e)
        }
    }

    // ── Message parsing ───────────────────────────────────────────────
    private fun handleMessage(topic: String?, payload: String) {
        if (topic == null) return

        // Try to extract the "data" object from a DevicePacket envelope,
        // falling back to the raw payload if it's a flat JSON.
        val (dataJson, receivedAtMs) = try {
            val root: JsonObject = JsonParser.parseString(payload).asJsonObject
            val timestamp = root.get("ts_ms")?.takeIf { it.isJsonPrimitive }?.asLong
                ?: System.currentTimeMillis()
            (if (root.has("data") && root.get("data").isJsonObject) {
                root.getAsJsonObject("data").toString()
            } else {
                payload
            }) to timestamp
        } catch (_: Exception) {
            payload to System.currentTimeMillis()
        }

        when (topic) {
            MqttConfig.TOPIC_TELEMETRY -> {
                val data = gson.fromJson(dataJson, TelemetryData::class.java).copy(receivedAtMs = receivedAtMs)
                _lastTelemetryReceivedAt.value = System.currentTimeMillis()
                if (!data.connection_probe) _telemetry.value = data
            }
            MqttConfig.TOPIC_STATE -> {
                val data = gson.fromJson(dataJson, StateData::class.java)
                _state.value = data
            }
            MqttConfig.TOPIC_EVENT -> {
                val data = gson.fromJson(dataJson, EventData::class.java)
                _event.value = data
            }
            else -> Log.w(TAG, "Unhandled topic: $topic")
        }
    }

    fun publishSelfTestCommand(requestId: String) {
        val client = mqttClient
        if (client?.isConnected == true) {
            try {
                val topic = MqttConfig.TOPIC_COMMAND
                val payload = gson.toJson(
                    mapOf(
                        "action" to "run_self_test",
                        "request_id" to requestId
                    )
                )
                val message = MqttMessage(payload.toByteArray(Charsets.UTF_8)).apply {
                    qos = MqttConfig.QOS
                }
                client.publish(topic, message, null, object : IMqttActionListener {
                    override fun onSuccess(asyncActionToken: IMqttToken?) {
                        Log.d(TAG, "Self-Test request published: $requestId")
                    }
                    override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                        Log.e(TAG, "Failed to publish Self-Test request", exception)
                    }
                })
            } catch (e: MqttException) {
                Log.e(TAG, "Error publishing Self-Test request", e)
            }
        } else {
            Log.w(TAG, "MQTT not connected, cannot publish Self-Test request")
        }
    }

    // ── Auto-reconnect ────────────────────────────────────────────────
    private fun scheduleReconnect() {
        if (isReconnecting) return
        isReconnecting = true
        _connectionStatus.value = MqttConnectionStatus.CONNECTING

        scope.launch {
            Log.d(TAG, "Scheduling reconnect in ${MqttConfig.RECONNECT_DELAY_MS}ms")
            delay(MqttConfig.RECONNECT_DELAY_MS)
            isReconnecting = false
            connect()
        }
    }
}
