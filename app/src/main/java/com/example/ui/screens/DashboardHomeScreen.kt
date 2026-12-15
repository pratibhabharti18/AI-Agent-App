package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveRoute
import com.example.data.model.LifeCategory
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val WIDGET_OPTIONS = listOf(
    "schedule" to "Daily Schedule",
    "top_priorities" to "Top 3 Priorities",
    "habits" to "Today's Habits",
    "streak" to "Streak & Consistency",
    "yearly_goals" to "Yearly Goal Progress",
    "vision_shortcut" to "Vision Board",
    "ai_shortcut" to "AI Accountability",
    "night_review" to "Night Review"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardHomeScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel,
    onNavigate: (ActiveRoute) -> Unit
) {
    val today = HerEraRepository.todayDateStr()
    val prefs = snapshot.preferences
    val todayTasks = remember(snapshot.tasks, today) { snapshot.tasks.filter { it.date == today } }
    val doneTasks = todayTasks.count { it.status == "completed" }
    val productivityPct = if (todayTasks.isNotEmpty()) ((doneTasks * 100) / todayTasks.size) else 0

    val habitsDoneToday = snapshot.habits.count { today in it.completedDates }
    val habitPct = if (snapshot.habits.isNotEmpty()) ((habitsDoneToday * 100) / snapshot.habits.size) else 0
    val bestStreak = snapshot.habits.maxOfOrNull { it.longestStreak } ?: 0
    val currentTopStreak = snapshot.habits.maxOfOrNull { it.currentStreak } ?: 0

    val last7Days = remember {
        (0..6).map { LocalDate.now().minusDays(it.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE) }.toSet()
    }
    val weeklyTasks = snapshot.tasks.filter { it.date in last7Days }
    val weeklyDone = weeklyTasks.count { it.status == "completed" }
    val weeklyPct = if (weeklyTasks.isNotEmpty()) ((weeklyDone * 100) / weeklyTasks.size) else 0

    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    var editingIntention by remember { mutableStateOf(false) }
    var intentionDraft by remember(prefs.morningIntention) { mutableStateOf(prefs.morningIntention) }
    var showWidgetCustomizer by remember { mutableStateOf(false) }
    val enabledWidgets = prefs.dashboardWidgets.toSet()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Editorial Greeting Hero
        EditorialCard(containerColor = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(text = "WAKE-UP TARGET ${prefs.wakeUpTime}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$greeting, ${prefs.preferredName}",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showWidgetCustomizer = !showWidgetCustomizer },
                    modifier = Modifier.testTag("home_customize_widgets_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Customize dashboard widgets",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (editingIntention) {
                OutlinedTextField(
                    value = intentionDraft,
                    onValueChange = { intentionDraft = it },
                    label = { Text("Morning Intention") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.updatePreferences(
                                prefs.copy(morningIntention = intentionDraft.trim()),
                                "Morning intention updated."
                            )
                            editingIntention = false
                        },
                        modifier = Modifier.testTag("save_intention_button")
                    ) { Text("Save") }
                    TextButton(onClick = { editingIntention = false }) { Text("Cancel") }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "\"${prefs.morningIntention}\"",
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { editingIntention = true }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit morning intention",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.generateDailyNote(focus = prefs.morningIntention) },
                    enabled = !extras.aiBusy,
                    modifier = Modifier.testTag("home_daily_note_button")
                ) {
                    if (extras.aiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Fresh Daily Note")
                }
                Button(
                    onClick = { onNavigate(ActiveRoute.SCHEDULE) },
                    modifier = Modifier.testTag("home_open_planner_button")
                ) {
                    Text("Daily Planner")
                }
            }

            if (extras.dailyNote != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = extras.dailyNote.affirmation,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Ritual: ${extras.dailyNote.ritualIdea}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Prompt: ${extras.dailyNote.journalingPrompt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showWidgetCustomizer) {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Customize Dashboard Widgets", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { showWidgetCustomizer = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close widget customizer")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WIDGET_OPTIONS.forEach { (id, label) ->
                        val selected = id in enabledWidgets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) {
                                    (prefs.dashboardWidgets - id).ifEmpty { listOf("schedule") }
                                } else {
                                    prefs.dashboardWidgets + id
                                }
                                viewModel.updatePreferences(prefs.copy(dashboardWidgets = next))
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // KPI Row (4 cards in 2x2 grid)
        if ("streak" in enabledWidgets || enabledWidgets.isEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    label = "Daily Focus",
                    value = "$productivityPct%",
                    subtitle = "$doneTasks/${todayTasks.size} blocks",
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "Today's Habits",
                    value = "$habitPct%",
                    subtitle = "$habitsDoneToday/${snapshot.habits.size} done",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    label = "Top Streak",
                    value = "${currentTopStreak}d",
                    subtitle = "Best ${bestStreak}d",
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "7-Day Consistency",
                    value = "$weeklyPct%",
                    subtitle = "$weeklyDone/${weeklyTasks.size} verified",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top 3 Priorities & Today's Schedule
        if ("top_priorities" in enabledWidgets || "schedule" in enabledWidgets) {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today's Top Priorities & Blocks", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNavigate(ActiveRoute.SCHEDULE) }) {
                        Text("Open All")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (todayTasks.isEmpty()) {
                    Text(
                        text = "No time blocks scheduled for today yet. Open Daily Planner or ask HER ERA AI to plan your day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    todayTasks.take(4).forEach { task ->
                        val isDone = task.status == "completed"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.updateTask(
                                        task.id,
                                        mapOf(
                                            "status" to if (isDone) "pending" else "completed",
                                            "verificationType" to if (isDone) "none" else "manual"
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isDone) "Mark pending" else "Mark completed",
                                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${task.startTime} · ${task.durationMinutes}m · ${task.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(text = task.status.uppercase())
                        }
                    }
                }
            }
        }

        // Today's Habits Quick Check-in
        if ("habits" in enabledWidgets) {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today's Habits", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNavigate(ActiveRoute.HABITS) }) {
                        Text("Manage")
                    }
                }
                if (snapshot.habits.isEmpty()) {
                    Text(
                        text = "Add your morning or wellness rituals in My Habits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    snapshot.habits.take(5).forEach { habit ->
                        val done = today in habit.completedDates
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleHabitToday(habit) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "Toggle habit",
                                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${habit.reminderTime} · ${habit.targetDurationMinutes}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(text = "${habit.currentStreak}d streak")
                        }
                    }
                }
            }
        }

        // Yearly Goal Progress
        if ("yearly_goals" in enabledWidgets && snapshot.goals.isNotEmpty()) {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Yearly Goal Momentum", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNavigate(ActiveRoute.GOALS) }) {
                        Text("All Goals")
                    }
                }
                snapshot.goals.take(3).forEach { goal ->
                    val pct = if (goal.targetValue > 0.0) {
                        (goal.currentValue / goal.targetValue).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                }
            }
        }

        // Vision Board Shortcut
        if ("vision_shortcut" in enabledWidgets) {
            val leadVision = snapshot.visions.firstOrNull()
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vision Board Spotlight", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onNavigate(ActiveRoute.VISION) }) { Text("Open Board") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                VisionArtwork(
                    imageUrl = leadVision?.imageUrl ?: "preset:vision_dream_home",
                    contentDescription = leadVision?.title ?: "Vision board preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = leadVision?.title ?: "Pin your dream career, home, and lifestyle milestones",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!leadVision?.affirmation.isNullOrBlank()) {
                    Text(
                        text = "\"${leadVision.affirmation}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // AI Shortcut & Night Review Quick Cards
        if ("ai_shortcut" in enabledWidgets || "night_review" in enabledWidgets) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if ("ai_shortcut" in enabledWidgets) {
                    EditorialCard(modifier = Modifier.weight(1f).clickable { onNavigate(ActiveRoute.AGENT) }) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("AI Partner", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Honest daily check-in & smart scheduling.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if ("night_review" in enabledWidgets) {
                    EditorialCard(modifier = Modifier.weight(1f).clickable { onNavigate(ActiveRoute.JOURNAL) }) {
                        Icon(Icons.Filled.Book, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Night Review", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Evening score, gratitude & romanticise reset.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Eight Life Pillars Summary
        EditorialCard {
            Text("Eight Life Pillars", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LifeCategory.entries.forEach { cat ->
                    val count = snapshot.goals.count { it.category == cat.id }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "${cat.label} ($count)",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Life Modules Directory
        EditorialCard {
            Text("All Sanctuary Modules", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))
            val modules: List<Triple<ActiveRoute, String, ImageVector>> = listOf(
                Triple(ActiveRoute.SCHEDULE, "Hourly Time Blocks & 5-Level Verification", Icons.Filled.Schedule),
                Triple(ActiveRoute.WAKEUP, "Sleep-Safe 5 AM Routine & Chimes", Icons.Filled.Alarm),
                Triple(ActiveRoute.CAREER, "AI Engineering Lab & Job Pipeline", Icons.Filled.WorkOutline),
                Triple(ActiveRoute.FINANCE, "Income, Expenses, SIP & Savings Rate", Icons.Filled.Wallet),
                Triple(ActiveRoute.BUSINESS, "Side Ventures & Revenue Tracking", Icons.Filled.Storefront),
                Triple(ActiveRoute.FITNESS, "Workouts, Steps, Hydration & Sleep", Icons.Filled.FitnessCenter),
                Triple(ActiveRoute.PERIOD, "Private Period & Cycle Sanctuary (Isolated)", Icons.Filled.Lock),
                Triple(ActiveRoute.JOURNAL, "Night Review & Romanticise My Day", Icons.Filled.Book),
                Triple(ActiveRoute.ANALYTICS, "Weekly Metrics & AI Progress Report", Icons.Filled.BarChart),
                Triple(ActiveRoute.CALENDAR, "Device Calendar Sync (Permissioned)", Icons.Filled.CalendarMonth),
                Triple(ActiveRoute.SETTINGS, "Theme, Quiet Hours, Starter Pack & Account", Icons.Filled.Settings)
            )
            modules.forEach { (route, desc, icon) ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onNavigate(route) }
                        .testTag("module_link_${route.name.lowercase()}"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(route.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open ${route.label}",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
