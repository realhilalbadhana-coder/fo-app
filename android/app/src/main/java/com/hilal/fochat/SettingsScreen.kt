package com.hilal.fochat

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which detail the screen is showing over the list. */
internal enum class SettingsPanel {
    NONE, ACCOUNT, USAGE, MEMORY, TASK, MODEL, THEME, VOICE, BROWSER, IMPORT, CONTACT,
    HISTORY, EXPORT, PRIVACY, HELP, REPORT, ABOUT, UPDATES,
}

/**
 * The Settings list, in the same groups and order as the reference: a first card, then
 * Preferences, then one card with Browser, then Data and privacy, then Get support.
 * Every row opens a real action on the account; nothing here is a local-only toggle.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    hasPassword: Boolean = true,
    accountIdOverride: String? = null,
    emailOverride: String? = null,
    onOpenProfile: () -> Unit = {},
    onOpenImages: () -> Unit = {},
    onOpenNotebooks: () -> Unit = {},
    onOpenModel: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var overview by remember { mutableStateOf<SettingsOverview?>(null) }
    var panel by remember { mutableStateOf(SettingsPanel.NONE) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        when (val result = withContext(Dispatchers.IO) { Api.settingsOverview(ctx) }) {
            is ApiResult.Ok -> {
                overview = result.value
                Light.applyTheme(result.value.theme, systemDark(ctx))
            }
            is ApiResult.Failure -> notice = result.message
        }
    }

    fun changePrefs(vararg pairs: Pair<String, Any>) {
        scope.launch {
            val body = org.json.JSONObject()
            pairs.forEach { (key, value) -> body.put(key, value) }
            val result = withContext(Dispatchers.IO) { Api.settingsPrefs(ctx, body) }
            if (result is ApiResult.Failure) notice = result.message else reload++
        }
    }

    BackHandler { if (panel != SettingsPanel.NONE) panel = SettingsPanel.NONE else onBack() }

    Box(Modifier.fillMaxSize().background(Light.page)) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButtonTint(AIcons.back, "Back", onClick = onBack)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("Settings", color = Light.ink, fontSize = 18.sp)
                }
                Spacer(Modifier.width(44.dp))
            }
            Spacer(Modifier.height(14.dp))
            val data = overview
            SettingsCard {
                SettingsRow(AIcons.hManageAccount, "Manage account") { panel = SettingsPanel.ACCOUNT }
                SettingsRow(AIcons.hUsageLimits, "Usage limits") { panel = SettingsPanel.USAGE }
            }
            SettingsGroup("Preferences")
            SettingsCard {
                SettingsToggleRow(AIcons.hNotifications, "Notifications", data?.prefs?.get("notifications") ?: true) { on ->
                    changePrefs("notifications" to on)
                }
                SettingsRow(AIcons.hMemory, "Asterion memory", value = data?.let { "${it.usage.facts} saved" }) { panel = SettingsPanel.MEMORY }
                SettingsRow(AIcons.hAvatar, "Avatar") { onOpenProfile() }
                SettingsRow(AIcons.hTaskSettings, "Task settings") { panel = SettingsPanel.TASK }
                SettingsRow(AIcons.hModel, "Model choice", value = ModelChoice.label) { onOpenModel() }
                SettingsRow(
                    AIcons.hTheme, "Theme",
                    value = Light.themeNames.firstOrNull { it.first == currentTheme(data) }?.second,
                ) { panel = SettingsPanel.THEME }
                SettingsRow(AIcons.hVoice, "Voice") { panel = SettingsPanel.VOICE }
                SettingsRow(AIcons.hMedia, "Media") { onOpenImages() }
                SettingsRow(AIcons.hDeviceControls, "Device controls") {
                    runCatching {
                        ctx.startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + ctx.packageName),
                            ),
                        )
                    }
                }
                SettingsRow(AIcons.hNotebook, "Notebooks") { onOpenNotebooks() }
            }
            Spacer(Modifier.height(22.dp))
            SettingsCard {
                SettingsRow(AIcons.hBrowser, "Browser") { panel = SettingsPanel.BROWSER }
            }
            SettingsGroup("Data and privacy")
            SettingsCard {
                SettingsRow(AIcons.hImportMemory, "Import memory") { panel = SettingsPanel.IMPORT }
                SettingsRow(AIcons.hContactInfo, "Contact info from your devices") { panel = SettingsPanel.CONTACT }
                SettingsRow(AIcons.hHistory, "Chat history", value = data?.let { "${it.usage.chats}" }) { panel = SettingsPanel.HISTORY }
                SettingsRow(AIcons.hPublicLinks, "Your data export") { panel = SettingsPanel.EXPORT }
                SettingsRow(AIcons.hPrivacy, "Privacy Help Hub") { panel = SettingsPanel.PRIVACY }
            }
            SettingsGroup("Get support")
            SettingsCard {
                SettingsRow(AIcons.hHelp, "Help") { panel = SettingsPanel.HELP }
                SettingsRow(AIcons.hReportProblem, "Report a problem") { panel = SettingsPanel.REPORT }
                SettingsRow(AIcons.hAbout, "About") { panel = SettingsPanel.ABOUT }
                SettingsRow(AIcons.hUpdates, "Updates") { panel = SettingsPanel.UPDATES }
            }
            notice?.let {
                Spacer(Modifier.height(14.dp))
                Text(it, color = Light.textSecondary, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
                AIcon(AIcons.bulb, tint = Light.textSecondary, size = 16.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Asterion keeps what you tell it on this account so answers fit you. " +
                        "You can read or remove any of it under Asterion memory, and export everything under Your data export.",
                    color = Light.textSecondary, fontSize = 12.sp, lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.height(30.dp))
        }

        if (panel != SettingsPanel.NONE) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0x28614A31)).pressable { panel = SettingsPanel.NONE })
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            SettingsDetail(
                panel = panel,
                data = overview,
                busy = busy,
                hasPassword = hasPassword,
                email = emailOverride ?: overview?.email.orEmpty(),
                onClose = { panel = SettingsPanel.NONE },
                onChanged = { reload++ },
                onTheme = { name -> changePrefs("theme" to name); Light.applyTheme(name, systemDark(ctx)) },
                onPrefs = { key, on -> changePrefs(key to on) },
                onSignedOut = onSignedOut,
                onBusy = { busy = it },
                onNotice = { notice = it },
            )
            }
        }
    }
}

/** One saved value drives both the row value and the tick, so the two can never disagree. */
internal fun currentTheme(data: SettingsOverview?): String {
    val saved = data?.theme
    return if (saved != null && Light.themeNames.any { it.first == saved }) saved else "system"
}

/** True when the phone itself is in dark mode, which is what the System theme follows. */
internal fun systemDark(context: android.content.Context): Boolean =
    (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES

@Composable
private fun SettingsGroup(label: String) {
    Spacer(Modifier.height(22.dp))
    Text(label, color = Light.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp, bottom = 8.dp))
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
            .clip(RoundedCornerShape(20.dp)).background(Light.card),
    ) { content() }
}

@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    label: String,
    value: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).pressable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, tint = Light.ink, size = 20.dp)
        Text(label, color = Light.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 16.dp))
        if (value != null) Text(value, color = Light.textSecondary, fontSize = 14.sp, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        AIcon(
            AIcons.chevronDown, tint = Light.textSecondary, size = 16.dp,
            modifier = Modifier.rotate(-90f),
        )
    }
}

@Composable
private fun SettingsToggleRow(@DrawableRes icon: Int, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AIcon(icon, tint = Light.ink, size = 20.dp)
        Text(label, color = Light.ink, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Light.white, checkedTrackColor = Light.accent,
                uncheckedThumbColor = Light.white, uncheckedTrackColor = Light.hairline,
            ),
        )
    }
}
