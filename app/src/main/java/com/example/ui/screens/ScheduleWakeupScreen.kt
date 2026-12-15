package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyTask
import com.example.data.model.LifeCategory
import com.example.data.model.ReportSectionKind
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private fun shiftHhMm(raw: String, deltaMinutes: Int): String {
    val parts = raw.split(":")
    val hh = parts.getOrNull(0)?.toIntOrNull() ?: 9
    val mm = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val total = ((hh * 60 + mm + deltaMinutes) % (24 * 60) + (24 * 60)) % (24 * 60)
    return "%02d:%02d".format(total / 60, total % 60)
}

private fun calculateSleepHours(bedtime: String, wakeup: String): Double {
    val b = bedtime.split(":")
    val w = wakeup.split(":")
    val bm = (b.getOrNull(0)?.toIntOrNull() ?: 22) * 60 + (b.getOrNull(1)?.toIntOrNull() ?: 0)
    val wm = (w.getOrNull(0)?.toIntOrNull() ?: 5) * 60 + (w.getOrNull(1)?.toIntOrNull() ?: 0)
    val diff = if (wm >= bm) wm - bm else (24 * 60 - bm) + wm
    return diff / 60.0
}

private val ALARM_SOUNDS = listOf(
    "champagne_chime" to "Champagne Chime",
    "morning_harp" to "Morning Harp",
    "soft_piano" to "Soft Piano",
    "sunrise_bell" to "Sunrise Bell"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val today = HerEraRepository.todayDateStr()
    var selectedDate by remember { mutableStateOf(today) }
    var showCreate by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("09:00") }
    var duration by remember { mutableStateOf("45") }
    var category by remember { mutableStateOf(LifeCategory.CAREER_LEARNING.label) }
    var priority by remember { mutableStateOf("important") }

    var activeTimerTaskId by remember { mutableStateOf<String?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var proofDraftTaskId by remember { mutableStateOf<String?>(null) }
    var proofText by remember { mutableStateOf("") }

    LaunchedEffect(activeTimerTaskId) {
        if (activeTimerTaskId != null) {
            while (true) {
                delay(1_000L)
                elapsedSeconds += 1
            }
        }
    }

    val dayTasks = remember(snapshot.tasks, selectedDate) {
        snapshot.tasks.filter { it.date == selectedDate }
    }
    val completed = dayTasks.count { it.status == "completed" }
    val postponed = dayTasks.count { it.status == "postponed" }
    val missed = dayTasks.count { it.status == "missed" }
    val pct = if (dayTasks.isNotEmpty()) (completed * 100) / dayTasks.size else 0

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "HOURLY EXECUTION & 5-LEVEL VERIFICATION",
            title = "Daily Planner",
            trailing = {
                Button(
                    onClick = { showCreate = !showCreate },
                    modifier = Modifier.testTag("schedule_add_toggle_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCreate) "Close" else "Add Block")
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val dateButtons = listOf(
                LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) to "Yesterday",
                today to "Today",
                LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) to "Tomorrow"
            )
            dateButtons.forEach { (d, label) ->
                FilterChip(
                    selected = selectedDate == d,
                    onClick = { selectedDate = d },
                    label = { Text(label) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = { viewModel.requestAiDayPlan(snapshot) },
                enabled = !extras.aiBusy,
                modifier = Modifier.testTag("schedule_ai_plan_button")
            ) {
                if (extras.aiBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Plan Day")
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Planned", "${dayTasks.size}", modifier = Modifier.weight(1f))
            KpiTile("Verified", "$completed", modifier = Modifier.weight(1f))
            KpiTile("Rate", "$pct%", modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Postponed", "$postponed", modifier = Modifier.weight(1f))
            KpiTile("Missed", "$missed", modifier = Modifier.weight(1f))
        }

        if (extras.dayPlan != null) {
            val plan = extras.dayPlan
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Text("AI Proposed Day Schedule", style = MaterialTheme.typography.headlineMedium)
                Text(plan.morningGreeting, style = MaterialTheme.typography.bodyMedium)
                if (plan.sleepAdvisory.isNotBlank()) {
                    Text(plan.sleepAdvisory, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                plan.scheduleBlocks.forEach { block ->
                    Text("• ${block.startTime} (${block.durationMinutes}m): ${block.title}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.approveDayPlan(plan, selectedDate) },
                        modifier = Modifier.testTag("schedule_approve_ai_plan_button")
                    ) { Text("Approve & Add") }
                    TextButton(onClick = { viewModel.dismissDayPlan() }) { Text("Dismiss") }
                }
            }
        }

        if (showCreate) {
            EditorialCard {
                Text("Schedule a Time Block", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task / Focus Block Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Duration (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("critical", "important", "normal", "optional").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LifeCategory.entries.take(6).forEach { c ->
                        FilterChip(selected = category == c.label, onClick = { category = c.label }, label = { Text(c.label) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createTask(
                                DailyTask(
                                    title = title.trim(),
                                    date = selectedDate,
                                    startTime = startTime.trim(),
                                    durationMinutes = duration.toIntOrNull()?.coerceIn(5, 720) ?: 45,
                                    category = category,
                                    priority = priority
                                )
                            )
                            title = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("task_save_button")
                ) { Text("Save Time Block") }
            }
        }

        if (dayTasks.isEmpty()) {
            EditorialCard {
                Text(
                    "No blocks scheduled for $selectedDate. Add a focused time block or tap AI Plan Day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            dayTasks.forEach { task ->
                val timerRunning = activeTimerTaskId == task.id
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(text = "${task.startTime} · ${task.durationMinutes}m · ${task.status.uppercase()}")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(task.title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "${task.category} · Priority: ${task.priority} · Verified: ${task.verificationType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete block")
                        }
                    }

                    if (task.proofNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Proof: ${task.proofNote}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (task.aiEvaluation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "AI Review: ${task.aiEvaluation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.missedReason.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Note: ${task.missedReason}", style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateTask(
                                    task.id,
                                    mapOf("status" to "completed", "verificationType" to "manual")
                                )
                            }
                        ) { Text("Done") }

                        OutlinedButton(
                            onClick = {
                                if (timerRunning) {
                                    val mins = (elapsedSeconds / 60).coerceAtLeast(1)
                                    activeTimerTaskId = null
                                    elapsedSeconds = 0
                                    viewModel.updateTask(
                                        task.id,
                                        mapOf(
                                            "status" to "completed",
                                            "verificationType" to "timer",
                                            "actualMinutes" to mins
                                        )
                                    )
                                } else {
                                    activeTimerTaskId = task.id
                                    elapsedSeconds = 0
                                }
                            }
                        ) {
                            Icon(
                                if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (timerRunning) "Finish (${elapsedSeconds}s)" else "Timer")
                        }

                        OutlinedButton(
                            onClick = {
                                proofDraftTaskId = if (proofDraftTaskId == task.id) null else task.id
                                proofText = task.proofNote
                            }
                        ) { Text("Proof / AI") }

                        OutlinedButton(
                            onClick = {
                                val shifted = shiftHhMm(task.startTime, 30)
                                viewModel.updateTask(task.id, mapOf("startTime" to shifted))
                            }
                        ) { Text("+30m") }

                        OutlinedButton(
                            onClick = {
                                val shifted = shiftHhMm(task.startTime, 120)
                                viewModel.postponeTask(task.id, shifted, "Rescheduled +2h")
                            }
                        ) { Text("Postpone +2h") }

                        TextButton(
                            onClick = {
                                viewModel.updateTask(
                                    task.id,
                                    mapOf("status" to "missed", "missedReason" to "Paused cleanly for recovery")
                                )
                            }
                        ) { Text("Miss") }
                    }

                    if (proofDraftTaskId == task.id) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = proofText,
                            onValueChange = { proofText = it },
                            label = { Text("What did you build, learn, or ship?") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (proofText.isNotBlank()) {
                                        viewModel.updateTask(
                                            task.id,
                                            mapOf(
                                                "status" to "completed",
                                                "verificationType" to "evidence",
                                                "proofNote" to proofText.trim()
                                            )
                                        )
                                        proofDraftTaskId = null
                                    }
                                }
                            ) { Text("Save Proof") }
                            OutlinedButton(
                                onClick = {
                                    if (proofText.isNotBlank()) {
                                        viewModel.evaluateTaskSubmission(task, proofText.trim())
                                        proofDraftTaskId = null
                                    }
                                },
                                enabled = !extras.aiBusy
                            ) { Text("AI Check") }
                        }
                    }
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.SCHEDULE,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakeupScreen(
    snapshot: HerEraDataSnapshot,
    viewModel: HerEraViewModel
) {
    val prefs = snapshot.preferences
    var wakeUpTime by remember(prefs.wakeUpTime) { mutableStateOf(prefs.wakeUpTime) }
    var bedtime by remember(prefs.bedtimeTarget) { mutableStateOf(prefs.bedtimeTarget) }
    var alarmSound by remember(prefs.alarmSound) { mutableStateOf(prefs.alarmSound) }
    var checkedItems by remember { mutableStateOf(setOf<Int>()) }
    var awakeStarted by remember { mutableStateOf(false) }
    var snoozeNotice by remember { mutableStateOf(false) }
    var newChecklistItem by remember { mutableStateOf("") }

    val sleepHours = calculateSleepHours(bedtime, wakeUpTime)
    val sleepSafe = sleepHours >= 6.5

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "SLEEP-SAFE MORNING SANCTUARY",
            title = "5 AM Wake-Up Routine"
        )

        if (!sleepSafe) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sleep Protection Alert: ${"%.1f".format(sleepHours)}h planned. Aim for at least 6.5–8h before an early 5:00 AM rise.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        EditorialCard {
            Text("Target Rhythm (${"%.1f".format(sleepHours)}h sleep window)", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = wakeUpTime,
                    onValueChange = { wakeUpTime = it },
                    label = { Text("Wake-Up (HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bedtime,
                    onValueChange = { bedtime = it },
                    label = { Text("Bedtime (HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Gentle Alarm Chime", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ALARM_SOUNDS.forEach { (id, label) ->
                    FilterChip(
                        selected = alarmSound == id,
                        onClick = { alarmSound = id },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { playGentleChimePreview(alarmSound) }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview Chime")
                }
                Button(
                    onClick = {
                        viewModel.updatePreferences(
                            prefs.copy(
                                wakeUpTime = wakeUpTime.trim(),
                                bedtimeTarget = bedtime.trim(),
                                alarmSound = alarmSound,
                                sleepHoursTarget = sleepHours.coerceIn(4.0, 12.0)
                            ),
                            "Wake-up rhythm saved."
                        )
                    },
                    modifier = Modifier.testTag("wakeup_save_button")
                ) { Text("Save Targets") }
            }
        }

        EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
            Text("Morning Launch Banner", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    awakeStarted -> "You are awake at ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))}. Move serenely through your morning ritual."
                    snoozeNotice -> "5-minute compassionate pause active. Drink warm water as soon as the chime rings."
                    else -> "Ready for a calm start at ${prefs.wakeUpTime}?"
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        awakeStarted = true
                        snoozeNotice = false
                    }
                ) { Text("I'm Awake — Start Morning") }
                OutlinedButton(
                    onClick = {
                        snoozeNotice = true
                        awakeStarted = false
                    }
                ) { Text("Snooze 5 min") }
            }
        }

        EditorialCard {
            Text("Morning Checklist", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            prefs.morningChecklist.forEachIndexed { idx, step ->
                val done = idx in checkedItems
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            checkedItems = if (done) checkedItems - idx else checkedItems + idx
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = "Toggle morning step",
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newChecklistItem,
                    onValueChange = { newChecklistItem = it },
                    label = { Text("Add ritual step") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = newChecklistItem.trim()
                        if (clean.isNotBlank()) {
                            viewModel.updatePreferences(
                                prefs.copy(morningChecklist = prefs.morningChecklist + clean),
                                "Morning step added."
                            )
                            newChecklistItem = ""
                        }
                    }
                ) { Text("Add") }
            }
        }
    }
}
