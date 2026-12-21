const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_operator_1";
const BOB_UID = "bob_operator_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    callsign: "Vanguard01",
    level: 1,
    xp: 0,
    wins: 0,
    matchesPlayed: 0,
    kills: 0,
    damageDealt: 0,
    revives: 0,
    selectedMode: "SOLO",
    selectedOperatorId: "vanguard",
    selectedSkinId: "obsidian_ops",
    primaryWeaponId: "m4_vector",
    secondaryWeaponId: "nova_12g",
    graphicsProfile: "HD",
    targetFps: 60,
    batterySaver: false,
    masterVolume: 85,
    sfxVolume: 90,
    musicVolume: 55,
    sensitivity: 100,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMatch(ts) {
  return {
    mode: "SQUAD",
    placement: 1,
    totalPlayers: 20,
    kills: 6,
    damageDealt: 1120,
    survivalSeconds: 512,
    xpEarned: 480,
    revives: 2,
    createdAt: ts,
  };
}

function validLeaderboard(uid, ts) {
  return {
    userId: uid,
    callsign: "Vanguard01",
    level: 4,
    wins: 2,
    kills: 15,
    matchesPlayed: 5,
    rating: 1240,
    publicBoard: true,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("leaderboards").where("publicBoard", "==", true).limit(50).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set(validMatch(ts)));
});

test("Owner can create, read, and partially update PlayerProfile; immutable & ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedMode: "DUO",
      wins: 1,
      kills: 4,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject invalid graphics enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      graphicsProfile: "EXTREME_FAKE",
      updatedAt: updated,
    })
  );
});

test("Cross-user access to profiles, matches, and achievements is strictly denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, ts));
    await db.collection("users").doc(BOB_UID).collection("matches").doc("m1").set(validMatch(ts));
    await db.collection("users").doc(BOB_UID).collection("achievements").doc("first_win").set({
      code: "first_win",
      unlockedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ callsign: "Hijack", updatedAt: ts }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("matches").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("achievements").get());
});

test("Owner can write and list matches and achievements; match update is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").set(validMatch(ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").update({ kills: 99 })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_drop").set({
      code: "first_drop",
      unlockedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("achievements").get());
});

test("Leaderboard enforces publicBoard query filter, limit <= 50, and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("leaderboards").doc(ALICE_UID).set(validLeaderboard(ALICE_UID, ts))
  );

  // Filtered query with limit <= 50 succeeds for signed-in users
  await assertSucceeds(
    bobDb.collection("leaderboards").where("publicBoard", "==", true).limit(50).get()
  );

  // Unfiltered query must fail
  await assertFails(bobDb.collection("leaderboards").get());

  // Cross-user write must fail
  await assertFails(
    bobDb.collection("leaderboards").doc(ALICE_UID).update({ rating: 99999, updatedAt: ts })
  );
});
