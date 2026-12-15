package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.PeriodLog
import com.example.data.model.ReportSectionKind
import com.example.data.model.WellnessLog
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val BLEEDING_LEVELS = listOf("none", "spotting", "light", "medium", "heavy")
private val CYCLE_SYMPTOMS = listOf(
    "Cramps", "Bloating", "Headache", "Fatigue",
    "Backache", "Cravings", "Calm Glow", "High Energy"
)

private fun computeCycleSummary(logs: List<PeriodLog>): Triple<String, Int, String> {
    val periodDates = logs.filter { it.isPeriodDay }
        .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        .distinct()
        .sorted()
    if (periodDates.isEmpty()) {
        return Triple("Track cycles to estimate phase", 28, "Log Day 1 to begin")
    }
    val starts = mutableListOf<LocalDate>()
    periodDates.forEachIndexed { idx, d ->
        if (idx == 0 || ChronoUnit.DAYS.between(periodDates[idx - 1], d) > 2) {
            starts.add(d)
        }
    }
    val avgCycle = if (starts.size >= 2) {
        val diffs = (1 until starts.size).map { ChronoUnit.DAYS.between(starts[it - 1], starts[it]).toInt() }
            .filter { it in 18..45 }
        if (diffs.isNotEmpty()) diffs.average().toInt() else 28
    } else 28

    val lastStart = starts.last()
    val dayOfCycle = ChronoUnit.DAYS.between(lastStart, LocalDate.now()).toInt().coerceAtLeast(0) + 1
    val phase = when {
        dayOfCycle <= 5 -> "Menstrual (Day $dayOfCycle)"
        dayOfCycle <= 13 -> "Follicular (Day $dayOfCycle)"
        dayOfCycle <= 16 -> "Ovulatory (Day $dayOfCycle)"
        else -> "Luteal (Day $dayOfCycle)"
    }
    val nextEst = lastStart.plusDays(avgCycle.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
    return Triple(phase, avgCycle, nextEst)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivatePeriodScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val context = LocalContext.current
    val today = HerEraRepository.todayDateStr()
    var date by remember { mutableStateOf(today) }
    var isPeriodDay by remember { mutableStateOf(true) }
    var bleeding by remember { mutableStateOf("light") }
    var energy by remember { mutableFloatStateOf(6f) }
    var sleepQuality by remember { mutableFloatStateOf(7f) }
    var mood by remember { mutableStateOf("Calm") }
    var selectedSymptoms by remember { mutableStateOf(setOf<String>()) }
    var notes by remember { mutableStateOf("") }

    val (phase, avgLength, nextEstimate) = remember(snapshot.periodLogs) {
        computeCycleSummary(snapshot.periodLogs)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "STRICTLY PRIVATE SANCTUARY",
            title = "Period & Cycle Care",
            trailing = {
                OutlinedButton(
                    onClick = {
                        val arr = JSONArray(snapshot.periodLogs.map { log ->
                            JSONObject().apply {
                                put("date", log.date)
                                put("isPeriodDay", log.isPeriodDay)
                                put("bleedingIntensity", log.bleedingIntensity)
                                put("energyLevel", log.energyLevel)
                                put("sleepQuality", log.sleepQuality)
                                put("mood", log.mood)
                                put("symptoms", JSONArray(log.symptoms))
                                put("notes", log.notes)
                            }
                        }).toString(2)
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "HER ERA AI Private Cycle Export")
                            putExtra(Intent.EXTRA_TEXT, arr)
                        }
                        context.startActivity(Intent.createChooser(share, "Export Private Cycle Logs"))
                    },
                    modifier = Modifier.testTag("period_export_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export")
                }
            }
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Private data is never included in Weekly Analytics or public exports. Cycle estimates are informational only and not medical advice.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Est. Phase", phase, modifier = Modifier.weight(1.2f))
            KpiTile("Avg Cycle", "${avgLength}d", modifier = Modifier.weight(0.8f))
            KpiTile("Next Window", nextEstimate, modifier = Modifier.weight(1f))
        }

        EditorialCard {
            Text("Daily Cycle Check-In", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Period Day", style = MaterialTheme.typography.titleMedium)
                Switch(checked = isPeriodDay, onCheckedChange = { isPeriodDay = it })
            }
            if (isPeriodDay) {
                Text("Flow Intensity", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BLEEDING_LEVELS.forEach { lvl ->
                        FilterChip(selected = bleeding == lvl, onClick = { bleeding = lvl }, label = { Text(lvl) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Energy Level: ${energy.toInt()}/10", style = MaterialTheme.typography.labelMedium)
            Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)
            Text("Sleep Quality: ${sleepQuality.toInt()}/10", style = MaterialTheme.typography.labelMedium)
            Slider(value = sleepQuality, onValueChange = { sleepQuality = it }, valueRange = 1f..10f, steps = 8)

            OutlinedTextField(
                value = mood,
                onValueChange = { mood = it },
                label = { Text("Mood") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("Symptoms", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CYCLE_SYMPTOMS.forEach { sym ->
                    val active = sym in selectedSymptoms
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedSymptoms = if (active) selectedSymptoms - sym else selectedSymptoms + sym
                        },
                        label = { Text(sym) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Gentle Self-Care Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.upsertPeriodLog(
                            PeriodLog(
                                date = date.trim(),
                                isPeriodDay = isPeriodDay,
                                bleedingIntensity = if (isPeriodDay) bleeding else "none",
                                energyLevel = energy.toInt(),
                                sleepQuality = sleepQuality.toInt(),
                                mood = mood.trim().ifBlank { "Calm" },
                                symptoms = selectedSymptoms.toList(),
                                notes = notes.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("period_save_button")
                ) { Text("Save Check-In") }
                OutlinedButton(
                    onClick = {
                        viewModel.generateCycleWellness(phase, selectedSymptoms.toList(), energy.toInt())
                    },
                    enabled = !extras.aiBusy
                ) {
                    if (extras.aiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wellness Tips")
                    }
                }
            }
        }

        if (extras.cycleTips != null) {
            val tips = extras.cycleTips
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Text("Cycle-Aware Gentle Guidance", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Movement: ${tips.movementGuidance}", style = MaterialTheme.typography.bodySmall)
                Text("Pacing: ${tips.workloadPacing}", style = MaterialTheme.typography.bodySmall)
                Text("Nourishment: ${tips.nourishmentAndHydration}", style = MaterialTheme.typography.bodySmall)
                Text("Ritual: ${tips.selfCareRitual}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(tips.medicalNotice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        snapshot.periodLogs.take(12).forEach { log ->
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.date} · ${if (log.isPeriodDay) "Period (${log.bleedingIntensity})" else "Cycle Check-In"}", style = MaterialTheme.typography.titleMedium)
                        Text("Energy ${log.energyLevel}/10 · Sleep ${log.sleepQuality}/10 · ${log.mood}", style = MaterialTheme.typography.bodySmall)
                        if (log.symptoms.isNotEmpty()) {
                            Text("Symptoms: ${log.symptoms.joinToString()}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { viewModel.deletePeriodLog(log.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete log")
                    }
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.PERIOD,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@Composable
fun FitnessWellnessScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    val today = HerEraRepository.todayDateStr()
    val latest = snapshot.wellnessLogs.firstOrNull()
    var weight by remember(latest) { mutableStateOf((latest?.weightKg ?: 58.0).toString()) }
    var targetWeight by remember(latest) { mutableStateOf((latest?.targetWeightKg ?: 55.0).toString()) }
    var workoutType by remember { mutableStateOf("Pilates & Walk") }
    var workoutMin by remember { mutableStateOf("35") }
    var steps by remember { mutableStateOf("8000") }
    var water by remember { mutableStateOf("2.5") }
    var sleep by remember { mutableStateOf("7.5") }
    var energy by remember { mutableFloatStateOf(7f) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "MOVEMENT, HYDRATION & SLEEP", title = "Fitness & Wellness")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Current", "${latest?.weightKg ?: 58.0} kg", "Target ${latest?.targetWeightKg ?: 55.0} kg", Modifier.weight(1f))
            KpiTile("Water", "${latest?.waterLiters ?: 2.5} L", "Daily goal", Modifier.weight(1f))
            KpiTile("Sleep", "${latest?.sleepHours ?: 7.5} h", "${latest?.steps ?: 8000} steps", Modifier.weight(1f))
        }

        EditorialCard {
            Text("Log Today's Wellness ($today)", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = targetWeight, onValueChange = { targetWeight = it }, label = { Text("Target (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = workoutType, onValueChange = { workoutType = it }, label = { Text("Workout") }, singleLine = true, modifier = Modifier.weight(1.3f))
                OutlinedTextField(value = workoutMin, onValueChange = { workoutMin = it }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(0.7f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Steps") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = water, onValueChange = { water = it }, label = { Text("Water (L)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = sleep, onValueChange = { sleep = it }, label = { Text("Sleep (h)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Energy Level: ${energy.toInt()}/10", style = MaterialTheme.typography.labelMedium)
            Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.upsertWellnessLog(
                        WellnessLog(
                            date = today,
                            weightKg = weight.toDoubleOrNull() ?: 58.0,
                            targetWeightKg = targetWeight.toDoubleOrNull() ?: 55.0,
                            workoutType = workoutType.trim(),
                            workoutMinutes = workoutMin.toIntOrNull() ?: 30,
                            steps = steps.toIntOrNull() ?: 8000,
                            waterLiters = water.toDoubleOrNull() ?: 2.5,
                            sleepHours = sleep.toDoubleOrNull() ?: 7.5,
                            energyLevel = energy.toInt()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("wellness_save_button")
            ) { Text("Save Wellness Log") }
        }

        snapshot.wellnessLogs.take(10).forEach { log ->
            EditorialCard {
                Text("${log.date} · ${log.workoutType} (${log.workoutMinutes}m)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${log.steps} steps · ${log.waterLiters}L water · ${log.sleepHours}h sleep · ${log.weightKg}kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.FITNESS,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}
