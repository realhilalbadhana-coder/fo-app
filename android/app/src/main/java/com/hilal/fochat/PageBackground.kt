package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

/**
 * The dark page with the soft bloom rising from the bottom right, used by the three
 * auth screens that are still on the old design (create profile, forgot password,
 * recovery code). It goes away with them when they move to the light language.
 */
@Composable
internal fun PageBackground() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.page),
    ) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val radius = maxOf(h * 1.02f, w * 1.6f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to Palette.bloomCore,
                                0.10f to Color(0xE0FFFFFF),
                                0.20f to Color(0x8AFFFFFF),
                                0.27f to Color(0x4DFFFFFF),
                                0.36f to Color(0x1FFFFFFF),
                                0.45f to Color(0x0DFFFFFF),
                                0.60f to Color(0x05FFFFFF),
                                1.00f to Color(0x00FFFFFF),
                            ),
                            center = Offset(w, h),
                            radius = radius,
                        ),
                    )
                },
        )
    }
}
