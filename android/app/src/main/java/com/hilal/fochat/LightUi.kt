package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The page background: near-white with a pale blue wash rising from the bottom. */
@Composable
fun LightPage(modifier: Modifier = Modifier, washStrength: Float = 1f, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Light.page)
            .background(
                Brush.verticalGradient(
                    0.22f to Color(0x00FFFFFF),
                    0.72f to Light.pageWash.copy(alpha = (0.55f * washStrength).coerceIn(0f, 1f)),
                    1f to Light.pageWash.copy(alpha = washStrength.coerceIn(0f, 1f)),
                ),
            ),
    ) { content() }
}

@Composable
fun TopBar(modelName: String = "Asterion 2.5 Flash", trailingAvatar: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonTint(AIcons.menu, "Menu")
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modelName,
                    color = Light.textSecondary,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                AIcon(AIcons.chevronDown, tint = Light.textSecondary, size = 20.dp)
            }
        }
        IconButtonTint(AIcons.pencil, "New chat")
        IconButtonTint(AIcons.more, "More")
        if (trailingAvatar) {
            Box(
                modifier = Modifier
                    .padding(start = 4.dp, end = 4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF9BB6F7), Color(0xFF6F92EE)))),
            )
        }
    }
}

@Composable
fun IconButtonTint(@DrawableRes icon: Int, label: String, tint: Color = Light.text, size: Int = 24) {
    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        AIcon(icon, contentDescription = label, tint = tint, size = size.dp)
    }
}

/** Chat / Task switch. The active label sits in a white pill with a soft shadow. */
@Composable
fun Segmented(activeIndex: Int = 0, onSelect: (Int) -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("Chat", "Task").forEachIndexed { index, label ->
            val active = index == activeIndex
            Box(
                modifier = Modifier
                    .clickable { onSelect(index) }
                    .padding(horizontal = 2.dp)
                    .then(
                        if (active) {
                            Modifier
                                .shadow(10.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                                .background(Light.white, RoundedCornerShape(50))
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(
                    label,
                    color = if (active) Light.text else Light.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}

/** The floating input capsule: plus, placeholder, mic, blue waveform button. */
@Composable
fun InputBar(placeholder: String = "Ask Asterion", onClick: () -> Unit = {}, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(20.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
            .background(Light.white, RoundedCornerShape(50))
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonTint(AIcons.plus, "Add")
        Text(
            placeholder,
            color = Light.textSecondary,
            fontSize = 17.sp,
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp),
        )
        IconButtonTint(AIcons.mic, "Voice input")
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Light.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            AIcon(AIcons.waveform, contentDescription = "Live", tint = Light.accent, size = 22.dp)
        }
        Spacer(Modifier.width(2.dp))
    }
}

/** A suggestion row on the home screen: outline icon then two lines of text. */
@Composable
fun SuggestionRow(@DrawableRes icon: Int, line1: String, line2: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Light.iconWell),
            contentAlignment = Alignment.Center,
        ) {
            AIcon(icon, size = 20.dp)
        }
        Column(Modifier.padding(start = 18.dp)) {
            Text(line1, color = Light.text, fontSize = 16.sp, lineHeight = 21.sp)
            Text(line2, color = Light.text, fontSize = 16.sp, lineHeight = 21.sp)
        }
    }
}
