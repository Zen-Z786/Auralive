package com.auralive.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraGradientColors
import com.auralive.app.ui.theme.AuraTheme

@Composable
fun LoginScreen(
    onSendOtp: (String) -> Unit,
    onGoogleLogin: () -> Unit,
    onGuestLogin: () -> Unit
) {
    val colors = AuraTheme.colors
    var phoneNumber by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun submitPhone() {
        focusManager.clearFocus()
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.length != 10) {
            errorMessage = "Sahi mobile number daalo"
        } else {
            errorMessage = null
            onSendOtp(digits)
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
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            AuraLogo(size = 104.dp)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Aura Live",
                style = MaterialTheme.typography.headlineLarge.merge(
                    TextStyle(
                        brush = Brush.horizontalGradient(AuraGradientColors)
                    )
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Live Voice Chat, Naye Dost Banao",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            GlassCard {
                Text(
                    text = "Mobile Number se Shuru Karo",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "10-digit Indian mobile number enter karo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                AuraInputField(
                    value = phoneNumber,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(10)
                        phoneNumber = filtered
                        if (errorMessage != null && filtered.length == 10) {
                            errorMessage = null
                        }
                    },
                    label = "Mobile Number",
                    placeholder = "9876543210",
                    isError = errorMessage != null,
                    errorText = errorMessage,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = colors.accentPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = colors.accentPurple.copy(alpha = if (colors.isDark) 0.24f else 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "+91",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submitPhone() }
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                AuraGradientButton(
                    text = "OTP Bhejo",
                    onClick = { submitPhone() }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colors.divider
                )
                Text(
                    text = "  ya phir  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colors.divider
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            AuraGlassButton(
                text = "Google Login",
                onClick = onGoogleLogin,
                borderColor = colors.accentPink.copy(alpha = 0.45f),
                contentColor = colors.textPrimary,
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(colors.googleBadgeBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = colors.googleBadgeText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AuraGlassButton(
                text = "Guest Login",
                onClick = onGuestLogin,
                borderColor = colors.accentOrange.copy(alpha = 0.45f),
                contentColor = colors.textPrimary,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = colors.accentOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Aage badhkar aap Aura Live ke community rules maante hain",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
