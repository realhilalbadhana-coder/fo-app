package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The drawer over a dimmed home: menu rows, a Notebooks section, and the bottom bar. */
@Composable
fun DrawerScreen() {
    Box(Modifier.fillMaxSize()) {
        HomeScreen()
        Box(Modifier.fillMaxSize().background(Color(0x33000000)))
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(310.dp)
                .background(Light.white)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Asterion", color = Light.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                IconButtonTint(AIcons.search, "Search", Light.text, 22)
                IconButtonTint(AIcons.close, "Close", Light.text, 22)
            }
            Spacer(Modifier.height(18.dp))
            DrawerRow(AIcons.library, "Library")
            DrawerRow(AIcons.image, "Images")
            DrawerRow(AIcons.clock, "Scheduled")
            DrawerRow(AIcons.cap, "Students")
            DrawerRow(AIcons.more, "More")
            Spacer(Modifier.height(20.dp))
            Text("Notebooks", color = Light.textSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AIcon(AIcons.plus, size = 22.dp)
                Text(
                    "New notebook",
                    color = Light.text,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 18.dp),
                )
            }
            NotebookRow("Applications autumn", 1f)
            NotebookRow("Landlord and the heater", 1f)
            NotebookRow("Srinagar weekend ideas", 0.45f)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Light.tile),
                    contentAlignment = Alignment.Center,
                ) {
                    AIcon(AIcons.gear, contentDescription = "Settings", size = 22.dp)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Light.accent)
                        .pressable(onClick = {})
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AIcon(AIcons.pencil, tint = Light.white, size = 18.dp)
                    Text("Chat", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(@DrawableRes icon: Int, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = {})
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, size = 24.dp)
        Text(label, color = Light.text, fontSize = 20.sp, modifier = Modifier.padding(start = 20.dp))
    }
}

@Composable
private fun NotebookRow(name: String, fade: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(fade)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(AIcons.notebook, size = 22.dp)
        Text(
            name,
            color = Light.text,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 18.dp),
        )
    }
}
