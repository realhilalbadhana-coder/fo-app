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
    onStop: () -> Unit = {},
    onBack: () -> Unit = {},
    onNewTask: () -> Unit = {},
    emptyLine: String = "",
    activityLine: String = "",
    footnote: String? = null,
    keyboardInset: Dp = 0.dp,
    title: String = "Task",
    onRename: (String) -> Unit = {},
    onDelete: () -> Unit = {},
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
                placeholder = "Tell Asterion what to do",
                busy = thinking,
                onStop = onStop,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = keyboardInset),
            )
            Spacer(Modifier.height(22.dp))
        }
        ThreadTopBar(modelName = title, onBack = onBack, onNewChat = onNewTask, onMore = { menu = true })
        Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 52.dp)) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("New task", color = Light.ink, fontSize = 15.sp) },
                    onClick = { menu = false; onNewTask() },
                )
                DropdownMenuItem(
                    text = { Text("Rename this task", color = Light.ink, fontSize = 15.sp) },
                    onClick = { menu = false; renaming = true },
                )
                DropdownMenuItem(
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
                onSave = { renaming = false; onRename(it) },
            )
        }
        if (deleting) {
            Box(Modifier.fillMaxSize().background(Color(0x22000000)).clickable { deleting = false })
            ConfirmPanel(
                title = "Delete this task?",
                body = "The whole task and its transcript are removed from your account. This cannot be undone.",
                confirmLabel = "Delete",
                onCancel = { deleting = false },
                onConfirm = { deleting = false; onDelete() },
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

    fun finishWith(text: String, isError: Boolean, markStopped: Boolean) {
        val body = if (markStopped && !text.contains("(stopped)")) "$text\n\n(stopped)" else text
        messages = messages + ThreadMessage(fromUser = false, text = body, isError = isError)
        running = false
        stopping = false
        streamingText = ""
        activity = ""
    }

    fun poll(id: String) {
        scope.launch {
            var rounds = 0
            while (rounds < 90) {
                when (val result = withContext(Dispatchers.IO) { Api.taskReply(context, id) }) {
                    is ApiResult.Ok -> {
                        val value = result.value
                        activity = value.progress
                        if (value.status != "working") {
                            val text = when {
                                value.status == "stopped" -> ThreadList.stoppedText(value.reply)
                                value.reply.isNotBlank() -> value.reply
                                else -> "The task ended without an answer."
                            }
                            finishWith(text, isError = value.status == "failed", markStopped = value.status == "stopped")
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

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || running) return
        draft = ""
        messages = messages + ThreadMessage(fromUser = true, text = text)
        running = true
        stopping = false
        activity = "Planning"
        footnoteNote = null
        scope.launch {
            when (val result = withContext(Dispatchers.IO) { Api.taskSend(context, text, conversationId) }) {
                is ApiResult.Ok -> {
                    conversationId = result.value.conversationId
                    TokenStore.setTaskConversation(context, result.value.conversationId)
                    poll(result.value.conversationId)
                }
                is ApiResult.Failure -> finishWith(result.message, isError = true, markStopped = false)
            }
        }
    }

    fun stop() {
        val id = conversationId ?: return
        if (!running || stopping) return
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
        when (val result = withContext(Dispatchers.IO) { Api.taskTranscript(context, id) }) {
            is ApiResult.Ok -> {
                messages = result.value
                    .filter { it.text.isNotBlank() }
                    .map { ThreadMessage(fromUser = it.role == "user", text = it.text) }
                conversationId = id
                TokenStore.setTaskConversation(context, id)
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

    TaskThreadScreen(
        messages = messages,
        thinking = running,
        stage = if (activity.isBlank()) null else "working",
        streamingText = streamingText,
        draft = draft,
        onDraftChange = { draft = it },
        onSend = { send() },
        onStop = { stop() },
        activityLine = if (running) ThreadList.activityLine(activity) else "",
        onBack = onExit,
        onNewTask = {
            if (!running) {
                messages = emptyList()
                conversationId = null
                draft = ""
            }
        },
        emptyLine = if (owner) {
            "Tell Fo what to do."
        } else {
            "Tell Asterion what to do. It plans, drafts and checks on this account, up to 30 runs a day."
        },
        footnote = footnoteNote ?: if (owner) "Runs on your Fo account." else "Runs on this account only.",
        title = titleText,
        onRename = { newTitle ->
            val id = conversationId
            if (id != null) {
                titleText = newTitle
                scope.launch { withContext(Dispatchers.IO) { Api.taskRename(context, id, newTitle) } }
            }
        },
        onDelete = {
            val id = conversationId
            if (id != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) { Api.taskDelete(context, id) }
                    if (result is ApiResult.Ok) {
                        messages = emptyList()
                        conversationId = null
                        titleText = "Task"
                    }
                }
            }
        },
    )
}
