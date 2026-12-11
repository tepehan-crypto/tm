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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("groups").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("events").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Private user PII isolation: owner can read/write, other users rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayse Yilmaz",
      email: "ayse@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or write Alice's private user doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Public profiles: directory query works and cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayse",
      hometown: "Tepehan",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered list succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("public_profiles").get());
  // Bob cannot modify Alice's public profile
  await assertFails(bobDb.collection("public_profiles").doc(ALICE_UID).update({ displayName: "Spoof" }));
});

test("Posts, atomic likes, comments, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates a post (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Ayse",
      content: "Tepehan Tas Camii sabah isiginda harika gorunuyor.",
      category: "tarih",
      locationTag: "Tepehan Merkez",
      likesCount: 0,
      commentsCount: 0,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra id field or future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorName: "Ayse",
      content: "Bad",
      category: "genel",
      likesCount: 0,
      commentsCount: 0,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "Ayse",
      content: "Future",
      category: "genel",
      likesCount: 0,
      commentsCount: 0,
      visibility: "public",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());

  // Non-atomic likesCount increment without creating like doc fails
  await assertFails(bobDb.collection("posts").doc("post_1").update({ likesCount: 1 }));

  // Atomic batch like by Bob succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    postId: "post_1",
    createdAt: new Date(Date.now() - 500),
  });
  likeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1"), {
    userId: BOB_UID,
    targetId: "post_1",
    createdAt: new Date(Date.now() - 500),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_1"), { likesCount: 1 });
  await assertSucceeds(likeBatch.commit());

  // Bob comments on Alice's post and updates commentsCount
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"), {
    postId: "post_1",
    authorId: BOB_UID,
    authorName: "Mehmet",
    text: "Cok guzel kare!",
    visibility: "public",
    createdAt: new Date(Date.now() - 300),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_1"), { commentsCount: 1 });
  await assertSucceeds(commentBatch.commit());

  // Bob queries comments with matching filter
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments")
      .where("visibility", "==", "public")
      .where("postId", "==", "post_1")
      .get()
  );

  // Bob cannot edit or delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").update({ content: "Hijacked", updatedAt: now }));
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
});

test("Groups, atomic membership, and member-gated group chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates group atomically with membership
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("groups").doc("grp_1"), {
    name: "Tepehan Tarih Gonulluleri",
    description: "Tarihi yapilari arastirma ve koruma grubu",
    category: "Tarih",
    creatorId: ALICE_UID,
    creatorName: "Ayse",
    membersCount: 1,
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(aliceDb.collection("groups").doc("grp_1").collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    groupId: "grp_1",
    displayName: "Ayse",
    createdAt: now,
  });
  createBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("joined_groups").doc("grp_1"), {
    userId: ALICE_UID,
    targetId: "grp_1",
    createdAt: now,
  });
  await assertSucceeds(createBatch.commit());

  // Bob cannot send group chat message before joining
  await assertFails(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("msg_1").set({
      groupId: "grp_1",
      senderId: BOB_UID,
      senderName: "Mehmet",
      text: "Merhaba",
      visibility: "public",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob joins atomically
  const joinBatch = bobDb.batch();
  joinBatch.set(bobDb.collection("groups").doc("grp_1").collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    groupId: "grp_1",
    displayName: "Mehmet",
    createdAt: new Date(Date.now() - 400),
  });
  joinBatch.set(bobDb.collection("users").doc(BOB_UID).collection("joined_groups").doc("grp_1"), {
    userId: BOB_UID,
    targetId: "grp_1",
    createdAt: new Date(Date.now() - 400),
  });
  joinBatch.update(bobDb.collection("groups").doc("grp_1"), { membersCount: 2 });
  await assertSucceeds(joinBatch.commit());

  // Now Bob can send group chat message
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("msg_1").set({
      groupId: "grp_1",
      senderId: BOB_UID,
      senderName: "Mehmet",
      text: "Selam Tepehan!",
      visibility: "public",
      createdAt: new Date(Date.now() - 300),
    })
  );
});

test("Events and atomic RSVP", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("events").doc("evt_1"), {
    title: "Tepehan Kayisi Senligi",
    description: "Geleneksel hasat ve kultur bulusmasi",
    locationName: "Tepehan Meydani",
    dateLabel: "15 Temmuz 14:00",
    category: "Kultur",
    organizerId: ALICE_UID,
    organizerName: "Ayse",
    attendeesCount: 1,
    visibility: "public",
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(aliceDb.collection("events").doc("evt_1").collection("attendees").doc(ALICE_UID), {
    userId: ALICE_UID,
    eventId: "evt_1",
    displayName: "Ayse",
    createdAt: now,
  });
  createBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("attending_events").doc("evt_1"), {
    userId: ALICE_UID,
    targetId: "evt_1",
    createdAt: now,
  });
  await assertSucceeds(createBatch.commit());

  const rsvpBatch = bobDb.batch();
  rsvpBatch.set(bobDb.collection("events").doc("evt_1").collection("attendees").doc(BOB_UID), {
    userId: BOB_UID,
    eventId: "evt_1",
    displayName: "Mehmet",
    createdAt: new Date(Date.now() - 300),
  });
  rsvpBatch.set(bobDb.collection("users").doc(BOB_UID).collection("attending_events").doc("evt_1"), {
    userId: BOB_UID,
    targetId: "evt_1",
    createdAt: new Date(Date.now() - 300),
  });
  rsvpBatch.update(bobDb.collection("events").doc("evt_1"), { attendeesCount: 2 });
  await assertSucceeds(rsvpBatch.commit());
});

test("Direct messaging: only participants can read or send messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const convId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Ayse", [BOB_UID]: "Mehmet" },
      lastMessage: "Merhaba!",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m_1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Ayse",
      text: "Merhaba!",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: now,
    })
  );

  // Bob can read conversation and messages
  await assertSucceeds(bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie cannot read conversation, individual messages, or unfiltered/Alice-filtered messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("m_1").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").doc("m_2").set({
      conversationId: convId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Eavesdrop",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 200),
    })
  );
});
