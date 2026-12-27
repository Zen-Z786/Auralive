package com.auralive.app.ui.screens

import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.auralive.app.data.appStr
import com.auralive.app.data.runtimeStr
import com.auralive.app.auth.AuthResultState
import com.auralive.app.ui.components.AuraBackground
import com.auralive.app.ui.components.AuraGlassButton
import com.auralive.app.ui.components.AuraGradientButton
import com.auralive.app.ui.components.AuraInputField
import com.auralive.app.ui.components.AuraLogo
import com.auralive.app.ui.components.GlassCard
import com.auralive.app.ui.theme.AuraHorizontalBrush
import com.auralive.app.ui.theme.AuraPink
import com.auralive.app.ui.theme.AuraPurple
import com.auralive.app.ui.theme.AuraTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onAuthSuccess: suspend (
        email: String,
        displayName: String,
        method: String,
        isNewUser: Boolean
    ) -> String?
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val latestOnAuthSuccess by rememberUpdatedState(onAuthSuccess)

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var activeAuthMethod by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }
    var forgotError by remember { mutableStateOf<String?>(null) }
    var isSendingReset by remember { mutableStateOf(false) }

    val isEmailLoading = isSigningIn && activeAuthMethod == "email"
    val isGoogleLoading = isSigningIn && activeAuthMethod == "google"

    fun showErrorFeedback(message: String) {
        errorMessage = message
        coroutineScope.launch(Dispatchers.Main.immediate) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    suspend fun completeAuthOutcome(outcome: AuthResultState) {
        when (outcome) {
            is AuthResultState.Success -> {
                errorMessage = null
                val postAuthError = latestOnAuthSuccess(
                    outcome.email,
                    outcome.displayName,
                    outcome.method,
                    outcome.isNewUser
                )
                if (!postAuthError.isNullOrBlank()) {
                    showErrorFeedback(postAuthError)
                }
            }
            is AuthResultState.Cancelled -> {
                errorMessage = outcome.message
                if (outcome.message.isNotBlank()) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(outcome.message)
                }
            }
            is AuthResultState.Error -> {
                showErrorFeedback(outcome.message)
            }
        }
    }

    var isHandlingGoogleResult by remember { mutableStateOf(false) }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        if (isHandlingGoogleResult) return@rememberLauncherForActivityResult
        isHandlingGoogleResult = true
        isSigningIn = true
        activeAuthMethod = "google"
        coroutineScope.launch(Dispatchers.Main.immediate) {
            try {
                val result = AuthManager.handleGoogleSignInResult(
                    context = context,
                    resultCode = activityResult.resultCode,
                    data = activityResult.data
                )
                completeAuthOutcome(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val msg = t.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: runtimeStr("Google sign-in failed. Please try again.", "गूगल लॉगिन विफल हो गया, दोबारा प्रयास करें")
                showErrorFeedback(msg)
            } finally {
                isHandlingGoogleResult = false
                isSigningIn = false
                activeAuthMethod = null
            }
        }
    }

    fun submitEmailAuth() {
        if (isSigningIn) return
        focusManager.clearFocus()
        val cleanEmail = email.trim()
        val cleanPassword = password
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = runtimeStr("Enter a valid email address", "सही ईमेल पता डालें")
            infoMessage = null
            return
        }
        if (cleanPassword.length < 6) {
            errorMessage = runtimeStr(
                "Password must be at least 6 characters",
                "पासवर्ड कम से कम 6 अक्षरों का रखें"
            )
            infoMessage = null
            return
        }
        if (isSignUpMode && cleanPassword != confirmPassword) {
            errorMessage = runtimeStr("Passwords do not match", "दोनों पासवर्ड मेल नहीं खा रहे")
            infoMessage = null
            return
        }

        errorMessage = null
        infoMessage = null
        isSigningIn = true
        activeAuthMethod = "email"

        coroutineScope.launch(Dispatchers.Main.immediate) {
            try {
                val outcome = if (isSignUpMode) {
                    AuthManager.signUpWithEmail(context, cleanEmail, cleanPassword)
                } else {
                    AuthManager.signInWithEmail(context, cleanEmail, cleanPassword)
                }
                completeAuthOutcome(outcome)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val msg = t.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: runtimeStr("Sign-in failed. Please try again.", "लॉगिन विफल हो गया, दोबारा प्रयास करें")
                showErrorFeedback(msg)
            } finally {
                isSigningIn = false
                activeAuthMethod = null
            }
        }
    }

    fun startGoogleLogin() {
        if (isSigningIn) return
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        AuthManager.buildGoogleSignInIntent(context)
            .onSuccess { intent ->
                isSigningIn = true
                activeAuthMethod = "google"
                try {
                    googleLauncher.launch(intent)
                } catch (t: Throwable) {
                    isSigningIn = false
                    activeAuthMethod = null
                    val msg = t.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: runtimeStr("Could not launch Google sign-in", "गूगल लॉगिन खुल नहीं सका")
                    showErrorFeedback(msg)
                }
            }
            .onFailure { err ->
                isSigningIn = false
                activeAuthMethod = null
                showErrorFeedback(
                    err.message ?: runtimeStr(
                        "Could not start Google sign-in",
                        "गूगल लॉगिन शुरू नहीं हो सका"
                    )
                )
            }
    }

    val isBusy = isSigningIn

    AuraBackground {
        Box(modifier = Modifier.fillMaxSize()) {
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
            GlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // App Icon Card (matches reference centered square rounded logo)
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0B1024))
                            .border(1.2.dp, colors.cardBorder, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AuraLogo(size = 62.dp, includeWordmark = false)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Aura Live",
                        style = TextStyle(
                            brush = AuraHorizontalBrush,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isSignUpMode) {
                            appStr(
                                "Create your account to join voice rooms and meet friends.",
                                "वॉइस रूम से जुड़ने और नए दोस्त बनाने के लिए अकाउंट बनाएं।"
                            )
                        } else {
                            appStr(
                                "Log in to join live voice rooms, meet friends and enjoy.",
                                "लाइव वॉइस रूम से जुड़ने और दोस्तों से मिलने के लिए लॉगिन करें।"
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                AuraInputField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (errorMessage != null) errorMessage = null
                    },
                    label = appStr("Email address", "ईमेल पता"),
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
                    label = appStr("Password", "पासवर्ड"),
                    placeholder = appStr("At least 6 characters", "कम से कम 6 अक्षर"),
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
                                contentDescription = if (showPassword) {
                                    appStr("Hide password", "पासवर्ड छुपाएं")
                                } else {
                                    appStr("Show password", "पासवर्ड दिखाएं")
                                },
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
                            label = appStr("Confirm Password", "पासवर्ड कन्फर्म करें"),
                            placeholder = appStr("Re-enter password", "पासवर्ड दोबारा डालें"),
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
                            text = appStr("Forgot password?", "पासवर्ड भूल गए?"),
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

                Spacer(modifier = Modifier.height(16.dp))

                // Main Log in / Create Account gradient pill
                AuraGradientButton(
                    text = when {
                        isEmailLoading -> appStr("Please wait...", "रुकिए...")
                        isSignUpMode -> appStr("Create account", "अकाउंट बनाएं")
                        else -> appStr("Log in", "लॉगिन")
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

                Spacer(modifier = Modifier.height(18.dp))

                // OR Divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = colors.divider
                    )
                    Text(
                        text = "  OR  ",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = colors.divider
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // White Pill "Continue with Google" Button (matching reference screenshot)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !isBusy) { startGoogleLogin() },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AuraPurple
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_logo),
                                contentDescription = "Google",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isGoogleLoading) {
                                appStr("Signing in with Google...", "गूगल से लॉगिन हो रहा है...")
                            } else {
                                appStr("Continue with Google", "गूगल से जारी रखें")
                            },
                            color = Color(0xFF1F2937),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = colors.divider.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Outlined Pill: Create new account / Back to Log in
                AuraGlassButton(
                    text = if (isSignUpMode) {
                        appStr("Already have an account? Log in", "पहले से अकाउंट है? लॉगिन करें")
                    } else {
                        appStr("Create new account", "नया अकाउंट बनाएं")
                    },
                    onClick = {
                        if (!isBusy) {
                            isSignUpMode = !isSignUpMode
                            errorMessage = null
                            infoMessage = null
                        }
                    },
                    borderColor = AuraPink.copy(alpha = 0.75f),
                    contentColor = AuraPink
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = appStr(
                    "By continuing, you agree to the Aura Live community rules.",
                    "आगे बढ़कर आप ऑरा लाइव के कम्युनिटी नियमों से सहमत होते हैं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )
        }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
                    text = appStr("Reset Password", "पासवर्ड रीसेट"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = appStr(
                            "Enter your email address and we'll send you a password reset link.",
                            "अपना ईमेल पता डालें, उस पर पासवर्ड रीसेट लिंक भेजा जाएगा।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    AuraInputField(
                        value = forgotEmail,
                        onValueChange = {
                            forgotEmail = it
                            forgotError = null
                        },
                        label = appStr("Email Address", "ईमेल पता"),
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
                            forgotError = runtimeStr("Enter a valid email address", "सही ईमेल पता डालें")
                            return@TextButton
                        }
                        isSendingReset = true
                        coroutineScope.launch {
                            try {
                                AuthManager.sendPasswordReset(context, clean)
                                    .onSuccess { msg ->
                                        showForgotDialog = false
                                        errorMessage = null
                                        infoMessage = msg
                                    }
                                    .onFailure { err ->
                                        forgotError = err.message ?: runtimeStr(
                                            "Could not send reset link",
                                            "रीसेट लिंक नहीं भेजा जा सका"
                                        )
                                    }
                            } catch (ce: CancellationException) {
                                throw ce
                            } finally {
                                isSendingReset = false
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isSendingReset) {
                            appStr("Sending...", "भेज रहे हैं...")
                        } else {
                            appStr("Send Link", "लिंक भेजें")
                        },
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
                    Text(appStr("Cancel", "रद्द करें"), color = colors.textSecondary)
                }
            }
        )
    }
}
