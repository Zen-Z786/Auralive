package com.auralive.app.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Fetches Agora RTC AccessToken2 from the Cloudflare Worker.
 * The Agora Primary Certificate is stored only as a worker secret (AGORA_APP_CERTIFICATE),
 * never inside the Android app.
 */
object AgoraTokenProvider {
    private const val TAG = "AgoraTokenProvider"
    const val APP_ID: String = "4288d3bebadb4e94b4eef3b3fe609d88"
    private const val TOKEN_ENDPOINT = "https://auralive-upload.dangerking0d.workers.dev/agora-token"
    private const val DEFAULT_TTL_SECONDS = 86400L
    private const val REFRESH_MARGIN_SECONDS = 300L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val tokenCache = ConcurrentHashMap<String, CachedToken>()

    private data class CachedToken(val token: String, val expireAtSeconds: Long)

    fun invalidate(channelName: String, uid: Int) {
        tokenCache.remove("${channelName.trim()}|$uid")
    }

    suspend fun fetchTokenForChannel(
        channelName: String,
        uid: Int,
        forceRefresh: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        val cleanChannel = channelName.trim()
        if (cleanChannel.isBlank()) return@withContext null

        val cacheKey = "$cleanChannel|$uid"
        val nowSeconds = System.currentTimeMillis() / 1000L
        if (!forceRefresh) {
            val cached = tokenCache[cacheKey]
            if (cached != null && cached.expireAtSeconds - nowSeconds > REFRESH_MARGIN_SECONDS) {
                return@withContext cached.token
            }
        }

        val endpoint = "$TOKEN_ENDPOINT?channel=${Uri.encode(cleanChannel)}&uid=$uid&ttl=$DEFAULT_TTL_SECONDS"
        val request = Request.Builder().url(endpoint).get().build()
        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "Agora token endpoint returned ${response.code}: $rawBody")
                    return@withContext null
                }
                val json = JSONObject(rawBody)
                val token = json.optString("token").orEmpty()
                if (token.isBlank()) {
                    Log.w(TAG, "Agora token endpoint returned an empty token")
                    return@withContext null
                }
                val expireAt = json.optLong("expireAt", nowSeconds + DEFAULT_TTL_SECONDS)
                tokenCache[cacheKey] = CachedToken(token, expireAt)
                token
            }
        }.onFailure { error ->
            Log.w(TAG, "Agora token fetch failed", error)
        }.getOrNull()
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
    val audioMixingCompletedToken: StateFlow<Long>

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

    /** Publishes a local music file into the Agora channel (everyone hears it). */
    fun startAudioMixing(filePath: String, loop: Boolean = false): Boolean
    fun pauseAudioMixing()
    fun resumeAudioMixing()
    fun stopAudioMixing()
    fun setAudioMixingVolume(volumePercent: Int)
    fun getAudioMixingDurationMs(): Int
    fun getAudioMixingCurrentPositionMs(): Int
    fun seekAudioMixing(positionMs: Int): Boolean
    fun setRemoteUserAudioVolume(agoraUid: Int, volumePercent: Int)
    fun setVoicePlaybackVolume(volumePercent: Int)

    fun updateParticipantUidMap(
        uidToParticipantId: Map<Int, String>,
        micOnByParticipantId: Map<String, Boolean> = emptyMap()
    )
    fun muteRemoteUser(agoraUid: Int, muted: Boolean)
    fun prewarm() = Unit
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

    private val _audioMixingCompletedToken = MutableStateFlow(0L)
    override val audioMixingCompletedToken: StateFlow<Long> = _audioMixingCompletedToken.asStateFlow()

    private val joinScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val rtcLifecycleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var joinGeneration = 0
    private var activeChannelName = ""
    private var activeUid = 0
    private var tokenRetryCount = 0

    @Volatile
    private var isDestroyed = false

    @Volatile
    private var appliedSpeakerphone: Boolean? = null

    @Volatile
    private var pendingMixingPlayoutVolume: Int = 45

    @Volatile
    private var consecutiveMixingFailures: Int = 0

    private var rtcEngine: RtcEngine? = null
    private var localParticipantId: String = "me"
    private var localNumericUid: Int = 0
    private var isBroadcaster: Boolean = false
    private var isInChannel: Boolean = false

    @Volatile
    private var uidMap: Map<Int, String> = emptyMap()

    @Volatile
    private var micOnByParticipant: Map<String, Boolean> = emptyMap()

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
                        info.volume > 15 &&
                        info.vad != 0
                    if (isLocalSpeaking) {
                        levels[localParticipantId] = (info.volume / 255f).coerceIn(0.20f, 1.0f)
                    }
                } else {
                    // Only drive the wave for a mapped seat whose mic is actually ON and whose
                    // Agora VAD reports real speech. Never fall back to raw numeric uid.
                    val mappedId = currentMap[info.uid] ?: continue
                    val seatMicOn = micOnByParticipant[mappedId] ?: false
                    if (seatMicOn && info.volume > 18 && info.vad != 0) {
                        levels[mappedId] = (info.volume / 255f).coerceIn(0.20f, 1.0f)
                    }
                }
            }

            _speakerLevels.value = levels
            _activeSpeakers.value = levels.keys
        }

        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
            tokenRetryCount = 0
            _isChannelJoined.value = true
            _lastVoiceError.value = null
            val desiredSpeaker = _isSpeakerOn.value
            if (appliedSpeakerphone != desiredSpeaker) {
                runCatching {
                    rtcEngine?.setEnableSpeakerphone(desiredSpeaker)
                    appliedSpeakerphone = desiredSpeaker
                }
            }
        }

        override fun onError(err: Int) {
            _lastVoiceError.value = when (err) {
                109, 110, 119 -> {
                    retryJoinWithFreshToken()
                    "Agora token required or expired (Error $err)"
                }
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

        override fun onAudioMixingStateChanged(state: Int, reason: Int) {
            if (state == Constants.AUDIO_MIXING_STATE_PLAYING) {
                consecutiveMixingFailures = 0
                runCatching {
                    rtcEngine?.adjustAudioMixingPlayoutVolume(pendingMixingPlayoutVolume)
                }
            }
            if (state == Constants.AUDIO_MIXING_STATE_STOPPED &&
                reason != Constants.AUDIO_MIXING_REASON_STOPPED_BY_USER
            ) {
                consecutiveMixingFailures = 0
                _audioMixingCompletedToken.value = System.nanoTime()
            } else if (state == Constants.AUDIO_MIXING_STATE_FAILED) {
                consecutiveMixingFailures += 1
                if (consecutiveMixingFailures <= 3) {
                    _audioMixingCompletedToken.value = System.nanoTime()
                }
            }
        }
    }

    override fun prewarm() {
        if (isDestroyed || rtcEngine != null) return
        rtcLifecycleScope.launch {
            if (!isDestroyed) ensureEngine()
        }
    }

    private fun ensureEngine(): RtcEngine? = synchronized(this) {
        if (isDestroyed) return null
        rtcEngine?.let { return it }
        return try {
            // Clean any legacy unbounded Agora rotating logs previously written into filesDir
            runCatching {
                appContext.filesDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.startsWith("agorasdk") && file.name.endsWith(".log")) {
                        file.delete()
                    }
                }
            }
            val logDir = File(appContext.cacheDir, "agora_logs").apply { mkdirs() }
            val logConfig = RtcEngineConfig.LogConfig().apply {
                filePath = File(logDir, "agorasdk.log").absolutePath
                fileSizeInKB = 512
                level = Constants.LogLevel.getValue(Constants.LogLevel.LOG_LEVEL_WARN)
            }
            val config = RtcEngineConfig().apply {
                mContext = appContext
                mAppId = AgoraTokenProvider.APP_ID
                mEventHandler = rtcEventHandler
                mLogConfig = logConfig
            }
            RtcEngine.create(config).apply {
                enableAudio()
                disableVideo()
                setChannelProfile(Constants.CHANNEL_PROFILE_LIVE_BROADCASTING)
                // Use music profile + GAME_STREAMING scenario so Android stays on the media
                // audio route and Agora 3A/AGC does not duck or pump music volume up & down.
                setAudioProfile(
                    Constants.AUDIO_PROFILE_MUSIC_HIGH_QUALITY,
                    Constants.AUDIO_SCENARIO_GAME_STREAMING
                )
                setAudioScenario(Constants.AUDIO_SCENARIO_GAME_STREAMING)
                setDefaultAudioRoutetoSpeakerphone(true)
                runCatching { setParameters("{\"che.audio.keep.audiosession\":true}") }
                enableAudioVolumeIndication(200, 3, true)
                appliedSpeakerphone = null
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
        val cleanChannel = channelName.trim()
        if (cleanChannel.isBlank()) return

        joinGeneration += 1
        joinScope.coroutineContext.cancelChildren()
        if (isInChannel) {
            runCatching { engine.leaveChannel() }
        }

        this.localParticipantId = localParticipantId
        this.localNumericUid = localUid
        this.isBroadcaster = initialBroadcaster
        activeChannelName = cleanChannel
        activeUid = localUid
        tokenRetryCount = 0
        isInChannel = true
        _isChannelJoined.value = false
        _lastVoiceError.value = null
        _isLocalMicOn.value = initialBroadcaster && initialMicOn
        _isSpeakerOn.value = true
        _speakerLevels.value = emptyMap()
        _activeSpeakers.value = emptySet()

        val role = if (initialBroadcaster) {
            Constants.CLIENT_ROLE_BROADCASTER
        } else {
            Constants.CLIENT_ROLE_AUDIENCE
        }
        joinWithToken(
            engine = engine,
            generation = joinGeneration,
            channelName = cleanChannel,
            uid = localUid,
            role = role,
            publishMic = initialBroadcaster && initialMicOn,
            forceRefresh = false
        )
    }

    private fun joinWithToken(
        engine: RtcEngine,
        generation: Int,
        channelName: String,
        uid: Int,
        role: Int,
        publishMic: Boolean,
        forceRefresh: Boolean
    ) {
        joinScope.launch {
            val token = AgoraTokenProvider.fetchTokenForChannel(
                channelName = channelName,
                uid = uid,
                forceRefresh = forceRefresh
            )
            if (generation != joinGeneration || !isInChannel) return@launch
            runCatching {
                engine.disableVideo()
                engine.setClientRole(role)
                engine.muteLocalAudioStream(!publishMic)
                engine.muteAllRemoteAudioStreams(false)

                val options = ChannelMediaOptions().apply {
                    channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
                    clientRoleType = role
                    publishMicrophoneTrack = publishMic
                    autoSubscribeAudio = true
                    autoSubscribeVideo = false
                }
                engine.joinChannel(token, channelName, uid, options)
            }
        }
    }

    private fun retryJoinWithFreshToken() {
        val engine = rtcEngine ?: return
        if (!isInChannel || activeChannelName.isBlank() || tokenRetryCount >= 1) return
        tokenRetryCount += 1
        AgoraTokenProvider.invalidate(activeChannelName, activeUid)
        joinGeneration += 1
        joinWithToken(
            engine = engine,
            generation = joinGeneration,
            channelName = activeChannelName,
            uid = activeUid,
            role = if (isBroadcaster) Constants.CLIENT_ROLE_BROADCASTER else Constants.CLIENT_ROLE_AUDIENCE,
            publishMic = isBroadcaster && _isLocalMicOn.value,
            forceRefresh = true
        )
    }

    override fun leaveChannel() {
        joinGeneration += 1
        joinScope.coroutineContext.cancelChildren()
        val engine = rtcEngine
        isInChannel = false
        isBroadcaster = false
        activeChannelName = ""
        activeUid = 0
        tokenRetryCount = 0
        appliedSpeakerphone = null
        uidMap = emptyMap()
        _isChannelJoined.value = false
        _lastVoiceError.value = null
        _isLocalMicOn.value = false
        _isSpeakerOn.value = true
        _speakerLevels.value = emptyMap()
        _activeSpeakers.value = emptySet()
        if (engine != null) {
            rtcLifecycleScope.launch {
                runCatching { engine.leaveChannel() }
            }
        }
    }

    override fun setBroadcasterRole(enabled: Boolean) {
        isBroadcaster = enabled
        if (!enabled) {
            _isLocalMicOn.value = false
            if (_speakerLevels.value.containsKey(localParticipantId)) {
                val updated = _speakerLevels.value - localParticipantId
                _speakerLevels.value = updated
                _activeSpeakers.value = updated.keys
            }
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
            if (_speakerLevels.value.containsKey(localParticipantId)) {
                val updated = _speakerLevels.value - localParticipantId
                _speakerLevels.value = updated
                _activeSpeakers.value = updated.keys
            }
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
            if (enabled && appliedSpeakerphone != true) {
                engine.setEnableSpeakerphone(true)
                appliedSpeakerphone = true
            }
        }
    }

    override fun startAudioMixing(filePath: String, loop: Boolean): Boolean {
        val engine = rtcEngine ?: return false
        if (filePath.isBlank()) return false
        return runCatching {
            engine.stopAudioMixing()
            // loopback=false publishes the mix to all channel users; cycle -1 = loop, 1 = once.
            val started = engine.startAudioMixing(filePath, false, if (loop) -1 else 1, 0) == 0
            if (started) {
                engine.adjustAudioMixingPlayoutVolume(pendingMixingPlayoutVolume)
                // Keep published music balanced and steady so voices stay clear without pumping.
                engine.adjustAudioMixingPublishVolume(55)
            }
            started
        }.getOrDefault(false)
    }

    override fun pauseAudioMixing() {
        runCatching { rtcEngine?.pauseAudioMixing() }
    }

    override fun resumeAudioMixing() {
        runCatching { rtcEngine?.resumeAudioMixing() }
    }

    override fun stopAudioMixing() {
        runCatching { rtcEngine?.stopAudioMixing() }
    }

    override fun setAudioMixingVolume(volumePercent: Int) {
        val volume = volumePercent.coerceIn(0, 100)
        pendingMixingPlayoutVolume = volume
        runCatching {
            // Playout only: local slider adjusts my own phone without changing anyone else's volume.
            rtcEngine?.adjustAudioMixingPlayoutVolume(volume)
        }
    }

    override fun getAudioMixingDurationMs(): Int {
        return runCatching {
            rtcEngine?.getAudioMixingDuration()?.takeIf { it > 0 } ?: 0
        }.getOrDefault(0)
    }

    override fun getAudioMixingCurrentPositionMs(): Int {
        return runCatching {
            rtcEngine?.getAudioMixingCurrentPosition()?.takeIf { it >= 0 } ?: 0
        }.getOrDefault(0)
    }

    override fun seekAudioMixing(positionMs: Int): Boolean {
        return runCatching {
            rtcEngine?.setAudioMixingPosition(positionMs.coerceAtLeast(0)) == 0
        }.getOrDefault(false)
    }

    override fun setRemoteUserAudioVolume(agoraUid: Int, volumePercent: Int) {
        if (agoraUid <= 0) return
        val volume = volumePercent.coerceIn(0, 100)
        runCatching {
            rtcEngine?.adjustUserPlaybackSignalVolume(agoraUid, volume)
        }
    }

    override fun setVoicePlaybackVolume(volumePercent: Int) {
        val volume = volumePercent.coerceIn(0, 400)
        runCatching { rtcEngine?.adjustPlaybackSignalVolume(volume) }
    }

    override fun updateParticipantUidMap(
        uidToParticipantId: Map<Int, String>,
        micOnByParticipantId: Map<String, Boolean>
    ) {
        uidMap = uidToParticipantId
        micOnByParticipant = micOnByParticipantId
    }

    override fun muteRemoteUser(agoraUid: Int, muted: Boolean) {
        if (agoraUid <= 0) return
        runCatching {
            rtcEngine?.muteRemoteAudioStream(agoraUid, muted)
        }
    }

    override fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        joinGeneration += 1
        joinScope.coroutineContext.cancelChildren()
        val engine = rtcEngine
        rtcEngine = null
        appliedSpeakerphone = null
        isInChannel = false
        isBroadcaster = false
        activeChannelName = ""
        activeUid = 0
        uidMap = emptyMap()
        _isChannelJoined.value = false
        _isLocalMicOn.value = false
        _speakerLevels.value = emptyMap()
        _activeSpeakers.value = emptySet()
        rtcLifecycleScope.launch {
            runCatching { engine?.leaveChannel() }
            runCatching { RtcEngine.destroy() }
        }
    }
}
