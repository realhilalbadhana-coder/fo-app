package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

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
    footnote: String? = null,
    keyboardInset: Dp = 0.dp,
    title: String = "Task",
) {
    var seconds by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(thinking) {
        if (!thinking) {
            seconds = 0
            return@LaunchedEffect
        }
        seconds = 0
        while (true) {
            delay(1_000)
            seconds += 1
        }
    }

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
                                    text = when {
                                        stage == "saving" -> "Saving\u2026"
                                        streamingText.isNotEmpty() -> "Working\u2026"
                                        else -> "Working on it\u2026 ${seconds}s"
                                    },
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
        ThreadTopBar(modelName = title, onBack = onBack, onNewChat = onNewTask)
    }
}
