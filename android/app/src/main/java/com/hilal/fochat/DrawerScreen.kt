package com.hilal.fochat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Full-width navigation, with flat rows and a footer that stays above system controls. */
@Composable
fun DrawerPanel(
    onClose: () -> Unit = {},
    onNewChat: () -> Unit = {},
    onSettings: () -> Unit = {},
    onLibrary: () -> Unit = {},
    onSearch: () -> Unit = {},
    onChooseModel: () -> Unit = {},
    onAllChats: () -> Unit = {},
    chats: List<ChatSummary> = emptyList(),
    notebooks: List<NotebookSummary> = emptyList(),
    scheduledEnabled: Boolean = false,
    imagesEnabled: Boolean = false,
    studentsEnabled: Boolean = false,
    onStudents: (() -> Unit)? = null,
    onImages: (() -> Unit)? = null,
    onScheduled: (() -> Unit)? = null,
    onNewNotebook: (() -> Unit)? = null,
    onAllNotebooks: (() -> Unit)? = null,
    onOpenNotebook: (NotebookSummary) -> Unit = {},
    onOpenConversation: (ChatSummary) -> Unit = {},
    chatsNote: String? = null,
    simulatedInsets: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Light.page)
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(simulatedInsets),
    ) {
        Spacer(Modifier.height(17.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 28.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Asterion", color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            DrawerHeaderIcon(AIcons.search, "Search chats and tasks", onSearch)
            DrawerHeaderIcon(AIcons.close, "Close drawer", onClose)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            DrawerRow(AIcons.hLibrary, "Library", onClick = onLibrary)
            if (imagesEnabled && onImages != null) DrawerRow(AIcons.hImages, "Images", onClick = onImages)
            if (scheduledEnabled && onScheduled != null) DrawerRow(AIcons.clock, "Scheduled", onClick = onScheduled)
            if (studentsEnabled && onStudents != null) DrawerRow(AIcons.hStudents, "Students", onClick = onStudents)
            DrawerRow(AIcons.hModel, "Choose model", onClick = onChooseModel)
            Spacer(Modifier.height(29.dp))
            if (onNewNotebook != null && onAllNotebooks != null) {
                Text("Notebooks", color = Light.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.height(13.dp))
                DrawerRow(AIcons.hNewNotebook, "New notebook", onClick = onNewNotebook)
                notebooks.take(4).forEach { notebook ->
                    DrawerRow(AIcons.hNotebook, notebook.name) { onOpenNotebook(notebook) }
                }
                DrawerRow(AIcons.hMore, "All notebooks", muted = true, onClick = onAllNotebooks)
                Spacer(Modifier.height(26.dp))
            }
            Text("Chats", color = Light.textSecondary, fontSize = 14.sp)
            Spacer(Modifier.height(13.dp))
            DrawerRow(AIcons.hNewChat, "New chat", onClick = onNewChat)
            chats.take(4).forEach { chat ->
                DrawerRow(AIcons.hChatBranch, chat.title, pinned = chat.pinned) { onOpenConversation(chat) }
            }
            if (chats.isEmpty() && chatsNote != null) {
                Text(chatsNote, color = Light.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 9.dp))
            }
            DrawerRow(AIcons.hMore, "All chats", muted = true, onClick = onAllChats)
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp).shadow(9.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                    .clip(CircleShape).background(Light.white).pressable(onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.gear, contentDescription = "Settings", size = 23.dp, tint = Light.ink)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.height(48.dp).clip(CircleShape).background(Light.accent)
                    .pressable(onClick = onNewChat).padding(start = 9.dp, end = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RefComposeMark(onClick = null, size = 24.dp, tint = Light.white)
                Spacer(Modifier.width(3.dp))
                Text("Chat", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun DrawerHeaderIcon(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        AIcon(icon, contentDescription = label, tint = Light.ink, size = 24.dp)
    }
}

@Composable
private fun DrawerRow(@DrawableRes icon: Int, label: String, muted: Boolean = false, pinned: Boolean = false, onClick: () -> Unit) {
    val tint = if (muted) Light.textSecondary else Light.ink
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).pressable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, tint = tint, size = 22.dp)
        Spacer(Modifier.width(18.dp))
        Text(label, color = tint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (pinned) Icon(painterResource(RefPin), contentDescription = "Pinned", tint = Light.textSecondary, modifier = Modifier.padding(start = 8.dp).size(15.dp))
    }
}

/** Library and search show history already returned for the signed-in account, never sample rows. */
@Composable
internal fun DrawerHistory(
    title: String,
    chats: List<ChatSummary>,
    loading: Boolean,
    note: String?,
    search: Boolean,
    onBack: () -> Unit,
    onOpen: (ChatSummary) -> Unit,
) {
    var query by remember(search) { mutableStateOf("") }
    val visible = ThreadList.filterTitles(chats, query)
    Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DrawerHeaderIcon(AIcons.back, "Back to drawer", onBack)
            Text(title, color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium)
        }
        if (search) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(Light.white).padding(horizontal = 14.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AIcon(AIcons.search, tint = Light.inkSoft, size = 21.dp)
                Spacer(Modifier.width(11.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = Light.ink, fontSize = 16.sp),
                    singleLine = true,
                    cursorBrush = SolidColor(Light.accent),
                    decorationBox = { field -> Box { if (query.isEmpty()) Text("Find by title", color = Light.textSecondary, fontSize = 16.sp); field() } },
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        if (visible.isEmpty()) {
            val status = when {
                loading -> "Loading history…"
                note != null -> note
                query.isNotBlank() -> "No titles match your search."
                else -> "No saved conversations yet."
            }
            Text(status, color = Light.textSecondary, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
        } else {
            if (note != null) Text(note, color = Light.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            LazyColumn {
                items(visible, key = { (if (it.isTask) "task:" else "chat:") + it.id }) { chat ->
                    DrawerRow(AIcons.hChatBranch, chat.title, pinned = chat.pinned) { onOpen(chat) }
                }
            }
        }
    }
}

@Composable
fun DrawerScreen() {
    DrawerPanel()
}
