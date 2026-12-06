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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("chats").get());
  await assertFails(
    unauthDb.collection("chats").doc("chat_1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Unauth",
      subtitle: "",
      avatarColorHex: "#128C7E",
      avatarInitials: "U",
      chatType: "DIRECT",
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageStatus: "SENT",
      unreadCount: 0,
      pinned: false,
      muted: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner can create and update, cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      aboutStatus: "Hey there! I am using WhatsApp.",
      phoneLabel: "+1 555 0100",
      readReceiptsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      aboutStatus: "Available",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Contacts and Calls subcollections: owner CRUD works, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1").set({
      userId: ALICE_UID,
      name: "Bob",
      phone: "+1 555 0199",
      aboutStatus: "At the movies",
      avatarColorHex: "#128C7E",
      avatarInitials: "B",
      lastSeenLabel: "last seen today at 14:20",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      userId: ALICE_UID,
      chatId: "chat_1",
      contactName: "Bob",
      avatarColorHex: "#128C7E",
      avatarInitials: "B",
      callDirection: "OUTGOING",
      callKind: "VOICE",
      durationSeconds: 125,
      createdAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calls").get());
});

test("Chats and Messages: member-scoped queries and writes succeed, non-members and unfiltered queries fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      title: "Bob",
      subtitle: "last seen today at 14:20",
      avatarColorHex: "#128C7E",
      avatarInitials: "B",
      chatType: "DIRECT",
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageStatus: "SENT",
      unreadCount: 0,
      pinned: false,
      muted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Unfiltered list query MUST fail
  await assertFails(aliceDb.collection("chats").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());

  // Send message inside chat_ab
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderRole: "SELF",
      text: "Привет! Как дела на Android KitKat?",
      messageType: "TEXT",
      voiceDurationSec: 0,
      deliveryStatus: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered messages query matching Kotlin repository
  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Bob can update deliveryStatus to READ
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      deliveryStatus: "READ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot read msg_1 directly, run unfiltered query, or query Alice's messages
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").get()
  );
  await assertFails(
    charlieDb
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_2").set({
      chatId: "chat_ab",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderRole: "SELF",
      text: "Intruder",
      messageType: "TEXT",
      voiceDurationSec: 0,
      deliveryStatus: "SENT",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_future").set({
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderRole: "SELF",
      text: "Future",
      messageType: "TEXT",
      voiceDurationSec: 0,
      deliveryStatus: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
