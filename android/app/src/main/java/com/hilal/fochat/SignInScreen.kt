package com.hilal.fochat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The light page every rebuilt screen sits on: near-white at the top, pale blue at the foot. */
@Composable
internal fun LightPageBackground() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Light.gradTop, Light.gradBottom))),
    )
}

/** One capsule field: white pill, soft shadow, label above it. */
@Composable
internal fun PillField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Light.inkSoft, fontSize = 14.sp)
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .shadow(14.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                .background(Light.white, RoundedCornerShape(50))
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Light.inkSoft, fontSize = 17.sp)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = TextStyle(color = Light.ink, fontSize = 17.sp),
                    cursorBrush = SolidColor(Light.ink),
                    visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private val githubPathData =
    "M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"

@Composable
private fun GoogleMark() {
    Image(
        painter = painterResource(id = R.drawable.g_logo),
        contentDescription = "Continue with Google",
        modifier = Modifier.size(26.dp),
    )
}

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
                fill = SolidColor(Light.ink),
            )
        }.build()
    }
    Icon(
        painter = rememberVectorPainter(vector),
        contentDescription = "Continue with GitHub",
        tint = Light.ink,
        modifier = Modifier.size(26.dp),
    )
}

/**
 * The sign-in screen in the light language of his eight references: our wordmark top-left,
 * one large heading, two capsule fields, one blue button, the two sign-in marks in white circles.
 * The careers paragraph that used to sit under the heading is gone.
 */
@Composable
fun SignInScreen(
    busy: Boolean,
    error: String?,
    onCreateProfile: () -> Unit,
    onForgetPassword: () -> Unit,
    onSubmit: (email: String, password: String) -> Unit,
    onGitHub: () -> Unit,
    onGoogle: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val ready = email.isNotBlank() && password.isNotBlank() && !busy

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 700.dp
        LightPageBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 26.dp)
                .padding(bottom = 96.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(if (compact) 18.dp else 34.dp))
                Image(
                    painter = painterResource(id = R.drawable.asterion_logo_white),
                    contentDescription = "Asterion",
                    colorFilter = ColorFilter.tint(Light.ink),
                    modifier = Modifier
                        .width(104.dp)
                        .height(15.dp),
                )
                Spacer(Modifier.height(if (compact) 34.dp else 60.dp))
                Text(
                    text = Copy.heading,
                    color = Light.ink,
                    fontSize = if (compact) 32.sp else 38.sp,
                    lineHeight = if (compact) 38.sp else 44.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-1).sp,
                )
                Spacer(Modifier.height(if (compact) 26.dp else 40.dp))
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
                    placeholder = "Enter your password",
                    value = password,
                    onValueChange = { password = it },
                    isPassword = true,
                    enabled = !busy,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Forget password?",
                        color = Light.ink,
                        fontSize = 14.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(enabled = !busy, onClick = onForgetPassword),
                    )
                }
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(text = it, color = Light.danger, fontSize = 14.sp)
                }
                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .alpha(if (ready) 1f else 0.45f)
                        .shadow(16.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                        .clip(RoundedCornerShape(50))
                        .background(Light.accent)
                        .clickable(enabled = ready) { onSubmit(email.trim(), password) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (busy) "Signing in…" else "Sign in",
                        color = Light.white,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("New here? ", color = Light.inkSoft, fontSize = 14.sp)
                    Text(
                        text = "Create your profile",
                        color = Light.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(enabled = !busy, onClick = onCreateProfile),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 26.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .shadow(14.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(RoundedCornerShape(50))
                    .background(Light.white)
                    .clickable(enabled = !busy, onClick = onGoogle),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleMark()
                    Spacer(Modifier.width(10.dp))
                    Text("Google", color = Light.ink, fontSize = 16.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .shadow(14.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(RoundedCornerShape(50))
                    .background(Light.white)
                    .clickable(enabled = !busy, onClick = onGitHub),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GitHubMark()
                    Spacer(Modifier.width(10.dp))
                    Text("GitHub", color = Light.ink, fontSize = 16.sp)
                }
            }
        }
    }
}


/** The wordmark, drawn in ink on the light page. */
@Composable
internal fun AuthWordmark() {
    Image(
        painter = painterResource(id = R.drawable.asterion_logo_white),
        contentDescription = "Asterion",
        colorFilter = ColorFilter.tint(Light.ink),
        modifier = Modifier
            .width(104.dp)
            .height(15.dp),
    )
}

/** One large heading, the same size on every auth screen. */
@Composable
internal fun AuthTitle(text: String, compact: Boolean = false) {
    Text(
        text = text,
        color = Light.ink,
        fontSize = if (compact) 30.sp else 36.sp,
        lineHeight = if (compact) 36.sp else 42.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-1).sp,
    )
}

/** The grey line under a heading. */
@Composable
internal fun AuthNote(text: String) {
    Text(
        text = text,
        color = Light.inkSoft,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        modifier = Modifier.padding(end = 14.dp),
    )
}

/** The one blue button every auth screen uses. */
@Composable
internal fun AuthButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(16.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
            .clip(RoundedCornerShape(50))
            .background(Light.accent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Light.white, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}
