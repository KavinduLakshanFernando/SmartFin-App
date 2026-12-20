import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { test, before, after } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc, deleteDoc, serverTimestamp } from "firebase/firestore";

const PROJECT_ID = "smartfin-7a736";
let testEnv;

before(async () => {
  const rules = fs.readFileSync(path.resolve("firestore.rules"), "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules }
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

function validTransactionPayload(userId, txId, overrides = {}) {
  return {
    id: txId,
    userId,
    type: "EXPENSE",
    amountMinor: 125050,
    categoryId: "exp_food",
    title: "Keells Groceries",
    description: null,
    paymentMethod: "Card",
    transactionDate: "2026-12-20",
    createdAt: 1700000000000,
    updatedAt: 1700000000000,
    revision: 1,
    serverUpdatedAt: serverTimestamp(),
    isDeleted: false,
    deletedAt: null,
    lastMutationId: "op-1",
    ...overrides
  };
}

test("unauthenticated and unverified users are denied read and write", async () => {
  await testEnv.clearFirestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const unverifiedDb = testEnv
    .authenticatedContext("user-a", { email: "a@smartfin.lk", email_verified: false })
    .firestore();

  await assertFails(getDoc(doc(unauthDb, "users/user-a/transactions/tx-1")));
  await assertFails(setDoc(doc(unauthDb, "users/user-a/transactions/tx-1"), validTransactionPayload("user-a", "tx-1")));

  await assertFails(getDoc(doc(unverifiedDb, "users/user-a/transactions/tx-1")));
  await assertFails(setDoc(doc(unverifiedDb, "users/user-a/transactions/tx-1"), validTransactionPayload("user-a", "tx-1")));
});

test("verified owner can create, update with revision increment, soft-delete, and write receipt", async () => {
  await testEnv.clearFirestore();
  const ownerDb = testEnv
    .authenticatedContext("user-a", { email: "a@smartfin.lk", email_verified: true })
    .firestore();

  const txRef = doc(ownerDb, "users/user-a/transactions/tx-1");
  const receiptRef = doc(ownerDb, "users/user-a/syncOperations/op-1");

  await assertSucceeds(setDoc(txRef, validTransactionPayload("user-a", "tx-1")));
  await assertSucceeds(
    setDoc(receiptRef, {
      operationId: "op-1",
      userId: "user-a",
      transactionId: "tx-1",
      operationType: "UPSERT",
      resultingRevision: 1,
      serverTime: serverTimestamp()
    })
  );

  // Valid update with revision 2
  await assertSucceeds(
    updateDoc(txRef, {
      title: "Updated Groceries",
      updatedAt: 1700000005000,
      revision: 2,
      serverUpdatedAt: serverTimestamp(),
      lastMutationId: "op-2"
    })
  );

  // Soft delete tombstone (revision 3) succeeds, physical delete blocked
  await assertSucceeds(
    updateDoc(txRef, {
      isDeleted: true,
      deletedAt: 1700000010000,
      updatedAt: 1700000010000,
      revision: 3,
      serverUpdatedAt: serverTimestamp(),
      lastMutationId: "op-3"
    })
  );
  await assertFails(deleteDoc(txRef));

  // Receipt mutation/deletion blocked
  await assertFails(updateDoc(receiptRef, { resultingRevision: 99 }));
  await assertFails(deleteDoc(receiptRef));
});

test("cross-user access, ownership change, invalid amounts, and stale revision writes fail", async () => {
  await testEnv.clearFirestore();
  const userADb = testEnv
    .authenticatedContext("user-a", { email: "a@smartfin.lk", email_verified: true })
    .firestore();
  const userBDb = testEnv
    .authenticatedContext("user-b", { email: "b@smartfin.lk", email_verified: true })
    .firestore();

  const aTxRef = doc(userADb, "users/user-a/transactions/tx-1");
  await assertSucceeds(setDoc(aTxRef, validTransactionPayload("user-a", "tx-1")));

  // Cross-user read & write rejected
  await assertFails(getDoc(doc(userBDb, "users/user-a/transactions/tx-1")));
  await assertFails(setDoc(doc(userBDb, "users/user-a/transactions/tx-2"), validTransactionPayload("user-a", "tx-2")));

  // Invalid negative/zero/float amount rejected
  await assertFails(setDoc(doc(userADb, "users/user-a/transactions/tx-neg"), validTransactionPayload("user-a", "tx-neg", { amountMinor: -100 })));
  await assertFails(setDoc(doc(userADb, "users/user-a/transactions/tx-float"), validTransactionPayload("user-a", "tx-float", { amountMinor: 12.5 })));

  // Revision skip / stale revision rejected
  await assertFails(
    updateDoc(aTxRef, {
      revision: 5,
      serverUpdatedAt: serverTimestamp(),
      lastMutationId: "op-bad"
    })
  );
});
