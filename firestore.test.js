const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hares_123";
const BOB_UID = "bob_hares_456";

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

function sampleAccountPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    workspaceId: "ws_main",
    name: "محسن کریمی",
    phone: "07501234567",
    accountNumber: "",
    category: "CUSTOMER",
    currency: "IRR",
    note: "",
    priorBalance: 0.0,
    totalDebit: 0.0,
    totalCredit: 0.0,
    transactionCount: 0,
    archived: false,
    updatedAtMillis: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleBankCardPayload(uid, senderAccountId, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    workspaceId: "ws_main",
    senderAccountId,
    senderName: "محسن کریمی",
    cardHolderName: "رضا احمدی",
    cardNumber: "6037991122334455",
    bankName: "ملی",
    requiredAmount: 50000000.0,
    currency: "IRR",
    note: "حسابی ڕۆژانە",
    registrationDateMillis: Date.now() - 1000,
    updatedAtMillis: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleTransactionPayload(uid, accountId, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    workspaceId: "ws_abc123",
    accountId: accountId,
    accountName: "محسن کریمی",
    type: "DEBIT",
    txCategory: "GOODS",
    amount: 250000.0,
    currency: "USDT",
    note: "مامەڵەی کاڵا",
    goodsName: "برنج",
    goodsUnit: "KILO",
    goodsQuantity: 10.0,
    goodsUnitPrice: 25000.0,
    fxGroupId: "",
    fxCounterCurrency: "",
    fxRate: 0.0,
    fxCounterAmount: 0.0,
    entryDateMillis: Date.now() - 1000,
    updatedAtMillis: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleVoucherPayload(uid, accountId, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    accountId: accountId,
    accountName: "محسن کریمی",
    depositorAccountId: "acc_dep_1",
    depositorName: "کاروان عەلی",
    bankCardId: "card_1",
    cardHolderName: "رضا احمدی",
    bankTag: "بین بانکی (پایا)",
    receiptCode: "79572272002201933231",
    totalAmount: 69300000.0,
    paidAmount: 69300000.0,
    currency: "IRR",
    status: "APPROVED",
    note: "پسوولەی گالەری",
    entryDateMillis: Date.now() - 1000,
    updatedAtMillis: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleInvoicePayload(uid, accountId, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    invoiceNumber: "INV-1001",
    accountId: accountId,
    accountName: "محسن کریمی",
    invoiceType: "SALE",
    itemsJson: '[{"n":"Item A","q":2,"p":50000}]',
    subtotal: 100000.0,
    discount: 5000.0,
    totalAmount: 95000.0,
    paidAmount: 50000.0,
    currency: "CNY",
    note: "فاکتۆری فرۆشتن",
    entryDateMillis: Date.now() - 1000,
    updatedAtMillis: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bank_cards").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vouchers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bank_cards").doc("c_1").set(sampleBankCardPayload(ALICE_UID, "acc_1"))
  );
});

test("Owner can CRUD accounts, bank_cards, transactions, vouchers, and invoices", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bank_cards").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("vouchers").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get());

  const accountRef = aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1");
  await assertSucceeds(accountRef.set(sampleAccountPayload(ALICE_UID)));
  await assertSucceeds(accountRef.update({ currency: "USDT", priorBalance: 5000000.0, updatedAtMillis: Date.now() - 500, updatedAt: new Date(Date.now() - 500) }));

  const cardRef = aliceDb.collection("users").doc(ALICE_UID).collection("bank_cards").doc("card_1");
  await assertSucceeds(cardRef.set(sampleBankCardPayload(ALICE_UID, "acc_1")));
  await assertSucceeds(cardRef.update({ requiredAmount: 60000000.0, updatedAtMillis: Date.now() - 400, updatedAt: new Date(Date.now() - 400) }));

  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(txRef.set(sampleTransactionPayload(ALICE_UID, "acc_1")));

  const voucherRef = aliceDb.collection("users").doc(ALICE_UID).collection("vouchers").doc("v_1");
  await assertSucceeds(voucherRef.set(sampleVoucherPayload(ALICE_UID, "acc_1")));
  await assertSucceeds(voucherRef.update({ status: "COMPLETED", updatedAtMillis: Date.now() - 300, updatedAt: new Date(Date.now() - 300) }));

  const invoiceRef = aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_1");
  await assertSucceeds(invoiceRef.set(sampleInvoicePayload(ALICE_UID, "acc_1")));

  await assertSucceeds(invoiceRef.delete());
  await assertSucceeds(voucherRef.delete());
  await assertSucceeds(txRef.delete());
  await assertSucceeds(cardRef.delete());
  await assertSucceeds(accountRef.delete());
});

test("Cross-user access and invalid payloads fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("bank_cards").doc("bob_c").set(sampleBankCardPayload(BOB_UID, "bob_acc"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("bank_cards").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("bad_tx").set({
      ...sampleTransactionPayload(ALICE_UID, "acc_1"),
      txCategory: "INVALID_CAT",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("bad_goods_unit").set({
      ...sampleTransactionPayload(ALICE_UID, "acc_1"),
      goodsUnit: "LITER",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("bad_fx_rate").set({
      ...sampleTransactionPayload(ALICE_UID, "acc_1"),
      fxRate: -10,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bank_cards").doc("bad_card").set({
      ...sampleBankCardPayload(ALICE_UID, "acc_1"),
      requiredAmount: -5,
    })
  );
});
