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
    var inChat by remember { mutableStateOf(false) }
    var pendingSignup by remember { mutableStateOf<SignupResult?>(null) }
    var githubBusy by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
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
        signedIn && !inChat -> FadeIn {
            HomeScreen(
                onStart = { inChat = true },
                onOpenChat = { inChat = true },
                onSignedOut = { signedIn = false; inChat = false },
            )
        }
        signedIn -> ChatSession(
            onExit = { inChat = false },
            onSignedOut = { signedIn = false; inChat = false },
        )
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
                    onSubmit = { email, password, _remember ->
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
                        authError = "Google sign-in is not switched on yet."
                    },
                )
            }
        }
    }
}
