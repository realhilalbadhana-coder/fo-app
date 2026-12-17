package com.hilal.fochat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The subjects he actually studies, plus a free topic field for anything else. */
internal val studySubjects = listOf("Physics", "Chemistry", "Maths", "Biology", "Computer Science")

/**
 * The words sent to the model. Nothing here is a score: the model asks the questions,
 * he answers in the same chat, and the model marks what he wrote.
 */
internal fun practicePrompt(subject: String?, topic: String): String {
    val what = topic.trim().ifEmpty { "the whole syllabus" }
    val subjectLine = if (subject.isNullOrBlank()) "" else " for Class 11 $subject"
    return "Set me practice questions$subjectLine on $what. Give 5 questions, numbered, " +
        "one at a time is not needed. Do not give the answers yet."
}

internal fun markingPrompt(): String =
    "Here are my answers. Mark each one, tell me what is wrong in my own words, and give the correct answer at the end."

@Composable
internal fun StudyWorkspace(
    onExit: () -> Unit = {},
    onBegin: (String) -> Unit = {},
) {
    var subject by remember { mutableStateOf<String?>(studySubjects.first()) }
    var topic by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.back, "Back", onClick = onExit)
            Text("Students", color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Practice", color = Light.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            studySubjects.take(3).forEach { name -> SubjectChip(name, subject == name) { subject = name } }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            studySubjects.drop(3).forEach { name -> SubjectChip(name, subject == name) { subject = name } }
        }
        Spacer(Modifier.height(18.dp))
        Text("Topic", color = Light.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Light.tile)
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            if (topic.isEmpty()) {
                Text("For example: laws of motion, or cell division", color = Light.textSecondary, fontSize = 15.sp)
            }
            BasicTextField(
                value = topic,
                onValueChange = { topic = it },
                textStyle = TextStyle(color = Light.ink, fontSize = 15.sp),
                cursorBrush = SolidColor(Light.accent),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(Light.accent)
                .pressable { onBegin(practicePrompt(subject, topic)) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AIcon(AIcons.cap, tint = Light.white, size = 20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Start practice", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Questions and marking come from the same AI as the chat, so this is a study aid, not an exam board. " +
                "Your answers stay in the chat and are saved in your history, where a notebook can hold them.",
            color = Light.textSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SubjectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(CircleShape)
            .background(if (selected) Light.accent else Light.tile)
            .pressable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Light.white else Light.ink, fontSize = 13.sp)
    }
}
