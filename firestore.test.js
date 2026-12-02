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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "أحمد محمد",
    city: "القاهرة",
    bio: "أحب تبادل الكتب والإلكترونيات",
    wishlistKeywords: ["كاميرا", "كتب"],
    favoriteListingIds: [],
    completedSwapsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validListingPayload(ownerId, now) {
  return {
    ownerId,
    ownerName: "أحمد",
    title: "سماعة بلوتوث احترافية",
    description: "حالة ممتازة مع العلبة الأصلية",
    category: "ELECTRONICS",
    condition: "LIKE_NEW",
    valueTier: "MEDIUM",
    wantedTitle: "مجموعة روايات أو ساعة ذكية",
    wantedCategory: "BOOKS_MEDIA",
    flexibleSwap: true,
    city: "القاهرة",
    status: "AVAILABLE",
    photosBase64: ["ZmFrZV9pbWFnZV8x", "ZmFrZV9pbWFnZV8y"],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied on all collections including reviews", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("listings").where("status", "==", "AVAILABLE").get());
  await assertFails(unauthDb.collection("swaps").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("reviews").where("publicReview", "==", true).get());
  await assertFails(unauthDb.collection("listings").doc("listing_1").set(validListingPayload(ALICE_UID, now)));
});

test("Users collection: owner isolation, favorites update, ghost field & cross-user rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));

  // Partial update with favoriteListingIds succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "الإسكندرية",
      wishlistKeywords: ["دراجة", "قهوة"],
      favoriteListingIds: ["list_1", "list_2"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "جيزة" }));

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("Listings collection: multi-photo album create, query alignment, partial update, terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("listings").doc("list_1").set(validListingPayload(ALICE_UID, now)));

  // Reject > 4 photos
  await assertFails(
    aliceDb.collection("listings").doc("list_too_many_photos").set({
      ...validListingPayload(ALICE_UID, now),
      photosBase64: ["a", "b", "c", "d", "e"],
    })
  );

  await assertSucceeds(aliceDb.collection("listings").where("status", "==", "AVAILABLE").get());
  await assertSucceeds(aliceDb.collection("listings").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listings").get());

  // Non-owner cannot edit or delete
  await assertFails(bobDb.collection("listings").doc("list_1").update({ title: "مسروق" }));
  await assertFails(bobDb.collection("listings").doc("list_1").delete());

  // Terminal state lock
  await assertSucceeds(
    aliceDb.collection("listings").doc("list_1").update({
      status: "SWAPPED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("listings").doc("list_1").update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Swaps, Messages & Peer Reviews: multi-item swap, completion, and review creation gates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("listings").doc("list_alice").set(validListingPayload(ALICE_UID, created)));

  const swapPayload = {
    initiatorId: BOB_UID,
    initiatorName: "سارة",
    receiverId: ALICE_UID,
    receiverName: "أحمد",
    participantUids: [BOB_UID, ALICE_UID],
    targetListingId: "list_alice",
    targetListingTitle: "سماعة بلوتوث احترافية",
    targetListingCategory: "ELECTRONICS",
    offeredListingId: "bob_item_1",
    offeredListingIds: ["bob_item_1", "bob_item_2"],
    offeredItemTitle: "طابعة ليزر + ساعة يد",
    offeredItemCategory: "ELECTRONICS",
    note: "أعرض غرضين مقابل السماعة",
    status: "PENDING",
    initiatorConfirmed: false,
    receiverConfirmed: false,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(bobDb.collection("swaps").doc("swap_1").set(swapPayload));

  // Cannot create review while swap is still PENDING
  await assertFails(
    bobDb.collection("reviews").doc(`swap_1_${BOB_UID}`).set({
      swapId: "swap_1",
      reviewerId: BOB_UID,
      reviewerName: "سارة",
      revieweeId: ALICE_UID,
      rating: 5,
      comment: "ممتاز",
      publicReview: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Alice accepts and completes
  await assertSucceeds(
    aliceDb.collection("swaps").doc("swap_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("swaps").doc("swap_1").update({
      receiverConfirmed: true,
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Bob submits verified review for completed swap
  await assertSucceeds(
    bobDb.collection("reviews").doc(`swap_1_${BOB_UID}`).set({
      swapId: "swap_1",
      reviewerId: BOB_UID,
      reviewerName: "سارة",
      revieweeId: ALICE_UID,
      rating: 5,
      comment: "تعامل راقٍ والغرض مطابق للوصف",
      publicReview: true,
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Charlie (non-participant) cannot submit a fake review
  await assertFails(
    charlieDb.collection("reviews").doc(`swap_1_${CHARLIE_UID}`).set({
      swapId: "swap_1",
      reviewerId: CHARLIE_UID,
      reviewerName: "مخترق",
      revieweeId: ALICE_UID,
      rating: 1,
      comment: "تقييم مزيف",
      publicReview: true,
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Aligned review queries succeed, unfiltered fails
  await assertSucceeds(aliceDb.collection("reviews").where("publicReview", "==", true).get());
  await assertFails(aliceDb.collection("reviews").get());
});
