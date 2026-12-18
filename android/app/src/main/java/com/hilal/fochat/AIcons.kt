package com.hilal.fochat

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Our own icon set: 24dp grid, one 1.7dp stroke, round caps and joins, no filled
 * shapes apart from the three-dot and share dots. Drawn to match the reference so
 * nothing looks borrowed from another app.
 */
object AIcons {
    // Hilal's own vector drawables, used exactly as he sent them.
    @DrawableRes val hManageAccount = R.drawable.h_ic_manage_account
    @DrawableRes val hUsageLimits = R.drawable.h_ic_usage_limits
    @DrawableRes val hNotifications = R.drawable.h_ic_notifications
    @DrawableRes val hMemory = R.drawable.h_ic_personal_intelligence
    @DrawableRes val hAvatar = R.drawable.h_ic_avatar
    @DrawableRes val hTaskSettings = R.drawable.h_ic_task_settings
    @DrawableRes val hGems = R.drawable.h_ic_gem_manager
    @DrawableRes val hTheme = R.drawable.h_ic_theme
    @DrawableRes val hVoice = R.drawable.h_ic_voice
    @DrawableRes val hMedia = R.drawable.h_ic_media
    @DrawableRes val hDeviceControls = R.drawable.h_ic_device_controls
    @DrawableRes val hHistory = R.drawable.h_ic_gemini_history
    @DrawableRes val hImportMemory = R.drawable.h_ic_import_memory
    @DrawableRes val hPublicLinks = R.drawable.h_ic_public_links
    @DrawableRes val hPrivacy = R.drawable.h_ic_privacy_help_hub
    @DrawableRes val hContactInfo = R.drawable.h_ic_contact_info
    @DrawableRes val hAbout = R.drawable.h_ic_about
    @DrawableRes val hUpdates = R.drawable.h_ic_updates
    @DrawableRes val hReportProblem = R.drawable.h_ic_report_problem
    @DrawableRes val hHelp = R.drawable.h_ic_help
    @DrawableRes val hBrowser = R.drawable.h_ic_browser
    @DrawableRes val menu = R.drawable.ic_a_menu
    @DrawableRes val pencil = R.drawable.ic_a_pencil
    @DrawableRes val more = R.drawable.ic_a_more
    @DrawableRes val plus = R.drawable.ic_a_plus
    @DrawableRes val mic = R.drawable.ic_a_mic
    @DrawableRes val waveform = R.drawable.ic_a_waveform
    @DrawableRes val image = R.drawable.ic_a_image
    @DrawableRes val camera = R.drawable.ic_a_camera
    @DrawableRes val video = R.drawable.ic_a_video
    @DrawableRes val music = R.drawable.ic_a_music
    @DrawableRes val canvas = R.drawable.ic_a_canvas
    @DrawableRes val library = R.drawable.ic_a_library
    @DrawableRes val clock = R.drawable.ic_a_clock
    @DrawableRes val cap = R.drawable.ic_a_cap
    @DrawableRes val notebook = R.drawable.ic_a_notebook
    @DrawableRes val chat = R.drawable.ic_a_chat
    @DrawableRes val bookOpen = R.drawable.ic_a_book_open
    @DrawableRes val swap = R.drawable.ic_a_swap
    @DrawableRes val list = R.drawable.ic_a_list
    @DrawableRes val gear = R.drawable.ic_a_gear
    @DrawableRes val thumbUp = R.drawable.ic_a_thumb_up
    @DrawableRes val thumbDown = R.drawable.ic_a_thumb_down
    @DrawableRes val copy = R.drawable.ic_a_copy
    @DrawableRes val share = R.drawable.ic_a_share
    @DrawableRes val speaker = R.drawable.ic_a_speaker
    @DrawableRes val chevronDown = R.drawable.ic_a_chevron_down
    @DrawableRes val close = R.drawable.ic_a_close
    @DrawableRes val search = R.drawable.ic_a_search
    @DrawableRes val arrowDown = R.drawable.ic_a_arrow_down
    @DrawableRes val bulb = R.drawable.ic_a_bulb
    @DrawableRes val notif = R.drawable.ic_a_notif
    @DrawableRes val newChat = R.drawable.ic_a_newchat
    @DrawableRes val images = R.drawable.ic_a_images
    @DrawableRes val newNotebook = R.drawable.ic_a_newnotebook

    @DrawableRes val pin = R.drawable.ic_a_pin
    @DrawableRes val pencilDotted = R.drawable.ic_a_pencil_dotted
    @DrawableRes val filter = R.drawable.ic_a_filter
    @DrawableRes val globe = R.drawable.ic_a_globe
    @DrawableRes val moon = R.drawable.ic_a_moon
    @DrawableRes val back = R.drawable.ic_a_back
    @DrawableRes val arrowUp = R.drawable.ic_a_arrow_up
    @DrawableRes val stop = R.drawable.ic_a_stop
    @DrawableRes val retry = R.drawable.ic_a_retry
    @DrawableRes val tick = R.drawable.ic_a_tick
    @DrawableRes val lineFace = R.drawable.ic_line_face
    @DrawableRes val linePerson = R.drawable.ic_line_person
    @DrawableRes val lineMask = R.drawable.ic_line_mask
    @DrawableRes val lineChart = R.drawable.ic_line_chart
    @DrawableRes val lineWrench = R.drawable.ic_line_wrench
}

@Composable
fun AIcon(
    @DrawableRes icon: Int,
    contentDescription: String? = null,
    tint: Color = Light.text,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}
