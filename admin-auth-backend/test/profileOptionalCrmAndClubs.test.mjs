import test from "node:test";
import assert from "node:assert/strict";

import {
  stripNationalIdKeys,
  normalizeOptionalProfileFields,
  computeProfileState,
  resolveSubmittedContact,
  buildApplicantProfileSnapshot,
  migrateLegacyProfilesAndSnapshots,
} from "../src/profileModule.mjs";
import {
  buildUnifiedCrmMembers,
  filterAndSortCrmMembers,
} from "../src/adminCrmModule.mjs";
import {
  resolveCommunityRole,
  computeSpacePermissions,
  COMMUNITY_ROLES,
} from "../src/socialSpaceModule.mjs";
import {
  canAdminManageSection,
} from "../src/sectionMembershipModule.mjs";

test("profileModule supports optional gradual profile fields and strips nationalId keys", () => {
  const emptyState = computeProfileState({ phone: "09123456789" });
  assert.equal(emptyState.isProfileCreated, false);
  assert.equal(emptyState.isProfileComplete, false);
  assert.equal(emptyState.completionPercent, 0);

  const partial = normalizeOptionalProfileFields(
    {
      city: "کرمانشاه",
      primaryInstrument: "تار",
      nationalId: "1234567890",
      codeMelli: "9876543210",
      profileMeta: { national_code: "1111111111", customTag: "kermanshah" },
    },
    { phone: "09123456789" }
  );

  assert.equal(partial.city, "کرمانشاه");
  assert.equal(partial.primaryInstrument, "تار");
  assert.equal(partial.firstName, "");
  assert.equal("nationalId" in partial.profileMeta, false);
  assert.equal("national_code" in partial.profileMeta, false);
  assert.equal(partial.profileMeta.customTag, "kermanshah");

  const partialState = computeProfileState({
    phone: "09123456789",
    profileCompletedBy: "USER",
    ...partial,
  });
  assert.equal(partialState.isProfileCreated, true);
  assert.equal(partialState.isPartial, true);
  assert.equal(partialState.profileCompletedBy, "USER");
  assert.ok(partialState.completionPercent > 0 && partialState.completionPercent < 100);
});

test("buildApplicantProfileSnapshot preserves request overrides independently from central profile", () => {
  const actor = {
    userId: "u_100",
    firstName: "سارا",
    lastName: "احمدی",
    fullName: "سارا احمدی",
    phone: "09121112233",
    city: "تهران",
    specialty: "نوازندگی سنتور",
    primaryInstrument: "سنتور",
    isProfileCreated: true,
    profileCompletedBy: "USER",
  };

  // Override only phone & fullName inside one request
  const snapshot = buildApplicantProfileSnapshot(
    actor,
    {
      fullName: "سارا احمدی (نماینده گروه)",
      phone: "۰۹۱۲۹۹۹۸۸۷۷",
      nationalId: "0011223344",
    },
    "2026-12-01T10:00:00.000Z"
  );

  assert.equal(snapshot.sourceUserId, "u_100");
  assert.equal(snapshot.fullName, "سارا احمدی (نماینده گروه)");
  assert.equal(snapshot.phone, "09129998877");
  assert.equal(snapshot.city, "تهران");
  assert.equal(snapshot.specialty, "نوازندگی سنتور");
  assert.equal("nationalId" in snapshot, false);

  // Subsequent central profile edit does NOT mutate earlier frozen snapshot
  actor.city = "شیراز";
  actor.firstName = "نگین";
  assert.equal(snapshot.city, "تهران");
  assert.equal(snapshot.firstName, "سارا");

  const resolvedContact = resolveSubmittedContact({ phone: "09120001122" }, { firstName: "مهمان", lastName: "جدید" });
  assert.equal(resolvedContact.fullName, "مهمان جدید");
  assert.equal(resolvedContact.phone, "09120001122");
});

test("migrateLegacyProfilesAndSnapshots removes nationalId and backfills snapshots idempotently", () => {
  const state = {
    users: [
      {
        userId: "u_1",
        firstName: "آرش",
        lastName: "کریمی",
        phone: "09180001122",
        nationalId: "3251234567",
        profileMeta: { nationalCode: "3251234567", city: "کرمانشاه" },
      },
      {
        userId: "u_2",
        phone: "09180003344",
      },
    ],
    requests: [
      {
        id: "req_1",
        userId: "u_1",
        userName: "آرش کریمی",
        phone: "09180001122",
        national_id: "3251234567",
      },
    ],
    tickets: [
      {
        id: "tk_1",
        userId: "u_1",
        userPhone: "09180001122",
        subject: "پرسش عضویت",
      },
    ],
    sectionMemberships: [
      {
        id: "sm_1",
        userId: "u_1",
        sectionType: "CLUB",
        sectionId: "rock",
        status: "ACTIVE",
      },
    ],
  };

  const firstRun = migrateLegacyProfilesAndSnapshots(state, "2026-12-10T00:00:00.000Z");
  assert.equal(firstRun.changed, true);
  assert.ok(firstRun.stats.nationalIdFieldsRemoved >= 3);
  assert.equal("nationalId" in state.users[0], false);
  assert.equal("nationalCode" in state.users[0].profileMeta, false);
  assert.equal(state.users[0].city, "کرمانشاه");
  assert.equal(state.users[0].isProfileCreated, true);
  assert.equal(state.users[1].isProfileCreated, false);
  assert.ok(state.requests[0].applicantProfileSnapshot);
  assert.equal("national_id" in state.requests[0], false);
  assert.equal(state.tickets[0].applicantProfileSnapshot.city, "کرمانشاه");
  assert.equal(state.sectionMemberships[0].applicantProfileSnapshot.sourceUserId, "u_1");

  const secondRun = migrateLegacyProfilesAndSnapshots(state, "2026-12-10T00:00:00.000Z");
  assert.equal(secondRun.changed, false);
});

test("CRM filterAndSortCrmMembers supports Persian alphabetical sorting, Arabic-Persian normalization, expiry filters, and pre-pagination sorting", () => {
  const dayMs = 24 * 60 * 60 * 1000;
  const nowMs = Date.UTC(2026, 11, 15, 12, 0, 0);

  const state = {
    users: [
      {
        userId: "u_b",
        firstName: "بهرام",
        lastName: "شریفی",
        fullName: "بهرام شریفی",
        phone: "09120000002",
        city: "تهران",
        specialty: "کمانچه",
        isProfileCreated: true,
        profileCompletedBy: "ADMIN",
        createdAt: new Date(nowMs - 20 * dayMs).toISOString(),
        lastActiveAt: new Date(nowMs - 2 * dayMs).toISOString(),
      },
      {
        userId: "u_a",
        firstName: "آزاده",
        lastName: "یوسفی",
        fullName: "آزاده یوسفی",
        phone: "09120000001",
        city: "كرمانشاه", // Arabic kaf to verify normalization
        specialty: "آواز",
        isProfileCreated: true,
        profileCompletedBy: "USER",
        createdAt: new Date(nowMs - 40 * dayMs).toISOString(),
        lastActiveAt: new Date(nowMs - 1 * dayMs).toISOString(),
      },
      {
        userId: "u_p",
        firstName: "",
        lastName: "",
        fullName: "",
        phone: "09120000003",
        isProfileCreated: false,
        createdAt: new Date(nowMs - 5 * dayMs).toISOString(),
        lastActiveAt: new Date(nowMs - 5 * dayMs).toISOString(),
      },
    ],
    admins: [],
    sectionMemberships: [
      {
        id: "sm_a",
        userId: "u_a",
        sectionType: "CLUB",
        sectionId: "classic",
        sectionTitle: "کلوب کلاسیک",
        status: "ACTIVE",
        startAt: new Date(nowMs - 25 * dayMs).toISOString(),
        endAt: new Date(nowMs + 5 * dayMs).toISOString(), // 5 days remaining (EXPIRING_7)
        createdAt: new Date(nowMs - 25 * dayMs).toISOString(),
      },
      {
        id: "sm_b",
        userId: "u_b",
        sectionType: "CLUB",
        sectionId: "rock",
        sectionTitle: "کلوب راک",
        status: "ACTIVE",
        startAt: new Date(nowMs - 12 * dayMs).toISOString(),
        endAt: new Date(nowMs + 18 * dayMs).toISOString(), // 18 days remaining (EXPIRING_30, not 15)
        createdAt: new Date(nowMs - 12 * dayMs).toISOString(),
      },
      {
        id: "sm_p",
        userId: "u_p",
        sectionType: "HOUSE",
        sectionId: "tar",
        sectionTitle: "سرای تار",
        status: "ACTIVE",
        startAt: new Date(nowMs - 35 * dayMs).toISOString(),
        endAt: new Date(nowMs - 5 * dayMs).toISOString(), // EXPIRED
        createdAt: new Date(nowMs - 35 * dayMs).toISOString(),
      },
    ],
    tickets: [],
  };

  const crmRows = buildUnifiedCrmMembers(
    state,
    nowMs,
    { ok: true, audience: "admin", admin: { role: "Owner", permissions: ["USERS"] } },
    { includeAdmins: false }
  );
  assert.equal(crmRows.length, 3);

  // 1. Persian alphabetical ascending across ALL users before pagination (pageSize=1)
  const alphaAscPage1 = filterAndSortCrmMembers(crmRows, { sortBy: "ALPHABETICAL_ASC", page: 1, pageSize: 1 }, nowMs);
  assert.equal(alphaAscPage1.members[0].userId, "u_a"); // آزاده first
  assert.equal(alphaAscPage1.summary.matchedCount, 3);

  const alphaDescPage1 = filterAndSortCrmMembers(crmRows, { sortBy: "ALPHABETICAL_DESC", page: 1, pageSize: 1 }, nowMs);
  assert.equal(alphaDescPage1.members[0].userId, "u_b"); // بهرام (non-empty descending before blank)

  // 2. Join date oldest -> u_a (40d ago) first
  const joinOldest = filterAndSortCrmMembers(crmRows, { sortBy: "JOIN_OLDEST", page: 1, pageSize: 10 }, nowMs);
  assert.equal(joinOldest.members[0].userId, "u_a");
  assert.equal(joinOldest.members[2].userId, "u_p");

  // 3. Arabic kaf/yeh + Persian digits search across city/phone
  const searchCity = filterAndSortCrmMembers(crmRows, { q: "کرمانشاه", page: 1, pageSize: 10 }, nowMs);
  assert.equal(searchCity.total, 1);
  assert.equal(searchCity.members[0].userId, "u_a");

  const searchPersianDigits = filterAndSortCrmMembers(crmRows, { q: "۰۹۱۲۰۰۰۰۰۰۲", page: 1, pageSize: 10 }, nowMs);
  assert.equal(searchPersianDigits.total, 1);
  assert.equal(searchPersianDigits.members[0].userId, "u_b");

  // 4. Subscription filters: EXPIRING_7, EXPIRING_30, EXPIRED, plus EXPIRY_NEAREST sort
  const exp7 = filterAndSortCrmMembers(crmRows, { subscriptionFilter: "EXPIRING_7", page: 1, pageSize: 10 }, nowMs);
  assert.deepEqual(exp7.members.map((m) => m.userId), ["u_a"]);

  const exp30 = filterAndSortCrmMembers(crmRows, { subscriptionFilter: "EXPIRING_30", sortBy: "EXPIRY_NEAREST", page: 1, pageSize: 10 }, nowMs);
  assert.deepEqual(exp30.members.map((m) => m.userId), ["u_a", "u_b"]);

  const expired = filterAndSortCrmMembers(crmRows, { subscriptionFilter: "EXPIRED", page: 1, pageSize: 10 }, nowMs);
  assert.deepEqual(expired.members.map((m) => m.userId), ["u_p"]);

  // 5. Profile status filter
  const missingProfiles = filterAndSortCrmMembers(crmRows, { profileStatusFilter: "NOT_CREATED", page: 1, pageSize: 10 }, nowMs);
  assert.deepEqual(missingProfiles.members.map((m) => m.userId), ["u_p"]);
  assert.equal(missingProfiles.summary.profileMissingCount, 1);
  assert.equal(missingProfiles.summary.profileCreatedCount, 2);
});

test("Clubs and SocialSpace grant full/member entry to active Owners and Admins without requiring prior club membership", () => {
  const spaceRecord = {
    spaceKey: "CLUB:rock",
    roles: {},
    blockedMembers: {},
  };
  const ident = {
    spaceType: "CLUB",
    membershipSectionType: "CLUB",
    canonicalId: "rock",
    aliases: ["rock", "venue_rock"],
  };

  // Owner & Admin receive MAIN_ADMIN even with no prior club membership
  for (const role of ["Owner", "Admin"]) {
    const auth = { ok: true, audience: "admin", admin: { username: `${role.toLowerCase()}_1`, role, permissions: ["ALL"] } };
    const commRole = resolveCommunityRole({
      auth,
      isActiveMember: false,
      spaceRecord,
      ident,
    });
    assert.equal(commRole, COMMUNITY_ROLES.MAIN_ADMIN);
    const perms = computeSpacePermissions(commRole, { isBlocked: false, isAuthenticated: true });
    assert.equal(perms.canReadPublicChat, true);
    assert.equal(perms.canPostPublicChat, true);
    assert.equal(perms.canAccessManagerChat, true);
    assert.equal(perms.canViewExclusiveContent, true);
  }

  // Admin without ALL permission still receives MEMBER access to Clubs
  const basicAdmin = { ok: true, audience: "admin", admin: { username: "admin_basic", role: "Admin", permissions: [] } };
  const basicCommRole = resolveCommunityRole({
    auth: basicAdmin,
    isActiveMember: false,
    spaceRecord,
    ident,
  });
  assert.equal(basicCommRole, COMMUNITY_ROLES.MEMBER);
  const basicPerms = computeSpacePermissions(basicCommRole, { isBlocked: false, isAuthenticated: true });
  assert.equal(basicPerms.canReadPublicChat, true);
  assert.equal(basicPerms.canPostPublicChat, true);

  // Content Manager with CLUBS/VENUES/ARTISTS permission receives COMMUNITY_MANAGER role
  const clubsAdmin = { ok: true, audience: "admin", admin: { username: "editor_1", role: "Content Manager", permissions: ["CLUBS"] } };
  const clubsRole = resolveCommunityRole({
    auth: clubsAdmin,
    isActiveMember: false,
    spaceRecord,
    ident,
  });
  assert.equal(clubsRole, COMMUNITY_ROLES.COMMUNITY_MANAGER);

  // Section membership management allows Owner, permissioned Admin (REQUESTS/CLUBS/VENUES/ARTISTS),
  // and permissioned Content Manager (CLUBS/VENUES), while blocking unscoped Org Manager & unpermissioned Admin
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Owner", permissions: [] } }, "CLUB", "rock"), true);
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Admin", permissions: ["REQUESTS"] } }, "CLUB", "rock"), true);
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Admin", permissions: [] } }, "CLUB", "rock"), false);
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Content Manager", permissions: ["CLUBS"] } }, "CLUB", "rock"), true);
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Content Manager", permissions: ["VENUES"] } }, "CLUB", "rock"), true);
  assert.equal(canAdminManageSection({ ok: true, audience: "admin", admin: { role: "Org Manager", permissions: [], organizationId: "org_1" } }, "CLUB", "rock"), false);
});
