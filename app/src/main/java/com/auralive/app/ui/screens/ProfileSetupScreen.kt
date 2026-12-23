package com.auralive.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.UserProfile
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.components.GradientRingAvatar
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.launch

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
        bio: String,
        interests: Set<String>,
        avatarIndex: Int,
        avatarUrl: String
    ) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var bio by remember(initialProfile) { mutableStateOf(initialProfile.bio) }
    var selectedInterests by remember(initialProfile) {
        mutableStateOf(
            initialProfile.interests.ifEmpty { setOf("Music", "Friendship") }
        )
    }
    var avatarIndex by remember(initialProfile) { mutableIntStateOf(initialProfile.avatarIndex) }
    var avatarUrl by remember(initialProfile) { mutableStateOf(initialProfile.avatarUrl) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingPhoto = true
            coroutineScope.launch {
                val res = CloudflareR2Uploader.uploadImageUri(
                    context = context,
                    uri = uri,
                    uid = initialProfile.uid.ifBlank { com.auralive.app.auth.AuthManager.currentAuthUid() },
                    userName = name.ifBlank { initialProfile.name }.ifBlank { "user" },
                    folder = "avatar"
                )
                isUploadingPhoto = false
                if (res != null) {
                    avatarUrl = res.urlOrPath
                    Toast.makeText(
                        context,
                        if (res.uploadedToR2) {
                            runtimeStr(
                                "Avatar uploaded (${res.byteSize / 1024} KB WebP)",
                                "डीपी अपलोड हो गई (${res.byteSize / 1024} KB WebP)"
                            )
                        } else {
                            res.message ?: runtimeStr("Photo ready in WebP", "फोटो WebP में तैयार है")
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        runtimeStr("Could not load photo", "फोटो लोड नहीं हो सकी"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun submitProfile() {
        val cleanName = name.trim()
        nameError = if (cleanName.isBlank()) runtimeStr("Enter your name", "अपना नाम डालें") else null
        if (nameError == null) {
            onSaveProfile(
                cleanName,
                bio.trim(),
                selectedInterests,
                avatarIndex,
                avatarUrl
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
                            .background(colors.cardBackground, CircleShape)
                            .border(1.dp, colors.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (onBack != null) 12.dp else 0.dp)
                ) {
                    Text(
                        text = if (isEditMode) {
                            appStr("Edit Profile", "प्रोफ़ाइल एडिट करें")
                        } else {
                            appStr("Create Your Profile", "अपना प्रोफ़ाइल बनाएं")
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = appStr(
                            "Set up your identity in voice rooms",
                            "वॉइस रूम्स में अपनी पहचान सेट करें"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(contentAlignment = Alignment.BottomEnd) {
                GradientRingAvatar(
                    name = name.ifBlank { "Aura Live" },
                    avatarIndex = avatarIndex,
                    size = 104.dp,
                    avatarUrl = avatarUrl,
                    onClick = {
                        if (!isUploadingPhoto) {
                            avatarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AuraHorizontalBrush)
                        .border(2.dp, colors.background, CircleShape)
                        .clickable(enabled = !isUploadingPhoto) {
                            if (avatarUrl.isBlank()) {
                                avatarIndex = (avatarIndex + 1) % 6
                            } else {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.onGradient
                        )
                    } else {
                        Icon(
                            imageVector = if (avatarUrl.isBlank()) Icons.Rounded.AutoAwesome else Icons.Rounded.Edit,
                            contentDescription = "Change Photo",
                            tint = colors.onGradient,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = !isUploadingPhoto) {
                        avatarPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                shape = RoundedCornerShape(50),
                color = colors.statContainerBackground,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.accentPink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isUploadingPhoto) {
                            appStr("Uploading...", "अपलोड हो रहा है...")
                        } else {
                            appStr("Choose Photo from Gallery", "गैलरी से फोटो चुनें")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (avatarUrl.isBlank()) {
                Text(
                    text = appStr("Tap photo or sparkle icon to customize", "फोटो या स्पार्कल आइकन पर टैप करें"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            } else {
                Text(
                    text = appStr("Use initials avatar instead", "इनिशियल अवतार लगाएं"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentPink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { avatarUrl = "" }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            GlassCard {
                AuraInputField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = appStr("Name", "नाम"),
                    placeholder = appStr("e.g. Aarav Sharma", "जैसे: आरव शर्मा"),
                    isError = nameError != null,
                    errorText = nameError,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = colors.accentPurple
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuraInputField(
                    value = bio,
                    onValueChange = { if (it.length <= 140) bio = it },
                    label = appStr("Bio", "बायो"),
                    placeholder = appStr(
                        "Music lover, late night poetry & voice rooms",
                        "संगीत प्रेमी, शायरी और वॉइस रूम्स"
                    ),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.accentOrange
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = appStr("Choose Your Interests", "अपनी रुचियां चुनें"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appStr("Select your favorite topics", "पसंदीदा विषय चुनें"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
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
                            color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, colors.cardBorder)
                            }
                        ) {
                            Box(
                                modifier = if (isSelected) {
                                    Modifier.background(
                                        brush = AuraHorizontalBrush,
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
                                            tint = colors.onGradient,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = interest,
                                        color = if (isSelected) colors.onGradient else colors.textPrimary,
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
                    text = appStr("Save Profile", "प्रोफ़ाइल सेव करें"),
                    onClick = { submitProfile() }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
