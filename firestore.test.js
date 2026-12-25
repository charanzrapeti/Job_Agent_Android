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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("jobs").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("masterDocuments").where("ownerId", "==", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("doc1").set({
      ownerId: ALICE_UID,
      title: "Base CV",
      category: "cv",
      overleafUrl: "https://www.overleaf.com/project/1",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and read user profile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      displayName: "Alice",
      nextSerialNumber: 1,
      sampleSeeded: false,
      agentConnected: false,
      agentLabel: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Owner job queries, humanInputs update, approve, mark read, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").set({
      ownerId: ALICE_UID,
      serialNumber: 1,
      title: "Senior Android Engineer",
      company: "Acme Corp",
      location: "Berlin",
      workMode: "Hybrid",
      postedDate: "2026-12-20",
      description: "Build Kotlin Compose apps.",
      aiModifications: "Highlighted Compose migration.",
      humanInputs: "",
      documents: [
        {
          id: "d1",
          category: "cv",
          title: "Android CV",
          overleafUrl: "https://www.overleaf.com/project/cv1",
          description: "Tailored for Acme.",
        },
      ],
      stage: "filtered",
      queueStatus: "pending",
      createdByAgent: true,
      update: {
        status: "update",
        headline: "Application received",
        summary: "Thank you for applying.",
        updatedAt: created,
        read: false,
      },
      createdAt: created,
      updatedAt: created,
    });
  });

  // Filtered query matching Android repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").where("ownerId", "==", ALICE_UID).limit(100).get()
  );
  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("jobs").where("ownerId", "==", ALICE_UID).limit(100).get()
  );
  // Save humanInputs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").update({
      humanInputs: "Emphasize Jetpack Compose performance work.",
      updatedAt: later,
    })
  );
  // Approve job to queue
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").update({
      stage: "queued",
      queueStatus: "pending",
      approvedAt: later,
      updatedAt: later,
    })
  );
  // Mark update read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").update({
      "update.read": true,
      updatedAt: later,
    })
  );
  // Immutable createdAt mutation blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").update({
      createdAt: later,
      updatedAt: later,
    })
  );
  // Future timestamp blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").update({
      humanInputs: "Tampered",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Reject (delete)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("jobs").doc("job_1").delete()
  );
});

test("Master documents CRUD works for owner and rejects invalid category or extra fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_1").set({
      ownerId: ALICE_UID,
      title: "Base Engineering CV",
      category: "cv",
      overleafUrl: "https://www.overleaf.com/project/base-cv",
      description: "Primary resume template",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_1").update({
      title: "Base Mobile CV",
      category: "motivation_letter",
      overleafUrl: "https://www.overleaf.com/project/base-cv-v2",
      description: "Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").where("ownerId", "==", ALICE_UID).limit(100).get()
  );
  // Invalid category blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_2").set({
      ownerId: ALICE_UID,
      title: "Bad Category",
      category: "portfolio",
      overleafUrl: "https://www.overleaf.com/project/bad",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Unexpected @DocumentId `id` field blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_3").set({
      id: "m_3",
      ownerId: ALICE_UID,
      title: "Extra ID",
      category: "others",
      overleafUrl: "https://www.overleaf.com/project/other",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Cross-user delete blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_1").delete()
  );
  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("masterDocuments").doc("m_1").delete()
  );
});
