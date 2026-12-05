import React, { useState } from 'react';
import { Check, Mic, MicOff, Send, Volume2, VolumeX, X } from 'lucide-react';
import {
  AiMessage,
  DailyTask,
  Goal,
  Habit,
  TaskPriority,
  UserPreferences,
  WellnessLog,
} from '../types/herEra';
import { todayDateStr } from '../lib/firestoreApi';

interface AiAgentModuleProps {
  prefs: UserPreferences;
  goals: Goal[];
  habits: Habit[];
  tasks: DailyTask[];
  wellnessLogs: WellnessLog[];
  messages: AiMessage[];
  onSaveMessage: (msg: Omit<AiMessage, 'id' | 'ownerId'>) => Promise<string>;
  onUpdateMessageStatus: (id: string, status: 'approved' | 'declined') => Promise<void>;
  onCreateTask: (t: Omit<DailyTask, 'id' | 'ownerId'>) => Promise<void>;
}

interface PendingProposal {
  messageId: string;
  tasks: Array<{
    title: string;
    startTime: string;
    durationMinutes: number;
    category: string;
    priority: TaskPriority;
  }>;
}

export const AiAgentModule: React.FC<AiAgentModuleProps> = ({
  prefs,
  goals,
  habits,
  tasks,
  wellnessLogs,
  messages,
  onSaveMessage,
  onUpdateMessageStatus,
  onCreateTask,
}) => {
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [voiceOutput, setVoiceOutput] = useState(false);
  const [listening, setListening] = useState(false);
  const [pendingProposal, setPendingProposal] = useState<PendingProposal | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const today = todayDateStr();

  const speakText = (text: string) => {
    if (!voiceOutput || !('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.rate = 0.98;
    utter.pitch = 1.04;
    window.speechSynthesis.speak(utter);
  };

  const toggleVoiceInput = () => {
    const SpeechRec =
      (window as unknown as { SpeechRecognition?: new () => unknown; webkitSpeechRecognition?: new () => unknown })
        .SpeechRecognition ||
      (window as unknown as { webkitSpeechRecognition?: new () => unknown }).webkitSpeechRecognition;

    if (!SpeechRec) {
      setErrorMsg('Voice transcription is not supported in this browser; please type your note.');
      return;
    }

    if (listening) {
      setListening(false);
      return;
    }

    const rec = new SpeechRec() as {
      lang: string;
      interimResults: boolean;
      onresult: (ev: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void;
      onerror: () => void;
      onend: () => void;
      start: () => void;
    };
    rec.lang = 'en-US';
    rec.interimResults = false;
    rec.onresult = (ev) => {
      const transcript = ev.results?.[0]?.[0]?.transcript || '';
      if (transcript) setInput((prev) => (prev ? `${prev} ${transcript}` : transcript));
    };
    rec.onerror = () => setListening(false);
    rec.onend = () => setListening(false);
    setListening(true);
    rec.start();
  };

  const handleSend = async (promptText?: string) => {
    const text = (promptText ?? input).trim();
    if (!text || sending) return;
    setErrorMsg(null);
    if (!promptText) setInput('');
    setSending(true);

    try {
      await onSaveMessage({
        role: 'user',
        content: text,
        actionStatus: 'none',
      });

      const todayTasks = tasks.filter((t) => t.date === today);
      const latestWellness = wellnessLogs[wellnessLogs.length - 1];

      const res = await fetch('/api/ai/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message: text,
          history: messages.slice(-8).map((m) => ({ role: m.role, content: m.content })),
          context: {
            preferredName: prefs.preferredName,
            wakeUpTime: prefs.wakeUpTime,
            bedtimeTarget: prefs.bedtimeTarget,
            morningIntention: prefs.morningIntention,
            todayDate: today,
            goals: goals.map((g) => ({
              title: g.title,
              status: g.status,
              progress: `${g.currentValue}/${g.targetValue} ${g.unit}`,
            })),
            habits: habits.map((h) => ({
              title: h.title,
              currentStreak: h.currentStreak,
              doneToday: h.completedDates.includes(today),
            })),
            todayTasks: todayTasks.map((t) => ({
              title: t.title,
              startTime: t.startTime,
              status: t.status,
              verificationType: t.verificationType,
            })),
            recentWellness: latestWellness
              ? {
                  sleepHours: latestWellness.sleepHours,
                  energyLevel: latestWellness.energyLevel,
                  waterLiters: latestWellness.waterLiters,
                }
              : null,
          },
        }),
      });

      const data = await res.json();
      if (!res.ok) {
        throw new Error(data?.error || 'Could not reach HER ERA AI assistant.');
      }

      const requiresApproval = Boolean(data.requiresApproval && Array.isArray(data.proposedTasks) && data.proposedTasks.length > 0);
      const assistantId = await onSaveMessage({
        role: 'assistant',
        content: data.reply || 'I am here with you.',
        proposedActionSummary: data.proposedActionSummary || '',
        actionStatus: requiresApproval ? 'pending_approval' : 'none',
      });

      if (requiresApproval) {
        setPendingProposal({ messageId: assistantId, tasks: data.proposedTasks });
      }
      if (data.reply) speakText(data.reply);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Assistant error');
    } finally {
      setSending(false);
    }
  };

  const handleApproveProposal = async () => {
    if (!pendingProposal) return;
    for (const t of pendingProposal.tasks.slice(0, 6)) {
      await onCreateTask({
        title: t.title,
        date: today,
        startTime: /^\d{2}:\d{2}$/.test(t.startTime) ? t.startTime : '10:00',
        durationMinutes: Math.max(15, Math.min(240, Number(t.durationMinutes) || 30)),
        actualMinutes: 0,
        category: t.category || 'Personal Development',
        priority: t.priority || 'normal',
        status: 'pending',
        verificationType: 'none',
      });
    }
    await onUpdateMessageStatus(pendingProposal.messageId, 'approved');
    setPendingProposal(null);
  };

  const handleDeclineProposal = async () => {
    if (!pendingProposal) return;
    await onUpdateMessageStatus(pendingProposal.messageId, 'declined');
    setPendingProposal(null);
  };

  return (
    <div className="space-y-5 pb-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <p className="text-xs font-medium text-[#80566C] dark:text-[#D98BB7] mb-1">
            Personal Executive Assistant · Accountability Partner · Coach
          </p>
          <h1 className="font-display text-3xl sm:text-4xl font-semibold">HER ERA AI Agent</h1>
        </div>
        <button
          type="button"
          onClick={() => setVoiceOutput(!voiceOutput)}
          className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] text-xs font-medium whitespace-nowrap shrink-0"
        >
          {voiceOutput ? <Volume2 className="w-4 h-4 text-[#D98BB7]" /> : <VolumeX className="w-4 h-4" />}
          {voiceOutput ? 'Voice Replies On' : 'Voice Replies Off'}
        </button>
      </div>

      {/* Quick Prompts */}
      <div className="flex flex-wrap gap-2">
        {[
          'Check my progress today and ask me about any pending tasks.',
          'Break my main goal into three tasks for tomorrow morning.',
          'I missed a session today — help me reschedule without burnout.',
          'Give me a grounded evening pep talk.',
        ].map((prompt) => (
          <button
            key={prompt}
            type="button"
            onClick={() => handleSend(prompt)}
            className="px-3.5 py-2 rounded-xl bg-[#F8E8EF] dark:bg-[#33252E] text-xs text-[#42353C] dark:text-[#F8E8EF] hover:bg-[#F5DCE7] text-left"
          >
            {prompt}
          </button>
        ))}
      </div>

      {/* Conversation History */}
      <div className="bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-3xl p-5 sm:p-6 space-y-4 min-h-[360px] max-h-[540px] overflow-y-auto">
        {messages.length === 0 ? (
          <div className="py-12 text-center max-w-md mx-auto">
            <p className="font-display text-2xl font-semibold mb-2">
              Good to see you, {prefs.preferredName}.
            </p>
            <p className="text-sm text-[#80566C] dark:text-[#F8E8EF]/75">
              Tell me what you want to accomplish today, ask me to check your accountability, or talk
              through a goal. I never invent progress and I always ask before altering your calendar.
            </p>
          </div>
        ) : (
          messages.map((msg) => (
            <div
              key={msg.id}
              className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}
            >
              <div
                className={`max-w-[85%] rounded-2xl px-4 py-3 text-sm leading-relaxed ${
                  msg.role === 'user'
                    ? 'bg-[#D98BB7] text-white'
                    : 'bg-[#FFF9F5] dark:bg-[#1D151A] border border-[#E9D8C5] dark:border-[#3D2D36]'
                }`}
              >
                <p className="whitespace-pre-wrap">{msg.content}</p>
                {msg.proposedActionSummary && (
                  <p className="mt-2 pt-2 border-t border-[#E9D8C5]/50 text-xs text-[#80566C] dark:text-[#D98BB7]">
                    Proposed Schedule Action: {msg.proposedActionSummary} ({msg.actionStatus.replace('_', ' ')})
                  </p>
                )}
              </div>
            </div>
          ))
        )}

        {pendingProposal && (
          <div className="p-4 rounded-2xl bg-[#F8E8EF] dark:bg-[#33252E] border border-[#D98BB7] space-y-3">
            <p className="text-xs font-semibold text-[#80566C] dark:text-[#D98BB7]">
              Approval Required — Add These Tasks to Today&apos;s Schedule?
            </p>
            <ul className="space-y-1.5 text-xs">
              {pendingProposal.tasks.map((t, i) => (
                <li key={i} className="font-mono-num">
                  {t.startTime} · {t.title} ({t.durationMinutes}m · {t.priority})
                </li>
              ))}
            </ul>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={handleApproveProposal}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-[#D98BB7] text-white text-xs font-medium"
              >
                <Check className="w-3.5 h-3.5" />
                Approve & Schedule
              </button>
              <button
                type="button"
                onClick={handleDeclineProposal}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl border border-[#E9D8C5] text-xs font-medium"
              >
                <X className="w-3.5 h-3.5" />
                Decline
              </button>
            </div>
          </div>
        )}
      </div>

      {errorMsg && (
        <div className="p-3.5 rounded-2xl bg-[#F8E8EF] border border-[#D98BB7] text-xs text-[#80566C]">
          {errorMsg}
        </div>
      )}

      {/* Composer */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          handleSend();
        }}
        className="flex items-center gap-2 bg-white dark:bg-[#2A1F26] border border-[#E9D8C5] dark:border-[#3D2D36] rounded-2xl p-2"
      >
        <button
          type="button"
          onClick={toggleVoiceInput}
          aria-label="Voice input"
          className={`w-11 h-11 rounded-xl flex items-center justify-center shrink-0 ${
            listening ? 'bg-[#D98BB7] text-white' : 'text-[#80566C] hover:bg-[#F8E8EF]'
          }`}
        >
          {listening ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
        </button>
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask HER ERA AI to plan, check in, or adjust your day..."
          className="flex-1 bg-transparent px-2 py-2 text-sm focus:outline-none"
        />
        <button
          type="submit"
          disabled={sending || !input.trim()}
          className="h-11 px-5 rounded-xl bg-[#D98BB7] hover:bg-[#c978a6] text-white text-xs font-medium inline-flex items-center gap-1.5 disabled:opacity-50 whitespace-nowrap shrink-0"
        >
          <Send className="w-3.5 h-3.5" />
          {sending ? 'Thinking...' : 'Send'}
        </button>
      </form>
    </div>
  );
};
