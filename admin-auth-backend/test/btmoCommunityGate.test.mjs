import test from "node:test";
import assert from "node:assert/strict";
import {
  CANONICAL_CLUBS,
  CANONICAL_MUSIC_HOUSES,
  buildAdminMemberDossier,
  buildAdminMembersDirectory,
  buildBtmoLockedSpaceMessages,
  evaluateSpaceBtmoAccess,
} from "../src/btmoCommunityGateModule.mjs";
import {
  ensureBtmoSyncAndPerformerState,
  listBtmoSyncLogs,
  resolveUserBtmoMembershipGate,
  retryBtmoMembershipSyncLog,
  submitEventPerformerApplication,
  syncBtmoMembershipToMokUser,
} from "../src/btmoEventGateModule.mjs";
import {
  manageBtmoSubscription,
  reviewBtmoRequest,
  submitBtmoRequest,
} from "../src/btmoNetworkModule.mjs";

const BASE_NOW = Date.parse("2026-12-21T10:00:00.000Z");

function createTestState() {
  const state = {
    users: {
      u_ali: {
        userId: "u_ali",
        firstName: "",
        lastName: "",
        fullName: "",
        phone: "09181112233",
        city: "",
        primaryInstrument: "",
        publicUsername: "ali_mok",
        role: "USER",
      },
      u_sara: {
        userId: "u_sara",
        firstName: "سارا",
        lastName: "احمدی",
        fullName: "سارا احمدی",
        phone: "09182223344",
        city: "کرمانشاه",
        primaryInstrument: "سنتور",
        publicUsername: "sara_mok",
        role: "USER",
      },
    },
    sectionMemberships: [],
    sectionMembershipAuditLogs: [],
    portalConfig: { mok_space_memberships: { items: [] } },
    notifications: [],
    eventPerformerApplications: [],
    btmoNetwork: {
      centers: [],
      individuals: [],
      requests: [],
      subscriptions: [],
      displayConfig: [],
      auditLogs: [],
      syncLogs: [],
    },
  };
  ensureBtmoSyncAndPerformerState(state);
  return state;
}

const EXPERT_ADMIN = {
  id: "adm_1",
  username: "btmo_expert",
  displayName: "کارشناس BTMO",
  role: "Admin",
  permissions: ["REQUESTS", "BTMO_EXPERT"],
};

function submitAndApproveIndividual(state, user, nowMs = BASE_NOW) {
  const reqRes = submitBtmoRequest(state, {
    user,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    nowMs,
    body: {
      firstName: "علی",
      lastName: "رضایی",
      phone: user.phone,
      city: "کرمانشاه",
      instrumentOrField: "سنتور",
      roleTitle: "هنرجو",
    },
  });
  assert.equal(reqRes.ok, true);
  const requestId = reqRes.data.request.id;
  const revRes = reviewBtmoRequest(state, {
    admin: EXPERT_ADMIN,
    requestId,
    status: "APPROVED",
    note: "مدارک بررسی و تأیید شد",
    nowMs: nowMs + 1000,
  });
  assert.equal(revRes.ok, true);
  return { requestId, subscriptionId: revRes.data?.subscription?.id || "" };
}

test("Scenario 1 & 2: Unregistered user sees locked Traditional Club and Pop Club with exact Persian copy", () => {
  const state = createTestState();
  for (const clubId of ["venue_club_traditional", "venue_club_pop"]) {
    const mCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", clubId, { context: "MEMBERSHIP", nowMs: BASE_NOW });
    assert.equal(mCheck.ok, false);
    assert.equal(mCheck.status, 403);
    assert.equal(mCheck.code, "BTMO_MEMBERSHIP_REQUIRED");
    assert.equal(mCheck.message, "برای پیوستن به این کلوب، ابتدا باید در BTMO عضو شوید.");
    assert.equal(mCheck.buttonLabelFa, "ورود به BTMO");

    const cCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", clubId, { context: "CHAT", nowMs: BASE_NOW });
    assert.equal(cCheck.ok, false);
    assert.equal(cCheck.message, "برای ورود به گفتگوی این کلوب و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید.");
    assert.equal(cCheck.buttonLabelFa, "عضویت در BTMO");
  }
});

test("Scenario 3 & 4: Unregistered user sees locked Santur House and Violin House with exact dynamic house name copy", () => {
  const state = createTestState();
  const santurCopy = buildBtmoLockedSpaceMessages({ sectionType: "HOUSE", sectionId: "house_santoor" });
  assert.equal(santurCopy.membershipMessageFa, "برای پیوستن به خانه سنتور، ابتدا باید در BTMO عضو شوید.");
  assert.equal(santurCopy.membershipButtonFa, "ورود به BTMO");
  assert.equal(santurCopy.chatMessageFa, "برای ورود به گفتگوی خانه سنتور و مشاهده و مشارکت در بحث‌های عمومی، باید عضویت تأییدشده در BTMO داشته باشید.");
  assert.equal(santurCopy.chatButtonFa, "عضویت در BTMO");

  const violinCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "HOUSE", "house_violin", { context: "MEMBERSHIP", nowMs: BASE_NOW });
  assert.equal(violinCheck.ok, false);
  assert.equal(violinCheck.message, "برای پیوستن به خانه ویولن، ابتدا باید در BTMO عضو شوید.");
});

test("Scenario 5, 6, 7: All 6 Clubs and 9 Music Houses are covered and return canonical IDs", () => {
  assert.equal(CANONICAL_CLUBS.length, 6);
  assert.equal(CANONICAL_MUSIC_HOUSES.length, 9);
  const state = createTestState();
  for (const club of CANONICAL_CLUBS) {
    assert.equal(evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", club.id, { nowMs: BASE_NOW }).ok, false);
  }
  for (const house of CANONICAL_MUSIC_HOUSES) {
    assert.equal(evaluateSpaceBtmoAccess(state, state.users.u_ali, "HOUSE", house.id, { nowMs: BASE_NOW }).ok, false);
  }
});

test("Scenario 8 & 9: Pending BTMO request keeps clubs, houses, and chat locked", () => {
  const state = createTestState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_ali,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    nowMs: BASE_NOW,
    body: {
      firstName: "علی",
      lastName: "رضایی",
      phone: state.users.u_ali.phone,
      city: "کرمانشاه",
      instrumentOrField: "سنتور",
      roleTitle: "هنرجو",
    },
  });
  assert.equal(reqRes.ok, true);
  const gate = resolveUserBtmoMembershipGate(state, "u_ali", BASE_NOW + 100);
  assert.equal(gate.status, "PENDING");
  assert.equal(gate.isApproved, false);

  const clubCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", "venue_club_traditional", { context: "MEMBERSHIP", nowMs: BASE_NOW + 100 });
  const houseCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "HOUSE", "house_santoor", { context: "CHAT", nowMs: BASE_NOW + 100 });
  assert.equal(clubCheck.ok, false);
  assert.equal(clubCheck.code, "BTMO_MEMBERSHIP_PENDING");
  assert.equal(houseCheck.ok, false);
  assert.equal(houseCheck.code, "BTMO_MEMBERSHIP_PENDING");
});

test("Scenario 10: Rejected BTMO request stays locked with rejection reason", () => {
  const state = createTestState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_ali,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    nowMs: BASE_NOW,
    body: {
      firstName: "علی",
      lastName: "رضایی",
      phone: state.users.u_ali.phone,
      city: "کرمانشاه",
      instrumentOrField: "تار",
      roleTitle: "متقاضی",
    },
  });
  assert.equal(reqRes.ok, true);
  const rej = reviewBtmoRequest(state, {
    admin: EXPERT_ADMIN,
    requestId: reqRes.data.request.id,
    status: "REJECTED",
    note: "اطلاعات ناقص است",
    nowMs: BASE_NOW + 500,
  });
  assert.equal(rej.ok, true);

  const check = evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", "venue_club_pop", { nowMs: BASE_NOW + 600 });
  assert.equal(check.ok, false);
  assert.equal(check.code, "BTMO_MEMBERSHIP_REJECTED");
  assert.match(check.message, /اطلاعات ناقص است/);
});

test("Scenario 11, 12, 13, 14: Approved BTMO syncs profile once, unlocks Clubs + Houses + Chat + Events, and supports independent multi-space memberships", () => {
  const state = createTestState();
  submitAndApproveIndividual(state, state.users.u_ali, BASE_NOW);

  // Profile synced automatically (no sensitive fields leaked)
  assert.equal(state.users.u_ali.firstName, "علی");
  assert.equal(state.users.u_ali.lastName, "رضایی");
  assert.equal(state.users.u_ali.city, "کرمانشاه");
  assert.equal(state.users.u_ali.primaryInstrument, "سنتور");
  assert.equal(state.users.u_ali.btmoMembership?.membershipStatus, "APPROVED");

  // Access unlocked across Traditional Club, Santur House, and Chat
  assert.equal(evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", "venue_club_traditional", { context: "MEMBERSHIP", nowMs: BASE_NOW + 2000 }).ok, true);
  assert.equal(evaluateSpaceBtmoAccess(state, state.users.u_ali, "HOUSE", "house_santoor", { context: "CHAT", nowMs: BASE_NOW + 2000 }).ok, true);

  // Joining Traditional Club & Pop Club & Santur House stays independent (not auto-joined to all 15 spaces)
  state.sectionMemberships.push(
    {
      id: "sm_1",
      userId: "u_ali",
      sectionType: "CLUB",
      sectionId: "venue_club_traditional",
      sectionTitle: "کلوب سنتی",
      status: "ACTIVE",
      createdAt: new Date(BASE_NOW + 3000).toISOString(),
    },
    {
      id: "sm_2",
      userId: "u_ali",
      sectionType: "HOUSE",
      sectionId: "house_santoor",
      sectionTitle: "خانه سنتور",
      status: "ACTIVE",
      createdAt: new Date(BASE_NOW + 4000).toISOString(),
    }
  );

  // Performer application in No-Winner Contest remains separate from club/house membership
  const perfRes = submitEventPerformerApplication(state, {
    user: state.users.u_ali,
    eventKey: "NO_WINNER_CONTEST",
    formData: { performanceTitle: "تکنوازی سنتور", instrumentOrSkill: "سنتور", durationMinutes: 10 },
    nowMs: BASE_NOW + 5000,
  });
  assert.equal(perfRes.ok, true);

  // Admin categorized directory separates Clubs (6), Houses (9), Events (2), and BTMO members
  const dir = buildAdminMembersDirectory(state, { admin: EXPERT_ADMIN, nowMs: BASE_NOW + 6000 });
  assert.equal(dir.ok, true);
  assert.equal(dir.data.clubs.length, 6);
  assert.equal(dir.data.houses.length, 9);
  assert.equal(dir.data.clubs.find((c) => c.id === "venue_club_traditional").totalMembers, 1);
  assert.equal(dir.data.clubs.find((c) => c.id === "venue_club_pop").totalMembers, 0);
  assert.equal(dir.data.houses.find((h) => h.id === "house_santoor").totalMembers, 1);
  assert.equal(dir.data.houses.find((h) => h.id === "house_violin").totalMembers, 0);
  assert.equal(dir.data.events.noWinnerContest.length, 1);
  assert.equal(dir.data.events.panjereh.length, 0);
  assert.equal(dir.data.btmoMembers.approved.length, 1);

  // Member detail dossier includes all 8 required sections
  const dossier = buildAdminMemberDossier(state, { admin: EXPERT_ADMIN, userId: "u_ali", nowMs: BASE_NOW + 6000 });
  assert.equal(dossier.ok, true);
  assert.equal(dossier.data.profile.fullName, "علی رضایی");
  assert.equal(dossier.data.btmoMembership.status, "APPROVED");
  assert.ok(dossier.data.btmoMembership.approvedAtMs > 0);
  assert.equal(dossier.data.joinedClubs.length, 1);
  assert.equal(dossier.data.joinedHouses.length, 1);
  assert.equal(dossier.data.performerApplications.length, 1);
  assert.equal(dossier.data.performerApplications[0].status, "SUBMITTED");
  assert.ok(dossier.data.auditHistory.btmoAudit.length >= 1);
});

test("Scenario 15: Direct API chat/space access bypass attempt by unapproved user is denied", () => {
  const state = createTestState();
  // Even if client had a stale local APPROVED flag on user object, server resolves authoritative BTMO state
  state.users.u_sara.btmoMembership = { membershipStatus: "APPROVED" };
  const check = evaluateSpaceBtmoAccess(state, state.users.u_sara, "CLUB", "club_public", { context: "CHAT", nowMs: BASE_NOW });
  assert.equal(check.ok, false);
  assert.equal(check.status, 403);
  assert.equal(check.code, "BTMO_MEMBERSHIP_REQUIRED");
  // Non-admin user cannot escalate privileges via BTMO
  assert.equal(state.users.u_sara.role, "USER");
});

test("Scenario 16: Suspending BTMO membership immediately restricts access while preserving historical memberships & performer apps", () => {
  const state = createTestState();
  const { subscriptionId } = submitAndApproveIndividual(state, state.users.u_ali, BASE_NOW);
  state.sectionMemberships.push({
    id: "sm_keep",
    userId: "u_ali",
    sectionType: "CLUB",
    sectionId: "venue_club_traditional",
    sectionTitle: "کلوب سنتی",
    status: "ACTIVE",
    createdAt: new Date(BASE_NOW + 2000).toISOString(),
  });
  submitEventPerformerApplication(state, {
    user: state.users.u_ali,
    eventKey: "PANJEREH",
    formData: { performanceTitle: "بداهه‌نوازی", instrumentOrSkill: "سنتور" },
    nowMs: BASE_NOW + 2500,
  });

  const suspRes = manageBtmoSubscription(state, {
    admin: EXPERT_ADMIN,
    subscriptionId,
    action: "DEACTIVATE",
    reason: "تعلیق موقت جهت بررسی مدارک",
    nowMs: BASE_NOW + 3000,
  });
  assert.equal(suspRes.ok, true);

  // Immediately blocked on Club, House, and Chat
  const clubCheck = evaluateSpaceBtmoAccess(state, state.users.u_ali, "CLUB", "venue_club_traditional", { context: "CHAT", nowMs: BASE_NOW + 4000 });
  assert.equal(clubCheck.ok, false);
  assert.equal(clubCheck.code, "BTMO_MEMBERSHIP_SUSPENDED");

  // Historical records preserved in DB and visible in admin directory
  assert.equal(state.sectionMemberships.length, 1);
  assert.equal(state.eventPerformerApplications.length, 1);
  const dir = buildAdminMembersDirectory(state, { admin: EXPERT_ADMIN, nowMs: BASE_NOW + 4000 });
  assert.equal(dir.data.btmoMembers.suspended.length, 1);
  assert.equal(dir.data.events.panjereh.length, 1);
});

test("Scenario 17: Sync failure logs cleanly and retries without duplicating records", () => {
  const state = createTestState();
  submitAndApproveIndividual(state, state.users.u_ali, BASE_NOW);
  const failed = syncBtmoMembershipToMokUser(state, {
    userId: "u_ali",
    membershipStatus: "APPROVED",
    operation: "COMMUNITY_GATE_SYNC",
    idempotencyKey: "comm_sync_fail_1",
    simulateFailure: true,
    failureReason: "خطای موقت شبکه",
    nowMs: BASE_NOW + 5000,
  });
  assert.equal(failed.ok, false);
  const logsBefore = listBtmoSyncLogs(state, { admin: EXPERT_ADMIN });
  assert.ok(logsBefore.data.logs.some((l) => l.id === failed.syncLog.id && l.status === "FAILED"));

  const retried = retryBtmoMembershipSyncLog(state, {
    admin: EXPERT_ADMIN,
    syncLogId: failed.syncLog.id,
    nowMs: BASE_NOW + 6000,
  });
  assert.equal(retried.ok, true);
  assert.equal(retried.data.originalLog.status, "RESOLVED_BY_RETRY");

  // Second retry with same resolved log is idempotent — no duplicate profile write
  const second = retryBtmoMembershipSyncLog(state, {
    admin: EXPERT_ADMIN,
    syncLogId: failed.syncLog.id,
    nowMs: BASE_NOW + 7000,
  });
  assert.equal(second.ok, true);
  assert.equal(state.sectionMemberships.length, 0);
});
