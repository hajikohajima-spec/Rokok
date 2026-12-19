const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validProfile(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    quitDateMillis: Date.now() - 86400000 * 5,
    dailyGoalCigs: 0,
    baselineCigsPerDay: 20,
    pricePerPack: 10.5,
    cigsPerPack: 20,
    currencyCode: "USD",
    celebratedMilestones: ["m_20m"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDailyLog(uid, dateKey = "2026-12-19", ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    dateKey,
    cigarettesSmoked: 0,
    cravingsResisted: 3,
    goalCigs: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validJournalEntry(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    entryType: "CRAVING",
    title: "After morning coffee",
    notes: "Took 4 deep breaths and drank cold water instead.",
    triggerTag: "Morning Coffee",
    mood: "Proud",
    intensity: 3,
    resisted: true,
    dateKey: "2026-12-19",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPackTracker(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    name: "Marlboro Gold",
    pricePerPack: 11.25,
    cigsPerPack: 20,
    cigsPerDayBefore: 15,
    currencyCode: "USD",
    startDateMillis: Date.now() - 86400000 * 7,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot access any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("journal_entries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pack_trackers").get());
});

test("User profile: owner create, partial update, shadow field and future timestamp denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      dailyGoalCigs: 2,
      celebratedMilestones: ["m_20m", "m_12h"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing top-level users collection
  await assertFails(aliceDb.collection("users").get());
  // Reject immutable createdAt change
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    profileRef.update({
      dailyGoalCigs: 1,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject bob accessing alice profile
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
});

test("Daily logs: create, update, list, delete, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs");

  // Empty list allowed for owner
  await assertSucceeds(col.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());

  // Valid create (no id key)
  await assertSucceeds(col.doc("2026-12-19").set(validDailyLog(ALICE_UID)));
  // Reject @DocumentId 'id' field in body
  await assertFails(col.doc("2026-12-20").set({ ...validDailyLog(ALICE_UID, "2026-12-20"), id: "2026-12-20" }));
  // Reject mismatched dateKey
  await assertFails(col.doc("2026-12-21").set(validDailyLog(ALICE_UID, "2026-12-19")));
  // Partial update
  await assertSucceeds(
    col.doc("2026-12-19").update({
      cigarettesSmoked: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject out-of-range cigarette count
  await assertFails(
    col.doc("2026-12-19").update({
      cigarettesSmoked: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cross-user update denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-19").update({
      cigarettesSmoked: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Journal entries: create, query, update, enum & bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("journal_entries");

  await assertSucceeds(col.orderBy("createdAt", "desc").get());
  await assertSucceeds(col.doc("entry_1").set(validJournalEntry(ALICE_UID)));
  await assertFails(col.doc("entry_bad_enum").set({ ...validJournalEntry(ALICE_UID), entryType: "INVALID" }));
  await assertFails(col.doc("entry_bad_intensity").set({ ...validJournalEntry(ALICE_UID), intensity: 10 }));
  await assertFails(col.doc("entry_extra_id").set({ ...validJournalEntry(ALICE_UID), id: "entry_extra_id" }));
  await assertSucceeds(
    col.doc("entry_1").update({
      notes: "Felt much calmer after a short walk.",
      resisted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journal_entries").doc("entry_1").get());
  await assertSucceeds(col.doc("entry_1").delete());
});

test("Pack trackers: create, update, price bounds, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("pack_trackers");

  await assertSucceeds(col.get());
  await assertSucceeds(col.doc("pack_1").set(validPackTracker(ALICE_UID)));
  await assertFails(col.doc("pack_zero").set({ ...validPackTracker(ALICE_UID), pricePerPack: 0 }));
  await assertFails(col.doc("pack_huge").set({ ...validPackTracker(ALICE_UID), pricePerPack: 1000 }));
  await assertSucceeds(
    col.doc("pack_1").update({
      pricePerPack: 12.0,
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pack_trackers").doc("pack_1").delete());
  await assertSucceeds(col.doc("pack_1").delete());
});
