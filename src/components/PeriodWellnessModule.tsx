import React, { useMemo, useState } from 'react';
import { Download, HeartPulse, Lock, Sparkles, Trash2 } from 'lucide-react';
import { PeriodLog, WellnessLog } from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

interface PeriodModuleProps {
  logs: PeriodLog[];
  onSaveLog: (log: Omit<PeriodLog, 'id' | 'ownerId'>) => Promise<void>;
  onDeleteLog: (id: string) => Promise<void>;
}

const SYMPTOMS = [
  'Cramps',
  'Bloating',
  'Headache',
  'Mood Shifts',
  'Fatigue',
  'Skin Breakouts',
  'Cravings',
  'Tender',
];

export const PrivatePeriodModule: React.FC<PeriodModuleProps> = ({
  logs,
  onSaveLog,
  onDeleteLog,
}) => {
  const today = todayDateStr();
  const [date, setDate] = useState(today);
  const [isPeriodDay, setIsPeriodDay] = useState(false);
  const [bleedingIntensity, setBleedingIntensity] = useState<PeriodLog['bleedingIntensity']>('none');
  const [energyLevel, setEnergyLevel] = useState(6);
  const [sleepQuality, setSleepQuality] = useState(7);
  const [mood, setMood] = useState('Gentle');
  const [symptoms, setSymptoms] = useState<string[]>([]);
  const [notes, setNotes] = useState('');
  const [guidance, setGuidance] = useState<{
    movementGuidance: string;
    workloadPacing: string;
    nourishmentAndHydration: string;
    selfCareRitual: string;
    medicalNotice: string;
  } | null>(null);
  const [loadingGuidance, setLoadingGuidance] = useState(false);

  const sorted = useMemo(
    () => [...logs].sort((a, b) => b.date.localeCompare(a.date)),
    [logs]
  );

  // Estimate cycle analytics from logged period start dates
  const analytics = useMemo(() => {
    const periodDates = logs
      .filter((l) => l.isPeriodDay)
      .map((l) => l.date)
      .sort();
    if (periodDates.length === 0) {
      return {
        avgCycleLength: 28,
        predictedNext: 'Log at least one period start date for an estimate',
        currentPhase: 'Cycle baseline not yet logged',
      };
    }

    // Group contiguous days into cycles
    const starts: string[] = [periodDates[0]];
    for (let i = 1; i < periodDates.length; i++) {
      const prev = new Date(periodDates[i - 1]).getTime();
      const curr = new Date(periodDates[i]).getTime();
      if ((curr - prev) / 86400000 > 5) starts.push(periodDates[i]);
    }

    let avgCycle = 28;
    if (starts.length >= 2) {
      let sum = 0;
      for (let i = 1; i < starts.length; i++) {
        sum += Math.round((new Date(starts[i]).getTime() - new Date(starts[i - 1]).getTime()) / 86400000);
      }
      avgCycle = Math.max(21, Math.min(40, Math.round(sum / (starts.length - 1))));
    }

    const lastStart = new Date(starts[starts.length - 1]);
    const dayInCycle = Math.max(1, Math.floor((Date.now() - lastStart.getTime()) / 86400000) + 1);
    const nextDate = new Date(lastStart.getTime() + avgCycle * 86400000).toISOString().slice(0, 10);

    let phase = 'Luteal Phase (Estimated window — not guaranteed)';
    if (dayInCycle <= 5) phase = 'Menstrual Phase (Estimated)';
    else if (dayInCycle <= 13) phase = 'Follicular Phase (Estimated)';
    else if (dayInCycle <= 16) phase = 'Estimated Mid-Cycle Window (Uncertain — not fertility certainty)';

    return {
      avgCycleLength: avgCycle,
      predictedNext: `${nextDate} (Estimate only, ±3 days uncertainty)`,
      currentPhase: `Day ${dayInCycle} · ${phase}`,
    };
  }, [logs]);

  const toggleSymptom = (s: string) => {
    setSymptoms((p) => (p.includes(s) ? p.filter((x) => x !== s) : [...p, s]));
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    await onSaveLog({
      date,
      isPeriodDay,
      bleedingIntensity: isPeriodDay ? (bleedingIntensity === 'none' ? 'light' : bleedingIntensity) : 'none',
      energyLevel,
      sleepQuality,
      mood,
      symptoms,
      notes,
    });
    setNotes('');
  };

  const handleGetCycleWellness = async () => {
    setLoadingGuidance(true);
    try {
      const res = await fetch('/api/ai/cycle-wellness', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          phase: analytics.currentPhase,
          symptoms,
          energyLevel,
        }),
      });
      const data = await res.json();
      if (data?.movementGuidance) setGuidance(data);
    } finally {
      setLoadingGuidance(false);
    }
  };

  const handleExportJson = () => {
    const blob = new Blob([JSON.stringify(sorted, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `her-era-private-cycle-records-${today}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] inline-flex items-center gap-1.5 mb-1">
            <Lock className="w-3.5 h-3.5" />
            Private Health Sanctuary · Hidden from Public Dashboards
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">
            Cycle & Symptom Wellness
          </h1>
        </div>
        <button
          type="button"
          onClick={handleExportJson}
          className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium whitespace-nowrap shrink-0"
        >
          <Download className="w-3.5 h-3.5 text-[#D98BB7]" />
          Export Private Records
        </button>
      </div>

      {/* Explicit Medical & Uncertainty Boundary Notice */}
      <div className="p-4 rounded-2xl bg-[#F8E8EF] dark:bg-[#33252E] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs text-[#42353C] dark:text-[#F8E8EF]/90 leading-relaxed">
        <strong>Health & Privacy Notice:</strong> Cycle predictions and phase windows are statistical
        estimates from your logged history—never guaranteed medical facts, contraception, or ovulation
        certainty. Consult a qualified clinician for severe pain, irregular bleeding, or medical concerns.
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Estimated Phase</p>
          <p className="text-sm font-semibold mt-1">{analytics.currentPhase}</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Average Cycle Length</p>
          <p className="text-xl font-semibold font-mono-num mt-1">{analytics.avgCycleLength} days</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/70">Next Period Estimate</p>
          <p className="text-sm font-semibold mt-1">{analytics.predictedNext}</p>
        </div>
      </div>

      <form
        onSubmit={handleSave}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4"
      >
        <h2 className="font-display text-2xl font-semibold">Log Daily Cycle Check-In</h2>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <input
            type="date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <button
            type="button"
            onClick={() => setIsPeriodDay(!isPeriodDay)}
            className={`px-4 py-2.5 rounded-xl border text-xs font-medium ${
              isPeriodDay
                ? 'bg-[#D98BB7] border-[#D98BB7] text-white'
                : 'border-[#E9D8C5] dark:border-[#3D2D36]'
            }`}
          >
            {isPeriodDay ? 'Period Day: Yes' : 'Period Day: No'}
          </button>
          <select
            value={bleedingIntensity}
            onChange={(e) => setBleedingIntensity(e.target.value as PeriodLog['bleedingIntensity'])}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          >
            <option value="none">Flow: None</option>
            <option value="spotting">Flow: Spotting</option>
            <option value="light">Flow: Light</option>
            <option value="medium">Flow: Medium</option>
            <option value="heavy">Flow: Heavy</option>
          </select>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label className="block text-xs text-[#80566C] mb-1 tabular-nums">
              Energy Level ({energyLevel}/10)
            </label>
            <input
              type="range"
              min={1}
              max={10}
              value={energyLevel}
              onChange={(e) => setEnergyLevel(Number(e.target.value))}
              className="w-full accent-[#D98BB7]"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1 tabular-nums">
              Sleep Quality ({sleepQuality}/10)
            </label>
            <input
              type="range"
              min={1}
              max={10}
              value={sleepQuality}
              onChange={(e) => setSleepQuality(Number(e.target.value))}
              className="w-full accent-[#D98BB7]"
            />
          </div>
          <input
            type="text"
            placeholder="Mood (e.g., Calm, Sensitive)"
            value={mood}
            onChange={(e) => setMood(e.target.value)}
            className="px-4 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
        </div>

        <div>
          <p className="text-xs font-medium text-[#80566C] mb-2">Symptoms</p>
          <div className="flex flex-wrap gap-2">
            {SYMPTOMS.map((s) => (
              <button
                key={s}
                type="button"
                onClick={() => toggleSymptom(s)}
                className={`px-3 py-1.5 rounded-xl text-xs border ${
                  symptoms.includes(s)
                    ? 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7]'
                    : 'border-[#E9D8C5] dark:border-[#3D2D36]'
                }`}
              >
                {s}
              </button>
            ))}
          </div>
        </div>

        <textarea
          rows={2}
          placeholder="Private body notes..."
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />

        <div className="flex flex-wrap items-center justify-between gap-3">
          <button
            type="button"
            onClick={handleGetCycleWellness}
            disabled={loadingGuidance}
            className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium"
          >
            <Sparkles className="w-3.5 h-3.5 text-[#D98BB7]" />
            {loadingGuidance ? 'Personalizing...' : 'Cycle Wellness Tips'}
          </button>
          <button
            type="submit"
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
          >
            Save Private Check-In
          </button>
        </div>
      </form>

      {guidance && (
        <div className="bg-[#F8E8EF]/70 dark:bg-[#33252E] border border-[#D98BB7] rounded-3xl p-6 space-y-2 text-xs leading-relaxed">
          <p className="font-semibold text-[#80566C] dark:text-[#D98BB7] inline-flex items-center gap-1.5">
            <HeartPulse className="w-4 h-4" />
            Gentle Cycle Wellness Suggestions
          </p>
          <p><strong>Movement:</strong> {guidance.movementGuidance}</p>
          <p><strong>Workload:</strong> {guidance.workloadPacing}</p>
          <p><strong>Nourishment:</strong> {guidance.nourishmentAndHydration}</p>
          <p><strong>Self-care:</strong> {guidance.selfCareRitual}</p>
          <p className="opacity-75 pt-1">{guidance.medicalNotice}</p>
        </div>
      )}

      {sorted.length > 0 && (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3">
          <h3 className="font-display text-2xl font-semibold">Private Cycle History</h3>
          <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
            {sorted.map((log) => (
              <div key={log.id} className="py-3 flex items-center justify-between gap-3 text-xs">
                <div>
                  <p className="font-semibold font-mono-num">
                    {log.date} · {log.isPeriodDay ? `Period (${log.bleedingIntensity})` : 'Non-bleeding'} · Energy {log.energyLevel}/10
                  </p>
                  <p className="text-[#80566C] dark:text-[#F8E8EF]/75 mt-0.5">
                    {log.symptoms.length > 0 ? log.symptoms.join(', ') : 'No symptoms logged'} {log.notes ? `· ${log.notes}` : ''}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => onDeleteLog(log.id)}
                  aria-label="Delete private cycle record"
                  className="p-2 text-[#80566C] hover:text-rose-600"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

interface FitnessWellnessProps {
  logs: WellnessLog[];
  onSaveLog: (w: Omit<WellnessLog, 'id' | 'ownerId'>) => Promise<void>;
}

export const FitnessWellnessModule: React.FC<FitnessWellnessProps> = ({ logs, onSaveLog }) => {
  const today = todayDateStr();
  const [date, setDate] = useState(today);
  const [weightKg, setWeightKg] = useState(58);
  const [targetWeightKg, setTargetWeightKg] = useState(55);
  const [workoutType, setWorkoutType] = useState('Pilates & Walk');
  const [workoutMinutes, setWorkoutMinutes] = useState(35);
  const [steps, setSteps] = useState(7500);
  const [waterLiters, setWaterLiters] = useState(2.5);
  const [sleepHours, setSleepHours] = useState(7.5);
  const [energyLevel, setEnergyLevel] = useState(8);

  const sorted = useMemo(() => [...logs].sort((a, b) => b.date.localeCompare(a.date)), [logs]);
  const latest = sorted[0];

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    await onSaveLog({
      date,
      weightKg,
      targetWeightKg,
      workoutType,
      workoutMinutes,
      steps,
      waterLiters,
      sleepHours,
      energyLevel,
    });
  };

  return (
    <div className="space-y-6 pb-8">
      <div>
        <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
          Sustainable Strength, Hydration & Rest
        </p>
        <h1 className="font-display text-3xl sm:text-4xl font-semibold">Fitness & Wellness</h1>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Latest Weight / Target</p>
          <p className="text-xl font-semibold font-mono-num mt-1">
            {latest ? `${latest.weightKg} / ${latest.targetWeightKg} kg` : '—'}
          </p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Hydration</p>
          <p className="text-xl font-semibold font-mono-num mt-1">
            {latest ? `${latest.waterLiters} L` : '—'}
          </p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Sleep Logged</p>
          <p className="text-xl font-semibold font-mono-num mt-1">
            {latest ? `${latest.sleepHours} hrs` : '—'}
          </p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Daily Steps</p>
          <p className="text-xl font-semibold font-mono-num mt-1">
            {latest ? latest.steps.toLocaleString() : '—'}
          </p>
        </div>
      </div>

      <form
        onSubmit={handleSave}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4"
      >
        <h2 className="font-display text-2xl font-semibold">Daily Wellness Check-In</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Date</label>
            <input
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Current Weight (kg)</label>
            <input
              type="number"
              step="0.1"
              value={weightKg}
              onChange={(e) => setWeightKg(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Target Weight (kg)</label>
            <input
              type="number"
              step="0.1"
              value={targetWeightKg}
              onChange={(e) => setTargetWeightKg(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Workout Type</label>
            <input
              type="text"
              value={workoutType}
              onChange={(e) => setWorkoutType(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Workout Minutes</label>
            <input
              type="number"
              value={workoutMinutes}
              onChange={(e) => setWorkoutMinutes(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Steps</label>
            <input
              type="number"
              value={steps}
              onChange={(e) => setSteps(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Water (Liters)</label>
            <input
              type="number"
              step="0.25"
              value={waterLiters}
              onChange={(e) => setWaterLiters(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
          <div>
            <label className="block text-xs text-[#80566C] mb-1">Sleep (Hours)</label>
            <input
              type="number"
              step="0.5"
              value={sleepHours}
              onChange={(e) => setSleepHours(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
            />
          </div>
        </div>
        <div className="flex items-center justify-between gap-4 pt-2">
          <div className="flex-1 max-w-xs">
            <label className="block text-xs text-[#80566C] mb-1 tabular-nums">
              Energy Level: {energyLevel}/10
            </label>
            <input
              type="range"
              min={1}
              max={10}
              value={energyLevel}
              onChange={(e) => setEnergyLevel(Number(e.target.value))}
              className="w-full accent-[#D98BB7]"
            />
          </div>
          <button
            type="submit"
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
          >
            Save Check-In
          </button>
        </div>
      </form>

      {sorted.length > 0 && (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3">
          <h3 className="font-display text-2xl font-semibold">Recent Wellness Trend</h3>
          <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
            {sorted.slice(0, 10).map((w) => (
              <div key={w.id} className="py-3 flex flex-wrap items-center justify-between gap-2 text-xs font-mono-num">
                <span>{w.date} · {w.workoutType} ({w.workoutMinutes}m)</span>
                <span>{w.waterLiters}L water · {w.sleepHours}h sleep · Energy {w.energyLevel}/10</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
