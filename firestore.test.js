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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCampaignPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Campaña Energía Solar",
    goal: "FLASH_SALE",
    cadence: "DAILY",
    preferredHour: 9,
    preferredMinute: 30,
    tone: "PERSUASIVO",
    status: "ACTIVE",
    productSlugs: ["inversor-tataliken-4000w"],
    productNames: ["Inversor Tataliken 4000W"],
    postsGeneratedCount: 1,
    postsPublishedCount: 0,
    nextRunAtMillis: Date.now() + 86400000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPostPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    campaignId: "camp_1",
    productId: 1777924118004,
    productName: "Inversor Tataliken 4000W",
    productPrice: 180.0,
    productImageUrl: "https://tiendamax.org/imagenes/img_1777924118004.webp",
    productUrl: "https://tiendamax.org/p/inversor-tataliken-4000w",
    commissionUsd: 10.0,
    hook: "⚡ ¡Energía sin límites para tu hogar!",
    body: "Olvídate de los cortes con el Inversor Tataliken 4000W.",
    cta: "Pídelo hoy en TiendaMax.org",
    hashtags: ["#TiendaMax", "#Energia", "#Oferta"],
    bestTimeHint: "Hoy 7:30 PM",
    tone: "PERSUASIVO",
    status: "READY",
    scheduledAtMillis: Date.now(),
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("campaigns").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("campaigns")
      .doc("camp_1")
      .set(validCampaignPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scheduledPosts")
      .doc("post_1")
      .set(validPostPayload(ALICE_UID))
  );
});

test("Owner: create, list, partial update, and terminal state lock for campaigns", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const campRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("campaigns")
    .doc("camp_1");

  await assertSucceeds(campRef.set(validCampaignPayload(ALICE_UID)));

  // Mirror Kotlin query on user-scoped subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").get()
  );

  // Partial status toggle
  await assertSucceeds(
    campRef.update({
      status: "PAUSED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("campaigns")
      .doc("camp_2")
      .set(validCampaignPayload(ALICE_UID, { id: "camp_2" }))
  );

  // Reject createdAt tampering on update
  await assertFails(
    campRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Transition to terminal COMPLETED state and reject subsequent mutations
  await assertSucceeds(
    campRef.update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    campRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Owner: create, update, publish, and archive scheduledPosts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const postRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scheduledPosts")
    .doc("post_1");

  await assertSucceeds(postRef.set(validPostPayload(ALICE_UID)));

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scheduledPosts")
      .get()
  );

  // Edit copy while READY
  await assertSucceeds(
    postRef.update({
      hook: "🔥 Nuevo gancho optimizado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mark PUBLISHED
  await assertSucceeds(
    postRef.update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Cannot edit copy after PUBLISHED
  await assertFails(
    postRef.update({
      hook: "Edición tardía",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Can transition PUBLISHED -> ARCHIVED, then locked
  await assertSucceeds(
    postRef.update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    postRef.update({
      status: "READY",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("campaigns")
      .doc("camp_alice")
      .set(validCampaignPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("scheduledPosts")
      .doc("post_alice")
      .set(validPostPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("campaigns").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("campaigns")
      .doc("camp_alice")
      .update({ status: "PAUSED", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scheduledPosts")
      .doc("post_alice")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scheduledPosts")
      .doc("post_bob_spoof")
      .set(validPostPayload(BOB_UID))
  );
});
