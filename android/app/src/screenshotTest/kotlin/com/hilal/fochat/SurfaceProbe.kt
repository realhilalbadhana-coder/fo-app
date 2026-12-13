package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// Palette he set on Dec 8, 2026.
private val Ink = Color(0xFF0B2027)
private val Lime = Color(0xFFAACC00)
private val LimeDeep = Color(0xFF80B918)
private val Acid = Color(0xFFEEF800)
private val Halo = Color(0xFFFFF8E6)

/** Probe: does the screenshot pipeline render our composables off-device? */
@Preview(widthDp = 360, heightDp = 320, showBackground = true)
@Composable
fun SurfaceProbe() {
    Box(
        modifier = Modifier.fillMaxSize().background(Ink),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .shadow(24.dp, RoundedCornerShape(28.dp), ambientColor = Halo, spotColor = Halo)
                .background(
                    brush = Brush.verticalGradient(listOf(Color(0xFF123039), Color(0xFF0B2027))),
                    shape = RoundedCornerShape(28.dp),
                )
                .padding(20.dp),
        ) {
            Text("DAX", color = Halo)
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(120.dp, 44.dp)
                    .background(Lime, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("Sign in", color = Ink) }
        }
    }
}
