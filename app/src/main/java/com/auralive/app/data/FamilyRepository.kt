package com.auralive.app.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Firestore + local daily-task repository for the Aura Live Family system.
 * Uses single-field queries only (no manual composite indexes required) and
 * atomic transactions for family creation (20,000 Diamonds), task claims,
 * vault rewards/boosts, and gift EXP crediting.
 */
object FamilyRepository {

    private const val COL_COUNTERS = "counters"
    private const val DOC_FAMILY_COUNTER = "familyCounter"
    private const val COL_USERS = "users"
    private const val COL_FAMILIES = "families"
    private const val SUB_MEMBERS = "members"
    private const val SUB_REQUESTS = "requests"
    private const val SUB_TRENDS = "trends"
    private const val SUB_VAULT_HISTORY = "vaultHistory"
    private const val SUB_VAULT_REWARDS = "vaultRewards"

    private const val PREFS_FAMILY = "aura_family_local_prefs"

    private fun prefs(context: Context): SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_FAMILY, Context.MODE_PRIVATE)

    fun readDailyTaskState(context: Context, authUid: String): FamilyDailyTaskState {
        val today = FirebaseRoomRepository.currentDayKey()
        val cleanUid = authUid.ifBlank { "local" }
        val p = prefs(context)
        val storedDay = p.getString("task_day_$cleanUid", "").orEmpty()
        if (storedDay != today) {
            return FamilyDailyTaskState(dayKey = today)
        }
        val stay = p.getInt("task_stay_$cleanUid", 0)
        val mic = p.getInt("task_mic_$cleanUid", 0)
        val claimed = p.getStringSet("task_claimed_$cleanUid", emptySet()).orEmpty().toSet()
        return FamilyDailyTaskState(
            dayKey = today,
            stayMinutes = stay,
            micMinutes = mic,
            claimedTaskIds = claimed
        )
    }

    private fun writeDailyTaskState(context: Context, authUid: String, state: FamilyDailyTaskState) {
        val cleanUid = authUid.ifBlank { "local" }
        prefs(context).edit()
            .putString("task_day_$cleanUid", state.dayKey)
            .putInt("task_stay_$cleanUid", state.stayMinutes)
            .putInt("task_mic_$cleanUid", state.micMinutes)
            .putStringSet("task_claimed_$cleanUid", state.claimedTaskIds)
            .apply()
    }

    fun tickLocalFamilyRoomMinutes(context: Context, authUid: String, micOn: Boolean): FamilyDailyTaskState {
        val current = readDailyTaskState(context, authUid)
        val updated = current.copy(
            stayMinutes = current.stayMinutes + 1,
            micMinutes = if (micOn) current.micMinutes + 1 else current.micMinutes
        )
        writeDailyTaskState(context, authUid, updated)
        return updated
    }

    private fun markTaskClaimedLocally(context: Context, authUid: String, taskId: String): FamilyDailyTaskState {
        val current = readDailyTaskState(context, authUid)
        val updated = current.copy(claimedTaskIds = current.claimedTaskIds + taskId)
        writeDailyTaskState(context, authUid, updated)
        return updated
    }

    fun getPendingJoinFamilyId(context: Context, authUid: String): String {
        val cleanUid = authUid.ifBlank { return "" }
        return prefs(context).getString("pending_join_$cleanUid", "").orEmpty()
    }

    private fun setPendingJoinFamilyId(context: Context, authUid: String, familyId: String) {
        val cleanUid = authUid.ifBlank { return }
        prefs(context).edit().putString("pending_join_$cleanUid", familyId).apply()
    }

    private fun docToFamilyDetail(
        doc: com.google.firebase.firestore.DocumentSnapshot,
        monthlyRank: Int = 0
    ): FamilyDetail? {
        if (!doc.exists()) return null
        val name = doc.getString("name")?.trim().orEmpty()
        if (name.isBlank()) return null
        val dayKey = FirebaseRoomRepository.currentDayKey()
        val weekKey = FirebaseRoomRepository.currentWeekKey()
        val monthKey = FirebaseRoomRepository.currentMonthKey()
        val expTotal = doc.getLong("expTotal") ?: (doc.getLong("pointsTotal") ?: 0L)
        val levelInfo = FamilyConfig.computeLevelInfo(expTotal)
        val admins = (doc.get("adminAuthUids") as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            ?.toSet()
            .orEmpty()
        return FamilyDetail(
            id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id,
            numericId = doc.getString("numericId")?.ifBlank { doc.id } ?: doc.id,
            name = name,
            logoUrl = doc.getString("logoUrl").orEmpty(),
            declaration = doc.getString("declaration").orEmpty(),
            announcement = doc.getString("announcement").orEmpty(),
            country = doc.getString("country").orEmpty().ifBlank { "India" },
            leaderAuthUid = doc.getString("leaderAuthUid").orEmpty(),
            leaderUid = doc.getString("leaderUid").orEmpty(),
            leaderName = doc.getString("leaderName").orEmpty().ifBlank { "Leader" },
            leaderAvatarUrl = doc.getString("leaderAvatarUrl").orEmpty(),
            leaderFrameId = doc.getString("leaderFrameId")?.ifBlank { null },
            adminAuthUids = admins,
            memberCount = (doc.getLong("memberCount") ?: 1L).toInt().coerceAtLeast(1),
            maxMembers = (doc.getLong("maxMembers") ?: FamilyConfig.MAX_FAMILY_MEMBERS.toLong()).toInt(),
            expTotal = expTotal,
            level = levelInfo.level,
            vaultBalance = (doc.getLong("vaultBalance") ?: 0L).coerceAtLeast(0L),
            pointsTotal = doc.getLong("pointsTotal") ?: expTotal,
            pointsToday = if (doc.getString("pointsDayKey") == dayKey) (doc.getLong("pointsToday") ?: 0L) else 0L,
            pointsWeek = if (doc.getString("pointsWeekKey") == weekKey) (doc.getLong("pointsWeek") ?: 0L) else 0L,
            pointsMonth = if (doc.getString("pointsMonthKey") == monthKey) (doc.getLong("pointsMonth") ?: 0L) else 0L,
            monthlyRank = monthlyRank
        )
    }

    suspend fun fetchMyFamilyId(context: Context): String = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext ""
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext ""

        val userSnap = runCatching { fs.collection(COL_USERS).document(authUid).get().await() }.getOrNull()
        val storedFamId = userSnap?.getString("familyId").orEmpty()
        if (storedFamId.isNotBlank()) {
            // Confirm user is still a member (in case kicked/disbanded)
            val memberSnap = runCatching {
                fs.collection(COL_FAMILIES).document(storedFamId)
                    .collection(SUB_MEMBERS).document(authUid).get().await()
            }.getOrNull()
            if (memberSnap != null && memberSnap.exists()) {
                setPendingJoinFamilyId(context, authUid, "")
                return@withContext storedFamId
            } else if (memberSnap != null && !memberSnap.exists()) {
                // Only clear if family exists without member doc (e.g. kicked)
                val famSnap = runCatching { fs.collection(COL_FAMILIES).document(storedFamId).get().await() }.getOrNull()
                if (famSnap != null && famSnap.exists()) {
                    FirebaseRoomRepository.logWrite("fetchMyFamilyIdClearRemoved", "$COL_USERS/$authUid")
                    runCatching {
                        fs.collection(COL_USERS).document(authUid)
                            .update(mapOf("familyId" to "", "familyName" to ""))
                            .await()
                    }
                    return@withContext ""
                }
            }
            return@withContext storedFamId
        }

        // Check if a pending join request was approved by the family leader
        val pendingFamId = getPendingJoinFamilyId(context, authUid)
        if (pendingFamId.isNotBlank()) {
            val memberSnap = runCatching {
                fs.collection(COL_FAMILIES).document(pendingFamId)
                    .collection(SUB_MEMBERS).document(authUid).get().await()
            }.getOrNull()
            if (memberSnap != null && memberSnap.exists()) {
                val famSnap = runCatching { fs.collection(COL_FAMILIES).document(pendingFamId).get().await() }.getOrNull()
                val famName = famSnap?.getString("name").orEmpty()
                FirebaseRoomRepository.logWrite("fetchMyFamilyIdApprovedSync", "$COL_USERS/$authUid")
                runCatching {
                    fs.collection(COL_USERS).document(authUid)
                        .update(mapOf("familyId" to pendingFamId, "familyName" to famName))
                        .await()
                }
                setPendingJoinFamilyId(context, authUid, "")
                return@withContext pendingFamId
            } else {
                val reqSnap = runCatching {
                    fs.collection(COL_FAMILIES).document(pendingFamId)
                        .collection(SUB_REQUESTS).document(authUid).get().await()
                }.getOrNull()
                if (reqSnap != null && !reqSnap.exists()) {
                    setPendingJoinFamilyId(context, authUid, "")
                }
            }
        }
        ""
    }

    suspend fun fetchMyFamilyDetail(context: Context): FamilyDetail? = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext null
        val famId = fetchMyFamilyId(context)
        if (famId.isBlank()) return@withContext null
        val snap = runCatching { fs.collection(COL_FAMILIES).document(famId).get().await() }.getOrNull()
            ?: return@withContext null
        docToFamilyDetail(snap)
    }

    private suspend fun claimPendingVaultRewards(
        fs: FirebaseFirestore,
        authUid: String,
        familyId: String
    ): Int {
        if (authUid.isBlank() || familyId.isBlank()) return 0
        val snap = runCatching {
            fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_VAULT_REWARDS)
                .whereEqualTo("toAuthUid", authUid)
                .limit(20)
                .get()
                .await()
        }.getOrNull() ?: return 0

        val unclaimedDocs = snap.documents.filter { it.getBoolean("claimed") == false }
        if (unclaimedDocs.isEmpty()) return 0

        var totalClaimed = 0
        val userRef = fs.collection(COL_USERS).document(authUid)
        for (rewardDoc in unclaimedDocs) {
            val amount = (rewardDoc.getLong("amount") ?: 0L).toInt().coerceAtLeast(0)
            if (amount <= 0) continue
            val claimedNow = runCatching {
                FirebaseRoomRepository.logWrite("claimVaultReward", "$COL_USERS/$authUid", writeCount = 2)
                fs.runTransaction { tx ->
                    val rSnap = tx.get(rewardDoc.reference)
                    if (rSnap.getBoolean("claimed") != false) return@runTransaction 0
                    val uSnap = tx.get(userRef)
                    val curDiamonds = uSnap.getLong("diamond") ?: 0L
                    tx.update(rewardDoc.reference, mapOf("claimed" to true, "claimedAt" to System.currentTimeMillis()))
                    tx.update(userRef, "diamond", curDiamonds + amount.toLong())
                    amount
                }.await()
            }.getOrDefault(0)
            totalClaimed += claimedNow
        }
        return totalClaimed
    }

    suspend fun loadFamilyScreenBundle(
        context: Context,
        targetFamilyId: String? = null
    ): FamilyScreenBundle = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext FamilyScreenBundle()
        val authUid = FirebaseRoomRepository.currentAuthUid()
        val myFamilyId = fetchMyFamilyId(context)
        val resolvedId = targetFamilyId?.trim()?.takeIf { it.isNotBlank() } ?: myFamilyId
        val pendingId = if (myFamilyId.isBlank()) getPendingJoinFamilyId(context, authUid) else ""

        if (resolvedId.isBlank()) {
            return@withContext FamilyScreenBundle(
                myFamilyId = myFamilyId,
                pendingJoinFamilyId = pendingId
            )
        }

        var claimedDiamonds = 0
        if (resolvedId == myFamilyId && authUid.isNotBlank()) {
            claimedDiamonds = claimPendingVaultRewards(fs, authUid, resolvedId)
        }

        val famDoc = runCatching { fs.collection(COL_FAMILIES).document(resolvedId).get().await() }.getOrNull()
        val rankList = runCatching {
            fs.collection(COL_FAMILIES).orderBy("pointsMonth", Query.Direction.DESCENDING).limit(100).get().await()
        }.getOrNull()
        val rankIdx = rankList?.documents?.indexOfFirst { it.id == resolvedId } ?: -1
        val monthlyRank = if (rankIdx >= 0) rankIdx + 1 else 0

        val family = famDoc?.let { docToFamilyDetail(it, monthlyRank) }
            ?: return@withContext FamilyScreenBundle(
                myFamilyId = myFamilyId,
                pendingJoinFamilyId = pendingId,
                claimedRewardsDiamonds = claimedDiamonds
            )

        val membersSnap = runCatching {
            fs.collection(COL_FAMILIES).document(resolvedId)
                .collection(SUB_MEMBERS)
                .orderBy("expContributed", Query.Direction.DESCENDING)
                .limit(140)
                .get()
                .await()
        }.getOrNull()
        val members = membersSnap?.documents?.map { d ->
            FamilyMemberDetail(
                authUid = d.getString("authUid")?.ifBlank { d.id } ?: d.id,
                uid = d.getString("uid").orEmpty(),
                name = d.getString("name").orEmpty().ifBlank { "Member" },
                avatarUrl = d.getString("avatarUrl").orEmpty(),
                frameId = d.getString("frameId")?.ifBlank { null },
                role = d.getString("role").orEmpty().ifBlank { "member" },
                expContributed = d.getLong("expContributed") ?: 0L,
                charmContributed = d.getLong("charmContributed") ?: 0L,
                wealthContributed = d.getLong("wealthContributed") ?: 0L,
                activeMinutes = (d.getLong("activeMinutes") ?: 0L).toInt(),
                joinedAt = d.getLong("joinedAt") ?: 0L,
                lastActiveAt = d.getLong("lastActiveAt") ?: 0L
            )
        }.orEmpty()

        val requests = if (family.isLeaderOrAdmin(authUid)) {
            val reqSnap = runCatching {
                fs.collection(COL_FAMILIES).document(resolvedId)
                    .collection(SUB_REQUESTS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
            }.getOrNull()
            reqSnap?.documents?.map { d ->
                FamilyJoinRequest(
                    authUid = d.getString("authUid")?.ifBlank { d.id } ?: d.id,
                    uid = d.getString("uid").orEmpty(),
                    name = d.getString("name").orEmpty().ifBlank { "User" },
                    avatarUrl = d.getString("avatarUrl").orEmpty(),
                    frameId = d.getString("frameId")?.ifBlank { null },
                    level = (d.getLong("level") ?: 1L).toInt().coerceAtLeast(1),
                    message = d.getString("message").orEmpty(),
                    createdAt = d.getLong("createdAt") ?: 0L
                )
            }.orEmpty()
        } else {
            emptyList()
        }

        val trendsSnap = runCatching {
            fs.collection(COL_FAMILIES).document(resolvedId)
                .collection(SUB_TRENDS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
        }.getOrNull()
        val trends = trendsSnap?.documents?.map { d ->
            val liked = (d.get("likedByUids") as? List<*>)
                ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                ?.toSet()
                .orEmpty()
            FamilyTrendPost(
                id = d.id,
                authorAuthUid = d.getString("authorAuthUid").orEmpty(),
                authorUid = d.getString("authorUid").orEmpty(),
                authorName = d.getString("authorName").orEmpty().ifBlank { "Member" },
                authorAvatarUrl = d.getString("authorAvatarUrl").orEmpty(),
                authorFrameId = d.getString("authorFrameId")?.ifBlank { null },
                authorRole = d.getString("authorRole").orEmpty().ifBlank { "member" },
                text = d.getString("text").orEmpty(),
                imageUrl = d.getString("imageUrl").orEmpty(),
                topic = d.getString("topic").orEmpty(),
                likedByUids = liked,
                likesCount = (d.getLong("likesCount") ?: liked.size.toLong()).toInt().coerceAtLeast(0),
                createdAt = d.getLong("createdAt") ?: 0L
            )
        }.orEmpty()

        val vaultSnap = runCatching {
            fs.collection(COL_FAMILIES).document(resolvedId)
                .collection(SUB_VAULT_HISTORY)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
        }.getOrNull()
        val vaultHistory = vaultSnap?.documents?.map { d ->
            FamilyVaultEntry(
                id = d.id,
                type = d.getString("type").orEmpty(),
                amount = d.getLong("amount") ?: 0L,
                description = d.getString("description").orEmpty(),
                actorName = d.getString("actorName").orEmpty(),
                targetName = d.getString("targetName").orEmpty(),
                createdAt = d.getLong("createdAt") ?: 0L
            )
        }.orEmpty()

        FamilyScreenBundle(
            family = family,
            members = members,
            requests = requests,
            trends = trends,
            vaultHistory = vaultHistory,
            myFamilyId = myFamilyId,
            pendingJoinFamilyId = pendingId,
            claimedRewardsDiamonds = claimedDiamonds
        )
    }

    suspend fun searchOrBrowseFamilies(
        context: Context,
        query: String,
        country: String = ""
    ): List<FamilySummaryItem> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext emptyList()
        val cleanQuery = query.trim()
        val resultMap = LinkedHashMap<String, FamilySummaryItem>()

        fun snapToSummary(d: com.google.firebase.firestore.DocumentSnapshot): FamilySummaryItem? {
            val detail = docToFamilyDetail(d) ?: return null
            return FamilySummaryItem(
                id = detail.id,
                numericId = detail.numericId,
                name = detail.name,
                logoUrl = detail.logoUrl,
                level = detail.level,
                memberCount = detail.memberCount,
                maxMembers = detail.maxMembers,
                pointsTotal = detail.pointsTotal,
                country = detail.country,
                leaderName = detail.leaderName,
                declaration = detail.declaration
            )
        }

        if (cleanQuery.isNotBlank()) {
            val direct = runCatching { fs.collection(COL_FAMILIES).document(cleanQuery).get().await() }.getOrNull()
            direct?.let(::snapToSummary)?.let { resultMap[it.id] = it }
        }

        val listSnap = runCatching {
            fs.collection(COL_FAMILIES)
                .orderBy("pointsTotal", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
        }.getOrNull() ?: runCatching {
            fs.collection(COL_FAMILIES).limit(40).get().await()
        }.getOrNull()

        listSnap?.documents?.forEach { doc ->
            val item = snapToSummary(doc) ?: return@forEach
            val matchesCountry = country.isBlank() || item.country.equals(country, ignoreCase = true)
            val matchesQuery = cleanQuery.isBlank() ||
                item.name.contains(cleanQuery, ignoreCase = true) ||
                item.numericId.contains(cleanQuery, ignoreCase = true) ||
                item.id.contains(cleanQuery, ignoreCase = true)
            if (matchesQuery && (cleanQuery.isNotBlank() || matchesCountry)) {
                resultMap.putIfAbsent(item.id, item)
            }
        }
        resultMap.values.toList()
    }

    suspend fun createFamily(
        context: Context,
        name: String,
        declaration: String,
        announcement: String,
        logoUrl: String,
        userProfile: UserProfile
    ): Result<Pair<FamilyDetail, Int>> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Please sign in first"))
        }
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a family name"))
        }

        val userRef = fs.collection(COL_USERS).document(authUid)
        val counterRef = fs.collection(COL_COUNTERS).document(DOC_FAMILY_COUNTER)
        val dayKey = FirebaseRoomRepository.currentDayKey()
        val weekKey = FirebaseRoomRepository.currentWeekKey()
        val monthKey = FirebaseRoomRepository.currentMonthKey()
        val now = System.currentTimeMillis()
        val cost = FamilyConfig.CREATE_FAMILY_COST_DIAMONDS.toLong()

        try {
            FirebaseRoomRepository.logWrite("createFamily", "$COL_FAMILIES/new", writeCount = 4)
            val createdPair = fs.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val existingFamId = userSnap.getString("familyId").orEmpty()
                if (existingFamId.isNotBlank()) {
                    throw IllegalStateException("Leave your current family before creating a new one")
                }
                val currentDiamonds = userSnap.getLong("diamond") ?: 0L
                if (currentDiamonds < cost) {
                    throw IllegalStateException("Need 20,000 Diamonds to create a family")
                }

                val counterSnap = tx.get(counterRef)
                val assignedNum = if (counterSnap.exists()) {
                    (counterSnap.getLong("nextFamilyId") ?: FamilyConfig.START_FAMILY_NUMERIC_ID)
                        .coerceAtLeast(FamilyConfig.START_FAMILY_NUMERIC_ID)
                } else {
                    FamilyConfig.START_FAMILY_NUMERIC_ID
                }
                val familyId = assignedNum.toString()
                val famRef = fs.collection(COL_FAMILIES).document(familyId)
                val memberRef = famRef.collection(SUB_MEMBERS).document(authUid)

                val nextBalance = (currentDiamonds - cost).coerceAtLeast(0L)
                val leaderUidNum = (userSnap.getLong("uid")?.toString()) ?: userProfile.uid.ifBlank { "1001" }
                val leaderCountry = userSnap.getString("country")?.ifBlank { userProfile.country }
                    ?: userProfile.country.ifBlank { "India" }
                val leaderName = userSnap.getString("name")?.ifBlank { userProfile.name }
                    ?: userProfile.name.ifBlank { "Leader" }
                val leaderPhoto = userSnap.getString("photo")?.ifBlank { userProfile.avatarUrl }
                    ?: userProfile.avatarUrl

                if (counterSnap.exists()) {
                    tx.update(counterRef, "nextFamilyId", assignedNum + 1L)
                } else {
                    tx.set(counterRef, mapOf("nextFamilyId" to (assignedNum + 1L)))
                }

                tx.update(
                    userRef,
                    mapOf(
                        "diamond" to nextBalance,
                        "familyId" to familyId,
                        "familyName" to cleanName
                    )
                )

                val cleanDecl = declaration.trim().ifBlank { "Welcome to $cleanName!" }
                val cleanAnn = announcement.trim().ifBlank {
                    "$cleanName is built on respect, friendship, and fun together!"
                }
                val familyMap = mapOf<String, Any>(
                    "id" to familyId,
                    "numericId" to familyId,
                    "name" to cleanName,
                    "logoUrl" to logoUrl.trim(),
                    "declaration" to cleanDecl,
                    "announcement" to cleanAnn,
                    "country" to leaderCountry,
                    "leaderAuthUid" to authUid,
                    "leaderUid" to leaderUidNum,
                    "leaderName" to leaderName,
                    "leaderAvatarUrl" to leaderPhoto,
                    "leaderFrameId" to userProfile.equippedFrameId.orEmpty(),
                    "adminAuthUids" to emptyList<String>(),
                    "memberCount" to 1,
                    "maxMembers" to FamilyConfig.MAX_FAMILY_MEMBERS,
                    "level" to 1,
                    "expTotal" to 0L,
                    "vaultBalance" to 0L,
                    "pointsTotal" to 0L,
                    "pointsToday" to 0L,
                    "pointsWeek" to 0L,
                    "pointsMonth" to 0L,
                    "pointsDayKey" to dayKey,
                    "pointsWeekKey" to weekKey,
                    "pointsMonthKey" to monthKey,
                    "createdAt" to now
                )
                tx.set(famRef, familyMap)

                val memberMap = mapOf<String, Any>(
                    "authUid" to authUid,
                    "uid" to leaderUidNum,
                    "name" to leaderName,
                    "avatarUrl" to leaderPhoto,
                    "frameId" to userProfile.equippedFrameId.orEmpty(),
                    "role" to "leader",
                    "expContributed" to 0L,
                    "charmContributed" to 0L,
                    "wealthContributed" to 0L,
                    "activeMinutes" to 0,
                    "joinedAt" to now,
                    "lastActiveAt" to now
                )
                tx.set(memberRef, memberMap)

                FamilyDetail(
                    id = familyId,
                    numericId = familyId,
                    name = cleanName,
                    logoUrl = logoUrl.trim(),
                    declaration = cleanDecl,
                    announcement = cleanAnn,
                    country = leaderCountry,
                    leaderAuthUid = authUid,
                    leaderUid = leaderUidNum,
                    leaderName = leaderName,
                    leaderAvatarUrl = leaderPhoto,
                    leaderFrameId = userProfile.equippedFrameId,
                    adminAuthUids = emptySet(),
                    memberCount = 1,
                    maxMembers = FamilyConfig.MAX_FAMILY_MEMBERS,
                    expTotal = 0L,
                    level = 1,
                    vaultBalance = 0L
                ) to nextBalance.toInt()
            }.await()

            setPendingJoinFamilyId(context, authUid, "")
            Result.success(createdPair)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun submitJoinRequest(
        context: Context,
        familyId: String,
        userProfile: UserProfile,
        message: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext Result.failure(IllegalStateException("Not signed in"))

        try {
            val famSnap = fs.collection(COL_FAMILIES).document(familyId).get().await()
            if (!famSnap.exists()) {
                return@withContext Result.failure(IllegalStateException("Family not found"))
            }
            val memberCount = (famSnap.getLong("memberCount") ?: 1L).toInt()
            val maxMembers = (famSnap.getLong("maxMembers") ?: FamilyConfig.MAX_FAMILY_MEMBERS.toLong()).toInt()
            if (memberCount >= maxMembers) {
                return@withContext Result.failure(IllegalStateException("Family is full ($memberCount/$maxMembers)"))
            }
            val reqRef = fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_REQUESTS).document(authUid)
            FirebaseRoomRepository.logWrite("submitJoinRequest", "$COL_FAMILIES/$familyId/$SUB_REQUESTS/$authUid")
            reqRef.set(
                mapOf(
                    "authUid" to authUid,
                    "uid" to userProfile.uid.ifBlank { "1001" },
                    "name" to userProfile.name.ifBlank { "User" },
                    "avatarUrl" to userProfile.avatarUrl,
                    "frameId" to userProfile.equippedFrameId.orEmpty(),
                    "level" to userProfile.level,
                    "message" to message.trim(),
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            setPendingJoinFamilyId(context, authUid, familyId)
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun cancelJoinRequest(context: Context, familyId: String): Boolean = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext false
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank() || familyId.isBlank()) return@withContext false
        runCatching {
            FirebaseRoomRepository.logWrite("cancelJoinRequest", "$COL_FAMILIES/$familyId/$SUB_REQUESTS/$authUid")
            fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_REQUESTS).document(authUid).delete().await()
            setPendingJoinFamilyId(context, authUid, "")
            true
        }.getOrDefault(false)
    }

    suspend fun approveJoinRequest(
        context: Context,
        familyId: String,
        req: FamilyJoinRequest
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext Result.failure(IllegalStateException("Not signed in"))

        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val reqRef = famRef.collection(SUB_REQUESTS).document(req.authUid)
        val memberRef = famRef.collection(SUB_MEMBERS).document(req.authUid)
        val now = System.currentTimeMillis()

        try {
            FirebaseRoomRepository.logWrite("approveJoinRequest", "$COL_FAMILIES/$familyId", writeCount = 3)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                val leaderUid = famSnap.getString("leaderAuthUid").orEmpty()
                val admins = (famSnap.get("adminAuthUids") as? List<*>)
                    ?.mapNotNull { it?.toString() }.orEmpty()
                if (authUid != leaderUid && authUid !in admins) {
                    throw IllegalStateException("Only Leader or Admin can approve requests")
                }
                val curCount = (famSnap.getLong("memberCount") ?: 1L).toInt()
                val maxMembers = (famSnap.getLong("maxMembers") ?: FamilyConfig.MAX_FAMILY_MEMBERS.toLong()).toInt()
                if (curCount >= maxMembers) {
                    throw IllegalStateException("Family is full")
                }
                val existingMember = tx.get(memberRef)
                tx.delete(reqRef)
                if (!existingMember.exists()) {
                    tx.set(
                        memberRef,
                        mapOf(
                            "authUid" to req.authUid,
                            "uid" to req.uid,
                            "name" to req.name,
                            "avatarUrl" to req.avatarUrl,
                            "frameId" to req.frameId.orEmpty(),
                            "role" to "member",
                            "expContributed" to 0L,
                            "charmContributed" to 0L,
                            "wealthContributed" to 0L,
                            "activeMinutes" to 0,
                            "joinedAt" to now,
                            "lastActiveAt" to now
                        )
                    )
                    tx.update(famRef, "memberCount", curCount + 1)
                }
                Unit
            }.await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun rejectJoinRequest(
        context: Context,
        familyId: String,
        targetAuthUid: String
    ): Boolean = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext false
        runCatching {
            FirebaseRoomRepository.logWrite("rejectJoinRequest", "$COL_FAMILIES/$familyId/$SUB_REQUESTS/$targetAuthUid")
            fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_REQUESTS).document(targetAuthUid).delete().await()
            true
        }.getOrDefault(false)
    }

    suspend fun setMemberAdminRole(
        context: Context,
        familyId: String,
        targetAuthUid: String,
        makeAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val memberRef = famRef.collection(SUB_MEMBERS).document(targetAuthUid)

        try {
            FirebaseRoomRepository.logWrite("setMemberAdminRole", "$COL_FAMILIES/$familyId", writeCount = 2)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                if (famSnap.getString("leaderAuthUid") != authUid) {
                    throw IllegalStateException("Only Family Leader can change admin roles")
                }
                val admins = ((famSnap.get("adminAuthUids") as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList()).toMutableSet()
                if (makeAdmin) admins.add(targetAuthUid) else admins.remove(targetAuthUid)
                tx.update(famRef, "adminAuthUids", admins.toList())
                tx.update(memberRef, "role", if (makeAdmin) "admin" else "member")
                Unit
            }.await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun removeOrLeaveFamily(
        context: Context,
        familyId: String,
        targetAuthUid: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext Result.failure(IllegalStateException("Not signed in"))
        val kickTarget = targetAuthUid ?: authUid
        val isSelfLeave = kickTarget == authUid

        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val memberRef = famRef.collection(SUB_MEMBERS).document(kickTarget)
        val myUserRef = fs.collection(COL_USERS).document(authUid)

        try {
            FirebaseRoomRepository.logWrite("removeOrLeaveFamily", "$COL_FAMILIES/$familyId", writeCount = 3)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                val leaderUid = famSnap.getString("leaderAuthUid").orEmpty()
                val memberCount = (famSnap.getLong("memberCount") ?: 1L).toInt()
                if (kickTarget == leaderUid && memberCount > 1) {
                    throw IllegalStateException("Leader cannot leave while members remain. Transfer or remove members first.")
                }
                val admins = ((famSnap.get("adminAuthUids") as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList()).toMutableSet()
                admins.remove(kickTarget)

                tx.delete(memberRef)
                tx.update(
                    famRef,
                    mapOf(
                        "memberCount" to (memberCount - 1).coerceAtLeast(0),
                        "adminAuthUids" to admins.toList()
                    )
                )
                if (isSelfLeave) {
                    tx.update(myUserRef, mapOf("familyId" to "", "familyName" to ""))
                }
                Unit
            }.await()
            if (isSelfLeave) setPendingJoinFamilyId(context, authUid, "")
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun updateFamilyInfo(
        context: Context,
        familyId: String,
        name: String,
        declaration: String,
        announcement: String,
        logoUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val cleanName = name.trim()
        if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Name cannot be empty"))
        try {
            FirebaseRoomRepository.logWrite("updateFamilyInfo", "$COL_FAMILIES/$familyId")
            fs.collection(COL_FAMILIES).document(familyId).update(
                mapOf(
                    "name" to cleanName,
                    "declaration" to declaration.trim(),
                    "announcement" to announcement.trim(),
                    "logoUrl" to logoUrl.trim()
                )
            ).await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun claimDailyFamilyTask(
        context: Context,
        familyId: String,
        taskId: String,
        userProfile: UserProfile
    ): Result<FamilyDailyTaskState> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext Result.failure(IllegalStateException("Not signed in"))

        val daily = readDailyTaskState(context, authUid)
        if (daily.claimedTaskIds.contains(taskId)) {
            return@withContext Result.failure(IllegalStateException("Already claimed today"))
        }
        when (taskId) {
            FamilyConfig.TASK_STAY_10M -> if (daily.stayMinutes < FamilyConfig.STAY_TASK_TARGET_MINUTES) {
                return@withContext Result.failure(IllegalStateException("Stay ${FamilyConfig.STAY_TASK_TARGET_MINUTES} minutes in a family room first"))
            }
            FamilyConfig.TASK_MIC_20M -> if (daily.micMinutes < FamilyConfig.MIC_TASK_TARGET_MINUTES) {
                return@withContext Result.failure(IllegalStateException("Keep mic on for ${FamilyConfig.MIC_TASK_TARGET_MINUTES} minutes in a family room first"))
            }
        }

        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val memberRef = famRef.collection(SUB_MEMBERS).document(authUid)
        val vaultEntryRef = famRef.collection(SUB_VAULT_HISTORY).document()
        val expReward = FamilyConfig.DAILY_TASK_EXP_REWARD
        val vaultReward = FamilyConfig.DAILY_TASK_VAULT_REWARD
        val dayKey = FirebaseRoomRepository.currentDayKey()
        val weekKey = FirebaseRoomRepository.currentWeekKey()
        val monthKey = FirebaseRoomRepository.currentMonthKey()
        val now = System.currentTimeMillis()
        val minuteDelta = when (taskId) {
            FamilyConfig.TASK_STAY_10M -> 10
            FamilyConfig.TASK_MIC_20M -> 20
            else -> 1
        }
        val taskTitle = when (taskId) {
            FamilyConfig.TASK_SIGN_IN -> "Homepage check-in"
            FamilyConfig.TASK_STAY_10M -> "Family room 10m stay"
            FamilyConfig.TASK_MIC_20M -> "Family room 20m mic"
            else -> "Daily task"
        }

        try {
            FirebaseRoomRepository.logWrite("claimDailyFamilyTask", "$COL_FAMILIES/$familyId", writeCount = 3)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                val memSnap = tx.get(memberRef)
                val prevExp = famSnap.getLong("expTotal") ?: (famSnap.getLong("pointsTotal") ?: 0L)
                val newExp = prevExp + expReward
                val newLvl = FamilyConfig.computeLevelInfo(newExp).level
                val prevVault = famSnap.getLong("vaultBalance") ?: 0L

                val pTotal = (famSnap.getLong("pointsTotal") ?: prevExp) + expReward
                val pToday = (if (famSnap.getString("pointsDayKey") == dayKey) (famSnap.getLong("pointsToday") ?: 0L) else 0L) + expReward
                val pWeek = (if (famSnap.getString("pointsWeekKey") == weekKey) (famSnap.getLong("pointsWeek") ?: 0L) else 0L) + expReward
                val pMonth = (if (famSnap.getString("pointsMonthKey") == monthKey) (famSnap.getLong("pointsMonth") ?: 0L) else 0L) + expReward

                tx.update(
                    famRef,
                    mapOf(
                        "expTotal" to newExp,
                        "level" to newLvl,
                        "vaultBalance" to (prevVault + vaultReward),
                        "pointsTotal" to pTotal,
                        "pointsToday" to pToday,
                        "pointsWeek" to pWeek,
                        "pointsMonth" to pMonth,
                        "pointsDayKey" to dayKey,
                        "pointsWeekKey" to weekKey,
                        "pointsMonthKey" to monthKey
                    )
                )

                val memExp = (memSnap.getLong("expContributed") ?: 0L) + expReward
                val memActive = (memSnap.getLong("activeMinutes") ?: 0L).toInt() + minuteDelta
                if (memSnap.exists()) {
                    tx.update(
                        memberRef,
                        mapOf(
                            "expContributed" to memExp,
                            "activeMinutes" to memActive,
                            "lastActiveAt" to now
                        )
                    )
                }

                tx.set(
                    vaultEntryRef,
                    mapOf(
                        "type" to "task_reward",
                        "amount" to vaultReward,
                        "description" to "$taskTitle completed by ${userProfile.name.ifBlank { "Member" }}",
                        "actorName" to userProfile.name.ifBlank { "Member" },
                        "targetName" to "",
                        "createdAt" to now
                    )
                )
                Unit
            }.await()

            val updated = markTaskClaimedLocally(context, authUid, taskId)
            Result.success(updated)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun creditGiftFamilyExp(
        context: Context,
        familyId: String,
        actorAuthUid: String,
        diamonds: Long,
        isSendGift: Boolean,
        isFamilyRoom: Boolean
    ) = withContext(Dispatchers.IO) {
        if (familyId.isBlank() || actorAuthUid.isBlank() || diamonds <= 0L) return@withContext
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext
        val expDelta = diamonds * (if (isFamilyRoom) 2L else 1L)
        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val memRef = famRef.collection(SUB_MEMBERS).document(actorAuthUid)
        val dayKey = FirebaseRoomRepository.currentDayKey()
        val weekKey = FirebaseRoomRepository.currentWeekKey()
        val monthKey = FirebaseRoomRepository.currentMonthKey()
        val now = System.currentTimeMillis()

        runCatching {
            FirebaseRoomRepository.logWrite("creditGiftFamilyExp", "$COL_FAMILIES/$familyId", writeCount = 2)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                if (!famSnap.exists()) return@runTransaction
                val memSnap = tx.get(memRef)
                if (!memSnap.exists()) return@runTransaction

                val prevExp = famSnap.getLong("expTotal") ?: (famSnap.getLong("pointsTotal") ?: 0L)
                val newExp = prevExp + expDelta
                val newLvl = FamilyConfig.computeLevelInfo(newExp).level

                val pTotal = (famSnap.getLong("pointsTotal") ?: prevExp) + expDelta
                val pToday = (if (famSnap.getString("pointsDayKey") == dayKey) (famSnap.getLong("pointsToday") ?: 0L) else 0L) + expDelta
                val pWeek = (if (famSnap.getString("pointsWeekKey") == weekKey) (famSnap.getLong("pointsWeek") ?: 0L) else 0L) + expDelta
                val pMonth = (if (famSnap.getString("pointsMonthKey") == monthKey) (famSnap.getLong("pointsMonth") ?: 0L) else 0L) + expDelta

                tx.update(
                    famRef,
                    mapOf(
                        "expTotal" to newExp,
                        "level" to newLvl,
                        "pointsTotal" to pTotal,
                        "pointsToday" to pToday,
                        "pointsWeek" to pWeek,
                        "pointsMonth" to pMonth,
                        "pointsDayKey" to dayKey,
                        "pointsWeekKey" to weekKey,
                        "pointsMonthKey" to monthKey
                    )
                )

                val updates = mutableMapOf<String, Any>(
                    "expContributed" to ((memSnap.getLong("expContributed") ?: 0L) + expDelta),
                    "lastActiveAt" to now
                )
                if (isSendGift) {
                    updates["wealthContributed"] = (memSnap.getLong("wealthContributed") ?: 0L) + diamonds
                } else {
                    updates["charmContributed"] = (memSnap.getLong("charmContributed") ?: 0L) + diamonds
                }
                tx.update(memRef, updates)
            }.await()
        }
    }

    /**
     * Credits Family EXP & contribution stats after an atomic gift settlement succeeds:
     * - Sender earns 1 EXP per Diamond spent (2x if inside their Family Leader/Admin room).
     * - Each recipient in a family earns 1 EXP per Diamond received (2x if inside that family's room) + Charm.
     */
    suspend fun creditGiftExpForSettlement(
        context: Context,
        roomOwnerUid: String?,
        senderFamily: FamilyDetail?,
        senderAuthUid: String,
        recipientNetworkIds: List<String>,
        totalDiamonds: Long
    ) = withContext(Dispatchers.IO) {
        if (totalDiamonds <= 0L) return@withContext
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext

        val resolvedSenderFam = senderFamily ?: fetchMyFamilyDetail(context)
        if (resolvedSenderFam != null && senderAuthUid.isNotBlank()) {
            val isSenderFamRoom = !roomOwnerUid.isNullOrBlank() &&
                (roomOwnerUid == resolvedSenderFam.leaderAuthUid || roomOwnerUid in resolvedSenderFam.adminAuthUids)
            creditGiftFamilyExp(
                context = context,
                familyId = resolvedSenderFam.id,
                actorAuthUid = senderAuthUid,
                diamonds = totalDiamonds,
                isSendGift = true,
                isFamilyRoom = isSenderFamRoom
            )
        }

        val cleanRecipients = recipientNetworkIds
            .map { if (it == com.auralive.app.room.RoomController.LOCAL_USER_ID) senderAuthUid else it }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
        if (cleanRecipients.isEmpty()) return@withContext

        val perRecipient = (totalDiamonds / cleanRecipients.size.toLong()).coerceAtLeast(1L)
        for (recAuthUid in cleanRecipients) {
            val recFamId = if (resolvedSenderFam != null && recAuthUid == senderAuthUid) {
                resolvedSenderFam.id
            } else {
                runCatching { fs.collection(COL_USERS).document(recAuthUid).get().await().getString("familyId").orEmpty() }
                    .getOrDefault("")
            }
            if (recFamId.isBlank()) continue
            val isRecFamRoom = if (resolvedSenderFam != null && recFamId == resolvedSenderFam.id) {
                !roomOwnerUid.isNullOrBlank() &&
                    (roomOwnerUid == resolvedSenderFam.leaderAuthUid || roomOwnerUid in resolvedSenderFam.adminAuthUids)
            } else {
                val recFamSnap = runCatching { fs.collection(COL_FAMILIES).document(recFamId).get().await() }.getOrNull()
                val recLeader = recFamSnap?.getString("leaderAuthUid").orEmpty()
                val recAdmins = (recFamSnap?.get("adminAuthUids") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
                !roomOwnerUid.isNullOrBlank() && (roomOwnerUid == recLeader || roomOwnerUid in recAdmins)
            }
            creditGiftFamilyExp(
                context = context,
                familyId = recFamId,
                actorAuthUid = recAuthUid,
                diamonds = perRecipient,
                isSendGift = false,
                isFamilyRoom = isRecFamRoom
            )
        }
    }

    suspend fun rewardMemberFromVault(
        context: Context,
        familyId: String,
        targetMember: FamilyMemberDetail,
        amountCoins: Long,
        actorName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (amountCoins <= 0L) return@withContext Result.failure(IllegalArgumentException("Enter positive amount"))
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val rewardRef = famRef.collection(SUB_VAULT_REWARDS).document()
        val historyRef = famRef.collection(SUB_VAULT_HISTORY).document()
        val now = System.currentTimeMillis()

        try {
            FirebaseRoomRepository.logWrite("rewardMemberFromVault", "$COL_FAMILIES/$familyId", writeCount = 3)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                val leaderUid = famSnap.getString("leaderAuthUid").orEmpty()
                val admins = (famSnap.get("adminAuthUids") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
                if (authUid != leaderUid && authUid !in admins) {
                    throw IllegalStateException("Only Leader or Admin can use Family Vault")
                }
                val vaultBal = famSnap.getLong("vaultBalance") ?: 0L
                if (vaultBal < amountCoins) {
                    throw IllegalStateException("Insufficient Vault balance")
                }
                tx.update(famRef, "vaultBalance", vaultBal - amountCoins)
                tx.set(
                    rewardRef,
                    mapOf(
                        "toAuthUid" to targetMember.authUid,
                        "toName" to targetMember.name,
                        "amount" to amountCoins,
                        "claimed" to false,
                        "createdBy" to authUid,
                        "createdAt" to now
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "type" to "member_reward",
                        "amount" to -amountCoins,
                        "description" to "$actorName rewarded ${targetMember.name} with $amountCoins",
                        "actorName" to actorName,
                        "targetName" to targetMember.name,
                        "createdAt" to now
                    )
                )
                Unit
            }.await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun boostFamilyExpFromVault(
        context: Context,
        familyId: String,
        amountCoins: Long,
        actorName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (amountCoins <= 0L) return@withContext Result.failure(IllegalArgumentException("Enter positive amount"))
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        val famRef = fs.collection(COL_FAMILIES).document(familyId)
        val historyRef = famRef.collection(SUB_VAULT_HISTORY).document()
        val expGain = amountCoins * FamilyConfig.VAULT_BOOST_EXP_PER_COIN
        val dayKey = FirebaseRoomRepository.currentDayKey()
        val weekKey = FirebaseRoomRepository.currentWeekKey()
        val monthKey = FirebaseRoomRepository.currentMonthKey()
        val now = System.currentTimeMillis()

        try {
            FirebaseRoomRepository.logWrite("boostFamilyExpFromVault", "$COL_FAMILIES/$familyId", writeCount = 2)
            fs.runTransaction { tx ->
                val famSnap = tx.get(famRef)
                val leaderUid = famSnap.getString("leaderAuthUid").orEmpty()
                val admins = (famSnap.get("adminAuthUids") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
                if (authUid != leaderUid && authUid !in admins) {
                    throw IllegalStateException("Only Leader or Admin can boost family EXP")
                }
                val vaultBal = famSnap.getLong("vaultBalance") ?: 0L
                if (vaultBal < amountCoins) {
                    throw IllegalStateException("Insufficient Vault balance")
                }
                val newExp = (famSnap.getLong("expTotal") ?: 0L) + expGain
                val newLvl = FamilyConfig.computeLevelInfo(newExp).level

                val pTotal = (famSnap.getLong("pointsTotal") ?: 0L) + expGain
                val pToday = (if (famSnap.getString("pointsDayKey") == dayKey) (famSnap.getLong("pointsToday") ?: 0L) else 0L) + expGain
                val pWeek = (if (famSnap.getString("pointsWeekKey") == weekKey) (famSnap.getLong("pointsWeek") ?: 0L) else 0L) + expGain
                val pMonth = (if (famSnap.getString("pointsMonthKey") == monthKey) (famSnap.getLong("pointsMonth") ?: 0L) else 0L) + expGain

                tx.update(
                    famRef,
                    mapOf(
                        "vaultBalance" to (vaultBal - amountCoins),
                        "expTotal" to newExp,
                        "level" to newLvl,
                        "pointsTotal" to pTotal,
                        "pointsToday" to pToday,
                        "pointsWeek" to pWeek,
                        "pointsMonth" to pMonth,
                        "pointsDayKey" to dayKey,
                        "pointsWeekKey" to weekKey,
                        "pointsMonthKey" to monthKey
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "type" to "exp_boost",
                        "amount" to -amountCoins,
                        "description" to "$actorName used $amountCoins Vault coins for +$expGain Family EXP",
                        "actorName" to actorName,
                        "targetName" to "",
                        "createdAt" to now
                    )
                )
                Unit
            }.await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun postTrend(
        context: Context,
        familyId: String,
        authorProfile: UserProfile,
        authorRole: String,
        text: String,
        imageUrl: String,
        topic: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context)
            ?: return@withContext Result.failure(IllegalStateException("Firebase not configured"))
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext Result.failure(IllegalStateException("Not signed in"))
        if (text.isBlank() && imageUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Add text or a picture to post"))
        }
        try {
            val postRef = fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_TRENDS).document()
            FirebaseRoomRepository.logWrite("postFamilyTrend", "$COL_FAMILIES/$familyId/$SUB_TRENDS/${postRef.id}")
            postRef.set(
                mapOf(
                    "authorAuthUid" to authUid,
                    "authorUid" to authorProfile.uid.ifBlank { "1001" },
                    "authorName" to authorProfile.name.ifBlank { "Member" },
                    "authorAvatarUrl" to authorProfile.avatarUrl,
                    "authorFrameId" to authorProfile.equippedFrameId.orEmpty(),
                    "authorRole" to authorRole,
                    "text" to text.trim(),
                    "imageUrl" to imageUrl.trim(),
                    "topic" to topic.trim().removePrefix("#"),
                    "likedByUids" to emptyList<String>(),
                    "likesCount" to 0,
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun toggleLikeTrend(
        context: Context,
        familyId: String,
        postId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext false
        val authUid = FirebaseRoomRepository.currentAuthUid()
        if (authUid.isBlank()) return@withContext false
        val postRef = fs.collection(COL_FAMILIES).document(familyId)
            .collection(SUB_TRENDS).document(postId)
        runCatching {
            FirebaseRoomRepository.logWrite("toggleLikeTrend", "$COL_FAMILIES/$familyId/$SUB_TRENDS/$postId")
            fs.runTransaction { tx ->
                val snap = tx.get(postRef)
                val liked = ((snap.get("likedByUids") as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) } ?: emptyList()).toMutableSet()
                if (liked.contains(authUid)) liked.remove(authUid) else liked.add(authUid)
                tx.update(
                    postRef,
                    mapOf(
                        "likedByUids" to liked.toList(),
                        "likesCount" to liked.size
                    )
                )
            }.await()
            true
        }.getOrDefault(false)
    }

    suspend fun deleteTrend(
        context: Context,
        familyId: String,
        postId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val fs = FirebaseRoomRepository.getFirestore(context) ?: return@withContext false
        runCatching {
            FirebaseRoomRepository.logWrite("deleteTrend", "$COL_FAMILIES/$familyId/$SUB_TRENDS/$postId")
            fs.collection(COL_FAMILIES).document(familyId)
                .collection(SUB_TRENDS).document(postId).delete().await()
            true
        }.getOrDefault(false)
    }
}
