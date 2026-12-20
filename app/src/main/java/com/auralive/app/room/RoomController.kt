package com.auralive.app.room

import com.auralive.app.audio.VoiceEngine
import com.auralive.app.data.DummyData
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RoomController(
    private val scope: CoroutineScope,
    val voiceEngine: VoiceEngine
) {
    companion object {
        const val LOCAL_USER_ID = "me"
    }

    private val _session = MutableStateFlow<RoomSessionState?>(null)
    val session: StateFlow<RoomSessionState?> = _session.asStateFlow()

    val isSpeakerOn: StateFlow<Boolean> = voiceEngine.isSpeakerOn
    val activeSpeakers: StateFlow<Set<String>> = voiceEngine.activeSpeakers

    private val dummyRoomReplies = listOf(
        "Waah kya baat hai! 🔥",
        "Welcome to the room! Mic par aao 🎙️",
        "Full vibe chal rahi hai aaj 😍",
        "Bilkul sahi kaha bhai 👏",
        "Agla gaana kaunsa bajayein? 🎵"
    )

    fun enterRoom(
        room: LiveRoom,
        currentUser: UserProfile,
        savedAdmins: Set<String> = emptySet(),
        savedBlocked: List<RoomParticipant> = emptyList()
    ) {
        val current = _session.value
        if (current != null && current.room.id == room.id) {
            _session.value = current.copy(isMinimized = false)
            return
        }

        val isLocalOwner = room.ownerId == LOCAL_USER_ID || room.isUserCreated
        val myName = currentUser.name.ifBlank { "Aap" }
        val myUsername = currentUser.username.ifBlank { "aura_user" }

        val meParticipant = RoomParticipant(
            userId = LOCAL_USER_ID,
            name = myName,
            username = myUsername,
            avatarIndex = currentUser.avatarIndex,
            role = when {
                isLocalOwner -> RoomRole.OWNER
                savedAdmins.contains(LOCAL_USER_ID) -> RoomRole.ADMIN
                else -> RoomRole.MEMBER
            },
            isMicOn = isLocalOwner
        )

        val dummyPool = DummyData.discoverUsers.filter {
            !savedBlocked.any { b -> b.userId == it.id }
        }

        val hostParticipant = if (isLocalOwner) {
            meParticipant
        } else {
            val hostRole = RoomRole.OWNER
            RoomParticipant(
                userId = room.ownerId,
                name = room.hostName,
                username = room.hostUsername,
                avatarIndex = room.hostAvatarIndex,
                role = hostRole,
                isMicOn = true
            )
        }

        val coSpeakers = dummyPool
            .filter { it.id != room.ownerId }
            .take(if (isLocalOwner) 2 else 3)
            .mapIndexed { idx, user ->
                RoomParticipant(
                    userId = user.id,
                    name = user.name,
                    username = user.username,
                    avatarIndex = user.avatarIndex,
                    role = if (savedAdmins.contains(user.id)) RoomRole.ADMIN else RoomRole.MEMBER,
                    isMicOn = idx == 0
                )
            }

        val seats = (1..room.seatCount).map { num ->
            when {
                num == 1 -> RoomSeat(seatNumber = 1, occupant = hostParticipant)
                num - 2 in coSpeakers.indices -> RoomSeat(seatNumber = num, occupant = coSpeakers[num - 2])
                else -> RoomSeat(seatNumber = num, occupant = null)
            }
        }

        val seatedIds = seats.mapNotNull { it.occupant?.userId }.toSet()
        val initialAudience = buildList {
            if (!isLocalOwner) add(meParticipant)
            dummyPool
                .filter { !seatedIds.contains(it.id) }
                .take(5)
                .forEach { user ->
                    add(
                        RoomParticipant(
                            userId = user.id,
                            name = user.name,
                            username = user.username,
                            avatarIndex = user.avatarIndex,
                            role = if (savedAdmins.contains(user.id)) RoomRole.ADMIN else RoomRole.MEMBER,
                            isMicOn = false
                        )
                    )
                }
        }

        val initialMessages = listOf(
            RoomChatMessage(
                id = "sys_welcome_${room.id}",
                senderName = "System",
                text = "${room.name} me swagat hai! Seat par baithkar mic on karein.",
                isSystem = true
            ),
            RoomChatMessage(
                id = "msg_host_${room.id}",
                senderName = hostParticipant.name,
                text = if (isLocalOwner) {
                    "Namaste doston! Room start ho gaya hai 🎙️"
                } else {
                    "Swagat hai sabhi ka! Khali seat par '+' dabakar join karo 😊"
                },
                isFromMe = isLocalOwner
            )
        )

        val newState = RoomSessionState(
            room = room,
            seats = seats,
            audience = initialAudience,
            messages = initialMessages,
            adminIds = savedAdmins,
            blockedUsers = savedBlocked,
            isMinimized = false
        )

        _session.value = newState
        voiceEngine.joinChannel(
            roomId = room.id,
            localUserId = LOCAL_USER_ID,
            initialMicOn = isLocalOwner
        )
        syncVoiceSpeakers(newState)
    }

    fun leaveRoom() {
        voiceEngine.leaveChannel()
        _session.value = null
    }

    fun setMinimized(minimized: Boolean) {
        val current = _session.value ?: return
        _session.value = current.copy(isMinimized = minimized)
    }

    fun tapSeat(seatNumber: Int): String? {
        val current = _session.value ?: return null
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null

        if (targetSeat.occupant != null) {
            return if (targetSeat.occupant.userId == LOCAL_USER_ID) {
                toggleMyMic()
                null
            } else {
                null
            }
        }

        if (targetSeat.isLocked && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Ye seat lock hai"
        }

        val me = current.findParticipant(LOCAL_USER_ID) ?: return null
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == LOCAL_USER_ID -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = me.copy(isMicOn = !me.isMutedByMod)
                )
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == LOCAL_USER_ID }
        val joinMsg = RoomChatMessage(
            id = "sys_seat_${System.currentTimeMillis()}",
            senderName = "System",
            text = "${me.name} Seat $seatNumber par baith gaye",
            isSystem = true
        )

        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + joinMsg
        )
        _session.value = next
        voiceEngine.setMicEnabled(!me.isMutedByMod)
        syncVoiceSpeakers(next)
        return null
    }

    fun toggleMyMic(): String? {
        val current = _session.value ?: return null
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            ?: return "Pehle kisi khali seat par baitho"
        val me = mySeat.occupant ?: return null

        if (me.isMutedByMod && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Admin/Owner ne aapka mic mute kiya hai"
        }

        val newMicState = !me.isMicOn
        val updatedSeats = current.seats.map { seat ->
            if (seat.seatNumber == mySeat.seatNumber) {
                seat.copy(occupant = me.copy(isMicOn = newMicState, isMutedByMod = false))
            } else {
                seat
            }
        }
        val next = current.copy(seats = updatedSeats)
        _session.value = next
        voiceEngine.setMicEnabled(newMicState)
        syncVoiceSpeakers(next)
        return null
    }

    fun toggleSpeaker(): Boolean {
        val next = !voiceEngine.isSpeakerOn.value
        voiceEngine.setSpeakerEnabled(next)
        return next
    }

    fun sendRoomChat(text: String, senderName: String) {
        val current = _session.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return

        val myMsg = RoomChatMessage(
            id = "rc_${System.currentTimeMillis()}",
            senderName = senderName,
            text = clean,
            isFromMe = true
        )
        _session.value = current.copy(messages = current.messages + myMsg)

        // Dummy auto-comment from a participant so room chat feels alive
        scope.launch {
            val roomId = current.room.id
            delay(1800)
            val latest = _session.value ?: return@launch
            if (latest.room.id != roomId) return@launch
            val responder = latest.seats
                .mapNotNull { it.occupant }
                .firstOrNull { it.userId != LOCAL_USER_ID }
                ?: latest.audience.firstOrNull { it.userId != LOCAL_USER_ID }
                ?: return@launch

            val replyIdx = latest.messages.count { !it.isFromMe && !it.isSystem }
            val reply = RoomChatMessage(
                id = "rc_reply_${System.currentTimeMillis()}",
                senderName = responder.name,
                text = dummyRoomReplies[replyIdx % dummyRoomReplies.size],
                isFromMe = false
            )
            _session.value = latest.copy(messages = latest.messages + reply)
        }
    }

    private fun syncVoiceSpeakers(state: RoomSessionState) {
        val micOnIds = state.seats
            .mapNotNull { it.occupant }
            .filter { it.isMicOn && !it.isMutedByMod }
            .map { it.userId }
            .toSet()
        voiceEngine.updateCandidateSpeakers(micOnIds)
    }
}
