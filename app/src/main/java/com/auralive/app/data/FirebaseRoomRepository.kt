package com.auralive.app.data

import android.content.Context
import com.auralive.app.auth.AuthManager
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

object FirebaseRoomRepository {

    private const val NODE_ROOMS = "rooms"
    private const val NODE_USERS = "users"
    private const val NODE_USERS_BY_UID = "usersByUid"
    private const val NODE_COUNTERS = "counters"
    private const val KEY_NEXT_USER_UID = "nextUserUid"
    private const val START_USER_UID = 1001L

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
        equippedGiftPattiId: String? = null
    ) {
        val db = getDatabase(context) ?: return
        val cleanUid = ownerUid.ifBlank { "1001" }
        val userKey = resolveUserKey(cleanUid)
        val authUid = currentAuthUid()
        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_USERS/$userKey/ownerUid" to cleanUid,
                "$NODE_USERS/$userKey/name" to name.trim(),
                "$NODE_USERS/$userKey/avatarUrl" to avatarUrl.trim(),
                "$NODE_USERS_BY_UID/$cleanUid/name" to name.trim(),
                "$NODE_USERS_BY_UID/$cleanUid/avatarUrl" to avatarUrl.trim()
            )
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
     */
    suspend fun allocateOrFetchUserUid(
        context: Context,
        email: String = "",
        preferredUid: String? = null
    ): String {
        val authUid = currentAuthUid()
        val seed = authUid.ifBlank { email.trim().lowercase() }
        val cleanPreferred = preferredUid?.trim().orEmpty()
        val db = getDatabase(context)
        if (db == null) {
            return cleanPreferred.ifBlank { fallbackDeterministicUid(seed) }
        }

        return try {
            if (authUid.isNotBlank()) {
                val existingUserSnap = db.reference.child(NODE_USERS).child(authUid).get().await()
                val existingUid = existingUserSnap.child("ownerUid").getValue(String::class.java)?.trim().orEmpty()
                if (existingUid.isNotBlank()) {
                    db.reference.child(NODE_USERS_BY_UID).child(existingUid).child("authUid")
                        .setValue(authUid).await()
                    return existingUid
                }
            }

            // Check if this authUid already owns a room and inherit its ownerUid
            if (authUid.isNotBlank()) {
                val roomsSnap = db.reference.child(NODE_ROOMS).get().await()
                for (child in roomsSnap.children) {
                    val rAuth = child.child("ownerAuthUid").getValue(String::class.java).orEmpty()
                    val rUid = child.child("ownerUid").getValue(String::class.java)?.trim().orEmpty()
                    if (rAuth == authUid && rUid.isNotBlank()) {
                        db.reference.updateChildren(
                            mapOf(
                                "$NODE_USERS/$authUid/ownerUid" to rUid,
                                "$NODE_USERS_BY_UID/$rUid/authUid" to authUid
                            )
                        ).await()
                        return rUid
                    }
                }
            }

            // Collect all numeric UIDs already claimed across users, usersByUid, and rooms
            val usedUids = mutableSetOf<Long>()
            var maxUid = START_USER_UID - 1L
            fun recordUid(raw: String?, ownerAuth: String?) {
                val num = raw?.trim()?.toLongOrNull() ?: return
                if (num > maxUid && num < 100000L) maxUid = num
                if (ownerAuth.isNullOrBlank() || ownerAuth != authUid) {
                    usedUids.add(num)
                }
            }

            val usersSnap = db.reference.child(NODE_USERS).get().await()
            for (uChild in usersSnap.children) {
                recordUid(uChild.child("ownerUid").getValue(String::class.java), uChild.key)
            }
            val byUidSnap = db.reference.child(NODE_USERS_BY_UID).get().await()
            for (bChild in byUidSnap.children) {
                recordUid(bChild.key, bChild.child("authUid").getValue(String::class.java))
            }
            val roomsSnap = db.reference.child(NODE_ROOMS).get().await()
            for (rChild in roomsSnap.children) {
                recordUid(
                    rChild.child("ownerUid").getValue(String::class.java),
                    rChild.child("ownerAuthUid").getValue(String::class.java)
                )
            }

            val preferredNum = cleanPreferred.toLongOrNull()
            val chosenUid = if (preferredNum != null && !usedUids.contains(preferredNum)) {
                preferredNum.toString()
            } else {
                val minNext = maxOf(START_USER_UID, maxUid + 1L)
                val allocated = CompletableDeferred<Long>()
                db.reference.child(NODE_COUNTERS).child(KEY_NEXT_USER_UID)
                    .runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            val currentVal = (currentData.value as? Number)?.toLong() ?: START_USER_UID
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
                db.reference.updateChildren(
                    mapOf(
                        "$NODE_USERS/$authUid/ownerUid" to chosenUid,
                        "$NODE_USERS_BY_UID/$chosenUid/authUid" to authUid
                    )
                ).await()
            }
            chosenUid
        } catch (_: Exception) {
            cleanPreferred.takeIf { it.isNotBlank() && it != "1001" }
                ?: fallbackDeterministicUid(seed)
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

        val membersPayload = buildMembersPayload(members, room.ownerId, moderation.adminIds)
        val blockedPayload = moderation.blockedUsers.map { p ->
            mapOf(
                "userId" to p.userId,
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
            "ownerId" to room.ownerId,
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
            "adminIds" to moderation.adminIds.toList(),
            "joinedMemberIds" to moderation.joinedMemberIds.toList(),
            "members" to membersPayload,
            "blockedUsers" to blockedPayload,
            "updatedAt" to ServerValue.TIMESTAMP
        )

        try {
            val updates = mutableMapOf<String, Any?>(
                "$NODE_ROOMS/${room.id}" to roomMap,
                "$NODE_USERS/$userKey/myRoomId" to room.id,
                "$NODE_USERS/$userKey/myRoomUid" to room.uid,
                "$NODE_USERS/$userKey/ownerUid" to cleanOwnerUid,
                "$NODE_USERS_BY_UID/$cleanOwnerUid/myRoomId" to room.id
            )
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
        try {
            val membersPayload = buildMembersPayload(members, ownerId, moderation.adminIds)
            val blockedPayload = moderation.blockedUsers.map { p ->
                mapOf(
                    "userId" to p.userId,
                    "name" to p.name,
                    "uid" to p.uid,
                    "avatarIndex" to p.avatarIndex,
                    "avatarUrl" to p.avatarUrl
                )
            }
            val updates = mapOf<String, Any?>(
                "members" to membersPayload,
                "adminIds" to moderation.adminIds.toList(),
                "joinedMemberIds" to moderation.joinedMemberIds.toList(),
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
                storedOwnerId.takeIf {
                    it.isNotBlank() && it != RoomController.LOCAL_USER_ID
                } ?: "owner_$safeOwner"
            }

            val photoRaw = child.child("photoPath").getValue(String::class.java).orEmpty()
            val badgeRaw = child.child("badge").getValue(String::class.java).orEmpty()
            val frameRaw = child.child("hostFrameId").getValue(String::class.java).orEmpty()
            val category = child.child("category").getValue(String::class.java).orEmpty().ifBlank { "Music" }

            val room = LiveRoom(
                id = id,
                name = name,
                hostName = child.child("hostName").getValue(String::class.java).orEmpty().ifBlank { "Aura Host" },
                category = category,
                listenerCount = child.child("listenerCount").getValue(String::class.java).orEmpty().ifBlank { "0" },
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
                wallpaperUrl = child.child("wallpaperUrl").getValue(String::class.java).orEmpty()
            )
            rooms.add(room)

            val adminIds = child.child("adminIds").children.mapNotNull {
                it.getValue(String::class.java)
            }.toSet()
            val joinedIds = child.child("joinedMemberIds").children.mapNotNull {
                it.getValue(String::class.java)
            }.toSet()
            val members = child.child("members").children.mapNotNull { mSnap ->
                val mUserId = mSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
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
                val bUserId = bSnap.child("userId").getValue(String::class.java) ?: return@mapNotNull null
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
}
