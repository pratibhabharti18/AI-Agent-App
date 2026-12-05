import React, { useEffect, useMemo, useState } from 'react';
import {
  AlarmClock,
  ArrowDown,
  ArrowUp,
  Bell,
  CheckCircle2,
  Clock,
  Pause,
  Play,
  Plus,
  Sparkles,
  Trash2,
  Volume2,
} from 'lucide-react';
import {
  CalendarEventItem,
  DailyTask,
  Goal,
  TaskPriority,
  UserPreferences,
  WellnessLog,
} from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

interface ScheduleWakeupModuleProps {
  mode: 'schedule' | 'wakeup';
  prefs: UserPreferences;
  tasks: DailyTask[];
  goals: Goal[];
  wellnessLogs: WellnessLog[];
  calendarEvents: CalendarEventItem[];
  onSavePreferences: (patch: Partial<UserPreferences>) => Promise<void>;
  onCreateTask: (t: Omit<DailyTask, 'id' | 'ownerId'>) => Promise<void>;
  onUpdateTask: (id: string, patch: Partial<DailyTask>) => Promise<void>;
  onDeleteTask: (id: string) => Promise<void>;
}

function playGentleChime(sound: UserPreferences['alarmSound']) {
  try {
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const notes =
      sound === 'morning_harp'
        ? [523.25, 659.25, 783.99, 1046.5]
        : sound === 'soft_piano'
          ? [440, 554.37, 659.25]
          : sound === 'sunrise_bell'
            ? [587.33, 880]
            : [523.25, 659.25, 987.77];

    notes.forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      const start = ctx.currentTime + idx * 0.22;
      gain.gain.setValueAtTime(0.001, start);
      gain.gain.exponentialRampToValueAtTime(0.14, start + 0.05);
      gain.gain.exponentialRampToValueAtTime(0.0001, start + 1.1);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(start);
      osc.stop(start + 1.15);
    });
  } catch {
    // Web Audio blocked before gesture
  }
}

function computePlannedSleepHours(bed: string, wake: string): number {
  const [bh, bm] = bed.split(':').map(Number);
  const [wh, wm] = wake.split(':').map(Number);
  if (Number.isNaN(bh) || Number.isNaN(wh)) return 7.5;
  let mins = wh * 60 + wm - (bh * 60 + bm);
  if (mins <= 0) mins += 24 * 60;
  return Math.round((mins / 60) * 10) / 10;
}

export const ScheduleWakeupModule: React.FC<ScheduleWakeupModuleProps> = ({
  mode,
  prefs,
  tasks,
  goals,
  wellnessLogs,
  calendarEvents,
  onSavePreferences,
  onCreateTask,
  onUpdateTask,
  onDeleteTask,
}) => {
  const today = todayDateStr();
  const [selectedDate, setSelectedDate] = useState(today);

  // Wake-up controls
  const [wakeUpTime, setWakeUpTime] = useState(prefs.wakeUpTime);
  const [bedtimeTarget, setBedtimeTarget] = useState(prefs.bedtimeTarget);
  const [alarmSound, setAlarmSound] = useState(prefs.alarmSound);
  const [awakeConfirmed, setAwakeConfirmed] = useState(false);
  const [snoozedUntil, setSnoozedUntil] = useState<string | null>(null);
  const [checkedMorning, setCheckedMorning] = useState<Record<number, boolean>>({});
  const [newChecklistStep, setNewChecklistStep] = useState('');

  // Task creation & accountability
  const [showTaskForm, setShowTaskForm] = useState(false);
  const [title, setTitle] = useState('');
  const [startTime, setStartTime] = useState('09:00');
  const [durationMinutes, setDurationMinutes] = useState(45);
  const [category, setCategory] = useState('Career & Learning');
  const [priority, setPriority] = useState<TaskPriority>('important');

  // Focus Timer (Level 2 Verification)
  const [activeTimerTaskId, setActiveTimerTaskId] = useState<string | null>(null);
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [timerRunning, setTimerRunning] = useState(false);

  // Evidence & AI Evaluation (Level 3 & 5 Verification)
  const [inspectTaskId, setInspectTaskId] = useState<string | null>(null);
  const [proofText, setProofText] = useState('');
  const [missedReasonDraft, setMissedReasonDraft] = useState('');
  const [evaluating, setEvaluating] = useState(false);

  // AI Daily Plan proposal (requires approval!)
  const [aiPlan, setAiPlan] = useState<{
    morningGreeting: string;
    sleepAdvisory: string;
    topThreePriorities: string[];
    scheduleBlocks: Array<{
      title: string;
      startTime: string;
      durationMinutes: number;
      category: string;
      priority: TaskPriority;
      rationale: string;
    }>;
  } | null>(null);
  const [planningAi, setPlanningAi] = useState(false);

  useEffect(() => {
    if (!timerRunning) return;
    const id = window.setInterval(() => {
      setTimerSeconds((s) => s + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [timerRunning]);

  const plannedSleep = computePlannedSleepHours(bedtimeTarget, wakeUpTime);
  const latestWellness = wellnessLogs[wellnessLogs.length - 1];
  const actualRecentSleep = latestWellness?.sleepHours ?? plannedSleep;

  const dayTasks = useMemo(
    () =>
      tasks
        .filter((t) => t.date === selectedDate)
        .sort((a, b) => a.startTime.localeCompare(b.startTime)),
    [tasks, selectedDate]
  );

  const accountabilityStats = useMemo(() => {
    const planned = dayTasks.length;
    const completed = dayTasks.filter((t) => t.status === 'completed').length;
    const missed = dayTasks.filter((t) => t.status === 'missed').length;
    const postponed = dayTasks.filter((t) => t.status === 'postponed').length;
    const rate = planned > 0 ? Math.round((completed / planned) * 100) : 0;
    return { planned, completed, missed, postponed, rate };
  }, [dayTasks]);

  const handleSaveWakeSettings = async () => {
    await onSavePreferences({ wakeUpTime, bedtimeTarget, alarmSound });
  };

  const handleRequestNotifPermission = async () => {
    if ('Notification' in window) {
      const res = await Notification.requestPermission();
      if (res === 'granted') {
        await onSavePreferences({ notificationsEnabled: true });
        new Notification('HER ERA AI Morning Sanctuary', {
          body: `Your ${wakeUpTime} wake-up reminder is active.`,
        });
      }
    }
  };

  const handleAddChecklistStep = async () => {
    if (!newChecklistStep.trim()) return;
    const next = [...prefs.morningChecklist, newChecklistStep.trim()].slice(0, 20);
    await onSavePreferences({ morningChecklist: next });
    setNewChecklistStep('');
  };

  const handleGenerateAiDay = async () => {
    setPlanningAi(true);
    try {
      const res = await fetch('/api/ai/plan-day', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          context: {
            date: selectedDate,
            wakeUpTime,
            sleepHours: actualRecentSleep,
            energyLevel: latestWellness?.energyLevel ?? 7,
            goals: goals.map((g) => ({ title: g.title, priority: g.priority, status: g.status })),
            pendingTasks: dayTasks.filter((t) => t.status === 'pending').map((t) => t.title),
            calendarEvents: calendarEvents.map((e) => ({ summary: e.summary, start: e.start })),
          },
        }),
      });
      const data = await res.json();
      if (data?.scheduleBlocks) setAiPlan(data);
    } finally {
      setPlanningAi(false);
    }
  };

  const handleApproveAiSchedule = async () => {
    if (!aiPlan) return;
    for (const block of aiPlan.scheduleBlocks.slice(0, 8)) {
      await onCreateTask({
        title: block.title,
        date: selectedDate,
        startTime: /^\d{2}:\d{2}$/.test(block.startTime) ? block.startTime : '09:00',
        durationMinutes: Math.max(15, Math.min(240, Number(block.durationMinutes) || 30)),
        actualMinutes: 0,
        category: block.category || 'Personal Development',
        priority: block.priority || 'normal',
        status: 'pending',
        verificationType: 'none',
      });
    }
    setAiPlan(null);
  };

  const handleCreateTask = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await onCreateTask({
      title: title.trim(),
      date: selectedDate,
      startTime,
      durationMinutes,
      actualMinutes: 0,
      category,
      priority,
      status: 'pending',
      verificationType: 'none',
    });
    setTitle('');
    setShowTaskForm(false);
  };

  const handleCompleteTimer = async (task: DailyTask) => {
    const mins = Math.max(1, Math.round(timerSeconds / 60));
    setTimerRunning(false);
    setActiveTimerTaskId(null);
    setTimerSeconds(0);
    await onUpdateTask(task.id, {
      status: 'completed',
      verificationType: 'timer',
      actualMinutes: mins,
    });
  };

  const handleSubmitEvidenceAndAiEval = async (task: DailyTask, runAi: boolean) => {
    if (!proofText.trim()) return;
    setEvaluating(true);
    try {
      let aiFeedback = '';
      if (runAi) {
        const res = await fetch('/api/ai/evaluate-work', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ taskTitle: task.title, submission: proofText }),
        });
        const data = await res.json();
        aiFeedback = data?.feedback ? `${data.feedback} Next: ${data.nextStep || ''}` : '';
      }
      await onUpdateTask(task.id, {
        status: 'completed',
        verificationType: runAi ? 'ai_evaluated' : 'evidence',
        proofNote: proofText.trim(),
        aiEvaluation: aiFeedback,
        actualMinutes: task.actualMinutes || task.durationMinutes,
      });
      setProofText('');
      setInspectTaskId(null);
    } finally {
      setEvaluating(false);
    }
  };

  const shiftTime = async (task: DailyTask, deltaMins: number) => {
    const [h, m] = task.startTime.split(':').map(Number);
    const total = Math.max(5 * 60, Math.min(23 * 60, h * 60 + m + deltaMins));
    const nh = String(Math.floor(total / 60)).padStart(2, '0');
    const nm = String(total % 60).padStart(2, '0');
    await onUpdateTask(task.id, { startTime: `${nh}:${nm}` });
  };

  return (
    <div className="space-y-6 pb-8">
      {mode === 'wakeup' && (
        <section className="space-y-6">
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 sm:p-8 space-y-5">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div>
                <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
                  5 AM Morning Sanctuary · Sleep-Aware Alarm
                </p>
                <h1 className="font-display text-3xl sm:text-4xl font-semibold">
                  Wake-Up Manager & Morning Ritual
                </h1>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => playGentleChime(alarmSound)}
                  className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium"
                >
                  <Volume2 className="w-4 h-4 text-[#D98BB7]" />
                  Preview Sound
                </button>
                <button
                  type="button"
                  onClick={handleRequestNotifPermission}
                  className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
                >
                  <Bell className="w-4 h-4 text-[#D98BB7]" />
                  Enable Browser Alerts
                </button>
              </div>
            </div>

            {plannedSleep < 6.5 && (
              <div className="p-4 rounded-2xl bg-[#F8E8EF] dark:bg-[#3A2832] border border-[#D98BB7] text-xs text-[#42353C] dark:text-[#F8E8EF]">
                Sleep Protection Advisory: Your current bedtime ({bedtimeTarget}) to wake-up ({wakeUpTime})
                gives {plannedSleep} hours of rest. Prioritize 7–8 hours of sleep before forcing a 5:00 AM alarm.
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1">
                  Wake-Up Time
                </label>
                <input
                  type="time"
                  value={wakeUpTime}
                  onChange={(e) => setWakeUpTime(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1">
                  Bedtime Target
                </label>
                <input
                  type="time"
                  value={bedtimeTarget}
                  onChange={(e) => setBedtimeTarget(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1">
                  Gentle Alarm Chime
                </label>
                <select
                  value={alarmSound}
                  onChange={(e) => setAlarmSound(e.target.value as UserPreferences['alarmSound'])}
                  className="w-full px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
                >
                  <option value="champagne_chime">Champagne Chime</option>
                  <option value="morning_harp">Morning Harp</option>
                  <option value="soft_piano">Soft Piano</option>
                  <option value="sunrise_bell">Sunrise Bell</option>
                </select>
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setAwakeConfirmed(true);
                    setSnoozedUntil(null);
                  }}
                  className={`px-4 h-10 rounded-xl text-xs font-medium ${
                    awakeConfirmed
                      ? 'bg-[#D98BB7] text-white'
                      : 'bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF]'
                  }`}
                >
                  <AlarmClock className="w-3.5 h-3.5 inline mr-1.5" />
                  {awakeConfirmed ? "Confirmed Awake Today" : "I'm Awake — Start Morning"}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const d = new Date(Date.now() + 5 * 60000);
                    setSnoozedUntil(d.toTimeString().slice(0, 5));
                  }}
                  className="px-4 h-10 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
                >
                  {snoozedUntil ? `Snoozed until ${snoozedUntil}` : 'Snooze 5 min'}
                </button>
              </div>
              <button
                type="button"
                onClick={handleSaveWakeSettings}
                className="px-5 h-10 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
              >
                Save Alarm Schedule
              </button>
            </div>
          </div>

          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4">
            <h2 className="font-display text-2xl font-semibold">Morning Routine Checklist</h2>
            <p className="text-xs italic text-[#80566C] dark:text-[#D98BB7]">
              “Good morning, {prefs.preferredName}! It&apos;s time to show up for the life you&apos;re creating. Your dreams need your discipline today.”
            </p>
            <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
              {prefs.morningChecklist.map((step, idx) => (
                <button
                  key={idx}
                  type="button"
                  onClick={() => setCheckedMorning((p) => ({ ...p, [idx]: !p[idx] }))}
                  className="w-full py-3 flex items-center gap-3 text-left text-sm min-h-[44px]"
                >
                  <CheckCircle2
                    className={`w-5 h-5 shrink-0 ${
                      checkedMorning[idx] ? 'text-[#D98BB7]' : 'text-[#E9D8C5] dark:text-[#80566C]'
                    }`}
                  />
                  <span className={checkedMorning[idx] ? 'line-through opacity-60' : ''}>{step}</span>
                </button>
              ))}
            </div>
            <div className="flex gap-2 pt-2">
              <input
                type="text"
                placeholder="Add custom morning ritual step..."
                value={newChecklistStep}
                onChange={(e) => setNewChecklistStep(e.target.value)}
                className="flex-1 px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
              />
              <button
                type="button"
                onClick={handleAddChecklistStep}
                className="px-4 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
              >
                Add Step
              </button>
            </div>
          </div>
        </section>
      )}

      {/* Daily Scheduler & 5-Level Accountability Engine */}
      <section className="space-y-5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
              Intelligent Daily Planner & 5-Level Verification
            </p>
            <h2 className="font-display text-3xl font-semibold">Schedule & Accountability</h2>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <input
              type="date"
              value={selectedDate}
              onChange={(e) => setSelectedDate(e.target.value)}
              className="px-3 h-10 rounded-xl bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs"
            />
            <button
              type="button"
              onClick={handleGenerateAiDay}
              disabled={planningAi}
              className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF] text-xs font-medium whitespace-nowrap shrink-0"
            >
              <Sparkles className="w-3.5 h-3.5 text-[#D98BB7]" />
              {planningAi ? 'Planning...' : 'AI Plan My Day'}
            </button>
            <button
              type="button"
              onClick={() => setShowTaskForm(!showTaskForm)}
              className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
            >
              <Plus className="w-3.5 h-3.5" />
              Add Block
            </button>
          </div>
        </div>

        {/* Accountability Report Strip */}
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
          {[
            { label: 'Planned', val: accountabilityStats.planned },
            { label: 'Verified Done', val: accountabilityStats.completed },
            { label: 'Postponed', val: accountabilityStats.postponed },
            { label: 'Missed', val: accountabilityStats.missed },
            { label: 'Completion Rate', val: `${accountabilityStats.rate}%` },
          ].map((s) => (
            <div
              key={s.label}
              className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-4"
            >
              <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">{s.label}</p>
              <p className="text-xl font-semibold font-mono-num mt-1">{s.val}</p>
            </div>
          ))}
        </div>

        {/* AI Schedule Proposal (Requires Explicit User Approval) */}
        {aiPlan && (
          <div className="bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] rounded-3xl p-6 space-y-4">
            <div>
              <p className="text-xs font-semibold text-[#80566C] dark:text-[#D98BB7]">
                Proposed Daily Schedule — Review Before Saving
              </p>
              <p className="text-sm font-medium mt-1">{aiPlan.morningGreeting}</p>
              <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/80 mt-1">{aiPlan.sleepAdvisory}</p>
            </div>
            <div className="space-y-2">
              {aiPlan.scheduleBlocks.map((b, i) => (
                <div
                  key={i}
                  className="p-3 rounded-xl bg-white/85 dark:bg-[#2A1F26] flex items-center justify-between gap-3 text-xs"
                >
                  <div>
                    <span className="font-mono-num font-semibold mr-2">{b.startTime}</span>
                    <span className="font-medium">{b.title}</span>
                    <p className="text-[#80566C] dark:text-[#F8E8EF]/70 mt-0.5">{b.rationale}</p>
                  </div>
                  <span className="font-mono-num shrink-0">{b.durationMinutes}m</span>
                </div>
              ))}
            </div>
            <div className="flex items-center gap-3">
              <button
                type="button"
                onClick={handleApproveAiSchedule}
                className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
              >
                Approve & Add to Today
              </button>
              <button
                type="button"
                onClick={() => setAiPlan(null)}
                className="px-4 py-2.5 rounded-xl border border-[#E9D8C5] text-xs font-medium"
              >
                Decline
              </button>
            </div>
          </div>
        )}

        {showTaskForm && (
          <form
            onSubmit={handleCreateTask}
            className="bg-white dark:bg-[#2A1F26] border border-[#D98BB7] rounded-3xl p-6 space-y-4"
          >
            <h3 className="font-display text-2xl font-semibold">Add Time Block</h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
              <input
                type="text"
                required
                placeholder="Activity title"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="lg:col-span-2 px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
              />
              <input
                type="time"
                value={startTime}
                onChange={(e) => setStartTime(e.target.value)}
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <input
                type="number"
                min={5}
                max={480}
                value={durationMinutes}
                onChange={(e) => setDurationMinutes(Number(e.target.value))}
                placeholder="Mins"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <select
                value={priority}
                onChange={(e) => setPriority(e.target.value as TaskPriority)}
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
              >
                <option value="critical">Critical & Urgent</option>
                <option value="important">Important</option>
                <option value="normal">Normal</option>
                <option value="optional">Optional</option>
              </select>
            </div>
            <div className="flex items-center justify-between gap-3">
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
              >
                <option>Wake-Up Routine</option>
                <option>Exercise</option>
                <option>Career & Learning</option>
                <option>Office Hours</option>
                <option>Job Applications</option>
                <option>Business Work</option>
                <option>Meals & Breaks</option>
                <option>Evening & Sleep</option>
              </select>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setShowTaskForm(false)}
                  className="px-4 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-5 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
                >
                  Save Block
                </button>
              </div>
            </div>
          </form>
        )}

        {/* Day Task List */}
        {dayTasks.length === 0 ? (
          <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-10 text-center">
            <p className="font-display text-2xl font-semibold mb-2">Open canvas for {selectedDate}</p>
            <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-4">
              Add blocks manually or let AI arrange your day around your sleep, energy, and calendar.
            </p>
            <button
              type="button"
              onClick={handleGenerateAiDay}
              className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-sm font-medium"
            >
              Generate Realistic Timetable
            </button>
          </div>
        ) : (
          <div className="space-y-3">
            {dayTasks.map((task) => {
              const isTiming = activeTimerTaskId === task.id;
              const isInspecting = inspectTaskId === task.id;
              return (
                <div
                  key={task.id}
                  className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-5 space-y-3"
                >
                  <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
                    <div className="space-y-1">
                      <p className="text-xs font-mono-num text-[#80566C] dark:text-[#D98BB7]">
                        {task.startTime} · {task.durationMinutes}m planned
                        {task.actualMinutes > 0 ? ` · ${task.actualMinutes}m logged` : ''} · {task.priority} · {task.verificationType === 'none' ? task.status : `${task.status} (${task.verificationType})`}
                      </p>
                      <h3 className={`text-base font-semibold ${task.status === 'completed' ? 'line-through opacity-65' : ''}`}>
                        {task.title}
                      </h3>
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      {/* Time Rescheduling Controls */}
                      <button
                        type="button"
                        onClick={() => shiftTime(task, -30)}
                        title="Shift 30m earlier"
                        className="p-2 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C]"
                      >
                        <ArrowUp className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => shiftTime(task, 30)}
                        title="Shift 30m later"
                        className="p-2 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C]"
                      >
                        <ArrowDown className="w-3.5 h-3.5" />
                      </button>

                      {/* Level 1: Manual Done */}
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateTask(task.id, {
                            status: task.status === 'completed' ? 'pending' : 'completed',
                            verificationType: task.status === 'completed' ? 'none' : 'manual',
                          })
                        }
                        className={`px-3.5 h-9 rounded-xl text-xs font-medium ${
                          task.status === 'completed'
                            ? 'bg-[#D98BB7] text-white'
                            : 'bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF]'
                        }`}
                      >
                        {task.status === 'completed' ? 'Verified Done' : 'Done'}
                      </button>

                      {/* Level 2: Focus Timer */}
                      {isTiming ? (
                        <div className="inline-flex items-center gap-1.5 px-3 h-9 rounded-xl bg-[#42353C] text-white text-xs font-mono-num">
                          <Clock className="w-3.5 h-3.5" />
                          <span>
                            {String(Math.floor(timerSeconds / 60)).padStart(2, '0')}:
                            {String(timerSeconds % 60).padStart(2, '0')}
                          </span>
                          <button
                            type="button"
                            onClick={() => setTimerRunning(!timerRunning)}
                            aria-label="Toggle timer"
                          >
                            {timerRunning ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
                          </button>
                          <button
                            type="button"
                            onClick={() => handleCompleteTimer(task)}
                            className="ml-1 underline"
                          >
                            Finish
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => {
                            setActiveTimerTaskId(task.id);
                            setTimerSeconds(0);
                            setTimerRunning(true);
                          }}
                          className="px-3.5 h-9 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium inline-flex items-center gap-1"
                        >
                          <Play className="w-3 h-3" />
                          Timer
                        </button>
                      )}

                      {/* Level 3 & 5: Evidence / Postpone / Missed */}
                      <button
                        type="button"
                        onClick={() => setInspectTaskId(isInspecting ? null : task.id)}
                        className="px-3.5 h-9 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
                      >
                        Verify / Reschedule
                      </button>

                      <button
                        type="button"
                        onClick={() => onDeleteTask(task.id)}
                        aria-label="Delete task"
                        className="p-2 rounded-xl text-[#80566C] hover:text-rose-600"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>

                  {task.proofNote && (
                    <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/80 bg-[#FFF9F5] dark:bg-[#1D151A] p-3 rounded-xl">
                      Evidence: {task.proofNote}
                      {task.aiEvaluation ? ` · AI Review: ${task.aiEvaluation}` : ''}
                    </p>
                  )}

                  {task.missedReason && (
                    <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/80 bg-[#F8E8EF]/60 dark:bg-[#3A2832] p-3 rounded-xl">
                      Status Note: {task.missedReason}
                    </p>
                  )}

                  {isInspecting && (
                    <div className="pt-3 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] space-y-3">
                      <textarea
                        rows={2}
                        placeholder="Submit completed reflection, coding exercise summary, or proof link..."
                        value={proofText}
                        onChange={(e) => setProofText(e.target.value)}
                        className="w-full px-3.5 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs"
                      />
                      <div className="flex flex-wrap gap-2">
                        <button
                          type="button"
                          disabled={evaluating}
                          onClick={() => handleSubmitEvidenceAndAiEval(task, false)}
                          className="px-4 py-2 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium"
                        >
                          Save Evidence (Level 3)
                        </button>
                        <button
                          type="button"
                          disabled={evaluating}
                          onClick={() => handleSubmitEvidenceAndAiEval(task, true)}
                          className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
                        >
                          {evaluating ? 'Evaluating...' : 'Submit for AI Evaluation (Level 5)'}
                        </button>
                      </div>

                      <div className="flex flex-col sm:flex-row gap-2 pt-2">
                        <input
                          type="text"
                          placeholder="Why was it delayed or missed? (AI never shames)"
                          value={missedReasonDraft}
                          onChange={(e) => setMissedReasonDraft(e.target.value)}
                          className="flex-1 px-3.5 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs"
                        />
                        <button
                          type="button"
                          onClick={async () => {
                            await onUpdateTask(task.id, {
                              status: 'postponed',
                              missedReason: missedReasonDraft.trim() || 'Rescheduled thoughtfully',
                            });
                            await shiftTime(task, 120);
                            setInspectTaskId(null);
                          }}
                          className="px-3.5 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
                        >
                          Postpone +2h
                        </button>
                        <button
                          type="button"
                          onClick={async () => {
                            await onUpdateTask(task.id, {
                              status: 'missed',
                              missedReason: missedReasonDraft.trim() || 'Energy or priority shift',
                            });
                            setInspectTaskId(null);
                          }}
                          className="px-3.5 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
                        >
                          Mark Missed
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
};
