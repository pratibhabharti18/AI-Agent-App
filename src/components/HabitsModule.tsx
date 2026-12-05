import React, { useMemo, useState } from 'react';
import { Check, Flame, Plus, ShieldCheck, Trash2 } from 'lucide-react';
import { Habit } from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

interface HabitsModuleProps {
  habits: Habit[];
  onCreateHabit: (h: Omit<Habit, 'id' | 'ownerId'>) => Promise<void>;
  onToggleHabitDate: (habit: Habit, dateStr: string) => Promise<void>;
  onDeleteHabit: (id: string) => Promise<void>;
}

const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

export const HabitsModule: React.FC<HabitsModuleProps> = ({
  habits,
  onCreateHabit,
  onToggleHabitDate,
  onDeleteHabit,
}) => {
  const today = todayDateStr();
  const [showForm, setShowForm] = useState(false);
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('Morning Ritual');
  const [frequency, setFrequency] = useState<'daily' | 'weekly'>('daily');
  const [targetDaysPerWeek, setTargetDaysPerWeek] = useState(6);
  const [reminderTime, setReminderTime] = useState('05:00');
  const [targetDurationMinutes, setTargetDurationMinutes] = useState(20);
  const [restDays, setRestDays] = useState<number[]>([0]);

  const last35Days = useMemo(() => {
    const out: Array<{ date: string; dayNum: number; weekday: number }> = [];
    for (let i = 34; i >= 0; i--) {
      const d = new Date();
      d.setDate(d.getDate() - i);
      out.push({
        date: d.toISOString().slice(0, 10),
        dayNum: d.getDate(),
        weekday: d.getDay(),
      });
    }
    return out;
  }, []);

  const toggleRestDay = (dayIdx: number) => {
    setRestDays((prev) =>
      prev.includes(dayIdx) ? prev.filter((d) => d !== dayIdx) : [...prev, dayIdx]
    );
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await onCreateHabit({
      title: title.trim(),
      category,
      frequency,
      targetDaysPerWeek,
      reminderTime,
      targetDurationMinutes,
      startDate: today,
      restDays,
      completedDates: [],
      currentStreak: 0,
      longestStreak: 0,
    });
    setTitle('');
    setShowForm(false);
  };

  const currentMonthMeta = useMemo(() => {
    const now = new Date();
    const year = now.getFullYear();
    const monthIdx = now.getMonth();
    const monthPrefix = `${year}-${String(monthIdx + 1).padStart(2, '0')}`;
    const daysInMonth = new Date(year, monthIdx + 1, 0).getDate();
    const monthLabel = now.toLocaleDateString('en-US', { month: 'long' });
    return { monthPrefix, daysInMonth, monthLabel };
  }, []);

  const bestStreak = habits.reduce((m, h) => Math.max(m, h.longestStreak), 0);
  const activeStreak = habits.reduce((m, h) => Math.max(m, h.currentStreak), 0);
  const completedTodayCount = habits.filter((h) => h.completedDates.includes(today)).length;

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Rest-Day Protected Streak Engine
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">Habits & Consistency</h1>
        </div>
        <button
          type="button"
          onClick={() => setShowForm(!showForm)}
          className="inline-flex items-center justify-center gap-2 px-5 h-11 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-sm font-medium whitespace-nowrap shrink-0"
        >
          <Plus className="w-4 h-4" />
          New Habit
        </button>
      </div>

      {/* Streak Summary Row */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Completed Today</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">
            {completedTodayCount} / {habits.length}
          </p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Active Top Streak</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{activeStreak} days</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Longest Streak</p>
          <p className="text-2xl font-semibold font-mono-num mt-1">{bestStreak} days</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Rest-Day Rule</p>
          <p className="text-sm font-medium mt-2 inline-flex items-center gap-1.5 text-[#80566C] dark:text-[#D98BB7]">
            <ShieldCheck className="w-4 h-4" />
            Protected
          </p>
        </div>
      </div>

      {/* Explicit Calendar Legend (Non-hue-only accessible signaling) */}
      <div className="flex flex-wrap items-center gap-4 text-xs text-[#80566C] dark:text-[#F8E8EF]/80 bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl px-4 py-3">
        <span className="font-medium">Calendar Legend:</span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-[#D98BB7] text-white inline-flex items-center justify-center text-[10px]">✓</span>
          Completed
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-[#E9D8C5] text-[#42353C] inline-flex items-center justify-center text-[10px]">R</span>
          Scheduled Rest (Streak Safe)
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-[#F8E8EF] border border-[#D98BB7]/40 text-[#80566C] inline-flex items-center justify-center text-[10px]">×</span>
          Missed
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-[#FFF9F5] border border-[#E9D8C5] text-[#80566C]/50 inline-flex items-center justify-center text-[10px]">·</span>
          Untracked
        </span>
      </div>

      {showForm && (
        <form
          onSubmit={handleCreate}
          className="bg-white dark:bg-[#2A1F26] border border-[#D98BB7] rounded-3xl p-6 space-y-4"
        >
          <h2 className="font-display text-2xl font-semibold">Create a Ritual Habit</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <input
              type="text"
              required
              placeholder="Habit name (e.g., Study Python 45 mins)"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option>Morning Ritual</option>
              <option>Career & AI Learning</option>
              <option>Fitness & Wellness</option>
              <option>Mindfulness & Reading</option>
              <option>Financial Discipline</option>
            </select>
            <select
              value={frequency}
              onChange={(e) => setFrequency(e.target.value as 'daily' | 'weekly')}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option value="daily">Daily</option>
              <option value="weekly">Weekly</option>
            </select>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="number"
                min={1}
                max={7}
                value={targetDaysPerWeek}
                onChange={(e) => setTargetDaysPerWeek(Number(e.target.value))}
                placeholder="Days/wk"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <input
                type="time"
                value={reminderTime}
                onChange={(e) => setReminderTime(e.target.value)}
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <input
                type="number"
                min={5}
                max={240}
                value={targetDurationMinutes}
                onChange={(e) => setTargetDurationMinutes(Number(e.target.value))}
                placeholder="Mins"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
            </div>
          </div>
          <div>
            <p className="text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-2">
              Scheduled Rest Days (streak never breaks on these days)
            </p>
            <div className="flex flex-wrap gap-2">
              {WEEKDAYS.map((day, idx) => {
                const active = restDays.includes(idx);
                return (
                  <button
                    key={day}
                    type="button"
                    onClick={() => toggleRestDay(idx)}
                    className={`px-3.5 py-2 rounded-xl text-xs font-medium border ${
                      active
                        ? 'bg-[#E9D8C5] border-[#80566C] text-[#42353C]'
                        : 'border-[#E9D8C5] dark:border-[#3D2D36]'
                    }`}
                  >
                    {day}
                  </button>
                );
              })}
            </div>
          </div>
          <div className="flex justify-end gap-3">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="px-4 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-5 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
            >
              Save Habit
            </button>
          </div>
        </form>
      )}

      {habits.length === 0 ? (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-10 text-center">
          <p className="font-display text-2xl font-semibold mb-2">Build gentle daily discipline</p>
          <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-4">
            Track hydration, 5 AM wake-ups, coding practice, reading, and rest days without burnout.
          </p>
          <button
            type="button"
            onClick={() => setShowForm(true)}
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-sm font-medium"
          >
            Add First Habit
          </button>
        </div>
      ) : (
        <div className="space-y-4">
          {habits.map((habit) => {
            const doneToday = habit.completedDates.includes(today);
            const restDayNames = habit.restDays.map((d) => WEEKDAYS[d]).join(', ') || 'None';
            const completedThisMonth = new Set(
              habit.completedDates.filter((d) => d.startsWith(currentMonthMeta.monthPrefix))
            ).size;
            const monthlyPct = Math.min(
              100,
              Math.round((completedThisMonth / currentMonthMeta.daysInMonth) * 100)
            );
            return (
              <div
                key={habit.id}
                className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4"
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <p className="text-xs text-[#80566C] dark:text-[#D98BB7] mb-1">
                      {habit.category} · {habit.targetDurationMinutes}m · Reminder {habit.reminderTime} · Rest: {restDayNames}
                    </p>
                    <h3 className="font-display text-2xl font-semibold">{habit.title}</h3>
                  </div>

                  <div className="flex items-center gap-3 shrink-0">
                    <div className="text-right text-xs font-mono-num">
                      <p className="inline-flex items-center gap-1 font-semibold">
                        <Flame className="w-3.5 h-3.5 text-[#D98BB7]" />
                        {habit.currentStreak}d current
                      </p>
                      <p className="text-[#80566C] dark:text-[#F8E8EF]/65">
                        Best {habit.longestStreak}d
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={() => onToggleHabitDate(habit, today)}
                      className={`h-11 px-4 rounded-xl text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 ${
                        doneToday
                          ? 'bg-[#D98BB7] text-white'
                          : 'bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF]'
                      }`}
                    >
                      <Check className="w-4 h-4" />
                      {doneToday ? 'Completed Today' : 'Check In'}
                    </button>

                    <button
                      type="button"
                      onClick={() => onDeleteHabit(habit.id)}
                      aria-label="Delete habit"
                      className="p-2.5 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C] hover:text-rose-600"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {/* Current Month Consistency Progress Bar */}
                <div className="space-y-1.5 pt-1">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-medium text-[#80566C] dark:text-[#F8E8EF]/80">
                      {currentMonthMeta.monthLabel} Consistency
                    </span>
                    <span className="font-mono-num text-[#42353C] dark:text-[#F8E8EF]">
                      {completedThisMonth} / {currentMonthMeta.daysInMonth} days ·{' '}
                      <strong className="text-[#80566C] dark:text-[#D98BB7]">{monthlyPct}%</strong>
                    </span>
                  </div>
                  <div
                    role="progressbar"
                    aria-valuenow={monthlyPct}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-label={`${habit.title} ${currentMonthMeta.monthLabel} consistency ${monthlyPct}%`}
                    className="h-2.5 w-full rounded-full bg-[#F8E8EF] dark:bg-[#1D151A] border border-[#E9D8C5]/70 dark:border-[#3D2D36] overflow-hidden"
                  >
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-[#D98BB7] to-[#80566C] transition-all duration-500"
                      style={{ width: `${monthlyPct}%` }}
                    />
                  </div>
                </div>

                {/* 35-Day Visual Habit Calendar */}
                <div className="grid grid-cols-7 sm:grid-cols-14 lg:grid-cols-35 gap-1.5 pt-1">
                  {last35Days.map((cell) => {
                    const isDone = habit.completedDates.includes(cell.date);
                    const isRest = habit.restDays.includes(cell.weekday);
                    const isAfterStart = cell.date >= habit.startDate;
                    const isPast = cell.date < today;
                    const isMissed = !isDone && !isRest && isAfterStart && isPast;

                    let boxClass =
                      'bg-[#FFF9F5] dark:bg-[#1D151A] border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C]/50';
                    let symbol = '·';
                    if (isDone) {
                      boxClass = 'bg-[#D98BB7] border-[#D98BB7] text-white';
                      symbol = '✓';
                    } else if (isRest) {
                      boxClass = 'bg-[#E9D8C5] border-[#E9D8C5] text-[#42353C]';
                      symbol = 'R';
                    } else if (isMissed) {
                      boxClass = 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7]/40 text-[#80566C]';
                      symbol = '×';
                    }

                    return (
                      <button
                        key={cell.date}
                        type="button"
                        title={`${cell.date} (${isDone ? 'Completed' : isRest ? 'Rest Day' : isMissed ? 'Missed' : 'Untracked'})`}
                        onClick={() => onToggleHabitDate(habit, cell.date)}
                        className={`h-8 rounded-lg border text-[11px] font-mono-num flex flex-col items-center justify-center leading-none ${boxClass}`}
                      >
                        <span>{symbol}</span>
                        <span className="text-[8px] opacity-75">{cell.dayNum}</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
