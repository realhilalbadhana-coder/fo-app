package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
 * Settings in the light language: who you are signed in as, sign out, and delete account
 * as an inline confirm with our own field, never a stock dialog.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    hasPassword: Boolean = true,
    accountIdOverride: String? = null,
    emailOverride: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val email = remember { emailOverride ?: runCatching { TokenStore.email(context) }.getOrNull().orEmpty() }
    var accountId by remember { mutableStateOf(accountIdOverride ?: runCatching { TokenStore.accountId(context) }.getOrNull().orEmpty()) }
    // Ask the server for the real id every time Settings opens, so it shows even when the
    // stored copy is missing, and never relies on a value from an earlier session.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (accountIdOverride != null) return@LaunchedEffect
        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Api.taskAllowed(context) }
        if (result is ApiResult.Ok && result.value.accountId.isNotBlank()) {
            accountId = result.value.accountId
            TokenStore.setAccountId(context, result.value.accountId)
        }
    }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val version = BuildConfig.VERSION_NAME

    Box(Modifier.fillMaxSize()) {
        LightPageBackground()
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButtonTint(AIcons.back, "Back", Light.ink, 24, onClick = onBack)
                Spacer(Modifier.width(6.dp))
                Text("Settings", color = Light.ink, fontSize = 26.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(26.dp))

            Text("Account", color = Light.inkSoft, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Light.white),
            ) {
                Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
                    Text("Signed in as", color = Light.inkSoft, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = email.ifBlank { "This device" },
                        color = Light.ink,
                        fontSize = 17.sp,
                    )
                    if (accountId.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Account ID", color = Light.inkSoft, fontSize = 13.sp)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    accountId,
                                    color = Light.ink,
                                    fontSize = 14.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Light.tile)
                                    .pressable {
                                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(accountId))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                AIcon(AIcons.copy, contentDescription = "Copy the account id", tint = Light.ink, size = 18.dp)
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(1.dp).background(Light.hairline))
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
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (busy) "Signing out…" else "Sign out", color = Light.ink, fontSize = 17.sp)
                }
            }

            Spacer(Modifier.height(26.dp))
            Text("Your data", color = Light.inkSoft, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Light.white),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressable {
                            error = null
                            password = ""
                            confirming = true
                        }
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Delete account", color = Light.danger, fontSize = 17.sp)
                }
                Text(
                    "Deleting wipes your account, your chat memory and everything stored about you. It cannot be undone.",
                    color = Light.inkSoft,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 18.dp),
                )
                if (confirming) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(1.dp).background(Light.hairline))
                    Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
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
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Asterion " + version,
                color = Light.inkSoft,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
