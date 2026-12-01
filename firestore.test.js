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

function validSubjectPayload(uid, ts) {
  return {
    userId: uid,
    name: "Algorithms & Data Structures",
    code: "CS 301",
    instructor: "Prof. Ada Lovelace",
    semester: "Fall 2026",
    colorKey: "COBALT",
    credits: 4,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMaterialPayload(uid, subjectId, ts) {
  return {
    userId: uid,
    subjectId,
    title: "Dynamic Programming Lecture Slides",
    category: "PDF",
    moduleTag: "Week 5",
    resourceUrl: "content://com.android.providers.downloads/document/42",
    attachmentName: "week5_dp_slides.pdf",
    attachmentMimeType: "application/pdf",
    attachmentSizeLabel: "2.4 MB",
    summary: "Memoization vs tabulation, knapsack variants, DAG shortest paths.",
    studied: false,
    starred: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAssignmentPayload(uid, subjectId, ts) {
  return {
    userId: uid,
    subjectId,
    title: "Graph Traversal Problem Set",
    description: "Implement BFS, DFS, and Dijkstra with complexity proofs.",
    dueAtMillis: Date.now() + 86400000 * 3,
    priority: "HIGH",
    completed: false,
    weightLabel: "15%",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validExamPayload(uid, subjectId, ts) {
  return {
    userId: uid,
    subjectId,
    title: "Algorithms Midterm",
    examType: "MIDTERM",
    examAtMillis: Date.now() + 86400000 * 10,
    durationMinutes: 120,
    location: "Engineering Hall 204",
    syllabusTopics: "Divide & Conquer, Greedy, Dynamic Programming",
    prepared: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set(validSubjectPayload(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("materials").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("assignments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("exams").get());
});

test("Cross-user access is strictly denied across all subcollections", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("subjects").doc("sub_bob").set(validSubjectPayload(BOB_UID, ts));
    await db.collection("users").doc(BOB_UID).collection("materials").doc("mat_bob").set(validMaterialPayload(BOB_UID, "sub_bob", ts));
    await db.collection("users").doc(BOB_UID).collection("assignments").doc("asg_bob").set(validAssignmentPayload(BOB_UID, "sub_bob", ts));
    await db.collection("users").doc(BOB_UID).collection("exams").doc("exm_bob").set(validExamPayload(BOB_UID, "sub_bob", ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("subjects").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("subjects").doc("sub_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("materials").doc("mat_bob").update({ studied: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("assignments").doc("asg_bob").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("exams").doc("exm_bob").get());
});

test("Subject folder CRUD, validation bounds, and @DocumentId exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set(validSubjectPayload(ALICE_UID, created))
  );

  // List query succeeds even when empty or populated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").update({
      name: "Advanced Algorithms",
      code: "CS 301H",
      instructor: "Prof. Ada Lovelace",
      semester: "Fall 2026",
      colorKey: "TERRACOTTA",
      credits: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra `id` field or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_2").set({
      id: "sub_2",
      ...validSubjectPayload(ALICE_UID, created),
    })
  );

  // Reject invalid colorKey enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_3").set({
      ...validSubjectPayload(ALICE_UID, created),
      colorKey: "NEON_PINK",
    })
  );
});

test("Material creation requires existing subject folder, supports Studied & Starred toggles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Orphaned material without parent subject fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_orphan").set(
      validMaterialPayload(ALICE_UID, "missing_sub", created)
    )
  );

  // Create parent subject first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set(validSubjectPayload(ALICE_UID, created))
  );

  // Create material inside subject folder
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_1").set(
      validMaterialPayload(ALICE_UID, "sub_1", created)
    )
  );

  // Toggle 'Studied' checkbox
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_1").update({
      studied: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Toggle 'Starred'
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_1").update({
      starred: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat_1").update({
      studied: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Assignments and Exams enforce schema, parent subject existence, and toggle updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set(validSubjectPayload(ALICE_UID, created))
  );

  // Assignment create & toggle completed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_1").set(
      validAssignmentPayload(ALICE_UID, "sub_1", created)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Exam create & toggle prepared
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exams").doc("exm_1").set(
      validExamPayload(ALICE_UID, "sub_1", created)
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exams").doc("exm_1").update({
      prepared: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid exam duration (> 600)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("exams").doc("exm_bad").set({
      ...validExamPayload(ALICE_UID, "sub_1", created),
      durationMinutes: 999,
    })
  );
});
