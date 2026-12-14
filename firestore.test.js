const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_001";
const BOB_UID = "bob_pilot_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    callsign: "NOVA-01",
    credits: 250,
    highScore: 0,
    bestWave: 0,
    totalKills: 0,
    runsCompleted: 0,
    selectedShipId: "valkyrie",
    unlockedShips: ["valkyrie"],
    hullLevel: 0,
    weaponsLevel: 0,
    thrustersLevel: 0,
    magnetLevel: 0,
    salvageLevel: 0,
    soundEnabled: true,
    hapticsEnabled: true,
    screenShakeEnabled: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validRunPayload(uid, now) {
  return {
    userId: uid,
    shipId: "valkyrie",
    sectorId: "outer_rim",
    score: 14800,
    waveReached: 5,
    kills: 132,
    creditsEarned: 185,
    durationSeconds: 215,
    victory: false,
    weaponsSummary: "Plasma Lv.4 • Arc Coil Lv.2",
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

test("Unauthenticated user cannot read or write pilot profiles or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_1")
      .set(validRunPayload(ALICE_UID, now))
  );
});

test("Authenticated owner can create and update pilot profile via allowed action branches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Action: Record combat run
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 435,
      highScore: 14800,
      bestWave: 5,
      totalKills: 132,
      runsCompleted: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: Upgrade hangar module
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 335,
      hullLevel: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Action: Unlock & select ship
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 35,
      selectedShipId: "phantom",
      unlockedShips: ["valkyrie", "phantom"],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Action: Update preferences & callsign
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "VOID-ACE",
      screenShakeEnabled: false,
      updatedAt: new Date(Date.now() - 700),
    })
  );
});

test("Profile rejects shadow fields, immutable timestamp changes, invalid shipId, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 999999,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid shipId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedShipId: "invalid_ship",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "FUTURE",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation prevents Bob from reading or modifying Alice's profile or runs", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_alice_1")
      .set(validRunPayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      credits: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("runs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_alice_1").delete()
  );
});

test("Authenticated owner can create, list, and delete runs, while updates and @DocumentId 'id' fields are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_001")
      .set(validRunPayload(ALICE_UID, now))
  );

  // Reject extra @DocumentId 'id' field in payload
  const withId = { ...validRunPayload(ALICE_UID, now), id: "run_002" };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_002").set(withId)
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Runs are immutable
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_001")
      .update({ score: 999999 })
  );

  // Owner can delete a run
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_001").delete()
  );
});
