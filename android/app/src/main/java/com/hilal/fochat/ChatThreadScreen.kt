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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Chat thread: the user's turn is a grey bubble on the right, the answer is plain
 * near-black text with no bubble, then a row of outline actions and the AI notice.
 * Bubble radius 20dp with 16dp padding; answer 20sp.
 */
@Composable
fun ChatThreadScreen(showJump: Boolean = false, keyboardInset: Dp = 0.dp) {
    LightPage {
        Column(Modifier.fillMaxSize()) {
            TopBar()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = "What should I say to my landlord about the heater?",
                        color = Light.text,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .background(Light.bubble, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Keep it short and factual. Say when it stopped working, what you have already tried, and ask for a repair date in writing.",
                    color = Light.text,
                    fontSize = 20.sp,
                    lineHeight = 29.sp,
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButtonTint(AIcons.thumbUp, "Good answer", Light.textSecondary, 20)
                    IconButtonTint(AIcons.thumbDown, "Bad answer", Light.textSecondary, 20)
                    IconButtonTint(AIcons.copy, "Copy", Light.textSecondary, 20)
                    IconButtonTint(AIcons.share, "Share", Light.textSecondary, 20)
                    IconButtonTint(AIcons.more, "More", Light.textSecondary, 20)
                    Spacer(Modifier.weight(1f))
                    IconButtonTint(AIcons.speaker, "Read aloud", Light.textSecondary, 20)
                }
                Text(
                    text = "Asterion is AI and can make mistakes.",
                    color = Light.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (keyboardInset == 0.dp) {
                Segmented(activeIndex = 0)
                Spacer(Modifier.height(12.dp))
            }
            Box(Modifier.fillMaxWidth()) {
                InputBar(
                    placeholder = "Ask a follow up",
                    modifier = Modifier.padding(bottom = keyboardInset),
                )
                if (showJump) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = (-52).dp)
                            .padding(end = 24.dp)
                            .size(40.dp)
                            .shadow(10.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                            .background(Light.white, CircleShape)
                            .clickable { },
                        contentAlignment = Alignment.Center,
                    ) {
                        AIcon(AIcons.arrowDown, contentDescription = "Jump to latest", tint = Light.textSecondary, size = 20.dp)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
