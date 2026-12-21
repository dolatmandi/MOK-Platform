import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { BetmoAuthService } from "../src/authCore.mjs";
import {
  FULL_ADMIN_SECTIONS,
  collectAllUnifiedRequests,
  computeFullAdminLiveStats,
  findSubBranchByKey,
} from "../src/fullAdminCatalog.mjs";

function makeTempService() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-full-admin-"));
  const storePath = path.join(dir, "store.json");
  const service = new BetmoAuthService({
    storePath,
    tokenSecret: "test-secret-full-admin-2026-very-secure-key-1234",
  });
  service.bootstrapOwnerIfNeeded({ username: "admin", initialPassword: "OwnerPassword!2026" });
  const login = service.loginAdmin({ username: "admin", password: "OwnerPassword!2026" });
  assert.equal(login.ok, true);
  let ownerToken = login.data.token;
  const ch = service.changePassword({
    token: ownerToken,
    newPassword: "OwnerStrongPass!2026!",
    confirmPassword: "OwnerStrongPass!2026!",
  });
  if (ch.ok && ch.data?.token) ownerToken = ch.data.token;
  return { service, ownerToken, dir };
}

test("8-category Full Admin catalog covers every required section and sub-branch", () => {
  assert.equal(FULL_ADMIN_SECTIONS.length, 8);
  const keys = FULL_ADMIN_SECTIONS.map((s) => s.key);
  assert.deepEqual(keys, [
    "CLUBS_COLLECTIONS",
    "PROGRAMS",
    "FEEDBACK_SUGGESTIONS",
    "HOUSES_HALL",
    "CLUBS",
    "SPECIALIZED_CLUBS",
    "COMMUNITY_NEWS_FEEDBACK",
    "ALL_REQUESTS",
  ]);

  const byCat = Object.fromEntries(FULL_ADMIN_SECTIONS.map((s) => [s.key, s.subBranches]));

  // 1.1 Four ensemble pillars
  for (const k of ["ensembles_water", "ensembles_crust", "ensembles_mantle", "ensembles_core"]) {
    assert.ok(byCat.CLUBS_COLLECTIONS.some((b) => b.key === k), `missing ${k}`);
  }
  // 1.2 Exhibitions
  assert.ok(byCat.CLUBS_COLLECTIONS.some((b) => b.key === "music_exhibitions"));
  // 1.3 Five organizations
  for (const k of [
    "org_student_school",
    "org_university_student",
    "org_civic",
    "org_musicians",
    "org_external_musicians",
  ]) {
    assert.ok(byCat.CLUBS_COLLECTIONS.some((b) => b.key === k), `missing ${k}`);
  }
  // 1.4 Three bases
  for (const k of ["base_ambassador", "base_golden_angels", "base_atlas"]) {
    assert.ok(byCat.CLUBS_COLLECTIONS.some((b) => b.key === k), `missing ${k}`);
  }
  // Shared music_clinic between CLUBS_COLLECTIONS and PROGRAMS
  const clinicA = byCat.CLUBS_COLLECTIONS.find((b) => b.key === "music_clinic");
  const clinicB = byCat.PROGRAMS.find((b) => b.key === "music_clinic");
  assert.ok(clinicA && clinicB);
  assert.equal(clinicA.sectionKey, clinicB.sectionKey);
  assert.equal(clinicA.sharedFrom, clinicB.sharedFrom);

  // 2. Programs
  for (const k of ["events_hub", "event_chairs", "event_oun_ba_man", "event_no_winner", "event_panjereh", "event_music_nights", "workshops", "art_music"]) {
    assert.ok(byCat.PROGRAMS.some((b) => b.key === k), `missing ${k}`);
  }

  // 4. Hall + all 10 houses including vocals AND singers
  for (const k of [
    "hall_main",
    "house_violin",
    "house_piano",
    "house_guitar",
    "house_flute",
    "house_santoor",
    "house_vocals",
    "house_singers",
    "house_tar_setar",
    "house_daf",
    "house_percussion",
  ]) {
    assert.ok(byCat.HOUSES_HALL.some((b) => b.key === k), `missing ${k}`);
  }

  // 5. Six clubs
  assert.equal(byCat.CLUBS.length, 6);
  // 6. Six specialized clubs
  assert.equal(byCat.SPECIALIZED_CLUBS.length, 6);

  // Shared feedback_suggestions
  const fbA = byCat.FEEDBACK_SUGGESTIONS.find((b) => b.key === "feedback_suggestions");
  const fbB = byCat.COMMUNITY_NEWS_FEEDBACK.find((b) => b.key === "feedback_suggestions");
  assert.ok(fbA && fbB);
  assert.equal(fbA.sectionKey, "FEEDBACK");
  assert.equal(fbB.sectionKey, "FEEDBACK");

  assert.ok(findSubBranchByKey("house_singers"));
});

test("Full-Option Page CMS CRUD, safe URL sanitization, public draft hiding, and RBAC", () => {
  const { service, ownerToken } = makeTempService();

  // Save draft CMS page (unpublished)
  const saveRes = service.saveFullAdminPageCms({
    token: ownerToken,
    pageKey: "music_clinic",
    config: {
      pageTitle: "کلینیک تخصصی موسیقی MOK",
      subtitle: "مشاوره و ارزیابی نوازندگان",
      description: "توضیحات کامل کلینیک",
      announcementText: "ثبت‌نام دوره جدید باز است",
      imageUrl: "javascript:alert(1)",
      buttonLabels: { primary: "رزرو وقت" },
      sectionOrder: ["hero", "cards", "form"],
      disabledSections: ["media"],
      cards: [{ id: "c1", title: "ارزیابی تکنیک", body: "بررسی فردی", actionLabel: "شروع", actionUrl: "https://example.com/ok", active: true }],
      formFields: [{ key: "instrument", label: "ساز تخصصی", fieldType: "TEXT", required: true, enabled: true }],
      published: false,
      active: true,
    },
  });
  assert.equal(saveRes.ok, true);
  assert.equal(saveRes.data.config.imageUrl, ""); // javascript: blocked
  assert.equal(saveRes.data.config.cards[0].actionUrl, "https://example.com/ok");
  assert.equal(saveRes.data.config.published, false);

  // Public endpoint MUST NOT return unpublished draft
  const pubDraft = service.getPublicPageCms({ pageKey: "music_clinic" });
  assert.equal(pubDraft.ok, true);
  assert.equal(pubDraft.data.config, null);

  // Publish page -> visible publicly without internal updatedBy
  const pubSave = service.saveFullAdminPageCms({
    token: ownerToken,
    pageKey: "music_clinic",
    config: { ...saveRes.data.config, imageUrl: "https://example.com/cover.jpg", published: true },
  });
  assert.equal(pubSave.ok, true);

  const pubLive = service.getPublicPageCms({ pageKey: "music_clinic" });
  assert.equal(pubLive.ok, true);
  assert.equal(pubLive.data.config.pageTitle, "کلینیک تخصصی موسیقی MOK");
  assert.equal(pubLive.data.config.imageUrl, "https://example.com/cover.jpg");
  assert.equal(pubLive.data.config.updatedBy, undefined);

  // RBAC: regular user cannot access admin endpoints
  const unauth = service.saveFullAdminPageCms({
    token: "invalid-token",
    pageKey: "music_clinic",
    config: { pageTitle: "hack" },
  });
  assert.equal(unauth.ok, false);
  assert.equal(unauth.status, 401);

  // RBAC: admin with only MEDIA permission cannot edit music_clinic CMS
  const created = service.createAdmin({
    token: ownerToken,
    username: "media_only",
    firstName: "Media",
    lastName: "Only",
    role: "Content Manager",
    permissions: ["MEDIA"],
    password: "TempPassword!123",
  });
  assert.equal(created.ok, true, JSON.stringify(created));
  const mediaLogin = service.loginAdmin({ username: "media_only", password: "TempPassword!123" });
  assert.equal(mediaLogin.ok, true, JSON.stringify(mediaLogin));
  const mediaCh = service.changePassword({
    token: mediaLogin.data.token,
    newPassword: "StrongMediaPass!123!",
    confirmPassword: "StrongMediaPass!123!",
  });
  const mediaToken = (mediaCh.ok && mediaCh.data?.token) || mediaLogin.data.token;

  const forbidden = service.saveFullAdminPageCms({
    token: mediaToken,
    pageKey: "music_clinic",
    config: { pageTitle: "unauthorized edit" },
  });
  assert.equal(forbidden.ok, false);
  assert.equal(forbidden.status, 403);

  const forbiddenReqs = service.listCentralAllRequests({ token: mediaToken });
  assert.equal(forbiddenReqs.ok, false);
  assert.equal(forbiddenReqs.status, 403);
});

test("Central All Requests aggregates single-source-of-truth collections, detects duplicates, and mutates original records", () => {
  const { service, ownerToken } = makeTempService();
  const now = Date.now();

  // Seed diverse authoritative store collections directly
  service.state.requests = service.state.requests || [];
  service.state.suggestions = service.state.suggestions || [];
  service.state.portalConfig = service.state.portalConfig || {};
  service.state.users = service.state.users || {};
  service.state.requests.push(
    {
      id: "req_clinic_1",
      requestType: "MUSIC_CLINIC",
      targetTitle: "مشاوره کلینیک موسیقی",
      firstName: "سارا",
      lastName: "رضایی",
      phone: "09120001122",
      status: "NEW",
      createdAt: new Date(now - 5000).toISOString(),
    },
    {
      id: "req_clinic_2",
      requestType: "MUSIC_CLINIC",
      targetTitle: "مشاوره کلینیک موسیقی",
      firstName: "سارا",
      lastName: "رضایی",
      phone: "۰۹۱۲۰۰۰۱۱۲۲", // Persian digits duplicate detection!
      status: "NEW",
      createdAt: new Date(now - 3000).toISOString(),
    }
  );
  service.state.suggestions.push({
    id: "sug_1",
    fullName: "علی کریمی",
    phone: "09131112233",
    message: "پیشنهاد برگزاری کارگاه پیانو",
    category: "SUGGESTION",
    status: "PENDING",
    createdAt: new Date(now - 2000).toISOString(),
  });
  service.state.portalConfig.mok_event_registrations = [
    {
      id: "er_panj_1",
      eventKey: "PANJEREH",
      eventTitle: "رویداد پنجره",
      participationRoleKey: "PERFORMER",
      participationRoleLabel: "اجراکننده",
      applicantName: "مریم محمدی",
      phone: "09145556677",
      statusKey: "PENDING",
      createdAtEpochMs: now - 1000,
    },
  ];
  service.state.users["u_test_1"] = {
    userId: "u_test_1",
    username: "testuser1",
    isDeleted: false,
  };

  const agg = service.listCentralAllRequests({ token: ownerToken });
  assert.equal(agg.ok, true);
  assert.equal(agg.data.summary.total, 4);
  assert.equal(agg.data.summary.duplicateCount, 2); // req_clinic_1 and req_clinic_2 share normalized phone+section+kind
  assert.equal(agg.data.summary.bySection.MUSIC_CLINIC, 2);
  assert.equal(agg.data.summary.bySection.FEEDBACK, 1);
  assert.equal(agg.data.summary.bySection.EVENTS, 1);

  // Filter & search
  const searched = service.listCentralAllRequests({ token: ownerToken, search: "کریمی" });
  assert.equal(searched.data.records.length, 1);
  assert.equal(searched.data.records[0].sourceId, "sug_1");

  const phoneSearch = service.listCentralAllRequests({ token: ownerToken, search: "09145556677" });
  assert.equal(phoneSearch.data.records.length, 1);
  assert.equal(phoneSearch.data.records[0].subBranchKey, "event_panjereh");

  // REJECT requires reason
  const rejectNoReason = service.actOnCentralRequest({
    token: ownerToken,
    sourceType: "PORTAL_REQUEST",
    sourceId: "req_clinic_1",
    action: "REJECT",
    note: "",
  });
  assert.equal(rejectNoReason.ok, false);
  assert.equal(rejectNoReason.code, "REJECTION_REASON_REQUIRED");

  // APPROVE & assign mutates the EXACT original record + writes audit log
  const approveRes = service.actOnCentralRequest({
    token: ownerToken,
    sourceType: "EVENT_REGISTRATION",
    sourceId: "er_panj_1",
    action: "APPROVE",
    note: "تأیید برای اجرای شب اول",
    assignedTo: "مدیر رویداد پنجره",
  });
  assert.equal(approveRes.ok, true);
  const orig = service.state.portalConfig.mok_event_registrations.find((r) => r.id === "er_panj_1");
  assert.equal(orig.statusKey, "APPROVED");
  assert.equal(orig.assignedTo, "مدیر رویداد پنجره");
  assert.equal(orig.adminNotes, "تأیید برای اجرای شب اول");
  assert.equal(service.state.centralRequestAuditLogs.length, 1);

  // Live DB stats reflect real store counts accurately
  const stats = computeFullAdminLiveStats(service.state, now);
  assert.equal(stats.totalRequests, 4);
  assert.equal(stats.approvedRequests, 1);
  assert.equal(stats.newRequests, 3);
  assert.ok(stats.totalMembers >= 1);

  // Zero duplicate storage created by aggregator
  const direct = collectAllUnifiedRequests(service.state);
  assert.equal(direct.summary.total, 4);
});
