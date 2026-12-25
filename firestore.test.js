const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "aadamuhamza0391@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserPayload(uid) {
  const ts = pastTime(5000);
  return {
    userId: uid,
    uniqueCode: "HP-10293",
    username: "player_one",
    displayName: "Player One",
    email: "player@example.com",
    role: "USER",
    status: "ACTIVE",
    xp: 0,
    level: 1,
    totalPoints: 0,
    dailyPoints: 0,
    weeklyPoints: 0,
    gamesPlayed: 0,
    lessonsCompleted: 0,
    streakDays: 1,
    soundEnabled: true,
    privacyAccepted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("leaderboard").get());
  await assertFails(unauth.collection("games").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("User profile: owner can register with USER role, cannot self-assign ADMIN or read others", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject self-assigned ADMIN role
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), role: "ADMIN" })
  );

  // Reject ghost field / @DocumentId id injection
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), id: BOB_UID })
  );

  // Cross-user PII read and list denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Owner can update allowed gameplay fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      totalPoints: 450,
      dailyPoints: 450,
      weeklyPoints: 450,
      gamesPlayed: 1,
      updatedAt: pastTime(1000),
    })
  );

  // Owner cannot elevate own role or reactivate suspended status
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ role: "ADMIN", updatedAt: pastTime(1000) })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ status: "SUSPENDED", updatedAt: pastTime(1000) })
  );
});

test("Admin RBAC: verified admin email can list users, suspend accounts, and manage content", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
  });

  // Spoofed unverified admin email MUST fail
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdmin.collection("users").get());

  // Verified admin succeeds
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(admin.collection("users").get());
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).update({ status: "SUSPENDED", updatedAt: pastTime(1000) })
  );

  // Suspended user can no longer update their own profile
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ username: "hacker", updatedAt: pastTime(500) })
  );

  // Regular user cannot create games, lessons, announcements, or settings
  await assertFails(
    alice.collection("announcements").doc("ann_1").set({
      title: "Fake News",
      message: "Regular users cannot post",
      category: "NEWS",
      pinned: true,
      authorName: "Alice",
      createdAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );

  // Admin can create announcements, lessons, competitions, and settings
  await assertSucceeds(
    admin.collection("announcements").doc("ann_1").set({
      title: "Season 1 Live",
      message: "Compete in the weekly leaderboard now!",
      category: "EVENT",
      pinned: true,
      authorName: "HAMZYORN TECH",
      createdAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    admin.collection("settings").doc("platform").set({
      welcomeMessage: "Welcome to Hamzyorn Play",
      dailyChallengeGameKey: "math_challenge",
      dailyChallengeBonusXp: 150,
      maintenanceMode: false,
      supportEmail: "support@hamzyorn.tech",
      updatedAt: pastTime(1000),
    })
  );

  // Verify idempotent create + partial update (preserving createdAt) on quiz_questions, competitions, and announcements
  const qTs = pastTime(5000);
  await assertSucceeds(
    admin.collection("quiz_questions").doc("q_gk_1").set({
      subject: "General Knowledge",
      category: "general_knowledge",
      prompt: "Which continent has the largest number of sovereign countries?",
      options: ["Asia", "Africa", "Europe", "South America"],
      correctIndex: 1,
      explanation: "Africa has 54 recognized sovereign nations.",
      difficulty: "EASY",
      createdAt: qTs,
      updatedAt: qTs,
    })
  );
  await assertSucceeds(
    admin.collection("quiz_questions").doc("q_gk_1").update({
      prompt: "Which continent has the largest number of sovereign countries?",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    admin.collection("quiz_questions").doc("q_gk_1").set({
      subject: "General Knowledge",
      category: "general_knowledge",
      prompt: "Which continent has the largest number of sovereign countries?",
      options: ["Asia", "Africa", "Europe", "South America"],
      correctIndex: 1,
      explanation: "Africa has 54 recognized sovereign nations.",
      difficulty: "EASY",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
});

test("Scores, progress, leaderboard, feedback, and activity logs enforce isolation and parity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);

  // Score creation & immutability
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("scores").doc("s1").set({
      userId: ALICE_UID,
      gameKey: "math_challenge",
      gameTitle: "Mathematics Challenge",
      difficulty: "MEDIUM",
      score: 180,
      pointsEarned: 270,
      xpEarned: 60,
      durationSeconds: 45,
      createdAt: ts,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("scores").doc("s1").update({ score: 999 })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("scores").get()
  );

  // Leaderboard non-PII write by owner, read by others
  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_gamer",
      displayName: "Alice",
      xp: 60,
      level: 1,
      totalPoints: 270,
      dailyPoints: 270,
      weeklyPoints: 270,
      gamesPlayed: 1,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bob.collection("leaderboard").get());
  await assertFails(
    bob.collection("leaderboard").doc(ALICE_UID).update({ totalPoints: 0, updatedAt: ts })
  );

  // Feedback scoped query succeeds; unfiltered query denied for non-admin
  await assertSucceeds(
    alice.collection("feedback").doc("fb_1").set({
      userId: ALICE_UID,
      username: "alice_gamer",
      category: "FEEDBACK",
      message: "Love the electric blue interface!",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(alice.collection("feedback").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("feedback").get());
  await assertSucceeds(admin.collection("feedback").get());
  await assertSucceeds(
    admin.collection("feedback").doc("fb_1").update({ status: "RESOLVED", updatedAt: pastTime(500) })
  );

  // Activity log filtered vs unfiltered
  await assertSucceeds(
    alice.collection("activity_logs").doc("log_1").set({
      userId: ALICE_UID,
      username: "alice_gamer",
      eventType: "GAME_COMPLETE",
      detail: "Completed Math Challenge",
      createdAt: ts,
    })
  );
  await assertSucceeds(alice.collection("activity_logs").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("activity_logs").get());
  await assertSucceeds(admin.collection("activity_logs").get());
});

test("Starter catalog batch sync succeeds for verified admin, denies non-admin, and preserves existing records", async () => {
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastTime(2000);

  // Non-admin batch write to catalog collections must fail
  const deniedBatch = alice.batch();
  deniedBatch.set(alice.collection("games").doc("math_challenge"), {
    gameKey: "math_challenge",
    title: "Mathematics Challenge",
    subtitle: "Solve rapid arithmetic & algebra drills",
    category: "Math",
    instructions: "Answer as many math equations as possible before the timer runs out.",
    featured: true,
    active: true,
    hasTimer: true,
    orderIndex: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(deniedBatch.commit());

  // Verified admin atomic batch write across all 6 catalog collections succeeds
  const batch = admin.batch();
  batch.set(admin.collection("games").doc("math_challenge"), {
    gameKey: "math_challenge",
    title: "Mathematics Challenge",
    subtitle: "Solve rapid arithmetic & algebra drills",
    category: "Math",
    instructions: "Answer as many math equations as possible before the timer runs out.",
    featured: true,
    active: true,
    hasTimer: true,
    orderIndex: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(admin.collection("lessons").doc("lesson_math_1"), {
    subject: "Mathematics",
    title: "Mastering Order of Operations (PEMDAS)",
    summary: "Evaluate multi-step expressions accurately every time.",
    content: "Follow parentheses, exponents, multiplication/division, addition/subtraction.",
    practicePrompt: "What is 8 + 2 * (7 - 4)?",
    practiceAnswer: "14",
    explanation: "Compute (7 - 4) = 3, then 2 * 3 = 6, then 8 + 6 = 14.",
    difficulty: "BEGINNER",
    durationMinutes: 6,
    xpReward: 50,
    published: true,
    orderIndex: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(admin.collection("quiz_questions").doc("q_gk_1"), {
    subject: "General Knowledge",
    category: "general_knowledge",
    prompt: "Which continent has the largest number of sovereign countries?",
    options: ["Asia", "Africa", "Europe", "South America"],
    correctIndex: 1,
    explanation: "Africa has 54 recognized sovereign nations.",
    difficulty: "EASY",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(admin.collection("competitions").doc("comp_daily_math"), {
    title: "Daily Speed Math Sprint",
    description: "Score 100+ points in Mathematics Challenge to claim today's bonus.",
    gameKey: "math_challenge",
    targetScore: 100,
    xpReward: 150,
    period: "DAILY",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(admin.collection("announcements").doc("ann_welcome"), {
    title: "Welcome to Hamzyorn Play",
    message: "Play 10 skill-building games and master 8 educational subjects.",
    category: "NEWS",
    pinned: true,
    authorName: "HAMZYORN TECH",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(admin.collection("settings").doc("platform"), {
    welcomeMessage: "Play. Learn. Compete. Master every challenge.",
    dailyChallengeGameKey: "math_challenge",
    dailyChallengeBonusXp: 120,
    maintenanceMode: false,
    supportEmail: "support@hamzyorntech.com",
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Admin can log ADMIN_SYNC activity entry
  await assertSucceeds(
    admin.collection("activity_logs").doc("sync_1").set({
      userId: ADMIN_UID,
      username: "admin",
      eventType: "ADMIN_SYNC",
      detail: "Synced 6 starter catalog records (0 preserved)",
      createdAt: ts,
    })
  );

  // Admin can list all catalog collections (used to deduplicate before writing)
  await assertSucceeds(admin.collection("games").get());
  await assertSucceeds(admin.collection("lessons").get());
  await assertSucceeds(admin.collection("quiz_questions").get());
  await assertSucceeds(admin.collection("competitions").get());
  await assertSucceeds(admin.collection("announcements").get());
  await assertSucceeds(admin.collection("settings").doc("platform").get());

  // Owner lesson-completion leaderboard upsert (.set) succeeds even when doc does not yet exist
  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_gamer",
      displayName: "Alice",
      photoUrl: "",
      xp: 50,
      level: 1,
      totalPoints: 100,
      dailyPoints: 100,
      weeklyPoints: 100,
      gamesPlayed: 0,
      updatedAt: ts,
    })
  );
});

test("Account deletion: owners can delete their own records and toggle consent, cannot delete others", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      privacyAccepted: false,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "player_one",
      displayName: "Player One",
      photoUrl: "",
      xp: 0,
      level: 1,
      totalPoints: 0,
      dailyPoints: 0,
      weeklyPoints: 0,
      gamesPlayed: 0,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("feedback").doc("fb_del_1").set({
      userId: ALICE_UID,
      username: "player_one",
      category: "FEEDBACK",
      message: "Great educational games!",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("activity_logs").doc("log_del_1").set({
      userId: ALICE_UID,
      username: "player_one",
      eventType: "SIGN_IN",
      detail: "Signed in",
      createdAt: ts,
    })
  );

  // Cross-user deletion must be denied
  await assertFails(bob.collection("feedback").doc("fb_del_1").delete());
  await assertFails(bob.collection("activity_logs").doc("log_del_1").delete());
  await assertFails(bob.collection("leaderboard").doc(ALICE_UID).delete());
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());

  // Owner can delete their own feedback, activity logs, leaderboard, and profile
  await assertSucceeds(alice.collection("feedback").doc("fb_del_1").delete());
  await assertSucceeds(alice.collection("activity_logs").doc("log_del_1").delete());
  await assertSucceeds(alice.collection("leaderboard").doc(ALICE_UID).delete());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).delete());
});

test("The Vault: enforces 18+, approval, rejection, revocation, and strict catalogue isolation", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);
  const currentYear = new Date().getUTCFullYear();

  const validVideoItem = {
    title: "Exclusive Architecture Session",
    description: "Licensed members-only video walkthrough.",
    category: "Sessions",
    durationMinutes: 18,
    thumbnailUrl: "https://example.com/thumb.jpg",
    videoUrl: "https://player.vimeo.com/video/123456789",
    ageRating: "PG-13",
    published: true,
    licenseConfirmed: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // 1. Admin creates a licensed Vault video item; non-admin cannot
  await assertFails(alice.collection("vault_items").doc("vid_1").set(validVideoItem));
  await assertFails(
    admin.collection("vault_items").doc("vid_bad_url").set({
      ...validVideoItem,
      videoUrl: "javascript:alert(1)",
    })
  );
  await assertFails(
    admin.collection("vault_items").doc("vid_unlicensed").set({
      ...validVideoItem,
      licenseConfirmed: false,
    })
  );
  await assertSucceeds(admin.collection("vault_items").doc("vid_1").set(validVideoItem));
  await assertSucceeds(
    admin.collection("vault_items").doc("vid_draft").set({
      ...validVideoItem,
      published: false,
    })
  );

  // 2. Unauthenticated and unapproved users CANNOT read Vault catalogue
  await assertFails(unauth.collection("vault_items").doc("vid_1").get());
  await assertFails(alice.collection("vault_items").doc("vid_1").get());
  await assertFails(
    alice.collection("vault_items").where("published", "==", true).get()
  );

  // 3. Underage user (born 12 years ago) CANNOT submit a Vault request
  await assertFails(
    alice.collection("vault_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "PENDING",
      adultConfirmed: true,
      birthYear: currentYear - 12,
      note: "Please grant access",
      requestedAt: ts,
      updatedAt: ts,
    })
  );

  // 4. Adult user cannot self-approve, must submit PENDING
  await assertFails(
    alice.collection("vault_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "APPROVED",
      adultConfirmed: true,
      birthYear: 1995,
      note: "Trying to bypass",
      requestedAt: ts,
      updatedAt: ts,
    })
  );

  // 5. Valid adult request succeeds; cannot list other requests or self-create vault_members
  await assertSucceeds(
    alice.collection("vault_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "PENDING",
      adultConfirmed: true,
      birthYear: 1995,
      note: "Excited to join The Vault",
      requestedAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(alice.collection("vault_requests").get());
  await assertFails(bob.collection("vault_requests").doc(ALICE_UID).get());
  await assertFails(
    alice.collection("vault_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "ACTIVE",
      approvedBy: ALICE_UID,
      approvedAt: ts,
      updatedAt: ts,
    })
  );

  // 6. Pending user still CANNOT read vault_items
  await assertFails(alice.collection("vault_items").doc("vid_1").get());

  // 7. Admin approves Alice -> Alice can read published items ONLY (not drafts)
  await assertSucceeds(
    admin.collection("vault_requests").doc(ALICE_UID).update({
      status: "APPROVED",
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: pastTime(1000),
      adminNote: "Approved",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    admin.collection("vault_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      status: "ACTIVE",
      approvedBy: ADMIN_EMAIL,
      approvedAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(alice.collection("vault_items").doc("vid_1").get());
  await assertSucceeds(
    alice.collection("vault_items").where("published", "==", true).get()
  );
  await assertFails(alice.collection("vault_items").doc("vid_draft").get());

  // Non-member Bob still denied
  await assertFails(bob.collection("vault_items").doc("vid_1").get());

  // 8. Admin rejects Bob's request -> Bob denied and cannot self-approve
  await assertSucceeds(
    bob.collection("vault_requests").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      status: "PENDING",
      adultConfirmed: true,
      birthYear: 1998,
      note: "Requesting access",
      requestedAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    admin.collection("vault_requests").doc(BOB_UID).update({
      status: "REJECTED",
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: pastTime(900),
      adminNote: "Not approved",
      updatedAt: pastTime(900),
    })
  );
  await assertFails(bob.collection("vault_items").doc("vid_1").get());
  await assertFails(
    bob.collection("vault_requests").doc(BOB_UID).update({
      status: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // 9. Admin revokes Alice -> Alice IMMEDIATELY loses access to vault_items
  await assertSucceeds(
    admin.collection("vault_members").doc(ALICE_UID).update({
      status: "REVOKED",
      revokedBy: ADMIN_EMAIL,
      revokedAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    admin.collection("vault_requests").doc(ALICE_UID).update({
      status: "REVOKED",
      reviewedBy: ADMIN_EMAIL,
      reviewedAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertFails(alice.collection("vault_items").doc("vid_1").get());
  await assertFails(
    alice.collection("vault_items").where("published", "==", true).get()
  );

  // 10. Vault audit logs: owner can write REQUESTED/VIEWED/SIGNED_OUT, cannot spoof APPROVED or read logs
  await assertFails(
    alice.collection("vault_logs").doc("vl_spoof").set({
      userId: ALICE_UID,
      username: "Alice",
      eventType: "APPROVED",
      detail: "Self approved",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("vault_logs").doc("vl_req").set({
      userId: ALICE_UID,
      username: "Alice",
      eventType: "REQUESTED",
      detail: "Requested access to The Vault",
      createdAt: ts,
    })
  );
  await assertFails(alice.collection("vault_logs").get());
  await assertSucceeds(admin.collection("vault_logs").get());
});

test("Current Affairs Challenge: enforces admin-only CRUD, verified metadata, and published-only player reads", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(3000);

  const validQuestion = {
    prompt: "In which year did Nigeria gain independence from Britain?",
    options: ["1957", "1960", "1963", "1966"],
    correctIndex: 1,
    explanation: "Nigeria gained independence on October 1, 1960.",
    category: "Nigerian Current Affairs",
    subCategory: "Geography and history",
    difficulty: "EASY",
    timeSensitive: false,
    publicationDate: "1960-10-01",
    lastVerifiedDate: "2026-12-24",
    sourceName: "Federal Ministry of Information",
    sourceUrl: "https://fmino.gov.ng",
    published: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Non-admin and unauth cannot create/edit/delete
  await assertFails(unauth.collection("current_affairs_questions").doc("ca_1").set(validQuestion));
  await assertFails(alice.collection("current_affairs_questions").doc("ca_1").set(validQuestion));

  // Admin validation guards
  await assertFails(
    admin.collection("current_affairs_questions").doc("ca_bad_url").set({
      ...validQuestion,
      sourceUrl: "http://insecure.example.com",
    })
  );
  await assertFails(
    admin.collection("current_affairs_questions").doc("ca_bad_opts").set({
      ...validQuestion,
      options: ["1957", "1960"],
    })
  );
  await assertFails(
    admin.collection("current_affairs_questions").doc("ca_bad_date").set({
      ...validQuestion,
      publicationDate: "10/01/1960",
    })
  );
  await assertFails(
    admin.collection("current_affairs_questions").doc("ca_bad_cat").set({
      ...validQuestion,
      category: "Other Category",
    })
  );

  // Admin creates published + unpublished draft
  await assertSucceeds(admin.collection("current_affairs_questions").doc("ca_pub").set(validQuestion));
  await assertSucceeds(
    admin.collection("current_affairs_questions").doc("ca_draft").set({
      ...validQuestion,
      prompt: "Which UN organ focuses on international peace and security?",
      category: "World Current Affairs",
      subCategory: "World leaders and institutions",
      sourceName: "United Nations",
      sourceUrl: "https://www.un.org",
      published: false,
    })
  );

  // Unauth cannot read anything
  await assertFails(unauth.collection("current_affairs_questions").doc("ca_pub").get());
  await assertFails(unauth.collection("current_affairs_questions").where("published", "==", true).get());

  // Signed-in player can read published only; cannot read draft or list unfiltered
  await assertSucceeds(alice.collection("current_affairs_questions").doc("ca_pub").get());
  await assertSucceeds(alice.collection("current_affairs_questions").where("published", "==", true).get());
  await assertFails(alice.collection("current_affairs_questions").doc("ca_draft").get());
  await assertFails(alice.collection("current_affairs_questions").get());

  // Admin can list all, update (preserving createdAt), and delete
  await assertSucceeds(admin.collection("current_affairs_questions").get());
  await assertSucceeds(
    admin.collection("current_affairs_questions").doc("ca_draft").update({
      published: true,
      lastVerifiedDate: "2026-12-24",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(alice.collection("current_affairs_questions").doc("ca_pub").update({ published: false, updatedAt: pastTime(500) }));
  await assertFails(alice.collection("current_affairs_questions").doc("ca_pub").delete());
  await assertSucceeds(admin.collection("current_affairs_questions").doc("ca_draft").delete());
});




