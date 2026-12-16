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
import androidx.compose.ui.geometry.Offset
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

/**
 * The voice mark from the reference: a hand-drawn zigzag squiggle with two short signal arcs
 * right beside it, drawn on a 24-unit grid. No Material icon has this shape.
 */
@Composable
fun RefVoiceMark(size: Dp = 27.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(
            width = 1.5f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        val squiggle = androidx.compose.ui.graphics.Path().apply {
            moveTo(5.0f * u, 3.2f * u)
            cubicTo(9.2f * u, 4.6f * u, 9.2f * u, 7.4f * u, 5.0f * u, 8.8f * u)
            cubicTo(0.8f * u, 10.2f * u, 0.8f * u, 13.0f * u, 5.0f * u, 14.4f * u)
            cubicTo(9.2f * u, 15.8f * u, 9.2f * u, 18.6f * u, 5.0f * u, 20.0f * u)
        }
        drawPath(squiggle, color = tint, style = stroke)
        drawArc(
            color = tint, startAngle = -70f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(10.4f * u, 8.4f * u),
            size = androidx.compose.ui.geometry.Size(4.6f * u, 7.2f * u),
            style = stroke,
        )
        drawArc(
            color = tint, startAngle = -66f, sweepAngle = 132f, useCenter = false,
            topLeft = Offset(12.8f * u, 5.4f * u),
            size = androidx.compose.ui.geometry.Size(5.8f * u, 13.2f * u),
            style = stroke,
        )
    }
}

/**
 * The microphone from the reference: a wide capsule in a shallow cradle with a short stem,
 * on the same 24-unit grid as the voice mark. Material's Mic is narrower and its stem longer.
 */
@Composable
fun RefMicMark(size: Dp = 23.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val stroke = Stroke(
            width = 1.6f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(8.3f * u, 2.8f * u),
            size = androidx.compose.ui.geometry.Size(7.4f * u, 10.4f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.7f * u, 3.7f * u),
            style = stroke,
        )
        drawArc(
            color = tint, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(4.6f * u, 7.6f * u),
            size = androidx.compose.ui.geometry.Size(15.0f * u, 8.6f * u),
            style = stroke,
        )
        drawLine(tint, Offset(12f * u, 16.4f * u), Offset(12f * u, 20.0f * u),
            strokeWidth = 1.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(tint, Offset(9.0f * u, 20.4f * u), Offset(15.0f * u, 20.4f * u),
            strokeWidth = 1.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}
