const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_patient_1";
const BOB_UID = "bob_caregiver_2";
const EVE_UID = "eve_intruder_3";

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

test("Unauthenticated users are denied across all DoseBell collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("medications").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("dose_logs").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("caregiver_links").where("patientUid", "==", ALICE_UID).get());
});

test("User profile: owner create/update succeeds; cross-user read/write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      cloudBackupEnabled: true,
      preferredLanguage: "en",
      accessibilityMode: true,
      highContrast: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Medications: owner CRUD, filtered queries, caregiver edit vs intruder denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("medications").doc("med_1").set({
      userId: ALICE_UID,
      name: "Metformin",
      dosage: "500 mg",
      instructions: "Take with breakfast",
      scheduleTimes: ["08:00", "20:00"],
      daysOfWeek: [1, 2, 3, 4, 5, 6, 7],
      startDateEpochDay: 20400,
      endDateEpochDay: -1,
      imageKey: "pill_blue",
      active: true,
      caregiverUids: [BOB_UID],
      caregiverEditorUids: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("medications").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("medications").where("caregiverUids", "array-contains", BOB_UID).get());
  await assertFails(eveDb.collection("medications").get());
  await assertFails(eveDb.collection("medications").doc("med_1").get());

  // Caregiver editor can update schedule times, cannot hijack caregiverUids
  await assertSucceeds(
    bobDb.collection("medications").doc("med_1").update({
      scheduleTimes: ["09:00", "21:00"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("medications").doc("med_1").update({
      caregiverUids: [BOB_UID, EVE_UID],
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Caregiver links: invite creation, caregiver claim, and terminal revocation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("caregiver_links").doc("DB4829").set({
      patientUid: ALICE_UID,
      patientName: "Alice",
      caregiverUid: "",
      caregiverName: "Bob",
      inviteCode: "DB4829",
      status: "PENDING",
      canViewSchedule: true,
      canReceiveMissedAlerts: true,
      canManageReminders: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Caregiver fetches by exact invite code and claims
  await assertSucceeds(bobDb.collection("caregiver_links").doc("DB4829").get());
  await assertSucceeds(
    bobDb.collection("caregiver_links").doc("DB4829").update({
      caregiverUid: BOB_UID,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Intruder cannot read active link
  await assertFails(eveDb.collection("caregiver_links").doc("DB4829").get());

  // Patient revokes link -> terminal state blocks further edits
  await assertSucceeds(
    aliceDb.collection("caregiver_links").doc("DB4829").update({
      status: "REVOKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("caregiver_links").doc("DB4829").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
