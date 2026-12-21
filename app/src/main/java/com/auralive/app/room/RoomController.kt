package com.auralive.app.room

import com.auralive.app.audio.VoiceEngine
import com.auralive.app.data.DummyData
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomModerationState
import com.auralive.app.data.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
        savedBlocked: List<RoomParticipant> = emptyList(),
        savedJoinedMembers: Set<String> = emptySet()
    ) {
        val current = _session.value
        if (current != null && current.room.id == room.id) {
            _session.value = current.copy(isMinimized = false)
            return
        }

        val isLocalOwner = room.ownerId == LOCAL_USER_ID || room.isUserCreated
        val myName = currentUser.name.ifBlank { "Aap" }
        val myUid = currentUser.uid.ifBlank { "1001" }

        val meParticipant = RoomParticipant(
            userId = LOCAL_USER_ID,
            name = myName,
            uid = myUid,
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
            RoomParticipant(
                userId = room.ownerId,
                name = room.hostName,
                uid = room.uid,
                avatarIndex = room.hostAvatarIndex,
                role = RoomRole.OWNER,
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
                    uid = user.uid,
                    avatarIndex = user.avatarIndex,
                    role = if (savedAdmins.contains(user.id)) RoomRole.ADMIN else RoomRole.MEMBER,
                    // Seat 1 (Host) & Seat 3 (coSpeakers[1]) speak in dummy test; all others silent
                    isMicOn = idx == 1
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
                            uid = user.uid,
                            avatarIndex = user.avatarIndex,
                            role = if (savedAdmins.contains(user.id)) RoomRole.ADMIN else RoomRole.MEMBER,
                            isMicOn = false
                        )
                    )
                }
        }

        val equippedEntry = ProfileStoreData.shopItems.firstOrNull {
            it.id == currentUser.equippedEntryId
        }
        val welcomeMsgText = room.announcement.ifBlank {
            "${room.name} me swagat hai! Seat par baithkar mic on karein."
        }
        val initialMessages = buildList {
            add(
                RoomChatMessage(
                    id = "sys_welcome_${room.id}",
                    senderName = "Ghoshna",
                    text = welcomeMsgText,
                    isSystem = true
                )
            )
            if (equippedEntry != null) {
                add(
                    RoomChatMessage(
                        id = "sys_entry_${room.id}",
                        senderName = "System",
                        text = "${equippedEntry.emoji} $myName (${equippedEntry.name}) ke saath room me aaye!",
                        isSystem = true
                    )
                )
            }
            add(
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
        }

        val initialJoinedMembers = buildSet {
            add(hostParticipant.userId)
            addAll(savedAdmins)
            coSpeakers.forEach { add(it.userId) }
            addAll(savedJoinedMembers)
        }

        val newState = RoomSessionState(
            room = room,
            seats = seats,
            audience = initialAudience,
            messages = initialMessages,
            adminIds = savedAdmins,
            blockedUsers = savedBlocked,
            joinedMemberIds = initialJoinedMembers,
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
        if (targetSeat.occupant != null) return "Ye seat khali nahi hai"

        val myRole = current.roleOf(LOCAL_USER_ID)
        if (targetSeat.isLocked && myRole == RoomRole.MEMBER) {
            return "Ye seat lock hai"
        }
        if (current.room.seatPermission == "Sirf Bulaye Hue" && myRole == RoomRole.MEMBER) {
            return "Sirf bulaye hue log seat par baith sakte hain"
        }

        val me = current.findParticipant(LOCAL_USER_ID) ?: return null
        val keepMicOn = if (me.isMutedByMod) false else me.isMicOn || myRole != RoomRole.MEMBER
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
        val joinMsg = systemMessage("${me.name} Seat $seatNumber par baith gaye")

        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + joinMsg
        )
        _session.value = next
        voiceEngine.setMicEnabled(keepMicOn)
        syncVoiceSpeakers(next)
        return null
    }

    fun inviteUserToSeat(targetUserId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Sirf Owner ya Admin invite kar sakte hain"
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return "Ye seat khali nahi hai"

        val user = current.findParticipant(targetUserId) ?: return null
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == targetUserId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = user.copy(isMicOn = !user.isMutedByMod),
                    isLocked = false
                )
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == targetUserId }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage("${user.name} ko Seat $seatNumber par bulaya gaya")
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(!user.isMutedByMod)
        }
        syncVoiceSpeakers(next)
        return "${user.name} Seat $seatNumber par aa gaye"
    }

    fun toggleMyMic(): String? {
        val current = _session.value ?: return null
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            ?: return "Pehle kisi khali seat par baitho"
        val me = mySeat.occupant ?: return null

        if (me.isMutedByMod && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Admin/Owner ne aapka mic mute kiya hai"
        }

        if (!me.isMicOn && current.room.micPermission == "Sirf Owner/Admin ki Ijazat se" && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Mic on karne ke liye Owner/Admin ki ijazat chahiye"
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
            return "Aap is user ko seat se nahi utha sakte"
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
            messages = current.messages + systemMessage("${target.name} ko seat se uthaya gaya")
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(next)
        return "${target.name} ko seat se utha diya"
    }

    fun assignUserToSeat(userId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Sirf Owner ya Admin kisi ko seat de sakte hain"
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return "Seat pehle se bhari hai"
        val user = current.findParticipant(userId) ?: return "User room me nahi mila"

        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == userId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(occupant = user.copy(isMicOn = !user.isMutedByMod))
                else -> seat
            }
        }
        val updatedAudience = current.audience.filterNot { it.userId == userId }
        val next = current.copy(
            seats = updatedSeats,
            audience = updatedAudience,
            messages = current.messages + systemMessage("${user.name} ko Seat $seatNumber di gayi")
        )
        _session.value = next
        syncVoiceSpeakers(next)
        return "${user.name} ko Seat $seatNumber par bithaya"
    }

    fun toggleMuteParticipant(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (targetUserId != LOCAL_USER_ID && !canModerate(current, targetUserId)) {
            return "Aap is user ko mute nahi kar sakte"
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
                if (newMuted) "${target.name} ka mic band kiya gaya" else "${target.name} ko unmute kiya gaya"
            )
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(!newMuted)
        } else {
            voiceEngine.muteRemoteUser(targetUserId, newMuted)
        }
        syncVoiceSpeakers(next)
        return if (newMuted) "${target.name} mute ho gaya" else "${target.name} unmute ho gaya"
    }

    fun toggleAdmin(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) != RoomRole.OWNER) {
            return "Sirf Owner Admin bana ya hata sakta hai"
        }
        if (targetUserId == current.room.ownerId) {
            return "Owner pehle se sabse upar hai"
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
                if (isAlreadyAdmin) "$name se Admin hata diya gaya" else "$name ko Admin banaya gaya"
            )
        )
        _session.value = next
        persistModeration(next)
        return if (isAlreadyAdmin) "$name ab Admin nahi hai" else "$name ab Admin hai"
    }

    fun kickUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return "Aap is user ko kick nahi kar sakte"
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
            messages = current.messages + systemMessage("${target.name} ko room se Kick Out kiya gaya")
        )
        _session.value = next
        persistModeration(next)
        syncVoiceSpeakers(next)
        return "${target.name} ko room se nikaal diya"
    }

    fun blockUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return "Aap is user ko block nahi kar sakte"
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
            messages = current.messages + systemMessage("${target.name} ko room se Block kiya gaya")
        )
        _session.value = next
        persistModeration(next)
        syncVoiceSpeakers(next)
        return "${target.name} ko Block kar diya"
    }

    fun unblockUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Sirf Owner ya Admin unblock kar sakte hain"
        }
        val target = current.blockedUsers.firstOrNull { it.userId == targetUserId } ?: return null
        val next = current.copy(
            blockedUsers = current.blockedUsers.filterNot { it.userId == targetUserId },
            messages = current.messages + systemMessage("${target.name} ko Unblock kiya gaya")
        )
        _session.value = next
        persistModeration(next)
        return "${target.name} unblock ho gaya"
    }

    fun toggleSeatLock(seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return "Sirf Owner ya Admin seat lock kar sakte hain"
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
                if (lockedNow) "Seat $seatNumber lock ho gayi" else "Seat $seatNumber unlock ho gayi"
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
                if (lock) "Sabhi khali seats lock kar di gayi" else "Sabhi khali seats unlock ho gayi"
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
                    voiceEngine.muteRemoteUser(occ.userId, true)
                }
                seat.copy(occupant = occ.copy(isMicOn = false, isMutedByMod = true))
            } else {
                seat
            }
        }
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage("Sabke mic ek saath band kar diye gaye")
        )
        _session.value = next
        syncVoiceSpeakers(next)
    }

    fun joinRoomAsMember(): Boolean {
        val current = _session.value ?: return false
        if (current.joinedMemberIds.contains(LOCAL_USER_ID)) return false
        val meName = current.findParticipant(LOCAL_USER_ID)?.name ?: "Aap"
        val next = current.copy(
            joinedMemberIds = current.joinedMemberIds + LOCAL_USER_ID,
            messages = current.messages + systemMessage("$meName ab room ke member ban gaye hain")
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
            emoji = DummyData.emojiForCategory(newCategory),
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
        }

        val topMsgText = cleanAnnounce.ifBlank {
            "${updatedRoom.name} me swagat hai! Seat par baithkar mic on karein."
        }
        val welcomeId = "sys_welcome_${updatedRoom.id}"
        val updatedMessages = current.messages.map { msg ->
            if (msg.id == welcomeId) msg.copy(text = topMsgText) else msg
        }
        val next = current.copy(
            room = updatedRoom,
            seats = resizedSeats,
            audience = current.audience + displaced,
            messages = updatedMessages + systemMessage("Room details update ho gayi")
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

    fun postGiftMessage(
        senderName: String,
        gift: RoomGift,
        count: Int,
        recipientName: String
    ) {
        val current = _session.value ?: return
        val prefix = "$senderName sent "
        val suffix = " ${gift.name} x$count to $recipientName"
        val giftMsg = RoomChatMessage(
            id = "gift_${System.nanoTime()}",
            senderName = senderName,
            text = "$senderName sent ${gift.name} x$count to $recipientName",
            isSystem = true,
            giftIconUrl = if (gift.mediaType == GiftMediaType.SVGA) gift.mediaUrl else null,
            giftFallbackEmoji = gift.emoji,
            giftPrefixText = prefix,
            giftSuffixText = suffix
        )
        _session.value = current.copy(messages = current.messages + giftMsg)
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
                joinedMemberIds = state.joinedMemberIds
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
        val micOnIds = state.seats
            .mapNotNull { it.occupant }
            .filter { it.isMicOn && !it.isMutedByMod }
            .map { it.userId }
            .toSet()
        voiceEngine.updateCandidateSpeakers(micOnIds)
    }
}

sealed interface SeatTapResult {
    data object None : SeatTapResult
    data class Message(val text: String) : SeatTapResult
    data class OpenParticipant(val participant: RoomParticipant) : SeatTapResult
    data class OpenEmptySeatSheet(val seat: RoomSeat) : SeatTapResult
}
