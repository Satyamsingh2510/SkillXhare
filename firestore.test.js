const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_aarav";
const TEACHER_UID = "teacher_priya";
const OTHER_TEACHER_UID = "teacher_rohan";
const SHARER_UID = "sharer_kabir";
const PEER_SHARER_UID = "sharer_neha";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function userDoc(userId, role, handle, fullName = "SkillShare User") {
  const now = pastTimestamp();
  return {
    userId,
    fullName,
    handle,
    role,
    primaryDivision: role === "SKILL_SHARER" ? "SKILL_SHARE" : "HOME_TUTORING",
    specialty: "Demo specialty",
    bio: "Short biography",
    avatarColorIndex: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function listingDoc(ownerId, ownerRole, division, title = "Mechanics Lab") {
  const now = pastTimestamp();
  return {
    ownerId,
    ownerName: "Host User",
    ownerRole,
    ownerAvatarColorIndex: 1,
    division,
    title,
    category: division === "HOME_TUTORING" ? "Physics" : "Music",
    description: "Clear hands-on tutoring session tailored to your goals.",
    level: "Intermediate",
    format: division === "HOME_TUTORING" ? "Home Visit" : "Local Studio",
    durationLabel: "60 min",
    feeLabel: division === "HOME_TUTORING" ? "$18 / hr" : "Skill Swap",
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function sessionDoc(listingId, hostId, requesterId, division, status = "PENDING") {
  const now = pastTimestamp();
  return {
    listingId,
    listingTitle: "Mechanics Lab",
    listingCategory: division === "HOME_TUTORING" ? "Physics" : "Music",
    hostId,
    hostName: "Host User",
    hostAvatarColorIndex: 1,
    requesterId,
    requesterName: "Learner User",
    requesterAvatarColorIndex: 0,
    memberUids: [hostId, requesterId],
    division,
    preferredSlot: "Sat, 10:30 AM",
    message: "Looking forward to our session!",
    status,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
  await assertFails(db.collection("listings").where("active", "==", true).get());
  await assertFails(db.collection("sessions").where("memberUids", "array-contains", STUDENT_UID).get());
  await assertFails(
    db.collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m"))
  );
});

test("User profile enforces strict privacy, schema, and immutable role", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();

  // Valid onboarding create (no extra `id` field)
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m", "Aarav Mehta"))
  );

  // Reject ghost field / @DocumentId `id`
  await assertFails(
    teacherDb.collection("users").doc(TEACHER_UID).set({
      ...userDoc(TEACHER_UID, "TEACHER", "priya.nair"),
      id: TEACHER_UID,
    })
  );

  // Cross-user profile read denied
  await assertFails(teacherDb.collection("users").doc(STUDENT_UID).get());

  // Role escalation denied on update
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "TEACHER",
      updatedAt: pastTimestamp(500),
    })
  );

  // Valid non-role partial update succeeds
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      specialty: "Grade 12 Physics",
      updatedAt: pastTimestamp(500),
    })
  );
});

test("Listing creation enforces RBAC role-to-division lock and ownership", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m"));
    await adminDb.collection("users").doc(TEACHER_UID).set(userDoc(TEACHER_UID, "TEACHER", "priya.nair"));
    await adminDb.collection("users").doc(OTHER_TEACHER_UID).set(userDoc(OTHER_TEACHER_UID, "TEACHER", "rohan.v"));
    await adminDb.collection("users").doc(SHARER_UID).set(userDoc(SHARER_UID, "SKILL_SHARER", "kabir.r"));
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const otherTeacherDb = testEnv.authenticatedContext(OTHER_TEACHER_UID).firestore();
  const sharerDb = testEnv.authenticatedContext(SHARER_UID).firestore();

  // Student denied in both divisions
  await assertFails(
    studentDb.collection("listings").doc("l_student").set(listingDoc(STUDENT_UID, "TEACHER", "HOME_TUTORING"))
  );

  // Teacher denied in SKILL_SHARE
  await assertFails(
    teacherDb.collection("listings").doc("l_bad_t").set(listingDoc(TEACHER_UID, "TEACHER", "SKILL_SHARE"))
  );

  // Skill-Sharer denied in HOME_TUTORING
  await assertFails(
    sharerDb.collection("listings").doc("l_bad_s").set(listingDoc(SHARER_UID, "SKILL_SHARER", "HOME_TUTORING"))
  );

  // Teacher succeeds in HOME_TUTORING
  await assertSucceeds(
    teacherDb.collection("listings").doc("l_phys").set(listingDoc(TEACHER_UID, "TEACHER", "HOME_TUTORING"))
  );

  // Skill-Sharer succeeds in SKILL_SHARE
  await assertSucceeds(
    sharerDb.collection("listings").doc("l_guitar").set(listingDoc(SHARER_UID, "SKILL_SHARER", "SKILL_SHARE", "Acoustic Guitar"))
  );

  // Another Teacher cannot update or delete Priya's listing
  await assertFails(
    otherTeacherDb.collection("listings").doc("l_phys").update({
      title: "Hijacked Lesson",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(otherTeacherDb.collection("listings").doc("l_phys").delete());

  // Aligned catalog query succeeds; unfiltered query fails
  await assertSucceeds(
    studentDb.collection("listings").where("division", "==", "HOME_TUTORING").where("active", "==", true).get()
  );
  await assertFails(studentDb.collection("listings").get());
});

test("Session booking, lifecycle transitions, terminal locking, and role-based notes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m"));
    await adminDb.collection("users").doc(TEACHER_UID).set(userDoc(TEACHER_UID, "TEACHER", "priya.nair"));
    await adminDb.collection("users").doc(OTHER_TEACHER_UID).set(userDoc(OTHER_TEACHER_UID, "TEACHER", "rohan.v"));
    await adminDb.collection("users").doc(SHARER_UID).set(userDoc(SHARER_UID, "SKILL_SHARER", "kabir.r"));
    await adminDb.collection("users").doc(PEER_SHARER_UID).set(userDoc(PEER_SHARER_UID, "SKILL_SHARER", "neha.j"));
    await adminDb.collection("listings").doc("l_phys").set(listingDoc(TEACHER_UID, "TEACHER", "HOME_TUTORING"));
    await adminDb.collection("listings").doc("l_guitar").set(listingDoc(SHARER_UID, "SKILL_SHARER", "SKILL_SHARE", "Guitar"));
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const otherTeacherDb = testEnv.authenticatedContext(OTHER_TEACHER_UID).firestore();
  const sharerDb = testEnv.authenticatedContext(SHARER_UID).firestore();
  const peerDb = testEnv.authenticatedContext(PEER_SHARER_UID).firestore();

  // Teacher cannot book academic lesson as a student
  await assertFails(
    otherTeacherDb.collection("sessions").doc("s_bad1").set(sessionDoc("l_phys", TEACHER_UID, OTHER_TEACHER_UID, "HOME_TUTORING"))
  );

  // Skill-Sharer cannot book academic Home Tutoring
  await assertFails(
    sharerDb.collection("sessions").doc("s_bad2").set(sessionDoc("l_phys", TEACHER_UID, SHARER_UID, "HOME_TUTORING"))
  );

  // Peer Skill-Sharer CAN book another Skill-Sharer's workshop
  await assertSucceeds(
    peerDb.collection("sessions").doc("s_peer").set(sessionDoc("l_guitar", SHARER_UID, PEER_SHARER_UID, "SKILL_SHARE"))
  );

  // Student CAN book Home Tutoring
  await assertSucceeds(
    studentDb.collection("sessions").doc("s_phys").set(sessionDoc("l_phys", TEACHER_UID, STUDENT_UID, "HOME_TUTORING"))
  );

  // Non-participant cannot read session or list unfiltered
  await assertFails(otherTeacherDb.collection("sessions").doc("s_phys").get());
  await assertFails(studentDb.collection("sessions").get());
  await assertSucceeds(
    studentDb.collection("sessions").where("memberUids", "array-contains", STUDENT_UID).get()
  );

  // Student cannot accept own request
  await assertFails(
    studentDb.collection("sessions").doc("s_phys").update({
      status: "ACCEPTED",
      updatedAt: pastTimestamp(500),
    })
  );

  // Host (Teacher) accepts then completes
  await assertSucceeds(
    teacherDb.collection("sessions").doc("s_phys").update({
      status: "ACCEPTED",
      updatedAt: pastTimestamp(500),
    })
  );
  await assertSucceeds(
    teacherDb.collection("sessions").doc("s_phys").update({
      status: "COMPLETED",
      updatedAt: pastTimestamp(200),
    })
  );

  // Terminal state lock rejects further updates
  await assertFails(
    teacherDb.collection("sessions").doc("s_phys").update({
      status: "CANCELLED",
      updatedAt: pastTimestamp(100),
    })
  );

  // Note role enforcement: Student cannot post HOMEWORK; Teacher CAN; Student CAN post REFLECTION
  await assertFails(
    studentDb.collection("sessions").doc("s_phys").collection("notes").doc("n1").set({
      sessionId: "s_phys",
      authorId: STUDENT_UID,
      authorName: "Aarav Mehta",
      authorRole: "STUDENT",
      memberUids: [TEACHER_UID, STUDENT_UID],
      noteType: "HOMEWORK",
      content: "Trying to assign homework",
      createdAt: pastTimestamp(100),
    })
  );

  await assertSucceeds(
    teacherDb.collection("sessions").doc("s_phys").collection("notes").doc("n2").set({
      sessionId: "s_phys",
      authorId: TEACHER_UID,
      authorName: "Dr. Priya Nair",
      authorRole: "TEACHER",
      memberUids: [TEACHER_UID, STUDENT_UID],
      noteType: "HOMEWORK",
      content: "Complete chapter 4 free-body diagrams.",
      createdAt: pastTimestamp(100),
    })
  );

  await assertSucceeds(
    studentDb.collection("sessions").doc("s_phys").collection("notes").doc("n3").set({
      sessionId: "s_phys",
      authorId: STUDENT_UID,
      authorName: "Aarav Mehta",
      authorRole: "STUDENT",
      memberUids: [TEACHER_UID, STUDENT_UID],
      noteType: "STUDENT_REFLECTION",
      content: "Projectile components finally clicked today!",
      createdAt: pastTimestamp(100),
    })
  );
});

test("Verifications, daily progress, and append-only wallet ledger enforce owner scope", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m"));
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = pastTimestamp();

  // Owner can submit document verification metadata; cross-user read denied
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("verifications").doc("v1").set({
      userId: STUDENT_UID,
      documentType: "ACADEMIC_DEGREE",
      issuer: "State University",
      maskedNumber: "4821",
      checklistReadable: true,
      checklistNameMatches: true,
      checklistValidDate: true,
      checklistCompleted: true,
      status: "CHECKLIST_COMPLETE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("verifications").doc("v1").get());

  // Daily progress enforces date key matching
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("dailyProgress").doc("2026-12-29").set({
      userId: STUDENT_UID,
      dateKey: "2026-12-29",
      completedGoalIds: ["daily_checkin"],
      xpEarnedToday: 20,
      creditsEarnedToday: 5,
      updatedAt: now,
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("dailyProgress").doc("2026-12-29").delete()
  );

  // Wallet ledger is append-only (no update/delete)
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("walletLedger").doc("tx1").set({
      userId: STUDENT_UID,
      type: "EARN_GOAL",
      title: "Daily studio check-in",
      amount: 5,
      balanceAfter: 5,
      createdAt: now,
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("walletLedger").doc("tx1").update({ amount: 500 })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("walletLedger").doc("tx1").delete()
  );
});

test("Job referrals require Working Professional toggle and scope referral requests", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(STUDENT_UID).set(userDoc(STUDENT_UID, "STUDENT", "aarav.m"));
    await adminDb.collection("users").doc(SHARER_UID).set({
      ...userDoc(SHARER_UID, "SKILL_SHARER", "kabir.r"),
      workingProfessional: true,
      companyName: "Acme Labs",
      jobTitle: "Android Engineer",
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const proDb = testEnv.authenticatedContext(SHARER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = pastTimestamp();

  const refPayload = (ownerId) => ({
    ownerId,
    ownerName: "Kabir Rao",
    ownerAvatarColorIndex: 3,
    companyName: "Acme Labs",
    jobTitle: "Junior Mobile Engineer",
    category: "Engineering",
    location: "Bengaluru",
    workMode: "Hybrid",
    experienceLevel: "Entry",
    perkBonusLabel: "+150 Credits on Hire",
    perkCreditsReward: 150,
    description: "Build Kotlin and Jetpack Compose experiences with our core app team.",
    active: true,
    createdAt: now,
    updatedAt: now,
  });

  // Non-pro denied
  await assertFails(studentDb.collection("referrals").doc("r_bad").set(refPayload(STUDENT_UID)));
  // Working Professional allowed
  await assertSucceeds(proDb.collection("referrals").doc("r_ok").set(refPayload(SHARER_UID)));

  // Candidate sends referral request
  await assertSucceeds(
    studentDb.collection("referralRequests").doc("rq1").set({
      referralId: "r_ok",
      companyName: "Acme Labs",
      jobTitle: "Junior Mobile Engineer",
      ownerId: SHARER_UID,
      ownerName: "Kabir Rao",
      requesterId: STUDENT_UID,
      requesterName: "Aarav Mehta",
      memberUids: [SHARER_UID, STUDENT_UID],
      introNote: "Built two Compose apps and excited to contribute.",
      status: "PENDING",
      rewardAwarded: false,
      perkCreditsReward: 150,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Third party cannot read request
  await assertFails(otherDb.collection("referralRequests").doc("rq1").get());

  // Owner marks REFERRED and awards perk once
  await assertSucceeds(
    proDb.collection("referralRequests").doc("rq1").update({
      status: "REFERRED",
      rewardAwarded: true,
      updatedAt: pastTimestamp(500),
    })
  );
  // Cannot revert rewardAwarded back to false
  await assertFails(
    proDb.collection("referralRequests").doc("rq1").update({
      status: "INTERVIEWING",
      rewardAwarded: false,
      updatedAt: pastTimestamp(200),
    })
  );
});

