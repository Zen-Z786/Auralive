@file:Suppress("DEPRECATION")

package com.auralive.app.auth

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

sealed class AuthResultState {
    data class Success(
        val email: String,
        val displayName: String,
        val method: String,
        val isNewUser: Boolean
    ) : AuthResultState()

    data class Error(val message: String) : AuthResultState()
}

object AuthManager {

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
                "Firebase setup baaki hai: SHA-1 Firebase me add karke app/google-services.json lagayein"
            )
        }
        return try {
            val result = FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email.trim(), password)
                .await()
            val user = result.user
            val resolvedEmail = user?.email?.ifBlank { email.trim() } ?: email.trim()
            val resolvedName = user?.displayName.orEmpty().trim()
            val isNew = result.additionalUserInfo?.isNewUser ?: resolvedName.isBlank()
            AuthResultState.Success(
                email = resolvedEmail,
                displayName = resolvedName,
                method = "email",
                isNewUser = isNew
            )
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
                "Firebase setup baaki hai: SHA-1 Firebase me add karke app/google-services.json lagayein"
            )
        }
        return try {
            val result = FirebaseAuth.getInstance()
                .createUserWithEmailAndPassword(email.trim(), password)
                .await()
            val user = result.user
            val resolvedEmail = user?.email?.ifBlank { email.trim() } ?: email.trim()
            AuthResultState.Success(
                email = resolvedEmail,
                displayName = user?.displayName.orEmpty().trim(),
                method = "email",
                isNewUser = true
            )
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
                    "Firebase setup baaki hai: app/google-services.json add karein"
                )
            )
        }
        return try {
            FirebaseAuth.getInstance()
                .sendPasswordResetEmail(email.trim())
                .await()
            Result.success("Password reset link ${email.trim()} par bhej diya gaya hai")
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseError(e)))
        }
    }

    fun buildGoogleSignInIntent(context: Context): Result<Intent> {
        if (!isFirebaseConfigured(context)) {
            return Result.failure(
                IllegalStateException(
                    "Firebase setup baaki hai: pehle SHA-1 Firebase me lagakar app/google-services.json add karein"
                )
            )
        }
        val webClientId = resolveWebClientId(context)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Google Sign-In ke liye Firebase me Google provider enable karke nayi google-services.json lagayein"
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
        data: Intent?
    ): AuthResultState {
        if (!isFirebaseConfigured(context)) {
            return AuthResultState.Error("Firebase configured nahi hai")
        }
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken.isNullOrBlank()) {
                return AuthResultState.Error("Google token nahi mila, SHA-1 aur Web Client ID check karein")
            }
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = FirebaseAuth.getInstance()
                .signInWithCredential(credential)
                .await()
            val user = result.user
            val resolvedEmail = user?.email ?: account.email.orEmpty()
            val resolvedName = user?.displayName ?: account.displayName.orEmpty()
            val isNew = result.additionalUserInfo?.isNewUser ?: resolvedName.isBlank()
            AuthResultState.Success(
                email = resolvedEmail.trim(),
                displayName = resolvedName.trim(),
                method = "google",
                isNewUser = isNew
            )
        } catch (e: ApiException) {
            if (e.statusCode == 12501) {
                AuthResultState.Error("Google login cancel kar diya gaya")
            } else {
                AuthResultState.Error(
                    "Google login fail (${e.statusCode}): Firebase me SHA-1 aur Google Sign-In check karein"
                )
            }
        } catch (e: Exception) {
            AuthResultState.Error(mapFirebaseError(e))
        }
    }

    suspend fun updateFirebaseDisplayName(context: Context, name: String) {
        if (!isFirebaseConfigured(context)) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val cleanName = name.trim()
        if (cleanName.isBlank() || user.displayName == cleanName) return
        try {
            val request = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            user.updateProfile(request).await()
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
                "Password kam se kam 6 akshar ka hona chahiye"
            is FirebaseAuthInvalidCredentialsException ->
                "Galat email ya password daala hai"
            is FirebaseAuthInvalidUserException ->
                "Is email se koi account nahi mila, Sign Up karein"
            is FirebaseAuthUserCollisionException ->
                "Ye email pehle se registered hai, Login karein"
            is FirebaseNetworkException ->
                "Internet connection nahi hai, network check karein"
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Login fail ho gaya, dobara try karein"
        }
    }
}
