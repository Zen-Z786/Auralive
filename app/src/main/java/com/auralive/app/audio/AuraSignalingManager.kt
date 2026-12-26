package com.auralive.app.audio

import android.content.Context
import android.util.Log
import io.agora.rtm.ErrorInfo
import io.agora.rtm.LinkStateEvent
import io.agora.rtm.MessageEvent
import io.agora.rtm.PublishOptions
import io.agora.rtm.ResultCallback
import io.agora.rtm.RtmClient
import io.agora.rtm.RtmConfig
import io.agora.rtm.RtmEventListener
import io.agora.rtm.SubscribeOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Agora Signaling (RTM 2.x) for ephemeral room events (entry & emoji).
 * Uses the SAME App ID as voice and an RTM login token from the Cloudflare Worker.
 * Never writes to Firestore — quota-free, transient messaging.
 */
object AuraSignalingManager {
    private const val TAG = "AuraSignaling"
    private const val APP_ID = AgoraTokenProvider.APP_ID
    private const val TOKEN_URL = "https://auralive-upload.dangerking0d.workers.dev/rtm-token"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _connectedChannel = MutableStateFlow("")

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _incomingEvents = MutableStateFlow<SignalEvent?>(null)
    val incomingEvents: StateFlow<SignalEvent?> = _incomingEvents.asStateFlow()

    private val _events = MutableSharedFlow<SignalEvent>(
        replay = 0,
        extraBufferCapacity = 128,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<SignalEvent> = _events.asSharedFlow()

    private val rtmCleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var rtmClient: RtmClient? = null
    private var loggedInUserId: String = ""
    private var subscribedChannel: String = ""
    private var activeScope: CoroutineScope? = null

    data class SignalEvent(
        val type: String,
        val payload: JSONObject,
        val publisherId: String,
        val eventId: String
    )

    private val eventListener = object : RtmEventListener {
        override fun onMessageEvent(event: MessageEvent) {
            val data = event.message.data ?: return
            val raw = when (data) {
                is String -> data
                is ByteArray -> String(data, Charsets.UTF_8)
                else -> data.toString()
            }
            try {
                val json = JSONObject(raw)
                val type = json.optString("type")
                val eventId = json.optString("eventId")
                val publisher = json.optString("senderUid", event.publisherId.orEmpty())
                Log.d(TAG, "onMessageEvent type=$type eventId=$eventId publisher=$publisher channel=${event.channelName}")
                val signal = SignalEvent(type, json, publisher, eventId)
                _events.tryEmit(signal)
                _incomingEvents.value = signal
            } catch (e: Exception) {
                Log.w(TAG, "Malformed signaling message: $raw", e)
            }
        }

        override fun onLinkStateEvent(event: LinkStateEvent) {
            val state = event.currentState?.toString() ?: "UNKNOWN"
            val reason = event.reason ?: "UNKNOWN"
            Log.d(TAG, "onLinkStateEvent state=$state reason=$reason")
            _isConnected.value = state.contains("CONNECTED", true) && !state.contains("DISCONNECTED", true)
            if (state.contains("FAILED", true) || state.contains("DISCONNECTED", true)) {
                _statusMessage.value = "Live khabar nahi jud rahi ($reason)"
            } else if (state.contains("CONNECTED", true)) {
                _statusMessage.value = null
            }
        }
    }

    /** Connects with the given UID (numeric user UID string) and subscribes to room channel. */
    fun connect(context: Context, scope: CoroutineScope, userId: String, roomId: String) {
        if (userId.isBlank() || roomId.isBlank()) return
        val channelName = "room_$roomId"
        val existing = rtmClient
        if (existing != null && loggedInUserId == userId && subscribedChannel == channelName && _isConnected.value) {
            return
        }
        activeScope = scope
        if (existing != null && (loggedInUserId != userId || subscribedChannel != channelName)) {
            disconnect()
        }
        scope.launch(Dispatchers.IO) {
            val token = fetchRtmToken(userId)
            if (token.isNullOrBlank()) {
                _isConnected.value = false
                _statusMessage.value = "Live khabar nahi jud rahi (token nahi mila)"
                Log.e(TAG, "RTM token fetch failed for userId=$userId")
                return@launch
            }
            val config = try {
                RtmConfig.Builder(APP_ID, userId)
                    .eventListener(eventListener)
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "RtmConfig build failed", e)
                _statusMessage.value = "Live khabar nahi jud rahi (SDK init fail)"
                return@launch
            }
            val rtm = try {
                RtmClient.create(config)
            } catch (e: Exception) {
                Log.e(TAG, "RtmClient.create failed", e)
                _statusMessage.value = "Live khabar nahi jud rahi (SDK init fail)"
                return@launch
            }
            rtmClient = rtm
            loggedInUserId = userId
            rtm.login(token, object : ResultCallback<Void?> {
                override fun onSuccess(responseInfo: Void?) {
                    Log.d(TAG, "RTM login success userId=$userId")
                    val options = SubscribeOptions().apply { withMessage = true }
                    rtm.subscribe(channelName, options, object : ResultCallback<Void?> {
                        override fun onSuccess(responseInfo: Void?) {
                            subscribedChannel = channelName
                            _connectedChannel.value = channelName
                            _isConnected.value = true
                            _statusMessage.value = null
                            Log.d(TAG, "RTM subscribed channel=$channelName")
                        }
                        override fun onFailure(errorInfo: ErrorInfo) {
                            _connectedChannel.value = ""
                            _isConnected.value = false
                            _statusMessage.value = "Live khabar nahi jud rahi (channel fail)"
                            Log.e(TAG, "RTM subscribe failed: $errorInfo")
                        }
                    })
                }
                override fun onFailure(errorInfo: ErrorInfo) {
                    _isConnected.value = false
                    _statusMessage.value = "Live khabar nahi jud rahi (login fail)"
                    Log.e(TAG, "RTM login failed: $errorInfo")
                }
            })
        }
    }

    fun publish(
        type: String,
        payload: JSONObject,
        roomId: String,
        eventIdOverride: String? = null,
        onResult: ((Boolean) -> Unit)? = null
    ): Boolean {
        val rtm = rtmClient ?: run {
            Log.w(TAG, "publish skipped: client null (type=$type)")
            onResult?.invoke(false)
            return false
        }
        if (!_isConnected.value || subscribedChannel != "room_$roomId") {
            Log.w(TAG, "publish skipped: not connected to room_$roomId (type=$type, state=${_isConnected.value})")
            onResult?.invoke(false)
            return false
        }
        val finalEventId = eventIdOverride?.takeIf { it.isNotBlank() }
            ?: "${System.currentTimeMillis()}_${(Math.random() * 1_000_000).toInt()}"
        val message = JSONObject().apply {
            put("type", type)
            put("eventId", finalEventId)
            put("senderUid", loggedInUserId)
            for (key in payload.keys()) put(key, payload.get(key))
        }.toString()
        val options = PublishOptions().apply { customType = "" }
        rtm.publish(subscribedChannel, message, options, object : ResultCallback<Void?> {
            override fun onSuccess(responseInfo: Void?) {
                Log.d(TAG, "publish ok type=$type eventId=$finalEventId")
                onResult?.invoke(true)
            }
            override fun onFailure(errorInfo: ErrorInfo) {
                Log.e(TAG, "publish failed type=$type: $errorInfo")
                if (type == "gift") {
                    _statusMessage.value = "Live khabar nahi jud rahi (${errorInfo.errorReason})"
                }
                onResult?.invoke(false)
            }
        })
        return true
    }

    suspend fun awaitReadyForRoom(roomId: String, timeoutMs: Long = 6_000L): Boolean {
        val target = "room_$roomId"
        if (_isConnected.value && _connectedChannel.value == target) return true
        return withTimeoutOrNull(timeoutMs) {
            combine(_isConnected, _connectedChannel) { connected, channel ->
                connected && channel == target
            }.first { it }
        } ?: false
    }

    /**
     * Publishes one final signaling message (if connected) and then disconnects after a brief flush
     * delay so exit signals (e.g. clearing music_state) reach remote listeners before logout.
     */
    fun publishAndDisconnect(
        type: String,
        payload: JSONObject,
        roomId: String,
        fallbackDelayMs: Long = 350L
    ) {
        val rtm = rtmClient
        if (rtm == null || !_isConnected.value || subscribedChannel != "room_$roomId") {
            disconnect()
            return
        }
        val disconnected = java.util.concurrent.atomic.AtomicBoolean(false)
        val finishDisconnect = {
            if (disconnected.compareAndSet(false, true)) {
                disconnect()
            }
        }
        publish(type = type, payload = payload, roomId = roomId) {
            finishDisconnect()
        }
        rtmCleanupScope.launch {
            kotlinx.coroutines.delay(fallbackDelayMs)
            finishDisconnect()
        }
    }

    fun disconnect() {
        val rtm = rtmClient
        rtmClient = null
        loggedInUserId = ""
        subscribedChannel = ""
        _connectedChannel.value = ""
        _isConnected.value = false
        if (rtm == null) return
        rtmCleanupScope.launch {
            try {
                rtm.logout(object : ResultCallback<Void?> {
                    override fun onSuccess(responseInfo: Void?) = Unit
                    override fun onFailure(errorInfo: ErrorInfo) {
                        Log.w(TAG, "RTM logout error: $errorInfo")
                    }
                })
                rtm.release()
            } catch (e: Exception) {
                Log.w(TAG, "RTM release error", e)
            }
        }
    }

    private suspend fun fetchRtmToken(userId: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$TOKEN_URL?userId=$userId")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Log.e(TAG, "RTM token HTTP ${resp.code}: $body")
                    return@withContext null
                }
                val token = JSONObject(body).optString("token").orEmpty()
                if (token.isBlank()) Log.e(TAG, "RTM token empty in response")
                token
            }
        } catch (e: Exception) {
            Log.e(TAG, "RTM token fetch error", e)
            null
        }
    }
}
