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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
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

        fun normalizeEntryMediaType(url: String?, rawType: String?): String {
            val cleanUrl = url?.trim()
                ?.substringBefore('?')
                ?.substringBefore('#')
                ?.lowercase()
                .orEmpty()
            val cleanType = rawType?.trim()?.lowercase().orEmpty()
            return when {
                cleanUrl.endsWith(".mp4") || cleanUrl.endsWith(".webm") || cleanUrl.endsWith(".m4v") -> "mp4"
                cleanUrl.endsWith(".svga") -> "svga"
                cleanType == "mp4" || cleanType == "webm" || cleanType == "m4v" || cleanType == "video" -> "mp4"
                cleanType == "svga" -> "svga"
                cleanUrl.isNotBlank() -> "svga"
                else -> ""
            }
        }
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
    private var myWealthLevel: Int = 0
    private var myCardSkinId: String? = null
    private val entryBannerLastShownAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val entryBannerCooldownMs = 10L * 60L * 1000L

    private fun shouldShowEntryBanner(roomId: String, userKey: String): Boolean {
        val cleanKey = "${roomId.trim()}_${userKey.trim().ifBlank { "anon" }}"
        val now = System.currentTimeMillis()
        val prev = entryBannerLastShownAt[cleanKey]
        if (prev != null && (now - prev) < entryBannerCooldownMs) {
            return false
        }
        entryBannerLastShownAt[cleanKey] = now
        return true
    }
    private var enteredRoomAtMs: Long = 0L
    private var lastLocalSeatEditAtMs: Long = 0L
    private var knownRemotePresenceIds: Set<String>? = null
    private var lastChatClearedAt: Long = 0L
    private var presenceHeartbeatJob: Job? = null
    private val consumedEntryEventIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val seatWriteSeq = java.util.concurrent.atomic.AtomicLong(0L)

    // Live Signaling mic states (userId -> (isMicOn, isMutedByMod)) so Firestore snapshots never overwrite them.
    @Volatile
    private var signalMicStatesByUserId: Map<String, Pair<Boolean, Boolean>> = emptyMap()

    // Live Signaling seat occupancy (seatNumber -> RoomParticipant) so sit/leave syncs instantly across devices.
    @Volatile
    private var signalSeatOccupantsBySeat: Map<Int, RoomParticipant> = emptyMap()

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
        val visibleVipLevel = if (currentUser.vipHideBadge) 0 else currentUser.vipLevel
        val resolvedWealthLevel = currentUser.level.coerceIn(0, 200)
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
            isMicOn = false,
            vipLevel = visibleVipLevel,
            cardSkinId = currentUser.equippedProfileCardId,
            wealthLevel = resolvedWealthLevel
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
        val showLocalBanner = shouldShowEntryBanner(room.id, authUid.ifBlank { myUid })
        val entryBanner = if (showLocalBanner) {
            RoomEntryBannerEvent(
                id = System.nanoTime(),
                userId = LOCAL_USER_ID,
                userName = myName,
                avatarIndex = currentUser.avatarIndex,
                avatarUrl = currentUser.avatarUrl,
                frameId = currentUser.equippedFrameId,
                entryEffectId = currentUser.equippedEntryId,
                vipLevel = visibleVipLevel,
                wealthLevel = resolvedWealthLevel
            )
        } else null

        val initialJoinedMembers = buildSet {
            if (isLocalOwner) add(LOCAL_USER_ID)
            addAll(savedAdmins)
            addAll(savedJoinedMembers)
        }
        val mergedSavedMembers = (savedMembers + listOfNotNull(
            if (isLocalOwner || initialJoinedMembers.contains(LOCAL_USER_ID)) meParticipant else null
        )).distinctBy { it.userId }

        val cleanInitialRoom = room.copy(
            activeMusicTitle = "",
            activeMusicArtist = "",
            isMusicActive = false,
            musicStartedBy = "",
            musicStartedByUid = ""
        )

        val newState = RoomSessionState(
            room = cleanInitialRoom,
            seats = seats,
            audience = initialAudience,
            messages = initialMessages,
            adminIds = savedAdmins,
            blockedUsers = savedBlocked,
            joinedMemberIds = initialJoinedMembers,
            savedMembers = mergedSavedMembers,
            entryBannerQueue = listOfNotNull(entryBanner),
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
        myVipLevel = visibleVipLevel
        myWealthLevel = resolvedWealthLevel
        myCardSkinId = currentUser.equippedProfileCardId
        enteredRoomAtMs = System.currentTimeMillis()
        lastLocalSeatEditAtMs = 0L
        knownRemotePresenceIds = null
        lastChatClearedAt = 0L
        consumedEntryEventIds.clear()
        seatWriteSeq.incrementAndGet()
        signalMicStatesByUserId = emptyMap()
        signalSeatOccupantsBySeat = emptyMap()

        _session.value = newState
        // Only persist moderation to Firestore if our own membership isn't already saved,
        // NOT blindly on every room entry (re-writes room + all members + blocked docs).
        if (!savedMembers.any { it.userId == LOCAL_USER_ID }) {
            persistModeration(newState)
        }
        val channelUid = myUid.toIntOrNull() ?: 0
        val roomChannelName = room.id.ifBlank { room.uid.trim() }
        voiceEngine.joinChannel(
            channelName = roomChannelName,
            localUid = channelUid,
            localParticipantId = LOCAL_USER_ID,
            initialBroadcaster = isLocalOwner,
            initialMicOn = false
        )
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
            val initialEntryUrl: String? = run {
                val fromProfile = currentUser.equippedEntryUrl.trim()
                val fromCatalog = ProfileStoreData.entryUrlForId(currentUser.equippedEntryId).orEmpty()
                val fromVip = if (currentUser.vipLevel > 0) ProfileStoreData.vipEntryUrlFor(currentUser.vipLevel).orEmpty() else ""
                fromProfile.ifBlank { fromCatalog }.ifBlank { fromVip }.ifBlank { null }
            }
            val pattiUrl = ProfileStoreData.shopItemById(currentUser.equippedGiftPattiId)?.frameAssetName

            fun emitLocalEntry(resolvedUrl: String?): RoomEntryEvent {
                val entryMediaType = normalizeEntryMediaType(resolvedUrl, currentUser.equippedEntryType)
                val nowMs = System.currentTimeMillis()
                val event = RoomEntryEvent(
                    id = "entry_${authUid.ifBlank { myUid }}_${nowMs}_${System.nanoTime() % 10000L}",
                    roomId = room.id,
                    userId = myNetworkId,
                    userName = myName,
                    username = myUsername,
                    numericUid = myUid,
                    avatarUrl = currentUser.avatarUrl,
                    avatarIndex = currentUser.avatarIndex,
                    frameId = currentUser.equippedFrameId,
                    giftPattiUrl = pattiUrl,
                    entryUrl = resolvedUrl,
                    entryMediaType = entryMediaType.ifBlank { null },
                    level = currentUser.level,
                    createdAt = nowMs,
                    vipLevel = visibleVipLevel
                )
                android.util.Log.d(
                    "AuraEntryEvent",
                    "enterRoom entry: equippedEntryId=${currentUser.equippedEntryId}, " +
                        "equippedEntryUrl=${currentUser.equippedEntryUrl}, " +
                        "equippedEntryType=${currentUser.equippedEntryType}, " +
                        "normalizedEntryMediaType=$entryMediaType, " +
                        "finalEvent=[id=${event.id}, roomId=${event.roomId}, userId=${event.userId}, " +
                        "userName=${event.userName}, numericUid=${event.numericUid}, " +
                        "frameId=${event.frameId}, entryUrl=${event.entryUrl}, " +
                        "entryMediaType=${event.entryMediaType}]"
                )
                if (resolvedUrl != null && entryMediaType == "mp4") {
                    com.auralive.app.ui.components.RoomEntryVideoPrefetcher.prefetch(appContext, resolvedUrl)
                }
                // Apni entry khud ko turant dikhao (presence/RTM ka intezaar nahi).
                _session.value?.let { latest ->
                    if (latest.room.id == room.id) {
                        _session.value = latest.copy(
                            entryEvents = (latest.entryEvents + event).distinctBy { it.id }
                        )
                    }
                }
                return event
            }

            val immediateEvent = if (initialEntryUrl != null || currentUser.equippedEntryId.isNullOrBlank()) {
                emitLocalEntry(initialEntryUrl)
            } else {
                null
            }
            scope.launch {
                launch {
                    FirebaseRoomRepository.joinRoomPresence(
                        context = appContext,
                        roomId = room.id,
                        participant = meParticipant,
                        networkId = myNetworkId,
                        entryEffectId = currentUser.equippedEntryId,
                        vipLevel = visibleVipLevel
                    )
                }
                val finalEvent = immediateEvent ?: run {
                    ProfileStoreData.ensureRemoteCatalogLoaded()
                    val catalogUrl = ProfileStoreData.entryUrlForId(currentUser.equippedEntryId)
                    emitLocalEntry(catalogUrl)
                }
                val signalPayload = org.json.JSONObject().apply {
                    put("eventId", finalEvent.id)
                    put("numericUid", finalEvent.numericUid)
                    put("userName", finalEvent.userName)
                    put("username", finalEvent.username)
                    put("avatarUrl", finalEvent.avatarUrl)
                    put("avatarIndex", finalEvent.avatarIndex)
                    put("frameId", finalEvent.frameId.orEmpty())
                    put("entryUrl", finalEvent.entryUrl.orEmpty())
                    put("entryType", finalEvent.entryMediaType.orEmpty())
                    put("giftPattiUrl", finalEvent.giftPattiUrl.orEmpty())
                    put("vipLevel", finalEvent.vipLevel)
                    put("level", finalEvent.level)
                    put("entryChatText", entryChatText)
                }
                val ready = com.auralive.app.audio.AuraSignalingManager.awaitReadyForRoom(room.id)
                if (!ready) {
                    android.util.Log.w("AuraEntryEvent", "RTM not ready within timeout for room=${room.id}, attempting publish anyway")
                }
                com.auralive.app.audio.AuraSignalingManager.publish(
                    type = "entry",
                    payload = signalPayload,
                    roomId = room.id,
                    eventIdOverride = finalEvent.id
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
        val mySeatOcc = mySeatedNum?.let { n -> currentSession.seats.firstOrNull { it.seatNumber == n }?.occupant }
        val netId = myNetworkId
        val listenerToRemove = liveRoomListener
        val ctx = appContext

        // Clear UI & local state immediately so navigation back to HomeScreen never stalls.
        voiceEngine.setMicEnabled(false)
        liveRoomListener = null
        observingRoomId = null
        knownRemotePresenceIds = null
        signalMicStatesByUserId = emptyMap()
        signalSeatOccupantsBySeat = emptyMap()
        consumedEntryEventIds.clear()
        seatWriteSeq.incrementAndGet()
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        _session.value = null

        scope.launch(Dispatchers.IO + NonCancellable) {
            if (closingRoomId != null && mySeatedNum != null && mySeatOcc != null) {
                runCatching {
                    broadcastSeatState(
                        roomId = closingRoomId,
                        action = "leave",
                        seatNumber = mySeatedNum,
                        participant = mySeatOcc
                    )
                }
            }
            if (ctx != null && listenerToRemove != null) {
                FirebaseRoomRepository.removeLiveRoomObserver(ctx, listenerToRemove)
            }
            runCatching { voiceEngine.leaveChannel() }
            if (ctx != null && closingRoomId != null && netId.isNotBlank()) {
                runCatching {
                    FirebaseRoomRepository.leaveRoomPresence(
                        context = ctx,
                        roomId = closingRoomId,
                        networkId = netId,
                        seatedNumber = mySeatedNum
                    )
                }
            }
        }
    }

    fun disposeListeners() {
        val closingRoomId = observingRoomId ?: _session.value?.room?.id
        if (appContext != null && liveRoomListener != null) {
            FirebaseRoomRepository.removeLiveRoomObserver(appContext, liveRoomListener)
        }
        liveRoomListener = null
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        if (closingRoomId == null) {
            observingRoomId = null
        }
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
        signalSeatOccupantsBySeat = (signalSeatOccupantsBySeat.filterValues { it.userId != LOCAL_USER_ID }) +
            (seatNumber to updatedOccupant)
        _session.value = next
        voiceEngine.setBroadcasterRole(true)
        voiceEngine.setMicEnabled(keepMicOn)
        syncVoiceSpeakers(next)
        broadcastSeatState(
            roomId = current.room.id,
            action = "sit",
            seatNumber = seatNumber,
            participant = updatedOccupant,
            previousSeatNumber = prevSeatNumber
        )
        if (appContext != null && myNetworkId.isNotBlank()) {
            val isModOrOwner = myRole == RoomRole.OWNER || myRole == RoomRole.ADMIN
            val mySeq = seatWriteSeq.incrementAndGet()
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
                if (outcome is SeatTransactionOutcome.Success) {
                    com.auralive.app.data.QuotaGuard.recordSuccess()
                } else {
                    val isPermissionOrQuotaExhausted = outcome is SeatTransactionOutcome.Failed &&
                        (outcome.message.contains("RESOURCE_EXHAUSTED", true) ||
                            outcome.message.contains("quota", true) ||
                            outcome.message.contains("Permission denied", true))
                    val isTransientRetryable = outcome is SeatTransactionOutcome.Failed &&
                        !isPermissionOrQuotaExhausted &&
                        (outcome.message.contains("UNAVAILABLE", true) ||
                            outcome.message.contains("ABORTED", true) ||
                            outcome.message.contains("DEADLINE_EXCEEDED", true) ||
                            outcome.message.contains("network", true))
                    when {
                        isTransientRetryable -> {
                            android.util.Log.w(
                                "AuraSeat",
                                "Seat write transient failure, retrying fast: ${outcome.message}"
                            )
                            lastLocalSeatEditAtMs = System.currentTimeMillis()
                            var retryOutcome: SeatTransactionOutcome = outcome
                            val retryDelays = longArrayOf(700L, 1800L)
                            for (waitMs in retryDelays) {
                                kotlinx.coroutines.delay(waitMs)
                                // Idempotency guard: abort stale retry if user moved/left seat or room.
                                if (seatWriteSeq.get() != mySeq ||
                                    _session.value?.room?.id != current.room.id ||
                                    _session.value?.seatNumberOf(LOCAL_USER_ID) != seatNumber
                                ) {
                                    return@launch
                                }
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
                            }
                            if (retryOutcome is SeatTransactionOutcome.Failed &&
                                seatWriteSeq.get() == mySeq &&
                                _session.value?.room?.id == current.room.id &&
                                _session.value?.seatNumberOf(LOCAL_USER_ID) == seatNumber
                            ) {
                                val retryQuotaOrPerm = retryOutcome.message.contains("RESOURCE_EXHAUSTED", true) ||
                                    retryOutcome.message.contains("quota", true) ||
                                    retryOutcome.message.contains("Permission denied", true)
                                if (!retryQuotaOrPerm) {
                                    // Direct offline-capable set so Firestore syncs without transaction aborts.
                                    FirebaseRoomRepository.writeSeatOccupant(
                                        context = appContext,
                                        roomId = current.room.id,
                                        seatNumber = seatNumber,
                                        occupant = updatedOccupant,
                                        networkUserId = myNetworkId
                                    )
                                }
                                com.auralive.app.data.QuotaGuard.recordFailure(
                                    IllegalStateException(retryOutcome.message)
                                )
                            }
                            lastLocalSeatEditAtMs = System.currentTimeMillis()
                        }
                        isPermissionOrQuotaExhausted -> {
                            com.auralive.app.data.QuotaGuard.recordFailure(
                                IllegalStateException((outcome as SeatTransactionOutcome.Failed).message)
                            )
                        }
                        outcome is SeatTransactionOutcome.SeatFull ||
                            outcome is SeatTransactionOutcome.SeatLocked -> {
                            signalSeatOccupantsBySeat = signalSeatOccupantsBySeat - seatNumber
                            broadcastSeatState(
                                roomId = current.room.id,
                                action = "leave",
                                seatNumber = seatNumber,
                                participant = updatedOccupant
                            )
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
                            if (failed != null && !com.auralive.app.audio.AuraSignalingManager.isConnected.value) {
                                onSeatAlert(failed.message)
                            }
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
        seatWriteSeq.incrementAndGet()
        signalMicStatesByUserId = signalMicStatesByUserId - LOCAL_USER_ID
        signalSeatOccupantsBySeat = signalSeatOccupantsBySeat.filterValues { it.userId != LOCAL_USER_ID }
        _session.value = next
        voiceEngine.setMicEnabled(false)
        voiceEngine.setBroadcasterRole(false)
        syncVoiceSpeakers(next)
        broadcastSeatState(
            roomId = current.room.id,
            action = "leave",
            seatNumber = seat.seatNumber,
            participant = me
        )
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
                }
                val latestForInvite = _session.value
                if (latestForInvite != null && latestForInvite.room.id == current.room.id) {
                    _session.value = latestForInvite.copy(
                        messages = (latestForInvite.messages + inviteNotice).takeLast(90)
                    )
                }
                publishSignalChatMessage(current.room.id, inviteNotice)
            }
        }
        return runtimeStr("${user.name} joined Seat $seatNumber", "${user.name} सीट $seatNumber पर आ गए")
    }

    fun toggleMyMic(): String? {
        val current = _session.value ?: return null
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
            ?: return runtimeStr("Take an empty seat first", "पहले किसी खाली सीट पर बैठें")
        val me = mySeat.occupant ?: return null

        if (me.isMutedByMod && current.roleOf(LOCAL_USER_ID) != RoomRole.OWNER) {
            return runtimeStr(
                "Owner/Admin muted your mic. Wait for permission to unmute.",
                "ओनर/एडमिन ने आपका माइक बंद किया है, इजाज़त के बिना नहीं खुल सकता"
            )
        }

        if (!me.isMicOn && (current.room.micPermission == "Host Approved" || current.room.micPermission == "Sirf Owner/Admin ki Ijazat se") && current.roleOf(LOCAL_USER_ID) == RoomRole.MEMBER) {
            return runtimeStr(
                "Owner/Admin approval is required to unmute",
                "माइक चालू करने के लिए ओनर/एडमिन की अनुमति चाहिए"
            )
        }

        val newMicState = !me.isMicOn
        val updatedMe = me.copy(isMicOn = newMicState, isMutedByMod = false)
        signalMicStatesByUserId = signalMicStatesByUserId + (LOCAL_USER_ID to (newMicState to false))
        val updatedSeats = current.seats.map { seat ->
            if (seat.seatNumber == mySeat.seatNumber) {
                seat.copy(occupant = updatedMe)
            } else {
                seat
            }
        }
        val next = current.copy(seats = updatedSeats)
        _session.value = next
        voiceEngine.setMicEnabled(newMicState)
        syncVoiceSpeakers(next)
        // Ephemeral Agora Signaling broadcast (0 Firestore writes).
        val signalPayload = org.json.JSONObject().apply {
            put("roomId", current.room.id)
            put("action", "self_toggle")
            put("uid", myNumericUid)
            put("networkId", myNetworkId)
            put("seatNumber", mySeat.seatNumber)
            put("isMicOn", newMicState)
            put("isMutedByMod", false)
        }
        com.auralive.app.audio.AuraSignalingManager.publish("mic_state", signalPayload, current.room.id)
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
        signalSeatOccupantsBySeat = signalSeatOccupantsBySeat.filterValues { it.userId != targetUserId }
        signalMicStatesByUserId = signalMicStatesByUserId - targetUserId
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            seatWriteSeq.incrementAndGet()
            voiceEngine.setMicEnabled(false)
            voiceEngine.setBroadcasterRole(false)
        }
        syncVoiceSpeakers(next)
        broadcastSeatState(
            roomId = current.room.id,
            action = "remove",
            seatNumber = seat.seatNumber,
            participant = target
        )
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
        val newMuted = !target.isMutedByMod
        signalMicStatesByUserId = signalMicStatesByUserId + (targetUserId to (false to newMuted))
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant
            if (occ?.userId == targetUserId) {
                seat.copy(
                    occupant = occ.copy(
                        isMicOn = false,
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
                    runtimeStr("${target.name} can now open mic", "${target.name} अब माइक खोल सकते हैं")
                }
            )
        )
        _session.value = next
        if (targetUserId == LOCAL_USER_ID) {
            if (newMuted) voiceEngine.setMicEnabled(false)
        } else {
            val remoteAgoraUid = target.uid.toIntOrNull() ?: 0
            voiceEngine.muteRemoteUser(remoteAgoraUid, newMuted)
            val actorName = current.findParticipant(LOCAL_USER_ID)?.name ?: "Owner"
            val actorRole = current.roleOf(LOCAL_USER_ID).name
            val signalPayload = org.json.JSONObject().apply {
                put("roomId", current.room.id)
                put("action", if (newMuted) "mod_mute" else "mod_unmute")
                put("uid", target.uid)
                put("networkId", targetUserId)
                put("targetUid", target.uid)
                put("targetNetworkId", targetUserId)
                put("seatNumber", targetSeat?.seatNumber ?: -1)
                put("isMicOn", false)
                put("isMutedByMod", newMuted)
                put("actorName", actorName)
                put("actorRole", actorRole)
            }
            com.auralive.app.audio.AuraSignalingManager.publish("mic_state", signalPayload, current.room.id)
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
        val updatedMicMap = signalMicStatesByUserId.toMutableMap()
        val updatedSeats = current.seats.map { seat ->
            val occ = seat.occupant
            if (occ != null && occ.role != RoomRole.OWNER) {
                updatedMicMap[occ.userId] = false to true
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
        signalMicStatesByUserId = updatedMicMap
        val next = current.copy(
            seats = updatedSeats,
            messages = current.messages + systemMessage(
                runtimeStr("All mics muted", "सभी के माइक एक साथ बंद कर दिए गए")
            )
        )
        _session.value = next
        syncVoiceSpeakers(next)
        val actorName = current.findParticipant(LOCAL_USER_ID)?.name ?: "Owner"
        val actorRole = current.roleOf(LOCAL_USER_ID).name
        val signalPayload = org.json.JSONObject().apply {
            put("roomId", current.room.id)
            put("action", "mod_mute_all")
            put("actorName", actorName)
            put("actorRole", actorRole)
        }
        com.auralive.app.audio.AuraSignalingManager.publish("mic_state", signalPayload, current.room.id)
    }

    /**
     * Applies mic status updates received via Agora Signaling (0 Firestore writes).
     * Returns an optional alert string to show the local user (e.g. muted by Owner).
     */
    fun applySignalMicState(payload: org.json.JSONObject): String? {
        val current = _session.value ?: return null
        val roomId = payload.optString("roomId", current.room.id)
        if (roomId != current.room.id) return null

        val action = payload.optString("action", "self_toggle")
        val actorName = payload.optString("actorName").ifBlank { "Owner" }
        val actorRole = payload.optString("actorRole", "OWNER")
        val actorLabel = if (actorRole.equals("ADMIN", true)) "Admin" else "Owner"

        if (action == "mod_mute_all") {
            val updatedMicMap = signalMicStatesByUserId.toMutableMap()
            var localWasMuted = false
            val updatedSeats = current.seats.map { seat ->
                val occ = seat.occupant
                if (occ != null && occ.role != RoomRole.OWNER) {
                    updatedMicMap[occ.userId] = false to true
                    if (occ.userId == LOCAL_USER_ID) {
                        voiceEngine.setMicEnabled(false)
                        localWasMuted = true
                    } else {
                        val remoteAgoraUid = occ.uid.trim().toIntOrNull() ?: 0
                        voiceEngine.muteRemoteUser(remoteAgoraUid, true)
                    }
                    seat.copy(occupant = occ.copy(isMicOn = false, isMutedByMod = true))
                } else {
                    seat
                }
            }
            signalMicStatesByUserId = updatedMicMap
            val next = current.copy(seats = updatedSeats)
            _session.value = next
            syncVoiceSpeakers(next)
            return if (localWasMuted) {
                runtimeStr(
                    "$actorLabel ($actorName) muted your mic",
                    "$actorLabel ($actorName) ने आपका माइक बंद कर दिया है"
                )
            } else null
        }

        val targetUid = payload.optString("targetUid", payload.optString("uid")).trim()
        val targetNetId = payload.optString("targetNetworkId", payload.optString("networkId")).trim()
        val isMicOn = payload.optBoolean("isMicOn", false)
        val isMutedByMod = payload.optBoolean("isMutedByMod", false)

        val matchedSeat = current.seats.firstOrNull { seat ->
            val occ = seat.occupant ?: return@firstOrNull false
            (targetUid.isNotBlank() && occ.uid.trim() == targetUid) ||
                (targetNetId.isNotBlank() && (occ.userId == targetNetId ||
                    (targetNetId == myNetworkId && occ.userId == LOCAL_USER_ID)))
        } ?: return null

        val targetOcc = matchedSeat.occupant ?: return null
        val effectiveMicOn = if (isMutedByMod) false else isMicOn
        signalMicStatesByUserId = signalMicStatesByUserId + (targetOcc.userId to (effectiveMicOn to isMutedByMod))

        val updatedSeats = current.seats.map { seat ->
            if (seat.seatNumber == matchedSeat.seatNumber && seat.occupant != null) {
                seat.copy(
                    occupant = seat.occupant.copy(
                        isMicOn = effectiveMicOn,
                        isMutedByMod = isMutedByMod
                    )
                )
            } else seat
        }
        val next = current.copy(seats = updatedSeats)
        _session.value = next

        var alertMsg: String? = null
        if (targetOcc.userId == LOCAL_USER_ID) {
            if (isMutedByMod) {
                voiceEngine.setMicEnabled(false)
                if (action == "mod_mute") {
                    alertMsg = runtimeStr(
                        "$actorLabel ne aapka mic band kar diya hai",
                        "$actorLabel ने आपका माइक बंद कर दिया है"
                    )
                }
            } else if (action == "mod_unmute") {
                alertMsg = runtimeStr(
                    "$actorLabel ne mic kholne ki ijazat de di hai",
                    "$actorLabel ने माइक खोलने की इजाज़त दे दी है"
                )
            }
        } else {
            val remoteAgoraUid = targetOcc.uid.trim().toIntOrNull() ?: 0
            voiceEngine.muteRemoteUser(remoteAgoraUid, isMutedByMod)
        }
        syncVoiceSpeakers(next)
        return alertMsg
    }

    /** Broadcasts seat occupancy change via Agora Signaling so all devices update seats immediately. */
    private fun broadcastSeatState(
        roomId: String,
        action: String,
        seatNumber: Int,
        participant: RoomParticipant,
        previousSeatNumber: Int? = null
    ) {
        if (roomId.isBlank()) return
        val netId = if (participant.userId == LOCAL_USER_ID) myNetworkId else participant.userId
        val payload = org.json.JSONObject().apply {
            put("roomId", roomId)
            put("action", action)
            put("seatNumber", seatNumber)
            put("previousSeatNumber", previousSeatNumber ?: -1)
            put("userId", netId)
            put("uid", participant.uid)
            put("name", participant.name)
            put("username", participant.username)
            put("avatarIndex", participant.avatarIndex)
            put("avatarUrl", participant.avatarUrl)
            put("frameId", participant.frameId.orEmpty())
            put("bubbleId", participant.bubbleId.orEmpty())
            put("role", participant.role.name)
            put("isMicOn", participant.isMicOn && !participant.isMutedByMod)
            put("isMutedByMod", participant.isMutedByMod)
            put("vipLevel", participant.vipLevel)
            put("wealthLevel", participant.wealthLevel)
            put("cardSkinId", participant.cardSkinId.orEmpty())
        }
        com.auralive.app.audio.AuraSignalingManager.publish("seat_state", payload, roomId)
    }

    /** Replies with current seat (or audience presence) so newly joined devices see every seated user. */
    fun publishMySeatStateIfSeated() {
        val current = _session.value ?: return
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID }
        if (mySeat != null && mySeat.occupant != null) {
            broadcastSeatState(
                roomId = current.room.id,
                action = "sync_reply",
                seatNumber = mySeat.seatNumber,
                participant = mySeat.occupant
            )
            return
        }
        val meAud = current.findParticipant(LOCAL_USER_ID) ?: return
        broadcastSeatState(
            roomId = current.room.id,
            action = "audience_here",
            seatNumber = -1,
            participant = meAud
        )
    }

    /** Applies remote seat take/leave/sync events received over Agora Signaling (0 Firestore writes). */
    private fun resolveSignalUserId(rawUserId: String, uid: String = ""): String = if (
        (myNetworkId.isNotBlank() && rawUserId == myNetworkId) ||
        (myNumericUid.isNotBlank() && (uid == myNumericUid || rawUserId == myNumericUid))
    ) LOCAL_USER_ID else rawUserId

    fun applySignalSeatState(payload: org.json.JSONObject): String? {
        val current = _session.value ?: return null
        val roomId = payload.optString("roomId", current.room.id)
        if (roomId != current.room.id) return null

        val action = payload.optString("action")
        val rawUserId = payload.optString("userId").trim()
        val uid = payload.optString("uid").trim()
        if (rawUserId.isBlank() && uid.isBlank()) return null

        val mappedId = resolveSignalUserId(rawUserId, uid)

        val roleStr = payload.optString("role")
        val parsedRole = RoomRole.entries.firstOrNull { it.name == roleStr } ?: current.roleOf(mappedId)
        val name = payload.optString("name").ifBlank { "User" }
        val username = payload.optString("username").ifBlank {
            FirebaseRoomRepository.deriveUsername("", name, uid)
        }
        val avatarIndex = payload.optInt("avatarIndex", 0)
        val avatarUrl = payload.optString("avatarUrl")
        val frameId = payload.optString("frameId").ifBlank { null }
        val bubbleId = payload.optString("bubbleId").ifBlank { null }
        val sigMic = signalMicStatesByUserId[mappedId]
        val payloadMuted = payload.optBoolean("isMutedByMod", false)
        val payloadMicOn = if (payloadMuted) false else payload.optBoolean("isMicOn", false)
        val payloadVipLevel = payload.optInt("vipLevel", 0).coerceIn(0, 7)
        val payloadWealthLevel = payload.optInt("wealthLevel", 0).coerceIn(0, 200)
        val payloadCardSkinId = if (payload.has("cardSkinId")) payload.optString("cardSkinId", "") else null

        if (action == "audience_here") {
            if (mappedId == LOCAL_USER_ID) return null
            if (current.seats.any { it.occupant?.userId == mappedId }) return null
            val audP = RoomParticipant(
                userId = mappedId,
                name = name,
                username = username,
                uid = uid,
                avatarIndex = avatarIndex,
                avatarUrl = avatarUrl,
                frameId = frameId,
                bubbleId = bubbleId,
                role = parsedRole,
                isMicOn = false,
                vipLevel = payloadVipLevel,
                cardSkinId = payloadCardSkinId,
                wealthLevel = payloadWealthLevel
            )
            val updatedAudience = (listOf(audP) + current.audience.filterNot { it.userId == mappedId })
                .distinctBy { it.userId }
            val next = current.copy(
                audience = updatedAudience,
                room = current.room.copy(
                    listenerCount = (current.seats.count { it.occupant != null } + updatedAudience.size)
                        .coerceAtLeast(1).toString()
                )
            )
            _session.value = next
            return null
        }

        val seatNumber = payload.optInt("seatNumber", -1)
        if (action == "sit" || action == "sync_reply") {
            if (seatNumber <= 0 || seatNumber > current.seats.size) return null
            if (mappedId == LOCAL_USER_ID && action == "sit") return null
            val existingOcc = current.findParticipant(mappedId)
            val isMuted = sigMic?.second ?: existingOcc?.isMutedByMod ?: payloadMuted
            val isMicOn = if (isMuted) false else (sigMic?.first ?: payloadMicOn)
            val occ = RoomParticipant(
                userId = mappedId,
                name = name,
                username = username,
                uid = uid,
                avatarIndex = avatarIndex,
                avatarUrl = avatarUrl,
                frameId = frameId,
                bubbleId = bubbleId,
                role = parsedRole,
                isMicOn = isMicOn,
                isMutedByMod = isMuted,
                activeEmojiUrl = existingOcc?.activeEmojiUrl,
                activeEmojiType = existingOcc?.activeEmojiType,
                activeEmojiAt = existingOcc?.activeEmojiAt ?: 0L,
                lastSeenAt = System.currentTimeMillis(),
                vipLevel = maxOf(payloadVipLevel, existingOcc?.vipLevel ?: 0),
                cardSkinId = payloadCardSkinId ?: existingOcc?.cardSkinId,
                wealthLevel = maxOf(payloadWealthLevel, existingOcc?.wealthLevel ?: 0)
            )
            signalSeatOccupantsBySeat = (signalSeatOccupantsBySeat.filterValues { it.userId != mappedId }) +
                (seatNumber to occ)
            val updatedSeats = current.seats.map { seat ->
                when {
                    seat.seatNumber == seatNumber -> seat.copy(occupant = occ, isLocked = false)
                    seat.occupant?.userId == mappedId -> seat.copy(occupant = null)
                    else -> seat
                }
            }
            val updatedAudience = current.audience.filterNot { it.userId == mappedId }
            val next = current.copy(
                seats = updatedSeats,
                audience = updatedAudience,
                room = current.room.copy(
                    listenerCount = (updatedSeats.count { it.occupant != null } + updatedAudience.size)
                        .coerceAtLeast(1).toString()
                )
            )
            _session.value = next
            syncVoiceSpeakers(next)
            return null
        }

        if (action == "leave" || action == "remove") {
            signalSeatOccupantsBySeat = signalSeatOccupantsBySeat.filterValues { it.userId != mappedId }
            signalMicStatesByUserId = signalMicStatesByUserId - mappedId
            val vacatedOcc = current.findParticipant(mappedId)?.copy(isMicOn = false, isMutedByMod = false)
                ?: RoomParticipant(
                    userId = mappedId,
                    name = name,
                    username = username,
                    uid = uid,
                    avatarIndex = avatarIndex,
                    avatarUrl = avatarUrl,
                    frameId = frameId,
                    bubbleId = bubbleId,
                    role = parsedRole,
                    isMicOn = false,
                    vipLevel = payloadVipLevel,
                    cardSkinId = payloadCardSkinId,
                    wealthLevel = payloadWealthLevel
                )
            val updatedSeats = current.seats.map { seat ->
                if (seat.occupant?.userId == mappedId || (seat.seatNumber == seatNumber && seat.occupant?.uid == uid)) {
                    seat.copy(occupant = null)
                } else seat
            }
            val updatedAudience = if (mappedId == LOCAL_USER_ID && action == "leave") {
                current.audience
            } else {
                (listOf(vacatedOcc) + current.audience.filterNot { it.userId == mappedId }).distinctBy { it.userId }
            }
            val musicOwner = current.room.musicStartedByUid.trim()
            val musicOwnerLeftSeat = current.room.activeMusicTitle.isNotBlank() &&
                musicOwner.isNotBlank() &&
                (musicOwner == rawUserId || musicOwner == uid || resolveSignalUserId(musicOwner) == mappedId)
            val updatedRoom = current.room.copy(
                listenerCount = (updatedSeats.count { it.occupant != null } + updatedAudience.size)
                    .coerceAtLeast(1).toString(),
                activeMusicTitle = if (musicOwnerLeftSeat) "" else current.room.activeMusicTitle,
                activeMusicArtist = if (musicOwnerLeftSeat) "" else current.room.activeMusicArtist,
                isMusicActive = if (musicOwnerLeftSeat) false else current.room.isMusicActive,
                musicStartedBy = if (musicOwnerLeftSeat) "" else current.room.musicStartedBy,
                musicStartedByUid = if (musicOwnerLeftSeat) "" else current.room.musicStartedByUid
            )
            val next = current.copy(
                seats = updatedSeats,
                audience = updatedAudience,
                room = updatedRoom
            )
            _session.value = next
            if (mappedId == LOCAL_USER_ID && action == "remove") {
                voiceEngine.setMicEnabled(false)
                voiceEngine.setBroadcasterRole(false)
                syncVoiceSpeakers(next)
                return runtimeStr("You were removed from the seat", "आपको सीट से हटा दिया गया")
            }
            syncVoiceSpeakers(next)
        }
        return null
    }

    /** Replies to a new joiner's state request with this device's live mic state if seated. */
    fun publishMyMicStateIfSeated() {
        val current = _session.value ?: return
        val mySeat = current.seats.firstOrNull { it.occupant?.userId == LOCAL_USER_ID } ?: return
        val me = mySeat.occupant ?: return
        if (!me.isMicOn && !me.isMutedByMod) return
        val payload = org.json.JSONObject().apply {
            put("roomId", current.room.id)
            put("action", "sync_reply")
            put("uid", myNumericUid)
            put("networkId", myNetworkId)
            put("seatNumber", mySeat.seatNumber)
            put("isMicOn", me.isMicOn && !me.isMutedByMod)
            put("isMutedByMod", me.isMutedByMod)
        }
        com.auralive.app.audio.AuraSignalingManager.publish("mic_state", payload, current.room.id)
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
        val nextRoom = current.room.copy(
            wallpaperUrl = remoteRoom.wallpaperUrl
        )
        if (nextRoom == current.room) return
        _session.value = current.copy(room = nextRoom)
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
        val prevMe = current.findParticipant(LOCAL_USER_ID)
        val effectiveVip = if (profile.vipHideBadge) 0 else profile.vipLevel
        val resolvedWealthLevel = profile.level.coerceIn(0, 200)
        val profileChanged = prevMe == null ||
            prevMe.name != cleanName ||
            (profile.username.isNotBlank() && prevMe.username != profile.username) ||
            (profile.uid.isNotBlank() && prevMe.uid != profile.uid) ||
            prevMe.avatarIndex != profile.avatarIndex ||
            prevMe.avatarUrl != profile.avatarUrl ||
            prevMe.frameId != profile.equippedFrameId ||
            prevMe.bubbleId != profile.equippedBubbleId ||
            prevMe.cardSkinId != profile.equippedProfileCardId ||
            myEntryEffectId != profile.equippedEntryId ||
            myVipLevel != effectiveVip ||
            myWealthLevel != resolvedWealthLevel
        fun patch(p: RoomParticipant): RoomParticipant =
            if (p.userId == LOCAL_USER_ID) {
                p.copy(
                    name = cleanName,
                    username = profile.username.ifBlank { p.username },
                    uid = profile.uid.ifBlank { p.uid },
                    avatarIndex = profile.avatarIndex,
                    avatarUrl = profile.avatarUrl,
                    frameId = profile.equippedFrameId,
                    bubbleId = profile.equippedBubbleId,
                    vipLevel = effectiveVip,
                    cardSkinId = profile.equippedProfileCardId,
                    wealthLevel = resolvedWealthLevel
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
        val effectiveVipNow = if (profile.vipHideBadge) 0 else profile.vipLevel
        myEntryEffectId = profile.equippedEntryId
        myVipLevel = effectiveVipNow
        myWealthLevel = resolvedWealthLevel
        myCardSkinId = profile.equippedProfileCardId
        if (profileChanged && appContext != null && myNetworkId.isNotBlank()) {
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
                        vipLevel = effectiveVipNow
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
            gift.mediaType == com.auralive.app.data.GiftMediaType.IMAGE ||
            gift.mediaType == com.auralive.app.data.GiftMediaType.MP4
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
        _session.value = current.copy(messages = (current.messages + giftMsg).takeLast(90))
        publishSignalChatMessage(current.room.id, giftMsg)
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
    fun appendSignalEntry(event: RoomEntryEvent, entryChatText: String = "") {
        val current = _session.value ?: return
        if (current.room.id != event.roomId) return
        val normalizedMediaType = normalizeEntryMediaType(event.entryUrl, event.entryMediaType)
        val normalizedEvent = if (normalizedMediaType == event.entryMediaType) {
            event
        } else {
            event.copy(entryMediaType = normalizedMediaType.ifBlank { null })
        }
        if (consumedEntryEventIds.contains(normalizedEvent.id)) return
        if (current.entryEvents.any { it.id == normalizedEvent.id }) return
        val entryUrl = normalizedEvent.entryUrl?.trim().orEmpty()
        if (normalizedMediaType == "mp4" && entryUrl.isNotBlank() && appContext != null) {
            com.auralive.app.ui.components.RoomEntryVideoPrefetcher.prefetch(appContext, entryUrl)
        }
        val enteringId = if (normalizedEvent.userId == myNetworkId || normalizedEvent.numericUid == myNumericUid) {
            LOCAL_USER_ID
        } else normalizedEvent.userId
        val alreadySeated = current.seats.any { it.occupant?.userId == enteringId }
        val updatedAudience = if (!alreadySeated &&
            enteringId.isNotBlank() &&
            enteringId != LOCAL_USER_ID &&
            current.audience.none { it.userId == enteringId }
        ) {
            val enteringParticipant = RoomParticipant(
                userId = enteringId,
                name = normalizedEvent.userName,
                username = normalizedEvent.username.ifBlank {
                    FirebaseRoomRepository.deriveUsername("", normalizedEvent.userName, normalizedEvent.numericUid)
                },
                uid = normalizedEvent.numericUid,
                avatarIndex = normalizedEvent.avatarIndex,
                avatarUrl = normalizedEvent.avatarUrl,
                frameId = normalizedEvent.frameId,
                role = current.roleOf(enteringId),
                isMicOn = false,
                vipLevel = normalizedEvent.vipLevel,
                wealthLevel = normalizedEvent.level.coerceIn(0, 200)
            )
            current.audience + enteringParticipant
        } else {
            current.audience
        }
        val ephemeralEntryChatId = "sys_entry_${normalizedEvent.id}"
        val updatedMessages = if (enteringId != LOCAL_USER_ID &&
            current.messages.none { it.id == ephemeralEntryChatId }
        ) {
            val text = entryChatText.ifBlank {
                runtimeStr(
                    "✨ ${normalizedEvent.userName} entered the room",
                    "✨ ${normalizedEvent.userName} रूम में आए"
                )
            }
            (current.messages + RoomChatMessage(
                id = ephemeralEntryChatId,
                senderName = normalizedEvent.userName,
                text = text,
                isSystem = true
            )).takeLast(90)
        } else {
            current.messages
        }
        val signalBanner = if (enteringId != LOCAL_USER_ID &&
            shouldShowEntryBanner(current.room.id, normalizedEvent.numericUid.ifBlank { enteringId })
        ) {
            RoomEntryBannerEvent(
                id = System.nanoTime(),
                userId = enteringId,
                userName = normalizedEvent.userName,
                avatarIndex = normalizedEvent.avatarIndex,
                avatarUrl = normalizedEvent.avatarUrl,
                frameId = normalizedEvent.frameId,
                entryEffectId = null,
                vipLevel = normalizedEvent.vipLevel,
                wealthLevel = normalizedEvent.level.coerceIn(0, 200)
            )
        } else null
        _session.value = current.copy(
            entryEvents = current.entryEvents + normalizedEvent,
            entryBannerQueue = if (signalBanner != null) current.entryBannerQueue + signalBanner else current.entryBannerQueue,
            audience = updatedAudience,
            messages = updatedMessages,
            room = current.room.copy(
                listenerCount = (current.seats.count { it.occupant != null } + updatedAudience.size)
                    .coerceAtLeast(1).toString()
            )
        )
    }

    /** Marks an entry effect as played/dismissed so minimize or RoomEdit navigation never replays it. */
    fun consumeEntryEvent(eventId: String) {
        if (eventId.isBlank()) return
        consumedEntryEventIds.add(eventId)
        val current = _session.value ?: return
        if (current.entryEvents.none { it.id == eventId }) return
        _session.value = current.copy(
            entryEvents = current.entryEvents.filterNot { it.id == eventId }
        )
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

    /** Appends a local-only system notice into room chat without writing to Firestore or Signaling. */
    fun appendLocalSystemNotice(text: String) {
        val current = _session.value ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val notice = RoomChatMessage(
            id = "local_sys_${System.currentTimeMillis()}_${System.nanoTime()}",
            senderName = "Notice",
            text = clean,
            isSystem = true
        )
        _session.value = current.copy(messages = (current.messages + notice).takeLast(90))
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
        _session.value = current.copy(messages = (current.messages + notice).takeLast(90))
        publishSignalChatMessage(current.room.id, notice)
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
            bubbleId = resolvedBubble,
            vipLevel = meParticipant?.vipLevel ?: myVipLevel,
            wealthLevel = meParticipant?.wealthLevel ?: myWealthLevel,
            senderUserId = myNetworkId,
            senderUid = myNumericUid
        )
        _session.value = current.copy(messages = (current.messages + myMsg).takeLast(90))
        publishSignalChatMessage(current.room.id, myMsg)
    }

    /** Appends an ephemeral live chat/system message received over Agora Signaling (deduped per ID). */
    fun appendSignalChatMessage(
        payload: org.json.JSONObject,
        publisherId: String,
        fallbackEventId: String
    ) {
        val current = _session.value ?: return
        val msgId = payload.optString("messageId").ifBlank { fallbackEventId }
        if (msgId.isBlank()) return
        val senderNetId = payload.optString("senderNetworkId")
        val senderNumUid = payload.optString("senderNumericUid").ifBlank { publisherId }
        val isFromLocal = (senderNetId.isNotBlank() && senderNetId == myNetworkId) ||
            (senderNumUid.isNotBlank() && senderNumUid == myNumericUid)
        if (isFromLocal) return
        if (current.messages.any { it.id == msgId }) return
        val text = payload.optString("text").trim()
        if (text.isEmpty()) return
        val msg = RoomChatMessage(
            id = msgId,
            senderName = payload.optString("senderName").ifBlank { "User" },
            text = text,
            isSystem = payload.optBoolean("isSystem", false),
            isFromMe = false,
            giftIconUrl = payload.optString("giftIconUrl").ifBlank { null },
            giftFallbackEmoji = payload.optString("giftFallbackEmoji").ifBlank { null },
            giftPrefixText = payload.optString("giftPrefixText").ifBlank { null },
            giftSuffixText = payload.optString("giftSuffixText").ifBlank { null },
            bubbleId = payload.optString("bubbleId").ifBlank { null },
            vipLevel = payload.optInt("vipLevel", 0).coerceIn(0, 7),
            wealthLevel = payload.optInt("wealthLevel", 0).coerceIn(0, 200),
            senderUserId = senderNetId,
            senderUid = senderNumUid
        )
        _session.value = current.copy(messages = (current.messages + msg).takeLast(90))
    }

    private fun publishSignalChatMessage(roomId: String, message: RoomChatMessage) {
        val payload = org.json.JSONObject().apply {
            put("roomId", roomId)
            put("messageId", message.id)
            put("senderNetworkId", myNetworkId)
            put("senderNumericUid", myNumericUid)
            put("senderName", message.senderName)
            put("text", message.text)
            put("isSystem", message.isSystem)
            put("bubbleId", message.bubbleId.orEmpty())
            put("vipLevel", message.vipLevel)
            put("wealthLevel", message.wealthLevel)
            put("giftIconUrl", message.giftIconUrl.orEmpty())
            put("giftFallbackEmoji", message.giftFallbackEmoji.orEmpty())
            put("giftPrefixText", message.giftPrefixText.orEmpty())
            put("giftSuffixText", message.giftSuffixText.orEmpty())
        }
        val sentNow = com.auralive.app.audio.AuraSignalingManager.publish(
            type = "chat",
            payload = payload,
            roomId = roomId,
            eventIdOverride = message.id
        )
        if (!sentNow) {
            scope.launch {
                if (observingRoomId == roomId &&
                    com.auralive.app.audio.AuraSignalingManager.awaitReadyForRoom(roomId, 4_000L) &&
                    observingRoomId == roomId
                ) {
                    com.auralive.app.audio.AuraSignalingManager.publish(
                        type = "chat",
                        payload = payload,
                        roomId = roomId,
                        eventIdOverride = message.id
                    )
                }
            }
        }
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
        val showBanner = shouldShowEntryBanner(current.room.id, participant.uid.ifBlank { participant.userId })
        val banner = if (showBanner) {
            RoomEntryBannerEvent(
                id = System.nanoTime(),
                userId = participant.userId,
                userName = cleanName,
                avatarIndex = participant.avatarIndex,
                avatarUrl = participant.avatarUrl,
                frameId = participant.frameId,
                entryEffectId = entryEffectId,
                vipLevel = vipLevel,
                wealthLevel = participant.wealthLevel
            )
        } else null
        _session.value = current.copy(
            messages = current.messages + RoomChatMessage(
                id = "sys_entry_${participant.userId}_${System.nanoTime()}",
                senderName = cleanName,
                text = entryMsgText,
                isSystem = true
            ),
            entryBannerQueue = if (banner != null) current.entryBannerQueue + banner else current.entryBannerQueue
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

        if (snapshot.isBlocked) {
            voiceEngine.setMicEnabled(false)
            voiceEngine.leaveChannel()
            leaveRoom()
            onForcedExit("Ye room admin dwara band kar diya gaya hai")
            return
        }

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
            val hasLocalSignalSeat = signalSeatOccupantsBySeat.values.any { it.userId == LOCAL_USER_ID }
            if (localMeSeat == null && remoteMeSeatEntry != null) {
                voiceEngine.setBroadcasterRole(true)
                voiceEngine.setMicEnabled(false)
            } else if (localMeSeat != null && remoteMeSeatEntry == null && !hasLocalSignalSeat) {
                signalMicStatesByUserId = signalMicStatesByUserId - LOCAL_USER_ID
                voiceEngine.setMicEnabled(false)
                voiceEngine.setBroadcasterRole(false)
            }
        }

        val effectiveSeatCount = snapshot.seatCount.coerceIn(8, 20)
        val usedUserIdsOnSeats = mutableSetOf<String>()
        val mergedSeats = (1..effectiveSeatCount).map { num ->
            val locked = snapshot.seatLocks[num] ?: current.seats.firstOrNull { it.seatNumber == num }?.isLocked ?: false
            val remoteOcc = snapshot.seatOccupants[num]
            val sigSeatOcc = signalSeatOccupantsBySeat[num]
            val occ = if (preserveLocalOptimistic) {
                val localOcc = localMeSeat?.takeIf { it.seatNumber == num }?.occupant
                if (localOcc != null) {
                    localOcc
                } else if (remoteOcc != null && remoteOcc.userId != netId) {
                    val mapped = mapId(remoteOcc.userId)
                    val sigState = signalMicStatesByUserId[mapped]
                    val muted = sigState?.second ?: remoteOcc.isMutedByMod
                    val micOn = if (muted) false else (sigState?.first ?: remoteOcc.isMicOn)
                    remoteOcc.copy(
                        userId = mapped,
                        role = resolvedRoleFor(mapped, remoteOcc.role, mappedAdmins),
                        isMicOn = micOn,
                        isMutedByMod = muted
                    )
                } else if (sigSeatOcc != null && sigSeatOcc.userId != LOCAL_USER_ID) {
                    val sigState = signalMicStatesByUserId[sigSeatOcc.userId]
                    val muted = sigState?.second ?: sigSeatOcc.isMutedByMod
                    val micOn = if (muted) false else (sigState?.first ?: sigSeatOcc.isMicOn)
                    sigSeatOcc.copy(
                        role = resolvedRoleFor(sigSeatOcc.userId, sigSeatOcc.role, mappedAdmins),
                        isMicOn = micOn,
                        isMutedByMod = muted
                    )
                } else {
                    null
                }
            } else if (remoteOcc != null) {
                val mapped = mapId(remoteOcc.userId)
                val role = resolvedRoleFor(mapped, remoteOcc.role, mappedAdmins)
                val sigState = signalMicStatesByUserId[mapped]
                val muted = sigState?.second ?: remoteOcc.isMutedByMod
                val micOn = if (muted) false else (sigState?.first ?: remoteOcc.isMicOn)
                val existingSeatOcc = current.findParticipant(mapped)
                val resolvedVip = if (mapped == LOCAL_USER_ID) {
                    myVipLevel
                } else {
                    maxOf(remoteOcc.vipLevel, sigSeatOcc?.vipLevel ?: 0, existingSeatOcc?.vipLevel ?: 0)
                }
                val resolvedCardSkin = if (mapped == LOCAL_USER_ID) {
                    myCardSkinId ?: remoteOcc.cardSkinId
                } else {
                    remoteOcc.cardSkinId ?: sigSeatOcc?.cardSkinId ?: existingSeatOcc?.cardSkinId
                }
                remoteOcc.copy(
                    userId = mapped,
                    role = role,
                    isMicOn = micOn,
                    isMutedByMod = muted,
                    vipLevel = resolvedVip,
                    cardSkinId = resolvedCardSkin,
                    wealthLevel = if (mapped == LOCAL_USER_ID) myWealthLevel else maxOf(remoteOcc.wealthLevel, sigSeatOcc?.wealthLevel ?: 0, existingSeatOcc?.wealthLevel ?: 0)
                )
            } else if (sigSeatOcc != null) {
                val sigState = signalMicStatesByUserId[sigSeatOcc.userId]
                val muted = sigState?.second ?: sigSeatOcc.isMutedByMod
                val micOn = if (muted) false else (sigState?.first ?: sigSeatOcc.isMicOn)
                sigSeatOcc.copy(
                    role = resolvedRoleFor(sigSeatOcc.userId, sigSeatOcc.role, mappedAdmins),
                    isMicOn = micOn,
                    isMutedByMod = muted
                )
            } else {
                null
            }
            val dedupedOcc = if (occ != null && usedUserIdsOnSeats.add(occ.userId)) occ else null
            RoomSeat(seatNumber = num, occupant = dedupedOcc, isLocked = locked)
        }
        signalMicStatesByUserId = signalMicStatesByUserId.filterKeys { usedUserIdsOnSeats.contains(it) }

        val seatedIds = mergedSeats.mapNotNull { it.occupant?.userId }.toSet()
        val remotePresenceMapped = snapshot.presence.map { entry ->
            val mappedId = mapId(entry.participant.userId)
            val resolvedRole = resolvedRoleFor(mappedId, entry.participant.role, mappedAdmins)
            val resolvedVip = if (mappedId == LOCAL_USER_ID) myVipLevel else maxOf(entry.vipLevel, entry.participant.vipLevel)
            val resolvedCard = if (mappedId == LOCAL_USER_ID) myCardSkinId ?: entry.participant.cardSkinId else entry.participant.cardSkinId
            entry.participant.copy(
                userId = mappedId,
                role = resolvedRole,
                isMicOn = false,
                vipLevel = resolvedVip,
                cardSkinId = resolvedCard,
                wealthLevel = if (mappedId == LOCAL_USER_ID) myWealthLevel else maxOf(entry.wealthLevel, entry.participant.wealthLevel)
            )
        }.distinctBy { it.userId }

        val mergedAudience = buildList {
            remotePresenceMapped.filterNot { seatedIds.contains(it.userId) }.forEach { add(it) }
            // Preserve live Signaling-reported audience members when Firestore SUB_AUDIENCE is one-shot.
            current.audience
                .filterNot { seatedIds.contains(it.userId) || any { a -> a.userId == it.userId } }
                .forEach { add(it.copy(isMicOn = false)) }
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
                .filter {
                    !prevKnown.contains(it.participant.userId) &&
                        shouldShowEntryBanner(current.room.id, it.participant.uid.ifBlank { it.participant.userId })
                }
                .map { entry ->
                    RoomEntryBannerEvent(
                        id = System.nanoTime(),
                        userId = entry.participant.userId,
                        userName = entry.participant.name.ifBlank { "User" },
                        avatarIndex = entry.participant.avatarIndex,
                        avatarUrl = entry.participant.avatarUrl,
                        frameId = entry.participant.frameId,
                        entryEffectId = entry.entryEffectId,
                        vipLevel = entry.vipLevel,
                        wealthLevel = maxOf(entry.wealthLevel, entry.participant.wealthLevel)
                    )
                }
        }
        knownRemotePresenceIds = remoteOnlyIds

        // Room chat is live and ephemeral via Agora Signaling for this visit only:
        // keep current in-memory messages (welcome, self/owner entry, remote entries, live chat, gift pattis).
        val mergedMessages = current.messages

        val activeMusicOwnerId = current.room.musicStartedByUid.trim()
        val mappedMusicOwnerId = if (activeMusicOwnerId.isBlank()) "" else mapId(activeMusicOwnerId)
        val musicOwnerStillSeated = (mappedMusicOwnerId.isNotBlank() && seatedIds.contains(mappedMusicOwnerId)) ||
            (activeMusicOwnerId.isNotBlank() && mergedSeats.any { it.occupant?.uid == activeMusicOwnerId })
        val roomAfterMusicCheck = if (current.room.activeMusicTitle.isNotBlank() &&
            mappedMusicOwnerId.isNotBlank() &&
            !musicOwnerStillSeated
        ) {
            current.room.copy(
                seatCount = effectiveSeatCount,
                listenerCount = (seatedIds.size + mergedAudience.size).coerceAtLeast(1).toString(),
                activeMusicTitle = "",
                activeMusicArtist = "",
                isMusicActive = false,
                musicStartedBy = "",
                musicStartedByUid = ""
            )
        } else {
            current.room.copy(
                seatCount = effectiveSeatCount,
                listenerCount = (seatedIds.size + mergedAudience.size).coerceAtLeast(1).toString()
            )
        }

        val next = current.copy(
            room = roomAfterMusicCheck,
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
