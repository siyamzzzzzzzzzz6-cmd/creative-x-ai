const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";
const ADMIN_EMAIL = "tanvirshorov00@gmail.com";
const ADMIN_UID = "admin_user_1";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(unauthDb.collection("featuredTemplates").get());
});

test("User profile: owner can create with role=creator and update safe fields, but cannot escalate role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Studio",
      email: "alice@example.com",
      role: "creator",
      specialty: "Fashion Design",
      hourlyRate: 45,
      bio: "Streetwear designer",
      skills: ["Apparel", "AI Art"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned admin role on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Hacker",
      email: "hacker@example.com",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Allow safe profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      specialty: "3D Footwear",
      hourlyRate: 60,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Creative projects: owner CRUD works, @DocumentId id key rejected, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Cyberpunk Hoodie",
      studioType: "Fashion",
      category: "Hoodies",
      summary: "Matte obsidian techwear hoodie",
      promptUsed: "Obsidian hoodie with neon red seams",
      tags: ["techwear", "hoodie"],
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field or @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_2").set({
      id: "proj_2",
      userId: ALICE_UID,
      title: "Bad Payload",
      studioType: "Graphic",
      category: "Logo",
      summary: "Test",
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete());
});

test("Prompts, Freelance Gigs (with COMPLETED lock), and Learning Progress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("prompts").doc("prm_1").set({
      userId: ALICE_UID,
      title: "Streetwear Lookbook",
      category: "Fashion",
      promptText: "Editorial lookbook shot of oversized crimson techwear jacket",
      style: "Editorial",
      favorite: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("freelanceGigs").doc("gig_1").set({
      userId: ALICE_UID,
      title: "Brand Kit & Logo",
      clientName: "Apex Studio",
      serviceType: "Brand Identity",
      status: "IN_PROGRESS",
      deadlineLabel: "Dec 20, 2026",
      budgetUsd: 850,
      notes: "Deliver SVG and PNG pack",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Transition to COMPLETED succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("freelanceGigs").doc("gig_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Terminal state lock: non-admin cannot mutate COMPLETED gig
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("freelanceGigs").doc("gig_1").update({
      budgetUsd: 9999,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("learningProgress").doc("mod_fashion").set({
      userId: ALICE_UID,
      moduleTitle: "Fashion Design Basics",
      category: "Fashion",
      completedLessons: 2,
      totalLessons: 5,
      practiceSubmitted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin RBAC: Email spoofing rejected, verified admin succeeds, regular user cannot write admin collections", async () => {
  const spoofedDb = testEnv.authenticatedContext(BOB_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Spoofed unverified email rejected
  await assertFails(
    spoofedDb.collection("announcements").doc("ann_1").set({
      title: "Spoof",
      message: "Fake admin",
      category: "System",
      active: true,
      createdBy: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user rejected
  await assertFails(
    aliceDb.collection("featuredTemplates").doc("tpl_1").set({
      title: "Unauthorized",
      studioType: "Graphic",
      category: "Poster",
      promptTemplate: "Test",
      badge: "New",
      active: true,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "Studio v1 Live",
      message: "All 12 AI creative studios are ready.",
      category: "Release",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("platformConfig").doc("global").set({
      maintenanceMode: false,
      defaultTextModel: "gemini-4-hydrogen",
      defaultImageModel: "gemini-nano-banana-2.1",
      announcementBanner: "Welcome to Creative X AI",
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in regular user can read published announcements
  await assertSucceeds(aliceDb.collection("announcements").get());
  await assertSucceeds(aliceDb.collection("platformConfig").doc("global").get());
});
