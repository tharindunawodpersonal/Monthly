const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validBillPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "House Rent",
    amount: 45000.0,
    orderIndex: 0,
    isSavings: false,
    isLoan: false,
    isSubscription: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validBudgetPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    salary: 150000.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write bills or budget config", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bills").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bills")
      .doc("bill_1")
      .set(validBillPayload())
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("budget")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("budget")
      .set(validBudgetPayload())
  );
});

test("Owner can create, read, list, update, reorder, and delete bills", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const billRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bills")
    .doc("bill_1");

  // Empty list query succeeds (no resource.data reference in allow list)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bills")
      .orderBy("orderIndex")
      .get()
  );

  // Valid create matching Kotlin repository payload (no 'id' field)
  await assertSucceeds(billRef.set(validBillPayload()));

  // Get & ordered list succeed
  await assertSucceeds(billRef.get());
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bills")
      .orderBy("orderIndex")
      .get()
  );

  // Partial update matching Kotlin editBill
  await assertSucceeds(
    billRef.update({
      name: "Apartment Rent",
      amount: 50000.0,
      isSavings: false,
      isLoan: false,
      isSubscription: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update matching Kotlin reorder batch
  await assertSucceeds(
    billRef.update({
      orderIndex: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(billRef.delete());
});

test("Cross-user isolation: Alice cannot access or modify Bob's bills or budget", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("bills")
      .doc("bob_bill")
      .set(validBillPayload());
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("config")
      .doc("budget")
      .set(validBudgetPayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bills").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("bills")
      .doc("bob_bill")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("bills")
      .doc("bob_bill")
      .update({ amount: 0, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("bills")
      .doc("bob_bill")
      .delete()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("config")
      .doc("budget")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("config")
      .doc("budget")
      .set(validBudgetPayload({ salary: 1 }))
  );
});

test("Validation & shadow update guards reject malformed bill payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bills = aliceDb.collection("users").doc(ALICE_UID).collection("bills");

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    bills.doc("bill_bad_id").set(validBillPayload({ id: "bill_bad_id" }))
  );

  // Shadow/ghost field rejected
  await assertFails(
    bills.doc("bill_ghost").set(validBillPayload({ isAdmin: true }))
  );

  // Empty name or oversized name rejected
  await assertFails(bills.doc("bill_empty").set(validBillPayload({ name: "" })));
  await assertFails(
    bills.doc("bill_long").set(validBillPayload({ name: "x".repeat(101) }))
  );

  // Negative amount rejected
  await assertFails(
    bills.doc("bill_neg").set(validBillPayload({ amount: -10 }))
  );

  // Future timestamp rejected
  await assertFails(
    bills
      .doc("bill_future")
      .set(validBillPayload({ createdAt: new Date(Date.now() + 60000) }))
  );

  // Mutating createdAt on update rejected
  await assertSucceeds(bills.doc("bill_ok").set(validBillPayload()));
  await assertFails(
    bills.doc("bill_ok").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Budget config document allows only 'budget' id with valid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const configCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("config");

  // Arbitrary doc id rejected
  await assertFails(configCol.doc("other").set(validBudgetPayload()));

  // Valid create & update on 'budget'
  const budgetRef = configCol.doc("budget");
  await assertSucceeds(budgetRef.set(validBudgetPayload()));
  await assertSucceeds(
    budgetRef.update({
      salary: 200000.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative salary rejected
  await assertFails(
    budgetRef.update({
      salary: -500.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    budgetRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Unknown collection catch-all denied
  await assertFails(
    aliceDb.collection("secrets").doc("doc1").set({ key: "value" })
  );
});
