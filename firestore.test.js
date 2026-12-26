const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "alice_host";
const GUEST_UID = "bob_guest";
const OUTSIDER_UID = "eve_outsider";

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

function buildRoomPayload(roomCode, hostUid, hostName, now) {
  return {
    roomCode,
    roomName: "Late Night Jam",
    hostUid,
    hostName,
    activeTrackId: "saavn_1",
    activeTrackTitle: "Kesariya",
    activeTrackArtist: "Arijit Singh",
    activeTrackAlbum: "Brahmastra",
    activeTrackGenre: "Romantic",
    activeTrackStreamUrl: "https://example.com/song.mp4",
    activeTrackDurationMs: 240000,
    playbackPositionMs: 0,
    playingNow: true,
    anyoneCanControl: true,
    lastChangedByUid: hostUid,
    lastChangedByName: hostName,
    syncVersion: 1,
    memberCount: 1,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write jam_rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("jam_rooms").doc("PARTY1").get());
  await assertFails(
    unauthDb.collection("jam_rooms").doc("PARTY1").set(buildRoomPayload("PARTY1", HOST_UID, "Alice", now))
  );
});

test("Host can create room atomically with member doc and joined_rooms bookmark", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const batch = aliceDb.batch();
  const roomRef = aliceDb.collection("jam_rooms").doc("PARTY1");
  const memberRef = roomRef.collection("members").doc(HOST_UID);
  const userBookmarkRef = aliceDb.collection("users").doc(HOST_UID).collection("joined_rooms").doc("PARTY1");

  batch.set(roomRef, buildRoomPayload("PARTY1", HOST_UID, "Alice", now));
  batch.set(memberRef, {
    userId: HOST_UID,
    displayName: "Alice",
    roomId: "PARTY1",
    joinedAt: now,
    lastSeenAt: now,
  });
  batch.set(userBookmarkRef, {
    userId: HOST_UID,
    roomId: "PARTY1",
    roomName: "Late Night Jam",
    role: "HOST",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());
});

test("Joined guest can change the song for everyone when anyoneCanControl is true; non-member cannot", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("jam_rooms").doc("PARTY2").set(buildRoomPayload("PARTY2", HOST_UID, "Alice", now));
    await db.collection("jam_rooms").doc("PARTY2").collection("members").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "Alice",
      roomId: "PARTY2",
      joinedAt: now,
      lastSeenAt: now,
    });
  });

  // Outsider cannot modify playback before joining
  await assertFails(
    eveDb.collection("jam_rooms").doc("PARTY2").update({
      activeTrackId: "evil_track",
      lastChangedByUid: OUTSIDER_UID,
      lastChangedByName: "Eve",
      syncVersion: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob joins atomically (+1 memberCount + member doc)
  const joinBatch = bobDb.batch();
  joinBatch.set(bobDb.collection("jam_rooms").doc("PARTY2").collection("members").doc(GUEST_UID), {
    userId: GUEST_UID,
    displayName: "Bob",
    roomId: "PARTY2",
    joinedAt: new Date(Date.now() - 1000),
    lastSeenAt: new Date(Date.now() - 1000),
  });
  joinBatch.update(bobDb.collection("jam_rooms").doc("PARTY2"), {
    memberCount: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(joinBatch.commit());

  // Joined Bob changes track -> succeeds
  await assertSucceeds(
    bobDb.collection("jam_rooms").doc("PARTY2").update({
      activeTrackId: "saavn_99",
      activeTrackTitle: "Tum Hi Ho",
      activeTrackArtist: "Arijit Singh",
      activeTrackAlbum: "Aashiqui 2",
      activeTrackGenre: "Romantic",
      activeTrackStreamUrl: "https://example.com/tumhiho.mp4",
      activeTrackDurationMs: 262000,
      playbackPositionMs: 0,
      playingNow: true,
      lastChangedByUid: GUEST_UID,
      lastChangedByName: "Bob",
      syncVersion: 2,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Joined user cannot read another user's private joined_rooms
  await assertFails(
    bobDb.collection("users").doc(HOST_UID).collection("joined_rooms").get()
  );
  await assertSucceeds(
    aliceDb.collection("jam_rooms").where("hostUid", "==", HOST_UID).get()
  );
});
