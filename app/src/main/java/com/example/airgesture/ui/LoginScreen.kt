package com.example.airgesture.ui

import android.util.Patterns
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * onSubmit gets (isSignUp, name, email, password) and returns an error message,
 * or null when it worked.
 */
@Composable
fun LoginScreen(
    onSubmit: (Boolean, String, String, String) -> String?,
    onGoogle: () -> Unit,
    onGuest: () -> Unit,
) {
    var signUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (signUp && name.isBlank()) return "Please enter your name"
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return "Enter a valid email"
        if (password.length < 6) return "Password must be at least 6 characters"
        return null
    }

    fun submit() {
        val problem = validate()
        error = problem ?: onSubmit(signUp, name.trim(), email.trim(), password)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, Color(0xFF0E1A33))))
    ) {
        // Soft glow behind the logo
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 40.dp)
                .size(260.dp)
                .background(
                    Brush.radialGradient(listOf(Teal.copy(alpha = 0.20f), Color.Transparent)),
                    CircleShape,
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            LogoMark(88.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "AirGesture+",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Control your phone without touching it",
                color = MutedText,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(28.dp))

            // Sign in / Create account tabs
            val tabShape = RoundedCornerShape(50)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(tabShape)
                    .background(CardBg)
                    .border(1.dp, CardBorder, tabShape)
                    .padding(4.dp)
            ) {
                listOf("Sign in" to false, "Create account" to true).forEach { (label, isSignUp) ->
                    val selected = signUp == isSignUp
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(tabShape)
                            .background(if (selected) Teal.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                signUp = isSignUp
                                error = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (selected) Teal else MutedText,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (signUp) {
                AuthField(
                    value = name,
                    onChange = { name = it; error = null },
                    label = "Full name",
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                )
                Spacer(Modifier.height(12.dp))
            }
            AuthField(
                value = email,
                onChange = { email = it; error = null },
                label = "Email",
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            )
            Spacer(Modifier.height(12.dp))
            AuthField(
                value = password,
                onChange = { password = it; error = null },
                label = "Password",
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    Icon(
                        if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = MutedText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showPassword = !showPassword }
                            .padding(8.dp),
                    )
                },
            )

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    error!!,
                    color = Danger,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(18.dp))
            GradientButton(
                if (signUp) "Create account" else "Sign in",
                { submit() },
                Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                HorizontalDivider(Modifier.weight(1f), color = CardBorder)
                Text("  or  ", color = MutedText)
                HorizontalDivider(Modifier.weight(1f), color = CardBorder)
            }
            Spacer(Modifier.height(18.dp))

            // Continue with Google
            val googleShape = RoundedCornerShape(28.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(googleShape)
                    .background(Color.White)
                    .clickable(onClick = onGoogle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    "G",
                    color = Color(0xFF4285F4),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "Continue with Google",
                    color = Color(0xFF1F1F1F),
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                )
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onGuest) {
                Text("Continue as guest", color = SoftBlue)
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "By continuing you agree to our Terms and Privacy Policy.",
                color = MutedText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    visual: VisualTransformation = VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = visual,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Teal,
            unfocusedBorderColor = CardBorder,
            focusedLabelColor = Teal,
            unfocusedLabelColor = MutedText,
            cursorColor = Teal,
            focusedContainerColor = CardBg,
            unfocusedContainerColor = CardBg,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}