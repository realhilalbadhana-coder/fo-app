package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The three chat entries. Keys match the proxy's provider layer; the labels are the
 * only thing a person ever sees. No provider name appears anywhere in the app.
 */
object ModelChoice {
    data class Option(val key: String, val label: String, val line: String)

    val options = listOf(
        Option("auto", "Auto", "Picks the right one for each message"),
        Option("nemotron-3-ultra", "Nemotron 3 Ultra", "Deepest answers, takes longer"),
        Option("flash", "Flash", "Answers in about a second"),
    )

    var key by mutableStateOf("auto")

    val label: String
        get() = options.firstOrNull { it.key == key }?.label ?: "Auto"
}

/** The model card: opens under the header, white rounded card, a tick on the current one. */
@Composable
fun ModelPickerPanel(onPick: (String) -> Unit, onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Box(Modifier.fillMaxSize().padding(start = 14.dp, end = 34.dp, top = 74.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(26.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x24131B2B), spotColor = Color(0x24131B2B))
                .clip(RoundedCornerShape(28.dp))
                .background(Light.white)
                .padding(vertical = 12.dp),
        ) {
            ModelChoice.options.forEach { option ->
                val active = option.key == ModelChoice.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressable {
                            ModelChoice.key = option.key
                            TokenStore.setModel(context, option.key)
                            onPick(option.key)
                        }
                        .padding(start = 14.dp, end = 22.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
                        if (active) {
                            AIcon(AIcons.tick, contentDescription = "Selected", tint = Light.ink, size = 20.dp)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            option.label,
                            color = Light.ink,
                            fontSize = 20.sp,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(option.line, color = Light.inkSoft, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
