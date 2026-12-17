package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.togetherWith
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
    val image: androidx.compose.ui.graphics.ImageBitmap? = null,
    /** Where this turn sits in the conversation on the server, or -1 if it is not saved there. */
    val turnIndex: Int = -1,
)

/** Shrink the picked picture to something a model will take, and hand back a data URL. */
private fun readPicture(
    context: android.content.Context,
    uri: android.net.Uri,
): Pair<androidx.compose.ui.graphics.ImageBitmap, String>? {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val original = android.graphics.BitmapFactory.decodeStream(input)
        input.close()
        if (original == null) return null
        val scale = minOf(1f, 1024f / maxOf(original.width, original.height))
        val scaled = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            original
        }
        val bytes = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, bytes)
        val encoded = android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP)
        scaled.asImageBitmap() to ("data:image/jpeg;base64," + encoded)
    } catch (error: Exception) {
        null
    }
}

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
    stage: String? = null,
    streamingText: String = "",
    onStop: () -> Unit = {},
    initialVotes: Map<Int, Boolean> = emptyMap(),
    onRename: (String) -> Unit = {},
    onDelete: () -> Unit = {},
    conversationTitle: String = "",
    draft: String = "",
    onDraftChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    onBack: () -> Unit = {},
    showJump: Boolean = false,
    keyboardInset: Dp = 0.dp,
    simulatedInsets: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(0.dp),
    // Previews only: open the thread menu so a render can show it.
    startMenuOpen: Boolean = false,
    showInitialTurnsImmediately: Boolean = false,
    startVoice: Boolean = false,
    onVoiceHandled: () -> Unit = {},
    onAttach: (() -> Unit)? = null,
    pendingImage: androidx.compose.ui.graphics.ImageBitmap? = null,
    onClearImage: () -> Unit = {},
    onCopy: (String) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onNewChat: () -> Unit = {},
    onShare: (String) -> Unit = {},
    pinned: Boolean = false,
    onPin: (Boolean) -> Unit = {},
    onSpeak: ((String) -> Unit)? = null,
    onFeedback: (String, Boolean) -> Unit = { _, _ -> },
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    var topMenu by remember { mutableStateOf(startMenuOpen) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val count = messages.size + if (thinking) 1 else 0
    val atBottom by remember { derivedStateOf { !listState.canScrollForward } }
    val jump = showJump && !atBottom
    val dictate = rememberDictation { spoken ->
        onDraftChange(if (draft.isBlank()) spoken else draft.trimEnd() + " " + spoken)
    }
    LaunchedEffect(startVoice) {
        if (startVoice) {
            dictate()
            onVoiceHandled()
        }
    }

    // Follow the answer only while the reader is already at the bottom. A drag away stops it,
    // and coming back to the bottom starts it again, so the text never moves under a reader
    // who scrolled up to re-read something.
    var follow by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.DragInteraction.Start) follow = false
        }
    }
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { !listState.canScrollForward }
            .collect { atEnd -> if (atEnd) follow = true }
    }
    LaunchedEffect(count) {
        if (count > 0 && follow) listState.animateScrollToItem(count - 1)
    }
    // History is already there when a conversation opens, so only messages that arrive after
    // the screen is up animate in.
    var settled by remember { mutableStateOf(showInitialTurnsImmediately) }
    LaunchedEffect(Unit) { settled = true }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Light.chatGradTop, Light.chatGradBottom),
                ),
            ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(simulatedInsets)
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
                            var shown by remember(message.id) { mutableStateOf(settled) }
                            LaunchedEffect(message.id) { shown = true }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = shown,
                                enter = androidx.compose.animation.fadeIn(
                                    androidx.compose.animation.core.tween(200),
                                ) + androidx.compose.animation.slideInVertically(
                                    androidx.compose.animation.core.tween(220),
                                ) { it / 12 },
                            ) {
                            ThreadTurn(
                                message,
                                isLast = index == messages.lastIndex && !thinking,
                                vote = initialVotes[message.turnIndex],
                                onCopy = onCopy,
                                onRetry = onRetry.takeIf { index == messages.lastIndex && !thinking },
                                onShare = onShare,
                                onSpeak = onSpeak,
                                onVote = { good -> onFeedback(message.id, good) },
                                onNewChat = onNewChat,
                            )
                            }
                        }
                        if (thinking) {
                            item(key = "streaming") {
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
                                    val stageKind = when {
                                        stage == "saving" -> "saving"
                                        stage == "writing" || streamingText.isNotEmpty() -> "writing"
                                        else -> "thinking"
                                    }
                                    androidx.compose.animation.AnimatedContent(
                                        targetState = stageKind,
                                        transitionSpec = {
                                            androidx.compose.animation.fadeIn(
                                                androidx.compose.animation.core.tween(160),
                                            ) togetherWith androidx.compose.animation.fadeOut(
                                                androidx.compose.animation.core.tween(160),
                                            )
                                        },
                                        label = "stage",
                                    ) { kind ->
                                        Text(
                                            text = when (kind) {
                                                "saving" -> "Saving\u2026"
                                                "writing" -> "Writing\u2026"
                                                else -> "Asterion is thinking\u2026 ${thinkingSeconds}s"
                                            },
                                            color = Light.textSecondary,
                                            fontSize = 15.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                pendingImage?.let { picture ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = picture,
                            contentDescription = "Picture ready to send",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            "Ready to send",
                            color = Light.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .pressable(onClick = onClearImage),
                            contentAlignment = Alignment.Center,
                        ) {
                            AIcon(AIcons.close, contentDescription = "Remove the picture", tint = Light.textSecondary, size = 18.dp)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    Composer(
                        value = draft,
                        onValueChange = onDraftChange,
                        onSend = onSend,
                        onPlus = onAttach,
                        onVoice = { dictate() },
                        placeholder = "Ask Asterion",
                        busy = thinking,
                        onStop = onStop,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = keyboardInset),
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
            Box(Modifier.padding(top = simulatedInsets.calculateTopPadding())) {
                ThreadTopBar(
                    onBack = onBack,
                    onModel = { picker = true },
                    onNewChat = onNewChat,
                    onMore = { topMenu = true },
                )
            }
            if (topMenu) {
                // The reference's menu: a white rounded card over the content, one row per
                // action, a thin outline glyph on the left and the label in the same ink.
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable { topMenu = false },
                )
                Column(
                    Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 66.dp + simulatedInsets.calculateTopPadding(), end = 14.dp)
                        .width(238.dp)
                        .shadow(
                            24.dp,
                            RoundedCornerShape(26.dp),
                            ambientColor = Light.raisedShadow,
                            spotColor = Light.menuShadow,
                        )
                        .background(Light.white, RoundedCornerShape(26.dp))
                        .padding(vertical = 10.dp),
                ) {
                    ThreadMenuRow({ RefShareMark(size = 21.dp) }, "Share") {
                        topMenu = false
                        onShare(transcriptText(messages))
                    }
                    ThreadMenuRow({ RefPinMark(size = 21.dp) }, if (pinned) "Unpin" else "Pin") {
                        topMenu = false
                        onPin(!pinned)
                    }
                    ThreadMenuRow({ RefPencilMark(size = 21.dp) }, "Rename") { topMenu = false; renaming = true }
                    ThreadMenuRow({ RefBinMark(size = 21.dp) }, "Delete") { topMenu = false; deleting = true }
                }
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
            if (renaming) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x22000000))
                        .clickable { renaming = false },
                )
                TextPromptPanel(
                    title = "Rename this chat",
                    initial = conversationTitle,
                    placeholder = "Name this chat",
                    onCancel = { renaming = false },
                    onSave = { renaming = false; onRename(it) },
                )
            }
            if (deleting) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x22000000))
                        .clickable { deleting = false },
                )
                ConfirmPanel(
                    title = "Delete this chat?",
                    body = "The whole conversation is removed from your account. This cannot be undone.",
                    confirmLabel = "Delete",
                    onCancel = { deleting = false },
                    onConfirm = { deleting = false; onDelete() },
                )
            }
        }
    }
}

@Composable
internal fun ThreadTurn(
    message: ThreadMessage,
    isLast: Boolean = false,
    showActions: Boolean = true,
    vote: Boolean? = null,
    onCopy: (String) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onShare: (String) -> Unit = {},
    onSpeak: ((String) -> Unit)? = null,
    onVote: (Boolean) -> Unit = {},
    onNewChat: () -> Unit = {},
) {
    var menu by remember { mutableStateOf(false) }
    if (message.fromUser) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(Light.bubbleGrey, RoundedCornerShape(26.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                message.image?.let { picture ->
                    androidx.compose.foundation.Image(
                        bitmap = picture,
                        contentDescription = "Picture you sent",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .widthIn(max = 258.dp)
                            .heightIn(max = 258.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = message.text,
                    color = Light.text,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                )
            }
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
        if (!showActions) return@Column
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (message.turnIndex >= 0) {
                IconButtonTint(
                    AIcons.thumbUp, "Good answer",
                    if (vote == true) Light.ink else Light.textSecondary, 19,
                    onClick = { onVote(true) },
                )
                IconButtonTint(
                    AIcons.thumbDown, "Bad answer",
                    if (vote == false) Light.ink else Light.textSecondary, 19,
                    onClick = { onVote(false) },
                )
            }
            if (onRetry != null) IconButtonTint(AIcons.retry, "Ask again", Light.textSecondary, 19, onClick = onRetry)
            IconButtonTint(AIcons.share, "Share", Light.textSecondary, 19, onClick = { onShare(message.text) })
            IconButtonTint(AIcons.copy, "Copy", Light.textSecondary, 19, onClick = { onCopy(message.text) })
            if (onSpeak != null) IconButtonTint(AIcons.speaker, "Read aloud", Light.textSecondary, 19, onClick = { onSpeak(message.text) })
            Box {
                IconButtonTint(AIcons.more, "More", Light.textSecondary, 19, onClick = { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Copy answer", color = Light.ink, fontSize = 15.sp) },
                        onClick = { menu = false; onCopy(message.text) },
                    )
                    DropdownMenuItem(
                        text = { Text("New chat", color = Light.ink, fontSize = 15.sp) },
                        onClick = { menu = false; onNewChat() },
                    )
                }
            }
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
    startPick: Boolean = false,
    onPickHandled: () -> Unit = {},
    initialMessage: String? = null,
    onInitialHandled: () -> Unit = {},
    openConversationId: String? = null,
    onOpened: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf(listOf<ThreadMessage>()) }
    var conversationId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var stage by remember { mutableStateOf<String?>(null) }
    var streamingText by remember { mutableStateOf("") }
    var loadedVotes by remember { mutableStateOf(mapOf<Int, Boolean>()) }
    var loadedTitle by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }
    var handle by remember { mutableStateOf<ChatStreamHandle?>(null) }
    var pendingImage by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var pendingPayload by remember { mutableStateOf<String?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri: android.net.Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val picture = readPicture(context, uri)
        if (picture == null) {
            messages = messages + ThreadMessage(fromUser = false, text = "That picture could not be read.", isError = true)
        } else {
            pendingImage = picture.first
            pendingPayload = picture.second
        }
    }
    LaunchedEffect(startPick) {
        if (startPick) {
            picker.launch("image/*")
            onPickHandled()
        }
    }

    LaunchedEffect(thinking) {
        if (!thinking) return@LaunchedEffect
        seconds = 0
        while (true) {
            delay(1_000)
            seconds += 1
        }
    }

    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    fun copyText(text: String) {
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
    }

    fun shareText(text: String) {
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        context.startActivity(android.content.Intent.createChooser(send, "Share this answer"))
    }

    var speechReady by remember { mutableStateOf(false) }
    val speech = remember(context) {
        android.speech.tts.TextToSpeech(context) { status ->
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                speechReady = status == android.speech.tts.TextToSpeech.SUCCESS
            }
        }
    }
    DisposableEffect(speech) {
        onDispose { runCatching { speech.stop(); speech.shutdown() } }
    }
    fun notifyUser(text: String) {
        android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
    }
    fun speak(text: String) {
        val limit = android.speech.tts.TextToSpeech.getMaxSpeechInputLength()
        for ((index, chunk) in text.chunked(limit).withIndex()) {
            val queue = if (index == 0) android.speech.tts.TextToSpeech.QUEUE_FLUSH else android.speech.tts.TextToSpeech.QUEUE_ADD
            val result = runCatching { speech.speak(chunk, queue, null, "asterion-answer-$index") }.getOrNull()
            if (result != android.speech.tts.TextToSpeech.SUCCESS) {
                notifyUser("Your phone could not read this answer aloud.")
                return
            }
        }
    }

    fun newChat() {
        if (thinking) return
        messages = emptyList()
        loadedVotes = emptyMap()
        pinned = false
        conversationId = null
        draft = ""
        pendingImage = null
        pendingPayload = null
    }

    fun send() {
        val picture = pendingImage
        val payload = pendingPayload
        val typed = draft.trim()
        val text = typed.ifEmpty { if (picture != null) "What is in this picture?" else "" }
        if (text.isEmpty() || thinking) return
        draft = ""
        pendingImage = null
        pendingPayload = null
        messages = messages + ThreadMessage(fromUser = true, text = text, image = picture)
        thinking = true
        stage = null
        streamingText = ""
        val sentConversation = conversationId
        val stream = ChatStreamHandle()
        handle = stream
        scope.launch {
            var finished = false
            var blocked = false
            Api.chatStream(
                context,
                text,
                sentConversation,
                ModelChoice.key,
                image = payload,
                handle = stream,
                newChat = sentConversation == null,
            )
                .collect { event ->
                    when (event) {
                        is StreamEvent.Stage -> stage = event.stage
                        is StreamEvent.Chunk -> streamingText += event.text
                        is StreamEvent.Replace -> {
                            blocked = true
                            streamingText = event.text
                        }
                        is StreamEvent.Done -> {
                            finished = true
                            conversationId = event.conversationId
                            messages = messages + ThreadMessage(
                                fromUser = false,
                                text = event.answer,
                                isError = blocked,
                                turnIndex = event.turnIndex,
                            )
                        }
                        is StreamEvent.Failed -> {
                            finished = true
                            val kept = streamingText
                            val note = if (kept.isNotEmpty()) "\n\n${event.message}" else event.message
                            messages = messages + ThreadMessage(
                                fromUser = false,
                                text = if (kept.isNotEmpty()) kept + note else event.message,
                                isError = true,
                            )
                            if (event.signedOut) onSignedOut()
                        }
                    }
                }
            if (!finished && stream.cancelled) {
                // Stopped by the person: keep what had already arrived, and say so plainly.
                val kept = streamingText.trim()
                messages = messages + ThreadMessage(
                    fromUser = false,
                    text = if (kept.isEmpty()) "Stopped." else "$kept\n\n(stopped)",
                    isError = kept.isEmpty(),
                )
            }
            streamingText = ""
            stage = null
            handle = null
            thinking = false
        }
    }

    LaunchedEffect(openConversationId) {
        val id = openConversationId ?: return@LaunchedEffect
        when (val result = withContext(Dispatchers.IO) { Api.historyOpen(context, id) }) {
            is ApiResult.Ok -> {
                messages = result.value.turns.map { turn ->
                    ThreadMessage(fromUser = turn.role == "user", text = turn.text, turnIndex = turn.index)
                }
                loadedVotes = result.value.turns.mapNotNull { turn ->
                    when (turn.vote) {
                        "up" -> turn.index to true
                        "down" -> turn.index to false
                        else -> null
                    }
                }.toMap()
                conversationId = id
                pinned = result.value.pinned
            }
            is ApiResult.Failure -> {
                messages = messages + ThreadMessage(fromUser = false, text = result.message, isError = true)
            }
        }
        onOpened()
    }

    LaunchedEffect(initialMessage) {
        if (!initialMessage.isNullOrBlank() && !thinking) {
            draft = initialMessage
            onInitialHandled()
            send()
        }
    }

    ChatThreadScreen(
        messages = messages,
        thinking = thinking,
        thinkingSeconds = seconds,
        draft = draft,
        onDraftChange = { draft = it },
        onSend = { send() },
        stage = stage,
        streamingText = streamingText,
        onStop = { handle?.cancel() },
        initialVotes = loadedVotes,
        conversationTitle = loadedTitle,
        onRename = { title ->
            val id = conversationId
            if (id != null) {
                loadedTitle = title
                scope.launch { withContext(Dispatchers.IO) { Api.renameConversation(context, id, title) } }
            }
        },
        onDelete = {
            val id = conversationId
            if (id != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) { Api.deleteConversation(context, id) }
                    if (result is ApiResult.Ok) {
                        messages = emptyList()
                        conversationId = null
                        loadedTitle = ""
                    }
                }
            }
        },
        onBack = onExit,
        startVoice = startVoice,
        onVoiceHandled = onVoiceHandled,
        onAttach = { picker.launch("image/*") },
        pendingImage = pendingImage,
        onClearImage = { pendingImage = null; pendingPayload = null },
        onCopy = { copyText(it) },
        onRetry = messages.lastOrNull { it.fromUser }?.takeIf {
            !thinking && pendingImage == null && it.image == null && it.text.isNotBlank() && it.text != "What is in this picture?"
        }?.let { question ->
            { draft = question.text; send() }
        },
        onNewChat = { newChat() },
        onShare = { shareText(it) },
        pinned = pinned,
        onPin = { want ->
            val id = conversationId
            if (id != null) {
                pinned = want
                scope.launch { withContext(Dispatchers.IO) { Api.pinConversation(context, id, want) } }
            }
        },
        onSpeak = if (speechReady) ({ speak(it) }) else null,
        onFeedback = { messageId, good ->
            val target = messages.firstOrNull { it.id == messageId }
            val id = conversationId
            if (target != null && target.turnIndex >= 0 && id != null) {
                scope.launch {
                    when (val receipt = withContext(Dispatchers.IO) {
                        Api.vote(context, id, target.turnIndex, if (good) "up" else "down")
                    }) {
                        is ApiResult.Ok -> if (conversationId == id && receipt.value in setOf("up", "down")) {
                            loadedVotes = loadedVotes + (target.turnIndex to (receipt.value == "up"))
                        }
                        is ApiResult.Failure -> notifyUser("Your feedback was not saved. Try again.")
                    }
                }
            }
        },
    )
}

/** One row of the reference's menu card. */
@Composable
private fun ThreadMenuRow(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(
            label,
            color = Light.ink,
            fontSize = 20.sp,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

/** The whole conversation as plain text, for the share sheet. */
private fun transcriptText(messages: List<ThreadMessage>): String =
    messages.joinToString("\n\n") { m ->
        if (m.fromUser) "Me: ${m.text}" else "Asterion: ${m.text}"
    }
