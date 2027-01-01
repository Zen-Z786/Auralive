package com.auralive.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.auth.AuthManager
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.FamilyConfig
import com.auralive.app.data.FamilyDailyTaskState
import com.auralive.app.data.FamilyDetail
import com.auralive.app.data.FamilyJoinRequest
import com.auralive.app.data.FamilyMemberDetail
import com.auralive.app.data.FamilyRepository
import com.auralive.app.data.FamilyScreenBundle
import com.auralive.app.data.FamilySummaryItem
import com.auralive.app.data.FamilyTrendPost
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.ProfileStoreData
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.FamilyNameplateBadge
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val FamBgDeep = Color(0xFF210E05)
private val FamBgMid = Color(0xFF33170A)
private val FamHeaderTop = Color(0xFFEA7A3E)
private val FamHeaderMid = Color(0xFFC24F1B)
private val FamHeaderBot = Color(0xFF56200A)
private val FamCardWarm = Color(0xFF431C0C)
private val FamCardBronze = Color(0xFF9E441A)
private val FamGold = Color(0xFFFACC15)
private val FamGoldSoft = Color(0xFFFDE68A)
private val FamGreenSend = Color(0xFF22C55E)

private enum class FamilyMainTab(val title: String) {
    HOME("Home"),
    TASK("Task"),
    TRENDS("Trends")
}

@Composable
fun FamilyScreen(
    currentProfile: UserProfile,
    activeRooms: List<LiveRoom>,
    initialFamilyId: String? = null,
    onBack: () -> Unit,
    onOpenRoom: (LiveRoom) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenRanking: () -> Unit,
    onOpenWallet: () -> Unit,
    onUpdateDiamonds: (Int) -> Unit,
    onSyncLocalFamily: (FamilyDetail?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myAuthUid = AuthManager.currentAuthUid()

    var bundle by remember { mutableStateOf(FamilyScreenBundle()) }
    var dailyTasks by remember { mutableStateOf(FamilyRepository.readDailyTaskState(context, myAuthUid)) }
    var isLoading by remember { mutableStateOf(true) }
    var reloadTick by remember { mutableIntStateOf(0) }

    var selectedTab by remember { mutableStateOf(FamilyMainTab.HOME) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var membersInitialTab by remember { mutableIntStateOf(0) }
    var showVaultDialog by remember { mutableStateOf(false) }
    var showPostTrendsComposer by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    // Search/Browse state when user has no family
    var searchQuery by remember { mutableStateOf("") }
    var directoryList by remember { mutableStateOf<List<FamilySummaryItem>>(emptyList()) }
    var isSearchingDirectory by remember { mutableStateOf(false) }
    var inspectingFamilyId by remember(initialFamilyId) { mutableStateOf(initialFamilyId) }

    LaunchedEffect(inspectingFamilyId, reloadTick) {
        isLoading = true
        val loaded = FamilyRepository.loadFamilyScreenBundle(context, inspectingFamilyId)
        bundle = loaded
        dailyTasks = FamilyRepository.readDailyTaskState(context, myAuthUid)
        if (loaded.claimedRewardsDiamonds > 0) {
            onUpdateDiamonds(currentProfile.diamonds + loaded.claimedRewardsDiamonds)
            Toast.makeText(
                context,
                runtimeStr(
                    "Claimed +${loaded.claimedRewardsDiamonds} Diamonds from Family Vault!",
                    "फैमिली वॉल्ट से +${loaded.claimedRewardsDiamonds} डायमंड मिले!"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
        if (loaded.family != null && loaded.family.id == loaded.myFamilyId) {
            onSyncLocalFamily(loaded.family)
        } else if (loaded.myFamilyId.isBlank() && inspectingFamilyId.isNullOrBlank()) {
            onSyncLocalFamily(null)
        }
        isLoading = false
    }

    LaunchedEffect(bundle.family == null, searchQuery, reloadTick) {
        if (bundle.family == null && !isLoading) {
            isSearchingDirectory = true
            directoryList = FamilyRepository.searchOrBrowseFamilies(
                context = context,
                query = searchQuery,
                country = if (searchQuery.isBlank()) currentProfile.country else ""
            )
            isSearchingDirectory = false
        }
    }

    fun triggerReload() {
        reloadTick++
    }

    if (showPostTrendsComposer && bundle.family != null) {
        val fam = bundle.family!!
        val myRole = bundle.members.firstOrNull { it.authUid == myAuthUid }?.role ?: "member"
        PostTrendsScreen(
            familyId = fam.id,
            currentProfile = currentProfile,
            authorRole = myRole,
            onBack = { showPostTrendsComposer = false },
            onPosted = {
                showPostTrendsComposer = false
                selectedTab = FamilyMainTab.TRENDS
                triggerReload()
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(FamHeaderBot, FamBgMid, FamBgDeep)))
    ) {
        val fam = bundle.family
        if (isLoading && fam == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = FamGold)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = appStr("Loading Family...", "फैमिली लोड हो रही है..."),
                    color = FamGoldSoft,
                    fontSize = 13.sp
                )
            }
        } else if (fam == null) {
            FamilyCreateOrJoinView(
                currentProfile = currentProfile,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                directoryList = directoryList,
                isSearching = isSearchingDirectory,
                pendingFamilyId = bundle.pendingJoinFamilyId,
                onBack = onBack,
                onOpenCreate = { showCreateSheet = true },
                onOpenWallet = onOpenWallet,
                onInspectFamily = { famId -> inspectingFamilyId = famId },
                onApplyJoin = { famItem ->
                    scope.launch {
                        val res = FamilyRepository.submitJoinRequest(context, famItem.id, currentProfile)
                        if (res.isSuccess) {
                            Toast.makeText(
                                context,
                                runtimeStr("Request sent! Waiting for leader approval.", "रिक्वेस्ट भेज दी गई! लीडर की मंज़ूरी का इंतज़ार करें।"),
                                Toast.LENGTH_SHORT
                            ).show()
                            triggerReload()
                        } else {
                            Toast.makeText(
                                context,
                                res.exceptionOrNull()?.message ?: "Could not apply",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onCancelPending = { famId ->
                    scope.launch {
                        FamilyRepository.cancelJoinRequest(context, famId)
                        Toast.makeText(context, runtimeStr("Request cancelled", "रिक्वेस्ट रद्द हो गई"), Toast.LENGTH_SHORT).show()
                        triggerReload()
                    }
                }
            )
        } else {
            val isMyFamily = fam.id == bundle.myFamilyId
            val isLeaderOrAdmin = fam.isLeaderOrAdmin(myAuthUid)
            val isLeader = fam.leaderAuthUid == myAuthUid
            val myMember = bundle.members.firstOrNull { it.authUid == myAuthUid }
            val myExpContributed = myMember?.expContributed ?: 0L
            val levelProgress = remember(fam.expTotal) { FamilyConfig.computeLevelInfo(fam.expTotal) }
            val familyRooms = remember(activeRooms, fam.leaderAuthUid, fam.adminAuthUids, fam.leaderUid) {
                activeRooms.filter { room ->
                    room.isLive && (
                        room.ownerUid == fam.leaderAuthUid ||
                            fam.adminAuthUids.contains(room.ownerUid) ||
                            (fam.leaderUid.isNotBlank() && room.ownerId == fam.leaderUid)
                        )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    // 1. Royal Header + EXP Card
                    item {
                        FamilyHeroHeader(
                            family = fam,
                            levelProgress = levelProgress,
                            myExpContributed = myExpContributed,
                            isLeaderOrAdmin = isLeaderOrAdmin,
                            isMyFamily = isMyFamily,
                            pendingCount = bundle.requests.size,
                            showMenu = showMenu,
                            onDismissMenu = { showMenu = false },
                            onOpenMenu = { showMenu = true },
                            onBack = {
                                if (!inspectingFamilyId.isNullOrBlank() && inspectingFamilyId != bundle.myFamilyId) {
                                    inspectingFamilyId = null
                                } else {
                                    onBack()
                                }
                            },
                            onOpenRanking = onOpenRanking,
                            onOpenContributors = {
                                membersInitialTab = 0
                                showMembersDialog = true
                            },
                            onMenuEdit = {
                                showMenu = false
                                showEditSheet = true
                            },
                            onMenuRequests = {
                                showMenu = false
                                membersInitialTab = 1
                                showMembersDialog = true
                            },
                            onMenuMembers = {
                                showMenu = false
                                membersInitialTab = 0
                                showMembersDialog = true
                            },
                            onMenuLeave = {
                                showMenu = false
                                showLeaveConfirm = true
                            }
                        )
                    }

                    // 2. Pill Tabs: Home | Task | Trends
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FamilyMainTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFFFEF08A), Color(0xFFFACC15))
                                                    )
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedTab = tab }
                                        .padding(horizontal = 18.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.title,
                                        color = if (selected) Color(0xFF3F1D06) else Color(0xFFD6B9A5),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        FamilyMainTab.HOME -> {
                            item {
                                FamilyHomeTabContent(
                                    family = fam,
                                    members = bundle.members,
                                    familyRooms = familyRooms,
                                    isMyFamily = isMyFamily,
                                    isAlreadyMember = isMyFamily || bundle.myFamilyId.isNotBlank(),
                                    isPendingJoin = bundle.pendingJoinFamilyId == fam.id,
                                    onViewAnnouncement = { showAnnouncementDialog = true },
                                    onOpenMembers = {
                                        membersInitialTab = 0
                                        showMembersDialog = true
                                    },
                                    onOpenUserProfile = onOpenUserProfile,
                                    onOpenRoom = onOpenRoom,
                                    onApplyJoin = {
                                        scope.launch {
                                            val res = FamilyRepository.submitJoinRequest(context, fam.id, currentProfile)
                                            if (res.isSuccess) {
                                                Toast.makeText(
                                                    context,
                                                    runtimeStr("Join request sent to Leader", "लीडर को जॉइन रिक्वेस्ट भेज दी गई"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                triggerReload()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    res.exceptionOrNull()?.message ?: "Failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    onCancelJoin = {
                                        scope.launch {
                                            FamilyRepository.cancelJoinRequest(context, fam.id)
                                            triggerReload()
                                        }
                                    }
                                )
                            }
                        }

                        FamilyMainTab.TASK -> {
                            item {
                                FamilyTaskTabContent(
                                    family = fam,
                                    daily = dailyTasks,
                                    isMyFamily = isMyFamily,
                                    onOpenVault = { showVaultDialog = true },
                                    onClaimTask = { taskId ->
                                        scope.launch {
                                            val res = FamilyRepository.claimDailyFamilyTask(
                                                context = context,
                                                familyId = fam.id,
                                                taskId = taskId,
                                                userProfile = currentProfile
                                            )
                                            if (res.isSuccess) {
                                                dailyTasks = res.getOrThrow()
                                                Toast.makeText(
                                                    context,
                                                    runtimeStr("+30,000 EXP & +12 Vault Coins claimed!", "+30,000 EXP और +12 वॉल्ट कॉइन्स मिले!"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                triggerReload()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    res.exceptionOrNull()?.message ?: "Cannot claim yet",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        FamilyMainTab.TRENDS -> {
                            if (bundle.trends.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isMyFamily) {
                                                appStr(
                                                    "No family trends yet. Tap the green post button to share!",
                                                    "अभी कोई ट्रेंड पोस्ट नहीं है। शेयर करने के लिए हरे पोस्ट बटन पर टैप करें!"
                                                )
                                            } else {
                                                appStr("No trends posted yet.", "अभी कोई ट्रेंड पोस्ट नहीं है।")
                                            },
                                            color = FamGoldSoft.copy(alpha = 0.78f),
                                            textAlign = TextAlign.Center,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                items(bundle.trends, key = { it.id }) { post ->
                                    FamilyTrendPostCard(
                                        post = post,
                                        myAuthUid = myAuthUid,
                                        canDelete = post.authorAuthUid == myAuthUid || isLeaderOrAdmin,
                                        canLike = isMyFamily,
                                        onToggleLike = {
                                            if (!isMyFamily) return@FamilyTrendPostCard
                                            scope.launch {
                                                FamilyRepository.toggleLikeTrend(context, fam.id, post.id)
                                                triggerReload()
                                            }
                                        },
                                        onDelete = {
                                            scope.launch {
                                                FamilyRepository.deleteTrend(context, fam.id, post.id)
                                                triggerReload()
                                            }
                                        },
                                        onOpenAuthor = {
                                            val uid = post.authorUid.ifBlank { post.authorAuthUid }
                                            if (uid.isNotBlank()) onOpenUserProfile(uid)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Green Send Button on Trends tab (matching Reference Screenshot 5)
                if (selectedTab == FamilyMainTab.TRENDS && isMyFamily) {
                    FloatingActionButton(
                        onClick = { showPostTrendsComposer = true },
                        containerColor = FamGreenSend,
                        contentColor = Color(0xFF052E16),
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 20.dp, bottom = 22.dp)
                            .size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Post trends",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Dialogs & Sheets for active Family
            if (showAnnouncementDialog) {
                AlertDialog(
                    onDismissRequest = { showAnnouncementDialog = false },
                    containerColor = FamBgMid,
                    titleContentColor = FamGold,
                    textContentColor = Color.White,
                    title = { Text("Family announcement", fontWeight = FontWeight.Bold) },
                    text = {
                        Text(
                            text = fam.announcement.ifBlank { "No announcement set yet." },
                            fontSize = 14.sp
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showAnnouncementDialog = false }) {
                            Text("Close", color = FamGold)
                        }
                    },
                    dismissButton = if (isLeaderOrAdmin) {
                        {
                            TextButton(onClick = {
                                showAnnouncementDialog = false
                                showEditSheet = true
                            }) {
                                Text("Edit", color = FamGoldSoft)
                            }
                        }
                    } else null
                )
            }

            if (showMembersDialog) {
                FamilyMembersAndRequestsDialog(
                    family = fam,
                    members = bundle.members,
                    requests = bundle.requests,
                    myAuthUid = myAuthUid,
                    isLeader = isLeader,
                    isLeaderOrAdmin = isLeaderOrAdmin,
                    initialTab = membersInitialTab,
                    onDismiss = { showMembersDialog = false },
                    onOpenProfile = { memberUid ->
                        showMembersDialog = false
                        if (memberUid.isNotBlank()) onOpenUserProfile(memberUid)
                    },
                    onApprove = { req ->
                        scope.launch {
                            val res = FamilyRepository.approveJoinRequest(context, fam.id, req)
                            if (res.isSuccess) {
                                Toast.makeText(context, "${req.name} added to family!", Toast.LENGTH_SHORT).show()
                                triggerReload()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onReject = { req ->
                        scope.launch {
                            FamilyRepository.rejectJoinRequest(context, fam.id, req.authUid)
                            triggerReload()
                        }
                    },
                    onToggleAdmin = { mem, makeAdmin ->
                        scope.launch {
                            val res = FamilyRepository.setMemberAdminRole(context, fam.id, mem.authUid, makeAdmin)
                            if (res.isSuccess) triggerReload()
                            else Toast.makeText(context, res.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onKickMember = { mem ->
                        scope.launch {
                            val res = FamilyRepository.removeOrLeaveFamily(context, fam.id, mem.authUid)
                            if (res.isSuccess) triggerReload()
                            else Toast.makeText(context, res.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            if (showVaultDialog) {
                FamilyVaultDialog(
                    family = fam,
                    members = bundle.members,
                    history = bundle.vaultHistory,
                    isLeaderOrAdmin = isLeaderOrAdmin,
                    onDismiss = { showVaultDialog = false },
                    onRewardMember = { target, amount ->
                        scope.launch {
                            val res = FamilyRepository.rewardMemberFromVault(
                                context = context,
                                familyId = fam.id,
                                targetMember = target,
                                amountCoins = amount,
                                actorName = currentProfile.name.ifBlank { "Leader" }
                            )
                            if (res.isSuccess) {
                                Toast.makeText(context, "Sent $amount reward to ${target.name}!", Toast.LENGTH_SHORT).show()
                                triggerReload()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onBoostExp = { amount ->
                        scope.launch {
                            val res = FamilyRepository.boostFamilyExpFromVault(
                                context = context,
                                familyId = fam.id,
                                amountCoins = amount,
                                actorName = currentProfile.name.ifBlank { "Leader" }
                            )
                            if (res.isSuccess) {
                                Toast.makeText(
                                    context,
                                    "Boosted +${amount * FamilyConfig.VAULT_BOOST_EXP_PER_COIN} Family EXP!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                triggerReload()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            if (showEditSheet) {
                FamilyEditorDialog(
                    title = "Edit Family Info",
                    initialName = fam.name,
                    initialDeclaration = fam.declaration,
                    initialAnnouncement = fam.announcement,
                    initialLogoUrl = fam.logoUrl,
                    confirmLabel = "Save Changes",
                    currentProfile = currentProfile,
                    onDismiss = { showEditSheet = false },
                    onConfirm = { newName, newDecl, newAnn, newLogo ->
                        scope.launch {
                            val res = FamilyRepository.updateFamilyInfo(
                                context = context,
                                familyId = fam.id,
                                name = newName,
                                declaration = newDecl,
                                announcement = newAnn,
                                logoUrl = newLogo
                            )
                            if (res.isSuccess) {
                                showEditSheet = false
                                triggerReload()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            if (showLeaveConfirm) {
                AlertDialog(
                    onDismissRequest = { showLeaveConfirm = false },
                    containerColor = FamBgMid,
                    titleContentColor = Color.White,
                    textContentColor = Color.White.copy(alpha = 0.85f),
                    title = { Text("Leave Family?") },
                    text = {
                        Text(
                            if (isLeader && fam.memberCount > 1) {
                                "You are the Leader. Remove or transfer members before leaving."
                            } else {
                                "Are you sure you want to leave ${fam.name}?"
                            }
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                scope.launch {
                                    val res = FamilyRepository.removeOrLeaveFamily(context, fam.id)
                                    if (res.isSuccess) {
                                        showLeaveConfirm = false
                                        inspectingFamilyId = null
                                        onSyncLocalFamily(null)
                                        triggerReload()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            res.exceptionOrNull()?.message ?: "Cannot leave",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) {
                            Text("Leave")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLeaveConfirm = false }) {
                            Text("Cancel", color = FamGold)
                        }
                    }
                )
            }
        }

        if (showCreateSheet) {
            FamilyEditorDialog(
                title = "Create Family (20,000 Diamonds)",
                initialName = "",
                initialDeclaration = "",
                initialAnnouncement = "",
                initialLogoUrl = "",
                confirmLabel = "Create (20,000 💎)",
                currentProfile = currentProfile,
                onDismiss = { showCreateSheet = false },
                onConfirm = { newName, newDecl, newAnn, newLogo ->
                    if (currentProfile.diamonds < FamilyConfig.CREATE_FAMILY_COST_DIAMONDS) {
                        Toast.makeText(
                            context,
                            runtimeStr("Need 20,000 Diamonds to create a family", "फैमिली बनाने के लिए 20,000 डायमंड चाहिए"),
                            Toast.LENGTH_LONG
                        ).show()
                        showCreateSheet = false
                        onOpenWallet()
                        return@FamilyEditorDialog
                    }
                    scope.launch {
                        val res = FamilyRepository.createFamily(
                            context = context,
                            name = newName,
                            declaration = newDecl,
                            announcement = newAnn,
                            logoUrl = newLogo,
                            userProfile = currentProfile
                        )
                        if (res.isSuccess) {
                            val (createdFam, newBal) = res.getOrThrow()
                            onUpdateDiamonds(newBal)
                            onSyncLocalFamily(createdFam)
                            showCreateSheet = false
                            inspectingFamilyId = createdFam.id
                            Toast.makeText(
                                context,
                                "Family ${createdFam.name} (ID:${createdFam.numericId}) created!",
                                Toast.LENGTH_LONG
                            ).show()
                            triggerReload()
                        } else {
                            Toast.makeText(
                                context,
                                res.exceptionOrNull()?.message ?: "Could not create family",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun FamilyHeroHeader(
    family: FamilyDetail,
    levelProgress: com.auralive.app.data.FamilyLevelProgress,
    myExpContributed: Long,
    isLeaderOrAdmin: Boolean,
    isMyFamily: Boolean,
    pendingCount: Int,
    showMenu: Boolean,
    onDismissMenu: () -> Unit,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenContributors: () -> Unit,
    onMenuEdit: () -> Unit,
    onMenuRequests: () -> Unit,
    onMenuMembers: () -> Unit,
    onMenuLeave: () -> Unit
) {
    val catalogRev = ProfileStoreData.catalogRevision
    val crestAsset = remember(family.level, catalogRev) {
        ProfileStoreData.familyCrestAssetFor(family.level)
    }
    val levelBadgeAsset = remember(family.level, catalogRev) {
        ProfileStoreData.familyLevelBadgeAssetFor(family.level)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(FamHeaderTop, FamHeaderMid, FamHeaderBot)))
    ) {
        // Warm sunburst spotlight + subtle geometric diamond beams (matching Reference Image 2)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD180).copy(alpha = 0.28f),
                        Color(0xFFEA7A3E).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.28f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.5f, size.height * 0.28f)
            )
            val cx = size.width * 0.5f
            val cy = size.height * 0.27f
            val beamColor = Color(0xFFFFE0B2).copy(alpha = 0.08f)
            drawLine(beamColor, Offset(cx, cy), Offset(0f, 0f), strokeWidth = 2f)
            drawLine(beamColor, Offset(cx, cy), Offset(size.width, 0f), strokeWidth = 2f)
            drawLine(beamColor, Offset(0f, cy * 0.55f), Offset(cx, 0f), strokeWidth = 1.5f)
            drawLine(beamColor, Offset(size.width, cy * 0.55f), Offset(cx, 0f), strokeWidth = 1.5f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Box {
                    IconButton(onClick = onOpenMenu) {
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Menu",
                                tint = Color.White
                            )
                            if (isLeaderOrAdmin && pendingCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .align(Alignment.TopEnd)
                                        .background(Color(0xFFEF4444), CircleShape)
                                )
                            }
                        }
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = onDismissMenu) {
                        DropdownMenuItem(
                            text = { Text("Members List (${family.memberCount})") },
                            onClick = onMenuMembers
                        )
                        if (isLeaderOrAdmin) {
                            DropdownMenuItem(
                                text = { Text("Join Requests ($pendingCount)") },
                                onClick = onMenuRequests
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Family Info") },
                                onClick = onMenuEdit
                            )
                        }
                        if (isMyFamily) {
                            DropdownMenuItem(
                                text = { Text("Leave Family", color = Color(0xFFDC2626)) },
                                onClick = onMenuLeave
                            )
                        }
                    }
                }
            }

            // Ornate Golden Winged Royal Crest + Family Logo (or R2 `family/crest/`)
            Box(
                modifier = Modifier.size(width = 164.dp, height = 114.dp),
                contentAlignment = Alignment.Center
            ) {
                if (crestAsset == null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cy = h / 2f
                        val wingGold = Brush.linearGradient(
                            listOf(Color(0xFFFFF3B0), Color(0xFFF59E0B), Color(0xFFB45309))
                        )
                        // Left & Right Triple Feather Wings
                        for (side in listOf(-1f, 1f)) {
                            for (i in 0..2) {
                                val yOff = (i - 1) * 14f
                                val spread = (1f - i * 0.14f)
                                val wingPath = Path().apply {
                                    moveTo(cx + side * 34f, cy + yOff * 0.45f)
                                    lineTo(cx + side * (w * 0.48f * spread), cy - 18f + yOff)
                                    lineTo(cx + side * (w * 0.41f * spread), cy + 6f + yOff)
                                    lineTo(cx + side * 30f, cy + 12f + yOff * 0.5f)
                                    close()
                                }
                                drawPath(wingPath, brush = wingGold)
                                drawPath(
                                    wingPath,
                                    color = Color(0xFFFEF08A),
                                    style = Stroke(width = 1.4f)
                                )
                            }
                        }
                        // Top Sapphire Crown Peak
                        val crownPath = Path().apply {
                            moveTo(cx - 18f, cy - 36f)
                            lineTo(cx, cy - 52f)
                            lineTo(cx + 18f, cy - 36f)
                            close()
                        }
                        drawPath(crownPath, brush = wingGold)
                        drawCircle(
                            color = Color(0xFF38BDF8),
                            radius = 5.5f,
                            center = Offset(cx, cy - 41f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFF92400E))
                            )
                        )
                        .border(2.dp, Color(0xFFFFF7D6), RoundedCornerShape(20.dp))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF140B06))
                            .border(1.2.dp, Color(0xFF60A5FA).copy(alpha = 0.75f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (family.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = family.logoUrl,
                                contentDescription = family.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = family.name.take(2).uppercase(),
                                color = FamGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp
                            )
                        }
                    }
                }

                if (crestAsset != null && crestAsset.url.isNotBlank()) {
                    AsyncImage(
                        model = crestAsset.url,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = family.name,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
            Text(
                text = "ID:${family.numericId}",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Ornate Gold-Filigree Family EXP Card (with top crown accent)
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.8.dp, FamGold.copy(alpha = 0.9f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF913610).copy(alpha = 0.94f),
                                        Color(0xFFC8531E).copy(alpha = 0.9f),
                                        Color(0xFF812E0D).copy(alpha = 0.94f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Left Metallic Shield LV Badge (or R2 `family/level_badge/`)
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (levelBadgeAsset != null && levelBadgeAsset.url.isNotBlank()) {
                                        AsyncImage(
                                            model = levelBadgeAsset.url,
                                            contentDescription = "Lv.${family.level}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val w = size.width
                                            val h = size.height
                                            val shield = Path().apply {
                                                moveTo(w * 0.14f, h * 0.14f)
                                                lineTo(w * 0.5f, h * 0.05f)
                                                lineTo(w * 0.86f, h * 0.14f)
                                                lineTo(w * 0.82f, h * 0.68f)
                                                lineTo(w * 0.5f, h * 0.95f)
                                                lineTo(w * 0.18f, h * 0.68f)
                                                close()
                                            }
                                            drawPath(
                                                shield,
                                                brush = Brush.verticalGradient(
                                                    listOf(Color(0xFF9A3412), Color(0xFF431407))
                                                )
                                            )
                                            drawPath(
                                                shield,
                                                brush = Brush.linearGradient(
                                                    listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))
                                                ),
                                                style = Stroke(width = 2.4f)
                                            )
                                        }
                                        Text(
                                            text = "LV.${family.level}",
                                            color = Color(0xFFFFF3B0),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Family EXP",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable(onClick = onOpenRanking)
                            ) {
                                Text(
                                    text = "Ranking of the Month",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 12.sp
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier.size(width = 40.dp, height = 38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = size.width
                                        val h = size.height
                                        val shield = Path().apply {
                                            moveTo(w * 0.1f, h * 0.14f)
                                            lineTo(w * 0.5f, h * 0.04f)
                                            lineTo(w * 0.9f, h * 0.14f)
                                            lineTo(w * 0.85f, h * 0.72f)
                                            lineTo(w * 0.5f, h * 0.96f)
                                            lineTo(w * 0.15f, h * 0.72f)
                                            close()
                                        }
                                        drawPath(shield, color = Color(0xFF451A03))
                                        drawPath(
                                            shield,
                                            color = FamGoldSoft,
                                            style = Stroke(width = 2f)
                                        )
                                    }
                                    Text(
                                        text = if (family.monthlyRank > 0) "${family.monthlyRank}" else "--",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Progress bar + Lv.(X+1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = FamGold,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "EXP",
                                    color = Color(0xFF451A03),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF3E1506))
                                    .border(0.7.dp, FamGold.copy(alpha = 0.5f), RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                LinearProgressIndicator(
                                    progress = { levelProgress.progressFraction },
                                    color = Color(0xFFF59E0B),
                                    trackColor = Color.Transparent,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Text(
                                    text = "${levelProgress.expTotal}/${levelProgress.nextLevelTargetExp}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lv.${family.level + 1}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(9.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenContributors),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Experience I contributed: $myExpContributed",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = FamGoldSoft,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = family.declaration.ifBlank { "no declaration" },
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Golden Top Crown Filigree Crest sitting centered on the EXP box border
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(width = 110.dp, height = 16.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val crown = Path().apply {
                        moveTo(0f, h)
                        lineTo(w * 0.25f, h * 0.45f)
                        lineTo(w * 0.38f, h * 0.72f)
                        lineTo(w * 0.5f, 0f)
                        lineTo(w * 0.62f, h * 0.72f)
                        lineTo(w * 0.75f, h * 0.45f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        crown,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFB45309), Color(0xFFFEF08A), Color(0xFFB45309))
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyHomeTabContent(
    family: FamilyDetail,
    members: List<FamilyMemberDetail>,
    familyRooms: List<LiveRoom>,
    isMyFamily: Boolean,
    isAlreadyMember: Boolean,
    isPendingJoin: Boolean,
    onViewAnnouncement: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenRoom: (LiveRoom) -> Unit,
    onApplyJoin: () -> Unit,
    onCancelJoin: () -> Unit
) {
    val charmStar = remember(members) {
        members.filter { it.charmContributed > 0L }.maxByOrNull { it.charmContributed }
    }
    val wealthStar = remember(members) {
        members.filter { it.wealthContributed > 0L }.maxByOrNull { it.wealthContributed }
    }
    val activeStar = remember(members) {
        members.maxByOrNull { it.activeMinutes * 1000L + it.expContributed }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Family Announcement
        Text(
            text = "Family announcement",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onViewAnnouncement),
            shape = RoundedCornerShape(14.dp),
            color = FamCardWarm
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = family.announcement.ifBlank { "No announcement yet." },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View",
                    color = FamGoldSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top Members of the Family (3 Star Cards)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenMembers),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Top members of the family",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FamilyStarCard(
                label = "Charm Star",
                starTag = "charm",
                ringAccent = Color(0xFFFB7185),
                member = charmStar,
                modifier = Modifier.weight(1f),
                onClick = { charmStar?.uid?.ifBlank { charmStar.authUid }?.let(onOpenUserProfile) }
            )
            FamilyStarCard(
                label = "Wealth Star",
                starTag = "wealth",
                ringAccent = Color(0xFFA855F7),
                member = wealthStar,
                modifier = Modifier.weight(1f),
                onClick = { wealthStar?.uid?.ifBlank { wealthStar.authUid }?.let(onOpenUserProfile) }
            )
            FamilyStarCard(
                label = "Active Star",
                starTag = "active",
                ringAccent = Color(0xFF38BDF8),
                member = activeStar,
                modifier = Modifier.weight(1f),
                onClick = { activeStar?.uid?.ifBlank { activeStar.authUid }?.let(onOpenUserProfile) }
            )
        }

        // Member List Strip with Cloudflare R2 Family Nameplate Tag
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenMembers),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Member list",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            FamilyNameplateBadge(
                familyName = family.name,
                familyLevel = family.level,
                compact = true
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            members.take(12).forEach { member ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(56.dp)
                        .clickable {
                            val id = member.uid.ifBlank { member.authUid }
                            if (id.isNotBlank()) onOpenUserProfile(id)
                        }
                ) {
                    GradientRingAvatar(
                        name = member.name,
                        avatarIndex = 0,
                        avatarUrl = member.avatarUrl,
                        frameAssetName = ProfileStoreData.frameAssetForId(member.frameId),
                        size = 48.dp,
                        showOnlineDot = member.isOnlineRecently
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = member.name,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Family Room (Leader & Admins only)
        Text(
            text = "Family room",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )

        if (familyRooms.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = FamCardWarm
            ) {
                Text(
                    text = appStr(
                        "No Family Leader / Admin room is live right now.",
                        "अभी किसी फैमिली लीडर या एडमिन का रूम लाइव नहीं है।"
                    ),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                familyRooms.forEach { room ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRoom(room) },
                        shape = RoundedCornerShape(14.dp),
                        color = FamCardWarm,
                        border = BorderStroke(1.dp, FamGold.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF451A03)),
                                contentAlignment = Alignment.Center
                            ) {
                                val cover = room.photoPath?.takeIf { it.isNotBlank() } ?: room.hostAvatarUrl
                                if (cover.isNotBlank()) {
                                    AsyncImage(
                                        model = cover,
                                        contentDescription = room.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(room.emoji, fontSize = 26.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = room.announcement.ifBlank { "Host: ${room.hostName}" },
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ID: ${room.id} • ${room.country.ifBlank { "Live" }}",
                                    color = FamGoldSoft,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = FamGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = room.listenerCount,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Apply to Join button if viewing someone else's family and not in a family
        if (!isMyFamily && !isAlreadyMember) {
            Spacer(modifier = Modifier.height(6.dp))
            if (isPendingJoin) {
                OutlinedButton(
                    onClick = onCancelJoin,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, FamGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FamGold)
                ) {
                    Text("Request Pending Approval — Tap to Cancel")
                }
            } else {
                Button(
                    onClick = onApplyJoin,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FamGold,
                        contentColor = Color(0xFF3F1D06)
                    )
                ) {
                    Text("Apply to Join Family", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun FamilyStarCard(
    label: String,
    starTag: String,
    ringAccent: Color,
    member: FamilyMemberDetail?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val catalogRev = ProfileStoreData.catalogRevision
    val customFrame = remember(starTag, catalogRev) {
        ProfileStoreData.familyStarFrameAssetFor(starTag)
    }
    Surface(
        modifier = modifier
            .height(118.dp)
            .clickable(enabled = member != null, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, FamGold.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFB35320), Color(0xFF7A310F))
                    )
                )
        ) {
            // Subtle warm lattice grid matching Reference Images 2 & 3
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 16.dp.toPx()
                val tint = Color.White.copy(alpha = 0.045f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(tint, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = 1f)
                    drawLine(tint, Offset(x + size.height, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.size(68.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (member != null) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.2.dp, FamGold, CircleShape)
                                .border(4.dp, ringAccent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            GradientRingAvatar(
                                name = member.name,
                                avatarIndex = 0,
                                avatarUrl = member.avatarUrl,
                                frameAssetName = null,
                                size = 54.dp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF281006))
                                .border(2.dp, ringAccent.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = FamGold.copy(alpha = 0.65f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (customFrame != null && customFrame.url.isNotBlank()) {
                        AsyncImage(
                            model = customFrame.url,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Top miniature crown + bottom gem accent matching Reference Star Frames
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val crown = Path().apply {
                                moveTo(w * 0.34f, h * 0.14f)
                                lineTo(w * 0.40f, h * 0.03f)
                                lineTo(w * 0.47f, h * 0.10f)
                                lineTo(w * 0.50f, 0f)
                                lineTo(w * 0.53f, h * 0.10f)
                                lineTo(w * 0.60f, h * 0.03f)
                                lineTo(w * 0.66f, h * 0.14f)
                                close()
                            }
                            drawPath(crown, color = Color(0xFFFDE047))
                            drawCircle(
                                color = ringAccent,
                                radius = 4.dp.toPx(),
                                center = Offset(w * 0.5f, h * 0.90f)
                            )
                        }
                    }
                }
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FamilyTaskTabContent(
    family: FamilyDetail,
    daily: FamilyDailyTaskState,
    isMyFamily: Boolean,
    onOpenVault: () -> Unit,
    onClaimTask: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Family Vault Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenVault),
            shape = RoundedCornerShape(16.dp),
            color = FamBgMid,
            border = BorderStroke(1.5.dp, FamGold.copy(alpha = 0.85f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF3E180A), Color(0xFF5C240E), Color(0xFF3E180A))
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF78350F))
                        .border(1.dp, FamGold, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Family Vault",
                        tint = FamGold,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Family vault",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Current Balance: ",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(FamGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("★", color = Color(0xFF78350F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${family.vaultBalance} >",
                            color = FamGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // Daily & Gift Tasks List
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF281006),
            border = BorderStroke(1.5.dp, FamGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                val signInClaimed = daily.claimedTaskIds.contains(FamilyConfig.TASK_SIGN_IN)
                FamilyTaskRow(
                    title = "Sign in on the family homepage (${if (signInClaimed) 1 else 0}/1)",
                    rewardExp = "30000",
                    rewardCoins = "12",
                    isUnlimited = false,
                    canClaim = isMyFamily && !signInClaimed,
                    isClaimed = signInClaimed,
                    onClaim = { onClaimTask(FamilyConfig.TASK_SIGN_IN) }
                )

                val stayMin = daily.stayMinutes.coerceAtMost(FamilyConfig.STAY_TASK_TARGET_MINUTES)
                val stayClaimed = daily.claimedTaskIds.contains(FamilyConfig.TASK_STAY_10M)
                FamilyTaskRow(
                    title = "Enter any family room and stay for 10 minutes ($stayMin/${FamilyConfig.STAY_TASK_TARGET_MINUTES})",
                    rewardExp = "30000",
                    rewardCoins = "12",
                    isUnlimited = false,
                    canClaim = isMyFamily && !stayClaimed && stayMin >= FamilyConfig.STAY_TASK_TARGET_MINUTES,
                    isClaimed = stayClaimed,
                    onClaim = { onClaimTask(FamilyConfig.TASK_STAY_10M) }
                )

                val micMin = daily.micMinutes.coerceAtMost(FamilyConfig.MIC_TASK_TARGET_MINUTES)
                val micClaimed = daily.claimedTaskIds.contains(FamilyConfig.TASK_MIC_20M)
                FamilyTaskRow(
                    title = "Enter any family room and turn on the mic for 20 minutes ($micMin/${FamilyConfig.MIC_TASK_TARGET_MINUTES})",
                    rewardExp = "30000",
                    rewardCoins = "12",
                    isUnlimited = false,
                    canClaim = isMyFamily && !micClaimed && micMin >= FamilyConfig.MIC_TASK_TARGET_MINUTES,
                    isClaimed = micClaimed,
                    onClaim = { onClaimTask(FamilyConfig.TASK_MIC_20M) }
                )

                FamilyTaskRow(
                    title = "Send gifts 1 💎 = 1 EXP (Exp of Family Gift*2)",
                    rewardExp = null,
                    rewardCoins = null,
                    isUnlimited = true,
                    canClaim = false,
                    isClaimed = false,
                    onClaim = {}
                )

                FamilyTaskRow(
                    title = "Receive gifts 1 💎 = 1 EXP (Exp of Family Gift*2)",
                    rewardExp = null,
                    rewardCoins = null,
                    isUnlimited = true,
                    canClaim = false,
                    isClaimed = false,
                    onClaim = {}
                )
            }
        }
    }
}

@Composable
private fun FamilyTaskRow(
    title: String,
    rewardExp: String?,
    rewardCoins: String?,
    isUnlimited: Boolean,
    canClaim: Boolean,
    isClaimed: Boolean,
    onClaim: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        if (isUnlimited) {
            Text(
                text = "No upper limit",
                color = FamGoldSoft.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "EXP ${rewardExp.orEmpty()}",
                        color = FamGoldSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "★ ${rewardCoins.orEmpty()}",
                        color = FamGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                when {
                    isClaimed -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = FamGreenSend,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Done", color = FamGreenSend, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    canClaim -> {
                        Surface(
                            modifier = Modifier.clickable(onClick = onClaim),
                            shape = RoundedCornerShape(50),
                            color = FamGold
                        ) {
                            Text(
                                text = "Claim",
                                color = Color(0xFF451A03),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "In progress",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyTrendPostCard(
    post: FamilyTrendPost,
    myAuthUid: String,
    canDelete: Boolean,
    canLike: Boolean,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    val isLiked = post.likedByUids.contains(myAuthUid)
    val timeText = remember(post.createdAt) {
        if (post.createdAt <= 0L) "" else SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(post.createdAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 7.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFAF6F2)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientRingAvatar(
                    name = post.authorName,
                    avatarIndex = 0,
                    avatarUrl = post.authorAvatarUrl,
                    frameAssetName = ProfileStoreData.frameAssetForId(post.authorFrameId),
                    size = 44.dp,
                    onClick = onOpenAuthor
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            color = Color(0xFF1F2937),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        if (post.authorRole != "member") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = post.authorRole.replaceFirstChar { it.uppercase() },
                                    color = Color(0xFF92400E),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (timeText.isNotBlank()) {
                        Text(text = timeText, color = Color(0xFF6B7280), fontSize = 11.sp)
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = Color(0xFF9CA3AF)
                        )
                    }
                }
            }

            if (post.topic.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFDCFCE7)
                ) {
                    Text(
                        text = "#${post.topic}",
                        color = Color(0xFF15803D),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            if (post.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = post.text,
                    color = Color(0xFF111827),
                    fontSize = 14.sp
                )
            }

            if (post.imageUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = post.imageUrl,
                    contentDescription = "Trend image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = canLike, onClick = onToggleLike)
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) Color(0xFFEF4444) else Color(0xFF6B7280),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${post.likesCount}",
                    color = Color(0xFF4B5563),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PostTrendsScreen(
    familyId: String,
    currentProfile: UserProfile,
    authorRole: String,
    onBack: () -> Unit,
    onPosted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedTopic by remember { mutableStateOf("") }
    var showTopicDialog by remember { mutableStateOf(false) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var isPosting by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) selectedImageUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header (matches Reference Screenshot 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, enabled = !isPosting) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF1F2937)
                )
            }
            Text(
                text = "Post trends",
                color = Color(0xFF111827),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            val canPost = (postText.isNotBlank() || selectedImageUri != null) && !isPosting
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = canPost) {
                        scope.launch {
                            isPosting = true
                            var uploadedUrl = ""
                            val uri = selectedImageUri
                            if (uri != null) {
                                val upRes = CloudflareR2Uploader.uploadImageUri(
                                    context = context,
                                    uri = uri,
                                    uid = currentProfile.uid.ifBlank { "1001" },
                                    userName = currentProfile.name.ifBlank { "user" },
                                    folder = "family_trends"
                                )
                                uploadedUrl = upRes?.urlOrPath.orEmpty()
                                if (uploadedUrl.isBlank()) {
                                    Toast.makeText(context, "Image upload failed", Toast.LENGTH_SHORT).show()
                                    isPosting = false
                                    return@launch
                                }
                            }
                            val res = FamilyRepository.postTrend(
                                context = context,
                                familyId = familyId,
                                authorProfile = currentProfile,
                                authorRole = authorRole,
                                text = postText,
                                imageUrl = uploadedUrl,
                                topic = selectedTopic
                            )
                            isPosting = false
                            if (res.isSuccess) {
                                Toast.makeText(context, "Trend posted!", Toast.LENGTH_SHORT).show()
                                onPosted()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Post failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                shape = RoundedCornerShape(50),
                color = if (canPost) FamGreenSend else Color(0xFFD1D5DB)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPosting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Post",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            // Picture + box (Screenshot 6)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE5E7EB))
                        .clickable(enabled = !isPosting) { imagePicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add picture",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                if (selectedImageUri != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    TextButton(onClick = { selectedImageUri = null }) {
                        Text("Remove photo", color = Color(0xFFEF4444))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = postText,
                onValueChange = { postText = it },
                placeholder = {
                    Text(
                        "Show yourself and share life through pictures to get more likes and followers!",
                        color = Color(0xFF9CA3AF),
                        fontSize = 14.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color(0xFF111827),
                    unfocusedTextColor = Color(0xFF111827)
                ),
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedTopic.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFDCFCE7)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "#$selectedTopic",
                            color = Color(0xFF15803D),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear topic",
                            tint = Color(0xFF15803D),
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { selectedTopic = "" }
                        )
                    }
                }
            }
        }

        if (showEmojiBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF3F4F6))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                listOf("😀", "😍", "🔥", "🎉", "👑", "❤️", "🎶", "✨", "💎", "🌹").forEach { em ->
                    Text(
                        text = em,
                        fontSize = 22.sp,
                        modifier = Modifier.clickable { postText += em }
                    )
                }
            }
        }

        // Bottom Add topic / Add picture / Emoji toolbar (Screenshot 6)
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Surface(
                modifier = Modifier.clickable { showTopicDialog = true },
                shape = RoundedCornerShape(50),
                color = Color(0xFFE5ECE7)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tag,
                        contentDescription = null,
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selectedTopic.isBlank()) "Add topic" else selectedTopic,
                        color = Color(0xFF1F2937),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !isPosting) { imagePicker.launch("image/*") }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Add picture",
                        tint = FamGreenSend,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add picture", color = Color(0xFF4B5563), fontSize = 14.sp)
                }
                IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEmotions,
                        contentDescription = "Emoji",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    if (showTopicDialog) {
        var customTopic by remember { mutableStateOf(selectedTopic) }
        AlertDialog(
            onDismissRequest = { showTopicDialog = false },
            title = { Text("Add Topic") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Vibes", "LiveParty", "Music", "Gifting", "FamilyLove").forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFDCFCE7),
                                modifier = Modifier.clickable {
                                    selectedTopic = tag
                                    showTopicDialog = false
                                }
                            ) {
                                Text(
                                    "#$tag",
                                    color = Color(0xFF15803D),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customTopic,
                        onValueChange = { customTopic = it },
                        label = { Text("Custom topic") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedTopic = customTopic.trim().removePrefix("#")
                    showTopicDialog = false
                }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTopicDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FamilyCreateOrJoinView(
    currentProfile: UserProfile,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    directoryList: List<FamilySummaryItem>,
    isSearching: Boolean,
    pendingFamilyId: String,
    onBack: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenWallet: () -> Unit,
    onInspectFamily: (String) -> Unit,
    onApplyJoin: (FamilySummaryItem) -> Unit,
    onCancelPending: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = appStr("Aura Family", "ऑरा फैमिली"),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier.clickable(onClick = onOpenWallet),
                shape = RoundedCornerShape(50),
                color = FamCardWarm,
                border = BorderStroke(1.dp, FamGold.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "💎 ${currentProfile.diamonds}",
                    color = FamGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Create Family Card (20,000 Diamonds)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, FamGold.copy(alpha = 0.85f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(FamCardBronze, Color(0xFF6B280D))))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appStr("Create Your Own Family", "अपनी खुद की फैमिली बनाएं"),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = appStr(
                            "Fee: 20,000 💎 • Get Family ID, Vault, Leader Rooms, Daily Tasks & Trends",
                            "फीस: 20,000 💎 • फैमिली ID, वॉल्ट, लीडर रूम, डेली टास्क और ट्रेंड्स पाएं"
                        ),
                        color = FamGoldSoft.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onOpenCreate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FamGold,
                        contentColor = Color(0xFF451A03)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Create", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pendingFamilyId.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF451A03),
                border = BorderStroke(1.dp, FamGold.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Join request pending for Family ID:$pendingFamilyId",
                        color = FamGoldSoft,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onCancelPending(pendingFamilyId) }) {
                        Text("Cancel", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Search Families
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search Family by ID (e.g. 10001) or Name", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = FamGold) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FamGold,
                unfocusedBorderColor = FamGold.copy(alpha = 0.45f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = appStr("Discover Families", "फैमिली खोजें"),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (isSearching) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FamGold)
            }
        } else if (directoryList.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "No families found. Create the first one!",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(directoryList, key = { it.id }) { item ->
                    val isPendingThis = pendingFamilyId == item.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectFamily(item.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = FamCardWarm,
                        border = BorderStroke(1.dp, FamGold.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF451A03))
                                    .border(1.dp, FamGold, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.logoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = item.logoUrl,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = item.name.take(2).uppercase(),
                                        color = FamGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = FamGold.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "Lv.${item.level}",
                                            color = FamGold,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "ID:${item.numericId} • ${item.memberCount}/${item.maxMembers} • Leader: ${item.leaderName}",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isPendingThis) {
                                OutlinedButton(
                                    onClick = { onCancelPending(item.id) },
                                    border = BorderStroke(1.dp, FamGoldSoft),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Pending", color = FamGoldSoft, fontSize = 11.sp)
                                }
                            } else {
                                Button(
                                    onClick = { onApplyJoin(item) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FamGold,
                                        contentColor = Color(0xFF451A03)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text("Apply", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyEditorDialog(
    title: String,
    initialName: String,
    initialDeclaration: String,
    initialAnnouncement: String,
    initialLogoUrl: String,
    confirmLabel: String,
    currentProfile: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (name: String, decl: String, ann: String, logoUrl: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialName) }
    var declaration by remember { mutableStateOf(initialDeclaration) }
    var announcement by remember { mutableStateOf(initialAnnouncement) }
    var logoUrl by remember { mutableStateOf(initialLogoUrl) }
    var isUploadingLogo by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                isUploadingLogo = true
                val res = CloudflareR2Uploader.uploadImageUri(
                    context = context,
                    uri = uri,
                    uid = currentProfile.uid.ifBlank { "1001" },
                    userName = currentProfile.name.ifBlank { "user" },
                    folder = "family_logo"
                )
                isUploadingLogo = false
                if (res != null && res.urlOrPath.isNotBlank()) {
                    logoUrl = res.urlOrPath
                } else {
                    Toast.makeText(context, "Logo upload failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FamBgMid,
        titleContentColor = FamGold,
        textContentColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF451A03))
                            .border(1.5.dp, FamGold, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isUploadingLogo) { logoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isUploadingLogo -> CircularProgressIndicator(color = FamGold, modifier = Modifier.size(24.dp))
                            logoUrl.isNotBlank() -> AsyncImage(
                                model = logoUrl,
                                contentDescription = "Family Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = FamGold)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tap box to upload Family Logo / DP",
                        color = FamGoldSoft,
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Family Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FamGold,
                        unfocusedBorderColor = FamGold.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = FamGold,
                        unfocusedLabelColor = FamGoldSoft
                    )
                )

                OutlinedTextField(
                    value = declaration,
                    onValueChange = { if (it.length <= 60) declaration = it },
                    label = { Text("Declaration / Slogan") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FamGold,
                        unfocusedBorderColor = FamGold.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = FamGold,
                        unfocusedLabelColor = FamGoldSoft
                    )
                )

                OutlinedTextField(
                    value = announcement,
                    onValueChange = { if (it.length <= 240) announcement = it },
                    label = { Text("Family Announcement") },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FamGold,
                        unfocusedBorderColor = FamGold.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = FamGold,
                        unfocusedLabelColor = FamGoldSoft
                    )
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && !isUploadingLogo,
                onClick = { onConfirm(name, declaration, announcement, logoUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = FamGold, contentColor = Color(0xFF451A03))
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = FamGoldSoft) }
        }
    )
}

@Composable
private fun FamilyMembersAndRequestsDialog(
    family: FamilyDetail,
    members: List<FamilyMemberDetail>,
    requests: List<FamilyJoinRequest>,
    myAuthUid: String,
    isLeader: Boolean,
    isLeaderOrAdmin: Boolean,
    initialTab: Int,
    onDismiss: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onApprove: (FamilyJoinRequest) -> Unit,
    onReject: (FamilyJoinRequest) -> Unit,
    onToggleAdmin: (FamilyMemberDetail, Boolean) -> Unit,
    onKickMember: (FamilyMemberDetail) -> Unit
) {
    var tab by remember { mutableIntStateOf(if (isLeaderOrAdmin && initialTab == 1) 1 else 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FamBgMid,
        titleContentColor = FamGold,
        textContentColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (tab == 0) FamGold else FamCardWarm,
                    modifier = Modifier.clickable { tab = 0 }
                ) {
                    Text(
                        text = "Members (${members.size})",
                        color = if (tab == 0) Color(0xFF451A03) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (isLeaderOrAdmin) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (tab == 1) FamGold else FamCardWarm,
                        modifier = Modifier.clickable { tab = 1 }
                    ) {
                        Text(
                            text = "Requests (${requests.size})",
                            color = if (tab == 1) Color(0xFF451A03) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tab == 0) {
                    members.forEach { m ->
                        val isTargetLeader = m.role == "leader" || m.authUid == family.leaderAuthUid
                        val isTargetAdmin = m.role == "admin" || family.adminAuthUids.contains(m.authUid)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FamCardWarm)
                                .clickable { onOpenProfile(m.uid.ifBlank { m.authUid }) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientRingAvatar(
                                name = m.name,
                                avatarIndex = 0,
                                avatarUrl = m.avatarUrl,
                                frameAssetName = ProfileStoreData.frameAssetForId(m.frameId),
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(m.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isTargetLeader) "Leader" else if (isTargetAdmin) "Admin" else "Member",
                                        color = if (isTargetLeader) FamGold else if (isTargetAdmin) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.65f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "UID:${m.uid} • EXP: ${m.expContributed}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp
                                )
                            }
                            if (!isTargetLeader && m.authUid != myAuthUid) {
                                if (isLeader) {
                                    TextButton(
                                        onClick = { onToggleAdmin(m, !isTargetAdmin) },
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isTargetAdmin) "Demote" else "Admin",
                                            color = FamGold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                if (isLeaderOrAdmin && (isLeader || !isTargetAdmin)) {
                                    TextButton(
                                        onClick = { onKickMember(m) },
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text("Kick", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (requests.isEmpty()) {
                        Text("No pending join requests.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    } else {
                        requests.forEach { req ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FamCardWarm)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientRingAvatar(
                                    name = req.name,
                                    avatarIndex = 0,
                                    avatarUrl = req.avatarUrl,
                                    frameAssetName = ProfileStoreData.frameAssetForId(req.frameId),
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("UID:${req.uid} • Lv.${req.level}", color = FamGoldSoft, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { onApprove(req) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FamGreenSend, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Approve", fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                TextButton(
                                    onClick = { onReject(req) },
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text("Reject", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = FamGold) }
        }
    )
}

@Composable
private fun FamilyVaultDialog(
    family: FamilyDetail,
    members: List<FamilyMemberDetail>,
    history: List<com.auralive.app.data.FamilyVaultEntry>,
    isLeaderOrAdmin: Boolean,
    onDismiss: () -> Unit,
    onRewardMember: (FamilyMemberDetail, Long) -> Unit,
    onBoostExp: (Long) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0=history, 1=reward, 2=boost
    var amountInput by remember { mutableStateOf("10") }
    var selectedMember by remember { mutableStateOf(members.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FamBgMid,
        titleContentColor = FamGold,
        textContentColor = Color.White,
        title = {
            Column {
                Text("Family Vault • ★ ${family.vaultBalance}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                if (isLeaderOrAdmin) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("History", "Reward", "Boost EXP").forEachIndexed { idx, label ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (mode == idx) FamGold else FamCardWarm,
                                modifier = Modifier.clickable { mode = idx }
                            ) {
                                Text(
                                    text = label,
                                    color = if (mode == idx) Color(0xFF451A03) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (mode) {
                    0 -> {
                        if (history.isEmpty()) {
                            Text("No Vault activity yet. Complete daily tasks to earn Vault Coins!", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                        } else {
                            history.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FamCardWarm)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.description, color = Color.White, fontSize = 12.sp)
                                    }
                                    val sign = if (entry.amount >= 0) "+" else ""
                                    Text(
                                        text = "$sign${entry.amount}",
                                        color = if (entry.amount >= 0) FamGreenSend else FamGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        Text("Pick member to reward Diamonds from Vault:", fontSize = 12.sp, color = FamGoldSoft)
                        members.forEach { m ->
                            val selected = selectedMember?.authUid == m.authUid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) Color(0xFF78350F) else FamCardWarm)
                                    .clickable { selectedMember = m }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${m.name} (UID:${m.uid})", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FamGold, modifier = Modifier.size(16.dp))
                            }
                        }
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter(Char::isDigit) },
                            label = { Text("Coins amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FamGold,
                                unfocusedBorderColor = FamGold.copy(alpha = 0.5f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Button(
                            onClick = {
                                val target = selectedMember ?: return@Button
                                val amt = amountInput.toLongOrNull() ?: 0L
                                if (amt > 0L) onRewardMember(target, amt)
                            },
                            enabled = selectedMember != null && (amountInput.toLongOrNull() ?: 0L) > 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = FamGold, contentColor = Color(0xFF451A03)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send Reward", fontWeight = FontWeight.Bold)
                        }
                    }
                    2 -> {
                        Text(
                            text = "Convert Vault Coins into Family EXP (1 Coin = ${FamilyConfig.VAULT_BOOST_EXP_PER_COIN} EXP)",
                            fontSize = 12.sp,
                            color = FamGoldSoft
                        )
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter(Char::isDigit) },
                            label = { Text("Vault Coins to spend") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FamGold,
                                unfocusedBorderColor = FamGold.copy(alpha = 0.5f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        val amt = amountInput.toLongOrNull() ?: 0L
                        Text(
                            text = "Gain: +${amt * FamilyConfig.VAULT_BOOST_EXP_PER_COIN} Family EXP",
                            color = FamGreenSend,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Button(
                            onClick = { if (amt > 0L) onBoostExp(amt) },
                            enabled = amt > 0L && amt <= family.vaultBalance,
                            colors = ButtonDefaults.buttonColors(containerColor = FamGold, contentColor = Color(0xFF451A03)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upgrade / Boost EXP", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = FamGold) }
        }
    )
}
