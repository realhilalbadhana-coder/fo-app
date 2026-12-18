package com.hilal.fochat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Warm ivory surfaces, layered champagne, amber light, and readable brown-black ink. */
object Light {
    /** Bumped whenever the palette changes, so every screen reads the new colours. */
    var version by mutableStateOf(0)
        private set

    var page = Color(0xFFFAF6EF)
    val pageWash = Color(0xFFF2E8D9)
    val glow = Color(0xFFF3D39F)
    var composerGlow = Color(0xFFDA9D49)
    var accent = Color(0xFF765022)
    val accentTint = Color(0xFFF6E4C6)
    val heading = Color(0xFF282019)
    var text = Color(0xFF30261E)
    var textSecondary = Color(0xFF655649)
    val bubble = Color(0xFFF0E5D5)
    var tile = Color(0xFFF5EDE2)
    val iconWell = Color(0xFFF3EADD)
    val avatar = Color(0xFFEBDECD)
    var white = Color(0xFFFFFCF7)
    var hairline = Color(0xFFE9DECE)
    val shadow = Color(0x14614A31)
    val raisedShadow = Color(0x20614A31)
    val menuShadow = Color(0x2A614A31)

    var gradTop = Color(0xFFFCF9F3)
    var gradBottom = Color(0xFFF2E7D6)
    val taskGradBottom = Color(0xFFEDDFCC)
    val chatRefBottom = Color(0xFFF0E5D4)
    val taskRefBottom = taskGradBottom
    val waveCircle = Color(0xFFF7E5C8)
    val sparkleLight = Color(0xFFFFE3A5)
    val sparkleGold = Color(0xFFDCA451)
    val sparkleAmber = Color(0xFFAA6C32)
    val refInk = Color(0xFF272019)
    val refPlaceholder = Color(0xFF665749)
    var chatGradTop = Color(0xFFF4EBDD)
    var chatGradBottom = page
    var ink = Color(0xFF30261E)
    val inkSoft = Color(0xFF625347)
    val chipWarm = Color(0xFFF4E3CA)
    var card = white
    val bubbleGrey = Color(0xFFF0E5D5)
    val danger = Color(0xFFA82D24)

    /** The two themes the app really has: the warm one, and a dim version of the same ink. */
    private val warmTheme = mapOf(
        "page" to Color(0xFFFAF6EF), "gradTop" to Color(0xFFFCF9F3), "gradBottom" to Color(0xFFF2E7D6),
        "chatGradTop" to Color(0xFFF4EBDD), "chatGradBottom" to Color(0xFFFAF6EF),
        "ink" to Color(0xFF30261E), "text" to Color(0xFF30261E), "textSecondary" to Color(0xFF655649),
        "card" to Color(0xFFFFFCF7), "tile" to Color(0xFFF5EDE2), "hairline" to Color(0xFFE9DECE),
        "accent" to Color(0xFF765022), "white" to Color(0xFFFFFCF7), "composerGlow" to Color(0xFFDA9D49),
    )
    private val dimTheme = mapOf(
        "page" to Color(0xFF171310), "gradTop" to Color(0xFF1D1814), "gradBottom" to Color(0xFF241D17),
        "chatGradTop" to Color(0xFF1F1915), "chatGradBottom" to Color(0xFF171310),
        "ink" to Color(0xFFF4EBDD), "text" to Color(0xFFEDE3D5), "textSecondary" to Color(0xFFB6A794),
        "card" to Color(0xFF221C17), "tile" to Color(0xFF2A231C), "hairline" to Color(0xFF352C24),
        "accent" to Color(0xFFE0B475), "white" to Color(0xFF171310), "composerGlow" to Color(0xFF8A5F2A),
    )

    /** Applies a stored preference name. Anything unknown falls back to the warm theme. */
    fun applyTheme(name: String, systemDark: Boolean = false) {
        val chosen = when (name) {
            "dim" -> dimTheme
            "system" -> if (systemDark) dimTheme else warmTheme
            else -> warmTheme
        }
        // Nothing changed means nothing to redraw: bumping the version would rebuild the whole
        // screen tree and throw away where the person was standing.
        if (page == chosen.getValue("page") &&
            ink == chosen.getValue("ink") &&
            accent == chosen.getValue("accent") &&
            card == chosen.getValue("card")
        ) return
        page = chosen.getValue("page"); gradTop = chosen.getValue("gradTop"); gradBottom = chosen.getValue("gradBottom")
        chatGradTop = chosen.getValue("chatGradTop"); chatGradBottom = chosen.getValue("chatGradBottom")
        ink = chosen.getValue("ink"); text = chosen.getValue("text"); textSecondary = chosen.getValue("textSecondary")
        card = chosen.getValue("card"); tile = chosen.getValue("tile"); hairline = chosen.getValue("hairline")
        accent = chosen.getValue("accent"); white = chosen.getValue("white"); composerGlow = chosen.getValue("composerGlow")
        version += 1
    }

    val themeNames = listOf("system" to "System", "warm" to "Warm ivory", "dim" to "Dim")
}
