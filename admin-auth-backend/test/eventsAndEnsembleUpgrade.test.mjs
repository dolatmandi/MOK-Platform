import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import {
  BAND_PILLARS,
  BAND_CATEGORIES,
  BAND_AGE_GROUPS,
  getAllBandPaths,
  parseBandPathId,
  buildBandPathId,
  resolveEnsembleHierarchy,
} from "../src/bandHierarchy.mjs";
import {
  createUnifiedMembershipRequest,
  applyAdminMembershipAction,
  listUnifiedMembershipsForAdmin,
  listUnifiedMembershipsForUser,
} from "../src/unifiedMembershipModule.mjs";
import { BtmoAuthService } from "../src/authCore.mjs";

const NOW = Date.UTC(2026, 11, 20, 10, 0, 0);

function makeState() {
  return {
    users: {
      "09181110001": {
        userId: "user_1",
        firstName: "علی",
        lastName: "رضایی",
        fullName: "علی رضایی",
        phone: "09181110001",
      },
      "09181110002": {
        userId: "user_2",
        firstName: "سارا",
        lastName: "محمدی",
        fullName: "سارا محمدی",
        phone: "09181110002",
      },
    },
    unifiedMembershipRequests: [],
    unifiedMembershipAuditLogs: [],
    notifications: [],
  };
}

test("All 4 pillars, 6 categories, 3 age groups, and 12 subcategories round-trip deterministically", () => {
  assert.equal(BAND_PILLARS.length, 4);
  assert.equal(BAND_CATEGORIES.length, 6);
  assert.equal(BAND_AGE_GROUPS.length, 3);

  const classic = BAND_CATEGORIES.find((c) => c.id === "classic");
  const fusion = BAND_CATEGORIES.find((c) => c.id === "fusion");
  assert.equal(classic.subCategories.length, 9);
  assert.equal(fusion.subCategories.length, 3);
  assert.ok(fusion.subCategories.some((s) => s.id === "chorus_anthem" && s.titleFa === "سرود"));

  const allPaths = getAllBandPaths();
  // 4 pillars * (4 direct categories * 3 ages + (9 classic + 3 fusion) * 3 ages) = 4 * (12 + 36) = 192
  assert.equal(allPaths.length, 192);

  for (const p of allPaths) {
    const built = buildBandPathId({
      pillarId: p.pillarId,
      categoryId: p.categoryId,
      subCategoryId: p.subCategoryId,
      ageGroupKey: p.ageGroupKey,
    });
    assert.equal(built, p.ensemblePathId);
    const parsed = parseBandPathId(built);
    assert.deepEqual(parsed, p);
  }
});

test("Ensemble requests persist exact 4-level hierarchy, isolate by pathId, reject duplicate pending on same path, and allow independent renewal", () => {
  const state = makeState();
  const user1 = state.users["09181110001"];

  const pathClassicDuet = resolveEnsembleHierarchy({
    ensemblePathId: "band_water_classic_duet_adult",
  });
  const pathFusionChorus = resolveEnsembleHierarchy({
    ensemblePathId: "band_core_fusion_chorus_anthem_teen",
  });
  assert.ok(pathClassicDuet);
  assert.ok(pathFusionChorus);

  // 1. User applies to Water -> Classic -> Duet -> Adult
  const r1 = createUnifiedMembershipRequest(state, {
    user: user1,
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    source: "BAND_DETAIL",
    ensemblePathId: pathClassicDuet.ensemblePathId,
    ensemblePath: pathClassicDuet,
    nowMs: NOW,
  });
  assert.equal(r1.ok, true);
  assert.equal(r1.data.ensemblePathId, "band_water_classic_duet_adult");
  assert.equal(r1.data.pillarId, "WATER");
  assert.equal(r1.data.categoryId, "classic");
  assert.equal(r1.data.subCategoryId, "duet");
  assert.equal(r1.data.ageGroupKey, "ADULT");
  assert.equal(r1.data.targetRef, "band_water_classic_duet_adult");

  // 2. Duplicate pending request on the SAME path must return 409
  const rDup = createUnifiedMembershipRequest(state, {
    user: user1,
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    source: "BAND_DETAIL",
    ensemblePathId: "band_water_classic_duet_adult",
    nowMs: NOW + 1000,
  });
  assert.equal(rDup.ok, false);
  assert.equal(rDup.status, 409);

  // 3. Same user CAN independently apply to a DIFFERENT ensemble path
  const r2 = createUnifiedMembershipRequest(state, {
    user: user1,
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    source: "BAND_DETAIL",
    ensemblePathId: pathFusionChorus.ensemblePathId,
    ensemblePath: pathFusionChorus,
    nowMs: NOW + 2000,
  });
  assert.equal(r2.ok, true);
  assert.equal(r2.data.pillarId, "CORE");
  assert.equal(r2.data.subCategoryId, "chorus_anthem");

  // 4. Reject first request, then re-apply on same path -> duplicate detection flags both
  const rej = applyAdminMembershipAction(state, {
    recordId: r1.data.id,
    action: "REJECT",
    note: "نیاز به بررسی دوباره نمونه اجرا",
    admin: { username: "admin", role: "Owner" },
    nowMs: NOW + 3000,
  });
  assert.equal(rej.ok, true);

  const r1Retry = createUnifiedMembershipRequest(state, {
    user: user1,
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    source: "BAND_DETAIL",
    ensemblePathId: "band_water_classic_duet_adult",
    nowMs: NOW + 4000,
  });
  assert.equal(r1Retry.ok, true);

  // 5. Approve second path, then submit independent 30-day RENEWAL bound to exact pathId
  const appr = applyAdminMembershipAction(state, {
    recordId: r2.data.id,
    action: "APPROVE",
    note: "تأیید عضویت سرود",
    admin: { username: "admin", role: "Owner" },
    nowMs: NOW + 5000,
  });
  assert.equal(appr.ok, true);
  assert.equal(appr.data.record.status, "ACTIVE");

  const ren = createUnifiedMembershipRequest(state, {
    user: user1,
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "RENEWAL",
    source: "BAND_DETAIL",
    ensemblePathId: "band_core_fusion_chorus_anthem_teen",
    note: "تمدید ماه دوم",
    nowMs: NOW + 6000,
  });
  assert.equal(ren.ok, true);
  assert.equal(ren.data.requestKind, "RENEWAL");
  assert.equal(ren.data.ensemblePathId, "band_core_fusion_chorus_anthem_teen");

  // 6. Admin filtering across all 4 hierarchy levels + counts + duplicate badge + sort
  const adminAll = listUnifiedMembershipsForAdmin(state, {
    category: "ENSEMBLES",
    sortBy: "newest",
    nowMs: NOW + 7000,
  });
  assert.equal(adminAll.counts.ensemblesTotal, 4);
  assert.equal(adminAll.ensembleCounts.total, 4);
  assert.equal(adminAll.ensembleCounts.byPillar.WATER, 2);
  assert.equal(adminAll.ensembleCounts.byPillar.CORE, 2);
  assert.equal(adminAll.ensembleCounts.bySubCategory.duet, 2);
  assert.equal(adminAll.ensembleCounts.bySubCategory.chorus_anthem, 2);
  assert.equal(adminAll.ensembleCounts.duplicates, 2);

  const duetFiltered = listUnifiedMembershipsForAdmin(state, {
    category: "ENSEMBLES",
    pillarId: "WATER",
    categoryId: "classic",
    subCategoryId: "duet",
    ageGroupKey: "ADULT",
    nowMs: NOW + 7000,
  });
  assert.equal(duetFiltered.records.length, 2);
  assert.ok(duetFiltered.records.every((r) => r.isDuplicate && r.duplicateCount === 2));

  const renewalOnly = listUnifiedMembershipsForAdmin(state, {
    category: "ENSEMBLES",
    requestKind: "RENEWAL",
    nowMs: NOW + 7000,
  });
  assert.equal(renewalOnly.records.length, 1);
  assert.equal(renewalOnly.records[0].subCategoryId, "chorus_anthem");

  const oldestFirst = listUnifiedMembershipsForAdmin(state, {
    category: "ENSEMBLES",
    sortBy: "oldest",
    nowMs: NOW + 7000,
  });
  assert.equal(oldestFirst.records[0].id, r1.data.id);

  // User overview preserves exact pathId on every record
  const userOverview = listUnifiedMembershipsForUser(state, user1.userId, NOW + 7000);
  assert.ok(userOverview.records.some((r) => r.ensemblePathId === "band_core_fusion_chorus_anthem_teen" && r.requestKind === "RENEWAL"));
});

test("Legacy ensemble record with only targetRef is safely parsed and backward-compatible", () => {
  const state = makeState();
  state.unifiedMembershipRequests.push({
    id: "legacy_ens_1",
    userId: "user_2",
    userPhone: "09181110002",
    firstName: "سارا",
    lastName: "محمدی",
    userName: "سارا محمدی",
    entitlementKey: "ENSEMBLE_SUBSCRIPTION",
    requestKind: "MEMBERSHIP",
    targetRef: "band_mantle_rock_child",
    status: "PENDING",
    createdAt: new Date(NOW).toISOString(),
    createdAtMs: NOW,
  });
  const res = listUnifiedMembershipsForAdmin(state, { category: "ENSEMBLES", pillarId: "MANTLE", nowMs: NOW });
  assert.equal(res.records.length, 1);
  assert.equal(res.records[0].pillarId, "MANTLE");
  assert.equal(res.records[0].categoryId, "rock");
  assert.equal(res.records[0].ageGroupKey, "CHILD");
  assert.equal(res.records[0].ensemblePathId, "band_mantle_rock_child");
});

test("Portal config mirrors mok_events_banners/mok_event_banners and mok_event_calendar_entries/mok_event_calendar with extended CMS and calendar fields", () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-events-cms-test-"));
  const storePath = path.join(tmpDir, "store.json");
  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "test-secret-key-at-least-32-chars-long",
    nowFn: () => NOW,
  });
  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "AdminStrongPassword#1" });
  const adminLogin = service.loginAdmin({ username: "admin", password: "AdminStrongPassword#1" });
  assert.equal(adminLogin.ok, true);
  const rotated = service.changePassword({
    token: adminLogin.data.token,
    newPassword: "NewStrongOwnerPass#2026!",
    confirmPassword: "NewStrongOwnerPass#2026!",
  });
  assert.equal(rotated.ok, true, JSON.stringify(rotated));
  const adminToken = rotated.data?.token || adminLogin.data.token;

  const regUser = service.registerUser({
    firstName: "مریم",
    lastName: "کاظمی",
    phone: "09183334455",
    password: "UserPass1234",
    confirmPassword: "UserPass1234",
  });
  assert.equal(regUser.ok, true);
  const userToken = regUser.data.token;

  // Non-admin cannot save portal config (RBAC enforced)
  const denied = service.savePortalConfig({
    token: userToken,
    key: "mok_events_banners",
    value: [],
  });
  assert.equal(denied.ok, false);

  const bannerPayload = [
    {
      eventKey: "PANJEREH",
      pageTitle: "رویداد پنجره — نسخه ویژه",
      headline: "اجرای زنده پنجره",
      announcementText: "اطلاعیه مهم: مهلت ثبت‌نام تمدید شد",
      ctaText: "ثبت درخواست اجرا",
      sectionOrder: ["banner", "calendar", "registration", "videos"],
      disabledSections: ["history"],
      customSections: [
        { id: "blk_1", title: "شرایط شرکت", body: "تکمیل فرم مشخصات", imageUrl: "", order: 0, active: true },
      ],
      active: true,
    },
  ];
  const saveBanner = service.savePortalConfig({
    token: adminToken,
    key: "mok_events_banners",
    value: bannerPayload,
  });
  assert.equal(saveBanner.ok, true, JSON.stringify(saveBanner));

  const calendarPayload = [
    {
      id: "cal_panjereh_1",
      eventKey: "PANJEREH",
      jalaliDate: "1405/10/12",
      title: "نشست پنجره",
      timeText: "18:00",
      endTimeText: "20:30",
      location: "تالار انتظار",
      exactAddress: "کرمانشاه، میدان آزادگان، طبقه دوم",
      extraInfo: "ورود با هماهنگی قبلی",
      active: true,
    },
  ];
  const saveCal = service.savePortalConfig({
    token: adminToken,
    key: "mok_event_calendar_entries",
    value: calendarPayload,
  });
  assert.equal(saveCal.ok, true);

  const cfg = service.getPortalConfig({});
  assert.equal(cfg.ok, true);
  assert.deepEqual(cfg.data.mok_events_banners, bannerPayload);
  assert.deepEqual(cfg.data.mok_event_banners, bannerPayload);
  assert.deepEqual(cfg.data.mok_event_calendar_entries, calendarPayload);
  assert.deepEqual(cfg.data.mok_event_calendar, calendarPayload);
});
