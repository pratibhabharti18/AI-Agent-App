package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.SectionReportEngine
import com.example.data.model.AiCareerLessonResult
import com.example.data.model.AiCycleWellnessResult
import com.example.data.model.AiDayPlanResult
import com.example.data.model.AiEvaluationResult
import com.example.data.model.AiGoalBreakdownResult
import com.example.data.model.AiMessage
import com.example.data.model.AiMonthlySectionReport
import com.example.data.model.AiRomanticiseResult
import com.example.data.model.AiWeeklyReportResult
import com.example.data.model.BusinessProject
import com.example.data.model.CareerItem
import com.example.data.model.DailyTask
import com.example.data.model.DeviceCalendarEvent
import com.example.data.model.FinanceRecord
import com.example.data.model.Goal
import com.example.data.model.Habit
import com.example.data.model.PeriodLog
import com.example.data.model.ProposedTask
import com.example.data.model.ReflectionEntry
import com.example.data.model.ReportSectionKind
import com.example.data.model.UserAccount
import com.example.data.model.UserPreferences
import com.example.data.model.VisionItem
import com.example.data.model.WellnessLog
import com.example.data.repository.DeviceCalendarRepository
import com.example.data.repository.HerEraAiService
import com.example.data.repository.HerEraRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

private const val TAG = "HerEraViewModel"

sealed interface DataLoadState<out T> {
    data object Loading : DataLoadState<Nothing>
    data class Success<T>(val data: T) : DataLoadState<T>
    data class Error(val message: String) : DataLoadState<Nothing>
}

data class HerEraDataSnapshot(
    val userAccount: UserAccount? = null,
    val preferences: UserPreferences = UserPreferences(),
    val goals: List<Goal> = emptyList(),
    val visions: List<VisionItem> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val tasks: List<DailyTask> = emptyList(),
    val periodLogs: List<PeriodLog> = emptyList(),
    val wellnessLogs: List<WellnessLog> = emptyList(),
    val careerItems: List<CareerItem> = emptyList(),
    val financeRecords: List<FinanceRecord> = emptyList(),
    val projects: List<BusinessProject> = emptyList(),
    val reflections: List<ReflectionEntry> = emptyList(),
    val aiMessages: List<AiMessage> = emptyList()
)

data class HerEraUiExtras(
    val onboardingBusy: Boolean = false,
    val aiBusy: Boolean = false,
    val dailyNote: AiRomanticiseResult? = null,
    val goalBreakdown: AiGoalBreakdownResult? = null,
    val breakdownTargetGoalId: String? = null,
    val visionPlan: Pair<VisionItem, AiGoalBreakdownResult>? = null,
    val dayPlan: AiDayPlanResult? = null,
    val romanticiseResult: AiRomanticiseResult? = null,
    val weeklyReport: AiWeeklyReportResult? = null,
    val cycleTips: AiCycleWellnessResult? = null,
    val careerLesson: AiCareerLessonResult? = null,
    val lessonEvaluation: AiEvaluationResult? = null,
    val pendingProposalMsgId: String? = null,
    val pendingProposalTasks: List<ProposedTask> = emptyList(),
    val calendarEvents: List<DeviceCalendarEvent> = emptyList(),
    val calendarConnected: Boolean = false,
    val calendarBusy: Boolean = false,
    val monthlyReports: Map<String, AiMonthlySectionReport> = emptyMap(),
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

class HerEraViewModel(
    private val repo: HerEraRepository,
    private val aiService: HerEraAiService,
    private val calendarRepo: DeviceCalendarRepository,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _extras = MutableStateFlow(HerEraUiExtras())
    val extras: StateFlow<HerEraUiExtras> = _extras.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureUserInitialized(initialDisplayName).onFailure { err ->
                _extras.update { it.copy(errorBanner = err.localizedMessage ?: "Failed to initialize account") }
            }
        }
    }

    private fun <T> Flow<T>.unwrapFirestore(label: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        throw root
    }

    private val coreStreams: Flow<HerEraDataSnapshot> = combine(
        repo.observeUserAccount(currentUserId).unwrapFirestore("userAccount"),
        repo.observePreferences(currentUserId).unwrapFirestore("preferences"),
        repo.observeGoals(currentUserId).unwrapFirestore("goals"),
        repo.observeVisions(currentUserId).unwrapFirestore("visions"),
        repo.observeHabits(currentUserId).unwrapFirestore("habits")
    ) { account, prefs, goals, visions, habits ->
        HerEraDataSnapshot(
            userAccount = account,
            preferences = prefs ?: UserPreferences(ownerId = currentUserId),
            goals = goals,
            visions = visions,
            habits = habits
        )
    }

    private val activityStreams = combine(
        repo.observeTasks(currentUserId).unwrapFirestore("tasks"),
        repo.observePeriodLogs(currentUserId).unwrapFirestore("periodLogs"),
        repo.observeWellnessLogs(currentUserId).unwrapFirestore("wellnessLogs"),
        repo.observeCareerItems(currentUserId).unwrapFirestore("careerItems"),
        repo.observeFinanceRecords(currentUserId).unwrapFirestore("financeRecords")
    ) { tasks, periodLogs, wellness, career, finance ->
        listOf(tasks, periodLogs, wellness, career, finance)
    }

    private val journalStreams = combine(
        repo.observeProjects(currentUserId).unwrapFirestore("projects"),
        repo.observeReflections(currentUserId).unwrapFirestore("reflections"),
        repo.observeAiMessages(currentUserId).unwrapFirestore("aiMessages")
    ) { projects, reflections, aiMessages ->
        Triple(projects, reflections, aiMessages)
    }

    @Suppress("UNCHECKED_CAST")
    val dataState: StateFlow<DataLoadState<HerEraDataSnapshot>> = combine(
        coreStreams,
        activityStreams,
        journalStreams
    ) { core, act, jrn ->
        val tasks = (act[0] as List<DailyTask>).sortedWith(compareBy({ it.date }, { it.startTime }))
        val periodLogs = (act[1] as List<PeriodLog>).sortedByDescending { it.date }
        val wellnessLogs = (act[2] as List<WellnessLog>).sortedByDescending { it.date }
        val careerItems = act[3] as List<CareerItem>
        val financeRecords = (act[4] as List<FinanceRecord>).sortedByDescending { it.date }
        core.copy(
            tasks = tasks,
            periodLogs = periodLogs,
            wellnessLogs = wellnessLogs,
            careerItems = careerItems,
            financeRecords = financeRecords,
            projects = jrn.first,
            reflections = jrn.second.sortedByDescending { it.date },
            aiMessages = jrn.third.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        )
    }
        .map<HerEraDataSnapshot, DataLoadState<HerEraDataSnapshot>> { DataLoadState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Stream error", rootError)
            emit(DataLoadState.Error(rootError.localizedMessage ?: "Failed to load sanctuary data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DataLoadState.Loading
        )

    fun dismissBanners() {
        _extras.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun showStatusMessage(message: String) {
        _extras.update { it.copy(statusBanner = message, errorBanner = null) }
    }

    fun showErrorMessage(message: String) {
        _extras.update { it.copy(errorBanner = message) }
    }

    private fun runMutation(successMessage: String? = null, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            block()
                .onSuccess {
                    if (successMessage != null) {
                        _extras.update { it.copy(statusBanner = successMessage, errorBanner = null) }
                    }
                }
                .onFailure { e ->
                    _extras.update { it.copy(errorBanner = e.localizedMessage ?: "Action could not be completed.") }
                }
        }
    }

    fun completeOnboarding(
        preferredName: String,
        wakeUpTime: String,
        bedtimeTarget: String,
        sleepHoursTarget: Double,
        morningIntention: String,
        includeStarterPack: Boolean
    ) {
        viewModelScope.launch {
            _extras.update { it.copy(onboardingBusy = true, errorBanner = null) }
            repo.completeOnboarding(
                preferredName, wakeUpTime, bedtimeTarget, sleepHoursTarget, morningIntention, includeStarterPack
            ).onFailure { e ->
                _extras.update { it.copy(errorBanner = e.localizedMessage ?: "Failed to save onboarding") }
            }
            _extras.update { it.copy(onboardingBusy = false) }
        }
    }

    fun updatePreferences(prefs: UserPreferences, message: String? = null) =
        runMutation(message) { repo.savePreferences(prefs) }

    fun importSampleStarterPack() =
        runMutation("Sample starter pack added.") { repo.importSampleStarterPack() }

    // --- Goals ---
    fun createGoal(goal: Goal) = runMutation("Goal created.") { repo.createGoal(goal) }

    fun updateGoal(goalId: String, updates: Map<String, Any>) =
        runMutation { repo.updateGoal(goalId, updates) }

    fun toggleGoalMilestone(goal: Goal, index: Int) {
        val nextDone = goal.milestones.indices.map { idx ->
            val current = goal.milestoneDone.getOrNull(idx) ?: false
            if (idx == index) !current else current
        }
        val completedCount = nextDone.count { it }
        val pct = if (goal.milestones.isNotEmpty()) {
            (completedCount.toDouble() / goal.milestones.size.toDouble()) * goal.targetValue
        } else goal.currentValue
        val nextStatus = if (goal.milestones.isNotEmpty() && completedCount == goal.milestones.size) "achieved" else "in_progress"
        runMutation {
            repo.updateGoal(
                goal.id,
                mapOf(
                    "milestoneDone" to nextDone,
                    "currentValue" to pct,
                    "status" to nextStatus
                )
            )
        }
    }

    fun deleteGoal(goalId: String) = runMutation { repo.deleteDocument("goals", goalId) }

    // --- Vision Board ---
    fun createVision(vision: VisionItem) = runMutation("Vision added.") { repo.createVision(vision) }

    fun updateVision(visionId: String, updates: Map<String, Any>) =
        runMutation { repo.updateVision(visionId, updates) }

    fun deleteVision(visionId: String) = runMutation { repo.deleteDocument("visionItems", visionId) }

    fun convertVisionPlanToGoal(vision: VisionItem, plan: AiGoalBreakdownResult) {
        viewModelScope.launch {
            repo.createGoal(
                Goal(
                    title = plan.yearlyTarget.ifBlank { vision.title },
                    description = plan.coachingNote.ifBlank { vision.description },
                    category = "personal_development",
                    horizon = "yearly",
                    year = 2026,
                    startingValue = 0.0,
                    targetValue = plan.quarterlyMilestones.size.coerceAtLeast(1).toDouble(),
                    currentValue = 0.0,
                    unit = "milestones",
                    targetDate = vision.targetDate.ifBlank { "2026-12-31" },
                    priority = "important",
                    status = "in_progress",
                    milestones = plan.quarterlyMilestones,
                    milestoneDone = plan.quarterlyMilestones.map { false },
                    visionId = vision.id
                )
            ).onSuccess { goalId ->
                repo.updateVision(vision.id, mapOf("linkedGoalId" to goalId, "status" to "in_motion"))
                _extras.update { it.copy(visionPlan = null, statusBanner = "Linked yearly goal created.") }
            }.onFailure { e ->
                _extras.update { it.copy(errorBanner = e.localizedMessage ?: "Failed to create goal") }
            }
        }
    }

    fun dismissVisionPlan() {
        _extras.update { it.copy(visionPlan = null) }
    }

    // --- Habits ---
    fun createHabit(habit: Habit) = runMutation("Habit added.") { repo.createHabit(habit) }

    fun toggleHabitToday(habit: Habit) {
        toggleHabitDate(habit, HerEraRepository.todayDateStr())
    }

    fun toggleHabitDate(habit: Habit, dateStr: String) {
        val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return
        if (parsed.isAfter(LocalDate.now())) return
        val updatedDates = if (dateStr in habit.completedDates) {
            habit.completedDates - dateStr
        } else {
            (habit.completedDates + dateStr).distinct().sorted().takeLast(400)
        }
        val current = HerEraRepository.computeHabitStreak(updatedDates, habit.restDays)
        val longest = maxOf(habit.longestStreak, current)
        runMutation {
            repo.updateHabit(
                habit.id,
                mapOf(
                    "completedDates" to updatedDates,
                    "currentStreak" to current,
                    "longestStreak" to longest
                )
            )
        }
    }

    fun deleteHabit(habitId: String) = runMutation { repo.deleteDocument("habits", habitId) }

    // --- Tasks ---
    fun createTask(task: DailyTask) = runMutation("Time block scheduled.") { repo.createTask(task) }

    fun updateTask(taskId: String, updates: Map<String, Any>) =
        runMutation { repo.updateTask(taskId, updates) }

    fun postponeTask(taskId: String, newStartTime: String, reason: String) {
        viewModelScope.launch {
            repo.updateTask(taskId, mapOf("startTime" to newStartTime))
                .onSuccess {
                    repo.updateTask(
                        taskId,
                        mapOf("status" to "postponed", "missedReason" to reason)
                    ).onSuccess {
                        _extras.update { it.copy(statusBanner = "Task postponed to $newStartTime.") }
                    }.onFailure { e ->
                        _extras.update { it.copy(errorBanner = e.localizedMessage ?: "Failed to update task status") }
                    }
                }
                .onFailure { e ->
                    _extras.update { it.copy(errorBanner = e.localizedMessage ?: "Failed to reschedule task") }
                }
        }
    }

    fun deleteTask(taskId: String) = runMutation { repo.deleteDocument("tasks", taskId) }

    // --- Private Period & Wellness ---
    fun upsertPeriodLog(log: PeriodLog) =
        runMutation("Private cycle log saved.") { repo.upsertPeriodLog(log) }

    fun deletePeriodLog(logId: String) = runMutation { repo.deleteDocument("periodLogs", logId) }

    fun upsertWellnessLog(log: WellnessLog) =
        runMutation("Wellness check-in saved.") { repo.upsertWellnessLog(log) }

    // --- Career, Finance, Business, Reflections ---
    fun createCareerItem(item: CareerItem) = runMutation("Career item saved.") { repo.createCareerItem(item) }

    fun updateCareerItem(itemId: String, updates: Map<String, Any>) =
        runMutation { repo.updateCareerItem(itemId, updates) }

    fun deleteCareerItem(itemId: String) = runMutation { repo.deleteDocument("careerItems", itemId) }

    fun createFinanceRecord(record: FinanceRecord) =
        runMutation("Finance record saved.") { repo.createFinanceRecord(record) }

    fun deleteFinanceRecord(recordId: String) =
        runMutation { repo.deleteDocument("financeRecords", recordId) }

    fun createProject(project: BusinessProject) =
        runMutation("Venture created.") { repo.createProject(project) }

    fun updateProject(projectId: String, updates: Map<String, Any>) =
        runMutation { repo.updateProject(projectId, updates) }

    fun deleteProject(projectId: String) = runMutation { repo.deleteDocument("projects", projectId) }

    fun upsertReflection(entry: ReflectionEntry) =
        runMutation("Evening reflection saved.") { repo.upsertReflection(entry) }

    // --- AI Actions ---
    private suspend fun <T> runAiCall(
        onSuccess: (T) -> Unit,
        block: suspend () -> T
    ) {
        _extras.update { it.copy(aiBusy = true, errorBanner = null) }
        try {
            val result = block()
            onSuccess(result)
        } catch (e: TimeoutCancellationException) {
            _extras.update { it.copy(errorBanner = "AI request timed out. Please try again.") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI call failed", e)
            _extras.update { it.copy(errorBanner = e.localizedMessage ?: "AI service error.") }
        } finally {
            _extras.update { it.copy(aiBusy = false) }
        }
    }

    fun generateDailyNote(mood: String = "poised", focus: String = "") {
        viewModelScope.launch {
            val hour = LocalTime.now().hour
            val tod = if (hour < 12) "morning" else if (hour < 17) "afternoon" else "evening"
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(dailyNote = res) } }
            ) {
                aiService.romanticiseDay(mood = mood, timeOfDay = tod, focus = focus)
            }
        }
    }

    fun requestGoalBreakdown(goal: Goal) {
        viewModelScope.launch {
            runAiCall(
                onSuccess = { res ->
                    _extras.update { it.copy(goalBreakdown = res, breakdownTargetGoalId = goal.id) }
                }
            ) {
                aiService.breakdownGoal(goal.title, goal.description, goal.targetDate)
            }
        }
    }

    fun dismissGoalBreakdown() {
        _extras.update { it.copy(goalBreakdown = null, breakdownTargetGoalId = null) }
    }

    fun requestVisionBreakdown(vision: VisionItem) {
        viewModelScope.launch {
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(visionPlan = vision to res) } }
            ) {
                aiService.breakdownGoal(vision.title, vision.description, vision.targetDate)
            }
        }
    }

    fun requestAiDayPlan(snapshot: HerEraDataSnapshot) {
        viewModelScope.launch {
            val latestWell = snapshot.wellnessLogs.firstOrNull()
            val ctx = JSONObject().apply {
                put("preferredName", snapshot.preferences.preferredName)
                put("wakeUpTime", snapshot.preferences.wakeUpTime)
                put("sleepHours", latestWell?.sleepHours ?: snapshot.preferences.sleepHoursTarget)
                put("energyLevel", latestWell?.energyLevel ?: 7)
                put("goals", JSONArray(snapshot.goals.take(6).map { it.title }))
                put("pendingTasks", JSONArray(snapshot.tasks.filter { it.status == "pending" }.take(6).map { it.title }))
            }.toString()
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(dayPlan = res) } }
            ) {
                aiService.planDay(ctx)
            }
        }
    }

    fun approveDayPlan(plan: AiDayPlanResult, date: String) {
        viewModelScope.launch {
            plan.scheduleBlocks.forEach { block ->
                repo.createTask(
                    DailyTask(
                        title = block.title,
                        date = date,
                        startTime = block.startTime,
                        durationMinutes = block.durationMinutes,
                        category = block.category,
                        priority = block.priority
                    )
                )
            }
            _extras.update { it.copy(dayPlan = null, statusBanner = "Daily plan added to your schedule.") }
        }
    }

    fun dismissDayPlan() {
        _extras.update { it.copy(dayPlan = null) }
    }

    fun evaluateTaskSubmission(task: DailyTask, submission: String) {
        viewModelScope.launch {
            runAiCall(
                onSuccess = { eval ->
                    val summary = "${eval.feedback} Next: ${eval.nextStep}".take(800)
                    viewModelScope.launch {
                        repo.updateTask(
                            task.id,
                            mapOf(
                                "status" to if (eval.verifiedMeaningfulProgress) "completed" else task.status,
                                "verificationType" to "ai_evaluated",
                                "proofNote" to submission.take(800),
                                "aiEvaluation" to summary
                            )
                        )
                        _extras.update { it.copy(statusBanner = "AI accountability review saved.") }
                    }
                }
            ) {
                aiService.evaluateWork(task.title, submission, "accountability")
            }
        }
    }

    fun sendAgentMessage(prompt: String, snapshot: HerEraDataSnapshot) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repo.createAiMessage(role = "user", content = clean)

            val historyJson = JSONArray(
                snapshot.aiMessages.takeLast(8).map { m ->
                    JSONObject().apply {
                        put("role", m.role)
                        put("content", m.content)
                    }
                }
            ).toString()

            val today = HerEraRepository.todayDateStr()
            val ctxJson = JSONObject().apply {
                put("preferredName", snapshot.preferences.preferredName)
                put("wakeUpTime", snapshot.preferences.wakeUpTime)
                put("sleepHoursTarget", snapshot.preferences.sleepHoursTarget)
                put("today", today)
                put("activeGoals", JSONArray(snapshot.goals.take(8).map {
                    JSONObject().apply {
                        put("title", it.title)
                        put("status", it.status)
                        put("currentValue", it.currentValue)
                        put("targetValue", it.targetValue)
                    }
                }))
                put("habits", JSONArray(snapshot.habits.map {
                    JSONObject().apply {
                        put("title", it.title)
                        put("currentStreak", it.currentStreak)
                        put("doneToday", today in it.completedDates)
                    }
                }))
                put("todayTasks", JSONArray(snapshot.tasks.filter { it.date == today }.map {
                    JSONObject().apply {
                        put("title", it.title)
                        put("startTime", it.startTime)
                        put("status", it.status)
                        put("verificationType", it.verificationType)
                    }
                }))
            }.toString()

            runAiCall(
                onSuccess = { res ->
                    viewModelScope.launch {
                        val content = if (res.encouragementQuote.isNotBlank()) {
                            "${res.reply}\n\n\"${res.encouragementQuote}\""
                        } else res.reply
                        val hasProposal = res.requiresApproval && res.proposedTasks.isNotEmpty()
                        val msgResult = repo.createAiMessage(
                            role = "assistant",
                            content = content,
                            proposedActionSummary = res.proposedActionSummary,
                            actionStatus = if (hasProposal) "pending_approval" else "none"
                        )
                        if (hasProposal) {
                            _extras.update {
                                it.copy(
                                    pendingProposalMsgId = msgResult.getOrNull(),
                                    pendingProposalTasks = res.proposedTasks
                                )
                            }
                        }
                    }
                }
            ) {
                aiService.chat(clean, historyJson, ctxJson)
            }
        }
    }

    fun approveAgentProposal() {
        val msgId = _extras.value.pendingProposalMsgId
        val proposed = _extras.value.pendingProposalTasks
        val today = HerEraRepository.todayDateStr()
        viewModelScope.launch {
            proposed.forEach { t ->
                repo.createTask(
                    DailyTask(
                        title = t.title,
                        date = today,
                        startTime = t.startTime,
                        durationMinutes = t.durationMinutes,
                        category = t.category,
                        priority = t.priority
                    )
                )
            }
            if (!msgId.isNullOrBlank()) {
                repo.updateAiMessageStatus(msgId, "approved")
            }
            _extras.update {
                it.copy(
                    pendingProposalMsgId = null,
                    pendingProposalTasks = emptyList(),
                    statusBanner = "Approved tasks added to today's schedule."
                )
            }
        }
    }

    fun declineAgentProposal() {
        val msgId = _extras.value.pendingProposalMsgId
        viewModelScope.launch {
            if (!msgId.isNullOrBlank()) {
                repo.updateAiMessageStatus(msgId, "declined")
            }
            _extras.update {
                it.copy(pendingProposalMsgId = null, pendingProposalTasks = emptyList())
            }
        }
    }

    fun generateCycleWellness(phase: String, symptoms: List<String>, energyLevel: Int) {
        viewModelScope.launch {
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(cycleTips = res) } }
            ) {
                aiService.cycleWellness(phase, symptoms, energyLevel)
            }
        }
    }

    fun generateCareerLesson(topic: String) {
        viewModelScope.launch {
            _extras.update { it.copy(lessonEvaluation = null) }
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(careerLesson = res) } }
            ) {
                aiService.careerLesson(topic, "intermediate")
            }
        }
    }

    fun evaluateCareerAnswer(lessonTitle: String, answer: String) {
        viewModelScope.launch {
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(lessonEvaluation = res) } }
            ) {
                aiService.evaluateWork(lessonTitle, answer, "coding_lesson")
            }
        }
    }

    fun generateRomanticise(mood: String) {
        viewModelScope.launch {
            val hour = LocalTime.now().hour
            val tod = if (hour < 12) "morning" else if (hour < 17) "afternoon" else "evening"
            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(romanticiseResult = res) } }
            ) {
                aiService.romanticiseDay(mood = mood, timeOfDay = tod)
            }
        }
    }

    fun generateWeeklyReport(snapshot: HerEraDataSnapshot) {
        viewModelScope.launch {
            val completed = snapshot.tasks.count { it.status == "completed" }
            val missed = snapshot.tasks.count { it.status == "missed" }
            val postponed = snapshot.tasks.count { it.status == "postponed" }
            val rate = if (snapshot.tasks.isNotEmpty()) ((completed * 100.0) / snapshot.tasks.size).toInt() else 0
            val learningMin = snapshot.tasks.filter {
                it.status == "completed" && it.category.contains("career", ignoreCase = true)
            }.sumOf { if (it.actualMinutes > 0) it.actualMinutes else it.durationMinutes }
            val workouts = snapshot.wellnessLogs.count { it.workoutMinutes > 0 }

            val stats = JSONObject().apply {
                put("completed", completed)
                put("missed", missed)
                put("postponed", postponed)
                put("rate", rate)
                put("learningHours", String.format("%.1f", learningMin / 60.0))
                put("workouts", workouts)
                put("goalsCount", snapshot.goals.size)
                put("habitsCount", snapshot.habits.size)
                put("missedReasons", JSONArray(snapshot.tasks.mapNotNull { it.missedReason.takeIf { r -> r.isNotBlank() } }))
                put("financeCount", snapshot.financeRecords.size)
            }.toString()

            runAiCall(
                onSuccess = { res -> _extras.update { it.copy(weeklyReport = res) } }
            ) {
                aiService.weeklyReport(stats)
            }
        }
    }

    fun generateMonthlySectionReport(
        section: ReportSectionKind,
        monthStr: String,
        snapshot: HerEraDataSnapshot
    ) {
        viewModelScope.launch {
            val reportData = SectionReportEngine.buildSectionReportData(section, monthStr, snapshot)
            val metricsJson = SectionReportEngine.toMetricsJson(reportData)
            runAiCall(
                onSuccess = { res ->
                    val key = "${section.name}_$monthStr"
                    _extras.update {
                        it.copy(
                            monthlyReports = it.monthlyReports + (key to res),
                            statusBanner = "Monthly analysis ready for ${section.title} ($monthStr)."
                        )
                    }
                }
            ) {
                aiService.monthlySectionReport(section, monthStr, metricsJson)
            }
        }
    }

    // --- Device Calendar ---
    fun loadCalendarEvents() {
        viewModelScope.launch {
            _extras.update { it.copy(calendarBusy = true, errorBanner = null) }
            calendarRepo.loadUpcomingEvents()
                .onSuccess { events ->
                    _extras.update {
                        it.copy(
                            calendarEvents = events,
                            calendarConnected = true,
                            calendarBusy = false
                        )
                    }
                }
                .onFailure { e ->
                    _extras.update {
                        it.copy(
                            calendarBusy = false,
                            errorBanner = e.localizedMessage ?: "Failed to read calendar events"
                        )
                    }
                }
        }
    }

    fun createCalendarEvent(title: String, startMillis: Long, endMillis: Long, description: String) {
        viewModelScope.launch {
            _extras.update { it.copy(calendarBusy = true, errorBanner = null) }
            calendarRepo.insertEvent(title, startMillis, endMillis, description)
                .onSuccess {
                    _extras.update { it.copy(statusBanner = "Event created on your primary calendar.") }
                    loadCalendarEvents()
                }
                .onFailure { e ->
                    _extras.update {
                        it.copy(
                            calendarBusy = false,
                            errorBanner = e.localizedMessage ?: "Failed to create calendar event"
                        )
                    }
                }
        }
    }
}
