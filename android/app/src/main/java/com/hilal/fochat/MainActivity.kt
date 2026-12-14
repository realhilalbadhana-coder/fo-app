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

/** The one-time code GitHub sign-in hands back through dax://auth?code=... */
private val pendingGithubCode = mutableStateOf<String?>(null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingGithubCode.value = githubCodeFrom(intent)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { App() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val code = githubCodeFrom(intent)
        if (code != null) pendingGithubCode.value = code
    }

    private fun githubCodeFrom(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "dax" || data.host != "auth") return null
        return data.getQueryParameter("code")?.takeIf { it.isNotBlank() }
    }
}

@Composable
private fun App() {
    val context = LocalContext.current
    var signedIn by remember { mutableStateOf(TokenStore.signedIn(context)) }
    var showChat by remember { mutableStateOf(false) }
    var pendingSignup by remember { mutableStateOf<SignupResult?>(null) }
    var githubBusy by remember { mutableStateOf(false) }
    var githubError by remember { mutableStateOf<String?>(null) }

    // A GitHub sign-in came back through the deep link: trade the code for a session.
    LaunchedEffect(pendingGithubCode.value) {
        val code = pendingGithubCode.value ?: return@LaunchedEffect
        githubBusy = true
        githubError = null
        when (val result = withContext(Dispatchers.IO) { Api.githubExchange(context, code) }) {
            is ApiResult.Ok -> signedIn = true
            is ApiResult.Failure -> githubError = result.message
        }
        pendingGithubCode.value = null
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
        signedIn && !showChat -> FadeIn { HomeScreen(onStart = { showChat = true }) }
        signedIn -> ChatScreen(onSignedOut = { signedIn = false; showChat = false })
        else -> {
            var authBusy by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            var createMode by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            if (createMode) {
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
                                is ApiResult.Ok -> pendingSignup = result.value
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
                    onForgetPassword = { authError = "Password reset is not set up yet. Use your recovery code, or create a new profile." },
                    onSubmit = { email, password, _remember ->
                        authBusy = true
                        authError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                Api.signinWithEmail(context, email, password)
                            }
                            authBusy = false
                            when (result) {
                                is ApiResult.Ok -> signedIn = true
                                is ApiResult.Failure -> authError = result.message
                            }
                        }
                    },
                    onGitHub = {
                        authError = null
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Api.githubStartUrl())))
                    },
                    onGoogle = {
                        authError = "Google sign-in is not switched on yet."
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    onSignedIn: () -> Unit,
    onSignedUp: (SignupResult) -> Unit,
    githubBusy: Boolean,
    githubError: String?,
    onGithub: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Asterion",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = if (creating) "Create an account" else "Sign in",
            style = MaterialTheme.typography.titleMedium,
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        if (creating) {
            Text(
                text = "At least 8 characters.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = {
                error = null
                busy = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        if (creating) Api.signup(context, phone.trim(), password)
                        else Api.signin(context, phone.trim(), password)
                    }
                    busy = false
                    when (result) {
                        is ApiResult.Ok -> {
                            if (creating) onSignedUp(result.value as SignupResult) else onSignedIn()
                        }
                        is ApiResult.Failure -> error = result.message
                    }
                }
            },
            enabled = !busy && phone.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (creating) "Create account" else "Sign in")
        }
        TextButton(onClick = { creating = !creating; error = null }, enabled = !busy) {
            Text(if (creating) "I already have an account" else "I need an account")
        }
        OutlinedButton(
            onClick = onGithub,
            enabled = !busy && !githubBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (githubBusy) "Finishing GitHub sign-in…" else "Continue with GitHub")
        }
        githubError?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("  Working\u2026", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RecoveryCodeScreen(result: SignupResult, onSaved: () -> Unit) {
    var confirmed by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Save your recovery code", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "This code is shown once. It is the only way back into your account if you forget your password.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = result.recoveryCode,
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
            Text("I saved this code somewhere safe", style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = onSaved, enabled = confirmed, modifier = Modifier.fillMaxWidth()) {
            Text("Continue")
        }
    }
}

@Composable
private fun ChatScreen(onSignedOut: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var conversationId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var thinkingSeconds by remember { mutableIntStateOf(0) }
    var showDelete by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(thinking) {
        if (!thinking) return@LaunchedEffect
        thinkingSeconds = 0
        while (true) {
            delay(1_000)
            thinkingSeconds += 1
        }
    }

    LaunchedEffect(messages.size, thinking) {
        val count = messages.size + if (thinking) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || thinking) return
        draft = ""
        messages = messages + ChatMessage(fromUser = true, text = text)
        thinking = true
        val sentConversation = conversationId
        scope.launch {
            val result = withContext(Dispatchers.IO) { Api.chat(context, text, sentConversation) }
            thinking = false
            when (result) {
                is ApiResult.Ok -> {
                    conversationId = result.value.conversationId
                    messages = messages + ChatMessage(fromUser = false, text = result.value.answer)
                }
                is ApiResult.Failure -> {
                    messages = messages + ChatMessage(fromUser = false, text = result.message, isError = true)
                    if (result.signedOut) onSignedOut()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "DAX",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { showDelete = true }) { Text("Delete account") }
            TextButton(
                onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { Api.signOutEverywhere(context) }
                        onSignedOut()
                    }
                },
            ) { Text("Sign out") }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { message -> MessageBubble(message) }
            if (thinking) {
                item(key = "thinking") { ThinkingRow(thinkingSeconds) }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Bottom) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message DAX") },
                maxLines = 5,
                enabled = !thinking,
            )
            Button(
                onClick = { send() },
                enabled = !thinking && draft.isNotBlank(),
                modifier = Modifier.padding(start = 8.dp),
            ) { Text("Send") }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false; deleteError = null },
            title = { Text("Delete your account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This wipes your account, your chat memory and everything stored about you. It cannot be undone.")
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = { deletePassword = it },
                        label = { Text("Your password") },
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { Api.deleteAccount(context, deletePassword) }
                        when (result) {
                            is ApiResult.Ok -> {
                                showDelete = false
                                onSignedOut()
                            }
                            is ApiResult.Failure -> deleteError = result.message
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false; deleteError = null }) { Text("Cancel") }
            },
        )
    }
}

private data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val isError: Boolean = false,
)

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.fromUser
    val bubbleColor = when {
        message.isError -> MaterialTheme.colorScheme.errorContainer
        isUser -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(bubbleColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = if (message.isError) "Could not get an answer\n${message.text}" else message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (message.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ThinkingRow(seconds: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Text(text = "  DAX is thinking\u2026 ${seconds}s", style = MaterialTheme.typography.bodyMedium)
    }
}
