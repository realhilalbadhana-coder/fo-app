package com.hilal.fochat

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Forgot password, in the sign-in language: the recovery code from sign-up plus a
 * new password. Success signs the person back in, because the proxy returns a session.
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

    Box(Modifier.fillMaxSize()) {
        PageBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 30.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(30.dp))
                Image(
                    painter = painterResource(id = R.drawable.asterion_logo_white),
                    contentDescription = "Asterion",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .height(18.dp),
                )
                Spacer(Modifier.height(52.dp))
                Text(
                    text = "Set a new password",
                    color = Palette.textPrimary,
                    fontSize = 36.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Use the recovery code you were given when you created your profile.",
                    modifier = Modifier.padding(end = 26.dp),
                    color = Palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
                Spacer(Modifier.height(30.dp))
                AuthUnderlineField("Email", "you@gmail.com", email, { email = it }, enabled = !busy)
                Spacer(Modifier.height(19.dp))
                AuthUnderlineField("Recovery code", "XXXX-XXXX-XXXX", code, { code = it }, enabled = !busy)
                Spacer(Modifier.height(19.dp))
                AuthUnderlineField(
                    "New password",
                    "At least 8 characters",
                    password,
                    { password = it },
                    isPassword = true,
                    enabled = !busy,
                )
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Palette.link, fontSize = 11.5.sp)
                }
                Spacer(Modifier.height(26.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Palette.buttonStart, Palette.buttonMid, Palette.buttonEnd),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        )
                        .border(1.dp, Palette.buttonEdge, RoundedCornerShape(12.dp))
                        .clickable(
                            enabled = !busy && email.isNotBlank() && code.isNotBlank() && password.length >= 8,
                        ) { onSubmit(email.trim(), code.trim(), password) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (busy) "Saving…" else "Set new password",
                        color = Palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Back to sign in",
                        color = Palette.textPrimary,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(enabled = !busy, onClick = onBack),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** The underline field from the sign-in screen, reused here. */
@Composable
private fun AuthUnderlineField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Palette.label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(color = Palette.textPrimary, fontSize = 13.5.sp),
            cursorBrush = SolidColor(Palette.textPrimary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email,
            ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = Palette.placeholder, fontSize = 13.5.sp)
                    }
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.underline))
    }
}
