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

/** The pencil inside its dashed ring, the way the reference draws it. */
@Composable
fun RefComposeMark(onClick: (() -> Unit)?, size: Dp = 24.dp, tint: Color = Light.refInk) {
    Box(
        modifier = Modifier
            .size(size + 12.dp)
            .then(if (onClick == null) Modifier else Modifier.pressable(onClick = onClick)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val u = this.size.width / 24f
            val stroke = Stroke(
                width = 1.7f * u,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            )
            // A ring open at its top right, with the pencil lying across the opening.
            drawArc(
                color = tint,
                startAngle = 14f,
                sweepAngle = 288f,
                useCenter = false,
                topLeft = Offset(3.0f * u, 4.6f * u),
                size = androidx.compose.ui.geometry.Size(17.6f * u, 17.6f * u),
                style = stroke,
            )
            val tip = Offset(5.8f * u, 19.0f * u)
            val dir = Offset(0.707f, -0.707f)
            val nrm = Offset(0.707f, 0.707f)
            val half = 1.75f * u
            val len = 11.8f * u
            val pencil = androidx.compose.ui.graphics.Path().apply {
                moveTo(tip.x, tip.y)
                val neck = Offset(tip.x + dir.x * 2.6f * u, tip.y + dir.y * 2.6f * u)
                moveTo(tip.x, tip.y)
                lineTo(neck.x + nrm.x * half, neck.y + nrm.y * half)
                lineTo(tip.x + dir.x * len + nrm.x * half, tip.y + dir.y * len + nrm.y * half)
                lineTo(tip.x + dir.x * len - nrm.x * half, tip.y + dir.y * len - nrm.y * half)
                lineTo(neck.x - nrm.x * half, neck.y - nrm.y * half)
                close()
            }
            drawPath(pencil, color = tint, style = stroke)
        }
    }
}

/**
 * The menu glyphs from the reference: share out of a tray, a pin, a pencil and a bin, in the
 * outlined family his are drawn from, at one stroke weight and one size.
 */
val RefShare = Icons.Outlined.Share
val RefPin = Icons.Outlined.PushPin
val RefRename = Icons.Outlined.Edit
val RefBin = Icons.Outlined.Delete
val RefDots = Icons.Outlined.MoreHoriz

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

/** The reference's four menu glyphs, traced from his crop on a 24-unit grid. */
@Composable
fun RefShareMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(1.9f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val tray = androidx.compose.ui.graphics.Path().apply {
            moveTo(4.6f * u, 13.4f * u)
            lineTo(4.6f * u, 17.4f * u)
            cubicTo(4.6f * u, 19.6f * u, 6.2f * u, 20.4f * u, 8.4f * u, 20.4f * u)
            lineTo(15.6f * u, 20.4f * u)
            cubicTo(17.8f * u, 20.4f * u, 19.4f * u, 19.6f * u, 19.4f * u, 17.4f * u)
            lineTo(19.4f * u, 13.4f * u)
        }
        drawPath(tray, color = tint, style = st)
        drawLine(tint, Offset(12f * u, 16.6f * u), Offset(12f * u, 4.4f * u), strokeWidth = 1.9f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val head = androidx.compose.ui.graphics.Path().apply {
            moveTo(8.2f * u, 8.0f * u)
            lineTo(12f * u, 4.3f * u)
            lineTo(15.8f * u, 8.0f * u)
        }
        drawPath(head, color = tint, style = st)
    }
}

@Composable
fun RefPinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(1.9f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(9.4f * u, 4.0f * u)
            lineTo(14.6f * u, 4.0f * u)
            lineTo(14.6f * u, 10.6f * u)
            cubicTo(14.6f * u, 11.6f * u, 15.4f * u, 12.2f * u, 16.4f * u, 13.0f * u)
            lineTo(7.6f * u, 13.0f * u)
            cubicTo(8.6f * u, 12.2f * u, 9.4f * u, 11.6f * u, 9.4f * u, 10.6f * u)
            close()
        }
        drawPath(body, color = tint, style = st)
        drawLine(tint, Offset(12f * u, 13.0f * u), Offset(12f * u, 20.4f * u), strokeWidth = 1.9f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

@Composable
fun RefPencilMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(1.9f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val d = Offset(0.707f, -0.707f)
        val n = Offset(0.707f, 0.707f)
        val tip = Offset(4.6f * u, 19.4f * u)
        fun p(along: Float, side: Float) = Offset(
            tip.x + d.x * along * u + n.x * side * u,
            tip.y + d.y * along * u + n.y * side * u,
        )
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(p(2.4f, 1.9f).x, p(2.4f, 1.9f).y)
            lineTo(p(13.0f, 1.9f).x, p(13.0f, 1.9f).y)
            val c = p(15.4f, 0f)
            val e1 = p(13.0f, -1.9f)
            quadraticBezierTo(c.x, c.y, e1.x, e1.y)
            lineTo(p(2.4f, -1.9f).x, p(2.4f, -1.9f).y)
            close()
        }
        drawPath(body, color = tint, style = st)
    }
}

@Composable
fun RefBinMark(size: Dp = 20.dp, tint: Color = Light.refInk) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(1.9f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        drawLine(tint, Offset(4.2f * u, 6.6f * u), Offset(19.8f * u, 6.6f * u), strokeWidth = 1.9f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawArc(
            color = tint, startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(9.0f * u, 3.2f * u),
            size = androidx.compose.ui.geometry.Size(6.0f * u, 6.4f * u),
            style = st,
        )
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(6.4f * u, 6.6f * u)
            lineTo(7.6f * u, 18.6f * u)
            cubicTo(7.8f * u, 19.9f * u, 8.6f * u, 20.4f * u, 9.6f * u, 20.4f * u)
            lineTo(14.4f * u, 20.4f * u)
            cubicTo(15.4f * u, 20.4f * u, 16.2f * u, 19.9f * u, 16.4f * u, 18.6f * u)
            lineTo(17.6f * u, 6.6f * u)
        }
        drawPath(body, color = tint, style = st)
    }
}
