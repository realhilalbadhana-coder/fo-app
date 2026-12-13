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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PagePadding = 30.dp

/** The page, with the reference's soft bloom rising from the bottom right. */
@Composable
private fun PageBackground() {
    val density = LocalDensity.current
    val pageWidthPx = with(density) { 393.dp.toPx() }
    val pageHeightPx = with(density) { 852.dp.toPx() }
    val widePx = with(density) { 900.dp.toPx() }
    val corePx = with(density) { 520.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.page)
            .background(
                Brush.radialGradient(
                    colors = listOf(Palette.bloomWide, Palette.bloomFade, Palette.page),
                    center = Offset(pageWidthPx, pageHeightPx),
                    radius = widePx,
                ),
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(Palette.bloomCore, Palette.bloom, Palette.bloomFade, Palette.page),
                    center = Offset(pageWidthPx, pageHeightPx),
                    radius = corePx,
                ),
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(Palette.bloomCore, Palette.bloom, Palette.bloomFade),
                    center = Offset(pageWidthPx, pageHeightPx),
                    radius = with(density) { 240.dp.toPx() },
                ),
            ),
    )
}

@Composable
private fun WordmarkGlyph() {
    Box(
        modifier = Modifier
            .size(19.dp)
            .background(Palette.textPrimary, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.8.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(9.5.dp)
                        .height(1.4.dp)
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
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
        )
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

@Composable
private fun GlassPill(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(48.dp)
            .background(Palette.pillFill, RoundedCornerShape(14.dp))
            .border(1.dp, Palette.pillBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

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
        modifier = Modifier.size(18.dp),
    )
}

/**
 * The sign-in screen, built to his reference: dark page with a bloom from the
 * bottom right, wordmark top-left, large heading, tight underline fields, one
 * slim gradient button, small glass pills.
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

    Box(Modifier.fillMaxSize()) {
        PageBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PagePadding),
        ) {
            Spacer(Modifier.height(30.dp))
            // His logo, at the height the reference's wordmark lockup occupies.
            Image(
                painter = painterResource(id = R.drawable.asterion_logo_white),
                contentDescription = "Asterion",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .height(18.dp),
            )
            Spacer(Modifier.height(58.dp))
            Text(
                text = Copy.heading,
                color = Palette.textPrimary,
                fontSize = 39.sp,
                lineHeight = 43.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = Copy.subhead,
                modifier = Modifier.padding(end = 104.dp),
                color = Palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(46.dp))
            UnderlineField(
                label = "Email",
                placeholder = "you@gmail.com",
                value = email,
                onValueChange = { email = it },
                enabled = !busy,
            )
            Spacer(Modifier.height(19.dp))
            UnderlineField(
                label = "Password",
                placeholder = "Enter your password",
                value = password,
                onValueChange = { password = it },
                isPassword = true,
                enabled = !busy,
            )
            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(1.dp, Palette.underline, RoundedCornerShape(3.dp))
                        .clickable(enabled = !busy) { remember = !remember },
                    contentAlignment = Alignment.Center,
                ) {
                    if (remember) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(Palette.textPrimary, RoundedCornerShape(2.dp)),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text("Remember me", color = Palette.textPrimary, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Forget password?",
                    color = Palette.textPrimary,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(enabled = !busy, onClick = onForgetPassword),
                )
            }
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(text = it, color = Palette.link, fontSize = 11.5.sp)
            }
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = Palette.buttonEdge,
                        spotColor = Palette.buttonEdge,
                    )
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Palette.buttonStart, Palette.buttonMid, Palette.buttonEnd),
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .border(1.dp, Palette.buttonEdge, RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy && email.isNotBlank() && password.isNotBlank()) {
                        onSubmit(email.trim(), password, remember)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (busy) "Signing in…" else "Sign in",
                    color = Palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("New Here ? ", color = Palette.textPrimary, fontSize = 12.sp)
                Text(
                    text = "Create your Profile",
                    color = Palette.link,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(enabled = !busy, onClick = onCreateProfile),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left slot: Google, the moment its client id exists.
                Spacer(Modifier.width(96.dp))
                // Centre slot: Apple, once there is a paid Apple developer account.
                Spacer(Modifier.width(96.dp))
                GlassPill {
                    Box(Modifier.clickable(enabled = !busy, onClick = onGitHub)) { GitHubMark() }
                }
            }
            Spacer(Modifier.height(150.dp))
        }
    }
}
