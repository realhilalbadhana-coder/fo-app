package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Task tab: a placeholder banner of overlapping, slightly rotated cards with soft
 * shadows, a headline, a grey line and a white Explore pill, above the Chat/Task
 * switch. The cards stand in for real artwork until he sends some.
 */
@Composable
fun TaskTabScreen(onStart: () -> Unit = {}, onSelect: (Int) -> Unit = {}) {
    LightPage(washStrength = 1.2f) {
        Column(Modifier.fillMaxSize()) {
            TopBar()
            Spacer(Modifier.height(10.dp))
            BannerCollage()
            Spacer(Modifier.height(26.dp))
            Text(
                text = "Get things done",
                color = Light.heading,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Plan a trip, draft a letter, or work through a list one step at a time.",
                color = Light.textSecondary,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .shadow(12.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .background(Light.white, RoundedCornerShape(50))
                    .pressable(onClick = onStart)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text("Explore", color = Light.heading, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(1f))
            Segmented(activeIndex = 1, onSelect = onSelect)
            Spacer(Modifier.height(12.dp))
            InputBar(onClick = onStart)
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun BannerCollage() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-26).dp)) {
            Box(
                Modifier
                    .rotate(-8f)
                    .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .size(120.dp, 110.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFBFD3FB), Color(0xFF8FAEF5))), RoundedCornerShape(22.dp)),
            )
            Box(
                Modifier
                    .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .size(136.dp, 126.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFDCE6FD), Color(0xFFB9CBF8))), RoundedCornerShape(22.dp)),
            )
            Box(
                Modifier
                    .rotate(9f)
                    .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Light.shadow, spotColor = Light.shadow)
                    .size(116.dp, 104.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFCFE0FC), Color(0xFF9CB8F6))), RoundedCornerShape(22.dp)),
            )
        }
    }
}
