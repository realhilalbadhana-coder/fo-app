package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A task, as a conversation. Same thread, same bubbles, same composer as chat.
 *
 * The person's description is the first message, the run's activity and its output
 * arrive in the same thread, and the honest line under it says only what is happening
 * now. Nothing here is a new visual: it is the chat thread with the task gradient.
 */
@Composable
fun TaskThreadScreen(
    messages: List<ThreadMessage> = emptyList(),
    thinking: Boolean = false,
    stage: String? = null,
    streamingText: String = "",
    draft: String = "",
    onDraftChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    onBrowse: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null,
    onBack: () -> Unit = {},
    onNewTask: (() -> Unit)? = null,
    emptyLine: String = "",
    composerPrompt: String = "Tell Asterion what to do",
    activityLine: String = "",
    footnote: String? = null,
    keyboardInset: Dp = 0.dp,
    title: String = "Task",
    onRename: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        val last = messages.lastIndex + if (thinking) 1 else 0
        if (last >= 0) runCatching { listState.animateScrollToItem(last) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Light.chatGradTop, Light.taskGradBottom)),
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding(),
        ) {
            if (messages.isEmpty() && !thinking) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = emptyLine.ifBlank { "Tell Asterion what to do." },
                        color = Light.textSecondary,
                        fontSize = 17.sp,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 74.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                        ThreadTurn(
                            message = message,
                            isLast = index == messages.lastIndex && !thinking,
                            // No action row on a task thread until each action does something
                            // real here: copy, share, read aloud, run again, more.
                            showActions = false,
                        )
                    }
                    if (thinking) {
                        item(key = "task-running") {
                            Column(Modifier.fillMaxWidth()) {
                                if (streamingText.isNotEmpty()) {
                                    Text(
                                        text = streamingText,
                                        color = Light.text,
                                        fontSize = 20.sp,
                                        lineHeight = 29.sp,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    text = activityLine,
                                    color = Light.textSecondary,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
            footnote?.let { line ->
                Text(
                    text = line,
                    color = Light.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Composer(
                value = draft,
                onValueChange = onDraftChange,
                onSend = onSend,
                onBrowse = onBrowse,
                placeholder = composerPrompt,
                busy = thinking,
                onStop = onStop,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = keyboardInset),
            )
            Spacer(Modifier.height(22.dp))
        }
        val canManage = onRename != null || onDelete != null
        ThreadTopBar(
            modelName = title,
            onBack = onBack,
            backLabel = "Back to home",
            onNewChat = onNewTask,
            onMore = if (canManage) ({ menu = true }) else null,
        )
        if (canManage) Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 52.dp)) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (onRename != null) DropdownMenuItem(
                    text = { Text("Rename this task", color = Light.ink, fontSize = 15.sp) },
                    onClick = { menu = false; renaming = true },
                )
                if (onDelete != null) DropdownMenuItem(
                    text = { Text("Delete this task", color = Light.ink, fontSize = 15.sp) },
                    onClick = { menu = false; deleting = true },
                )
            }
        }
        if (renaming) {
            Box(Modifier.fillMaxSize().background(Color(0x22000000)).clickable { renaming = false })
            TextPromptPanel(
                title = "Rename this task",
                initial = title,
                placeholder = "Name this task",
                onCancel = { renaming = false },
                onSave = { renaming = false; onRename?.invoke(it) },
            )
        }
        if (deleting) {
            Box(Modifier.fillMaxSize().background(Color(0x22000000)).clickable { deleting = false })
            ConfirmPanel(
                title = "Delete this task?",
                body = "The whole task and its transcript are removed from your account. This cannot be undone.",
                confirmLabel = "Delete",
                onCancel = { deleting = false },
                onConfirm = { deleting = false; onDelete?.invoke() },
            )
        }
    }
}

/**
 * The Task tab as a real conversation, on the real task routes.
 *
 * What the person types becomes the first message. The run's own progress text from the
 * server is the activity line, and its output arrives as the next message. Stop asks the
 * server to end the run at its next step; nothing is cancelled locally behind its back.
 */
@Composable
fun TaskThreadState(
    owner: Boolean,
    initialMessage: String? = null,
    onInitialHandled: () -> Unit = {},
    onExit: () -> Unit = {},
    openConversationId: String? = null,
    openConversationTitle: String = "",
    onOpened: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf(listOf<ThreadMessage>()) }
    var draft by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var activity by remember { mutableStateOf("") }
    var streamingText by remember { mutableStateOf("") }
    var conversationId by remember { mutableStateOf<String?>(null) }
    var stopping by remember { mutableStateOf(false) }
    var footnoteNote by remember { mutableStateOf<String?>(null) }
    var titleText by remember { mutableStateOf("Task") }
    var readerOpen by remember { mutableStateOf(false) }
    val openingTranscript = openConversationId != null

    fun finishWith(text: String, isError: Boolean, markStopped: Boolean) {
        val body = if (markStopped && !text.contains("(stopped)")) "$text\n\n(stopped)" else text
        messages = messages + ThreadMessage(fromUser = false, text = body, isError = isError)
        running = false
        stopping = false
        streamingText = ""
        activity = ""
    }

    fun useTerminal(value: TaskReply) {
        val text = when {
            value.status == "stopped" -> ThreadList.stoppedText(value.reply)
            value.status == "failed" && value.error.isNotBlank() -> value.error
            value.reply.isNotBlank() -> value.reply
            else -> "The task ended without an answer."
        }
        finishWith(text, isError = value.status == "failed", markStopped = value.status == "stopped")
    }

    fun resetThread() {
        messages = emptyList()
        conversationId = null
        TokenStore.setTaskConversation(context, null)
        draft = ""
        titleText = "Task"
        footnoteNote = null
    }

    fun poll(id: String) {
        scope.launch {
            var rounds = 0
            while (rounds < 90) {
                when (val result = withContext(Dispatchers.IO) { Api.taskReply(context, id) }) {
                    is ApiResult.Ok -> {
                        val value = result.value
                        activity = if (stopping && value.status == "working") "Stopping" else value.progress
                        if (value.status != "working") {
                            useTerminal(value)
                            return@launch
                        }
                    }
                    is ApiResult.Failure -> {
                        finishWith(result.message, isError = true, markStopped = false)
                        return@launch
                    }
                }
                rounds += 1
                delay(1_500)
            }
            finishWith("The task is taking longer than expected. It keeps running on the server.", isError = true, markStopped = false)
        }
    }

    fun send(pageUrl: String? = null, pageText: String? = null) {
        val typedText = draft.trim()
        if (typedText.isEmpty() && pageText == null) return
        if (running || openingTranscript) return
        val text = when {
            typedText.isNotEmpty() -> typedText
            pageUrl != null -> "Answer this from the page I opened: $pageUrl"
            else -> return
        }
        draft = ""
        messages = messages + ThreadMessage(fromUser = true, text = text)
        running = true
        stopping = false
        activity = "Sending"
        footnoteNote = null
        scope.launch {
            val call = withContext(Dispatchers.IO) {
                if (pageText != null) {
                    Api.taskSendWithPage(context, text, pageUrl.orEmpty(), pageText, conversationId)
                } else {
                    Api.taskSend(context, text, conversationId)
                }
            }
            when (val result = call) {
                is ApiResult.Ok -> {
                    val value = result.value
                    val id = value.conversationId.takeIf { it.isNotBlank() } ?: conversationId
                    conversationId = id
                    TokenStore.setTaskConversation(context, id)
                    activity = value.progress
                    when {
                        value.status != "working" -> useTerminal(value)
                        id != null -> poll(id)
                        else -> finishWith("The server did not return a task to follow.", isError = true, markStopped = false)
                    }
                }
                is ApiResult.Failure -> finishWith(result.message, isError = true, markStopped = false)
            }
        }
    }

    fun stop() {
        val id = conversationId ?: return
        if (owner || !running || stopping) return
        stopping = true
        activity = "Stopping"
        scope.launch {
            when (val result = withContext(Dispatchers.IO) { Api.taskStop(context, id) }) {
                is ApiResult.Ok -> Unit
                is ApiResult.Failure -> {
                    stopping = false
                    footnoteNote = result.message
                }
            }
        }
    }

    LaunchedEffect(openConversationId) {
        val id = openConversationId ?: return@LaunchedEffect
        when (val result = withContext(Dispatchers.IO) { Api.taskTranscriptState(context, id) }) {
            is ApiResult.Ok -> {
                messages = result.value.turns.map { turn ->
                    ThreadMessage(
                        fromUser = turn.role == "user",
                        text = if (turn.stopped) ThreadList.stoppedText(turn.text) else turn.text,
                    )
                }
                when {
                    result.value.status == "stopped" && result.value.turns.none { it.stopped } ->
                        messages = messages + ThreadMessage(fromUser = false, text = ThreadList.stoppedText(""))
                    result.value.status == "failed" && result.value.error.isNotBlank() ->
                        messages = messages + ThreadMessage(fromUser = false, text = result.value.error, isError = true)
                }
                conversationId = id
                titleText = openConversationTitle.ifBlank { "Task" }
                TokenStore.setTaskConversation(context, id)
                if (result.value.status == "working") {
                    running = true
                    activity = result.value.progress
                    poll(id)
                }
            }
            is ApiResult.Failure -> {
                messages = messages + ThreadMessage(fromUser = false, text = result.message, isError = true)
            }
        }
        onOpened()
    }

    LaunchedEffect(initialMessage) {
        if (!initialMessage.isNullOrBlank() && !running) {
            draft = initialMessage
            onInitialHandled()
            send()
        }
    }

    if (readerOpen) {
        PageReader(
            startUrl = "https://",
            onClose = { readerOpen = false },
            onHandOver = { url, text -> readerOpen = false; send(url, text) },
        )
        return
    }

    TaskThreadScreen(
        messages = messages,
        thinking = running || openingTranscript,
        stage = if (activity.isBlank()) null else "working",
        streamingText = streamingText,
        draft = draft,
        onDraftChange = { draft = it },
        onSend = { send() },
        onBrowse = if (owner) ({ readerOpen = true }) else null,
        onStop = if (!owner && running && !stopping && conversationId != null) ({ stop() }) else null,
        activityLine = when {
            openingTranscript -> "Opening\u2026"
            running -> ThreadList.activityLine(activity)
            else -> ""
        },
        composerPrompt = if (owner) "Tell Fo what to do" else "Tell Asterion what to do",
        onBack = onExit,
        onNewTask = if (!owner && !running && !openingTranscript) ({ resetThread() }) else null,
        emptyLine = if (owner) {
            "Tell Fo what to do."
        } else {
            "Tell Asterion what to do. It plans, drafts and checks on this account, up to 30 runs a day."
        },
        footnote = footnoteNote ?: if (owner) "Runs on your Fo account." else "Runs on this account only.",
        title = titleText,
        onRename = if (!owner && !running && conversationId != null) ({ newTitle ->
            conversationId?.let { id ->
                scope.launch {
                    when (val result = withContext(Dispatchers.IO) { Api.taskRename(context, id, newTitle) }) {
                        is ApiResult.Ok -> { titleText = result.value; footnoteNote = null }
                        is ApiResult.Failure -> footnoteNote = result.message
                    }
                }
            }
        }) else null,
        onDelete = if (!owner && !running && conversationId != null) ({
            conversationId?.let { id ->
                scope.launch {
                    when (val result = withContext(Dispatchers.IO) { Api.taskDelete(context, id) }) {
                        is ApiResult.Ok -> resetThread()
                        is ApiResult.Failure -> footnoteNote = result.message
                    }
                }
            }
        }) else null,
    )
}
