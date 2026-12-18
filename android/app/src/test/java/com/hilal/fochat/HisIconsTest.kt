package com.hilal.fochat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every one of Hilal's own vectors must inflate and draw on Android, not just in a preview. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HisIconsTest {

    private val ids = mapOf(
        "about" to R.drawable.h_ic_about,
        "avatar" to R.drawable.h_ic_avatar,
        "browser" to R.drawable.h_ic_browser,
        "contact_info" to R.drawable.h_ic_contact_info,
        "device_controls" to R.drawable.h_ic_device_controls,
        "gem_manager" to R.drawable.h_ic_gem_manager,
        "gemini_history" to R.drawable.h_ic_gemini_history,
        "help" to R.drawable.h_ic_help,
        "import_memory" to R.drawable.h_ic_import_memory,
        "manage_account" to R.drawable.h_ic_manage_account,
        "media" to R.drawable.h_ic_media,
        "notifications" to R.drawable.h_ic_notifications,
        "personal_intelligence" to R.drawable.h_ic_personal_intelligence,
        "privacy_help_hub" to R.drawable.h_ic_privacy_help_hub,
        "public_links" to R.drawable.h_ic_public_links,
        "report_problem" to R.drawable.h_ic_report_problem,
        "task_settings" to R.drawable.h_ic_task_settings,
        "theme" to R.drawable.h_ic_theme,
        "updates" to R.drawable.h_ic_updates,
        "usage_limits" to R.drawable.h_ic_usage_limits,
        "voice" to R.drawable.h_ic_voice,
    )

    @Test
    fun everyHisIconInflatesAndDraws() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val failures = mutableListOf<String>()
        ids.forEach { (name, id) ->
            try {
                val d: Drawable = ctx.getDrawable(id) ?: throw IllegalStateException("null drawable")
                d.setBounds(0, 0, 48, 48)
                val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
                d.draw(Canvas(bmp))
                var painted = 0
                for (x in 0 until 48 step 3) for (y in 0 until 48 step 3) {
                    if (bmp.getPixel(x, y) != 0) painted++
                }
                if (painted == 0) failures += "$name drew nothing"
            } catch (t: Throwable) {
                failures += "$name threw ${t::class.java.simpleName}: ${t.message}"
            }
        }
        assertTrue("failures: $failures", failures.isEmpty())
    }
}
