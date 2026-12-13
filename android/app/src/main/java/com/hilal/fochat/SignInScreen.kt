package com.hilal.fochat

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.layout.ContentScale

private val PagePadding = 26.dp

/** The reference's wordmark glyph: a rounded square holding three lines. */
@Composable
private fun WordmarkGlyph() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .background(Palette.textPrimary, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(11.dp)
                        .height(1.6.dp)
                        .background(Palette.page),
                )
            }
        }
    }
}

@Composable
private fun UnderlineField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = Palette.label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(color = Palette.textPrimary, fontSize = 14.sp),
            cursorBrush = SolidColor(Palette.textPrimary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email,
            ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = Palette.placeholder,
                            fontSize = 14.sp,
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Palette.underline),
        )
    }
}

@Composable
private fun GlassPill(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .width(88.dp)
            .height(48.dp)
            .background(Palette.pillFill, RoundedCornerShape(16.dp))
            .border(1.dp, Palette.pillBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** GitHub mark, from the official path data. */
private val githubPathData =
    "M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"

@Composable
private fun GitHubMark() {
    val vector = remember {
        ImageVector.Builder(
            name = "github",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(githubPathData).toNodes(),
                fill = SolidColor(Palette.textPrimary),
            )
        }.build()
    }
    Icon(
        painter = rememberVectorPainter(vector),
        contentDescription = "Continue with GitHub",
        tint = Palette.textPrimary,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun SignInButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(
                brush = Brush.horizontalGradient(
                    listOf(Palette.buttonStart, Palette.buttonMid, Palette.buttonEnd),
                ),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Palette.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * The sign-in screen, built to his reference: dark page, wordmark top-left,
 * large heading, underline fields, one gradient button, glass pills.
 */
@Composable
fun SignInScreen(
    busy: Boolean,
    error: String?,
    onCreateProfile: () -> Unit,
    onForgetPassword: () -> Unit,
    onSubmit: (email: String, password: String, remember: Boolean) -> Unit,
    onGitHub: () -> Unit,
    onGoogle: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var remember by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.page)
            .padding(horizontal = PagePadding),
    ) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WordmarkGlyph()
            Spacer(Modifier.width(8.dp))
            Text(
                text = "ENLAZ",
                color = Palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp,
            )
        }
        Spacer(Modifier.height(30.dp))
        Text(
            text = "Log in the account",
            color = Palette.textPrimary,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Build your career through what you actually do not just where you studied. " +
                "Share work, ask anonymously, track applications with full visibility.",
            color = Palette.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(26.dp))
        UnderlineField(
            label = "Email",
            placeholder = "you@gmail.com",
            value = email,
            onValueChange = { email = it },
            enabled = !busy,
        )
        Spacer(Modifier.height(18.dp))
        UnderlineField(
            label = "Password",
            placeholder = "Enter your password",
            value = password,
            onValueChange = { password = it },
            isPassword = true,
            enabled = !busy,
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(1.dp, Palette.underline, RoundedCornerShape(4.dp))
                    .clickable(enabled = !busy) { remember = !remember },
                contentAlignment = Alignment.Center,
            ) {
                if (remember) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Palette.textPrimary, RoundedCornerShape(2.dp)),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("Remember me", color = Palette.textPrimary, fontSize = 12.5.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = "Forget password?",
                color = Palette.textPrimary,
                fontSize = 12.5.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(enabled = !busy, onClick = onForgetPassword),
            )
        }
        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(text = it, color = Palette.link, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(20.dp))
        SignInButton(
            label = if (busy) "Signing in…" else "Sign in",
            enabled = !busy && email.isNotBlank() && password.isNotBlank(),
            onClick = { onSubmit(email.trim(), password, remember) },
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("New Here ? ", color = Palette.textPrimary, fontSize = 12.5.sp)
            Text(
                text = "Create your Profile",
                color = Palette.link,
                fontSize = 12.5.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(enabled = !busy, onClick = onCreateProfile),
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        ) {
            // The Google pill returns here once the Google OAuth client exists.
            GlassPill {
                Box(Modifier.clickable(enabled = !busy, onClick = onGitHub)) { GitHubMark() }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}
