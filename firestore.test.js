const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSubjectPayload(userId, now = new Date(Date.now() - 2000)) {
  return {
    userId,
    name: "Organic Chemistry",
    courseCode: "CHEM 204",
    colorHex: "#6366F1",
    createdAt: now,
    updatedAt: now,
  };
}

function validLecturePayload(userId, subjectId = "subj_1", now = new Date(Date.now() - 2000)) {
  return {
    userId,
    subjectId,
    subjectName: "Organic Chemistry",
    title: "Stereochemistry & Chirality",
    tags: ["chirality", "enantiomers", "midterm"],
    durationSeconds: 1840,
    whiteboardCount: 2,
    rawTranscript: "Today we discuss my toes is and chiral centers in carbon rings.",
    summary: "Covers stereoisomers, chiral centers, and R/S priority rules.",
    noteSections: [
      {
        heading: "Chiral Centers",
        bullets: ["A carbon bonded to four distinct groups is chiral."],
      },
    ],
    wordCorrections: [
      {
        heard: "my toes is",
        corrected: "mitosis",
        reason: "Corrected phonetic speech-recognition error.",
      },
    ],
    formulas: [
      {
        label: "Max Stereoisomers",
        expression: "N = 2^n",
        explanation: "Where n is the number of stereocenters.",
      },
    ],
    definitions: [
      {
        term: "Enantiomer",
        definition: "Non-superimposable mirror-image stereoisomers.",
      },
    ],
    examHighlights: ["Always assign Cahn-Ingold-Prelog priorities by atomic number."],
    mindMapNodes: [
      {
        nodeId: "root",
        parentId: "",
        label: "Stereochemistry",
        detail: "3D spatial arrangement of atoms.",
        branchIndex: 0,
      },
      {
        nodeId: "b1",
        parentId: "root",
        label: "Chirality",
        detail: "Four distinct substituents on sp3 carbon.",
        branchIndex: 0,
      },
    ],
    flashcardCount: 1,
    masteredCount: 0,
    pinned: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validFlashcardPayload(userId, now = new Date(Date.now() - 2000)) {
  return {
    userId,
    front: "What makes a carbon atom chiral?",
    back: "Being bonded to four different atoms or substituent groups.",
    hint: "Think about sp3 hybridization and symmetry.",
    mastered: false,
    reviewCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validChatMessagePayload(userId, role = "user", now = new Date(Date.now() - 2000)) {
  return {
    userId,
    role,
    text: "How do I determine R vs S configuration?",
    createdAt: now,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("lectures").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subjects")
      .doc("subj_1")
      .set(validSubjectPayload(ALICE_UID))
  );
});

test("Owner can create, list, partially update, and delete subjects; invalid fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const subjectsCol = aliceDb.collection("users").doc(ALICE_UID).collection("subjects");

  // List empty collection succeeds
  await assertSucceeds(subjectsCol.get());

  // Valid create succeeds
  await assertSucceeds(subjectsCol.doc("subj_1").set(validSubjectPayload(ALICE_UID)));

  // Valid partial update succeeds
  await assertSucceeds(
    subjectsCol.doc("subj_1").update({
      name: "Organic Chemistry II",
      colorHex: "#22D3EE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    subjectsCol.doc("subj_1").update({
      name: "Hacked",
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    subjectsCol.doc("subj_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' key on create
  await assertFails(
    subjectsCol.doc("subj_bad").set({
      id: "subj_bad",
      ...validSubjectPayload(ALICE_UID),
    })
  );

  // Reject invalid hex color
  await assertFails(
    subjectsCol.doc("subj_bad_hex").set({
      ...validSubjectPayload(ALICE_UID),
      colorHex: "indigo",
    })
  );

  // Reject future timestamp
  await assertFails(
    subjectsCol.doc("subj_future").set(validSubjectPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Valid delete succeeds
  await assertSucceeds(subjectsCol.doc("subj_1").delete());
});

test("Owner can create lecture + flashcards atomically in batch, update mastery, and chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const lectureRef = userDoc.collection("lectures").doc("lec_1");
  const cardRef = lectureRef.collection("flashcards").doc("card_1");
  const chatRef = lectureRef.collection("chatMessages").doc("msg_1");

  // Atomic batch write creating lecture + flashcard together (existsAfter Parent Gate)
  const batch = aliceDb.batch();
  batch.set(lectureRef, validLecturePayload(ALICE_UID));
  batch.set(cardRef, validFlashcardPayload(ALICE_UID));
  await assertSucceeds(batch.commit());

  // Orphan flashcard under non-existent lecture must fail
  await assertFails(
    userDoc
      .collection("lectures")
      .doc("non_existent_lec")
      .collection("flashcards")
      .doc("orphan_card")
      .set(validFlashcardPayload(ALICE_UID))
  );

  // List lectures, flashcards, and chatMessages succeed for owner
  await assertSucceeds(userDoc.collection("lectures").get());
  await assertSucceeds(lectureRef.collection("flashcards").get());
  await assertSucceeds(lectureRef.collection("chatMessages").get());

  // Action 1: Metadata update on lecture succeeds
  await assertSucceeds(
    lectureRef.update({
      title: "Chirality Deep Dive",
      pinned: true,
      tags: ["chirality", "exam"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action 3: Flashcard counters update on lecture succeeds
  await assertSucceeds(
    lectureRef.update({
      flashcardCount: 1,
      masteredCount: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Flashcard mastery update succeeds
  await assertSucceeds(
    cardRef.update({
      mastered: true,
      reviewCount: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Chat message create succeeds for user and model roles
  await assertSucceeds(chatRef.set(validChatMessagePayload(ALICE_UID, "user")));
  await assertSucceeds(
    lectureRef
      .collection("chatMessages")
      .doc("msg_2")
      .set(validChatMessagePayload(ALICE_UID, "model"))
  );

  // Invalid role rejected
  await assertFails(
    lectureRef
      .collection("chatMessages")
      .doc("msg_bad")
      .set(validChatMessagePayload(ALICE_UID, "system"))
  );

  // Chat message update rejected (append-only)
  await assertFails(chatRef.update({ text: "Tampered history" }));

  // Chat message delete succeeds (clear chat)
  await assertSucceeds(chatRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    const aliceDoc = adminDb.collection("users").doc(ALICE_UID);
    await aliceDoc.collection("subjects").doc("subj_1").set(validSubjectPayload(ALICE_UID));
    await aliceDoc.collection("lectures").doc("lec_1").set(validLecturePayload(ALICE_UID));
    await aliceDoc
      .collection("lectures")
      .doc("lec_1")
      .collection("flashcards")
      .doc("card_1")
      .set(validFlashcardPayload(ALICE_UID));
    await aliceDoc
      .collection("lectures")
      .doc("lec_1")
      .collection("chatMessages")
      .doc("msg_1")
      .set(validChatMessagePayload(ALICE_UID, "user"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceFromBob = bobDb.collection("users").doc(ALICE_UID);

  await assertFails(aliceFromBob.collection("subjects").get());
  await assertFails(aliceFromBob.collection("subjects").doc("subj_1").get());
  await assertFails(
    aliceFromBob.collection("subjects").doc("subj_1").update({ name: "Hijacked" })
  );
  await assertFails(aliceFromBob.collection("lectures").get());
  await assertFails(aliceFromBob.collection("lectures").doc("lec_1").get());
  await assertFails(
    aliceFromBob.collection("lectures").doc("lec_1").collection("flashcards").get()
  );
  await assertFails(
    aliceFromBob.collection("lectures").doc("lec_1").collection("chatMessages").get()
  );
  await assertFails(
    aliceFromBob.collection("lectures").doc("lec_1").delete()
  );
  // Bob cannot spoof Alice's userId in his own path either
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("subjects")
      .doc("spoof_1")
      .set(validSubjectPayload(ALICE_UID))
  );
});
