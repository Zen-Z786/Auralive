package com.auralive.app.room

import com.auralive.app.data.LiveRoom

enum class RoomRole(val label: String) {
    OWNER("Owner"),
    ADMIN("Admin"),
    MEMBER("Member")
}

data class RoomParticipant(
    val userId: String,
    val name: String,
    val username: String,
    val avatarIndex: Int,
    val role: RoomRole,
    val isMicOn: Boolean = false,
    val isMutedByMod: Boolean = false
)

data class RoomSeat(
    val seatNumber: Int,
    val occupant: RoomParticipant? = null,
    val isLocked: Boolean = false
)

data class RoomChatMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val isSystem: Boolean = false,
    val isFromMe: Boolean = false
)

data class RoomSessionState(
    val room: LiveRoom,
    val seats: List<RoomSeat>,
    val audience: List<RoomParticipant>,
    val messages: List<RoomChatMessage>,
    val adminIds: Set<String> = emptySet(),
    val blockedUsers: List<RoomParticipant> = emptyList(),
    val isMinimized: Boolean = false
) {
    val totalPeopleCount: Int
        get() = seats.count { it.occupant != null } + audience.size

    fun roleOf(userId: String): RoomRole {
        return when {
            userId == room.ownerId -> RoomRole.OWNER
            adminIds.contains(userId) -> RoomRole.ADMIN
            else -> RoomRole.MEMBER
        }
    }

    fun findParticipant(userId: String): RoomParticipant? {
        return seats.firstNotNullOfOrNull { it.occupant?.takeIf { p -> p.userId == userId } }
            ?: audience.firstOrNull { it.userId == userId }
    }
}
