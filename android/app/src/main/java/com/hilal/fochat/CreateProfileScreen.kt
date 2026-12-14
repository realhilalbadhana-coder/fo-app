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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Same language as the sign-in screen: dark page, underline fields, one gradient button. */
@Composable
fun CreateProfileScreen(
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSubmit: (email: String, password: String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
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
            Spacer(Modifier.height(28.dp))
            Image(
                painter = painterResource(id = R.drawable.asterion_logo_white),
                contentDescription = "Asterion",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .height(18.dp),
            )
            Spacer(Modifier.height(30.dp))
            Text(
                text = "Create your Profile",
                color = Palette.textPrimary,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "One account, an email and a password. You get a recovery code at the end; keep it.",
                modifier = Modifier.padding(end = 30.dp),
                color = Palette.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(26.dp))

            AuthField(
                label = "Email",
                placeholder = "you@gmail.com",
                value = email,
                onValueChange = { email = it },
                enabled = !busy,
            )
            Spacer(Modifier.height(18.dp))
            AuthField(
                label = "Password",
                placeholder = "At least 8 characters",
                value = password,
                onValueChange = { password = it },
                isPassword = true,
                enabled = !busy,
            )
            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(text = it, color = Palette.link, fontSize = 12.5.sp)
            }
            Spacer(Modifier.height(24.dp))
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
                    .clickable(enabled = !busy && email.isNotBlank() && password.isNotBlank()) {
                        onSubmit(email.trim(), password)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (busy) "Creating…" else "Create account",
                    color = Palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Already here ? ", color = Palette.textPrimary, fontSize = 13.sp)
                Text(
                    text = "Sign in",
                    color = Palette.link,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(enabled = !busy, onClick = onBack),
                )
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AuthField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Palette.label, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(color = Palette.textPrimary, fontSize = 14.sp),
            cursorBrush = SolidColor(Palette.textPrimary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email,
            ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = Palette.placeholder, fontSize = 14.sp)
                    }
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.underline))
    }
}
