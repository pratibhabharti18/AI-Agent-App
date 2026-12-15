package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class ActiveRoute(val label: String, val isPrimaryTab: Boolean) {
    HOME("Home", true),
    GOALS("My Goals", true),
    VISION("My Vision", true),
    HABITS("My Habits", true),
    AGENT("AI Agent", true),
    SCHEDULE("Daily Planner", false),
    WAKEUP("5 AM Wake-Up", false),
    PERIOD("Private Cycle", false),
    FITNESS("Fitness", false),
    CAREER("Career Lab", false),
    FINANCE("Finance", false),
    BUSINESS("Business", false),
    JOURNAL("Night Review", false),
    ANALYTICS("Analytics", false),
    CALENDAR("Calendar Sync", false),
    SETTINGS("Settings", false),
}

enum class LifeCategory(val id: String, val label: String) {
    CAREER_LEARNING("career_learning", "Career & Learning"),
    FITNESS_WELLNESS("fitness_wellness", "Fitness & Wellness"),
    FINANCIAL_GROWTH("financial_growth", "Financial Growth"),
    PERSONAL_DEVELOPMENT("personal_development", "Personal Development"),
    BUSINESS_PROJECTS("business_projects", "Business & Projects"),
    OFFICE_WORK("office_work", "Office Work"),
    PERSONAL_SOCIAL("personal_social", "Personal & Social"),
    MENTAL_WELLNESS("mental_wellness", "Mental Wellness");

    companion object {
        fun fromId(raw: String?): LifeCategory =
            entries.firstOrNull { it.id == raw } ?: CAREER_LEARNING
    }
}

enum class VisionCategory(val id: String, val label: String) {
    DREAM_CAREER("dream_career", "Dream Career"),
    FINANCIAL_FREEDOM("financial_freedom", "Financial Freedom"),
    DREAM_HOME("dream_home", "Dream Home"),
    TRAVEL("travel", "Travel & Experiences"),
    FITNESS_BODY("fitness_body", "Fitness & Body"),
    BEAUTY_STYLE("beauty_style", "Beauty & Style"),
    RELATIONSHIPS_SOCIAL("relationships_social", "Relationships"),
    PERSONAL_GROWTH("personal_growth", "Personal Growth"),
    BUSINESS_ENTREPRENEURSHIP("business_entrepreneurship", "Business"),
    LIFESTYLE_EXPERIENCES("lifestyle_experiences", "Lifestyle");

    companion object {
        fun fromId(raw: String?): VisionCategory =
            entries.firstOrNull { it.id == raw } ?: DREAM_CAREER
    }
}

val DEFAULT_DASHBOARD_WIDGETS = listOf(
    "schedule",
    "top_priorities",
    "habits",
    "streak",
    "yearly_goals",
    "vision_shortcut",
    "ai_shortcut",
    "night_review"
)

val DEFAULT_MORNING_CHECKLIST = listOf(
    "Wake up gently & hydrate (500 ml water)",
    "Freshen up & skincare ritual",
    "5-minute stillness or meditation",
    "Gratitude journaling & daily affirmations",
    "Morning walk, pilates, or movement",
    "15 pages of reading",
    "Focused AI & career skill sprint"
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "settings",
    val ownerId: String = "",
    val preferredName: String = "Beautiful",
    val wakeUpTime: String = "05:00",
    val bedtimeTarget: String = "22:00",
    val sleepHoursTarget: Double = 7.5,
    val alarmSound: String = "champagne_chime",
    val morningIntention: String = "Show up with grace, deep focus, and steady self-respect.",
    val darkMode: Boolean = false,
    val quietHoursStart: String = "22:30",
    val quietHoursEnd: String = "05:00",
    val notificationsEnabled: Boolean = true,
    val dashboardWidgets: List<String> = DEFAULT_DASHBOARD_WIDGETS,
    val morningChecklist: List<String> = DEFAULT_MORNING_CHECKLIST,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = LifeCategory.CAREER_LEARNING.id,
    val horizon: String = "yearly",
    val year: Int = 2026,
    val startingValue: Double = 0.0,
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val targetDate: String = "2026-12-31",
    val priority: String = "important",
    val status: String = "in_progress",
    val milestones: List<String> = emptyList(),
    val milestoneDone: List<Boolean> = emptyList(),
    val visionId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = VisionCategory.DREAM_CAREER.id,
    val affirmation: String = "",
    val targetDate: String = "2026-12-31",
    val imageUrl: String = "",
    val linkedGoalId: String = "",
    val progress: Double = 0.0,
    val status: String = "dreaming",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = "Wellness",
    val frequency: String = "daily",
    val targetDaysPerWeek: Int = 6,
    val reminderTime: String = "06:30",
    val targetDurationMinutes: Int = 20,
    val startDate: String = "",
    val restDays: List<Int> = listOf(0),
    val completedDates: List<String> = emptyList(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val date: String = "",
    val startTime: String = "09:00",
    val durationMinutes: Int = 45,
    val actualMinutes: Int = 0,
    val category: String = "Career & Learning",
    val priority: String = "normal",
    val status: String = "pending",
    val verificationType: String = "none",
    val proofNote: String = "",
    val aiEvaluation: String = "",
    val missedReason: String = "",
    val calendarEventId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PeriodLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val date: String = "",
    @get:PropertyName("isPeriodDay")
    @PropertyName("isPeriodDay")
    val isPeriodDay: Boolean = false,
    val bleedingIntensity: String = "none",
    val energyLevel: Int = 5,
    val sleepQuality: Int = 7,
    val mood: String = "Calm",
    val symptoms: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WellnessLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val date: String = "",
    val weightKg: Double = 58.0,
    val targetWeightKg: Double = 55.0,
    val workoutType: String = "Pilates & Walk",
    val workoutMinutes: Int = 35,
    val steps: Int = 8000,
    val waterLiters: Double = 2.5,
    val sleepHours: Double = 7.5,
    val energyLevel: Int = 7,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareerItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val kind: String = "skill",
    val title: String = "",
    val company: String = "",
    val status: String = "Learning",
    val progress: Int = 0,
    val targetDate: String = "2026-12-31",
    val jobLink: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val kind: String = "expense",
    val title: String = "",
    val category: String = "General",
    val amount: Double = 0.0,
    val targetAmount: Double = 0.0,
    val date: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val objective: String = "",
    val status: String = "active",
    val progress: Int = 10,
    val revenueTarget: Double = 100000.0,
    val revenueActual: Double = 0.0,
    val expenses: Double = 0.0,
    val deadline: String = "2026-12-31",
    val nextAction: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReflectionEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val date: String = "",
    val topThreeDone: Boolean = false,
    val routineFollowed: Boolean = false,
    val exercised: Boolean = false,
    val learnedSomething: Boolean = false,
    val financesManaged: Boolean = false,
    val mood: String = "Grounded & Proud",
    val happyMoment: String = "",
    val tomorrowImprovement: String = "",
    val gratitudeNote: String = "",
    val productivityScore: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val role: String = "assistant",
    val content: String = "",
    val proposedActionSummary: String = "",
    val actionStatus: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ProposedTask(
    val title: String,
    val startTime: String,
    val durationMinutes: Int,
    val category: String,
    val priority: String,
    val rationale: String = ""
)

data class AiChatResult(
    val reply: String,
    val requiresApproval: Boolean,
    val proposedActionSummary: String,
    val proposedTasks: List<ProposedTask>,
    val encouragementQuote: String
)

data class AiDayPlanResult(
    val morningGreeting: String,
    val sleepAdvisory: String,
    val topThreePriorities: List<String>,
    val scheduleBlocks: List<ProposedTask>
)

data class AiGoalBreakdownResult(
    val yearlyTarget: String,
    val quarterlyMilestones: List<String>,
    val monthlyTargets: List<String>,
    val weeklyActions: List<String>,
    val dailyHabits: List<String>,
    val coachingNote: String
)

data class AiEvaluationResult(
    val verifiedMeaningfulProgress: Boolean,
    val feedback: String,
    val strengths: List<String>,
    val nextStep: String
)

data class AiWeeklyReportResult(
    val executiveSummary: String,
    val patternObservation: String,
    val celebratedWins: List<String>,
    val nextWeekPriorities: List<String>,
    val compassionateAdvice: String
)

data class AiRomanticiseResult(
    val affirmation: String,
    val ritualIdea: String,
    val outfitAndGroomingNote: String,
    val journalingPrompt: String,
    val readingOrCreativeSuggestion: String
)

data class AiCycleWellnessResult(
    val movementGuidance: String,
    val workloadPacing: String,
    val nourishmentAndHydration: String,
    val selfCareRitual: String,
    val medicalNotice: String
)

data class AiCareerLessonResult(
    val lessonTitle: String,
    val keyConcepts: List<String>,
    val codingExercise: String,
    val interviewQuestion: String,
    val projectIdea: String
)

data class DeviceCalendarEvent(
    val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val description: String = ""
)

enum class ReportSectionKind(val title: String, val fileSlug: String, val isPrivate: Boolean = false) {
    FINANCE("Finance & Wealth", "finance"),
    GOALS("Goals & Milestones", "goals"),
    VISION("Vision Board", "vision_board"),
    HABITS("Daily Habits", "habits"),
    SCHEDULE("Daily Planner", "daily_planner"),
    FITNESS("Fitness & Wellness", "fitness_wellness"),
    CAREER("Career Mastery", "career_lab"),
    BUSINESS("Business Ventures", "business_ventures"),
    JOURNAL("Night Review & Reflections", "night_review"),
    ANALYTICS("Overall Monthly Sanctuary", "overall_analytics"),
    PERIOD("Private Cycle Sanctuary", "private_cycle", isPrivate = true)
}

data class SectionMetricItem(
    val label: String,
    val value: String
)

data class SectionReportData(
    val section: ReportSectionKind,
    val monthStr: String,
    val monthDisplay: String,
    val metrics: List<SectionMetricItem>,
    val tableHeaders: List<String>,
    val tableRows: List<List<String>>,
    val footerDisclaimer: String = "Personal tracking report generated by HER ERA AI."
)

data class AiMonthlySectionReport(
    val section: ReportSectionKind,
    val monthStr: String,
    val headline: String,
    val executiveSummary: String,
    val keyTrends: List<String>,
    val winsAndStrengths: List<String>,
    val focusAdjustments: List<String>,
    val nextMonthPriorities: List<String>,
    val gentleNote: String
)
