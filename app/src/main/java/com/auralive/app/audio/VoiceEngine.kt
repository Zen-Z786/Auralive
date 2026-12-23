package com.auralive.app.audio

import android.content.Context
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Provides Agora App ID and token retrieval hook.
 * Never store Agora App Certificate inside the client app.
 * Replace [fetchTokenForChannel] with a backend API request when deploying token auth.
 */
object AgoraTokenProvider {
    const val APP_ID: String = "4288d3bebadb4e94b4eef3b3fe609d88"

    fun fetchTokenForChannel(channelName: String, uid: Int): String? {
        // Hook for future backend RTC token server response.
        // Returns null when using App ID without token certificate enforcement.
        return null
    }
}

/**
 * Live audio-only voice transport interface used by RoomController.
 */
interface VoiceEngine {
    val isLocalMicOn: StateFlow<Boolean>
    val isSpeakerOn: StateFlow<Boolean>
    val activeSpeakers: StateFlow<Set<String>>
    val speakerLevels: StateFlow<Map<String, Float>>
    val isChannelJoined: StateFlow<Boolean>
    val lastVoiceError: StateFlow<String?>

    fun joinChannel(
        channelName: String,
        localUid: Int,
        localParticipantId: String,
        initialBroadcaster: Boolean = false,
        initialMicOn: Boolean = false
    )

    fun leaveChannel()
    fun setBroadcasterRole(enabled: Boolean)
    fun setMicEnabled(enabled: Boolean)
    fun setSpeakerEnabled(enabled: Boolean)
    fun updateParticipantUidMap(uidToParticipantId: Map<Int, String>)
    fun muteRemoteUser(agoraUid: Int, muted: Boolean)
    fun destroy()
}

/**
 * Real Agora RTC Audio-Only implementation (video disabled permanently).
 */
class AgoraVoiceEngine(
    context: Context
) : VoiceEngine {

    private val appContext = context.applicationContext

    private val _isLocalMicOn = MutableStateFlow(false)
    override val isLocalMicOn: StateFlow<Boolean> = _isLocalMicOn.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    override val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _activeSpeakers = MutableStateFlow<Set<String>>(emptySet())
    override val activeSpeakers: StateFlow<Set<String>> = _activeSpeakers.asStateFlow()

    private val _speakerLevels = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val speakerLevels: StateFlow<Map<String, Float>> = _speakerLevels.asStateFlow()

    private val _isChannelJoined = MutableStateFlow(false)
    override val isChannelJoined: StateFlow<Boolean> = _isChannelJoined.asStateFlow()

    private val _lastVoiceError = MutableStateFlow<String?>(null)
    override val lastVoiceError: StateFlow<String?> = _lastVoiceError.asStateFlow()

    private var rtcEngine: RtcEngine? = null
    private var localParticipantId: String = "me"
    private var localNumericUid: Int = 0
    private var isBroadcaster: Boolean = false
    private var isInChannel: Boolean = false

    @Volatile
    private var uidMap: Map<Int, String> = emptyMap()

    private val rtcEventHandler = object : IRtcEngineEventHandler() {
        override fun onAudioVolumeIndication(
            speakers: Array<out AudioVolumeInfo>?,
            totalVolume: Int
        ) {
            if (speakers == null) return
            val levels = mutableMapOf<String, Float>()
            val currentMap = uidMap

            for (info in speakers) {
                if (info.uid == 0 || (localNumericUid > 0 && info.uid == localNumericUid)) {
                    val isLocalSpeaking = isBroadcaster &&
                        _isLocalMicOn.value &&
                        info.volume > 10 &&
                        info.vad != 0
                    if (isLocalSpeaking) {
                        levels[localParticipantId] = (info.volume / 255f).coerceIn(0.20f, 1.0f)
                    }
                } else if (info.volume > 8) {
                    val mappedId = currentMap[info.uid] ?: info.uid.toString()
                    levels[mappedId] = (info.volume / 255f).coerceIn(0.20f, 1.0f)
                }
            }

            _speakerLevels.value = levels
            _activeSpeakers.value = levels.keys
        }

        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
            _isChannelJoined.value = true
            _lastVoiceError.value = null
            runCatching {
                rtcEngine?.setEnableSpeakerphone(_isSpeakerOn.value)
            }
        }

        override fun onError(err: Int) {
            _lastVoiceError.value = when (err) {
                109, 110, 119 -> "Agora token required or expired (Error $err)"
                101 -> "Invalid Agora App ID (Error 101)"
                17 -> null // Ignore benign duplicate join check
                else -> "Agora voice error ($err)"
            }
        }

        override fun onUserOffline(uid: Int, reason: Int) {
            val mappedId = uidMap[uid] ?: uid.toString()
            if (_speakerLevels.value.containsKey(mappedId)) {
                val updated = _speakerLevels.value - mappedId
                _speakerLevels.value = updated
                _activeSpeakers.value = updated.keys
            }
        }
    }

    private fun ensureEngine(): RtcEngine? {
        rtcEngine?.let { return it }
        return try {
            val config = RtcEngineConfig().apply {
                mContext = appContext
                mAppId = AgoraTokenProvider.APP_ID
                mEventHandler = rtcEventHandler
            }
            RtcEngine.create(config).apply {
                enableAudio()
                disableVideo()
                setChannelProfile(Constants.CHANNEL_PROFILE_LIVE_BROADCASTING)
                setAudioProfile(Constants.AUDIO_PROFILE_DEFAULT, Constants.AUDIO_SCENARIO_CHATROOM)
                setDefaultAudioRoutetoSpeakerphone(true)
                enableAudioVolumeIndication(200, 3, true)
                rtcEngine = this
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun joinChannel(
        channelName: String,
        localUid: Int,
        localParticipantId: String,
        initialBroadcaster: Boolean,
        initialMicOn: Boolean
    ) {
        val engine = ensureEngine() ?: return
        if (isInChannel) {
            runCatching { engine.leaveChannel() }
        }

        this.localParticipantId = localParticipantId
        this.localNumericUid = localUid
        this.isBroadcaster = initialBroadcaster
        _isLocalMicOn.value = initialBroadcaster && initialMicOn
        _isSpeakerOn.value = true
        _speakerLevels.value = emptyMap()
        _activeSpeakers.value = emptySet()

        val cleanChannel = channelName.trim()
        if (cleanChannel.isBlank()) return
        val token = AgoraTokenProvider.fetchTokenForChannel(cleanChannel, localUid)
        val role = if (initialBroadcaster) {
            Constants.CLIENT_ROLE_BROADCASTER
        } else {
            Constants.CLIENT_ROLE_AUDIENCE
        }

        runCatching {
            engine.disableVideo()
            engine.setClientRole(role)
            engine.muteLocalAudioStream(!(initialBroadcaster && initialMicOn))
            engine.muteAllRemoteAudioStreams(false)
            engine.setEnableSpeakerphone(true)

            val options = ChannelMediaOptions().apply {
                channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
                clientRoleType = role
                publishMicrophoneTrack = initialBroadcaster && initialMicOn
                autoSubscribeAudio = true
                autoSubscribeVideo = false
            }
            engine.joinChannel(token, cleanChannel, localUid, options)
            isInChannel = true
        }
    }

    override fun leaveChannel() {
        runCatching { rtcEngine?.leaveChannel() }
        isInChannel = false
        isBroadcaster = false
        uidMap = emptyMap()
        _isChannelJoined.value = false
        _lastVoiceError.value = null
        _isLocalMicOn.value = false
        _isSpeakerOn.value = true
        _speakerLevels.value = emptyMap()
        _activeSpeakers.value = emptySet()
    }

    override fun setBroadcasterRole(enabled: Boolean) {
        isBroadcaster = enabled
        if (!enabled) {
            _isLocalMicOn.value = false
            val updated = _speakerLevels.value - localParticipantId
            _speakerLevels.value = updated
            _activeSpeakers.value = updated.keys
        }
        val engine = rtcEngine ?: return
        val role = if (enabled) {
            Constants.CLIENT_ROLE_BROADCASTER
        } else {
            Constants.CLIENT_ROLE_AUDIENCE
        }
        val publishMic = enabled && _isLocalMicOn.value
        runCatching {
            engine.setClientRole(role)
            engine.muteLocalAudioStream(!publishMic)
            val options = ChannelMediaOptions().apply {
                channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
                clientRoleType = role
                publishMicrophoneTrack = publishMic
                autoSubscribeAudio = true
                autoSubscribeVideo = false
            }
            engine.updateChannelMediaOptions(options)
        }
    }

    override fun setMicEnabled(enabled: Boolean) {
        val effectiveEnabled = enabled && isBroadcaster
        _isLocalMicOn.value = effectiveEnabled
        if (!effectiveEnabled) {
            val updated = _speakerLevels.value - localParticipantId
            _speakerLevels.value = updated
            _activeSpeakers.value = updated.keys
        }
        val engine = rtcEngine ?: return
        runCatching {
            engine.enableLocalAudio(effectiveEnabled)
            engine.muteLocalAudioStream(!effectiveEnabled)
            val options = ChannelMediaOptions().apply {
                publishMicrophoneTrack = effectiveEnabled
            }
            engine.updateChannelMediaOptions(options)
        }
    }

    override fun setSpeakerEnabled(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        val engine = rtcEngine ?: return
        runCatching {
            engine.muteAllRemoteAudioStreams(!enabled)
            if (enabled) {
                engine.setEnableSpeakerphone(true)
            }
        }
    }

    override fun updateParticipantUidMap(uidToParticipantId: Map<Int, String>) {
        uidMap = uidToParticipantId
    }

    override fun muteRemoteUser(agoraUid: Int, muted: Boolean) {
        if (agoraUid <= 0) return
        runCatching {
            rtcEngine?.muteRemoteAudioStream(agoraUid, muted)
        }
    }

    override fun destroy() {
        leaveChannel()
        runCatching { RtcEngine.destroy() }
        rtcEngine = null
    }
}
