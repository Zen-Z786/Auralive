package com.auralive.app.data

import android.content.Context
import com.auralive.app.auth.AuthManager
import com.auralive.app.room.RoomChatMessage
import com.auralive.app.room.RoomController
import com.auralive.app.room.RoomParticipant
import com.auralive.app.room.RoomRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class FirebaseRoomsSnapshot(
    val myRoomId: String = "",
    val rooms: List<LiveRoom> = emptyList(),
    val moderationMap: Map<String, RoomModerationState> = emptyMap()
)

data class FirebaseUserProfile(
    val ownerUid: String = "",
    val name: String = "",
    val avatarUrl: String = "",
    val myRoomId: String = "",
    val equippedFrameId: String? = null,
    val equippedEntryId: String? = null,
    val equippedBubbleId: String? = null,
    val equippedGiftPattiId: String? = null,
    val grantedItemIds: Set<String> = emptySet(),
    val grantedSpecialUid: String? = null,
    val grantedVipLevel: Int? = null
)

data class RoomPresenceParticipant(
    val participant: RoomParticipant,
    val entryEffectId: String? = null,
    val vipLevel: Int = 0,
    val joinedAt: Long = 0L
)

data class LiveRoomRealtimeSnapshot(
    val roomId: String,
    val isLive: Boolean,
    val seatCount: Int,
    val presence: List<RoomPresenceParticipant>,
    val seatOccupants: Map<Int, RoomParticipant>,
    val seatLocks: Map<Int, Boolean>,
    val messages: List<RoomChatMessage>,
    val adminIds: Set<String>,
    val blockedUsers: List<RoomParticipant>,
    val kickedTimestamps: Map<String, Long>,
    val chatClearedAt: Long
)

data class FirebaseUserRankRecord(
    val userId: String,
    val uid: String,
    val name: String,
    val avatarUrl: String = "",
    val equippedFrameId: String? = null,
    val level: Int = 1,
    val wealthXp: Long = 0L,
    val wealthToday: Long = 0L,
    val wealthWeek: Long = 0L,
    val wealthMonth: Long = 0L,
    val giftToday: Long = 0L,
    val giftWeek: Long = 0L,
    val giftMonth: Long = 0L,
    val giftTotal: Long = 0L,
    val hostToday: Long = 0L,
    val hostWeek: Long = 0L,
    val hostMonth: Long = 0L,
    val hostTotal: Long = 0L,
    val followersCount: Int = 0
)

data class FirebaseFamilyRankRecord(
    val id: String,
    val name: String,
    val leaderUid: String = "1001",
    val leaderName: String = "Leader",
    val leaderAvatarUrl: String = "",
    val leaderFrameId: String? = null,
    val memberCount: Int = 1,
    val pointsTotal: Long = 0L,
    val pointsToday: Long = 0L,
    val pointsWeek: Long = 0L,
    val pointsMonth: Long = 0L
)

object FirebaseRoomRepository {

    private const val NODE_ROOMS = "rooms"
    private const val NODE_USERS = "users"
    private const val NODE_USERS_BY_UID = "usersByUid"
    private const val NODE_COUNTERS = "counters"
    private const val KEY_NEXT_USER_UID = "nextUserUid"
    private const val START_USER_UID = 1001L
    private const val PRIMARY_FOUNDER_EMAIL = "dangerking0d@gmail.com"
    private const val FOUNDER_UID = "1001"
    private const val NODE_PRESENCE = "presence"
    private const val NODE_LIVE_SEATS = "liveSeats"
    private const val NODE_SEAT_LOCKS = "seatLocks"
    private const val NODE_LIVE_CHAT = "liveChat"
    private const val NODE_KICKED_USERS = "kickedUsers"
    private const val NODE_FAMILIES = "families"

    private fun indiaTimeZone(): TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun currentDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    private fun currentWeekKey(): String {
        val sdf = SimpleDateFormat("yyyy-'W'ww", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    private fun currentMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        sdf.timeZone = indiaTimeZone()
        return sdf.format(Date())
    }

    private fun readLongField(snap: DataSnapshot, key: String): Long {
        val v = snap.child(key).value
        return when (v) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    private fun getDatabase(context: Context): FirebaseDatabase? {
        if (!AuthManager.isFirebaseConfigured(context)) return null
        return try {
            FirebaseDatabase.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveUserKey(ownerUid: String): String {
        val authUid = try {
            FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        } catch (_: Exception) {
            ""
        }
        val cleanUid = ownerUid.ifBlank { "1001" }
        return if (authUid.isNotBlank()) authUid else "uid_$cleanUid"
    }

    private fun currentAuthUid(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun currentAuthEmail(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.email.orEmpty().trim().lowercase()
        } catch (_: Exception) {
            ""
        }
    }

    private fun toNetworkParticipantId(userId: String, authUid: String): String {
        return if (userId == RoomController.LOCAL_USER_ID && authUid.isNotBlank()) authUid else userId
    }

    private fun fromNetworkParticipantId(rawId: String, authUid: String): String {
        return if (authUid.isNotBlank() && rawId == authUid) RoomController.LOCAL_USER_ID else rawId
    }

    private fun sanitizeKey(raw: String): String {
        return raw.replace(Regex("[.#$\\[\\]/]"), "_")
    }

    suspend fun saveUserProfile(
        context: Context,
        ownerUid: String,
        name: String,
        avatarUrl: String,
        equippedFrameId: String? = null,
        equippedEntryId: String? = null,
        equippedBubbleId: String? = null,
        equippedGiftPattiId: String? = null,
        email: String = ""
    ) {
        val db = getDatabase(context) ?: return
        val cleanUid = ownerUid.ifBlank { "1001" }
        val userKey = resolveUserKey(cleanUid)
        val authUid = currentAuthUid()
        val resolvedEmail = email.trim().lowercase().ifBlank { currentAuthEmail() }
        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_USERS/$userKey/ownerUid" to cleanUid,
                "$NODE_USERS/$userKey/name" to name.trim(),
                "$NODE_USERS/$userKey/avatarUrl" to avatarUrl.trim(),
                "$NODE_USERS_BY_UID/$cleanUid/name" to name.trim(),
                "$NODE_USERS_BY_UID/$cleanUid/avatarUrl" to avatarUrl.trim()
            )
            if (resolvedEmail.isNotBlank()) {
                updates["$NODE_USERS/$userKey/email"] = resolvedEmail
                updates["$NODE_USERS_BY_UID/$cleanUid/email"] = resolvedEmail
            }
            if (authUid.isNotBlank()) {
                updates["$NODE_USERS_BY_UID/$cleanUid/authUid"] = authUid
            }
            if (equippedFrameId != null) {
                updates["$NODE_USERS/$userKey/equippedFrameId"] = equippedFrameId
                updates["$NODE_USERS_BY_UID/$cleanUid/equippedFrameId"] = equippedFrameId
            }
            if (equippedEntryId != null) {
                updates["$NODE_USERS/$userKey/equippedEntryId"] = equippedEntryId
                updates["$NODE_USERS_BY_UID/$cleanUid/equippedEntryId"] = equippedEntryId
            }
            if (equippedBubbleId != null) {
                updates["$NODE_USERS/$userKey/equippedBubbleId"] = equippedBubbleId
                updates["$NODE_USERS_BY_UID/$cleanUid/equippedBubbleId"] = equippedBubbleId
            }
            if (equippedGiftPattiId != null) {
                updates["$NODE_USERS/$userKey/equippedGiftPattiId"] = equippedGiftPattiId
                updates["$NODE_USERS_BY_UID/$cleanUid/equippedGiftPattiId"] = equippedGiftPattiId
            }
            db.reference.updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    private fun parseGrantedIds(snap: DataSnapshot): Set<String> {
        val idsNode = snap.child("grantedItemIds")
        if (!idsNode.exists()) return emptySet()
        return buildSet {
            for (child in idsNode.children) {
                val asStr = child.getValue(String::class.java)?.trim().orEmpty()
                if (asStr.isNotBlank()) {
                    add(asStr)
                } else {
                    val asBool = child.getValue(Boolean::class.java)
                    val keyId = child.key?.trim().orEmpty()
                    if (asBool == true && keyId.isNotBlank()) {
                        add(keyId)
                    }
                }
            }
        }
    }

    fun observeUserGrants(
        context: Context,
        ownerUid: String,
        onGrantsChanged: (grantedIds: Set<String>, specialUid: String?, vipLevel: Int?) -> Unit
    ): ValueEventListener? {
        val db = getDatabase(context) ?: return null
        val cleanUid = ownerUid.ifBlank { "1001" }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val grantedIds = parseGrantedIds(snapshot)
                val specialUid = snapshot.child("grantedSpecialUid").getValue(String::class.java)?.trim()?.ifBlank { null }
                val vipLevel = snapshot.child("vipLevel").getValue(Int::class.java)
                if (grantedIds.isNotEmpty() || specialUid != null || vipLevel != null) {
                    onGrantsChanged(grantedIds, specialUid, vipLevel)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        return try {
            db.reference.child(NODE_USERS_BY_UID).child(cleanUid).addValueEventListener(listener)
            listener
        } catch (_: Exception) {
            null
        }
    }

    fun removeUserGrantsObserver(context: Context, ownerUid: String, listener: ValueEventListener?) {
        if (listener == null) return
        val db = getDatabase(context) ?: return
        val cleanUid = ownerUid.ifBlank { "1001" }
        try {
            db.reference.child(NODE_USERS_BY_UID).child(cleanUid).removeEventListener(listener)
        } catch (_: Exception) {
        }
    }

    suspend fun fetchUserProfile(context: Context): FirebaseUserProfile? {
        val db = getDatabase(context) ?: return null
        val authUid = currentAuthUid()
        if (authUid.isBlank()) return null
        return try {
            val snap = db.reference.child(NODE_USERS).child(authUid).get().await()
            val ownerUid = if (snap.exists()) snap.child("ownerUid").getValue(String::class.java).orEmpty() else ""
            val name = if (snap.exists()) snap.child("name").getValue(String::class.java).orEmpty() else ""
            var avatarUrl = if (snap.exists()) snap.child("avatarUrl").getValue(String::class.java).orEmpty() else ""
            var myRoomId = if (snap.exists()) snap.child("myRoomId").getValue(String::class.java).orEmpty() else ""
            val frameId = if (snap.exists()) snap.child("equippedFrameId").getValue(String::class.java).orEmpty().ifBlank { null } else null
            val entryId = if (snap.exists()) snap.child("equippedEntryId").getValue(String::class.java).orEmpty().ifBlank { null } else null
            val bubbleId = if (snap.exists()) snap.child("equippedBubbleId").getValue(String::class.java).orEmpty().ifBlank { null } else null
            val pattiId = if (snap.exists()) snap.child("equippedGiftPattiId").getValue(String::class.java).orEmpty().ifBlank { null } else null
            var grantedIds = if (snap.exists()) parseGrantedIds(snap) else emptySet()
            var grantedSpecialUid = if (snap.exists()) snap.child("grantedSpecialUid").getValue(String::class.java)?.trim()?.ifBlank { null } else null
            var grantedVip = if (snap.exists()) snap.child("vipLevel").getValue(Int::class.java) else null

            val uidToCheck = ownerUid.trim()
            if (uidToCheck.isNotBlank()) {
                val byUidSnap = db.reference.child(NODE_USERS_BY_UID).child(uidToCheck).get().await()
                val byUidAuth = byUidSnap.child("authUid").getValue(String::class.java).orEmpty()
                if (byUidSnap.exists() && (byUidAuth.isBlank() || byUidAuth == authUid)) {
                    grantedIds = grantedIds + parseGrantedIds(byUidSnap)
                    if (grantedSpecialUid.isNullOrBlank()) {
                        grantedSpecialUid = byUidSnap.child("grantedSpecialUid").getValue(String::class.java)?.trim()?.ifBlank { null }
                    }
                    if (grantedVip == null) {
                        grantedVip = byUidSnap.child("vipLevel").getValue(Int::class.java)
                    }
                }
            }

            // Fallback: check rooms node in case room was saved with hostAvatarUrl/hostFrameId
            var fallbackName = name
            var fallbackOwnerUid = ownerUid
            var fallbackFrameId = frameId
            if (avatarUrl.isBlank() || myRoomId.isBlank() || fallbackOwnerUid.isBlank()) {
                val roomsSnap = db.reference.child(NODE_ROOMS).get().await()
                for (child in roomsSnap.children) {
                    val rAuth = child.child("ownerAuthUid").getValue(String::class.java).orEmpty()
                    val rUid = child.child("ownerUid").getValue(String::class.java).orEmpty()
                    val isOwnedRoom = rAuth == authUid ||
                        (rAuth.isBlank() && ownerUid.isNotBlank() && rUid == ownerUid)
                    if (isOwnedRoom) {
                        if (myRoomId.isBlank()) myRoomId = child.child("id").getValue(String::class.java) ?: child.key.orEmpty()
                        if (fallbackOwnerUid.isBlank()) fallbackOwnerUid = rUid
                        if (fallbackName.isBlank()) fallbackName = child.child("hostName").getValue(String::class.java).orEmpty()
                        if (avatarUrl.isBlank()) avatarUrl = child.child("hostAvatarUrl").getValue(String::class.java).orEmpty()
                        if (fallbackFrameId == null) {
                            fallbackFrameId = child.child("hostFrameId").getValue(String::class.java).orEmpty().ifBlank { null }
                        }
                        break
                    }
                }
            }

            if (fallbackOwnerUid.isNotBlank() && fallbackOwnerUid != ownerUid) {
                val byUidSnap = db.reference.child(NODE_USERS_BY_UID).child(fallbackOwnerUid).get().await()
                val byUidAuth = byUidSnap.child("authUid").getValue(String::class.java).orEmpty()
                if (byUidSnap.exists() && (byUidAuth.isBlank() || byUidAuth == authUid)) {
                    grantedIds = grantedIds + parseGrantedIds(byUidSnap)
                    if (grantedSpecialUid.isNullOrBlank()) {
                        grantedSpecialUid = byUidSnap.child("grantedSpecialUid").getValue(String::class.java)?.trim()?.ifBlank { null }
                    }
                    if (grantedVip == null) {
                        grantedVip = byUidSnap.child("vipLevel").getValue(Int::class.java)
                    }
                }
            }

            if (fallbackOwnerUid.isBlank() && fallbackName.isBlank() && avatarUrl.isBlank() && myRoomId.isBlank()) {
                return null
            }

            FirebaseUserProfile(
                ownerUid = fallbackOwnerUid,
                name = fallbackName,
                avatarUrl = avatarUrl,
                myRoomId = myRoomId,
                equippedFrameId = fallbackFrameId,
                equippedEntryId = entryId,
                equippedBubbleId = bubbleId,
                equippedGiftPattiId = pattiId,
                grantedItemIds = grantedIds,
                grantedSpecialUid = grantedSpecialUid,
                grantedVipLevel = grantedVip
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun fallbackDeterministicUid(seed: String): String {
        val cleanSeed = seed.trim()
        if (cleanSeed.isBlank()) return "1001"
        val positiveHash = cleanSeed.hashCode().toLong() and 0x7FFFFFFFL
        return ((positiveHash % 899999L) + 100001L).toString()
    }

    /**
     * Returns an existing numeric UID for the signed-in Firebase user, or atomically allocates
     * the next unique sequential numeric UID starting at 1001 so every account gets its own UID.
     * Reserves 1001 for [PRIMARY_FOUNDER_EMAIL] and migrates any older duplicate 1001 accounts/rooms.
     */
    suspend fun allocateOrFetchUserUid(
        context: Context,
        email: String = "",
        preferredUid: String? = null
    ): String {
        val authUid = currentAuthUid()
        val resolvedEmail = email.trim().lowercase().ifBlank { currentAuthEmail() }
        val isFounder = resolvedEmail == PRIMARY_FOUNDER_EMAIL
        val seed = authUid.ifBlank { resolvedEmail }
        val cleanPreferred = preferredUid?.trim().orEmpty()
        val db = getDatabase(context)
        if (db == null) {
            return if (isFounder) {
                cleanPreferred.ifBlank { FOUNDER_UID }
            } else {
                cleanPreferred.takeIf { it.isNotBlank() && it != FOUNDER_UID }
                    ?: fallbackDeterministicUid(seed)
            }
        }

        return try {
            val usersSnap = db.reference.child(NODE_USERS).get().await()
            val byUidSnap = db.reference.child(NODE_USERS_BY_UID).get().await()
            val roomsSnap = db.reference.child(NODE_ROOMS).get().await()

            suspend fun migrateOwnedRoomsUid(targetUid: String) {
                if (authUid.isBlank()) return
                val roomUpdates = mutableMapOf<String, Any?>()
                for (rChild in roomsSnap.children) {
                    val roomId = rChild.key ?: continue
                    val rAuth = rChild.child("ownerAuthUid").getValue(String::class.java).orEmpty()
                    val rUid = rChild.child("uid").getValue(String::class.java).orEmpty()
                    val rOwnerUid = rChild.child("ownerUid").getValue(String::class.java).orEmpty()
                    if (rAuth == authUid && (rUid != targetUid || rOwnerUid != targetUid)) {
                        roomUpdates["$NODE_ROOMS/$roomId/uid"] = targetUid
                        roomUpdates["$NODE_ROOMS/$roomId/ownerUid"] = targetUid
                        roomUpdates["$NODE_USERS/$authUid/myRoomUid"] = targetUid
                    }
                }
                if (roomUpdates.isNotEmpty()) {
                    db.reference.updateChildren(roomUpdates).await()
                }
            }

            if (isFounder && authUid.isNotBlank()) {
                val existingUserUid = usersSnap.child(authUid).child("ownerUid")
                    .getValue(String::class.java)?.trim().orEmpty()
                val targetFounderUid = if (existingUserUid.isNotBlank() && existingUserUid != FOUNDER_UID) {
                    existingUserUid
                } else {
                    FOUNDER_UID
                }
                db.reference.updateChildren(
                    mapOf(
                        "$NODE_USERS/$authUid/ownerUid" to targetFounderUid,
                        "$NODE_USERS/$authUid/email" to resolvedEmail,
                        "$NODE_USERS_BY_UID/$targetFounderUid/authUid" to authUid,
                        "$NODE_USERS_BY_UID/$targetFounderUid/email" to resolvedEmail
                    )
                ).await()
                migrateOwnedRoomsUid(targetFounderUid)
                return targetFounderUid
            }

            if (authUid.isNotBlank()) {
                val existingUid = usersSnap.child(authUid).child("ownerUid")
                    .getValue(String::class.java)?.trim().orEmpty()
                if (existingUid.isNotBlank() && existingUid != FOUNDER_UID) {
                    val byUidOwner = byUidSnap.child(existingUid).child("authUid")
                        .getValue(String::class.java).orEmpty()
                    if (byUidOwner.isBlank() || byUidOwner == authUid) {
                        val updates = mutableMapOf<String, Any?>(
                            "$NODE_USERS_BY_UID/$existingUid/authUid" to authUid
                        )
                        if (resolvedEmail.isNotBlank()) {
                            updates["$NODE_USERS/$authUid/email"] = resolvedEmail
                            updates["$NODE_USERS_BY_UID/$existingUid/email"] = resolvedEmail
                        }
                        db.reference.updateChildren(updates).await()
                        migrateOwnedRoomsUid(existingUid)
                        return existingUid
                    }
                }
            }

            // Collect all numeric UIDs already claimed across users, usersByUid, and rooms.
            // Always reserve 1001 for PRIMARY_FOUNDER_EMAIL so non-founder accounts never take 1001.
            val usedUids = mutableSetOf(FOUNDER_UID.toLong())
            var maxUid = START_USER_UID
            fun recordUid(raw: String?, ownerAuth: String?) {
                val num = raw?.trim()?.toLongOrNull() ?: return
                if (num > maxUid && num < 100000L) maxUid = num
                if (ownerAuth.isNullOrBlank() || ownerAuth != authUid) {
                    usedUids.add(num)
                }
            }

            for (uChild in usersSnap.children) {
                recordUid(uChild.child("ownerUid").getValue(String::class.java), uChild.key)
            }
            for (bChild in byUidSnap.children) {
                recordUid(bChild.key, bChild.child("authUid").getValue(String::class.java))
            }
            for (rChild in roomsSnap.children) {
                recordUid(
                    rChild.child("ownerUid").getValue(String::class.java),
                    rChild.child("ownerAuthUid").getValue(String::class.java)
                )
            }

            val preferredNum = cleanPreferred.toLongOrNull()
            val chosenUid = if (
                preferredNum != null &&
                preferredNum != FOUNDER_UID.toLong() &&
                !usedUids.contains(preferredNum)
            ) {
                preferredNum.toString()
            } else {
                val minNext = maxOf(1002L, maxUid + 1L)
                val allocated = CompletableDeferred<Long>()
                db.reference.child(NODE_COUNTERS).child(KEY_NEXT_USER_UID)
                    .runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            val currentVal = (currentData.value as? Number)?.toLong() ?: 1002L
                            var candidate = maxOf(currentVal, minNext)
                            while (usedUids.contains(candidate)) {
                                candidate++
                            }
                            currentData.value = candidate + 1L
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(
                            error: DatabaseError?,
                            committed: Boolean,
                            currentData: DataSnapshot?
                        ) {
                            val after = (currentData?.value as? Number)?.toLong()
                            if (error == null && committed && after != null) {
                                allocated.complete(after - 1L)
                            } else {
                                var fallbackCandidate = minNext
                                while (usedUids.contains(fallbackCandidate)) {
                                    fallbackCandidate++
                                }
                                allocated.complete(fallbackCandidate)
                            }
                        }
                    })
                allocated.await().toString()
            }

            if (authUid.isNotBlank()) {
                val updates = mutableMapOf<String, Any?>(
                    "$NODE_USERS/$authUid/ownerUid" to chosenUid,
                    "$NODE_USERS_BY_UID/$chosenUid/authUid" to authUid
                )
                if (resolvedEmail.isNotBlank()) {
                    updates["$NODE_USERS/$authUid/email"] = resolvedEmail
                    updates["$NODE_USERS_BY_UID/$chosenUid/email"] = resolvedEmail
                }
                db.reference.updateChildren(updates).await()
                migrateOwnedRoomsUid(chosenUid)
            }
            chosenUid
        } catch (_: Exception) {
            if (isFounder) {
                cleanPreferred.ifBlank { FOUNDER_UID }
            } else {
                cleanPreferred.takeIf { it.isNotBlank() && it != FOUNDER_UID }
                    ?: fallbackDeterministicUid(seed)
            }
        }
    }

    suspend fun saveRoom(
        context: Context,
        room: LiveRoom,
        ownerUid: String,
        members: List<RoomParticipant>,
        moderation: RoomModerationState
    ) {
        val db = getDatabase(context) ?: return
        val cleanOwnerUid = ownerUid.ifBlank { room.ownerUid.ifBlank { "1001" } }
        val userKey = resolveUserKey(cleanOwnerUid)
        val authUid = currentAuthUid()

        val translatedMembers = members.map { p ->
            p.copy(userId = toNetworkParticipantId(p.userId, authUid))
        }
        val translatedAdmins = moderation.adminIds.map { toNetworkParticipantId(it, authUid) }.toSet()
        val translatedJoined = moderation.joinedMemberIds.map { toNetworkParticipantId(it, authUid) }.toSet()

        val membersPayload = buildMembersPayload(translatedMembers, authUid.ifBlank { room.ownerId }, translatedAdmins)
        val blockedPayload = moderation.blockedUsers.map { p ->
            mapOf(
                "userId" to toNetworkParticipantId(p.userId, authUid),
                "name" to p.name,
                "uid" to p.uid,
                "avatarIndex" to p.avatarIndex,
                "avatarUrl" to p.avatarUrl
            )
        }

        val roomMap = mutableMapOf<String, Any?>(
            "id" to room.id,
            "uid" to room.uid,
            "name" to room.name,
            "photoPath" to room.photoPath.orEmpty(),
            "ownerUid" to cleanOwnerUid,
            "ownerId" to authUid.ifBlank { room.ownerId },
            "ownerAuthUid" to authUid,
            "country" to room.country.ifBlank { "India" },
            "hostName" to room.hostName,
            "hostAvatarIndex" to room.hostAvatarIndex,
            "hostAvatarUrl" to room.hostAvatarUrl,
            "hostFrameId" to room.hostFrameId.orEmpty(),
            "category" to room.category,
            "language" to room.language,
            "emoji" to room.emoji,
            "gradientIndex" to room.gradientIndex,
            "badge" to room.badge.orEmpty(),
            "seatCount" to room.seatCount,
            "hasPassword" to room.hasPassword,
            "password" to room.password,
            "announcement" to room.announcement,
            "seatPermission" to room.seatPermission,
            "micPermission" to room.micPermission,
            "isPrivateRoom" to room.isPrivateRoom,
            "isLive" to room.isLive,
            "listenerCount" to if (room.isLive) room.listenerCount else "0",
            "activeMusicTitle" to room.activeMusicTitle,
            "activeMusicArtist" to room.activeMusicArtist,
            "isMusicActive" to room.isMusicActive,
            "musicStartedBy" to room.musicStartedBy,
            "wallpaperUrl" to room.wallpaperUrl,
            "adminIds" to translatedAdmins.toList(),
            "joinedMemberIds" to translatedJoined.toList(),
            "members" to membersPayload,
            "blockedUsers" to blockedPayload,
            "updatedAt" to ServerValue.TIMESTAMP
        )

        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_USERS/$userKey/myRoomId" to room.id,
                "$NODE_USERS/$userKey/myRoomUid" to room.uid,
                "$NODE_USERS/$userKey/ownerUid" to cleanOwnerUid,
                "$NODE_USERS_BY_UID/$cleanOwnerUid/myRoomId" to room.id
            )
            // Update fields individually so live subnodes (presence, liveSeats, liveChat, seatLocks) are preserved
            roomMap.forEach { (field, value) ->
                updates["$NODE_ROOMS/${room.id}/$field"] = value
            }
            db.reference.updateChildren(updates).await()
            val roomRef = db.reference.child(NODE_ROOMS).child(room.id)
            if (room.isLive) {
                roomRef.child("isLive").onDisconnect().setValue(false)
                roomRef.child("listenerCount").onDisconnect().setValue("0")
            } else {
                roomRef.child("isLive").onDisconnect().cancel()
                roomRef.child("listenerCount").onDisconnect().cancel()
            }
        } catch (_: Exception) {
            // Local DataStore cache remains updated if Firebase network/rules fail
        }
    }

    suspend fun setRoomLiveState(
        context: Context,
        roomId: String,
        isLive: Boolean,
        listenerCount: String
    ) {
        val db = getDatabase(context) ?: return
        try {
            val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
            val updates = mapOf<String, Any?>(
                "isLive" to isLive,
                "listenerCount" to if (isLive) listenerCount else "0",
                "updatedAt" to ServerValue.TIMESTAMP
            )
            roomRef.updateChildren(updates).await()
            if (isLive) {
                roomRef.child("isLive").onDisconnect().setValue(false)
                roomRef.child("listenerCount").onDisconnect().setValue("0")
            } else {
                roomRef.child("isLive").onDisconnect().cancel()
                roomRef.child("listenerCount").onDisconnect().cancel()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun saveRoomMembersAndModeration(
        context: Context,
        roomId: String,
        ownerId: String,
        members: List<RoomParticipant>,
        moderation: RoomModerationState
    ) {
        val db = getDatabase(context) ?: return
        val authUid = currentAuthUid()
        try {
            val translatedMembers = members.map { it.copy(userId = toNetworkParticipantId(it.userId, authUid)) }
            val translatedAdmins = moderation.adminIds.map { toNetworkParticipantId(it, authUid) }.toSet()
            val translatedJoined = moderation.joinedMemberIds.map { toNetworkParticipantId(it, authUid) }.toSet()
            val membersPayload = buildMembersPayload(
                translatedMembers,
                toNetworkParticipantId(ownerId, authUid),
                translatedAdmins
            )
            val blockedPayload = moderation.blockedUsers.map { p ->
                mapOf(
                    "userId" to toNetworkParticipantId(p.userId, authUid),
                    "name" to p.name,
                    "uid" to p.uid,
                    "avatarIndex" to p.avatarIndex,
                    "avatarUrl" to p.avatarUrl
                )
            }
            val updates = mapOf<String, Any?>(
                "members" to membersPayload,
                "adminIds" to translatedAdmins.toList(),
                "joinedMemberIds" to translatedJoined.toList(),
                "blockedUsers" to blockedPayload,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            db.reference.child(NODE_ROOMS).child(roomId).updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun setRoomMusicState(
        context: Context,
        roomId: String,
        title: String,
        artist: String,
        isPlaying: Boolean,
        startedBy: String
    ) {
        val db = getDatabase(context) ?: return
        try {
            val updates = mapOf<String, Any?>(
                "activeMusicTitle" to title,
                "activeMusicArtist" to artist,
                "isMusicActive" to isPlaying,
                "musicStartedBy" to startedBy,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            db.reference.child(NODE_ROOMS).child(roomId).updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun setRoomWallpaper(
        context: Context,
        roomId: String,
        wallpaperUrl: String
    ) {
        val db = getDatabase(context) ?: return
        try {
            val updates = mapOf<String, Any?>(
                "wallpaperUrl" to wallpaperUrl,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            db.reference.child(NODE_ROOMS).child(roomId).updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchSnapshot(
        context: Context,
        ownerUid: String
    ): FirebaseRoomsSnapshot? {
        val db = getDatabase(context) ?: return null
        val cleanOwnerUid = ownerUid.ifBlank { "1001" }
        val userKey = resolveUserKey(cleanOwnerUid)
        val authUid = currentAuthUid()

        return try {
            var myRoomId = if (authUid.isNotBlank()) {
                db.reference.child(NODE_USERS).child(authUid).child("myRoomId")
                    .get().await().getValue(String::class.java).orEmpty()
            } else {
                db.reference.child(NODE_USERS).child(userKey).child("myRoomId")
                    .get().await().getValue(String::class.java).orEmpty()
            }

            if (myRoomId.isBlank() && authUid.isBlank()) {
                myRoomId = db.reference.child(NODE_USERS_BY_UID).child(cleanOwnerUid).child("myRoomId")
                    .get().await().getValue(String::class.java).orEmpty()
            }

            val roomsSnap = db.reference.child(NODE_ROOMS).get().await()
            val (rooms, modMap) = parseRoomsSnapshot(roomsSnap, cleanOwnerUid, authUid)

            // Ensure myRoomId is not pointing at a room owned by a different user
            val matchedStored = myRoomId.takeIf { it.isNotBlank() }?.let { id ->
                rooms.firstOrNull { it.id == id }
            }
            if (matchedStored != null && matchedStored.ownerId != RoomController.LOCAL_USER_ID && !matchedStored.isUserCreated) {
                myRoomId = ""
            }

            if (myRoomId.isBlank()) {
                myRoomId = rooms.firstOrNull {
                    it.ownerId == RoomController.LOCAL_USER_ID || it.isUserCreated
                }?.id.orEmpty()
            }

            FirebaseRoomsSnapshot(
                myRoomId = myRoomId,
                rooms = rooms,
                moderationMap = modMap
            )
        } catch (_: Exception) {
            null
        }
    }

    fun observeRooms(
        context: Context,
        ownerUid: String,
        onChanged: (List<LiveRoom>, Map<String, RoomModerationState>) -> Unit
    ): ValueEventListener? {
        val db = getDatabase(context) ?: return null
        val cleanOwnerUid = ownerUid.ifBlank { "1001" }
        val authUid = currentAuthUid()
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val (rooms, modMap) = parseRoomsSnapshot(snapshot, cleanOwnerUid, authUid)
                onChanged(rooms, modMap)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        return try {
            db.reference.child(NODE_ROOMS).addValueEventListener(listener)
            listener
        } catch (_: Exception) {
            null
        }
    }

    fun removeRoomsObserver(context: Context, listener: ValueEventListener?) {
        if (listener == null) return
        val db = getDatabase(context) ?: return
        try {
            db.reference.child(NODE_ROOMS).removeEventListener(listener)
        } catch (_: Exception) {
        }
    }

    private fun buildMembersPayload(
        members: List<RoomParticipant>,
        ownerId: String,
        adminIds: Set<String>
    ): Map<String, Map<String, Any?>> {
        val result = linkedMapOf<String, Map<String, Any?>>()
        members.forEach { member ->
            val key = sanitizeKey(member.userId)
            val roleName = when {
                member.userId == ownerId || member.role == RoomRole.OWNER -> RoomRole.OWNER.name
                adminIds.contains(member.userId) || member.role == RoomRole.ADMIN -> RoomRole.ADMIN.name
                else -> RoomRole.MEMBER.name
            }
            result[key] = mapOf(
                "userId" to member.userId,
                "name" to member.name,
                "uid" to member.uid,
                "avatarIndex" to member.avatarIndex,
                "avatarUrl" to member.avatarUrl,
                "frameId" to member.frameId.orEmpty(),
                "role" to roleName
            )
        }
        return result
    }

    private fun parseRoomsSnapshot(
        snapshot: DataSnapshot,
        currentOwnerUid: String,
        currentAuthUid: String
    ): Pair<List<LiveRoom>, Map<String, RoomModerationState>> {
        val rooms = mutableListOf<LiveRoom>()
        val modMap = mutableMapOf<String, RoomModerationState>()

        for (child in snapshot.children) {
            val id = child.child("id").getValue(String::class.java) ?: child.key ?: continue
            val name = child.child("name").getValue(String::class.java).orEmpty()
            if (name.isBlank()) continue

            val roomUid = child.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1001" }
            val ownerUid = child.child("ownerUid").getValue(String::class.java).orEmpty().ifBlank { roomUid }
            val ownerAuthUid = child.child("ownerAuthUid").getValue(String::class.java).orEmpty()
            val storedOwnerId = child.child("ownerId").getValue(String::class.java).orEmpty()

            val isMine = when {
                currentAuthUid.isNotBlank() && ownerAuthUid.isNotBlank() -> ownerAuthUid == currentAuthUid
                else -> currentOwnerUid.isNotBlank() && ownerUid == currentOwnerUid
            }
            val resolvedOwnerId = if (isMine) {
                RoomController.LOCAL_USER_ID
            } else {
                val safeOwner = ownerAuthUid.ifBlank { ownerUid }
                if (ownerAuthUid.isNotBlank()) {
                    "owner_$ownerAuthUid"
                } else {
                    storedOwnerId.takeIf {
                        it.isNotBlank() && it != RoomController.LOCAL_USER_ID
                    } ?: "owner_$safeOwner"
                }
            }

            val photoRaw = child.child("photoPath").getValue(String::class.java).orEmpty()
            val badgeRaw = child.child("badge").getValue(String::class.java).orEmpty()
            val frameRaw = child.child("hostFrameId").getValue(String::class.java).orEmpty()
            val category = child.child("category").getValue(String::class.java).orEmpty().ifBlank { "Music" }
            val isRoomLive = child.child("isLive").getValue(Boolean::class.java) ?: true
            val presenceCount = child.child(NODE_PRESENCE).childrenCount.toInt()
            val storedListenerCount = child.child("listenerCount").getValue(String::class.java).orEmpty().ifBlank { "0" }
            val resolvedListenerCount = when {
                !isRoomLive -> "0"
                presenceCount > 0 -> presenceCount.toString()
                else -> storedListenerCount
            }

            val room = LiveRoom(
                id = id,
                name = name,
                hostName = child.child("hostName").getValue(String::class.java).orEmpty().ifBlank { "Aura Host" },
                category = category,
                listenerCount = resolvedListenerCount,
                emoji = child.child("emoji").getValue(String::class.java).orEmpty().ifBlank {
                    RoomCatalog.emojiForCategory(category)
                },
                gradientIndex = child.child("gradientIndex").getValue(Int::class.java) ?: 0,
                badge = badgeRaw.ifBlank { null },
                hostAvatarIndex = child.child("hostAvatarIndex").getValue(Int::class.java) ?: 0,
                hostAvatarUrl = child.child("hostAvatarUrl").getValue(String::class.java).orEmpty(),
                isUserCreated = isMine,
                seatCount = (child.child("seatCount").getValue(Int::class.java) ?: 8).coerceIn(8, 20),
                hasPassword = child.child("hasPassword").getValue(Boolean::class.java) ?: false,
                password = child.child("password").getValue(String::class.java).orEmpty(),
                isFull = false,
                uid = roomUid,
                ownerId = resolvedOwnerId,
                ownerUid = ownerUid,
                country = child.child("country").getValue(String::class.java).orEmpty().ifBlank { "India" },
                isLive = child.child("isLive").getValue(Boolean::class.java) ?: true,
                photoPath = photoRaw.ifBlank { null },
                announcement = child.child("announcement").getValue(String::class.java).orEmpty(),
                language = child.child("language").getValue(String::class.java).orEmpty().ifBlank { "English" },
                seatPermission = child.child("seatPermission").getValue(String::class.java).orEmpty().ifBlank { "Everyone" },
                micPermission = child.child("micPermission").getValue(String::class.java).orEmpty().ifBlank { "Everyone" },
                isPrivateRoom = child.child("isPrivateRoom").getValue(Boolean::class.java) ?: false,
                hostFrameId = frameRaw.ifBlank { null },
                activeMusicTitle = child.child("activeMusicTitle").getValue(String::class.java).orEmpty(),
                activeMusicArtist = child.child("activeMusicArtist").getValue(String::class.java).orEmpty(),
                isMusicActive = child.child("isMusicActive").getValue(Boolean::class.java) ?: false,
                musicStartedBy = child.child("musicStartedBy").getValue(String::class.java).orEmpty(),
                wallpaperUrl = child.child("wallpaperUrl").getValue(String::class.java).orEmpty(),
                giftScoreTotal = readLongField(child, "giftScoreTotal"),
                giftScoreToday = if (child.child("giftDayKey").getValue(String::class.java) == currentDayKey()) {
                    readLongField(child, "giftScoreToday")
                } else 0L,
                giftScoreWeek = if (child.child("giftWeekKey").getValue(String::class.java) == currentWeekKey()) {
                    readLongField(child, "giftScoreWeek")
                } else 0L,
                giftScoreMonth = if (child.child("giftMonthKey").getValue(String::class.java) == currentMonthKey()) {
                    readLongField(child, "giftScoreMonth")
                } else 0L
            )
            rooms.add(room)

            val adminIds = child.child("adminIds").children.mapNotNull {
                it.getValue(String::class.java)?.let { raw -> fromNetworkParticipantId(raw, currentAuthUid) }
            }.toSet()
            val joinedIds = child.child("joinedMemberIds").children.mapNotNull {
                it.getValue(String::class.java)?.let { raw -> fromNetworkParticipantId(raw, currentAuthUid) }
            }.toSet()
            val members = child.child("members").children.mapNotNull { mSnap ->
                val rawUserId = mSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
                val mUserId = fromNetworkParticipantId(rawUserId, currentAuthUid)
                val mName = mSnap.child("name").getValue(String::class.java).orEmpty().ifBlank { "Member" }
                val mUid = mSnap.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1001" }
                val mAvatar = mSnap.child("avatarIndex").getValue(Int::class.java) ?: 0
                val mAvatarUrl = mSnap.child("avatarUrl").getValue(String::class.java).orEmpty()
                val mFrameId = mSnap.child("frameId").getValue(String::class.java).orEmpty().ifBlank { null }
                val mRoleStr = mSnap.child("role").getValue(String::class.java).orEmpty()
                val mRole = RoomRole.entries.firstOrNull { it.name == mRoleStr } ?: RoomRole.MEMBER
                RoomParticipant(
                    userId = mUserId,
                    name = mName,
                    uid = mUid,
                    avatarIndex = mAvatar,
                    avatarUrl = mAvatarUrl,
                    frameId = mFrameId,
                    role = mRole,
                    isMicOn = false
                )
            }
            val blocked = child.child("blockedUsers").children.mapNotNull { bSnap ->
                val rawUserId = bSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
                val bUserId = fromNetworkParticipantId(rawUserId, currentAuthUid)
                RoomParticipant(
                    userId = bUserId,
                    name = bSnap.child("name").getValue(String::class.java).orEmpty().ifBlank { "User" },
                    uid = bSnap.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1002" },
                    avatarIndex = bSnap.child("avatarIndex").getValue(Int::class.java) ?: 0,
                    avatarUrl = bSnap.child("avatarUrl").getValue(String::class.java).orEmpty(),
                    role = RoomRole.MEMBER
                )
            }
            modMap[id] = RoomModerationState(
                adminIds = adminIds,
                blockedUsers = blocked,
                joinedMemberIds = joinedIds,
                savedMembers = members
            )
        }
        return rooms to modMap
    }

    suspend fun joinRoomPresence(
        context: Context,
        roomId: String,
        participant: RoomParticipant,
        networkId: String,
        entryEffectId: String?,
        vipLevel: Int
    ) {
        val db = getDatabase(context) ?: return
        val key = sanitizeKey(networkId)
        try {
            val presenceRef = db.reference.child(NODE_ROOMS).child(roomId).child(NODE_PRESENCE).child(key)
            val payload = mapOf<String, Any?>(
                "userId" to networkId,
                "name" to participant.name,
                "uid" to participant.uid,
                "avatarIndex" to participant.avatarIndex,
                "avatarUrl" to participant.avatarUrl,
                "frameId" to participant.frameId.orEmpty(),
                "bubbleId" to participant.bubbleId.orEmpty(),
                "entryEffectId" to entryEffectId.orEmpty(),
                "vipLevel" to vipLevel,
                "role" to participant.role.name,
                "joinedAt" to ServerValue.TIMESTAMP
            )
            presenceRef.setValue(payload).await()
            presenceRef.onDisconnect().removeValue()
        } catch (_: Exception) {
        }
    }

    suspend fun leaveRoomPresence(
        context: Context,
        roomId: String,
        networkId: String,
        seatedNumber: Int?
    ) {
        val db = getDatabase(context) ?: return
        val key = sanitizeKey(networkId)
        val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
        try {
            val presenceRef = roomRef.child(NODE_PRESENCE).child(key)
            presenceRef.onDisconnect().cancel()
            presenceRef.removeValue().await()
            if (seatedNumber != null && seatedNumber > 0) {
                val seatRef = roomRef.child(NODE_LIVE_SEATS).child("seat_$seatedNumber")
                seatRef.onDisconnect().cancel()
                seatRef.removeValue().await()
            } else {
                val seatsSnap = roomRef.child(NODE_LIVE_SEATS).get().await()
                for (s in seatsSnap.children) {
                    if (s.child("userId").getValue(String::class.java) == networkId) {
                        s.ref.onDisconnect().cancel()
                        s.ref.removeValue().await()
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun clearLiveSessionData(context: Context, roomId: String) {
        val db = getDatabase(context) ?: return
        val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
        try {
            roomRef.updateChildren(
                mapOf<String, Any?>(
                    NODE_PRESENCE to null,
                    NODE_LIVE_SEATS to null,
                    NODE_LIVE_CHAT to null,
                    NODE_KICKED_USERS to null,
                    NODE_SEAT_LOCKS to null,
                    "isLive" to false,
                    "listenerCount" to "0",
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun writeSeatOccupant(
        context: Context,
        roomId: String,
        seatNumber: Int,
        occupant: RoomParticipant,
        networkUserId: String,
        attachDisconnect: Boolean,
        previousSeatNumber: Int? = null
    ) {
        val db = getDatabase(context) ?: return
        val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
        try {
            if (previousSeatNumber != null && previousSeatNumber > 0 && previousSeatNumber != seatNumber) {
                val prevRef = roomRef.child(NODE_LIVE_SEATS).child("seat_$previousSeatNumber")
                prevRef.onDisconnect().cancel()
                prevRef.removeValue().await()
            }
            val seatRef = roomRef.child(NODE_LIVE_SEATS).child("seat_$seatNumber")
            val payload = mapOf<String, Any?>(
                "seatNumber" to seatNumber,
                "userId" to networkUserId,
                "name" to occupant.name,
                "uid" to occupant.uid,
                "avatarIndex" to occupant.avatarIndex,
                "avatarUrl" to occupant.avatarUrl,
                "frameId" to occupant.frameId.orEmpty(),
                "bubbleId" to occupant.bubbleId.orEmpty(),
                "role" to occupant.role.name,
                "isMicOn" to occupant.isMicOn,
                "isMutedByMod" to occupant.isMutedByMod,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            seatRef.setValue(payload).await()
            if (attachDisconnect) {
                seatRef.onDisconnect().removeValue()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun clearSeatOccupant(
        context: Context,
        roomId: String,
        seatNumber: Int,
        cancelDisconnect: Boolean
    ) {
        val db = getDatabase(context) ?: return
        val seatRef = db.reference.child(NODE_ROOMS).child(roomId).child(NODE_LIVE_SEATS).child("seat_$seatNumber")
        try {
            if (cancelDisconnect) {
                seatRef.onDisconnect().cancel()
            }
            seatRef.removeValue().await()
        } catch (_: Exception) {
        }
    }

    suspend fun updateSeatLock(
        context: Context,
        roomId: String,
        seatNumber: Int,
        locked: Boolean
    ) {
        val db = getDatabase(context) ?: return
        try {
            db.reference.child(NODE_ROOMS).child(roomId)
                .child(NODE_SEAT_LOCKS).child("seat_$seatNumber")
                .setValue(if (locked) true else null).await()
        } catch (_: Exception) {
        }
    }

    suspend fun updateAllSeatLocks(
        context: Context,
        roomId: String,
        seatNumbers: List<Int>,
        locked: Boolean
    ) {
        val db = getDatabase(context) ?: return
        try {
            val updates = mutableMapOf<String, Any?>()
            seatNumbers.forEach { num ->
                updates["seat_$num"] = if (locked) true else null
            }
            db.reference.child(NODE_ROOMS).child(roomId)
                .child(NODE_SEAT_LOCKS).updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun muteAllSeatsRemote(
        context: Context,
        roomId: String,
        seatNumbersToMute: List<Int>
    ) {
        val db = getDatabase(context) ?: return
        val seatsRef = db.reference.child(NODE_ROOMS).child(roomId).child(NODE_LIVE_SEATS)
        try {
            val updates = mutableMapOf<String, Any?>()
            seatNumbersToMute.forEach { num ->
                updates["seat_$num/isMicOn"] = false
                updates["seat_$num/isMutedByMod"] = true
                updates["seat_$num/updatedAt"] = ServerValue.TIMESTAMP
            }
            if (updates.isNotEmpty()) {
                seatsRef.updateChildren(updates).await()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun pushRoomChatMessage(
        context: Context,
        roomId: String,
        senderNetworkId: String,
        message: RoomChatMessage
    ) {
        val db = getDatabase(context) ?: return
        val key = sanitizeKey(message.id)
        try {
            val payload = mapOf<String, Any?>(
                "id" to message.id,
                "senderId" to senderNetworkId,
                "senderName" to message.senderName,
                "text" to message.text,
                "isSystem" to message.isSystem,
                "giftIconUrl" to message.giftIconUrl.orEmpty(),
                "giftFallbackEmoji" to message.giftFallbackEmoji.orEmpty(),
                "giftPrefixText" to message.giftPrefixText.orEmpty(),
                "giftSuffixText" to message.giftSuffixText.orEmpty(),
                "bubbleId" to message.bubbleId.orEmpty(),
                "timestamp" to ServerValue.TIMESTAMP
            )
            db.reference.child(NODE_ROOMS).child(roomId)
                .child(NODE_LIVE_CHAT).child(key)
                .setValue(payload).await()
        } catch (_: Exception) {
        }
    }

    suspend fun clearRoomChatRemote(context: Context, roomId: String) {
        val db = getDatabase(context) ?: return
        val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
        try {
            roomRef.updateChildren(
                mapOf<String, Any?>(
                    NODE_LIVE_CHAT to null,
                    "chatClearedAt" to ServerValue.TIMESTAMP
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun kickUserRemote(
        context: Context,
        roomId: String,
        targetNetworkId: String,
        seatNumber: Int?
    ) {
        val db = getDatabase(context) ?: return
        val key = sanitizeKey(targetNetworkId)
        val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_PRESENCE/$key" to null,
                "$NODE_KICKED_USERS/$key" to ServerValue.TIMESTAMP
            )
            if (seatNumber != null && seatNumber > 0) {
                updates["$NODE_LIVE_SEATS/seat_$seatNumber"] = null
            }
            roomRef.updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    fun observeLiveRoomSession(
        context: Context,
        roomId: String,
        localNetworkId: String,
        onChanged: (LiveRoomRealtimeSnapshot) -> Unit
    ): ValueEventListener? {
        val db = getDatabase(context) ?: return null
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val isLive = snapshot.child("isLive").getValue(Boolean::class.java) ?: true
                val seatCount = (snapshot.child("seatCount").getValue(Int::class.java) ?: 8).coerceIn(8, 20)
                val chatClearedAt = snapshot.child("chatClearedAt").getValue(Long::class.java) ?: 0L

                val presenceList = snapshot.child(NODE_PRESENCE).children.mapNotNull { pSnap ->
                    val rawUid = pSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
                    val roleStr = pSnap.child("role").getValue(String::class.java).orEmpty()
                    val role = RoomRole.entries.firstOrNull { it.name == roleStr } ?: RoomRole.MEMBER
                    val participant = RoomParticipant(
                        userId = rawUid,
                        name = pSnap.child("name").getValue(String::class.java).orEmpty().ifBlank { "User" },
                        uid = pSnap.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1001" },
                        avatarIndex = pSnap.child("avatarIndex").getValue(Int::class.java) ?: 0,
                        avatarUrl = pSnap.child("avatarUrl").getValue(String::class.java).orEmpty(),
                        frameId = pSnap.child("frameId").getValue(String::class.java).orEmpty().ifBlank { null },
                        bubbleId = pSnap.child("bubbleId").getValue(String::class.java).orEmpty().ifBlank { null },
                        role = role,
                        isMicOn = false
                    )
                    RoomPresenceParticipant(
                        participant = participant,
                        entryEffectId = pSnap.child("entryEffectId").getValue(String::class.java).orEmpty().ifBlank { null },
                        vipLevel = pSnap.child("vipLevel").getValue(Int::class.java) ?: 0,
                        joinedAt = pSnap.child("joinedAt").getValue(Long::class.java) ?: 0L
                    )
                }

                val seatOccupants = mutableMapOf<Int, RoomParticipant>()
                for (sSnap in snapshot.child(NODE_LIVE_SEATS).children) {
                    val keyNum = sSnap.key?.removePrefix("seat_")?.toIntOrNull()
                    val seatNum = sSnap.child("seatNumber").getValue(Int::class.java) ?: keyNum ?: continue
                    val rawUid = sSnap.child("userId").getValue(String::class.java) ?: continue
                    val roleStr = sSnap.child("role").getValue(String::class.java).orEmpty()
                    val role = RoomRole.entries.firstOrNull { it.name == roleStr } ?: RoomRole.MEMBER
                    seatOccupants[seatNum] = RoomParticipant(
                        userId = rawUid,
                        name = sSnap.child("name").getValue(String::class.java).orEmpty().ifBlank { "User" },
                        uid = sSnap.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1001" },
                        avatarIndex = sSnap.child("avatarIndex").getValue(Int::class.java) ?: 0,
                        avatarUrl = sSnap.child("avatarUrl").getValue(String::class.java).orEmpty(),
                        frameId = sSnap.child("frameId").getValue(String::class.java).orEmpty().ifBlank { null },
                        bubbleId = sSnap.child("bubbleId").getValue(String::class.java).orEmpty().ifBlank { null },
                        role = role,
                        isMicOn = sSnap.child("isMicOn").getValue(Boolean::class.java) ?: false,
                        isMutedByMod = sSnap.child("isMutedByMod").getValue(Boolean::class.java) ?: false
                    )
                }

                val seatLocks = mutableMapOf<Int, Boolean>()
                for (lSnap in snapshot.child(NODE_SEAT_LOCKS).children) {
                    val seatNum = lSnap.key?.removePrefix("seat_")?.toIntOrNull() ?: continue
                    if (lSnap.getValue(Boolean::class.java) == true) {
                        seatLocks[seatNum] = true
                    }
                }

                val rawChats = mutableListOf<Pair<Long, RoomChatMessage>>()
                for (cSnap in snapshot.child(NODE_LIVE_CHAT).children) {
                    val msgId = cSnap.child("id").getValue(String::class.java) ?: cSnap.key ?: continue
                    val ts = cSnap.child("timestamp").getValue(Long::class.java) ?: 0L
                    if (chatClearedAt > 0L && ts in 1L..chatClearedAt) continue
                    val senderId = cSnap.child("senderId").getValue(String::class.java).orEmpty()
                    val isSystem = cSnap.child("isSystem").getValue(Boolean::class.java) ?: false
                    rawChats.add(
                        ts to RoomChatMessage(
                            id = msgId,
                            senderName = cSnap.child("senderName").getValue(String::class.java).orEmpty(),
                            text = cSnap.child("text").getValue(String::class.java).orEmpty(),
                            isSystem = isSystem,
                            isFromMe = !isSystem && localNetworkId.isNotBlank() && senderId == localNetworkId,
                            giftIconUrl = cSnap.child("giftIconUrl").getValue(String::class.java).orEmpty().ifBlank { null },
                            giftFallbackEmoji = cSnap.child("giftFallbackEmoji").getValue(String::class.java).orEmpty().ifBlank { null },
                            giftPrefixText = cSnap.child("giftPrefixText").getValue(String::class.java).orEmpty().ifBlank { null },
                            giftSuffixText = cSnap.child("giftSuffixText").getValue(String::class.java).orEmpty().ifBlank { null },
                            bubbleId = cSnap.child("bubbleId").getValue(String::class.java).orEmpty().ifBlank { null }
                        )
                    )
                }
                val sortedMessages = rawChats.sortedBy { it.first }.map { it.second }.takeLast(80)

                val adminIds = snapshot.child("adminIds").children.mapNotNull {
                    it.getValue(String::class.java)
                }.toSet()

                val blocked = snapshot.child("blockedUsers").children.mapNotNull { bSnap ->
                    val bUid = bSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
                    RoomParticipant(
                        userId = bUid,
                        name = bSnap.child("name").getValue(String::class.java).orEmpty().ifBlank { "User" },
                        uid = bSnap.child("uid").getValue(String::class.java).orEmpty().ifBlank { "1002" },
                        avatarIndex = bSnap.child("avatarIndex").getValue(Int::class.java) ?: 0,
                        avatarUrl = bSnap.child("avatarUrl").getValue(String::class.java).orEmpty(),
                        role = RoomRole.MEMBER
                    )
                }

                val kickedMap = mutableMapOf<String, Long>()
                for (kSnap in snapshot.child(NODE_KICKED_USERS).children) {
                    val kId = kSnap.key ?: continue
                    val ts = kSnap.getValue(Long::class.java) ?: 0L
                    kickedMap[kId] = ts
                }

                onChanged(
                    LiveRoomRealtimeSnapshot(
                        roomId = roomId,
                        isLive = isLive,
                        seatCount = seatCount,
                        presence = presenceList,
                        seatOccupants = seatOccupants,
                        seatLocks = seatLocks,
                        messages = sortedMessages,
                        adminIds = adminIds,
                        blockedUsers = blocked,
                        kickedTimestamps = kickedMap,
                        chatClearedAt = chatClearedAt
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        return try {
            db.reference.child(NODE_ROOMS).child(roomId).addValueEventListener(listener)
            listener
        } catch (_: Exception) {
            null
        }
    }

    fun removeLiveRoomObserver(context: Context, roomId: String, listener: ValueEventListener?) {
        if (listener == null) return
        val db = getDatabase(context) ?: return
        try {
            db.reference.child(NODE_ROOMS).child(roomId).removeEventListener(listener)
        } catch (_: Exception) {
        }
    }

    private fun incrementPeriodNode(
        ref: com.google.firebase.database.DatabaseReference,
        totalField: String,
        todayField: String,
        weekField: String,
        monthField: String,
        dayKeyField: String,
        weekKeyField: String,
        monthKeyField: String,
        delta: Long
    ) {
        if (delta <= 0L) return
        val dayKey = currentDayKey()
        val weekKey = currentWeekKey()
        val monthKey = currentMonthKey()
        ref.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                @Suppress("UNCHECKED_CAST")
                val map = (currentData.value as? Map<String, Any?>)?.toMutableMap() ?: mutableMapOf()
                fun asLong(k: String): Long = (map[k] as? Number)?.toLong() ?: (map[k] as? String)?.toLongOrNull() ?: 0L

                val oldTotal = asLong(totalField)
                val oldToday = if (map[dayKeyField] == dayKey) asLong(todayField) else 0L
                val oldWeek = if (map[weekKeyField] == weekKey) asLong(weekField) else 0L
                val oldMonth = if (map[monthKeyField] == monthKey) asLong(monthField) else 0L

                map[totalField] = oldTotal + delta
                map[todayField] = oldToday + delta
                map[weekField] = oldWeek + delta
                map[monthField] = oldMonth + delta
                map[dayKeyField] = dayKey
                map[weekKeyField] = weekKey
                map[monthKeyField] = monthKey
                currentData.value = map
                return Transaction.success(currentData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {}
        })
    }

    suspend fun syncUserEconomyStats(
        context: Context,
        ownerUid: String,
        name: String,
        avatarUrl: String,
        equippedFrameId: String?,
        level: Int,
        wealthXp: Long,
        followersCount: Int
    ) {
        val db = getDatabase(context) ?: return
        val userKey = resolveUserKey(ownerUid)
        val authUid = currentAuthUid()
        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_USERS/$userKey/ownerUid" to ownerUid.ifBlank { "1001" },
                "$NODE_USERS/$userKey/name" to name.trim(),
                "$NODE_USERS/$userKey/avatarUrl" to avatarUrl.trim(),
                "$NODE_USERS/$userKey/equippedFrameId" to equippedFrameId.orEmpty(),
                "$NODE_USERS/$userKey/level" to level,
                "$NODE_USERS/$userKey/wealthXp" to wealthXp,
                "$NODE_USERS/$userKey/followersCount" to followersCount
            )
            if (authUid.isNotBlank()) {
                updates["$NODE_USERS/$userKey/authUid"] = authUid
            }
            db.reference.updateChildren(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun recordGiftRankingStats(
        context: Context,
        roomId: String?,
        senderUid: String,
        senderName: String,
        senderAvatarUrl: String,
        senderFrameId: String?,
        senderLevel: Int,
        senderWealthXp: Long,
        recipientNetworkIds: List<String>,
        totalDiamonds: Long,
        perRecipientDiamonds: Long
    ) {
        if (totalDiamonds <= 0L) return
        val db = getDatabase(context) ?: return
        val senderKey = resolveUserKey(senderUid)
        val authUid = currentAuthUid()

        try {
            // 1. Ensure sender metadata & wealthXp are fresh, then increment sender gift/wealth period counters
            val senderUpdates = mapOf<String, Any?>(
                "ownerUid" to senderUid.ifBlank { "1001" },
                "name" to senderName.trim(),
                "avatarUrl" to senderAvatarUrl.trim(),
                "equippedFrameId" to senderFrameId.orEmpty(),
                "level" to senderLevel,
                "wealthXp" to senderWealthXp
            )
            val senderRef = db.reference.child(NODE_USERS).child(senderKey)
            senderRef.updateChildren(senderUpdates).await()
            incrementPeriodNode(
                ref = senderRef,
                totalField = "giftTotal",
                todayField = "giftToday",
                weekField = "giftWeek",
                monthField = "giftMonth",
                dayKeyField = "giftDayKey",
                weekKeyField = "giftWeekKey",
                monthKeyField = "giftMonthKey",
                delta = totalDiamonds
            )
            incrementPeriodNode(
                ref = senderRef,
                totalField = "wealthTotal",
                todayField = "wealthToday",
                weekField = "wealthWeek",
                monthField = "wealthMonth",
                dayKeyField = "wealthDayKey",
                weekKeyField = "wealthWeekKey",
                monthKeyField = "wealthMonthKey",
                delta = totalDiamonds
            )

            // 2. Increment Room gift heat if inside a room
            if (!roomId.isNullOrBlank()) {
                val roomRef = db.reference.child(NODE_ROOMS).child(roomId)
                incrementPeriodNode(
                    ref = roomRef,
                    totalField = "giftScoreTotal",
                    todayField = "giftScoreToday",
                    weekField = "giftScoreWeek",
                    monthField = "giftScoreMonth",
                    dayKeyField = "giftDayKey",
                    weekKeyField = "giftWeekKey",
                    monthKeyField = "giftMonthKey",
                    delta = totalDiamonds
                )
            }

            // 3. Increment each recipient host's Host Ranking score
            if (perRecipientDiamonds > 0L) {
                recipientNetworkIds.distinct().forEach { rawId ->
                    val targetKey = when {
                        rawId == RoomController.LOCAL_USER_ID || rawId == senderUid -> senderKey
                        rawId.startsWith("uid_") -> rawId
                        else -> sanitizeKey(rawId)
                    }
                    val resolvedTargetKey = if (targetKey == RoomController.LOCAL_USER_ID && authUid.isNotBlank()) {
                        authUid
                    } else {
                        targetKey
                    }
                    if (resolvedTargetKey.isNotBlank()) {
                        val targetRef = db.reference.child(NODE_USERS).child(resolvedTargetKey)
                        incrementPeriodNode(
                            ref = targetRef,
                            totalField = "hostTotal",
                            todayField = "hostToday",
                            weekField = "hostWeek",
                            monthField = "hostMonth",
                            dayKeyField = "hostDayKey",
                            weekKeyField = "hostWeekKey",
                            monthKeyField = "hostMonthKey",
                            delta = perRecipientDiamonds
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun syncFamilyStats(
        context: Context,
        familyName: String,
        leaderProfile: UserProfile,
        memberCount: Int,
        pointsTotal: Long,
        pointsDelta: Long = 0L
    ) {
        val db = getDatabase(context) ?: return
        val cleanName = familyName.trim()
        if (cleanName.isBlank()) return
        val key = sanitizeKey(cleanName.lowercase())
        val famRef = db.reference.child(NODE_FAMILIES).child(key)
        try {
            famRef.updateChildren(
                mapOf<String, Any?>(
                    "id" to key,
                    "name" to cleanName,
                    "leaderUid" to leaderProfile.uid.ifBlank { "1001" },
                    "leaderName" to leaderProfile.name.ifBlank { "Leader" },
                    "leaderAvatarUrl" to leaderProfile.avatarUrl,
                    "leaderFrameId" to leaderProfile.equippedFrameId.orEmpty(),
                    "memberCount" to memberCount.coerceAtLeast(1),
                    "pointsTotal" to pointsTotal
                )
            ).await()
            if (pointsDelta > 0L) {
                incrementPeriodNode(
                    ref = famRef,
                    totalField = "pointsTotal",
                    todayField = "pointsToday",
                    weekField = "pointsWeek",
                    monthField = "pointsMonth",
                    dayKeyField = "pointsDayKey",
                    weekKeyField = "pointsWeekKey",
                    monthKeyField = "pointsMonthKey",
                    delta = pointsDelta
                )
            }
        } catch (_: Exception) {
        }
    }

    fun observeLeaderboardData(
        context: Context,
        onChanged: (users: List<FirebaseUserRankRecord>, families: List<FirebaseFamilyRankRecord>) -> Unit
    ): Pair<ValueEventListener?, ValueEventListener?> {
        val db = getDatabase(context) ?: return null to null
        var latestUsers = emptyList<FirebaseUserRankRecord>()
        var latestFamilies = emptyList<FirebaseFamilyRankRecord>()

        val usersListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dayKey = currentDayKey()
                val weekKey = currentWeekKey()
                val monthKey = currentMonthKey()
                val list = mutableListOf<FirebaseUserRankRecord>()
                for (child in snapshot.children) {
                    val userId = child.key ?: continue
                    val uid = child.child("ownerUid").getValue(String::class.java)?.trim().orEmpty()
                    val name = child.child("name").getValue(String::class.java)?.trim().orEmpty()
                    if (uid.isBlank() && name.isBlank()) continue
                    val wDayOk = child.child("wealthDayKey").getValue(String::class.java) == dayKey
                    val wWeekOk = child.child("wealthWeekKey").getValue(String::class.java) == weekKey
                    val wMonthOk = child.child("wealthMonthKey").getValue(String::class.java) == monthKey
                    val gDayOk = child.child("giftDayKey").getValue(String::class.java) == dayKey
                    val gWeekOk = child.child("giftWeekKey").getValue(String::class.java) == weekKey
                    val gMonthOk = child.child("giftMonthKey").getValue(String::class.java) == monthKey
                    val hDayOk = child.child("hostDayKey").getValue(String::class.java) == dayKey
                    val hWeekOk = child.child("hostWeekKey").getValue(String::class.java) == weekKey
                    val hMonthOk = child.child("hostMonthKey").getValue(String::class.java) == monthKey

                    list.add(
                        FirebaseUserRankRecord(
                            userId = userId,
                            uid = uid.ifBlank { "1001" },
                            name = name.ifBlank { "Aura User" },
                            avatarUrl = child.child("avatarUrl").getValue(String::class.java).orEmpty(),
                            equippedFrameId = child.child("equippedFrameId").getValue(String::class.java).orEmpty().ifBlank { null },
                            level = (readLongField(child, "level").toInt()).coerceAtLeast(1),
                            wealthXp = readLongField(child, "wealthXp"),
                            wealthToday = if (wDayOk) readLongField(child, "wealthToday") else 0L,
                            wealthWeek = if (wWeekOk) readLongField(child, "wealthWeek") else 0L,
                            wealthMonth = if (wMonthOk) readLongField(child, "wealthMonth") else 0L,
                            giftToday = if (gDayOk) readLongField(child, "giftToday") else 0L,
                            giftWeek = if (gWeekOk) readLongField(child, "giftWeek") else 0L,
                            giftMonth = if (gMonthOk) readLongField(child, "giftMonth") else 0L,
                            giftTotal = readLongField(child, "giftTotal"),
                            hostToday = if (hDayOk) readLongField(child, "hostToday") else 0L,
                            hostWeek = if (hWeekOk) readLongField(child, "hostWeek") else 0L,
                            hostMonth = if (hMonthOk) readLongField(child, "hostMonth") else 0L,
                            hostTotal = readLongField(child, "hostTotal"),
                            followersCount = readLongField(child, "followersCount").toInt()
                        )
                    )
                }
                latestUsers = list
                onChanged(latestUsers, latestFamilies)
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val familiesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dayKey = currentDayKey()
                val weekKey = currentWeekKey()
                val monthKey = currentMonthKey()
                val list = mutableListOf<FirebaseFamilyRankRecord>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val name = child.child("name").getValue(String::class.java)?.trim().orEmpty()
                    if (name.isBlank()) continue
                    val pDayOk = child.child("pointsDayKey").getValue(String::class.java) == dayKey
                    val pWeekOk = child.child("pointsWeekKey").getValue(String::class.java) == weekKey
                    val pMonthOk = child.child("pointsMonthKey").getValue(String::class.java) == monthKey
                    list.add(
                        FirebaseFamilyRankRecord(
                            id = id,
                            name = name,
                            leaderUid = child.child("leaderUid").getValue(String::class.java).orEmpty().ifBlank { "1001" },
                            leaderName = child.child("leaderName").getValue(String::class.java).orEmpty().ifBlank { "Leader" },
                            leaderAvatarUrl = child.child("leaderAvatarUrl").getValue(String::class.java).orEmpty(),
                            leaderFrameId = child.child("leaderFrameId").getValue(String::class.java).orEmpty().ifBlank { null },
                            memberCount = readLongField(child, "memberCount").toInt().coerceAtLeast(1),
                            pointsTotal = readLongField(child, "pointsTotal"),
                            pointsToday = if (pDayOk) readLongField(child, "pointsToday") else 0L,
                            pointsWeek = if (pWeekOk) readLongField(child, "pointsWeek") else 0L,
                            pointsMonth = if (pMonthOk) readLongField(child, "pointsMonth") else 0L
                        )
                    )
                }
                latestFamilies = list
                onChanged(latestUsers, latestFamilies)
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        return try {
            db.reference.child(NODE_USERS).addValueEventListener(usersListener)
            db.reference.child(NODE_FAMILIES).addValueEventListener(familiesListener)
            usersListener to familiesListener
        } catch (_: Exception) {
            null to null
        }
    }

    fun removeLeaderboardObserver(
        context: Context,
        listeners: Pair<ValueEventListener?, ValueEventListener?>
    ) {
        val db = getDatabase(context) ?: return
        try {
            listeners.first?.let { db.reference.child(NODE_USERS).removeEventListener(it) }
            listeners.second?.let { db.reference.child(NODE_FAMILIES).removeEventListener(it) }
        } catch (_: Exception) {
        }
    }
}
