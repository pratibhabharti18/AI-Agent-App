export type PrimaryTab = 'home' | 'goals' | 'vision' | 'habits' | 'agent';

export type SecondaryModule =
  | 'schedule'
  | 'wakeup'
  | 'period'
  | 'fitness'
  | 'career'
  | 'finance'
  | 'business'
  | 'journal'
  | 'analytics'
  | 'calendar'
  | 'settings';

export type ActiveRoute = PrimaryTab | SecondaryModule;

export type LifeCategory =
  | 'career_learning'
  | 'fitness_wellness'
  | 'financial_growth'
  | 'personal_development'
  | 'business_projects'
  | 'office_work'
  | 'personal_social'
  | 'mental_wellness';

export type VisionCategory =
  | 'dream_career'
  | 'financial_freedom'
  | 'dream_home'
  | 'travel'
  | 'fitness_body'
  | 'beauty_style'
  | 'relationships_social'
  | 'personal_growth'
  | 'business_entrepreneurship'
  | 'lifestyle_experiences';

export type TaskPriority = 'critical' | 'important' | 'normal' | 'optional';
export type TaskStatus = 'pending' | 'completed' | 'postponed' | 'missed';
export type VerificationType = 'none' | 'manual' | 'timer' | 'evidence' | 'calendar' | 'ai_evaluated';

export interface UserPreferences {
  id: string;
  ownerId: string;
  preferredName: string;
  wakeUpTime: string;
  bedtimeTarget: string;
  sleepHoursTarget: number;
  alarmSound: 'champagne_chime' | 'morning_harp' | 'soft_piano' | 'sunrise_bell';
  morningIntention: string;
  darkMode: boolean;
  quietHoursStart?: string;
  quietHoursEnd?: string;
  notificationsEnabled: boolean;
  dashboardWidgets: string[];
  morningChecklist: string[];
}

export interface Goal {
  id: string;
  ownerId: string;
  title: string;
  description: string;
  category: LifeCategory;
  horizon: 'yearly' | 'quarterly' | 'monthly' | 'weekly';
  year: number;
  startingValue: number;
  targetValue: number;
  currentValue: number;
  unit: string;
  targetDate: string;
  priority: TaskPriority;
  status: 'not_started' | 'in_progress' | 'falling_behind' | 'paused' | 'achieved' | 'cancelled';
  milestones: string[];
  milestoneDone: boolean[];
  visionId?: string;
}

export interface VisionItem {
  id: string;
  ownerId: string;
  title: string;
  description: string;
  category: VisionCategory;
  affirmation: string;
  targetDate: string;
  imageUrl: string;
  linkedGoalId?: string;
  progress: number;
  status: 'dreaming' | 'in_motion' | 'manifested';
}

export interface Habit {
  id: string;
  ownerId: string;
  title: string;
  category: string;
  frequency: 'daily' | 'weekly';
  targetDaysPerWeek: number;
  reminderTime: string;
  targetDurationMinutes: number;
  startDate: string;
  restDays: number[]; // 0=Sun ... 6=Sat
  completedDates: string[];
  currentStreak: number;
  longestStreak: number;
}

export interface DailyTask {
  id: string;
  ownerId: string;
  title: string;
  date: string;
  startTime: string;
  durationMinutes: number;
  actualMinutes: number;
  category: string;
  priority: TaskPriority;
  status: TaskStatus;
  verificationType: VerificationType;
  proofNote?: string;
  aiEvaluation?: string;
  missedReason?: string;
  calendarEventId?: string;
}

export interface PeriodLog {
  id: string;
  ownerId: string;
  date: string;
  isPeriodDay: boolean;
  bleedingIntensity: 'none' | 'spotting' | 'light' | 'medium' | 'heavy';
  energyLevel: number;
  sleepQuality: number;
  mood: string;
  symptoms: string[];
  notes: string;
}

export interface WellnessLog {
  id: string;
  ownerId: string;
  date: string;
  weightKg: number;
  targetWeightKg: number;
  workoutType: string;
  workoutMinutes: number;
  steps: number;
  waterLiters: number;
  sleepHours: number;
  energyLevel: number;
  notes?: string;
}

export interface CareerItem {
  id: string;
  ownerId: string;
  kind: 'skill' | 'application';
  title: string;
  company?: string;
  status: string;
  progress: number;
  targetDate?: string;
  jobLink?: string;
  notes?: string;
}

export interface FinanceRecord {
  id: string;
  ownerId: string;
  kind: 'income' | 'expense' | 'investment' | 'goal';
  title: string;
  category: string;
  amount: number;
  targetAmount?: number;
  date: string;
  notes?: string;
}

export interface BusinessProject {
  id: string;
  ownerId: string;
  name: string;
  objective: string;
  status: 'ideation' | 'active' | 'paused' | 'launched';
  progress: number;
  revenueTarget: number;
  revenueActual: number;
  expenses: number;
  deadline: string;
  nextAction: string;
  notes?: string;
}

export interface ReflectionEntry {
  id: string;
  ownerId: string;
  date: string;
  topThreeDone: boolean;
  routineFollowed: boolean;
  exercised: boolean;
  learnedSomething: boolean;
  financesManaged: boolean;
  mood: string;
  happyMoment: string;
  tomorrowImprovement: string;
  gratitudeNote: string;
  productivityScore: number;
}

export interface AiMessage {
  id: string;
  ownerId: string;
  role: 'user' | 'assistant';
  content: string;
  proposedActionSummary?: string;
  actionStatus: 'none' | 'pending_approval' | 'approved' | 'declined';
  proposedTasks?: Array<{
    title: string;
    startTime: string;
    durationMinutes: number;
    category: string;
    priority: TaskPriority;
  }>;
}

export interface CalendarEventItem {
  id: string;
  summary: string;
  start?: { dateTime?: string; date?: string };
  end?: { dateTime?: string; date?: string };
  description?: string;
  htmlLink?: string;
}
