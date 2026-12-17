package com.hilal.fochat

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class NotebookStart(val id: String? = null, val create: Boolean = false)
private enum class NotebookPrompt { CREATE, RENAME, DELETE }

@Composable
internal fun NotebookWorkspace(start: NotebookStart, onExit: () -> Unit, onOpenChat: (ChatSummary) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var bookId by remember(start) { mutableStateOf(start.id) }
    var books by remember { mutableStateOf<List<NotebookSummary>>(emptyList()) }
    var open by remember { mutableStateOf<OpenNotebook?>(null) }
    var catalogue by remember { mutableStateOf<List<ChatSummary>>(emptyList()) }
    var choosing by remember { mutableStateOf(false) }
    var prompt by remember(start) { mutableStateOf(if (start.create) NotebookPrompt.CREATE else null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }

    fun move(id: String?) {
        bookId = id
        choosing = false
        if (open?.notebook?.id != id) open = null
    }
    fun back() {
        when {
            prompt != null -> prompt = null
            choosing -> choosing = false
            bookId != null -> move(null)
            else -> onExit()
        }
    }
    BackHandler { back() }
    fun <T> change(action: () -> ApiResult<T>, apply: (T) -> Unit) {
        if (saving) return
        saving = true
        warning = null
        scope.launch {
            try {
                when (val result = withContext(Dispatchers.IO) { action() }) {
                    is ApiResult.Ok -> { apply(result.value); revision++ }
                    is ApiResult.Failure -> warning = result.message
                }
            } finally {
                saving = false
            }
        }
    }

    LaunchedEffect(bookId, revision, choosing) {
        loading = true
        warning = null
        val id = bookId
        if (id == null) {
            when (val result = withContext(Dispatchers.IO) { Api.notebookList(ctx) }) {
                is ApiResult.Ok -> books = result.value
                is ApiResult.Failure -> warning = result.message
            }
        } else {
            when (val result = withContext(Dispatchers.IO) { Api.notebookOpen(ctx, id) }) {
                is ApiResult.Ok -> open = result.value
                is ApiResult.Failure -> { open = null; warning = result.message }
            }
            if (choosing && open != null) {
                when (val result = withContext(Dispatchers.IO) { Api.historyList(ctx) }) {
                    is ApiResult.Ok -> catalogue = result.value
                    is ApiResult.Failure -> { catalogue = emptyList(); warning = result.message }
                }
            }
        }
        loading = false
    }

    Box(Modifier.fillMaxSize()) {
        NotebookView(
            books = books,
            active = open,
            waitingForBook = bookId != null && open == null,
            choices = if (choosing) catalogue.filterNot { candidate -> open?.chats?.any { it.id == candidate.id } == true } else null,
            status = if (saving) "Saving…" else if (loading) "Loading…" else warning,
            onBack = { back() },
            onNew = { prompt = NotebookPrompt.CREATE },
            onOpenBook = { move(it.id) },
            onChoose = { catalogue = emptyList(); choosing = true },
            onRename = { prompt = NotebookPrompt.RENAME },
            onDelete = { prompt = NotebookPrompt.DELETE },
            onOpenChat = onOpenChat,
            onAdd = { chat ->
                open?.notebook?.id?.let { id -> change({ Api.notebookMembership(ctx, id, chat.id, add = true) }) { choosing = false } }
            },
            onRemove = { chat ->
                open?.notebook?.id?.let { id -> change({ Api.notebookMembership(ctx, id, chat.id, add = false) }) {} }
            },
        )
        val current = prompt
        if (current != null) {
            Box(Modifier.fillMaxSize().background(Color(0x28614A31)).clickable { prompt = null })
            if (current == NotebookPrompt.DELETE) {
                val target = open?.notebook
                if (target != null) ConfirmPanel(
                    title = "Delete ${target.name}?",
                    body = "This removes the notebook. Its chats stay in your history.",
                    confirmLabel = "Delete notebook",
                    onCancel = { prompt = null },
                    onConfirm = {
                        prompt = null
                        change({ Api.notebookDelete(ctx, target.id) }) { if (it) move(null) }
                    },
                )
            } else {
                val editing = current == NotebookPrompt.RENAME
                TextPromptPanel(
                    title = if (editing) "Rename notebook" else "New notebook",
                    initial = if (editing) open?.notebook?.name.orEmpty() else "",
                    placeholder = "Notebook name",
                    onCancel = { prompt = null },
                    onSave = { name ->
                        val id = open?.notebook?.id
                        prompt = null
                        if (editing && id != null) change({ Api.notebookRename(ctx, id, name) }) {}
                        if (!editing) change({ Api.notebookCreate(ctx, name) }) { move(it.id) }
                    },
                )
            }
        }
    }
}

@Composable
internal fun NotebookView(
    books: List<NotebookSummary> = emptyList(),
    active: OpenNotebook? = null,
    choices: List<ChatSummary>? = null,
    waitingForBook: Boolean = false,
    status: String? = null,
    onBack: () -> Unit = {},
    onNew: () -> Unit = {},
    onOpenBook: (NotebookSummary) -> Unit = {},
    onChoose: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onOpenChat: (ChatSummary) -> Unit = {},
    onAdd: (ChatSummary) -> Unit = {},
    onRemove: (ChatSummary) -> Unit = {},
) {
    val title = if (choices != null) "Add a chat" else active?.notebook?.name ?: if (waitingForBook) "Notebook" else "Notebooks"
    Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.back, "Back", onClick = onBack)
            Text(title, color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp))
            if (active != null && choices == null) {
                IconButtonTint(AIcons.pencil, "Rename notebook", size = 21, onClick = onRename)
                Box(Modifier.size(44.dp).semantics { contentDescription = "Delete notebook" }.pressable(onClick = onDelete),
                    contentAlignment = Alignment.Center) { RefBinMark(size = 21.dp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        status?.let { Text(it, color = Light.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp)) }
        LazyColumn(Modifier.weight(1f)) {
            when {
                choices != null -> {
                    if (choices.isEmpty() && status == null) item {
                        Text("No other saved chats to add.", color = Light.textSecondary, modifier = Modifier.padding(vertical = 14.dp))
                    }
                    items(choices, key = { it.id }) { chat -> NotebookLine(AIcons.plus, chat.title) { onAdd(chat) } }
                }
                active != null -> {
                    item { NotebookLine(AIcons.plus, "Add a chat", onClick = onChoose) }
                    if (active.chats.isEmpty()) item {
                        Text("No chats in this notebook yet.", color = Light.textSecondary, modifier = Modifier.padding(vertical = 14.dp))
                    }
                    items(active.chats, key = { it.id }) { chat ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { NotebookLine(AIcons.notebook, chat.title) { onOpenChat(chat) } }
                            IconButtonTint(AIcons.close, "Remove chat from notebook", size = 18, onClick = { onRemove(chat) })
                        }
                    }
                }
                !waitingForBook -> {
                    item { NotebookLine(AIcons.plus, "New notebook", onClick = onNew) }
                    items(books, key = { it.id }) { book -> NotebookLine(AIcons.notebook, book.name) { onOpenBook(book) } }
                    if (books.isEmpty() && status == null) item {
                        Text("No notebooks yet.", color = Light.textSecondary, modifier = Modifier.padding(vertical = 14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookLine(@DrawableRes icon: Int, text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).pressable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        AIcon(icon, tint = Light.ink, size = 22.dp)
        Spacer(Modifier.width(18.dp))
        Text(text, color = Light.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
