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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The drawer panel on its own, over whatever is behind it. Full width, plain rows. */
@Composable
fun DrawerPanel(
    onClose: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    onSettings: () -> Unit = {},
    onOpenSection: (String) -> Unit = {},
    chats: List<ChatSummary> = emptyList(),
    onOpenConversation: (ChatSummary) -> Unit = {},
    chatsNote: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Light.gradTop)
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(26.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Asterion",
                color = Light.ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            IconButtonTint(AIcons.search, "Search", Light.ink, 26, onClick = { onOpenSection("search") })
            Spacer(Modifier.width(14.dp))
            IconButtonTint(AIcons.close, "Close", Light.ink, 26, onClick = onClose)
        }
        Spacer(Modifier.height(26.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (chats.isNotEmpty()) {
                Text("Chats", color = Light.inkSoft, fontSize = 19.sp)
                Spacer(Modifier.height(4.dp))
                chats.forEach { chat ->
                    // Same icon for both kinds: the title says what it was, and the row
                    // does not imply a state it cannot know.
                    DrawerRow(icon = AIcons.notebook, label = chat.title) { onOpenConversation(chat) }
                }
                Spacer(Modifier.height(22.dp))
            } else if (chatsNote != null) {
                Text(chatsNote, color = Light.textSecondary, fontSize = 15.sp)
                Spacer(Modifier.height(22.dp))
            }
            DrawerRow(AIcons.library, "Library") { onOpenSection("library") }
            DrawerRow(AIcons.image, "Images") { onOpenSection("images") }
            DrawerRow(AIcons.clock, "Scheduled") { onOpenSection("scheduled") }
            DrawerRow(AIcons.cap, "Students") { onOpenSection("students") }
            DrawerRow(AIcons.more, "More") { onOpenSection("more") }
            Spacer(Modifier.height(30.dp))
            Text("Notebooks", color = Light.inkSoft, fontSize = 19.sp)
            Spacer(Modifier.height(8.dp))
            DrawerRow(AIcons.plus, "New notebook") { onOpenSection("notebooks") }
            DrawerRow(AIcons.notebook, "All notebooks", faded = true) { onOpenSection("notebooks") }
            Spacer(Modifier.height(20.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(12.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(CircleShape)
                    .background(Light.white)
                    .pressable(onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.gear, contentDescription = "Settings", size = 24.dp, tint = Light.ink)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Light.accent)
                    .pressable(onClick = onClose)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AIcon(AIcons.pencil, tint = Light.white, size = 20.dp)
                Text(
                    "Chat",
                    color = Light.white,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}

/** One plain row: icon, then the word, nothing else. */
@Composable
private fun DrawerRow(
    @DrawableRes icon: Int,
    label: String,
    faded: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (faded) Light.textSecondary else Light.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pressable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
            AIcon(icon, contentDescription = null, tint = tint, size = 24.dp)
        }
        Text(
            label,
            color = tint,
            fontSize = 21.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 18.dp),
        )
    }
}

/** The drawer over a barely dimmed home, for previews. */
@Composable
fun DrawerScreen() {
    Box(Modifier.fillMaxSize()) {
        HomeScreen()
        DrawerPanel()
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

