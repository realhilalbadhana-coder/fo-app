package com.hilal.fochat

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Forgot password, in the light language: the recovery code from sign-up plus a new
 * password. Success signs the person back in, because the proxy returns a session.
 */
@Composable
fun ForgotPasswordScreen(
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSubmit: (email: String, recoveryCode: String, newPassword: String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val ready = email.isNotBlank() && code.isNotBlank() && password.length >= 8 && !busy

    Box(Modifier.fillMaxSize()) {
        LightPageBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 26.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(34.dp))
                AuthWordmark()
                Spacer(Modifier.height(52.dp))
                AuthTitle("Set a new password")
                Spacer(Modifier.height(12.dp))
                AuthNote("Use the recovery code you were given when you created your profile.")
                Spacer(Modifier.height(30.dp))
                PillField("Email", "you@gmail.com", email, { email = it }, enabled = !busy)
                Spacer(Modifier.height(16.dp))
                PillField("Recovery code", "XXXX-XXXX-XXXX", code, { code = it }, enabled = !busy)
                Spacer(Modifier.height(16.dp))
                PillField(
                    "New password",
                    "At least 8 characters",
                    password,
                    { password = it },
                    isPassword = true,
                    enabled = !busy,
                )
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Light.danger, fontSize = 14.sp)
                }
                Spacer(Modifier.height(24.dp))
                AuthButton(
                    text = if (busy) "Saving…" else "Set new password",
                    enabled = ready,
                ) { onSubmit(email.trim(), code.trim(), password) }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Back to sign in",
                        color = Light.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(enabled = !busy, onClick = onBack),
                    )
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
