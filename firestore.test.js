const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "karthickraja4444321@gmail.com";
const OWNER_UID = "owner_uid_1";
const CUSTOMER_UID = "customer_uid_1";
const STRANGER_UID = "stranger_uid_2";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("hotels").where("active", "==", true).get());
  await assertFails(db.collection("foodItems").where("available", "==", true).get());
  await assertFails(db.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(db.collection("users").doc(CUSTOMER_UID).get());
});

test("User profiles are strictly isolated to owner and admin", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Karthick",
      phone: "9876543210",
      deliveryAddress: "KK Nagar, Madurai",
      preferredPortal: "CUSTOMER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      displayName: "Hack",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Verified admin can manage categories, hotels, and foods; spoofed unverified admin fails", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const now = pastDate();

  await assertFails(
    spoofDb.collection("categories").doc("cat_biryani").set({
      name: "Biryani",
      iconKey: "biryani",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("categories").doc("cat_biryani").set({
      name: "Biryani",
      iconKey: "biryani",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("hotels").doc("hotel_1").set({
      ownerId: OWNER_UID,
      name: "Simmakkal Konar Mess",
      area: "Simmakkal",
      address: "North Veli St, Madurai",
      rating: 4.8,
      active: true,
      featured: true,
      acceptingOrders: true,
      deliveryTimeMins: 25,
      imageKey: "biryani",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("foodItems").doc("food_1").set({
      hotelId: "hotel_1",
      hotelName: "Simmakkal Konar Mess",
      hotelArea: "Simmakkal",
      hotelOwnerId: OWNER_UID,
      categoryId: "cat_biryani",
      categoryName: "Biryani",
      name: "Mutton Biryani",
      description: "Seeraga samba dum biryani",
      price: 320,
      rating: 4.9,
      discountPercent: 20,
      finalPrice: 256,
      veg: false,
      available: true,
      imageKey: "biryani",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Hotel owner cannot spoof featured flag or extra ghost fields", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const now = pastDate();

  await assertFails(
    ownerDb.collection("hotels").doc("hotel_featured_hack").set({
      ownerId: OWNER_UID,
      name: "My Hotel",
      area: "Melur",
      address: "Main Road, Melur",
      rating: 4.5,
      active: true,
      featured: true,
      acceptingOrders: true,
      deliveryTimeMins: 30,
      imageKey: "biryani",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("hotels").doc("hotel_owner").set({
      ownerId: OWNER_UID,
      name: "My Hotel",
      area: "Melur",
      address: "Main Road, Melur",
      rating: 4.5,
      active: true,
      featured: false,
      acceptingOrders: true,
      deliveryTimeMins: 30,
      imageKey: "biryani",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    ownerDb.collection("hotels").doc("hotel_owner").update({
      isVerified: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Orders enforce participant isolation, hotelOwnerId check, and terminal state lock", async () => {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("hotels").doc("hotel_1").set({
      ownerId: OWNER_UID,
      name: "Konar Mess",
      area: "Simmakkal",
      address: "Madurai",
      rating: 4.8,
      active: true,
      featured: true,
      acceptingOrders: true,
      deliveryTimeMins: 25,
      imageKey: "biryani",
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    custDb.collection("orders").doc("order_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Anbu",
      hotelId: "hotel_1",
      hotelName: "Konar Mess",
      hotelOwnerId: OWNER_UID,
      items: [{ foodItemId: "food_1", name: "Mutton Biryani", quantity: 2, unitPrice: 320, discountPercent: 20, finalUnitPrice: 256, veg: false }],
      subtotal: 640,
      discountTotal: 128,
      total: 512,
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      deliveryAddress: "KK Nagar, Madurai",
      status: "PLACED",
      placedViaAi: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Stranger cannot read
  await assertFails(strangerDb.collection("orders").doc("order_1").get());
  await assertFails(strangerDb.collection("orders").get());

  // Filtered Kotlin queries succeed
  await assertSucceeds(custDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(ownerDb.collection("orders").where("hotelOwnerId", "==", OWNER_UID).get());

  // Hotel owner advances status to DELIVERED, then subsequent non-admin update fails (terminal lock)
  await assertSucceeds(
    ownerDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      paymentStatus: "PAID",
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    ownerDb.collection("orders").doc("order_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1000),
    })
  );
});
