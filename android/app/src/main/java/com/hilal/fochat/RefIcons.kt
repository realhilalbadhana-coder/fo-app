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
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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

/** The pencil inside its dashed ring, the way the reference draws it. */
@Composable
fun RefPencilDashed(onClick: () -> Unit, size: Dp = 26.dp) {
    Box(
        modifier = Modifier
            .size(size + 10.dp)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val radius = this.size.minDimension / 2f - 1.dp.toPx()
            drawCircle(
                color = Light.refInk,
                radius = radius,
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2f.dp.toPx(), 2.2f.dp.toPx())),
                ),
            )
        }
        Icon(
            imageVector = RefIcons.pencil,
            contentDescription = "New chat",
            tint = Light.refInk,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}
