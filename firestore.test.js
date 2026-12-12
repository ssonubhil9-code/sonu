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

const pastTime = (offsetMs = 2000) => new Date(Date.now() - offsetMs);
const futureTime = () => new Date(Date.now() + 60000);

// --- 1. Unauthenticated Denials ---
test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("presence").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      about: "Hey",
      online: true,
      lastSeenAt: pastTime(),
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

// --- 2. User Profile, Private PII & Language/Theme Preferences ---
test("Owner can create and update UserProfile & PrivateInfo; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      about: "Available",
      handle: "alice_at_example_com",
      themeMode: "SYSTEM",
      languageCode: "en",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update language to Hindi and theme to DARK (preserving createdAt & uid)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "hi",
      themeMode: "DARK",
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt mutation, ghost field, or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      updatedAt: futureTime(),
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      uid: ALICE_UID,
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user cannot read or write Alice's profile or PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastTime(500),
    })
  );
});

// --- 3. Directory Handles, Presence & Contacts ---
test("Directory handle allows exact get but blocks list; presence & contacts enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime(5000);

  await assertSucceeds(
    aliceDb.collection("directory_handles").doc("alice_at_example_com").set({
      uid: ALICE_UID,
      handle: "alice@example.com",
      displayName: "Alice",
      about: "Hello",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can look up exact handle, but CANNOT list directory_handles
  await assertSucceeds(bobDb.collection("directory_handles").doc("alice_at_example_com").get());
  await assertFails(bobDb.collection("directory_handles").get());
  await assertFails(
    bobDb.collection("directory_handles").doc("alice_at_example_com").update({
      displayName: "Hijacked",
      updatedAt: pastTime(1000),
    })
  );

  // Alice writes own presence; Bob can get it, cannot list or overwrite it
  await assertSucceeds(
    aliceDb.collection("presence").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      about: "Hello",
      online: true,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("presence").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("presence").get());
  await assertFails(
    bobDb.collection("presence").doc(ALICE_UID).update({
      online: false,
      updatedAt: pastTime(1000),
    })
  );

  // Bob saves Alice to his contacts; Alice cannot read Bob's contacts
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("contacts").doc(ALICE_UID).set({
      contactUid: ALICE_UID,
      displayName: "Alice",
      handle: "alice@example.com",
      about: "Hello",
      avatarColorHex: 0xff00897b,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("contacts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("contacts").get());
});

// --- 4. Conversations, Messages, Typing & Group Management ---
test("Group conversation, messages, typing, admin management & member isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastTime(10000);
  const convoId = "grp_123";

  // Alice creates group with Bob
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).set({
      title: "Weekend Plan",
      subtitle: "Alice, Bob",
      avatarInitials: "WP",
      avatarColorHex: 0xff00897b,
      group: true,
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      lastMessageText: "Group created",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageStatus: "SENT",
      lastMessageAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered query succeeds for member Bob; unfiltered query fails; non-member Charlie denied
  await assertSucceeds(
    bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("conversations").get());
  await assertFails(charlieDb.collection("conversations").doc(convoId).get());

  // Non-admin Bob cannot add Charlie to the group
  await assertFails(
    bobDb.collection("conversations").doc(convoId).update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: pastTime(2000),
    })
  );

  // Admin Alice adds Charlie to the group
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      subtitle: "Alice, Bob, Charlie",
      updatedAt: pastTime(2000),
    })
  );

  // Charlie can now read the conversation and send a message
  const msgId = "msg_1";
  await assertSucceeds(
    charlieDb.collection("conversations").doc(convoId).collection("messages").doc(msgId).set({
      conversationId: convoId,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      body: "Hey team!",
      messageType: "TEXT",
      voiceDurationSec: 0,
      starredByUids: [],
      status: "SENT",
      createdAt: pastTime(1500),
      updatedAt: pastTime(1500),
    })
  );

  // Reject message containing forbidden @DocumentId "id" field
  await assertFails(
    charlieDb.collection("conversations").doc(convoId).collection("messages").doc("msg_bad").set({
      id: "msg_bad",
      conversationId: convoId,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      body: "Bad ID",
      messageType: "TEXT",
      voiceDurationSec: 0,
      starredByUids: [],
      status: "SENT",
      createdAt: pastTime(1500),
      updatedAt: pastTime(1500),
    })
  );

  // Member query for messages aligned with rules
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc(convoId)
      .collection("messages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Alice marks Charlie's message READ and reacts
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).collection("messages").doc(msgId).update({
      status: "READ",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).collection("messages").doc(msgId).update({
      reactions: { [ALICE_UID]: "👍" },
      updatedAt: pastTime(800),
    })
  );

  // Typing indicator: Bob writes own typing doc; Bob cannot overwrite Alice's typing doc
  await assertSucceeds(
    bobDb.collection("conversations").doc(convoId).collection("typing").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      typing: true,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc(convoId).collection("typing").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      typing: true,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc(convoId)
      .collection("typing")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Member Charlie leaves group
  await assertSucceeds(
    charlieDb.collection("conversations").doc(convoId).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTime(300),
    })
  );
});

// --- 5. Statuses, ChatPrefs, CallLogs & StarredMessages ---
test("Status visibility, per-user chat prefs, call logs & starred messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastTime(3000);

  // Alice posts status visible to Alice & Bob (not Charlie)
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_1").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      avatarInitials: "AL",
      avatarColorHex: 0xff008069,
      caption: "Morning chai!",
      backgroundHex: 0xff008069,
      visibleToUids: [ALICE_UID, BOB_UID],
      seenByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("statuses").where("visibleToUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("statuses").get());
  await assertFails(charlieDb.collection("statuses").doc("st_1").get());

  // Bob marks status seen
  await assertSucceeds(
    bobDb.collection("statuses").doc("st_1").update({
      seenByUids: [BOB_UID],
      updatedAt: pastTime(1000),
    })
  );

  // Per-user chat prefs, call logs, starred messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_prefs").doc("grp_123").set({
      conversationId: "grp_123",
      pinned: true,
      muted: false,
      archived: false,
      unreadCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("call_logs").doc("call_1").set({
      contactUid: BOB_UID,
      contactName: "Bob",
      avatarInitials: "BO",
      avatarColorHex: 0xff1565c0,
      conversationId: "grp_123",
      video: false,
      direction: "OUTGOING",
      durationText: "1m 12s",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("starred_messages").doc("msg_1").set({
      messageId: "msg_1",
      conversationId: "grp_123",
      conversationTitle: "Weekend Plan",
      senderName: "Charlie",
      fromMe: false,
      body: "Hey team!",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("call_logs").get());
});
