const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user: denied read/write across users, devices, and rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rules").get());
});

test("UserProfile: owner create (FREE), valid partial update, and escalation/tamper guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching Kotlin payload (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update preserving userId, planTier, and createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ARABIC",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self-upgrade plan escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "LIFETIME",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject creating another user's profile with PRO tier
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      planTier: "PRO_ANNUAL",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or mutate Alice profile, devices, or rules", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("devices").doc("dev_android_1").set({
      deviceName: "Pixel 9",
      platform: "ANDROID",
      appVersion: "1.0",
      lastSeenAt: created,
      createdAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("rules").doc("rule_1").set({
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf, docx",
      targetFolder: "Documents",
      priorityOrder: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rules").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_1").update({
      targetFolder: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_android_1").delete()
  );
});

test("Devices & CloudRules: owner CRUD, list queries, and validation bounds pass/fail cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Device create + update + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("android_primary").set({
      deviceName: "Pixel 9 Pro",
      platform: "ANDROID",
      appVersion: "1.0",
      lastSeenAt: created,
      createdAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("android_primary").update({
      lastSeenAt: new Date(Date.now() - 1000),
      appVersion: "1.1",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );

  // Cloud rule create + list + update + delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_contracts").set({
      ruleType: "FILENAME_KEYWORDS",
      rawValue: "contract, agreement",
      targetFolder: "Legal_and_IDs",
      priorityOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").orderBy("priorityOrder").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_contracts").update({
      priorityOrder: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_bad_ts").set({
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf",
      targetFolder: "PDFs",
      priorityOrder: 2,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject including explicit @DocumentId "id" key in rules payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_bad_id").set({
      id: "rule_bad_id",
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf",
      targetFolder: "PDFs",
      priorityOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );
});
