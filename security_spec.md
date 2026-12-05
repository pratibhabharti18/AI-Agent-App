# HER ERA AI — Firestore Security Specification

## 1. Data Invariants
1. **Strict Owner Isolation**: Every user document and subcollection document under `/users/{userId}` can only be read, listed, created, updated, or deleted by an authenticated user whose `request.auth.uid == userId`, with `request.auth.token.email_verified == true` and matching `ownerId == request.auth.uid`.
2. **Master Gate Integrity**: Subcollection writes (`/preferences`, `/goals`, `/visionItems`, `/habits`, `/tasks`, `/periodLogs`, `/wellnessLogs`, `/careerItems`, `/financeRecords`, `/projects`, `/reflections`, `/aiMessages`) require the parent `/users/{userId}` anchor document to exist.
3. **Private Health & Financial Isolation**: Menstrual cycle logs (`periodLogs`) and personal financial records (`financeRecords`) live in strictly isolated subcollections with owner-only `get`, `list`, `create`, `update`, and `delete` rules—no cross-user reads or unauthenticated queries are ever permitted.
4. **Temporal & Ownership Immutability**: `ownerId` and `createdAt` are set once at creation (`createdAt == request.time`) and cannot be mutated on update; `updatedAt` must equal `request.time`.
5. **Bounded Payloads**: Every string, number, enum, and bounded array (`completedDates <= 400`, `milestones <= 20`, `restDays <= 7`, `symptoms <= 20`, `dashboardWidgets <= 12`, `morningChecklist <= 20`) is strictly checked to prevent resource exhaustion and shadow fields.

## 2. The "Dirty Dozen" Adversarial Payloads (Expected: PERMISSION_DENIED)
1. **Cross-Tenant Read**: User B attempts `get` on `/users/userA/periodLogs/log1`.
2. **Cross-Tenant List**: User B attempts `list` on `/users/userA/financeRecords` without matching `ownerId`.
3. **Unverified Email Write**: User with `email_verified: false` attempts `create` on `/users/userA/goals/g1`.
4. **Identity Spoofing**: User A attempts `create` on `/users/userA/tasks/t1` with `ownerId: "userB"`.
5. **Shadow Field Injection**: User A attempts `create` or `update` on `/users/userA/goals/g1` adding an undeclared `isAdmin: true` field.
6. **Oversized Path ID Poisoning**: User A attempts `create` on `/users/userA/tasks/${'x'.repeat(200)}` or with invalid characters `../admin`.
7. **Timestamp Forgery**: User A attempts `create` on `/users/userA/habits/h1` with backdated `createdAt: Timestamp(2020-01-01)`.
8. **Immutable Owner Mutation**: User A attempts `update` on `/users/userA/projects/p1` changing `ownerId` or `createdAt`.
9. **Terminal Status Bypass**: User A attempts `update` on `/users/userA/goals/g1` after `status == "achieved"` without transitioning explicitly through a reopen action, or injects an invalid enum status `"hacked"`.
10. **Array Flood / Type Poisoning**: User A attempts `create` on `/users/userA/habits/h1` with `completedDates` having 500 elements or non-string first element `[12345]`.
11. **1MB String Exhaustion**: User A attempts `update` on `/users/userA/reflections/r1` setting `gratitudeNote` to 50,000 characters.
12. **Orphaned Subcollection Write**: User A attempts `create` on `/users/userA/periodLogs/p1` before `/users/userA` anchor document exists.
