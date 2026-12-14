package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One turn in the thread. */
data class ThreadMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val isError: Boolean = false,
)

private val demoThread = listOf(
    ThreadMessage(id = "demo-1", fromUser = true, text = "What should I say to my landlord about the heater?"),
    ThreadMessage(
        id = "demo-2",
        fromUser = false,
        text = "Keep it short and factual. Say when it stopped working, what you have already tried, and ask for a repair date in writing.",
    ),
)

/**
 * The chat thread, and the only chat screen in the app. The user's turn is a grey bubble
 * on the right, the answer is plain near-black text with no bubble, then the action row.
 * With no arguments it renders a sample thread, which is what the previews use.
 */
@Composable
fun ChatThreadScreen(
    messages: List<ThreadMessage> = demoThread,
    thinking: Boolean = false,
    thinkingSeconds: Int = 0,
    draft: String = "",
    onDraftChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    onBack: () -> Unit = {},
    showJump: Boolean = false,
    keyboardInset: Dp = 0.dp,
    startVoice: Boolean = false,
    onVoiceHandled: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    val count = messages.size + if (thinking) 1 else 0
    val atBottom by remember { derivedStateOf { !listState.canScrollForward } }
    val jump = showJump && !atBottom

    LaunchedEffect(count) {
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    LightPage {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding(),
            ) {
                if (messages.isEmpty() && !thinking) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Ask Asterion anything.", color = Light.textSecondary, fontSize = 17.sp)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 74.dp,
                            bottom = 18.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                            ThreadTurn(message, isLast = index == messages.lastIndex && !thinking)
                        }
                        if (thinking) {
                            item(key = "thinking") {
                                Text(
                                    "Asterion is thinking\u2026 ${thinkingSeconds}s",
                                    color = Light.textSecondary,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth()) {
                    InputField(
                        value = draft,
                        onValueChange = onDraftChange,
                        placeholder = "Ask a follow up",
                        onSend = onSend,
                        enabled = !thinking,
                        startVoice = startVoice,
                        onVoiceHandled = onVoiceHandled,
                        modifier = Modifier.padding(bottom = keyboardInset),
                    )
                    if (jump) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(y = (-52).dp)
                                .padding(end = 24.dp)
                                .size(40.dp)
                                .shadow(10.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                                .background(Light.white, CircleShape)
                                .clickable {
                                    scope.launch {
                                        if (count > 0) listState.animateScrollToItem(count - 1)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AIcon(AIcons.arrowDown, contentDescription = "Jump to latest", tint = Light.textSecondary, size = 20.dp)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
            ThreadTopBar(onBack = onBack, onModel = { picker = true })
            if (picker) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x12000000))
                        .clickable { picker = false },
                )
                ModelPickerPanel(onPick = { picker = false }, onClose = { picker = false })
            }
        }
    }
}

@Composable
private fun ThreadTurn(message: ThreadMessage, isLast: Boolean = false) {
    if (message.fromUser) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = message.text,
                color = Light.text,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .background(Light.bubble, RoundedCornerShape(22.dp))
                    .padding(16.dp),
            )
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = if (message.isError) "Could not get an answer. ${message.text}" else message.text,
            color = if (message.isError) Light.textSecondary else Light.text,
            fontSize = 20.sp,
            lineHeight = 29.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.thumbUp, "Good answer", Light.textSecondary, 20)
            IconButtonTint(AIcons.thumbDown, "Bad answer", Light.textSecondary, 20)
            IconButtonTint(AIcons.retry, "Try again", Light.textSecondary, 20)
            IconButtonTint(AIcons.share, "Share", Light.textSecondary, 20)
            IconButtonTint(AIcons.copy, "Copy", Light.textSecondary, 20)
            IconButtonTint(AIcons.more, "More", Light.textSecondary, 20)
            Spacer(Modifier.weight(1f))
            IconButtonTint(AIcons.speaker, "Read aloud", Light.textSecondary, 20)
        }
        if (isLast) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Asterion is AI and can make mistakes.",
                color = Light.textSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * The live chat: owns the turns, the conversation id and the thinking timer, and renders
 * [ChatThreadScreen]. This is what every route into a chat opens.
 */
@Composable
fun ChatSession(
    onExit: () -> Unit,
    onSignedOut: () -> Unit,
    startVoice: Boolean = false,
    onVoiceHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf(listOf<ThreadMessage>()) }
    var conversationId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(thinking) {
        if (!thinking) return@LaunchedEffect
        seconds = 0
        while (true) {
            delay(1_000)
            seconds += 1
        }
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || thinking) return
        draft = ""
        messages = messages + ThreadMessage(fromUser = true, text = text)
        thinking = true
        val sentConversation = conversationId
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                Api.chat(context, text, sentConversation, ModelChoice.key)
            }
            thinking = false
            when (result) {
                is ApiResult.Ok -> {
                    conversationId = result.value.conversationId
                    messages = messages + ThreadMessage(fromUser = false, text = result.value.answer)
                }
                is ApiResult.Failure -> {
                    messages = messages + ThreadMessage(fromUser = false, text = result.message, isError = true)
                    if (result.signedOut) onSignedOut()
                }
            }
        }
    }

    ChatThreadScreen(
        messages = messages,
        thinking = thinking,
        thinkingSeconds = seconds,
        draft = draft,
        onDraftChange = { draft = it },
        onSend = { send() },
        onBack = onExit,
        startVoice = startVoice,
        onVoiceHandled = onVoiceHandled,
    )
}
