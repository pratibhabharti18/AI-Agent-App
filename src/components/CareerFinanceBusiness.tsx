import React, { useMemo, useState } from 'react';
import { BookOpen, Briefcase, Plus, Sparkles, Trash2, Wallet } from 'lucide-react';
import { BusinessProject, CareerItem, FinanceRecord } from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

const AI_TOPICS = [
  'Python',
  'Django',
  'FastAPI',
  'SQL',
  'Pandas',
  'REST APIs',
  'Generative AI',
  'LLMs',
  'RAG',
  'Prompt Engineering',
  'Vector Databases',
  'AI Agent Development',
];

export const CareerModule: React.FC<{
  items: CareerItem[];
  onCreate: (item: Omit<CareerItem, 'id' | 'ownerId'>) => Promise<void>;
  onUpdate: (id: string, patch: Partial<CareerItem>) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
}> = ({ items, onCreate, onUpdate, onDelete }) => {
  const [tab, setTab] = useState<'skill' | 'application'>('skill');
  const [title, setTitle] = useState('');
  const [company, setCompany] = useState('');
  const [status, setStatus] = useState('Applied');
  const [jobLink, setJobLink] = useState('');
  const [selectedTopic, setSelectedTopic] = useState('RAG');
  const [lesson, setLesson] = useState<{
    lessonTitle: string;
    keyConcepts: string[];
    codingExercise: string;
    interviewQuestion: string;
    projectIdea: string;
  } | null>(null);
  const [loadingLesson, setLoadingLesson] = useState(false);
  const [answerDraft, setAnswerDraft] = useState('');
  const [evalResult, setEvalResult] = useState<string | null>(null);

  const skills = items.filter((i) => i.kind === 'skill');
  const apps = items.filter((i) => i.kind === 'application');

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await onCreate({
      kind: tab,
      title: title.trim(),
      company: tab === 'application' ? company.trim() : undefined,
      status: tab === 'skill' ? 'In Progress' : status,
      progress: tab === 'skill' ? 10 : 25,
      jobLink: tab === 'application' ? jobLink.trim() : undefined,
      targetDate: todayDateStr(),
    });
    setTitle('');
    setCompany('');
    setJobLink('');
  };

  const generateLesson = async () => {
    setLoadingLesson(true);
    setEvalResult(null);
    try {
      const res = await fetch('/api/ai/career-lesson', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ topic: selectedTopic }),
      });
      const data = await res.json();
      if (data?.lessonTitle) setLesson(data);
    } finally {
      setLoadingLesson(false);
    }
  };

  const evaluateAnswer = async () => {
    if (!lesson || !answerDraft.trim()) return;
    const res = await fetch('/api/ai/evaluate-work', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        taskTitle: `${selectedTopic}: ${lesson.interviewQuestion}`,
        submission: answerDraft,
        mode: 'career_interview',
      }),
    });
    const data = await res.json();
    if (data?.feedback) {
      setEvalResult(`${data.feedback} Next step: ${data.nextStep}`);
    }
  };

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            AI Engineering Track · Interview Practice · Applications
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">Career & Learning Lab</h1>
        </div>
        <div className="flex gap-1 p-1 bg-[#F8E8EF] dark:bg-[#2A1F26] rounded-xl w-fit">
          <button
            type="button"
            onClick={() => setTab('skill')}
            className={`px-4 py-2 rounded-lg text-xs font-medium ${
              tab === 'skill' ? 'bg-white dark:bg-[#3A2832] shadow-sm' : 'text-[#80566C]'
            }`}
          >
            Skills ({skills.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('application')}
            className={`px-4 py-2 rounded-lg text-xs font-medium ${
              tab === 'application' ? 'bg-white dark:bg-[#3A2832] shadow-sm' : 'text-[#80566C]'
            }`}
          >
            Job Applications ({apps.length})
          </button>
        </div>
      </div>

      {/* AI Study Coach */}
      <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="font-display text-2xl font-semibold flex items-center gap-2">
              <BookOpen className="w-5 h-5 text-[#D98BB7]" />
              Daily AI Engineering Lesson
            </h2>
            <p className="text-xs text-[#80566C] dark:text-[#F8E8EF]/75">
              Choose a core stack topic for a bite-sized lesson, coding drill, and mock interview check.
            </p>
          </div>
          <div className="flex items-center gap-2">
            <select
              value={selectedTopic}
              onChange={(e) => setSelectedTopic(e.target.value)}
              className="px-3 h-10 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs"
            >
              {AI_TOPICS.map((t) => (
                <option key={t}>{t}</option>
              ))}
            </select>
            <button
              type="button"
              onClick={generateLesson}
              disabled={loadingLesson}
              className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
            >
              <Sparkles className="w-3.5 h-3.5" />
              {loadingLesson ? 'Preparing...' : 'Generate Lesson'}
            </button>
          </div>
        </div>

        {lesson && (
          <div className="p-4 rounded-2xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] space-y-3 text-xs">
            <h3 className="text-base font-semibold">{lesson.lessonTitle}</h3>
            <ul className="list-disc pl-5 space-y-1">
              {lesson.keyConcepts.map((k, i) => (
                <li key={i}>{k}</li>
              ))}
            </ul>
            <p><strong>Coding Exercise:</strong> {lesson.codingExercise}</p>
            <p><strong>Interview Question:</strong> {lesson.interviewQuestion}</p>
            <p><strong>Mini Project Idea:</strong> {lesson.projectIdea}</p>
            <textarea
              rows={2}
              placeholder="Write your code approach or interview answer here for AI evaluation..."
              value={answerDraft}
              onChange={(e) => setAnswerDraft(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36]"
            />
            <button
              type="button"
              onClick={evaluateAnswer}
              className="px-4 py-2 rounded-xl bg-[#80566C] text-white font-medium"
            >
              Evaluate My Answer
            </button>
            {evalResult && <p className="p-3 rounded-xl bg-[#F8E8EF] dark:bg-[#33252E]">{evalResult}</p>}
          </div>
        )}
      </div>

      {/* Add Skill or Job Application */}
      <form
        onSubmit={handleAdd}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-5 flex flex-col sm:flex-row gap-3"
      >
        <input
          type="text"
          required
          placeholder={tab === 'skill' ? 'Skill or course name (e.g., FastAPI Async)' : 'Role title (e.g., Junior AI Engineer)'}
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          className="flex-1 px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />
        {tab === 'application' && (
          <>
            <input
              type="text"
              placeholder="Company"
              value={company}
              onChange={(e) => setCompany(e.target.value)}
              className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            />
            <select
              value={status}
              onChange={(e) => setStatus(e.target.value)}
              className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
            >
              <option>Applied</option>
              <option>Screening</option>
              <option>Interview Scheduled</option>
              <option>Offer</option>
              <option>Follow-Up</option>
            </select>
          </>
        )}
        <button
          type="submit"
          className="inline-flex items-center justify-center gap-1.5 px-5 h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium whitespace-nowrap shrink-0"
        >
          <Plus className="w-4 h-4" />
          Add {tab === 'skill' ? 'Skill' : 'Application'}
        </button>
      </form>

      <div className="space-y-3">
        {(tab === 'skill' ? skills : apps).map((item) => (
          <div
            key={item.id}
            className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
          >
            <div>
              <p className="text-xs text-[#80566C] dark:text-[#D98BB7]">
                {item.kind === 'application' ? `${item.company || 'Company'} · ${item.status}` : `Skill Track · ${item.status}`}
              </p>
              <h3 className="text-base font-semibold">{item.title}</h3>
            </div>
            <div className="flex items-center gap-3">
              <span className="font-mono-num text-xs">{item.progress}%</span>
              <button
                type="button"
                onClick={() => onUpdate(item.id, { progress: Math.min(100, item.progress + 15) })}
                className="px-3 py-1.5 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium"
              >
                +15%
              </button>
              <button
                type="button"
                onClick={() => onDelete(item.id)}
                aria-label="Delete career item"
                className="p-2 text-[#80566C] hover:text-rose-600"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

export const FinanceModule: React.FC<{
  records: FinanceRecord[];
  onCreate: (r: Omit<FinanceRecord, 'id' | 'ownerId'>) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
}> = ({ records, onCreate, onDelete }) => {
  const [kind, setKind] = useState<FinanceRecord['kind']>('income');
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('Salary');
  const [amount, setAmount] = useState(0);
  const [date] = useState(todayDateStr());

  const totals = useMemo(() => {
    const income = records.filter((r) => r.kind === 'income').reduce((s, r) => s + r.amount, 0);
    const expenses = records.filter((r) => r.kind === 'expense').reduce((s, r) => s + r.amount, 0);
    const invested = records.filter((r) => r.kind === 'investment').reduce((s, r) => s + r.amount, 0);
    const savingsRate = income > 0 ? Math.round(((income - expenses) / income) * 100) : 0;
    return { income, expenses, invested, savingsRate };
  }, [records]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || amount <= 0) return;
    await onCreate({ kind, title: title.trim(), category, amount, date });
    setTitle('');
    setAmount(0);
  };

  return (
    <div className="space-y-6 pb-8">
      <div>
        <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
          Personal Wealth · Budgeting · SIP Contributions
        </p>
        <h1 className="font-display text-3xl sm:text-4xl font-semibold">Financial Sanctuary</h1>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Total Income</p>
          <p className="text-xl font-semibold font-mono-num mt-1">₹{totals.income.toLocaleString()}</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Expenses</p>
          <p className="text-xl font-semibold font-mono-num mt-1">₹{totals.expenses.toLocaleString()}</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">SIP & Investments</p>
          <p className="text-xl font-semibold font-mono-num mt-1">₹{totals.invested.toLocaleString()}</p>
        </div>
        <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-5">
          <p className="text-xs text-[#80566C]">Net Savings Rate</p>
          <p className="text-xl font-semibold font-mono-num mt-1">{totals.savingsRate}%</p>
        </div>
      </div>

      <form
        onSubmit={handleSubmit}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 grid grid-cols-1 sm:grid-cols-5 gap-3"
      >
        <select
          value={kind}
          onChange={(e) => setKind(e.target.value as FinanceRecord['kind'])}
          className="px-3 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        >
          <option value="income">Income</option>
          <option value="expense">Expense</option>
          <option value="investment">SIP / Investment</option>
          <option value="goal">Emergency / Savings Goal</option>
        </select>
        <input
          type="text"
          required
          placeholder="Description"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />
        <input
          type="text"
          placeholder="Category"
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
        />
        <input
          type="number"
          min={1}
          required
          placeholder="Amount"
          value={amount || ''}
          onChange={(e) => setAmount(Number(e.target.value))}
          className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
        />
        <button
          type="submit"
          className="h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium inline-flex items-center justify-center gap-1.5"
        >
          <Wallet className="w-4 h-4" />
          Record
        </button>
      </form>

      <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3">
        <h2 className="font-display text-2xl font-semibold">Ledger</h2>
        {records.length === 0 ? (
          <p className="text-sm text-[#80566C]">No financial entries recorded yet.</p>
        ) : (
          <div className="divide-y divide-[#E9D8C5]/60 dark:divide-[#3D2D36]">
            {records.map((rec) => (
              <div key={rec.id} className="py-3 flex items-center justify-between gap-3 text-xs">
                <div>
                  <p className="font-semibold">{rec.title}</p>
                  <p className="text-[#80566C]">{rec.kind} · {rec.category} · {rec.date}</p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="font-mono-num font-semibold">₹{rec.amount.toLocaleString()}</span>
                  <button
                    type="button"
                    onClick={() => onDelete(rec.id)}
                    aria-label="Delete finance record"
                    className="p-1.5 text-[#80566C] hover:text-rose-600"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
        <p className="text-[11px] text-[#80566C]/75 pt-2">
          Financial calculations reflect your logged figures only; no investment returns are guaranteed.
        </p>
      </div>
    </div>
  );
};

export const BusinessModule: React.FC<{
  projects: BusinessProject[];
  onCreate: (p: Omit<BusinessProject, 'id' | 'ownerId'>) => Promise<void>;
  onUpdate: (id: string, patch: Partial<BusinessProject>) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
}> = ({ projects, onCreate, onUpdate, onDelete }) => {
  const [name, setName] = useState('');
  const [objective, setObjective] = useState('');
  const [revenueTarget, setRevenueTarget] = useState(50000);
  const [nextAction, setNextAction] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await onCreate({
      name: name.trim(),
      objective: objective.trim(),
      status: 'active',
      progress: 10,
      revenueTarget,
      revenueActual: 0,
      expenses: 0,
      deadline: '2026-12-31',
      nextAction: nextAction.trim() || 'Define MVP scope',
    });
    setName('');
    setObjective('');
    setNextAction('');
  };

  return (
    <div className="space-y-6 pb-8">
      <div>
        <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
          Side Ventures · Milestones · Revenue Analytics
        </p>
        <h1 className="font-display text-3xl sm:text-4xl font-semibold">Business & Side Projects</h1>
      </div>

      <form
        onSubmit={handleSubmit}
        className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3"
      >
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <input
            type="text"
            required
            placeholder="Project name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <input
            type="text"
            placeholder="Next concrete action"
            value={nextAction}
            onChange={(e) => setNextAction(e.target.value)}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <input
            type="number"
            placeholder="Revenue Target (₹)"
            value={revenueTarget}
            onChange={(e) => setRevenueTarget(Number(e.target.value))}
            className="px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm tabular-nums"
          />
        </div>
        <div className="flex flex-col sm:flex-row gap-3">
          <input
            type="text"
            placeholder="Core objective"
            value={objective}
            onChange={(e) => setObjective(e.target.value)}
            className="flex-1 px-4 py-2.5 rounded-xl bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36] text-sm"
          />
          <button
            type="submit"
            className="px-5 h-11 rounded-xl bg-[#D98BB7] text-white text-xs font-medium inline-flex items-center justify-center gap-1.5"
          >
            <Briefcase className="w-4 h-4" />
            Launch Project
          </button>
        </div>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {projects.map((p) => (
          <div
            key={p.id}
            className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-6 space-y-3"
          >
            <div className="flex items-start justify-between gap-2">
              <div>
                <p className="text-xs text-[#80566C] dark:text-[#D98BB7] capitalize">
                  {p.status} · Target ₹{p.revenueTarget.toLocaleString()}
                </p>
                <h3 className="font-display text-2xl font-semibold">{p.name}</h3>
              </div>
              <button
                type="button"
                onClick={() => onDelete(p.id)}
                aria-label="Delete project"
                className="p-2 text-[#80566C] hover:text-rose-600"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
            <p className="text-xs text-[#42353C]/80 dark:text-[#F8E8EF]/80">{p.objective}</p>
            <p className="text-xs font-medium">Next Action: {p.nextAction}</p>
            <div className="space-y-1">
              <div className="flex justify-between text-xs font-mono-num">
                <span>Completion</span>
                <span>{p.progress}%</span>
              </div>
              <div className="h-2 rounded-full bg-[#F8E8EF] dark:bg-[#3A2832] overflow-hidden">
                <div className="h-full bg-[#D98BB7]" style={{ width: `${p.progress}%` }} />
              </div>
            </div>
            <div className="flex gap-2 pt-1">
              <button
                type="button"
                onClick={() => onUpdate(p.id, { progress: Math.min(100, p.progress + 10) })}
                className="px-3 py-1.5 rounded-xl bg-[#F8E8EF] dark:bg-[#3A2832] text-xs font-medium"
              >
                +10% Milestone
              </button>
              <button
                type="button"
                onClick={() => onUpdate(p.id, { revenueActual: p.revenueActual + 5000 })}
                className="px-3 py-1.5 rounded-xl border border-[#E9D8C5] text-xs font-medium font-mono-num"
              >
                +₹5,000 Revenue (₹{p.revenueActual.toLocaleString()})
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
