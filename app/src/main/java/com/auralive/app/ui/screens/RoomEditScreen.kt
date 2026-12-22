package com.auralive.app.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auralive.app.data.CloudflareR2Uploader
import com.auralive.app.data.LiveRoom
import com.auralive.app.data.RoomCatalog
import java.io.File
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme
import com.auralive.app.utils.MomentImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomEditScreen(
    room: LiveRoom,
    onBack: () -> Unit,
    onSave: (
        name: String,
        photoPath: String?,
        gradientIndex: Int,
        announcement: String,
        category: String,
        language: String,
        seatCount: Int,
        hasPassword: Boolean,
        password: String,
        seatPermission: String,
        micPermission: String,
        isPrivateRoom: Boolean
    ) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var roomName by remember(room.id) { mutableStateOf(room.name) }
    var photoPath by remember(room.id) { mutableStateOf(room.photoPath) }
    var gradientIndex by remember(room.id) { mutableIntStateOf(room.gradientIndex) }
    var announcement by remember(room.id) { mutableStateOf(room.announcement) }
    var category by remember(room.id) { mutableStateOf(room.category) }
    var language by remember(room.id) { mutableStateOf(room.language) }
    var seatCount by remember(room.id) { mutableIntStateOf(room.seatCount) }
    var hasPassword by remember(room.id) { mutableStateOf(room.hasPassword) }
    var password by remember(room.id) { mutableStateOf(room.password) }
    var seatPermission by remember(room.id) { mutableStateOf(room.seatPermission) }
    var micPermission by remember(room.id) { mutableStateOf(room.micPermission) }
    var isPrivateRoom by remember(room.id) { mutableStateOf(room.isPrivateRoom) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "Gaana",
        "Baatcheet",
        "Khel",
        "Padhaai",
        "Music",
        "Comedy",
        "Shayari",
        "Gaming",
        "Friendship",
        "Singing"
    )
    val languages = listOf("Hindi", "Hinglish", "English", "Punjabi", "Urdu", "Bhojpuri")
    val seatOptions = listOf("Sab", "Sirf Bulaye Hue")
    val micOptions = listOf("Sab", "Sirf Owner/Admin ki Ijazat se")

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val res = CloudflareR2Uploader.uploadImageUri(
                    context = context,
                    uri = uri,
                    uid = room.ownerUid.ifBlank { room.uid },
                    userName = room.hostName.ifBlank { "host" },
                    folder = "room"
                )
                if (res != null) {
                    photoPath = res.urlOrPath
                    Toast.makeText(
                        context,
                        if (res.uploadedToR2) {
                            "Room cover upload ho gaya (${res.byteSize / 1024} KB WebP)"
                        } else {
                            res.message ?: "Room photo ready hai"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(context, "Photo load nahi ho payi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun submitSave() {
        val cleanName = roomName.trim()
        val cleanPass = password.trim()
        nameError = if (cleanName.isBlank()) "Room ka naam daalo" else null
        passwordError = if (hasPassword && cleanPass.length < 4) {
            "Kam se kam 4 digits/letters ka password daalo"
        } else {
            null
        }
        if (nameError == null && passwordError == null) {
            onSave(
                cleanName,
                photoPath,
                gradientIndex,
                announcement.trim(),
                category,
                language,
                seatCount,
                hasPassword,
                cleanPass,
                seatPermission,
                micPermission,
                isPrivateRoom
            )
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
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
                        .border(1.dp, colors.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Room Edit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Room Photo
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Room Photo Badalna",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RoomCirclePhoto(
                            photoPath = photoPath,
                            gradientIndex = gradientIndex,
                            emoji = RoomCatalog.emojiForCategory(category),
                            size = 70.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.statContainerBackground,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = colors.accentPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Gallery se Photo Chuno",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RoomCatalog.roomCardGradients.forEachIndexed { idx, grad ->
                                    val isSelected = photoPath == null && gradientIndex == idx
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(grad))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) colors.textPrimary else colors.cardBorder,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                photoPath = null
                                                gradientIndex = idx
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Room Name & Welcome Announcement
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Room ki Jaankari",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AuraInputField(
                        value = roomName,
                        onValueChange = {
                            roomName = it
                            nameError = null
                        },
                        label = "Room ka Naam",
                        placeholder = "Room ka naam likho",
                        isError = nameError != null,
                        errorText = nameError
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AuraInputField(
                        value = announcement,
                        onValueChange = { announcement = it },
                        label = "Room ki Ghoshna / Welcome Message",
                        placeholder = "Room chat me sabse upar dikhne wala message likho...",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )
                }

                // 3. Category & Language
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Category Chuno",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            RoomEditOptionPill(
                                label = cat,
                                selected = cat == category,
                                onClick = { category = cat }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Room ki Bhasha",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { lang ->
                            RoomEditOptionPill(
                                label = lang,
                                selected = lang == language,
                                onClick = { language = lang }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Room Seats (8 / 12 / 16 / 20)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(8, 12, 16, 20).forEach { count ->
                            RoomEditOptionPill(
                                label = "$count Seats",
                                selected = seatCount == count,
                                onClick = { seatCount = count }
                            )
                        }
                    }
                }

                // 4. Lock + Private Room + Seat & Mic Permissions
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private Room",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "System recommendation me nahi dikhega",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = isPrivateRoom,
                            onCheckedChange = { isPrivateRoom = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onGradient,
                                checkedTrackColor = colors.accentPink
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Room Lock (Password)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = hasPassword,
                            onCheckedChange = {
                                hasPassword = it
                                if (!it) passwordError = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onGradient,
                                checkedTrackColor = colors.accentPink
                            )
                        )
                    }

                    AnimatedVisibility(visible = hasPassword) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuraInputField(
                                value = password,
                                onValueChange = {
                                    password = it.take(12)
                                    passwordError = null
                                },
                                label = "Room Password",
                                placeholder = "Password likho",
                                isError = passwordError != null,
                                errorText = passwordError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Seat par kaun baith sakta hai",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        seatOptions.forEach { opt ->
                            RoomEditOptionPill(
                                label = opt,
                                selected = opt == seatPermission,
                                onClick = { seatPermission = opt }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Mic kaun on kar sakta hai",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        micOptions.forEach { opt ->
                            RoomEditOptionPill(
                                label = opt,
                                selected = opt == micPermission,
                                onClick = { micPermission = opt }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AuraGradientButton(
                text = "Save",
                onClick = { submitSave() },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onGradient,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun RoomCirclePhoto(
    photoPath: String?,
    gradientIndex: Int,
    emoji: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val gradientColors = RoomCatalog.roomCardGradients[
        gradientIndex.mod(RoomCatalog.roomCardGradients.size)
    ]

    val loadedBitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = photoPath?.let { path ->
            withContext(Dispatchers.IO) { MomentImageHelper.loadBitmapFromPath(path) }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors))
            .border(1.5.dp, colors.onGradient.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val isRemoteUrl = !photoPath.isNullOrBlank() && (photoPath.startsWith("http://") || photoPath.startsWith("https://"))
        val bmp = loadedBitmap
        if (isRemoteUrl) {
            AsyncImage(
                model = photoPath,
                contentDescription = "Room Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Room Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = "Room Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = emoji,
                fontSize = (size.value * 0.48f).sp
            )
        }
    }
}

@Composable
private fun RoomEditOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) Color.Transparent else colors.statContainerBackground,
        border = if (selected) null else BorderStroke(1.dp, colors.cardBorder)
    ) {
        Box(
            modifier = if (selected) {
                Modifier.background(AuraHorizontalBrush, RoundedCornerShape(50))
            } else {
                Modifier
            }
        ) {
            Text(
                text = label,
                color = if (selected) colors.onGradient else colors.textPrimary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}
