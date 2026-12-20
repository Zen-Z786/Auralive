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
                delay(900)
            }
        }
    }

    private fun refreshActiveSpeakers(tick: Int) {
        val active = mutableSetOf<String>()
        if (_isLocalMicOn.value && candidateSpeakers.contains(localUserId)) {
            active.add(localUserId)
        }
        val remotes = candidateSpeakers.filter { it != localUserId && !mutedRemoteUsers.contains(it) }
        remotes.forEachIndexed { idx, id ->
            if ((tick + idx) % 2 == 0) {
                active.add(id)
            }
        }
        _activeSpeakers.value = active
    }
}
