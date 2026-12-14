package com.hilal.fochat

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

/** The drawer panel on its own, over whatever is behind it. */
@Composable
fun DrawerPanel(
    onClose: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    onSettings: () -> Unit = {},
    onOpenSection: (String) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(318.dp)
            .background(Light.white)
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Asterion", color = Light.text, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            IconButtonTint(AIcons.search, "Search", Light.textSecondary, 22, onClick = { onOpenSection("search") })
            IconButtonTint(AIcons.close, "Close", Light.textSecondary, 22, onClick = onClose)
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            DrawerRow(AIcons.library, "Library") { onOpenSection("library") }
            DrawerRow(AIcons.image, "Images") { onOpenSection("images") }
            DrawerRow(AIcons.clock, "Scheduled") { onOpenSection("scheduled") }
            DrawerRow(AIcons.cap, "Students") { onOpenSection("students") }
            DrawerRow(AIcons.more, "More") { onOpenSection("more") }
            Spacer(Modifier.height(22.dp))
            Text("Notebooks", color = Light.textSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable(onClick = { onOpenSection("notebooks") })
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AIcon(AIcons.plus, size = 21.dp, tint = Light.textSecondary)
                Text(
                    "New notebook",
                    color = Light.text,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(start = 18.dp),
                )
            }
            NotebookRow("Applications autumn", 1f)
            NotebookRow("Landlord and the heater", 1f)
            NotebookRow("Srinagar weekend ideas", 0.5f)
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("All", color = Light.textSecondary, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                AIcon(AIcons.filter, size = 18.dp, tint = Light.textSecondary)
            }
            Spacer(Modifier.height(4.dp))
            ChatRow("Landlord and the broken heater") { onOpenChat("Landlord and the broken heater") }
            ChatRow("What a VPN actually does") { onOpenChat("What a VPN actually does") }
            ChatRow("Cheap weekend near Srinagar") { onOpenChat("Cheap weekend near Srinagar") }
            Spacer(Modifier.height(12.dp))
        }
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
                    .background(Light.tile)
                    .pressable(onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.gear, contentDescription = "Settings", size = 21.dp, tint = Light.textSecondary)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Light.accent)
                    .pressable(onClick = onClose)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AIcon(AIcons.pencil, tint = Light.white, size = 18.dp)
                Text("Chat", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** The drawer over a barely dimmed home, for previews. */
@Composable
fun DrawerScreen() {
    Box(Modifier.fillMaxSize()) {
        HomeScreen()
        Box(Modifier.fillMaxSize().background(Color(0x12000000)))
        DrawerPanel()
    }
}

@Composable
private fun ChatRow(title: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = Light.textSecondary,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DrawerRow(@DrawableRes icon: Int, label: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, size = 22.dp, tint = Light.textSecondary)
        Text(label, color = Light.text, fontSize = 19.sp, modifier = Modifier.padding(start = 20.dp))
    }
}

@Composable
private fun NotebookRow(name: String, fade: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(fade)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(AIcons.notebook, size = 21.dp, tint = Light.textSecondary)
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
