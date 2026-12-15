package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AiMessage
import com.example.data.model.BusinessProject
import com.example.data.model.CareerItem
import com.example.data.model.DEFAULT_DASHBOARD_WIDGETS
import com.example.data.model.DEFAULT_MORNING_CHECKLIST
import com.example.data.model.DailyTask
import com.example.data.model.FinanceRecord
import com.example.data.model.Goal
import com.example.data.model.Habit
import com.example.data.model.PeriodLog
import com.example.data.model.ReflectionEntry
import com.example.data.model.UserAccount
import com.example.data.model.UserPreferences
import com.example.data.model.VisionItem
import com.example.data.model.WellnessLog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class HerEraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun clamp(value: String?, max: Int): String =
        (value ?: "").trim().take(max)

    private fun <T> observeSubcollection(
        userId: String,
        sub: String,
        maxRows: Long,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId && uid.isNotBlank()) { "Authenticated UID mismatch." }
        val path = "users/$uid/$sub"
        emitAll(
            db.collection("users").document(uid).collection(sub)
                .whereEqualTo("ownerId", uid)
                .limit(maxRows)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId && uid.isNotBlank()) { "Authenticated UID mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferences?> = flow {
        val uid = requireUserId()
        check(uid == userId && uid.isNotBlank()) { "Authenticated UID mismatch." }
        val path = "users/$uid/preferences/settings"
        emitAll(
            db.collection("users").document(uid)
                .collection("preferences").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(userId: String): Flow<List<Goal>> =
        observeSubcollection(userId, "goals", 50L, Goal::class.java)

    fun observeVisions(userId: String): Flow<List<VisionItem>> =
        observeSubcollection(userId, "visionItems", 40L, VisionItem::class.java)

    fun observeHabits(userId: String): Flow<List<Habit>> =
        observeSubcollection(userId, "habits", 40L, Habit::class.java)

    fun observeTasks(userId: String): Flow<List<DailyTask>> =
        observeSubcollection(userId, "tasks", 80L, DailyTask::class.java)

    fun observePeriodLogs(userId: String): Flow<List<PeriodLog>> =
        observeSubcollection(userId, "periodLogs", 90L, PeriodLog::class.java)

    fun observeWellnessLogs(userId: String): Flow<List<WellnessLog>> =
        observeSubcollection(userId, "wellnessLogs", 60L, WellnessLog::class.java)

    fun observeCareerItems(userId: String): Flow<List<CareerItem>> =
        observeSubcollection(userId, "careerItems", 60L, CareerItem::class.java)

    fun observeFinanceRecords(userId: String): Flow<List<FinanceRecord>> =
        observeSubcollection(userId, "financeRecords", 80L, FinanceRecord::class.java)

    fun observeProjects(userId: String): Flow<List<BusinessProject>> =
        observeSubcollection(userId, "projects", 40L, BusinessProject::class.java)

    fun observeReflections(userId: String): Flow<List<ReflectionEntry>> =
        observeSubcollection(userId, "reflections", 60L, ReflectionEntry::class.java)

    fun observeAiMessages(userId: String): Flow<List<AiMessage>> =
        observeSubcollection(userId, "aiMessages", 50L, AiMessage::class.java)

    suspend fun ensureUserInitialized(displayName: String): Result<Boolean> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            val onboarded = if (!snap.exists()) {
                val safeName = clamp(displayName, 100).ifBlank { "Beautiful Soul" }
                userRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "displayName" to safeName,
                        "onboardingCompleted" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                false
            } else {
                snap.getBoolean("onboardingCompleted") ?: false
            }

            val prefRef = userRef.collection("preferences").document("settings")
            path = prefRef.path
            val prefSnap = prefRef.get().await()
            if (!prefSnap.exists()) {
                val first = displayName.trim().split(" ").firstOrNull().orEmpty()
                savePreferences(
                    UserPreferences(
                        ownerId = uid,
                        preferredName = clamp(first, 80).ifBlank { "Beautiful" }
                    )
                ).getOrThrow()
            }
            Result.success(onboarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        preferredName: String,
        wakeUpTime: String,
        bedtimeTarget: String,
        sleepHoursTarget: Double,
        morningIntention: String,
        includeStarterPack: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = clamp(preferredName, 80).ifBlank { "Beautiful" }
            savePreferences(
                UserPreferences(
                    ownerId = uid,
                    preferredName = cleanName,
                    wakeUpTime = validTime(wakeUpTime, "05:00"),
                    bedtimeTarget = validTime(bedtimeTarget, "22:00"),
                    sleepHoursTarget = sleepHoursTarget.coerceIn(4.0, 12.0),
                    morningIntention = clamp(morningIntention, 240)
                )
            ).getOrThrow()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (includeStarterPack) {
                importSampleStarterPack().getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(prefs: UserPreferences): Result<Unit> {
        var path = "users/unauthenticated/preferences/settings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("preferences").document("settings")
            path = ref.path
            val existing = ref.get().await()
            val base = mapOf(
                "ownerId" to uid,
                "preferredName" to clamp(prefs.preferredName, 80).ifBlank { "Beautiful" },
                "wakeUpTime" to validTime(prefs.wakeUpTime, "05:00"),
                "bedtimeTarget" to validTime(prefs.bedtimeTarget, "22:00"),
                "sleepHoursTarget" to prefs.sleepHoursTarget.coerceIn(4.0, 12.0),
                "alarmSound" to if (prefs.alarmSound in listOf("champagne_chime", "morning_harp", "soft_piano", "sunrise_bell")) prefs.alarmSound else "champagne_chime",
                "morningIntention" to clamp(prefs.morningIntention, 240),
                "darkMode" to prefs.darkMode,
                "quietHoursStart" to validTime(prefs.quietHoursStart, "22:30"),
                "quietHoursEnd" to validTime(prefs.quietHoursEnd, "05:00"),
                "notificationsEnabled" to prefs.notificationsEnabled,
                "dashboardWidgets" to prefs.dashboardWidgets.ifEmpty { DEFAULT_DASHBOARD_WIDGETS }.take(12).map { clamp(it, 40) },
                "morningChecklist" to prefs.morningChecklist.ifEmpty { DEFAULT_MORNING_CHECKLIST }.take(20).map { clamp(it, 120) },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                ref.set(base + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(
                    mapOf(
                        "preferredName" to base["preferredName"],
                        "wakeUpTime" to base["wakeUpTime"],
                        "bedtimeTarget" to base["bedtimeTarget"],
                        "sleepHoursTarget" to base["sleepHoursTarget"],
                        "alarmSound" to base["alarmSound"],
                        "morningIntention" to base["morningIntention"],
                        "darkMode" to base["darkMode"],
                        "quietHoursStart" to base["quietHoursStart"],
                        "quietHoursEnd" to base["quietHoursEnd"],
                        "notificationsEnabled" to base["notificationsEnabled"],
                        "dashboardWidgets" to base["dashboardWidgets"],
                        "morningChecklist" to base["morningChecklist"],
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGoal(goal: Goal): Result<String> {
        var path = "users/unauthenticated/goals"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("goals").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to clamp(goal.title, 160).ifBlank { throw IllegalArgumentException("Goal title required") },
                "description" to clamp(goal.description, 600),
                "category" to goal.category,
                "horizon" to if (goal.horizon in listOf("yearly", "quarterly", "monthly", "weekly")) goal.horizon else "yearly",
                "year" to goal.year.coerceIn(2020, 2100),
                "startingValue" to goal.startingValue,
                "targetValue" to goal.targetValue,
                "currentValue" to goal.currentValue,
                "unit" to clamp(goal.unit, 32),
                "targetDate" to clamp(goal.targetDate, 20),
                "priority" to if (goal.priority in listOf("critical", "important", "normal", "optional")) goal.priority else "important",
                "status" to if (goal.status in listOf("not_started", "in_progress", "falling_behind", "paused", "achieved", "cancelled")) goal.status else "in_progress",
                "milestones" to goal.milestones.take(20).map { clamp(it, 140) },
                "milestoneDone" to goal.milestoneDone.take(20),
                "visionId" to goal.visionId.takeIf { it.isNotBlank() }?.let { clamp(it, 128) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoal(goalId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/goals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank()) { "Goal ID blank" }
            val ref = db.collection("users").document(uid).collection("goals").document(goalId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVision(vision: VisionItem): Result<String> {
        var path = "users/unauthenticated/visionItems"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("visionItems").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to clamp(vision.title, 140).ifBlank { throw IllegalArgumentException("Vision title required") },
                "description" to clamp(vision.description, 500),
                "category" to vision.category,
                "affirmation" to clamp(vision.affirmation, 240),
                "targetDate" to clamp(vision.targetDate, 20),
                "imageUrl" to clamp(vision.imageUrl, 1200),
                "linkedGoalId" to vision.linkedGoalId.takeIf { it.isNotBlank() }?.let { clamp(it, 128) },
                "progress" to vision.progress.coerceIn(0.0, 100.0),
                "status" to if (vision.status in listOf("dreaming", "in_motion", "manifested")) vision.status else "dreaming",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVision(visionId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/visionItems/$visionId"
        return try {
            val uid = requireUserId()
            require(visionId.isNotBlank()) { "Vision ID blank" }
            val ref = db.collection("users").document(uid).collection("visionItems").document(visionId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createHabit(habit: Habit): Result<String> {
        var path = "users/unauthenticated/habits"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("habits").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to clamp(habit.title, 120).ifBlank { throw IllegalArgumentException("Habit title required") },
                "category" to clamp(habit.category, 40).ifBlank { "Wellness" },
                "frequency" to if (habit.frequency in listOf("daily", "weekly")) habit.frequency else "daily",
                "targetDaysPerWeek" to habit.targetDaysPerWeek.coerceIn(1, 7),
                "reminderTime" to clamp(habit.reminderTime, 10),
                "targetDurationMinutes" to habit.targetDurationMinutes.coerceIn(1, 360),
                "startDate" to clamp(habit.startDate.ifBlank { todayDateStr() }, 20),
                "restDays" to habit.restDays.distinct().take(7),
                "completedDates" to habit.completedDates.takeLast(400),
                "currentStreak" to habit.currentStreak.coerceAtLeast(0),
                "longestStreak" to habit.longestStreak.coerceAtLeast(0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(habitId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/habits/$habitId"
        return try {
            val uid = requireUserId()
            require(habitId.isNotBlank()) { "Habit ID blank" }
            val ref = db.collection("users").document(uid).collection("habits").document(habitId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTask(task: DailyTask): Result<String> {
        var path = "users/unauthenticated/tasks"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to clamp(task.title, 180).ifBlank { throw IllegalArgumentException("Task title required") },
                "date" to validDate(task.date),
                "startTime" to validTime(task.startTime, "09:00"),
                "durationMinutes" to task.durationMinutes.coerceIn(5, 720),
                "actualMinutes" to task.actualMinutes.coerceIn(0, 720),
                "category" to clamp(task.category, 40).ifBlank { "Personal Development" },
                "priority" to if (task.priority in listOf("critical", "important", "normal", "optional")) task.priority else "normal",
                "status" to if (task.status in listOf("pending", "completed", "postponed", "missed")) task.status else "pending",
                "verificationType" to if (task.verificationType in listOf("none", "manual", "timer", "evidence", "calendar", "ai_evaluated")) task.verificationType else "none",
                "proofNote" to task.proofNote.takeIf { it.isNotBlank() }?.let { clamp(it, 800) },
                "aiEvaluation" to task.aiEvaluation.takeIf { it.isNotBlank() }?.let { clamp(it, 800) },
                "missedReason" to task.missedReason.takeIf { it.isNotBlank() }?.let { clamp(it, 300) },
                "calendarEventId" to task.calendarEventId.takeIf { it.isNotBlank() }?.let { clamp(it, 200) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(taskId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID blank" }
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPeriodLog(log: PeriodLog): Result<Unit> {
        var path = "users/unauthenticated/periodLogs"
        return try {
            val uid = requireUserId()
            val safeDate = validDate(log.date)
            val ref = db.collection("users").document(uid)
                .collection("periodLogs").document("period_$safeDate")
            path = ref.path
            val snap = ref.get().await()
            val payload = mapOf(
                "ownerId" to uid,
                "date" to safeDate,
                "isPeriodDay" to log.isPeriodDay,
                "bleedingIntensity" to if (log.bleedingIntensity in listOf("none", "spotting", "light", "medium", "heavy")) log.bleedingIntensity else "none",
                "energyLevel" to log.energyLevel.coerceIn(1, 10),
                "sleepQuality" to log.sleepQuality.coerceIn(1, 10),
                "mood" to clamp(log.mood, 60),
                "symptoms" to log.symptoms.take(20).map { clamp(it, 60) },
                "notes" to clamp(log.notes, 600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(
                    mapOf(
                        "isPeriodDay" to payload["isPeriodDay"],
                        "bleedingIntensity" to payload["bleedingIntensity"],
                        "energyLevel" to payload["energyLevel"],
                        "sleepQuality" to payload["sleepQuality"],
                        "mood" to payload["mood"],
                        "symptoms" to payload["symptoms"],
                        "notes" to payload["notes"],
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertWellnessLog(log: WellnessLog): Result<Unit> {
        var path = "users/unauthenticated/wellnessLogs"
        return try {
            val uid = requireUserId()
            val safeDate = validDate(log.date)
            val ref = db.collection("users").document(uid)
                .collection("wellnessLogs").document("well_$safeDate")
            path = ref.path
            val snap = ref.get().await()
            val payload = mapOf(
                "ownerId" to uid,
                "date" to safeDate,
                "weightKg" to log.weightKg.coerceIn(20.0, 350.0),
                "targetWeightKg" to log.targetWeightKg.coerceIn(20.0, 350.0),
                "workoutType" to clamp(log.workoutType, 80),
                "workoutMinutes" to log.workoutMinutes.coerceIn(0, 600),
                "steps" to log.steps.coerceIn(0, 100000),
                "waterLiters" to log.waterLiters.coerceIn(0.0, 12.0),
                "sleepHours" to log.sleepHours.coerceIn(0.0, 24.0),
                "energyLevel" to log.energyLevel.coerceIn(1, 10),
                "notes" to log.notes.takeIf { it.isNotBlank() }?.let { clamp(it, 400) },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            if (!snap.exists()) {
                ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "weightKg" to payload["weightKg"]!!,
                    "targetWeightKg" to payload["targetWeightKg"]!!,
                    "workoutType" to payload["workoutType"]!!,
                    "workoutMinutes" to payload["workoutMinutes"]!!,
                    "steps" to payload["steps"]!!,
                    "waterLiters" to payload["waterLiters"]!!,
                    "sleepHours" to payload["sleepHours"]!!,
                    "energyLevel" to payload["energyLevel"]!!,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                payload["notes"]?.let { updateMap["notes"] = it }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createCareerItem(item: CareerItem): Result<String> {
        var path = "users/unauthenticated/careerItems"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("careerItems").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "kind" to if (item.kind in listOf("skill", "application")) item.kind else "skill",
                "title" to clamp(item.title, 140).ifBlank { throw IllegalArgumentException("Career title required") },
                "company" to item.company.takeIf { it.isNotBlank() }?.let { clamp(it, 120) },
                "status" to clamp(item.status, 40).ifBlank { "Learning" },
                "progress" to item.progress.coerceIn(0, 100),
                "targetDate" to item.targetDate.takeIf { it.isNotBlank() }?.let { clamp(it, 20) },
                "jobLink" to item.jobLink.takeIf { it.isNotBlank() }?.let { clamp(it, 400) },
                "notes" to item.notes.takeIf { it.isNotBlank() }?.let { clamp(it, 600) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCareerItem(itemId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/careerItems/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Career ID blank" }
            val ref = db.collection("users").document(uid).collection("careerItems").document(itemId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createFinanceRecord(record: FinanceRecord): Result<String> {
        var path = "users/unauthenticated/financeRecords"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("financeRecords").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "kind" to if (record.kind in listOf("income", "expense", "investment", "goal")) record.kind else "expense",
                "title" to clamp(record.title, 140).ifBlank { throw IllegalArgumentException("Finance title required") },
                "category" to clamp(record.category, 60).ifBlank { "General" },
                "amount" to record.amount.coerceAtLeast(0.0),
                "targetAmount" to record.targetAmount.takeIf { it > 0.0 },
                "date" to validDate(record.date),
                "notes" to record.notes.takeIf { it.isNotBlank() }?.let { clamp(it, 400) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createProject(project: BusinessProject): Result<String> {
        var path = "users/unauthenticated/projects"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "name" to clamp(project.name, 140).ifBlank { throw IllegalArgumentException("Project name required") },
                "objective" to clamp(project.objective, 400),
                "status" to if (project.status in listOf("ideation", "active", "paused", "launched")) project.status else "active",
                "progress" to project.progress.coerceIn(0, 100),
                "revenueTarget" to project.revenueTarget.coerceAtLeast(0.0),
                "revenueActual" to project.revenueActual.coerceAtLeast(0.0),
                "expenses" to project.expenses.coerceAtLeast(0.0),
                "deadline" to clamp(project.deadline, 20),
                "nextAction" to clamp(project.nextAction, 240),
                "notes" to project.notes.takeIf { it.isNotBlank() }?.let { clamp(it, 600) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProject(projectId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            ref.update(updates + ("updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertReflection(entry: ReflectionEntry): Result<Unit> {
        var path = "users/unauthenticated/reflections"
        return try {
            val uid = requireUserId()
            val safeDate = validDate(entry.date)
            val ref = db.collection("users").document(uid)
                .collection("reflections").document("ref_$safeDate")
            path = ref.path
            val snap = ref.get().await()
            val payload = mapOf(
                "ownerId" to uid,
                "date" to safeDate,
                "topThreeDone" to entry.topThreeDone,
                "routineFollowed" to entry.routineFollowed,
                "exercised" to entry.exercised,
                "learnedSomething" to entry.learnedSomething,
                "financesManaged" to entry.financesManaged,
                "mood" to clamp(entry.mood, 60).ifBlank { "Peaceful" },
                "happyMoment" to clamp(entry.happyMoment, 600),
                "tomorrowImprovement" to clamp(entry.tomorrowImprovement, 600),
                "gratitudeNote" to clamp(entry.gratitudeNote, 600),
                "productivityScore" to entry.productivityScore.coerceIn(0, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(
                    mapOf(
                        "topThreeDone" to payload["topThreeDone"],
                        "routineFollowed" to payload["routineFollowed"],
                        "exercised" to payload["exercised"],
                        "learnedSomething" to payload["learnedSomething"],
                        "financesManaged" to payload["financesManaged"],
                        "mood" to payload["mood"],
                        "happyMoment" to payload["happyMoment"],
                        "tomorrowImprovement" to payload["tomorrowImprovement"],
                        "gratitudeNote" to payload["gratitudeNote"],
                        "productivityScore" to payload["productivityScore"],
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createAiMessage(
        role: String,
        content: String,
        proposedActionSummary: String = "",
        actionStatus: String = "none"
    ): Result<String> {
        var path = "users/unauthenticated/aiMessages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("aiMessages").document()
            path = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "role" to if (role in listOf("user", "assistant")) role else "assistant",
                "content" to clamp(content, 4000).ifBlank { "..." },
                "proposedActionSummary" to proposedActionSummary.takeIf { it.isNotBlank() }?.let { clamp(it, 400) },
                "actionStatus" to if (actionStatus in listOf("none", "pending_approval", "approved", "declined")) actionStatus else "none",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAiMessageStatus(messageId: String, actionStatus: String): Result<Unit> {
        var path = "users/unauthenticated/aiMessages/$messageId"
        return try {
            val uid = requireUserId()
            require(messageId.isNotBlank()) { "Message ID blank" }
            require(actionStatus in listOf("approved", "declined")) { "Invalid action status" }
            val ref = db.collection("users").document(uid).collection("aiMessages").document(messageId)
            path = ref.path
            ref.update(mapOf("actionStatus" to actionStatus)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(subcollection: String, docId: String): Result<Unit> {
        var path = "users/unauthenticated/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID blank" }
            val ref = db.collection("users").document(uid).collection(subcollection).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun importSampleStarterPack(): Result<Unit> {
        return try {
            val today = todayDateStr()
            createVision(
                VisionItem(
                    title = "Become an AI Engineer (₹1,00,000/mo)",
                    description = "Sample starter vision: Master Python, RAG, and AI agents with calm daily discipline.",
                    category = "dream_career",
                    affirmation = "I build remarkable systems with poise and steady focus.",
                    targetDate = "2026-12-31",
                    imageUrl = "preset:vision_career_engineer",
                    progress = 35.0,
                    status = "in_motion"
                )
            ).getOrThrow()
            createVision(
                VisionItem(
                    title = "Sunlit Minimalist Sanctuary",
                    description = "Sample starter vision: Create a serene, warm space that nurtures peace and creativity.",
                    category = "dream_home",
                    affirmation = "My environment reflects my clarity and self-respect.",
                    targetDate = "2027-06-01",
                    imageUrl = "preset:vision_dream_home",
                    progress = 20.0,
                    status = "dreaming"
                )
            ).getOrThrow()
            createGoal(
                Goal(
                    title = "AI Engineering & LLM Portfolio Mastery (Sample)",
                    description = "Complete Python, FastAPI, RAG, and 3 deployed AI agent projects.",
                    category = "career_learning",
                    horizon = "yearly",
                    year = 2026,
                    startingValue = 0.0,
                    targetValue = 12.0,
                    currentValue = 4.0,
                    unit = "modules",
                    targetDate = "2026-12-31",
                    priority = "critical",
                    status = "in_progress",
                    milestones = listOf("Python & FastAPI APIs", "Vector DBs & RAG", "Autonomous AI Agent", "Portfolio Launch"),
                    milestoneDone = listOf(true, false, false, false)
                )
            ).getOrThrow()
            createHabit(
                Habit(
                    title = "5:00 AM Mindful Wake-Up (Sample)",
                    category = "Morning Ritual",
                    frequency = "daily",
                    targetDaysPerWeek = 6,
                    reminderTime = "05:00",
                    targetDurationMinutes = 30,
                    startDate = today,
                    restDays = listOf(0)
                )
            ).getOrThrow()
            createHabit(
                Habit(
                    title = "2.5L Hydration & Pilates / Walk (Sample)",
                    category = "Fitness & Wellness",
                    frequency = "daily",
                    targetDaysPerWeek = 6,
                    reminderTime = "07:00",
                    targetDurationMinutes = 40,
                    startDate = today,
                    restDays = listOf(0)
                )
            ).getOrThrow()
            createTask(
                DailyTask(
                    title = "Deep Focus: Python & AI Agent Study Block (Sample)",
                    date = today,
                    startTime = "06:30",
                    durationMinutes = 60,
                    category = "Career & Learning",
                    priority = "critical",
                    status = "pending",
                    verificationType = "none"
                )
            ).getOrThrow()
            createTask(
                DailyTask(
                    title = "Evening Walk & Romanticise Reset (Sample)",
                    date = today,
                    startTime = "18:30",
                    durationMinutes = 35,
                    category = "Fitness & Wellness",
                    priority = "important",
                    status = "pending",
                    verificationType = "none"
                )
            ).getOrThrow()
            createCareerItem(
                CareerItem(
                    kind = "skill",
                    title = "Generative AI, LLMs & RAG Architecture (Sample)",
                    status = "In Progress",
                    progress = 40,
                    targetDate = "2026-12-31",
                    notes = "Focus on structured tool calling and vector retrieval."
                )
            ).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

        fun todayDateStr(): String =
            LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        fun validDate(raw: String?): String =
            if (raw != null && DATE_REGEX.matches(raw)) raw else todayDateStr()

        fun validTime(raw: String?, fallback: String): String =
            if (raw != null && TIME_REGEX.matches(raw)) raw else fallback

        fun computeHabitStreak(completedDates: List<String>, restDays: List<Int>): Int {
            val doneSet = completedDates.toSet()
            val restSet = restDays.toSet()
            var streak = 0
            var cursor = LocalDate.now()
            for (i in 0 until 365) {
                val str = cursor.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val wd = when (cursor.dayOfWeek) {
                    DayOfWeek.SUNDAY -> 0
                    DayOfWeek.MONDAY -> 1
                    DayOfWeek.TUESDAY -> 2
                    DayOfWeek.WEDNESDAY -> 3
                    DayOfWeek.THURSDAY -> 4
                    DayOfWeek.FRIDAY -> 5
                    DayOfWeek.SATURDAY -> 6
                }
                if (str in doneSet) {
                    streak += 1
                } else if (wd in restSet) {
                    // Scheduled rest day does not break streak
                } else if (i == 0) {
                    // Today not checked in yet — do not wipe prior streak until day passes
                } else {
                    break
                }
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        fun plannedSleepHours(wakeUpTime: String, bedtimeTarget: String): Double {
            val w = validTime(wakeUpTime, "05:00").split(":")
            val b = validTime(bedtimeTarget, "22:00").split(":")
            val wMin = (w[0].toIntOrNull() ?: 5) * 60 + (w[1].toIntOrNull() ?: 0)
            val bMin = (b[0].toIntOrNull() ?: 22) * 60 + (b[1].toIntOrNull() ?: 0)
            val diff = if (wMin >= bMin) wMin - bMin else (24 * 60 - bMin) + wMin
            return ((diff / 60.0) * 10.0).roundToInt() / 10.0
        }
    }
}
