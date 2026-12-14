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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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

    LightPage {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButtonTint(AIcons.back, "Back", onClick = onBack)
                Text("Profile", color = Light.text, fontSize = 17.sp, modifier = Modifier.padding(start = 4.dp))
            }
            Spacer(Modifier.height(30.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(78.dp)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable(onClick = onOpenSettings)
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Account settings", color = Light.text, fontSize = 17.sp)
            }
            Text(
                "Sign out, or delete the account and everything stored with it.",
                color = Light.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
        }
    }
}
