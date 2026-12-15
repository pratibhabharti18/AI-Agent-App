package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.ReflectionEntry
import com.example.data.model.ReportSectionKind
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalRomanticiseScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val today = HerEraRepository.todayDateStr()
    val existingToday = snapshot.reflections.firstOrNull { it.date == today }

    var topThree by remember(existingToday) { mutableStateOf(existingToday?.topThreeDone ?: false) }
    var routine by remember(existingToday) { mutableStateOf(existingToday?.routineFollowed ?: false) }
    var exercised by remember(existingToday) { mutableStateOf(existingToday?.exercised ?: false) }
    var learned by remember(existingToday) { mutableStateOf(existingToday?.learnedSomething ?: false) }
    var finances by remember(existingToday) { mutableStateOf(existingToday?.financesManaged ?: false) }
    var mood by remember(existingToday) { mutableStateOf(existingToday?.mood ?: "Grounded & Proud") }
    var happyMoment by remember(existingToday) { mutableStateOf(existingToday?.happyMoment ?: "") }
    var tomorrow by remember(existingToday) { mutableStateOf(existingToday?.tomorrowImprovement ?: "") }
    var gratitude by remember(existingToday) { mutableStateOf(existingToday?.gratitudeNote ?: "") }

    val score = listOf(topThree, routine, exercised, learned, finances).count { it } * 20

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "EVENING RESET & SELF-CARE", title = "Night Review & Romanticise")

        EditorialCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Evening Audit ($today)", style = MaterialTheme.typography.headlineMedium)
                StatusPill(text = "Score: $score/100")
            }
            Spacer(modifier = Modifier.height(8.dp))

            val checks = listOf(
                Triple("Completed top 3 priorities", topThree) { v: Boolean -> topThree = v },
                Triple("Followed wake-up & routine", routine) { v: Boolean -> routine = v },
                Triple("Moved my body / walked", exercised) { v: Boolean -> exercised = v },
                Triple("Learned something meaningful", learned) { v: Boolean -> learned = v },
                Triple("Managed finances thoughtfully", finances) { v: Boolean -> finances = v }
            )
            checks.forEach { (label, checked, setter) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { setter(!checked) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = label,
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = mood, onValueChange = { mood = it }, label = { Text("Evening Mood") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = happyMoment, onValueChange = { happyMoment = it }, label = { Text("A Happy Moment Today") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = gratitude, onValueChange = { gratitude = it }, label = { Text("Gratitude Note") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = tomorrow, onValueChange = { tomorrow = it }, label = { Text("One Gentle Improvement for Tomorrow") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.upsertReflection(
                            ReflectionEntry(
                                date = today,
                                topThreeDone = topThree,
                                routineFollowed = routine,
                                exercised = exercised,
                                learnedSomething = learned,
                                financesManaged = finances,
                                mood = mood.trim().ifBlank { "Peaceful" },
                                happyMoment = happyMoment.trim(),
                                tomorrowImprovement = tomorrow.trim(),
                                gratitudeNote = gratitude.trim(),
                                productivityScore = score
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("reflection_save_button")
                ) { Text("Save Reflection") }
                OutlinedButton(
                    onClick = { viewModel.generateRomanticise(mood) },
                    enabled = !extras.aiBusy
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Romanticise")
                }
            }
        }

        if (extras.romanticiseResult != null) {
            val rom = extras.romanticiseResult
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Text("Romanticise My Day", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(rom.affirmation, style = MaterialTheme.typography.titleMedium)
                Text("Ritual: ${rom.ritualIdea}", style = MaterialTheme.typography.bodySmall)
                Text("Style Note: ${rom.outfitAndGroomingNote}", style = MaterialTheme.typography.bodySmall)
                Text("Reading / Creative: ${rom.readingOrCreativeSuggestion}", style = MaterialTheme.typography.bodySmall)
            }
        }

        snapshot.reflections.take(10).forEach { entry ->
            EditorialCard {
                Text("${entry.date} · Score ${entry.productivityScore}/100 · ${entry.mood}", style = MaterialTheme.typography.titleMedium)
                if (entry.happyMoment.isNotBlank()) {
                    Text("Happy Moment: ${entry.happyMoment}", style = MaterialTheme.typography.bodySmall)
                }
                if (entry.gratitudeNote.isNotBlank()) {
                    Text("Gratitude: ${entry.gratitudeNote}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.JOURNAL,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@Composable
fun AnalyticsScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val completed = snapshot.tasks.count { it.status == "completed" }
    val completionPct = if (snapshot.tasks.isNotEmpty()) (completed * 100) / snapshot.tasks.size else 0
    val learningMin = snapshot.tasks.filter {
        it.status == "completed" && it.category.contains("career", ignoreCase = true)
    }.sumOf { if (it.actualMinutes > 0) it.actualMinutes else it.durationMinutes }
    val workouts = snapshot.wellnessLogs.count { it.workoutMinutes > 0 }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "VERIFIED EXECUTION METRICS", title = "Analytics & Weekly Review")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Verified Tasks", "$completed", "${snapshot.tasks.size} total", Modifier.weight(1f))
            KpiTile("Completion", "$completionPct%", "Honest score", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Learning Hours", "%.1fh".format(learningMin / 60.0), "Career blocks", Modifier.weight(1f))
            KpiTile("Workouts", "$workouts", "Logged sessions", Modifier.weight(1f))
        }

        EditorialCard {
            Text("Weekly AI Progress Audit", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Summarises goals, verified focus blocks, habits, and reflections. Strictly private cycle logs remain excluded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { viewModel.generateWeeklyReport(snapshot) },
                enabled = !extras.aiBusy,
                modifier = Modifier.fillMaxWidth().testTag("analytics_generate_report_button")
            ) {
                if (extras.aiBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate AI Weekly Review")
                }
            }

            if (extras.weeklyReport != null) {
                val rep = extras.weeklyReport
                Spacer(modifier = Modifier.height(12.dp))
                Text(rep.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Pattern: ${rep.patternObservation}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Wins:", style = MaterialTheme.typography.labelLarge)
                rep.celebratedWins.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Next Week Priorities:", style = MaterialTheme.typography.labelLarge)
                rep.nextWeekPriorities.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Spacer(modifier = Modifier.height(6.dp))
                Text(rep.compassionateAdvice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.ANALYTICS,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@Composable
fun CalendarScreen(
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val context = LocalContext.current
    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_CALENDAR] == true &&
            result[Manifest.permission.WRITE_CALENDAR] == true
        hasPermissions = granted
        if (granted) {
            viewModel.loadCalendarEvents()
        }
    }

    LaunchedEffect(hasPermissions) {
        if (hasPermissions && !extras.calendarConnected) {
            viewModel.loadCalendarEvents()
        }
    }

    var eventTitle by remember { mutableStateOf("") }
    var eventDescription by remember { mutableStateOf("") }
    var durationHours by remember { mutableStateOf("1") }
    var pendingConfirm by remember { mutableStateOf(false) }

    val formatter = remember {
        DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm").withZone(ZoneId.systemDefault())
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "DEVICE CALENDAR INTEGRATION",
            title = "Calendar Sync",
            trailing = {
                if (hasPermissions) {
                    OutlinedButton(onClick = { viewModel.loadCalendarEvents() }, enabled = !extras.calendarBusy) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
            }
        )

        if (!hasPermissions) {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect Your Device Calendar", style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Grant calendar access to view your upcoming schedule and explicitly write new focus blocks to your primary calendar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("calendar_grant_permission_button")
                ) { Text("Grant Calendar Permission") }
            }
        } else {
            EditorialCard {
                Text("Create Calendar Event (Confirmation Required)", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = eventDescription, onValueChange = { eventDescription = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = durationHours, onValueChange = { durationHours = it }, label = { Text("Duration (hours)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))

                if (pendingConfirm) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Confirm writing \"$eventTitle\" to your primary device calendar?", style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val start = System.currentTimeMillis() + 3_600_000L
                                        val hrs = (durationHours.toLongOrNull() ?: 1L).coerceIn(1L, 12L)
                                        viewModel.createCalendarEvent(
                                            eventTitle.trim(),
                                            start,
                                            start + hrs * 3_600_000L,
                                            eventDescription.trim()
                                        )
                                        eventTitle = ""
                                        eventDescription = ""
                                        pendingConfirm = false
                                    }
                                ) { Text("Confirm & Add") }
                                TextButton(onClick = { pendingConfirm = false }) { Text("Cancel") }
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { if (eventTitle.isNotBlank()) pendingConfirm = true },
                        enabled = eventTitle.isNotBlank() && !extras.calendarBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Review & Create Event") }
                }
            }

            if (extras.calendarBusy) {
                CircularProgressIndicator()
            } else if (extras.calendarEvents.isEmpty()) {
                EditorialCard {
                    Text(
                        "No upcoming calendar events found in the next 7 days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                extras.calendarEvents.forEach { ev ->
                    EditorialCard {
                        Text(ev.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatter.format(Instant.ofEpochMilli(ev.startMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (ev.description.isNotBlank()) {
                            Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    snapshot: HerEraDataSnapshot,
    userEmail: String?,
    viewModel: HerEraViewModel,
    onSignOut: () -> Unit
) {
    val prefs = snapshot.preferences
    var preferredName by remember(prefs.preferredName) { mutableStateOf(prefs.preferredName) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "PREFERENCES & ACCOUNT", title = "Settings")

        EditorialCard {
            Text("Personalisation", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = preferredName,
                onValueChange = { preferredName = it },
                label = { Text("Preferred Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Evening Plum Dark Mode", style = MaterialTheme.typography.titleMedium)
                    Text("Switch between Warm Cream & Evening Plum", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = prefs.darkMode,
                    onCheckedChange = { enabled ->
                        viewModel.updatePreferences(prefs.copy(darkMode = enabled))
                    },
                    modifier = Modifier.testTag("settings_dark_mode_switch")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Gentle Notifications", style = MaterialTheme.typography.titleMedium)
                    Text("Quiet hours ${prefs.quietHoursStart} – ${prefs.quietHoursEnd}", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = prefs.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updatePreferences(prefs.copy(notificationsEnabled = enabled))
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.updatePreferences(
                        prefs.copy(preferredName = preferredName.trim().ifBlank { "Beautiful" }),
                        "Settings updated."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Name") }
        }

        EditorialCard {
            Text("Sample Starter Pack & Account", style = MaterialTheme.typography.headlineMedium)
            if (!userEmail.isNullOrBlank()) {
                Text("Signed in as $userEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { viewModel.importSampleStarterPack() },
                modifier = Modifier.fillMaxWidth().testTag("settings_import_starter_button")
            ) { Text("Load Sample Starter Pack") }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out")
            }
        }

        Text(
            text = stringResource(id = R.string.app_footer_credit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
