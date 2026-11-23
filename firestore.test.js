const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_tenant_101";
const BOB_UID = "bob_tenant_202";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

// --- 1. TENANT PROFILE TESTS ---

test("Unauthenticated user cannot read or write tenant profile or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dues").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("complaints").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notice_requests")
      .get()
  );
});

test("Owner can create and update TenantProfile; ghost fields and cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Aarav Sharma",
      email: "aarav@example.com",
      phone: "+91 9876543210",
      propertyName: "HoHo Residency Block A",
      roomNumber: "204",
      bedLabel: "Bed B",
      sharingType: "DOUBLE",
      monthlyRent: 9500,
      securityDeposit: 19000,
      rentDueDay: 5,
      noticePeriodDays: 30,
      moveInDate: "2026-06-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roomNumber: "305",
      monthlyRent: 10500,
      updatedAt: pastDate(1000),
    })
  );

  // Shadow/ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read & write rejected (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      roomNumber: "999",
      updatedAt: pastDate(500),
    })
  );
});

// --- 2. TENANT DUES TESTS ---

test("Owner can create pending due, pay it (terminal lock), and list dues; paid due cannot be altered or deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // List on empty subcollection succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dues").get()
  );

  // Create PENDING due (matches Kotlin TenantRepository.addDue)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_nov").set({
      userId: ALICE_UID,
      billingMonth: "November 2026",
      category: "RENT",
      amount: 9500,
      lateFee: 0,
      dueDate: "2026-11-05",
      status: "PENDING",
      notes: "Monthly room rent",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot create a due with extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_bad").set({
      id: "due_bad",
      userId: ALICE_UID,
      billingMonth: "December 2026",
      category: "RENT",
      amount: 9500,
      lateFee: 0,
      dueDate: "2026-12-05",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot create future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_future").set({
      userId: ALICE_UID,
      billingMonth: "December 2026",
      category: "RENT",
      amount: 9500,
      lateFee: 0,
      dueDate: "2026-12-05",
      status: "PENDING",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Pay due (Action 1: transitions PENDING -> PAID)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_nov").update({
      status: "PAID",
      paymentMethod: "UPI",
      transactionRef: "UTR432198765432",
      receiptNumber: "HOHO-202611-4821",
      notes: "Paid via GPay",
      paidAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Terminal lock: PAID due cannot be mutated or deleted
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_nov").update({
      amount: 100,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_nov").delete()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_nov").get()
  );
});

// --- 3. TENANT COMPLAINTS TESTS ---

test("Owner can raise, follow up, and resolve complaint; terminal lock and cross-user isolation enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("complaints").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("complaints")
      .doc("cmp_1")
      .set({
        userId: ALICE_UID,
        ticketNumber: "CMP-202611-1024",
        category: "PLUMBING",
        priority: "HIGH",
        title: "Bathroom tap leaking continuously",
        description: "The cold water tap in attached bathroom has been dripping since morning.",
        roomLocation: "Room 204 • Bed B",
        preferredSlot: "Evening 4PM-8PM",
        status: "OPEN",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Action 1: Add follow-up note
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("complaints")
      .doc("cmp_1")
      .update({
        tenantFollowUp: "Plumber scheduled for 5 PM today",
        priority: "URGENT",
        updatedAt: pastDate(1500),
      })
  );

  // Action 2: Resolve complaint
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("complaints")
      .doc("cmp_1")
      .update({
        status: "RESOLVED",
        tenantFollowUp: "Tap washer replaced and fixed.",
        updatedAt: pastDate(1000),
      })
  );

  // Terminal state lock: cannot edit after RESOLVED
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("complaints")
      .doc("cmp_1")
      .update({
        status: "OPEN",
        updatedAt: pastDate(500),
      })
  );

  // Cross-user read rejected
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("complaints")
      .doc("cmp_1")
      .get()
  );
});

// --- 4. NOTICE PERIOD REQUEST TESTS ---

test("Owner can submit notice request, update checkout checklist, and withdraw; terminal lock enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notice_requests").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notice_requests")
      .doc("ntc_1")
      .set({
        userId: ALICE_UID,
        requestNumber: "NTC-202611-889",
        requestedDate: "2026-11-22",
        moveOutDate: "2026-12-22",
        noticeDays: 30,
        reasonCategory: "JOB_RELOCATION",
        reasonDetails: "Relocating to Pune office next month.",
        refundUpiOrBank: "aarav@okhdfcbank",
        estimatedDeposit: 19000,
        pendingDuesAtRequest: 0,
        status: "SUBMITTED",
        checklistKeysDone: false,
        checklistDuesDone: true,
        checklistMeterDone: false,
        checklistInspectionDone: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Action 1: Update checklist
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notice_requests")
      .doc("ntc_1")
      .update({
        checklistKeysDone: true,
        checklistInspectionDone: true,
        updatedAt: pastDate(1500),
      })
  );

  // Action 2: Withdraw notice
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notice_requests")
      .doc("ntc_1")
      .update({
        status: "WITHDRAWN",
        updatedAt: pastDate(1000),
      })
  );

  // Terminal state lock: cannot re-submit or modify after WITHDRAWN
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notice_requests")
      .doc("ntc_1")
      .update({
        checklistMeterDone: true,
        updatedAt: pastDate(500),
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notice_requests").get()
  );
});

// --- 5. ONBOARDING APPLICATION TESTS ---

test("Owner can submit, edit, and withdraw onboarding application; house rules consent and terminal lock enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .get()
  );

  // Reject submission without agreeing to house rules
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_no_rules")
      .set({
        userId: ALICE_UID,
        applicationNumber: "APP-202611-1111",
        fullName: "Aarav Sharma",
        email: "aarav@example.com",
        phone: "+91 9876543210",
        occupationOrCollege: "Software Engineer",
        idProofType: "AADHAAR",
        idProofNumber: "XXXX-XXXX-4321",
        emergencyContactName: "Rajesh Sharma",
        emergencyRelation: "PARENT",
        emergencyContactPhone: "+91 9811122233",
        permanentAddress: "42 MG Road, Jaipur, Rajasthan",
        propertyName: "HoHo PG Home Hostel",
        sharingType: "DOUBLE",
        moveInDate: "2026-12-01",
        foodPreference: "VEG",
        monthlyRent: 9500,
        securityDeposit: 19000,
        agreedToHouseRules: false,
        status: "SUBMITTED",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid create payload (matches Kotlin TenantRepository.submitOnboardingApplication)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .set({
        userId: ALICE_UID,
        applicationNumber: "APP-202611-4812",
        fullName: "Aarav Sharma",
        email: "aarav@example.com",
        phone: "+91 9876543210",
        dateOfBirth: "2000-05-14",
        occupationOrCollege: "Software Engineer at Infosys",
        idProofType: "AADHAAR",
        idProofNumber: "XXXX-XXXX-4321",
        emergencyContactName: "Rajesh Sharma",
        emergencyRelation: "PARENT",
        emergencyContactPhone: "+91 9811122233",
        permanentAddress: "42 MG Road, Jaipur, Rajasthan",
        propertyName: "HoHo PG Home Hostel",
        sharingType: "DOUBLE",
        preferredRoom: "204 • Bed B",
        moveInDate: "2026-12-01",
        foodPreference: "VEG",
        monthlyRent: 9500,
        securityDeposit: 19000,
        agreedToHouseRules: true,
        status: "SUBMITTED",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Action 1: Edit submitted onboarding details
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .update({
        foodPreference: "EGGITARIAN",
        preferredRoom: "305 • Bed A",
        updatedAt: pastDate(1500),
      })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .update({
        approvedByWarden: true,
        updatedAt: pastDate(1200),
      })
  );

  // Action 2: Withdraw application
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .update({
        status: "WITHDRAWN",
        updatedAt: pastDate(1000),
      })
  );

  // Terminal state lock after WITHDRAWN
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .update({
        foodPreference: "VEG",
        updatedAt: pastDate(500),
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("onboarding_applications")
      .doc("app_1")
      .get()
  );
});

