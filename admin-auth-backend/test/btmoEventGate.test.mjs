import test from "node:test";
import assert from "node:assert/strict";
import {
  BTMO_STATUS_MESSAGES_FA,
  EVENT_META,
  ensureBtmoSyncAndPerformerState,
  listAdminPerformerApplications,
  listBtmoSyncLogs,
  listMyPerformerApplications,
  resolveUserBtmoMembershipGate,
  retryBtmoMembershipSyncLog,
  reviewEventPerformerApplication,
  submitEventPerformerApplication,
  syncBtmoMembershipToMokUser,
} from "../src/btmoEventGateModule.mjs";
import {
  manageBtmoSubscription,
  reviewBtmoRequest,
  runBtmoLifecycleSweep,
  submitBtmoRequest,
} from "../src/btmoNetworkModule.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;
const BASE_NOW = 1_760_000_000_000;

function makeBaseState() {
  return {
    users: {
      u_unreg: { userId: "u_unreg", firstName: "سارا", lastName: "احمدی", fullName: "سارا احمدی", phone: "09180000001", city: "کرمانشاه" },
      u_pending: { userId: "u_pending", firstName: "آرش", lastName: "کریمی", fullName: "آرش کریمی", phone: "09180000002", city: "کرمانشاه" },
      u_rejected: { userId: "u_rejected", firstName: "نازنین", lastName: "مرادی", fullName: "نازنین مرادی", phone: "09180000003", city: "اسلام‌آباد غرب" },
      u_artist: { userId: "u_artist", firstName: "", lastName: "", fullName: "", phone: "09180000004", city: "" },
      u_other: { userId: "u_other", firstName: "مهدی", lastName: "رضایی", fullName: "مهدی رضایی", phone: "09180000005", city: "کرمانشاه" },
    },
    notifications: [],
    legacyPreservedRecords: [{ id: "old_1", note: "must-stay-intact" }],
  };
}

const btmoExpertAdmin = { id: "adm_1", username: "expert1", displayName: "کارشناس BTMO", role: "Admin", permissions: ["BTMO_EXPERT", "REQUESTS"] };
const regularUser = { userId: "u_unreg", role: "USER", permissions: [] };

test("Scenario 1 & 2: Unregistered user is locked in both No-Winner Contest and Panjereh with exact Persian copy", () => {
  const state = makeBaseState();
  const gate = resolveUserBtmoMembershipGate(state, "u_unreg", BASE_NOW);
  assert.equal(gate.status, "NOT_REGISTERED");
  assert.equal(gate.isApproved, false);

  const contestAttempt = submitEventPerformerApplication(state, {
    user: { userId: "u_unreg" },
    eventKey: "NO_WINNER_CONTEST",
    formData: { instrumentOrSkill: "تار" },
    nowMs: BASE_NOW,
  });
  assert.equal(contestAttempt.ok, false);
  assert.equal(contestAttempt.status, 403);
  assert.equal(contestAttempt.code, "BTMO_MEMBERSHIP_REQUIRED");
  assert.equal(contestAttempt.message, EVENT_META.NO_WINNER_CONTEST.lockedMessageFa);

  const panjerehAttempt = submitEventPerformerApplication(state, {
    user: { userId: "u_unreg" },
    eventKey: "PANJEREH",
    formData: { experience: "۵ سال سابقه اجرا" },
    nowMs: BASE_NOW,
  });
  assert.equal(panjerehAttempt.ok, false);
  assert.equal(panjerehAttempt.status, 403);
  assert.equal(panjerehAttempt.code, "BTMO_MEMBERSHIP_REQUIRED");
  assert.equal(panjerehAttempt.message, EVENT_META.PANJEREH.lockedMessageFa);
});

test("Scenario 3 & 4: Pending BTMO membership remains locked in both events", () => {
  const state = makeBaseState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_pending,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "آرش",
      lastName: "کریمی",
      phone: "09180000002",
      roleTitle: "هنرجو",
      instrumentOrField: "سه‌تار",
      city: "کرمانشاه",
    },
    nowMs: BASE_NOW,
  });
  assert.equal(reqRes.ok, true);

  const gate = resolveUserBtmoMembershipGate(state, "u_pending", BASE_NOW);
  assert.equal(gate.status, "PENDING");
  assert.equal(gate.isApproved, false);

  for (const eventKey of ["NO_WINNER_CONTEST", "PANJEREH"]) {
    const attempt = submitEventPerformerApplication(state, {
      user: { userId: "u_pending" },
      eventKey,
      formData: { instrumentOrSkill: "سه‌تار", experience: "سابقه اجرا" },
      nowMs: BASE_NOW,
    });
    assert.equal(attempt.ok, false);
    assert.equal(attempt.status, 403);
    assert.equal(attempt.code, "BTMO_MEMBERSHIP_PENDING");
    assert.equal(attempt.message, BTMO_STATUS_MESSAGES_FA.PENDING);
  }
});

test("Scenario 5: Rejected BTMO membership stays locked and exposes rejection reason", () => {
  const state = makeBaseState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_rejected,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "نازنین",
      lastName: "مرادی",
      phone: "09180000003",
      roleTitle: "متقاضی",
      instrumentOrField: "کمانچه",
      city: "اسلام‌آباد غرب",
    },
    nowMs: BASE_NOW,
  });
  assert.equal(reqRes.ok, true);

  const rev = reviewBtmoRequest(state, {
    admin: btmoExpertAdmin,
    requestId: reqRes.data.request.id,
    status: "REJECTED",
    note: "شماره تماس و معرفی‌نامه ناقص است.",
    nowMs: BASE_NOW + 1000,
  });
  assert.equal(rev.ok, true);

  const gate = resolveUserBtmoMembershipGate(state, "u_rejected", BASE_NOW + 2000);
  assert.equal(gate.status, "REJECTED");
  assert.equal(gate.isApproved, false);
  assert.equal(gate.rejectionReason, "شماره تماس و معرفی‌نامه ناقص است.");
  assert.equal(state.users.u_rejected.btmoMembership.membershipStatus, "REJECTED");

  const attempt = submitEventPerformerApplication(state, {
    user: { userId: "u_rejected" },
    eventKey: "NO_WINNER_CONTEST",
    formData: { instrumentOrSkill: "کمانچه" },
    nowMs: BASE_NOW + 2000,
  });
  assert.equal(attempt.ok, false);
  assert.equal(attempt.code, "BTMO_MEMBERSHIP_REJECTED");
  assert.ok(attempt.message.includes("ناقص است"));
});

test("Scenarios 6, 7, 8, 9: Approved BTMO syncs safe profile to MOK, unlocks both events independently, and never auto-approves performer apps", () => {
  const state = makeBaseState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_artist,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "کاوه",
      lastName: "محمدی",
      phone: "09180000004",
      roleTitle: "هنرجو",
      instrumentOrField: "تنبور",
      city: "صحنه",
    },
    nowMs: BASE_NOW,
  });
  assert.equal(reqRes.ok, true);

  const approveRes = reviewBtmoRequest(state, {
    admin: btmoExpertAdmin,
    requestId: reqRes.data.request.id,
    status: "APPROVED",
    note: "هویت و مهارت تأیید شد",
    nowMs: BASE_NOW + 5000,
  });
  assert.equal(approveRes.ok, true);
  assert.equal(approveRes.data.membershipGate.status, "APPROVED");
  assert.equal(approveRes.data.syncLog.status, "SUCCESS");

  // Scenario 7: Profile synced safely (fills blank fields, excludes sensitive keys)
  assert.equal(state.users.u_artist.firstName, "کاوه");
  assert.equal(state.users.u_artist.lastName, "محمدی");
  assert.equal(state.users.u_artist.city, "صحنه");
  assert.equal(state.users.u_artist.primaryInstrument, "تنبور");
  assert.equal(state.users.u_artist.btmoMembership.membershipStatus, "APPROVED");
  assert.equal(state.users.u_artist.btmoMembership.membershipRole, "هنرجو");
  assert.equal("nationalId" in state.users.u_artist.btmoMembership, false);
  assert.equal("passwordHash" in state.users.u_artist.btmoMembership, false);

  // Scenario 8: Submit NO_WINNER_CONTEST performer application (status SUBMITTED, NOT auto-APPROVED)
  const contestApp = submitEventPerformerApplication(state, {
    user: { userId: "u_artist" },
    eventKey: "NO_WINNER_CONTEST",
    formData: { performanceTitle: "مقام صحنه", instrumentOrSkill: "تنبور", notes: "اجرای تک‌نوازی" },
    nowMs: BASE_NOW + 10_000,
  });
  assert.equal(contestApp.ok, true);
  assert.equal(contestApp.status, 201);
  assert.equal(contestApp.data.application.status, "SUBMITTED");
  assert.equal(contestApp.data.application.applicantSnapshot.fullName, "کاوه محمدی");
  assert.equal(contestApp.data.application.applicantSnapshot.phone, "09180000004");

  // Duplicate active application for same event is blocked (409)
  const dupContest = submitEventPerformerApplication(state, {
    user: { userId: "u_artist" },
    eventKey: "NO_WINNER_CONTEST",
    formData: { performanceTitle: "تکراری" },
    nowMs: BASE_NOW + 11_000,
  });
  assert.equal(dupContest.ok, false);
  assert.equal(dupContest.status, 409);
  assert.equal(dupContest.code, "DUPLICATE_ACTIVE_APPLICATION");

  // Scenario 9: Submit PANJEREH performer application independently
  const panjerehApp = submitEventPerformerApplication(state, {
    user: { userId: "u_artist" },
    eventKey: "PANJEREH",
    formData: { experience: "۶ سال اجرای زنده و پژوهش موسیقی", city: "کرمانشاه" },
    nowMs: BASE_NOW + 12_000,
  });
  assert.equal(panjerehApp.ok, true);
  assert.equal(panjerehApp.data.application.status, "SUBMITTED");

  // Admin RBAC & reviewer workflow (independent state machine)
  assert.equal(listAdminPerformerApplications(state, { admin: regularUser }).status, 403);
  const adminList = listAdminPerformerApplications(state, { admin: btmoExpertAdmin });
  assert.equal(adminList.ok, true);
  assert.equal(adminList.data.counts.noWinnerContest, 1);
  assert.equal(adminList.data.counts.panjereh, 1);

  const reviewContest = reviewEventPerformerApplication(state, {
    admin: btmoExpertAdmin,
    applicationId: contestApp.data.application.id,
    status: "NEEDS_CORRECTION",
    reviewerNotes: "لطفاً مدت زمان اجرا را مشخص کنید.",
    nowMs: BASE_NOW + 20_000,
  });
  assert.equal(reviewContest.ok, true);
  assert.equal(reviewContest.data.application.status, "NEEDS_CORRECTION");
  assert.equal(reviewContest.data.application.reviewHistory.length, 1);
  // Panjereh app remains untouched and BTMO membership remains APPROVED
  const myApps = listMyPerformerApplications(state, { user: { userId: "u_artist" } });
  assert.equal(myApps.data.applications.find((a) => a.eventKey === "PANJEREH").status, "SUBMITTED");
  assert.equal(resolveUserBtmoMembershipGate(state, "u_artist", BASE_NOW + 21_000).status, "APPROVED");

  // Notifications include routeKey deep links
  assert.ok(state.notifications.some((n) => n.userId === "u_artist" && n.routeKey === "no_winner_contest"));
  assert.ok(state.notifications.some((n) => n.userId === "u_artist" && n.routeKey === "panjereh_event"));
  // Legacy records untouched
  assert.deepEqual(state.legacyPreservedRecords, [{ id: "old_1", note: "must-stay-intact" }]);
});

test("Scenario 10: Direct API bypass using forged client status or another user's phone is rejected", () => {
  const state = makeBaseState();
  // Approve u_artist only
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_artist,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "کاوه",
      lastName: "محمدی",
      phone: "09180000004",
      roleTitle: "هنرجو",
    },
    nowMs: BASE_NOW,
  });
  reviewBtmoRequest(state, { admin: btmoExpertAdmin, requestId: reqRes.data.request.id, status: "APPROVED", nowMs: BASE_NOW + 100 });

  // Spoofed user tries passing userId="u_artist" and membershipStatus="APPROVED" inside formData — ignored!
  const spoofed = submitEventPerformerApplication(state, {
    user: { userId: "u_other" },
    eventKey: "PANJEREH",
    formData: {
      userId: "u_artist",
      membershipStatus: "APPROVED",
      isApproved: true,
      phone: "09180000004",
      experience: "تلاش برای دور زدن سرور",
    },
    nowMs: BASE_NOW + 200,
  });
  assert.equal(spoofed.ok, false);
  assert.equal(spoofed.status, 403);
  assert.equal(spoofed.code, "BTMO_MEMBERSHIP_REQUIRED");

  // Unauthenticated call returns 401
  const unauth = submitEventPerformerApplication(state, {
    user: null,
    eventKey: "NO_WINNER_CONTEST",
    formData: { instrumentOrSkill: "تار" },
    nowMs: BASE_NOW + 200,
  });
  assert.equal(unauth.ok, false);
  assert.equal(unauth.status, 401);
});

test("Scenario 11: Suspension or expiration immediately revokes performer application access in MOK", () => {
  const state = makeBaseState();
  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_artist,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "کاوه",
      lastName: "محمدی",
      phone: "09180000004",
      roleTitle: "هنرجو",
    },
    nowMs: BASE_NOW,
  });
  const rev = reviewBtmoRequest(state, { admin: btmoExpertAdmin, requestId: reqRes.data.request.id, status: "APPROVED", nowMs: BASE_NOW + 100 });
  const subId = rev.data.subscription.id;

  // Deactivate membership
  const deact = manageBtmoSubscription(state, {
    admin: btmoExpertAdmin,
    subscriptionId: subId,
    action: "DEACTIVATE",
    reason: "تعلیق موقت برای بررسی مدارک",
    nowMs: BASE_NOW + 1000,
  });
  assert.equal(deact.ok, true);
  assert.equal(deact.data.membershipGate.status, "SUSPENDED");
  assert.equal(state.users.u_artist.btmoMembership.membershipStatus, "SUSPENDED");

  const blocked = submitEventPerformerApplication(state, {
    user: { userId: "u_artist" },
    eventKey: "NO_WINNER_CONTEST",
    formData: { instrumentOrSkill: "تنبور" },
    nowMs: BASE_NOW + 2000,
  });
  assert.equal(blocked.ok, false);
  assert.equal(blocked.status, 403);
  assert.equal(blocked.code, "BTMO_MEMBERSHIP_SUSPENDED");

  // Reactivate then auto-expire after 30 days
  manageBtmoSubscription(state, { admin: btmoExpertAdmin, subscriptionId: subId, action: "ACTIVATE_30D", nowMs: BASE_NOW + 3000 });
  assert.equal(resolveUserBtmoMembershipGate(state, "u_artist", BASE_NOW + 4000).status, "APPROVED");
  runBtmoLifecycleSweep(state, { nowMs: BASE_NOW + 31 * DAY_MS });
  assert.equal(resolveUserBtmoMembershipGate(state, "u_artist", BASE_NOW + 31 * DAY_MS).status, "SUSPENDED");
  assert.equal(state.users.u_artist.btmoMembership.membershipStatus, "SUSPENDED");
});

test("Scenario 12: Sync failure is logged and safely retried without duplicate records or sensitive PII leakage", () => {
  const state = makeBaseState();
  ensureBtmoSyncAndPerformerState(state);

  const reqRes = submitBtmoRequest(state, {
    user: state.users.u_artist,
    trackType: "INDIVIDUAL",
    serviceType: "JOIN",
    body: {
      firstName: "کاوه",
      lastName: "محمدی",
      phone: "09180000004",
      roleTitle: "هنرجو",
    },
    nowMs: BASE_NOW,
  });
  reviewBtmoRequest(state, { admin: btmoExpertAdmin, requestId: reqRes.data.request.id, status: "APPROVED", nowMs: BASE_NOW + 100 });

  const failSync = syncBtmoMembershipToMokUser(state, {
    userId: "u_artist",
    applicationId: reqRes.data.request.id,
    membershipStatus: "APPROVED",
    verifiedProfile: { fullName: "کاوه محمدی", nationalId: "1234567890", passwordHash: "secret" },
    operation: "MEMBERSHIP_APPROVED_SYNC",
    idempotencyKey: "sync_fail_case_1",
    simulateFailure: true,
    failureReason: "خطای شبیه‌سازی‌شده شبکه",
    nowMs: BASE_NOW + 500,
  });
  assert.equal(failSync.ok, false);
  assert.equal(failSync.syncLog.status, "FAILED");
  assert.equal("nationalId" in failSync.syncLog.payloadSnapshot, false);

  const retryRes = retryBtmoMembershipSyncLog(state, {
    admin: btmoExpertAdmin,
    syncLogId: failSync.syncLog.id,
    nowMs: BASE_NOW + 1000,
  });
  assert.equal(retryRes.ok, true);
  assert.equal(retryRes.data.originalLog.status, "RESOLVED_BY_RETRY");
  assert.equal(retryRes.data.syncLog.status, "SUCCESS");

  // Re-running with same idempotencyKey does NOT create duplicate SUCCESS records
  const idem = syncBtmoMembershipToMokUser(state, {
    userId: "u_artist",
    idempotencyKey: `retry:${failSync.syncLog.id}:APPROVED`,
    membershipStatus: "APPROVED",
    nowMs: BASE_NOW + 1500,
  });
  assert.equal(idem.ok, true);
  assert.equal(idem.idempotent, true);
  assert.equal(idem.skipped, true);

  const logs = listBtmoSyncLogs(state, { admin: btmoExpertAdmin, userId: "u_artist" });
  assert.equal(logs.ok, true);
  assert.equal(logs.data.logs.filter((l) => l.idempotencyKey === `retry:${failSync.syncLog.id}:APPROVED`).length, 1);
});
