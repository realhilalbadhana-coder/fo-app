package com.hilal.fochat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home: our mark, the hero question, three plain suggestions, Chat/Task switch, capsule.
 * The mark sits about a third down the page and the background is white fading into one
 * wide soft blue glow behind the capsule. The menu button opens the drawer.
 */
@Composable
fun HomeScreen(
    onStart: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    onSignedOut: () -> Unit = {},
    taskEnabled: Boolean = false,
    hasPassword: Boolean = true,
    onVoiceStart: () -> Unit = {},
    onPickStart: () -> Unit = {},
) {
    var tab by remember { mutableStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        if (taskEnabled && tab == 1) {
            TaskTabScreen(onStart = onStart, onSelect = { tab = it })
        } else {
            LightPage {
                Column(Modifier.fillMaxSize()) {
                    TopBar(
                        onMenu = { drawer = true },
                        onAvatar = { profile = true },
                        onModel = { picker = true },
                        onNewChat = onStart,
                    )
                    Spacer(Modifier.weight(0.82f))
                    Image(
                        painter = painterResource(R.drawable.asterion_logo_white),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Light.heading),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(104.dp)
                            .height(15.dp),
                    )
                    Spacer(Modifier.height(26.dp))
                    Text(
                        text = "What can I\nhelp with?",
                        color = Light.heading,
                        fontSize = 34.sp,
                        lineHeight = 42.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    if (taskEnabled) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Segmented(activeIndex = 0, onSelect = { tab = it })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    InputBar(
                        onClick = onStart,
                        onPlus = onPickStart,
                        onVoice = onVoiceStart,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (drawer) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x12000000))
                    .clickable { drawer = false },
            )
            DrawerPanel(
                onClose = { drawer = false },
                onOpenChat = {
                    drawer = false
                    onOpenChat(it)
                },
                onSettings = {
                    drawer = false
                    settings = true
                },
                onOpenSection = { key ->
                    drawer = false
                    section = key
                },
            )
        }

        if (picker) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x12000000))
                    .clickable { picker = false },
            )
            ModelPickerPanel(onPick = { picker = false }, onClose = { picker = false })
        }

        if (profile) {
            ProfileScreen(
                email = com.hilal.fochat.TokenStore.email(
                    androidx.compose.ui.platform.LocalContext.current,
                ),
                onBack = { profile = false },
                onOpenSettings = {
                    profile = false
                    settings = true
                },
            )
        }

        section?.let { key ->
            SectionRouter(key) { section = null }
        }

        if (settings) {
            SettingsScreen(
                hasPassword = hasPassword,
                onBack = { settings = false },
                onSignedOut = {
                    settings = false
                    onSignedOut()
                },
            )
        }
    }
}
