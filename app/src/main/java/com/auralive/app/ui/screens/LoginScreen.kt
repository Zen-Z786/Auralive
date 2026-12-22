package com.auralive.app.ui.screens

import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.auralive.app.R
import com.auralive.app.auth.AuthManager
import com.auralive.app.auth.AuthResultState
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onAuthSuccess: (
        email: String,
        displayName: String,
        method: String,
        isNewUser: Boolean
    ) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }
    var forgotError by remember { mutableStateOf<String?>(null) }
    var isSendingReset by remember { mutableStateOf(false) }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        coroutineScope.launch {
            isGoogleLoading = true
            when (val result = AuthManager.handleGoogleSignInResult(context, activityResult.data)) {
                is AuthResultState.Success -> {
                    isGoogleLoading = false
                    errorMessage = null
                    onAuthSuccess(result.email, result.displayName, result.method, result.isNewUser)
                }
                is AuthResultState.Error -> {
                    isGoogleLoading = false
                    errorMessage = result.message
                }
            }
        }
    }

    fun submitEmailAuth() {
        focusManager.clearFocus()
        val cleanEmail = email.trim()
        val cleanPassword = password
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = "Sahi email address daalo"
            infoMessage = null
            return
        }
        if (cleanPassword.length < 6) {
            errorMessage = "Password kam se kam 6 akshar ka rakho"
            infoMessage = null
            return
        }
        if (isSignUpMode && cleanPassword != confirmPassword) {
            errorMessage = "Dono password match nahi kar rahe"
            infoMessage = null
            return
        }

        errorMessage = null
        infoMessage = null
        isEmailLoading = true

        coroutineScope.launch {
            val outcome = if (isSignUpMode) {
                AuthManager.signUpWithEmail(context, cleanEmail, cleanPassword)
            } else {
                AuthManager.signInWithEmail(context, cleanEmail, cleanPassword)
            }
            isEmailLoading = false
            when (outcome) {
                is AuthResultState.Success -> {
                    onAuthSuccess(outcome.email, outcome.displayName, outcome.method, outcome.isNewUser)
                }
                is AuthResultState.Error -> {
                    errorMessage = outcome.message
                }
            }
        }
    }

    fun startGoogleLogin() {
        if (isEmailLoading || isGoogleLoading) return
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        AuthManager.buildGoogleSignInIntent(context)
            .onSuccess { intent ->
                isGoogleLoading = true
                googleLauncher.launch(intent)
            }
            .onFailure { err ->
                errorMessage = err.message ?: "Google login start nahi ho saka"
            }
    }

    val isBusy = isEmailLoading || isGoogleLoading

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            AuraLogo(size = 152.dp, includeWordmark = true)

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Live Voice Chat, Naye Dost Banao",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = colors.inputBackground,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuthModeTab(
                        label = "Login",
                        selected = !isSignUpMode,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!isBusy) {
                                isSignUpMode = false
                                errorMessage = null
                                infoMessage = null
                            }
                        }
                    )
                    AuthModeTab(
                        label = "Sign Up",
                        selected = isSignUpMode,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!isBusy) {
                                isSignUpMode = true
                                errorMessage = null
                                infoMessage = null
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (isSignUpMode) "Naya Account Banao" else "Email se Login Karo",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isSignUpMode) {
                        "Apne email aur password se Aura Live join karo"
                    } else {
                        "Apne registered email aur password se aage badho"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                AuraInputField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (errorMessage != null) errorMessage = null
                    },
                    label = "Email Address",
                    placeholder = "name@example.com",
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = colors.accentPink,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                AuraInputField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (errorMessage != null) errorMessage = null
                    },
                    label = "Password",
                    placeholder = "Kam se kam 6 akshar",
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accentPurple,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingContent = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (showPassword) "Password chhupao" else "Password dikhao",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isSignUpMode) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        onDone = { submitEmailAuth() }
                    )
                )

                AnimatedVisibility(visible = isSignUpMode) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        AuraInputField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                if (errorMessage != null) errorMessage = null
                            },
                            label = "Confirm Password",
                            placeholder = "Password dobara daalo",
                            visualTransformation = if (showConfirmPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = colors.accentOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            trailingContent = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitEmailAuth() }
                            )
                        )
                    }
                }

                if (!isSignUpMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "Password bhool gaye?",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentPink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isBusy) {
                                    forgotEmail = email.trim()
                                    forgotError = null
                                    showForgotDialog = true
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.error
                    )
                }

                if (!infoMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = infoMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.accentCyan
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                AuraGradientButton(
                    text = when {
                        isEmailLoading -> "Rukiye..."
                        isSignUpMode -> "Account Banao"
                        else -> "Login Karo"
                    },
                    enabled = !isBusy,
                    onClick = { submitEmailAuth() },
                    leadingIcon = if (isEmailLoading) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.onGradient
                            )
                        }
                    } else null
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                text = if (isGoogleLoading) "Google Login ho raha hai..." else "Google se Login Karo",
                onClick = { startGoogleLogin() },
                borderColor = colors.accentPink.copy(alpha = 0.45f),
                contentColor = colors.textPrimary,
                leadingIcon = {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.accentPink
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(colors.googleBadgeBackground, CircleShape)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_logo),
                                contentDescription = "Google",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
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

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingReset) showForgotDialog = false
            },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = "Password Reset",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Apna email address daalo, uspar password reset link bheja jayega.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    AuraInputField(
                        value = forgotEmail,
                        onValueChange = {
                            forgotEmail = it
                            forgotError = null
                        },
                        label = "Email Address",
                        placeholder = "name@example.com",
                        isError = forgotError != null,
                        errorText = forgotError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSendingReset,
                    onClick = {
                        val clean = forgotEmail.trim()
                        if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
                            forgotError = "Sahi email address daalo"
                            return@TextButton
                        }
                        isSendingReset = true
                        coroutineScope.launch {
                            AuthManager.sendPasswordReset(context, clean)
                                .onSuccess { msg ->
                                    isSendingReset = false
                                    showForgotDialog = false
                                    errorMessage = null
                                    infoMessage = msg
                                }
                                .onFailure { err ->
                                    isSendingReset = false
                                    forgotError = err.message ?: "Reset link nahi bheja ja saka"
                                }
                        }
                    }
                ) {
                    Text(
                        text = if (isSendingReset) "Bhej rahe hain..." else "Link Bhejo",
                        color = colors.accentPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSendingReset,
                    onClick = { showForgotDialog = false }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (selected) {
                    Modifier.background(brush = AuraHorizontalBrush)
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colors.onGradient else colors.textSecondary
        )
    }
}
