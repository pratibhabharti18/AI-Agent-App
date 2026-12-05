import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  limit,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';
import { db, handleFirestoreError, OperationType } from './firebase';
import {
  AiMessage,
  BusinessProject,
  CareerItem,
  DailyTask,
  FinanceRecord,
  Goal,
  Habit,
  PeriodLog,
  ReflectionEntry,
  UserPreferences,
  VisionItem,
  WellnessLog,
} from '../types/herEra';

export const DEFAULT_DASHBOARD_WIDGETS = [
  'schedule',
  'top_priorities',
  'habits',
  'streak',
  'yearly_goals',
  'vision_shortcut',
  'ai_shortcut',
  'night_review',
];

export const DEFAULT_MORNING_CHECKLIST = [
  'Wake up gently & hydrate (500 ml water)',
  'Freshen up & skincare ritual',
  '5-minute stillness or meditation',
  'Gratitude journaling & daily affirmations',
  'Morning walk, pilates, or movement',
  '15 pages of reading',
  'Focused AI & career skill sprint',
];

export function todayDateStr(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function makeDocId(prefix: string): string {
  const rand = Math.random().toString(36).slice(2, 8);
  return `${prefix}_${Date.now()}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, '_');
}

function clampStr(val: string | undefined, max: number): string {
  return (val ?? '').trim().slice(0, max);
}

export async function ensureUserAnchor(uid: string, displayName: string): Promise<boolean> {
  const userPath = `users/${uid}`;
  try {
    const snap = await getDoc(doc(db, 'users', uid));
    if (!snap.exists()) {
      await setDoc(doc(db, 'users', uid), {
        ownerId: uid,
        displayName: clampStr(displayName || 'Beautiful Soul', 100) || 'Beautiful Soul',
        onboardingCompleted: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      return false;
    }
    return Boolean(snap.data()?.onboardingCompleted);
  } catch (err) {
    handleFirestoreError(err, OperationType.GET, userPath);
  }
}

export async function completeUserOnboarding(uid: string, displayName: string): Promise<void> {
  const userPath = `users/${uid}`;
  try {
    await updateDoc(doc(db, 'users', uid), {
      displayName: clampStr(displayName, 100) || 'Beautiful Soul',
      onboardingCompleted: true,
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, userPath);
  }
}

export async function loadPreferences(uid: string): Promise<UserPreferences | null> {
  const path = `users/${uid}/preferences/settings`;
  try {
    const snap = await getDoc(doc(db, 'users', uid, 'preferences', 'settings'));
    if (!snap.exists()) return null;
    return { id: snap.id, ...(snap.data() as Omit<UserPreferences, 'id'>) };
  } catch (err) {
    handleFirestoreError(err, OperationType.GET, path);
  }
}

export async function savePreferences(
  uid: string,
  prefs: Omit<UserPreferences, 'id' | 'ownerId'>
): Promise<void> {
  const path = `users/${uid}/preferences/settings`;
  try {
    const ref = doc(db, 'users', uid, 'preferences', 'settings');
    const existing = await getDoc(ref);
    const payload = {
      ownerId: uid,
      preferredName: clampStr(prefs.preferredName, 80) || 'Beautiful',
      wakeUpTime: /^\d{2}:\d{2}$/.test(prefs.wakeUpTime) ? prefs.wakeUpTime : '05:00',
      bedtimeTarget: /^\d{2}:\d{2}$/.test(prefs.bedtimeTarget) ? prefs.bedtimeTarget : '22:00',
      sleepHoursTarget: Math.min(12, Math.max(4, Number(prefs.sleepHoursTarget) || 7.5)),
      alarmSound: prefs.alarmSound || 'champagne_chime',
      morningIntention: clampStr(prefs.morningIntention, 240),
      darkMode: Boolean(prefs.darkMode),
      quietHoursStart: prefs.quietHoursStart && /^\d{2}:\d{2}$/.test(prefs.quietHoursStart) ? prefs.quietHoursStart : '22:30',
      quietHoursEnd: prefs.quietHoursEnd && /^\d{2}:\d{2}$/.test(prefs.quietHoursEnd) ? prefs.quietHoursEnd : '05:00',
      notificationsEnabled: Boolean(prefs.notificationsEnabled),
      dashboardWidgets: (prefs.dashboardWidgets || DEFAULT_DASHBOARD_WIDGETS).slice(0, 12).map((w) => clampStr(w, 40)),
      morningChecklist: (prefs.morningChecklist || DEFAULT_MORNING_CHECKLIST).slice(0, 20).map((c) => clampStr(c, 120)),
      updatedAt: serverTimestamp(),
    };
    if (!existing.exists()) {
      await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
    } else {
      await updateDoc(ref, payload);
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

async function listSubcollection<T>(uid: string, sub: string, maxRows = 60): Promise<T[]> {
  const path = `users/${uid}/${sub}`;
  try {
    const q = query(collection(db, 'users', uid, sub), where('ownerId', '==', uid), limit(maxRows));
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Record<string, unknown>) }) as T);
  } catch (err) {
    handleFirestoreError(err, OperationType.LIST, path);
  }
}

export const listGoals = (uid: string) => listSubcollection<Goal>(uid, 'goals', 50);
export const listVisionItems = (uid: string) => listSubcollection<VisionItem>(uid, 'visionItems', 40);
export const listHabits = (uid: string) => listSubcollection<Habit>(uid, 'habits', 40);
export const listTasks = (uid: string) => listSubcollection<DailyTask>(uid, 'tasks', 80);
export const listPeriodLogs = (uid: string) => listSubcollection<PeriodLog>(uid, 'periodLogs', 90);
export const listWellnessLogs = (uid: string) => listSubcollection<WellnessLog>(uid, 'wellnessLogs', 60);
export const listCareerItems = (uid: string) => listSubcollection<CareerItem>(uid, 'careerItems', 60);
export const listFinanceRecords = (uid: string) => listSubcollection<FinanceRecord>(uid, 'financeRecords', 80);
export const listProjects = (uid: string) => listSubcollection<BusinessProject>(uid, 'projects', 40);
export const listReflections = (uid: string) => listSubcollection<ReflectionEntry>(uid, 'reflections', 60);
export const listAiMessages = (uid: string) => listSubcollection<AiMessage>(uid, 'aiMessages', 50);

export async function createGoal(uid: string, g: Omit<Goal, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('goal');
  const path = `users/${uid}/goals/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'goals', id), {
      ownerId: uid,
      title: clampStr(g.title, 160),
      description: clampStr(g.description, 600),
      category: g.category,
      horizon: g.horizon,
      year: Math.min(2100, Math.max(2020, Math.round(g.year || 2026))),
      startingValue: Number(g.startingValue) || 0,
      targetValue: Number(g.targetValue) || 100,
      currentValue: Number(g.currentValue) || 0,
      unit: clampStr(g.unit, 32),
      targetDate: clampStr(g.targetDate, 20),
      priority: g.priority,
      status: g.status,
      milestones: (g.milestones || []).slice(0, 20).map((m) => clampStr(m, 140)),
      milestoneDone: (g.milestoneDone || []).slice(0, 20).map(Boolean),
      visionId: clampStr(g.visionId, 128),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateGoal(uid: string, id: string, patch: Partial<Goal>): Promise<void> {
  const path = `users/${uid}/goals/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.title !== undefined) clean.title = clampStr(patch.title, 160);
    if (patch.description !== undefined) clean.description = clampStr(patch.description, 600);
    if (patch.category !== undefined) clean.category = patch.category;
    if (patch.horizon !== undefined) clean.horizon = patch.horizon;
    if (patch.currentValue !== undefined) clean.currentValue = Number(patch.currentValue) || 0;
    if (patch.targetValue !== undefined) clean.targetValue = Number(patch.targetValue) || 0;
    if (patch.status !== undefined) clean.status = patch.status;
    if (patch.priority !== undefined) clean.priority = patch.priority;
    if (patch.milestones !== undefined) clean.milestones = patch.milestones.slice(0, 20).map((m) => clampStr(m, 140));
    if (patch.milestoneDone !== undefined) clean.milestoneDone = patch.milestoneDone.slice(0, 20).map(Boolean);
    await updateDoc(doc(db, 'users', uid, 'goals', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function deleteDocByPath(uid: string, sub: string, id: string): Promise<void> {
  const path = `users/${uid}/${sub}/${id}`;
  try {
    await deleteDoc(doc(db, 'users', uid, sub, id));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export async function createVisionItem(uid: string, v: Omit<VisionItem, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('vision');
  const path = `users/${uid}/visionItems/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'visionItems', id), {
      ownerId: uid,
      title: clampStr(v.title, 140),
      description: clampStr(v.description, 500),
      category: v.category,
      affirmation: clampStr(v.affirmation, 240),
      targetDate: clampStr(v.targetDate, 20),
      imageUrl: clampStr(v.imageUrl, 1200),
      linkedGoalId: clampStr(v.linkedGoalId, 128),
      progress: Math.min(100, Math.max(0, Number(v.progress) || 0)),
      status: v.status,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateVisionItem(uid: string, id: string, patch: Partial<VisionItem>): Promise<void> {
  const path = `users/${uid}/visionItems/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.title !== undefined) clean.title = clampStr(patch.title, 140);
    if (patch.description !== undefined) clean.description = clampStr(patch.description, 500);
    if (patch.affirmation !== undefined) clean.affirmation = clampStr(patch.affirmation, 240);
    if (patch.progress !== undefined) clean.progress = Math.min(100, Math.max(0, Number(patch.progress) || 0));
    if (patch.status !== undefined) clean.status = patch.status;
    if (patch.linkedGoalId !== undefined) clean.linkedGoalId = clampStr(patch.linkedGoalId, 128);
    await updateDoc(doc(db, 'users', uid, 'visionItems', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function createHabit(uid: string, h: Omit<Habit, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('habit');
  const path = `users/${uid}/habits/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'habits', id), {
      ownerId: uid,
      title: clampStr(h.title, 120),
      category: clampStr(h.category, 40) || 'Wellness',
      frequency: h.frequency,
      targetDaysPerWeek: Math.min(7, Math.max(1, Math.round(h.targetDaysPerWeek || 7))),
      reminderTime: clampStr(h.reminderTime, 10),
      targetDurationMinutes: Math.min(360, Math.max(1, Math.round(h.targetDurationMinutes || 15))),
      startDate: clampStr(h.startDate || todayDateStr(), 20),
      restDays: (h.restDays || []).slice(0, 7),
      completedDates: (h.completedDates || []).slice(-400),
      currentStreak: Math.max(0, Math.round(h.currentStreak || 0)),
      longestStreak: Math.max(0, Math.round(h.longestStreak || 0)),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateHabit(uid: string, id: string, patch: Partial<Habit>): Promise<void> {
  const path = `users/${uid}/habits/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.completedDates !== undefined) clean.completedDates = patch.completedDates.slice(-400);
    if (patch.currentStreak !== undefined) clean.currentStreak = Math.max(0, Math.round(patch.currentStreak));
    if (patch.longestStreak !== undefined) clean.longestStreak = Math.max(0, Math.round(patch.longestStreak));
    if (patch.restDays !== undefined) clean.restDays = patch.restDays.slice(0, 7);
    if (patch.title !== undefined) clean.title = clampStr(patch.title, 120);
    await updateDoc(doc(db, 'users', uid, 'habits', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function createTask(uid: string, t: Omit<DailyTask, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('task');
  const path = `users/${uid}/tasks/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'tasks', id), {
      ownerId: uid,
      title: clampStr(t.title, 180),
      date: /^\d{4}-\d{2}-\d{2}$/.test(t.date) ? t.date : todayDateStr(),
      startTime: /^\d{2}:\d{2}$/.test(t.startTime) ? t.startTime : '09:00',
      durationMinutes: Math.min(720, Math.max(5, Math.round(t.durationMinutes || 30))),
      actualMinutes: Math.min(720, Math.max(0, Math.round(t.actualMinutes || 0))),
      category: clampStr(t.category, 40) || 'Personal Development',
      priority: t.priority || 'normal',
      status: t.status || 'pending',
      verificationType: t.verificationType || 'none',
      proofNote: clampStr(t.proofNote, 800),
      aiEvaluation: clampStr(t.aiEvaluation, 800),
      missedReason: clampStr(t.missedReason, 300),
      calendarEventId: clampStr(t.calendarEventId, 200),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateTask(uid: string, id: string, patch: Partial<DailyTask>): Promise<void> {
  const path = `users/${uid}/tasks/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.status !== undefined) clean.status = patch.status;
    if (patch.verificationType !== undefined) clean.verificationType = patch.verificationType;
    if (patch.actualMinutes !== undefined) clean.actualMinutes = Math.min(720, Math.max(0, Math.round(patch.actualMinutes)));
    if (patch.proofNote !== undefined) clean.proofNote = clampStr(patch.proofNote, 800);
    if (patch.aiEvaluation !== undefined) clean.aiEvaluation = clampStr(patch.aiEvaluation, 800);
    if (patch.missedReason !== undefined) clean.missedReason = clampStr(patch.missedReason, 300);
    if (patch.title !== undefined) clean.title = clampStr(patch.title, 180);
    if (patch.date !== undefined) clean.date = patch.date;
    if (patch.startTime !== undefined) clean.startTime = patch.startTime;
    if (patch.durationMinutes !== undefined) clean.durationMinutes = Math.min(720, Math.max(5, Math.round(patch.durationMinutes)));
    if (patch.category !== undefined) clean.category = clampStr(patch.category, 40);
    if (patch.priority !== undefined) clean.priority = patch.priority;
    if (patch.calendarEventId !== undefined) clean.calendarEventId = clampStr(patch.calendarEventId, 200);
    await updateDoc(doc(db, 'users', uid, 'tasks', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function upsertPeriodLog(uid: string, log: Omit<PeriodLog, 'id' | 'ownerId'>): Promise<void> {
  const id = `period_${log.date}`;
  const path = `users/${uid}/periodLogs/${id}`;
  try {
    const ref = doc(db, 'users', uid, 'periodLogs', id);
    const snap = await getDoc(ref);
    const payload = {
      ownerId: uid,
      date: log.date,
      isPeriodDay: Boolean(log.isPeriodDay),
      bleedingIntensity: log.bleedingIntensity,
      energyLevel: Math.min(10, Math.max(1, Math.round(log.energyLevel || 5))),
      sleepQuality: Math.min(10, Math.max(1, Math.round(log.sleepQuality || 7))),
      mood: clampStr(log.mood, 60),
      symptoms: (log.symptoms || []).slice(0, 20).map((s) => clampStr(s, 60)),
      notes: clampStr(log.notes, 600),
      updatedAt: serverTimestamp(),
    };
    if (!snap.exists()) {
      await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
    } else {
      await updateDoc(ref, payload);
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function upsertWellnessLog(uid: string, w: Omit<WellnessLog, 'id' | 'ownerId'>): Promise<void> {
  const id = `well_${w.date}`;
  const path = `users/${uid}/wellnessLogs/${id}`;
  try {
    const ref = doc(db, 'users', uid, 'wellnessLogs', id);
    const snap = await getDoc(ref);
    const payload = {
      ownerId: uid,
      date: w.date,
      weightKg: Math.min(350, Math.max(20, Number(w.weightKg) || 58)),
      targetWeightKg: Math.min(350, Math.max(20, Number(w.targetWeightKg) || 55)),
      workoutType: clampStr(w.workoutType, 80),
      workoutMinutes: Math.min(600, Math.max(0, Math.round(w.workoutMinutes || 0))),
      steps: Math.min(100000, Math.max(0, Math.round(w.steps || 0))),
      waterLiters: Math.min(12, Math.max(0, Number(w.waterLiters) || 0)),
      sleepHours: Math.min(24, Math.max(0, Number(w.sleepHours) || 7.5)),
      energyLevel: Math.min(10, Math.max(1, Math.round(w.energyLevel || 7))),
      notes: clampStr(w.notes, 400),
      updatedAt: serverTimestamp(),
    };
    if (!snap.exists()) {
      await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
    } else {
      await updateDoc(ref, payload);
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function createCareerItem(uid: string, item: Omit<CareerItem, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('career');
  const path = `users/${uid}/careerItems/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'careerItems', id), {
      ownerId: uid,
      kind: item.kind,
      title: clampStr(item.title, 140),
      company: clampStr(item.company, 120),
      status: clampStr(item.status, 40) || 'Learning',
      progress: Math.min(100, Math.max(0, Math.round(item.progress || 0))),
      targetDate: clampStr(item.targetDate, 20),
      jobLink: clampStr(item.jobLink, 400),
      notes: clampStr(item.notes, 600),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateCareerItem(uid: string, id: string, patch: Partial<CareerItem>): Promise<void> {
  const path = `users/${uid}/careerItems/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.status !== undefined) clean.status = clampStr(patch.status, 40);
    if (patch.progress !== undefined) clean.progress = Math.min(100, Math.max(0, Math.round(patch.progress)));
    if (patch.notes !== undefined) clean.notes = clampStr(patch.notes, 600);
    await updateDoc(doc(db, 'users', uid, 'careerItems', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function createFinanceRecord(uid: string, rec: Omit<FinanceRecord, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('fin');
  const path = `users/${uid}/financeRecords/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'financeRecords', id), {
      ownerId: uid,
      kind: rec.kind,
      title: clampStr(rec.title, 140),
      category: clampStr(rec.category, 60) || 'General',
      amount: Math.max(0, Number(rec.amount) || 0),
      targetAmount: Math.max(0, Number(rec.targetAmount) || 0),
      date: /^\d{4}-\d{2}-\d{2}$/.test(rec.date) ? rec.date : todayDateStr(),
      notes: clampStr(rec.notes, 400),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function createProject(uid: string, p: Omit<BusinessProject, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('proj');
  const path = `users/${uid}/projects/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'projects', id), {
      ownerId: uid,
      name: clampStr(p.name, 140),
      objective: clampStr(p.objective, 400),
      status: p.status,
      progress: Math.min(100, Math.max(0, Math.round(p.progress || 0))),
      revenueTarget: Math.max(0, Number(p.revenueTarget) || 0),
      revenueActual: Math.max(0, Number(p.revenueActual) || 0),
      expenses: Math.max(0, Number(p.expenses) || 0),
      deadline: clampStr(p.deadline, 20),
      nextAction: clampStr(p.nextAction, 240),
      notes: clampStr(p.notes, 600),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateProject(uid: string, id: string, patch: Partial<BusinessProject>): Promise<void> {
  const path = `users/${uid}/projects/${id}`;
  try {
    const clean: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.progress !== undefined) clean.progress = Math.min(100, Math.max(0, Math.round(patch.progress)));
    if (patch.revenueActual !== undefined) clean.revenueActual = Math.max(0, Number(patch.revenueActual));
    if (patch.status !== undefined) clean.status = patch.status;
    if (patch.nextAction !== undefined) clean.nextAction = clampStr(patch.nextAction, 240);
    await updateDoc(doc(db, 'users', uid, 'projects', id), clean);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function upsertReflection(uid: string, r: Omit<ReflectionEntry, 'id' | 'ownerId'>): Promise<void> {
  const id = `ref_${r.date}`;
  const path = `users/${uid}/reflections/${id}`;
  try {
    const ref = doc(db, 'users', uid, 'reflections', id);
    const snap = await getDoc(ref);
    const payload = {
      ownerId: uid,
      date: r.date,
      topThreeDone: Boolean(r.topThreeDone),
      routineFollowed: Boolean(r.routineFollowed),
      exercised: Boolean(r.exercised),
      learnedSomething: Boolean(r.learnedSomething),
      financesManaged: Boolean(r.financesManaged),
      mood: clampStr(r.mood, 60) || 'Peaceful',
      happyMoment: clampStr(r.happyMoment, 600),
      tomorrowImprovement: clampStr(r.tomorrowImprovement, 600),
      gratitudeNote: clampStr(r.gratitudeNote, 600),
      productivityScore: Math.min(100, Math.max(0, Math.round(r.productivityScore || 0))),
      updatedAt: serverTimestamp(),
    };
    if (!snap.exists()) {
      await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
    } else {
      await updateDoc(ref, payload);
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function createAiMessage(uid: string, msg: Omit<AiMessage, 'id' | 'ownerId'>): Promise<string> {
  const id = makeDocId('msg');
  const path = `users/${uid}/aiMessages/${id}`;
  try {
    await setDoc(doc(db, 'users', uid, 'aiMessages', id), {
      ownerId: uid,
      role: msg.role,
      content: clampStr(msg.content, 4000),
      proposedActionSummary: clampStr(msg.proposedActionSummary, 400),
      actionStatus: msg.actionStatus,
      createdAt: serverTimestamp(),
    });
    return id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function updateAiMessageStatus(
  uid: string,
  id: string,
  actionStatus: 'approved' | 'declined'
): Promise<void> {
  const path = `users/${uid}/aiMessages/${id}`;
  try {
    await updateDoc(doc(db, 'users', uid, 'aiMessages', id), { actionStatus });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

// Explicitly requested sample starter kit (runs ONLY when the user clicks "Import Sample Starter Pack")
export async function importSampleStarterPack(uid: string): Promise<void> {
  const today = todayDateStr();
  await Promise.all([
    createVisionItem(uid, {
      title: 'Become an AI Engineer (₹1,00,000/mo)',
      description: 'Sample starter vision: Master Python, RAG, and AI agents with calm daily discipline.',
      category: 'dream_career',
      affirmation: 'I build remarkable systems with poise and steady focus.',
      targetDate: '2026-12-31',
      imageUrl: '/src/assets/images/vision_career_engineer_1796506656867.jpg',
      progress: 35,
      status: 'in_motion',
    }),
    createVisionItem(uid, {
      title: 'Sunlit Minimalist Sanctuary',
      description: 'Sample starter vision: Create a serene, warm space that nurtures peace and creativity.',
      category: 'dream_home',
      affirmation: 'My environment reflects my clarity and self-respect.',
      targetDate: '2027-06-01',
      imageUrl: '/src/assets/images/vision_dream_home_1796506656894.jpg',
      progress: 20,
      status: 'dreaming',
    }),
    createGoal(uid, {
      title: 'AI Engineering & LLM Portfolio Mastery (Sample)',
      description: 'Complete Python, FastAPI, RAG, and 3 deployed AI agent projects.',
      category: 'career_learning',
      horizon: 'yearly',
      year: 2026,
      startingValue: 0,
      targetValue: 12,
      currentValue: 4,
      unit: 'modules',
      targetDate: '2026-12-31',
      priority: 'critical',
      status: 'in_progress',
      milestones: ['Python & FastAPI APIs', 'Vector DBs & RAG', 'Autonomous AI Agent', 'Portfolio Launch'],
      milestoneDone: [true, false, false, false],
    }),
    createHabit(uid, {
      title: '5:00 AM Mindful Wake-Up (Sample)',
      category: 'Morning Ritual',
      frequency: 'daily',
      targetDaysPerWeek: 6,
      reminderTime: '05:00',
      targetDurationMinutes: 30,
      startDate: today,
      restDays: [0], // Sunday rest day protected
      completedDates: [],
      currentStreak: 0,
      longestStreak: 0,
    }),
    createHabit(uid, {
      title: '2.5L Hydration & Pilates / Walk (Sample)',
      category: 'Fitness & Wellness',
      frequency: 'daily',
      targetDaysPerWeek: 6,
      reminderTime: '07:00',
      targetDurationMinutes: 40,
      startDate: today,
      restDays: [0],
      completedDates: [],
      currentStreak: 0,
      longestStreak: 0,
    }),
    createTask(uid, {
      title: 'Deep Focus: Python & AI Agent Study Block (Sample)',
      date: today,
      startTime: '06:30',
      durationMinutes: 60,
      actualMinutes: 0,
      category: 'Career & Learning',
      priority: 'critical',
      status: 'pending',
      verificationType: 'none',
    }),
    createTask(uid, {
      title: 'Evening Walk & Romanticise Reset (Sample)',
      date: today,
      startTime: '18:30',
      durationMinutes: 35,
      actualMinutes: 0,
      category: 'Fitness & Wellness',
      priority: 'important',
      status: 'pending',
      verificationType: 'none',
    }),
    createCareerItem(uid, {
      kind: 'skill',
      title: 'Generative AI, LLMs & RAG Architecture (Sample)',
      status: 'In Progress',
      progress: 40,
      targetDate: '2026-12-31',
      notes: 'Focus on structured tool calling and vector retrieval.',
    }),
  ]);
}
