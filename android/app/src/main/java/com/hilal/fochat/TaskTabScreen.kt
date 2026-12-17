package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Task tab, on Fo's MCP. Nothing here is invented: the list is his real Fo
 * conversations, a task is one message to Fo after an explicit confirm, progress
 * comes from Fo itself, and the conversation id is kept on the device so closing
 * the app pauses our polling rather than the work.
 */
@Composable
fun TaskTabScreen(
    onStart: () -> Unit = {},
    onSelect: (Int) -> Unit = {},
    owner: Boolean = true,
    initialMessage: String? = null,
    onInitialHandled: () -> Unit = {},
    onExit: () -> Unit = {},
    preview: Boolean = false,
    previewConversations: List<TaskConversation> = emptyList(),
    previewConfirm: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var conversations by remember {
        mutableStateOf<List<TaskConversation>?>(if (preview) previewConversations else null)
    }
    var listError by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf(if (previewConfirm) "Email my landlord about the heater and ask for a repair date." else "") }
    var confirming by remember { mutableStateOf(previewConfirm) }
    var sending by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var sendError by remember { mutableStateOf<String?>(null) }
    var conversationId by remember { mutableStateOf(if (preview) null else TokenStore.taskConversation(context)) }
    var openTranscript by remember { mutableStateOf<TaskConversation?>(null) }
    var callLink by remember { mutableStateOf<String?>(null) }
    var callNote by remember { mutableStateOf<String?>(null) }
    var busyNote by remember { mutableStateOf<String?>(null) }

    fun loadConversations() {
        scope.launch {
            listError = null
            when (val result = withContext(Dispatchers.IO) { Api.taskConversations(context) }) {
                is ApiResult.Ok -> conversations = result.value
                is ApiResult.Failure -> {
                    conversations = emptyList()
                    listError = result.message
                }
            }
        }
    }

    fun pollUntilDone(id: String) {
        scope.launch {
            var rounds = 0
            while (rounds < 120) {
                when (val result = withContext(Dispatchers.IO) { Api.taskReply(context, id) }) {
                    is ApiResult.Ok -> {
                        progress = result.value.progress
                        if (result.value.status != "working") {
                            answer = result.value.reply
                            sending = false
                            loadConversations()
                            return@launch
                        }
                    }
                    is ApiResult.Failure -> {
                        sendError = result.message
                        sending = false
                        return@launch
                    }
                }
                rounds += 1
                delay(2_000)
            }
            sending = false
        }
    }

    // A task typed on the home screen arrives here and asks for confirmation first.
    LaunchedEffect(initialMessage) {
        if (!initialMessage.isNullOrBlank() && !sending) {
            draft = initialMessage
            onInitialHandled()
            confirming = true
        }
    }

    // Reattach on open: if a task was left running, ask Fo where it got to.
    LaunchedEffect(Unit) {
        if (preview) return@LaunchedEffect
        loadConversations()
        val saved = TokenStore.taskConversation(context)
        if (saved != null) {
            sending = true
            busyNote = "Checking on Fo…"
            when (val result = withContext(Dispatchers.IO) { Api.taskReply(context, saved) }) {
                is ApiResult.Ok -> {
                    busyNote = null
                    if (result.value.status == "working") {
                        progress = result.value.progress
                        pollUntilDone(saved)
                    } else {
                        answer = result.value.reply
                        sending = false
                    }
                }
                is ApiResult.Failure -> {
                    busyNote = null
                    sending = false
                }
            }
        }
    }

    LightPage {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                TopBar(modelName = if (owner) "Fo" else "Task", onMenu = onExit)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        "Task",
                        color = Light.ink,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                    )
                    Text(
                        if (owner) {
                            "Tell Fo what to do. Fo works on the Wajo account connected to this app, so it can send email, change your calendar, place calls and make purchases."
                        } else {
                            "Tell it what to do. It plans, drafts, and can open pages you name so it answers from what they actually say. It cannot send email or touch your calendar."
                        },
                        color = Light.inkSoft,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Spacer(Modifier.height(18.dp))

                    // Composer
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Light.white)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        if (draft.isEmpty()) {
                            Text(if (owner) "Tell Fo what to do" else "Describe the task", color = Light.inkSoft, fontSize = 17.sp)
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            enabled = !sending,
                            textStyle = TextStyle(color = Light.text, fontSize = 16.sp),
                            cursorBrush = SolidColor(Light.accent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (draft.isBlank() || sending) Light.tile else Light.accent)
                                    .pressable {
                                        if (draft.isNotBlank() && !sending) confirming = true
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    if (sending) "Working…" else if (owner) "Send to Fo" else "Start",
                                    color = if (draft.isBlank() || sending) Light.inkSoft else Light.white,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    busyNote?.let {
                        Text(it, color = Light.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                    }
                    if (progress.isNotBlank() && sending) {
                        Text(
                            progress,
                            color = Light.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                        )
                    }
                    if (answer.isNotBlank()) {
                        Text(
                            answer,
                            color = Light.text,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        )
                    }
                    sendError?.let {
                        Text(it, color = Light.danger, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
                    }

                    if (owner) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                            .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Light.white)
                            .pressable {
                                if (callNote == null) {
                                    callNote = "Opening a call link…"
                                    scope.launch {
                                        when (val result = withContext(Dispatchers.IO) { Api.taskCall(context) }) {
                                            is ApiResult.Ok ->
                                                if (result.value.url.isBlank()) {
                                                    callNote = "Fo did not return a call link."
                                                } else {
                                                    callLink = result.value.url
                                                    callNote = "Link is personal and expires in ${result.value.expiresInMinutes} minutes."
                                                }
                                            is ApiResult.Failure -> callNote = result.message
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AIcon(AIcons.speaker, size = 22.dp, tint = Light.ink)
                        Column(Modifier.padding(start = 16.dp)) {
                            Text("Talk to Fo out loud", color = Light.ink, fontSize = 17.sp)
                            callNote?.let {
                                Text(it, color = Light.textSecondary, fontSize = 13.sp)
                            }
                            callLink?.let {
                                Text(it, color = Light.accent, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (owner) "Recent with Fo" else "Your tasks",
                        color = Light.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                    )
                    val list = conversations
                    when {
                        listError != null -> Text(
                            listError!!,
                            color = Light.danger,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                        list == null -> Text(
                            "Loading…",
                            color = Light.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                        list.isEmpty() -> Text(
                            if (owner) "No conversations with Fo yet. Your first task will show up here."
                            else "No tasks yet. Your first one will show up here.",
                            color = Light.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                        else -> list.forEach { conversation ->
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Light.white)
                                    .pressable { openTranscript = conversation }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        conversation.title.ifBlank { "Untitled conversation" },
                                        color = Light.text,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        listOf(conversation.channel, conversation.startedAt.take(10)).filter { it.isNotBlank() }.joinToString(" · "),
                                        color = Light.textSecondary,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                Segmented(activeIndex = 1, onSelect = { if (it == 0) onExit() else onSelect(it) })
                Spacer(Modifier.height(18.dp))
            }

            if (confirming) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color(0x12000000))
                        .pressable { confirming = false },
                )
                ConfirmSendPanel(
                    message = draft,
                    onCancel = { confirming = false },
                    onSend = {
                        confirming = false
                        sending = true
                        progress = ""
                        answer = ""
                        sendError = null
                        val text = draft.trim()
                        scope.launch {
                            when (val result = withContext(Dispatchers.IO) { Api.taskSend(context, text, conversationId) }) {
                                is ApiResult.Ok -> {
                                    draft = ""
                                    conversationId = result.value.conversationId.ifBlank { conversationId }
                                    TokenStore.setTaskConversation(context, conversationId)
                                    if (result.value.status == "working") {
                                        progress = result.value.progress
                                        pollUntilDone(conversationId ?: "")
                                    } else {
                                        answer = result.value.reply
                                        sending = false
                                        loadConversations()
                                    }
                                }
                                is ApiResult.Failure -> {
                                    sendError = result.message
                                    sending = false
                                }
                            }
                        }
                    },
                )
            }

            openTranscript?.let { conversation ->
                TranscriptPanel(
                    conversation = conversation,
                    onClose = { openTranscript = null },
                )
            }
        }
    }
}

/** The confirm step: the exact words, and what Fo is allowed to touch. */
@Composable
private fun ConfirmSendPanel(message: String, onCancel: () -> Unit, onSend: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Light.white)
                .padding(top = 10.dp, bottom = 26.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .background(Light.avatar, RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "Send this to Fo?",
                color = Light.heading,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                message.trim(),
                color = Light.text,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .fillMaxWidth()
                    .background(Light.tile, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Fo works on the Wajo account connected to this app: it can send email, change your calendar, place calls and make purchases.",
                color = Light.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Light.accent)
                        .pressable(onClick = onSend)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text("Send to Fo", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.size(10.dp))
                Box(
                    modifier = Modifier
                        .pressable(onClick = onCancel)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text("Cancel", color = Light.textSecondary, fontSize = 14.sp)
                }
            }
        }
    }
}

/** One real Fo conversation, read-only. */
@Composable
private fun TranscriptPanel(conversation: TaskConversation, onClose: () -> Unit) {
    val context = LocalContext.current
    var turns by remember { mutableStateOf<List<TaskTurn>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(conversation.id) {
        when (val result = withContext(Dispatchers.IO) { Api.taskTranscript(context, conversation.id) }) {
            is ApiResult.Ok -> turns = result.value
            is ApiResult.Failure -> {
                turns = emptyList()
                error = result.message
            }
        }
    }

    LightPage {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButtonTint(AIcons.back, "Back", onClick = onClose)
                Text(
                    conversation.title.ifBlank { "Conversation" },
                    color = Light.text,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            when {
                error != null -> Text(
                    error!!,
                    color = Light.accent,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )
                turns == null -> Text(
                    "Loading…",
                    color = Light.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )
                turns!!.isEmpty() -> Text(
                    "Nothing in this conversation yet.",
                    color = Light.textSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(turns!!) { turn ->
                        val fromFo = turn.role != "user"
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (fromFo) Alignment.Start else Alignment.End) {
                            Text(
                                turn.text,
                                color = if (fromFo) Light.text else Light.text,
                                fontSize = if (fromFo) 16.sp else 15.sp,
                                lineHeight = if (fromFo) 23.sp else 21.sp,
                                modifier = if (fromFo) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Light.bubble)
                                        .padding(14.dp)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
