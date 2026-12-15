package com.example.airgesture
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.airgesture.auth.AuthManager
import com.example.airgesture.gesture.AppSettings
import com.example.airgesture.gesture.GestureRecorder
import com.example.airgesture.service.AirAccessibilityService
import com.example.airgesture.ui.AirGestureTheme
import com.example.airgesture.ui.ControllerScreen
import com.example.airgesture.ui.LoginScreen
import com.example.airgesture.ui.MainShell
import com.example.airgesture.ui.Mode
import com.example.airgesture.ui.OnboardingScreen
import com.example.airgesture.ui.PermissionsScreen
import com.example.airgesture.ui.SplashScreen
import com.example.airgesture.ui.TestScreen

// true  = onboarding shows every time the app opens (good for practice and demos)
// false = onboarding shows only the first time (use this for the Play Store release)
private const val SHOW_ONBOARDING_EVERY_TIME = true

// true  = the login screen shows every time the app opens (good for showing your sir)
// false = the app remembers you, so login shows only after Sign out (use this for release)
private const val SHOW_LOGIN_EVERY_TIME = true

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppSettings.init(this)
        GestureRecorder.init(this)
        AuthManager.init(this)

        // A fresh start (not a screen rotation) goes back to the login screen.
        // Created accounts stay saved, so you can sign in again.
        if (SHOW_LOGIN_EVERY_TIME && savedInstanceState == null) {
            AuthManager.signOut()
        }

        val prefs = getSharedPreferences("airgesture", Context.MODE_PRIVATE)

        setContent {
            AirGestureTheme {
                val user by AuthManager.user.collectAsState()

                var splash by remember { mutableStateOf(true) }
                var onboardingDone by remember {
                    mutableStateOf(
                        !SHOW_ONBOARDING_EVERY_TIME && prefs.getBoolean("onboarding_done", false)
                    )
                }

                // Skip the permissions screen if the two required ones are already on
                var permissionsDone by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            this@MainActivity, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED &&
                                AirAccessibilityService.instance != null
                    )
                }

                var started by remember { mutableStateOf<Mode?>(null) }
                var developer by remember { mutableStateOf(false) }

                when {
                    splash -> SplashScreen { splash = false }

                    !onboardingDone -> OnboardingScreen {
                        prefs.edit().putBoolean("onboarding_done", true).apply()
                        onboardingDone = true
                    }

                    user == null -> LoginScreen(
                        onSubmit = { isSignUp, name, email, password ->
                            if (isSignUp) AuthManager.signUp(name, email, password)
                            else AuthManager.signIn(email, password)
                        },
                        onGoogle = {
                            Toast.makeText(
                                this@MainActivity,
                                AuthManager.signInWithGoogle(),
                                Toast.LENGTH_LONG,
                            ).show()
                        },
                        onGuest = { AuthManager.signInAsGuest() },
                    )

                    !permissionsDone -> PermissionsScreen { permissionsDone = true }

                    developer -> TestScreen { developer = false }

                    started != null -> ControllerScreen(
                        mode = started!!,
                        onBack = { started = null },
                    )

                    else -> MainShell(
                        user = user,
                        onSignOut = { AuthManager.signOut() },
                        onStart = { started = it },
                        onDeveloper = { developer = true },
                    )
                }
            }
        }
    }
}