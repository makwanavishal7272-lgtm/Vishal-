const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vishal_01";
const BOB_UID = "bob_vishal_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

const past = (ms = 2000) => new Date(Date.now() - ms);

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("personal_items").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("saved_drafts").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("calendar_entries").get());
});

test("User preferences: create, partial update, immutable checks & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = past(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Vishal",
      language: "GUJARATI",
      autoSpeak: false,
      speechRate: 1.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "HINDI",
      autoSpeak: true,
      speechRate: 1.25,
      updatedAt: past(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: past(500),
      updatedAt: past(500),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: past(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "ENGLISH",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      language: "ENGLISH",
      updatedAt: past(500),
    })
  );
});

test("Conversations & messages: Kotlin-mirrored CRUD, parent existence, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = past(5000);

  // Orphaned message without parent conversation must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("missing_conv")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        conversationId: "missing_conv",
        role: "USER",
        content: "નમસ્તે",
        language: "GUJARATI",
        createdAt: created,
      })
  );

  // Create conversation (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .set({
        userId: ALICE_UID,
        title: "ગુજરાતી આઈડિયા",
        agentType: "GENERAL",
        language: "GUJARATI",
        lastMessagePreview: "નમસ્તે",
        messageCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject @DocumentId `id` field inside create payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_bad")
      .set({
        id: "conv_bad",
        userId: ALICE_UID,
        title: "Bad",
        agentType: "GENERAL",
        language: "GUJARATI",
        lastMessagePreview: "",
        messageCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create message under existing conversation
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        conversationId: "conv_1",
        role: "USER",
        content: "મને સવારે મોટિવેશન આપો",
        language: "GUJARATI",
        createdAt: past(3000),
      })
  );

  // Update conversation metadata
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .update({
        lastMessagePreview: "સફળતાની શરૂઆત...",
        messageCount: 2,
        updatedAt: past(1000),
      })
  );

  // Messages are immutable on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .update({ content: "tampered" })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .get()
  );
});

test("Personal items, saved drafts, and content calendar CRUD & bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = past(5000);

  // Legacy personal item without category still creates & updates cleanly (preserves existing user data)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_items")
      .doc("item_legacy")
      .set({
        userId: ALICE_UID,
        itemType: "NOTE",
        title: "Legacy Note",
        content: "Existing user note without category",
        completed: false,
        priority: "MEDIUM",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_items")
      .doc("item_legacy")
      .update({
        completed: true,
        updatedAt: past(1000),
      })
  );

  // Categorized personal item create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_items")
      .doc("item_1")
      .set({
        userId: ALICE_UID,
        itemType: "TASK",
        category: "CONTENT_CREATION",
        title: "Record Instagram Reel",
        content: "Record at 7 AM with ring light",
        completed: false,
        dueDateText: "Tomorrow 7:00 AM",
        priority: "HIGH",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_items")
      .doc("item_1")
      .update({
        category: "WORK",
        completed: true,
        updatedAt: past(1000),
      })
  );

  // Reject invalid category value
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_items")
      .doc("item_bad_cat")
      .set({
        userId: ALICE_UID,
        itemType: "TASK",
        category: "INVALID_CATEGORY",
        title: "Bad Category",
        content: "Should fail rules",
        completed: false,
        priority: "LOW",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Saved draft create & edit
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_drafts")
      .doc("draft_1")
      .set({
        userId: ALICE_UID,
        toolType: "VEO_VIDEO_PROMPT",
        platform: "YOUTUBE",
        language: "GUJARATI",
        title: "Futuristic Gujarat Sunrise",
        promptInput: "Sunrise over Girnar hills cinematic",
        content: "Cinematic aerial drone shot at golden hour...",
        tags: ["veo", "cinematic", "gujarat"],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_drafts")
      .doc("draft_1")
      .update({
        content: "Updated cinematic drone shot with volumetric light...",
        updatedAt: past(1000),
      })
  );

  // Reject mutating immutable toolType on SavedDraft
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_drafts")
      .doc("draft_1")
      .update({
        toolType: "CAPTION",
        updatedAt: past(500),
      })
  );

  // Calendar entry create & status progression
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calendar_entries")
      .doc("cal_1")
      .set({
        userId: ALICE_UID,
        title: "Monday Morning Motivation Reel",
        platform: "INSTAGRAM",
        scheduledDate: "2026-11-30",
        status: "IDEA",
        notes: "Use Gujarati voiceover",
        linkedDraftId: "draft_1",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calendar_entries")
      .doc("cal_1")
      .update({
        status: "SCHEDULED",
        updatedAt: past(1000),
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personal_items").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_drafts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("calendar_entries").get()
  );
});
