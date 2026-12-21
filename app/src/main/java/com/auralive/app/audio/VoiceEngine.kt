package com.auralive.app.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Abstraction for live voice transport.
 * Currently backed by [DummyVoiceEngine]; can be swapped with Agora RTC / WebRTC
 * without changing RoomScreen or RoomController UI logic.
 */
interface VoiceEngine {
    val isLocalMicOn: StateFlow<Boolean>
    val isSpeakerOn: StateFlow<Boolean>
    val activeSpeakers: StateFlow<Set<String>>
    val speakerLevels: StateFlow<Map<String, Float>>

    fun joinChannel(roomId: String, localUserId: String, initialMicOn: Boolean = false)
    fun leaveChannel()
    fun setMicEnabled(enabled: Boolean)
    fun setSpeakerEnabled(enabled: Boolean)
    fun updateCandidateSpeakers(speakerIds: Set<String>)
    fun muteRemoteUser(userId: String, muted: Boolean)
}

class DummyVoiceEngine(
    private val scope: CoroutineScope
) : VoiceEngine {

    private val _isLocalMicOn = MutableStateFlow(false)
    override val isLocalMicOn: StateFlow<Boolean> = _isLocalMicOn.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    override val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _activeSpeakers = MutableStateFlow<Set<String>>(emptySet())
    override val activeSpeakers: StateFlow<Set<String>> = _activeSpeakers.asStateFlow()

    private val _speakerLevels = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val speakerLevels: StateFlow<Map<String, Float>> = _speakerLevels.asStateFlow()

    private var localUserId: String = "me"
    private var candidateSpeakers: Set<String> = emptySet()
    private val mutedRemoteUsers = mutableSetOf<String>()
    private var pulseJob: Job? = null

    override fun joinChannel(roomId: String, localUserId: String, initialMicOn: Boolean) {
        this.localUserId = localUserId
        _isLocalMicOn.value = initialMicOn
        _isSpeakerOn.value = true
        mutedRemoteUsers.clear()
        startSimulation()
    }

    override fun leaveChannel() {
        pulseJob?.cancel()
        pulseJob = null
        candidateSpeakers = emptySet()
        mutedRemoteUsers.clear()
        _isLocalMicOn.value = false
        _activeSpeakers.value = emptySet()
        _speakerLevels.value = emptyMap()
    }

    override fun setMicEnabled(enabled: Boolean) {
        _isLocalMicOn.value = enabled
        refreshActiveSpeakers(tick = 0)
    }

    override fun setSpeakerEnabled(enabled: Boolean) {
        _isSpeakerOn.value = enabled
    }

    override fun updateCandidateSpeakers(speakerIds: Set<String>) {
        candidateSpeakers = speakerIds
        refreshActiveSpeakers(tick = 0)
    }

    override fun muteRemoteUser(userId: String, muted: Boolean) {
        if (muted) mutedRemoteUsers.add(userId) else mutedRemoteUsers.remove(userId)
        refreshActiveSpeakers(tick = 0)
    }

    private fun startSimulation() {
        pulseJob?.cancel()
        pulseJob = scope.launch {
            var tick = 0
            while (true) {
                refreshActiveSpeakers(tick)
                tick++
                delay(240)
            }
        }
    }

    private fun refreshActiveSpeakers(tick: Int) {
        val levels = mutableMapOf<String, Float>()
        if (_isLocalMicOn.value && candidateSpeakers.contains(localUserId)) {
            val wave = 0.58f + 0.36f * kotlin.math.sin(tick * 0.65).toFloat()
            levels[localUserId] = wave.coerceIn(0.25f, 1.0f)
        }
        val remotes = candidateSpeakers
            .filter { it != localUserId && !mutedRemoteUsers.contains(it) }
            .sorted()
        remotes.forEachIndexed { idx, id ->
            val phaseOffset = (id.hashCode() and 0xFF) * 0.11 + idx * 1.7
            val speed = 0.55 + (idx % 3) * 0.18
            val raw = 0.56f + 0.40f * kotlin.math.sin(tick * speed + phaseOffset).toFloat()
            levels[id] = raw.coerceIn(0.22f, 1.0f)
        }
        _speakerLevels.value = levels
        _activeSpeakers.value = levels.keys
    }
}
