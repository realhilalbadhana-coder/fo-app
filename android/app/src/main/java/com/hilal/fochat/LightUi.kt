package com.hilal.fochat

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberUpdatedState
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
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
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Light.page),
    ) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        val strength = washStrength.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Warm ivory at the top and a soft golden wash from below.
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Light.gradTop,
                            1f to Light.gradBottom,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Light.glow.copy(alpha = 0.50f * strength),
                                0.35f to Light.glow.copy(alpha = 0.26f * strength),
                                0.70f to Light.glow.copy(alpha = 0.08f * strength),
                                1.0f to Light.glow.copy(alpha = 0f),
                            ),
                            center = Offset(w * 0.5f, h * 1.02f),
                            radius = maxOf(w * 1.6f, h),
                        ),
                    )
                },
        )
        content()
    }
}

@Composable
fun TopBar(
    modelName: String = ModelChoice.label,
    trailingAvatar: Boolean = true,
    menuIcon: Int = AIcons.menu,
    onMenu: () -> Unit = {},
    onAvatar: () -> Unit = {},
    onModel: (() -> Unit)? = null,
    onNewChat: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(12.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                .background(Light.white, CircleShape)
                .pressable(onClick = onMenu),
            contentAlignment = Alignment.Center,
        ) {
            AIcon(menuIcon, contentDescription = "Menu", tint = Light.ink, size = 22.dp)
        }
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .then(if (onModel != null) Modifier.pressable(onClick = onModel) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Text(
                    modelName,
                    color = Light.text,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (onModel != null) {
                    AIcon(AIcons.chevronDown, tint = Light.ink, size = 16.dp, modifier = Modifier.padding(start = 3.dp))
                }
            }
        }
        IconButtonTint(AIcons.pencilDotted, "New chat", onClick = onNewChat)
        if (trailingAvatar) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp, end = 6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Light.avatar)
                    .pressable(onClick = onAvatar),
                contentAlignment = Alignment.Center,
            ) {
                Text("H", color = Light.textSecondary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun IconButtonTint(@DrawableRes icon: Int, label: String, tint: Color = Light.text, size: Int = 24, onClick: () -> Unit = {}) {
    Box(modifier = Modifier.size(44.dp).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        AIcon(icon, contentDescription = label, tint = tint, size = size.dp)
    }
}

/** Chat / Task switch. The active label sits in a white pill with a soft shadow. */
@Composable
fun Segmented(activeIndex: Int = 0, onSelect: (Int) -> Unit = {}) {
    val tap = rememberTapHaptic()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("Chat", "Task").forEachIndexed { index, label ->
            val active = index == activeIndex
            Box(
                modifier = Modifier
                    .pressable { tap(); onSelect(index) }
                    .then(
                        if (active) {
                            Modifier
                                .shadow(8.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                                .background(Light.white, RoundedCornerShape(50))
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text(
                    label,
                    color = Light.ink,
                    fontSize = 18.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}

/**
 * The composer, copied from his reference: one white capsule holding the plus, the
 * text, the mic and the pale blue control on the right. The control is the send
 * circle while there is text, and the voice control when there is none.
 */
@Composable
fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onPlus: (() -> Unit)? = null,
    onBrowse: (() -> Unit)? = null,
    onVoice: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
    placeholder: String = "Ask Asterion",
    speakLabel: Boolean = false,
    busy: Boolean = false,
    onStop: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tap = rememberTapHaptic()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawComposerGlow() }
            .background(Light.white, RoundedCornerShape(50))
            .heightIn(min = 64.dp)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBrowse != null) {
            IconButtonTint(AIcons.globe, "Open a page to read", Light.ink, 24, onClick = onBrowse)
            Spacer(Modifier.width(6.dp))
        }
        if (onPlus != null) {
            IconButtonTint(AIcons.plus, "Add", Light.ink, 24, onClick = onPlus)
            Spacer(Modifier.width(6.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty() && placeholder.isNotBlank()) {
                Text(placeholder, color = Light.inkSoft, fontSize = 19.sp)
            }
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = androidx.compose.ui.text.TextStyle(color = Light.ink, fontSize = 19.sp),
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (onMore != null) {
            IconButtonTint(AIcons.hMore, "More options", Light.ink, 22, onClick = onMore)
            Spacer(Modifier.width(2.dp))
        }
        // The trailing control morphs between stop, voice and send instead of swapping, so the
        // corner of the bar never blinks.
        val trailing = when {
            busy -> if (onStop == null) "busy" else "stop"
            value.isBlank() -> "voice"
            else -> "send"
        }
        androidx.compose.animation.AnimatedContent(
            targetState = trailing,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
                    androidx.compose.animation.scaleIn(
                        animationSpec = androidx.compose.animation.core.tween(160),
                        initialScale = 0.8f,
                    )) togetherWith
                    (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) +
                        androidx.compose.animation.scaleOut(
                            animationSpec = androidx.compose.animation.core.tween(120),
                            targetScale = 0.8f,
                        ))
            },
            label = "trailing",
        ) { state ->
            when (state) {
                "stop" -> {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Light.accent)
                    .pressable { tap(); onStop?.invoke() },
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.stop, contentDescription = "Stop the answer", tint = Light.white, size = 22.dp)
            }
                }
                "busy" -> Spacer(Modifier.size(44.dp))
                "voice" -> {
            if (onVoice != null) {
                IconButtonTint(AIcons.mic, "Voice input", Light.ink, 22, onClick = onVoice)
                Spacer(Modifier.width(6.dp))
                if (speakLabel) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Light.chipWarm)
                            .pressable { tap(); onVoice() }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AIcon(AIcons.waveform, contentDescription = "Speak", tint = Light.ink, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Speak", color = Light.ink, fontSize = 17.sp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Light.chipWarm)
                            .pressable { tap(); onVoice() },
                        contentAlignment = Alignment.Center,
                    ) {
                        AIcon(AIcons.waveform, contentDescription = "Speak", tint = Light.ink, size = 20.dp)
                    }
                }
            }
                }
                else -> {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Light.accent)
                    .pressable { tap(); onSend() },
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.arrowUp, contentDescription = "Send", tint = Light.white, size = 22.dp)
            }
                }
            }
        }
    }
}

/** A suggestion row on the home screen: a plain outline icon then two lines of text. */
@Composable
fun SuggestionRow(@DrawableRes icon: Int, line1: String, line2: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .padding(horizontal = 28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        AIcon(icon, size = 22.dp, tint = Light.textSecondary)
        Column(Modifier.padding(start = 18.dp)) {
            Text(line1, color = Light.text, fontSize = 16.sp, lineHeight = 21.sp)
            Text(line2, color = Light.text, fontSize = 16.sp, lineHeight = 21.sp)
        }
    }
}

/**
 * Press feedback: a soft scale-down that springs back, with no ripple.
 * Every tappable thing on the light screens uses this.
 */
@Composable
fun Modifier.pressable(enabled: Boolean = true, scaleTo: Float = 0.96f, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleTo else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "press",
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/** Gentle fade and lift when a screen or sheet first appears. */
@Composable
fun FadeIn(content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(220), label = "fade")
    val lift by animateFloatAsState(if (shown) 0f else 12f, tween(260), label = "lift")
    Box(Modifier.graphicsLayer { this.alpha = alpha; translationY = lift }) { content() }
}

/** One haptic tick for the main actions. Silent on devices without a vibrator. */
@Composable
fun rememberTapHaptic(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        Unit
    }
}

/** Real dictation: the phone's own speech input listens and hands back one line of text. */
@Composable
fun rememberDictation(onText: (String) -> Unit): () -> Unit {
    val latest = rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) latest.value(spoken)
        }
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
        }
        runCatching { launcher.launch(intent) }
        Unit
    }
}

/** The same capsule, but a real text field: draft, then dictate or send. */
@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Ask Asterion",
    onSend: () -> Unit = {},
    onPlus: (() -> Unit)? = null,
    enabled: Boolean = true,
    startVoice: Boolean = false,
    onVoiceHandled: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tap = rememberTapHaptic()
    val dictate = rememberDictation { spoken ->
        onValueChange(if (value.isBlank()) spoken else value.trimEnd() + " " + spoken)
    }
    LaunchedEffect(startVoice) {
        if (startVoice) {
            dictate()
            onVoiceHandled()
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .drawBehind { drawComposerGlow() }
            .background(Light.white, RoundedCornerShape(50))
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onPlus != null) {
            IconButtonTint(AIcons.plus, "Add a photo", onClick = onPlus)
        }
        Box(
            Modifier
                .weight(1f)
                .padding(start = if (onPlus != null) 6.dp else 16.dp, end = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = Light.textSecondary, fontSize = 17.sp)
            }
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                textStyle = androidx.compose.ui.text.TextStyle(color = Light.text, fontSize = 17.sp),
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isBlank()) {
            IconButtonTint(AIcons.mic, "Voice input", onClick = dictate)
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Light.accentTint)
                    .pressable { tap(); onSend() },
                contentAlignment = Alignment.Center,
            ) {
                AIcon(AIcons.arrowUp, contentDescription = "Send", tint = Light.accent, size = 20.dp)
            }
        }
        Spacer(Modifier.width(2.dp))
    }
}

/** The thread's floating bar: a white circle on the left, plain model name, one white pill on the right. */
@Composable
fun ThreadTopBar(
    modelName: String = ModelChoice.label,
    onBack: () -> Unit = {},
    onModel: (() -> Unit)? = null,
    onNewChat: (() -> Unit)? = {},
    onMore: (() -> Unit)? = null,
    backLabel: String = "Menu",
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Below the status bar, not under it: the bar's own background is the page, and a
            // button drawn in the status bar reads as a glitch.
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(46.dp)
                .shadow(12.dp, CircleShape, ambientColor = Light.shadow, spotColor = Light.shadow)
                .background(Light.white, CircleShape)
                .pressable(onClick = onBack),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AIcon(AIcons.menu, contentDescription = backLabel, tint = Light.text, size = 22.dp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(50))
                .then(if (onModel != null) Modifier.pressable(onClick = onModel) else Modifier)
                .padding(horizontal = 86.dp, vertical = 4.dp),
        ) {
            Text(
                modelName,
                color = Light.text,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onModel != null) {
                Spacer(Modifier.width(3.dp))
                AIcon(AIcons.chevronDown, contentDescription = null, tint = Light.text, size = 14.dp)
            }
        }
        if (onNewChat != null || onMore != null) Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .shadow(12.dp, RoundedCornerShape(50), ambientColor = Light.shadow, spotColor = Light.shadow)
                .background(Light.white, RoundedCornerShape(50))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onNewChat != null) RefComposeMark(onClick = onNewChat, size = 22.dp, tint = Light.text)
            if (onMore != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .pressable(onClick = onMore),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        painter = androidx.compose.ui.res.painterResource(RefDots),
                        contentDescription = "More options",
                        tint = Light.text,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** A small white card over the thread: one field, Cancel and Save. Used for renaming. */
@Composable
fun TextPromptPanel(
    title: String,
    initial: String,
    placeholder: String,
    onCancel: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initial) }
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(26.dp, RoundedCornerShape(28.dp), ambientColor = Light.menuShadow, spotColor = Light.menuShadow)
                .clip(RoundedCornerShape(28.dp))
                .background(Light.white)
                .padding(22.dp),
        ) {
            Text(title, color = Light.ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Light.chipWarm.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = Light.inkSoft, fontSize = 17.sp)
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Light.ink, fontSize = 17.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .pressable(onClick = onCancel)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text("Cancel", color = Light.textSecondary, fontSize = 16.sp)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Light.accent)
                        .pressable { if (value.trim().isNotEmpty()) onSave(value.trim()) }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text("Save", color = Light.white, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** A small white card over the thread that asks before something is removed. */
@Composable
fun ConfirmPanel(
    title: String,
    body: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(26.dp, RoundedCornerShape(28.dp), ambientColor = Light.menuShadow, spotColor = Light.menuShadow)
                .clip(RoundedCornerShape(28.dp))
                .background(Light.white)
                .padding(22.dp),
        ) {
            Text(title, color = Light.ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Text(body, color = Light.textSecondary, fontSize = 15.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .pressable(onClick = onCancel)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text("Cancel", color = Light.textSecondary, fontSize = 16.sp)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Light.accent)
                        .pressable(onClick = onConfirm)
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(confirmLabel, color = Light.white, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
