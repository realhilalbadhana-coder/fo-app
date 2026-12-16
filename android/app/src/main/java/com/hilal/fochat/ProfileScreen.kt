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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Account and profile. Shows what we actually know: the address the person signed
 * in with, and the two account actions. No invented fields.
 */
@Composable
fun ProfileScreen(email: String?, onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val initial = email?.trim()?.firstOrNull()?.uppercase() ?: "A"

    Box(Modifier.fillMaxSize()) {
        LightPageBackground()
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButtonTint(AIcons.back, "Back", Light.ink, 24, onClick = onBack)
                Spacer(Modifier.width(6.dp))
                Text("Profile", color = Light.ink, fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            }
            Spacer(Modifier.height(30.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Light.avatar),
                contentAlignment = Alignment.Center,
            ) {
                Text(initial, color = Light.textSecondary, fontSize = 30.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = email?.trim().orEmpty().ifEmpty { "Signed in" },
                color = Light.heading,
                fontSize = 19.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (email.isNullOrBlank()) "This account was created with a sign-in provider." else "Email account",
                color = Light.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(40.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Light.white)
                    .pressable(onClick = onOpenSettings)
                    .padding(horizontal = 22.dp, vertical = 18.dp),
            ) {
                Text("Account settings", color = Light.ink, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Sign out, or delete the account and everything stored with it.",
                    color = Light.inkSoft,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}
