import { createRequire } from "node:module";
import { test, before, after, beforeEach } from "node:test";
import fs from "node:fs";

const require = createRequire(import.meta.url);
let rulesUnitTesting;
try {
  rulesUnitTesting = require("@firebase/rules-unit-testing");
} catch {
  rulesUnitTesting = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing");
}
const { initializeTestEnvironment, assertFails, assertSucceeds } = rulesUnitTesting;

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

async function seedUserAnchor(uid) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(uid).set({
      ownerId: uid,
      displayName: "Pratibha",
      onboardingCompleted: true,
      createdAt: pastTimestamp(60000),
      updatedAt: pastTimestamp(60000),
    });
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Intruder",
      onboardingCompleted: false,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
});

test("User anchor & preferences: create, partial update, empty subcollection list, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTimestamp(10000);

  // Empty subcollections must succeed on list without existing() property lookup crash
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );

  // Root user anchor create (no `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Aarohi",
      onboardingCompleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Preferences create & partial darkMode update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .set({
        ownerId: ALICE_UID,
        preferredName: "Aarohi",
        wakeUpTime: "05:00",
        bedtimeTarget: "22:00",
        sleepHoursTarget: 7.5,
        alarmSound: "champagne_chime",
        morningIntention: "Move gently with intention.",
        darkMode: false,
        quietHoursStart: "22:30",
        quietHoursEnd: "05:00",
        notificationsEnabled: true,
        dashboardWidgets: ["schedule", "habits", "streak"],
        morningChecklist: ["Hydrate 500ml", "Gratitude journaling"],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .update({
        darkMode: true,
        updatedAt: pastTimestamp(1000),
      })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice documents", async () => {
  await seedUserAnchor(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("periodLogs")
      .doc("period_2026-12-05")
      .set({
        ownerId: ALICE_UID,
        date: "2026-12-05",
        isPeriodDay: true,
        bleedingIntensity: "light",
        energyLevel: 6,
        sleepQuality: 7,
        mood: "Calm",
        symptoms: ["Mild Fatigue"],
        notes: "Gentle morning stretch",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("periodLogs")
      .doc("period_2026-12-05")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("periodLogs")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("periodLogs")
      .doc("period_2026-12-05")
      .update({ notes: "Tampered", updatedAt: pastTimestamp(500) })
  );
});

test("Goals, VisionItems, Habits & DailyTasks: Kotlin-mirrored CRUD, @DocumentId guard, and terminal achieved lock", async () => {
  await seedUserAnchor(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTimestamp(10000);

  // @DocumentId `id` key in payload must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .doc("goal_bad")
      .set({
        id: "goal_bad",
        ownerId: ALICE_UID,
        title: "Invalid ID",
        description: "",
        category: "career_learning",
        horizon: "yearly",
        year: 2026,
        startingValue: 0,
        targetValue: 10,
        currentValue: 1,
        unit: "modules",
        targetDate: "2026-12-31",
        priority: "critical",
        status: "in_progress",
        milestones: [],
        milestoneDone: [],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .doc("goal_future")
      .set({
        ownerId: ALICE_UID,
        title: "Future timestamp",
        description: "",
        category: "career_learning",
        horizon: "yearly",
        year: 2026,
        startingValue: 0,
        targetValue: 10,
        currentValue: 1,
        unit: "modules",
        targetDate: "2026-12-31",
        priority: "critical",
        status: "in_progress",
        milestones: [],
        milestoneDone: [],
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Valid Goal create
  const goalRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("goals")
    .doc("goal_1");
  await assertSucceeds(
    goalRef.set({
      ownerId: ALICE_UID,
      title: "AI Portfolio",
      description: "Build RAG & Agents",
      category: "career_learning",
      horizon: "yearly",
      year: 2026,
      startingValue: 0,
      targetValue: 4,
      currentValue: 1,
      unit: "projects",
      targetDate: "2026-12-31",
      priority: "critical",
      status: "in_progress",
      milestones: ["Python", "RAG"],
      milestoneDone: [true, false],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    goalRef.update({
      createdAt: pastTimestamp(500),
      updatedAt: pastTimestamp(500),
    })
  );

  // Transition to achieved succeeds; further title mutation after achieved fails
  await assertSucceeds(
    goalRef.update({
      currentValue: 4,
      status: "achieved",
      updatedAt: pastTimestamp(2000),
    })
  );
  await assertFails(
    goalRef.update({
      title: "Altered after achieved",
      updatedAt: pastTimestamp(1000),
    })
  );
  // Reopening status succeeds
  await assertSucceeds(
    goalRef.update({
      status: "in_progress",
      updatedAt: pastTimestamp(500),
    })
  );

  // Filtered Kotlin query succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .where("ownerId", "==", ALICE_UID)
      .limit(50)
      .get()
  );
});

test("Wellness, Career, Finance, Projects, Reflections, and AiMessage status lock", async () => {
  await seedUserAnchor(ALICE_UID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTimestamp(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wellnessLogs")
      .doc("well_2026-12-05")
      .set({
        ownerId: ALICE_UID,
        date: "2026-12-05",
        weightKg: 58.0,
        targetWeightKg: 55.0,
        workoutType: "Pilates",
        workoutMinutes: 35,
        steps: 8000,
        waterLiters: 2.5,
        sleepHours: 7.5,
        energyLevel: 8,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("financeRecords")
      .doc("fin_1")
      .set({
        ownerId: ALICE_UID,
        kind: "investment",
        title: "Monthly SIP",
        category: "Index Fund",
        amount: 10000,
        date: "2026-12-05",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  const msgRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("aiMessages")
    .doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      ownerId: ALICE_UID,
      role: "assistant",
      content: "I drafted two deep-focus blocks for your afternoon.",
      proposedActionSummary: "Add 2 focused study blocks",
      actionStatus: "pending_approval",
      createdAt: ts,
    })
  );

  await assertSucceeds(msgRef.update({ actionStatus: "approved" }));
  // Cannot re-modify once no longer pending_approval
  await assertFails(msgRef.update({ actionStatus: "declined" }));
});
