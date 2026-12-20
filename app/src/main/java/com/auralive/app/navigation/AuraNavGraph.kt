package com.auralive.app.navigation

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.DummyData
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.UserPreferences
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.CreateRoomSheet
import com.auralive.app.ui.screens.HomeScreen
import com.auralive.app.ui.screens.LoginScreen
import com.auralive.app.ui.screens.OtpScreen
import com.auralive.app.ui.screens.ProfileScreen
import com.auralive.app.ui.screens.ProfileSetupScreen
import com.auralive.app.ui.screens.RoomScreen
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

    data object Profile : Screen("profile")

    data object Room : Screen("room/{roomId}") {
        fun createRoute(roomId: String): String = "room/$roomId"
    }
}

@Composable
fun AuraNavGraph(
    userPreferences: UserPreferences,
    currentProfile: UserProfile,
    currentThemeMode: AppThemeMode
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val initialDestination = remember {
        if (currentProfile.isLoggedIn) Screen.Home.route else Screen.Login.route
    }

    // Hoisted state so Home scroll position and room list persist when switching between Home & Profile
    val homeGridState = rememberLazyGridState()
    var rooms by remember { mutableStateOf(DummyData.initialLiveRooms) }
    var showCreateRoomSheet by remember { mutableStateOf(false) }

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
                onRefreshRooms = {
                    rooms = rooms.shuffled()
                },
                onRoomClick = { room ->
                    navController.navigate(Screen.Room.createRoute(room.id))
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
                },
                onOpenProfile = {
                    navController.navigate(Screen.Profile.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                profile = currentProfile,
                themeMode = currentThemeMode,
                onThemeModeChange = { newMode ->
                    coroutineScope.launch {
                        userPreferences.setThemeMode(newMode)
                    }
                },
                onHomeClick = {
                    val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
                    if (!popped) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onOpenCreateRoom = {
                    showCreateRoomSheet = true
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
