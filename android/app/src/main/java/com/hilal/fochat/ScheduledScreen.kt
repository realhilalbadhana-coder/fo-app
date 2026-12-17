package com.hilal.fochat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val runTimeFormat = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")

/** What the list shows for a run: its real state from the server, never an assumption. */
internal fun scheduledStateLabel(state: String): String = when (state) {
    "scheduled" -> "Waiting"
    "running" -> "Running now"
    "done" -> "Done"
    "failed" -> "Did not finish"
    "canceled" -> "Canceled"
    else -> state
}

/** The times offered for a day: every half hour from now on, all day for a later date. */
internal fun halfHourSlots(day: LocalDate, now: ZonedDateTime): List<LocalTime> {
    val start = if (day == now.toLocalDate()) {
        val next = now.toLocalTime().plusMinutes(30)
        LocalTime.of(next.hour, if (next.minute < 30) 30 else 0).let {
            if (it.minute == 0 && next.minute >= 30) it.plusHours(1) else it
        }
    } else {
        LocalTime.of(0, 0)
    }
    val slots = mutableListOf<LocalTime>()
    var slot = start
    while (slots.size < 48) {
        slots.add(slot)
        slot = slot.plusMinutes(30)
        if (slot == LocalTime.MIDNIGHT) break
    }
    return slots
}

@Composable
internal fun ScheduledWorkspace(onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var runs by remember { mutableStateOf<List<ScheduledRun>>(emptyList()) }
    var creating by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }

    BackHandler { if (creating) creating = false else onExit() }
    LaunchedEffect(revision) {
        loading = true
        when (val result = withContext(Dispatchers.IO) { Api.scheduledList(ctx) }) {
            is ApiResult.Ok -> { runs = result.value; warning = null }
            is ApiResult.Failure -> warning = result.message
        }
        loading = false
    }

    Box(Modifier.fillMaxSize()) {
        ScheduledView(
            runs = runs,
            status = when {
                saving -> "Saving…"
                loading -> "Loading…"
                else -> warning
            },
            onBack = onExit,
            onCreate = { creating = true },
            onCancel = { run ->
                if (!saving) {
                    saving = true
                    scope.launch {
                        when (val result = withContext(Dispatchers.IO) { Api.scheduledCancel(ctx, run.id) }) {
                            is ApiResult.Ok -> revision++
                            is ApiResult.Failure -> warning = result.message
                        }
                        saving = false
                    }
                }
            },
        )
        if (creating) {
            Box(Modifier.fillMaxSize().background(Color(0x28614A31)).pressable { creating = false })
            ScheduledComposer(
                busy = saving,
                onCancel = { creating = false },
                onSave = { title, prompt, at ->
                    if (!saving) {
                        saving = true
                        warning = null
                        scope.launch {
                            when (val result = withContext(Dispatchers.IO) {
                                Api.scheduledCreate(ctx, title, prompt, at)
                            }) {
                                is ApiResult.Ok -> { creating = false; revision++ }
                                is ApiResult.Failure -> warning = result.message
                            }
                            saving = false
                        }
                    }
                },
            )
        }
    }
}

@Composable
internal fun ScheduledView(
    runs: List<ScheduledRun> = emptyList(),
    status: String? = null,
    onBack: () -> Unit = {},
    onCreate: () -> Unit = {},
    onCancel: (ScheduledRun) -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(Light.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButtonTint(AIcons.back, "Back", onClick = onBack)
            Text("Scheduled", color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 6.dp))
            IconButtonTint(AIcons.plus, "New scheduled run", onClick = onCreate)
        }
        status?.let { Text(it, color = Light.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp)) }
        LazyColumn(Modifier.weight(1f)) {
            if (runs.isEmpty() && status == null) item {
                Text("Nothing scheduled yet. A run happens on the server at its time, even with the app closed.", color = Light.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 14.dp))
            }
            items(runs, key = { it.id }) { run ->
                Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AIcons.clock.let { AIcon(it, tint = Light.ink, size = 22.dp) }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(run.title, color = Light.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(scheduledStateLabel(run.state) + " · " + run.localTime(), color = Light.textSecondary, fontSize = 13.sp)
                        run.error?.let { Text(it, color = Light.danger, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                    if (run.state == "scheduled") IconButtonTint(AIcons.close, "Cancel this run", size = 18, onClick = { onCancel(run) })
                }
            }
        }
    }
}

/** Title, what to ask, then a day and a half-hour slot. Nothing is sent until Save. */
@Composable
internal fun ScheduledComposer(
    busy: Boolean = false,
    onCancel: () -> Unit = {},
    onSave: (String, String, Instant) -> Unit = { _, _, _ -> },
) {
    val zone = remember { ZoneId.systemDefault() }
    val now = remember { ZonedDateTime.now(zone) }
    val days = remember { (0..6).map { now.toLocalDate().plusDays(it.toLong()) } }
    var day by remember { mutableStateOf(days.first()) }
    var slots by remember(day) { mutableStateOf(halfHourSlots(day, now)) }
    var slot by remember(day) { mutableStateOf(slots.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    val ready = title.isNotBlank() && prompt.isNotBlank() && slot != null && !busy
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Light.card)
                .windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            Text("Schedule a run", color = Light.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            ComposerField(title, { title = it }, "Title")
            Spacer(Modifier.height(10.dp))
            ComposerField(prompt, { prompt = it }, "What should it do?")
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                days.forEach { candidate ->
                    ChoicePill(
                        label = if (candidate == now.toLocalDate()) "Today" else candidate.format(DateTimeFormatter.ofPattern("EEE d")),
                        selected = candidate == day,
                    ) { day = candidate }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                slots.forEach { candidate ->
                    ChoicePill(candidate.format(DateTimeFormatter.ofPattern("h:mm a")), candidate == slot) { slot = candidate }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.pressable(onClick = onCancel).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("Cancel", color = Light.textSecondary, fontSize = 15.sp)
                }
                Spacer(Modifier.width(8.dp))
                val chosen = slot
                Box(
                    Modifier.height(44.dp).clip(CircleShape)
                        .background(if (ready) Light.accent else Light.accent.copy(alpha = 0.4f))
                        .pressable { if (ready && chosen != null) onSave(title.trim(), prompt.trim(), ZonedDateTime.of(day, chosen, zone).toInstant()) }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (busy) "Saving…" else "Schedule", color = Light.white, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ComposerField(value: String, onChange: (String) -> Unit, placeholder: String) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Light.tile).padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) Text(placeholder, color = Light.textSecondary, fontSize = 15.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = TextStyle(color = Light.ink, fontSize = 15.sp),
            cursorBrush = SolidColor(Light.accent),
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ChoicePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(CircleShape)
            .background(if (selected) Light.accent else Light.tile)
            .pressable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Light.white else Light.ink, fontSize = 13.sp)
    }
}
