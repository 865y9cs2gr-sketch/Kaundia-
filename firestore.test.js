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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "tanimhayday@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validComplaintPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    ward: "৩",
    village: "পূর্বপাড়া",
    category: "রাস্তা ও যোগাযোগ",
    details: "বাজারের সামনের রাস্তাটি বৃষ্টিতে চলাচলের অযোগ্য হয়ে পড়েছে।",
    privacy: "named",
    reporterName: "আব্দুল করিম",
    reporterPhone: "01700000000",
    status: "পর্যালোচনাধীন",
    displayDate: "২৩/১২/২০২৬",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write complaints or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("complaints").get());
  await assertFails(unauthDb.collection("complaints").doc("AU-123456").set(validComplaintPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("admins").doc(ALICE_UID).get());
});

test("Authenticated citizen can create named & anonymous complaints and query only their own", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Named complaint (matches Kotlin create map with NO 'id' field)
  await assertSucceeds(
    aliceDb.collection("complaints").doc("AU-100001").set(validComplaintPayload(ALICE_UID))
  );

  // Anonymous complaint omits reporterName and reporterPhone
  const anonPayload = validComplaintPayload(ALICE_UID, { privacy: "anonymous" });
  delete anonPayload.reporterName;
  delete anonPayload.reporterPhone;
  await assertSucceeds(
    aliceDb.collection("complaints").doc("AU-100002").set(anonPayload)
  );

  // Filtered owner query succeeds
  await assertSucceeds(
    aliceDb.collection("complaints").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list query denied for non-admin
  await assertFails(aliceDb.collection("complaints").get());
});

test("Citizen cannot spoof owner, add ghost fields, write future timestamps, or include id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Spoofed ownerId
  await assertFails(
    aliceDb.collection("complaints").doc("AU-200001").set(validComplaintPayload(BOB_UID))
  );

  // Ghost / @DocumentId field rejected
  await assertFails(
    aliceDb.collection("complaints").doc("AU-200002").set(validComplaintPayload(ALICE_UID, { id: "AU-200002" }))
  );

  // Status hijacking on create rejected
  await assertFails(
    aliceDb.collection("complaints").doc("AU-200003").set(validComplaintPayload(ALICE_UID, { status: "সমাধান হয়েছে" }))
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("complaints").doc("AU-200004").set(
      validComplaintPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000), updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Invalid ward rejected
  await assertFails(
    aliceDb.collection("complaints").doc("AU-200005").set(validComplaintPayload(ALICE_UID, { ward: "৯৯" }))
  );
});

test("Cross-user PII isolation and status lock enforcement", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("complaints").doc("AU-300001").set(validComplaintPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Alice cannot read, update, or delete Bob's complaint
  await assertFails(aliceDb.collection("complaints").doc("AU-300001").get());
  await assertFails(aliceDb.collection("complaints").doc("AU-300001").update({ details: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("complaints").doc("AU-300001").delete());

  // Bob cannot change his own complaint status
  await assertFails(bobDb.collection("complaints").doc("AU-300001").update({ status: "সমাধান হয়েছে", updatedAt: new Date(Date.now() - 1000) }));

  // Bob can edit details while status is পর্যালোচনাধীন
  await assertSucceeds(bobDb.collection("complaints").doc("AU-300001").update({ details: "আপডেট করা বিবরণ", updatedAt: new Date(Date.now() - 1000) }));

  // Bob can delete his own complaint
  await assertSucceeds(bobDb.collection("complaints").doc("AU-300001").delete());
});

test("Verified email admin can list all complaints and update status; unverified spoof rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("complaints").doc("AU-400001").set(validComplaintPayload(ALICE_UID));
  });

  // Unverified email spoof must fail
  const spoofDb = testEnv.authenticatedContext("spoof_999", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("complaints").get());
  await assertFails(spoofDb.collection("complaints").doc("AU-400001").update({ status: "ব্যবস্থা নেওয়া হচ্ছে", updatedAt: new Date(Date.now() - 1000) }));

  // Verified admin email succeeds
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection("complaints").get());
  await assertSucceeds(
    adminDb.collection("complaints").doc("AU-400001").update({
      status: "ব্যবস্থা নেওয়া হচ্ছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("complaints").doc("AU-400001").update({
      status: "সমাধান হয়েছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot tamper with citizen details or reporterName
  await assertFails(
    adminDb.collection("complaints").doc("AU-400001").update({
      details: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once resolved, citizen cannot edit details anymore
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertFails(
    aliceDb.collection("complaints").doc("AU-400001").update({
      details: "Late edit",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profiles are private and /admins cannot be modified by clients", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ active: true }));
});
