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

    // ---- Rebuild, Dec 14 2026, read off his eight reference screenshots.
    val gradTop = Color(0xFFF9F9F9)
    val gradBottom = Color(0xFFC4E2FC)
    val taskGradBottom = Color(0xFF9AA2FB)
    // The reference screens, sampled from the three screenshots he sent.
    // The reference bottoms, pulled 8% toward the top colour so the fall-off reads soft
    // rather than saturated.
    val chatRefBottom = Color(0xFFBEDFFD)
    val taskRefBottom = Color(0xFF7EA2F5)
    val waveCircle = Color(0xFFDAF1FF)
    // Text and icon colours sampled from the same screenshots.
    val refInk = Color(0xFF16171C)
    val refPlaceholder = Color(0xFF808080)
    val chatGradTop = Color(0xFFBFD9F2)
    val chatGradBottom = Color(0xFFFFFFFF)
    val ink = Color(0xFF1F1F1F)
    val inkSoft = Color(0xFF5F6368)
    val chipBlue = Color(0xFFD3E7FB)
    val card = Color(0xFFFFFFFF)
    val bubbleGrey = Color(0xFFEFEFF1)
    val danger = Color(0xFFB3261E)
}
