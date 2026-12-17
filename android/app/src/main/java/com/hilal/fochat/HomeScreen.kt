package com.hilal.fochat

import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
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
    notebooksEnabled: Boolean = false,
    scheduledEnabled: Boolean = false,
    imagesEnabled: Boolean = false,
    studentsEnabled: Boolean = false,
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
    keyboardInset: androidx.compose.ui.unit.Dp = 300.dp,
    startFocused: Boolean = false,
    // Previews only: the harness reports no system insets, so a preview passes the status and
    // navigation bar heights here to show the content clearing them. Zero on a device.
    simulatedInsets: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(0.dp),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var draft by remember { mutableStateOf(startDraft) }
    val firstName = greetingName
    var selectedTab by remember { mutableStateOf(initialTab) }
    val tab = if (taskEnabled) selectedTab else 0
    LaunchedEffect(taskEnabled) {
        if (!taskEnabled) selectedTab = 0
    }
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var historyPage by remember { mutableStateOf<String?>(null) }
    var notebookPage by remember { mutableStateOf<NotebookStart?>(null) }
    var scheduledPage by remember { mutableStateOf(false) }
    var imagesPage by remember { mutableStateOf(false) }
    var studentsPage by remember { mutableStateOf(false) }
    var drawerNotebooks by remember { mutableStateOf<List<NotebookSummary>>(emptyList()) }
    LaunchedEffect(drawer, notebooksEnabled) {
        if (!notebooksEnabled) { drawerNotebooks = emptyList(); notebookPage = null }
        if (drawer && notebooksEnabled) {
            val res = withContext(Dispatchers.IO) { Api.notebookList(context) }
            drawerNotebooks = (res as? ApiResult.Ok)?.value.orEmpty()
        }
    }
    var profile by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(startWithPicker) }
    var more by remember { mutableStateOf(false) }
    var fieldFocused by remember { mutableStateOf(startFocused) }
    // With the keyboard up the reference drops the sparkle and the heading entirely and moves
    // the rows up under the top bar, so the pill and the composer sit on the keyboard.
    val compact = fieldFocused || keyboardUp
    var drawerChats by remember { mutableStateOf<List<ChatSummary>>(emptyList()) }
    var drawerLoading by remember { mutableStateOf(false) }
    var drawerFailure by remember { mutableStateOf<String?>(null) }
    val showHistory = drawer || historyPage != null
    val visibleHistory = if (taskEnabled) drawerChats else drawerChats.filterNot { it.isTask }
    val goBackToDrawer = { historyPage = null; drawer = true }
    BackHandler(enabled = historyPage != null || drawer) {
        if (historyPage != null) goBackToDrawer() else drawer = false
    }
    fun sendNow(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        draft = ""
        if (tab == 1) onSendTask(trimmed) else onSendText(trimmed)
    }
    val dictateFill = rememberDictation { spoken -> draft = spoken }
    val dictateSend = rememberDictation { spoken -> draft = spoken; sendNow(spoken) }

    Box(Modifier.fillMaxSize()) {
        run {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Light.gradTop, if (tab == 1) Light.taskRefBottom else Light.chatRefBottom),
                        ),
                    ),
            ) {
                androidx.compose.foundation.layout.BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        // The gradient runs behind the system bars; the content keeps clear of
                        // them, so nothing sits under the status bar or the navigation bar.
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(simulatedInsets)
                        // A keyboard takes the bottom of the screen; this is the same space
                        // the real keyboard inset takes on a device, for the preview.
                        .padding(bottom = if (keyboardUp) keyboardInset else 0.dp),
                ) {
                val roomy = ((maxHeight - 630.dp) / 112.dp).coerceIn(0f, 1f)
                Column(Modifier.fillMaxSize()) {
                    HomeHeader(
                        onMenu = { drawer = true },
                        onAvatar = { profile = true },
                        onNewChat = onStart,
                    )
                    // Keep the controls outside the scroll area. Larger text or an open IME
                    // can squeeze the suggestions, but must never push the composer offscreen.
                    Column(
                        Modifier.fillMaxWidth()
                            .weight(1f, fill = compact)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Spacer(Modifier.height(if (compact) 18.dp else lerp(16.dp, 115.dp, roomy)))
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !compact,
                            enter = fadeIn(tween(240)) +
                                slideInVertically(tween(240)) { it / 8 },
                            exit = fadeOut(tween(200)) +
                                androidx.compose.animation.slideOutVertically(tween(200)) { -it / 8 },
                        ) {
                        Column {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                (fadeIn(tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                                    slideInVertically(
                                        animationSpec = tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                                    ) { it / 20 }) togetherWith
                                    fadeOut(tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            },
                            label = "mode",
                        ) { shownTab ->
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                SparkleFour(size = 37.dp)
                                Spacer(Modifier.height(22.dp))
                                Text(
                                    text = if (shownTab == 0) {
                                        if (firstName.isBlank()) "The mic is yours" else "The mic is yours, $firstName"
                                    } else {
                                        "What can I get done for you?"
                                    },
                                    color = Light.refInk,
                                    fontSize = 32.sp,
                                    lineHeight = 38.sp,
                                    letterSpacing = (-0.4).sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                                )
                            }
                        }
                        }
                        }
                        Spacer(Modifier.height(if (compact) 6.dp else lerp(16.dp, 125.dp, roomy)))
                        val rows = if (tab == 0) chatSuggestions else taskSuggestions
                        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            rows.forEach { row ->
                                SuggestionRow(row.first, row.second) {
                                    draft = row.second
                                }
                            }
                        }
                    }
                    if (!compact) Spacer(Modifier.height(10.dp))
                    if (taskEnabled) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RefSegmented(activeIndex = tab, onSelect = { selectedTab = it })
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    RefComposer(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = if (tab == 0) "Ask anything" else "Describe the task",
                        onPlus = if (tab == 0) onPickStart else null,
                        onMic = { dictateFill() },
                        onWave = { dictateSend() },
                        onSend = { sendNow(draft.trim()) },
                        onFocusChanged = { fieldFocused = it },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                }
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

        LaunchedEffect(showHistory, taskEnabled) {
            if (!showHistory) return@LaunchedEffect
            drawerLoading = true
            drawerFailure = null
            val (chats, tasks) = coroutineScope {
                val chatsRead = async(Dispatchers.IO) { Api.historyList(context) }
                val tasksRead = if (taskEnabled) async(Dispatchers.IO) { Api.taskConversations(context) } else null
                chatsRead.await() to tasksRead?.await()
            }
            val regular = (chats as? ApiResult.Ok)?.value.orEmpty()
            val taskRows = (tasks as? ApiResult.Ok)?.value.orEmpty().map {
                ChatSummary(id = it.id, title = it.title, updatedAt = it.startedAt, turnCount = 0, isTask = true)
            }
            drawerChats = ThreadList.merge(regular, taskRows, limit = Int.MAX_VALUE)
            drawerFailure = when {
                chats is ApiResult.Failure && tasks is ApiResult.Failure -> "Could not load conversation history."
                chats is ApiResult.Failure -> "Could not load chat history."
                tasks is ApiResult.Failure -> "Could not load Task history."
                else -> null
            }
            drawerLoading = false
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = drawer,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x08000000))
                    .clickable { drawer = false },
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = drawer,
            enter = fadeIn(tween(200)) + androidx.compose.animation.slideInHorizontally(tween(220)) { -it / 4 },
            exit = fadeOut(tween(150)) + androidx.compose.animation.slideOutHorizontally(tween(180)) { -it / 4 },
        ) {
            DrawerPanel(
                chats = visibleHistory,
                notebooks = if (notebooksEnabled) drawerNotebooks else emptyList(),
                onNewNotebook = if (notebooksEnabled) ({ drawer = false; notebookPage = NotebookStart(create = true) }) else null,
                onAllNotebooks = if (notebooksEnabled) ({ drawer = false; notebookPage = NotebookStart() }) else null,
                onOpenNotebook = { drawer = false; notebookPage = NotebookStart(id = it.id) },
                scheduledEnabled = scheduledEnabled,
                onScheduled = if (scheduledEnabled) ({ drawer = false; scheduledPage = true }) else null,
                imagesEnabled = imagesEnabled,
                onImages = if (imagesEnabled) ({ drawer = false; imagesPage = true }) else null,
                studentsEnabled = studentsEnabled,
                onStudents = if (studentsEnabled) ({ drawer = false; studentsPage = true }) else null,
                onOpenConversation = { drawer = false; onOpenConversation(it) },
                chatsNote = when {
                    drawerLoading -> "Loading history…"
                    drawerFailure != null -> drawerFailure
                    visibleHistory.isEmpty() -> "No saved conversations yet."
                    else -> null
                },
                onClose = { drawer = false },
                onNewChat = { drawer = false; onStart() },
                onSettings = { drawer = false; settings = true },
                onLibrary = { drawer = false; historyPage = "library" },
                onSearch = { drawer = false; historyPage = "search" },
                onChooseModel = { drawer = false; picker = true },
                onAllChats = { drawer = false; historyPage = "all_chats" },
            )
        }

        historyPage?.let { page ->
            DrawerHistory(
                title = when (page) { "search" -> "Search"; "all_chats" -> "All chats"; else -> "Library" },
                chats = if (page == "all_chats") visibleHistory.filterNot { it.isTask } else visibleHistory,
                search = page == "search",
                loading = drawerLoading,
                note = drawerFailure,
                onBack = goBackToDrawer,
                onOpen = { historyPage = null; onOpenConversation(it) },
            )
        }

        if (studentsPage) {
            StudyWorkspace(
                onExit = { studentsPage = false; drawer = true },
                onBegin = { prompt -> studentsPage = false; onSendText(prompt) },
            )
        }

        if (imagesPage) {
            ImagesHost(onExit = { imagesPage = false; drawer = true }, onOpenChat = { id -> imagesPage = false; onOpenConversation(ChatSummary(id, "Chat", "", 0, isTask = false)) })
        }

        if (scheduledPage) {
            ScheduledWorkspace(onExit = { scheduledPage = false; drawer = true })
        }

        notebookPage?.let { page ->
            NotebookWorkspace(
                start = page,
                onExit = { notebookPage = null; drawer = true },
                onOpenChat = { notebookPage = null; onOpenConversation(it) },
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

        if (settings) {
            SettingsScreen(
                hasPassword = hasPassword,
                onOpenProfile = { settings = false; profile = true },
                onOpenImages = { settings = false; imagesPage = true },
                onOpenNotebooks = { settings = false; notebookPage = NotebookStart() },
                onOpenModel = { settings = false; picker = true },
                onBack = { settings = false },
                onSignedOut = {
                    settings = false
                    onSignedOut()
                },
            )
        }
    }
}

// The reference layout, with prompts this app can actually answer. Nothing here promises
// a send, an inbox or a calendar, because it cannot reach any of them.
private val chatSuggestions = listOf(
    RefIcons.book to "Suggest 3 projects for my role",
    RefIcons.image to "Explain Python list comprehensions",
    RefIcons.paperclip to "Draft a note to my landlord",
)

private val taskSuggestions = listOf(
    RefIcons.briefcase to "Plan my week around 3 deadlines",
    RefIcons.paperclip to "Draft a message asking for a date",
    RefIcons.wrench to "Break down fixing a slow laptop",
)

/** Header copied from the reference: menu, name and chevron, pencil, avatar. */
@Composable
private fun HomeHeader(onMenu: () -> Unit, onAvatar: () -> Unit, onNewChat: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .height(46.dp),
    ) {
        Box(Modifier.align(Alignment.CenterStart)) {
            Box(
                modifier = Modifier.size(46.dp).pressable(onClick = onMenu),
                contentAlignment = Alignment.Center,
            ) {
                RefIcon(RefIcons.menu, "Menu", size = 24.dp)
            }
        }
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(ModelChoice.label, color = Light.refInk, fontSize = 21.sp)
            Spacer(Modifier.width(6.dp))
            RefIcon(RefIcons.chevronDown, null, tint = Light.refPlaceholder, size = 18.dp)
        }
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            RefComposeMark(onClick = onNewChat)
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Light.avatar)
                    .pressable(onClick = onAvatar),
                contentAlignment = Alignment.Center,
            ) {
                Text("H", color = Light.ink, fontSize = 13.sp)
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}

/** One suggestion: a thin line icon, then one line of text. Tapping it fills the composer. */
@Composable
private fun SuggestionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onPick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onPick)
            .padding(start = 40.dp, end = 24.dp, top = 17.dp, bottom = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.CenterStart) {
            RefIcon(icon, null, size = 20.dp)
        }
        Spacer(Modifier.width(26.dp))
        Text(
            label,
            color = Light.refInk,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.1).sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}
