package com.auralive.app.room

import com.auralive.app.audio.VoiceEngine
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomModerationState
import com.auralive.app.data.UserProfile
import com.auralive.app.data.runtimeStr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RoomController(
    private val scope: CoroutineScope,
    val voiceEngine: VoiceEngine,
    private val onPersistModeration: (roomId: String, state: RoomModerationState) -> Unit = { _, _ -> }
) {
    companion object {
        const val LOCAL_USER_ID = "me"
    }

    private val _session = MutableStateFlow<RoomSessionState?>(null)
    val session: StateFlow<RoomSessionState?> = _session.asStateFlow()

    val isSpeakerOn: StateFlow<Boolean> = voiceEngine.isSpeakerOn
    val activeSpeakers: StateFlow<Set<String>> = voiceEngine.activeSpeakers
    val speakerLevels: StateFlow<Map<String, Float>> = voiceEngine.speakerLevels

    fun enterRoom(
        room: LiveRoom,
        currentUser: UserProfile,
        savedAdmins: Set<String> = emptySet(),
        savedBlocked: List<RoomParticipant> = emptyList(),
        savedJoinedMembers: Set<String> = emptySet(),
        savedMembers: List<RoomParticipant> = emptyList()
    ) {
        val current = _session.value
        if (current != null && current.room.id == room.id) {
            _session.value = current.copy(isMinimized = false)
            return
        }

        val myName = currentUser.name.ifBlank { runtimeStr("You", "आप") }
        val myUid = currentUser.uid.ifBlank { "1001" }
        val isLocalOwner = room.ownerId == LOCAL_USER_ID ||
            room.isUserCreated ||
            (!room.ownerId.startsWith("owner_") && myUid.isNotBlank() && room.ownerUid == myUid)

        // User enters every room as Audience with Mic OFF and all seats empty.
        val meParticipant = RoomParticipant(
            userId = LOCAL_USER_ID,
            name = myName,
            uid = myUid,
            avatarIndex = currentUser.avatarIndex,
            avatarUrl = currentUser.avatarUrl,
            frameId = currentUser.equippedFrameId,
            bubbleId = currentUser.equippedBubbleId,
            role = when {
                isLocalOwner -> RoomRole.OWNER
                savedAdmins.contains(LOCAL_USER_ID) -> RoomRole.ADMIN
                else -> RoomRole.MEMBER
            },
            isMicOn = false
        )

        val seats = (1..room.seatCount).map { num ->
            RoomSeat(seatNumber = num, occupant = null)
        }

        val initialAudience = listOf(meParticipant)

        val equippedEntry = ProfileStoreData.shopItems.firstOrNull {
            it.id == currentUser.equippedEntryId
        }
        val welcomeMsgText = room.announcement.ifBlank {
            runtimeStr(
                "Welcome to ${room.name}! Tap an empty seat to join with mic.",
                "${room.name} में स्वागत है! माइक जोड़ने के लिए खाली सीट पर टैप करें।"
            )
        }
        val entryChatText = if (equippedEntry != null) {
            runtimeStr(
                "${equippedEntry.emoji} $myName entered the room (${equippedEntry.name})",
                "${equippedEntry.emoji} $myName रूम में आए (${equippedEntry.name})"
            )
        } else {
            runtimeStr(
                "$myName entered the room",
                "$myName रूम में आए"
            )
        }
        val initialMessages = listOf(
            RoomChatMessage(
                id = "sys_welcome_${room.id}",
                senderName = runtimeStr("Notice", "घोषणा"),
                text = welcomeMsgText,
                isSystem = true
            ),
            RoomChatMessage(
                id = "sys_entry_${room.id}_${System.nanoTime()}",
                senderName = myName,
                text = entryChatText,
                isSystem = true
            )
        )
        val entryBanner = RoomEntryBannerEvent(
            id = System.nanoTime(),
            userId = LOCAL_USER_ID,
            userName = myName,
            avatarIndex = currentUser.avatarIndex,
            avatarUrl = currentUser.avatarUrl,
            frameId = currentUser.equippedFrameId,
            entryEffectId = currentUser.equippedEntryId,
            vipLevel = currentUser.vipLevel
        )

        val initialJoinedMembers = buildSet {
            if (isLocalOwner) add(LOCAL_USER_ID)
            addAll(savedAdmins)
            addAll(savedJoinedMembers)
        }
        val mergedSavedMembers = (savedMembers + listOfNotNull(
            if (isLocalOwner || initialJoinedMembers.contains(LOCAL_USER_ID)) meParticipant else null
        )).distinctBy { it.userId }

        val newState = RoomSessionState(
            room = room,
            seats = seats,
            audience = initialAudience,
            messages = initialMessages,
            adminIds = savedAdmins,
            blockedUsers = savedBlocked,
            joinedMemberIds = initialJoinedMembers,
            savedMembers = mergedSavedMembers,
            entryBannerQueue = listOf(entryBanner),
            isMinimized = false
        )

        _session.value = newState
        persistModeration(newState)
        val channelUid = myUid.toIntOrNull() ?: 0
        val roomChannelName = room.uid.trim().ifBlank { room.id }
        voiceEngine.joinChannel(
            channelName = roomChannelName,
            localUid = channelUid,
            localParticipantId = LOCAL_USER_ID,
            initialBroadcaster = false,
            initialMicOn = false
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

    fun tapSeat(seatNumber: Int): SeatTapResult {
        val current = _session.value ?: return SeatTapResult.None
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber }
            ?: return SeatTapResult.None

        if (targetSeat.occupant != null) {
            return SeatTapResult.OpenParticipant(targetSeat.occupant)
        }

        val myRole = current.roleOf(LOCAL_USER_ID)
        if (myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN) {
            return SeatTapResult.OpenEmptySeatSheet(targetSeat)
        }

        val msg = moveOrSitOnSeat(seatNumber)
        return if (msg != null) SeatTapResult.Message(msg) else SeatTapResult.None
    }

    fun moveOrSitOnSeat(seatNumber: Int): String? {
        val current = _session.value ?: return null
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return runtimeStr("This seat is already taken", "यह सीट खाली नहीं है")

        val myRole = current.roleOf(LOCAL_USER_ID)
        if (targetSeat.isLocked && myRole == RoomRole.MEMBER) {
            return runtimeStr("This seat is locked", "यह सीट लॉक है")
        }
        if ((current.room.seatPermission == "Invited Only" || current.room.seatPermission == "Sirf Bulaye Hue") && myRole == RoomRole.MEMBER) {
            return runtimeStr("Only invited users can take a seat", "केवल आमंत्रित लोग ही सीट पर बैठ सकते हैं")
        }

        val me = current.findParticipant(LOCAL_USER_ID) ?: return null
        val wasAlreadySeated = current.seats.any { it.occupant?.userId == LOCAL_USER_ID }
        // Sitting down from Audience keeps Mic OFF until user explicitly taps Mic button;
        // switching seats preserves active mic state unless muted by mod.
        val keepMicOn = if (wasAlreadySeated && !me.isMutedByMod) me.isMicOn else false
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == LOCAL_USER_ID -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = me.copy(isMicOn = keepMicOn)
                )
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == LOCAL_USER_ID }
        val joinMsg = systemMessage(
            runtimeStr("${me.name} took Seat $seatNumber", "${me.name} सीट $seatNumber पर बैठ गए")
        )

        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + joinMsg
        )
        _session.value = next
        voiceEngine.setBroadcasterRole(true)
        voiceEngine.setMicEnabled(keepMicOn)
        syncVoiceSpeakers(next)
        return null
    }

    fun stepDownFromSeat(): String? {
        val current = _session.value ?: return null
        val seat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID } ?: return null
        val me = seat.occupant ?: return null

        val updatedSeats = current.seats.map {
            if (it.seatNumber == seat.seatNumber) it.copy(occupant = null) else it
        }
        val updatedAudience = listOf(me.copy(isMicOn = false)) +
            current.audience.filterNot { it.userId == LOCAL_USER_ID }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage(
                runtimeStr(
                    "${me.name} left the seat and moved to Audience",
                    "${me.name} सीट से उतरकर दर्शक में आ गए"
                )
            )
        )
        _session.value = next
        voiceEngine.setMicEnabled(false)
        voiceEngine.setBroadcasterRole(false)
        syncVoiceSpeakers(next)
        return runtimeStr("You left the seat", "आप सीट से उतर गए")
    }

    fun inviteUserToSeat(targetUserId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can invite", "केवल ओनर या एडमिन आमंत्रित कर सकते हैं")
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return runtimeStr("This seat is already taken", "यह सीट खाली नहीं है")

        val user = current.findParticipant(targetUserId) ?: return null
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == targetUserId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = user.copy(isMicOn = false),
                    isLocked = false
                )
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == targetUserId }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage(
                runtimeStr(
                    "${user.name} was invited to Seat $seatNumber",
                    "${user.name} को सीट $seatNumber पर बुलाया गया"
                )
            )
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setBroadcasterRole(true)
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(next)
        return runtimeStr("${user.name} joined Seat $seatNumber", "${user.name} सीट $seatNumber पर आ गए")
    }

    fun toggleMyMic(): String? {
        val current = _session.value ?: return null
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            ?: return runtimeStr("Take an empty seat first", "पहले किसी खाली सीट पर बैठें")
        val me = mySeat.occupant ?: return null

        if (me.isMutedByMod && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Your mic was muted by Admin/Owner", "एडमिन/ओनर ने आपका माइक म्यूट किया है")
        }

        if (!me.isMicOn && (current.room.micPermission == "Host Approved" || current.room.micPermission == "Sirf Owner/Admin ki Ijazat se") && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr(
                "Owner/Admin approval is required to unmute",
                "माइक चालू करने के लिए ओनर/एडमिन की अनुमति चाहिए"
            )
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

    fun removeFromSeat(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return runtimeStr("You cannot remove this user from the seat", "आप इस यूज़र को सीट से नहीं हटा सकते")
        }
        val seat = current.seats.firstOrNull { it.occupant?.userId == targetUserId } ?: return null
        val target = seat.occupant ?: return null

        val updatedSeats = current.seats.map {
            if (it.seatNumber == seat.seatNumber) it.copy(occupant = null) else it
        }
        val updatedAudience = listOf(target.copy(isMicOn = false)) +
            current.audience.filterNot { it.userId == targetUserId }

        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage(
                runtimeStr("${target.name} was removed from the seat", "${target.name} को सीट से हटाया गया")
            )
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(false)
            voiceEngine.setBroadcasterRole(false)
        }
        syncVoiceSpeakers(next)
        return runtimeStr("${target.name} removed from seat", "${target.name} को सीट से हटा दिया गया")
    }

    fun assignUserToSeat(userId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can assign seats", "केवल ओनर या एडमिन सीट दे सकते हैं")
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return runtimeStr("Seat is already occupied", "सीट पहले से भरी है")
        val user = current.findParticipant(userId) ?: return runtimeStr("User not found in room", "यूज़र रूम में नहीं मिला")

        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == userId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(occupant = user.copy(isMicOn = false))
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == userId }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage(
                runtimeStr("${user.name} was assigned to Seat $seatNumber", "${user.name} को सीट $seatNumber दी गई")
            )
        )
        _session.value = next
        if (userId == LOCAL_USER_ID) {
            voiceEngine.setBroadcasterRole(true)
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(next)
        return runtimeStr("${user.name} placed on Seat $seatNumber", "${user.name} को सीट $seatNumber पर बैठाया")
    }

    fun toggleMuteParticipant(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (targetUserId != LOCAL_USER_ID && !canModerate(current, targetUserId)) {
            return runtimeStr("You cannot mute this user", "आप इस यूज़र को म्यूट नहीं कर सकते")
        }
        val target = current.findParticipant(targetUserId) ?: return null
        val newMuted = !target.isMutedByMod && target.isMicOn
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant
            if (occ?.userId == targetUserId) {
                seat.copy(
                    occupant = occ.copy(
                        isMicOn = !newMuted,
                        isMutedByMod = newMuted
                    )
                )
            } else {
                seat
            }
        }
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage(
                if (newMuted) {
                    runtimeStr("${target.name}'s mic was muted", "${target.name} का माइक बंद किया गया")
                } else {
                    runtimeStr("${target.name} was unmuted", "${target.name} को अनम्यूट किया गया")
                }
            )
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(!newMuted)
        } else {
            val remoteAgoraUid = target.uid.toIntOrNull() ?: 0
            voiceEngine.muteRemoteUser(remoteAgoraUid, newMuted)
        }
        syncVoiceSpeakers(next)
        return if (newMuted) {
            runtimeStr("${target.name} muted", "${target.name} म्यूट हो गया")
        } else {
            runtimeStr("${target.name} unmuted", "${target.name} अनम्यूट हो गया")
        }
    }

    fun toggleAdmin(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) != RoomRole.OWNER) {
            return runtimeStr("Only the Owner can manage admins", "केवल ओनर एडमिन बना या हटा सकते हैं")
        }
        if (targetUserId == current.room.ownerId) {
            return runtimeStr("Owner already has the highest role", "ओनर पहले से सबसे ऊपर हैं")
        }
        val target = current.findParticipant(targetUserId)
        val isAlreadyAdmin = current.adminIds.contains(targetUserId)
        val newAdmins = if (isAlreadyAdmin) {
            current.adminIds - targetUserId
        } else {
            current.adminIds + targetUserId
        }
        val newRole = if (isAlreadyAdmin) RoomRole.MEMBER else RoomRole.ADMIN

        val updatedSeats = current.seats.map { seat ->
            if (seat.occupant?.userId == targetUserId) {
                seat.copy(occupant = seat.occupant.copy(role = newRole))
            } else {
                seat
            }
        }
        val updatedAudience = current.audience.map {
            if (it.userId == targetUserId) it.copy(role = newRole) else it
        }
        val name = target?.name ?: "User"
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            adminIds = newAdmins,
            messages = current.messages + systemMessage(
                if (isAlreadyAdmin) {
                    runtimeStr("Admin removed from $name", "$name से एडमिन हटा दिया गया")
                } else {
                    runtimeStr("$name is now an Admin", "$name को एडमिन बनाया गया")
                }
            )
        )
        _session.value = next
        persistModeration(next)
        return if (isAlreadyAdmin) {
            runtimeStr("$name is no longer Admin", "$name अब एडमिन नहीं है")
        } else {
            runtimeStr("$name is now Admin", "$name अब एडमिन है")
        }
    }

    fun kickUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return runtimeStr("You cannot kick this user", "आप इस यूज़र को किक नहीं कर सकते")
        }
        val target = current.findParticipant(targetUserId) ?: return null
        val updatedSeats = current.seats.map { seat ->
            if (seat.occupant?.userId == targetUserId) seat.copy(occupant = null) else seat
        }
        val updatedAudience = current.audience.filterNot { it.userId == targetUserId }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            adminIds = current.adminIds - targetUserId,
            messages = current.messages + systemMessage(
                runtimeStr("${target.name} was kicked from the room", "${target.name} को रूम से किक आउट किया गया")
            )
        )
        _session.value = next
        persistModeration(next)
        syncVoiceSpeakers(next)
        return runtimeStr("${target.name} kicked from room", "${target.name} को रूम से निकाल दिया")
    }

    fun blockUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return runtimeStr("You cannot block this user", "आप इस यूज़र को ब्लॉक नहीं कर सकते")
        }
        val target = current.findParticipant(targetUserId) ?: return null
        val updatedSeats = current.seats.map { seat ->
            if (seat.occupant?.userId == targetUserId) seat.copy(occupant = null) else seat
        }
        val updatedAudience = current.audience.filterNot { it.userId == targetUserId }
        val updatedBlocked = (current.blockedUsers.filterNot { it.userId == targetUserId }) +
            target.copy(role = RoomRole.MEMBER, isMicOn = false)
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            adminIds = current.adminIds - targetUserId,
            blockedUsers = updatedBlocked,
            messages = current.messages + systemMessage(
                runtimeStr("${target.name} was blocked from the room", "${target.name} को रूम से ब्लॉक किया गया")
            )
        )
        _session.value = next
        persistModeration(next)
        syncVoiceSpeakers(next)
        return runtimeStr("${target.name} blocked", "${target.name} को ब्लॉक कर दिया")
    }

    fun unblockUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can unblock users", "केवल ओनर या एडमिन अनब्लॉक कर सकते हैं")
        }
        val target = current.blockedUsers.firstOrNull { it.userId == targetUserId } ?: return null
        val next = current.copy(
            blockedUsers = current.blockedUsers.filterNot { it.userId == targetUserId },
            messages = current.messages + systemMessage(
                runtimeStr("${target.name} was unblocked", "${target.name} को अनब्लॉक किया गया")
            )
        )
        _session.value = next
        persistModeration(next)
        return runtimeStr("${target.name} unblocked", "${target.name} अनब्लॉक हो गया")
    }

    fun toggleSeatLock(seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can lock seats", "केवल ओनर या एडमिन सीट लॉक कर सकते हैं")
        }
        var lockedNow = false
        val updatedSeats = current.seats.map { seat ->
            if (seat.seatNumber == seatNumber) {
                lockedNow = !seat.isLocked
                seat.copy(isLocked = lockedNow)
            } else {
                seat
            }
        }
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage(
                if (lockedNow) {
                    runtimeStr("Seat $seatNumber locked", "सीट $seatNumber लॉक हो गई")
                } else {
                    runtimeStr("Seat $seatNumber unlocked", "सीट $seatNumber अनलॉक हो गई")
                }
            )
        )
        _session.value = next
        return null
    }

    fun lockAllEmptySeats(lock: Boolean) {
        val current = _session.value ?: return
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) return
        val updatedSeats = current.seats.map { seat ->
            if (seat.occupant == null) seat.copy(isLocked = lock) else seat
        }
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage(
                if (lock) {
                    runtimeStr("All empty seats locked", "सभी खाली सीटें लॉक कर दी गईं")
                } else {
                    runtimeStr("All empty seats unlocked", "सभी खाली सीटें अनलॉक कर दी गईं")
                }
            )
        )
        _session.value = next
    }

    fun muteAllParticipants() {
        val current = _session.value ?: return
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) return
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant
            if (occ != null && occ.role != RoomRole.OWNER) {
                if (occ.userId == LOCAL_USER_ID) {
                    voiceEngine.setMicEnabled(false)
                } else {
                    val remoteAgoraUid = occ.uid.trim().toIntOrNull() ?: 0
                    voiceEngine.muteRemoteUser(remoteAgoraUid, true)
                }
                seat.copy(occupant = occ.copy(isMicOn = false, isMutedByMod = true))
            } else {
                seat
            }
        }
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage(
                runtimeStr("All mics muted", "सभी के माइक एक साथ बंद कर दिए गए")
            )
        )
        _session.value = next
        syncVoiceSpeakers(next)
    }

    fun joinRoomAsMember(): Boolean {
        val current = _session.value ?: return false
        if (current.joinedMemberIds.contains(LOCAL_USER_ID)) return false
        val me = current.findParticipant(LOCAL_USER_ID)
        val meName = me?.name ?: runtimeStr("You", "आप")
        val updatedMembers = if (me != null) {
            (current.savedMembers.filterNot { it.userId == LOCAL_USER_ID } + me.copy(isMicOn = false))
        } else {
            current.savedMembers
        }
        val next = current.copy(
            joinedMemberIds = current.joinedMemberIds + LOCAL_USER_ID,
            savedMembers = updatedMembers,
            messages = current.messages + systemMessage(
                runtimeStr("$meName joined as a room member", "$meName अब रूम के सदस्य बन गए हैं")
            )
        )
        _session.value = next
        persistModeration(next)
        return true
    }

    fun updateRoomDetails(
        newName: String,
        newPhotoPath: String?,
        newGradientIndex: Int,
        newAnnouncement: String,
        newCategory: String,
        newLanguage: String,
        newSeatCount: Int,
        hasPassword: Boolean,
        password: String,
        seatPermission: String,
        micPermission: String,
        isPrivateRoom: Boolean
    ): LiveRoom? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) return null
        val cleanName = newName.trim()
        val cleanAnnounce = newAnnouncement.trim()
        val clampedSeats = newSeatCount.coerceIn(8, 20)
        val updatedRoom = current.room.copy(
            name = cleanName,
            photoPath = newPhotoPath,
            gradientIndex = newGradientIndex,
            announcement = cleanAnnounce,
            category = newCategory,
            emoji = RoomCatalog.emojiForCategory(newCategory),
            language = newLanguage,
            seatCount = clampedSeats,
            hasPassword = hasPassword,
            password = if (hasPassword) password.trim() else "",
            seatPermission = seatPermission,
            micPermission = micPermission,
            isPrivateRoom = isPrivateRoom
        )

        val currentSeats = current.seats
        val resizedSeats = if (clampedSeats >= currentSeats.size) {
            currentSeats + ((currentSeats.size + 1)..clampedSeats).map { num ->
                RoomSeat(seatNumber = num)
            }
        } else {
            currentSeats.take(clampedSeats)
        }
        val displaced = if (clampedSeats < currentSeats.size) {
            currentSeats.drop(clampedSeats).mapNotNull { it.occupant?.copy(isMicOn = false) }
        } else {
            emptyList()
        }
        if (displaced.any { it.userId == LOCAL_USER_ID }) {
            voiceEngine.setMicEnabled(false)
            voiceEngine.setBroadcasterRole(false)
        }

        val topMsgText = cleanAnnounce.ifBlank {
            runtimeStr(
                "Welcome to ${updatedRoom.name}! Sit on a seat to turn on your mic.",
                "${updatedRoom.name} में स्वागत है! सीट पर बैठकर माइक चालू करें।"
            )
        }
        val welcomeId = "sys_welcome_${updatedRoom.id}"
        val updatedMessages = current.messages.map { msg ->
            if (msg.id == welcomeId) msg.copy(text = topMsgText) else msg
        }
        val next = current.copy(
            room = updatedRoom,
            seats = resizedSeats,
            audience = current.audience + displaced,
            messages = updatedMessages + systemMessage(
                runtimeStr("Room details updated", "रूम विवरण अपडेट हो गया")
            )
        )
        _session.value = next
        syncVoiceSpeakers(next)
        return updatedRoom
    }

    fun updateRoomSettings(
        newName: String,
        newCategory: String,
        hasPassword: Boolean,
        password: String
    ): LiveRoom? {
        val current = _session.value ?: return null
        return updateRoomDetails(
            newName = newName,
            newPhotoPath = current.room.photoPath,
            newGradientIndex = current.room.gradientIndex,
            newAnnouncement = current.room.announcement,
            newCategory = newCategory,
            newLanguage = current.room.language,
            newSeatCount = current.room.seatCount,
            hasPassword = hasPassword,
            password = password,
            seatPermission = current.room.seatPermission,
            micPermission = current.room.micPermission,
            isPrivateRoom = current.room.isPrivateRoom
        )
    }

    fun syncRoomMetadata(remoteRoom: LiveRoom) {
        val current = _session.value ?: return
        if (current.room.id != remoteRoom.id) return
        _session.value = current.copy(
            room = current.room.copy(
                activeMusicTitle = remoteRoom.activeMusicTitle,
                activeMusicArtist = remoteRoom.activeMusicArtist,
                isMusicActive = remoteRoom.isMusicActive,
                musicStartedBy = remoteRoom.musicStartedBy,
                wallpaperUrl = remoteRoom.wallpaperUrl
            )
        )
    }

    fun updateRoomWallpaper(wallpaperUrl: String): LiveRoom? {
        val current = _session.value ?: return null
        val updatedRoom = current.room.copy(wallpaperUrl = wallpaperUrl)
        _session.value = current.copy(room = updatedRoom)
        return updatedRoom
    }

    fun updateLocalUserProfile(profile: UserProfile): LiveRoom? {
        val current = _session.value ?: return null
        val cleanName = profile.name.ifBlank { runtimeStr("You", "आप") }
        fun patch(p: RoomParticipant): RoomParticipant =
            if (p.userId == LOCAL_USER_ID) {
                p.copy(
                    name = cleanName,
                    uid = profile.uid.ifBlank { p.uid },
                    avatarIndex = profile.avatarIndex,
                    avatarUrl = profile.avatarUrl,
                    frameId = profile.equippedFrameId,
                    bubbleId = profile.equippedBubbleId
                )
            } else {
                p
            }

        val isOwner = current.roleOf(LOCAL_USER_ID) == RoomRole.OWNER
        val updatedRoom = if (isOwner) {
            current.room.copy(
                hostName = cleanName,
                hostAvatarIndex = profile.avatarIndex,
                hostAvatarUrl = profile.avatarUrl,
                hostFrameId = profile.equippedFrameId
            )
        } else {
            current.room
        }
        _session.value = current.copy(
            room = updatedRoom,
            seats = current.seats.map { s -> s.copy(occupant = s.occupant?.let(::patch)) },
            audience = current.audience.map(::patch),
            savedMembers = current.savedMembers.map(::patch)
        )
        return updatedRoom
    }

    fun updateRoomMusic(
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String
    ) {
        val current = _session.value ?: return
        _session.value = current.copy(
            room = current.room.copy(
                activeMusicTitle = title,
                activeMusicArtist = artist,
                isMusicActive = isPlaying,
                musicStartedBy = startedBy
            )
        )
    }

    fun postGiftMessage(
        senderName: String,
        gift: RoomGift,
        count: Int,
        recipientName: String
    ) {
        val current = _session.value ?: return
        val giftMsg = RoomChatMessage(
            id = "gift_${System.nanoTime()}",
            senderName = senderName,
            text = "$senderName sent ${gift.name} x$count to $recipientName",
            isSystem = true
        )
        _session.value = current.copy(messages = current.messages + giftMsg)
    }

    fun sendRoomChat(text: String, senderName: String, bubbleId: String? = null) {
        val current = _session.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return

        val resolvedBubble = bubbleId ?: current.findParticipant(LOCAL_USER_ID)?.bubbleId
        val myMsg = RoomChatMessage(
            id = "rc_${System.currentTimeMillis()}",
            senderName = senderName,
            text = clean,
            isFromMe = true,
            bubbleId = resolvedBubble
        )
        _session.value = current.copy(messages = current.messages + myMsg)
    }

    fun clearRoomChat() {
        val current = _session.value ?: return
        _session.value = current.copy(messages = emptyList())
    }

    fun consumeEntryBanner(bannerId: Long) {
        val current = _session.value ?: return
        if (current.entryBannerQueue.none { it.id == bannerId }) return
        _session.value = current.copy(
            entryBannerQueue = current.entryBannerQueue.filterNot { it.id == bannerId }
        )
    }

    fun announceParticipantEntry(
        participant: RoomParticipant,
        entryEffectId: String? = null,
        vipLevel: Int = 0
    ) {
        val current = _session.value ?: return
        val cleanName = participant.name.ifBlank { "User" }
        val equippedEntry = entryEffectId?.let { eid ->
            ProfileStoreData.shopItems.firstOrNull { it.id == eid }
        }
        val entryMsgText = if (equippedEntry != null) {
            runtimeStr(
                "${equippedEntry.emoji} $cleanName entered the room (${equippedEntry.name})",
                "${equippedEntry.emoji} $cleanName रूम में आए (${equippedEntry.name})"
            )
        } else {
            runtimeStr(
                "$cleanName entered the room",
                "$cleanName रूम में आए"
            )
        }
        val banner = RoomEntryBannerEvent(
            id = System.nanoTime(),
            userId = participant.userId,
            userName = cleanName,
            avatarIndex = participant.avatarIndex,
            avatarUrl = participant.avatarUrl,
            frameId = participant.frameId,
            entryEffectId = entryEffectId,
            vipLevel = vipLevel
        )
        _session.value = current.copy(
            messages = current.messages + RoomChatMessage(
                id = "sys_entry_${participant.userId}_${System.nanoTime()}",
                senderName = cleanName,
                text = entryMsgText,
                isSystem = true
            ),
            entryBannerQueue = current.entryBannerQueue + banner
        )
    }

    private fun canModerate(state: RoomSessionState, targetUserId: String): Boolean {
        if (targetUserId == LOCAL_USER_ID) return false
        val myRole = state.roleOf(LOCAL_USER_ID)
        val targetRole = state.roleOf(targetUserId)
        return when (myRole) {
            RoomRole.OWNER -> targetRole != RoomRole.OWNER
            RoomRole.ADMIN -> targetRole == RoomRole.MEMBER
            RoomRole.MEMBER -> false
        }
    }

    private fun persistModeration(state: RoomSessionState) {
        onPersistModeration(
            state.room.id,
            RoomModerationState(
                adminIds = state.adminIds,
                blockedUsers = state.blockedUsers,
                joinedMemberIds = state.joinedMemberIds,
                savedMembers = state.allMembers()
            )
        )
    }

    private fun systemMessage(text: String) = RoomChatMessage(
        id = "sys_${System.nanoTime()}",
        senderName = "System",
        text = text,
        isSystem = true
    )

    private fun syncVoiceSpeakers(state: RoomSessionState) {
        val uidToParticipant = mutableMapOf<Int, String>()
        state.seats.forEach { seat ->
            val occ = seat.occupant ?: return@forEach
            val numericUid = occ.uid.trim().toIntOrNull()
            if (numericUid != null && numericUid > 0) {
                uidToParticipant[numericUid] = occ.userId
            }
        }
        voiceEngine.updateParticipantUidMap(uidToParticipant)
    }
}

sealed interface SeatTapResult {
    data object None : SeatTapResult
    data class Message(val text: String) : SeatTapResult
    data class OpenParticipant(val participant: RoomParticipant) : SeatTapResult
    data class OpenEmptySeatSheet(val seat: RoomSeat) : SeatTapResult
}
