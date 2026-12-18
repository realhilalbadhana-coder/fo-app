package com.hilal.fochat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** The one-time code a browser sign-in hands back through dax://auth?p=...&code=... */
private val pendingHandoff = mutableStateOf<Pair<String, String>?>(null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLog(this)
        pendingHandoff.value = handoffFrom(intent)
        // Edge to edge, done by the activity library rather than by hand: it makes both bars
        // transparent, turns off the system's navigation-bar contrast scrim (the band that kept
        // appearing on his phone), and picks icon appearance to suit a light background.
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        setContent {
            val nav = androidx.compose.runtime.remember { NavState() }
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Light.accent,
                onPrimary = Light.white,
                primaryContainer = Light.accentTint,
                onPrimaryContainer = Light.ink,
                secondary = Light.inkSoft,
                onSecondary = Light.white,
                secondaryContainer = Light.chipWarm,
                onSecondaryContainer = Light.ink,
                background = Light.page,
                onBackground = Light.ink,
                surface = Light.card,
                onSurface = Light.ink,
                surfaceVariant = Light.tile,
                onSurfaceVariant = Light.textSecondary,
                outline = Light.inkSoft,
                error = Light.danger,
            )) {
                // The palette lives in one object; keying on its version redraws everything when the theme changes.
                androidx.compose.runtime.key(Light.version) {
                    Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) { App(nav) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val handoff = handoffFrom(intent)
        if (handoff != null) pendingHandoff.value = handoff
    }

    private fun handoffFrom(intent: Intent?): Pair<String, String>? {
        val data = intent?.data ?: return null
        if (data.scheme != "dax" || data.host != "auth") return null
        val code = data.getQueryParameter("code")?.takeIf { it.isNotBlank() } ?: return null
        val provider = data.getQueryParameter("p")?.lowercase() ?: "github"
        return provider to code
    }
}

/** Where the person is, kept outside the palette key so a theme change never moves them. */
private class NavState {
    var route by androidx.compose.runtime.mutableStateOf(DaxRoute.HOME)
    var chatId by androidx.compose.runtime.mutableStateOf<String?>(null)
    var taskId by androidx.compose.runtime.mutableStateOf<String?>(null)
    var taskTitle by androidx.compose.runtime.mutableStateOf("")
}

@Composable
private fun App(nav: NavState) {
    val context = LocalContext.current
    var signedIn by remember { mutableStateOf(TokenStore.signedIn(context)) }
    remember { ModelChoice.key = TokenStore.model(context); true }
    var taskEnabled by remember { mutableStateOf(false) }
    var taskOwner by remember { mutableStateOf(false) }
    var notebooksEnabled by remember { mutableStateOf(false) }
    var scheduledEnabled by remember { mutableStateOf(false) }
    var imagesEnabled by remember { mutableStateOf(false) }
    var studentsEnabled by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf(nav.route) }
    var openChatId by remember { mutableStateOf(nav.chatId) }
    var openTaskId by remember { mutableStateOf(nav.taskId) }
    var openTaskTitle by remember { mutableStateOf(nav.taskTitle) }
    LaunchedEffect(route, openChatId, openTaskId, openTaskTitle) {
        nav.route = route
        nav.chatId = openChatId
        nav.taskId = openTaskId
        nav.taskTitle = openTaskTitle
    }
    var pendingTask by remember { mutableStateOf<String?>(null) }
    var hasPassword by remember { mutableStateOf(true) }
    var voiceOnEntry by remember { mutableStateOf(false) }
    var pickOnEntry by remember { mutableStateOf(false) }
    var pendingMessage by remember { mutableStateOf<String?>(null) }
    var pendingSignup by remember { mutableStateOf<SignupResult?>(null) }
    var githubBusy by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
    var githubError by remember { mutableStateOf<String?>(null) }
    var accessRefresh by remember { mutableIntStateOf(0) }
    // A crash from the last run is shown instead of lost, so a failure on his phone can be read
    // off the screen without a cable.
    var crashText by remember { mutableStateOf(readCrashLog(context)) }

    fun goHome() {
        route = DaxRoute.HOME
        openChatId = null
        openTaskId = null
        openTaskTitle = ""
        pendingTask = null
        pendingMessage = null
        voiceOnEntry = false
        pickOnEntry = false
    }

    fun signedOut() {
        goHome()
        taskEnabled = false
        taskOwner = false
        notebooksEnabled = false
        scheduledEnabled = false
        imagesEnabled = false
        studentsEnabled = false
        hasPassword = true
        signedIn = false
    }

    // Recheck when a signed-in app returns to the foreground, not on a polling timer.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, signedIn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) accessRefresh++
        }
        if (signedIn) lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // The API owns the rollout decision. Never enter a Task route just because a row exists.
    LaunchedEffect(signedIn, accessRefresh) {
        if (!signedIn) return@LaunchedEffect
        val result = withContext(Dispatchers.IO) { Api.taskAllowed(context) }
        if (result is ApiResult.Ok) {
            taskEnabled = result.value.task
            taskOwner = result.value.task && result.value.taskOwner
            notebooksEnabled = result.value.notebooks
            scheduledEnabled = result.value.scheduled
            imagesEnabled = result.value.images
            studentsEnabled = result.value.students
            if (!taskEnabled && route == DaxRoute.TASK) goHome()
            hasPassword = result.value.hasPassword
            if (result.value.accountId.isNotBlank()) TokenStore.setAccountId(context, result.value.accountId)
        }
    }

    // A GitHub sign-in came back through the deep link: trade the code for a session.
    LaunchedEffect(pendingHandoff.value) {
        val (provider, code) = pendingHandoff.value ?: return@LaunchedEffect
        githubBusy = true
        githubError = null
        val result = withContext(Dispatchers.IO) {
            if (provider == "google") Api.googleExchange(context, code) else Api.githubExchange(context, code)
        }
        when (result) {
            is ApiResult.Ok -> signedIn = true
            is ApiResult.Failure -> githubError = result.message
        }
        pendingHandoff.value = null
        githubBusy = false
    }

    val signup = pendingSignup
    val visibleRoute = route.visibleWith(taskEnabled)
    BackHandler(enabled = signedIn && visibleRoute != DaxRoute.HOME) { goHome() }
    when {
        crashText != null -> CrashReportScreen(crashText.orEmpty()) {
            clearCrashLog(context)
            crashText = null
        }
        signup != null -> RecoveryCodeScreen(
            result = signup,
            onSaved = {
                pendingSignup = null
                signedIn = true
            },
        )
        signedIn && visibleRoute == DaxRoute.HOME -> FadeIn {
            HomeScreen(
                onStart = { route = DaxRoute.CHAT },
                onOpenChat = { chatId -> openChatId = chatId; route = DaxRoute.CHAT },
                onOpenConversation = { chat ->
                    when (DaxRoute.forThread(chat, taskEnabled)) {
                        DaxRoute.TASK -> { openTaskId = chat.id; openTaskTitle = chat.title; route = DaxRoute.TASK }
                        DaxRoute.CHAT -> { openChatId = chat.id; route = DaxRoute.CHAT }
                        DaxRoute.HOME -> Unit
                    }
                },
                onSignedOut = { signedOut() },
                taskEnabled = taskEnabled,
                notebooksEnabled = notebooksEnabled,
                scheduledEnabled = scheduledEnabled,
                imagesEnabled = imagesEnabled,
                studentsEnabled = studentsEnabled,
                hasPassword = hasPassword,
                onVoiceStart = { voiceOnEntry = true; route = DaxRoute.CHAT },
                onPickStart = { pickOnEntry = true; route = DaxRoute.CHAT },
                onSendText = { text -> pendingMessage = text; route = DaxRoute.CHAT },
                onSendTask = { text ->
                    if (taskEnabled) { pendingTask = text; route = DaxRoute.TASK }
                },
                greetingName = TokenStore.email(context)
                    ?.substringBefore("@")
                    ?.replaceFirstChar { it.uppercase() }
                    .orEmpty(),
            )
        }
        signedIn && visibleRoute == DaxRoute.TASK -> FadeIn { TaskThreadState(
            owner = taskOwner,
            initialMessage = pendingTask,
            onInitialHandled = { pendingTask = null },
            onExit = { goHome() },
            openConversationId = openTaskId,
            openConversationTitle = openTaskTitle,
            onOpened = { openTaskId = null; openTaskTitle = "" },
        ) }
        signedIn -> FadeIn { ChatSession(
            openConversationId = openChatId,
            onOpened = { openChatId = null },
            onExit = { goHome() },
            onSignedOut = { signedOut() },
            startVoice = voiceOnEntry,
            onVoiceHandled = { voiceOnEntry = false },
            startPick = pickOnEntry,
            onPickHandled = { pickOnEntry = false },
            initialMessage = pendingMessage,
            onInitialHandled = { pendingMessage = null },
        ) }
        else -> {
            var authBusy by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            var createMode by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            if (forgot) {
                ForgotPasswordScreen(
                    busy = authBusy,
                    error = authError,
                    onBack = { forgot = false; authError = null },
                    onSubmit = { email, code, newPassword ->
                        authBusy = true
                        authError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                Api.recover(context, email, code, newPassword)
                            }
                            authBusy = false
                            when (result) {
                                is ApiResult.Ok -> {
                                    TokenStore.setEmail(context, email)
                                    signedIn = true
                                }
                                is ApiResult.Failure -> authError = result.message
                            }
                        }
                    },
                )
            } else if (createMode) {
                CreateProfileScreen(
                    busy = authBusy,
                    error = authError,
                    onBack = { createMode = false; authError = null },
                    onSubmit = { email, password ->
                        authBusy = true
                        authError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                Api.signupWithEmail(context, email, password)
                            }
                            authBusy = false
                            when (result) {
                                is ApiResult.Ok -> {
                                    TokenStore.setEmail(context, email)
                                    pendingSignup = result.value
                                }
                                is ApiResult.Failure -> authError = result.message
                            }
                        }
                    },
                )
            } else {
                SignInScreen(
                    busy = authBusy || githubBusy,
                    error = authError ?: githubError,
                    onCreateProfile = { createMode = true; authError = null },
                    onForgetPassword = { forgot = true; authError = null },
                    onSubmit = { email, password ->
                        authBusy = true
                        authError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                Api.signinWithEmail(context, email, password)
                            }
                            authBusy = false
                            when (result) {
                                is ApiResult.Ok -> {
                                    TokenStore.setEmail(context, email)
                                    signedIn = true
                                }
                                is ApiResult.Failure -> authError = result.message
                            }
                        }
                    },
                    onGitHub = {
                        authError = null
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Api.githubStartUrl())))
                    },
                    onGoogle = {
                        authError = null
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Api.googleStartUrl())))
                    },
                )
            }
        }
    }
}


/** Writes the next fatal exception to a file before the process dies. */
private fun installCrashLog(context: android.content.Context) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        runCatching {
            java.io.File(context.filesDir, "last_crash.txt").writeText(error.stackTraceToString())
        }
        previous?.uncaughtException(thread, error)
    }
}

private fun crashFile(context: android.content.Context) = java.io.File(context.filesDir, "last_crash.txt")

private fun readCrashLog(context: android.content.Context): String? =
    runCatching { crashFile(context).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() } }.getOrNull()

private fun clearCrashLog(context: android.content.Context) {
    runCatching { crashFile(context).delete() }
}

/** What stopped the last run, in full, so it can be read or photographed. */
@Composable
private fun CrashReportScreen(text: String, onClear: () -> Unit) {
    androidx.compose.foundation.layout.Column(
        Modifier.fillMaxSize().background(Light.page)
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
            .padding(18.dp),
    ) {
        Text("The last run stopped", color = Light.ink, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        Text("This is what Android reported. Nothing was lost; the app is fine now.", color = Light.textSecondary, fontSize = 14.sp)
        androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        androidx.compose.foundation.layout.Box(
            Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
        ) {
            Text(text, color = Light.ink, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth()
                .height(50.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(25.dp))
                .background(Light.accent).pressable(onClick = onClear),
            contentAlignment = Alignment.Center,
        ) {
            Text("Clear and continue", color = Light.white, fontSize = 16.sp)
        }
    }
}
