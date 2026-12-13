package com.hilal.fochat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home: hero question, three suggestions, Chat/Task switch and the input capsule.
 * Measurements from the reference: hero 34sp at a third of the height, suggestions
 * 16sp with 24dp between rows, capsule 56dp tall floating above the bottom.
 */
@Composable
fun HomeScreen(onStart: () -> Unit = {}) {
    LightPage {
        Column(Modifier.fillMaxSize()) {
            TopBar()
            Spacer(Modifier.weight(0.9f))
            Text(
                text = "What can I help with?",
                color = Light.heading,
                fontSize = 34.sp,
                lineHeight = 41.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
            )
            Spacer(Modifier.height(44.dp))
            SuggestionRow(Icons.Outlined.Edit, "Write a note to my landlord", "about the broken heater", onStart)
            Spacer(Modifier.height(30.dp))
            SuggestionRow(Icons.Outlined.Lightbulb, "Explain what a VPN does", "in plain language", onStart)
            Spacer(Modifier.height(30.dp))
            SuggestionRow(Icons.Outlined.Place, "Plan a cheap weekend trip", "somewhere near Srinagar", onStart)
            Spacer(Modifier.height(30.dp))
            Spacer(Modifier.weight(1f))
            Segmented(activeIndex = 0)
            Spacer(Modifier.height(12.dp))
            InputBar(onClick = onStart)
            Spacer(Modifier.height(22.dp))
        }
    }
}
