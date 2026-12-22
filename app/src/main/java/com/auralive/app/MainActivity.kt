package com.auralive.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auralive.app.data.AppLanguage
import com.auralive.app.data.AppLanguageHolder
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.UserPreferences
import com.auralive.app.navigation.AuraNavGraph
import com.auralive.app.room.FloatingRoomBridge
import com.auralive.app.service.RoomFloatingService
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.theme.AuraLiveTheme
import com.auralive.app.ui.theme.isThemeDark

class MainActivity : ComponentActivity() {

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val userPreferences = remember { UserPreferences(applicationContext) }
            val profileState by userPreferences.userProfileFlow.collectAsState(initial = null)
            val themeModeState by userPreferences.themeModeFlow.collectAsState(initial = null)
            val appLanguageState by userPreferences.appLanguageFlow.collectAsState(initial = null)
            val followedIdsState by userPreferences.followedUserIdsFlow.collectAsState(initial = null)
            val chatThreadsState by userPreferences.chatThreadsFlow.collectAsState(initial = null)
            val roomModerationState by userPreferences.roomModerationFlow.collectAsState(initial = null)
            val walletHistoryState by userPreferences.walletHistoryFlow.collectAsState(initial = null)
            val backpackIdsState by userPreferences.backpackItemIdsFlow.collectAsState(initial = null)
            val agencyStateLoaded by userPreferences.agencyStateFlow.collectAsState(initial = null)
            val appSettingsLoaded by userPreferences.appSettingsFlow.collectAsState(initial = null)
            val feedbackListLoaded by userPreferences.feedbackListFlow.collectAsState(initial = null)
            val savedRoomsLoaded by userPreferences.savedRoomsFlow.collectAsState(initial = null)

            val activeThemeMode = themeModeState ?: AppThemeMode.SYSTEM
            val activeLanguage = appLanguageState ?: AppLanguage.ENGLISH
            AppLanguageHolder.current = activeLanguage
            val isDark = isThemeDark(activeThemeMode)

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    }
                )
            }

            AuraLiveTheme(themeMode = activeThemeMode, language = activeLanguage) {
                val profile = profileState
                val followedIds = followedIdsState
                val chatThreads = chatThreadsState
                val roomModerationMap = roomModerationState
                val walletHistory = walletHistoryState
                val backpackIds = backpackIdsState
                val agencyState = agencyStateLoaded
                val appSettings = appSettingsLoaded
                val feedbackList = feedbackListLoaded
                val savedRooms = savedRoomsLoaded
                if (profile == null || themeModeState == null || appLanguageState == null || followedIds == null || chatThreads == null || roomModerationMap == null || walletHistory == null || backpackIds == null || agencyState == null || appSettings == null || feedbackList == null || savedRooms == null) {
                    AuraBackground {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AuraLogo(size = 156.dp, includeWordmark = true)
                        }
                    }
                } else {
                    AuraNavGraph(
                        userPreferences = userPreferences,
                        currentProfile = profile,
                        currentThemeMode = activeThemeMode,
                        currentLanguage = activeLanguage,
                        followedUserIds = followedIds,
                        chatThreads = chatThreads,
                        roomModerationMap = roomModerationMap,
                        walletHistory = walletHistory,
                        backpackItemIds = backpackIds,
                        agencyState = agencyState,
                        appSettings = appSettings,
                        feedbackList = feedbackList,
                        savedRooms = savedRooms
                    )
                }
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(RoomFloatingService.EXTRA_OPEN_ROOM, false) == true) {
            FloatingRoomBridge.requestOpenRoom()
        }
    }
}
