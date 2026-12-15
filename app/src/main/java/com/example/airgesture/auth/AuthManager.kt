package com.example.airgesture.auth

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class UserProfile(val name: String, val email: String, val isGuest: Boolean)

/**
 * Accounts that live on this phone. Passwords are never saved as typed:
 * only a salted hash is kept. Firebase can replace this later without
 * changing the screens.
 */
object AuthManager {

    private var prefs: SharedPreferences? = null

    private val _user = MutableStateFlow<UserProfile?>(null)

    /** The signed-in user, or null when nobody is signed in. */
    val user: StateFlow<UserProfile?> = _user

    /** Call once when the app starts. It is safe to call many times. */
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("airgesture_auth", Context.MODE_PRIVATE)
        prefs = p

        // Bring back the last session
        when {
            p.getBoolean("session_guest", false) ->
                _user.value = UserProfile("Guest", "", true)
            else -> {
                val email = p.getString("session_email", null)
                if (email != null) {
                    val name = p.getString("name_$email", null)
                    if (name != null) _user.value = UserProfile(name, email, false)
                }
            }
        }
    }

    /** Returns an error message, or null when the account was created. */
    fun signUp(name: String, email: String, password: String): String? {
        val p = prefs ?: return "Something went wrong. Please restart the app"
        val key = email.trim().lowercase()
        if (p.contains("hash_$key")) return "An account with this email already exists"

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        p.edit()
            .putString("name_$key", name.trim())
            .putString("salt_$key", Base64.getEncoder().encodeToString(salt))
            .putString("hash_$key", hash(password, salt))
            .apply()

        startSession(key, name.trim())
        return null
    }

    /** Returns an error message, or null when signed in. */
    fun signIn(email: String, password: String): String? {
        val p = prefs ?: return "Something went wrong. Please restart the app"
        val key = email.trim().lowercase()

        val saltText = p.getString("salt_$key", null)
        val saved = p.getString("hash_$key", null)
        if (saltText == null || saved == null) return "No account found with this email"

        val salt = Base64.getDecoder().decode(saltText)
        val attempt = hash(password, salt)
        val same = MessageDigest.isEqual(attempt.toByteArray(), saved.toByteArray())
        if (!same) return "Wrong password"

        startSession(key, p.getString("name_$key", "User") ?: "User")
        return null
    }

    fun signInAsGuest() {
        prefs?.edit()
            ?.putBoolean("session_guest", true)
            ?.remove("session_email")
            ?.apply()
        _user.value = UserProfile("Guest", "", true)
    }

    /** Google sign-in needs Firebase, which is added at the end. */
    fun signInWithGoogle(): String =
        "Google sign-in is coming soon. Please use email or continue as guest"

    fun signOut() {
        prefs?.edit()
            ?.remove("session_email")
            ?.remove("session_guest")
            ?.apply()
        _user.value = null
    }

    private fun startSession(email: String, name: String) {
        prefs?.edit()
            ?.putString("session_email", email)
            ?.putBoolean("session_guest", false)
            ?.apply()
        _user.value = UserProfile(name, email, false)
    }

    private fun hash(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val bytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(bytes)
    }
}