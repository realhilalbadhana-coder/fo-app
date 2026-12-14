package com.hilal.fochat

import androidx.compose.ui.graphics.Color

/**
 * Light palette for the chat screens, read off the nine reference screenshots
 * (Dec 13 2026): near-white page, pale lavender-blue wash behind the hero,
 * one accent blue, near-black text. The dark auth screen keeps its own colours
 * in Palette.kt and is untouched by this file.
 */
object Light {
    val page = Color(0xFFFBFBFD)
    val pageWash = Color(0xFFCFE2FD)
    val glow = Color(0xFFBFD8FC)
    val accent = Color(0xFF3B6DF6)
    val accentTint = Color(0xFFE6EDFE)
    val heading = Color(0xFF1A1D22)
    val text = Color(0xFF23262C)
    val textSecondary = Color(0xFF7A7F87)
    val bubble = Color(0xFFEDEDF0)
    val tile = Color(0xFFF3F5F9)
    val iconWell = Color(0xFFF1F3F8)
    val avatar = Color(0xFFE4E6EA)
    val white = Color(0xFFFFFFFF)
    val hairline = Color(0xFFE7E8EC)
    val shadow = Color(0x0D101114)
}
