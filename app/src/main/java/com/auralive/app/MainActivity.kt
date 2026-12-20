package com.auralive.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.auralive.app.data.UserPreferences
import com.auralive.app.navigation.AuraNavGraph
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.theme.AuraBgDeep
import com.auralive.app.ui.theme.AuraLiveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AuraBgDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AuraBgDeep.toArgb())
        )

        setContent {
            AuraLiveTheme {
                val userPreferences = remember { UserPreferences(applicationContext) }
                val profileState by userPreferences.userProfileFlow.collectAsState(initial = null)
                val profile = profileState

                if (profile == null) {
                    AuraBackground {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AuraLogo(size = 96.dp)
                        }
                    }
                } else {
                    AuraNavGraph(
                        userPreferences = userPreferences,
                        currentProfile = profile
                    )
                }
            }
        }
    }
}
