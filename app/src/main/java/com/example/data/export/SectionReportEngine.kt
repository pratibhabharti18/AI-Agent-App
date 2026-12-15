package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AiMonthlySectionReport
import com.example.data.model.LifeCategory
import com.example.data.model.ReportSectionKind
import com.example.data.model.SectionMetricItem
import com.example.data.model.SectionReportData
import com.example.data.model.VisionCategory
import com.example.ui.viewmodel.HerEraDataSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object SectionReportEngine {

    private val MONTH_DISPLAY_FMT = DateTimeFormatter.ofPattern("MMMM yyyy")

    fun currentMonthStr(): String = YearMonth.now().toString()

    fun shiftMonth(monthStr: String, deltaMonths: Long): String {
        val ym = runCatching { YearMonth.parse(monthStr) }.getOrElse { YearMonth.now() }
        return ym.plusMonths(deltaMonths).toString()
    }

    fun formatMonthDisplay(monthStr: String): String {
        val ym = runCatching { YearMonth.parse(monthStr) }.getOrElse { YearMonth.now() }
        return ym.atDay(1).format(MONTH_DISPLAY_FMT)
    }

    private fun weekdayIndex(d: LocalDate): Int = when (d.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }

    private fun formatInrPlain(amount: Double): String = "INR %,.0f".format(amount)

    fun buildSectionReportData(
        section: ReportSectionKind,
        monthStr: String,
        snapshot: HerEraDataSnapshot
    ): SectionReportData {
        val ym = runCatching { YearMonth.parse(monthStr) }.getOrElse { YearMonth.now() }
        val monthDisplay = ym.atDay(1).format(MONTH_DISPLAY_FMT)
        val today = LocalDate.now()
        val endOfMonth = ym.atEndOfMonth().let { if (it.isAfter(today)) today else it }
        val daysElapsedInMonth = if (ym.atDay(1).isAfter(today)) 0 else endOfMonth.dayOfMonth

        return when (section) {
            ReportSectionKind.FINANCE -> {
                val monthRecords = snapshot.financeRecords.filter { it.date.startsWith(monthStr) }
                val income = monthRecords.filter { it.kind == "income" }.sumOf { it.amount }
                val expense = monthRecords.filter { it.kind == "expense" }.sumOf { it.amount }
                val invested = monthRecords.filter { it.kind == "investment" }.sumOf { it.amount }
                val goalSaved = monthRecords.filter { it.kind == "goal" }.sumOf { it.amount }
                val net = income - expense
                val savingsRate = if (income > 0.0) (((income - expense) / income) * 100.0).toInt() else 0
                val topExpenseCat = monthRecords.filter { it.kind == "expense" }
                    .groupBy { it.category }
                    .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
                    ?.key ?: "None"

                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Monthly Income", formatInrPlain(income)),
                        SectionMetricItem("Monthly Expenses", formatInrPlain(expense)),
                        SectionMetricItem("SIP & Investments", formatInrPlain(invested)),
                        SectionMetricItem("Net Cashflow", formatInrPlain(net)),
                        SectionMetricItem("Savings Rate", "$savingsRate%"),
                        SectionMetricItem("Top Expense Category", "$topExpenseCat (${monthRecords.size} entries)")
                    ),
                    tableHeaders = listOf("Date", "Type", "Title", "Category", "Amount (INR)", "Target (INR)", "Notes"),
                    tableRows = monthRecords.ifEmpty { snapshot.financeRecords.take(30) }.map { r ->
                        listOf(
                            r.date,
                            r.kind.uppercase(),
                            r.title,
                            r.category,
                            "%.2f".format(r.amount),
                            if (r.targetAmount > 0.0) "%.2f".format(r.targetAmount) else "-",
                            r.notes
                        )
                    }.ifEmpty {
                        if (goalSaved > 0) emptyList() else listOf(listOf(monthStr, "-", "No entries recorded", "-", "0", "-", ""))
                    },
                    footerDisclaimer = "Personal budgeting summary only; not licensed investment or tax advice."
                )
            }

            ReportSectionKind.GOALS -> {
                val goals = snapshot.goals
                val achieved = goals.count { it.status == "achieved" }
                val active = goals.count { it.status == "in_progress" }
                val avgPct = if (goals.isEmpty()) 0 else goals.map { g ->
                    if (g.targetValue > 0.0) ((g.currentValue / g.targetValue) * 100.0).coerceIn(0.0, 100.0) else 0.0
                }.average().toInt()

                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Total Goals", "${goals.size}"),
                        SectionMetricItem("Achieved", "$achieved"),
                        SectionMetricItem("In Progress", "$active"),
                        SectionMetricItem("Avg Completion", "$avgPct%")
                    ),
                    tableHeaders = listOf("Title", "Horizon", "Category", "Current", "Target", "Unit", "Status", "Target Date"),
                    tableRows = goals.map { g ->
                        listOf(
                            g.title,
                            g.horizon,
                            LifeCategory.fromId(g.category).label,
                            "%.1f".format(g.currentValue),
                            "%.1f".format(g.targetValue),
                            g.unit,
                            g.status,
                            g.targetDate
                        )
                    }
                )
            }

            ReportSectionKind.VISION -> {
                val visions = snapshot.visions
                val manifested = visions.count { it.status == "manifested" }
                val avgPct = if (visions.isEmpty()) 0 else visions.map { it.progress }.average().toInt()
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Total Visions", "${visions.size}"),
                        SectionMetricItem("Manifested", "$manifested"),
                        SectionMetricItem("Avg Progress", "$avgPct%")
                    ),
                    tableHeaders = listOf("Title", "Category", "Progress %", "Status", "Target Date", "Affirmation"),
                    tableRows = visions.map { v ->
                        listOf(
                            v.title,
                            VisionCategory.fromId(v.category).label,
                            "${v.progress.toInt()}%",
                            v.status,
                            v.targetDate,
                            v.affirmation
                        )
                    }
                )
            }

            ReportSectionKind.HABITS -> {
                val habits = snapshot.habits
                val monthDates = (1..daysElapsedInMonth).map { day -> ym.atDay(day) }
                var totalCompleted = 0
                var totalExpected = 0
                val rows = habits.map { h ->
                    val doneInMonth = h.completedDates.count { it.startsWith(monthStr) }
                    val expectedInMonth = monthDates.count { d -> weekdayIndex(d) !in h.restDays }.coerceAtLeast(1)
                    totalCompleted += doneInMonth
                    totalExpected += expectedInMonth
                    val adh = ((doneInMonth * 100.0) / expectedInMonth).toInt().coerceAtMost(100)
                    listOf(
                        h.title,
                        h.category,
                        "$doneInMonth",
                        "$expectedInMonth",
                        "$adh%",
                        "${h.currentStreak}d",
                        "${h.longestStreak}d"
                    )
                }
                val overallAdherence = if (totalExpected > 0) ((totalCompleted * 100.0) / totalExpected).toInt().coerceAtMost(100) else 0
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Active Habits", "${habits.size}"),
                        SectionMetricItem("Monthly Check-ins", "$totalCompleted"),
                        SectionMetricItem("Monthly Adherence", "$overallAdherence%"),
                        SectionMetricItem("Top Best Streak", "${habits.maxOfOrNull { it.longestStreak } ?: 0}d")
                    ),
                    tableHeaders = listOf("Habit", "Category", "Done ($monthStr)", "Expected", "Adherence %", "Streak", "Best Streak"),
                    tableRows = rows
                )
            }

            ReportSectionKind.SCHEDULE -> {
                val monthTasks = snapshot.tasks.filter { it.date.startsWith(monthStr) }
                val done = monthTasks.count { it.status == "completed" }
                val postponed = monthTasks.count { it.status == "postponed" }
                val missed = monthTasks.count { it.status == "missed" }
                val rate = if (monthTasks.isNotEmpty()) (done * 100) / monthTasks.size else 0
                val focusMin = monthTasks.filter { it.status == "completed" }
                    .sumOf { if (it.actualMinutes > 0) it.actualMinutes else it.durationMinutes }

                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Planned Blocks", "${monthTasks.size}"),
                        SectionMetricItem("Verified Done", "$done ($rate%)"),
                        SectionMetricItem("Postponed / Missed", "$postponed / $missed"),
                        SectionMetricItem("Verified Hours", "%.1f h".format(focusMin / 60.0))
                    ),
                    tableHeaders = listOf("Date", "Time", "Title", "Category", "Status", "Verification", "Duration (m)"),
                    tableRows = monthTasks.map { t ->
                        listOf(
                            t.date,
                            t.startTime,
                            t.title,
                            t.category,
                            t.status,
                            t.verificationType,
                            "${if (t.actualMinutes > 0) t.actualMinutes else t.durationMinutes}"
                        )
                    }
                )
            }

            ReportSectionKind.FITNESS -> {
                val logs = snapshot.wellnessLogs.filter { it.date.startsWith(monthStr) }
                val avgSleep = if (logs.isEmpty()) 0.0 else logs.map { it.sleepHours }.average()
                val avgSteps = if (logs.isEmpty()) 0 else logs.map { it.steps }.average().toInt()
                val avgWater = if (logs.isEmpty()) 0.0 else logs.map { it.waterLiters }.average()
                val workoutMin = logs.sumOf { it.workoutMinutes }
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Logged Days", "${logs.size}"),
                        SectionMetricItem("Total Workout", "$workoutMin min"),
                        SectionMetricItem("Avg Sleep / Water", "%.1fh / %.1fL".format(avgSleep, avgWater)),
                        SectionMetricItem("Avg Daily Steps", "$avgSteps")
                    ),
                    tableHeaders = listOf("Date", "Workout", "Minutes", "Steps", "Water (L)", "Sleep (h)", "Weight (kg)", "Energy"),
                    tableRows = logs.map { l ->
                        listOf(
                            l.date,
                            l.workoutType,
                            "${l.workoutMinutes}",
                            "${l.steps}",
                            "%.1f".format(l.waterLiters),
                            "%.1f".format(l.sleepHours),
                            "%.1f".format(l.weightKg),
                            "${l.energyLevel}/10"
                        )
                    }
                )
            }

            ReportSectionKind.CAREER -> {
                val items = snapshot.careerItems
                val skills = items.count { it.kind == "skill" }
                val apps = items.count { it.kind == "application" }
                val avgProgress = if (items.isEmpty()) 0 else items.map { it.progress }.average().toInt()
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Skills Tracked", "$skills"),
                        SectionMetricItem("Job Applications", "$apps"),
                        SectionMetricItem("Avg Readiness", "$avgProgress%")
                    ),
                    tableHeaders = listOf("Kind", "Title", "Company", "Status", "Progress %", "Target Date", "Notes"),
                    tableRows = items.map { c ->
                        listOf(c.kind, c.title, c.company, c.status, "${c.progress}%", c.targetDate, c.notes)
                    }
                )
            }

            ReportSectionKind.BUSINESS -> {
                val projects = snapshot.projects
                val targetSum = projects.sumOf { it.revenueTarget }
                val actualSum = projects.sumOf { it.revenueActual }
                val expenseSum = projects.sumOf { it.expenses }
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Active Ventures", "${projects.size}"),
                        SectionMetricItem("Revenue Actual", formatInrPlain(actualSum)),
                        SectionMetricItem("Revenue Target", formatInrPlain(targetSum)),
                        SectionMetricItem("Expenses Logged", formatInrPlain(expenseSum))
                    ),
                    tableHeaders = listOf("Venture", "Status", "Progress %", "Actual (INR)", "Target (INR)", "Expenses", "Next Action"),
                    tableRows = projects.map { p ->
                        listOf(
                            p.name,
                            p.status,
                            "${p.progress}%",
                            "%.0f".format(p.revenueActual),
                            "%.0f".format(p.revenueTarget),
                            "%.0f".format(p.expenses),
                            p.nextAction
                        )
                    }
                )
            }

            ReportSectionKind.JOURNAL -> {
                val entries = snapshot.reflections.filter { it.date.startsWith(monthStr) }
                val avgScore = if (entries.isEmpty()) 0 else entries.map { it.productivityScore }.average().toInt()
                val topMood = entries.groupBy { it.mood }.maxByOrNull { it.value.size }?.key ?: "-"
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Reflections Logged", "${entries.size}"),
                        SectionMetricItem("Avg Evening Score", "$avgScore/100"),
                        SectionMetricItem("Dominant Mood", topMood)
                    ),
                    tableHeaders = listOf("Date", "Score", "Mood", "Happy Moment", "Gratitude", "Tomorrow Focus"),
                    tableRows = entries.map { e ->
                        listOf(
                            e.date,
                            "${e.productivityScore}/100",
                            e.mood,
                            e.happyMoment,
                            e.gratitudeNote,
                            e.tomorrowImprovement
                        )
                    }
                )
            }

            ReportSectionKind.PERIOD -> {
                val logs = snapshot.periodLogs.filter { it.date.startsWith(monthStr) }
                val periodDays = logs.count { it.isPeriodDay }
                val avgEnergy = if (logs.isEmpty()) 0.0 else logs.map { it.energyLevel }.average()
                val avgSleep = if (logs.isEmpty()) 0.0 else logs.map { it.sleepQuality }.average()
                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Month Logs", "${logs.size}"),
                        SectionMetricItem("Period Days", "$periodDays"),
                        SectionMetricItem("Avg Energy / Sleep", "%.1f / %.1f".format(avgEnergy, avgSleep))
                    ),
                    tableHeaders = listOf("Date", "Period Day", "Intensity", "Energy", "Sleep", "Mood", "Symptoms", "Notes"),
                    tableRows = logs.map { l ->
                        listOf(
                            l.date,
                            if (l.isPeriodDay) "Yes" else "No",
                            l.bleedingIntensity,
                            "${l.energyLevel}/10",
                            "${l.sleepQuality}/10",
                            l.mood,
                            l.symptoms.joinToString("; "),
                            l.notes
                        )
                    },
                    footerDisclaimer = "Strictly private cycle sanctuary export. Not medical advice."
                )
            }

            ReportSectionKind.ANALYTICS -> {
                // Deliberately excludes Private Period Logs
                val monthTasks = snapshot.tasks.filter { it.date.startsWith(monthStr) }
                val doneTasks = monthTasks.count { it.status == "completed" }
                val taskRate = if (monthTasks.isNotEmpty()) (doneTasks * 100) / monthTasks.size else 0
                val habitCheckins = snapshot.habits.sumOf { h -> h.completedDates.count { it.startsWith(monthStr) } }
                val monthFinance = snapshot.financeRecords.filter { it.date.startsWith(monthStr) }
                val income = monthFinance.filter { it.kind == "income" }.sumOf { it.amount }
                val expense = monthFinance.filter { it.kind == "expense" }.sumOf { it.amount }
                val workouts = snapshot.wellnessLogs.count { it.date.startsWith(monthStr) && it.workoutMinutes > 0 }
                val reflectionsCount = snapshot.reflections.count { it.date.startsWith(monthStr) }

                SectionReportData(
                    section = section,
                    monthStr = monthStr,
                    monthDisplay = monthDisplay,
                    metrics = listOf(
                        SectionMetricItem("Tasks Verified", "$doneTasks / ${monthTasks.size} ($taskRate%)"),
                        SectionMetricItem("Habit Check-ins", "$habitCheckins"),
                        SectionMetricItem("Workouts / Reflections", "$workouts / $reflectionsCount"),
                        SectionMetricItem("Month Net Cashflow", formatInrPlain(income - expense))
                    ),
                    tableHeaders = listOf("Life Pillar", "Monthly Count / Status", "Key Highlights"),
                    tableRows = listOf(
                        listOf("Daily Execution", "$doneTasks/${monthTasks.size} tasks", "$taskRate% completion in $monthDisplay"),
                        listOf("Habits", "$habitCheckins check-ins", "${snapshot.habits.size} active habits"),
                        listOf("Goals", "${snapshot.goals.count { it.status == "achieved" }}/${snapshot.goals.size} achieved", "Active focus across 8 pillars"),
                        listOf("Fitness & Wellness", "$workouts workouts", "${snapshot.wellnessLogs.count { it.date.startsWith(monthStr) }} wellness logs"),
                        listOf("Career Lab", "${snapshot.careerItems.size} items", "${snapshot.careerItems.count { it.kind == "application" }} applications"),
                        listOf("Finance", "${monthFinance.size} records", "Income ${formatInrPlain(income)} · Expense ${formatInrPlain(expense)}"),
                        listOf("Business Ventures", "${snapshot.projects.size} projects", formatInrPlain(snapshot.projects.sumOf { it.revenueActual }) + " revenue"),
                        listOf("Night Review", "$reflectionsCount entries", "Evening accountability scorecards")
                    ),
                    footerDisclaimer = "Private cycle logs are strictly excluded from Overall Monthly Sanctuary reports."
                )
            }
        }
    }

    fun toMetricsJson(data: SectionReportData): String {
        val metricsObj = JSONObject()
        data.metrics.forEach { metricsObj.put(it.label, it.value) }
        val sampleRows = JSONArray(
            data.tableRows.take(25).map { row ->
                JSONArray(row)
            }
        )
        return JSONObject().apply {
            put("section", data.section.title)
            put("month", data.monthStr)
            put("metrics", metricsObj)
            put("headers", JSONArray(data.tableHeaders))
            put("rowsPreview", sampleRows)
            put("totalRowCount", data.tableRows.size)
        }.toString()
    }

    fun writePdfReport(
        outputStream: OutputStream,
        report: SectionReportData,
        aiReport: AiMonthlySectionReport?
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val headerBgPaint = Paint().apply { color = Color.rgb(248, 232, 239) }
        val accentPaint = Paint().apply { color = Color.rgb(128, 86, 108) }
        val borderPaint = Paint().apply {
            color = Color.rgb(220, 200, 185)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val titlePaint = Paint().apply {
            color = Color.rgb(66, 53, 60)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(128, 86, 108)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(66, 53, 60)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.rgb(66, 53, 60)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val smallPaint = Paint().apply {
            color = Color.rgb(110, 90, 100)
            textSize = 8f
            isAntiAlias = true
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 36f

        fun newPage() {
            canvas.drawText("${report.footerDisclaimer} · Page $pageNumber", margin, pageHeight - 20f, smallPaint)
            pdf.finishPage(page)
            pageNumber += 1
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 40f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 42f) {
                newPage()
            }
        }

        fun drawWrapped(text: String, paint: Paint, maxWidth: Float, lineHeight: Float = 13f) {
            val words = text.split(Regex("\\s+"))
            var line = StringBuilder()
            words.forEach { w ->
                val candidate = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(line.toString(), margin, y, paint)
                    y += lineHeight
                    line = StringBuilder(w)
                } else {
                    line = StringBuilder(candidate)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight)
                canvas.drawText(line.toString(), margin, y, paint)
                y += lineHeight
            }
        }

        // Top editorial banner
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 66f, 12f, 12f, headerBgPaint)
        canvas.drawText("HER ERA AI · MONTHLY & SECTION REPORT", margin + 14f, y + 20f, subtitlePaint)
        canvas.drawText("${report.section.title} — ${report.monthDisplay}", margin + 14f, y + 41f, titlePaint)
        canvas.drawText("Generated ${LocalDate.now()}", margin + 14f, y + 56f, smallPaint)
        y += 82f

        // Metrics summary block
        canvas.drawText("MONTHLY SUMMARY METRICS", margin, y, subtitlePaint)
        y += 14f
        report.metrics.chunked(2).forEach { pair ->
            ensureSpace(34f)
            val boxW = (contentWidth - 10f) / 2f
            pair.forEachIndexed { idx, metric ->
                val x = margin + idx * (boxW + 10f)
                canvas.drawRoundRect(x, y, x + boxW, y + 30f, 8f, 8f, borderPaint)
                canvas.drawText(metric.label.take(30), x + 8f, y + 12f, smallPaint)
                canvas.drawText(metric.value.take(30), x + 8f, y + 24f, boldBodyPaint)
            }
            y += 36f
        }

        // AI Monthly Analysis if generated
        if (aiReport != null) {
            y += 6f
            ensureSpace(50f)
            canvas.drawText("AI MONTHLY ANALYSIS", margin, y, subtitlePaint)
            y += 14f
            drawWrapped(aiReport.headline, boldBodyPaint, contentWidth)
            drawWrapped(aiReport.executiveSummary, bodyPaint, contentWidth)
            if (aiReport.winsAndStrengths.isNotEmpty()) {
                drawWrapped("Wins: ${aiReport.winsAndStrengths.joinToString(" · ")}", bodyPaint, contentWidth)
            }
            if (aiReport.keyTrends.isNotEmpty()) {
                drawWrapped("Trends: ${aiReport.keyTrends.joinToString(" · ")}", bodyPaint, contentWidth)
            }
            if (aiReport.nextMonthPriorities.isNotEmpty()) {
                drawWrapped("Next Month Priorities: ${aiReport.nextMonthPriorities.joinToString(" · ")}", bodyPaint, contentWidth)
            }
            y += 6f
        }

        // Itemized table
        ensureSpace(40f)
        y += 4f
        canvas.drawText("DETAILED RECORDS (${report.tableRows.size})", margin, y, subtitlePaint)
        y += 14f

        val colCount = report.tableHeaders.size.coerceAtLeast(1)
        val colWidth = contentWidth / colCount

        fun drawTableHeader(c: Canvas) {
            c.drawRect(margin, y, pageWidth - margin, y + 20f, headerBgPaint)
            report.tableHeaders.forEachIndexed { idx, h ->
                c.drawText(ellipsize(h, boldBodyPaint, colWidth - 6f), margin + idx * colWidth + 4f, y + 13f, boldBodyPaint)
            }
            y += 22f
        }

        drawTableHeader(canvas)
        report.tableRows.forEach { row ->
            if (y + 20f > pageHeight - 40f) {
                newPage()
                drawTableHeader(canvas)
            }
            row.take(colCount).forEachIndexed { idx, cell ->
                canvas.drawText(
                    ellipsize(cell, bodyPaint, colWidth - 6f),
                    margin + idx * colWidth + 4f,
                    y + 12f,
                    bodyPaint
                )
            }
            canvas.drawLine(margin, y + 17f, pageWidth - margin, y + 17f, borderPaint)
            y += 19f
        }

        canvas.drawText("${report.footerDisclaimer} · Page $pageNumber", margin, pageHeight - 20f, smallPaint)
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        val clean = text.replace('\n', ' ').trim()
        if (paint.measureText(clean) <= maxWidth) return clean
        var end = clean.length
        while (end > 1 && paint.measureText(clean.substring(0, end) + "…") > maxWidth) {
            end -= 1
        }
        return clean.substring(0, end.coerceAtLeast(0)) + "…"
    }

    fun writeExcelWorkbook(
        outputStream: OutputStream,
        report: SectionReportData,
        aiReport: AiMonthlySectionReport?
    ) {
        val dataRows = buildList {
            add(listOf("HER ERA AI — ${report.section.title} (${report.monthDisplay})"))
            add(listOf("Generated", LocalDate.now().toString()))
            add(emptyList())
            add(report.tableHeaders)
            addAll(report.tableRows)
            add(emptyList())
            add(listOf("Note", report.footerDisclaimer))
        }

        val summaryRows = buildList {
            add(listOf("HER ERA AI — Monthly Analysis Summary"))
            add(listOf("Section", report.section.title))
            add(listOf("Month", report.monthDisplay))
            add(emptyList())
            add(listOf("Metric", "Value"))
            report.metrics.forEach { m -> add(listOf(m.label, m.value)) }
            if (aiReport != null) {
                add(emptyList())
                add(listOf("AI Monthly Analysis", aiReport.headline))
                add(listOf("Executive Summary", aiReport.executiveSummary))
                aiReport.winsAndStrengths.forEachIndexed { i, w -> add(listOf("Win ${i + 1}", w)) }
                aiReport.keyTrends.forEachIndexed { i, t -> add(listOf("Trend ${i + 1}", t)) }
                aiReport.focusAdjustments.forEachIndexed { i, f -> add(listOf("Adjustment ${i + 1}", f)) }
                aiReport.nextMonthPriorities.forEachIndexed { i, p -> add(listOf("Priority ${i + 1}", p)) }
                add(listOf("Guidance Note", aiReport.gentleNote))
            }
        }

        ZipOutputStream(outputStream).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }

            addEntry("[Content_Types].xml", CONTENT_TYPES_XML)
            addEntry("_rels/.rels", ROOT_RELS_XML)
            addEntry("xl/workbook.xml", WORKBOOK_XML)
            addEntry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            addEntry("xl/styles.xml", STYLES_XML)
            addEntry("xl/worksheets/sheet1.xml", buildSheetXml(dataRows, headerRowIdx = 4))
            addEntry("xl/worksheets/sheet2.xml", buildSheetXml(summaryRows, headerRowIdx = 5))
        }
    }

    private fun buildSheetXml(rows: List<List<String>>, headerRowIdx: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, cols ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            cols.forEachIndexed { cIdx, rawVal ->
                val ref = "${colLetters(cIdx)}$rowNum"
                val num = rawVal.toDoubleOrNull()
                val style = when {
                    rowNum == 1 -> 2
                    rowNum == headerRowIdx -> 1
                    else -> 0
                }
                if (num != null && !rawVal.startsWith("0") || rawVal == "0" || rawVal == "0.00") {
                    sb.append("""<c r="$ref" s="$style"><v>$num</v></c>""")
                } else {
                    sb.append("""<c r="$ref" s="$style" t="inlineStr"><is><t>${escapeXml(rawVal)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetters(index: Int): String {
        var idx = index
        val sb = StringBuilder()
        do {
            sb.insert(0, ('A' + (idx % 26)))
            idx = idx / 26 - 1
        } while (idx >= 0)
        return sb.toString()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun shareGeneratedFile(
        context: Context,
        fileName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos -> writer(fos) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HER ERA AI Report: $fileName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share or Save $fileName"))
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Section Data" sheetId="1" r:id="rId1"/>
    <sheet name="Monthly Analysis" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF80566C"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF42353C"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8E8EF"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""
}
