package com.auralive.app.navigation

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.ChatMessage
import com.auralive.app.data.ChatThread
import com.auralive.app.data.DiscoverUser
import com.auralive.app.data.DummyData
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.UserPreferences
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.CreateRoomSheet
import com.auralive.app.ui.screens.ChatScreen
import com.auralive.app.ui.screens.DiscoverScreen
import com.auralive.app.ui.screens.HomeScreen
import com.auralive.app.ui.screens.LoginScreen
import com.auralive.app.ui.screens.MessagesScreen
import com.auralive.app.ui.screens.OtpScreen
import com.auralive.app.ui.screens.ProfileScreen
import com.auralive.app.ui.screens.ProfileSetupScreen
import com.auralive.app.ui.screens.RoomScreen
import com.auralive.app.ui.screens.UserProfileScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    data object Login : Screen("login")

    data object Otp : Screen("otp/{phone}") {
        fun createRoute(phone: String): String = "otp/$phone"
    }

    data object ProfileSetup : Screen("profile_setup?phone={phone}&method={method}&edit={edit}") {
        fun createRoute(phone: String, method: String, edit: Boolean): String =
            "profile_setup?phone=$phone&method=$method&edit=$edit"
    }

    data object Home : Screen("home")
    data object Discover : Screen("discover")
    data object Messages : Screen("messages")
    data object Profile : Screen("profile")

    data object Room : Screen("room/{roomId}") {
        fun createRoute(roomId: String): String = "room/$roomId"
    }

    data object UserProfileRoute : Screen("user_profile/{userId}") {
        fun createRoute(userId: String): String = "user_profile/$userId"
    }

    data object Chat : Screen("chat/{userId}") {
        fun createRoute(userId: String): String = "chat/$userId"
    }
}

@Composable
fun AuraNavGraph(
    userPreferences: UserPreferences,
    currentProfile: UserProfile,
    currentThemeMode: AppThemeMode,
    followedUserIds: Set<String>,
    chatThreads: List<ChatThread>
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val initialDestination = remember {
        if (currentProfile.isLoggedIn) Screen.Home.route else Screen.Login.route
    }

    // Hoisted scroll states & room list so scroll position stays intact across tabs
    val homeGridState = rememberLazyGridState()
    val discoverGridState = rememberLazyGridState()
    val messagesListState = rememberLazyListState()
    var rooms by remember { mutableStateOf(DummyData.initialLiveRooms) }
    var showCreateRoomSheet by remember { mutableStateOf(false) }

    val latestChatThreads by rememberUpdatedState(chatThreads)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentChatUserId = navBackStackEntry?.arguments?.getString("userId")
    val latestRoute by rememberUpdatedState(currentRoute)
    val latestChatUserId by rememberUpdatedState(currentChatUserId)

    val unreadChatsCount = remember(chatThreads) {
        chatThreads.count { it.unreadCount > 0 }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(Screen.Home.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openChatWithUser(user: DiscoverUser) {
        coroutineScope.launch {
            val existing = latestChatThreads.firstOrNull { it.userId == user.id }
            val updated = if (existing == null) {
                val created = ChatThread(
                    userId = user.id,
                    userName = user.name,
                    username = user.username,
                    avatarIndex = user.avatarIndex,
                    isOnline = user.isOnline,
                    unreadCount = 0,
                    lastTimeLabel = "Abhi",
                    messages = emptyList()
                )
                listOf(created) + latestChatThreads
            } else if (existing.unreadCount > 0) {
                latestChatThreads.map {
                    if (it.userId == user.id) it.copy(unreadCount = 0) else it
                }
            } else {
                latestChatThreads
            }
            if (updated !== latestChatThreads) {
                userPreferences.saveChatThreads(updated)
            }
            navController.navigate(Screen.Chat.createRoute(user.id))
        }
    }

    fun openExistingThread(thread: ChatThread) {
        coroutineScope.launch {
            if (thread.unreadCount > 0) {
                val updated = latestChatThreads.map {
                    if (it.userId == thread.userId) it.copy(unreadCount = 0) else it
                }
                userPreferences.saveChatThreads(updated)
            }
            navController.navigate(Screen.Chat.createRoute(thread.userId))
        }
    }

    fun sendMessageAndAutoReply(userId: String, text: String) {
        coroutineScope.launch {
            val myMsg = ChatMessage(
                id = "msg_${System.currentTimeMillis()}",
                text = text,
                isFromMe = true,
                timestampLabel = "Abhi"
            )
            val targetBefore = latestChatThreads.firstOrNull { it.userId == userId } ?: return@launch
            val updatedTarget = targetBefore.copy(
                unreadCount = 0,
                lastTimeLabel = "Abhi",
                messages = targetBefore.messages + myMsg
            )
            val afterSend = listOf(updatedTarget) + latestChatThreads.filterNot { it.userId == userId }
            userPreferences.saveChatThreads(afterSend)

            delay(2000)

            val currentThreads = latestChatThreads
            val targetAfterDelay = currentThreads.firstOrNull { it.userId == userId } ?: return@launch
            val incomingCount = targetAfterDelay.messages.count { !it.isFromMe }
            val replyText = DummyData.autoReplies[incomingCount % DummyData.autoReplies.size]
            val autoReplyMsg = ChatMessage(
                id = "reply_${System.currentTimeMillis()}",
                text = replyText,
                isFromMe = false,
                timestampLabel = "Abhi"
            )
            val stillInSameChat = latestRoute == Screen.Chat.route && latestChatUserId == userId
            val updatedWithReply = targetAfterDelay.copy(
                unreadCount = if (stillInSameChat) 0 else targetAfterDelay.unreadCount + 1,
                lastTimeLabel = "Abhi",
                messages = targetAfterDelay.messages + autoReplyMsg
            )
            val afterReply = listOf(updatedWithReply) + currentThreads.filterNot { it.userId == userId }
            userPreferences.saveChatThreads(afterReply)
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onSendOtp = { phone ->
                    navController.navigate(Screen.Otp.createRoute(phone))
                },
                onGoogleLogin = {
                    navController.navigate(
                        Screen.ProfileSetup.createRoute(
                            phone = "",
                            method = "google",
                            edit = false
                        )
                    )
                },
                onGuestLogin = {
                    navController.navigate(
                        Screen.ProfileSetup.createRoute(
                            phone = "",
                            method = "guest",
                            edit = false
                        )
                    )
                }
            )
        }

        composable(
            route = Screen.Otp.route,
            arguments = listOf(
                navArgument("phone") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val phone = backStackEntry.arguments?.getString("phone").orEmpty()
            OtpScreen(
                phone = phone,
                onBack = { navController.popBackStack() },
                onOtpVerified = {
                    navController.navigate(
                        Screen.ProfileSetup.createRoute(
                            phone = phone,
                            method = "phone",
                            edit = false
                        )
                    )
                }
            )
        }

        composable(
            route = Screen.ProfileSetup.route,
            arguments = listOf(
                navArgument("phone") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("method") {
                    type = NavType.StringType
                    defaultValue = "phone"
                },
                navArgument("edit") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val phone = backStackEntry.arguments?.getString("phone").orEmpty()
            val method = backStackEntry.arguments?.getString("method") ?: "phone"
            val isEdit = backStackEntry.arguments?.getBoolean("edit") ?: false

            val initialSetupProfile = if (isEdit) {
                currentProfile
            } else {
                UserProfile(
                    phone = phone,
                    loginMethod = method,
                    name = if (method == "guest") "Guest Star" else "",
                    username = if (method == "guest") "guest_aura" else ""
                )
            }

            ProfileSetupScreen(
                initialProfile = initialSetupProfile,
                isEditMode = isEdit,
                onBack = { navController.popBackStack() },
                onSaveProfile = { name, username, bio, interests, avatarIndex ->
                    coroutineScope.launch {
                        userPreferences.saveProfile(
                            phone = if (isEdit) currentProfile.phone else phone,
                            loginMethod = if (isEdit) currentProfile.loginMethod else method,
                            name = name,
                            username = username,
                            bio = bio,
                            interests = interests,
                            avatarIndex = avatarIndex,
                            existingAuraId = if (isEdit) currentProfile.auraId else "AURA1001"
                        )
                        if (isEdit) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                profile = currentProfile,
                rooms = rooms,
                gridState = homeGridState,
                unreadMessagesCount = unreadChatsCount,
                onRefreshRooms = {
                    rooms = rooms.shuffled()
                },
                onRoomClick = { room ->
                    navController.navigate(Screen.Room.createRoute(room.id))
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
                },
                onOpenDiscover = {
                    navigateTopTab(Screen.Discover.route)
                },
                onOpenMessages = {
                    navigateTopTab(Screen.Messages.route)
                },
                onOpenProfile = {
                    navigateTopTab(Screen.Profile.route)
                }
            )
        }

        composable(Screen.Discover.route) {
            DiscoverScreen(
                users = DummyData.discoverUsers,
                rooms = rooms,
                followedUserIds = followedUserIds,
                gridState = discoverGridState,
                unreadMessagesCount = unreadChatsCount,
                onToggleFollow = { userId ->
                    coroutineScope.launch {
                        userPreferences.toggleFollowUser(userId)
                    }
                },
                onUserClick = { user ->
                    navController.navigate(Screen.UserProfileRoute.createRoute(user.id))
                },
                onRoomClick = { room ->
                    navController.navigate(Screen.Room.createRoute(room.id))
                },
                onHomeClick = {
                    navigateTopTab(Screen.Home.route)
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
                },
                onMessagesClick = {
                    navigateTopTab(Screen.Messages.route)
                },
                onProfileClick = {
                    navigateTopTab(Screen.Profile.route)
                }
            )
        }

        composable(Screen.Messages.route) {
            MessagesScreen(
                threads = chatThreads,
                listState = messagesListState,
                unreadMessagesCount = unreadChatsCount,
                onChatClick = { thread -> openExistingThread(thread) },
                onDeleteChat = { userId ->
                    coroutineScope.launch {
                        userPreferences.saveChatThreads(
                            latestChatThreads.filterNot { it.userId == userId }
                        )
                    }
                },
                onHomeClick = {
                    navigateTopTab(Screen.Home.route)
                },
                onDiscoverClick = {
                    navigateTopTab(Screen.Discover.route)
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
                },
                onProfileClick = {
                    navigateTopTab(Screen.Profile.route)
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                profile = currentProfile,
                themeMode = currentThemeMode,
                unreadMessagesCount = unreadChatsCount,
                onThemeModeChange = { newMode ->
                    coroutineScope.launch {
                        userPreferences.setThemeMode(newMode)
                    }
                },
                onHomeClick = {
                    navigateTopTab(Screen.Home.route)
                },
                onDiscoverClick = {
                    navigateTopTab(Screen.Discover.route)
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
                },
                onMessagesClick = {
                    navigateTopTab(Screen.Messages.route)
                },
                onEditProfile = {
                    navController.navigate(
                        Screen.ProfileSetup.createRoute(
                            phone = currentProfile.phone,
                            method = currentProfile.loginMethod,
                            edit = true
                        )
                    )
                },
                onLogout = {
                    coroutineScope.launch {
                        userPreferences.clearSession()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = Screen.Room.route,
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
            val selectedRoom = rooms.firstOrNull { it.id == roomId }
                ?: DummyData.initialLiveRooms.first()
            RoomScreen(
                room = selectedRoom,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.UserProfileRoute.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId").orEmpty()
            val user = DummyData.discoverUsers.firstOrNull { it.id == userId }
                ?: DummyData.discoverUsers.first()
            UserProfileScreen(
                user = user,
                isFollowing = followedUserIds.contains(user.id),
                onBack = { navController.popBackStack() },
                onToggleFollow = {
                    coroutineScope.launch {
                        userPreferences.toggleFollowUser(user.id)
                    }
                },
                onMessageClick = {
                    openChatWithUser(user)
                }
            )
        }

        composable(
            route = Screen.Chat.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId").orEmpty()
            val thread = chatThreads.firstOrNull { it.userId == userId }
                ?: DummyData.discoverUsers.firstOrNull { it.id == userId }?.let { user ->
                    ChatThread(
                        userId = user.id,
                        userName = user.name,
                        username = user.username,
                        avatarIndex = user.avatarIndex,
                        isOnline = user.isOnline,
                        unreadCount = 0,
                        lastTimeLabel = "Abhi",
                        messages = emptyList()
                    )
                }
                ?: DummyData.initialChatThreads.first()

            ChatScreen(
                thread = thread,
                onBack = { navController.popBackStack() },
                onSendMessage = { text ->
                    sendMessageAndAutoReply(userId = thread.userId, text = text)
                }
            )
        }
    }

    if (showCreateRoomSheet) {
        CreateRoomSheet(
            onDismiss = { showCreateRoomSheet = false },
            onStartRoom = { roomName, category ->
                val newRoomId = "user_room_${System.currentTimeMillis()}"
                val createdRoom = LiveRoom(
                    id = newRoomId,
                    name = roomName,
                    hostName = currentProfile.name.ifBlank { "Aura Host" },
                    hostUsername = currentProfile.username.ifBlank { "aura_host" },
                    category = category,
                    listenerCount = "1",
                    emoji = DummyData.emojiForCategory(category),
                    gradientIndex = (rooms.size + currentProfile.avatarIndex) % DummyData.roomCardGradients.size,
                    badge = "New",
                    hostAvatarIndex = currentProfile.avatarIndex,
                    isUserCreated = true
                )
                rooms = listOf(createdRoom) + rooms
                showCreateRoomSheet = false
                navController.navigate(Screen.Room.createRoute(newRoomId))
            }
        )
    }
}
