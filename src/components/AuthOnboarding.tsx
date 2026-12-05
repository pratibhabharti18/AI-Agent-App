import React, { useState } from 'react';
import { Moon, Sparkles, Sun, Check } from 'lucide-react';
import { User } from 'firebase/auth';
import { PWAInstallButton } from './PWAInstallControls';

interface AuthScreenProps {
  onGoogleSignIn: () => Promise<void>;
  loading: boolean;
  error: string | null;
}

export const AuthScreen: React.FC<AuthScreenProps> = ({ onGoogleSignIn, loading, error }) => {
  return (
    <div className="min-h-screen bg-[#FFF9F5] dark:bg-[#1D151A] text-[#42353C] dark:text-[#F8E8EF] flex items-center justify-center p-4 sm:p-8">
      <div className="max-w-5xl w-full grid grid-cols-1 lg:grid-cols-12 bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl overflow-hidden shadow-sm items-stretch">
        <div className="lg:col-span-6 relative min-h-[280px] lg:min-h-[540px] bg-[#F8E8EF] dark:bg-[#33252E]">
          <img
            src="/src/assets/images/hero_morning_sanctuary_1796506656135.jpg"
            alt="Sunlit linen journal, matcha cup, and blush garden roses on travertine table"
            referrerPolicy="no-referrer"
            className="w-full h-full object-cover lg:absolute lg:inset-0"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-[#42353C]/70 via-[#42353C]/20 to-transparent flex flex-col justify-end p-8 text-white">
            <p className="text-xs tracking-wide opacity-90 mb-2">
              Personal AI Life Manager · Accountability · Wellness
            </p>
            <h2 className="font-display text-3xl sm:text-4xl font-semibold leading-tight text-balance">
              Romanticise Your Life. Discipline Your Dreams.
            </h2>
          </div>
        </div>

        <div className="lg:col-span-6 p-8 sm:p-12 flex flex-col justify-center">
          <div className="mb-8">
            <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-2">
              Welcome to your sanctuary
            </p>
            <h1 className="font-display text-4xl sm:text-5xl font-semibold tracking-tight text-[#42353C] dark:text-[#FFF9F5] mb-4">
              HER ERA AI
            </h1>
            <p className="text-sm sm:text-base text-[#42353C]/80 dark:text-[#F8E8EF]/80 leading-relaxed">
              Your private executive planner, 5 AM morning companion, yearly goal architect, and
              gentle accountability partner—built to turn vision boards into measurable daily rituals.
            </p>
          </div>

          <div className="space-y-3 mb-8 text-sm text-[#42353C]/85 dark:text-[#F8E8EF]/85">
            <div className="flex items-start gap-3">
              <Sparkles className="w-4 h-4 text-[#D98BB7] mt-0.5 shrink-0" />
              <span>AI-guided daily timetables grounded in your real energy, sleep, and calendar.</span>
            </div>
            <div className="flex items-start gap-3">
              <Sun className="w-4 h-4 text-[#D98BB7] mt-0.5 shrink-0" />
              <span>Five-level task verification, streak-safe rest days, and evening reflection.</span>
            </div>
            <div className="flex items-start gap-3">
              <Moon className="w-4 h-4 text-[#D98BB7] mt-0.5 shrink-0" />
              <span>Strictly isolated private menstrual health & personal finance workspaces.</span>
            </div>
          </div>

          {error && (
            <div className="mb-5 p-3.5 rounded-2xl bg-[#F8E8EF] dark:bg-[#3A2832] border border-[#D98BB7]/50 text-xs text-[#80566C] dark:text-[#F8E8EF]">
              {error}
            </div>
          )}

          <button
            type="button"
            onClick={onGoogleSignIn}
            disabled={loading}
            className="gsi-material-button w-full"
          >
            <div className="gsi-material-button-state" />
            <div className="gsi-material-button-content-wrapper">
              <div className="gsi-material-button-icon">
                <svg
                  version="1.1"
                  xmlns="http://www.w3.org/2000/svg"
                  viewBox="0 0 48 48"
                  style={{ display: 'block' }}
                >
                  <path
                    fill="#EA4335"
                    d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
                  />
                  <path
                    fill="#4285F4"
                    d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
                  />
                  <path
                    fill="#FBBC05"
                    d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
                  />
                  <path
                    fill="#34A853"
                    d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
                  />
                </svg>
              </div>
              <span className="gsi-material-button-contents">
                {loading ? 'Signing in...' : 'Sign in with Google'}
              </span>
            </div>
          </button>

          <p className="mt-4 text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60 text-center">
            Your records are encrypted in transit and isolated to your personal account.
          </p>

          <div className="mt-4 flex justify-center">
            <PWAInstallButton variant="compact" />
          </div>

          <footer className="mt-6 pt-4 border-t border-[#E9D8C5]/60 dark:border-[#3D2D36] text-center text-xs text-[#80566C]/80 dark:text-[#F8E8EF]/60">
            © 2026 HER ERA AI · Developed by Pratibha Bharti
          </footer>
        </div>
      </div>
    </div>
  );
};

interface OnboardingProps {
  user: User;
  onComplete: (opts: {
    preferredName: string;
    wakeUpTime: string;
    bedtimeTarget: string;
    sleepHoursTarget: number;
    morningIntention: string;
    loadSampleData: boolean;
  }) => Promise<void>;
}

export const OnboardingWizard: React.FC<OnboardingProps> = ({ user, onComplete }) => {
  const firstName = (user.displayName || '').split(' ')[0] || 'Beautiful';
  const [preferredName, setPreferredName] = useState(firstName);
  const [wakeUpTime, setWakeUpTime] = useState('05:00');
  const [bedtimeTarget, setBedtimeTarget] = useState('22:00');
  const [sleepHoursTarget, setSleepHoursTarget] = useState(7.5);
  const [morningIntention, setMorningIntention] = useState(
    'Show up with quiet grace, deep focus, and devotion to my future self.'
  );
  const [loadSampleData, setLoadSampleData] = useState(true);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await onComplete({
        preferredName: preferredName.trim() || 'Beautiful',
        wakeUpTime,
        bedtimeTarget,
        sleepHoursTarget,
        morningIntention,
        loadSampleData,
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#FFF9F5] dark:bg-[#1D151A] text-[#42353C] dark:text-[#F8E8EF] flex items-center justify-center p-4 sm:p-8">
      <form
        onSubmit={handleSubmit}
        className="max-w-xl w-full bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 sm:p-10 shadow-sm space-y-6"
      >
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Personalize your HER ERA AI rhythm
          </p>
          <h1 className="font-display text-3xl font-semibold">Set Your Daily Foundation</h1>
        </div>

        <div className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
              What should I call you?
            </label>
            <input
              type="text"
              required
              value={preferredName}
              onChange={(e) => setPreferredName(e.target.value)}
              className="w-full px-4 py-3 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm focus:outline-none focus:border-[#D98BB7]"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
                Wake-up Target
              </label>
              <input
                type="time"
                value={wakeUpTime}
                onChange={(e) => setWakeUpTime(e.target.value)}
                className="w-full px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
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
              <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
                Sleep Target (hrs)
              </label>
              <input
                type="number"
                step="0.5"
                min={5}
                max={10}
                value={sleepHoursTarget}
                onChange={(e) => setSleepHoursTarget(Number(e.target.value))}
                className="w-full px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
              Default Morning Intention
            </label>
            <textarea
              rows={2}
              value={morningIntention}
              onChange={(e) => setMorningIntention(e.target.value)}
              className="w-full px-4 py-3 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm focus:outline-none focus:border-[#D98BB7]"
            />
          </div>

          <button
            type="button"
            onClick={() => setLoadSampleData(!loadSampleData)}
            className={`w-full text-left p-4 rounded-2xl border transition-colors flex items-start gap-3 ${
              loadSampleData
                ? 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7]'
                : 'bg-[#FFF9F5] dark:bg-[#1D151A] border-[#E9D8C5] dark:border-[#3D2D36]'
            }`}
          >
            <div
              className={`w-5 h-5 rounded-md border flex items-center justify-center mt-0.5 shrink-0 ${
                loadSampleData ? 'bg-[#D98BB7] border-[#D98BB7] text-white' : 'border-[#80566C]/40'
              }`}
            >
              {loadSampleData && <Check className="w-3.5 h-3.5" />}
            </div>
            <div>
              <p className="text-sm font-medium">Include Sample Starter Pack (clearly labeled as sample)</p>
              <p className="text-xs text-[#42353C]/70 dark:text-[#F8E8EF]/70 mt-0.5">
                Adds sample AI Engineer goals, vision cards, and 5 AM habits you can edit or delete anytime.
              </p>
            </div>
          </button>
        </div>

        <button
          type="submit"
          disabled={saving}
          className="w-full h-12 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white font-medium text-sm transition-colors disabled:opacity-60"
        >
          {saving ? 'Preparing Your Sanctuary...' : 'Enter HER ERA AI'}
        </button>
      </form>
    </div>
  );
};
