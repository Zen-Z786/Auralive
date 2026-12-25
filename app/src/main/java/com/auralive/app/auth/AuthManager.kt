@file:Suppress("DEPRECATION")

package com.auralive.app.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.auralive.app.data.FirebaseRoomRepository
import com.auralive.app.data.runtimeStr
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

data class AuthUserState(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val isSignedIn: Boolean = false
)

sealed class AuthResultState {
    data class Success(
        val email: String,
        val displayName: String,
        val method: String,
        val isNewUser: Boolean,
        val photoUrl: String = ""
    ) : AuthResultState()

    data class Cancelled(val message: String) : AuthResultState()

    data class Error(val message: String) : AuthResultState()
}

object AuthManager {

    private const val TAG = "AuraAuth"
    private const val AUTH_TIMEOUT_MS = 20_000L

    private val _authState = MutableStateFlow(AuthUserState())
    val authState: StateFlow<AuthUserState> = _authState.asStateFlow()

    @Volatile
    private var listenerRegistered = false

    private fun snapshotOf(user: FirebaseUser?): AuthUserState {
        return if (user == null) {
            AuthUserState()
        } else {
            AuthUserState(
                uid = user.uid,
                email = user.email.orEmpty().trim(),
                displayName = user.displayName.orEmpty().trim(),
                photoUrl = user.photoUrl?.toString().orEmpty().trim(),
                isSignedIn = user.uid.isNotBlank()
            )
        }
    }

    private fun syncAuthState(user: FirebaseUser?) {
        _authState.value = snapshotOf(user)
    }

    fun ensureAuthListener(context: Context) {
        if (!isFirebaseConfigured(context)) return
        val auth = FirebaseAuth.getInstance()
        syncAuthState(auth.currentUser)
        if (listenerRegistered) return
        synchronized(this) {
            if (listenerRegistered) return
            auth.addAuthStateListener { firebaseAuth ->
                syncAuthState(firebaseAuth.currentUser)
            }
            listenerRegistered = true
        }
    }

    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(context) != null
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    suspend fun signInWithEmail(
        context: Context,
        email: String,
        password: String
    ): AuthResultState {
        if (!isFirebaseConfigured(context)) {
            return AuthResultState.Error(
                runtimeStr(
                    "Firebase setup incomplete: add SHA-1 in Firebase and update app/google-services.json",
                    "फ़ायरबेस सेटअप अधूरा है: SHA-1 जोड़कर app/google-services.json लगाएं"
                )
            )
        }
        ensureAuthListener(context)
        return try {
            val result = withTimeout(AUTH_TIMEOUT_MS) {
                FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(email.trim(), password)
                    .await()
            }
            val user = result.user
            syncAuthState(user)
            val resolvedEmail = user?.email?.ifBlank { email.trim() } ?: email.trim()
            val resolvedName = user?.displayName.orEmpty().trim()
            val resolvedPhoto = user?.photoUrl?.toString().orEmpty().trim()
            val isNew = result.additionalUserInfo?.isNewUser ?: resolvedName.isBlank()
            AuthResultState.Success(
                email = resolvedEmail,
                displayName = resolvedName,
                method = "email",
                isNewUser = isNew,
                photoUrl = resolvedPhoto
            )
        } catch (_: TimeoutCancellationException) {
            AuthResultState.Error(
                runtimeStr(
                    "Sign-in timed out. Please check your internet and try again.",
                    "लॉगिन में समय ज़्यादा लगा, इंटरनेट जांचकर दोबारा प्रयास करें।"
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AuthResultState.Error(mapFirebaseError(e))
        }
    }

    suspend fun signUpWithEmail(
        context: Context,
        email: String,
        password: String
    ): AuthResultState {
        if (!isFirebaseConfigured(context)) {
            return AuthResultState.Error(
                runtimeStr(
                    "Firebase setup incomplete: add SHA-1 in Firebase and update app/google-services.json",
                    "फ़ायरबेस सेटअप अधूरा है: SHA-1 जोड़कर app/google-services.json लगाएं"
                )
            )
        }
        ensureAuthListener(context)
        return try {
            val result = withTimeout(AUTH_TIMEOUT_MS) {
                FirebaseAuth.getInstance()
                    .createUserWithEmailAndPassword(email.trim(), password)
                    .await()
            }
            val user = result.user
            syncAuthState(user)
            val resolvedEmail = user?.email?.ifBlank { email.trim() } ?: email.trim()
            AuthResultState.Success(
                email = resolvedEmail,
                displayName = user?.displayName.orEmpty().trim(),
                method = "email",
                isNewUser = true
            )
        } catch (_: TimeoutCancellationException) {
            AuthResultState.Error(
                runtimeStr(
                    "Sign-up timed out. Please check your internet and try again.",
                    "साइन अप में समय ज़्यादा लगा, इंटरनेट जांचकर दोबारा प्रयास करें।"
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AuthResultState.Error(mapFirebaseError(e))
        }
    }

    suspend fun sendPasswordReset(
        context: Context,
        email: String
    ): Result<String> {
        if (!isFirebaseConfigured(context)) {
            return Result.failure(
                IllegalStateException(
                    runtimeStr(
                        "Firebase setup incomplete: add app/google-services.json",
                        "फ़ायरबेस सेटअप अधूरा है: app/google-services.json जोड़ें"
                    )
                )
            )
        }
        return try {
            FirebaseAuth.getInstance()
                .sendPasswordResetEmail(email.trim())
                .await()
            Result.success(
                runtimeStr(
                    "Password reset link sent to ${email.trim()}",
                    "पासवर्ड रीसेट लिंक ${email.trim()} पर भेज दिया गया है"
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseError(e)))
        }
    }

    fun buildGoogleSignInIntent(context: Context): Result<Intent> {
        if (!isFirebaseConfigured(context)) {
            return Result.failure(
                IllegalStateException(
                    runtimeStr(
                        "Firebase setup incomplete: add SHA-1 and app/google-services.json",
                        "फ़ायरबेस सेटअप अधूरा है: पहले SHA-1 और google-services.json जोड़ें"
                    )
                )
            )
        }
        val webClientId = resolveWebClientId(context)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    runtimeStr(
                        "Enable Google Sign-In in Firebase and update google-services.json",
                        "गूगल साइन-इन के लिए फ़ायरबेस में Google प्रोवाइडर चालू करके नई google-services.json लगाएं"
                    )
                )
            )
        }
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(context, options)
        return Result.success(client.signInIntent)
    }

    suspend fun handleGoogleSignInResult(
        context: Context,
        resultCode: Int,
        data: Intent?
    ): AuthResultState {
        if (!isFirebaseConfigured(context)) {
            Log.e(TAG, "GoogleSignIn aborted: Firebase not configured")
            return AuthResultState.Error(
                runtimeStr("Firebase is not configured", "फ़ायरबेस कॉन्फ़िगर नहीं है")
            )
        }
        ensureAuthListener(context)
        Log.d(TAG, "handleGoogleSignInResult: resultCode=$resultCode hasData=${data != null}")
        if (data == null && resultCode != Activity.RESULT_OK) {
            Log.w(TAG, "GoogleSignIn cancelled by user (resultCode=$resultCode, data=null)")
            return AuthResultState.Cancelled(
                runtimeStr("Google sign-in cancelled", "गूगल लॉगिन रद्द किया गया")
            )
        }
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken.isNullOrBlank()) {
                Log.e(TAG, "GoogleSignIn failed: missing idToken (resultCode=$resultCode)")
                return AuthResultState.Error(
                    runtimeStr(
                        "Missing Google ID token. Check SHA-1 and Web Client ID.",
                        "गूगल टोकन नहीं मिला, SHA-1 और वेब क्लाइंट आईडी जांचें"
                    )
                )
            }
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = withTimeout(AUTH_TIMEOUT_MS) {
                FirebaseAuth.getInstance()
                    .signInWithCredential(credential)
                    .await()
            }
            val user = result.user
            syncAuthState(user)
            val resolvedEmail = user?.email ?: account.email.orEmpty()
            val resolvedName = user?.displayName ?: account.displayName.orEmpty()
            val resolvedPhoto = user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                ?: account.photoUrl?.toString().orEmpty()
            val isNew = result.additionalUserInfo?.isNewUser ?: resolvedName.isBlank()
            Log.d(TAG, "GoogleSignIn success: uid=${user?.uid.orEmpty()} isNew=$isNew")
            AuthResultState.Success(
                email = resolvedEmail.trim(),
                displayName = resolvedName.trim(),
                method = "google",
                isNewUser = isNew,
                photoUrl = resolvedPhoto.trim()
            )
        } catch (e: ApiException) {
            Log.w(TAG, "GoogleSignIn ApiException statusCode=${e.statusCode} resultCode=$resultCode", e)
            when (e.statusCode) {
                12501 -> AuthResultState.Cancelled(
                    runtimeStr("Google sign-in cancelled", "गूगल लॉगिन रद्द किया गया")
                )
                10 -> AuthResultState.Error(
                    runtimeStr(
                        "Google sign-in config error (10): check SHA-1 & Web Client ID in Firebase",
                        "गूगल लॉगिन कॉन्फ़िग त्रुटि (10): फ़ायरबेस में SHA-1 और Web Client ID जांचें"
                    )
                )
                7 -> AuthResultState.Error(
                    runtimeStr(
                        "Network error during Google sign-in. Check your internet.",
                        "गूगल लॉगिन के दौरान नेटवर्क त्रुटि, इंटरनेट जांचें।"
                    )
                )
                else -> AuthResultState.Error(
                    runtimeStr(
                        "Google sign-in failed (${e.statusCode}): check SHA-1 & Google Sign-In in Firebase",
                        "गूगल लॉगिन विफल (${e.statusCode}): फ़ायरबेस में SHA-1 और Google Sign-In जांचें"
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "GoogleSignIn timed out after ${AUTH_TIMEOUT_MS}ms", e)
            AuthResultState.Error(
                runtimeStr(
                    "Firebase Google sign-in timed out. Please try again.",
                    "गूगल लॉगिन में समय ज़्यादा लगा, कृपया दोबारा प्रयास करें।"
                )
            )
        } catch (ce: CancellationException) {
            Log.w(TAG, "GoogleSignIn coroutine cancelled")
            throw ce
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "GoogleSignIn FirebaseAuthException code=${e.errorCode}", e)
            AuthResultState.Error(mapFirebaseError(e))
        } catch (e: Exception) {
            Log.e(TAG, "GoogleSignIn unexpected failure", e)
            AuthResultState.Error(mapFirebaseError(e))
        }
    }

    fun currentAuthUid(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun currentAuthPhotoUrl(): String {
        return try {
            FirebaseAuth.getInstance().currentUser?.photoUrl?.toString().orEmpty().trim()
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun updateFirebaseDisplayName(
        context: Context,
        name: String,
        photoUrl: String? = null
    ) {
        if (!isFirebaseConfigured(context)) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val cleanName = name.trim()
        val cleanPhoto = photoUrl?.trim().orEmpty()
        val updateName = cleanName.isNotBlank() && user.displayName != cleanName
        val updatePhoto = (cleanPhoto.startsWith("http://") || cleanPhoto.startsWith("https://")) &&
            user.photoUrl?.toString() != cleanPhoto
        if (!updateName && !updatePhoto) return
        try {
            val builder = UserProfileChangeRequest.Builder()
            if (updateName) builder.setDisplayName(cleanName)
            if (updatePhoto) builder.setPhotoUri(Uri.parse(cleanPhoto))
            user.updateProfile(builder.build()).await()
            syncAuthState(user)
        } catch (_: Exception) {
            // Best-effort sync with Firebase profile
        }
    }

    fun signOut(context: Context) {
        try {
            if (isFirebaseConfigured(context)) {
                FirebaseAuth.getInstance().signOut()
            }
        } catch (_: Exception) {
        }
        syncAuthState(null)
        FirebaseRoomRepository.clearCachedUserProfile()
        try {
            val webClientId = resolveWebClientId(context)
            val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            if (webClientId.isNotBlank()) {
                builder.requestIdToken(webClientId)
            }
            GoogleSignIn.getClient(context, builder.requestEmail().build()).signOut()
        } catch (_: Exception) {
        }
    }

    private fun mapFirebaseError(error: Throwable): String {
        return when (error) {
            is FirebaseAuthWeakPasswordException ->
                runtimeStr(
                    "Password must be at least 6 characters",
                    "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए"
                )
            is FirebaseAuthInvalidCredentialsException ->
                runtimeStr("Incorrect email or password", "गलत ईमेल या पासवर्ड डाला है")
            is FirebaseAuthInvalidUserException ->
                runtimeStr(
                    "No account found for this email. Please sign up.",
                    "इस ईमेल से कोई अकाउंट नहीं मिला, साइन अप करें"
                )
            is FirebaseAuthUserCollisionException ->
                runtimeStr(
                    "This email is already registered. Please log in.",
                    "यह ईमेल पहले से रजिस्टर्ड है, लॉगिन करें"
                )
            is FirebaseNetworkException ->
                runtimeStr(
                    "No internet connection. Please check your network.",
                    "इंटरनेट कनेक्शन नहीं है, नेटवर्क जांचें"
                )
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: runtimeStr("Sign-in failed. Please try again.", "लॉगिन विफल हो गया, दोबारा प्रयास करें")
        }
    }
}
