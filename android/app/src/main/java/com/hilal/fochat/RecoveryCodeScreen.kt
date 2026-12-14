package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The recovery code, shown once. The warning stays, the code sits on one white card in a
 * monospace face, and the button only wakes up when the box is ticked.
 */
@Composable
fun RecoveryCodeScreen(result: SignupResult, onSaved: () -> Unit) {
    var confirmed by remember { mutableStateOf(false) }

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
                AuthTitle("Save your recovery code")
                Spacer(Modifier.height(12.dp))
                AuthNote("Shown once. It is the only way back into your account if you forget your password.")
                Spacer(Modifier.height(30.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Light.white)
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                ) {
                    Text(
                        text = result.recoveryCode,
                        color = Light.ink,
                        fontSize = 21.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                }
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (confirmed) Light.accent else Light.white)
                            .border(1.5.dp, if (confirmed) Light.accent else Light.inkSoft, RoundedCornerShape(7.dp))
                            .clickable { confirmed = !confirmed },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (confirmed) {
                            AIcon(AIcons.tick, contentDescription = null, tint = Light.white, size = 16.dp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("I saved this code somewhere safe", color = Light.ink, fontSize = 15.sp)
                }
                Spacer(Modifier.height(26.dp))
                AuthButton(text = "Continue", enabled = confirmed, onClick = onSaved)
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
