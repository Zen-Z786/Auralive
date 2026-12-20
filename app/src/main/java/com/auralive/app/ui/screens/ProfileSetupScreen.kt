package com.auralive.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.auralive.app.data.UserProfile
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraBgDeep
import com.auralive.app.ui.theme.AuraCardBorder
import com.auralive.app.ui.theme.AuraCardGlass
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTextPrimary
import com.auralive.app.ui.theme.AuraTextSecondary

private val InterestOptions = listOf(
    "Music",
    "Comedy",
    "Shayari",
    "Gaming",
    "Friendship",
    "Singing"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
    initialProfile: UserProfile,
    isEditMode: Boolean,
    onBack: (() -> Unit)?,
    onSaveProfile: (
        name: String,
        username: String,
        bio: String,
        interests: Set<String>,
        avatarIndex: Int
    ) -> Unit
) {
    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var username by remember(initialProfile) { mutableStateOf(initialProfile.username) }
    var bio by remember(initialProfile) { mutableStateOf(initialProfile.bio) }
    var selectedInterests by remember(initialProfile) {
        mutableStateOf(
            initialProfile.interests.ifEmpty { setOf("Music", "Friendship") }
        )
    }
    var avatarIndex by remember(initialProfile) { mutableIntStateOf(initialProfile.avatarIndex) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }

    fun submitProfile() {
        val cleanName = name.trim()
        val cleanUsername = username.trim().removePrefix("@").replace(" ", "")

        nameError = if (cleanName.isBlank()) "Apna naam daalo" else null
        usernameError = if (cleanUsername.length < 3) "Kam se kam 3 letters ka username daalo" else null

        if (nameError == null && usernameError == null) {
            onSaveProfile(
                cleanName,
                cleanUsername,
                bio.trim(),
                selectedInterests,
                avatarIndex
            )
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
                            .background(AuraCardGlass, CircleShape)
                            .border(1.dp, AuraCardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = AuraTextPrimary
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (onBack != null) 12.dp else 0.dp)
                ) {
                    Text(
                        text = if (isEditMode) "Profile Edit Karo" else "Apna Profile Banao",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AuraTextPrimary
                    )
                    Text(
                        text = "Voice rooms me apni pehchan set karo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuraTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(contentAlignment = Alignment.BottomEnd) {
                GradientRingAvatar(
                    name = name.ifBlank { "Aura Live" },
                    avatarIndex = avatarIndex,
                    size = 104.dp,
                    onClick = { avatarIndex = (avatarIndex + 1) % 6 }
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AuraHorizontalBrush)
                        .border(2.dp, AuraBgDeep, CircleShape)
                        .clickable { avatarIndex = (avatarIndex + 1) % 6 },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Change Avatar Style",
                        tint = AuraTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Avatar par tap karke style badlo",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraTextSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            GlassCard {
                AuraInputField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = "Naam",
                    placeholder = "Jaise: Aarav Sharma",
                    isError = nameError != null,
                    errorText = nameError,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = AuraPurple
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuraInputField(
                    value = username,
                    onValueChange = { input ->
                        username = input.removePrefix("@").replace(" ", "").lowercase()
                        if (usernameError != null) usernameError = null
                    },
                    label = "Username",
                    placeholder = "aarav_live",
                    isError = usernameError != null,
                    errorText = usernameError,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = null,
                            tint = AuraPink
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuraInputField(
                    value = bio,
                    onValueChange = { if (it.length <= 140) bio = it },
                    label = "Bio",
                    placeholder = "Music lover, late night shayari & voice rooms",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = AuraOrange
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Apne Interests Chuno",
                    style = MaterialTheme.typography.titleMedium,
                    color = AuraTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pasandida topics select karo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuraTextSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InterestOptions.forEach { interest ->
                        val isSelected = selectedInterests.contains(interest)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    selectedInterests = if (isSelected) {
                                        selectedInterests - interest
                                    } else {
                                        selectedInterests + interest
                                    }
                                },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) Color.Transparent else AuraCardGlass,
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, AuraCardBorder)
                            }
                        ) {
                            Box(
                                modifier = if (isSelected) {
                                    Modifier.background(
                                        brush = Brush.horizontalGradient(
                                            listOf(AuraPurple, AuraPink, AuraOrange)
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                } else {
                                    Modifier
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = AuraTextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = interest,
                                        color = AuraTextPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                AuraGradientButton(
                    text = "Profile Save Karo",
                    onClick = { submitProfile() }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
