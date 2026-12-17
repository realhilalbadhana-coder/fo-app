package com.hilal.fochat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Portrait
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The icon set for the two reference screens: Material outlined icons, one stroke weight,
 * one optical size, instead of the app's older hand-drawn set.
 */
object RefIcons {
    val menu: ImageVector = Icons.Outlined.Menu
    val chevronDown: ImageVector = Icons.Outlined.KeyboardArrowDown
    val pencil: ImageVector = Icons.Outlined.Edit
    val book: ImageVector = Icons.Outlined.Book
    val image: ImageVector = Icons.Outlined.Portrait
    val paperclip: ImageVector = Icons.Outlined.AttachFile
    val briefcase: ImageVector = Icons.Outlined.WorkOutline
    val wrench: ImageVector = Icons.Outlined.Build
    val plus: ImageVector = Icons.Outlined.Add
    val mic: ImageVector = Icons.Outlined.Mic
    val waveform: ImageVector = Icons.Outlined.GraphicEq
}

/** One reference icon at the size the screenshots use. */
@Composable
fun RefIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Light.refInk,
    size: Dp = 24.dp,
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** The menu glyphs: Material outlined, one stroke weight, one optical size. */
val RefShare = Icons.Outlined.Share
val RefPin = Icons.Outlined.PushPin
val RefRename = Icons.Outlined.Edit
val RefBin = Icons.Outlined.Delete
val RefDots = Icons.Outlined.MoreHoriz

/**
 * The compose mark from the reference layout, drawn with Material's own Edit glyph inside the
 * tappable ring instead of a traced pencil.
 */
@Composable
fun RefComposeMark(onClick: (() -> Unit)?, size: Dp = 24.dp, tint: Color = Light.refInk) {
    Box(
        modifier = Modifier
            .size(size + 12.dp)
            .then(if (onClick == null) Modifier else Modifier.pressable(onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        RefIcon(Icons.Outlined.Edit, "New chat", tint = tint, size = size)
    }
}

/**
 * The small marks the menus and the composer use. All of them are Material outlined icons now,
 * the same family and stroke as the rest of the app; none is traced by hand.
 */
@Composable
fun RefVoiceMark(size: Dp = 27.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.GraphicEq, "Voice", tint = tint, size = size)
}

@Composable
fun RefMicMark(size: Dp = 23.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.Mic, "Microphone", tint = tint, size = size)
}

@Composable
fun RefShareMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.Share, "Share", tint = tint, size = size)
}

@Composable
fun RefPinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.PushPin, "Pin", tint = tint, size = size)
}

@Composable
fun RefPencilMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.Edit, "Rename", tint = tint, size = size)
}

@Composable
fun RefBinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    RefIcon(Icons.Outlined.Delete, "Delete", tint = tint, size = size)
}
