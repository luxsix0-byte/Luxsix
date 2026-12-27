const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "luxsix0@gmail.com";
const RESELLER_A = "reseller_a";
const RESELLER_B = "reseller_b";
const USER_A = "user_a";
const USER_B = "user_b";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Rahim",
    mobileNumber: "01711000000",
    email: "rahim@example.com",
    role: "USER",
    balance: 10,
    starterBonus: 10,
    totalDeposited: 0,
    totalWithdrawn: 0,
    totalStaked: 0,
    totalWinnings: 0,
    totalBetsPlaced: 0,
    winRatePercent: 45,
    assignedResellerId: "",
    fraudFlag: false,
    language: "en",
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(USER_A).get());
  await assertFails(unauth.collection("wallet_requests").get());
  await assertFails(unauth.collection("bets").get());
  await assertFails(unauth.collection("users").doc(USER_A).set(validUserPayload(USER_A)));
});

test("User can create own USER profile with starter bonus and update profile fields only", async () => {
  const db = testEnv.authenticatedContext(USER_A).firestore();
  await assertSucceeds(db.collection("users").doc(USER_A).set(validUserPayload(USER_A)));

  // Profile & language update succeeds
  await assertSucceeds(
    db.collection("users").doc(USER_A).update({
      displayName: "Karim",
      mobileNumber: "01811223344",
      language: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Role escalation fails
  await assertFails(
    db.collection("users").doc(USER_A).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Win-rate tampering fails
  await assertFails(
    db.collection("users").doc(USER_A).update({
      winRatePercent: 80,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User cannot self-assign ADMIN/RESELLER or inject @DocumentId key", async () => {
  const db = testEnv.authenticatedContext(USER_A).firestore();
  await assertFails(db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { role: "RESELLER" })));
  await assertFails(db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { id: USER_A })));
});

test("User gameplay bet creation and round balance settlement work; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(USER_A).firestore();
  const bobDb = testEnv.authenticatedContext(USER_B).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(USER_A).set(validUserPayload(USER_A, { balance: 1000 }));
  });

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("bets").doc("bet_1"), {
    userId: USER_A,
    roundId: "RND_001",
    selections: { "5": 100 },
    totalStake: 100,
    rolledDice: [5, 5, 1, 2, 3, 6],
    matchedCount: 2,
    payout: 200,
    outcome: "WIN",
    balanceBefore: 1000,
    balanceAfter: 1100,
    createdAt: now,
  });
  batch.update(aliceDb.collection("users").doc(USER_A), {
    balance: 1100,
    totalStaked: 100,
    totalWinnings: 200,
    totalBetsPlaced: 1,
    lastBetId: "bet_1",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(aliceDb.collection("bets").where("userId", "==", USER_A).get());
  await assertFails(bobDb.collection("bets").doc("bet_1").get());
  await assertFails(bobDb.collection("bets").get());
});

test("Reseller isolation: can only see and approve requests for their own assigned users", async () => {
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01700000001",
      nagadNumber: "01800000001",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { assignedResellerId: RESELLER_A }));
    await db.collection("users").doc(USER_B).set(validUserPayload(USER_B, { assignedResellerId: RESELLER_B }));
    await db.collection("wallet_requests").doc("req_a").set({
      userId: USER_A,
      userName: "Alice",
      userMobile: "01711111111",
      resellerId: RESELLER_A,
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711111111",
      transactionId: "TRX123",
      amount: 500,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallet_requests").doc("req_b").set({
      userId: USER_B,
      userName: "Bob",
      userMobile: "01722222222",
      resellerId: RESELLER_B,
      type: "DEPOSIT",
      method: "NAGAD",
      accountNumber: "01722222222",
      transactionId: "TRX456",
      amount: 500,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
  });

  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();

  // Reseller A can query and approve own assigned user's request
  await assertSucceeds(
    resellerADb.collection("wallet_requests").where("resellerId", "==", RESELLER_A).get()
  );
  await assertSucceeds(
    resellerADb.collection("wallet_requests").doc("req_a").update({
      status: "APPROVED",
      processedBy: RESELLER_A,
      note: "Verified TrxID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reseller A CANNOT read or update Reseller B's request
  await assertFails(resellerADb.collection("wallet_requests").doc("req_b").get());
  await assertFails(
    resellerADb.collection("wallet_requests").doc("req_b").update({
      status: "APPROVED",
      processedBy: RESELLER_A,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reseller CANNOT self-create reseller accounts
  await assertFails(
    resellerADb.collection("resellers").doc("rogue_reseller").set({
      resellerId: "rogue_reseller",
      displayName: "Rogue",
      email: "rogue@example.com",
      bkashNumber: "01799999999",
      nagadNumber: "01899999999",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin with verified email can manage fraud alerts, win rates, and resellers; spoofed email denied", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(USER_A).set(validUserPayload(USER_A));
    await ctx.firestore().collection("fraud_alerts").doc("alert_1").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      reason: "Balance mismatch detected",
      deltaAmount: 2500,
      severity: "CRITICAL",
      resolved: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("fraud_alerts").get());
  await assertSucceeds(
    adminDb.collection("users").doc(USER_A).update({
      winRatePercent: 30,
      accountStatus: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("config").doc("platform").set({
      defaultWinRatePercent: 26,
      defaultBkashNumber: "01712345678",
      defaultNagadNumber: "01812345678",
      symbolMaxPayoutLimits: { "1": 10000, "2": 10000, "3": 10000, "4": 10000, "5": 15000, "6": 10000 },
      symbolOddsAdjustment: { "1": 2.0, "2": 2.0, "3": 2.0, "4": 2.0, "5": 3.2, "6": 2.0 },
      updatedAt: now,
    })
  );

  // Regular user cannot update own accountStatus
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  await assertFails(
    userDb.collection("users").doc(USER_A).update({
      accountStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified spoof email denied!
  await assertFails(spoofDb.collection("fraud_alerts").get());
  await assertFails(
    spoofDb.collection("users").doc(USER_A).update({
      winRatePercent: 80,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("6-digit reseller referral code auto-links user on registration and routes payment requests", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Admin creates active code 482910 for RESELLER_A and inactive code 999888 for RESELLER_B
  await assertSucceeds(
    adminDb.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01712345678",
      nagadNumber: "01812345678",
      referralCode: "482910",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("reseller_codes").doc("482910").set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      active: true,
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("reseller_codes").doc("999888").set({
      resellerId: RESELLER_B,
      displayName: "Reseller B",
      active: false,
      createdAt: now,
    })
  );

  const userDb = testEnv.authenticatedContext(USER_A).firestore();

  // Exact 6-digit lookup and single active auto-assign lookup succeed; scraping/listing fails
  await assertSucceeds(userDb.collection("reseller_codes").doc("482910").get());
  await assertSucceeds(userDb.collection("reseller_codes").where("active", "==", true).limit(1).get());
  await assertFails(userDb.collection("reseller_codes").where("active", "==", true).limit(5).get());
  await assertFails(userDb.collection("reseller_codes").get());

  // Spoofed resellerId mismatch fails
  await assertFails(
    userDb.collection("users").doc(USER_A).set(
      validUserPayload(USER_A, { assignedResellerId: RESELLER_B, referralCode: "482910" })
    )
  );

  // Inactive referral code fails
  await assertFails(
    userDb.collection("users").doc(USER_A).set(
      validUserPayload(USER_A, { assignedResellerId: RESELLER_B, referralCode: "999888" })
    )
  );

  // Valid active referral code auto-links user to RESELLER_A!
  await assertSucceeds(
    userDb.collection("users").doc(USER_A).set(
      validUserPayload(USER_A, { assignedResellerId: RESELLER_A, referralCode: "482910" })
    )
  );

  // User submits deposit request routed to RESELLER_A
  await assertSucceeds(
    userDb.collection("wallet_requests").doc("ref_req_1").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "TRX9001",
      amount: 1000,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reseller A immediately sees the new user and routed payment request!
  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();
  await assertSucceeds(resellerADb.collection("users").where("assignedResellerId", "==", RESELLER_A).get());
  await assertSucceeds(resellerADb.collection("wallet_requests").where("resellerId", "==", RESELLER_A).get());
});

test("Reseller credential fields and own profile edit work; self-activation denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const resellerDb = testEnv.authenticatedContext(RESELLER_A).firestore();

  await assertSucceeds(
    adminDb.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Agent One",
      email: "agent1@example.com",
      bkashNumber: "01711223344",
      nagadNumber: "01811223344",
      referralCode: "123456",
      loginId: "agent01",
      passwordSalt: "a1b2c3d4",
      passwordHash: "deadbeef0123456789abcdef",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reseller can update own displayName & payment numbers
  await assertSucceeds(
    resellerDb.collection("resellers").doc(RESELLER_A).update({
      displayName: "Agent One BD",
      bkashNumber: "01799887766",
      nagadNumber: "01899887766",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reseller cannot modify passwordHash or active flag
  await assertFails(
    resellerDb.collection("resellers").doc(RESELLER_A).update({
      passwordHash: "hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    resellerDb.collection("resellers").doc(RESELLER_A).update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Reseller invite by Gmail auto-claims on first verified login and supports 0-100 win rate bounds", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const inviteId = "inv_agent_gmail_com";
  const resellerEmail = "agent@gmail.com";
  const resellerUid = "reseller_gmail_uid";

  // Admin creates invite + referral code pointing to inviteId (no UID required!)
  await assertSucceeds(
    adminDb.collection("reseller_invites").doc(inviteId).set({
      email: resellerEmail,
      displayName: "Gmail Agent",
      referralCode: "777888",
      loginId: "R77788",
      bkashNumber: "01755667788",
      nagadNumber: "01855667788",
      passwordSalt: "salt123",
      passwordHash: "hash123",
      active: true,
      claimedByUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("reseller_codes").doc("777888").set({
      resellerId: inviteId,
      displayName: "Gmail Agent",
      active: true,
      createdAt: now,
    })
  );

  // Admin can set 0% and 100% global win rates & custom per-user win rate
  await assertSucceeds(
    adminDb.collection("config").doc("platform").set({
      defaultWinRatePercent: 100,
      defaultBkashNumber: "01712345678",
      defaultNagadNumber: "01812345678",
      updatedAt: now,
    })
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(resellerUid).set(validUserPayload(resellerUid, { email: resellerEmail }));
  });
  await assertSucceeds(
    adminDb.collection("users").doc(resellerUid).update({
      winRatePercent: 0,
      customWinRate: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("users").doc(resellerUid).update({
      winRatePercent: 101,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wrong email CANNOT read or claim the invite
  const wrongDb = testEnv.authenticatedContext("wrong_uid", {
    email: "intruder@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(wrongDb.collection("reseller_invites").doc(inviteId).get());

  // Verified invited Gmail reads invite and claims atomically
  const agentDb = testEnv.authenticatedContext(resellerUid, {
    email: resellerEmail,
    email_verified: true,
  }).firestore();
  await assertSucceeds(agentDb.collection("reseller_invites").doc(inviteId).get());

  const batch = agentDb.batch();
  batch.set(agentDb.collection("resellers").doc(resellerUid), {
    resellerId: resellerUid,
    displayName: "Gmail Agent",
    email: resellerEmail,
    bkashNumber: "01755667788",
    nagadNumber: "01855667788",
    referralCode: "777888",
    loginId: "R77788",
    passwordSalt: "salt123",
    passwordHash: "hash123",
    inviteId,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(agentDb.collection("reseller_invites").doc(inviteId), {
    claimedByUid: resellerUid,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.update(agentDb.collection("reseller_codes").doc("777888"), {
    resellerId: resellerUid,
  });
  batch.update(agentDb.collection("users").doc(resellerUid), {
    role: "RESELLER",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());
});

test("Username is allowed on user create and Tier 3a owner profile update", async () => {
  const db = testEnv.authenticatedContext(USER_A).firestore();
  await assertSucceeds(
    db.collection("users").doc(USER_A).set(
      validUserPayload(USER_A, { username: "rahim_lux" })
    )
  );
  await assertSucceeds(
    db.collection("users").doc(USER_A).update({
      username: "rahim_pro",
      displayName: "Rahim Pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Consecutive round LOSS then WIN updates balance accurately and rejects negative balance", async () => {
  const db = testEnv.authenticatedContext(USER_A).firestore();
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(USER_A).set(validUserPayload(USER_A, { balance: 1000 }));
  });

  // Round 1: LOSS (stake 150, payout 0 -> balance 850)
  const round1 = db.batch();
  round1.set(db.collection("bets").doc("rnd_1"), {
    userId: USER_A,
    roundId: "RND_C1",
    selections: { "1": 150 },
    totalStake: 150,
    rolledDice: [2, 3, 4, 5, 6, 6],
    matchedCount: 0,
    payout: 0,
    outcome: "LOSS",
    balanceBefore: 1000,
    balanceAfter: 850,
    createdAt: new Date(Date.now() - 2500),
  });
  round1.update(db.collection("users").doc(USER_A), {
    balance: 850,
    totalStaked: 150,
    totalWinnings: 0,
    totalBetsPlaced: 1,
    lastBetId: "rnd_1",
    updatedAt: new Date(Date.now() - 2000),
  });
  await assertSucceeds(round1.commit());

  // Round 2: WIN (stake 100, payout 250 -> balance 1000)
  const round2 = db.batch();
  round2.set(db.collection("bets").doc("rnd_2"), {
    userId: USER_A,
    roundId: "RND_C2",
    selections: { "3": 100 },
    totalStake: 100,
    rolledDice: [3, 3, 1, 2, 4, 6],
    matchedCount: 2,
    payout: 250,
    outcome: "WIN",
    balanceBefore: 850,
    balanceAfter: 1000,
    createdAt: new Date(Date.now() - 1500),
  });
  round2.update(db.collection("users").doc(USER_A), {
    balance: 1000,
    totalStaked: 250,
    totalWinnings: 250,
    totalBetsPlaced: 2,
    lastBetId: "rnd_2",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(round2.commit());

  // Negative balance must be rejected even with a paired bet doc
  const round3 = db.batch();
  round3.set(db.collection("bets").doc("rnd_3"), {
    userId: USER_A,
    roundId: "RND_C3",
    selections: { "4": 1010 },
    totalStake: 1010,
    rolledDice: [1, 2, 3, 5, 6, 6],
    matchedCount: 0,
    payout: 0,
    outcome: "LOSS",
    balanceBefore: 1000,
    balanceAfter: -10,
    createdAt: new Date(Date.now() - 600),
  });
  round3.update(db.collection("users").doc(USER_A), {
    balance: -10,
    totalStaked: 1260,
    totalWinnings: 250,
    totalBetsPlaced: 3,
    lastBetId: "rnd_3",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(round3.commit());
  void now;
});

test("Wallet requests route cleanly by receiverType (ADMIN vs RESELLER with targetResellerCode)", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { assignedResellerId: "" }));
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01711111111",
      nagadNumber: "01811111111",
      referralCode: "654321",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reseller_codes").doc("654321").set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      active: true,
      createdAt: now,
    });
  });

  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();
  const resellerBDb = testEnv.authenticatedContext(RESELLER_B).firestore();

  // ADMIN request with empty resellerId succeeds
  await assertSucceeds(
    userDb.collection("wallet_requests").doc("req_admin").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: "",
      receiverType: "ADMIN",
      targetResellerCode: "",
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "PIN1234",
      amount: 500,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mismatched ADMIN request with non-empty resellerId fails
  await assertFails(
    userDb.collection("wallet_requests").doc("req_admin_bad").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      receiverType: "ADMIN",
      targetResellerCode: "",
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "PIN9999",
      amount: 500,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // RESELLER request with valid 6-digit targetResellerCode succeeds and isolates per reseller
  await assertSucceeds(
    userDb.collection("wallet_requests").doc("req_reseller").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      receiverType: "RESELLER",
      targetResellerCode: "654321",
      type: "DEPOSIT",
      method: "NAGAD",
      accountNumber: "01811000000",
      transactionId: "TRX654321",
      amount: 750,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(resellerADb.collection("wallet_requests").doc("req_reseller").get());
  await assertFails(resellerBDb.collection("wallet_requests").doc("req_reseller").get());
  await assertFails(resellerADb.collection("wallet_requests").doc("req_admin").get());
});

test("Reseller application lifecycle: user submits PENDING, non-admin denied, admin approves & promotes", async () => {
  const now = new Date(Date.now() - 2000);
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const otherDb = testEnv.authenticatedContext(USER_B).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(userDb.collection("users").doc(USER_A).set(validUserPayload(USER_A)));

  // User submits reseller application as PENDING
  await assertSucceeds(
    userDb.collection("reseller_applications").doc("app_user_a").set({
      userId: USER_A,
      userName: "Rahim",
      phoneNumber: "01711223344",
      currentUserId: USER_A,
      email: "rahim@example.com",
      note: "Want to operate as reseller",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot self-approve
  await assertFails(
    userDb.collection("reseller_applications").doc("app_user_a").update({
      status: "APPROVED",
      reviewedBy: USER_A,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot read or list USER_A's application
  await assertFails(otherDb.collection("reseller_applications").doc("app_user_a").get());
  await assertFails(otherDb.collection("reseller_applications").get());

  // Admin lists, approves application, creates reseller record & code, and promotes user role
  await assertSucceeds(adminDb.collection("reseller_applications").get());

  const batch = adminDb.batch();
  batch.update(adminDb.collection("reseller_applications").doc("app_user_a"), {
    status: "APPROVED",
    reviewedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(adminDb.collection("resellers").doc(USER_A), {
    resellerId: USER_A,
    displayName: "Rahim",
    email: "rahim@example.com",
    bkashNumber: "01711223344",
    nagadNumber: "01711223344",
    referralCode: "223344",
    loginId: "R22334",
    active: true,
    createdAt: now,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(adminDb.collection("reseller_codes").doc("223344"), {
    resellerId: USER_A,
    displayName: "Rahim",
    active: true,
    createdAt: now,
  });
  batch.update(adminDb.collection("users").doc(USER_A), {
    role: "RESELLER",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());
});

test("New users must start with starterBonus == 10; 1000 is rejected", async () => {
  const db = testEnv.authenticatedContext(USER_A).firestore();
  await assertFails(
    db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { starterBonus: 1000, balance: 1000 }))
  );
  await assertSucceeds(db.collection("users").doc(USER_A).set(validUserPayload(USER_A)));
});

test("Reseller deposit approval enforces balance gate and atomic lastSettledRequestId settlement", async () => {
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01700000001",
      nagadNumber: "01800000001",
      balance: 200,
      lastSettledRequestId: "",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { assignedResellerId: RESELLER_A }));
    await db.collection("wallet_requests").doc("dep_big").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "TRX_BIG",
      amount: 500,
      bonusApplied: 0,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallet_requests").doc("dep_ok").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "TRX_OK",
      amount: 150,
      bonusApplied: 0,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallet_requests").doc("wd_ok").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: RESELLER_A,
      type: "WITHDRAW",
      method: "NAGAD",
      accountNumber: "01811000000",
      transactionId: "",
      amount: 50,
      bonusApplied: 0,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
  });

  const resellerDb = testEnv.authenticatedContext(RESELLER_A).firestore();

  // Direct balance inflation by reseller is DENIED
  await assertFails(
    resellerDb.collection("resellers").doc(RESELLER_A).update({
      balance: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Approving dep_big (500 > 200) drives reseller balance negative -> DENIED
  const badBatch = resellerDb.batch();
  badBatch.update(resellerDb.collection("wallet_requests").doc("dep_big"), {
    status: "APPROVED",
    processedBy: RESELLER_A,
    updatedAt: new Date(Date.now() - 1000),
  });
  badBatch.update(resellerDb.collection("resellers").doc(RESELLER_A), {
    balance: -300,
    lastSettledRequestId: "dep_big",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(badBatch.commit());

  // Approving dep_ok (150 <= 200) atomically deducts reseller balance to 50 -> SUCCEEDS
  const okBatch = resellerDb.batch();
  okBatch.update(resellerDb.collection("wallet_requests").doc("dep_ok"), {
    status: "APPROVED",
    processedBy: RESELLER_A,
    bonusApplied: 20,
    updatedAt: new Date(Date.now() - 1000),
  });
  okBatch.update(resellerDb.collection("resellers").doc(RESELLER_A), {
    balance: 50,
    lastSettledRequestId: "dep_ok",
    updatedAt: new Date(Date.now() - 1000),
  });
  okBatch.update(resellerDb.collection("users").doc(USER_A), {
    balance: 180,
    totalDeposited: 150,
    totalBonusReceived: 20,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(okBatch.commit());

  // Approving wd_ok (50) atomically credits reseller balance to 100 -> SUCCEEDS
  const wdBatch = resellerDb.batch();
  wdBatch.update(resellerDb.collection("wallet_requests").doc("wd_ok"), {
    status: "APPROVED",
    processedBy: RESELLER_A,
    updatedAt: new Date(Date.now() - 500),
  });
  wdBatch.update(resellerDb.collection("resellers").doc(RESELLER_A), {
    balance: 100,
    lastSettledRequestId: "wd_ok",
    updatedAt: new Date(Date.now() - 500),
  });
  wdBatch.update(resellerDb.collection("users").doc(USER_A), {
    balance: 130,
    totalWithdrawn: 50,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(wdBatch.commit());
});

test("Admin can top up own balance and reseller balance without limits; non-admins denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext(USER_A).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set(validUserPayload(ADMIN_UID, { role: "ADMIN", email: ADMIN_EMAIL }));
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A));
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01700000001",
      nagadNumber: "01800000001",
      balance: 0,
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Admin self top-up succeeds
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).update({
      balance: 500000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin reseller top-up succeeds
  await assertSucceeds(
    adminDb.collection("resellers").doc(RESELLER_A).update({
      balance: 25000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user cannot top up own balance
  await assertFails(
    userDb.collection("users").doc(USER_A).update({
      balance: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("reseller_public is readable by user while resellers stays private; bonus_offers and notifications enforced", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();
  const resellerBDb = testEnv.authenticatedContext(RESELLER_B).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01711112222",
      nagadNumber: "01811112222",
      passwordHash: "secret_hash",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Admin mirrors safe payment info to reseller_public
  await assertSucceeds(
    adminDb.collection("reseller_public").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      bkashNumber: "01711112222",
      nagadNumber: "01811112222",
      referralCode: "123456",
      active: true,
      updatedAt: now,
    })
  );

  // Regular user CAN read reseller_public, CANNOT read resellers (private credentials)
  await assertSucceeds(userDb.collection("reseller_public").doc(RESELLER_A).get());
  await assertFails(userDb.collection("resellers").doc(RESELLER_A).get());
  await assertFails(
    userDb.collection("reseller_public").doc(RESELLER_A).update({
      bkashNumber: "01900000000",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bonus offers: Admin writes, signed-in user reads, user cannot write
  await assertSucceeds(
    adminDb.collection("bonus_offers").doc("offer_1").set({
      title: "Deposit 100 Get 20",
      description: "Auto deposit promo",
      minDepositAmount: 100,
      bonusAmount: 20,
      mode: "AUTO",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(userDb.collection("bonus_offers").get());
  await assertFails(
    userDb.collection("bonus_offers").doc("offer_bad").set({
      title: "Free 9999",
      minDepositAmount: 0,
      bonusAmount: 9999,
      mode: "AUTO",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notifications: user creates deposit alerts for Admin and Reseller A; Reseller B isolated
  await assertSucceeds(
    userDb.collection("notifications").doc("n_admin").set({
      targetRole: "ADMIN",
      targetUserId: "",
      senderUserId: USER_A,
      title: "New Deposit Request",
      message: "Rahim requested 500",
      type: "DEPOSIT",
      relatedRequestId: "req_1",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    userDb.collection("notifications").doc("n_ra").set({
      targetRole: "RESELLER",
      targetUserId: RESELLER_A,
      senderUserId: USER_A,
      title: "New Deposit Request",
      message: "Rahim requested 500",
      type: "DEPOSIT",
      relatedRequestId: "req_1",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("notifications").get());
  await assertSucceeds(resellerADb.collection("notifications").where("targetUserId", "==", RESELLER_A).get());
  await assertSucceeds(resellerADb.collection("notifications").doc("n_ra").update({ read: true }));
  await assertFails(resellerBDb.collection("notifications").doc("n_ra").get());
  await assertFails(resellerBDb.collection("notifications").doc("n_ra").update({ read: true }));
});

test("Strict single-admin lockdown: only verified luxsix0@gmail.com holds Admin rights", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const rogueUid = "rogue_admin_uid";
  const rogueDb = testEnv.authenticatedContext(rogueUid, {
    email: "rogue@gmail.com",
    email_verified: true,
  }).firestore();

  // Even if a document somehow exists in /admins/{rogueUid}, rules still deny admin access!
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(rogueUid).set({
      userId: rogueUid,
      email: "rogue@gmail.com",
      createdAt: now,
    });
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A));
    await db.collection("fraud_alerts").doc("fa_1").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      reason: "Test alert",
      deltaAmount: 500,
      severity: "HIGH",
      resolved: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Rogue CANNOT read fraud alerts or update another user
  await assertFails(rogueDb.collection("fraud_alerts").get());
  await assertFails(rogueDb.collection("fraud_alerts").doc("fa_1").get());
  await assertFails(
    rogueDb.collection("users").doc(USER_A).update({
      balance: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-admin CANNOT create /admins/{uid}
  await assertFails(
    rogueDb.collection("admins").doc("new_admin").set({
      userId: "new_admin",
      email: "rogue@gmail.com",
      createdAt: now,
    })
  );

  // Verified sole admin CAN create own /admins/{ADMIN_UID}, but CANNOT promote another user to ADMIN
  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      createdAt: now,
    })
  );
  await assertFails(
    adminDb.collection("users").doc(USER_A).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Nobody can delete /admins or /users
  await assertFails(adminDb.collection("admins").doc(ADMIN_UID).delete());
  await assertFails(adminDb.collection("users").doc(USER_A).delete());
});

test("Reseller and reseller_public strict isolation across accounts", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      email: "ra@example.com",
      bkashNumber: "01700000001",
      nagadNumber: "01800000001",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("resellers").doc(RESELLER_B).set({
      resellerId: RESELLER_B,
      displayName: "Reseller B",
      email: "rb@example.com",
      bkashNumber: "01700000002",
      nagadNumber: "01800000002",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reseller_public").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller A",
      bkashNumber: "01700000001",
      nagadNumber: "01800000001",
      referralCode: "111222",
      active: true,
      updatedAt: now,
    });
    await db.collection("users").doc(USER_B).set(validUserPayload(USER_B, { assignedResellerId: RESELLER_B }));
    await db.collection("wallet_requests").doc("req_rb").set({
      userId: USER_B,
      userName: "Bob",
      userMobile: "01722222222",
      resellerId: RESELLER_B,
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01722222222",
      transactionId: "TRXB1",
      amount: 300,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notifications").doc("notif_rb").set({
      targetRole: "RESELLER",
      targetUserId: RESELLER_B,
      senderUserId: USER_B,
      title: "Deposit",
      message: "Bob sent 300",
      type: "DEPOSIT",
      read: false,
      createdAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();

  // reseller_public: exact get allowed for signed-in user, list scraping DENIED for non-admins
  await assertSucceeds(userDb.collection("reseller_public").doc(RESELLER_A).get());
  await assertFails(userDb.collection("reseller_public").get());
  await assertFails(resellerADb.collection("reseller_public").get());
  await assertSucceeds(adminDb.collection("reseller_public").get());

  // Reseller A CANNOT read or update Reseller B's account, users, wallet requests, or notifications
  await assertFails(resellerADb.collection("resellers").doc(RESELLER_B).get());
  await assertFails(
    resellerADb.collection("resellers").doc(RESELLER_B).update({
      bkashNumber: "01999999999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(resellerADb.collection("users").doc(USER_B).get());
  await assertFails(resellerADb.collection("wallet_requests").doc("req_rb").get());
  await assertFails(resellerADb.collection("notifications").doc("notif_rb").get());
});

test("Tampered gameplay balance, over-max payout, mismatch, and bet replay are all denied", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(USER_A).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(USER_A).set(validUserPayload(USER_A, { balance: 1000 }));
  });

  // 1. Direct balance update without paired bets/{lastBetId} -> DENIED
  await assertFails(
    aliceDb.collection("users").doc(USER_A).update({
      balance: 2000,
      totalStaked: 100,
      totalWinnings: 1100,
      totalBetsPlaced: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Fabricated payout > totalStake * 6 -> DENIED
  const cheatPayout = aliceDb.batch();
  cheatPayout.set(aliceDb.collection("bets").doc("bet_cheat_payout"), {
    userId: USER_A,
    roundId: "RND_CH1",
    selections: { "6": 100 },
    totalStake: 100,
    rolledDice: [6, 6, 6, 6, 6, 6],
    matchedCount: 6,
    payout: 700,
    outcome: "WIN",
    balanceBefore: 1000,
    balanceAfter: 1600,
    createdAt: now,
  });
  cheatPayout.update(aliceDb.collection("users").doc(USER_A), {
    balance: 1600,
    totalStaked: 100,
    totalWinnings: 700,
    totalBetsPlaced: 1,
    lastBetId: "bet_cheat_payout",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(cheatPayout.commit());

  // 3. Mismatched balanceAfter -> DENIED
  const mismatch = aliceDb.batch();
  mismatch.set(aliceDb.collection("bets").doc("bet_mismatch"), {
    userId: USER_A,
    roundId: "RND_CH2",
    selections: { "5": 100 },
    totalStake: 100,
    rolledDice: [5, 1, 2, 3, 4, 6],
    matchedCount: 1,
    payout: 100,
    outcome: "WIN",
    balanceBefore: 1000,
    balanceAfter: 1500,
    createdAt: now,
  });
  mismatch.update(aliceDb.collection("users").doc(USER_A), {
    balance: 1500,
    totalStaked: 100,
    totalWinnings: 100,
    totalBetsPlaced: 1,
    lastBetId: "bet_mismatch",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(mismatch.commit());

  // 4. Valid paired round batch -> SUCCEEDS
  const validRound = aliceDb.batch();
  validRound.set(aliceDb.collection("bets").doc("bet_valid"), {
    userId: USER_A,
    roundId: "RND_OK1",
    selections: { "5": 100 },
    totalStake: 100,
    rolledDice: [5, 5, 1, 2, 3, 4],
    matchedCount: 2,
    payout: 200,
    outcome: "WIN",
    balanceBefore: 1000,
    balanceAfter: 1100,
    createdAt: now,
  });
  validRound.update(aliceDb.collection("users").doc(USER_A), {
    balance: 1100,
    totalStaked: 100,
    totalWinnings: 200,
    totalBetsPlaced: 1,
    lastBetId: "bet_valid",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(validRound.commit());

  // 5. Replaying existing bet_valid ID -> DENIED
  const replay = aliceDb.batch();
  replay.set(aliceDb.collection("bets").doc("bet_valid"), {
    userId: USER_A,
    roundId: "RND_REPLAY",
    selections: { "5": 100 },
    totalStake: 100,
    rolledDice: [5, 5, 1, 2, 3, 4],
    matchedCount: 2,
    payout: 200,
    outcome: "WIN",
    balanceBefore: 1100,
    balanceAfter: 1200,
    createdAt: now,
  });
  replay.update(aliceDb.collection("users").doc(USER_A), {
    balance: 1200,
    totalStaked: 200,
    totalWinnings: 400,
    totalBetsPlaced: 2,
    lastBetId: "bet_valid",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(replay.commit());
});

test("P2P balance transfer and user_directory enforce atomic debit/credit, privacy, and anti-replay", async () => {
  const now = new Date(Date.now() - 2000);
  const USER_C = "user_c";
  const aliceDb = testEnv.authenticatedContext(USER_A).firestore();
  const bobDb = testEnv.authenticatedContext(USER_B).firestore();
  const charlieDb = testEnv.authenticatedContext(USER_C).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed legacy user docs intentionally omitting totalSent & totalReceived!
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A, { balance: 500, displayName: "Alice" }));
    await db.collection("users").doc(USER_B).set(validUserPayload(USER_B, { balance: 100, displayName: "Bob" }));
    await db.collection("users").doc(USER_C).set(validUserPayload(USER_C, { balance: 100, displayName: "Charlie" }));
  });

  // Publish directory entry; exact get allowed, list scraping denied to non-admins
  await assertSucceeds(
    bobDb.collection("user_directory").doc("BOB123").set({
      shortId: "BOB123",
      userId: USER_B,
      displayName: "Bob",
      active: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("user_directory").doc("BOB123").get());
  await assertFails(aliceDb.collection("user_directory").get());
  await assertSucceeds(adminDb.collection("user_directory").get());

  // 1. Self-transfer -> DENIED
  const selfTx = aliceDb.batch();
  selfTx.set(aliceDb.collection("transfers").doc("tx_self"), {
    senderId: USER_A,
    senderName: "Alice",
    senderShortId: "ALI123",
    recipientId: USER_A,
    recipientName: "Alice",
    recipientShortId: "ALI123",
    amount: 50,
    note: "self",
    createdAt: now,
  });
  selfTx.update(aliceDb.collection("users").doc(USER_A), {
    balance: 450,
    totalSent: 50,
    lastTransferId: "tx_self",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(selfTx.commit());

  // 2. Overdraft below 0 -> DENIED
  const overdraft = aliceDb.batch();
  overdraft.set(aliceDb.collection("transfers").doc("tx_over"), {
    senderId: USER_A,
    senderName: "Alice",
    senderShortId: "ALI123",
    recipientId: USER_B,
    recipientName: "Bob",
    recipientShortId: "BOB123",
    amount: 900,
    createdAt: now,
  });
  overdraft.update(aliceDb.collection("users").doc(USER_A), {
    balance: -400,
    totalSent: 900,
    lastTransferId: "tx_over",
    updatedAt: new Date(Date.now() - 1000),
  });
  overdraft.update(aliceDb.collection("users").doc(USER_B), {
    balance: 1000,
    totalReceived: 900,
    lastTransferId: "tx_over",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(overdraft.commit());

  // 3. Recipient credit WITHOUT sender debit -> DENIED
  const noDebit = aliceDb.batch();
  noDebit.set(aliceDb.collection("transfers").doc("tx_nodebit"), {
    senderId: USER_A,
    senderName: "Alice",
    senderShortId: "ALI123",
    recipientId: USER_B,
    recipientName: "Bob",
    recipientShortId: "BOB123",
    amount: 100,
    createdAt: now,
  });
  noDebit.update(aliceDb.collection("users").doc(USER_B), {
    balance: 200,
    totalReceived: 100,
    lastTransferId: "tx_nodebit",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(noDebit.commit());

  // 4. Valid atomic P2P transfer on legacy docs -> SUCCEEDS
  const validTx = aliceDb.batch();
  validTx.set(aliceDb.collection("transfers").doc("tx_1"), {
    senderId: USER_A,
    senderName: "Alice",
    senderShortId: "ALI123",
    recipientId: USER_B,
    recipientName: "Bob",
    recipientShortId: "BOB123",
    amount: 150,
    note: "Gift",
    createdAt: now,
  });
  validTx.update(aliceDb.collection("users").doc(USER_A), {
    balance: 350,
    totalSent: 150,
    lastTransferId: "tx_1",
    updatedAt: new Date(Date.now() - 1000),
  });
  validTx.update(aliceDb.collection("users").doc(USER_B), {
    balance: 250,
    totalReceived: 150,
    lastTransferId: "tx_1",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(validTx.commit());

  // 5. Replaying tx_1 -> DENIED
  const replayTx = aliceDb.batch();
  replayTx.set(aliceDb.collection("transfers").doc("tx_1"), {
    senderId: USER_A,
    senderName: "Alice",
    senderShortId: "ALI123",
    recipientId: USER_B,
    recipientName: "Bob",
    recipientShortId: "BOB123",
    amount: 150,
    createdAt: now,
  });
  replayTx.update(aliceDb.collection("users").doc(USER_A), {
    balance: 200,
    totalSent: 300,
    lastTransferId: "tx_1",
    updatedAt: new Date(Date.now() - 500),
  });
  replayTx.update(aliceDb.collection("users").doc(USER_B), {
    balance: 400,
    totalReceived: 300,
    lastTransferId: "tx_1",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(replayTx.commit());

  // 6. Privacy & immutability: sender/recipient can read, third party Charlie CANNOT, nobody can update/delete
  await assertSucceeds(aliceDb.collection("transfers").doc("tx_1").get());
  await assertSucceeds(bobDb.collection("transfers").doc("tx_1").get());
  await assertFails(charlieDb.collection("transfers").doc("tx_1").get());
  await assertFails(charlieDb.collection("transfers").get());
  await assertFails(aliceDb.collection("transfers").doc("tx_1").update({ amount: 1 }));
  await assertFails(adminDb.collection("transfers").doc("tx_1").delete());
});

test("Win rate defaults to Normal Mode and Admin can toggle custom rate and reset immediately", async () => {
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // New user with customWinRate: true is denied
  await assertFails(
    userDb.collection("users").doc(USER_A).set(validUserPayload(USER_A, { customWinRate: true, winRatePercent: 80 }))
  );

  // Default Normal Mode (winRatePercent == 45, customWinRate unset/false) succeeds
  await assertSucceeds(userDb.collection("users").doc(USER_A).set(validUserPayload(USER_A)));

  // Non-admin cannot change winRatePercent or customWinRate
  await assertFails(
    userDb.collection("users").doc(USER_A).update({
      customWinRate: true,
      winRatePercent: 90,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can immediately set custom win rate and reset back to Normal Mode
  await assertSucceeds(
    adminDb.collection("users").doc(USER_A).update({
      customWinRate: true,
      winRatePercent: 20,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(USER_A).update({
      customWinRate: false,
      winRatePercent: 45,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reseller wallet top-up requests enforce strict RBAC, immutability, and Admin-only approval", async () => {
  const userDb = testEnv.authenticatedContext(USER_A).firestore();
  const resellerADb = testEnv.authenticatedContext(RESELLER_A).firestore();
  const resellerBDb = testEnv.authenticatedContext(RESELLER_B).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("resellers").doc(RESELLER_A).set({
      resellerId: RESELLER_A,
      displayName: "Reseller Alpha",
      email: "alpha@example.com",
      bkashNumber: "01711111111",
      nagadNumber: "01811111111",
      balance: 1000,
      referralCode: "111222",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("resellers").doc(RESELLER_B).set({
      resellerId: RESELLER_B,
      displayName: "Reseller Beta",
      email: "beta@example.com",
      bkashNumber: "01722222222",
      nagadNumber: "01822222222",
      balance: 500,
      referralCode: "333444",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const validTopUp = (overrides = {}) => ({
    resellerId: RESELLER_A,
    resellerName: "Reseller Alpha",
    resellerLoginId: "alpha01",
    resellerEmail: "alpha@example.com",
    method: "BKASH",
    accountNumber: "01711111111",
    transactionId: "TRX998877",
    amount: 2500,
    note: "Please add balance",
    status: "PENDING",
    processedBy: "",
    adminNote: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  });

  // Regular user cannot create a reseller top-up request
  await assertFails(
    userDb.collection("reseller_topup_requests").doc("top_user").set(validTopUp({ resellerId: USER_A }))
  );

  // Reseller A cannot create pre-approved or spoofed resellerId request
  await assertFails(
    resellerADb.collection("reseller_topup_requests").doc("top_approved").set(validTopUp({ status: "APPROVED" }))
  );
  await assertFails(
    resellerADb.collection("reseller_topup_requests").doc("top_spoof").set(validTopUp({ resellerId: RESELLER_B }))
  );

  // Reseller A can create PENDING requests for own wallet
  await assertSucceeds(
    resellerADb.collection("reseller_topup_requests").doc("top_1").set(validTopUp())
  );
  await assertSucceeds(
    resellerADb.collection("reseller_topup_requests").doc("top_2").set(validTopUp({ transactionId: "TRX112233", amount: 500 }))
  );

  // Reseller A cannot self-approve or directly edit own resellers balance
  await assertFails(
    resellerADb.collection("reseller_topup_requests").doc("top_1").update({
      status: "APPROVED",
      processedBy: RESELLER_A,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    resellerADb.collection("resellers").doc(RESELLER_A).update({
      balance: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-reseller isolation: Reseller B cannot read or list Reseller A's request
  await assertFails(resellerBDb.collection("reseller_topup_requests").doc("top_1").get());
  await assertFails(resellerBDb.collection("reseller_topup_requests").where("resellerId", "==", RESELLER_A).get());
  await assertSucceeds(resellerADb.collection("reseller_topup_requests").where("resellerId", "==", RESELLER_A).get());

  // Admin can list all requests
  await assertSucceeds(adminDb.collection("reseller_topup_requests").get());

  // Admin cannot mutate immutable amount or resellerId
  await assertFails(
    adminDb.collection("reseller_topup_requests").doc("top_1").update({
      amount: 100,
      status: "APPROVED",
      processedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves top_1 and atomically credits reseller balance
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("reseller_topup_requests").doc("top_1"), {
    status: "APPROVED",
    processedBy: ADMIN_UID,
    adminNote: "Verified",
    updatedAt: new Date(Date.now() - 1000),
  });
  approveBatch.update(adminDb.collection("resellers").doc(RESELLER_A), {
    balance: 3500,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(approveBatch.commit());

  // Admin rejects top_2
  await assertSucceeds(
    adminDb.collection("reseller_topup_requests").doc("top_2").update({
      status: "REJECTED",
      processedBy: ADMIN_UID,
      adminNote: "Invalid TrxID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot re-process already APPROVED request, and nobody can delete
  await assertFails(
    adminDb.collection("reseller_topup_requests").doc("top_1").update({
      status: "REJECTED",
      processedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(adminDb.collection("reseller_topup_requests").doc("top_1").delete());
});

test("Admin can self top-up up to 100M and deposit/withdraw approval updates Admin balance", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set(validUserPayload(ADMIN_UID, {
      displayName: "Super Admin",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      balance: 1000,
      totalDeposited: 1000,
    }));
    await db.collection("users").doc(USER_A).set(validUserPayload(USER_A, {
      balance: 500,
      totalDeposited: 500,
    }));
    await db.collection("wallet_requests").doc("dep_admin_1").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: "",
      receiverType: "ADMIN",
      type: "DEPOSIT",
      method: "BKASH",
      accountNumber: "01711000000",
      transactionId: "TRXDEP1",
      amount: 400,
      bonusApplied: 0,
      status: "PENDING",
      processedBy: "",
      note: "",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallet_requests").doc("wd_admin_1").set({
      userId: USER_A,
      userName: "Rahim",
      userMobile: "01711000000",
      resellerId: "",
      receiverType: "ADMIN",
      type: "WITHDRAW",
      method: "NAGAD",
      accountNumber: "01811000000",
      transactionId: "",
      amount: 200,
      bonusApplied: 0,
      status: "PENDING",
      processedBy: "",
      note: "",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Admin self top-up with balance + totalDeposited + updatedAt succeeds (including >10M up to 100M)
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).update({
      balance: 15000000,
      totalDeposited: 15000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approving DEPOSIT deducts Admin balance and credits User A
  const depBatch = adminDb.batch();
  depBatch.update(adminDb.collection("wallet_requests").doc("dep_admin_1"), {
    status: "APPROVED",
    processedBy: ADMIN_UID,
    note: "Approved",
    bonusApplied: 0,
    updatedAt: new Date(Date.now() - 800),
  });
  depBatch.update(adminDb.collection("users").doc(USER_A), {
    balance: 900,
    totalDeposited: 900,
    updatedAt: new Date(Date.now() - 800),
  });
  depBatch.update(adminDb.collection("users").doc(ADMIN_UID), {
    balance: 14999600,
    updatedAt: new Date(Date.now() - 800),
  });
  await assertSucceeds(depBatch.commit());

  // Admin approving WITHDRAW credits Admin balance and deducts User A
  const wdBatch = adminDb.batch();
  wdBatch.update(adminDb.collection("wallet_requests").doc("wd_admin_1"), {
    status: "APPROVED",
    processedBy: ADMIN_UID,
    note: "Sent",
    bonusApplied: 0,
    updatedAt: new Date(Date.now() - 600),
  });
  wdBatch.update(adminDb.collection("users").doc(USER_A), {
    balance: 700,
    totalWithdrawn: 200,
    updatedAt: new Date(Date.now() - 600),
  });
  wdBatch.update(adminDb.collection("users").doc(ADMIN_UID), {
    balance: 14999800,
    updatedAt: new Date(Date.now() - 600),
  });
  await assertSucceeds(wdBatch.commit());
});

