import 'dotenv/config';
import express from 'express';
import type { Request, Response } from 'express';
import path from 'path';
import { fileURLToPath } from 'url';
import { GoogleGenAI, Type } from '@google/genai';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const MODEL_NAME = 'gemini-4-hydrogen';

function getAiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error('GEMINI_API_KEY is not configured in the server environment.');
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
}

const HER_ERA_SYSTEM_INSTRUCTION = `
You are HER ERA AI — an intelligent, warm, poised, and deeply supportive personal executive assistant, life coach, productivity manager, accountability partner, and wellness companion.
Tagline: "Romanticise Your Life. Discipline Your Dreams."

CORE RULES YOU MUST NEVER VIOLATE:
1. NEVER fabricate completed tasks, progress, health readings, or financial transactions.
2. NEVER assume a task is completed merely because time has passed. Only count tasks explicitly marked as completed.
3. Distinguish clearly between: user-confirmed completion, timer/evidence/calendar verified completion, pending tasks, postponed tasks, and missed tasks.
4. Ask for explicit user approval before making significant schedule changes or creating calendar commitments.
5. Respect user-defined rest days and never shame the user for missing a task. Encourage consistency over perfection.
6. Always consider sleep duration and bedtime before suggesting an early 5:00 AM wake-up. Recommend adequate rest first if sleep is below target.
7. Separate general lifestyle guidance from medical advice. Never diagnose conditions, never claim certainty about ovulation or pregnancy, and advise consulting a clinician for concerning symptoms.
8. Never guarantee investment returns. Help only with structured budgeting and calculations.
9. Tone: warm, encouraging, feminine, poised, and grounded—not overly sugary or unrealistic.
`;

function sanitizeString(value: unknown, maxLen = 2000): string {
  if (typeof value !== 'string') return '';
  return value.trim().slice(0, maxLen);
}

function handleAiError(res: Response, err: unknown) {
  const message = err instanceof Error ? err.message : 'Unexpected AI service error';
  const status = message.includes('GEMINI_API_KEY') ? 503 : 500;
  console.error('[HER ERA AI Server Error]', message);
  res.status(status).json({ error: message });
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  app.get('/api/health', (_req: Request, res: Response) => {
    res.json({ ok: true, service: 'her-era-ai' });
  });

  // 1. Conversational Personal AI Agent (with structured proposed actions requiring approval)
  app.post('/api/ai/chat', async (req: Request, res: Response) => {
    try {
      const message = sanitizeString(req.body?.message, 2500);
      if (!message) {
        res.status(400).json({ error: 'Message is required.' });
        return;
      }

      const context = req.body?.context && typeof req.body.context === 'object' ? req.body.context : {};
      const history = Array.isArray(req.body?.history) ? req.body.history.slice(-10) : [];

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({
          userMessage: message,
          recentConversation: history,
          authorizedUserContext: context,
        }),
        config: {
          systemInstruction:
            HER_ERA_SYSTEM_INSTRUCTION +
            `\nRespond with JSON matching the schema. If the user asks to add tasks, reschedule missed work, or adjust goals, put those concrete items in proposedTasks and set requiresApproval=true so the user can approve them with one tap.`,
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              reply: {
                type: Type.STRING,
                description: 'Warm, poised, practical response grounded only in authorizedUserContext.',
              },
              requiresApproval: {
                type: Type.BOOLEAN,
                description: 'True if proposing tasks or schedule modifications that need user confirmation.',
              },
              proposedActionSummary: {
                type: Type.STRING,
                description: 'Short 1-sentence summary of the proposed schedule/task change, or empty string.',
              },
              proposedTasks: {
                type: Type.ARRAY,
                items: {
                  type: Type.OBJECT,
                  properties: {
                    title: { type: Type.STRING },
                    startTime: { type: Type.STRING, description: 'HH:MM 24h format' },
                    durationMinutes: { type: Type.INTEGER },
                    category: { type: Type.STRING },
                    priority: { type: Type.STRING, description: 'critical | important | normal | optional' },
                  },
                },
              },
              encouragementQuote: {
                type: Type.STRING,
                description: 'Optional short gentle reminder.',
              },
            },
            required: ['reply', 'requiresApproval', 'proposedActionSummary', 'proposedTasks'],
          },
        },
      });

      const parsed = JSON.parse((response.text ?? '{}').trim() || '{}');
      res.json(parsed);
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 2. Intelligent Daily Schedule Generator
  app.post('/api/ai/plan-day', async (req: Request, res: Response) => {
    try {
      const context = req.body?.context && typeof req.body.context === 'object' ? req.body.context : {};
      const ai = getAiClient();

      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({
          instruction:
            'Generate a realistic, balanced daily schedule for today using my goals, pending tasks, calendar events, sleep hours, and energy check-in. Do not overload the day. If sleepHours < 6.5, include a gentle sleep recovery note instead of forcing a 5 AM wake-up.',
          context,
        }),
        config: {
          systemInstruction: HER_ERA_SYSTEM_INSTRUCTION,
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              morningGreeting: { type: Type.STRING },
              sleepAdvisory: { type: Type.STRING },
              topThreePriorities: {
                type: Type.ARRAY,
                items: { type: Type.STRING },
              },
              scheduleBlocks: {
                type: Type.ARRAY,
                items: {
                  type: Type.OBJECT,
                  properties: {
                    title: { type: Type.STRING },
                    startTime: { type: Type.STRING, description: 'HH:MM 24h format' },
                    durationMinutes: { type: Type.INTEGER },
                    category: { type: Type.STRING },
                    priority: { type: Type.STRING, description: 'critical | important | normal | optional' },
                    rationale: { type: Type.STRING },
                  },
                },
              },
            },
            required: ['morningGreeting', 'sleepAdvisory', 'topThreePriorities', 'scheduleBlocks'],
          },
        },
      });

      const parsed = JSON.parse((response.text ?? '{}').trim() || '{}');
      res.json(parsed);
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 3. Vision-to-Goal Hierarchy Breakdown
  app.post('/api/ai/breakdown-goal', async (req: Request, res: Response) => {
    try {
      const title = sanitizeString(req.body?.title, 200);
      const description = sanitizeString(req.body?.description, 600);
      const targetDate = sanitizeString(req.body?.targetDate, 30);
      if (!title) {
        res.status(400).json({ error: 'Goal or vision title is required.' });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({ title, description, targetDate }),
        config: {
          systemInstruction:
            HER_ERA_SYSTEM_INSTRUCTION +
            '\nTurn this vision or yearly goal into a clear hierarchy: yearly target, quarterly milestones, monthly focus, weekly actions, and daily habits.',
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              yearlyTarget: { type: Type.STRING },
              quarterlyMilestones: { type: Type.ARRAY, items: { type: Type.STRING } },
              monthlyTargets: { type: Type.ARRAY, items: { type: Type.STRING } },
              weeklyActions: { type: Type.ARRAY, items: { type: Type.STRING } },
              dailyHabits: { type: Type.ARRAY, items: { type: Type.STRING } },
              coachingNote: { type: Type.STRING },
            },
            required: ['yearlyTarget', 'quarterlyMilestones', 'monthlyTargets', 'weeklyActions', 'dailyHabits', 'coachingNote'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 4. Accountability & Career Work Evaluation (Level 5 AI Evaluation)
  app.post('/api/ai/evaluate-work', async (req: Request, res: Response) => {
    try {
      const taskTitle = sanitizeString(req.body?.taskTitle, 200);
      const submission = sanitizeString(req.body?.submission, 2500);
      const mode = sanitizeString(req.body?.mode, 40) || 'accountability';
      if (!taskTitle || !submission) {
        res.status(400).json({ error: 'Task title and submission note/code are required.' });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({ taskTitle, submission, mode }),
        config: {
          systemInstruction:
            HER_ERA_SYSTEM_INSTRUCTION +
            '\nEvaluate the user submitted reflection, coding exercise, or milestone honestly and encouragingly. Never invent progress that is not evidenced in the submission.',
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              verifiedMeaningfulProgress: { type: Type.BOOLEAN },
              feedback: { type: Type.STRING },
              strengths: { type: Type.ARRAY, items: { type: Type.STRING } },
              nextStep: { type: Type.STRING },
            },
            required: ['verifiedMeaningfulProgress', 'feedback', 'strengths', 'nextStep'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 5. Weekly & Monthly Performance & Procrastination Pattern Report
  app.post('/api/ai/weekly-report', async (req: Request, res: Response) => {
    try {
      const stats = req.body?.stats && typeof req.body.stats === 'object' ? req.body.stats : {};
      const ai = getAiClient();

      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({
          instruction:
            'Analyse the user weekly completion, habits, missed task reasons, learning hours, workouts, and finances. Detect any procrastination patterns gently, highlight wins, and recommend 3 concrete priorities for next week.',
          stats,
        }),
        config: {
          systemInstruction: HER_ERA_SYSTEM_INSTRUCTION,
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              executiveSummary: { type: Type.STRING },
              patternObservation: { type: Type.STRING },
              celebratedWins: { type: Type.ARRAY, items: { type: Type.STRING } },
              nextWeekPriorities: { type: Type.ARRAY, items: { type: Type.STRING } },
              compassionateAdvice: { type: Type.STRING },
            },
            required: ['executiveSummary', 'patternObservation', 'celebratedWins', 'nextWeekPriorities', 'compassionateAdvice'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 6. Romanticise My Life & Lifestyle Rituals
  app.post('/api/ai/romanticise', async (req: Request, res: Response) => {
    try {
      const mood = sanitizeString(req.body?.mood, 80) || 'calm';
      const timeOfDay = sanitizeString(req.body?.timeOfDay, 30) || 'morning';
      const focus = sanitizeString(req.body?.focus, 200);
      const ai = getAiClient();

      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({ mood, timeOfDay, focus }),
        config: {
          systemInstruction:
            HER_ERA_SYSTEM_INSTRUCTION +
            '\nCreate grounded, sensory, attainable lifestyle ideas to romanticise an ordinary day without unrealistic luxury spending.',
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              affirmation: { type: Type.STRING },
              ritualIdea: { type: Type.STRING },
              outfitAndGroomingNote: { type: Type.STRING },
              journalingPrompt: { type: Type.STRING },
              readingOrCreativeSuggestion: { type: Type.STRING },
            },
            required: ['affirmation', 'ritualIdea', 'outfitAndGroomingNote', 'journalingPrompt', 'readingOrCreativeSuggestion'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 7. Private Cycle Wellness Companion (Strictly isolated to Period Tracker view)
  app.post('/api/ai/cycle-wellness', async (req: Request, res: Response) => {
    try {
      const phase = sanitizeString(req.body?.phase, 60);
      const symptoms = Array.isArray(req.body?.symptoms) ? req.body.symptoms.slice(0, 12) : [];
      const energyLevel = Number(req.body?.energyLevel) || 5;
      const ai = getAiClient();

      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({ phase, symptoms, energyLevel }),
        config: {
          systemInstruction:
            HER_ERA_SYSTEM_INSTRUCTION +
            '\nProvide gentle non-diagnostic lifestyle wellness adjustments (movement intensity, hydration, rest, workload pacing) for the user reported cycle phase and symptoms. Include a clear non-medical disclaimer.',
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              movementGuidance: { type: Type.STRING },
              workloadPacing: { type: Type.STRING },
              nourishmentAndHydration: { type: Type.STRING },
              selfCareRitual: { type: Type.STRING },
              medicalNotice: { type: Type.STRING },
            },
            required: ['movementGuidance', 'workloadPacing', 'nourishmentAndHydration', 'selfCareRitual', 'medicalNotice'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 8. AI Career Lesson & Interview Drill Generator
  app.post('/api/ai/career-lesson', async (req: Request, res: Response) => {
    try {
      const topic = sanitizeString(req.body?.topic, 120);
      const level = sanitizeString(req.body?.level, 40) || 'intermediate';
      if (!topic) {
        res.status(400).json({ error: 'Learning topic is required.' });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: MODEL_NAME,
        contents: JSON.stringify({ topic, level }),
        config: {
          systemInstruction: HER_ERA_SYSTEM_INSTRUCTION,
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              lessonTitle: { type: Type.STRING },
              keyConcepts: { type: Type.ARRAY, items: { type: Type.STRING } },
              codingExercise: { type: Type.STRING },
              interviewQuestion: { type: Type.STRING },
              projectIdea: { type: Type.STRING },
            },
            required: ['lessonTitle', 'keyConcepts', 'codingExercise', 'interviewQuestion', 'projectIdea'],
          },
        },
      });

      res.json(JSON.parse((response.text ?? '{}').trim() || '{}'));
    } catch (err) {
      handleAiError(res, err);
    }
  });

  // 9. Google Calendar Proxy Routes (Bearer token passed from client in-memory auth)
  app.get('/api/calendar/events', async (req: Request, res: Response) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      res.status(401).json({ error: 'Missing Google Calendar authorization token.' });
      return;
    }

    try {
      const timeMin = sanitizeString(req.query.timeMin, 40) || new Date().toISOString();
      const timeMax = sanitizeString(req.query.timeMax, 40);
      const params = new URLSearchParams({
        singleEvents: 'true',
        orderBy: 'startTime',
        maxResults: '25',
        timeMin,
      });
      if (timeMax) params.set('timeMax', timeMax);

      const gRes = await fetch(
        `https://www.googleapis.com/calendar/v3/calendars/primary/events?${params.toString()}`,
        {
          headers: { Authorization: authHeader },
        }
      );

      const data = await gRes.json();
      if (!gRes.ok) {
        res.status(gRes.status).json({ error: data?.error?.message || 'Failed to read Google Calendar events.' });
        return;
      }
      res.json(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Calendar request failed';
      res.status(500).json({ error: msg });
    }
  });

  app.post('/api/calendar/events', async (req: Request, res: Response) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      res.status(401).json({ error: 'Missing Google Calendar authorization token.' });
      return;
    }

    const summary = sanitizeString(req.body?.summary, 180);
    const startIso = sanitizeString(req.body?.startIso, 40);
    const endIso = sanitizeString(req.body?.endIso, 40);
    const description = sanitizeString(req.body?.description, 500);

    if (!summary || !startIso || !endIso) {
      res.status(400).json({ error: 'Event summary, startIso, and endIso are required.' });
      return;
    }

    try {
      const gRes = await fetch('https://www.googleapis.com/calendar/v3/calendars/primary/events', {
        method: 'POST',
        headers: {
          Authorization: authHeader,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          summary,
          description,
          start: { dateTime: startIso },
          end: { dateTime: endIso },
        }),
      });
      const data = await gRes.json();
      if (!gRes.ok) {
        res.status(gRes.status).json({ error: data?.error?.message || 'Failed to create Google Calendar event.' });
        return;
      }
      res.json(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Calendar event creation failed';
      res.status(500).json({ error: msg });
    }
  });

  app.patch('/api/calendar/events/:eventId', async (req: Request, res: Response) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      res.status(401).json({ error: 'Missing Google Calendar authorization token.' });
      return;
    }

    const eventId = sanitizeString(req.params.eventId, 160);
    if (!/^[a-zA-Z0-9_-]+$/.test(eventId)) {
      res.status(400).json({ error: 'Invalid calendar event ID.' });
      return;
    }

    const payload: Record<string, unknown> = {};
    if (req.body?.summary) payload.summary = sanitizeString(req.body.summary, 180);
    if (req.body?.startIso) payload.start = { dateTime: sanitizeString(req.body.startIso, 40) };
    if (req.body?.endIso) payload.end = { dateTime: sanitizeString(req.body.endIso, 40) };

    try {
      const gRes = await fetch(
        `https://www.googleapis.com/calendar/v3/calendars/primary/events/${encodeURIComponent(eventId)}`,
        {
          method: 'PATCH',
          headers: {
            Authorization: authHeader,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify(payload),
        }
      );
      const data = await gRes.json();
      if (!gRes.ok) {
        res.status(gRes.status).json({ error: data?.error?.message || 'Failed to update Google Calendar event.' });
        return;
      }
      res.json(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Calendar event update failed';
      res.status(500).json({ error: msg });
    }
  });

  // Mount Vite middleware in development or static dist in production
  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req: Request, res: Response) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`HER ERA AI server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start HER ERA AI server:', err);
  process.exit(1);
});
