package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Habit
import com.example.data.model.ReportSectionKind
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val WEEKDAYS = listOf(
    0 to "Sun",
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat"
)

private val QUICK_PROMPTS = listOf(
    "Plan my afternoon around my AI study block & Pilates",
    "Give me an honest review of my week so far",
    "I'm feeling tired today — gently recalibrate my priorities",
    "Help me design a serene 5 AM morning ritual"
)

private fun dayOfWeekIndex(day: LocalDate): Int = when (day.dayOfWeek) {
    DayOfWeek.SUNDAY -> 0
    DayOfWeek.MONDAY -> 1
    DayOfWeek.TUESDAY -> 2
    DayOfWeek.WEDNESDAY -> 3
    DayOfWeek.THURSDAY -> 4
    DayOfWeek.FRIDAY -> 5
    DayOfWeek.SATURDAY -> 6
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val todayDate = remember { LocalDate.now() }
    val yesterdayDate = remember(todayDate) { todayDate.minusDays(1) }
    val todayStr = remember(todayDate) { todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val yesterdayStr = remember(yesterdayDate) { yesterdayDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }

    var selectedEditDate by remember { mutableStateOf(todayDate) }
    var calendarMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    val selectedDateStr = selectedEditDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Wellness") }
    var reminderTime by remember { mutableStateOf("06:30") }
    var durationMin by remember { mutableStateOf("20") }
    var restDays by remember { mutableStateOf(setOf(0)) }

    val last35Days = remember(todayDate) {
        (34 downTo 0).map { offset -> todayDate.minusDays(offset.toLong()) }
    }

    val monthCells = remember(calendarMonth) {
        val firstDay = calendarMonth.atDay(1)
        val leadingBlanks = (firstDay.dayOfWeek.value - 1) // Mon=0 .. Sun=6
        val daysInMonth = calendarMonth.lengthOfMonth()
        val cells = MutableList<LocalDate?>(leadingBlanks) { null }
        for (d in 1..daysInMonth) {
            cells.add(calendarMonth.atDay(d))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "EDITABLE HABIT CALENDAR & STREAKS",
            title = "My Habits",
            trailing = {
                Button(
                    onClick = { showCreate = !showCreate },
                    modifier = Modifier.testTag("habits_add_toggle_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCreate) "Close" else "New Habit")
                }
            }
        )

        // Editable Monthly Habit Calendar (Today, Yesterday / Kal, and any past date)
        EditorialCard(containerColor = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Any Day in Calendar", style = MaterialTheme.typography.headlineMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { calendarMonth = calendarMonth.minusMonths(1) },
                        modifier = Modifier.testTag("habits_calendar_prev_month")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = calendarMonth.atDay(1).format(DateTimeFormatter.ofPattern("MMM yyyy")),
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(
                        onClick = {
                            val next = calendarMonth.plusMonths(1)
                            if (!next.isAfter(YearMonth.from(todayDate))) calendarMonth = next
                        },
                        enabled = calendarMonth.isBefore(YearMonth.from(todayDate)),
                        modifier = Modifier.testTag("habits_calendar_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedDateStr == todayStr,
                    onClick = {
                        selectedEditDate = todayDate
                        calendarMonth = YearMonth.from(todayDate)
                    },
                    label = { Text("Today") },
                    modifier = Modifier.testTag("habits_select_today_chip")
                )
                FilterChip(
                    selected = selectedDateStr == yesterdayStr,
                    onClick = {
                        selectedEditDate = yesterdayDate
                        calendarMonth = YearMonth.from(yesterdayDate)
                    },
                    label = { Text("Yesterday ($yesterdayStr)") },
                    modifier = Modifier.testTag("habits_select_yesterday_chip")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Weekday headers Mon..Sun
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                    Text(
                        text = d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthCells.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(modifier = Modifier.weight(1f).height(44.dp))
                            } else {
                                val dStr = day.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                val isFuture = day.isAfter(todayDate)
                                val isSelected = dStr == selectedDateStr
                                val doneCount = snapshot.habits.count { dStr in it.completedDates }
                                val totalCount = snapshot.habits.size
                                val bg = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isFuture -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    totalCount > 0 && doneCount == totalCount -> MaterialTheme.colorScheme.primaryContainer
                                    doneCount > 0 -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                }
                                val fg = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable(enabled = !isFuture) { selectedEditDate = day }
                                        .testTag("habits_cal_day_$dStr"),
                                    shape = MaterialTheme.shapes.small,
                                    color = bg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${day.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = fg
                                        )
                                        if (!isFuture && totalCount > 0) {
                                            Text(
                                                text = "$doneCount/$totalCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = fg.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            val dateLabel = when (selectedDateStr) {
                todayStr -> "Today ($selectedDateStr)"
                yesterdayStr -> "Yesterday ($selectedDateStr)"
                else -> selectedEditDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
            }
            Text(
                text = "Check-ins for $dateLabel (tap to edit)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (snapshot.habits.isEmpty()) {
                Text(
                    "Create a habit first to log daily or past check-ins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                snapshot.habits.forEach { habit ->
                    val doneOnSelected = selectedDateStr in habit.completedDates
                    val isRestOnSelected = dayOfWeekIndex(selectedEditDate) in habit.restDays
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { viewModel.toggleHabitDate(habit, selectedDateStr) }
                            .testTag("habit_edit_selected_${habit.id}"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (doneOnSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (doneOnSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "Toggle habit for $selectedDateStr",
                                tint = if (doneOnSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                                if (isRestOnSelected && !doneOnSelected) {
                                    Text(
                                        "Scheduled Rest Day (or tap to log completion)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            StatusPill(text = if (doneOnSelected) "Done" else if (isRestOnSelected) "Rest" else "Tap to Log")
                        }
                    }
                }
            }
        }

        if (showCreate) {
            EditorialCard {
                Text("Build a Sustainable Habit", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("habit_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("Time (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationMin,
                        onValueChange = { durationMin = it },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Protected Rest Days (will not break your streak)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEKDAYS.forEach { (wd, name) ->
                        val selected = wd in restDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                restDays = if (selected) restDays - wd else restDays + wd
                            },
                            label = { Text(name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val cleanRest = restDays.sorted()
                            viewModel.createHabit(
                                Habit(
                                    title = title.trim(),
                                    category = category.trim().ifBlank { "Wellness" },
                                    targetDaysPerWeek = (7 - cleanRest.size).coerceIn(1, 7),
                                    reminderTime = reminderTime.trim(),
                                    targetDurationMinutes = durationMin.toIntOrNull()?.coerceIn(1, 360) ?: 20,
                                    startDate = todayStr,
                                    restDays = cleanRest
                                )
                            )
                            title = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("habit_save_button")
                ) { Text("Create Habit") }
            }
        }

        if (snapshot.habits.isEmpty()) {
            EditorialCard {
                Text(
                    "No habits added yet. Create daily rituals with compassionate rest days that never break your streak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            snapshot.habits.forEach { habit ->
                val doneToday = todayStr in habit.completedDates
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(text = habit.category)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(habit.title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "${habit.reminderTime} · ${habit.targetDurationMinutes} min · ${habit.targetDaysPerWeek}d/wk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteHabit(habit.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete habit")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Current: ${habit.currentStreak}d · Best: ${habit.longestStreak}d",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Button(
                            onClick = { viewModel.toggleHabitToday(habit) },
                            modifier = Modifier.testTag("habit_toggle_${habit.id}")
                        ) {
                            if (doneToday) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Done Today")
                            } else {
                                Text("Check In")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "35-Day Editable Grid — tap any day to toggle (✓ Done · R Rest · × Missed)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        last35Days.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                week.forEach { day ->
                                    val dateStr = day.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    val wd = dayOfWeekIndex(day)
                                    val isBeforeStart = habit.startDate.isNotBlank() && dateStr < habit.startDate
                                    val isDone = dateStr in habit.completedDates
                                    val isRest = wd in habit.restDays
                                    val symbol = when {
                                        isDone -> "✓"
                                        isBeforeStart -> "·"
                                        isRest -> "R"
                                        else -> "×"
                                    }
                                    val bg = when {
                                        isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        isRest && !isBeforeStart -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { viewModel.toggleHabitDate(habit, dateStr) }
                                            .testTag("habit_grid_${habit.id}_$dateStr"),
                                        shape = MaterialTheme.shapes.small,
                                        color = bg,
                                        border = BorderStroke(
                                            width = if (dateStr == selectedDateStr) 1.5.dp else 1.dp,
                                            color = if (dateStr == selectedDateStr) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${day.dayOfMonth}$symbol",
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.HABITS,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var speakReplies by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        instance
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                input = spoken
            }
        }
    }

    val lastAssistantMsg = snapshot.aiMessages.lastOrNull { it.role == "assistant" }?.content
    DisposableEffect(lastAssistantMsg, speakReplies, ttsReady) {
        if (speakReplies && ttsReady && !lastAssistantMsg.isNullOrBlank()) {
            tts.speak(lastAssistantMsg, TextToSpeech.QUEUE_FLUSH, null, "her_era_ai_reply")
        }
        onDispose { }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "HONEST ACCOUNTABILITY PARTNER",
            title = "HER ERA AI Agent",
            trailing = {
                IconButton(
                    onClick = {
                        speakReplies = !speakReplies
                        if (!speakReplies) tts.stop()
                    },
                    modifier = Modifier.testTag("ai_toggle_tts_button")
                ) {
                    Icon(
                        imageVector = if (speakReplies) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (speakReplies) "Mute voice replies" else "Read replies aloud"
                    )
                }
            }
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QUICK_PROMPTS.forEach { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { viewModel.sendAgentMessage(prompt, snapshot) },
                    label = { Text(prompt) }
                )
            }
        }

        if (extras.pendingProposalTasks.isNotEmpty()) {
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Text("Approval Required — Proposed Schedule", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                extras.pendingProposalTasks.forEach { t ->
                    Text(
                        text = "• ${t.startTime} (${t.durationMinutes}m): ${t.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.approveAgentProposal() },
                        modifier = Modifier.testTag("ai_approve_proposal_button")
                    ) { Text("Approve & Schedule") }
                    OutlinedButton(
                        onClick = { viewModel.declineAgentProposal() },
                        modifier = Modifier.testTag("ai_decline_proposal_button")
                    ) { Text("Decline") }
                }
            }
        }

        EditorialCard {
            if (snapshot.aiMessages.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Ask me to schedule focus blocks, audit your progress honestly, or romanticise a busy week.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.aiMessages.takeLast(16).forEach { msg ->
                        val isUser = msg.role == "user"
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (isUser) "You" else "HER ERA AI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                                if (msg.actionStatus in listOf("approved", "declined")) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(text = "Proposal ${msg.actionStatus}")
                                }
                            }
                        }
                    }
                }
            }

            if (extras.aiBusy) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reflecting on your sanctuary context...", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to HER ERA AI")
                        }
                        runCatching { voiceLauncher.launch(intent) }
                    },
                    modifier = Modifier.testTag("ai_voice_input_button")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Voice input")
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask for coaching, scheduling, or review...") },
                    modifier = Modifier.weight(1f).testTag("ai_chat_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val text = input.trim()
                        if (text.isNotBlank()) {
                            input = ""
                            viewModel.sendAgentMessage(text, snapshot)
                        }
                    },
                    enabled = !extras.aiBusy && input.isNotBlank(),
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                }
            }
        }
    }
}
