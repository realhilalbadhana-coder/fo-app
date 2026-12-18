package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Preview(name = "signin-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun SignIn393() {
    SignInScreen(false, null, {}, {}, { _, _ -> }, {}, {})
}

@Preview(name = "signin-large-font", widthDp = 360, heightDp = 740, fontScale = 1.3f, showBackground = true)
@Composable
fun SignInLargeFont() {
    SignInScreen(false, "That login and password do not match.", {}, {}, { _, _ -> }, {}, {})
}

@Preview(name = "create-profile", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun CreateProfilePreview() {
    CreateProfileScreen(busy = false, error = null, onBack = {}, onSubmit = { _, _ -> })
}

@Preview(name = "home-320", widthDp = 320, heightDp = 640, fontScale = 1.0f, showBackground = true)
@Composable
fun Home320() {
    HomeScreen()
}

@Preview(name = "home-360", widthDp = 360, heightDp = 740, fontScale = 1.0f, showBackground = true)
@Composable
fun Home360() {
    HomeScreen()
}

@Preview(name = "home-393", widthDp = 393, heightDp = 852, fontScale = 1.0f, showBackground = true)
@Composable
fun Home393() {
    HomeScreen()
}

@Preview(name = "home-430", widthDp = 430, heightDp = 932, fontScale = 1.0f, showBackground = true)
@Composable
fun Home430() {
    HomeScreen()
}

@Preview(name = "home-large-font", widthDp = 360, heightDp = 740, fontScale = 1.3f, showBackground = true)
@Composable
fun HomeLargeFont() {
    HomeScreen()
}

@Preview(name = "thread-320", widthDp = 320, heightDp = 640, fontScale = 1.0f, showBackground = true)
@Composable
fun Thread320() {
    ChatThreadScreen(onAttach = {})
}

@Preview(name = "thread-360", widthDp = 360, heightDp = 740, fontScale = 1.0f, showBackground = true)
@Composable
fun Thread360() {
    ChatThreadScreen(onAttach = {})
}

@Preview(name = "thread-393", widthDp = 393, heightDp = 852, fontScale = 1.0f, showBackground = true)
@Composable
fun Thread393() {
    ChatThreadScreen(onAttach = {})
}

@Preview(name = "thread-430", widthDp = 430, heightDp = 932, fontScale = 1.0f, showBackground = true)
@Composable
fun Thread430() {
    ChatThreadScreen(onAttach = {})
}

@Preview(name = "home-task", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun HomeTask393() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", initialTab = 1)
}

@Preview(name = "home-owner", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun HomeOwner393() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal")
}

@Preview(name = "thread-large-font", widthDp = 360, heightDp = 740, fontScale = 1.3f, showBackground = true)
@Composable
fun ThreadLargeFont() {
    ChatThreadScreen(onAttach = {})
}

@Preview(name = "drawer-320", widthDp = 320, heightDp = 640, fontScale = 1.0f, showBackground = true)
@Composable
fun Drawer320() {
    DrawerScreen()
}

@Preview(name = "drawer-360", widthDp = 360, heightDp = 740, fontScale = 1.0f, showBackground = true)
@Composable
fun Drawer360() {
    DrawerScreen()
}

@Preview(name = "drawer-393", widthDp = 393, heightDp = 852, fontScale = 1.0f, showBackground = true)
@Composable
fun Drawer393() {
    DrawerScreen()
}

@Preview(name = "drawer-430", widthDp = 430, heightDp = 932, fontScale = 1.0f, showBackground = true)
@Composable
fun Drawer430() {
    DrawerScreen()
}

@Preview(name = "drawer-large-font", widthDp = 360, heightDp = 740, fontScale = 1.3f, showBackground = true)
@Composable
fun DrawerLargeFont() {
    DrawerScreen()
}

@Preview(name = "task-320", widthDp = 320, heightDp = 640, fontScale = 1.0f, showBackground = true)
@Composable
fun Task320() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "task-360", widthDp = 360, heightDp = 740, fontScale = 1.0f, showBackground = true)
@Composable
fun Task360() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "task-393", widthDp = 393, heightDp = 852, fontScale = 1.0f, showBackground = true)
@Composable
fun Task393() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "task-430", widthDp = 430, heightDp = 932, fontScale = 1.0f, showBackground = true)
@Composable
fun Task430() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "task-large-font", widthDp = 360, heightDp = 740, fontScale = 1.3f, showBackground = true)
@Composable
fun TaskLargeFont() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "thread-jump", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadJump() {
    ChatThreadScreen(showJump = true)
}

@Preview(name = "thread-keyboard", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadKeyboard() {
    ChatThreadScreen(keyboardInset = 300.dp)
}

@Preview(name = "thread-empty", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadEmpty() {
    ChatThreadScreen(messages = emptyList(), draft = "")
}

@Preview(name = "thread-typing", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadTyping() {
    ChatThreadScreen(draft = "Shall I send it tonight?", thinking = true, thinkingSeconds = 3)
}

@Preview(name = "thread-streaming", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadStreaming() {
    ChatThreadScreen(
        messages = listOf(ThreadMessage(fromUser = true, text = "What is a river?")),
        thinking = true,
        stage = "writing",
        streamingText = "A river is water moving downhill in a channel it has cut itself. Rivers carry",
    )
}

@Preview(name = "thread-thinking", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun ThreadThinking() {
    ChatThreadScreen(
        messages = listOf(ThreadMessage(fromUser = true, text = "What is a river?")),
        thinking = true,
        stage = "thinking",
        thinkingSeconds = 2,
    )
}

@Preview(name = "task-thread-running", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskThreadRunning() {
    TaskThreadScreen(
        messages = listOf(ThreadMessage(fromUser = true, text = "Plan how I should ask my landlord for a repair date, and draft the message.")),
        thinking = true,
        onStop = {},
        activityLine = "Checking\u2026",
        footnote = "Runs on this account only.",
        title = "Task",
    )
}

@Preview(name = "task-thread-stopped", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskThreadStopped() {
    TaskThreadScreen(
        messages = listOf(
            ThreadMessage(fromUser = true, text = "Plan how I should ask my landlord for a repair date."),
            ThreadMessage(
                fromUser = false,
                text = "1. State the repair, urgency, and why it matters.\n\n(stopped)",
            ),
        ),
        footnote = "Runs on this account only.",
        title = "Task",
    )
}

@Preview(name = "task-thread-empty", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskThreadEmpty() {
    TaskThreadScreen(
        emptyLine = "Tell Asterion what to do. It plans, drafts and checks on this account, up to 30 runs a day.",
        footnote = "Runs on this account only.",
        onNewTask = {},
        title = "Task",
    )
}

@Preview(name = "drawer-with-chats", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun DrawerWithChats() {
    Box(Modifier.fillMaxSize()) {
        HomeScreen()
        DrawerPanel(
            chats = listOf(
                ChatSummary("conv_1", "Plan how I should ask my landlord for a repair date", "", 2, isTask = true),
                ChatSummary("conv_2", "What is a river?", "", 2, isTask = false),
                ChatSummary("conv_3", "Keep my CV to one page", "", 2, isTask = false),
            ),
            chatsNote = null,
            imagesEnabled = true,
            scheduledEnabled = true,
            studentsEnabled = true,
            onImages = {},
            onScheduled = {},
            onStudents = {},
            notebooks = listOf(
                NotebookSummary("book1", "Systems of Life: The Biological", 2),
                NotebookSummary("book2", "The Adventure", 1),
                NotebookSummary("book3", "Silk Road", 1),
            ),
            onNewNotebook = {},
            onAllNotebooks = {},
        )
    }
}

@Preview(name = "rename-panel", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun RenamePanelPreview() {
    Box(Modifier.fillMaxSize().background(Light.chatGradTop)) {
        TextPromptPanel(
            title = "Rename this chat",
            initial = "What is a river?",
            placeholder = "Name this chat",
            onCancel = {},
            onSave = {},
        )
    }
}

@Preview(name = "delete-panel", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun DeletePanelPreview() {
    Box(Modifier.fillMaxSize().background(Light.chatGradTop)) {
        ConfirmPanel(
            title = "Delete this chat?",
            body = "The whole conversation is removed from your account. This cannot be undone.",
            confirmLabel = "Delete",
            onCancel = {},
            onConfirm = {},
        )
    }
}

@Preview(name = "ref-chat-empty", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun RefChatEmpty() {
    HomeScreen(greetingName = "Hilal", taskEnabled = true)
}

@Preview(name = "ref-task-empty", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun RefTaskEmpty() {
    HomeScreen(greetingName = "Hilal", taskEnabled = true, initialTab = 1)
}

@Preview(name = "ref-chat-keyboard", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun RefChatKeyboard() {
    HomeScreen(greetingName = "Hilal", taskEnabled = true, keyboardUp = true)
}

@Preview(name = "ref-composer", widthDp = 360, heightDp = 140, showBackground = true)
@Composable
fun RefComposerOnly() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Light.chatRefBottom, Light.chatRefBottom)),
            ),
    ) {
        RefComposer(
            value = "",
            onValueChange = {},
            placeholder = "Ask anything",
            onPlus = {},
            onMic = {},
            onWave = {},
            onSend = {},
            modifier = Modifier.padding(horizontal = 40.dp),
        )
    }
}

@Preview(name = "settings-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Settings393() {
    SettingsScreen(onBack = {}, onSignedOut = {})
}

@Preview(name = "recovery-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Recovery393() {
    RecoveryCodeScreen(SignupResult(accountId = "acct-demo", recoveryCode = "K7QP-3M2X-9RTV"), {})
}

@Preview(name = "library-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Library393() {
    LibraryScreen(onBack = {})
}

@Preview(name = "notebooks-320", widthDp = 320, heightDp = 640, showBackground = true)
@Composable
fun Notebooks320() {
    NotebooksScreen(onBack = {})
}

@Preview(name = "forgot-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Forgot393() {
    ForgotPasswordScreen(busy = false, error = null, onBack = {}, onSubmit = { _, _, _ -> })
}

@Preview(name = "profile-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Profile393() {
    ProfileScreen(email = "hilal@example.com", onBack = {}, onOpenSettings = {})
}

@Preview(name = "picker-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun Picker393() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", startWithPicker = true)
}

private val sampleTaskConversations = listOf(
    TaskConversation("preview-1", "Landlord email about the heater", "chat", "2026-12-14T08:10:00Z"),
    TaskConversation("preview-2", "Move Friday's dentist appointment", "chat", "2026-12-13T17:40:00Z"),
)

@Preview(name = "task-confirm-393", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskConfirmPreview() {
    TaskTabScreen(preview = true, previewConversations = sampleTaskConversations, previewConfirm = true)
}

@Preview(name = "home-typing", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun HomeTyping393() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", startDraft = "Draft a reply to my landlord")
}

@Preview(name = "home-keyboard", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun HomeKeyboard393() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", startDraft = "Draft a reply to my landlord", keyboardUp = true)
}

@Preview(name = "home-ref-idle", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun HomeRefIdle() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal")
}

@Preview(name = "home-ref-keyboard", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun HomeRefKeyboard() {
    // His screen is 360x800dp and his keyboard takes the bottom 340dp of it.
    HomeScreen(
        taskEnabled = true,
        greetingName = "Hilal",
        keyboardUp = true,
        keyboardInset = 340.dp,
        startFocused = true,
    )
}

@Preview(name = "home-ref-task", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun HomeRefTask() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", initialTab = 1)
}

/** A frame with the system bars marked, so a render can show the content clearing them. */
@Composable
private fun WithBars(statusDp: Int = 24, navDp: Int = 48, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        content()
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth()
                .height(statusDp.dp)
                .align(Alignment.TopCenter)
                .background(Color(0x33000000)),
        )
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth()
                .height(navDp.dp)
                .align(Alignment.BottomCenter)
                .background(Color(0x33000000)),
        )
    }
}

@Preview(name = "glyphs", widthDp = 400, heightDp = 140, showBackground = true)
@Composable
fun GlyphsPreview() {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxSize().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
    ) {
        RefComposeMark(onClick = {}, size = 64.dp)
        RefShareMark(size = 44.dp)
        RefPinMark(size = 44.dp)
        RefPencilMark(size = 44.dp)
        RefBinMark(size = 44.dp)
    }
}

@Preview(name = "menu-open", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun MenuOpen360() {
    ChatThreadScreen(
        onAttach = {},
        startMenuOpen = true,
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 48.dp),
    )
}

@Preview(name = "insets-chat", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun InsetsChat() {
    WithBars {
        HomeScreen(
            taskEnabled = true,
            greetingName = "Hilal",
            simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 48.dp),
        )
    }
}

@Preview(name = "insets-task", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun InsetsTask() {
    WithBars {
        HomeScreen(
            taskEnabled = true,
            greetingName = "Hilal",
            initialTab = 1,
            simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 48.dp),
        )
    }
}

@Preview(name = "insets-thread", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun InsetsThread() {
    WithBars {
        ChatThreadScreen(
            onAttach = {},
            simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 48.dp),
        )
    }
}

@Preview(name = "settings-owner", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun SettingsOwner393() {
    SettingsScreen(
        onBack = {},
        onSignedOut = {},
        hasPassword = true,
        emailOverride = "realhilalbadhana@gmail.com",
        accountIdOverride = "acct_0e89c036a2984ac424399930",
    )
}

@Preview(name = "task-user", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskUser393() {
    TaskTabScreen(owner = false, preview = true, previewConversations = sampleTaskConversations)
}

@Preview(name = "home-compact-insets", widthDp = 320, heightDp = 640, fontScale = 1.2f, showBackground = true)
@Composable
fun HomeCompactInsets() {
    HomeScreen(
        taskEnabled = true,
        startDraft = "A short message",
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 24.dp),
    )
}

@Preview(name = "task-compact-keyboard", widthDp = 320, heightDp = 640, fontScale = 1.3f, showBackground = true)
@Composable
fun TaskCompactKeyboard() {
    HomeScreen(
        taskEnabled = true,
        initialTab = 1,
        startDraft = "Pack for a day trip",
        keyboardUp = true,
        keyboardInset = 290.dp,
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 16.dp),
    )
}

@Preview(name = "owner-task-working", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun OwnerTaskWorking() {
    TaskThreadScreen(
        messages = listOf(ThreadMessage(fromUser = true, text = "Draft a packing list for a weekend away.")),
        thinking = true,
        activityLine = "Working\u2026",
        footnote = "Runs on your Fo account.",
        composerPrompt = "Tell Fo what to do",
        title = "Task",
    )
}

private val paletteReviewInsets = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 26.dp)
private val paletteReviewTurns = listOf(
    ThreadMessage(fromUser = true, text = "Give me a short weekend packing list."),
    ThreadMessage(fromUser = false, text = "Pack a change of clothes, a light layer, toiletries, a charger, and any medication you need.", turnIndex = 1),
)

@Preview(name = "warm-home-review", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun WarmHomeReview() {
    HomeScreen(taskEnabled = true, greetingName = "Hilal", simulatedInsets = paletteReviewInsets)
}

@Preview(name = "warm-thread-review", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun WarmThreadReview() {
    ChatThreadScreen(messages = paletteReviewTurns, showInitialTurnsImmediately = true, onAttach = {}, onSpeak = {}, onRetry = {}, draft = "Keep it short", simulatedInsets = paletteReviewInsets)
}

@Preview(name = "warm-menu-review", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun WarmMenuReview() {
    ChatThreadScreen(messages = paletteReviewTurns, showInitialTurnsImmediately = true, onAttach = {}, onSpeak = {}, onRetry = {}, startMenuOpen = true, simulatedInsets = paletteReviewInsets)
}

@Preview(name = "warm-drawer-review", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun WarmDrawerReview() {
    DrawerPanel(
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 35.dp),
        chats = listOf(
            ChatSummary("preview_1", "Plan how to ask for a repair date", "", 2, isTask = true),
            ChatSummary("preview_2", "Explain Python list comprehensions", "", 2, isTask = false),
            ChatSummary("preview_3", "Weekend packing list", "", 2, isTask = false),
            ChatSummary("preview_4", "Keep my CV to one page", "", 2, isTask = false),
        ),
    )
}

@Preview(name = "drawer-live-notebooks", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun DrawerLiveNotebooks() {
    DrawerPanel(
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 35.dp),
        notebooks = listOf(NotebookSummary("book1", "Study notes", 2), NotebookSummary("book2", "Weekend plans", 1)),
        onNewNotebook = {}, onAllNotebooks = {},
        chats = listOf(ChatSummary("chat1", "Python list comprehensions", "", 2, false)),
    )
}

@Preview(name = "notebook-open", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun NotebookOpenPreview() {
    NotebookView(active = OpenNotebook(NotebookSummary("book1", "Study notes", 2), listOf(
        ChatSummary("chat1", "Python list comprehensions", "", 2, false),
        ChatSummary("chat2", "Revision checklist", "", 4, false),
    )))
}

private val scheduledFixture = listOf(
    ScheduledRun("run1", "Morning brief", "Summarise what I have today", "2026-12-17T04:00:00Z", "scheduled"),
    ScheduledRun("run2", "Revision plan", "Plan revision for my exam", "2026-12-16T13:30:00Z", "done"),
    ScheduledRun("run3", "Weekly check", "List what I finished", "2026-12-16T03:00:00Z", "failed", error = "The model did not answer."),
)

@Preview(name = "scheduled-list", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun ScheduledListPreview() {
    ScheduledView(runs = scheduledFixture)
}

@Preview(name = "scheduled-composer", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun ScheduledComposerPreview() {
    Box(Modifier.fillMaxSize().background(Light.page)) {
        ScheduledComposer()
    }
}

@Preview(name = "drawer-with-scheduled", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun DrawerWithScheduled() {
    DrawerPanel(
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 35.dp),
        scheduledEnabled = true, onScheduled = {},
        notebooks = listOf(NotebookSummary("book1", "Study notes", 2)),
        onNewNotebook = {}, onAllNotebooks = {},
        chats = listOf(ChatSummary("chat1", "Python list comprehensions", "", 2, false)),
    )
}

private val imageFixture = listOf(
    ChatImage("img1", "Python list comprehensions", "chat1", "2026-12-17T04:10:00Z"),
    ChatImage("img2", "Weekend packing list", "chat2", "2026-12-16T13:00:00Z"),
)

@Preview(name = "images-grid", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun ImagesGridPreview() {
    ImagesWorkspace(images = imageFixture)
}

@Preview(name = "images-empty", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun ImagesEmptyPreview() {
    ImagesWorkspace()
}

@Preview(name = "students-start", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun StudentsStartPreview() {
    StudyWorkspace()
}

@Preview(name = "drawer-all-rows", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun DrawerAllRows() {
    DrawerPanel(
        simulatedInsets = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 35.dp),
        scheduledEnabled = true, onScheduled = {},
        imagesEnabled = true, onImages = {},
        studentsEnabled = true, onStudents = {},
        notebooks = listOf(NotebookSummary("book1", "Study notes", 2)),
        onNewNotebook = {}, onAllNotebooks = {},
        chats = listOf(ChatSummary("chat1", "Python list comprehensions", "", 2, false)),
    )
}

private val settingsFixture = SettingsOverview(
    email = "hilal@example.com",
    name = "Hilal",
    accountId = "acc_fixture",
    usage = SettingsUsage(taskRuns = 3, taskLimit = 30, modelCalls = 41, chars = 24000,
        chats = 7, notebooks = 2, images = 5, scheduled = 1, facts = 4),
    prefs = mapOf("notifications" to true, "speakAnswers" to false, "theme" to false, "taskWeb" to true),
    theme = "system",
    memory = listOf("Studies in Class 11, science", "Runs a study site"),
    models = listOf("Auto", "Reasoning"),
    appVersion = "0.0.0.28",
    serverName = "fo-chat-proxy",
)

@Preview(name = "settings-list", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
fun SettingsListPreview() {
    SettingsScreen(onBack = {}, onSignedOut = {})
}

@Preview(name = "settings-usage", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun SettingsUsagePreview() {
    Box(Modifier.fillMaxSize().background(Light.page), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        SettingsDetail(
            panel = SettingsPanel.USAGE, data = settingsFixture, busy = false, hasPassword = true,
            email = settingsFixture.email, onClose = {}, onChanged = {}, onTheme = {}, onPrefs = { _, _ -> },
            onSignedOut = {}, onBusy = {}, onNotice = {},
        )
    }
}

@Preview(name = "settings-theme", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun SettingsThemePreview() {
    Box(Modifier.fillMaxSize().background(Light.page), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        SettingsDetail(
            panel = SettingsPanel.THEME, data = settingsFixture, busy = false, hasPassword = true,
            email = settingsFixture.email, onClose = {}, onChanged = {}, onTheme = {}, onPrefs = { _, _ -> },
            onSignedOut = {}, onBusy = {}, onNotice = {},
        )
    }
}

@Preview(name = "settings-theme-dim", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun SettingsThemeDimPreview() {
    Box(Modifier.fillMaxSize().background(Light.page), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        SettingsDetail(
            panel = SettingsPanel.THEME, data = settingsFixture.copy(theme = "dim"), busy = false, hasPassword = true,
            email = settingsFixture.email, onClose = {}, onChanged = {}, onTheme = {}, onPrefs = { _, _ -> },
            onSignedOut = {}, onBusy = {}, onNotice = {},
        )
    }
}

@Preview(name = "settings-theme-system", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
fun SettingsThemeSystemPreview() {
    Box(Modifier.fillMaxSize().background(Light.page), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        SettingsDetail(
            panel = SettingsPanel.THEME, data = settingsFixture.copy(theme = "system"), busy = false, hasPassword = true,
            email = settingsFixture.email, onClose = {}, onChanged = {}, onTheme = {}, onPrefs = { _, _ -> },
            onSignedOut = {}, onBusy = {}, onNotice = {},
        )
    }
}

@Preview(name = "task-thread-page-button", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun TaskThreadPageButton() {
    TaskThreadScreen(
        messages = listOf(
            ThreadMessage(fromUser = true, text = "Check my JKBOSE result on the board site and tell me what it says."),
            ThreadMessage(fromUser = false, text = "That site refuses our server. Open it here and I will read the page you land on."),
        ),
        draft = "Read this page and tell me my result",
        onBrowse = {},
        footnote = "Runs on your Fo account.",
        title = "Task",
    )
}

@Preview(name = "page-reader", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
fun PageReaderPreview() {
    PageReaderFrame(
        typed = "jkbose.nic.in",
        onTypedChange = {},
        onClose = {},
        onGo = {},
        loading = false,
        reading = false,
        onHandOver = {},
    ) {
        Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            Text("The page he opened, on his own connection", color = Color(0xFF6B6459), fontSize = 14.sp)
        }
    }
}

@Preview(name = "icon-sheet", widthDp = 400, heightDp = 900, showBackground = true)
@Composable
fun IconSheetPreview() {
    val rows = listOf(
        "menu" to AIcons.menu, "pencil" to AIcons.pencil, "more" to AIcons.more, "plus" to AIcons.plus,
        "mic" to AIcons.mic, "waveform" to AIcons.waveform, "image" to AIcons.image, "camera" to AIcons.camera,
        "video" to AIcons.video, "music" to AIcons.music, "canvas" to AIcons.canvas, "library" to AIcons.library,
        "clock" to AIcons.clock, "cap" to AIcons.cap, "notebook" to AIcons.notebook, "gear" to AIcons.gear,
        "thumbUp" to AIcons.thumbUp, "thumbDown" to AIcons.thumbDown, "copy" to AIcons.copy, "share" to AIcons.share,
        "speaker" to AIcons.speaker, "chevronDown" to AIcons.chevronDown, "close" to AIcons.close, "search" to AIcons.search,
        "arrowDown" to AIcons.arrowDown, "bulb" to AIcons.bulb, "notif" to AIcons.notif, "pin" to AIcons.pin,
        "pencilDotted" to AIcons.pencilDotted, "filter" to AIcons.filter, "globe" to AIcons.globe, "moon" to AIcons.moon,
        "back" to AIcons.back, "arrowUp" to AIcons.arrowUp, "stop" to AIcons.stop, "retry" to AIcons.retry,
        "tick" to AIcons.tick, "face" to AIcons.lineFace, "person" to AIcons.linePerson, "mask" to AIcons.lineMask,
        "chart" to AIcons.lineChart, "wrench" to AIcons.lineWrench, "chat" to AIcons.chat, "bookOpen" to AIcons.bookOpen,
        "swap" to AIcons.swap, "list" to AIcons.list,
    )
    Column(Modifier.fillMaxSize().background(Light.page).padding(10.dp)) {
        rows.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                row.forEach { (label, icon) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        AIcon(icon, contentDescription = label, tint = Light.ink, size = 26.dp)
                        Text(label, color = Light.textSecondary, fontSize = 8.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Preview(name = "his-icons", widthDp = 400, heightDp = 900, showBackground = true)
@Composable
fun HisIconsPreview() {
    val rows = listOf(
        "manage" to AIcons.hManageAccount, "usage" to AIcons.hUsageLimits, "notif" to AIcons.hNotifications,
        "memory" to AIcons.hMemory, "avatar" to AIcons.hAvatar, "task" to AIcons.hTaskSettings,
        "gem" to AIcons.hGems, "theme" to AIcons.hTheme, "voice" to AIcons.hVoice,
        "media" to AIcons.hMedia, "device" to AIcons.hDeviceControls, "history" to AIcons.hHistory,
        "import" to AIcons.hImportMemory, "links" to AIcons.hPublicLinks, "privacy" to AIcons.hPrivacy,
        "contact" to AIcons.hContactInfo, "about" to AIcons.hAbout, "updates" to AIcons.hUpdates,
        "report" to AIcons.hReportProblem, "help" to AIcons.hHelp, "browser" to AIcons.hBrowser,
    )
    Column(Modifier.fillMaxSize().background(Light.page).padding(10.dp)) {
        rows.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                row.forEach { (label, icon) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        AIcon(icon, contentDescription = label, tint = Light.ink, size = 26.dp)
                        Text(label, color = Light.textSecondary, fontSize = 9.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
