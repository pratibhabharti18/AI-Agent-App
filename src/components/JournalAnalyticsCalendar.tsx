import React, { useMemo, useState } from 'react';
import { Calendar, MoonStar, Sparkles, Sun } from 'lucide-react';
import { PWAInstallButton } from './PWAInstallControls';
import {
  CalendarEventItem,
  DailyTask,
  FinanceRecord,
  Goal,
  Habit,
  ReflectionEntry,
  UserPreferences,
  WellnessLog,
} from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

export const JournalRomanticiseModule: React.FC<{
  reflections: ReflectionEntry[];
  onSaveReflection: (r: Omit<ReflectionEntry, 'id' | 'ownerId'>) => Promise<void>;
}> = ({ reflections, onSaveReflection }) => {
  const today = todayDateStr();
  const [topThreeDone, setTopThreeDone] = useState(false);
  const [routineFollowed, setRoutineFollowed] = useState(false);
  const [exercised, setExercised] = useState(false);
  const [learnedSomething, setLearnedSomething] = useState(false);
  const [financesManaged, setFinancesManaged] = useState(false);
  const [mood, setMood] = useState('Grounded & Proud');
  const [happyMoment, setHappyMoment] = useState('');
  const [tomorrowImprovement, setTomorrowImprovement] = useState('');
  const [gratitudeNote, setGratitudeNote] = useState('');
  const [romanticise, setRomanticise] = useState<{
    affirmation: string;
    ritualIdea: string;
    outfitAndGroomingNote: string;
    journalingPrompt: string;
    readingOrCreativeSuggestion: string;
  } | null>(null);
  const [loadingRom, setLoadingRom] = useState(false);

  const score =
    [topThreeDone, routineFollowed, exercised, learnedSomething, financesManaged].filter(Boolean).length * 20;

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    await onSaveReflection({
      date: today,
      topThreeDone,
      routineFollowed,
      exercised,
      learnedSomething,
      financesManaged,
      mood,
      happyMoment,
      tomorrowImprovement,
      gratitudeNote,
      productivityScore: score,
    });
    setHappyMoment('');
    setTomorrowImprovement('');
    setGratitudeNote('');
  };

  const generateRomanticise = async () => {
    setLoadingRom(true);
    try {
      const hour = new Date().getHours();
      const res = await fetch('/api/ai/romanticise', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          mood,
          timeOfDay: hour < 12 ? 'morning' : hour < 17 ? 'afternoon' : 'evening',
        }),
      });
      const data = await res.json();
      if (data?.affirmation) setRomanticise(data);
    } finally {
      setLoadingRom(false);
    }
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Evening Closure · Romanticise Your Life
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">
            Night Review & Lifestyle Rituals
          </h1>
        </div>
        <button
          type="button"
          onClick={generateRomanticise}
          disabled={loadingRom}
          className="inline-flex items-center gap-1.5 px-5 h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
        >
          <Sparkles className="w-4 h-4" />
          {loadingRom ? 'Curating...' : 'Romanticise My Day'}
        </button>
      </div>

      {romanticise && (
        <div className="bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] rounded-3xl p-6 space-y-2.5 text-sm">
          <p className="font-display text-2xl font-semibold italic">“{romanticise.affirmation}”</p>
          <p className="text-xs"><strong>Ritual Idea:</strong> {romanticise.ritualIdea}</p>
          <p className="text-xs"><strong>Style & Skincare Note:</strong> {romanticise.outfitAndGroomingNote}</p>
          <p className="text-xs"><strong>Journaling Prompt:</strong> {romanticise.journalingPrompt}</p>
          <p className="text-xs"><strong>Reading & Creative Spark:</strong> {romanticise.readingOrCreativeSuggestion}</p>
        </div>
      )}

      <form
        onSubmit={handleSave}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4"
      >
        <div className="flex items-center justify-between">
          <h2 className="font-display text-2xl font-semibold flex items-center gap-2">
            <MoonStar className="w-5 h-5 text-[#D98BB7]" />
            Night Review ({today})
          </h2>
          <span className="font-mono-num text-sm font-semibold text-[#80566C] dark:text-[#D98BB7]">
            Score: {score}/100
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
          {[
            { label: 'Completed Top 3 Priorities', val: topThreeDone, set: setTopThreeDone },
            { label: 'Followed Planned Routine', val: routineFollowed, set: setRoutineFollowed },
            { label: 'Moved & Exercised', val: exercised, set: setExercised },
            { label: 'Learned Something New', val: learnedSomething, set: setLearnedSomething },
            { label: 'Managed Finances Mindfully', val: financesManaged, set: setFinancesManaged },
          ].map((item) => (
            <button
              key={item.label}
              type="button"
              onClick={() => item.set(!item.val)}
              className={`p-3 rounded-xl border text-xs font-medium text-left ${
                item.val
                  ? 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7]'
                  : 'border-[#E9D8C5] dark:border-[#3D2D36]'
              }`}
            >
              {item.val ? '✓ ' : '○ '}
              {item.label}
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <input
            type="text"
            placeholder="How was your mood today?"
            value={mood}
            onChange={(e) => setMood(e.target.value)}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <input
            type="text"
            placeholder="What made you happy today?"
            value={happyMoment}
            onChange={(e) => setHappyMoment(e.target.value)}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
        </div>
        <textarea
          rows={2}
          placeholder="Gratitude note..."
          value={gratitudeNote}
          onChange={(e) => setGratitudeNote(e.target.value)}
          className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />
        <textarea
          rows={2}
          placeholder="One gentle improvement for tomorrow..."
          value={tomorrowImprovement}
          onChange={(e) => setTomorrowImprovement(e.target.value)}
          className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />

        <div className="flex justify-end">
          <button
            type="submit"
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
          >
            Save Evening Reflection
          </button>
        </div>
      </form>

      {reflections.length > 0 && (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3">
          <h3 className="font-display text-2xl font-semibold">Reflection Archive</h3>
          <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
            {reflections.map((r) => (
              <div key={r.id} className="py-3 text-xs space-y-1">
                <p className="font-semibold font-mono-num">
                  {r.date} · {r.mood} · Score {r.productivityScore}/100
                </p>
                {r.happyMoment && <p>Joy: {r.happyMoment}</p>}
                {r.gratitudeNote && <p className="opacity-80">Gratitude: {r.gratitudeNote}</p>}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export const AnalyticsModule: React.FC<{
  goals: Goal[];
  habits: Habit[];
  tasks: DailyTask[];
  wellnessLogs: WellnessLog[];
  financeRecords: FinanceRecord[];
}> = ({ goals, habits, tasks, wellnessLogs, financeRecords }) => {
  const [report, setReport] = useState<{
    executiveSummary: string;
    patternObservation: string;
    celebratedWins: string[];
    nextWeekPriorities: string[];
    compassionateAdvice: string;
  } | null>(null);
  const [loading, setLoading] = useState(false);

  const summary = useMemo(() => {
    const completed = tasks.filter((t) => t.status === 'completed').length;
    const missed = tasks.filter((t) => t.status === 'missed').length;
    const postponed = tasks.filter((t) => t.status === 'postponed').length;
    const rate = tasks.length > 0 ? Math.round((completed / tasks.length) * 100) : 0;
    const learningMinutes = tasks
      .filter((t) => t.status === 'completed' && t.category.toLowerCase().includes('career'))
      .reduce((s, t) => s + (t.actualMinutes || t.durationMinutes), 0);
    const workouts = wellnessLogs.filter((w) => w.workoutMinutes > 0).length;
    return { completed, missed, postponed, rate, learningHours: (learningMinutes / 60).toFixed(1), workouts };
  }, [tasks, wellnessLogs]);

  const generateWeeklyReport = async () => {
    setLoading(true);
    try {
      const res = await fetch('/api/ai/weekly-report', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          stats: {
            ...summary,
            goalsCount: goals.length,
            habitsCount: habits.length,
            missedReasons: tasks.filter((t) => t.missedReason).map((t) => t.missedReason),
            financeCount: financeRecords.length,
          },
        }),
      });
      const data = await res.json();
      if (data?.executiveSummary) setReport(data);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Weekly & Monthly Intelligence (Private Cycle Health Excluded)
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">Life Analytics</h1>
        </div>
        <button
          type="button"
          onClick={generateWeeklyReport}
          disabled={loading}
          className="inline-flex items-center gap-1.5 px-5 h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
        >
          <Sparkles className="w-4 h-4" />
          {loading ? 'Analyzing Patterns...' : 'Generate AI Weekly Review'}
        </button>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Tasks Verified Done</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{summary.completed}</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Completion Rate</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{summary.rate}%</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Verified Learning</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{summary.learningHours} hrs</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Workout Sessions</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{summary.workouts}</p>
        </div>
      </div>

      {report && (
        <div className="bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] rounded-3xl p-6 space-y-3 text-xs leading-relaxed">
          <h2 className="font-display text-2xl font-semibold">AI Weekly Executive Review</h2>
          <p>{report.executiveSummary}</p>
          <p><strong>Pattern Observation:</strong> {report.patternObservation}</p>
          <div>
            <strong>Next Week&apos;s Top Three Priorities:</strong>
            <ul className="list-disc pl-5 mt-1 space-y-0.5">
              {report.nextWeekPriorities.map((p, i) => (
                <li key={i}>{p}</li>
              ))}
            </ul>
          </div>
          <p className="italic">{report.compassionateAdvice}</p>
        </div>
      )}
    </div>
  );
};

export const CalendarIntegrationModule: React.FC<{
  events: CalendarEventItem[];
  connected: boolean;
  loading: boolean;
  error: string | null;
  onConnectAndLoad: () => Promise<void>;
  onCreateCalendarEvent: (payload: { summary: string; startIso: string; endIso: string; description?: string }) => Promise<void>;
}> = ({ events, connected, loading, error, onConnectAndLoad, onCreateCalendarEvent }) => {
  const [summary, setSummary] = useState('');
  const [date, setDate] = useState(todayDateStr());
  const [startTime, setStartTime] = useState('10:00');
  const [durationMins] = useState(60);
  const [pendingConfirm, setPendingConfirm] = useState<{
    summary: string;
    startIso: string;
    endIso: string;
  } | null>(null);

  const prepareCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!summary.trim()) return;
    const start = new Date(`${date}T${startTime}:00`);
    const end = new Date(start.getTime() + durationMins * 60000);
    setPendingConfirm({
      summary: summary.trim(),
      startIso: start.toISOString(),
      endIso: end.toISOString(),
    });
  };

  const confirmCreate = async () => {
    if (!pendingConfirm) return;
    await onCreateCalendarEvent(pendingConfirm);
    setPendingConfirm(null);
    setSummary('');
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Explicit User Authorization · Conflict-Free Scheduling
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">Google Calendar Sync</h1>
        </div>
        <button
          type="button"
          onClick={onConnectAndLoad}
          disabled={loading}
          className="inline-flex items-center gap-2 px-5 h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
        >
          <Calendar className="w-4 h-4" />
          {loading ? 'Syncing...' : connected ? 'Refresh Calendar Events' : 'Connect Google Calendar'}
        </button>
      </div>

      {error && (
        <div className="p-4 rounded-2xl bg-[#F8E8EF] border border-[#D98BB7] text-xs text-[#80566C]">
          {error}
        </div>
      )}

      {!connected ? (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-8 text-center space-y-3">
          <p className="font-display text-2xl font-semibold">Connect with Explicit Permission</p>
          <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/75 max-w-md mx-auto">
            HER ERA AI only reads or creates Google Calendar events when you authorize access.
            Tokens remain in memory for your active session.
          </p>
          <button
            type="button"
            onClick={onConnectAndLoad}
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
          >
            Authorize & Sync Calendar
          </button>
        </div>
      ) : (
        <>
          <form
            onSubmit={prepareCreate}
            className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 grid grid-cols-1 sm:grid-cols-5 gap-3"
          >
            <input
              type="text"
              required
              placeholder="New calendar event title"
              value={summary}
              onChange={(e) => setSummary(e.target.value)}
              className="sm:col-span-2 px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <input
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <input
              type="time"
              value={startTime}
              onChange={(e) => setStartTime(e.target.value)}
              className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
            <button
              type="submit"
              className="h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
            >
              Add Event ({durationMins}m)
            </button>
          </form>

          {pendingConfirm && (
            <div className="p-5 rounded-3xl bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] space-y-3">
              <p className="text-xs font-semibold text-[#80566C]">
                Confirm Google Calendar Mutation
              </p>
              <p className="text-sm">
                Create event <strong>{pendingConfirm.summary}</strong> from{' '}
                <span className="font-mono-num">{new Date(pendingConfirm.startIso).toLocaleString()}</span> to{' '}
                <span className="font-mono-num">{new Date(pendingConfirm.endIso).toLocaleTimeString()}</span>?
              </p>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={confirmCreate}
                  className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
                >
                  Confirm & Create Event
                </button>
                <button
                  type="button"
                  onClick={() => setPendingConfirm(null)}
                  className="px-4 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
                >
                  Cancel
                </button>
              </div>
            </div>
          )}

          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3">
            <h2 className="font-display text-2xl font-semibold">Upcoming Events ({events.length})</h2>
            {events.length === 0 ? (
              <p className="text-sm text-[#80566C]">No upcoming events found on your primary calendar.</p>
            ) : (
              <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
                {events.map((ev) => (
                  <div key={ev.id} className="py-3 text-xs flex justify-between gap-3">
                    <span className="font-semibold">{ev.summary || '(No title)'}</span>
                    <span className="font-mono-num text-[#80566C]">
                      {ev.start?.dateTime
                        ? new Date(ev.start.dateTime).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
                        : ev.start?.date || ''}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};

export const SettingsModule: React.FC<{
  prefs: UserPreferences;
  onUpdatePrefs: (patch: Partial<UserPreferences>) => Promise<void>;
  onImportSamplePack: () => Promise<void>;
  onLogout: () => Promise<void>;
}> = ({ prefs, onUpdatePrefs, onImportSamplePack, onLogout }) => {
  const [importing, setImporting] = useState(false);

  const handleSample = async () => {
    setImporting(true);
    try {
      await onImportSamplePack();
    } finally {
      setImporting(false);
    }
  };

  return (
    <div className="space-y-6 pb-8">
      <div>
        <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
          Appearance · Quiet Hours · Account Privacy
        </p>
        <h1 className="font-display text-3xl sm:text-4xl font-semibold">Settings</h1>
      </div>

      <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4">
        <div className="flex items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold">Dark Mode Sanctuary</p>
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">
              Switch between warm cream daylight and soft evening plum.
            </p>
          </div>
          <button
            type="button"
            onClick={() => onUpdatePrefs({ darkMode: !prefs.darkMode })}
            className="px-4 h-10 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium inline-flex items-center gap-2"
          >
            {prefs.darkMode ? <Sun className="w-4 h-4 text-[#D98BB7]" /> : <MoonStar className="w-4 h-4 text-[#80566C]" />}
            {prefs.darkMode ? 'Light Mode' : 'Dark Mode'}
          </button>
        </div>

        <div className="pt-4 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] flex items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold">Sample Starter Pack</p>
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">
              Add sample starter goals, visions, and habits (explicitly labeled as sample).
            </p>
          </div>
          <button
            type="button"
            onClick={handleSample}
            disabled={importing}
            className="px-4 h-10 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
          >
            {importing ? 'Importing...' : 'Load Sample Pack'}
          </button>
        </div>

        <div className="pt-4 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold">Android & Mobile App</p>
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">
              Install HER ERA AI to your Android home screen for standalone full-screen mode and offline caching.
            </p>
          </div>
          <div className="sm:w-48 shrink-0">
            <PWAInstallButton variant="full" />
          </div>
        </div>

        <div className="pt-4 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] flex items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold">Sign Out</p>
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">
              Clears active session and any in-memory calendar access tokens.
            </p>
          </div>
          <button
            type="button"
            onClick={onLogout}
            className="px-4 h-10 rounded-xl bg-[#42353C] text-white text-xs font-medium"
          >
            Sign Out
          </button>
        </div>
      </div>
    </div>
  );
};
