package com.example.fashionfitai

import android.content.Context
import android.util.Patterns
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (e: Exception) {
        null // google-services.json missing
    }

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var info by mutableStateOf<String?>(null)

    val isLoggedIn: Boolean get() = auth?.currentUser != null
    val userEmail: String get() = auth?.currentUser?.email ?: ""
    val userName: String get() = auth?.currentUser?.displayName ?: "User"

    fun clearMessages() {
        error = null
        info = null
    }

    private fun validEmail(email: String) = Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun requireAuth(): FirebaseAuth? {
        if (auth == null) {
            error = "Firebase is not set up. Please add google-services.json."
        }
        return auth
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        clearMessages()
        if (email.isBlank()) { error = "Please enter your email address."; return }
        if (!validEmail(email.trim())) { error = "Please enter a valid email address."; return }
        if (password.isEmpty()) { error = "Please enter your password."; return }
        val a = requireAuth() ?: return
        viewModelScope.launch {
            loading = true
            try {
                a.signInWithEmailAndPassword(email.trim(), password).await()
                onSuccess()
            } catch (e: Exception) {
                error = friendlyError(e)
            }
            loading = false
        }
    }

    fun signUp(name: String, email: String, password: String, confirm: String, onSuccess: () -> Unit) {
        clearMessages()
        if (name.isBlank()) { error = "Please enter your name."; return }
        if (email.isBlank()) { error = "Please enter your email address."; return }
        if (!validEmail(email.trim())) { error = "Please enter a valid email address."; return }
        if (password.isEmpty()) { error = "Please enter your password."; return }
        if (password.length < 6) { error = "Password must be at least 6 characters."; return }
        if (confirm.isEmpty()) { error = "Please confirm your password."; return }
        if (password != confirm) { error = "Passwords do not match."; return }
        val a = requireAuth() ?: return
        viewModelScope.launch {
            loading = true
            try {
                val result = a.createUserWithEmailAndPassword(email.trim(), password).await()
                result.user?.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
                )?.await()
                onSuccess()
            } catch (e: Exception) {
                error = friendlyError(e)
            }
            loading = false
        }
    }

    fun resetPassword(email: String) {
        clearMessages()
        if (email.isBlank()) { error = "Please enter your email address first."; return }
        if (!validEmail(email.trim())) { error = "Please enter a valid email address."; return }
        val a = requireAuth() ?: return
        viewModelScope.launch {
            loading = true
            try {
                a.sendPasswordResetEmail(email.trim()).await()
                info = "If an account exists for this email, a password reset link has been sent."
            } catch (e: Exception) {
                error = friendlyError(e)
            }
            loading = false
        }
    }

    fun signInWithGoogle(context: Context, onSuccess: () -> Unit) {
        clearMessages()
        val a = requireAuth() ?: return
        viewModelScope.launch {
            loading = true
            try {
                val resId = context.resources.getIdentifier(
                    "default_web_client_id", "string", context.packageName
                )
                if (resId == 0) throw IllegalStateException("google-services.json missing")
                val option = GetSignInWithGoogleOption.Builder(context.getString(resId)).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = CredentialManager.create(context).getCredential(context, request)
                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    a.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onSuccess()
                } else {
                    error = "Google sign-in is not supported on this device."
                }
            } catch (e: Exception) {
                error = friendlyError(e)
            }
            loading = false
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is GetCredentialCancellationException -> "Google sign-in was cancelled."
        is NoCredentialException -> "No Google account found. Please add one to your device."
        is FirebaseNetworkException -> "No internet connection. Please check your network and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please try again later."
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Please choose a stronger password."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists. Please log in."
        is FirebaseAuthInvalidUserException ->
            if (e.errorCode == "ERROR_USER_DISABLED") "This account has been disabled."
            else "No account found with this email. Please sign up."
        is FirebaseAuthInvalidCredentialsException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_WRONG_PASSWORD" -> "Incorrect password. Please try again."
            else -> "Incorrect email or password. Please try again."
        }
        else -> "Something went wrong. Please try again."
    }

    fun signOut() {
        auth?.signOut()
    }
}