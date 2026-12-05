import React, { useState } from 'react';
import { Plus, Sparkles, Trash2 } from 'lucide-react';
import { Goal, LifeCategory, VisionCategory, VisionItem } from '../types/herEra';

interface VisionBoardModuleProps {
  visions: VisionItem[];
  goals: Goal[];
  onCreateVision: (v: Omit<VisionItem, 'id' | 'ownerId'>) => Promise<void>;
  onUpdateVision: (id: string, patch: Partial<VisionItem>) => Promise<void>;
  onDeleteVision: (id: string) => Promise<void>;
  onCreateGoalFromVision: (g: Omit<Goal, 'id' | 'ownerId'>) => Promise<void>;
}

const VISION_CATEGORIES: Array<{ value: VisionCategory; label: string; lifeCat: LifeCategory }> = [
  { value: 'dream_career', label: 'Dream Career', lifeCat: 'career_learning' },
  { value: 'financial_freedom', label: 'Financial Freedom', lifeCat: 'financial_growth' },
  { value: 'dream_home', label: 'Dream Home', lifeCat: 'personal_development' },
  { value: 'travel', label: 'Travel', lifeCat: 'personal_social' },
  { value: 'fitness_body', label: 'Fitness & Body Goals', lifeCat: 'fitness_wellness' },
  { value: 'beauty_style', label: 'Beauty & Personal Style', lifeCat: 'mental_wellness' },
  { value: 'relationships_social', label: 'Relationships & Social Life', lifeCat: 'personal_social' },
  { value: 'personal_growth', label: 'Personal Growth', lifeCat: 'personal_development' },
  { value: 'business_entrepreneurship', label: 'Business & Entrepreneurship', lifeCat: 'business_projects' },
  { value: 'lifestyle_experiences', label: 'Lifestyle & Experiences', lifeCat: 'personal_social' },
];

const CURATED_IMAGES = [
  { label: 'AI Career Sanctuary', url: '/src/assets/images/vision_career_engineer_1796506656867.jpg' },
  { label: 'Sunlit Parisian Home', url: '/src/assets/images/vision_dream_home_1796506656894.jpg' },
  { label: 'Mediterranean Terrace', url: '/src/assets/images/vision_travel_amalfi_1796506656837.jpg' },
  { label: 'Pilates & Wellness Studio', url: '/src/assets/images/vision_wellness_pilates_1796506657591.jpg' },
  { label: '5 AM Journal Ritual', url: '/src/assets/images/hero_morning_sanctuary_1796506656135.jpg' },
];

export const VisionBoardModule: React.FC<VisionBoardModuleProps> = ({
  visions,
  goals,
  onCreateVision,
  onUpdateVision,
  onDeleteVision,
  onCreateGoalFromVision,
}) => {
  const [catFilter, setCatFilter] = useState<'all' | VisionCategory>('all');
  const [showForm, setShowForm] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState<VisionCategory>('dream_career');
  const [affirmation, setAffirmation] = useState('');
  const [targetDate, setTargetDate] = useState('2026-12-31');
  const [imageUrl, setImageUrl] = useState(CURATED_IMAGES[0].url);
  const [linkedGoalId, setLinkedGoalId] = useState('');
  const [aiPlan, setAiPlan] = useState<{
    vision: VisionItem;
    yearlyTarget: string;
    quarterlyMilestones: string[];
    coachingNote: string;
  } | null>(null);
  const [loadingAi, setLoadingAi] = useState<string | null>(null);

  const filtered =
    catFilter === 'all' ? visions : visions.filter((v) => v.category === catFilter);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await onCreateVision({
      title: title.trim(),
      description: description.trim(),
      category,
      affirmation: affirmation.trim() || 'I am becoming the woman my future self thanks.',
      targetDate,
      imageUrl: imageUrl.trim() || CURATED_IMAGES[0].url,
      linkedGoalId: linkedGoalId || undefined,
      progress: 0,
      status: 'dreaming',
    });
    setTitle('');
    setDescription('');
    setAffirmation('');
    setShowForm(false);
  };

  const handleTurnIntoAction = async (vision: VisionItem) => {
    setLoadingAi(vision.id);
    try {
      const res = await fetch('/api/ai/breakdown-goal', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title: vision.title,
          description: vision.description || vision.affirmation,
          targetDate: vision.targetDate,
        }),
      });
      const data = await res.json();
      if (data?.yearlyTarget) {
        setAiPlan({
          vision,
          yearlyTarget: data.yearlyTarget,
          quarterlyMilestones: data.quarterlyMilestones || [],
          coachingNote: data.coachingNote || '',
        });
      }
    } finally {
      setLoadingAi(null);
    }
  };

  const confirmCreateGoalFromPlan = async () => {
    if (!aiPlan) return;
    const catMeta = VISION_CATEGORIES.find((c) => c.value === aiPlan.vision.category);
    await onCreateGoalFromVision({
      title: aiPlan.vision.title,
      description: aiPlan.yearlyTarget,
      category: catMeta?.lifeCat || 'personal_development',
      horizon: 'yearly',
      year: 2026,
      startingValue: 0,
      targetValue: Math.max(1, aiPlan.quarterlyMilestones.length || 4),
      currentValue: 0,
      unit: 'milestones',
      targetDate: aiPlan.vision.targetDate || '2026-12-31',
      priority: 'important',
      status: 'in_progress',
      milestones: aiPlan.quarterlyMilestones.slice(0, 10),
      milestoneDone: aiPlan.quarterlyMilestones.slice(0, 10).map(() => false),
      visionId: aiPlan.vision.id,
    });
    setAiPlan(null);
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Pinterest-Inspired Dream Architecture
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">My Vision Board</h1>
        </div>
        <button
          type="button"
          onClick={() => setShowForm(!showForm)}
          className="inline-flex items-center justify-center gap-2 px-5 h-11 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-sm font-medium whitespace-nowrap shrink-0"
        >
          <Plus className="w-4 h-4" />
          Add Vision
        </button>
      </div>

      {/* Category Filter Strip */}
      <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
        <button
          type="button"
          onClick={() => setCatFilter('all')}
          className={`px-3.5 py-2 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 ${
            catFilter === 'all'
              ? 'bg-[#D98BB7] text-white'
              : 'bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C] dark:text-[#F8E8EF]'
          }`}
        >
          All Dreams
        </button>
        {VISION_CATEGORIES.map((c) => (
          <button
            key={c.value}
            type="button"
            onClick={() => setCatFilter(c.value)}
            className={`px-3.5 py-2 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 ${
              catFilter === c.value
                ? 'bg-[#D98BB7] text-white'
                : 'bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] text-[#80566C] dark:text-[#F8E8EF]'
            }`}
          >
            {c.label}
          </button>
        ))}
      </div>

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="bg-white dark:bg-[#2A1F26] border border-[#D98BB7] rounded-3xl p-6 space-y-4"
        >
          <h2 className="font-display text-2xl font-semibold">Pin a New Vision</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <input
              type="text"
              required
              placeholder="Vision title (e.g., AI Engineer earning ₹1,00,000/mo)"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as VisionCategory)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              {VISION_CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <input
              type="text"
              placeholder="Personal affirmation"
              value={affirmation}
              onChange={(e) => setAffirmation(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <input
              type="date"
              value={targetDate}
              onChange={(e) => setTargetDate(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#80566C] dark:text-[#F8E8EF]/80 mb-1.5">
              Choose Editorial Visual or Paste Image URL
            </label>
            <div className="flex flex-wrap gap-2 mb-2">
              {CURATED_IMAGES.map((img) => (
                <button
                  key={img.url}
                  type="button"
                  onClick={() => setImageUrl(img.url)}
                  className={`px-3 py-1.5 rounded-lg text-xs border ${
                    imageUrl === img.url
                      ? 'bg-[#F8E8EF] dark:bg-[#3A2832] border-[#D98BB7]'
                      : 'border-[#E9D8C5] dark:border-[#3D2D36]'
                  }`}
                >
                  {img.label}
                </button>
              ))}
            </div>
            <input
              type="url"
              placeholder="Or paste an image URL"
              value={imageUrl}
              onChange={(e) => setImageUrl(e.target.value)}
              className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
          </div>
          {goals.length > 0 && (
            <select
              value={linkedGoalId}
              onChange={(e) => setLinkedGoalId(e.target.value)}
              className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option value="">Link to an existing yearly goal (optional)</option>
              {goals.map((g) => (
                <option key={g.id} value={g.id}>
                  {g.title}
                </option>
              ))}
            </select>
          )}
          <textarea
            rows={2}
            placeholder="Describe what achieving this looks and feels like..."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            className="w-full px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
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
              Pin to Board
            </button>
          </div>
        </form>
      )}

      {/* AI Approval Prompt for Creating Linked Goal */}
      {aiPlan && (
        <div className="bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] rounded-3xl p-6 space-y-3">
          <p className="text-xs font-semibold text-[#80566C] dark:text-[#D98BB7]">
            Confirm New Linked Yearly Goal
          </p>
          <h3 className="font-display text-2xl font-semibold">{aiPlan.vision.title}</h3>
          <p className="text-sm">{aiPlan.yearlyTarget}</p>
          <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/80">{aiPlan.coachingNote}</p>
          <ul className="list-disc pl-5 text-xs space-y-1">
            {aiPlan.quarterlyMilestones.map((m, i) => (
              <li key={i}>{m}</li>
            ))}
          </ul>
          <div className="flex items-center gap-3 pt-2">
            <button
              type="button"
              onClick={confirmCreateGoalFromPlan}
              className="px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
            >
              Approve & Create Yearly Goal
            </button>
            <button
              type="button"
              onClick={() => setAiPlan(null)}
              className="px-4 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
            >
              Dismiss
            </button>
          </div>
        </div>
      )}

      {filtered.length === 0 ? (
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-10 text-center">
          <p className="font-display text-2xl font-semibold mb-2">Your vision canvas awaits</p>
          <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/70 mb-4">
            Pin your dream career, home, travel, and wellness visions, then link them to measurable yearly goals.
          </p>
          <button
            type="button"
            onClick={() => setShowForm(true)}
            className="px-5 py-2.5 rounded-xl bg-[#D98BB7] text-white text-sm font-medium"
          >
            Pin Your First Dream
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {filtered.map((vision) => {
            const linked = goals.find((g) => g.id === vision.linkedGoalId || g.visionId === vision.id);
            const actualPct = linked
              ? Math.min(100, Math.round((linked.currentValue / Math.max(1, linked.targetValue)) * 100))
              : vision.progress;
            return (
              <div
                key={vision.id}
                className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl overflow-hidden flex flex-col justify-between"
              >
                <div>
                  <div className="relative aspect-[4/3] bg-gradient-to-br from-[#F8E8EF] to-[#E9D8C5]">
                    <img
                      src={vision.imageUrl}
                      alt={vision.title}
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover"
                    />
                  </div>
                  <div className="p-5 space-y-3">
                    <div className="flex items-center justify-between gap-2 text-xs text-[#80566C] dark:text-[#D98BB7]">
                      <span className="capitalize">{vision.category.replace('_', ' ')} · {vision.targetDate}</span>
                      <button
                        type="button"
                        onClick={() => onDeleteVision(vision.id)}
                        aria-label="Delete vision"
                        className="p-1.5 hover:text-rose-600"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                    <h3 className="font-display text-2xl font-semibold leading-snug">{vision.title}</h3>
                    {vision.affirmation && (
                      <p className="text-xs italic text-[#80566C] dark:text-[#F8E8EF]/80">
                        “{vision.affirmation}”
                      </p>
                    )}
                    {vision.description && (
                      <p className="text-xs text-[#42353C]/80 dark:text-[#F8E8EF]/75">
                        {vision.description}
                      </p>
                    )}

                    {/* Planned vs Actual Comparison */}
                    <div className="pt-2 space-y-1.5">
                      <div className="flex justify-between text-xs font-mono-num">
                        <span>Actual Progress</span>
                        <span>{actualPct}%</span>
                      </div>
                      <div className="h-2 rounded-full bg-[#F8E8EF] dark:bg-[#3A2832] overflow-hidden">
                        <div
                          className="h-full rounded-full bg-[#D98BB7]"
                          style={{ width: `${actualPct}%` }}
                        />
                      </div>
                      {linked && (
                        <p className="text-[11px] text-[#80566C] dark:text-[#F8E8EF]/70">
                          Linked Goal: {linked.title}
                        </p>
                      )}
                    </div>
                  </div>
                </div>

                <div className="px-5 pb-5 flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => handleTurnIntoAction(vision)}
                    disabled={loadingAi === vision.id}
                    className="flex-1 h-10 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-[#80566C] dark:text-[#F8E8EF] text-xs font-medium inline-flex items-center justify-center gap-1.5 hover:bg-[#F5DCE7]"
                  >
                    <Sparkles className="w-3.5 h-3.5 text-[#D98BB7]" />
                    {loadingAi === vision.id ? 'Mapping...' : 'Convert to Action Plan'}
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateVision(vision.id, {
                        progress: Math.min(100, vision.progress + 10),
                        status: vision.progress + 10 >= 100 ? 'manifested' : 'in_motion',
                      })
                    }
                    className="h-10 px-3 rounded-xl border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium"
                  >
                    +10%
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
