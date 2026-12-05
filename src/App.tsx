import React, { useCallback, useEffect, useState } from 'react';
import { User } from 'firebase/auth';
import {
  AlarmClock,
  BarChart3,
  BookOpen,
  Briefcase,
  Calendar,
  CheckSquare,
  HeartPulse,
  Home,
  Image,
  MoonStar,
  Settings,
  Sparkles,
  Sun,
  Target,
  TrendingUp,
  Wallet,
} from 'lucide-react';
import {
  authorizeGoogleCalendar,
  getCalendarAccessToken,
  logoutUser,
  signInWithGoogle,
  subscribeAuth,
  testConnection,
} from './lib/firebase';
import {
  completeUserOnboarding,
  createAiMessage,
  createCareerItem,
  createFinanceRecord,
  createGoal,
  createHabit,
  createProject,
  createTask,
  createVisionItem,
  DEFAULT_DASHBOARD_WIDGETS,
  DEFAULT_MORNING_CHECKLIST,
  deleteDocByPath,
  ensureUserAnchor,
  importSampleStarterPack,
  listAiMessages,
  listCareerItems,
  listFinanceRecords,
  listGoals,
  listHabits,
  listPeriodLogs,
  listProjects,
  listReflections,
  listTasks,
  listVisionItems,
  listWellnessLogs,
  loadPreferences,
  savePreferences,
  todayDateStr,
  updateAiMessageStatus,
  updateCareerItem,
  updateGoal,
  updateHabit,
  updateProject,
  updateTask,
  updateVisionItem,
  upsertPeriodLog,
  upsertReflection,
  upsertWellnessLog,
} from './lib/firestoreApi';
import {
  ActiveRoute,
  AiMessage,
  BusinessProject,
  CalendarEventItem,
  CareerItem,
  DailyTask,
  FinanceRecord,
  Goal,
  Habit,
  PeriodLog,
  PrimaryTab,
  ReflectionEntry,
  UserPreferences,
  VisionItem,
  WellnessLog,
} from './types/herEra';
import { ErrorBoundary } from './components/ErrorBoundary';
import { AuthScreen, OnboardingWizard } from './components/AuthOnboarding';
import { DashboardHome } from './components/DashboardHome';
import { GoalsModule } from './components/GoalsModule';
import { VisionBoardModule } from './components/VisionBoardModule';
import { HabitsModule } from './components/HabitsModule';
import { ScheduleWakeupModule } from './components/ScheduleWakeupModule';
import { AiAgentModule } from './components/AiAgentModule';
import { FitnessWellnessModule, PrivatePeriodModule } from './components/PeriodWellnessModule';
import {
  BusinessModule,
  CareerModule,
  FinanceModule,
} from './components/CareerFinanceBusiness';
import {
  AnalyticsModule,
  CalendarIntegrationModule,
  JournalRomanticiseModule,
  SettingsModule,
} from './components/JournalAnalyticsCalendar';
import { OfflineIndicator, PWAInstallButton } from './components/PWAInstallControls';

function computeHabitStreak(completedDates: string[], restDays: number[]): { current: number } {
  const doneSet = new Set(completedDates);
  const restSet = new Set(restDays);
  let streak = 0;
  const cursor = new Date();
  for (let i = 0; i < 365; i++) {
    const str = cursor.toISOString().slice(0, 10);
    const wd = cursor.getDay();
    if (doneSet.has(str)) {
      streak += 1;
    } else if (restSet.has(wd)) {
      // Scheduled rest day does not break streak
    } else if (i === 0) {
      // Today not checked in yet — do not wipe prior streak until day passes
    } else {
      break;
    }
    cursor.setDate(cursor.getDate() - 1);
  }
  return { current: streak };
}

function HerEraAppInner() {
  const [authReady, setAuthReady] = useState(false);
  const [user, setUser] = useState<User | null>(null);
  const [authLoading, setAuthLoading] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [needsOnboarding, setNeedsOnboarding] = useState(false);
  const [dataLoading, setDataLoading] = useState(false);

  const [route, setRoute] = useState<ActiveRoute>('home');
  const [prefs, setPrefs] = useState<UserPreferences | null>(null);
  const [goals, setGoals] = useState<Goal[]>([]);
  const [visions, setVisions] = useState<VisionItem[]>([]);
  const [habits, setHabits] = useState<Habit[]>([]);
  const [tasks, setTasks] = useState<DailyTask[]>([]);
  const [periodLogs, setPeriodLogs] = useState<PeriodLog[]>([]);
  const [wellnessLogs, setWellnessLogs] = useState<WellnessLog[]>([]);
  const [careerItems, setCareerItems] = useState<CareerItem[]>([]);
  const [financeRecords, setFinanceRecords] = useState<FinanceRecord[]>([]);
  const [projects, setProjects] = useState<BusinessProject[]>([]);
  const [reflections, setReflections] = useState<ReflectionEntry[]>([]);
  const [aiMessages, setAiMessages] = useState<AiMessage[]>([]);

  // Google Calendar runtime state
  const [calendarEvents, setCalendarEvents] = useState<CalendarEventItem[]>([]);
  const [calendarConnected, setCalendarConnected] = useState(false);
  const [calendarLoading, setCalendarLoading] = useState(false);
  const [calendarError, setCalendarError] = useState<string | null>(null);

  useEffect(() => {
    testConnection();
    const unsub = subscribeAuth((u) => {
      setUser(u);
      setAuthReady(true);
    });
    return unsub;
  }, []);

  const loadAllUserData = useCallback(async (u: User) => {
    setDataLoading(true);
    try {
      const onboarded = await ensureUserAnchor(u.uid, u.displayName || 'Beautiful');
      let p = await loadPreferences(u.uid);
      if (!p) {
        const defaultPrefs: Omit<UserPreferences, 'id' | 'ownerId'> = {
          preferredName: (u.displayName || '').split(' ')[0] || 'Beautiful',
          wakeUpTime: '05:00',
          bedtimeTarget: '22:00',
          sleepHoursTarget: 7.5,
          alarmSound: 'champagne_chime',
          morningIntention: 'Show up with calm discipline and devotion to my dreams.',
          darkMode: false,
          notificationsEnabled: false,
          dashboardWidgets: DEFAULT_DASHBOARD_WIDGETS,
          morningChecklist: DEFAULT_MORNING_CHECKLIST,
        };
        await savePreferences(u.uid, defaultPrefs);
        p = await loadPreferences(u.uid);
      }
      setPrefs(p);
      setNeedsOnboarding(!onboarded);

      const [g, v, h, t, pl, wl, ci, fr, pr, rf, am] = await Promise.all([
        listGoals(u.uid),
        listVisionItems(u.uid),
        listHabits(u.uid),
        listTasks(u.uid),
        listPeriodLogs(u.uid),
        listWellnessLogs(u.uid),
        listCareerItems(u.uid),
        listFinanceRecords(u.uid),
        listProjects(u.uid),
        listReflections(u.uid),
        listAiMessages(u.uid),
      ]);
      setGoals(g);
      setVisions(v);
      setHabits(h);
      setTasks(t);
      setPeriodLogs(pl);
      setWellnessLogs(wl);
      setCareerItems(ci);
      setFinanceRecords(fr);
      setProjects(pr);
      setReflections(rf);
      setAiMessages(am);
    } finally {
      setDataLoading(false);
    }
  }, []);

  useEffect(() => {
    if (user) {
      loadAllUserData(user);
    }
  }, [user, loadAllUserData]);

  // Sync dark mode class on <html>
  useEffect(() => {
    if (prefs?.darkMode) {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }, [prefs?.darkMode]);

  const handleSignIn = async () => {
    setAuthLoading(true);
    setAuthError(null);
    try {
      await signInWithGoogle();
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'Google Sign-In failed.');
    } finally {
      setAuthLoading(false);
    }
  };

  const handleOnboardingComplete = async (opts: {
    preferredName: string;
    wakeUpTime: string;
    bedtimeTarget: string;
    sleepHoursTarget: number;
    morningIntention: string;
    loadSampleData: boolean;
  }) => {
    if (!user || !prefs) return;
    await savePreferences(user.uid, {
      ...prefs,
      preferredName: opts.preferredName,
      wakeUpTime: opts.wakeUpTime,
      bedtimeTarget: opts.bedtimeTarget,
      sleepHoursTarget: opts.sleepHoursTarget,
      morningIntention: opts.morningIntention,
    });
    if (opts.loadSampleData) {
      await importSampleStarterPack(user.uid);
    }
    await completeUserOnboarding(user.uid, opts.preferredName);
    await loadAllUserData(user);
    setNeedsOnboarding(false);
  };

  const handleUpdatePrefs = async (patch: Partial<UserPreferences>) => {
    if (!user || !prefs) return;
    const merged: UserPreferences = { ...prefs, ...patch };
    setPrefs(merged);
    await savePreferences(user.uid, merged);
  };

  const handleToggleHabitDate = async (habit: Habit, dateStr: string) => {
    if (!user) return;
    const exists = habit.completedDates.includes(dateStr);
    const nextDates = exists
      ? habit.completedDates.filter((d) => d !== dateStr)
      : [...habit.completedDates, dateStr].sort();
    const { current } = computeHabitStreak(nextDates, habit.restDays);
    const longest = Math.max(habit.longestStreak, current);
    await updateHabit(user.uid, habit.id, {
      completedDates: nextDates,
      currentStreak: current,
      longestStreak: longest,
    });
    setHabits(await listHabits(user.uid));
  };

  const handleConnectAndLoadCalendar = async () => {
    setCalendarLoading(true);
    setCalendarError(null);
    try {
      let token = getCalendarAccessToken();
      if (!token) {
        token = await authorizeGoogleCalendar();
      }
      const res = await fetch(`/api/calendar/events?timeMin=${encodeURIComponent(new Date().toISOString())}`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data?.error || 'Could not load calendar events.');
      setCalendarEvents(data.items || []);
      setCalendarConnected(true);
    } catch (err) {
      setCalendarError(err instanceof Error ? err.message : 'Calendar connection failed.');
    } finally {
      setCalendarLoading(false);
    }
  };

  const handleCreateCalendarEvent = async (payload: {
    summary: string;
    startIso: string;
    endIso: string;
    description?: string;
  }) => {
    const token = getCalendarAccessToken();
    if (!token) {
      await handleConnectAndLoadCalendar();
      return;
    }
    const res = await fetch('/api/calendar/events', {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(payload),
    });
    const data = await res.json();
    if (!res.ok) {
      setCalendarError(data?.error || 'Could not create calendar event.');
      return;
    }
    await handleConnectAndLoadCalendar();
  };

  if (!authReady) {
    return (
      <div className="min-h-screen bg-[#FFF9F5] flex items-center justify-center text-sm text-[#80566C]">
        Opening HER ERA AI...
      </div>
    );
  }

  if (!user) {
    return <AuthScreen onGoogleSignIn={handleSignIn} loading={authLoading} error={authError} />;
  }

  if (dataLoading || !prefs) {
    return (
      <div className="min-h-screen bg-[#FFF9F5] dark:bg-[#1D151A] flex items-center justify-center text-sm text-[#80566C] dark:text-[#F8E8EF]">
        Preparing your sanctuary...
      </div>
    );
  }

  if (needsOnboarding) {
    return <OnboardingWizard user={user} onComplete={handleOnboardingComplete} />;
  }

  const bottomTabs: Array<{ id: PrimaryTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'home', label: 'Home', icon: Home },
    { id: 'goals', label: 'My Goals', icon: Target },
    { id: 'vision', label: 'My Vision', icon: Image },
    { id: 'habits', label: 'My Habits', icon: CheckSquare },
    { id: 'agent', label: 'AI Agent', icon: Sparkles },
  ];

  const secondaryLinks: Array<{ id: ActiveRoute; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'schedule', label: 'Daily Planner', icon: Calendar },
    { id: 'wakeup', label: '5 AM Wake-Up', icon: AlarmClock },
    { id: 'period', label: 'Private Cycle', icon: HeartPulse },
    { id: 'fitness', label: 'Fitness', icon: TrendingUp },
    { id: 'career', label: 'Career Lab', icon: BookOpen },
    { id: 'finance', label: 'Finance', icon: Wallet },
    { id: 'business', label: 'Business', icon: Briefcase },
    { id: 'journal', label: 'Night Review', icon: MoonStar },
    { id: 'analytics', label: 'Analytics', icon: BarChart3 },
    { id: 'calendar', label: 'Calendar Sync', icon: Calendar },
    { id: 'settings', label: 'Settings', icon: Settings },
  ];

  return (
    <div className="min-h-screen bg-[#FFF9F5] dark:bg-[#1D151A] text-[#42353C] dark:text-[#F8E8EF] flex flex-col lg:flex-row">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:w-64 lg:flex-col lg:fixed lg:inset-y-0 bg-white dark:bg-[#241A20] border-r border-[#E9D8C5] dark:border-[#3D2D36] p-5 justify-between overflow-y-auto">
        <div className="space-y-6">
          <div>
            <p className="font-display text-2xl font-semibold tracking-tight">HER ERA AI</p>
            <p className="text-[11px] text-[#80566C] dark:text-[#D98BB7] mt-0.5">
              Romanticise Your Life. Discipline Your Dreams.
            </p>
          </div>

          <nav className="space-y-1">
            {bottomTabs.map((item) => {
              const Icon = item.icon;
              const active = route === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setRoute(item.id)}
                  className={`w-full flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                    active
                      ? 'bg-[#F8E8EF] dark:bg-[#3A2832] text-[#42353C] dark:text-[#FFF9F5]'
                      : 'text-[#80566C] dark:text-[#F8E8EF]/75 hover:bg-[#FFF9F5] dark:hover:bg-[#2A1F26]'
                  }`}
                >
                  <Icon className="w-4 h-4 text-[#D98BB7]" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>

          <div className="pt-4 border-t border-[#E9D8C5]/70 dark:border-[#3D2D36] space-y-1">
            {secondaryLinks.map((item) => {
              const Icon = item.icon;
              const active = route === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setRoute(item.id)}
                  className={`w-full flex items-center gap-3 px-3.5 py-2 rounded-xl text-xs font-medium transition-colors ${
                    active
                      ? 'bg-[#F8E8EF] dark:bg-[#3A2832] text-[#42353C] dark:text-[#FFF9F5]'
                      : 'text-[#80566C] dark:text-[#F8E8EF]/70 hover:bg-[#FFF9F5] dark:hover:bg-[#2A1F26]'
                  }`}
                >
                  <Icon className="w-3.5 h-3.5 text-[#D98BB7]" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div className="mt-6 space-y-2">
          <PWAInstallButton variant="full" />
          <button
            type="button"
            onClick={() => handleUpdatePrefs({ darkMode: !prefs.darkMode })}
            className="w-full flex items-center justify-center gap-2 py-2.5 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
          >
            {prefs.darkMode ? <Sun className="w-3.5 h-3.5 text-[#D98BB7]" /> : <MoonStar className="w-3.5 h-3.5" />}
            {prefs.darkMode ? 'Daylight Theme' : 'Evening Theme'}
          </button>
        </div>
      </aside>

      {/* Mobile Compact Top Header (<= 52px to respect 15% sticky budget) */}
      <header className="lg:hidden sticky top-0 z-30 h-12 px-4 bg-[#FFF9F5]/90 dark:bg-[#1D151A]/90 backdrop-blur-md border-b border-[#E9D8C5]/80 dark:border-[#3D2D36] flex items-center justify-between gap-4">
        <button
          type="button"
          onClick={() => setRoute('home')}
          className="font-display text-lg font-semibold whitespace-nowrap shrink-0"
        >
          HER ERA AI
        </button>
        <div className="flex items-center gap-2 shrink-0">
          <PWAInstallButton variant="compact" />
          <button
            type="button"
            onClick={() => setRoute('settings')}
            aria-label="Open Settings"
            className="w-9 h-9 rounded-xl flex items-center justify-center text-[#80566C] dark:text-[#F8E8EF]"
          >
            <Settings className="w-4 h-4" />
          </button>
        </div>
      </header>

      {/* Main Content Canvas */}
      <main className="flex-1 lg:pl-64 pb-20 lg:pb-8">
        <div className="max-w-6xl mx-auto px-4 sm:px-8 pt-6 sm:pt-8">
          {route === 'home' && (
            <DashboardHome
              prefs={prefs}
              goals={goals}
              habits={habits}
              tasks={tasks}
              visions={visions}
              wellnessLogs={wellnessLogs}
              careerItems={careerItems}
              financeRecords={financeRecords}
              projects={projects}
              onNavigate={setRoute}
              onToggleHabitToday={(h) => handleToggleHabitDate(h, todayDateStr())}
              onUpdateIntention={(morningIntention) => handleUpdatePrefs({ morningIntention })}
              onUpdateWidgets={(dashboardWidgets) => handleUpdatePrefs({ dashboardWidgets })}
            />
          )}

          {route === 'goals' && (
            <GoalsModule
              goals={goals}
              onCreateGoal={async (g) => {
                await createGoal(user.uid, g);
                setGoals(await listGoals(user.uid));
              }}
              onUpdateGoal={async (id, patch) => {
                await updateGoal(user.uid, id, patch);
                setGoals(await listGoals(user.uid));
              }}
              onDeleteGoal={async (id) => {
                await deleteDocByPath(user.uid, 'goals', id);
                setGoals(await listGoals(user.uid));
              }}
            />
          )}

          {route === 'vision' && (
            <VisionBoardModule
              visions={visions}
              goals={goals}
              onCreateVision={async (v) => {
                await createVisionItem(user.uid, v);
                setVisions(await listVisionItems(user.uid));
              }}
              onUpdateVision={async (id, patch) => {
                await updateVisionItem(user.uid, id, patch);
                setVisions(await listVisionItems(user.uid));
              }}
              onDeleteVision={async (id) => {
                await deleteDocByPath(user.uid, 'visionItems', id);
                setVisions(await listVisionItems(user.uid));
              }}
              onCreateGoalFromVision={async (g) => {
                await createGoal(user.uid, g);
                setGoals(await listGoals(user.uid));
              }}
            />
          )}

          {route === 'habits' && (
            <HabitsModule
              habits={habits}
              onCreateHabit={async (h) => {
                await createHabit(user.uid, h);
                setHabits(await listHabits(user.uid));
              }}
              onToggleHabitDate={handleToggleHabitDate}
              onDeleteHabit={async (id) => {
                await deleteDocByPath(user.uid, 'habits', id);
                setHabits(await listHabits(user.uid));
              }}
            />
          )}

          {route === 'agent' && (
            <AiAgentModule
              prefs={prefs}
              goals={goals}
              habits={habits}
              tasks={tasks}
              wellnessLogs={wellnessLogs}
              messages={aiMessages}
              onSaveMessage={async (msg) => {
                const id = await createAiMessage(user.uid, msg);
                setAiMessages(await listAiMessages(user.uid));
                return id;
              }}
              onUpdateMessageStatus={async (id, status) => {
                await updateAiMessageStatus(user.uid, id, status);
                setAiMessages(await listAiMessages(user.uid));
              }}
              onCreateTask={async (t) => {
                await createTask(user.uid, t);
                setTasks(await listTasks(user.uid));
              }}
            />
          )}

          {(route === 'schedule' || route === 'wakeup') && (
            <ScheduleWakeupModule
              mode={route}
              prefs={prefs}
              tasks={tasks}
              goals={goals}
              wellnessLogs={wellnessLogs}
              calendarEvents={calendarEvents}
              onSavePreferences={handleUpdatePrefs}
              onCreateTask={async (t) => {
                await createTask(user.uid, t);
                setTasks(await listTasks(user.uid));
              }}
              onUpdateTask={async (id, patch) => {
                await updateTask(user.uid, id, patch);
                setTasks(await listTasks(user.uid));
              }}
              onDeleteTask={async (id) => {
                await deleteDocByPath(user.uid, 'tasks', id);
                setTasks(await listTasks(user.uid));
              }}
            />
          )}

          {route === 'period' && (
            <PrivatePeriodModule
              logs={periodLogs}
              onSaveLog={async (log) => {
                await upsertPeriodLog(user.uid, log);
                setPeriodLogs(await listPeriodLogs(user.uid));
              }}
              onDeleteLog={async (id) => {
                await deleteDocByPath(user.uid, 'periodLogs', id);
                setPeriodLogs(await listPeriodLogs(user.uid));
              }}
            />
          )}

          {route === 'fitness' && (
            <FitnessWellnessModule
              logs={wellnessLogs}
              onSaveLog={async (w) => {
                await upsertWellnessLog(user.uid, w);
                setWellnessLogs(await listWellnessLogs(user.uid));
              }}
            />
          )}

          {route === 'career' && (
            <CareerModule
              items={careerItems}
              onCreate={async (item) => {
                await createCareerItem(user.uid, item);
                setCareerItems(await listCareerItems(user.uid));
              }}
              onUpdate={async (id, patch) => {
                await updateCareerItem(user.uid, id, patch);
                setCareerItems(await listCareerItems(user.uid));
              }}
              onDelete={async (id) => {
                await deleteDocByPath(user.uid, 'careerItems', id);
                setCareerItems(await listCareerItems(user.uid));
              }}
            />
          )}

          {route === 'finance' && (
            <FinanceModule
              records={financeRecords}
              onCreate={async (r) => {
                await createFinanceRecord(user.uid, r);
                setFinanceRecords(await listFinanceRecords(user.uid));
              }}
              onDelete={async (id) => {
                await deleteDocByPath(user.uid, 'financeRecords', id);
                setFinanceRecords(await listFinanceRecords(user.uid));
              }}
            />
          )}

          {route === 'business' && (
            <BusinessModule
              projects={projects}
              onCreate={async (p) => {
                await createProject(user.uid, p);
                setProjects(await listProjects(user.uid));
              }}
              onUpdate={async (id, patch) => {
                await updateProject(user.uid, id, patch);
                setProjects(await listProjects(user.uid));
              }}
              onDelete={async (id) => {
                await deleteDocByPath(user.uid, 'projects', id);
                setProjects(await listProjects(user.uid));
              }}
            />
          )}

          {route === 'journal' && (
            <JournalRomanticiseModule
              reflections={reflections}
              onSaveReflection={async (r) => {
                await upsertReflection(user.uid, r);
                setReflections(await listReflections(user.uid));
              }}
            />
          )}

          {route === 'analytics' && (
            <AnalyticsModule
              goals={goals}
              habits={habits}
              tasks={tasks}
              wellnessLogs={wellnessLogs}
              financeRecords={financeRecords}
            />
          )}

          {route === 'calendar' && (
            <CalendarIntegrationModule
              events={calendarEvents}
              connected={calendarConnected}
              loading={calendarLoading}
              error={calendarError}
              onConnectAndLoad={handleConnectAndLoadCalendar}
              onCreateCalendarEvent={handleCreateCalendarEvent}
            />
          )}

          {route === 'settings' && (
            <SettingsModule
              prefs={prefs}
              onUpdatePrefs={handleUpdatePrefs}
              onImportSamplePack={async () => {
                await importSampleStarterPack(user.uid);
                await loadAllUserData(user);
              }}
              onLogout={logoutUser}
            />
          )}
        </div>

        <footer className="max-w-6xl mx-auto px-4 sm:px-8 pt-6 pb-4 mt-8 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] text-center text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60">
          © 2026 HER ERA AI · Developed by Pratibha Bharti
        </footer>
      </main>

      {/* Mobile Fixed Bottom Tab Bar (5 tabs, <= 64px height) */}
      <nav className="lg:hidden fixed bottom-0 left-0 right-0 z-40 h-16 bg-white/95 dark:bg-[#241A20]/95 backdrop-blur-md border-t border-[#E9D8C5] dark:border-[#3D2D36] grid grid-cols-5 items-center">
        {bottomTabs.map((tab) => {
          const Icon = tab.icon;
          const active = route === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setRoute(tab.id)}
              className={`min-h-[44px] flex flex-col items-center justify-center gap-0.5 ${
                active ? 'text-[#D98BB7]' : 'text-[#80566C] dark:text-[#F8E8EF]/70'
              }`}
            >
              <Icon className="w-5 h-5" />
              <span className="text-[10px] font-medium tracking-tight">{tab.label}</span>
            </button>
          );
        })}
      </nav>

      <OfflineIndicator />
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <HerEraAppInner />
    </ErrorBoundary>
  );
}
