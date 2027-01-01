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

test("Unauthenticated user: cannot read user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Authenticated user: Alice can read and write her own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice Sharma",
    targetExam: "OPSC OAS"
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
});

test("Authenticated user: Bob cannot read or modify Alice profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com"
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
});

test("Authenticated user: Alice can write and read her mock results", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mock_results").doc("res_1").set({
    id: "res_1",
    userId: ALICE_UID,
    testId: "opsc_prelims_1",
    testTitle: "OPSC General Studies Mock 1",
    score: 85,
    totalQuestions: 100,
    correctAnswers: 85,
    incorrectAnswers: 15,
    timeTakenSeconds: 3600
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mock_results").doc("res_1").get());
});

test("Authenticated user: Bob cannot read Alice mock results", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("mock_results").doc("res_1").set({
      id: "res_1",
      userId: ALICE_UID,
      testId: "opsc_1",
      score: 90,
      totalQuestions: 100
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mock_results").doc("res_1").get());
});

test("Authenticated user: Can read exam categories catalog", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("exam_categories").doc("opsc").set({
      id: "opsc",
      name: "Odisha Public Service Commission",
      shortCode: "OPSC"
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("exam_categories").doc("opsc").get());
  // Client cannot write to catalog
  await assertFails(aliceDb.collection("exam_categories").doc("opsc").set({
    id: "opsc",
    name: "Modified",
    shortCode: "OPSC"
  }));
});

const HASH_A = "a".repeat(64);
const HASH_B = "b".repeat(64);

test("Mobile accounts: create with valid SHA-256 hash and exact get works, list is blocked", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("mobile_accounts").doc("7077939820");

  await assertSucceeds(ref.set({
    mobile: "7077939820",
    name: "H2S Aspirant",
    district: "Kalahandi",
    role: "student",
    requestedRole: "student",
    isApproved: true,
    isAdmin: false,
    passwordHash: HASH_A,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000)
  }));

  await assertSucceeds(ref.get());
  await assertFails(unauthDb.collection("mobile_accounts").get());
});

test("Mobile accounts: blocks plaintext passwords, reserved developer mobile, and admin escalation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Plaintext password rejected
  await assertFails(unauthDb.collection("mobile_accounts").doc("7077939821").set({
    mobile: "7077939821",
    name: "Bad Hash User",
    district: "Cuttack",
    role: "student",
    requestedRole: "student",
    isApproved: true,
    isAdmin: false,
    passwordHash: "plain1234"
  }));

  // Developer number reserved
  await assertFails(unauthDb.collection("mobile_accounts").doc("8327777148").set({
    mobile: "8327777148",
    name: "Spoof Dev",
    district: "Kalahandi",
    role: "student",
    requestedRole: "student",
    isApproved: true,
    isAdmin: false,
    passwordHash: HASH_A
  }));

  // Admin escalation rejected
  await assertFails(unauthDb.collection("mobile_accounts").doc("7077939822").set({
    mobile: "7077939822",
    name: "Escalator",
    district: "Puri",
    role: "developer",
    requestedRole: "student",
    isApproved: true,
    isAdmin: true,
    passwordHash: HASH_A
  }));
});

test("Mobile accounts: password update requires matching prevPasswordHash and prevents role escalation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("mobile_accounts").doc("7077939820");

  await assertSucceeds(ref.set({
    mobile: "7077939820",
    name: "H2S Aspirant",
    district: "Kalahandi",
    role: "student",
    requestedRole: "student",
    isApproved: true,
    isAdmin: false,
    passwordHash: HASH_A,
    createdAt: new Date(Date.now() - 2000),
    updatedAt: new Date(Date.now() - 2000)
  }));

  // Wrong current password hash fails
  await assertFails(ref.update({
    passwordHash: HASH_B,
    prevPasswordHash: "c".repeat(64),
    updatedAt: new Date(Date.now() - 1000)
  }));

  // Role escalation on update fails
  await assertFails(ref.update({
    role: "developer",
    isAdmin: true,
    passwordHash: HASH_B,
    prevPasswordHash: HASH_A,
    updatedAt: new Date(Date.now() - 1000)
  }));

  // Valid password update succeeds
  await assertSucceeds(ref.update({
    passwordHash: HASH_B,
    prevPasswordHash: HASH_A,
    updatedAt: new Date(Date.now() - 1000)
  }));
});

