const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rider_01";
const BOB_UID = "bob_rider_02";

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "NeonAce",
    coins: 500,
    diamonds: 15,
    selectedBikeId: "bike_01",
    selectedSkinId: "cyan",
    bestEndlessDistance: 0,
    bestEndlessScore: 0,
    totalFlips: 0,
    totalPerfectLandings: 0,
    totalDistanceMeters: 0,
    totalCrashes: 0,
    totalRuns: 0,
    dailyRewardStreak: 0,
    lastDailyClaimEpochDay: 0,
    soundEnabled: true,
    musicEnabled: true,
    controlLayout: "SPLIT",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any player data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("levels").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bikes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("achievements").get());
});

test("Authenticated owner can create and partially update profile; rejects ghost fields & immutable tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 950,
      diamonds: 22,
      totalFlips: 14,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      id: BOB_UID,
    })
  );

  // Reject invalid controlLayout enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      controlLayout: "INVALID_MODE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice profile and subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("w1_l01").set({
      userId: ALICE_UID,
      levelId: "w1_l01",
      worldIndex: 1,
      levelNumber: 1,
      completed: true,
      stars: 3,
      bestTimeMs: 18500,
      bestScore: 4200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 0 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("levels").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("levels").doc("w1_l01").get());
});

test("Owner can list and update bikes, levels, and achievements subcollections with strict bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty list queries succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bikes").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("levels").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("achievements").get());

  // Bike create & upgrade
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bikes").doc("bike_02").set({
      userId: ALICE_UID,
      bikeId: "bike_02",
      unlocked: true,
      speedLevel: 2,
      accelLevel: 1,
      rotationLevel: 0,
      stabilityLevel: 1,
      selectedSkin: "magenta",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bikes").doc("bike_02").update({
      speedLevel: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Exceeding max upgrade level fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bikes").doc("bike_02").update({
      speedLevel: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Level stars > 3 fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("w1_l02").set({
      userId: ALICE_UID,
      levelId: "w1_l02",
      worldIndex: 1,
      levelNumber: 2,
      completed: true,
      stars: 5,
      bestTimeMs: 12000,
      bestScore: 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Achievement create & claim
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("ach_first_flip").set({
      userId: ALICE_UID,
      achievementId: "ach_first_flip",
      unlocked: true,
      claimed: false,
      progress: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("ach_first_flip").update({
      claimed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
