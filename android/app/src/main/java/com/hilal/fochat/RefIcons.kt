package com.hilal.fochat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One reference icon at the size the screenshots use. */
@Composable
fun RefIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Light.refInk,
    size: Dp = 24.dp,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** The icon set for the reference screens: Material Symbols, outlined, weight 400. */
object RefIcons {
    @DrawableRes val menu = R.drawable.ic_r_menu
    @DrawableRes val chevronDown = R.drawable.ic_r_chevron_down
    @DrawableRes val pencil = R.drawable.ic_r_pencil
    @DrawableRes val book = R.drawable.ic_r_book
    @DrawableRes val image = R.drawable.ic_r_image
    @DrawableRes val paperclip = R.drawable.ic_r_paperclip
    @DrawableRes val briefcase = R.drawable.ic_r_briefcase
    @DrawableRes val wrench = R.drawable.ic_r_wrench
    @DrawableRes val plus = R.drawable.ic_r_plus
    @DrawableRes val mic = R.drawable.ic_r_mic
    @DrawableRes val waveform = R.drawable.ic_r_waveform
}

/** The menu glyphs: the same Symbols family as everything else. */
@DrawableRes val RefShare = R.drawable.ic_r_share
@DrawableRes val RefPin = R.drawable.ic_r_pin
@DrawableRes val RefRename = R.drawable.ic_r_rename
@DrawableRes val RefBin = R.drawable.h_ic_delete
@DrawableRes val RefDots = R.drawable.h_ic_more

/**
 * The compose mark from the reference layout: Symbols' edit glyph inside the tappable ring.
 */
@Composable
fun RefComposeMark(onClick: (() -> Unit)?, size: Dp = 24.dp, tint: Color = Light.refInk) {
    Box(
        modifier = Modifier
            .size(size + 12.dp)
            .then(if (onClick == null) Modifier else Modifier.pressable(onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        RefIcon(R.drawable.h_ic_branch_in_new_chat, "New chat", tint = tint, size = size)
    }
}

/** The small marks the menus and the composer use, all from Material Symbols. */
@Composable
fun RefVoiceMark(size: Dp = 27.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.h_ic_voice, "Voice", tint = tint, size = size)
}

@Composable
fun RefMicMark(size: Dp = 23.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.ic_r_mic, "Microphone", tint = tint, size = size)
}

@Composable
fun RefShareMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.ic_r_share, "Share", tint = tint, size = size)
}

@Composable
fun RefPinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.ic_r_pin, "Pin", tint = tint, size = size)
}

@Composable
fun RefPencilMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.ic_r_rename, "Rename", tint = tint, size = size)
}

@Composable
fun RefBinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(R.drawable.ic_r_bin, "Delete", tint = tint, size = size)
}
