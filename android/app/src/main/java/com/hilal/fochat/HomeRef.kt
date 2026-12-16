package com.hilal.fochat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The four-point sparkle from the reference, drawn with its own gradient. */
@Composable
fun SparkleFour(size: Dp = 37.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            cubicTo(cx + w * 0.035f, cy * 0.62f, w * 0.62f, cy - h * 0.035f, w, cy)
            cubicTo(w * 0.62f, cy + h * 0.035f, cx + w * 0.035f, cy + h * 0.62f, cx, h)
            cubicTo(cx - w * 0.035f, cy + h * 0.62f, w * 0.38f, cy + h * 0.035f, 0f, cy)
            cubicTo(w * 0.38f, cy - h * 0.035f, cx - w * 0.035f, cy * 0.62f, cx, 0f)
            close()
        }
        drawPath(
            path,
            // Sampled from the reference: red at the top point, blue through the right and
            // the centre, green at the bottom point, yellow at the left point.
            brush = Brush.sweepGradient(
                // A sweep starts at 3 o'clock and runs clockwise, so the order is
                // blue (right), green (bottom), yellow (left), red (top), back to blue.
                colors = listOf(
                    Color(0xFF418CEF),
                    Color(0xFF16BD6F),
                    Color(0xFFF8C325),
                    Color(0xFFE84D4B),
                    Color(0xFF418CEF),
                ),
                center = Offset(cx, cy),
            ),
        )
    }
}

/**
 * The composer from the reference: one white pill, plus on the left, the placeholder in
 * grey, a mic, and the pale-blue circle with the waveform.
 *
 * Every control here does something: plus attaches a picture, the mic dictates into the
 * field, the waveform dictates and sends what it heard. When there is text to send the
 * waveform becomes the send button, because a draft with no way to send it is worse than
 * a different shape in that corner.
 */
@Composable
fun RefComposer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onPlus: (() -> Unit)?,
    onMic: () -> Unit,
    onWave: () -> Unit,
    onSend: () -> Unit,
    busy: Boolean = false,
    onStop: () -> Unit = {},
    onFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tap = rememberTapHaptic()
    Box(modifier.fillMaxWidth()) {
        // The reference is a glow, not a cast shadow: a soft halo that wraps the whole bar,
        // a little stronger at the left and right than above and below, gone well before 20dp.
        // Drawn as nested rounded rects because elevation does not render in the screenshot
        // harness, so this is the only way the same thing shows in a render and on a phone.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 79.dp)
                .drawBehind { drawComposerGlow() }
                .background(Light.white, RoundedCornerShape(50))
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onPlus != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .pressable { tap(); onPlus() },
                contentAlignment = Alignment.Center,
            ) {
                RefIcon(RefIcons.plus, "Add a picture", size = 21.dp)
            }
            Spacer(Modifier.width(2.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, color = Light.refPlaceholder, fontSize = 16.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = Light.refInk, fontSize = 17.sp),
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChanged(it.isFocused) },
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .pressable { tap(); onMic() },
            contentAlignment = Alignment.Center,
        ) {
            RefMicMark(size = 23.dp)
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (value.isBlank() && !busy) Light.waveCircle else Light.accent)
                .pressable {
                    tap()
                    when {
                        busy -> onStop()
                        value.isBlank() -> onWave()
                        else -> onSend()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            when {
                busy -> AIcon(AIcons.stop, contentDescription = "Stop the answer", tint = Light.white, size = 22.dp)
                value.isBlank() -> RefVoiceMark(size = 27.dp)
                else -> AIcon(AIcons.arrowUp, contentDescription = "Send", tint = Light.white, size = 22.dp)
            }
        }
    }
}
}

/**
 * The composer glow. Even on all sides, slightly wider sideways than up and down, peak alpha
 * kept low so the bar reads as lighting the surface rather than dropping a shadow on it.
 */
private fun DrawScope.drawComposerGlow() {
    // The halo has to be darker than the gradient it sits on, or it disappears into it:
    // 0x16243A at a low alpha on the blue bottom read as nothing at 1:1. Peak here is 0.16,
    // falling off quadratically to nothing at 18dp sideways and 12dp up and down, so the
    // sides carry more of it than the top and bottom and there is no offset underneath.
    val steps = 12
    val tint = Color(0xFF16243A)
    val peak = 0.16f
    val reachX = 18f
    val reachY = 12f
    var prev = peak
    for (i in 1..steps) {
        val f = i.toFloat() / steps
        val cum = peak * (1f - f) * (1f - f)
        val delta = (prev - cum).coerceAtLeast(0f)
        prev = cum
        val hx = reachX * f
        val vy = reachY * f
        drawRoundRect(
            color = tint.copy(alpha = delta),
            topLeft = Offset(-hx, -vy),
            size = Size(size.width + 2f * hx, size.height + 2f * vy),
            cornerRadius = CornerRadius(size.height / 2f + vy),
        )
    }
}

/**
 * The Chat | Task control from the reference: the active side is a white pill with dark
 * text, the other is plain text on the background, and the pill moves between them with a
 * short animation instead of jumping.
 */
@Composable
fun RefSegmented(activeIndex: Int, onSelect: (Int) -> Unit) {
    val tap = rememberTapHaptic()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("Chat", "Task").forEachIndexed { index, label ->
            val selected = index == activeIndex
            val weight = androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
                label = "pillAlpha",
            )
            Box(
                modifier = Modifier
                    .pressable { tap(); onSelect(index) }
                    .clip(RoundedCornerShape(50))
                    .background(Light.white.copy(alpha = weight.value))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    label,
                    color = Light.refInk.copy(alpha = if (selected) 1f else 0.85f),
                    fontSize = 14.sp,
                    fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Medium else androidx.compose.ui.text.font.FontWeight.Normal,
                )
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}
