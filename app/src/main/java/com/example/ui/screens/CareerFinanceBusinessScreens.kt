package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessProject
import com.example.data.model.CareerItem
import com.example.data.model.FinanceRecord
import com.example.data.model.ReportSectionKind
import com.example.data.repository.HerEraRepository
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel

private val AI_CAREER_TOPICS = listOf(
    "Python", "Django", "FastAPI", "SQL", "Pandas", "REST APIs",
    "Generative AI", "LLMs", "RAG", "Prompt Engineering",
    "Vector Databases", "AI Agent Development"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    var activeTab by remember { mutableStateOf("skill") }
    var selectedTopic by remember { mutableStateOf("RAG") }
    var practiceAnswer by remember { mutableStateOf("") }

    var showCreate by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("In Progress") }
    var notes by remember { mutableStateOf("") }

    val items = remember(snapshot.careerItems, activeTab) {
        snapshot.careerItems.filter { it.kind == activeTab }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            eyebrow = "AI ENGINEER ROADMAP & JOB PIPELINE",
            title = "Career Mastery",
            trailing = {
                Button(onClick = { showCreate = !showCreate }, modifier = Modifier.testTag("career_add_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCreate) "Close" else "Add")
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeTab == "skill",
                onClick = { activeTab = "skill" },
                label = { Text("AI & Tech Skills (${snapshot.careerItems.count { it.kind == "skill" }})") }
            )
            FilterChip(
                selected = activeTab == "application",
                onClick = { activeTab = "application" },
                label = { Text("Job Applications (${snapshot.careerItems.count { it.kind == "application" }})") }
            )
        }

        if (showCreate) {
            EditorialCard {
                Text(if (activeTab == "skill") "Track Technical Skill" else "Track Job Application", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Role or Skill Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (activeTab == "application") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Repo / Prep") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.createCareerItem(
                                CareerItem(
                                    kind = activeTab,
                                    title = title.trim(),
                                    company = company.trim(),
                                    status = status.trim().ifBlank { "Learning" },
                                    notes = notes.trim()
                                )
                            )
                            title = ""
                            company = ""
                            notes = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Item") }
            }
        }

        // Daily AI Engineering Lab
        EditorialCard {
            Text("Daily AI Engineering Practice Lab", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AI_CAREER_TOPICS.forEach { topic ->
                    FilterChip(selected = selectedTopic == topic, onClick = { selectedTopic = topic }, label = { Text(topic) })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { viewModel.generateCareerLesson(selectedTopic) },
                enabled = !extras.aiBusy,
                modifier = Modifier.fillMaxWidth().testTag("career_generate_lesson_button")
            ) {
                if (extras.aiBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate $selectedTopic Lesson")
                }
            }

            if (extras.careerLesson != null) {
                val lesson = extras.careerLesson
                Spacer(modifier = Modifier.height(12.dp))
                Text(lesson.lessonTitle, style = MaterialTheme.typography.titleLarge)
                lesson.keyConcepts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Exercise: ${lesson.codingExercise}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Interview Q: ${lesson.interviewQuestion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Project Idea: ${lesson.projectIdea}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = practiceAnswer,
                    onValueChange = { practiceAnswer = it },
                    label = { Text("Write your code / architecture answer for AI evaluation") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        if (practiceAnswer.isNotBlank()) {
                            viewModel.evaluateCareerAnswer(lesson.lessonTitle, practiceAnswer.trim())
                        }
                    },
                    enabled = !extras.aiBusy
                ) { Text("Evaluate Answer") }
            }

            if (extras.lessonEvaluation != null) {
                val ev = extras.lessonEvaluation
                Spacer(modifier = Modifier.height(8.dp))
                StatusPill(text = if (ev.verifiedMeaningfulProgress) "Verified Meaningful Answer" else "Needs Deeper Detail")
                Spacer(modifier = Modifier.height(4.dp))
                Text(ev.feedback, style = MaterialTheme.typography.bodySmall)
                Text("Next: ${ev.nextStep}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }

        items.forEach { item ->
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(text = "${item.status} · ${item.progress}%")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.title, style = MaterialTheme.typography.headlineMedium)
                        if (item.company.isNotBlank()) {
                            Text(item.company, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (item.notes.isNotBlank()) {
                            Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteCareerItem(item.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete career item")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val next = (item.progress + 15).coerceAtMost(100)
                        val nextStatus = if (next == 100) "Completed" else item.status
                        viewModel.updateCareerItem(item.id, mapOf("progress" to next, "status" to nextStatus))
                    }
                ) { Text("+15% Progress") }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.CAREER,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    var kind by remember { mutableStateOf("expense") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Living") }
    var amount by remember { mutableStateOf("") }

    val income = snapshot.financeRecords.filter { it.kind == "income" }.sumOf { it.amount }
    val expenses = snapshot.financeRecords.filter { it.kind == "expense" }.sumOf { it.amount }
    val invested = snapshot.financeRecords.filter { it.kind == "investment" }.sumOf { it.amount }
    val savingsRate = if (income > 0.0) (((income - expenses) / income) * 100.0).toInt() else 0

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "CALM FINANCIAL STEWARDSHIP (₹)", title = "Finance & Wealth")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("Income", formatInr(income), modifier = Modifier.weight(1f))
            KpiTile("Expenses", formatInr(expenses), modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiTile("SIP / Invested", formatInr(invested), modifier = Modifier.weight(1f))
            KpiTile("Savings Rate", "$savingsRate%", modifier = Modifier.weight(1f))
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.FINANCE,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )

        EditorialCard {
            Text("Add Finance Entry", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("income", "expense", "investment", "goal").forEach { k ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replaceFirstChar { it.uppercase() }) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (e.g. Monthly SIP, Salary)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt >= 0.0) {
                        viewModel.createFinanceRecord(
                            FinanceRecord(
                                kind = kind,
                                title = title.trim(),
                                category = category.trim().ifBlank { "General" },
                                amount = amt,
                                date = HerEraRepository.todayDateStr()
                            )
                        )
                        title = ""
                        amount = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("finance_save_button")
            ) { Text("Record Entry") }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Note: Budgeting logs are personal tracking tools and not licensed financial advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        snapshot.financeRecords.take(20).forEach { rec ->
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(text = "${rec.kind.uppercase()} · ${rec.category}")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rec.title, style = MaterialTheme.typography.titleMedium)
                        Text("${formatInr(rec.amount)} · ${rec.date}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { viewModel.deleteFinanceRecord(rec.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete record")
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessScreen(
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel
) {
    var name by remember { mutableStateOf("") }
    var objective by remember { mutableStateOf("") }
    var revenueTarget by remember { mutableStateOf("100000") }
    var nextAction by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(eyebrow = "ENTREPRENEURSHIP & SIDE VENTURES", title = "Business Projects")

        EditorialCard {
            Text("Launch a Venture", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Venture / Project Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = objective, onValueChange = { objective = it }, label = { Text("Objective") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = revenueTarget, onValueChange = { revenueTarget = it }, label = { Text("Revenue Target (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = nextAction, onValueChange = { nextAction = it }, label = { Text("Next Action") }, singleLine = true, modifier = Modifier.weight(1.3f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        viewModel.createProject(
                            BusinessProject(
                                name = name.trim(),
                                objective = objective.trim(),
                                revenueTarget = revenueTarget.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 100000.0,
                                nextAction = nextAction.trim()
                            )
                        )
                        name = ""
                        objective = ""
                        nextAction = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("business_save_button")
            ) { Text("Create Venture") }
        }

        snapshot.projects.forEach { proj ->
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(text = "${proj.status.uppercase()} · ${proj.progress}%")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(proj.name, style = MaterialTheme.typography.headlineMedium)
                        if (proj.objective.isNotBlank()) {
                            Text(proj.objective, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Revenue: ${formatInr(proj.revenueActual)} / ${formatInr(proj.revenueTarget)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (proj.nextAction.isNotBlank()) {
                            Text("Next: ${proj.nextAction}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteProject(proj.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete project")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (proj.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val next = (proj.progress + 10).coerceAtMost(100)
                            val st = if (next == 100) "launched" else proj.status
                            viewModel.updateProject(proj.id, mapOf("progress" to next, "status" to st))
                        }
                    ) { Text("+10% Milestone") }
                    Button(
                        onClick = {
                            viewModel.updateProject(proj.id, mapOf("revenueActual" to proj.revenueActual + 5000.0))
                        }
                    ) { Text("+₹5,000 Revenue") }
                }
            }
        }

        SectionReportsAndMonthlyCard(
            section = ReportSectionKind.BUSINESS,
            snapshot = snapshot,
            extras = extras,
            viewModel = viewModel
        )
    }
}
