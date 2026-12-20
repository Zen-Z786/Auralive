package com.auralive.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.auralive.app.data.DummyData
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateRoomSheet(
    onDismiss: () -> Unit,
    onStartRoom: (roomName: String, category: String) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var roomName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DummyData.createRoomCategories.first()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submitRoom() {
        val clean = roomName.trim()
        if (clean.isBlank()) {
            errorText = "Room ka naam daalo"
        } else {
            errorText = null
            onStartRoom(clean, selectedCategory)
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
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "Apna Room Banao",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Live room start karke doston ke saath voice chat karo",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            AuraInputField(
                value = roomName,
                onValueChange = {
                    roomName = it
                    if (errorText != null) errorText = null
                },
                label = "Room ka Naam",
                placeholder = "Jaise: Midnight Music & Masti",
                isError = errorText != null,
                errorText = errorText,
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

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Category Chuno",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DummyData.createRoomCategories.forEach { category ->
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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

            Spacer(modifier = Modifier.height(24.dp))

            AuraGradientButton(
                text = "Room Start Karo",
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
