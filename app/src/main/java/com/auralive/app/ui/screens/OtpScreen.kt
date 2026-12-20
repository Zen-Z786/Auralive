package com.auralive.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.AuraTagPill
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraBgElevated
import com.auralive.app.ui.theme.AuraCardBorder
import com.auralive.app.ui.theme.AuraCardGlass
import com.auralive.app.ui.theme.AuraCyan
import com.auralive.app.ui.theme.AuraError
import com.auralive.app.ui.theme.AuraOrange
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraTextPrimary
import com.auralive.app.ui.theme.AuraTextSecondary

private const val DEMO_OTP = "1234"

@Composable
fun OtpScreen(
    phone: String,
    onBack: () -> Unit,
    onOtpVerified: () -> Unit
) {
    var otpValue by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun verifyOtp() {
        focusManager.clearFocus()
        if (otpValue == DEMO_OTP) {
            errorMessage = null
            onOtpVerified()
        } else {
            errorMessage = "OTP galat hai"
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
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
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

            Spacer(modifier = Modifier.height(18.dp))

            AuraLogo(size = 80.dp)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "OTP Verify Karo",
                style = MaterialTheme.typography.headlineMedium,
                color = AuraTextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "+91 $phone par 4-digit OTP bheja gaya hai",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            AuraTagPill(
                text = "Demo OTP: 1234",
                accentColor = AuraCyan
            )

            Spacer(modifier = Modifier.height(24.dp))

            GlassCard {
                Text(
                    text = "4-Digit Code Daalo",
                    style = MaterialTheme.typography.titleMedium,
                    color = AuraTextPrimary
                )

                Spacer(modifier = Modifier.height(18.dp))

                BasicTextField(
                    value = otpValue,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(4)
                        otpValue = digits
                        if (errorMessage != null) {
                            errorMessage = null
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { verifyOtp() }
                    ),
                    cursorBrush = SolidColor(AuraOrange),
                    decorationBox = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                        ) {
                            repeat(4) { index ->
                                val char = otpValue.getOrNull(index)?.toString() ?: ""
                                val isFocused = otpValue.length == index ||
                                    (otpValue.length == 4 && index == 3)
                                val borderColor = when {
                                    errorMessage != null -> AuraError
                                    isFocused -> AuraPink
                                    char.isNotEmpty() -> AuraOrange.copy(alpha = 0.7f)
                                    else -> AuraCardBorder
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 64.dp)
                                        .background(
                                            color = AuraBgElevated.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .border(
                                            width = if (isFocused) 1.8.dp else 1.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (char.isEmpty()) "•" else char,
                                        color = if (char.isEmpty()) AuraTextSecondary.copy(alpha = 0.45f) else AuraTextPrimary,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = errorMessage!!,
                        color = AuraError,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                AuraGradientButton(
                    text = "OTP Verify Karo",
                    onClick = { verifyOtp() }
                )

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = {
                        otpValue = DEMO_OTP
                        errorMessage = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Demo OTP: 1234 auto-fill karo",
                        color = AuraCyan,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
