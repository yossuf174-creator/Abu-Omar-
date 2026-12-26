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

test("Unauthenticated user: cannot read posts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").get());
});

test("Authenticated user: cannot create post with another user's UID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("posts").doc("post_1").set({
      id: "post_1",
      userId: BOB_UID,
      authorName: "Bob",
      content: "Hello world #android",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: can create their own post", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_alice").set({
      id: "post_alice",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "First post #welcome #android",
      hashtags: ["welcome", "android"],
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: can like a post and update likesCount", async () => {
  // Seed post as Alice
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("posts").doc("post_alice").set({
      id: "post_alice",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "First post",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  // Bob creates a like in subcollection
  await assertSucceeds(
    bobDb.collection("posts").doc("post_alice").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: new Date(),
    })
  );

  // Bob increments likesCount on post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_alice").update({
      likesCount: 1,
    })
  );
});

test("Authenticated user: cannot like on behalf of another user", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("posts").doc("post_alice").set({
      id: "post_alice",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "First post",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("posts").doc("post_alice").collection("likes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: can add a comment to a post", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("posts").doc("post_alice").set({
      id: "post_alice",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "First post",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("posts").doc("post_alice").collection("comments").doc("c1").set({
      id: "c1",
      postId: "post_alice",
      userId: BOB_UID,
      authorName: "Bob",
      content: "Great post!",
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: cannot delete another user's post", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("posts").doc("post_alice").set({
      id: "post_alice",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "First post",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("posts").doc("post_alice").delete());
});

test("Authenticated user: can create and update their own profile with bio and avatar", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date();

  // Create profile with avatar, cover, and bio
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Electrician",
      email: "alice@example.com",
      avatarUrl: "https://example.com/avatar.jpg",
      coverUrl: "https://example.com/cover.jpg",
      bio: "فني كهرباء منازل معتمد",
      createdAt: now,
    })
  );

  // Update profile with new cover and avatar
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Master Electrician",
      avatarUrl: "https://example.com/avatar2.jpg",
      coverUrl: "https://example.com/cover2.jpg",
      bio: "خبير تمديدات وصيانة لوحات التوزيع",
      updatedAt: new Date(),
    })
  );
});

test("Authenticated user: cannot update another user's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked by Bob",
      bio: "Malicious bio",
    })
  );
});

test("Authenticated user: can store their own fcmToken on profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      fcmToken: "fcm_token_sample_xyz_123",
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: can send friend request and comment notifications to another user", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Bob notifies Alice about a friend request
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      id: "notif_1",
      recipientId: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      type: "FRIEND_REQUEST",
      title: "طلب صداقة جديد",
      body: "أرسل لك Bob طلب صداقة جديد",
      targetId: "req_1",
      isRead: false,
      createdAt: new Date(),
    })
  );

  // Alice can read and mark her notification as read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      isRead: true,
    })
  );

  // Bob cannot read Alice's notifications
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
});

test("Authenticated user: cannot spoof senderId when creating notification", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_spoof").set({
      id: "notif_spoof",
      recipientId: ALICE_UID,
      senderId: "charlie_999",
      senderName: "Charlie",
      type: "NEW_COMMENT",
      title: "تعليق جديد",
      body: "Spoofed notification",
      isRead: false,
      createdAt: new Date(),
    })
  );
});

test("Authenticated user: can send NEW_MESSAGE notification to another user", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_msg_1").set({
      id: "notif_msg_1",
      recipientId: ALICE_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      type: "NEW_MESSAGE",
      title: "رسالة جديدة من Bob",
      body: "مرحباً يا أليس",
      targetId: "alice_123__bob_456",
      isRead: false,
      createdAt: new Date(),
    })
  );
});

test("Chat conversations & messages: participants can exchange and read messages while third parties are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();
  const convId = `${ALICE_UID}__${BOB_UID}`;
  const participants = [ALICE_UID, BOB_UID];
  const now = new Date();

  // Alice creates conversation
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      id: convId,
      participantIds: participants,
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
      lastMessage: "مرحباً بوب",
      lastSenderId: ALICE_UID,
      unreadCounts: { [ALICE_UID]: 0, [BOB_UID]: 1 },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a message
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      id: "m1",
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderAvatarUrl: "",
      recipientId: BOB_UID,
      participantIds: participants,
      content: "مرحباً بوب",
      isRead: false,
      createdAt: now,
    })
  );

  // Bob can query his conversations and read messages
  await assertSucceeds(
    bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").get()
  );

  // Bob can mark Alice's message as read, but Alice cannot fake isRead on her own outgoing message
  await assertFails(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").update({
      isRead: true,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("m1").update({
      isRead: true,
    })
  );

  // Charlie (non-participant) cannot read conversation, list messages, or inject a spoofed message
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").doc("m2").set({
      id: "m2",
      conversationId: convId,
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      participantIds: participants,
      content: "Spoofed!",
      isRead: false,
      createdAt: new Date(),
    })
  );
});

test("Saved calculations: owner can save, query, update note, and delete all 3 types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceCalcs = aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations");
  const now = new Date(Date.now() - 5000);

  // Mirror SavedCalculationsRepository.saveCalculation (no @DocumentId `id` field)
  await assertSucceeds(
    aliceCalcs.doc("calc_ohm").set({
      userId: ALICE_UID,
      type: "OHM_LAW",
      title: "دائرة مصباح 220V",
      primaryValue: "220 V · 10 A · 2.2 kW",
      summary: "V: 220 V | I: 10 A | R: 22 Ω | P: 2.2 kW",
      detailsText: "P = V × I = 2200 W",
      note: "غرفة المعيشة",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceCalcs.doc("calc_res").set({
      userId: ALICE_UID,
      type: "RESISTOR",
      title: "مقاومة 4 نطاقات",
      primaryValue: "4.7 kΩ ± 5%",
      summary: "الألوان: أصفر - بنفسجي - أحمر - ذهبي",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceCalcs.doc("calc_pwr").set({
      userId: ALICE_UID,
      type: "POWER",
      title: "محرك أحادي الطور",
      primaryValue: "2.2 kW ≈ 2.95 HP",
      summary: "kW: 2.2 | W: 2200 | HP: 2.95 | A: 11.76",
      createdAt: now,
    })
  );

  // Matches Kotlin query: .orderBy("createdAt", DESCENDING)
  await assertSucceeds(aliceCalcs.orderBy("createdAt", "desc").get());

  // Partial update allowlisted fields only (title, note, updatedAt)
  await assertSucceeds(
    aliceCalcs.doc("calc_ohm").update({
      title: "دائرة مصباح الصالة",
      note: "تم الفحص والتأكد",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete allowed for owner
  await assertSucceeds(aliceCalcs.doc("calc_pwr").delete());
});

test("Saved calculations: blocks unauthenticated access, cross-user access, and invalid payloads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore()
      .collection("users").doc(ALICE_UID)
      .collection("saved_calculations").doc("alice_calc")
      .set({
        userId: ALICE_UID,
        type: "OHM_LAW",
        title: "حساب خاص",
        primaryValue: "12 V · 2 A",
        summary: "V: 12 V | I: 2 A | R: 6 Ω | P: 24 W",
        createdAt: now,
      });
  });

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_calculations").get()
  );

  // Cross-user read/list/create/update/delete denied
  const bobTarget = bobDb.collection("users").doc(ALICE_UID).collection("saved_calculations");
  await assertFails(bobTarget.get());
  await assertFails(bobTarget.doc("alice_calc").get());
  await assertFails(bobTarget.doc("alice_calc").update({ title: "Hijacked", updatedAt: now }));
  await assertFails(bobTarget.doc("alice_calc").delete());
  await assertFails(
    bobTarget.doc("bob_inject").set({
      userId: BOB_UID,
      type: "POWER",
      title: "Injected",
      primaryValue: "1 kW",
      summary: "Injected summary",
      createdAt: now,
    })
  );

  // Owner invalid payloads denied
  const aliceCalcs = aliceDb.collection("users").doc(ALICE_UID).collection("saved_calculations");
  // Extra `id` key rejected
  await assertFails(
    aliceCalcs.doc("bad_id").set({
      id: "bad_id",
      userId: ALICE_UID,
      type: "OHM_LAW",
      title: "Has ID",
      primaryValue: "10 V",
      summary: "Summary",
      createdAt: now,
    })
  );
  // Invalid type enum rejected
  await assertFails(
    aliceCalcs.doc("bad_type").set({
      userId: ALICE_UID,
      type: "UNKNOWN_CALC",
      title: "Bad Type",
      primaryValue: "10 V",
      summary: "Summary",
      createdAt: now,
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceCalcs.doc("future_ts").set({
      userId: ALICE_UID,
      type: "RESISTOR",
      title: "Future",
      primaryValue: "100 Ω",
      summary: "Summary",
      createdAt: new Date(Date.now() + 60000),
    })
  );
  // Immutable field mutation on update rejected
  await assertFails(
    aliceCalcs.doc("alice_calc").update({
      type: "RESISTOR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceCalcs.doc("alice_calc").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

