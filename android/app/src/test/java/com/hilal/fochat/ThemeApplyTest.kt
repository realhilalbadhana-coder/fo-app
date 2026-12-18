package com.hilal.fochat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Applying the theme that is already on screen must not rebuild the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ThemeApplyTest {

    @Test
    fun applyingTheSameThemeDoesNotBumpTheVersion() {
        Light.applyTheme("warm")
        val after = Light.version
        Light.applyTheme("warm")
        Light.applyTheme("system", systemDark = false)
        assertEquals("same palette must not bump", after, Light.version)
    }

    @Test
    fun aRealChangeStillBumpsTheVersion() {
        Light.applyTheme("warm")
        val before = Light.version
        Light.applyTheme("dim")
        assertTrue("a real change must redraw", Light.version > before)
        Light.applyTheme("warm")
    }
}
