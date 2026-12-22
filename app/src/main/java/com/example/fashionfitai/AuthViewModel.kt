package com.example.fashionfitai

import android.net.Uri
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.content.Context
import java.io.File
import java.io.FileOutputStream

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth? =
        try { FirebaseAuth.getInstance() } catch (_: Exception) { null }

    private val db: FirebaseFirestore? =
        try { FirebaseFirestore.getInstance() } catch (_: Exception) { null }

    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var info by mutableStateOf<String?>(null)
        private set

    var isPublic by mutableStateOf(false)
        private set

    var profilePhotoUrl by mutableStateOf<String?>(null)
        private set

    val isLoggedIn: Boolean
        get() = auth?.currentUser != null

    val userEmail: String
        get() = auth?.currentUser?.email ?: ""

    val userName: String
        get() = auth?.currentUser?.displayName ?: "User"

    fun clearMessages() {
        error = null
        info = null
    }

    private fun validEmail(email: String) =
        Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun requireAuth(): FirebaseAuth? {
        if (auth == null) {
            error = "Firebase is not set up. Please check google-services.json."
        }
        return auth
    }

    private fun userDocument() =
        auth?.currentUser?.uid?.let { db?.collection("users")?.document(it) }

    // Create user document without overwriting existing privacy settings.
    private suspend fun ensureUserDocument(context: Context? = null) {
        val user = auth?.currentUser ?: return
        val document = db?.collection("users")?.document(user.uid) ?: return

        val snapshot = document.get().await()

        if (!snapshot.exists()) {
            document.set(
                mapOf(
                    "uid" to user.uid,
                    "displayName" to (user.displayName ?: "User"),
                    "email" to (user.email ?: ""),
                    "photoUrl" to user.photoUrl?.toString(),
                    "isPublic" to false
                )
            ).await()
        }

        if (context != null) loadAccountSettingsInternal(context)
    }

    private suspend fun loadAccountSettingsInternal(context: Context) {
        val uid = auth?.currentUser?.uid
        profilePhotoUrl = uid?.let {
            val path = context.applicationContext
                .getSharedPreferences("profile_photo_prefs", Context.MODE_PRIVATE)
                .getString("photo_$it", null)
            path?.takeIf { saved -> File(saved).exists() }
        }

        val document = userDocument() ?: return
        val snapshot = document.get().await()
        isPublic = snapshot.getBoolean("isPublic") ?: false
    }

    fun loadAccountSettings(context: Context) {
        viewModelScope.launch {
            try {
                loadAccountSettingsInternal(context)
            } catch (e: Exception) {
                error = "Could not load account settings: ${e.localizedMessage}"
            }
        }
    }

    // Update profile name
    fun updateProfileName(name: String) {
        clearMessages()

        val cleanName = name.trim()

        if (cleanName.isBlank()) {
            error = "Please enter your name."
            return
        }

        val user = requireAuth()?.currentUser ?: run {
            error = "Please log in again."
            return
        }

        viewModelScope.launch {
            loading = true
            try {
                val request = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()

                user.updateProfile(request).await()

                userDocument()?.set(mapOf("displayName" to cleanName), SetOptions.merge())?.await()

                info = "Profile name updated successfully."
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                loading = false
            }
        }
    }

    // Save the selected profile photo inside this app's private phone storage.
    // No Firebase Storage, billing plan, or Storage Rules are required.
    fun uploadProfilePhoto(uri: Uri, context: Context) {
        clearMessages()

        val user = requireAuth()?.currentUser ?: run {
            error = "Please log in again."
            return
        }

        viewModelScope.launch {
            loading = true
            try {
                val appContext = context.applicationContext
                val photoDirectory = File(appContext.filesDir, "profile_photos")
                if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
                    throw IllegalStateException("Could not create profile photo folder.")
                }

                val destination = File(photoDirectory, "profile_${user.uid}.jpg")
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Could not read the selected photo.")

                input.use { source ->
                    FileOutputStream(destination).use { output ->
                        source.copyTo(output)
                        output.flush()
                    }
                }

                if (!destination.exists() || destination.length() == 0L) {
                    destination.delete()
                    throw IllegalStateException("The selected photo could not be saved.")
                }

                appContext.getSharedPreferences("profile_photo_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("photo_${user.uid}", destination.absolutePath)
                    .apply()

                profilePhotoUrl = destination.absolutePath
                info = "Profile photo saved on this phone."
            } catch (e: Exception) {
                error = "Photo could not be saved: ${e.localizedMessage ?: "Please choose another image."}"
            } finally {
                loading = false
            }
        }
    }

    // Remove only this user's local profile photo.
    fun removeProfilePhoto(context: Context) {
        clearMessages()
        val user = requireAuth()?.currentUser ?: run {
            error = "Please log in again."
            return
        }

        viewModelScope.launch {
            loading = true
            try {
                val prefs = context.applicationContext.getSharedPreferences(
                    "profile_photo_prefs",
                    Context.MODE_PRIVATE
                )
                val key = "photo_${user.uid}"
                val oldPath = prefs.getString(key, null)
                if (!oldPath.isNullOrBlank()) {
                    runCatching { File(oldPath).delete() }
                }
                prefs.edit().remove(key).apply()
                profilePhotoUrl = null
                info = "Profile photo removed from this phone."
            } catch (e: Exception) {
                error = "Could not remove photo: ${e.localizedMessage ?: "Please try again."}"
            } finally {
                loading = false
            }
        }
    }

    // Update Public / Private account setting
    fun updateAccountPrivacy(makePublic: Boolean) {
        clearMessages()

        val document = userDocument()

        if (document == null) {
            error = "Please log in again."
            return
        }

        viewModelScope.launch {
            loading = true
            try {
                document.update("isPublic", makePublic).await()
                isPublic = makePublic

                info = if (makePublic) {
                    "Your account is now Public."
                } else {
                    "Your account is now Private."
                }
            } catch (e: Exception) {
                error = "Privacy setting could not be saved: ${friendlyError(e)}"
            } finally {
                loading = false
            }
        }
    }

    // Email / Password Login
    fun login(email: String, password: String, onSuccess: () -> Unit) {
        clearMessages()

        if (email.isBlank()) {
            error = "Please enter your email address."
            return
        }

        if (!validEmail(email.trim())) {
            error = "Please enter a valid email address."
            return
        }

        if (password.isEmpty()) {
            error = "Please enter your password."
            return
        }

        val a = requireAuth() ?: return

        viewModelScope.launch {
            loading = true
            try {
                a.signInWithEmailAndPassword(email.trim(), password).await()
                ensureUserDocument()
                onSuccess()
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                loading = false
            }
        }
    }

    // Sign Up
    fun signUp(
        name: String,
        email: String,
        password: String,
        confirm: String,
        onSuccess: () -> Unit
    ) {
        clearMessages()

        if (name.isBlank()) {
            error = "Please enter your name."
            return
        }

        if (email.isBlank() || !validEmail(email.trim())) {
            error = "Please enter a valid email address."
            return
        }

        if (password.length < 6) {
            error = "Password must be at least 6 characters."
            return
        }

        if (confirm.isEmpty()) {
            error = "Please confirm your password."
            return
        }

        if (password != confirm) {
            error = "Passwords do not match."
            return
        }

        val a = requireAuth() ?: return

        viewModelScope.launch {
            loading = true
            try {
                val result = a.createUserWithEmailAndPassword(
                    email.trim(),
                    password
                ).await()

                result.user?.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(name.trim())
                        .build()
                )?.await()

                ensureUserDocument()
                onSuccess()
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                loading = false
            }
        }
    }

    // Forgot Password
    fun resetPassword(email: String) {
        clearMessages()

        if (email.isBlank() || !validEmail(email.trim())) {
            error = "Please enter a valid email address."
            return
        }

        val a = requireAuth() ?: return

        viewModelScope.launch {
            loading = true
            try {
                a.sendPasswordResetEmail(email.trim()).await()
                info = "If an account exists, a password reset link has been sent."
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                loading = false
            }
        }
    }

    // Google Sign In
    fun signInWithGoogle(context: Context, onSuccess: () -> Unit) {
        clearMessages()

        val a = requireAuth() ?: return

        viewModelScope.launch {
            loading = true
            try {
                val resId = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName
                )

                if (resId == 0) {
                    throw IllegalStateException("google-services.json missing")
                }

                val option = GetSignInWithGoogleOption.Builder(
                    context.getString(resId)
                ).build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()

                val result = CredentialManager.create(context)
                    .getCredential(context, request)

                val credential = result.credential

                if (
                    credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential
                        .createFrom(credential.data).idToken

                    a.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()

                    ensureUserDocument(context)
                    onSuccess()
                } else {
                    error = "Google sign-in is not supported on this device."
                }
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                loading = false
            }
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is GetCredentialCancellationException ->
            "Google sign-in was cancelled."

        is NoCredentialException ->
            "No Google account found. Please add one to your device."

        is FirebaseNetworkException ->
            "No internet connection. Please check your network."

        is FirebaseTooManyRequestsException ->
            "Too many attempts. Please try again later."

        is FirebaseAuthWeakPasswordException ->
            "Password is too weak. Please choose a stronger password."

        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Please log in."

        is FirebaseAuthInvalidUserException ->
            "No account found with this email."

        is FirebaseAuthInvalidCredentialsException ->
            "Incorrect email or password. Please try again."

        else -> e.localizedMessage ?: "Something went wrong. Please try again."
    }

    fun signOut() {
        auth?.signOut()
        isPublic = false
        profilePhotoUrl = null
        clearMessages()
    }
}