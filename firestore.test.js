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

test("Unauthenticated user: cannot read or write lessons or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("lessons").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").set({
      userId: ALICE_UID,
      title: "Математика",
      dayOfWeek: 1,
      startMinutes: 510,
      endMinutes: 555,
      colorKey: "SKY",
      notifyEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
});

test("Authenticated owner: valid lesson create with start and end alerts, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").set({
      userId: ALICE_UID,
      title: "Алгебра",
      dayOfWeek: 1,
      startMinutes: 510,
      endMinutes: 555,
      room: "Каб. 204",
      teacher: "Иванова Е.А.",
      note: "Повторить параграф 4",
      colorKey: "SKY",
      notifyEnabled: true,
      notifyMinutesBefore: 0,
      notifyEndEnabled: true,
      notifyMinutesBeforeEnd: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").update({
      title: "Алгебра и начала анализа",
      notifyEnabled: false,
      notifyEndEnabled: true,
      notifyMinutesBeforeEnd: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_1").delete()
  );
});

test("Authenticated owner: rejects invalid lesson payloads, out-of-range end lead time, or immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Rejects @DocumentId 'id' in document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_bad_id").set({
      id: "lesson_bad_id",
      userId: ALICE_UID,
      title: "Физика",
      dayOfWeek: 2,
      startMinutes: 570,
      endMinutes: 615,
      colorKey: "OCEAN",
      notifyEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rejects notifyMinutesBeforeEnd > 120
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_bad_end_lead").set({
      userId: ALICE_UID,
      title: "Физика",
      dayOfWeek: 2,
      startMinutes: 570,
      endMinutes: 615,
      colorKey: "OCEAN",
      notifyEnabled: true,
      notifyEndEnabled: true,
      notifyMinutesBeforeEnd: 180,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_future").set({
      userId: ALICE_UID,
      title: "Физика",
      dayOfWeek: 2,
      startMinutes: 570,
      endMinutes: 615,
      colorKey: "OCEAN",
      notifyEnabled: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_2").set({
      userId: ALICE_UID,
      title: "История",
      dayOfWeek: 3,
      startMinutes: 510,
      endMinutes: 555,
      colorKey: "INDIGO",
      notifyEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessons").doc("lesson_2").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's lessons or preferences", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).collection("lessons").doc("alice_l1").set({
      userId: ALICE_UID,
      title: "Биология",
      dayOfWeek: 4,
      startMinutes: 510,
      endMinutes: 555,
      colorKey: "EMERALD",
      notifyEnabled: true,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
    await db.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      notificationsEnabled: true,
      defaultMinutesBefore: 10,
      endNotificationsEnabled: true,
      defaultMinutesBeforeEnd: 5,
      soundEnabled: true,
      vibrationEnabled: true,
      weekendNotifications: false,
      defaultLessonDuration: 45,
      themeMode: "SYSTEM",
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessons").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessons").doc("alice_l1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lessons").doc("alice_l1").update({
      title: "Взломано",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lessons").doc("alice_l1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
});

test("Authenticated owner: valid preferences with start & end settings succeed; invalid values fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      notificationsEnabled: true,
      defaultMinutesBefore: 0,
      endNotificationsEnabled: true,
      defaultMinutesBeforeEnd: 5,
      soundEnabled: true,
      vibrationEnabled: true,
      weekendNotifications: false,
      defaultLessonDuration: 45,
      themeMode: "DARK",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      defaultMinutesBeforeEnd: 1,
      themeMode: "LIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      defaultMinutesBeforeEnd: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
