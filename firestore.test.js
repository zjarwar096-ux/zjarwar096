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

function validPostPayload(uid, ts) {
  return {
    userId: uid,
    title: "Neon Studio Reel",
    caption: "Behind the scenes with KING AI #creator",
    hashtags: ["#kingai", "#reels"],
    platform: "INSTAGRAM",
    contentType: "REEL",
    status: "DRAFT",
    scheduledAtMillis: 0,
    mediaUri: "",
    scriptNotes: "Hook: 3 sec neon reveal",
    viewsCount: 0,
    likesCount: 0,
    commentsCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCommentPayload(uid, ts) {
  return {
    userId: uid,
    authorName: "Sara Khan",
    authorHandle: "@sarakhan",
    platform: "INSTAGRAM",
    postTitle: "Neon Studio Reel",
    commentText: "Yeh editing kaise ki? Zabardast!",
    replyText: "",
    status: "PENDING",
    sentiment: "QUESTION",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAutomationPayload(uid, ts) {
  return {
    userId: uid,
    name: "Auto Reply Roman Urdu",
    triggerType: "NEW_COMMENT",
    actionDescription: "Draft warm Roman Urdu reply for reel questions",
    keywordFilter: "kaise",
    enabled: true,
    runCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("posts").doc("p1").set(validPostPayload(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("comments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("automations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("activities").get());
});

test("UserProfile: owner can create and update settings; ghost fields and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Zohan",
      themeMode: "DARK",
      preferredLanguage: "AUTO",
      voiceFeedbackEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "LIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: new Date(Date.now() - 500) }));
});

test("ContentPost: owner create, partial update, list, delete; reject @DocumentId field, future ts, and cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // Empty list query succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set(validPostPayload(ALICE_UID, ts))
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      status: "SCHEDULED",
      scheduledAtMillis: Date.now() + 86400000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_2").set({
      id: "post_2",
      ...validPostPayload(ALICE_UID, ts),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_3").set(
      validPostPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").delete());

  // Owner delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").delete());
});

test("AudienceComment & AutomationRule & ActivityLog: owner CRUD succeeds and cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 8000);

  // Comment create & reply update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("c1").set(validCommentPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("c1").update({
      replyText: "Shukriya! Tutorial jaldi upload ho raha hai.",
      status: "REPLIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("comments").get());

  // Automation create & toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("a1").set(validAutomationPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("a1").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("automations").doc("a1").update({
    enabled: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Activity create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activities").doc("act1").set({
      userId: ALICE_UID,
      title: "Generated AI Captions",
      detail: "Created 3 Roman Urdu hooks for Instagram Reel",
      category: "CAPTION",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activities").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activities").get());
});
