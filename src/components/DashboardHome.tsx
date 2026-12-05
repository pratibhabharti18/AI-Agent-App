import React, { useMemo, useState } from 'react';
import {
  AlarmClock,
  ArrowRight,
  BarChart3,
  BookOpen,
  Briefcase,
  Calendar,
  CheckCircle2,
  Circle,
  HeartPulse,
  MoonStar,
  SlidersHorizontal,
  Sparkles,
  Target,
  TrendingUp,
  Wallet,
} from 'lucide-react';
import {
  ActiveRoute,
  BusinessProject,
  CareerItem,
  DailyTask,
  FinanceRecord,
  Goal,
  Habit,
  LifeCategory,
  UserPreferences,
  VisionItem,
  WellnessLog,
} from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

interface DashboardHomeProps {
  prefs: UserPreferences;
  goals: Goal[];
  habits: Habit[];
  tasks: DailyTask[];
  visions: VisionItem[];
  wellnessLogs: WellnessLog[];
  careerItems: CareerItem[];
  financeRecords: FinanceRecord[];
  projects: BusinessProject[];
  onNavigate: (route: ActiveRoute) => void;
  onToggleHabitToday: (habit: Habit) => Promise<void>;
  onUpdateIntention: (intention: string) => Promise<void>;
  onUpdateWidgets: (widgets: string[]) => Promise<void>;
}

const ALL_WIDGET_OPTIONS = [
  { id: 'schedule', label: "Today's Schedule" },
  { id: 'top_priorities', label: 'Top Three Priorities' },
  { id: 'habits', label: 'Daily Habit Check-In' },
  { id: 'streak', label: 'Streak & Consistency' },
  { id: 'yearly_goals', label: 'Yearly Goal Progress' },
  { id: 'vision_shortcut', label: 'Vision Board Shortcut' },
  { id: 'ai_shortcut', label: 'AI Assistant Shortcut' },
  { id: 'night_review', label: 'Night Review Shortcut' },
];

const CATEGORY_META: Array<{ key: LifeCategory; label: string; route: ActiveRoute; tip: string }> = [
  { key: 'career_learning', label: 'Career & Learning', route: 'career', tip: 'Protect 45m daily for deep technical mastery.' },
  { key: 'fitness_wellness', label: 'Fitness & Wellness', route: 'fitness', tip: 'Hydration & gentle movement raise focus naturally.' },
  { key: 'financial_growth', label: 'Financial Growth', route: 'finance', tip: 'Review weekly spending & SIP consistency.' },
  { key: 'personal_development', label: 'Personal Development', route: 'goals', tip: 'Turn reading into one written takeaway.' },
  { key: 'business_projects', label: 'Business & Side Projects', route: 'business', tip: 'Ship one small milestone before checking metrics.' },
  { key: 'office_work', label: 'Office & Professional Work', route: 'schedule', tip: 'Batch deep deliverables in morning blocks.' },
  { key: 'personal_social', label: 'Personal & Social Life', route: 'journal', tip: 'Schedule unhurried quality time guilt-free.' },
  { key: 'mental_wellness', label: 'Mental Wellness', route: 'journal', tip: 'Honor rest days without breaking momentum.' },
];

export const DashboardHome: React.FC<DashboardHomeProps> = ({
  prefs,
  goals,
  habits,
  tasks,
  visions,
  wellnessLogs,
  careerItems,
  financeRecords,
  projects,
  onNavigate,
  onToggleHabitToday,
  onUpdateIntention,
  onUpdateWidgets,
}) => {
  const today = todayDateStr();
  const [editingIntention, setEditingIntention] = useState(false);
  const [intentionDraft, setIntentionDraft] = useState(prefs.morningIntention);
  const [customizingWidgets, setCustomizingWidgets] = useState(false);
  const [aiDailyNote, setAiDailyNote] = useState<string | null>(null);
  const [loadingNote, setLoadingNote] = useState(false);

  const hour = new Date().getHours();
  const timeGreeting =
    hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';

  const formattedDate = new Date().toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  });

  const todayTasks = useMemo(() => tasks.filter((t) => t.date === today), [tasks, today]);
  const completedToday = todayTasks.filter((t) => t.status === 'completed').length;
  const pendingToday = todayTasks.filter((t) => t.status === 'pending').length;

  const habitsCompletedToday = habits.filter((h) => h.completedDates.includes(today)).length;
  const habitPct = habits.length > 0 ? Math.round((habitsCompletedToday / habits.length) * 100) : 0;
  const taskPct = todayTasks.length > 0 ? Math.round((completedToday / todayTasks.length) * 100) : 0;
  const dailyScore =
    todayTasks.length === 0 && habits.length === 0
      ? 0
      : Math.round((taskPct + habitPct) / (todayTasks.length > 0 && habits.length > 0 ? 2 : 1));

  const currentStreak = habits.reduce((max, h) => Math.max(max, h.currentStreak), 0);
  const longestStreak = habits.reduce((max, h) => Math.max(max, h.longestStreak), 0);

  const weeklyConsistency = useMemo(() => {
    if (habits.length === 0) return 0;
    const days: string[] = [];
    for (let i = 0; i < 7; i++) {
      const d = new Date();
      d.setDate(d.getDate() - i);
      days.push(d.toISOString().slice(0, 10));
    }
    let done = 0;
    let total = habits.length * 7;
    habits.forEach((h) => {
      days.forEach((dayStr) => {
        if (h.completedDates.includes(dayStr)) done += 1;
      });
    });
    return total > 0 ? Math.round((done / total) * 100) : 0;
  }, [habits]);

  const topThreePriorities = useMemo(() => {
    const rank = { critical: 0, important: 1, normal: 2, optional: 3 };
    return [...todayTasks]
      .sort((a, b) => rank[a.priority] - rank[b.priority])
      .slice(0, 3);
  }, [todayTasks]);

  const widgets = prefs.dashboardWidgets?.length
    ? prefs.dashboardWidgets
    : ALL_WIDGET_OPTIONS.map((w) => w.id);

  const toggleWidget = async (id: string) => {
    const next = widgets.includes(id)
      ? widgets.filter((w) => w !== id)
      : [...widgets, id];
    await onUpdateWidgets(next);
  };

  const handleSaveIntention = async () => {
    await onUpdateIntention(intentionDraft.trim() || prefs.morningIntention);
    setEditingIntention(false);
  };

  const generateDailyMessage = async () => {
    setLoadingNote(true);
    try {
      const res = await fetch('/api/ai/romanticise', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          mood: 'focused',
          timeOfDay: hour < 12 ? 'morning' : hour < 17 ? 'afternoon' : 'evening',
          focus: prefs.morningIntention,
        }),
      });
      const data = await res.json();
      if (data?.affirmation) {
        setAiDailyNote(`${data.affirmation} — ${data.ritualIdea}`);
      }
    } catch {
      setAiDailyNote("You're not behind. You're building. Every calm step today matters.");
    } finally {
      setLoadingNote(false);
    }
  };

  const categoryProgress = (cat: LifeCategory) => {
    const catGoals = goals.filter((g) => g.category === cat);
    if (catGoals.length > 0) {
      const avg =
        catGoals.reduce((sum, g) => {
          const pct = g.targetValue > 0 ? Math.min(100, (g.currentValue / g.targetValue) * 100) : 0;
          return sum + pct;
        }, 0) / catGoals.length;
      const doneMilestones = catGoals.reduce(
        (sum, g) => sum + (g.milestoneDone?.filter(Boolean).length || 0),
        0
      );
      return {
        pct: Math.round(avg),
        completedMilestones: doneMilestones,
        pending: todayTasks.filter((t) => t.status === 'pending').length,
      };
    }
    if (cat === 'career_learning' && careerItems.length > 0) {
      const avg = careerItems.reduce((s, c) => s + c.progress, 0) / careerItems.length;
      return { pct: Math.round(avg), completedMilestones: careerItems.filter((c) => c.progress === 100).length, pending: careerItems.filter((c) => c.progress < 100).length };
    }
    if (cat === 'business_projects' && projects.length > 0) {
      const avg = projects.reduce((s, p) => s + p.progress, 0) / projects.length;
      return { pct: Math.round(avg), completedMilestones: projects.filter((p) => p.status === 'launched').length, pending: projects.filter((p) => p.status === 'active').length };
    }
    if (cat === 'financial_growth' && financeRecords.length > 0) {
      const income = financeRecords.filter((f) => f.kind === 'income').reduce((s, f) => s + f.amount, 0);
      const saved = financeRecords.filter((f) => f.kind === 'investment' || f.kind === 'goal').reduce((s, f) => s + f.amount, 0);
      const pct = income > 0 ? Math.min(100, Math.round((saved / income) * 100)) : 0;
      return { pct, completedMilestones: financeRecords.length, pending: 0 };
    }
    if (cat === 'fitness_wellness' && wellnessLogs.length > 0) {
      const latest = wellnessLogs[wellnessLogs.length - 1];
      const pct = Math.min(100, Math.round((latest.waterLiters / 2.5) * 50 + (latest.workoutMinutes > 0 ? 50 : 0)));
      return { pct, completedMilestones: wellnessLogs.length, pending: 0 };
    }
    return { pct: 0, completedMilestones: 0, pending: 0 };
  };

  return (
    <div className="space-y-8 pb-8">
      {/* Welcome & Intention Section */}
      <section className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
        <div className="lg:col-span-8 bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 sm:p-8 flex flex-col justify-between">
          <div>
            <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
              <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7]">
                {formattedDate} · Wake Target {prefs.wakeUpTime}
              </p>
              <button
                type="button"
                onClick={() => setCustomizingWidgets(!customizingWidgets)}
                className="inline-flex items-center gap-1.5 text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 hover:text-[#D98BB7] min-h-[36px] px-2 whitespace-nowrap shrink-0"
              >
                <SlidersHorizontal className="w-3.5 h-3.5" />
                Customize Widgets
              </button>
            </div>

            <h1 className="font-display text-3xl sm:text-4xl font-semibold text-[#42353C] dark:text-[#FFF9F5] text-balance mb-3">
              {timeGreeting}, {prefs.preferredName}.
            </h1>

            <p className="text-sm text-[#42353C]/80 dark:text-[#F8E8EF]/80 leading-relaxed mb-5 max-w-2xl">
              {aiDailyNote ||
                'Every quiet act of consistency today is a love letter to the woman you are becoming.'}
            </p>
          </div>

          <div className="pt-4 border-t border-[#E9D8C5]/70 dark:border-[#3D2D36] flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex-1 min-w-0">
              <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
                Today&apos;s Main Intention
              </p>
              {editingIntention ? (
                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    value={intentionDraft}
                    onChange={(e) => setIntentionDraft(e.target.value)}
                    className="flex-1 px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
                  />
                  <button
                    type="button"
                    onClick={handleSaveIntention}
                    className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
                  >
                    Save
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    setIntentionDraft(prefs.morningIntention);
                    setEditingIntention(true);
                  }}
                  className="text-left text-sm font-medium text-[#42353C] dark:text-[#FFF9F5] hover:text-[#80566C] transition-colors"
                >
                  “{prefs.morningIntention}”
                </button>
              )}
            </div>

            <button
              type="button"
              onClick={generateDailyMessage}
              disabled={loadingNote}
              className="px-4 py-2.5 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF] text-xs font-medium hover:bg-[#F5DCE7] transition-colors inline-flex items-center gap-2 whitespace-nowrap shrink-0"
            >
              <Sparkles className="w-3.5 h-3.5 text-[#D98BB7]" />
              {loadingNote ? 'Writing...' : 'Fresh Daily Note'}
            </button>
          </div>
        </div>

        {/* Wake-Up & Quick Action Card */}
        <div className="lg:col-span-4 bg-[#F8E8EF] dark:bg-[#33252E] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 flex flex-col justify-between">
          <div>
            <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
              Morning & Evening Rhythm
            </p>
            <h2 className="font-display text-2xl font-semibold mb-4">Daily Sanctuary</h2>
            <div className="space-y-2.5">
              <button
                type="button"
                onClick={() => onNavigate('wakeup')}
                className="w-full flex items-center justify-between p-3.5 rounded-2xl bg-white/85 dark:bg-[#2A1F26] hover:bg-white transition-colors text-left"
              >
                <div className="flex items-center gap-3">
                  <AlarmClock className="w-4 h-4 text-[#D98BB7]" />
                  <div>
                    <p className="text-sm font-medium">5 AM Wake-Up Ritual</p>
                    <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 tabular-nums">
                      Alarm {prefs.wakeUpTime} · Bed {prefs.bedtimeTarget}
                    </p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-[#80566C]" />
              </button>

              <button
                type="button"
                onClick={() => onNavigate('schedule')}
                className="w-full flex items-center justify-between p-3.5 rounded-2xl bg-white/85 dark:bg-[#2A1F26] hover:bg-white transition-colors text-left"
              >
                <div className="flex items-center gap-3">
                  <Calendar className="w-4 h-4 text-[#D98BB7]" />
                  <div>
                    <p className="text-sm font-medium">AI Daily Timetable</p>
                    <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 tabular-nums">
                      {pendingToday} pending · {completedToday} verified
                    </p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-[#80566C]" />
              </button>

              <button
                type="button"
                onClick={() => onNavigate('journal')}
                className="w-full flex items-center justify-between p-3.5 rounded-2xl bg-white/85 dark:bg-[#2A1F26] hover:bg-white transition-colors text-left"
              >
                <div className="flex items-center gap-3">
                  <MoonStar className="w-4 h-4 text-[#D98BB7]" />
                  <div>
                    <p className="text-sm font-medium">Night Review & Romanticise</p>
                    <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">
                      Evening closure & gratitude
                    </p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-[#80566C]" />
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* Widget Customizer Drawer */}
      {customizingWidgets && (
        <section className="bg-white dark:bg-[#2A1F26] border border-[#D98BB7] rounded-3xl p-6">
          <div className="flex items-center justify-between mb-4">
            <h3 className="font-display text-xl font-semibold">Customize Home Widgets</h3>
            <button
              type="button"
              onClick={() => setCustomizingWidgets(false)}
              className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7]"
            >
              Done
            </button>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
            {ALL_WIDGET_OPTIONS.map((w) => {
              const active = widgets.includes(w.id);
              return (
                <button
                  key={w.id}
                  type="button"
                  onClick={() => toggleWidget(w.id)}
                  className={`p-3 rounded-xl border text-xs font-medium text-left transition-colors ${
                    active
                      ? 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7] text-[#42353C] dark:text-[#FFF9F5]'
                      : 'bg-[#FFF9F5] dark:bg-[#1D151A] border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C]/70'
                  }`}
                >
                  {active ? 'Shown · ' : 'Hidden · '}
                  {w.label}
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* Daily Progress 4-Column KPI Row */}
      <section className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 mb-1">Daily Productivity</p>
          <p className="text-2xl sm:text-3xl font-semibold font-mono-num text-[#42353C] dark:text-[#FFF9F5]">
            {dailyScore}%
          </p>
          <p className="text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60 mt-1 tabular-nums">
            {completedToday} done · {pendingToday} pending
          </p>
        </div>

        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 mb-1">Habit Completion</p>
          <p className="text-2xl sm:text-3xl font-semibold font-mono-num text-[#42353C] dark:text-[#FFF9F5]">
            {habitPct}%
          </p>
          <p className="text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60 mt-1 tabular-nums">
            {habitsCompletedToday} of {habits.length} habits today
          </p>
        </div>

        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 mb-1">Current / Best Streak</p>
          <p className="text-2xl sm:text-3xl font-semibold font-mono-num text-[#42353C] dark:text-[#FFF9F5]">
            {currentStreak}d / {longestStreak}d
          </p>
          <p className="text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60 mt-1">
            Rest days protected
          </p>
        </div>

        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 mb-1">Weekly Consistency</p>
          <p className="text-2xl sm:text-3xl font-semibold font-mono-num text-[#42353C] dark:text-[#FFF9F5]">
            {weeklyConsistency}%
          </p>
          <p className="text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60 mt-1">
            Rolling 7-day average
          </p>
        </div>
      </section>

      {/* Dynamic Widget Grid */}
      <section className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {widgets.includes('top_priorities') && (
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-display text-2xl font-semibold">Top Three Priorities</h3>
              <button
                type="button"
                onClick={() => onNavigate('schedule')}
                className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] hover:underline whitespace-nowrap shrink-0"
              >
                Open Planner
              </button>
            </div>
            {topThreePriorities.length === 0 ? (
              <div className="py-6 text-center">
                <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-3">
                  No tasks scheduled for today yet.
                </p>
                <button
                  type="button"
                  onClick={() => onNavigate('schedule')}
                  className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
                >
                  Plan Today with AI
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
                {topThreePriorities.map((t) => (
                  <div key={t.id} className="py-3 flex items-center justify-between gap-3">
                    <div className="min-w-0">
                      <p className={`text-sm font-medium truncate ${t.status === 'completed' ? 'line-through opacity-60' : ''}`}>
                        {t.title}
                      </p>
                      <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 tabular-nums">
                        {t.startTime} · {t.durationMinutes}m · {t.priority}
                      </p>
                    </div>
                    <span className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] shrink-0">
                      {t.status}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {widgets.includes('habits') && (
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-display text-2xl font-semibold">Today&apos;s Habits</h3>
              <button
                type="button"
                onClick={() => onNavigate('habits')}
                className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] hover:underline whitespace-nowrap shrink-0"
              >
                All Habits
              </button>
            </div>
            {habits.length === 0 ? (
              <div className="py-6 text-center">
                <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-3">
                  Create your foundational daily habits to start a streak.
                </p>
                <button
                  type="button"
                  onClick={() => onNavigate('habits')}
                  className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
                >
                  Create Habit
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
                {habits.slice(0, 5).map((h) => {
                  const doneToday = h.completedDates.includes(today);
                  return (
                    <button
                      key={h.id}
                      type="button"
                      onClick={() => onToggleHabitToday(h)}
                      className="w-full py-3 flex items-center justify-between gap-3 text-left hover:opacity-85 transition-opacity min-h-[44px]"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        {doneToday ? (
                          <CheckCircle2 className="w-5 h-5 text-[#D98BB7] shrink-0" />
                        ) : (
                          <Circle className="w-5 h-5 text-[#E9D8C5] dark:text-[#80566C] shrink-0" />
                        )}
                        <span className={`text-sm font-medium truncate ${doneToday ? 'line-through opacity-65' : ''}`}>
                          {h.title}
                        </span>
                      </div>
                      <span className="text-xs font-mono-num text-[#80566C] dark:text-[#F8E8EF]/70 shrink-0">
                        {h.currentStreak}d streak
                      </span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {widgets.includes('yearly_goals') && (
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-display text-2xl font-semibold">Yearly Goal Progress</h3>
              <button
                type="button"
                onClick={() => onNavigate('goals')}
                className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] hover:underline whitespace-nowrap shrink-0"
              >
                Manage Goals
              </button>
            </div>
            {goals.length === 0 ? (
              <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 py-4">
                No yearly goals recorded yet. Add your first measurable target in My Goals.
              </p>
            ) : (
              <div className="space-y-4">
                {goals.slice(0, 3).map((g) => {
                  const pct = g.targetValue > 0 ? Math.min(100, Math.round((g.currentValue / g.targetValue) * 100)) : 0;
                  return (
                    <div key={g.id}>
                      <div className="flex items-center justify-between text-sm mb-1.5">
                        <span className="font-medium truncate pr-3">{g.title}</span>
                        <span className="font-mono-num text-xs text-[#80566C] dark:text-[#D98BB7] shrink-0">
                          {pct}%
                        </span>
                      </div>
                      <div className="h-2 rounded-full bg-[#F8E8EF] dark:bg-[#3A2832] overflow-hidden">
                        <div
                          className="h-full rounded-full bg-[#D98BB7] transition-all"
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {widgets.includes('vision_shortcut') && (
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 flex flex-col justify-between">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-display text-2xl font-semibold">Vision Board</h3>
              <button
                type="button"
                onClick={() => onNavigate('vision')}
                className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] hover:underline whitespace-nowrap shrink-0"
              >
                Open Board
              </button>
            </div>
            <div className="grid grid-cols-2 gap-3">
              {(visions.length > 0 ? visions.slice(0, 2) : [
                { id: 'v1', title: 'Dream Career & Mastery', imageUrl: '/src/assets/images/vision_career_engineer_1796506656867.jpg', progress: 0 },
                { id: 'v2', title: 'Serene Sanctuary Home', imageUrl: '/src/assets/images/vision_dream_home_1796506656894.jpg', progress: 0 },
              ]).map((v) => (
                <button
                  key={v.id}
                  type="button"
                  onClick={() => onNavigate('vision')}
                  className="group relative rounded-2xl overflow-hidden aspect-[4/3] bg-[#F8E8EF] text-left"
                >
                  <img
                    src={v.imageUrl}
                    alt={v.title}
                    referrerPolicy="no-referrer"
                    className="w-full h-full object-cover group-hover:scale-[1.03] transition-transform duration-300"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/20 to-transparent p-3 flex items-end">
                    <p className="text-xs font-medium text-white line-clamp-2">{v.title}</p>
                  </div>
                </button>
              ))}
            </div>
          </div>
        )}
      </section>

      {/* Eight Life Categories Overview */}
      <section>
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-display text-2xl sm:text-3xl font-semibold">Eight Pillars of Your Life</h2>
          <button
            type="button"
            onClick={() => onNavigate('analytics')}
            className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] hover:underline whitespace-nowrap shrink-0"
          >
            View Analytics
          </button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {CATEGORY_META.map((cat) => {
            const stat = categoryProgress(cat.key);
            return (
              <button
                key={cat.key}
                type="button"
                onClick={() => onNavigate(cat.route)}
                className="text-left bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] hover:border-[#D98BB7] rounded-2xl p-5 transition-colors flex flex-col justify-between"
              >
                <div>
                  <div className="flex items-center justify-between gap-2 mb-2">
                    <h3 className="text-sm font-semibold truncate">{cat.label}</h3>
                    <span className="font-mono-num text-xs font-medium text-[#80566C] dark:text-[#D98BB7] shrink-0">
                      {stat.pct}%
                    </span>
                  </div>
                  <div className="h-1.5 rounded-full bg-[#F8E8EF] dark:bg-[#3A2832] overflow-hidden mb-3">
                    <div
                      className="h-full rounded-full bg-[#D98BB7]"
                      style={{ width: `${stat.pct}%` }}
                    />
                  </div>
                </div>
                <div>
                  <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70 tabular-nums mb-1.5">
                    {stat.completedMilestones} milestones · {stat.pending} active
                  </p>
                  <p className="text-xs text-[#42353C]/75 dark:text-[#F8E8EF]/65 line-clamp-2">
                    {cat.tip}
                  </p>
                </div>
              </button>
            );
          })}
        </div>
      </section>

      {/* Dedicated Life Modules Directory */}
      <section>
        <h2 className="font-display text-2xl sm:text-3xl font-semibold mb-4">Life Modules & Private Spaces</h2>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3">
          {[
            { route: 'schedule' as ActiveRoute, title: 'Daily Scheduler', sub: 'AI timetable & focus', icon: Calendar },
            { route: 'wakeup' as ActiveRoute, title: '5 AM Wake-Up', sub: 'Alarm & ritual list', icon: AlarmClock },
            { route: 'period' as ActiveRoute, title: 'Private Cycle', sub: 'Encrypted private log', icon: HeartPulse },
            { route: 'fitness' as ActiveRoute, title: 'Fitness & Body', sub: 'Workouts, water, sleep', icon: TrendingUp },
            { route: 'career' as ActiveRoute, title: 'AI Career Lab', sub: 'Skills & job tracker', icon: BookOpen },
            { route: 'finance' as ActiveRoute, title: 'Personal Finance', sub: 'Income, SIPs & budget', icon: Wallet },
            { route: 'business' as ActiveRoute, title: 'Side Business', sub: 'Projects & revenue', icon: Briefcase },
            { route: 'journal' as ActiveRoute, title: 'Night Review', sub: 'Reflect & romanticise', icon: MoonStar },
            { route: 'analytics' as ActiveRoute, title: 'Life Analytics', sub: 'Weekly & monthly AI', icon: BarChart3 },
            { route: 'calendar' as ActiveRoute, title: 'Google Calendar', sub: 'Sync & open slots', icon: Target },
          ].map((mod) => {
            const Icon = mod.icon;
            return (
              <button
                key={mod.route}
                type="button"
                onClick={() => onNavigate(mod.route)}
                className="p-4 rounded-2xl bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] hover:border-[#D98BB7] transition-colors text-left flex flex-col gap-2 min-h-[96px]"
              >
                <Icon className="w-4 h-4 text-[#D98BB7]" />
                <div>
                  <p className="text-sm font-semibold">{mod.title}</p>
                  <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">{mod.sub}</p>
                </div>
              </button>
            );
          })}
        </div>
      </section>
    </div>
  );
};
