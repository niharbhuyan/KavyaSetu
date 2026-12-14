const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_poet_123";
const BOB_UID = "bob_poet_456";
const ADMIN_UID = "admin_poet_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Mirza Kavya",
    penName: "Parwaaz",
    bio: "Weaving Urdu, Hindi, and Odia couplets.",
    email: "alice@example.com",
    preferredLanguage: "hindi",
    favoriteEmotion: "ishq",
    followers: 120,
    following: 45,
    shayariCount: 4,
    streakDays: 7,
    createdAt: created,
    updatedAt: created,
  };
}

function validShayariPayload(uid, status = "APPROVED", created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    lines: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
    author: "Mirza Ghalib",
    penName: "Ghalib",
    language: "hindi",
    emotion: "ishq",
    category: "love",
    tags: "love,ghazal",
    likesCount: 10,
    translationEnglish: "Thousands of desires, each worth dying for.",
    translationHindi: "",
    translationOdia: "",
    poeticAnalysis: "Classic ghazal couplet.",
    trending: false,
    dailyPick: false,
    moderationStatus: status,
    createdAt: created,
    updatedAt: created,
  };
}

function validEvaluationPayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    shayariId: "sh_hi_1",
    excerpt: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
    language: "hindi",
    publishReady: true,
    meterValid: true,
    category: "love",
    mood: "ishq",
    imageryScore: 94,
    rhythmScore: 96,
    depthScore: 95,
    originalityScore: 92,
    overallScore: 94,
    verdict: "FEATURE",
    rationale: "Exquisite bahr cadence and timeless emotional resonance.",
    createdAt: created,
    updatedAt: created,
  };
}

function validSemanticSearchPayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    query: "monsoon longing and quiet devotion",
    matchCount: 4,
    topMatchId: "sh_hi_nat_1",
    topMatchScore: 93,
    summary: "Matched monsoon imagery and romantic yearning verses.",
    createdAt: created,
    updatedAt: created,
  };
}

function validMehfilRoomPayload(hostUid, live = true, created = new Date(Date.now() - 5000)) {
  return {
    hostUid,
    hostName: "Mirza Kavya",
    title: "Shaam-e-Ghazal Live",
    language: "hindi",
    currentVerse: "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले",
    currentPoet: "Mirza Ghalib",
    wahWahCount: 4,
    irshadCount: 2,
    mukarrarCount: 1,
    speakerQueue: ["Mirza Kavya"],
    live,
    createdAt: created,
    updatedAt: created,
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("shayaris").where("moderationStatus", "==", "APPROVED").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vault_shayaris").get()
  );
});

test("User profile: owner create/update succeeds; cross-user PII read and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserves immutable createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      penName: "Sukhanwar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field injection (shadow update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user PII read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Private subcollections: vault_shayaris, evaluations, semantic_searches enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Vault shayari create & list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vault_shayaris")
      .doc("sh_hi_1")
      .set(validShayariPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_shayaris").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vault_shayaris").get()
  );

  // Reject @DocumentId 'id' inside data body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vault_shayaris")
      .doc("sh_hi_2")
      .set({ ...validShayariPayload(ALICE_UID), id: "sh_hi_2" })
  );

  // AI Rubric Evaluation create & list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("evaluations")
      .doc("eval_1")
      .set(validEvaluationPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("evaluations").get()
  );
  // Out-of-range score rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("evaluations")
      .doc("eval_bad")
      .set({ ...validEvaluationPayload(ALICE_UID), overallScore: 150 })
  );

  // Semantic Search Log create & list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("semantic_searches")
      .doc("search_1")
      .set(validSemanticSearchPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("semantic_searches").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("semantic_searches").get()
  );
});

test("Community shayaris: filtered list query succeeds, unfiltered fails, bounded like works, unverified admin spoof fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "niharbhuyan@gmail.com",
      email_verified: false,
    })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "niharbhuyan@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("shayaris").doc("poem_1").set(validShayariPayload(ALICE_UID, "APPROVED"))
  );
  await assertSucceeds(
    aliceDb.collection("shayaris").doc("poem_pending").set(validShayariPayload(ALICE_UID, "PENDING"))
  );

  // Kotlin-aligned filtered query succeeds
  await assertSucceeds(
    bobDb.collection("shayaris").where("moderationStatus", "==", "APPROVED").get()
  );
  // Unfiltered query on top-level collection fails
  await assertFails(bobDb.collection("shayaris").get());
  // Bob cannot read Alice's pending submission
  await assertFails(bobDb.collection("shayaris").doc("poem_pending").get());

  // Bounded +1 like action succeeds; +50 like spoof fails
  await assertSucceeds(
    bobDb.collection("shayaris").doc("poem_1").update({
      likesCount: 11,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("shayaris").doc("poem_1").update({
      likesCount: 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Email spoofing test: unverified admin cannot moderate
  await assertFails(
    spoofedAdminDb.collection("shayaris").doc("poem_pending").update({
      moderationStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Verified admin can moderate
  await assertSucceeds(
    verifiedAdminDb.collection("shayaris").doc("poem_pending").update({
      moderationStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Live Mehfil rooms: filtered live list succeeds, unfiltered fails, applause +1 and queue append enforced", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(unauthDb.collection("mehfil_rooms").where("live", "==", true).get());
  await assertFails(unauthDb.collection("mehfil_rooms").doc("room_1").set(validMehfilRoomPayload(ALICE_UID)));

  // Host creates live room
  await assertSucceeds(
    aliceDb.collection("mehfil_rooms").doc("room_1").set(validMehfilRoomPayload(ALICE_UID, true))
  );
  // Private/ended room created by Alice
  await assertSucceeds(
    aliceDb.collection("mehfil_rooms").doc("room_ended").set(validMehfilRoomPayload(ALICE_UID, false))
  );

  // Rule-aligned filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("mehfil_rooms").where("live", "==", true).get()
  );
  await assertFails(bobDb.collection("mehfil_rooms").get());
  await assertFails(bobDb.collection("mehfil_rooms").doc("room_ended").get());

  // Bob sends bounded +1 Wah-Wah applause and joins speaker queue
  await assertSucceeds(
    bobDb.collection("mehfil_rooms").doc("room_1").update({
      wahWahCount: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("mehfil_rooms").doc("room_1").update({
      speakerQueue: ["Mirza Kavya", "Bob Sukhanwar"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot spoof +50 applause or hijack host couplet
  await assertFails(
    bobDb.collection("mehfil_rooms").doc("room_1").update({
      wahWahCount: 55,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("mehfil_rooms").doc("room_1").update({
      currentVerse: "Hijacked couplet",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Host Alice advances currentVerse
  await assertSucceeds(
    aliceDb.collection("mehfil_rooms").doc("room_1").update({
      currentVerse: "दिल-ए-नादाँ तुझे हुआ क्या है",
      currentPoet: "Mirza Ghalib",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Daily trending batches: signed-in get succeeds; unauth read, list, and all client writes fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Seed nightly batch using admin security-rules-disabled context (mirrors backend scheduler)
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("daily_trending_batches").doc("latest").set({
      batchDate: "2026-12-12",
      topTrendingId: "s1",
      topTrendingAuthor: "Mirza Ghalib",
      topTrendingLanguage: "hindi",
      topTrendingEmotion: "ishq",
      topTrendingCategory: "love",
      topTrendingLines: "हज़ारों ख़्वाहिशें ऐसी",
      translationEnglish: "A thousand desires",
      translationHindi: "हज़ारों ख़्वाहिशें ऐसी",
      translationOdia: "ହଜାରେ ଇଚ୍ଛା ଏମିତି",
      likesCount: 412,
      batchShayariIds: ["s1", "s_odia_1", "s_eng_1"],
      morningPushSent: false,
      refreshedAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  // Signed-in client can fetch `latest` by document ID
  await assertSucceeds(aliceDb.collection("daily_trending_batches").doc("latest").get());

  // Unauthenticated client cannot read
  await assertFails(unauthDb.collection("daily_trending_batches").doc("latest").get());

  // Unfiltered collection list is denied
  await assertFails(aliceDb.collection("daily_trending_batches").get());

  // Clients cannot tamper with backend-managed nightly trending batches
  await assertFails(
    aliceDb.collection("daily_trending_batches").doc("latest").set({
      batchDate: "2026-12-12",
      topTrendingId: "spoof",
    })
  );
  await assertFails(
    aliceDb.collection("daily_trending_batches").doc("latest").update({
      morningPushSent: true,
    })
  );
  await assertFails(aliceDb.collection("daily_trending_batches").doc("latest").delete());
});

