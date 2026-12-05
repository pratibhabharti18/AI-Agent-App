import React, { useMemo, useState } from 'react';
import { CheckCircle2, Circle, Plus, Sparkles, Trash2 } from 'lucide-react';
import { Goal, LifeCategory, TaskPriority } from '../types/herEra';

interface GoalsModuleProps {
  goals: Goal[];
  onCreateGoal: (g: Omit<Goal, 'id' | 'ownerId'>) => Promise<void>;
  onUpdateGoal: (id: string, patch: Partial<Goal>) => Promise<void>;
  onDeleteGoal: (id: string) => Promise<void>;
}

const CATEGORIES: Array<{ value: LifeCategory; label: string }> = [
  { value: 'career_learning', label: 'Career & Learning' },
  { value: 'fitness_wellness', label: 'Fitness & Wellness' },
  { value: 'financial_growth', label: 'Financial Growth' },
  { value: 'personal_development', label: 'Personal Development' },
  { value: 'business_projects', label: 'Business & Side Projects' },
  { value: 'office_work', label: 'Office & Professional Work' },
  { value: 'personal_social', label: 'Personal & Social Life' },
  { value: 'mental_wellness', label: 'Mental Wellness' },
];

export const GoalsModule: React.FC<GoalsModuleProps> = ({
  goals,
  onCreateGoal,
  onUpdateGoal,
  onDeleteGoal,
}) => {
  const [horizonFilter, setHorizonFilter] = useState<'all' | Goal['horizon']>('all');
  const [showForm, setShowForm] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<LifeCategory>('career_learning');
  const [horizon, setHorizon] = useState<Goal['horizon']>('yearly');
  const [year, setYear] = useState(2026);
  const [targetValue, setTargetValue] = useState(10);
  const [currentValue, setCurrentValue] = useState(0);
  const [unit, setUnit] = useState('milestones');
  const [targetDate, setTargetDate] = useState('2026-12-31');
  const [priority, setPriority] = useState<TaskPriority>('important');
  const [milestonesText, setMilestonesText] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [aiBreakdownMap, setAiBreakdownMap] = useState<Record<string, {
    yearlyTarget: string;
    quarterlyMilestones: string[];
    monthlyTargets: string[];
    weeklyActions: string[];
    dailyHabits: string[];
    coachingNote: string;
  }>>({});
  const [loadingAiId, setLoadingAiId] = useState<string | null>(null);

  const filtered = useMemo(
    () => (horizonFilter === 'all' ? goals : goals.filter((g) => g.horizon === horizonFilter)),
    [goals, horizonFilter]
  );

  const stats = useMemo(() => {
    const total = goals.length;
    const completed = goals.filter((g) => g.status === 'achieved').length;
    const inProgress = goals.filter((g) => g.status === 'in_progress').length;
    const behind = goals.filter((g) => g.status === 'falling_behind').length;
    const notStarted = goals.filter((g) => g.status === 'not_started').length;
    const avgPct =
      total === 0
        ? 0
        : Math.round(
            goals.reduce(
              (s, g) => s + (g.targetValue > 0 ? Math.min(100, (g.currentValue / g.targetValue) * 100) : 0),
              0
            ) / total
          );
    return { total, completed, inProgress, behind, notStarted, avgPct };
  }, [goals]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    setSubmitting(true);
    try {
      const milestones = milestonesText
        .split('\n')
        .map((m) => m.trim())
        .filter(Boolean)
        .slice(0, 15);
      await onCreateGoal({
        title: title.trim(),
        description: description.trim(),
        category,
        horizon,
        year,
        startingValue: 0,
        targetValue: Math.max(1, targetValue),
        currentValue: Math.max(0, currentValue),
        unit: unit.trim() || 'units',
        targetDate,
        priority,
        status: currentValue > 0 ? 'in_progress' : 'not_started',
        milestones,
        milestoneDone: milestones.map(() => false),
      });
      setTitle('');
      setDescription('');
      setMilestonesText('');
      setShowForm(false);
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleMilestone = async (goal: Goal, index: number) => {
    const nextDone = [...(goal.milestoneDone || goal.milestones.map(() => false))];
    nextDone[index] = !nextDone[index];
    const doneCount = nextDone.filter(Boolean).length;
    const nextCurrent = goal.milestones.length > 0
      ? Math.round((doneCount / goal.milestones.length) * goal.targetValue)
      : goal.currentValue;
    await onUpdateGoal(goal.id, {
      milestoneDone: nextDone,
      currentValue: nextCurrent,
      status: doneCount === goal.milestones.length && goal.milestones.length > 0 ? 'achieved' : 'in_progress',
    });
  };

  const handleAiBreakdown = async (goal: Goal) => {
    setLoadingAiId(goal.id);
    try {
      const res = await fetch('/api/ai/breakdown-goal', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: goal.title,
          description: goal.description,
          targetDate: goal.targetDate,
        }),
      });
      const data = await res.json();
      if (data?.quarterlyMilestones) {
        setAiBreakdownMap((prev) => ({ ...prev, [goal.id]: data }));
      }
    } finally {
      setLoadingAiId(null);
    }
  };

  const applyAiMilestones = async (goal: Goal, quarters: string[]) => {
    const merged = [...goal.milestones, ...quarters].slice(0, 15);
    const mergedDone = merged.map((_, i) => goal.milestoneDone?.[i] ?? false);
    await onUpdateGoal(goal.id, { milestones: merged, milestoneDone: mergedDone, status: 'in_progress' });
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Yearly → Quarterly → Monthly → Weekly
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">Goal Architecture</h1>
        </div>
        <button
          type="button"
          onClick={() => setShowForm(!showForm)}
          className="inline-flex items-center justify-center gap-2 px-5 h-11 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-sm font-medium whitespace-nowrap shrink-0"
        >
          <Plus className="w-4 h-4" />
          New Goal
        </button>
      </div>

      {/* Summary KPI Row */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        {[
          { label: 'Total Goals', val: stats.total },
          { label: 'Achieved', val: stats.completed },
          { label: 'In Progress', val: stats.inProgress },
          { label: 'Falling Behind', val: stats.behind },
          { label: 'Not Started', val: stats.notStarted },
          { label: 'Overall Score', val: `${stats.avgPct}%` },
        ].map((item) => (
          <div
            key={item.label}
            className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-4"
          >
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">{item.label}</p>
            <p className="text-xl font-semibold font-mono-num mt-1">{item.val}</p>
          </div>
        ))}
      </div>

      {/* Horizon Filter Tabs */}
      <div className="flex items-center gap-1 p-1 bg-[#F8E8EF] dark:bg-[#2A1F26] rounded-xl w-fit overflow-x-auto max-w-full">
        {(['all', 'yearly', 'quarterly', 'monthly', 'weekly'] as const).map((h) => (
          <button
            key={h}
            type="button"
            onClick={() => setHorizonFilter(h)}
            className={`px-3.5 py-2 rounded-lg text-xs font-medium capitalize transition-colors whitespace-nowrap shrink-0 ${
              horizonFilter === h
                ? 'bg-white dark:bg-[#3A2832] text-[#42353C] dark:text-[#FFF9F5] shadow-sm'
                : 'text-[#80566C] dark:text-[#F8E8EF]/75'
            }`}
          >
            {h}
          </button>
        ))}
      </div>

      {showForm && (
        <form
          onSubmit={handleCreate}
          className="bg-white dark:bg-[#2A1F26] border border-[#D98BB7] rounded-3xl p-6 space-y-4"
        >
          <h2 className="font-display text-2xl font-semibold">Define a Measurable Goal</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <input
              type="text"
              required
              placeholder="Goal title (e.g., Master AI Agent Engineering)"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as LifeCategory)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              {CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <select
              value={horizon}
              onChange={(e) => setHorizon(e.target.value as Goal['horizon'])}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option value="yearly">Yearly</option>
              <option value="quarterly">Quarterly</option>
              <option value="monthly">Monthly</option>
              <option value="weekly">Weekly</option>
            </select>
            <div className="grid grid-cols-3 gap-2">
              <input
                type="number"
                value={year}
                onChange={(e) => setYear(Number(e.target.value))}
                placeholder="Year"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <input
                type="number"
                value={targetValue}
                onChange={(e) => setTargetValue(Number(e.target.value))}
                placeholder="Target"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
              <input
                type="text"
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                placeholder="Unit"
                className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
              />
            </div>
            <input
              type="date"
              value={targetDate}
              onChange={(e) => setTargetDate(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <select
              value={priority}
              onChange={(e) => setPriority(e.target.value as TaskPriority)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option value="critical">Critical Priority</option>
              <option value="important">Important</option>
              <option value="normal">Normal</option>
              <option value="optional">Optional</option>
            </select>
          </div>
          <textarea
            rows={2}
            placeholder="Why this goal matters..."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <textarea
            rows={3}
            placeholder="Milestones (one per line, optional — or ask AI to generate them after saving)"
            value={milestonesText}
            onChange={(e) => setMilestonesText(e.target.value)}
            className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <div className="flex items-center justify-end gap-3">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="px-4 py-2.5 rounded-xl border border-[#E9D8C5] text-xs font-medium"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
            >
              {submitting ? 'Saving...' : 'Save Goal'}
            </button>
          </div>
        </form>
      )}

      {filtered.length === 0 ? (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-10 text-center">
          <p className="font-display text-2xl font-semibold mb-2">No goals in this view yet</p>
          <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-5">
            Anchor your year with measurable targets and let AI help break them into weekly steps.
          </p>
          <button
            type="button"
            onClick={() => setShowForm(true)}
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-sm font-medium"
          >
            Create First Goal
          </button>
        </div>
      ) : (
        <div className="space-y-4">
          {filtered.map((goal) => {
            const pct =
              goal.targetValue > 0
                ? Math.min(100, Math.round((goal.currentValue / goal.targetValue) * 100))
                : 0;
            const breakdown = aiBreakdownMap[goal.id];
            return (
              <div
                key={goal.id}
                className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4"
              >
                <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                  <div>
                    <p className="text-xs text-[#80566C] dark:text-[#D98BB7] mb-1 capitalize">
                      {goal.horizon} · {goal.year} · {goal.category.replace('_', ' ')} · Target {goal.targetDate}
                    </p>
                    <h3 className="font-display text-2xl font-semibold">{goal.title}</h3>
                    {goal.description && (
                      <p className="text-sm text-[#42353C]/80 dark:text-[#F8E8EF]/80 mt-1">
                        {goal.description}
                      </p>
                    )}
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <select
                      value={goal.status}
                      onChange={(e) => onUpdateGoal(goal.id, { status: e.target.value as Goal['status'] })}
                      className="px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
                    >
                      <option value="not_started">Not Started</option>
                      <option value="in_progress">In Progress</option>
                      <option value="falling_behind">Falling Behind</option>
                      <option value="paused">Paused</option>
                      <option value="achieved">Achieved</option>
                      <option value="cancelled">Cancelled</option>
                    </select>
                    <button
                      type="button"
                      onClick={() => onDeleteGoal(goal.id)}
                      aria-label="Delete goal"
                      className="p-2.5 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C] hover:text-rose-600"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {/* Progress Bar + Manual Increment */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-mono-num text-[#80566C] dark:text-[#F8E8EF]/80">
                      {goal.currentValue} / {goal.targetValue} {goal.unit} ({pct}%)
                    </span>
                    {goal.status !== 'achieved' && (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            onUpdateGoal(goal.id, {
                              currentValue: Math.min(goal.targetValue, goal.currentValue + 1),
                              status: 'in_progress',
                            })
                          }
                          className="px-3 py-1.5 rounded-lg bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF] font-medium"
                        >
                          +1 Progress
                        </button>
                        <button
                          type="button"
                          onClick={() => handleAiBreakdown(goal)}
                          disabled={loadingAiId === goal.id}
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#D98BB7] text-white font-medium"
                        >
                          <Sparkles className="w-3.5 h-3.5" />
                          {loadingAiId === goal.id ? 'Analyzing...' : 'AI Breakdown'}
                        </button>
                      </div>
                    )}
                  </div>
                  <div className="h-2.5 rounded-full bg-[#F8E8EF] dark:bg-[#3A2832] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[#D98BB7] transition-all"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>

                {/* Milestones Checklist */}
                {goal.milestones.length > 0 && (
                  <div className="pt-2 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {goal.milestones.map((m, idx) => {
                      const done = goal.milestoneDone?.[idx] ?? false;
                      return (
                        <button
                          key={`${goal.id}_m_${idx}`}
                          type="button"
                          disabled={goal.status === 'achieved'}
                          onClick={() => handleToggleMilestone(goal, idx)}
                          className="flex items-center gap-2.5 p-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] text-left text-xs min-h-[40px]"
                        >
                          {done ? (
                            <CheckCircle2 className="w-4 h-4 text-[#D98BB7] shrink-0" />
                          ) : (
                            <Circle className="w-4 h-4 text-[#80566C]/40 shrink-0" />
                          )}
                          <span className={done ? 'line-through opacity-60' : ''}>{m}</span>
                        </button>
                      );
                    })}
                  </div>
                )}

                {/* AI Breakdown Result */}
                {breakdown && (
                  <div className="p-4 rounded-2xl bg-[#F8E8EF]/65 dark:bg-[#33252E] space-y-3 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <p className="font-semibold text-[#80566C] dark:text-[#D98BB7]">
                        AI Cascade Plan: {breakdown.yearlyTarget}
                      </p>
                      <button
                        type="button"
                        onClick={() => applyAiMilestones(goal, breakdown.quarterlyMilestones)}
                        className="px-3 py-1.5 rounded-lg bg-[#D98BB7] text-white font-medium whitespace-nowrap shrink-0"
                      >
                        Add Quarterly Milestones
                      </button>
                    </div>
                    <p className="text-[#42353C]/85 dark:text-[#F8E8EF]/85">{breakdown.coachingNote}</p>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      <div>
                        <p className="font-semibold mb-1">Weekly Actions</p>
                        <ul className="list-disc pl-4 space-y-0.5">
                          {breakdown.weeklyActions.map((a, i) => (
                            <li key={i}>{a}</li>
                          ))}
                        </ul>
                      </div>
                      <div>
                        <p className="font-semibold mb-1">Daily Habits</p>
                        <ul className="list-disc pl-4 space-y-0.5">
                          {breakdown.dailyHabits.map((h, i) => (
                            <li key={i}>{h}</li>
                          ))}
                        </ul>
                      </div>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
