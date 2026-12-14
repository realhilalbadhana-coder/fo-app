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
        Option("mistral-large", "Mistral Large", "Quick, good for everyday questions"),
    )

    var key by mutableStateOf("auto")

    val label: String
        get() = options.firstOrNull { it.key == key }?.label ?: "Auto"
}

/** The picker sheet: three entries, a grey line under each, a tick on the current one. */
@Composable
fun ModelPickerPanel(onPick: (String) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(Light.white)
                .padding(top = 10.dp, bottom = 26.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .background(Color(0xFFD8DAE0), RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "Model",
                color = Light.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
            Spacer(Modifier.height(6.dp))
            ModelChoice.options.forEach { option ->
                val active = option.key == ModelChoice.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressable {
                            ModelChoice.key = option.key
                            onPick(option.key)
                        }
                        .padding(horizontal = 26.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            option.label,
                            color = Light.text,
                            fontSize = 17.sp,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                        )
                        Text(option.line, color = Light.textSecondary, fontSize = 13.sp)
                    }
                    if (active) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Light.accent),
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                }
            }
        }
    }
}
