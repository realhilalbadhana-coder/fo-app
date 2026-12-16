package com.hilal.fochat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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
        pendingHandoff.value = handoffFrom(intent)
        // Edge to edge: the gradient is the window background, drawn behind the status and
        // navigation bars, and the bars themselves are transparent with dark icons so they
        // stay readable over the light top and the blue bottom.
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        // Without this the system paints its own scrim over a transparent navigation bar, which
        // is the dark strip that showed below the bar on his phone.
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) { App() }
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

@Composable
private fun App() {
    val context = LocalContext.current
    var signedIn by remember { mutableStateOf(TokenStore.signedIn(context)) }
    remember { ModelChoice.key = TokenStore.model(context); true }
    var taskEnabled by remember { mutableStateOf(false) }
    var taskOwner by remember { mutableStateOf(false) }
    var inTask by remember { mutableStateOf(false) }
    var openChatId by remember { mutableStateOf<String?>(null) }
    var openTaskId by remember { mutableStateOf<String?>(null) }
    var pendingTask by remember { mutableStateOf<String?>(null) }
    var hasPassword by remember { mutableStateOf(true) }
    var voiceOnEntry by remember { mutableStateOf(false) }
    var pickOnEntry by remember { mutableStateOf(false) }
    var pendingMessage by remember { mutableStateOf<String?>(null) }
    var inChat by remember { mutableStateOf(false) }
    var pendingSignup by remember { mutableStateOf<SignupResult?>(null) }
    var githubBusy by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
    var githubError by remember { mutableStateOf<String?>(null) }

    // The Task tab acts on the owner's own Fo account, so only the owner's account sees it.
    LaunchedEffect(signedIn) {
        if (!signedIn) {
            taskEnabled = false
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.IO) { Api.taskAllowed(context) }
        if (result is ApiResult.Ok) {
            taskEnabled = result.value.task
            taskOwner = result.value.taskOwner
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
    when {
        signup != null -> RecoveryCodeScreen(
            result = signup,
            onSaved = {
                pendingSignup = null
                signedIn = true
            },
        )
        signedIn && !inChat -> FadeIn {
            HomeScreen(
                onStart = { inChat = true },
                onOpenChat = { inChat = true },
                onOpenConversation = { chat ->
                    if (ThreadList.opensTaskThread(chat)) {
                        openTaskId = chat.id
                        inTask = true
                    } else {
                        openChatId = chat.id
                        inChat = true
                    }
                },
                onSignedOut = { signedIn = false; inChat = false },
                taskEnabled = taskEnabled,
                hasPassword = hasPassword,
                onVoiceStart = { voiceOnEntry = true; inChat = true },
                onPickStart = { pickOnEntry = true; inChat = true },
                onSendText = { text -> pendingMessage = text; inChat = true },
                onSendTask = { text -> pendingTask = text; inTask = true },
                greetingName = TokenStore.email(context)
                    ?.substringBefore("@")
                    ?.replaceFirstChar { it.uppercase() }
                    .orEmpty(),
            )
        }
        signedIn && inTask -> FadeIn { TaskThreadState(
            owner = taskOwner,
            initialMessage = pendingTask,
            onInitialHandled = { pendingTask = null },
            onExit = { inTask = false },
            openConversationId = openTaskId,
            onOpened = { openTaskId = null },
        ) }
        signedIn -> FadeIn { ChatSession(
            openConversationId = openChatId,
            onOpened = { openChatId = null },
            onExit = { inChat = false },
            onSignedOut = { signedIn = false; inChat = false },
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
