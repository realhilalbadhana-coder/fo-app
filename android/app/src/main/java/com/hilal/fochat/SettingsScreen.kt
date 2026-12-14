package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings in the light language: sign out, and delete account as an inline
 * confirm with our own field, never a stock dialog.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit, onSignedOut: () -> Unit, hasPassword: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LightPage {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButtonTint(AIcons.back, "Back", onClick = onBack)
                Text("Settings", color = Light.text, fontSize = 17.sp, modifier = Modifier.padding(start = 4.dp))
            }
            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable {
                        if (busy) return@pressable
                        busy = true
                        scope.launch {
                            withContext(Dispatchers.IO) { Api.signOutEverywhere(context) }
                            busy = false
                            onSignedOut()
                        }
                    }
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sign out", color = Light.text, fontSize = 17.sp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable {
                        error = null
                        password = ""
                        confirming = true
                    }
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Delete account", color = Light.text, fontSize = 17.sp)
            }

            if (!confirming) {
                Text(
                    "Deleting wipes your account, your chat memory and everything stored about you. It cannot be undone.",
                    color = Light.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .background(Light.white, RoundedCornerShape(22.dp))
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Text("Delete your account?", color = Light.heading, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (hasPassword) "This cannot be undone. Type your password to confirm."
                        else "This cannot be undone. Type DELETE to confirm.",
                        color = Light.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        if (hasPassword) "Password" else "Confirmation",
                        color = Light.textSecondary,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth()) {
                        if (password.isEmpty()) {
                            Text(
                                if (hasPassword) "Your password" else "DELETE",
                                color = Light.textSecondary,
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            enabled = !busy,
                            textStyle = TextStyle(color = Light.text, fontSize = 15.sp),
                            cursorBrush = SolidColor(Light.accent),
                            visualTransformation = if (hasPassword) PasswordVisualTransformation() else VisualTransformation.None,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (hasPassword) KeyboardType.Password else KeyboardType.Text,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Light.iconWell))
                    error?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, color = Light.accent, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(Light.accentTint, RoundedCornerShape(50))
                                .pressable {
                                    if (busy || password.isBlank()) return@pressable
                                    busy = true
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            if (hasPassword) {
                                                Api.deleteAccount(context, password)
                                            } else {
                                                Api.deleteAccount(context, "", confirm = password.trim())
                                            }
                                        }
                                        busy = false
                                        when (result) {
                                            is ApiResult.Ok -> onSignedOut()
                                            is ApiResult.Failure -> error = result.message
                                        }
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 11.dp),
                        ) {
                            Text(
                                if (busy) "Deleting…" else "Delete my account",
                                color = Light.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .pressable {
                                    confirming = false
                                    password = ""
                                    error = null
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Text("Cancel", color = Light.textSecondary, fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
