package com.auralive.app.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.auralive.app.data.RoomCatalog
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateRoomSheet(
    onDismiss: () -> Unit,
    onStartRoom: (
        roomName: String,
        category: String,
        gradientIndex: Int,
        hasPassword: Boolean,
        password: String,
        seatCount: Int
    ) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var roomName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RoomCatalog.createRoomCategories.first()) }
    var selectedGradientIndex by remember { mutableIntStateOf(0) }
    var isPasswordEnabled by remember { mutableStateOf(false) }
    var roomPassword by remember { mutableStateOf("") }
    var selectedSeatCount by remember { mutableIntStateOf(8) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun submitRoom() {
        val cleanName = roomName.trim()
        val cleanPass = roomPassword.trim()
        nameError = if (cleanName.isBlank()) runtimeStr("Enter room name", "रूम का नाम डालें") else null
        passwordError = if (isPasswordEnabled && cleanPass.length < 4) {
            runtimeStr(
                "Enter at least a 4-character password",
                "कम से कम 4 अक्षरों/अंकों का पासवर्ड डालें"
            )
        } else {
            null
        }
        if (nameError == null && passwordError == null) {
            onStartRoom(
                cleanName,
                selectedCategory,
                selectedGradientIndex,
                isPasswordEnabled,
                if (isPasswordEnabled) cleanPass else "",
                selectedSeatCount
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = appStr("Create Your Room", "अपना रूम बनाएं"),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = appStr(
                    "Start a live room and voice chat with friends",
                    "लाइव रूम शुरू करें और दोस्तों के साथ वॉइस चैट करें"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            AuraInputField(
                value = roomName,
                onValueChange = {
                    roomName = it
                    if (nameError != null) nameError = null
                },
                label = appStr("Room Name", "रूम का नाम"),
                placeholder = appStr("e.g. Midnight Music & Chill", "जैसे: मिडनाइट म्यूज़िक & मस्ती"),
                isError = nameError != null,
                errorText = nameError,
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = colors.accentPink
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitRoom() })
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Room Photo Gradient Selector
            Text(
                text = appStr("Choose Room Cover Gradient", "रूम कवर ग्रेडिएंट चुनें"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RoomCatalog.roomCardGradients.forEachIndexed { index, gradient ->
                    val isSelected = index == selectedGradientIndex
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(gradient))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) colors.textPrimary else colors.cardBorder,
                                shape = CircleShape
                            )
                            .clickable { selectedGradientIndex = index },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.onGradient,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Seat Count Selector: 8, 12, 16, 20
            Text(
                text = "Mic Seats",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(8, 12, 16, 20).forEach { count ->
                    val isSelected = selectedSeatCount == count
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedSeatCount = count },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Box(
                            modifier = if (isSelected) {
                                Modifier.background(AuraHorizontalBrush, RoundedCornerShape(14.dp))
                            } else {
                                Modifier
                            }.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count",
                                color = if (isSelected) colors.onGradient else colors.textPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selector
            Text(
                text = appStr("Choose Category", "श्रेणी चुनें"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomCatalog.createRoomCategories.forEach { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCategory = category },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color.Transparent else colors.statContainerBackground,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Box(
                            modifier = if (isSelected) {
                                Modifier.background(AuraHorizontalBrush, RoundedCornerShape(50))
                            } else {
                                Modifier
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.onGradient,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = category,
                                    color = if (isSelected) colors.onGradient else colors.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Password Toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.statContainerBackground,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accentPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Column {
                            Text(
                                text = appStr("Password Protected Room", "पासवर्ड वाला रूम"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = appStr(
                                    "Only people with the password can join",
                                    "केवल पासवर्ड वाले लोग ही जॉइन कर पाएं"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = isPasswordEnabled,
                        onCheckedChange = {
                            isPasswordEnabled = it
                            if (!it) passwordError = null
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onGradient,
                            checkedTrackColor = colors.accentPink
                        )
                    )
                }
            }

            AnimatedVisibility(visible = isPasswordEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    AuraInputField(
                        value = roomPassword,
                        onValueChange = {
                            roomPassword = it.take(12)
                            if (passwordError != null) passwordError = null
                        },
                        label = appStr("Room Password", "रूम पासवर्ड"),
                        placeholder = appStr("Enter 4+ digit password (e.g. 1234)", "4+ अक्षरों का पासवर्ड डालें (जैसे 1234)"),
                        isError = passwordError != null,
                        errorText = passwordError,
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accentOrange
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitRoom() })
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AuraGradientButton(
                text = appStr("Start Room", "रूम शुरू करें"),
                onClick = { submitRoom() },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = colors.onGradient,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
        }
    }
}
