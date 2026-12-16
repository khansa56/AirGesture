package com.example.airgesture.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class UserProfile(
    val name: String,
    val email: String,
    val isGuest: Boolean
)

object AuthManager {

    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    private var appContext: Context? = null

    private val _user = MutableStateFlow<UserProfile?>(null)
    val user: StateFlow<UserProfile?> = _user

    fun init(context: Context) {
        appContext = context.applicationContext
        val current = auth.currentUser

        _user.value = current?.let {
            UserProfile(
                it.displayName?.takeIf { n -> n.isNotBlank() }
                    ?: it.email?.substringBefore("@")
                    ?: "User",
                it.email ?: "",
                it.isAnonymous
            )
        }
    }

    fun signUp(
        name: String,
        email: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val profile = userProfileChangeRequest {
                        displayName = name.trim()
                    }

                    auth.currentUser?.updateProfile(profile)
                        ?.addOnCompleteListener {
                            val current = auth.currentUser
                            _user.value = UserProfile(
                                name.trim(),
                                current?.email ?: email.trim(),
                                false
                            )
                            onResult(null)
                        } ?: run {
                        onResult("Account created, but profile could not be updated.")
                    }
                } else {
                    onResult(
                        task.exception?.localizedMessage
                            ?: "Account could not be created"
                    )
                }
            }
    }

    fun signIn(
        email: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val current = auth.currentUser
                    _user.value = UserProfile(
                        current?.displayName?.takeIf { it.isNotBlank() }
                            ?: current?.email?.substringBefore("@")
                            ?: "User",
                        current?.email ?: email.trim(),
                        false
                    )
                    onResult(null)
                } else {
                    onResult(
                        task.exception?.localizedMessage ?: "Login failed"
                    )
                }
            }
    }

    /**
     * Returns null when sign-in worked, or a message to show to the user.
     *
     * It uses the "Sign in with Google" button flow (GetSignInWithGoogleOption).
     * The old One Tap option (GetGoogleIdOption) gets blocked by Google after a few
     * tries and shows: 16: [28439] User disabled the feature.
     */
    suspend fun signInWithGoogle(activity: Activity): String? {
        val webClientId = try {
            activity.getString(com.example.airgesture.R.string.default_web_client_id)
        } catch (e: Exception) {
            return "Web client ID is missing. In Firebase turn on Google sign-in, add " +
                    "SHA-1, then download google-services.json again."
        }

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()

        val credentialManager = CredentialManager.create(activity)

        var attempt = 0
        while (true) {
            attempt++
            try {
                val result = credentialManager.getCredential(
                    context = activity,
                    request = request
                )

                val credential = result.credential
                if (
                    credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    return "Google account credential was not received."
                }

                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleCredential.idToken,
                    null
                )

                auth.signInWithCredential(firebaseCredential).awaitResult()

                val current = auth.currentUser
                _user.value = UserProfile(
                    current?.displayName?.takeIf { it.isNotBlank() }
                        ?: current?.email?.substringBefore("@")
                        ?: "Google User",
                    current?.email ?: "",
                    false
                )
                return null

            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                return "Sign-in was cancelled."
            } catch (e: NoCredentialException) {
                return "No Google account found on this phone. Add one in Settings."
            } catch (e: GetCredentialException) {
                // Google sometimes refuses the first tries (error 16). Try again quietly.
                if (attempt < 3) {
                    delay(800)
                    continue
                }
                val text = e.message ?: ""
                return if (text.contains("28439") || text.contains("User disabled")) {
                    "Google paused sign-in on this phone. Wait 1 minute and try again. " +
                            "If it keeps happening, check SHA-1 and the Web client ID in Firebase."
                } else {
                    "Google sign-in failed: ${e.message ?: e.type}"
                }
            } catch (e: Exception) {
                return e.localizedMessage ?: "Google sign-in failed."
            }
        }
    }

    fun signInAsGuest() {
        _user.value = UserProfile("Guest", "", true)
    }

    fun signOut() {
        auth.signOut()
        _user.value = null

        // Forget the chosen Google account so the picker appears again next time
        val ctx = appContext
        if (ctx != null) {
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    CredentialManager.create(ctx)
                        .clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    // Nothing to clear
                }
            }
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->
            addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    continuation.resume(task.result)
                } else {
                    continuation.resumeWithException(
                        task.exception ?: Exception("Authentication failed")
                    )
                }
            }
        }
}