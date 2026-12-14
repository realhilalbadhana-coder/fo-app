package com.hilal.fochat

import androidx.compose.foundation.background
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

/** Create profile, in the light language: wordmark, one heading, capsule fields, one blue button. */
@Composable
fun CreateProfileScreen(
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSubmit: (email: String, password: String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val ready = email.isNotBlank() && password.isNotBlank() && !busy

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
                AuthTitle("Create your profile")
                Spacer(Modifier.height(12.dp))
                AuthNote("One account, an email and a password. You get a recovery code at the end; keep it.")
                Spacer(Modifier.height(34.dp))
                PillField(
                    label = "Email",
                    placeholder = "you@gmail.com",
                    value = email,
                    onValueChange = { email = it },
                    enabled = !busy,
                )
                Spacer(Modifier.height(16.dp))
                PillField(
                    label = "Password",
                    placeholder = "At least 8 characters",
                    value = password,
                    onValueChange = { password = it },
                    isPassword = true,
                    enabled = !busy,
                )
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Light.danger, fontSize = 14.sp)
                }
                Spacer(Modifier.height(24.dp))
                AuthButton(
                    text = if (busy) "Creating…" else "Create account",
                    enabled = ready,
                ) { onSubmit(email.trim(), password) }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Already here? ", color = Light.inkSoft, fontSize = 14.sp)
                    Text(
                        text = "Sign in",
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
