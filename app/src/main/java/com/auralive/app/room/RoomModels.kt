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
    val uid: String,
    val username: String = "",
    val avatarIndex: Int,
    val avatarUrl: String = "",
    val frameId: String? = null,
    val bubbleId: String? = null,
    val role: RoomRole,
    val isMicOn: Boolean = false,
    val isMutedByMod: Boolean = false,
    val activeEmojiUrl: String? = null,
    val activeEmojiType: String? = null,
    val activeEmojiAt: Long = 0L,
    val lastSeenAt: Long = 0L,
    val vipLevel: Int = 0,
    val cardSkinId: String? = null,
    val wealthLevel: Int = 0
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
    val isFromMe: Boolean = false,
    val giftIconUrl: String? = null,
    val giftFallbackEmoji: String? = null,
    val giftPrefixText: String? = null,
    val giftSuffixText: String? = null,
    val bubbleId: String? = null,
    val vipLevel: Int = 0,
    val wealthLevel: Int = 0,
    val senderUserId: String = "",
    val senderUid: String = ""
)

data class RoomEntryEvent(
    val id: String,
    val roomId: String,
    val userId: String,
    val userName: String,
    val username: String = "",
    val numericUid: String = "",
    val avatarUrl: String = "",
    val avatarIndex: Int = 0,
    val frameId: String? = null,
    val giftPattiUrl: String? = null,
    val entryUrl: String? = null,
    val entryMediaType: String? = null,
    val level: Int = 1,
    val createdAt: Long = 0L,
    val vipLevel: Int = 0
)

data class RoomGiftBannerEvent(
    val id: String,
    val roomId: String,
    val senderName: String,
    val senderPhotoUrl: String = "",
    val senderAvatarIndex: Int = 0,
    val senderFrameId: String? = null,
    val senderVipLevel: Int = 0,
    val senderWealthLevel: Int = 1,
    val senderUsername: String = "",
    val giftName: String,
    val giftEmoji: String = "",
    val giftIconUrl: String? = null,
    val recipientName: String,
    val count: Int = 1,
    val giftPattiUrl: String? = null,
    val createdAt: Long = 0L
)

data class RoomEntryBannerEvent(
    val id: Long,
    val userId: String,
    val userName: String,
    val avatarIndex: Int,
    val avatarUrl: String = "",
    val frameId: String? = null,
    val entryEffectId: String? = null,
    val vipLevel: Int = 0,
    val wealthLevel: Int = 0
)

data class RoomSessionState(
    val room: LiveRoom,
    val seats: List<RoomSeat>,
    val audience: List<RoomParticipant>,
    val messages: List<RoomChatMessage>,
    val adminIds: Set<String> = emptySet(),
    val blockedUsers: List<RoomParticipant> = emptyList(),
    val joinedMemberIds: Set<String> = emptySet(),
    val savedMembers: List<RoomParticipant> = emptyList(),
    val entryBannerQueue: List<RoomEntryBannerEvent> = emptyList(),
    val giftBanners: List<RoomGiftBannerEvent> = emptyList(),
    val entryEvents: List<RoomEntryEvent> = emptyList(),
    val isMinimized: Boolean = false
) {
    val totalPeopleCount: Int
        get() = seats.count { it.occupant != null } + audience.size

    fun roleOf(userId: String): RoomRole {
        val rawOwner = room.ownerId.removePrefix("owner_")
        return when {
            userId == room.ownerId || (room.ownerId.startsWith("owner_") && userId == rawOwner) -> RoomRole.OWNER
            adminIds.contains(userId) -> RoomRole.ADMIN
            else -> RoomRole.MEMBER
        }
    }

    fun seatNumberOf(userId: String): Int? {
        return seats.firstOrNull { it.occupant?.userId == userId }?.seatNumber
    }

    fun seatNumberForUidOrUserId(uid: String?, networkId: String?, myAuthUid: String = ""): Int? {
        val cleanUid = uid?.trim().orEmpty()
        val cleanNet = networkId?.trim().orEmpty()
        return seats.firstOrNull { seat ->
            val occ = seat.occupant ?: return@firstOrNull false
            (cleanUid.isNotBlank() && occ.uid.trim() == cleanUid) ||
                (cleanNet.isNotBlank() && occ.userId == cleanNet) ||
                (myAuthUid.isNotBlank() && cleanNet == myAuthUid && occ.userId == RoomController.LOCAL_USER_ID)
        }?.seatNumber
    }

    fun findParticipant(userId: String): RoomParticipant? {
        return seats.firstNotNullOfOrNull { it.occupant?.takeIf { p -> p.userId == userId } }
            ?: audience.firstOrNull { it.userId == userId }
            ?: savedMembers.firstOrNull { it.userId == userId }
    }

    fun allMembers(): List<RoomParticipant> {
        val allKnown = (seats.mapNotNull { it.occupant } + audience + savedMembers).distinctBy { it.userId }
        val rawOwner = room.ownerId.removePrefix("owner_")
        return allKnown
            .filter { p ->
                p.userId == room.ownerId ||
                    (room.ownerId.startsWith("owner_") && p.userId == rawOwner) ||
                    adminIds.contains(p.userId) ||
                    joinedMemberIds.contains(p.userId)
            }
            .sortedWith(
                compareBy<RoomParticipant> {
                    when (roleOf(it.userId)) {
                        RoomRole.OWNER -> 0
                        RoomRole.ADMIN -> 1
                        RoomRole.MEMBER -> 2
                    }
                }.thenBy { seatNumberOf(it.userId) ?: Int.MAX_VALUE }
            )
    }
}
