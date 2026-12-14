package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The plus sheet over a dimmed home. Top corners 28dp, two tiles then four rows. */
@Composable
fun PlusSheetScreen() {
    Box(Modifier.fillMaxSize()) {
        HomeScreen()
        Box(Modifier.fillMaxSize().background(Color(0x33000000)))
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Light.white)
                .verticalScroll(rememberScrollState())
                .padding(top = 10.dp, bottom = 26.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .background(Color(0xFFD8DAE0), RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SheetTile("Photos", AIcons.image, Modifier.weight(1f))
                SheetTile("Camera", AIcons.camera, Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            SheetRow(AIcons.canvas, "Create images", "Visualise and edit")
            SheetRow(AIcons.video, "Create videos", "Bring ideas to life")
            SheetRow(AIcons.music, "Create music", "Make audio tracks")
            SheetRow(AIcons.canvas, "Canvas", "", showDot = true)
        }
    }
}

@Composable
private fun SheetTile(label: String, @DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Light.tile),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AIcon(icon, size = 26.dp)
        Spacer(Modifier.height(10.dp))
        Text(label, color = Light.text, fontSize = 14.sp)
    }
}

@Composable
private fun SheetRow(@DrawableRes icon: Int, title: String, subtitle: String, showDot: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, size = 24.dp)
        Column(Modifier.padding(start = 18.dp).weight(1f)) {
            Text(title, color = Light.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Light.textSecondary, fontSize = 13.sp)
            }
        }
        if (showDot) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Light.accent),
            )
            Spacer(Modifier.width(2.dp))
        }
    }
}
