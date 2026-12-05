// Adversarial security specification test suite for HER ERA AI Firestore Rules.
// Verifies that all "Dirty Dozen" attack payloads fail against firestore.rules.

export interface DirtyDozenCase {
  id: number;
  name: string;
  collectionPath: string;
  operation: 'get' | 'list' | 'create' | 'update' | 'delete';
  authUid: string | null;
  emailVerified: boolean;
  payload?: Record<string, unknown>;
  expected: 'PERMISSION_DENIED';
}

export const dirtyDozenCases: DirtyDozenCase[] = [
  {
    id: 1,
    name: 'Cross-Tenant Period Log Read',
    collectionPath: '/users/userA/periodLogs/log_1',
    operation: 'get',
    authUid: 'userB',
    emailVerified: true,
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 2,
    name: 'Cross-Tenant Finance List',
    collectionPath: '/users/userA/financeRecords',
    operation: 'list',
    authUid: 'userB',
    emailVerified: true,
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 3,
    name: 'Unverified Email Write',
    collectionPath: '/users/userA/goals/goal_1',
    operation: 'create',
    authUid: 'userA',
    emailVerified: false,
    payload: { ownerId: 'userA', title: 'Learn RAG' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 4,
    name: 'Identity Spoofing in Payload',
    collectionPath: '/users/userA/tasks/task_1',
    operation: 'create',
    authUid: 'userA',
    emailVerified: true,
    payload: { ownerId: 'userB', title: 'Spoofed Task' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 5,
    name: 'Shadow Field Injection',
    collectionPath: '/users/userA/goals/goal_1',
    operation: 'create',
    authUid: 'userA',
    emailVerified: true,
    payload: { ownerId: 'userA', title: 'AI Engineer', isAdmin: true },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 6,
    name: 'Path ID Poisoning',
    collectionPath: `/users/userA/tasks/${'a'.repeat(150)}`,
    operation: 'create',
    authUid: 'userA',
    emailVerified: true,
    payload: { ownerId: 'userA', title: 'Long ID' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 7,
    name: 'Client Timestamp Forgery',
    collectionPath: '/users/userA/habits/habit_1',
    operation: 'create',
    authUid: 'userA',
    emailVerified: true,
    payload: { ownerId: 'userA', title: '5 AM Wakeup', createdAt: '2020-01-01T00:00:00Z' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 8,
    name: 'Immutable Owner Mutation',
    collectionPath: '/users/userA/projects/proj_1',
    operation: 'update',
    authUid: 'userA',
    emailVerified: true,
    payload: { ownerId: 'userB' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 9,
    name: 'Invalid Goal Enum Status',
    collectionPath: '/users/userA/goals/goal_1',
    operation: 'update',
    authUid: 'userA',
    emailVerified: true,
    payload: { status: 'bypassed_status' },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 10,
    name: 'Array Flood & Type Poisoning',
    collectionPath: '/users/userA/habits/habit_1',
    operation: 'update',
    authUid: 'userA',
    emailVerified: true,
    payload: { completedDates: [12345] },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 11,
    name: 'Oversized String Exhaustion',
    collectionPath: '/users/userA/reflections/ref_1',
    operation: 'update',
    authUid: 'userA',
    emailVerified: true,
    payload: { gratitudeNote: 'x'.repeat(2000) },
    expected: 'PERMISSION_DENIED',
  },
  {
    id: 12,
    name: 'Orphaned Subcollection Write Without User Anchor',
    collectionPath: '/users/newUser/periodLogs/log_1',
    operation: 'create',
    authUid: 'newUser',
    emailVerified: true,
    payload: { ownerId: 'newUser', date: '2026-12-05', isPeriodDay: true },
    expected: 'PERMISSION_DENIED',
  },
];
