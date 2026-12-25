package com.auralive.app.room

import android.content.Context
import com.auralive.app.audio.VoiceEngine
import com.auralive.app.auth.AuthManager
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.GiftMediaType
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.LiveRoomObserverHandle
import com.auralive.app.data.LiveRoomRealtimeSnapshot
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.RoomEmoji
import com.auralive.app.data.RoomGift
import com.auralive.app.data.RoomModerationState
import com.auralive.app.data.SeatTransactionOutcome
import com.auralive.app.data.UserProfile
import com.auralive.app.data.runtimeStr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RoomController(
    private val scope: CoroutineScope,
    val voiceEngine: VoiceEngine,
    private val appContext: Context? = null,
    private val onForcedExit: (reason: String) -> Unit = {},
    private val onSeatAlert: (message: String) -> Unit = {},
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

    private var liveRoomListener: LiveRoomObserverHandle? = null
    private var observingRoomId: String? = null
    private var myNetworkId: String = ""
    private var myNumericUid: String = ""
    private var myPhotoUrl: String = ""
    private var myEntryEffectId: String? = null
    private var myVipLevel: Int = 0
    private var enteredRoomAtMs: Long = 0L
    private var lastLocalSeatEditAtMs: Long = 0L
    private var knownRemotePresenceIds: Set<String>? = null
    private var lastChatClearedAt: Long = 0L
    private var presenceHeartbeatJob: Job? = null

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

        val myName = currentUser.name.trim().ifBlank { "Aura User" }
        val myUid = currentUser.uid.trim()
        val authUid = AuthManager.currentAuthUid()
        val isLocalOwner = room.ownerId == LOCAL_USER_ID ||
            room.isUserCreated ||
            (authUid.isNotBlank() && room.ownerId.removePrefix("owner_") == authUid)
        val myUsername = currentUser.username.ifBlank {
            FirebaseRoomRepository.deriveUsername(currentUser.email, myName, myUid)
        }

        // Owner is auto-seated on Seat 1 with Mic OFF; everyone else enters as Audience.
        val meParticipant = RoomParticipant(
            userId = LOCAL_USER_ID,
            name = myName,
            username = myUsername,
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
            RoomSeat(
                seatNumber = num,
                occupant = if (isLocalOwner && num == 1) meParticipant.copy(isMicOn = false) else null
            )
        }

        val initialAudience = if (isLocalOwner) emptyList() else listOf(meParticipant)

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
        val entryChatMsg = RoomChatMessage(
            id = "sys_entry_${room.id}_${authUid.ifBlank { myUid }}",
            senderName = myName,
            text = entryChatText,
            isSystem = true
        )
        val initialMessages = listOf(
            RoomChatMessage(
                id = "sys_welcome_${room.id}",
                senderName = runtimeStr("Notice", "घोषणा"),
                text = welcomeMsgText,
                isSystem = true
            ),
            entryChatMsg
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

        if (appContext != null) {
            FirebaseRoomRepository.removeLiveRoomObserver(appContext, liveRoomListener)
        }
        liveRoomListener = null
        observingRoomId = room.id
        myNetworkId = authUid.ifBlank { "uid_$myUid" }
        myNumericUid = myUid
        myPhotoUrl = currentUser.avatarUrl
        myEntryEffectId = currentUser.equippedEntryId
        myVipLevel = currentUser.vipLevel
        enteredRoomAtMs = System.currentTimeMillis()
        lastLocalSeatEditAtMs = 0L
        knownRemotePresenceIds = null
        lastChatClearedAt = 0L

        _session.value = newState
        persistModeration(newState)
        val channelUid = myUid.toIntOrNull() ?: 0
        val roomChannelName = room.id.ifBlank { room.uid.trim() }
        voiceEngine.joinChannel(
            channelName = roomChannelName,
            localUid = channelUid,
            localParticipantId = LOCAL_USER_ID,
            initialBroadcaster = isLocalOwner,
            initialMicOn = false
        )
        if (isLocalOwner) {
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(newState)

        if (appContext != null) {
            liveRoomListener = FirebaseRoomRepository.observeLiveRoomSession(
                context = appContext,
                roomId = room.id,
                localNetworkId = myNetworkId
            ) { snapshot ->
                applyRealtimeSnapshot(snapshot)
            }
            // Direct URL from the equipped profile (Firestore/DataStore), NOT from in-memory catalog.
            // Catalog may be empty right after login/reinstall; profile URL is authoritative.
            val entryMediaUrl: String? = run {
                val fromProfile = currentUser.equippedEntryUrl.trim()
                val fromCatalog = ProfileStoreData.shopItemById(currentUser.equippedEntryId)
                    ?.frameAssetName?.trim().orEmpty()
                fromProfile.ifBlank { fromCatalog }.ifBlank { null }
            }
            val entryMediaType: String = currentUser.equippedEntryType.trim().ifBlank {
                when {
                    entryMediaUrl == null -> ""
                    entryMediaUrl.endsWith(".mp4", true) ||
                        entryMediaUrl.endsWith(".webm", true) ||
                        entryMediaUrl.endsWith(".m4v", true) -> "mp4"
                    else -> "svga"
                }
            }
            android.util.Log.d(
                "AuraEntryEvent",
                "Building entry event: equippedEntryId=${currentUser.equippedEntryId}, " +
                    "url=$entryMediaUrl, type=$entryMediaType, room=${room.id}"
            )
            if (entryMediaUrl != null && entryMediaType == "mp4") {
                com.auralive.app.ui.components.RoomEntryVideoPrefetcher.prefetch(appContext, entryMediaUrl)
            }
            val entryEvent = RoomEntryEvent(
                id = "entry_${authUid.ifBlank { myUid }}_${System.currentTimeMillis()}",
                roomId = room.id,
                userId = myNetworkId,
                userName = myName,
                username = myUsername,
                numericUid = myUid,
                avatarUrl = currentUser.avatarUrl,
                avatarIndex = currentUser.avatarIndex,
                frameId = currentUser.equippedFrameId,
                giftPattiUrl = ProfileStoreData.shopItemById(currentUser.equippedGiftPattiId)?.frameAssetName,
                entryUrl = entryMediaUrl,
                entryMediaType = entryMediaType,
                level = currentUser.level,
                createdAt = System.currentTimeMillis()
            )
            scope.launch {
                FirebaseRoomRepository.joinRoomPresence(
                    context = appContext,
                    roomId = room.id,
                    participant = meParticipant,
                    networkId = myNetworkId,
                    entryEffectId = currentUser.equippedEntryId,
                    vipLevel = currentUser.vipLevel
                )
                // Ephemeral entry event via Agora Signaling (no Firestore write/quota).
                val signalPayload = org.json.JSONObject().apply {
                    put("numericUid", entryEvent.numericUid)
                    put("userName", entryEvent.userName)
                    put("avatarUrl", entryEvent.avatarUrl)
                    put("avatarIndex", entryEvent.avatarIndex)
                    put("entryUrl", entryEvent.entryUrl.orEmpty())
                    put("entryType", entryEvent.entryMediaType.orEmpty())
                    put("giftPattiUrl", entryEvent.giftPattiUrl.orEmpty())
                    put("level", entryEvent.level)
                }
                com.auralive.app.audio.AuraSignalingManager.publish("entry", signalPayload, room.id)
                // Apni entry khud ko turant dikhao (apni khabar wapas aane ka intezaar nahi).
                _session.value?.let { latest ->
                    if (latest.room.id == room.id) {
                        _session.value = latest.copy(entryEvents = latest.entryEvents + entryEvent)
                    }
                }
                // Entry animation ke baad hi chat me "entered the room" line aati hai.
                delay(5200L)
                FirebaseRoomRepository.pushRoomChatMessage(
                    context = appContext,
                    roomId = room.id,
                    senderNetworkId = myNetworkId,
                    senderNumericUid = myNumericUid,
                    senderPhotoUrl = myPhotoUrl,
                    message = entryChatMsg
                )
            }
            startPresenceHeartbeat(room.id)
        }
    }

    /** Keeps this user's presence fresh so brief net drops never eject them, but dead apps age out. */
    private fun startPresenceHeartbeat(roomId: String) {
        presenceHeartbeatJob?.cancel()
        val context = appContext ?: return
        presenceHeartbeatJob = scope.launch {
            while (isActive) {
                delay(300_000L) // 5 minutes, only while inside the room
                val current = _session.value ?: break
                if (current.room.id != roomId || observingRoomId != roomId) break
                if (myNetworkId.isBlank()) break
                FirebaseRoomRepository.touchRoomPresence(
                    context = context,
                    roomId = roomId,
                    networkId = myNetworkId,
                    seatedNumber = current.seatNumberOf(LOCAL_USER_ID)
                )
            }
        }
    }

    fun leaveRoom() {
        val currentSession = _session.value
        val closingRoomId = observingRoomId ?: currentSession?.room?.id
        val mySeatedNum = currentSession?.seatNumberOf(LOCAL_USER_ID)
        val netId = myNetworkId
        if (appContext != null && closingRoomId != null) {
            FirebaseRoomRepository.removeLiveRoomObserver(appContext, liveRoomListener)
            if (netId.isNotBlank()) {
                scope.launch {
                    FirebaseRoomRepository.leaveRoomPresence(
                        context = appContext,
                        roomId = closingRoomId,
                        networkId = netId,
                        seatedNumber = mySeatedNum
                    )
                }
            }
        }
        liveRoomListener = null
        observingRoomId = null
        knownRemotePresenceIds = null
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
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
        if (seatNumber == 1 && myRole != RoomRole.OWNER) {
            return SeatTapResult.Message(runtimeStr("Seat 1 is reserved for the Owner", "सीट 1 सिर्फ ओनर के लिए है"))
        }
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
        if (seatNumber == 1 && myRole != RoomRole.OWNER) {
            return runtimeStr("Seat 1 is reserved for the Owner", "सीट 1 सिर्फ ओनर के लिए है")
        }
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
        val prevSeatNumber = current.seatNumberOf(LOCAL_USER_ID)
        val updatedOccupant = me.copy(isMicOn = keepMicOn, isMutedByMod = if (wasAlreadySeated) me.isMutedByMod else false)
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == LOCAL_USER_ID -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = updatedOccupant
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
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        voiceEngine.setBroadcasterRole(true)
        voiceEngine.setMicEnabled(keepMicOn)
        syncVoiceSpeakers(next)
        if (appContext != null && myNetworkId.isNotBlank()) {
            val isModOrOwner = myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN
            scope.launch {
                val outcome = FirebaseRoomRepository.sitOnSeatTransaction(
                    context = appContext,
                    roomId = current.room.id,
                    seatNumber = seatNumber,
                    occupant = updatedOccupant,
                    networkUserId = myNetworkId,
                    isOwnerOrAdmin = isModOrOwner,
                    previousSeatNumber = prevSeatNumber
                )
                if (outcome !is SeatTransactionOutcome.Success) {
                    val isQuotaOrTransient = outcome is SeatTransactionOutcome.Failed &&
                        (outcome.message.contains("RESOURCE_EXHAUSTED", true) ||
                            outcome.message.contains("quota", true) ||
                            outcome.message.contains("UNAVAILABLE", true) ||
                            outcome.message.contains("DEADLINE_EXCEEDED", true) ||
                            outcome.message.contains("network", true))
                    when {
                        isQuotaOrTransient -> {
                            // Firestore quota/network error: do NOT eject the user from their seat.
                            // Keep the local seat and retry in the background.
                            android.util.Log.w(
                                "AuraSeat",
                                "Seat write transient/quota failure, keeping local seat & retrying: ${outcome.message}"
                            )
                            lastLocalSeatEditAtMs = System.currentTimeMillis()
                            var retryOutcome = outcome
                            // Exponential backoff: no rapid retry storm on quota exhaustion.
                            for (attempt in 1..2) {
                                if (!com.auralive.app.data.QuotaGuard.shouldAttempt()) break
                                kotlinx.coroutines.delay(10_000L * attempt)
                                retryOutcome = FirebaseRoomRepository.sitOnSeatTransaction(
                                    context = appContext,
                                    roomId = current.room.id,
                                    seatNumber = seatNumber,
                                    occupant = updatedOccupant,
                                    networkUserId = myNetworkId,
                                    isOwnerOrAdmin = isModOrOwner,
                                    previousSeatNumber = prevSeatNumber
                                )
                                if (retryOutcome is SeatTransactionOutcome.Success) {
                                    com.auralive.app.data.QuotaGuard.recordSuccess()
                                    break
                                }
                                com.auralive.app.data.QuotaGuard.recordFailure(
                                    IllegalStateException((retryOutcome as? SeatTransactionOutcome.Failed)?.message)
                                )
                            }
                            lastLocalSeatEditAtMs = System.currentTimeMillis()
                            if (retryOutcome !is SeatTransactionOutcome.Success) {
                                onSeatAlert(
                                    runtimeStr(
                                        "Seat kept locally (cloud busy). Try again shortly.",
                                        "सीट सेव नहीं हो पाई (सर्वर व्यस्त), कुछ देर बाद कोशिश करें।"
                                    )
                                )
                            }
                        }
                        outcome is SeatTransactionOutcome.SeatFull ||
                            outcome is SeatTransactionOutcome.SeatLocked -> {
                            val latest = _session.value ?: return@launch
                            if (latest.room.id == current.room.id) {
                                val revertedSeats = latest.seats.map { s ->
                                    if (s.occupant?.userId == LOCAL_USER_ID) s.copy(occupant = null) else s
                                }
                                val revertedAudience = (listOf(me.copy(isMicOn = false)) +
                                    latest.audience.filterNot { it.userId == LOCAL_USER_ID })
                                _session.value = latest.copy(seats = revertedSeats, audience = revertedAudience)
                                voiceEngine.setMicEnabled(false)
                                voiceEngine.setBroadcasterRole(false)
                            }
                            when (outcome) {
                                SeatTransactionOutcome.SeatFull ->
                                    onSeatAlert(runtimeStr("Seat bhar gayi", "सीट भर गई है"))
                                SeatTransactionOutcome.SeatLocked ->
                                    onSeatAlert(runtimeStr("This seat is locked", "यह सीट लॉक है"))
                                else -> Unit
                            }
                        }
                        else -> {
                            val failed = outcome as? SeatTransactionOutcome.Failed
                            if (failed != null) onSeatAlert(failed.message)
                        }
                    }
                }
            }
        }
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
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        voiceEngine.setMicEnabled(false)
        voiceEngine.setBroadcasterRole(false)
        syncVoiceSpeakers(next)
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.clearSeatOccupant(
                    context = appContext,
                    roomId = current.room.id,
                    seatNumber = seat.seatNumber
                )
            }
        }
        return runtimeStr("You left the seat", "आप सीट से उतर गए")
    }

    fun inviteUserToSeat(targetUserId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can invite", "केवल ओनर या एडमिन आमंत्रित कर सकते हैं")
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return runtimeStr("This seat is already taken", "यह सीट खाली नहीं है")
        if (seatNumber == 1 && current.roleOf(targetUserId) != RoomRole.OWNER) {
            return runtimeStr("Seat 1 is reserved for the Owner", "सीट 1 सिर्फ ओनर के लिए है")
        }

        val user = current.findParticipant(targetUserId) ?: return null
        val prevSeatNumber = current.seatNumberOf(targetUserId)
        val seatedOccupant = user.copy(isMicOn = false)
        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == targetUserId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(
                    occupant = seatedOccupant,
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
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setBroadcasterRole(true)
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(next)
        if (appContext != null) {
            if (targetUserId == LOCAL_USER_ID) {
                scope.launch {
                    FirebaseRoomRepository.updateSeatLock(appContext, current.room.id, seatNumber, false)
                    FirebaseRoomRepository.sitOnSeatTransaction(
                        context = appContext,
                        roomId = current.room.id,
                        seatNumber = seatNumber,
                        occupant = seatedOccupant,
                        networkUserId = myNetworkId,
                        isOwnerOrAdmin = true,
                        previousSeatNumber = prevSeatNumber
                    )
                }
            } else {
                // Respect rule: only user seats themselves; send chat invite notice
                val myMe = current.findParticipant(LOCAL_USER_ID)
                val inviteNotice = RoomChatMessage(
                    id = "inv_${myNetworkId}_${System.currentTimeMillis()}",
                    senderName = myMe?.name ?: "Host",
                    text = runtimeStr(
                        "Invited ${user.name} to Seat $seatNumber",
                        "${user.name} को सीट $seatNumber पर बुलाया"
                    ),
                    isSystem = true
                )
                scope.launch {
                    FirebaseRoomRepository.updateSeatLock(appContext, current.room.id, seatNumber, false)
                    FirebaseRoomRepository.pushRoomChatMessage(
                        context = appContext,
                        roomId = current.room.id,
                        senderNetworkId = myNetworkId,
                        senderNumericUid = myNumericUid,
                        senderPhotoUrl = myPhotoUrl,
                        message = inviteNotice
                    )
                }
            }
        }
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
        val updatedMe = me.copy(isMicOn = newMicState, isMutedByMod = false)
        val updatedSeats = current.seats.map { seat ->
            if (seat.seatNumber == mySeat.seatNumber) {
                seat.copy(occupant = updatedMe)
            } else {
                seat
            }
        }
        val next = current.copy(seats = updatedSeats)
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        voiceEngine.setMicEnabled(newMicState)
        syncVoiceSpeakers(next)
        if (appContext != null && myNetworkId.isNotBlank()) {
            scope.launch {
                FirebaseRoomRepository.writeSeatOccupant(
                    context = appContext,
                    roomId = current.room.id,
                    seatNumber = mySeat.seatNumber,
                    occupant = updatedMe,
                    networkUserId = myNetworkId
                )
            }
        }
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
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            voiceEngine.setMicEnabled(false)
            voiceEngine.setBroadcasterRole(false)
        }
        syncVoiceSpeakers(next)
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.clearSeatOccupant(
                    context = appContext,
                    roomId = current.room.id,
                    seatNumber = seat.seatNumber
                )
            }
        }
        return runtimeStr("${target.name} removed from seat", "${target.name} को सीट से हटा दिया गया")
    }

    fun assignUserToSeat(userId: String, seatNumber: Int): String? {
        val current = _session.value ?: return null
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr("Only Owner or Admin can assign seats", "केवल ओनर या एडमिन सीट दे सकते हैं")
        }
        val targetSeat = current.seats.firstOrNull { it.seatNumber == seatNumber } ?: return null
        if (targetSeat.occupant != null) return runtimeStr("Seat is already occupied", "सीट पहले से भरी है")
        if (seatNumber == 1 && current.roleOf(userId) != RoomRole.OWNER) {
            return runtimeStr("Seat 1 is reserved for the Owner", "सीट 1 सिर्फ ओनर के लिए है")
        }
        val user = current.findParticipant(userId) ?: return runtimeStr("User not found in room", "यूज़र रूम में नहीं मिला")
        val prevSeatNumber = current.seatNumberOf(userId)
        val seatedUser = user.copy(isMicOn = false)

        val updatedSeats = current.seats.map { seat ->
            when {
                seat.occupant?.userId == userId -> seat.copy(occupant = null)
                seat.seatNumber == seatNumber -> seat.copy(occupant = seatedUser)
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
        lastLocalSeatEditAtMs = System.currentTimeMillis()
        _session.value = next
        if (userId == LOCAL_USER_ID) {
            voiceEngine.setBroadcasterRole(true)
            voiceEngine.setMicEnabled(false)
        }
        syncVoiceSpeakers(next)
        if (appContext != null) {
            if (userId == LOCAL_USER_ID) {
                scope.launch {
                    FirebaseRoomRepository.sitOnSeatTransaction(
                        context = appContext,
                        roomId = current.room.id,
                        seatNumber = seatNumber,
                        occupant = seatedUser,
                        networkUserId = myNetworkId,
                        isOwnerOrAdmin = true,
                        previousSeatNumber = prevSeatNumber
                    )
                }
            }
        }
        return runtimeStr("${user.name} placed on Seat $seatNumber", "${user.name} को सीट $seatNumber पर बैठाया")
    }

    fun toggleMuteParticipant(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (targetUserId != LOCAL_USER_ID && !canModerate(current, targetUserId)) {
            return runtimeStr("You cannot mute this user", "आप इस यूज़र को म्यूट नहीं कर सकते")
        }
        val target = current.findParticipant(targetUserId) ?: return null
        val targetSeat = current.seats.firstOrNull { it.occupant?.userId == targetUserId }
        val newMuted = !target.isMutedByMod && target.isMicOn
        val updatedTarget = target.copy(
            isMicOn = !newMuted,
            isMutedByMod = newMuted
        )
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
        if (appContext != null && targetSeat != null) {
            val targetNetId = if (targetUserId == LOCAL_USER_ID) myNetworkId else targetUserId
            scope.launch {
                FirebaseRoomRepository.writeSeatOccupant(
                    context = appContext,
                    roomId = current.room.id,
                    seatNumber = targetSeat.seatNumber,
                    occupant = updatedTarget,
                    networkUserId = targetNetId
                )
            }
        }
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
        val targetSeatNum = current.seatNumberOf(targetUserId)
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
        if (appContext != null) {
            val targetNetId = if (targetUserId == LOCAL_USER_ID) myNetworkId else targetUserId
            scope.launch {
                FirebaseRoomRepository.kickUserRemote(appContext, current.room.id, targetNetId, targetSeatNum)
            }
        }
        return runtimeStr("${target.name} kicked from room", "${target.name} को रूम से निकाल दिया")
    }

    fun blockUser(targetUserId: String): String? {
        val current = _session.value ?: return null
        if (!canModerate(current, targetUserId)) {
            return runtimeStr("You cannot block this user", "आप इस यूज़र को ब्लॉक नहीं कर सकते")
        }
        val target = current.findParticipant(targetUserId) ?: return null
        val targetSeatNum = current.seatNumberOf(targetUserId)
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
        if (appContext != null) {
            val targetNetId = if (targetUserId == LOCAL_USER_ID) myNetworkId else targetUserId
            scope.launch {
                FirebaseRoomRepository.kickUserRemote(appContext, current.room.id, targetNetId, targetSeatNum)
                // Global block also prevents direct messages in both directions.
                FirebaseRoomRepository.setUserBlockedRemote(appContext, targetNetId, true)
            }
        }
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
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.updateSeatLock(appContext, current.room.id, seatNumber, lockedNow)
            }
        }
        return null
    }

    fun lockAllEmptySeats(lock: Boolean) {
        val current = _session.value ?: return
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) return
        val emptySeatNums = mutableListOf<Int>()
        val updatedSeats = current.seats.map { seat ->
            if (seat.occupant == null) {
                emptySeatNums.add(seat.seatNumber)
                seat.copy(isLocked = lock)
            } else {
                seat
            }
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
        if (appContext != null && emptySeatNums.isNotEmpty()) {
            scope.launch {
                FirebaseRoomRepository.updateAllSeatLocks(appContext, current.room.id, emptySeatNums, lock)
            }
        }
    }

    fun muteAllParticipants() {
        val current = _session.value ?: return
        if (current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) return
        val mutedSeatNums = mutableListOf<Int>()
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant
            if (occ != null && occ.role != RoomRole.OWNER) {
                mutedSeatNums.add(seat.seatNumber)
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
        if (appContext != null && mutedSeatNums.isNotEmpty()) {
            scope.launch {
                FirebaseRoomRepository.muteAllSeatsRemote(appContext, current.room.id, mutedSeatNums)
            }
        }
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
                musicStartedByUid = remoteRoom.musicStartedByUid,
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
                    username = profile.username.ifBlank { p.username },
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
        val updatedState = current.copy(
            room = updatedRoom,
            seats = current.seats.map { s -> s.copy(occupant = s.occupant?.let(::patch)) },
            audience = current.audience.map(::patch),
            savedMembers = current.savedMembers.map(::patch)
        )
        _session.value = updatedState
        myEntryEffectId = profile.equippedEntryId
        myVipLevel = profile.vipLevel
        if (appContext != null && myNetworkId.isNotBlank()) {
            val meNow = updatedState.findParticipant(LOCAL_USER_ID)
            val mySeat = updatedState.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            if (meNow != null) {
                scope.launch {
                    FirebaseRoomRepository.joinRoomPresence(
                        context = appContext,
                        roomId = updatedRoom.id,
                        participant = meNow,
                        networkId = myNetworkId,
                        entryEffectId = profile.equippedEntryId,
                        vipLevel = profile.vipLevel
                    )
                    if (mySeat != null && mySeat.occupant != null) {
                        FirebaseRoomRepository.writeSeatOccupant(
                            context = appContext,
                            roomId = updatedRoom.id,
                            seatNumber = mySeat.seatNumber,
                            occupant = mySeat.occupant,
                            networkUserId = myNetworkId
                        )
                    }
                }
            }
        }
        return updatedRoom
    }

    fun updateRoomMusic(
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String,
        startedByUid: String = ""
    ) {
        val current = _session.value ?: return
        _session.value = current.copy(
            room = current.room.copy(
                activeMusicTitle = title,
                activeMusicArtist = artist,
                isMusicActive = isPlaying,
                musicStartedBy = startedBy,
                musicStartedByUid = startedByUid
            )
        )
    }

    /**
     * Updates or inserts a single gift combo patti message in Room Chat (0 Firestore writes).
     * Each combo session (sender + comboId) occupies exactly ONE chat row whose count grows
     * live (x1 -> x2 -> x79) across all devices via Agora Signaling.
     */
    fun upsertSignalGiftChatMessage(
        comboId: String,
        senderName: String,
        gift: RoomGift,
        count: Int,
        recipientName: String
    ) {
        val current = _session.value ?: return
        val cleanSender = senderName.trim().ifBlank { "User" }
        val iconUrl = if (
            gift.mediaType == com.auralive.app.data.GiftMediaType.SVGA ||
            gift.mediaType == com.auralive.app.data.GiftMediaType.IMAGE
        ) {
            gift.mediaUrl?.trim()?.ifBlank { null }
        } else {
            null
        }
        val msgId = "gift_combo_$comboId"
        val updatedMsg = RoomChatMessage(
            id = msgId,
            senderName = cleanSender,
            text = "$cleanSender sent ${gift.name} x$count to $recipientName",
            isSystem = true,
            giftIconUrl = iconUrl,
            giftFallbackEmoji = gift.emoji,
            giftPrefixText = "$cleanSender sent ",
            giftSuffixText = " ${gift.name} x$count to $recipientName"
        )
        val existingIdx = current.messages.indexOfFirst { it.id == msgId }
        val updatedMessages = if (existingIdx >= 0) {
            current.messages.toMutableList().apply { set(existingIdx, updatedMsg) }
        } else {
            (current.messages + updatedMsg).takeLast(90)
        }
        _session.value = current.copy(messages = updatedMessages)
    }

    fun postGiftMessage(
        senderName: String,
        gift: RoomGift,
        count: Int,
        recipientName: String
    ) {
        val current = _session.value ?: return
        val meName = current.findParticipant(LOCAL_USER_ID)?.name?.ifBlank { null } ?: senderName
        val giftMsg = RoomChatMessage(
            id = "gift_${myNetworkId}_${System.currentTimeMillis()}_${System.nanoTime()}",
            senderName = meName,
            text = "$meName sent ${gift.name} x$count to $recipientName",
            isSystem = true
        )
        _session.value = current.copy(messages = current.messages + giftMsg)
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.pushRoomChatMessage(
                    context = appContext,
                    roomId = current.room.id,
                    senderNetworkId = myNetworkId,
                    senderNumericUid = myNumericUid,
                    senderPhotoUrl = myPhotoUrl,
                    message = giftMsg
                )
            }
        }
    }

    /**
     * Plays a profile emoji for seated users only. The emoji is written on the seat document so
     * every participant sees it once on that user's profile; audience members have no seat and
     * therefore never get the emoji button.
     */
    fun playEmoji(emoji: RoomEmoji): String? {
        val current = _session.value ?: return null
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            ?: return runtimeStr("Only seated users can play emoji", "सिर्फ सीट पर बैठे यूज़र ही इमोजी चला सकते हैं")
        val me = mySeat.occupant ?: return null
        val playedAt = System.currentTimeMillis()
        val updatedMe = me.copy(
            activeEmojiUrl = emoji.url,
            activeEmojiType = emoji.mediaType.name.lowercase(),
            activeEmojiAt = playedAt
        )
        _session.value = current.copy(
            seats = current.seats.map { seat ->
                if (seat.seatNumber == mySeat.seatNumber) seat.copy(occupant = updatedMe) else seat
            }
        )
        // Ephemeral emoji event via Agora Signaling (no Firestore seat write).
        val signalPayload = org.json.JSONObject().apply {
            put("emojiName", emoji.name)
            put("emojiUrl", emoji.url)
            put("emojiType", emoji.mediaType.name.lowercase())
            put("seatNumber", mySeat.seatNumber)
            put("senderUid", myNumericUid)
            put("senderPhoto", myPhotoUrl)
            put("playedAt", playedAt)
        }
        com.auralive.app.audio.AuraSignalingManager.publish("emoji", signalPayload, current.room.id)
        return null
    }

    /** Adds an entry event received from Agora Signaling, once per event ID. */
    fun appendSignalEntry(event: RoomEntryEvent) {
        val current = _session.value ?: return
        if (current.room.id != event.roomId) return
        if (current.entryEvents.any { it.id == event.id }) return
        _session.value = current.copy(entryEvents = current.entryEvents + event)
    }

    /** Applies an emoji event received from Agora Signaling onto the sender's seat. */
    fun applyRemoteEmoji(payload: org.json.JSONObject) {
        val current = _session.value ?: return
        val senderUid = payload.optString("senderUid")
        val emojiUrl = payload.optString("emojiUrl")
        if (emojiUrl.isBlank()) return
        val emojiType = payload.optString("emojiType", "svga")
        val playedAt = payload.optLong("playedAt", System.currentTimeMillis())
        val seatNum = payload.optInt("seatNumber", -1)
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant ?: return@map seat
            val matches = (senderUid.isNotBlank() && occ.uid == senderUid) ||
                (seatNum > 0 && seat.seatNumber == seatNum)
            if (matches) {
                seat.copy(occupant = occ.copy(
                    activeEmojiUrl = emojiUrl,
                    activeEmojiType = emojiType,
                    activeEmojiAt = playedAt
                ))
            } else seat
        }
        _session.value = current.copy(seats = updatedSeats)
    }

    /** Public system-style notice (e.g. follow) saved to the room chat. */
    fun postSystemNotice(text: String) {
        val current = _session.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val sender = current.findParticipant(LOCAL_USER_ID)?.name?.ifBlank { null } ?: "User"
        val notice = RoomChatMessage(
            id = "sys_notice_${myNetworkId}_${System.currentTimeMillis()}_${System.nanoTime()}",
            senderName = sender,
            text = clean,
            isSystem = true
        )
        _session.value = current.copy(messages = current.messages + notice)
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.pushRoomChatMessage(
                    context = appContext,
                    roomId = current.room.id,
                    senderNetworkId = myNetworkId,
                    senderNumericUid = myNumericUid,
                    senderPhotoUrl = myPhotoUrl,
                    message = notice
                )
            }
        }
    }

    fun sendRoomChat(text: String, senderName: String, bubbleId: String? = null) {
        val current = _session.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return

        val meParticipant = current.findParticipant(LOCAL_USER_ID)
        val enforcedSenderName = meParticipant?.name?.ifBlank { null } ?: senderName
        val resolvedBubble = bubbleId ?: meParticipant?.bubbleId
        val myMsg = RoomChatMessage(
            id = "rc_${myNetworkId}_${System.currentTimeMillis()}_${System.nanoTime()}",
            senderName = enforcedSenderName,
            text = clean,
            isFromMe = true,
            bubbleId = resolvedBubble
        )
        _session.value = current.copy(messages = current.messages + myMsg)
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.pushRoomChatMessage(
                    context = appContext,
                    roomId = current.room.id,
                    senderNetworkId = myNetworkId,
                    senderNumericUid = myNumericUid,
                    senderPhotoUrl = myPhotoUrl,
                    message = myMsg
                )
            }
        }
    }

    fun clearRoomChat() {
        val current = _session.value ?: return
        _session.value = current.copy(messages = emptyList())
        if (appContext != null) {
            scope.launch {
                FirebaseRoomRepository.clearRoomChatRemote(appContext, current.room.id)
            }
        }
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

    private fun applyRealtimeSnapshot(snapshot: LiveRoomRealtimeSnapshot) {
        val current = _session.value ?: return
        if (current.room.id != snapshot.roomId) return

        val isLocalOwner = current.room.ownerId == LOCAL_USER_ID || current.room.isUserCreated
        val netId = myNetworkId
        val now = System.currentTimeMillis()

        if (!isLocalOwner) {
            val kickedAt = snapshot.kickedTimestamps[netId] ?: 0L
            if (kickedAt > 0L && kickedAt >= enteredRoomAtMs - 2000L) {
                leaveRoom()
                onForcedExit(runtimeStr("You were kicked from the room", "आपको रूम से बाहर कर दिया गया"))
                return
            }
            if (snapshot.blockedUsers.any { it.userId == netId || it.userId == LOCAL_USER_ID }) {
                leaveRoom()
                onForcedExit(runtimeStr("You are blocked from this room", "आपको इस रूम में ब्लॉक कर दिया गया"))
                return
            }
        }

        fun mapId(raw: String): String = if (netId.isNotBlank() && raw == netId) LOCAL_USER_ID else raw
        fun resolvedRoleFor(mappedId: String, storedRole: RoomRole, admins: Set<String>): RoomRole {
            val rawOwner = current.room.ownerId.removePrefix("owner_")
            return when {
                mappedId == current.room.ownerId || (current.room.ownerId.startsWith("owner_") && mappedId == rawOwner) -> RoomRole.OWNER
                admins.contains(mappedId) -> RoomRole.ADMIN
                storedRole == RoomRole.OWNER && (mappedId != LOCAL_USER_ID || isLocalOwner) -> RoomRole.OWNER
                else -> RoomRole.MEMBER
            }
        }

        val mappedAdmins = snapshot.adminIds.map(::mapId).toSet()
        val mappedBlocked = snapshot.blockedUsers.map { it.copy(userId = mapId(it.userId)) }

        val preserveLocalOptimistic = (now - lastLocalSeatEditAtMs) < 1500L
        val localMeSeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
        val remoteMeSeatEntry = snapshot.seatOccupants.entries.firstOrNull { it.value.userId == netId }

        // IMPORTANT: Never write Firestore from a snapshot listener. That creates a
        // write -> snapshot -> write loop and burns quota. Here we only reconcile local
        // UI/Agora state; all Firestore writes happen exclusively from user actions.
        if (!preserveLocalOptimistic) {
            if (localMeSeat == null && remoteMeSeatEntry != null) {
                voiceEngine.setBroadcasterRole(true)
                voiceEngine.setMicEnabled(false)
            } else if (localMeSeat != null && remoteMeSeatEntry == null) {
                voiceEngine.setMicEnabled(false)
                voiceEngine.setBroadcasterRole(false)
            } else if (remoteMeSeatEntry != null && remoteMeSeatEntry.value.isMutedByMod &&
                localMeSeat?.occupant?.isMicOn == true
            ) {
                voiceEngine.setMicEnabled(false)
            }
        }

        val effectiveSeatCount = snapshot.seatCount.coerceIn(8, 20)
        val usedUserIdsOnSeats = mutableSetOf<String>()
        val mergedSeats = (1..effectiveSeatCount).map { num ->
            val locked = snapshot.seatLocks[num] ?: current.seats.firstOrNull { it.seatNumber == num }?.isLocked ?: false
            val remoteOcc = snapshot.seatOccupants[num]
            val occ = if (preserveLocalOptimistic) {
                val localOcc = localMeSeat?.takeIf { it.seatNumber == num }?.occupant
                if (localOcc != null) {
                    localOcc
                } else if (remoteOcc != null && remoteOcc.userId != netId) {
                    val mapped = mapId(remoteOcc.userId)
                    remoteOcc.copy(
                        userId = mapped,
                        role = resolvedRoleFor(mapped, remoteOcc.role, mappedAdmins)
                    )
                } else {
                    null
                }
            } else if (remoteOcc != null) {
                val mapped = mapId(remoteOcc.userId)
                val role = resolvedRoleFor(mapped, remoteOcc.role, mappedAdmins)
                val micOn = if (remoteOcc.isMutedByMod) false else remoteOcc.isMicOn
                remoteOcc.copy(userId = mapped, role = role, isMicOn = micOn)
            } else {
                null
            }
            val dedupedOcc = if (occ != null && usedUserIdsOnSeats.add(occ.userId)) occ else null
            RoomSeat(seatNumber = num, occupant = dedupedOcc, isLocked = locked)
        }

        val seatedIds = mergedSeats.mapNotNull { it.occupant?.userId }.toSet()
        val remotePresenceMapped = snapshot.presence.map { entry ->
            val mappedId = mapId(entry.participant.userId)
            val resolvedRole = resolvedRoleFor(mappedId, entry.participant.role, mappedAdmins)
            entry.participant.copy(userId = mappedId, role = resolvedRole, isMicOn = false)
        }.distinctBy { it.userId }

        val mergedAudience = buildList {
            remotePresenceMapped.filterNot { seatedIds.contains(it.userId) }.forEach { add(it) }
            if (!seatedIds.contains(LOCAL_USER_ID) && none { it.userId == LOCAL_USER_ID }) {
                current.findParticipant(LOCAL_USER_ID)?.copy(isMicOn = false)?.let { add(it) }
            }
        }

        val remoteOnlyEntries = snapshot.presence.filter { it.participant.userId != netId }
        val remoteOnlyIds = remoteOnlyEntries.map { it.participant.userId }.toSet()
        val prevKnown = knownRemotePresenceIds
        val newEntryBanners = if (prevKnown == null) {
            emptyList()
        } else {
            remoteOnlyEntries
                .filter { !prevKnown.contains(it.participant.userId) }
                .map { entry ->
                    RoomEntryBannerEvent(
                        id = System.nanoTime(),
                        userId = entry.participant.userId,
                        userName = entry.participant.name.ifBlank { "User" },
                        avatarIndex = entry.participant.avatarIndex,
                        avatarUrl = entry.participant.avatarUrl,
                        frameId = entry.participant.frameId,
                        entryEffectId = entry.entryEffectId,
                        vipLevel = entry.vipLevel
                    )
                }
        }
        knownRemotePresenceIds = remoteOnlyIds

        val chatClearedNow = snapshot.chatClearedAt > lastChatClearedAt
        if (chatClearedNow) {
            lastChatClearedAt = snapshot.chatClearedAt
        }
        val mergedMessages = if (chatClearedNow) {
            snapshot.messages
        } else {
            val welcome = current.messages.filter { it.id.startsWith("sys_welcome_") }
            val remoteIds = snapshot.messages.map { it.id }.toSet()
            val localOnly = current.messages.filter {
                !it.id.startsWith("sys_welcome_") && !remoteIds.contains(it.id) &&
                    ((it.id.startsWith("sys_") && !it.id.startsWith("sys_entry_")) ||
                        it.id.startsWith("gift_combo_"))
            }
            (welcome + snapshot.messages + localOnly).distinctBy { it.id }.takeLast(90)
        }

        val next = current.copy(
            room = current.room.copy(
                seatCount = effectiveSeatCount,
                listenerCount = (seatedIds.size + mergedAudience.size).coerceAtLeast(1).toString()
            ),
            seats = mergedSeats,
            audience = mergedAudience,
            messages = mergedMessages,
            adminIds = mappedAdmins,
            blockedUsers = mappedBlocked,
            entryBannerQueue = current.entryBannerQueue + newEntryBanners,
            giftBanners = snapshot.giftBanners,
            // Entry events come ONLY from Agora Signaling (ephemeral, no replay).
            entryEvents = current.entryEvents
        )
        _session.value = next
        syncVoiceSpeakers(next)
    }

    private fun syncVoiceSpeakers(state: RoomSessionState) {
        val uidToParticipant = mutableMapOf<Int, String>()
        val micOnByParticipant = mutableMapOf<String, Boolean>()
        state.seats.forEach { seat ->
            val occ = seat.occupant ?: return@forEach
            micOnByParticipant[occ.userId] = occ.isMicOn && !occ.isMutedByMod
            val numericUid = occ.uid.trim().toIntOrNull()
            if (numericUid != null && numericUid > 0) {
                uidToParticipant[numericUid] = occ.userId
            }
        }
        voiceEngine.updateParticipantUidMap(uidToParticipant, micOnByParticipant)
    }
}

sealed interface SeatTapResult {
    data object None : SeatTapResult
    data class Message(val text: String) : SeatTapResult
    data class OpenParticipant(val participant: RoomParticipant) : SeatTapResult
    data class OpenEmptySeatSheet(val seat: RoomSeat) : SeatTapResult
}
