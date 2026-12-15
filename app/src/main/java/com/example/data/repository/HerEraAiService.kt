package com.example.data.repository

import android.util.Log
import com.example.data.model.AiCareerLessonResult
import com.example.data.model.AiChatResult
import com.example.data.model.AiCycleWellnessResult
import com.example.data.model.AiDayPlanResult
import com.example.data.model.AiEvaluationResult
import com.example.data.model.AiGoalBreakdownResult
import com.example.data.model.AiMonthlySectionReport
import com.example.data.model.AiRomanticiseResult
import com.example.data.model.AiWeeklyReportResult
import com.example.data.model.ProposedTask
import com.example.data.model.ReportSectionKind
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "HerEraAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private const val HER_ERA_SYSTEM_INSTRUCTION = """
You are HER ERA AI — an intelligent, warm, poised, and deeply supportive personal executive assistant, life coach, productivity manager, accountability partner, and wellness companion.
Tagline: "Romanticise Your Life. Discipline Your Dreams."

CORE RULES YOU MUST NEVER VIOLATE:
1. NEVER fabricate completed tasks, progress, health readings, or financial transactions.
2. NEVER assume a task is completed merely because time has passed. Only count tasks explicitly marked as completed.
3. Distinguish clearly between: user-confirmed completion, timer/evidence/calendar verified completion, pending tasks, postponed tasks, and missed tasks.
4. Ask for explicit user approval before making significant schedule changes or creating calendar commitments.
5. Respect user-defined rest days and never shame the user for missing a task. Encourage consistency over perfection.
6. Always consider sleep duration and bedtime before suggesting an early 5:00 AM wake-up. Recommend adequate rest first if sleep is below target.
7. Separate general lifestyle guidance from medical advice. Never diagnose conditions, never claim certainty about ovulation or pregnancy, and advise consulting a clinician for concerning symptoms.
8. Never guarantee investment returns. Help only with structured budgeting and calculations.
9. Tone: warm, encouraging, feminine, poised, and grounded—not overly sugary or unrealistic.
"""

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class HerEraAiService {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        extraInstruction: String = "",
        maxTokens: Int = 4096
    ): GenerativeModel {
        val sys = if (extraInstruction.isBlank()) HER_ERA_SYSTEM_INSTRUCTION
        else "$HER_ERA_SYSTEM_INSTRUCTION\n$extraInstruction"
        return Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(sys) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private suspend fun runStructured(
        schema: Schema,
        prompt: String,
        extraInstruction: String = "",
        maxTokens: Int = 4096
    ): JSONObject {
        val primary by lazy {
            createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, schema, extraInstruction, maxTokens)
        }
        val fallback by lazy {
            createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, schema, extraInstruction, maxTokens)
        }

        val jsonText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val sb = StringBuilder()
                primary.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                fallback.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                fallback.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        }

        require(jsonText.isNotBlank()) { "AI model returned an empty response." }
        return JSONObject(jsonText)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx).takeIf { it.isNotBlank() }
        }
    }

    private fun JSONArray?.toProposedTasks(): List<ProposedTask> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            val obj = optJSONObject(idx) ?: return@mapNotNull null
            val title = obj.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            ProposedTask(
                title = title,
                startTime = obj.optString("startTime", "09:00").ifBlank { "09:00" },
                durationMinutes = obj.optInt("durationMinutes", 45).coerceIn(5, 720),
                category = obj.optString("category", "Career & Learning").ifBlank { "Career & Learning" },
                priority = obj.optString("priority", "important").let {
                    if (it in listOf("critical", "important", "normal", "optional")) it else "important"
                },
                rationale = obj.optString("rationale", "")
            )
        }
    }

    suspend fun chat(
        message: String,
        historyJson: String,
        contextJson: String
    ): AiChatResult {
        val taskSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "startTime" to Schema.string("HH:MM 24h format"),
                "durationMinutes" to Schema.integer(),
                "category" to Schema.string(),
                "priority" to Schema.string("critical | important | normal | optional")
            )
        )
        val schema = Schema.obj(
            properties = mapOf(
                "reply" to Schema.string("Warm, poised, practical response grounded only in authorizedUserContext."),
                "requiresApproval" to Schema.boolean("True if proposing tasks or schedule modifications that need user confirmation."),
                "proposedActionSummary" to Schema.string("Short 1-sentence summary of the proposed schedule/task change, or empty string."),
                "proposedTasks" to Schema.array(items = taskSchema),
                "encouragementQuote" to Schema.string("Optional short gentle reminder.")
            ),
            optionalProperties = listOf("encouragementQuote")
        )
        val prompt = JSONObject().apply {
            put("userMessage", message.take(2500))
            put("recentConversation", JSONArray(historyJson))
            put("authorizedUserContext", JSONObject(contextJson))
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = "If the user asks to add tasks, reschedule missed work, or adjust goals, put those concrete items in proposedTasks and set requiresApproval=true so the user can approve them with one tap."
        )
        return AiChatResult(
            reply = json.optString("reply", "I am right here with you."),
            requiresApproval = json.optBoolean("requiresApproval", false),
            proposedActionSummary = json.optString("proposedActionSummary", ""),
            proposedTasks = json.optJSONArray("proposedTasks").toProposedTasks(),
            encouragementQuote = json.optString("encouragementQuote", "")
        )
    }

    suspend fun planDay(contextJson: String): AiDayPlanResult {
        val blockSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "startTime" to Schema.string("HH:MM 24h format"),
                "durationMinutes" to Schema.integer(),
                "category" to Schema.string(),
                "priority" to Schema.string("critical | important | normal | optional"),
                "rationale" to Schema.string()
            )
        )
        val schema = Schema.obj(
            properties = mapOf(
                "morningGreeting" to Schema.string(),
                "sleepAdvisory" to Schema.string(),
                "topThreePriorities" to Schema.array(Schema.string()),
                "scheduleBlocks" to Schema.array(blockSchema)
            )
        )
        val prompt = JSONObject().apply {
            put(
                "instruction",
                "Generate a realistic, balanced daily schedule for today using my goals, pending tasks, calendar events, sleep hours, and energy check-in. Do not overload the day. If sleepHours < 6.5, include a gentle sleep recovery note instead of forcing a 5 AM wake-up."
            )
            put("context", JSONObject(contextJson))
        }.toString()

        val json = runStructured(schema = schema, prompt = prompt)
        return AiDayPlanResult(
            morningGreeting = json.optString("morningGreeting", "Good morning."),
            sleepAdvisory = json.optString("sleepAdvisory", ""),
            topThreePriorities = json.optJSONArray("topThreePriorities").toStringList(),
            scheduleBlocks = json.optJSONArray("scheduleBlocks").toProposedTasks()
        )
    }

    suspend fun breakdownGoal(
        title: String,
        description: String,
        targetDate: String
    ): AiGoalBreakdownResult {
        val schema = Schema.obj(
            properties = mapOf(
                "yearlyTarget" to Schema.string(),
                "quarterlyMilestones" to Schema.array(Schema.string()),
                "monthlyTargets" to Schema.array(Schema.string()),
                "weeklyActions" to Schema.array(Schema.string()),
                "dailyHabits" to Schema.array(Schema.string()),
                "coachingNote" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put("title", title.take(200))
            put("description", description.take(600))
            put("targetDate", targetDate.take(30))
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = "Turn this vision or yearly goal into a clear hierarchy: yearly target, quarterly milestones, monthly focus, weekly actions, and daily habits."
        )
        return AiGoalBreakdownResult(
            yearlyTarget = json.optString("yearlyTarget", title),
            quarterlyMilestones = json.optJSONArray("quarterlyMilestones").toStringList(),
            monthlyTargets = json.optJSONArray("monthlyTargets").toStringList(),
            weeklyActions = json.optJSONArray("weeklyActions").toStringList(),
            dailyHabits = json.optJSONArray("dailyHabits").toStringList(),
            coachingNote = json.optString("coachingNote", "")
        )
    }

    suspend fun evaluateWork(
        taskTitle: String,
        submission: String,
        mode: String = "accountability"
    ): AiEvaluationResult {
        val schema = Schema.obj(
            properties = mapOf(
                "verifiedMeaningfulProgress" to Schema.boolean(),
                "feedback" to Schema.string(),
                "strengths" to Schema.array(Schema.string()),
                "nextStep" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put("taskTitle", taskTitle.take(200))
            put("submission", submission.take(2500))
            put("mode", mode)
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = "Evaluate the user submitted reflection, coding exercise, or milestone honestly and encouragingly. Never invent progress that is not evidenced in the submission."
        )
        return AiEvaluationResult(
            verifiedMeaningfulProgress = json.optBoolean("verifiedMeaningfulProgress", false),
            feedback = json.optString("feedback", ""),
            strengths = json.optJSONArray("strengths").toStringList(),
            nextStep = json.optString("nextStep", "")
        )
    }

    suspend fun weeklyReport(statsJson: String): AiWeeklyReportResult {
        val schema = Schema.obj(
            properties = mapOf(
                "executiveSummary" to Schema.string(),
                "patternObservation" to Schema.string(),
                "celebratedWins" to Schema.array(Schema.string()),
                "nextWeekPriorities" to Schema.array(Schema.string()),
                "compassionateAdvice" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put(
                "instruction",
                "Analyse the user weekly completion, habits, missed task reasons, learning hours, workouts, and finances. Detect any procrastination patterns gently, highlight wins, and recommend 3 concrete priorities for next week."
            )
            put("stats", JSONObject(statsJson))
        }.toString()

        val json = runStructured(schema = schema, prompt = prompt)
        return AiWeeklyReportResult(
            executiveSummary = json.optString("executiveSummary", ""),
            patternObservation = json.optString("patternObservation", ""),
            celebratedWins = json.optJSONArray("celebratedWins").toStringList(),
            nextWeekPriorities = json.optJSONArray("nextWeekPriorities").toStringList(),
            compassionateAdvice = json.optString("compassionateAdvice", "")
        )
    }

    suspend fun romanticiseDay(
        mood: String,
        timeOfDay: String,
        focus: String = ""
    ): AiRomanticiseResult {
        val schema = Schema.obj(
            properties = mapOf(
                "affirmation" to Schema.string(),
                "ritualIdea" to Schema.string(),
                "outfitAndGroomingNote" to Schema.string(),
                "journalingPrompt" to Schema.string(),
                "readingOrCreativeSuggestion" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put("mood", mood.take(80).ifBlank { "calm" })
            put("timeOfDay", timeOfDay.take(30).ifBlank { "morning" })
            put("focus", focus.take(200))
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = "Create grounded, sensory, attainable lifestyle ideas to romanticise an ordinary day without unrealistic luxury spending."
        )
        return AiRomanticiseResult(
            affirmation = json.optString("affirmation", ""),
            ritualIdea = json.optString("ritualIdea", ""),
            outfitAndGroomingNote = json.optString("outfitAndGroomingNote", ""),
            journalingPrompt = json.optString("journalingPrompt", ""),
            readingOrCreativeSuggestion = json.optString("readingOrCreativeSuggestion", "")
        )
    }

    suspend fun cycleWellness(
        phase: String,
        symptoms: List<String>,
        energyLevel: Int
    ): AiCycleWellnessResult {
        val schema = Schema.obj(
            properties = mapOf(
                "movementGuidance" to Schema.string(),
                "workloadPacing" to Schema.string(),
                "nourishmentAndHydration" to Schema.string(),
                "selfCareRitual" to Schema.string(),
                "medicalNotice" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put("phase", phase.take(60))
            put("symptoms", JSONArray(symptoms.take(12)))
            put("energyLevel", energyLevel.coerceIn(1, 10))
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = "Provide gentle non-diagnostic lifestyle wellness adjustments (movement intensity, hydration, rest, workload pacing) for the user reported cycle phase and symptoms. Include a clear non-medical disclaimer."
        )
        return AiCycleWellnessResult(
            movementGuidance = json.optString("movementGuidance", ""),
            workloadPacing = json.optString("workloadPacing", ""),
            nourishmentAndHydration = json.optString("nourishmentAndHydration", ""),
            selfCareRitual = json.optString("selfCareRitual", ""),
            medicalNotice = json.optString(
                "medicalNotice",
                "General wellness guidance only; not medical advice. Consult a qualified clinician for concerning symptoms."
            )
        )
    }

    suspend fun careerLesson(topic: String, level: String = "intermediate"): AiCareerLessonResult {
        val schema = Schema.obj(
            properties = mapOf(
                "lessonTitle" to Schema.string(),
                "keyConcepts" to Schema.array(Schema.string()),
                "codingExercise" to Schema.string(),
                "interviewQuestion" to Schema.string(),
                "projectIdea" to Schema.string()
            )
        )
        val prompt = JSONObject().apply {
            put("topic", topic.take(120))
            put("level", level.take(40))
        }.toString()

        val json = runStructured(schema = schema, prompt = prompt)
        return AiCareerLessonResult(
            lessonTitle = json.optString("lessonTitle", topic),
            keyConcepts = json.optJSONArray("keyConcepts").toStringList(),
            codingExercise = json.optString("codingExercise", ""),
            interviewQuestion = json.optString("interviewQuestion", ""),
            projectIdea = json.optString("projectIdea", "")
        )
    }

    suspend fun monthlySectionReport(
        section: ReportSectionKind,
        monthStr: String,
        metricsJson: String
    ): AiMonthlySectionReport {
        val schema = Schema.obj(
            properties = mapOf(
                "headline" to Schema.string("Concise editorial headline summarising the month."),
                "executiveSummary" to Schema.string("2-3 sentence honest synthesis strictly grounded in metricsJson."),
                "keyTrends" to Schema.array(Schema.string()),
                "winsAndStrengths" to Schema.array(Schema.string()),
                "focusAdjustments" to Schema.array(Schema.string()),
                "nextMonthPriorities" to Schema.array(Schema.string()),
                "gentleNote" to Schema.string("Compassionate, grounded encouragement or non-medical/non-financial disclaimer.")
            )
        )
        val extra = when (section) {
            ReportSectionKind.FINANCE -> "For Finance, provide structured budgeting observations, cashflow ratios, and savings-rate patterns only. Never promise or guarantee investment returns."
            ReportSectionKind.PERIOD -> "For Private Cycle Care, provide gentle, non-diagnostic lifestyle wellness observations only. Never claim medical diagnosis or fertility certainty."
            else -> "Base every observation strictly on the provided metricsJson. If the month has sparse entries, state that honestly and suggest small, sustainable steps."
        }
        val prompt = JSONObject().apply {
            put("section", section.title)
            put("month", monthStr)
            put("metrics", JSONObject(metricsJson))
        }.toString()

        val json = runStructured(
            schema = schema,
            prompt = prompt,
            extraInstruction = extra
        )
        return AiMonthlySectionReport(
            section = section,
            monthStr = monthStr,
            headline = json.optString("headline", "${section.title} — $monthStr Analysis"),
            executiveSummary = json.optString("executiveSummary", ""),
            keyTrends = json.optJSONArray("keyTrends").toStringList(),
            winsAndStrengths = json.optJSONArray("winsAndStrengths").toStringList(),
            focusAdjustments = json.optJSONArray("focusAdjustments").toStringList(),
            nextMonthPriorities = json.optJSONArray("nextMonthPriorities").toStringList(),
            gentleNote = json.optString("gentleNote", "")
        )
    }
}
