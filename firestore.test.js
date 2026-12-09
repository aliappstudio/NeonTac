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
const CHARLIE_UID = "charlie_789";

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

function makeProfile(uid, ts) {
  return {
    userId: uid,
    nickname: "NeonAce",
    avatarId: "gamepad",
    totalMatches: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    currentStreak: 0,
    bestStreak: 0,
    soundEnabled: true,
    hapticsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeRoom(hostUid, publicMatch, ts) {
  return {
    hostUid,
    mode: "2p",
    status: "waiting",
    publicMatch,
    maxPlayers: 2,
    memberUids: [hostUid],
    turnOrder: [hostUid],
    board: Array(9).fill(""),
    turnIndex: 0,
    turnDeadlineMs: 0,
    winner: "",
    winLine: [],
    players: {
      [hostUid]: {
        name: "Alice",
        avatarId: "gamepad",
        symbol: "X",
        score: 0,
        online: true,
        rematch: false,
        joinedAtMs: 1000,
      },
    },
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write users, matches, or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("rooms").doc("ARC482").get());
  await assertFails(unauthDb.collection("rooms").where("publicMatch", "==", true).where("status", "==", "waiting").get());
});

test("User profile & match history isolation and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create own profile succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeProfile(ALICE_UID, ts)));

  // Create with extra ghost field or future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(makeProfile(BOB_UID, ts))
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...makeProfile(BOB_UID, ts), isAdmin: true })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(makeProfile(BOB_UID, new Date(Date.now() + 60000)))
  );

  // Partial update on own profile succeeds; immutable createdAt change fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "CyberQueen",
      wins: 1,
      totalMatches: 1,
      currentStreak: 1,
      bestStreak: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Subcollection match history
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set({
      userId: ALICE_UID,
      mode: "2P_3X3",
      matchType: "AI_HARD",
      result: "WIN",
      opponentName: "NeonBot (Hard)",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
});

test("Multiplayer room create, list queries, join, play move, reaction, rematch, and chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create public Quick Match room & private room
  await assertSucceeds(aliceDb.collection("rooms").doc("PUB123").set(makeRoom(ALICE_UID, true, ts)));
  await assertSucceeds(aliceDb.collection("rooms").doc("PRV456").set(makeRoom(ALICE_UID, false, ts)));

  // Unfiltered room list fails; aligned Quick Match query succeeds
  await assertFails(bobDb.collection("rooms").get());
  await assertSucceeds(
    bobDb.collection("rooms").where("publicMatch", "==", true).where("status", "==", "waiting").get()
  );

  // Bob joins private room by code
  await assertSucceeds(
    bobDb.collection("rooms").doc("PRV456").update({
      memberUids: [ALICE_UID, BOB_UID],
      turnOrder: [ALICE_UID, BOB_UID],
      players: {
        [ALICE_UID]: { name: "Alice", avatarId: "gamepad", symbol: "X", score: 0, online: true, rematch: false, joinedAtMs: 1000 },
        [BOB_UID]: { name: "Bob", avatarId: "robot", symbol: "O", score: 0, online: true, rematch: false, joinedAtMs: 2000 },
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-host cannot start match; host can start match
  await assertFails(
    bobDb.collection("rooms").doc("PRV456").update({
      status: "playing",
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("PRV456").update({
      status: "playing",
      board: Array(9).fill(""),
      turnOrder: [ALICE_UID, BOB_UID],
      turnIndex: 0,
      turnDeadlineMs: Date.now() + 20000,
      winner: "",
      winLine: [],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Member plays move & sends emoji reaction
  const nextBoard = Array(9).fill("");
  nextBoard[4] = "X";
  await assertSucceeds(
    aliceDb.collection("rooms").doc("PRV456").update({
      board: nextBoard,
      turnIndex: 1,
      turnDeadlineMs: Date.now() + 20000,
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("PRV456").update({
      latestReactionEmoji: "🔥",
      latestReactionSender: "Bob",
      latestReactionId: "rx_1",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Outsider Charlie cannot mutate playing room or send chat
  await assertFails(
    charlieDb.collection("rooms").doc("PRV456").update({
      latestReactionEmoji: "😂",
      latestReactionSender: "Charlie",
      latestReactionId: "rx_2",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // In-room chat messages
  await assertSucceeds(
    aliceDb.collection("rooms").doc("PRV456").collection("messages").doc("msg1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      symbol: "X",
      text: "Good luck!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("PRV456").collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("rooms").doc("PRV456").collection("messages").doc("msg2").set({
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      symbol: "X",
      text: "Intruder",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: new Date(Date.now() - 400),
    })
  );
});
