import test from "node:test";
import assert from "node:assert/strict";
import {
  GUEST_OPEN_SECTIONS,
  OPEN_EVENT_ROLE_KEYS,
  APPROVAL_REQUIRED_EVENT_ROLE_KEYS,
  CHAIR_EXPERT_ROLE_KEYS,
  getMembershipCatalogEntry,
  isOpenGuestEntitlement,
  resolveEventRoleEntitlement,
  createUnifiedMembershipRequest,
  applyAdminMembershipAction,
  evaluateUserAccess,
  evaluateEventRoleFeatureAccess,
  listUnifiedMembershipsForAdmin,
  normalizeEntitlementKey,
} from "../src/unifiedMembershipModule.mjs";

const NOW = Date.UTC(2026, 11, 19, 12, 0, 0);

function makeState() {
  return {
    users: {
      u1: { userId: "u1", fullName: "کاربر آزمایشی", phone: "09120000001" },
      u2: { userId: "u2", fullName: "کاربر دوم", phone: "09120000002" },
    },
    unifiedMembershipRequests: [],
    unifiedMembershipAuditLogs: [],
  };
}

test("all 4 guest-open sections are freely accessible without login or approval", () => {
  const expected = ["GENERAL_CLUB", "STORE", "HALL", "EVENTS_OPEN"];
  assert.deepEqual([...GUEST_OPEN_SECTIONS], expected);

  const state = makeState();
  for (const key of expected) {
    const entry = getMembershipCatalogEntry(key);
    assert.ok(entry, `Catalog entry missing for ${key}`);
    assert.equal(entry.guestAccessible, true);
    assert.equal(entry.requiresApproval, false);
    assert.equal(entry.requiresSubscription, false);
    assert.equal(isOpenGuestEntitlement(key), true);

    const guestAccess = evaluateEventRoleFeatureAccess(state, "", key, NOW);
    assert.equal(guestAccess.ok, true);
    assert.equal(guestAccess.status, 200);
    assert.equal(guestAccess.allowed, true);
  }

  // Aliases normalize to canonical open section keys
  assert.equal(normalizeEntitlementKey("CLUB_PUBLIC"), "GENERAL_CLUB");
  assert.equal(normalizeEntitlementKey("PUBLIC_CLUB"), "GENERAL_CLUB");
  assert.equal(normalizeEntitlementKey("EVENTS"), "EVENTS_OPEN");
});

test("all 6 open event roles allow guest access and refuse approval-queue requests", () => {
  const expected = [
    "WORKSHOP_VIEWER",
    "CHAIR_VOTER",
    "BIBARANDEH_VIEWER",
    "PANJEREH_VIEWER",
    "MUSIC_NIGHTS_VIEWER",
    "PANJEREH_BUILDER",
  ];
  assert.deepEqual([...OPEN_EVENT_ROLE_KEYS], expected);

  const state = makeState();
  const user = state.users.u1;

  for (const key of expected) {
    assert.equal(isOpenGuestEntitlement(key), true);

    const guestAccess = evaluateEventRoleFeatureAccess(state, "", key, NOW);
    assert.equal(guestAccess.ok, true);
    assert.equal(guestAccess.status, 200);
    assert.equal(guestAccess.allowed, true);

    const reqRes = createUnifiedMembershipRequest(state, {
      user,
      entitlementKey: key,
      nowMs: NOW,
    });
    assert.equal(reqRes.ok, false);
    assert.equal(reqRes.status, 400);
    assert.equal(reqRes.code, "NO_MEMBERSHIP_REQUIRED");
  }

  // Alias support
  assert.equal(normalizeEntitlementKey("CHAIR_VIEWER"), "CHAIR_VOTER");
  assert.equal(normalizeEntitlementKey("FREE_WORKSHOP_VIEWER"), "WORKSHOP_VIEWER");
  assert.equal(normalizeEntitlementKey("PANJEREH_CREATOR"), "PANJEREH_BUILDER");
  assert.equal(normalizeEntitlementKey("PANJEREH_MAKER"), "PANJEREH_BUILDER");
  assert.equal(normalizeEntitlementKey("PANJEREH_SUSPEND"), "PANJEREH_BUILDER");
  assert.equal(evaluateEventRoleFeatureAccess(state, "", "PANJEREH_SUSPEND", NOW).allowed, true);
  assert.equal(state.unifiedMembershipRequests.length, 0);
});

test("all 5 approval-required event roles enforce auth, request, dedupe, expert approval, audit, and reject", () => {
  const expected = [
    "CHAIR_AMBASSADOR",
    "CHAIR_RESEARCHER",
    "MUSIC_NIGHTS_PERFORMER",
    "BIBARANDEH_PERFORMER",
    "PANJEREH_PERFORMER",
  ];
  assert.deepEqual([...APPROVAL_REQUIRED_EVENT_ROLE_KEYS], expected);
  assert.ok(CHAIR_EXPERT_ROLE_KEYS.includes("CHAIR_AMBASSADOR"));
  assert.ok(CHAIR_EXPERT_ROLE_KEYS.includes("CHAIR_RESEARCHER"));

  const state = makeState();
  const user = state.users.u1;
  const user2 = state.users.u2;
  const admin = { username: "expert_1", role: "Admin" };

  for (const key of expected) {
    assert.equal(isOpenGuestEntitlement(key), false);

    // 1. Guest blocked with 401 AUTH_REQUIRED
    const guestCheck = evaluateEventRoleFeatureAccess(state, "", key, NOW);
    assert.equal(guestCheck.ok, false);
    assert.equal(guestCheck.status, 401);
    assert.equal(guestCheck.code, "AUTH_REQUIRED");

    // 2. Signed-in user without request blocked with 403
    const beforeReq = evaluateEventRoleFeatureAccess(state, user.userId, key, NOW);
    assert.equal(beforeReq.ok, false);
    assert.equal(beforeReq.status, 403);
    assert.equal(beforeReq.allowed, false);

    // 3. Submit request -> PENDING
    const created = createUnifiedMembershipRequest(state, {
      user,
      entitlementKey: key,
      note: "درخواست آزمایشی",
      nowMs: NOW,
    });
    assert.equal(created.ok, true);
    assert.equal(created.status, 201);
    assert.equal(created.data.status, "PENDING");

    // 4. Duplicate pending request rejected with 409
    const dup = createUnifiedMembershipRequest(state, {
      user,
      entitlementKey: key,
      nowMs: NOW + 1000,
    });
    assert.equal(dup.ok, false);
    assert.equal(dup.status, 409);
    assert.equal(dup.code, "DUPLICATE_REQUEST");

    // 5. Pending applicant is still blocked with 403
    const pendingCheck = evaluateEventRoleFeatureAccess(state, user.userId, key, NOW + 2000);
    assert.equal(pendingCheck.ok, false);
    assert.equal(pendingCheck.status, 403);
    assert.equal(pendingCheck.statusLabel, "PENDING");

    // 6. Admin override is allowed
    const adminOverride = evaluateEventRoleFeatureAccess(state, user.userId, key, NOW + 2000, { isAdmin: true });
    assert.equal(adminOverride.ok, true);
    assert.equal(adminOverride.status, 200);
    assert.equal(adminOverride.code, "ADMIN_OVERRIDE");

    // 7. Expert approves -> ACTIVE and access unlocks
    const approved = applyAdminMembershipAction(state, {
      recordId: created.data.id,
      action: "APPROVE",
      admin,
      note: "تأیید شد",
      nowMs: NOW + 3000,
    });
    assert.equal(approved.ok, true);
    assert.equal(approved.data.record.status, "ACTIVE");

    const afterApprove = evaluateEventRoleFeatureAccess(state, user.userId, key, NOW + 4000);
    assert.equal(afterApprove.ok, true);
    assert.equal(afterApprove.status, 200);
    assert.equal(afterApprove.allowed, true);

    // 8. Second applicant rejected -> stays blocked
    const u2Req = createUnifiedMembershipRequest(state, {
      user: user2,
      entitlementKey: key,
      nowMs: NOW + 5000,
    });
    assert.equal(u2Req.ok, true);
    const rejected = applyAdminMembershipAction(state, {
      recordId: u2Req.data.id,
      action: "REJECT",
      admin,
      note: "نیاز به تکمیل اطلاعات",
      nowMs: NOW + 6000,
    });
    assert.equal(rejected.ok, true);
    assert.equal(rejected.data.record.status, "REJECTED");

    const u2Check = evaluateEventRoleFeatureAccess(state, user2.userId, key, NOW + 7000);
    assert.equal(u2Check.ok, false);
    assert.equal(u2Check.status, 403);
    assert.equal(u2Check.statusLabel, "REJECTED");
  }

  // Audit logs exist for create, approve, and reject across all 5 roles
  assert.ok(state.unifiedMembershipAuditLogs.length >= expected.length * 4);
});

test("resolveEventRoleEntitlement and admin EVENT_APPROVAL_ROLES filter work accurately", () => {
  assert.equal(resolveEventRoleEntitlement({ eventKey: "FREE_THINKING_CHAIRS", roleKey: "VOTER" }), "CHAIR_VOTER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "FREE_THINKING_CHAIRS", roleKey: "DEBATER", subRole: "AMBASSADOR" }), "CHAIR_AMBASSADOR");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "FREE_THINKING_CHAIRS", roleKey: "DEBATER", subRole: "RESEARCHER" }), "CHAIR_RESEARCHER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "PANJEREH", roleKey: "BUILDER" }), "PANJEREH_BUILDER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "PANJEREH", roleKey: "SPECTATOR" }), "PANJEREH_VIEWER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "PANJEREH", roleKey: "PERFORMER" }), "PANJEREH_PERFORMER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "NO_WINNER_CONTEST", roleKey: "SPECTATOR" }), "BIBARANDEH_VIEWER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "NO_WINNER_CONTEST", roleKey: "PERFORMER" }), "BIBARANDEH_PERFORMER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "MUSIC_NIGHTS", roleKey: "SPECTATOR" }), "MUSIC_NIGHTS_VIEWER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "MUSIC_NIGHTS", roleKey: "PERFORMER" }), "MUSIC_NIGHTS_PERFORMER");
  assert.equal(resolveEventRoleEntitlement({ eventKey: "FREE_WORKSHOP", roleKey: "VIEWER" }), "WORKSHOP_VIEWER");

  const state = makeState();
  createUnifiedMembershipRequest(state, { user: state.users.u1, entitlementKey: "CHAIR_AMBASSADOR", nowMs: NOW });
  createUnifiedMembershipRequest(state, { user: state.users.u1, entitlementKey: "MUSIC_NIGHTS_PERFORMER", nowMs: NOW });
  createUnifiedMembershipRequest(state, { user: state.users.u1, entitlementKey: "ENSEMBLE_SUBSCRIPTION", nowMs: NOW });

  const overview = listUnifiedMembershipsForAdmin(state, {
    category: "EVENT_APPROVAL_ROLES",
    nowMs: NOW,
  });
  assert.equal(overview.counts.total, 3);
  assert.equal(overview.counts.eventRolesPending, 2);
  assert.equal(overview.records.length, 2);
  assert.ok(overview.records.every((r) => APPROVAL_REQUIRED_EVENT_ROLE_KEYS.includes(r.entitlementKey)));

  // Expired/unauthorized direct evaluateUserAccess fails closed
  const blocked = evaluateUserAccess(state, "u2", "CHAIR_AMBASSADOR", NOW);
  assert.equal(blocked.allowed, false);
});
