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

function validWatchlistPayload(uid, mediaId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    mediaId,
    tmdbId: 550,
    title: "Solaris Horizon",
    mediaType: "movie",
    posterUrl: "local:img_hero_nebula",
    rating: 8.9,
    releaseYear: 2025,
    genre: "Sci-Fi",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write watchlists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("media_1").set(
      validWatchlistPayload(ALICE_UID, "media_1")
    )
  );
});

test("Authenticated owner can create, list, update, and delete own watchlist item", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("watchlist");

  // Empty list query succeeds
  await assertSucceeds(colRef.get());

  // Create without @DocumentId id key succeeds
  await assertSucceeds(colRef.doc("media_1").set(validWatchlistPayload(ALICE_UID, "media_1")));

  // List populated collection succeeds
  await assertSucceeds(colRef.get());

  // Partial update preserving createdAt/userId/mediaId succeeds
  await assertSucceeds(
    colRef.doc("media_1").update({
      title: "Solaris Horizon: Director's Cut",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(colRef.doc("media_1").delete());
});

test("Rejects ghost keys, @DocumentId id field, invalid rating, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("watchlist");

  await assertFails(
    colRef.doc("media_bad_id").set(validWatchlistPayload(ALICE_UID, "media_bad_id", { id: "media_bad_id" }))
  );
  await assertFails(
    colRef.doc("media_bad_rating").set(validWatchlistPayload(ALICE_UID, "media_bad_rating", { rating: 15.0 }))
  );
  await assertFails(
    colRef.doc("media_future").set(
      validWatchlistPayload(ALICE_UID, "media_future", { createdAt: new Date(Date.now() + 60000) })
    )
  );

  await assertSucceeds(colRef.doc("media_1").set(validWatchlistPayload(ALICE_UID, "media_1")));
  await assertFails(
    colRef.doc("media_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Prevents cross-user watchlist access and spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").set(
      validWatchlistPayload(BOB_UID, "bob_item")
    )
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("watchlist").doc("bob_item").delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("spoof").set(
      validWatchlistPayload(BOB_UID, "spoof")
    )
  );
});
