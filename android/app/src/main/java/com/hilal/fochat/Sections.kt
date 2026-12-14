package com.hilal.fochat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The drawer's sections. None of them has data behind it yet, so each one says so
 * plainly in the light language instead of showing an invented list.
 */
@Composable
fun SectionScreen(title: String, emptyTitle: String, emptyLine: String, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        LightPageBackground()
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButtonTint(AIcons.back, "Back", Light.ink, 24, onClick = onBack)
                Spacer(Modifier.width(6.dp))
                Text(title, color = Light.ink, fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = emptyTitle,
                    color = Light.heading,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = emptyLine,
                    color = Light.textSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(60.dp))
        }
    }
}

@Composable
fun LibraryScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Library",
        emptyTitle = "Nothing in your library yet",
        emptyLine = "Files and pages you keep will show up here.",
        onBack = onBack,
    )
}

@Composable
fun ImagesScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Images",
        emptyTitle = "No images yet",
        emptyLine = "Images you make or send will show up here.",
        onBack = onBack,
    )
}

@Composable
fun ScheduledScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Scheduled",
        emptyTitle = "Nothing scheduled",
        emptyLine = "Tasks you set for later will show up here.",
        onBack = onBack,
    )
}

@Composable
fun StudentsScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Students",
        emptyTitle = "No students added",
        emptyLine = "This is for sharing a notebook with someone. Nothing is set up yet.",
        onBack = onBack,
    )
}

@Composable
fun NotebooksScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Notebooks",
        emptyTitle = "No notebooks yet",
        emptyLine = "A notebook keeps one topic's chats together. None exist yet.",
        onBack = onBack,
    )
}

@Composable
fun MoreScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "More",
        emptyTitle = "Nothing else yet",
        emptyLine = "This is where the extra tools will live.",
        onBack = onBack,
    )
}

@Composable
fun SearchScreen(onBack: () -> Unit) {
    SectionScreen(
        title = "Search",
        emptyTitle = "Search is not built yet",
        emptyLine = "It will search your chats once there are chats to search.",
        onBack = onBack,
    )
}

/** One place that maps a drawer row to its screen. */
@Composable
fun SectionRouter(section: String, onBack: () -> Unit) {
    when (section) {
        "library" -> LibraryScreen(onBack)
        "images" -> ImagesScreen(onBack)
        "scheduled" -> ScheduledScreen(onBack)
        "students" -> StudentsScreen(onBack)
        "notebooks" -> NotebooksScreen(onBack)
        "more" -> MoreScreen(onBack)
        "search" -> SearchScreen(onBack)
        else -> Box(Modifier.fillMaxSize())
    }
}
