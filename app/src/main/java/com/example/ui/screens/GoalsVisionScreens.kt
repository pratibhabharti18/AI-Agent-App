package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.Goal
import com.example.data.model.LifeCategory
import com.example.data.model.ReportSectionKind
import com.example.data.model.VisionCategory
import com.example.data.model.VisionItem
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel

private val GOAL_HORIZONS = listOf("all", "yearly", "quarterly", "monthly", "weekly")
private val GOAL_STATUSES = listOf(
    "not_started" to "Not Started",
    "in_progress" to "In Progress",
    "falling_behind" to "Falling Behind",
    "paused" to "Paused",
    "achieved" to "Achieved",
    "cancelled" to "Cancelled"
)
private val PRESET_ARTWORK = listOf(
    "preset:vision_career_engineer" to "AI Engineer",
    "preset:vision_dream_home" to "Dream Home",
    "preset:vision_travel_amalfi" to "Amalfi Travel",
    "preset:vision_wellness_pilates" to "Wellness"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    var horizonFilter by remember { mutableStateOf("all") }
    var showCreate by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(LifeCategory.CAREER_LEARNING.id) }
    var horizon by remember { mutableStateOf("yearly") }
    var targetValue by remember { mutableStateOf("10") }
    var unit by remember { mutableStateOf("milestones") }
    var targetDate by remember { mutableStateOf("2026-12-31") }
    var priority by remember { mutableStateOf("important") }

    val goals = snapshot.goals
    val filtered = remember(goals, horizonFilter) {
        if (horizonFilter == "all") goals else goals.filter { it.horizon == horizonFilter }
    }
    val achievedCount = goals.count { it.status == "achieved" }
    val inProgressCount = goals.count { it.status == "in_progress" }
    val fallingCount = goals.count { it.status == "falling_behind" }
    val overallPct = if (goals.isEmpty()) 0 else {
        goals.map { g ->
            if (g.targetValue > 0.0) ((g.currentValue / g.targetValue) * 100.0).coerceIn(0.0, 100.0) else 0.0
        }.average().toInt()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "HIERARCHICAL GOALS",
            title = "Yearly & Quarterly Goals",
            trailing = {
                Button(
                    onClick = { showCreate = !showCreate },
                    modifier = Modifier.testTag("goals_add_toggle_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCreate) "Close" else "New Goal")
                }
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile("Total", "${goals.size}", modifier = Modifier.weight(1f))
            KpiTile("Achieved", "$achievedCount", modifier = Modifier.weight(1f))
            KpiTile("Overall", "$overallPct%", modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile("In Progress", "$inProgressCount", modifier = Modifier.weight(1f))
            KpiTile("Falling Behind", "$fallingCount", modifier = Modifier.weight(1f))
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GOAL_HORIZONS.forEach { h ->
                FilterChip(
                    selected = horizonFilter == h,
                    onClick = { horizonFilter = h },
                    label = { Text(h.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        if (showCreate) {
            EditorialCard {
                Text("Create Measurable Goal", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Why it matters & measurable outcome") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it },
                        label = { Text("Target") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Target Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Horizon & Priority", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("yearly", "quarterly", "monthly", "weekly").forEach { h ->
                        FilterChip(selected = horizon == h, onClick = { horizon = h }, label = { Text(h) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("critical", "important", "normal", "optional").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LifeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createGoal(
                                Goal(
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category,
                                    horizon = horizon,
                                    targetValue = targetValue.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0,
                                    unit = unit.trim().ifBlank { "steps" },
                                    targetDate = targetDate.trim(),
                                    priority = priority,
                                    status = "in_progress"
                                )
                            )
                            title = ""
                            description = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("goal_save_button")
                ) {
                    Text("Save Goal")
                }
            }
        }

        if (extras.goalBreakdown != null) {
            val bd = extras.goalBreakdown
            val targetGoal = goals.firstOrNull { it.id == extras.breakdownTargetGoalId }
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Text("AI Quarterly Breakdown", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(bd.yearlyTarget, style = MaterialTheme.typography.titleMedium)
                Text(bd.coachingNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                bd.quarterlyMilestones.forEach { m ->
                    Text("• $m", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetGoal != null && targetGoal.status != "achieved") {
                        Button(
                            onClick = {
                                viewModel.updateGoal(
                                    targetGoal.id,
                                    mapOf(
                                        "milestones" to bd.quarterlyMilestones.take(20),
                                        "milestoneDone" to bd.quarterlyMilestones.take(20).map { false }
                                    )
                                )
                                viewModel.dismissGoalBreakdown()
                            },
                            modifier = Modifier.testTag("goal_apply_milestones_button")
                        ) { Text("Add Quarterly Milestones") }
                    }
                    TextButton(onClick = { viewModel.dismissGoalBreakdown() }) { Text("Dismiss") }
                }
            }
        }

        if (filtered.isEmpty()) {
            EditorialCard {
                Text(
                    text = "No goals in this horizon yet. Tap New Goal to define your measurable milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            filtered.forEach { goal ->
                GoalItemCard(
                    goal = goal,
                    aiBusy = extras.aiBusy,
                    onIncrement = {
                        if (goal.status != "achieved") {
                            val nextVal = (goal.currentValue + 1.0).coerceAtMost(goal.targetValue)
                            val nextStatus = if (nextVal >= goal.targetValue) "achieved" else goal.status
                            viewModel.updateGoal(goal.id, mapOf("currentValue" to nextVal, "status" to nextStatus))
                        }
                    },
                    onStatusChange = { nextStatus ->
                        viewModel.updateGoal(goal.id, mapOf("status" to nextStatus))
                    },
                    onToggleMilestone = { idx ->
                        if (goal.status != "achieved") viewModel.toggleGoalMilestone(goal, idx)
                    },
                    onBreakdown = { viewModel.requestGoalBreakdown(goal) },
                    onDelete = { viewModel.deleteGoal(goal.id) }
                )
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.GOALS,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalItemCard(
    goal: Goal,
    aiBusy: Boolean,
    onIncrement: () -> Unit,
    onStatusChange: (String) -> Unit,
    onToggleMilestone: (Int) -> Unit,
    onBreakdown: () -> Unit,
    onDelete: () -> Unit
) {
    var expandedStatus by remember { mutableStateOf(false) }
    val pct = if (goal.targetValue > 0.0) (goal.currentValue / goal.targetValue).toFloat().coerceIn(0f, 1f) else 0f
    val isAchieved = goal.status == "achieved"

    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                StatusPill(text = "${goal.horizon.uppercase()} · ${LifeCategory.fromId(goal.category).label}")
                Spacer(modifier = Modifier.height(6.dp))
                Text(goal.title, style = MaterialTheme.typography.headlineMedium)
                if (goal.description.isNotBlank()) {
                    Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete goal")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unit}",
                style = MaterialTheme.typography.labelLarge
            )
            Text("${(pct * 100).toInt()}% · Due ${goal.targetDate}", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small)
        )

        if (goal.milestones.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("Milestones", style = MaterialTheme.typography.labelLarge)
            goal.milestones.forEachIndexed { idx, label ->
                val done = goal.milestoneDone.getOrNull(idx) ?: false
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isAchieved) { onToggleMilestone(idx) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = "Toggle milestone",
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = expandedStatus,
                onExpandedChange = { expandedStatus = !expandedStatus },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = GOAL_STATUSES.firstOrNull { it.first == goal.status }?.second ?: goal.status,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStatus) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expandedStatus, onDismissRequest = { expandedStatus = false }) {
                    GOAL_STATUSES.forEach { (id, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                expandedStatus = false
                                onStatusChange(id)
                            }
                        )
                    }
                }
            }

            if (isAchieved) {
                OutlinedButton(onClick = { onStatusChange("in_progress") }) {
                    Text("Reopen")
                }
            } else {
                Button(onClick = onIncrement) {
                    Text("+1")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onBreakdown,
            enabled = !aiBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (aiBusy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text("AI Breakdown")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisionBoardScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    var categoryFilter by remember { mutableStateOf("all") }
    var showCreate by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(VisionCategory.DREAM_CAREER.id) }
    var affirmation by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("2026-12-31") }
    var imageUrl by remember { mutableStateOf("preset:vision_career_engineer") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    val filtered = remember(snapshot.visions, categoryFilter) {
        if (categoryFilter == "all") snapshot.visions else snapshot.visions.filter { it.category == categoryFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "VISUAL IDENTITY & ACTION",
            title = "Vision Board",
            trailing = {
                Button(
                    onClick = { showCreate = !showCreate },
                    modifier = Modifier.testTag("vision_add_toggle_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCreate) "Close" else "Pin Vision")
                }
            }
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = categoryFilter == "all",
                onClick = { categoryFilter = "all" },
                label = { Text("All (${snapshot.visions.size})") }
            )
            VisionCategory.entries.forEach { cat ->
                FilterChip(
                    selected = categoryFilter == cat.id,
                    onClick = { categoryFilter = cat.id },
                    label = { Text(cat.label) }
                )
            }
        }

        if (showCreate) {
            EditorialCard {
                Text("Pin a Dream to Your Vision Board", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Vision Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vision_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What does this look & feel like?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = affirmation,
                    onValueChange = { affirmation = it },
                    label = { Text("Identity Affirmation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Target Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Or Select Editorial Artwork", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRESET_ARTWORK.forEach { (presetId, label) ->
                        FilterChip(
                            selected = imageUrl == presetId,
                            onClick = { imageUrl = presetId },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VisionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createVision(
                                VisionItem(
                                    title = title.trim(),
                                    description = description.trim(),
                                    category = category,
                                    affirmation = affirmation.trim(),
                                    targetDate = targetDate.trim(),
                                    imageUrl = imageUrl
                                )
                            )
                            title = ""
                            description = ""
                            affirmation = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("vision_save_button")
                ) {
                    Text("Save Vision Card")
                }
            }
        }

        if (extras.visionPlan != null) {
            val (vision, plan) = extras.visionPlan
            EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Text("Convert Vision to Linked Goal", style = MaterialTheme.typography.headlineMedium)
                Text("For: ${vision.title}", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(plan.yearlyTarget, style = MaterialTheme.typography.titleMedium)
                plan.quarterlyMilestones.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.convertVisionPlanToGoal(vision, plan) },
                        modifier = Modifier.testTag("vision_confirm_goal_button")
                    ) { Text("Create Linked Goal") }
                    TextButton(onClick = { viewModel.dismissVisionPlan() }) { Text("Cancel") }
                }
            }
        }

        if (filtered.isEmpty()) {
            EditorialCard {
                Text(
                    text = "Your vision board is ready. Tap Pin Vision to add a dream career, home, or travel milestone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            filtered.forEach { item ->
                val linkedGoal = snapshot.goals.firstOrNull { it.id == item.linkedGoalId }
                val progressPct = if (linkedGoal != null && linkedGoal.targetValue > 0.0) {
                    ((linkedGoal.currentValue / linkedGoal.targetValue) * 100.0).coerceIn(0.0, 100.0)
                } else item.progress

                EditorialCard {
                    VisionArtwork(
                        imageUrl = item.imageUrl,
                        contentDescription = item.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(text = VisionCategory.fromId(item.category).label)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.headlineMedium)
                        }
                        IconButton(onClick = { viewModel.deleteVision(item.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete vision")
                        }
                    }
                    if (item.description.isNotBlank()) {
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.affirmation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"${item.affirmation}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (linkedGoal != null) "Linked Goal: ${linkedGoal.title}" else "Progress",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text("${progressPct.toInt()}% · ${item.targetDate}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (progressPct / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(MaterialTheme.shapes.small)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = (item.progress + 10.0).coerceAtMost(100.0)
                                val nextStatus = if (next >= 100.0) "manifested" else "in_motion"
                                viewModel.updateVision(item.id, mapOf("progress" to next, "status" to nextStatus))
                            }
                        ) { Text("+10%") }
                        Button(
                            onClick = { viewModel.requestVisionBreakdown(item) },
                            enabled = !extras.aiBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Convert to Action Plan")
                        }
                    }
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.VISION,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}
