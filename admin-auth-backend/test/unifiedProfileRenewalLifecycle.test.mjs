import test from "node:test";
import assert from "node:assert/strict";
import {
  isValidIranianNationalId,
  maskNationalId,
  computeProfileState,
  syncUserProfileFromSubmission,
  resolveSubmittedContact,
  buildApplicantProfileSnapshot,
  migrateLegacyProfilesAndSnapshots,
} from "../src/profileModule.mjs";
import {
  DAY_MS,
  THIRTY_DAYS_MS,
  createUnifiedMembershipRequest,
  applyAdminMembershipAction,
  evaluateUserAccess,
  listUnifiedMembershipsForUser,
  listUnifiedMembershipsForAdmin,
  runMembershipLifecycleSweep,
} from "../src/unifiedMembershipModule.mjs";

const NOW = Date.UTC(2026, 11, 19, 10, 0, 0);

function makeState() {
  return {
    users: {
      "09121112233": {
        userId: "user_alpha",
        firstName: "",
        lastName: "",
        fullName: "",
        phone: "09121112233",
      },
      "09129998877": {
        userId: "user_beta",
        firstName: "سارا",
        lastName: "احمدی",
        fullName: "سارا احمدی",
        phone: "09129998877",
        isProfileCreated: true,
        profileCompletedBy: "USER",
      },
    },
    unifiedMembershipRequests: [],
    unifiedMembershipAuditLogs: [],
    atlasRestrictedIdentities: {},
    notifications: [],
  };
}

test("unified profile auto-fills from complete profile, backfills incomplete profile, and protects against silent overwrite", () => {
  const state = makeState();
  const incompleteUser = state.users["09121112233"];
  const completeUser = state.users["09129998877"];

  assert.equal(computeProfileState(incompleteUser).isProfileComplete, false);
  assert.deepEqual(computeProfileState(incompleteUser).missingIdentityFields, ["firstName", "lastName"]);
  assert.equal(computeProfileState(completeUser).isProfileComplete, true);

  // Submitting from a form when profile is incomplete backfills firstName and lastName (excluding nationalId)
  const sync1 = syncUserProfileFromSubmission(
    incompleteUser,
    { firstName: "امیر", lastName: "رضایی", phone: "09121112233", nationalId: "0012345678" },
    { usersMap: state.users, nowIso: new Date(NOW).toISOString(), confirmOverwrite: false }
  );
  assert.equal(sync1.changed, true);
  assert.equal(sync1.hasConflict, false);
  assert.deepEqual(sync1.updatedFields, ["firstName", "lastName"]);
  assert.equal(incompleteUser.firstName, "امیر");
  assert.equal(incompleteUser.lastName, "رضایی");
  assert.equal(incompleteUser.fullName, "امیر رضایی");
  assert.equal(incompleteUser.nationalId, undefined);
  assert.equal(computeProfileState(incompleteUser).isProfileComplete, true);

  // Auto-fill resolver prioritizes saved user profile when form omits contact
  const resolved = resolveSubmittedContact(completeUser, {});
  assert.equal(resolved.firstName, "سارا");
  assert.equal(resolved.lastName, "احمدی");
  assert.equal(resolved.phone, "09129998877");

  // Differing name submitted WITHOUT confirmOverwrite does NOT silently overwrite
  const syncConflict = syncUserProfileFromSubmission(
    completeUser,
    { firstName: "زهرا", lastName: "احمدی", phone: "09129998877" },
    { usersMap: state.users, nowIso: new Date(NOW).toISOString(), confirmOverwrite: false }
  );
  assert.equal(syncConflict.changed, false);
  assert.equal(syncConflict.hasConflict, true);
  assert.equal(syncConflict.conflicts.length, 1);
  assert.equal(syncConflict.conflicts[0].field, "firstName");
  assert.equal(completeUser.firstName, "سارا");

  // With explicit confirmOverwrite=true, controlled update succeeds
  const syncConfirmed = syncUserProfileFromSubmission(
    completeUser,
    { firstName: "زهرا", lastName: "احمدی", phone: "09129998877" },
    { usersMap: state.users, nowIso: new Date(NOW).toISOString(), confirmOverwrite: true }
  );
  assert.equal(syncConfirmed.changed, true);
  assert.equal(completeUser.firstName, "زهرا");

  // Snapshot never contains nationalId even if present in overrides
  const snap = buildApplicantProfileSnapshot(completeUser, { nationalId: "0012345678", city: "تهران" });
  assert.equal(snap.sourceUserId, "user_beta");
  assert.equal("nationalId" in snap, false);
  assert.equal(snap.city, "تهران");
});

test("legacy migration strips nationalId from general user records and backfills snapshots", () => {
  const legacyState = {
    users: {
      "09120001122": {
        userId: "u_leg",
        fullName: "مریم کریمی",
        phone: "09120001122",
        nationalId: "0012345678",
        profileMeta: { city: "تهران", nationalCode: "0012345678" },
      },
    },
    unifiedMembershipRequests: [
      {
        id: "um_legacy",
        userId: "u_leg",
        userName: "مریم کریمی",
        userPhone: "09120001122",
        entitlementKey: "ENSEMBLE_SUBSCRIPTION",
        status: "ACTIVE",
      },
    ],
  };

  const res = migrateLegacyProfilesAndSnapshots(legacyState, new Date(NOW).toISOString());
  assert.equal(res.changed, true);
  assert.equal(res.stats.nationalIdFieldsRemoved, 2);
  assert.equal(legacyState.users["09120001122"].nationalId, undefined);
  assert.equal(legacyState.users["09120001122"].profileMeta.nationalCode, undefined);
  assert.equal(legacyState.users["09120001122"].firstName, "مریم");
  assert.equal(legacyState.users["09120001122"].lastName, "کریمی");
  assert.equal(legacyState.unifiedMembershipRequests[0].requestKind, "MEMBERSHIP");
  assert.equal(legacyState.unifiedMembershipRequests[0].applicantProfileSnapshot.migratedFromLegacy, true);
});

test("strict userId isolation & 30-day activation ONLY upon expert approval", () => {
  const state = makeState();
  const uAlpha = state.users["09121112233"];
  const uBeta = state.users["09129998877"];
  uAlpha.firstName = "امیر";
  uAlpha.lastName = "رضایی";

  const validNid = "0499370899";

  // Specialized club must require expert approval (permanent free, NOT auto-activated)
  const specReq = createUnifiedMembershipRequest(state, {
    user: uAlpha,
    entitlementKey: "SPECIALIZED_CLUB_MEMBER",
    requestKind: "MEMBERSHIP",
    nowMs: NOW,
  });
  assert.equal(specReq.ok, true);
  assert.equal(specReq.data.status, "PENDING");
  assert.equal(specReq.data.hasAccess, false);
  assert.equal(specReq.data.requiresSubscription, false);

  // CLUB_MEMBER & HOUSE_MEMBER must fail closed without active BTMO membership
  for (const btmoOnlyKey of ["CLUB_MEMBER", "HOUSE_MEMBER"]) {
    const blocked = createUnifiedMembershipRequest(state, {
      user: uAlpha,
      entitlementKey: btmoOnlyKey,
      requestKind: "MEMBERSHIP",
      nowMs: NOW,
    });
    assert.equal(blocked.ok, false);
    assert.equal(blocked.code, "BTMO_MEMBERSHIP_REQUIRED");
    const evalBlocked = evaluateUserAccess(state, uAlpha.userId, btmoOnlyKey, NOW);
    assert.equal(evalBlocked.allowed, false);
    assert.equal(evalBlocked.status, "BTMO_REQUIRED");
  }

  // Activate BTMO_SUBSCRIPTION first for uAlpha
  const btmoReq = createUnifiedMembershipRequest(state, {
    user: uAlpha,
    entitlementKey: "BTMO_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    nowMs: NOW,
  });
  assert.equal(btmoReq.ok, true);
  applyAdminMembershipAction(state, {
    recordId: btmoReq.data.id,
    action: "APPROVE",
    admin: { username: "expert_btmo", role: "Moderator" },
    nowMs: NOW + 1_000,
  });

  const keys30d = [
    "ENSEMBLE_SUBSCRIPTION",
    "AMBASSADOR_PORTAL",
    "GOLDEN_ANGELS_PORTAL",
    "ATLAS_PORTAL",
    "CLUB_MEMBER",
    "HOUSE_MEMBER",
  ];

  for (const key of keys30d) {
    const needsNid = key === "AMBASSADOR_PORTAL" || key === "GOLDEN_ANGELS_PORTAL" || key === "ATLAS_PORTAL";
    const createRes = createUnifiedMembershipRequest(state, {
      user: uAlpha,
      entitlementKey: key,
      requestKind: "MEMBERSHIP",
      nationalId: needsNid ? validNid : "",
      nowMs: NOW,
    });
    assert.equal(createRes.ok, true, `Expected ${key} request to succeed`);
    assert.equal(createRes.data.status, "PENDING");
    assert.equal(createRes.data.hasAccess, false);
    assert.equal(createRes.data.endAtMs, 0);

    // Before expert approval: access MUST remain denied and NOT BTMO-eligible
    const preAccess = evaluateUserAccess(state, uAlpha.userId, key, NOW);
    assert.equal(preAccess.allowed, false);
    assert.equal(preAccess.status, "PENDING");
    assert.equal(preAccess.btmoEligible, false);

    // User Beta must be completely isolated
    const betaAccess = evaluateUserAccess(state, uBeta.userId, key, NOW);
    assert.equal(betaAccess.allowed, false);
    assert.equal(betaAccess.status, "BTMO_REQUIRED" === betaAccess.status ? "BTMO_REQUIRED" : "NONE");

    // Expert approves -> activates exact 30-day countdown
    const approveRes = applyAdminMembershipAction(state, {
      recordId: createRes.data.id,
      action: "APPROVE",
      admin: { username: "expert_1", role: "Moderator" },
      nowMs: NOW + 60_000,
    });
    assert.equal(approveRes.ok, true);
    assert.equal(approveRes.data.record.status, "ACTIVE");
    assert.equal(approveRes.data.record.endAtMs, NOW + 60_000 + THIRTY_DAYS_MS);

    const postAccess = evaluateUserAccess(state, uAlpha.userId, key, NOW + 60_000);
    assert.equal(postAccess.allowed, true);
    assert.equal(postAccess.status, "ACTIVE");

    if (key === "CLUB_MEMBER" || key === "HOUSE_MEMBER") {
      assert.equal(postAccess.btmoEligible, true);
      assert.equal(postAccess.btmoStatusLabelFa, "مجاز برای BTMO");
    } else {
      assert.equal(postAccess.btmoEligible, false);
    }

    // Beta still has no access
    assert.equal(evaluateUserAccess(state, uBeta.userId, key, NOW + 60_000).allowed, false);
  }
});

test("renewal workflow preserves active access, prevents duplicates, extends +30d from existing endAtMs, and handles post-expiry or rejected renewal", () => {
  const state = makeState();
  const uBeta = state.users["09129998877"];

  // Seed active BTMO membership for uBeta (required for CLUB_MEMBER)
  const btmoReq = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "BTMO_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    nowMs: NOW - 10_000,
  });
  assert.equal(btmoReq.ok, true);
  applyAdminMembershipAction(state, {
    recordId: btmoReq.data.id,
    action: "APPROVE",
    admin: { username: "expert_btmo", role: "Moderator" },
    nowMs: NOW - 5_000,
  });

  // 1. Initial membership & approval for CLUB_MEMBER
  const req = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "MEMBERSHIP",
    nowMs: NOW,
  });
  assert.equal(req.ok, true);

  // Duplicate initial membership blocked while pending
  const dupInit = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "MEMBERSHIP",
    nowMs: NOW + 1000,
  });
  assert.equal(dupInit.ok, false);
  assert.equal(dupInit.status, 409);

  const approveTime = NOW + 5000;
  applyAdminMembershipAction(state, {
    recordId: req.data.id,
    action: "APPROVE",
    admin: { username: "expert_club", role: "Moderator" },
    nowMs: approveTime,
  });
  const firstEndMs = approveTime + THIRTY_DAYS_MS;

  // Duplicate initial membership blocked when ACTIVE -> instructs to use renewal
  const alreadyAct = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "MEMBERSHIP",
    nowMs: approveTime + 2000,
  });
  assert.equal(alreadyAct.ok, false);
  assert.equal(alreadyAct.code, "ALREADY_ACTIVE");

  // 2. Submit RENEWAL request at day 26 (still ACTIVE with 4 days left)
  const day26 = approveTime + 26 * DAY_MS;
  const ren1 = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "RENEWAL",
    nowMs: day26,
  });
  assert.equal(ren1.ok, true);
  assert.equal(ren1.data.requestKind, "RENEWAL");
  assert.equal(ren1.data.effectiveUiStatus, "RENEWAL_PENDING");

  // While renewal is pending: user STILL has active access & مجاز برای BTMO badge, AND effectiveUiStatus === "RENEWAL_PENDING"
  const accessWhilePendingRen = evaluateUserAccess(state, uBeta.userId, "CLUB_MEMBER", day26 + 1000);
  assert.equal(accessWhilePendingRen.allowed, true);
  assert.equal(accessWhilePendingRen.status, "ACTIVE");
  assert.equal(accessWhilePendingRen.effectiveUiStatus, "RENEWAL_PENDING");
  assert.equal(accessWhilePendingRen.hasPendingRenewal, true);
  assert.equal(accessWhilePendingRen.btmoEligible, true);
  assert.equal(accessWhilePendingRen.btmoStatusLabelFa, "مجاز برای BTMO");

  // Duplicate concurrent renewal blocked
  const dupRen = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "RENEWAL",
    nowMs: day26 + 2000,
  });
  assert.equal(dupRen.ok, false);
  assert.equal(dupRen.code, "DUPLICATE_RENEWAL_REQUEST");

  // 3. Reject renewal first -> primary active subscription remains valid, rejectionReason stored
  const rejTime = day26 + 10_000;
  const rejRes = applyAdminMembershipAction(state, {
    recordId: ren1.data.id,
    action: "REJECT",
    admin: { username: "expert_club", role: "Moderator" },
    note: "مدارک تمدید کامل نبود",
    nowMs: rejTime,
  });
  assert.equal(rejRes.ok, true);
  assert.equal(rejRes.data.record.rejectionReason, "مدارک تمدید کامل نبود");

  const accessAfterReject = evaluateUserAccess(state, uBeta.userId, "CLUB_MEMBER", rejTime + 1000);
  assert.equal(accessAfterReject.allowed, true);
  assert.equal(accessAfterReject.effectiveUiStatus, "ACTIVE");
  assert.equal(accessAfterReject.latestRejectionReason, "مدارک تمدید کامل نبود");

  // 4. Submit another RENEWAL and APPROVE while still active -> extends +30d from existing firstEndMs (preserving remaining 4 days)
  const ren2Time = day26 + 20_000;
  const ren2 = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "RENEWAL",
    nowMs: ren2Time,
  });
  assert.equal(ren2.ok, true);
  const approveRen2Time = ren2Time + 5000;
  const approveRen2 = applyAdminMembershipAction(state, {
    recordId: ren2.data.id,
    action: "APPROVE",
    admin: { username: "expert_club", role: "Moderator" },
    nowMs: approveRen2Time,
  });
  assert.equal(approveRen2.ok, true);
  assert.equal(approveRen2.data.record.endAtMs, firstEndMs + THIRTY_DAYS_MS);

  const accessAfterExtend = evaluateUserAccess(state, uBeta.userId, "CLUB_MEMBER", approveRen2Time + 1000);
  assert.equal(accessAfterExtend.allowed, true);
  assert.equal(accessAfterExtend.endAtMs, firstEndMs + THIRTY_DAYS_MS);

  // 5. After CLUB_MEMBER expiration (while BTMO membership remains valid): auto-expire triggers, access denied & BTMO badge revoked; renewal starts fresh 30d from approval timestamp
  const btmoRecord = state.unifiedMembershipRequests.find((r) => r.entitlementKey === "BTMO_SUBSCRIPTION" && r.userId === uBeta.userId);
  if (btmoRecord) btmoRecord.endAtMs = firstEndMs + 3 * THIRTY_DAYS_MS;
  const afterExpiry = firstEndMs + THIRTY_DAYS_MS + 1000;
  const sweep = runMembershipLifecycleSweep(state, { nowMs: afterExpiry });
  assert.equal(sweep.newlyExpired.length > 0, true);
  const expiredAccess = evaluateUserAccess(state, uBeta.userId, "CLUB_MEMBER", afterExpiry);
  assert.equal(expiredAccess.allowed, false);
  assert.equal(expiredAccess.status, "EXPIRED");
  assert.equal(expiredAccess.btmoEligible, false);

  const renAfterExp = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "CLUB_MEMBER",
    requestKind: "RENEWAL",
    nowMs: afterExpiry + 1000,
  });
  assert.equal(renAfterExp.ok, true);
  const postExpiryApprove = afterExpiry + 60_000;
  applyAdminMembershipAction(state, {
    recordId: renAfterExp.data.id,
    action: "APPROVE",
    admin: { username: "expert_club", role: "Moderator" },
    nowMs: postExpiryApprove,
  });
  const renewedAfterExpAccess = evaluateUserAccess(state, uBeta.userId, "CLUB_MEMBER", postExpiryApprove + 100);
  assert.equal(renewedAfterExpAccess.allowed, true);
  assert.equal(renewedAfterExpAccess.endAtMs, postExpiryApprove + THIRTY_DAYS_MS);
  assert.equal(renewedAfterExpAccess.btmoEligible, true);

  // Verify audit logs captured lifecycle transitions
  const adminList = listUnifiedMembershipsForAdmin(state, { category: "ALL", nowMs: postExpiryApprove + 100 });
  const actions = adminList.auditLogs.map((a) => a.action);
  assert.ok(actions.includes("REQUEST_CREATED"));
  assert.ok(actions.includes("RENEWAL_REQUEST_CREATED"));
  assert.ok(actions.includes("APPROVE"));
  assert.ok(actions.includes("REJECT"));
  assert.ok(actions.includes("AUTO_EXPIRE"));
});

test("Atlas national ID is strictly validated, isolated in atlasRestrictedIdentities, and masked for unauthorized reviewers", () => {
  const validNid = "0499370899"; // valid Iranian national ID (check digit verified)
  assert.equal(isValidIranianNationalId(validNid).valid, true);
  assert.equal(isValidIranianNationalId("۰۴۹۹۳۷۰۸۹۹").valid, true);
  assert.equal(isValidIranianNationalId("1111111111").valid, false);
  assert.equal(isValidIranianNationalId("0499370890").valid, false);
  assert.equal(maskNationalId(validNid), "******0899");

  const state = makeState();
  const uBeta = state.users["09129998877"];

  // Missing or invalid national ID is rejected for ATLAS_PORTAL
  const badAtlas = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "ATLAS_PORTAL",
    nationalId: "1234567890",
    nowMs: NOW,
  });
  assert.equal(badAtlas.ok, false);
  assert.equal(badAtlas.status, 400);

  // Valid national ID is saved in restricted vault only
  const goodAtlas = createUnifiedMembershipRequest(state, {
    user: uBeta,
    entitlementKey: "ATLAS_PORTAL",
    nationalId: "۰۴۹۹۳۷۰۸۹۹",
    nowMs: NOW,
  });
  assert.equal(goodAtlas.ok, true);
  assert.equal(uBeta.nationalId, undefined);
  assert.equal(goodAtlas.data.maskedNationalId, "******0899");
  assert.equal(goodAtlas.data.restrictedNationalId, undefined); // User view never exposes raw ID back blindly

  // User listing never returns raw nationalId
  const userOverview = listUnifiedMembershipsForUser(state, uBeta.userId, NOW);
  const atlasUserRec = userOverview.records.find((r) => r.entitlementKey === "ATLAS_PORTAL");
  assert.ok(atlasUserRec);
  assert.equal(atlasUserRec.restrictedNationalId, undefined);
  assert.equal(atlasUserRec.maskedNationalId, "******0899");

  // Unauthorized admin does NOT receive restrictedNationalId
  const nonAtlasAdminView = listUnifiedMembershipsForAdmin(state, {
    category: "ATLAS",
    nowMs: NOW,
    canViewAtlasNationalId: false,
  });
  assert.equal(nonAtlasAdminView.records.length, 1);
  assert.equal(nonAtlasAdminView.records[0].restrictedNationalId, undefined);
  assert.equal(nonAtlasAdminView.records[0].maskedNationalId, "******0899");

  // Authorized Atlas expert DOES receive restrictedNationalId
  const atlasAdminView = listUnifiedMembershipsForAdmin(state, {
    category: "ATLAS",
    nowMs: NOW,
    canViewAtlasNationalId: true,
  });
  assert.equal(atlasAdminView.records.length, 1);
  assert.equal(atlasAdminView.records[0].restrictedNationalId, validNid);
  assert.equal(atlasAdminView.counts.atlasPending, 1);
});
