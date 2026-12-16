import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { BtmoAuthService } from "../src/authCore.mjs";
import { createBetmoHttpServer } from "../src/server.mjs";
import { createPortalMediaStore } from "../src/mediaStore.mjs";

const DAY_MS = 24 * 60 * 60 * 1000;

async function startTestServer(service, mediaStore) {
  const server = createBetmoHttpServer(service, "file", mediaStore);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const addr = server.address();
  return {
    server,
    baseUrl: `http://127.0.0.1:${addr.port}`,
  };
}

async function httpJson(baseUrl, method, pathUrl, token = "", body = null) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${pathUrl}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let data = {};
  try {
    data = JSON.parse(text);
  } catch {
    data = { rawText: text };
  }
  return { status: res.status, data, headers: res.headers };
}

test("Unified Admin Center: Dynamic Catalog, Hierarchical Filter, 30-Day Validity, Auto-Expiry, Renewal, Dossier, Analytics & RBAC", async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "mok-unified-admin-"));
  const storePath = path.join(tmpDir, "store.json");
  let now = 1_720_000_000_000;

  const service = new BtmoAuthService({
    storePath,
    tokenSecret: "unified-admin-secret-key-min-32-chars",
    nowFn: () => now,
  });
  const mediaStore = createPortalMediaStore(path.join(tmpDir, "media"));

  service.bootstrapOwnerIfNeeded({ username: "owner_root", initialPassword: "InitPass99!" });
  const initLogin = service.loginAdmin({ username: "owner_root", password: "InitPass99!", clientIp: "127.0.0.1" });
  const rotated = service.changePassword({
    token: initLogin.data.token,
    newPassword: "OwnerStrongPass99!",
    confirmPassword: "OwnerStrongPass99!",
  });
  const ownerToken = rotated.data.token;

  // Create scoped Org Manager and limited Content Manager (no PII permission)
  const orgAdmin = service.createAdmin({
    token: ownerToken,
    username: "org_uni_mgr",
    password: "OrgMgrPass123!",
    role: "Org Manager",
    permissions: ["REQUESTS"],
    managedOrganizationId: "org_university_student",
    displayTitle: "مدیر تشکل دانشجویی",
  });
  assert.equal(orgAdmin.ok, true);
  const orgRot = service.changePassword({
    token: service.loginAdmin({ username: "org_uni_mgr", password: "OrgMgrPass123!", clientIp: "127.0.0.1" }).data.token,
    newPassword: "OrgMgrPass123!New",
    confirmPassword: "OrgMgrPass123!New",
  });
  const orgToken = orgRot.data.token;

  const limitedViewer = service.createAdmin({
    token: ownerToken,
    username: "media_viewer",
    password: "MediaViewPass123!",
    role: "Content Manager",
    permissions: ["PAGES"],
    displayTitle: "کارشناس صفحات",
  });
  assert.equal(limitedViewer.ok, true);
  const viewerRot = service.changePassword({
    token: service.loginAdmin({ username: "media_viewer", password: "MediaViewPass123!", clientIp: "127.0.0.1" }).data.token,
    newPassword: "MediaViewPass123!New",
    confirmPassword: "MediaViewPass123!New",
  });
  const limitedToken = viewerRot.data.token;

  // Add a dynamic managed hall & a dynamic HALL venue
  service.savePortalConfig({
    token: ownerToken,
    key: "mok_managed_halls",
    value: {
      items: [
        {
          id: "hall_farhang",
          title: "تالار فرهنگ و هنر کرمانشاه",
          subtitle: "صحنه اصلی اجراها",
          address: "بلوار شهید بهشتی",
          eventDateTimeText: "هر پنجشنبه ۱۹:۰۰",
          active: true,
        },
      ],
    },
  });
  service.upsertCmsItem({
    token: ownerToken,
    collection: "venues",
    item: {
      id: "hall_intizar",
      venueType: "HALL",
      name: "تالار انتظار",
      capacity: "۵۰۰ نفر",
      address: "میدان آزادی",
      active: true,
    },
  });

  // Register 2 users
  const u1 = service.registerUser({
    firstName: "مریم",
    lastName: "رضایی",
    phone: "09123334455",
    nationalId: "1234567891",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_university_student",
  });
  assert.equal(u1.ok, true);
  const u1Token = service.loginUser({ phone: "09123334455", password: "UserPass123!", clientIp: "127.0.0.1" }).data.token;

  const u2 = service.registerUser({
    firstName: "کیان",
    lastName: "احمدی",
    phone: "09124445566",
    nationalId: "0012345679",
    password: "UserPass123!",
    confirmPassword: "UserPass123!",
    organizationId: "org_civic",
  });
  assert.equal(u2.ok, true);
  const u2Token = service.loginUser({ phone: "09124445566", password: "UserPass123!", clientIp: "127.0.0.1" }).data.token;

  const { server, baseUrl } = await startTestServer(service, mediaStore);
  try {
    // 1. Dynamic Structure Catalog: verify 9 houses, 7 clubs (1 public + 6 specialized, zero duplicates), orgs, 2 dynamic halls
    const catRes = await httpJson(baseUrl, "GET", "/api/admin/unified/structures", ownerToken);
    assert.equal(catRes.status, 200);
    const structs = catRes.data.structures;
    assert.equal(structs.filter((s) => s.sectionType === "HOUSE").length, 9);
    const clubs = structs.filter((s) => s.sectionType === "CLUB");
    assert.equal(clubs.some((c) => c.id === "club_public" && c.clubTier === "PUBLIC"), true);
    assert.equal(clubs.filter((c) => c.id === "club_pop").length, 1, "club_pop and venue_club_pop must deduplicate into one entry");
    const halls = structs.filter((s) => s.sectionType === "HALL");
    assert.equal(halls.some((h) => h.id === "hall_farhang"), true);
    assert.equal(halls.some((h) => h.id === "hall_intizar"), true);

    // 2. Submit membership requests across House, Club (using venue_ alias), Organization, and Hall
    const rHouse = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u1Token, {
      sectionType: "HOUSE",
      sectionId: "house_violin",
      sectionTitle: "خانه ویولن",
      requestNote: "نوازنده ویولن با ۵ سال سابقه",
    });
    assert.equal(rHouse.status, 201);
    const smHouseId = rHouse.data.id;

    const rClub = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u1Token, {
      sectionType: "CLUB",
      sectionId: "venue_club_pop",
      sectionTitle: "کلوب پاپ",
      requestNote: "آهنگسازی پاپ",
    });
    assert.equal(rClub.status, 201);
    const smClubId = rClub.data.id;

    const rOrg = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u1Token, {
      sectionType: "ORGANIZATION",
      sectionId: "org_university_student",
      sectionTitle: "تشکل‌های دانشجویی",
    });
    assert.equal(rOrg.status, 201);

    const rHall = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u2Token, {
      sectionType: "HALL",
      sectionId: "hall_farhang",
      sectionTitle: "تالار فرهنگ و هنر کرمانشاه",
    });
    assert.equal(rHall.status, 201);
    const smHallId = rHall.data.id;

    // Duplicate pending request must be rejected with 409
    const dupReq = await httpJson(baseUrl, "POST", "/api/portal/section-memberships", u1Token, {
      sectionType: "HOUSE",
      sectionId: "house_violin",
    });
    assert.equal(dupReq.status, 409);

    // 3. Hierarchical filtering: parent vs child
    const clubParent = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?filterKey=TYPE:CLUB", ownerToken);
    assert.equal(clubParent.status, 200);
    assert.equal(clubParent.data.items.length, 1);
    assert.equal(clubParent.data.items[0].id, smClubId);

    const clubSpecTier = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?filterKey=CLUB_TIER:SPECIALIZED", ownerToken);
    assert.equal(clubSpecTier.data.items.length, 1);
    const clubPubTier = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?filterKey=CLUB_TIER:PUBLIC", ownerToken);
    assert.equal(clubPubTier.data.items.length, 0);

    // Child filter matches venue_club_pop via canonical ID club_pop
    const clubPopFilter = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?filterKey=STRUCT:CLUB:club_pop", ownerToken);
    assert.equal(clubPopFilter.data.items.length, 1);

    // Phone masking for limited viewer without PII permission
    const maskedView = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?status=PENDING_ALL", limitedToken);
    assert.equal(maskedView.status, 200);
    assert.equal(maskedView.data.items[0].userPhone.includes("***"), true);

    // 4. Approve House membership -> sets exact 30-day window + grants chat access
    const approveRes = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${smHouseId}`, ownerToken, {
      action: "APPROVE",
      adminNote: "تأیید پرونده",
      expectedVersion: 1,
    });
    assert.equal(approveRes.status, 200);
    assert.equal(approveRes.data.membership.status, "ACTIVE");
    assert.equal(approveRes.data.membership.endAtMs - approveRes.data.membership.startAtMs, 30 * DAY_MS);
    assert.equal(approveRes.data.membership.daysRemaining, 30);

    // Concurrent version mismatch must return 409
    const conflictRes = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${smHouseId}`, ownerToken, {
      action: "REVOKE",
      expectedVersion: 1,
    });
    assert.equal(conflictRes.status, 409);

    // Re-approving active membership directly must return 409 (must use RENEW)
    const doubleApprove = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${smHouseId}`, ownerToken, {
      action: "APPROVE",
    });
    assert.equal(doubleApprove.status, 409);

    // User has chat access while active
    assert.equal(service.canAccessChatRoom({ token: u1Token, roomId: "room_house_violin" }).ok, true);

    // 5. Advance clock to 3 days before expiry -> Expiring Soon flag + Renew preserves remaining days!
    now += 27 * DAY_MS;
    const expiringList = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?status=EXPIRING_SOON", ownerToken);
    assert.equal(expiringList.data.items.length, 1);
    assert.equal(expiringList.data.items[0].isExpiringSoon, true);
    assert.equal(expiringList.data.items[0].daysRemaining, 3);

    const prevEndMs = expiringList.data.items[0].endAtMs;
    const renewActive = await httpJson(baseUrl, "POST", `/api/admin/section-memberships/${smHouseId}/renew`, ownerToken, {
      reason: "تمدید زودهنگام با حفظ روزهای باقی‌مانده",
    });
    assert.equal(renewActive.status, 200);
    assert.equal(renewActive.data.membership.endAtMs, prevEndMs + 30 * DAY_MS);
    assert.equal(renewActive.data.membership.renewalCount, 1);
    assert.equal(renewActive.data.membership.renewalHistory[0].preservedRemainingDays, true);

    // 6. Advance past 33 days -> auto-expires, chat access blocked, OTHER memberships + user account preserved!
    now += 35 * DAY_MS;
    const chatAfterExp = service.canAccessChatRoom({ token: u1Token, roomId: "room_house_violin" });
    assert.equal(chatAfterExp.ok, false);
    const expiredQuery = await httpJson(baseUrl, "GET", "/api/admin/unified/memberships?status=EXPIRED", ownerToken);
    assert.equal(expiredQuery.data.items.some((x) => x.id === smHouseId), true);
    // User account is still active and login still works
    assert.equal(service.loginUser({ phone: "09123334455", password: "UserPass123!", clientIp: "127.0.0.1" }).ok, true);

    // Renewing an expired membership starts fresh 30-day window from renewal timestamp
    const renewExpired = await httpJson(baseUrl, "POST", `/api/admin/section-memberships/${smHouseId}/renew`, ownerToken, {
      reason: "تمدید پس از انقضا",
    });
    assert.equal(renewExpired.status, 200);
    assert.equal(renewExpired.data.membership.startAtMs, now);
    assert.equal(renewExpired.data.membership.endAtMs, now + 30 * DAY_MS);
    assert.equal(renewExpired.data.membership.renewalHistory[1].preservedRemainingDays, false);

    // 7. Reject Hall request with reason & test RBAC scoping for Org Manager
    const orgForbidden = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${smHallId}`, orgToken, {
      action: "REJECT",
      reason: "عدم صلاحیت",
    });
    assert.equal(orgForbidden.status, 403);

    const rejectHall = await httpJson(baseUrl, "PATCH", `/api/admin/section-memberships/${smHallId}`, ownerToken, {
      action: "REJECT",
      reason: "نیاز به تکمیل مدارک اجرا",
    });
    assert.equal(rejectHall.status, 200);
    assert.equal(rejectHall.data.membership.status, "REJECTED");
    assert.equal(rejectHall.data.membership.rejectionReason, "نیاز به تکمیل مدارک اجرا");

    // 8. Dossier, Structure Detail + Settings Update, Analytics, and CSV Export
    const dossierRes = await httpJson(baseUrl, "GET", `/api/admin/section-memberships/${smHouseId}/detail`, ownerToken);
    assert.equal(dossierRes.status, 200);
    assert.equal(dossierRes.data.applicantProfile.fullName, "مریم رضایی");
    assert.equal(dossierRes.data.otherMemberships.length >= 2, true);
    assert.equal(dossierRes.data.auditLogs.length >= 3, true);

    const structPatch = await httpJson(baseUrl, "PATCH", "/api/admin/unified/structures/HALL/hall_farhang", ownerToken, {
      capacityCount: 450,
      infrastructure: "سیستم صوت ۳۲ کاناله دیجیتال و نورپردازی صحنه",
      equipment: "میکروفن کاندنسر استریو و مانیتورینگ صحنه",
    });
    assert.equal(structPatch.status, 200);
    assert.equal(structPatch.data.structure.capacityCount, 450);
    assert.equal(structPatch.data.structure.equipment.includes("کاندنسر"), true);

    const reportsRes = await httpJson(baseUrl, "GET", "/api/admin/unified/reports", ownerToken);
    assert.equal(reportsRes.status, 200);
    assert.equal(reportsRes.data.userStats.totalUsers, 2);
    assert.equal(reportsRes.data.managerPerformance.some((m) => m.actorUsername === "owner_root" && m.renewals >= 2), true);

    const csvRes = await httpJson(baseUrl, "GET", "/api/admin/unified/export.csv?format=json", ownerToken);
    assert.equal(csvRes.status, 200);
    assert.equal(csvRes.data.csv.startsWith("\uFEFF"), true);
    assert.equal(csvRes.data.csv.includes("مریم رضایی"), true);

    // 9. Bulk Approve remaining pending requests (Club & Org)
    const bulkRes = await httpJson(baseUrl, "POST", "/api/admin/section-memberships/bulk-action", ownerToken, {
      action: "BULK_APPROVE_MEMBERSHIPS",
      membershipIds: [smClubId, rOrg.data.id],
      reason: "تأیید گروهی",
    });
    assert.equal(bulkRes.status, 200);
    assert.equal(bulkRes.data.updatedCount, 2);
  } finally {
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
