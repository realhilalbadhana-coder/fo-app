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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The recovery code, in the same dark language as sign-in: the code sits on one
 * soft glass panel, the confirm box is the same square as "Remember me", and the
 * button is the same slim gradient.
 */
@Composable
fun RecoveryCodeScreen(result: SignupResult, onSaved: () -> Unit) {
    var confirmed by remember { mutableStateOf(false) }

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
                    text = "Save your recovery code",
                    color = Palette.textPrimary,
                    fontSize = 36.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Shown once. It is the only way back into your account if you forget your password.",
                    modifier = Modifier.padding(end = 26.dp),
                    color = Palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
                Spacer(Modifier.height(30.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Palette.pillFill, RoundedCornerShape(14.dp))
                        .background(Palette.pillTint, RoundedCornerShape(14.dp))
                        .border(1.dp, Palette.pillBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = result.recoveryCode,
                        color = Palette.textPrimary,
                        fontSize = 19.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.dp, Palette.underline, RoundedCornerShape(3.dp))
                            .clickable { confirmed = !confirmed },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (confirmed) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .background(Palette.textPrimary, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("I saved this code somewhere safe", color = Palette.textPrimary, fontSize = 12.sp)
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
                        .clickable(enabled = confirmed, onClick = onSaved),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Continue",
                        color = if (confirmed) Palette.textPrimary else Palette.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
