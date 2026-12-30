package com.auralive.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.UserProfile
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraPrimaryBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    currentProfile: UserProfile,
    discoverUsers: List<DiscoverUser>,
    rooms: List<LiveRoom>,
    recentUserSearches: List<String>,
    recentRoomSearches: List<String>,
    onBack: () -> Unit,
    onAddRecentSearch: (isRoomTab: Boolean, queryId: String) -> Unit,
    onClearRecentSearches: (isRoomTab: Boolean) -> Unit,
    onOpenOwnProfile: () -> Unit,
    onOpenUserProfile: (DiscoverUser) -> Unit,
    onJoinRoom: (LiveRoom) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = User ID, 1 = Room ID
    var userUidQuery by rememberSaveable { mutableStateOf("") }
    var roomIdQuery by rememberSaveable { mutableStateOf("") }
    var userErrorText by rememberSaveable { mutableStateOf<String?>(null) }
    var roomErrorText by rememberSaveable { mutableStateOf<String?>(null) }

    val isRoomTab = selectedTabIndex == 1
    val activeQuery = if (isRoomTab) roomIdQuery else userUidQuery
    val activeError = if (isRoomTab) roomErrorText else userErrorText
    val activeHistory = if (isRoomTab) recentRoomSearches else recentUserSearches

    fun performUserSearch(rawId: String) {
        val cleanId = rawId.trim()
        keyboardController?.hide()
        if (cleanId.isEmpty()) {
            userErrorText = runtimeStr("No user found with this UID or name", "इस UID या नाम का कोई यूज़र नहीं मिला")
            return
        }
        onAddRecentSearch(false, cleanId)
        val myUid = currentProfile.uid.trim()
        if (myUid.isNotBlank() && (cleanId == myUid || cleanId.equals(currentProfile.name.trim(), ignoreCase = true))) {
            userErrorText = null
            onOpenOwnProfile()
            return
        }
        val matchedLocal = discoverUsers.firstOrNull {
            it.uid.trim() == cleanId || it.name.contains(cleanId, ignoreCase = true)
        }
        if (matchedLocal != null) {
            userErrorText = null
            onOpenUserProfile(matchedLocal)
            return
        }
        coroutineScope.launch {
            val remoteMatches = FirebaseRoomRepository.searchUsersInFirestore(
                context = context,
                query = cleanId,
                myCountry = currentProfile.country
            )
            val remoteFirst = remoteMatches.firstOrNull()
            if (remoteFirst != null) {
                userErrorText = null
                if (myUid.isNotBlank() && remoteFirst.uid == myUid) {
                    onOpenOwnProfile()
                } else {
                    onOpenUserProfile(remoteFirst)
                }
            } else {
                userErrorText = runtimeStr("No user found with this UID or name", "इस UID या नाम का कोई यूज़र नहीं मिला")
            }
        }
    }

    fun performRoomSearch(rawId: String) {
        val cleanId = rawId.trim()
        keyboardController?.hide()
        if (cleanId.isEmpty()) {
            roomErrorText = runtimeStr(
                "Room not found or ID is invalid",
                "यह रूम अभी नहीं है या ID गलत है"
            )
            return
        }
        onAddRecentSearch(true, cleanId)
        val matchedLocal = rooms.firstOrNull { room ->
            (currentProfile.country.isBlank() || room.country.equals(currentProfile.country, ignoreCase = true)) &&
                (room.uid.trim() == cleanId || room.id == cleanId || room.name.contains(cleanId, ignoreCase = true))
        }
        if (matchedLocal != null) {
            if (matchedLocal.isBlocked) {
                roomErrorText = runtimeStr("This room is blocked by Admin", "यह रूम एडमिन द्वारा ब्लॉक किया गया है")
            } else if (!matchedLocal.isLive) {
                roomErrorText = runtimeStr("This room is currently offline", "यह रूम अभी लाइव नहीं है")
            } else if (matchedLocal.isFull) {
                roomErrorText = runtimeStr("Room is full", "रूम भरा हुआ है")
            } else {
                roomErrorText = null
                onJoinRoom(matchedLocal)
            }
            return
        }
        coroutineScope.launch {
            val (remoteRoom, errCode) = FirebaseRoomRepository.searchRoomInFirestore(
                context = context,
                query = cleanId,
                myCountry = currentProfile.country
            )
            when {
                errCode == "country_mismatch" -> {
                    roomErrorText = runtimeStr(
                        "Cannot join rooms from another country",
                        "दूसरे देश के रूम में नहीं जुड़ सकते"
                    )
                }
                remoteRoom == null -> {
                    roomErrorText = runtimeStr(
                        "Room not found or ID is invalid",
                        "यह रूम अभी नहीं है या ID गलत है"
                    )
                }
                remoteRoom.isBlocked -> {
                    roomErrorText = runtimeStr("This room is blocked by Admin", "यह रूम एडमिन द्वारा ब्लॉक किया गया है")
                }
                !remoteRoom.isLive -> {
                    roomErrorText = runtimeStr("This room is currently offline", "यह रूम अभी लाइव नहीं है")
                }
                else -> {
                    roomErrorText = null
                    onJoinRoom(remoteRoom)
                }
            }
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .background(colors.cardBackground, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = appStr("Search", "खोजें"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2 Tabs: User ID & Room ID (selected tab in gradient)
            GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchTabPill(
                        label = appStr("User ID", "यूज़र ID"),
                        selected = selectedTabIndex == 0,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedTabIndex = 0
                            userErrorText = null
                        }
                    )
                    SearchTabPill(
                        label = appStr("Room ID", "रूम ID"),
                        selected = selectedTabIndex == 1,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            selectedTabIndex = 1
                            roomErrorText = null
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Search Card
            GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isRoomTab) {
                            appStr("Enter Room ID or Name", "रूम ID या नाम डालें")
                        } else {
                            appStr("Enter User UID or Name", "यूज़र की UID या नाम डालें")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    AuraInputField(
                        value = activeQuery,
                        onValueChange = { raw ->
                            if (isRoomTab) {
                                roomIdQuery = raw
                                roomErrorText = null
                            } else {
                                userUidQuery = raw
                                userErrorText = null
                            }
                        },
                        label = if (isRoomTab) {
                            appStr("Enter Room ID or Name", "रूम ID या नाम डालें")
                        } else {
                            appStr("Enter User UID or Name", "यूज़र की UID या नाम डालें")
                        },
                        placeholder = if (isRoomTab) {
                            appStr("e.g. 100000 or Room name", "जैसे 100000 या रूम का नाम")
                        } else {
                            appStr("e.g. 1001 or User name", "जैसे 1001 या यूज़र का नाम")
                        },
                        isError = activeError != null,
                        errorText = activeError,
                        singleLine = true,
                        leadingContent = {
                            Icon(
                                imageVector = if (isRoomTab) {
                                    Icons.Rounded.MeetingRoom
                                } else {
                                    Icons.Rounded.Person
                                },
                                contentDescription = null,
                                tint = colors.accentPink
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (isRoomTab) {
                                    performRoomSearch(roomIdQuery)
                                } else {
                                    performUserSearch(userUidQuery)
                                }
                            }
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AuraGradientButton(
                        text = appStr("Search", "खोजें"),
                        onClick = {
                            if (isRoomTab) {
                                performRoomSearch(roomIdQuery)
                            } else {
                                performUserSearch(userUidQuery)
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.onGradient,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Previously Searched IDs Card
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appStr("Recent Searches", "हाल की खोजें"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (activeHistory.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onClearRecentSearches(isRoomTab) },
                                shape = RoundedCornerShape(50),
                                color = colors.error.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = appStr("Clear", "साफ करें"),
                                        tint = colors.error,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = appStr("Clear", "साफ करें"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (activeHistory.isEmpty()) {
                        Text(
                            text = if (isRoomTab) {
                                appStr("No recent Room ID searches yet", "अभी कोई रूम ID सर्च नहीं हुई है")
                            } else {
                                appStr("No recent User UID searches yet", "अभी कोई यूज़र UID सर्च नहीं हुई है")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeHistory.forEach { savedId ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            if (isRoomTab) {
                                                roomIdQuery = savedId
                                                performRoomSearch(savedId)
                                            } else {
                                                userUidQuery = savedId
                                                performUserSearch(savedId)
                                            }
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = colors.statContainerBackground,
                                    border = BorderStroke(1.dp, colors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 8.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isRoomTab) {
                                                Icons.Rounded.MeetingRoom
                                            } else {
                                                Icons.Rounded.Person
                                            },
                                            contentDescription = null,
                                            tint = colors.accentPink,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = savedId,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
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
private fun SearchTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) Color.Transparent else colors.statContainerBackground,
        border = if (selected) null else BorderStroke(1.dp, colors.cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) {
                        Modifier.background(AuraPrimaryBrush, shape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onGradient else colors.textSecondary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
