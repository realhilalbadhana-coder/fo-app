package com.hilal.fochat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home: our mark, the hero question, three plain suggestions, Chat/Task switch, capsule.
 * The mark sits about a third down the page and the background is white fading into one
 * wide soft blue glow behind the capsule. The menu button opens the drawer.
 */
@Composable
fun HomeScreen(
    onStart: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    onOpenConversation: (ChatSummary) -> Unit = {},
    onSignedOut: () -> Unit = {},
    taskEnabled: Boolean = false,
    hasPassword: Boolean = true,
    onVoiceStart: () -> Unit = {},
    onPickStart: () -> Unit = {},
    onSendText: (String) -> Unit = {},
    onSendTask: (String) -> Unit = {},
    greetingName: String = "",
    initialTab: Int = 0,
    startWithPicker: Boolean = false,
    startDraft: String = "",
    keyboardUp: Boolean = false,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var draft by remember { mutableStateOf(startDraft) }
    val firstName = greetingName
    var tab by remember { mutableStateOf(initialTab) }
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(startWithPicker) }
    var more by remember { mutableStateOf(false) }
    var drawerChats by remember { mutableStateOf<List<ChatSummary>>(emptyList()) }

    Box(Modifier.fillMaxSize()) {
        run {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Light.gradTop, if (tab == 1) Light.taskGradBottom else Light.gradBottom),
                        ),
                    ),
            ) {
                Column(Modifier.fillMaxSize()) {
                    HomeHeader(
                        onMenu = { drawer = true },
                        onAvatar = { profile = true },
                        onNewChat = onStart,
                    )
                    Spacer(Modifier.weight(0.85f))
                    Image(
                        painter = painterResource(R.drawable.asterion_logo_white),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Light.ink),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(92.dp)
                            .height(13.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = if (tab == 0) {
                            if (firstName.isBlank()) "Let's jump in" else "Let's jump in, $firstName"
                        } else {
                            "Ready to roll! What's the task?"
                        },
                        color = Light.ink,
                        fontSize = 32.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                    )
                    Spacer(Modifier.height(34.dp))
                    val rows = if (tab == 0) chatSuggestions else taskSuggestions
                    rows.forEach { row ->
                        SuggestionRow(row.first, row.second)
                    }
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(10.dp))
                    if (taskEnabled) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Segmented(activeIndex = tab, onSelect = { tab = it })
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Composer(
                        value = draft,
                        onValueChange = { draft = it },
                        onSend = {
                            val text = draft.trim()
                            if (text.isNotEmpty()) {
                                draft = ""
                                if (tab == 1) onSendTask(text) else onSendText(text)
                            }
                        },
                        onPlus = onPickStart,
                        onVoice = onVoiceStart,
                        onMore = if (tab == 0) ({ more = true }) else null,
                        placeholder = if (tab == 0) "" else "Describe the task",
                        speakLabel = tab == 0,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (keyboardUp) Spacer(Modifier.height(300.dp))
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        if (more) {
            Box(Modifier.fillMaxSize().clickable { more = false })
            Box(Modifier.fillMaxSize().padding(end = 24.dp, bottom = 118.dp), contentAlignment = Alignment.BottomEnd) {
                androidx.compose.material3.DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Choose model", color = Light.ink, fontSize = 15.sp) },
                        onClick = { more = false; picker = true },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("New chat", color = Light.ink, fontSize = 15.sp) },
                        onClick = { more = false; onStart() },
                    )
                }
            }
        }

        LaunchedEffect(drawer) {
            if (!drawer) return@LaunchedEffect
            val chats = withContext(Dispatchers.IO) { Api.historyList(context) }
            val tasks = withContext(Dispatchers.IO) { Api.taskConversations(context) }
            val merged = mutableListOf<ChatSummary>()
            if (chats is ApiResult.Ok) merged += chats.value
            if (tasks is ApiResult.Ok) {
                merged += tasks.value.map {
                    ChatSummary(id = it.id, title = it.title, updatedAt = it.startedAt, turnCount = 0, isTask = true)
                }
            }
            drawerChats = ThreadList.merge(
                merged.filter { !it.isTask },
                merged.filter { it.isTask },
            )
        }

        if (drawer) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x08000000))
                    .clickable { drawer = false },
            )
            DrawerPanel(
                chats = drawerChats,
                onOpenConversation = {
                    drawer = false
                    onOpenConversation(it)
                },
                chatsNote = if (drawerChats.isEmpty()) "Your chats and tasks will appear here." else null,
                onClose = { drawer = false },
                onOpenChat = {
                    drawer = false
                    onOpenChat(it)
                },
                onSettings = {
                    drawer = false
                    settings = true
                },
                onOpenSection = { key ->
                    drawer = false
                    section = key
                },
            )
        }

        if (picker) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable { picker = false },
            )
            ModelPickerPanel(onPick = { picker = false }, onClose = { picker = false })
        }

        if (profile) {
            ProfileScreen(
                email = com.hilal.fochat.TokenStore.email(
                    androidx.compose.ui.platform.LocalContext.current,
                ),
                onBack = { profile = false },
                onOpenSettings = {
                    profile = false
                    settings = true
                },
            )
        }

        section?.let { key ->
            SectionRouter(key) { section = null }
        }

        if (settings) {
            SettingsScreen(
                hasPassword = hasPassword,
                onBack = { settings = false },
                onSignedOut = {
                    settings = false
                    onSignedOut()
                },
            )
        }
    }
}

private val chatSuggestions = listOf(
    AIcons.lineFace to "Build a 30-day coding\nplan",
    AIcons.linePerson to "Fit workouts around\nmy meetings",
    AIcons.lineMask to "Plan a date night I'd\nactually love",
)

private val taskSuggestions = listOf(
    AIcons.lineChart to "Flag unusual charges\nin my inbox",
    AIcons.lineWrench to "Fix slow Wi-Fi step by\nstep",
    AIcons.lineChart to "Find duplicate paid\nsubscriptions",
)

/** Header copied from the reference: menu, name and chevron, pencil, avatar. */
@Composable
private fun HomeHeader(onMenu: () -> Unit, onAvatar: () -> Unit, onNewChat: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonTint(AIcons.menu, "Menu", Light.ink, 26, onClick = onMenu)
        Spacer(Modifier.width(10.dp))
        Text("Asterion", color = Light.ink, fontSize = 22.sp)
        Spacer(Modifier.width(6.dp))
        AIcon(AIcons.chevronDown, contentDescription = null, tint = Light.inkSoft, size = 20.dp)
        Spacer(Modifier.weight(1f))
        IconButtonTint(AIcons.pencilDotted, "New chat", Light.ink, 24, onClick = onNewChat)
        Box(
            modifier = Modifier
                .padding(start = 4.dp, end = 6.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(Light.avatar)
                .pressable(onClick = onAvatar),
            contentAlignment = Alignment.Center,
        ) {
            Text("H", color = Light.ink, fontSize = 15.sp)
        }
    }
}

/** One suggestion: a thin line icon, then two lines of text. */
@Composable
private fun SuggestionRow(icon: Int, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, contentDescription = null, tint = Light.ink, size = 24.dp)
        Spacer(Modifier.width(20.dp))
        Text(label, color = Light.ink, fontSize = 19.sp, lineHeight = 26.sp)
    }
}
