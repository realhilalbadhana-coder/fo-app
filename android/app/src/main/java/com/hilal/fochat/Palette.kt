package com.hilal.fochat

import androidx.compose.ui.graphics.Color

/**
 * Every colour in the app lives here, sampled from his reference image
 * (dark ENLAZ auth screen, Dec 13 2026). To change the scheme, change this file.
 */
object Palette {
    val page = Color(0xFF050505)
    val textPrimary = Color(0xFFFFFFFF)
    val textSecondary = Color(0xFF828282)
    val placeholder = Color(0xFF444444)
    val label = Color(0xFFE8E8E8)
    val underline = Color(0xFF4A4A4A)
    val link = Color(0xFF4B54D8)

    // Sign in button: dark teal at the left, deep purple at the right.
    val buttonStart = Color(0xFF0B2A33)
    val buttonMid = Color(0xFF14172E)
    val buttonEnd = Color(0xFF3B2C4A)

    // The bloom behind the page, rising from the bottom right.
    val bloomCore = Color(0xFFFFFFFF)
    // The bloom's own alphas live in PageBackground's gradient stops.
    val bloom = Color(0x66FFFFFF)
    val bloomWide = Color(0x12FFFFFF)
    val bloomFade = Color(0x1AFFFFFF)

    // A faint light along the button's edge.
    val buttonEdge = Color(0x26FFFFFF)
    val buttonGlow = Color(0xFF3B2C4A)

    // Glass pills over the page.
    val pillFill = Color(0x1FFFFFFF)
    val pillTint = Color(0x0D000000)
    val pillBorder = Color(0x40FFFFFF)
}
