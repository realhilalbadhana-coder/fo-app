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
    // Hilal's own vector drawables, used exactly as he sent them and tinted at draw time.
    @DrawableRes val hManageAccount = R.drawable.h_ic_manage_account
    @DrawableRes val hUsageLimits = R.drawable.h_ic_usage_limits
    @DrawableRes val hNotifications = R.drawable.h_ic_notifications
    @DrawableRes val hMemory = R.drawable.h_ic_personal_intelligence
    @DrawableRes val hAvatar = R.drawable.h_ic_avatar
    @DrawableRes val hTaskSettings = R.drawable.h_ic_task_settings
    @DrawableRes val hModel = R.drawable.h_ic_gem_manager
    @DrawableRes val hTheme = R.drawable.h_ic_theme
    @DrawableRes val hVoice = R.drawable.h_ic_voice
    @DrawableRes val hMedia = R.drawable.h_ic_media
    @DrawableRes val hDeviceControls = R.drawable.h_ic_device_controls
    @DrawableRes val hHistory = R.drawable.h_ic_gemini_history
    // His README reuses the share drawing for import memory.
    @DrawableRes val hImportMemory = R.drawable.h_ic_share
    @DrawableRes val hPublicLinks = R.drawable.h_ic_public_links
    @DrawableRes val hYourPublicLinks = R.drawable.h_ic_your_public_links
    @DrawableRes val hPrivacy = R.drawable.h_ic_privacy_help_hub
    @DrawableRes val hContactInfo = R.drawable.h_ic_contact_info
    @DrawableRes val hAbout = R.drawable.h_ic_about
    @DrawableRes val hUpdates = R.drawable.h_ic_updates
    @DrawableRes val hReportProblem = R.drawable.h_ic_report_problem
    @DrawableRes val hHelp = R.drawable.h_ic_help
    @DrawableRes val hBrowser = R.drawable.h_ic_browser

    // The rest of his set, used across the drawer, composer, chat actions and menus.
    @DrawableRes val hLibrary = R.drawable.h_ic_files
    @DrawableRes val hFiles = R.drawable.h_ic_files_attachment
    @DrawableRes val hImages = R.drawable.h_ic_photos
    @DrawableRes val hPhotos = R.drawable.h_ic_photos
    @DrawableRes val hCreateImage = R.drawable.h_ic_create_image
    @DrawableRes val hCreateVideo = R.drawable.h_ic_create_video
    // His README reuses the media drawing for create music.
    @DrawableRes val hCreateMusic = R.drawable.h_ic_media
    @DrawableRes val hCamera = R.drawable.h_ic_camera
    @DrawableRes val hCanvas = R.drawable.h_ic_canvas
    @DrawableRes val hStudents = R.drawable.h_ic_guided_learning
    @DrawableRes val hDeepResearch = R.drawable.h_ic_deep_research
    @DrawableRes val hNewChat = R.drawable.h_ic_branch_in_new_chat
    @DrawableRes val hBranch = R.drawable.h_ic_branch
    @DrawableRes val hNewNotebook = R.drawable.h_ic_add_to_notebook
    @DrawableRes val hNotebook = R.drawable.h_ic_notebook
    @DrawableRes val hMore = R.drawable.h_ic_more_horiz
    @DrawableRes val hShare = R.drawable.h_ic_share
    @DrawableRes val hPin = R.drawable.h_ic_pin
    @DrawableRes val hRename = R.drawable.h_ic_rename
    @DrawableRes val hChatBranch = R.drawable.h_ic_branch_chat
    @DrawableRes val hCopy = R.drawable.h_ic_copy
    @DrawableRes val hLike = R.drawable.h_ic_thumb_up
    @DrawableRes val hDislike = R.drawable.h_ic_thumb_down
    @DrawableRes val hDelete = R.drawable.h_ic_delete
    @DrawableRes val hVolume = R.drawable.h_ic_volume
    @DrawableRes val hExport = R.drawable.h_ic_export
    @DrawableRes val hExportDocs = R.drawable.h_ic_export_to_docs
    @DrawableRes val hDrive = R.drawable.h_ic_drive
    @DrawableRes val hGmail = R.drawable.h_ic_gmail
    // His README reuses the report-problem drawing for feedback.
    @DrawableRes val hFeedback = R.drawable.h_ic_report_problem
    @DrawableRes val hViewCode = R.drawable.h_ic_view_code
    @DrawableRes val hSkills = R.drawable.h_ic_skills_apps

    // Controls with no icon in his set yet; these stay on Material Symbols and are on the list
    // sent back to him.
    @DrawableRes val arrowDown = R.drawable.ic_a_arrow_down
    @DrawableRes val bulb = R.drawable.ic_a_bulb
    @DrawableRes val cap = R.drawable.ic_a_cap
    @DrawableRes val globe = R.drawable.ic_a_globe
    @DrawableRes val notebook = R.drawable.ic_a_notebook
    @DrawableRes val speaker = R.drawable.ic_a_speaker
    @DrawableRes val menu = R.drawable.ic_a_menu
    @DrawableRes val pencil = R.drawable.h_ic_rename
    @DrawableRes val plus = R.drawable.ic_a_plus
    @DrawableRes val mic = R.drawable.ic_a_mic
    @DrawableRes val waveform = R.drawable.ic_a_waveform
    @DrawableRes val image = R.drawable.ic_a_image
    @DrawableRes val clock = R.drawable.ic_a_clock
    @DrawableRes val chat = R.drawable.ic_a_chat
    @DrawableRes val swap = R.drawable.ic_a_swap
    @DrawableRes val gear = R.drawable.ic_a_gear
    @DrawableRes val share = R.drawable.h_ic_share
    @DrawableRes val chevronDown = R.drawable.ic_a_chevron_down
    @DrawableRes val close = R.drawable.ic_a_close
    @DrawableRes val search = R.drawable.ic_a_search
    @DrawableRes val pin = R.drawable.h_ic_pin
    @DrawableRes val pencilDotted = R.drawable.ic_a_pencil_dotted
    @DrawableRes val back = R.drawable.ic_a_back
    @DrawableRes val arrowUp = R.drawable.ic_a_arrow_up
    @DrawableRes val stop = R.drawable.ic_a_stop
    @DrawableRes val retry = R.drawable.ic_a_retry
    @DrawableRes val tick = R.drawable.ic_a_tick
}

/** One icon, tinted at draw time, so his own colours never fight the theme. */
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
