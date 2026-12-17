package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Every Settings row opens one of these, and each one calls the server before it changes anything. */
@Composable
internal fun SettingsDetail(
    panel: SettingsPanel,
    data: SettingsOverview?,
    busy: Boolean,
    hasPassword: Boolean,
    email: String,
    onClose: () -> Unit,
    onChanged: () -> Unit,
    onTheme: (String) -> Unit,
    onPrefs: (String, Boolean) -> Unit = { _, _ -> },
    onSignedOut: () -> Unit,
    onBusy: (Boolean) -> Unit,
    onNotice: (String?) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember(panel) { mutableStateOf("") }
    var result by remember(panel) { mutableStateOf<String?>(null) }
    var confirmingDelete by remember(panel) { mutableStateOf(false) }
    var password by remember(panel) { mutableStateOf("") }
    val title = when (panel) {
        SettingsPanel.ACCOUNT -> "Manage account"
        SettingsPanel.USAGE -> "Usage limits"
        SettingsPanel.MEMORY -> "Asterion memory"
        SettingsPanel.TASK -> "Task settings"
        SettingsPanel.MODEL -> "Model choice"
        SettingsPanel.THEME -> "Theme"
        SettingsPanel.VOICE -> "Voice"
        SettingsPanel.BROWSER -> "Browser"
        SettingsPanel.IMPORT -> "Import memory"
        SettingsPanel.CONTACT -> "Contact info"
        SettingsPanel.HISTORY -> "Chat history"
        SettingsPanel.EXPORT -> "Your data export"
        SettingsPanel.PRIVACY -> "Privacy"
        SettingsPanel.HELP -> "Help"
        SettingsPanel.REPORT -> "Report a problem"
        SettingsPanel.ABOUT -> "About"
        SettingsPanel.UPDATES -> "Updates"
        SettingsPanel.NONE -> ""
    }
    Box(Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Light.card).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Light.ink, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Box(Modifier.pressable(onClick = onClose)) { AIcon(AIcons.close, tint = Light.textSecondary, size = 20.dp, contentDescription = "Close") }
            }
            Spacer(Modifier.height(14.dp))
            when (panel) {
                SettingsPanel.ACCOUNT -> {
                    Line("Signed in as", email.ifBlank { "This device" })
                    Line("Account id", data?.accountId.orEmpty().ifBlank { "…" })
                    Spacer(Modifier.height(14.dp))
                    Action("Sign out of every device") {
                        scope.launch {
                            onBusy(true)
                            withContext(Dispatchers.IO) { Api.signOutEverywhere(ctx) }
                            onBusy(false)
                            onSignedOut()
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Action("Delete this account and its data", danger = true) { confirmingDelete = true }
                    result?.let { Text(it, color = Light.textSecondary, fontSize = 13.sp) }
                    if (confirmingDelete) {
                        Spacer(Modifier.height(10.dp))
                        Text("This removes the account, its chats, notebooks, pictures and schedules. It cannot be undone. Confirm with your password.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                        Spacer(Modifier.height(10.dp))
                        Field(password, { password = it }, "Your password")
                        Action("Yes, delete everything", danger = true) {
                            if (password.isBlank()) { result = "Type your password first."; return@Action }
                            scope.launch {
                                onBusy(true)
                                val outcome = withContext(Dispatchers.IO) { Api.deleteAccount(ctx, password) }
                                onBusy(false)
                                if (outcome is ApiResult.Ok) onSignedOut() else onNotice((outcome as ApiResult.Failure).message)
                            }
                        }
                    }
                }
                SettingsPanel.USAGE -> {
                    val usage = data?.usage
                    Line("Task runs today", "${usage?.taskRuns ?: 0} of ${usage?.taskLimit ?: 0}")
                    Line("Model calls", "${usage?.modelCalls ?: 0}")
                    Line("Answer characters", "${usage?.chars ?: 0}")
                    Line("Chats saved", "${usage?.chats ?: 0}")
                    Line("Notebooks", "${usage?.notebooks ?: 0}")
                    Line("Pictures kept", "${usage?.images ?: 0}")
                    Line("Scheduled runs waiting", "${usage?.scheduled ?: 0}")
                }
                SettingsPanel.MEMORY -> {
                    val facts = data?.memory.orEmpty()
                    if (facts.isEmpty()) {
                        Text("Nothing saved about you yet. Things you tell Asterion are listed here, and you can remove any of them.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    facts.forEach { fact ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(fact, color = Light.ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Box(Modifier.pressable {
                                scope.launch {
                                    withContext(Dispatchers.IO) { Api.settingsMemory(ctx, remove = fact) }
                                    onChanged()
                                }
                            }) { AIcon(AIcons.close, tint = Light.textSecondary, size = 16.dp, contentDescription = "Remove this") }
                        }
                    }
                }
                SettingsPanel.TASK -> {
                    Line("Task runs today", "${data?.usage?.taskRuns ?: 0} of ${data?.usage?.taskLimit ?: 0}")
                    Line("Reads web pages", if (data?.prefs?.get("taskWeb") == true) "On" else "Off")
                    Spacer(Modifier.height(12.dp))
                    Action(if (data?.prefs?.get("taskWeb") == true) "Turn web reading off" else "Turn web reading on") {
                        onChanged()
                        onClose()
                    }
                }
                SettingsPanel.MODEL -> {
                    Text("Pick the model the app asks. This is the same choice as the one in the header.", color = Light.textSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    (data?.models ?: emptyList()).forEach { name -> Line("Model", name) }
                }
                SettingsPanel.THEME -> {
                    Light.themeNames.forEach { (key, label) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).pressable { onTheme(key) }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(label, color = Light.ink, fontSize = 15.sp)
                                if (key == "system") Text("Follows your phone's light and dark setting", color = Light.textSecondary, fontSize = 12.sp)
                            }
                            if ((data?.theme ?: "system") == key) AIcon(AIcons.tick, tint = Light.accent, size = 18.dp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("The theme is saved on your account, so it is the same on every phone you sign in on.", color = Light.textSecondary, fontSize = 12.sp)
                }
                SettingsPanel.VOICE -> {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Read answers aloud", color = Light.ink, fontSize = 15.sp)
                            Text("Uses your phone's own speech engine.", color = Light.textSecondary, fontSize = 12.sp)
                        }
                        androidx.compose.material3.Switch(
                            checked = data?.prefs?.get("speakAnswers") == true,
                            onCheckedChange = { on -> onPrefs("speakAnswers", on); onChanged() },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Light.white, checkedTrackColor = Light.accent,
                                uncheckedThumbColor = Light.white, uncheckedTrackColor = Light.hairline,
                            ),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("When it is on, a speaker button appears under each reply and reads it out. When it is off, the button is hidden rather than doing nothing.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                }
                SettingsPanel.BROWSER -> {
                    Text("When this is on, a Task opens pages you name and answers from what they actually say.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(12.dp))
                    Action("Open a real page now") {
                        scope.launch {
                            result = "Reading example.com…"
                            val outcome = withContext(Dispatchers.IO) { Api.settingsWebTest(ctx) }
                            result = when (outcome) {
                                is ApiResult.Ok -> "Read ${outcome.value.url} — “${outcome.value.title}” (${outcome.value.status})"
                                is ApiResult.Failure -> outcome.message
                            }
                        }
                    }
                    result?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, color = Light.ink, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
                SettingsPanel.IMPORT -> {
                    Text("Paste anything you want Asterion to remember about you. It is saved on this account only.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(10.dp))
                    Field(text, { text = it }, "For example: I am in Class 11, science")
                    Spacer(Modifier.height(12.dp))
                    Action("Save it") {
                        if (text.isBlank()) return@Action
                        scope.launch {
                            withContext(Dispatchers.IO) { Api.settingsMemory(ctx, add = text.trim()) }
                            text = ""
                            onChanged()
                            onClose()
                        }
                    }
                }
                SettingsPanel.CONTACT -> {
                    Line("Email", email.ifBlank { "Not set" })
                    Line("Name", data?.name.orEmpty().ifBlank { "Not set" })
                    Spacer(Modifier.height(8.dp))
                    Text("These come from the account you signed in with. Nothing is read from your phone's contacts.", color = Light.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
                }
                SettingsPanel.HISTORY -> {
                    Line("Conversations saved", "${data?.usage?.chats ?: 0}")
                    Spacer(Modifier.height(12.dp))
                    Action("Clear all chat history", danger = true) {
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) { Api.settingsClearHistory(ctx) }
                            result = when (outcome) {
                                is ApiResult.Ok -> "Removed ${outcome.value} conversations."
                                is ApiResult.Failure -> outcome.message
                            }
                            onChanged()
                        }
                    }
                    result?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Light.textSecondary, fontSize = 13.sp) }
                }
                SettingsPanel.EXPORT -> {
                    Text("Everything this account holds, as one file you can keep.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(12.dp))
                    Action("Build and share the file") {
                        scope.launch {
                            when (val outcome = withContext(Dispatchers.IO) { Api.settingsExport(ctx) }) {
                                is ApiResult.Ok -> {
                                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(android.content.Intent.EXTRA_TEXT, outcome.value)
                                    }
                                    ctx.startActivity(android.content.Intent.createChooser(send, "Save your data"))
                                }
                                is ApiResult.Failure -> result = outcome.message
                            }
                        }
                    }
                    result?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Light.textSecondary, fontSize = 13.sp) }
                }
                SettingsPanel.PRIVACY -> {
                    Line("Chats", "${data?.usage?.chats ?: 0}")
                    Line("Notebooks", "${data?.usage?.notebooks ?: 0}")
                    Line("Pictures", "${data?.usage?.images ?: 0}")
                    Line("Facts about you", "${data?.usage?.facts ?: 0}")
                    Spacer(Modifier.height(10.dp))
                    Text("Everything above is stored on your account, encrypted, and never shown to another account. You can export it or delete the account from Manage account.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                }
                SettingsPanel.HELP -> {
                    Line("Asking", "Type in the box at the bottom of a chat. The mic dictates.")
                    Line("Tasks", "Task mode plans and can open pages you name, then answers.")
                    Line("Notebooks", "Group chats by topic from the drawer.")
                    Line("Scheduled", "A run happens on the server at its time, within about 20 minutes.")
                    Line("Students", "Practice questions, your answers, then marking in the same chat.")
                }
                SettingsPanel.REPORT -> {
                    Text("Tell us what went wrong. It is saved on your account and never includes your password.", color = Light.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(10.dp))
                    Field(text, { text = it }, "What happened?")
                    Spacer(Modifier.height(12.dp))
                    Action("Send the report") {
                        if (text.isBlank()) return@Action
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) { Api.settingsReport(ctx, text.trim()) }
                            result = when (outcome) {
                                is ApiResult.Ok -> "Report saved. Thank you."
                                is ApiResult.Failure -> outcome.message
                            }
                            if (outcome is ApiResult.Ok) text = ""
                        }
                    }
                    result?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Light.textSecondary, fontSize = 13.sp) }
                }
                SettingsPanel.ABOUT -> {
                    Line("App version", data?.appVersion ?: "0.0.0.27")
                    Line("Server", data?.serverName ?: "fo-chat-proxy")
                    Line("Model", ModelChoice.label)
                    Spacer(Modifier.height(8.dp))
                    Text("Asterion is AI and can make mistakes. Answers and marking come from the model, not from a person.", color = Light.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
                }
                SettingsPanel.UPDATES -> {
                    changelog.forEach { (version, note) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            Text(version, color = Light.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(84.dp))
                            Text(note, color = Light.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
                SettingsPanel.NONE -> Unit
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

/** The releases this app really shipped, newest first. */
internal val changelog = listOf(
    "0.0.0.27" to "Students practice loop, and the drawer now has all four rows.",
    "0.0.0.26" to "Pictures you send are kept in Images with the chat they came from.",
    "0.0.0.25" to "Scheduled runs that execute on the server at their time.",
    "0.0.0.24" to "Notebooks: create, add a chat, rename, delete.",
    "0.0.0.23" to "Warm ivory palette, the new drawer, and working reply actions.",
)

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Light.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Light.ink, fontSize = 14.sp)
    }
}

@Composable
private fun Action(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(CircleShape)
            .background(if (danger) Light.tile else Light.accent).pressable(onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (danger) Light.danger else Light.white, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Light.tile).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(placeholder, color = Light.textSecondary, fontSize = 14.sp)
        BasicTextField(
            value = value, onValueChange = onChange,
            textStyle = TextStyle(color = Light.ink, fontSize = 14.sp),
            cursorBrush = SolidColor(Light.accent), maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
