package com.auralive.app.room

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface FloatingCommand {
    data object OpenRoom : FloatingCommand
    data object CloseRoom : FloatingCommand
}

data class FloatingRoomSnapshot(
    val roomId: String,
    val roomName: String,
    val hostName: String,
    val avatarIndex: Int,
    val hostAvatarUrl: String = "",
    val roomPhotoPath: String? = null,
    val roomGradientIndex: Int = 0,
    val roomEmoji: String = "🎵"
)

object FloatingRoomBridge {
    private val _snapshot = MutableStateFlow<FloatingRoomSnapshot?>(null)
    val snapshot: StateFlow<FloatingRoomSnapshot?> = _snapshot.asStateFlow()

    private val _commands = MutableSharedFlow<FloatingCommand>(extraBufferCapacity = 4)
    val commands: SharedFlow<FloatingCommand> = _commands.asSharedFlow()

    private val _pendingOpenFromIntent = MutableStateFlow(false)
    val pendingOpenFromIntent: StateFlow<Boolean> = _pendingOpenFromIntent.asStateFlow()

    fun updateSnapshot(snapshot: FloatingRoomSnapshot?) {
        _snapshot.value = snapshot
    }

    fun requestOpenRoom() {
        _pendingOpenFromIntent.value = true
        _commands.tryEmit(FloatingCommand.OpenRoom)
    }

    fun consumePendingOpen() {
        _pendingOpenFromIntent.value = false
    }

    fun requestCloseRoom() {
        _pendingOpenFromIntent.value = false
        _snapshot.value = null
        _commands.tryEmit(FloatingCommand.CloseRoom)
    }
}
